package io.github.dasomji.impulsemirror.interception

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Intent
import android.media.AudioManager
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.ForegroundTracker
import io.github.dasomji.impulsemirror.domain.GateDecision
import io.github.dasomji.impulsemirror.reflection.ReflectionActivity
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

    @Volatile private var tracked: Map<String, TargetEntity> = emptyMap()
    private var neverIntercept: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        tracker = ForegroundTracker(packageName)
        refreshTransparentPackages()
        neverIntercept = NeverIntercept.packages(this)
        container.db.targets().observeTracked()
            .onEach { list -> tracked = list.associateBy { it.packageName } }
            .launchIn(scope)
        ServiceStatus.connected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || !::tracker.isInitialized) return
        val pkg = event.packageName?.toString()
        val opened = tracker.onWindowChanged(pkg) { it in tracked && it !in neverIntercept } ?: return
        val target = tracked[opened] ?: return
        if (isLockedOrInCall()) return
        scope.launch { runCatching { handleOpen(target) } }
    }

    private suspend fun handleOpen(target: TargetEntity) {
        val outcome = container.recorder.onForeground(target)
        val reachId = outcome.reachId ?: return
        when (outcome.decision) {
            GateDecision.Present -> startActivity(
                ReflectionActivity.intent(this, targetId = target.id, reachId = reachId)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            )
            GateDecision.Notify -> ReflectNotification.post(this, target, reachId)
            is GateDecision.Silent -> Unit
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

/** Whether the service is bound right now, for the in-app setup health. */
object ServiceStatus {
    val connected = kotlinx.coroutines.flow.MutableStateFlow(false)
}
