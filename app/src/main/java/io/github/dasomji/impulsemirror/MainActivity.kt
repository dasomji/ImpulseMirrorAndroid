package io.github.dasomji.impulsemirror

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.dasomji.impulsemirror.lock.AppLock
import io.github.dasomji.impulsemirror.ui.LockScreen
import io.github.dasomji.impulsemirror.ui.nav.AppNavHost
import io.github.dasomji.impulsemirror.ui.onboarding.OnboardingScreen
import io.github.dasomji.impulsemirror.ui.picker.PickerViewModel
import io.github.dasomji.impulsemirror.ui.theme.ImpulseMirrorTheme

/** FragmentActivity (not ComponentActivity) because BiometricPrompt hosts a fragment. */
class MainActivity : FragmentActivity() {
    private var pendingMirror by mutableStateOf<Long?>(null)
    private var locked by mutableStateOf(false)
    private var authenticating = false

    private val lockActive get() = container.settings.appLockEnabled && AppLock.isAvailable(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pendingMirror = intent.mirrorExtra()
        locked = lockActive && !AppLock.unlocked
        setContent {
            ImpulseMirrorTheme {
                var onboarded by rememberSaveable { mutableStateOf(container.settings.onboardingComplete) }
                when {
                    locked -> LockScreen(onUnlock = ::unlock)
                    !onboarded -> {
                        val picker: PickerViewModel = viewModel { PickerViewModel(container, applicationContext) }
                        OnboardingScreen(container, picker, onFinished = { onboarded = true })
                    }
                    else -> AppNavHost(container, openMirror = pendingMirror, onMirrorOpened = { pendingMirror = null })
                }
            }
        }
    }

    private fun unlock() {
        if (authenticating) return
        authenticating = true
        AppLock.prompt(this, "Your reflections stay private until you unlock.") { ok ->
            authenticating = false
            if (ok) {
                AppLock.unlocked = true
                locked = false
            }
        }
    }

    override fun onStart() {
        super.onStart()
        started = true
        val away = AppLock.leftAt?.let { SystemClock.elapsedRealtime() - it }
        AppLock.leftAt = null
        if (away != null && away > AppLock.GRACE_MILLIS) AppLock.unlocked = false
        locked = lockActive && !AppLock.unlocked
    }

    override fun onStop() {
        super.onStop()
        started = false
        // The device-credential screen covers us while unlocking; that isn't leaving.
        if (!isChangingConfigurations && !authenticating) AppLock.leftAt = SystemClock.elapsedRealtime()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingMirror = intent.mirrorExtra()
    }

    private fun Intent.mirrorExtra(): Long? = getLongExtra(EXTRA_MIRROR, -1).takeIf { it >= 0 }

    companion object {
        const val EXTRA_MIRROR = "mirrorTargetId"

        /** Whether the app itself (not the reflection) is on screen; read by the accessibility service. */
        @Volatile var started = false
            private set

        /** Opens the app on one mirror. */
        fun mirrorIntent(context: Context, targetId: Long): Intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_MIRROR, targetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        /** Brings the app back over system Settings once the service is on, without resetting where the user was. */
        fun setupReturnIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
