package io.github.dasomji.impulsemirror.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dasomji.impulsemirror.AppInfo
import io.github.dasomji.impulsemirror.BuildConfig
import io.github.dasomji.impulsemirror.domain.MirrorStyles
import io.github.dasomji.impulsemirror.domain.PausePhrase
import io.github.dasomji.impulsemirror.ui.components.PauseSheet
import io.github.dasomji.impulsemirror.ui.components.SettingsDivider
import io.github.dasomji.impulsemirror.ui.components.SettingsRow
import io.github.dasomji.impulsemirror.ui.components.SettingsSection
import io.github.dasomji.impulsemirror.ui.components.Zzz
import io.github.dasomji.impulsemirror.ui.home.HomeViewModel
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space
import java.time.ZoneId

/** Settings (iOS `SettingsView`) as a full-screen destination with a native top app bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    home: HomeViewModel,
    onBack: () -> Unit,
    onMirrors: () -> Unit,
    onStyles: () -> Unit,
    setupSection: @Composable () -> Unit = {},
    privacySection: @Composable () -> Unit = {}
) {
    val state by home.state.collectAsStateWithLifecycle()
    var pausing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    fun open(url: String) = context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    Scaffold(
        containerColor = Im.colors.surface,
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = ImType.headline) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Im.colors.surface,
                    titleContentColor = Im.colors.textPrimary,
                    navigationIconContentColor = Im.colors.textPrimary
                )
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(horizontal = Dimens.gutter).padding(bottom = Space.xl)
        ) {
            SettingsSection("Mirrors") {
                SettingsRow(
                    "Your mirrors",
                    icon = Icons.Outlined.Apps,
                    subtitle = "Choose which apps and websites to reflect on",
                    onClick = onMirrors
                )
                SettingsDivider()
                SettingsRow(
                    "Mirror styles",
                    icon = Icons.Outlined.Contrast,
                    subtitle = MirrorStyles.summary(state.rows.map { it.target.mirrorStyle }) ?: "How each mirror asks",
                    onClick = onStyles
                )
                SettingsDivider()
                val until = state.globalPauseUntil
                if (until != null) {
                    SettingsRow(
                        "Resume reflections",
                        icon = Icons.Outlined.PlayArrow,
                        subtitle = "Paused ${PausePhrase.describe(until, state.now, ZoneId.systemDefault())}",
                        onClick = { home.resumeAll() }
                    )
                } else {
                    SettingsRow("Pause all reflections", icon = Icons.Outlined.Zzz, onClick = { pausing = true })
                }
            }
            setupSection()
            privacySection()
            SettingsSection(
                "About",
                footer = "Impulse Mirror for Android is an independent port of Impulse Mirror by Christopher Smothers and Ananta Pandey, " +
                    "under the MIT license. Your reflections stay on this phone: the app has no internet access."
            ) {
                SettingsRow("Original Impulse Mirror (iOS & macOS)", icon = Icons.Outlined.Info, onClick = { open(AppInfo.UPSTREAM_URL) })
                SettingsDivider()
                SettingsRow("Source code", icon = Icons.Outlined.Code, subtitle = "Version ${BuildConfig.VERSION_NAME}", onClick = {
                    open(AppInfo.SOURCE_URL)
                })
            }
        }
    }
    if (pausing) {
        PauseSheet(app = null, onDismiss = { pausing = false }) {
            home.pauseAll(it)
            pausing = false
        }
    }
}
