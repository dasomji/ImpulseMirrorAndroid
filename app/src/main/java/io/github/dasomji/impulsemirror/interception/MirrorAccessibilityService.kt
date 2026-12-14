package io.github.dasomji.impulsemirror.interception

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Intent
import android.media.AudioManager
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import io.github.dasomji.impulsemirror.MainActivity
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.ForegroundTracker
import io.github.dasomji.impulsemirror.domain.GateDecision
import io.github.dasomji.impulsemirror.domain.ReassertGuard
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
 * changes and reads only their package name — never window content — to notice when a tracked app opens,
 * then shows the reflection screen, posts the Minimal notification, or just counts, as the gate decides.
 */
class MirrorAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var tracker: ForegroundTracker
    private lateinit var shield: Shield

    @Volatile private var tracked: Map<String, TargetEntity> = emptyMap()
    private var neverIntercept: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        tracker = ForegroundTracker(packageName)
        shield = Shield(this)
        Reflections.onReflectionShown = { shield.hide(Shield.SETTLE_MILLIS) }
        refreshTransparentPackages()
        neverIntercept = NeverIntercept.packages(this)
        container.db.targets().observeTracked()
            .onEach { list -> tracked = list.associateBy { it.packageName } }
            .launchIn(scope)
        ServiceStatus.connected.value = true
        // Guided setup sent the user to system Settings; take them straight back instead of leaving them there.
        if (container.settings.awaitingAccessibility) {
            container.settings.awaitingAccessibility = false
            runCatching { startActivity(MainActivity.setupReturnIntent(this)) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || !::tracker.isInitialized) return
        val pkg = event.packageName?.toString()
        // The class name isn't reported for every window, so the app's own "Home is on screen" flag backs it up.
        val ownVisit = event.className?.toString() == MainActivity::class.java.name || MainActivity.started
        if (shield.isUp) liftShieldFor(pkg, event.className?.toString())
        val opened = tracker.onWindowChanged(pkg, ownVisit) { it in tracked && it !in neverIntercept }
        if (opened == null) {
            Reflections.guard.reassert(pkg, System.currentTimeMillis())?.let { reassert(it) }
            return
        }
        val target = tracked[opened] ?: return
        if (isLockedOrInCall()) return
        // Decide now, inside the callback: pause, cooldown and style are all in memory or preferences.
        val now = Instant.now()
        val decision = runCatching { container.recorder.decide(target, now) }.getOrNull() ?: return
        if (decision == GateDecision.Present) shield.show(target.packageName)
        scope.launch {
            runCatching { handleOpen(target, decision, now) }.onFailure { shield.hide() }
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

    private suspend fun handleOpen(target: TargetEntity, decision: GateDecision, now: Instant) {
        val outcome = container.recorder.record(target, decision, now)
        val reachId = outcome.reachId ?: return shield.hide()
        when (outcome.decision) {
            GateDecision.Present -> {
                Reflections.guard.shown(ReassertGuard.Shown(target.packageName, target.id, reachId, System.currentTimeMillis()))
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
        if (::shield.isInitialized) shield.hide()
        ServiceStatus.connected.value = false
        scope.cancel()
        super.onDestroy()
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

/** Whether the service is bound right now, for the in-app setup health. */
object ServiceStatus {
    val connected = kotlinx.coroutines.flow.MutableStateFlow(false)
}
