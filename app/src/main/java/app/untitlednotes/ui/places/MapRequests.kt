package app.untitlednotes.ui.places

import okhttp3.Call
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import org.maplibre.android.module.http.HttpRequestUtil

/**
 * The map's requests, without what MapLibre says in their User-Agent: the app and its version,
 * Android's version and the processor. The rest is as MapLibre does it.
 */
internal object MapRequests : Call.Factory {
    // Made with the first request, off the main thread; 20 at once per server, like MapLibre's own.
    private val client by lazy { OkHttpClient.Builder().dispatcher(Dispatcher().apply { maxRequestsPerHost = 20 }).build() }

    override fun newCall(request: Request): Call =
        client.newCall(request.newBuilder().header("User-Agent", "UntitledApps").build())

    /** To be called before a map is made. */
    fun use() = HttpRequestUtil.setOkHttpClient(this)
}
