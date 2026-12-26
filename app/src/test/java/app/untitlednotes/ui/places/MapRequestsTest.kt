package app.untitlednotes.ui.places

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.http.HttpIdentifier
import org.maplibre.android.http.HttpResponder
import org.maplibre.android.module.http.HttpRequestImpl
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** What the map's own requests carry, sent to a server on this computer. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37], instrumentedPackages = ["org.maplibre.android.http"], shadows = [AppIdentifier::class])
class MapRequestsTest {
    @Test fun saysNothingAboutThePhone() {
        MapRequests.use()
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            server.soTimeout = 5_000
            val headers = CompletableFuture<List<String>>()
            thread {
                runCatching {
                    server.accept().use { socket ->
                        val sent = socket.getInputStream().bufferedReader().lineSequence().takeWhile { it.isNotEmpty() }.toList()
                        socket.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\n{}".toByteArray())
                        sent
                    }
                }.fold(headers::complete, headers::completeExceptionally)
            }
            val answer = CompletableFuture<String>()
            HttpRequestImpl().executeRequest(object : HttpResponder {
                override fun onResponse(code: Int, eTag: String?, modified: String?, cacheControl: String?, expires: String?, retryAfter: String?, rateLimit: String?, body: ByteArray) {
                    answer.complete("$code ${body.decodeToString()}")
                }
                override fun handleFailure(type: Int, message: String?) { answer.completeExceptionally(IllegalStateException(message)) }
            }, 0, "http://${server.inetAddress.hostAddress}:${server.localPort}/", "", "known", "", false)
            assertEquals("200 {}", answer.get(10, TimeUnit.SECONDS))
            val sent = headers.get(5, TimeUnit.SECONDS)
            assertEquals(listOf("User-Agent: UntitledApps"), sent.filter { it.startsWith("User-Agent", ignoreCase = true) })
            assertEquals("the map's other headers stay", listOf("If-None-Match: known"), sent.filter { it.startsWith("If-None", ignoreCase = true) })
        }
    }
}

/** MapLibre's name for the app, read from a map that is running: here there's none, it needs a phone. */
@Implements(HttpIdentifier::class)
class AppIdentifier {
    companion object {
        @JvmStatic @Implementation fun getIdentifier() = "io.github.untitledapps.notes/1.0 (1)"
    }
}
