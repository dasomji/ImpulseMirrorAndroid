package io.github.dasomji.impulsemirror.lock

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Optional lock over the app (iOS `AppLock` + `BiometricLock`): fingerprint, face or the screen lock. The
 * reflection screen itself is never locked; it holds nothing but the question.
 */
object AppLock {
    private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    /**
     * iOS relocks the moment the app is backgrounded. Android leaves the app for the share sheet and for
     * system Settings during setup, so a short grace keeps those round trips from asking again.
     */
    const val GRACE_MILLIS = 10_000L

    /**
     * The unlock lives in process memory, never in saved state: when Android kills the process and later
     * restores the activity, the app asks again.
     */
    @Volatile var unlocked: Boolean = false

    /** When the app last left the screen, for [GRACE_MILLIS]; null while it's in use. */
    @Volatile var leftAt: Long? = null

    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

    fun prompt(activity: FragmentActivity, subtitle: String, onResult: (Boolean) -> Unit) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onResult(true)

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onResult(false)
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Impulse Mirror")
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()
        prompt.authenticate(info)
    }
}
