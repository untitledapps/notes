package app.untitlednotes.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import app.untitlednotes.data.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * New versions, without a store. By default nothing leaves the phone: a month after this version
 * was installed, the app says a newer one may be out. If the user agrees, each launch asks
 * GitHub for the number of the latest release, and nothing else. Obtainium, which installs the
 * updates itself, stays the advice.
 */
object Updates {
    const val GITHUB_URL = "https://github.com/untitledapps/notes"
    private const val LATEST_API = "https://api.github.com/repos/untitledapps/notes/releases/latest"
    /** In [AppSettings.seenHints] once the user answered "Stay up to date?". */
    const val ASKED = "updates"
    const val MONTH = 30L * 24 * 60 * 60 * 1000
    /** Obtainium and ObtainX, its fork: both open obtainium:// links. */
    private val OBTAINIUM = listOf("dev.imranr.obtainium", "dev.imranr.obtainium.fdroid", "dev.bikram.obtainx")

    data class Release(val version: String, val download: String)

    /** The newer release this launch found, if any. */
    var found by mutableStateOf<Release?>(null)
    private var checked = false

    /** Asks GitHub once per launch; no answer (offline, GitHub down) is no update. */
    suspend fun check(current: String) {
        if (checked) return
        checked = true
        val latest = withContext(Dispatchers.IO) { runCatching { latest() }.getOrNull() }
        if (latest != null && isNewer(latest.version, current)) found = latest
    }

    private fun latest(): Release {
        val connection = URL(LATEST_API).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val assets = json.optJSONArray("assets")
            val apk = (0 until (assets?.length() ?: 0)).map { assets!!.getJSONObject(it).optString("browser_download_url") }
                .firstOrNull { it.endsWith(".apk") }
            return Release(json.getString("tag_name").removePrefix("v"), apk ?: json.getString("html_url"))
        } finally {
            connection.disconnect()
        }
    }

    /** "1.10.0" is newer than "1.9.2"; anything that isn't a version number is not. */
    fun isNewer(latest: String, current: String): Boolean {
        fun parts(v: String): List<Int>? = v.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: return null }
        val a = parts(latest) ?: return false
        val b = parts(current) ?: return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Time to say a newer version may be out: no checking, no Obtainium, a month since this one. */
    fun reminderDue(context: Context, settings: AppSettings, now: Long): Boolean =
        !settings.checkUpdates && now >= (settings.updateReminderAt ?: 0) && !hasObtainium(context) &&
            now - installedAt(context) >= MONTH

    private fun installedAt(context: Context): Long =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime }.getOrDefault(Long.MAX_VALUE)

    private fun hasObtainium(context: Context): Boolean = OBTAINIUM.any {
        try { context.packageManager.getPackageInfo(it, 0); true } catch (_: PackageManager.NameNotFoundException) { false }
    }

    fun open(context: Context, uri: String): Boolean =
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri())) }.isSuccess

    /** Adds the app to Obtainium; without Obtainium, its web page says how to get it. */
    fun addToObtainium(context: Context) {
        if (!open(context, "obtainium://add/$GITHUB_URL")) open(context, "https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/$GITHUB_URL")
    }
}
