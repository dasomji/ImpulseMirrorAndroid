package io.github.dasomji.impulsemirror.network

import io.github.dasomji.impulsemirror.domain.SiteIconLinks
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import javax.net.ssl.SSLException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The only code in the app that goes online (docs/adr/0006-website-icons.md; `scripts/check.sh` enforces it). It
 * asks a website the user is adding whether it exists and for its icon. It gets a domain and nothing else, talks
 * to that site directly, and sends no cookies, no app name and no phone model.
 */
object SiteLookup {
    /** Where a site answered, and what its front page said. */
    class Page(val url: String, val html: String)

    private const val CONNECT_MS = 4_000
    private const val READ_MS = 8_000
    private const val PAGE_BUDGET_MS = 10_000L
    private const val ICON_BUDGET_MS = 6_000L
    private const val MAX_PAGE_BYTES = 512 * 1024
    private const val MAX_ICON_BYTES = 1024 * 1024
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The site's front page, or null when nothing answers at [domain]. Any answer counts, an error page too. */
    suspend fun open(domain: String): Page? = within(PAGE_BUDGET_MS) {
        // The stored domain has no `www.`, and some sites only exist with it.
        val hosts = listOf(domain, "www.$domain")
        hosts.firstNotNullOfOrNull(::page) ?: hosts.firstOrNull { listens(it, 80) }?.let { Page("https://$it/", "") }
    }

    /** The first icon of [page] that [decode] can read. */
    suspend fun <T : Any> icon(page: Page, decode: (ByteArray) -> T?): T? = within(ICON_BUDGET_MS) {
        SiteIconLinks.find(page.html, page.url).firstNotNullOfOrNull { url ->
            runCatching {
                get(url) { c -> if (c.responseCode == 200) decode(c.inputStream.readUpTo(MAX_ICON_BYTES)) else null }
            }.getOrNull()
        }
    }

    private fun page(host: String): Page? = try {
        get("https://$host/") { c ->
            val body = if (c.responseCode < 400) c.inputStream else c.errorStream
            val html = if (c.contentType.orEmpty().contains("html")) body?.readUpTo(MAX_PAGE_BYTES)?.decodeToString() else null
            Page(c.url.toString(), html.orEmpty())
        }
    } catch (_: SSLException) {
        // Something is there, only its certificate is off: common while a site is being set up.
        Page("https://$host/", "")
    } catch (_: Exception) {
        null
    }

    private fun listens(host: String, port: Int): Boolean = runCatching {
        Socket().use { it.connect(InetSocketAddress(host, port), CONNECT_MS) }
    }.isSuccess

    private fun <T> get(url: String, read: (HttpURLConnection) -> T): T {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = CONNECT_MS
            connection.readTimeout = READ_MS
            connection.useCaches = false
            // Android's default names the phone's model and build.
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10; K)")
            read(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun InputStream.readUpTo(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (out.size() < limit) {
            val n = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    /** Blocking sockets ignore cancellation, so the caller stops waiting and the request runs out by itself. */
    private suspend fun <T> within(millis: Long, block: () -> T): T? {
        val work = io.async { block() }
        return try {
            withTimeoutOrNull(millis) { work.await() }
        } finally {
            work.cancel()
        }
    }
}
