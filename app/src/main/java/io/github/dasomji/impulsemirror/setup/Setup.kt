package io.github.dasomji.impulsemirror.setup

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.dasomji.impulsemirror.interception.MirrorAccessibilityService
import io.github.dasomji.impulsemirror.interception.ServiceStatus

/** The accessibility service's state, as far as the app can tell. */
enum class AccessState {
    /** Switched on and bound: reflections work. */
    Working,

    /** Switched on in Settings but not bound, e.g. after a force stop or an OEM kill. */
    EnabledNotRunning,

    /** Switched off. */
    Off
}

/** A snapshot of everything Impulse Mirror needs from Android. Only [access] is required. */
data class SetupHealth(
    val access: AccessState,
    val notifications: Boolean,
    val battery: Boolean,
    val microphone: Boolean
) {
    val ready get() = access == AccessState.Working

    /** Optional items still worth a look, for the Settings badge. */
    val suggestions get() = listOf(notifications, battery).count { !it }
}

/**
 * Reads and opens the system settings the app depends on (ADR 0001). Every deep link falls back to a
 * broader screen when an OEM build doesn't have the precise one.
 */
object Setup {
    fun component(context: Context) = ComponentName(context, MirrorAccessibilityService::class.java)

    fun health(context: Context): SetupHealth = SetupHealth(
        access = accessState(context),
        notifications = NotificationManagerCompat.from(context).areNotificationsEnabled(),
        battery = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName),
        microphone = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    )

    fun accessState(context: Context): AccessState {
        val enabled = isServiceEnabled(context)
        return when {
            enabled && ServiceStatus.connected.value -> AccessState.Working
            enabled -> AccessState.EnabledNotRunning
            else -> AccessState.Off
        }
    }

    private fun isServiceEnabled(context: Context): Boolean {
        val list = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = component(context)
        return list.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    /**
     * Android 13+ blocks accessibility for apps installed from a file ("Restricted setting") until the user
     * allows it in App info. Store installs aren't affected, so the extra step is only shown when it applies.
     */
    fun mayBeRestricted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val source = runCatching { context.packageManager.getInstallSourceInfo(context.packageName).packageSource }.getOrNull()
        return source != PackageInstaller.PACKAGE_SOURCE_STORE
    }

    /** Opens this service's own page where the OEM supports it, else the Accessibility list with our row highlighted. */
    fun openAccessibility(context: Context) {
        val flat = component(context).flattenToString()
        val details = Intent(ACTION_ACCESSIBILITY_DETAILS).putExtra(Intent.EXTRA_COMPONENT_NAME, flat)
        val list = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .putExtra(EXTRA_FRAGMENT_ARG_KEY, flat)
            .putExtra(EXTRA_SHOW_FRAGMENT_ARGS, android.os.Bundle().apply { putString(EXTRA_FRAGMENT_ARG_KEY, flat) })
        context.startFirst(details, list)
    }

    fun openAppInfo(context: Context) = context.startFirst(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )

    fun openNotificationSettings(context: Context) = context.startFirst(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )

    /** The one-tap system dialog; falls back to the full battery optimisation list. */
    @android.annotation.SuppressLint("BatteryLife")
    fun requestBatteryExemption(context: Context) = context.startFirst(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.fromParts("package", context.packageName, null)),
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    )

    /** Manufacturers known to stop background services beyond stock Android's rules. */
    fun aggressiveOem(): Boolean =
        Build.MANUFACTURER.lowercase() in
            setOf("xiaomi", "huawei", "honor", "oppo", "vivo", "realme", "oneplus", "samsung", "meizu", "asus")

    const val DONT_KILL_MY_APP = "https://dontkillmyapp.com/"

    /**
     * Starts the first intent that resolves. From an Activity the system screen joins our task, so Back (or the
     * battery dialog's Allow) returns to the guide instead of stranding the user in the Settings app.
     */
    private fun Context.startFirst(vararg intents: Intent) {
        val fromActivity = findActivity() != null
        for (i in intents) {
            try {
                startActivity(if (fromActivity) i else i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
    }

    private tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
        is android.app.Activity -> this
        is android.content.ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private const val ACTION_ACCESSIBILITY_DETAILS = "android.settings.ACCESSIBILITY_DETAILS_SETTINGS"
    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"
}
