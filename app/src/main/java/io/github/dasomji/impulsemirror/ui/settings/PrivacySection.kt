package io.github.dasomji.impulsemirror.ui.settings

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.export.Exporter
import io.github.dasomji.impulsemirror.lock.AppLock
import io.github.dasomji.impulsemirror.ui.components.SettingsDivider
import io.github.dasomji.impulsemirror.ui.components.SettingsRow
import io.github.dasomji.impulsemirror.ui.components.SettingsSection
import io.github.dasomji.impulsemirror.ui.theme.Im
import kotlinx.coroutines.launch

/** Settings → Privacy: app lock, export, help (iOS SettingsView privacy + support rows). */
@Composable
fun PrivacySection(onHelp: () -> Unit) {
    val context = LocalContext.current
    val settings = context.container.settings
    val available = remember { AppLock.isAvailable(context) }
    var lockOn by remember { mutableStateOf(settings.appLockEnabled && available) }
    var exporting by remember { mutableStateOf(false) }
    var lastExport by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun toggleLock() {
        val activity = context.findActivity() ?: return
        // Ask before turning it on or off, so the lock can't be set by someone who couldn't open it.
        AppLock.prompt(activity, if (lockOn) "Confirm to turn off App Lock." else "Confirm to turn on App Lock.") { ok ->
            if (ok) {
                lockOn = !lockOn
                settings.appLockEnabled = lockOn
                AppLock.unlocked = true
            }
        }
    }

    SettingsSection(
        "Privacy",
        footer =
        "Your mirrors and reflections stay on this phone. Export writes one JSON file in the same format as Impulse Mirror on iPhone; " +
            "you choose where it goes."
    ) {
        SettingsRow(
            "App Lock",
            icon = Icons.Outlined.Lock,
            subtitle = if (available) "Fingerprint, face or screen lock" else "Set a screen lock in Android Settings to use this",
            trailing = {
                Switch(
                    checked = lockOn,
                    onCheckedChange = null,
                    enabled = available,
                    colors = SwitchDefaults.colors(checkedTrackColor = Im.colors.textPrimary, checkedThumbColor = Im.colors.onInk)
                )
            },
            onClick = if (available) ::toggleLock else null
        )
        SettingsDivider()
        SettingsRow(
            "Export reflections",
            icon = Icons.Outlined.FileDownload,
            subtitle = lastExport ?: "Every reach and reflection, as JSON",
            onClick = {
                if (!exporting) {
                    exporting = true
                    scope.launch {
                        runCatching { Exporter(context, context.container).write() }
                            .onSuccess {
                                lastExport = "${it.reaches} reaches, ${it.withWords} with words"
                                context.startActivity(it.share)
                            }
                            .onFailure { lastExport = "Couldn't write the file. Try again." }
                        exporting = false
                    }
                }
            }
        )
        SettingsDivider()
        SettingsRow("Help", icon = Icons.AutoMirrored.Outlined.HelpOutline, onClick = onHelp)
    }
}

private tailrec fun Context.findActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
