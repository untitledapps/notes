package app.untitlednotes.system

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.untitlednotes.R
import app.untitlednotes.UntitledApp
import app.untitlednotes.app
import io.github.untitledapps.kit.backup.BackupSource
import io.github.untitledapps.kit.backup.backUpNow
import java.util.concurrent.TimeUnit

/** Notes' data, as the kit's backups take it. */
class NotesBackups(private val app: UntitledApp) : BackupSource {
    override val appName = "Untitled Notes"
    override val fileName = "untitled-notes"
    override val replaceText = R.string.replace_everything_text

    override val folder get() = app.store.settings.autoBackupFolder
    override val lastAt get() = app.store.settings.lastBackupAt

    override fun chooseFolder(folder: String?) {
        app.store.updateSettings { it.copy(autoBackupFolder = folder, lastBackupAt = if (folder == it.autoBackupFolder) it.lastBackupAt else null) }
        AutoBackup.schedule(app, folder != null)
    }

    override suspend fun backedUp(at: Long) {
        app.store.updateSettings { it.copy(lastBackupAt = at) }
        app.store.pendingSave()()
    }

    /** Locked notes are readable in the file, those in the trash too. */
    override suspend fun mayExport(context: Context, title: String): Boolean =
        NoteLock.allowsExport(context, title, app.store.notes + app.store.trashedNotes.map { it.note })

    override fun export(): String = app.store.exportJson()

    override fun read(json: String): () -> String {
        val backup = app.store.readBackup(json)
        return { app.getString(R.string.imported, app.store.restore(backup)) }
    }
}

/** The daily job. */
object AutoBackup {
    private const val WORK = "auto-backup"

    /** Starts or stops it to match the settings. */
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
}

/** Phones have this class's name saved with their daily job: moved or renamed, their backups would stop. */
class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    // No folder (backups turned off meanwhile): nothing to retry. Otherwise a failure (folder
    // briefly unavailable) is tried again later.
    override suspend fun doWork(): Result {
        val backups = NotesBackups(applicationContext.app)
        if (backups.folder == null) return Result.success()
        return runCatching { backups.backUpNow(applicationContext) }.fold({ Result.success() }, { Result.retry() })
    }
}
