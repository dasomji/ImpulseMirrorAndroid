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
 *
 * With Firefox installed it also passes on the label of the home screen icon the user taps, which is the only thing
 * that tells Firefox's web apps apart (docs/adr/0007-web-app-mirrors.md).
 */
class WebsiteAccessibilityService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())

    /** Reading waits on the browser's own UI thread, so it must not hold up ours. */
    private val thread = HandlerThread("address-bar").apply { start() }
    private val reader = Handler(thread.looper)
    private val readTask = Runnable { report() }
    private val readPending = AtomicBoolean(false)

    @Volatile private var lastReadAt = 0L
    private var home: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        Websites.requestRead = ::requestRead
        ServiceStatus.websites.value = true
        watchHomeScreen()
        if (container.settings.awaitingAccessibility == javaClass.name) {
            container.settings.awaitingAccessibility = null
            runCatching { startActivity(MainActivity.setupReturnIntent(this)) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED) return onTap(event)
        if (event == null || !Websites.wanted || Browsers.addressBar(event.packageName?.toString()) == null) return
        requestRead()
    }

    /** Asks Android for taps on the home screen too, if there is a browser that needs them. */
    private fun watchHomeScreen() {
        if (container.installedApps.browserPackages().none(Browsers::hidesWebAppNames)) return
        home = container.installedApps.homePackages()
        val info = serviceInfo ?: return
        info.eventTypes = info.eventTypes or AccessibilityEvent.TYPE_VIEW_CLICKED
        info.packageNames = (info.packageNames.orEmpty().toSet() + home).toTypedArray()
        serviceInfo = info
    }

    /** Kept for a few seconds in memory and dropped unless a web app opens (`WebAppNames`). */
    private fun onTap(event: AccessibilityEvent) {
        if (event.packageName?.toString() !in home) return
        val label = event.text.firstOrNull { !it.isNullOrBlank() } ?: event.contentDescription ?: return
        Websites.onHomeTap?.invoke(label.toString())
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

    /** Whether anything tracked can't be noticed without the sensor. */
    @Volatile var needed = false

    /** Set by the main service: the user tapped this label on the home screen. Called on the main thread. */
    @Volatile var onHomeTap: ((label: String) -> Unit)? = null

    /** Set by the main service: a browser (package) shows a host. Called on the main thread. */
    @Volatile var onPage: ((packageName: String, host: String) -> Unit)? = null

    /** Set by the sensor: look at the address bar again now. */
    @Volatile var requestRead: (() -> Unit)? = null
}
