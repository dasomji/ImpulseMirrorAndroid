package io.github.dasomji.impulsemirror.interception

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import io.github.dasomji.impulsemirror.MainActivity
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.BrowserMirrors
import io.github.dasomji.impulsemirror.domain.BrowserWindow
import io.github.dasomji.impulsemirror.domain.Browsers
import io.github.dasomji.impulsemirror.domain.ForegroundTracker
import io.github.dasomji.impulsemirror.domain.GateDecision
import io.github.dasomji.impulsemirror.domain.ReassertGuard
import io.github.dasomji.impulsemirror.domain.SiteTracker
import io.github.dasomji.impulsemirror.domain.WebApp
import io.github.dasomji.impulsemirror.domain.WebAppNames
import io.github.dasomji.impulsemirror.domain.Website
import io.github.dasomji.impulsemirror.reflection.ReflectionActivity
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Android's interception seam (docs/adr/0001-interception-mechanism.md). It listens only to window-state
 * changes and reads only their package and class name (and the name of an installed web app, which is its window's
 * title) — never window content — to notice when a tracked app opens,
 * then shows the reflection screen, posts the Minimal notification, or just counts, as the gate decides.
 * It also notes when the screen goes off, which is when a Smart mirror may ask again (ADR 0008).
 * Websites go through the same gate; which one is open comes from [WebsiteAccessibilityService] (ADR 0005).
 */
class MirrorAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var tracker: ForegroundTracker
    private lateinit var shield: Shield
    private val sites = SiteTracker()
    private val webAppNames = WebAppNames()
    private val main = Handler(Looper.getMainLooper())
    private val activities = HashMap<ComponentName, Boolean>()

    /** A browser came up with a window that doesn't say yet whether it is a web app. */
    private var undecided: Runnable? = null

    @Volatile private var tracked: Map<String, TargetEntity> = emptyMap()
    private var domains: List<String> = emptyList()

    /** Keys of the tracked web apps, by browser. */
    private var webApps: Map<String, Set<String>> = emptyMap()
    private var neverIntercept: Set<String> = emptySet()

    /** The web browsers on this phone. */
    private var browsers: Set<String> = emptySet()

    /**
     * Screen off ends what Smart mirrors treat as one sitting (docs/adr/0008-smart-mirror-style.md); unlocking
     * back into the app that was in front is not a new open.
     */
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!::tracker.isInitialized) return
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    container.settings.screenOffAt = Instant.now()
                    tracker.onScreenOff()
                }
                Intent.ACTION_USER_PRESENT -> tracker.onAwake(SystemClock.uptimeMillis())
                Intent.ACTION_SCREEN_ON -> if (!isScreenHidden()) tracker.onAwake(SystemClock.uptimeMillis())
            }
        }
    }
    private var screenOffRegistered = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        tracker = ForegroundTracker(packageName)
        shield = Shield(this)
        Reflections.onReflectionShown = { shield.hide(Shield.SETTLE_MILLIS) }
        refreshTransparentPackages()
        neverIntercept = NeverIntercept.packages(this)
        container.db.targets().observeTracked()
            .onEach { list ->
                tracked = list.associateBy { it.packageName }
                browsers = container.installedApps.browserPackages()
                domains = list.mapNotNull { it.site }
                webApps = list.mapNotNull { it.webApp }.groupBy({ it.browser }, { it.key }).mapValues { it.value.toSet() }
                Websites.wanted = domains.isNotEmpty()
                Websites.needed = list.any { it.needsWebsiteAccess }
            }
            .launchIn(scope)
        browsers = container.installedApps.browserPackages()
        if (!screenOffRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            ContextCompat.registerReceiver(this, screenOff, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            screenOffRegistered = true
        }
        Websites.onPage = ::onPage
        Websites.onHomeTap = { webAppNames.onHomeTap(it, SystemClock.uptimeMillis()) }
        ServiceStatus.connected.value = true
        // Guided setup sent the user to system Settings; take them straight back instead of leaving them there.
        if (container.settings.awaitingAccessibility == javaClass.name) {
            container.settings.awaitingAccessibility = null
            runCatching { startActivity(MainActivity.setupReturnIntent(this)) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || !::tracker.isInitialized) return
        val pkg = event.packageName?.toString()
        val className = event.className?.toString()
        val window = windowOf(pkg, className) { event.text.firstOrNull()?.toString() } ?: return awaitWindowKind(pkg, className)
        if (pkg != null && pkg !in tracker.transparentPackages && pkg != packageName) settleWindowKind()
        onWindow(window.takeIf { it.isNotEmpty() }, className)
    }

    /**
     * What counts as being in front: the package, or what a browser's window stands for ([BrowserMirrors.inFront]).
     * Null when a browser's window gives no clue either way. Only a web app's window has its title read.
     */
    private fun windowOf(pkg: String?, className: String?, title: () -> String?): String? {
        if (pkg == null || pkg !in browsers) return pkg.orEmpty()
        val window = BrowserWindow.of(className) { isActivity(ComponentName(pkg, it)) }
        val named = if (window == BrowserWindow.WebApp && className != null) {
            webAppNames.nameOf(className, title(), container.installedApps.label(pkg), SystemClock.uptimeMillis())?.let { WebApp(pkg, it) }
        } else {
            null
        }
        named?.let { container.settings.rememberWebApp(it.key) }
        val browser = tracked[pkg]
        return BrowserMirrors(
            browser = pkg,
            tracked = browser != null,
            countsWebApps = browser != null && container.settings.countsWebApps(browser.id),
            webApps = webApps[pkg].orEmpty()
        ).inFront(window, tracker.current, named)
    }

    /** The activity usually follows its splash within a few frames; if it never does, treat it as the browser. */
    private fun awaitWindowKind(pkg: String?, className: String?) {
        if (undecided != null) return
        undecided = Runnable {
            undecided = null
            onWindow(pkg, className)
        }.also { main.postDelayed(it, WINDOW_KIND_MILLIS) }
    }

    private fun settleWindowKind() {
        undecided?.let(main::removeCallbacks)
        undecided = null
    }

    private fun isActivity(component: ComponentName): Boolean = activities.getOrPut(component) {
        runCatching { packageManager.getActivityInfo(component, 0) }.isSuccess
    }

    private fun onWindow(pkg: String?, className: String?) {
        // The class name isn't reported for every window, so the app's own "Home is on screen" flag backs it up.
        val ownVisit = className == MainActivity::class.java.name || MainActivity.started
        if (shield.isUp) liftShieldFor(pkg, className)
        val before = tracker.current
        // Waking the phone shows the lock screen, and on some phones the launcher or an always-on display, before
        // the app that was in front comes back. None of that is the user leaving or opening anything.
        val opened = tracker.onWindowChanged(pkg, ownVisit, isScreenHidden(), SystemClock.uptimeMillis()) {
            it in tracked && it !in neverIntercept
        }
        if (tracker.current != before) {
            sites.onForeground(tracker.current)
            if (Browsers.addressBar(tracker.current) != null) Websites.requestRead?.invoke()
        }
        if (opened == null) {
            Reflections.guard.reassert(pkg, System.currentTimeMillis())?.let { reassert(it) }
            return
        }
        open(tracked[opened] ?: return, inFront = opened)
    }

    /** The browser in front shows [host] (from [WebsiteAccessibilityService]). */
    private fun onPage(browser: String, host: String) {
        val page = sites.onPage(browser, host, System.currentTimeMillis()) { Website.match(it, domains) }
        when (page) {
            is SiteTracker.Page.Opened -> {
                val target = tracked[Website.key(page.domain)] ?: return
                // The browser's own mirror asked a moment ago: count the website, but don't ask twice in a row.
                val alreadyAsked = tracked[browser]?.let { container.recorder.askedJustNow(it, Instant.now()) } == true
                open(target, inFront = browser, alreadyAsked = alreadyAsked)
            }
            is SiteTracker.Page.Settling -> main.postDelayed({ Websites.requestRead?.invoke() }, page.millis)
            SiteTracker.Page.Nothing -> Unit
        }
    }

    /** A tracked app or website was just opened; [inFront] is the package on screen. */
    private fun open(target: TargetEntity, inFront: String, alreadyAsked: Boolean = false) {
        if (isLockedOrInCall()) return
        // Decide now, inside the callback: pause, cooldown and style are all in memory or preferences.
        val now = Instant.now()
        val decision = runCatching { container.recorder.decide(target, now, alreadyAsked) }.getOrNull() ?: return
        if (decision == GateDecision.Present) shield.show(inFront)
        scope.launch {
            runCatching { handleOpen(target, inFront, decision, now) }.onFailure { shield.hide() }
        }
    }

    /**
     * The reflection is on screen (let it draw), or the user went somewhere else: the shield comes off. Our other
     * windows — the shield itself reports one — don't count; the reflection also signals directly when it resumes.
     */
    private fun liftShieldFor(pkg: String?, className: String?) {
        when (pkg) {
            packageName -> if (className == ReflectionActivity::class.java.name) shield.hide(Shield.SETTLE_MILLIS)
            shield.covering, null -> Unit
            in tracker.transparentPackages -> Unit
            else -> shield.hide()
        }
    }

    private suspend fun handleOpen(target: TargetEntity, inFront: String, decision: GateDecision, now: Instant) {
        val outcome = container.recorder.record(target, decision, now)
        val reachId = outcome.reachId ?: return shield.hide()
        when (outcome.decision) {
            GateDecision.Present -> {
                Reflections.guard.shown(ReassertGuard.Shown(inFront, target.id, reachId, System.currentTimeMillis()))
                runCatching {
                    startActivity(
                        ReflectionActivity.intent(this, target = target, reachId = reachId)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    )
                }.onFailure { shield.hide() }
            }
            // Nothing reached the user (channel blocked, permission revoked meanwhile): record it as unasked.
            GateDecision.Notify -> if (!ReflectNotification.post(
                    this,
                    target,
                    reachId
                )
            ) {
                container.db.reaches().setIntercepted(reachId, false)
            }
            is GateDecision.Silent -> shield.hide()
        }
    }

    /** Brings the unanswered reflection back over the app that just jumped in front of it; keeps what was typed. */
    private fun reassert(shown: ReassertGuard.Shown) {
        runCatching {
            startActivity(
                ReflectionActivity.intent(this, targetId = shown.targetId, reachId = shown.reachId)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            )
        }
    }

    /** No screen over the lock screen or during a call (plan §3, FireHandler guards); nothing is recorded. */
    private fun isLockedOrInCall(): Boolean {
        val locked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        val mode = getSystemService(AudioManager::class.java)?.mode ?: AudioManager.MODE_NORMAL
        return locked || mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }

    /** The screen is off, or on but still locked. */
    private fun isScreenHidden(): Boolean {
        val asleep = getSystemService(PowerManager::class.java)?.isInteractive == false
        return asleep || getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
    }

    /** Keyboards change per user; their windows must not read as leaving the app. */
    private fun refreshTransparentPackages() {
        val imm = getSystemService(InputMethodManager::class.java)
        val keyboards = imm?.enabledInputMethodList?.map { it.packageName }.orEmpty()
        tracker.transparentPackages = ForegroundTracker.DEFAULT_TRANSPARENT + keyboards
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        ServiceStatus.connected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        Reflections.onReflectionShown = null
        Websites.onPage = null
        Websites.onHomeTap = null
        if (screenOffRegistered) runCatching { unregisterReceiver(screenOff) }
        screenOffRegistered = false
        settleWindowKind()
        if (::shield.isInitialized) shield.hide()
        ServiceStatus.connected.value = false
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        /** Longest wait for a browser window to say whether it is a web app. */
        const val WINDOW_KIND_MILLIS = 400L
    }
}

/** Apps never intercepted even if tracked: home screens, system Settings, the dialer and this app. */
object NeverIntercept {
    fun packages(service: android.content.Context): Set<String> {
        val home = service.container.installedApps.homePackages()
        val dialer = runCatching { service.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()
        return home + setOfNotNull(dialer, "com.android.settings", service.packageName)
    }
}

/** Process-wide state shared between the service and the reflection screen. */
object Reflections {
    val guard = ReassertGuard()

    /** Set by the running service: the reflection is on screen, so its shield can come off. Main thread only. */
    @Volatile var onReflectionShown: (() -> Unit)? = null
}

/** Whether each service is bound right now, for the in-app setup health. */
object ServiceStatus {
    val connected = kotlinx.coroutines.flow.MutableStateFlow(false)
    val websites = kotlinx.coroutines.flow.MutableStateFlow(false)
}
