package io.github.dasomji.impulsemirror.interception

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import io.github.dasomji.impulsemirror.MainActivity
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.domain.AddressBar
import io.github.dasomji.impulsemirror.domain.Browsers
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The optional sensor behind website mirrors (docs/adr/0005-website-mirrors.md). Android only wakes it for the
 * browsers in `res/xml/website_service.xml`; there it reads the address bar, reduces it to a host and hands that
 * to [MirrorAccessibilityService], which decides everything. It stays idle until a website is tracked.
 */
class WebsiteAccessibilityService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())

    /** Reading waits on the browser's own UI thread, so it must not hold up ours. */
    private val thread = HandlerThread("address-bar").apply { start() }
    private val reader = Handler(thread.looper)
    private val readTask = Runnable { report() }
    private val readPending = AtomicBoolean(false)

    @Volatile private var lastReadAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        Websites.requestRead = ::requestRead
        ServiceStatus.websites.value = true
        if (container.settings.awaitingAccessibility == javaClass.name) {
            container.settings.awaitingAccessibility = null
            runCatching { startActivity(MainActivity.setupReturnIntent(this)) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !Websites.wanted || Browsers.addressBar(event.packageName?.toString()) == null) return
        requestRead()
    }

    /** At once when the last read is a moment ago, else at the end of the gap: a loading page sends events by the dozen. */
    private fun requestRead() {
        if (!Websites.wanted || !readPending.compareAndSet(false, true)) return
        reader.postAtTime(readTask, maxOf(SystemClock.uptimeMillis(), lastReadAt + READ_GAP_MILLIS))
    }

    private fun report() {
        // Cleared before reading, so a change during the read asks for another one.
        readPending.set(false)
        lastReadAt = SystemClock.uptimeMillis()
        val (packageName, host) = runCatching { read() }.getOrNull() ?: return
        main.post { Websites.onPage?.invoke(packageName, host) }
    }

    /** The browser in front and the host it shows; null while typing an address or when the bar isn't on screen. */
    private fun read(): Pair<String, String>? {
        val root = root() ?: return null
        val browser = Browsers.addressBar(root.packageName?.toString()) ?: return null
        val bar = browser.viewId?.let { root.findAccessibilityNodeInfosByViewId(it)?.firstOrNull() }
            ?: browser.tag?.let { findTagged(root, it) }
            ?: return null
        if (bar.isFocused) return null
        val host = Browsers.shownHost(bar.text?.toString(), bar.contentDescription?.toString()) ?: return null
        return browser.packageName to host
    }

    private fun root(): AccessibilityNodeInfo? =
        // Without prefetching, so the rest of the window isn't sent along.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) getRootInActiveWindow(0) else rootInActiveWindow

    /** Walks the browser's own controls for [tag], never into the page. */
    private fun findTagged(root: AccessibilityNodeInfo, tag: String): AccessibilityNodeInfo? {
        val queue = ArrayDeque(listOf(root))
        var visited = 0
        while (queue.isNotEmpty() && visited++ < MAX_NODES) {
            val node = queue.removeFirst()
            if (node.viewIdResourceName == tag) return node
            if (node.isPage()) continue
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::add)
        }
        return null
    }

    private fun AccessibilityNodeInfo.isPage() =
        className == "android.webkit.WebView" || viewIdResourceName?.endsWith(":id/engineView") == true

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        thread.quitSafely()
        super.onDestroy()
    }

    private fun disconnect() {
        Websites.requestRead = null
        ServiceStatus.websites.value = false
    }

    private companion object {
        const val READ_GAP_MILLIS = 60L
        const val MAX_NODES = 120
    }
}

/** The link between the website sensor and the service that decides. Both run in this process. */
object Websites {
    /** Whether any website is tracked; the sensor reads nothing otherwise. */
    @Volatile var wanted = false

    /** Set by the main service: a browser (package) shows a host. Called on the main thread. */
    @Volatile var onPage: ((packageName: String, host: String) -> Unit)? = null

    /** Set by the sensor: look at the address bar again now. */
    @Volatile var requestRead: (() -> Unit)? = null
}
