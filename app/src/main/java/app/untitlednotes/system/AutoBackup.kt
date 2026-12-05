package app.untitlednotes.system

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.untitlednotes.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Daily automatic backup: the same JSON as "Export everything", written to a
 * folder the user picked. Keeps the [KEEP] most recent files.
 */
object AutoBackup {
    private const val WORK = "auto-backup"
    private const val PREFIX = "untitled-notes-auto-"
    const val KEEP = 7

    /** Starts or stops the daily job to match the settings. */
    fun schedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (enabled) {
            wm.enqueueUniquePeriodicWork(
                WORK, ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS).build(),
            )
        } else {
            wm.cancelUniqueWork(WORK)
        }
    }

    /** Writes today's backup now. Returns the file name, or throws. */
    suspend fun runNow(context: Context): String {
        val store = context.app.store
        val folder = store.settings.autoBackupFolder?.let(Uri::parse) ?: error("No backup folder")
        val json = withContext(Dispatchers.Main) { store.exportJson() }
        val name = withContext(Dispatchers.IO) { write(context, folder, json) }
        withContext(Dispatchers.Main) { store.updateSettings { it.copy(lastBackupAt = System.currentTimeMillis()) } }
        return name
    }

    private fun write(context: Context, tree: Uri, json: String): String {
        val resolver = context.contentResolver
        val treeDoc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val name = "$PREFIX${LocalDate.now()}.json"
        val existing = list(context, tree)
        // One file per day: replace today's if it already exists.
        existing.filter { it.second == name }.forEach { DocumentsContract.deleteDocument(resolver, it.first) }
        val file = DocumentsContract.createDocument(resolver, treeDoc, "application/json", name) ?: error("Cannot create file")
        resolver.openOutputStream(file, "wt")!!.bufferedWriter().use { it.write(json) }
        // Keep only the most recent backups.
        list(context, tree).sortedByDescending { it.second }.drop(KEEP).forEach { DocumentsContract.deleteDocument(resolver, it.first) }
        return name
    }

    /** Our backup files in the folder: (document uri, display name). */
    private fun list(context: Context, tree: Uri): List<Pair<Uri, String>> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val out = ArrayList<Pair<Uri, String>>()
        context.contentResolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1) ?: continue
                if (name.startsWith(PREFIX)) out += DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)) to name
            }
        }
        return out
    }
}

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    // No folder (backups turned off meanwhile): nothing to retry. Otherwise a failure (folder
    // briefly unavailable) is tried again later.
    override suspend fun doWork(): Result {
        if (applicationContext.app.store.settings.autoBackupFolder == null) return Result.success()
        return runCatching { AutoBackup.runNow(applicationContext) }.fold({ Result.success() }, { Result.retry() })
    }
}
