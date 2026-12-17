package io.github.dasomji.impulsemirror.ui.setup

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.interception.ServiceStatus
import io.github.dasomji.impulsemirror.setup.AccessState
import io.github.dasomji.impulsemirror.setup.Setup
import io.github.dasomji.impulsemirror.setup.SetupHealth
import io.github.dasomji.impulsemirror.ui.components.ImCard
import io.github.dasomji.impulsemirror.ui.components.OutlineAction
import io.github.dasomji.impulsemirror.ui.components.PrimaryAction
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** Live [SetupHealth]: re-read whenever the screen resumes (back from system Settings) or the service binds. */
@Composable
fun rememberSetupHealth(): SetupHealth {
    val context = LocalContext.current
    val connected by ServiceStatus.connected.collectAsState()
    val websites by ServiceStatus.websites.collectAsState()
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    var health by remember { mutableStateOf(Setup.health(context)) }
    LaunchedEffect(tick, connected, websites) { health = Setup.health(context) }
    return health
}

enum class Need(val label: String) { Required("Required"), Recommended("Recommended"), Optional("Optional") }

/** One permission: what it's for, whether it's done, and the one button that fixes it. */
@Composable
fun PermissionCard(
    title: String,
    why: String,
    done: Boolean,
    need: Need,
    modifier: Modifier = Modifier,
    doneLabel: String = "On",
    action: String? = null,
    onAction: () -> Unit = {},
    extra: @Composable () -> Unit = {}
) {
    ImCard(modifier) {
        Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Text(title, style = ImType.label, color = Im.colors.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
                StatusPill(done, if (done) doneLabel else need.label, need)
            }
            Text(why, style = ImType.body, color = Im.colors.textSecondary)
            if (!done) {
                extra()
                if (action != null) {
                    if (need == Need.Required) {
                        PrimaryAction(action, modifier = Modifier.padding(top = Space.xs), onClick = onAction)
                    } else {
                        OutlineAction(action, modifier = Modifier.padding(top = Space.xs), onClick = onAction)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(done: Boolean, label: String, need: Need) {
    val tint = when {
        done -> Im.colors.textPrimary
        need == Need.Required -> Im.colors.destructive
        else -> Im.colors.textSecondary
    }
    Row(
        Modifier.background(Im.colors.chip, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val icon = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, style = ImType.caption, color = tint)
    }
}

/** Numbered instructions, the way someone would explain it over your shoulder. */
@Composable
fun Steps(vararg lines: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEachIndexed { i, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Text(
                    "${i + 1}",
                    style = ImType.caption,
                    color = Im.colors.onChip,
                    modifier = Modifier.background(Im.colors.chip, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)
                )
                Text(line, style = ImType.body, color = Im.colors.textPrimary, modifier = Modifier.weight(1f))
            }
        }
    }
}

const val ACCESS_DISCLOSURE =
    "Impulse Mirror uses Android's Accessibility service for one thing: noticing which app comes to the front, " +
        "so the mirror can appear before the apps you chose. It doesn't read the screen, your messages or what you type, " +
        "and nothing leaves your phone."

const val WEBSITE_DISCLOSURE =
    "Only needed for website mirrors, and for web apps from Firefox. It's a second Accessibility service that works in web browsers. " +
        "It reads the address bar to notice the websites you chose: never the page or what you type there. " +
        "If you have Firefox, it also notices which home screen icon you tap, to recognise Firefox's web apps. " +
        "What it reads never leaves your phone."

/** The required step, with the guided walkthrough and the Android 13+ "Restricted setting" detour when it applies. */
@Composable
fun AccessibilityCard(health: SetupHealth, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val restricted = remember { Setup.mayBeRestricted(context) }
    val running = health.access == AccessState.EnabledNotRunning
    PermissionCard(
        title = "Accessibility access",
        why = if (running) {
            "Accessibility is switched on, but Android stopped the service. Turn “Impulse Mirror” off and on again to restart it."
        } else {
            ACCESS_DISCLOSURE
        },
        done = health.access == AccessState.Working,
        need = Need.Required,
        modifier = modifier,
        doneLabel = "Working",
        action = if (running) "Restart in Settings" else "Open Accessibility settings",
        onAction = {
            context.container.settings.awaitingAccessibility = Setup.component(context).className
            Setup.openAccessibility(context)
        }
    ) {
        Steps(
            "Tap the button below.",
            "Find “Impulse Mirror”. It's often under “Downloaded apps” or “Installed apps”.",
            "Turn on “Use Impulse Mirror” and tap Allow. Android warns about “full control” for every accessibility app; " +
                "this one only notices which app is in front.",
            "You'll come straight back here.",
            modifier = Modifier.padding(vertical = Space.xs)
        )
        if (restricted) RestrictedHelp()
    }
}

/** Website mirrors' own switch: a second service, so the main one can stay blind to what's on screen (ADR 0005). */
@Composable
fun WebsitesCard(health: SetupHealth, need: Need, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val restricted = remember { Setup.mayBeRestricted(context) }
    val running = health.websites == AccessState.EnabledNotRunning
    PermissionCard(
        title = "Website access",
        why = if (running) {
            "Website access is switched on, but Android stopped it. Turn “Impulse Mirror websites” off and on again to restart it."
        } else {
            WEBSITE_DISCLOSURE
        },
        done = health.websites == AccessState.Working,
        need = need,
        modifier = modifier,
        doneLabel = "Working",
        action = if (running) "Restart in Settings" else "Open Accessibility settings",
        onAction = {
            context.container.settings.awaitingAccessibility = Setup.websiteComponent(context).className
            Setup.openAccessibility(context, Setup.websiteComponent(context))
        }
    ) {
        Steps(
            "Tap the button below.",
            "Find “Impulse Mirror websites”, next to “Impulse Mirror”.",
            "Turn it on and tap Allow. You'll come straight back here.",
            modifier = Modifier.padding(vertical = Space.xs)
        )
        if (restricted && !health.ready) RestrictedHelp()
    }
}

/** The Android 13+ detour for apps installed from a file. */
@Composable
private fun RestrictedHelp() {
    val context = LocalContext.current
    var showRestricted by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().background(Im.colors.chip.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        Text(
            "Switch greyed out, or a “Restricted setting” message?",
            style = ImType.label,
            color = Im.colors.textPrimary
        )
        if (!showRestricted) {
            Text(
                "Android does this for apps installed outside an app store. It takes three taps to allow.",
                style = ImType.caption,
                color = Im.colors.textSecondary
            )
            OutlineAction("Show me how") { showRestricted = true }
        } else {
            Steps(
                "Open App info below.",
                "Tap ⋮ in the top right corner, then “Allow restricted settings”, and confirm.",
                "Come back and tap “Open Accessibility settings” again."
            )
            OutlineAction("Open App info") { Setup.openAppInfo(context) }
        }
    }
}

@Composable
fun NotificationsCard(health: SetupHealth, need: Need, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked = true }
    PermissionCard(
        title = "Notifications",
        why = "Used by the Minimal and Smart mirror styles: a quiet notification you can answer without leaving the app. " +
            "The other styles don't need it.",
        done = health.notifications,
        need = need,
        modifier = modifier,
        action = "Allow notifications",
        onAction = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !asked) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                Setup.openNotificationSettings(context)
            }
        }
    )
}

@Composable
fun BatteryCard(health: SetupHealth, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    PermissionCard(
        title = "Battery: Unrestricted",
        why = "Some phones stop background services to save battery, and the mirror goes quiet without telling you. " +
            "Impulse Mirror only wakes when you switch apps, so this costs next to nothing.",
        done = health.battery,
        need = Need.Recommended,
        modifier = modifier,
        doneLabel = "Unrestricted",
        action = "Allow in background",
        onAction = { Setup.requestBatteryExemption(context) }
    ) {
        if (Setup.aggressiveOem()) {
            Text(
                "Your phone's maker adds its own battery rules. dontkillmyapp.com has the extra steps for this model.",
                style = ImType.caption,
                color = Im.colors.textSecondary
            )
            OutlineAction("Open dontkillmyapp.com") {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Setup.DONT_KILL_MY_APP)))
            }
        }
    }
}

@Composable
fun MicrophoneCard(health: SetupHealth, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked = true }
    PermissionCard(
        title = "Microphone",
        why = "Lets you speak a reflection instead of typing it. Speech is turned into text on this phone where Android supports it.",
        done = health.microphone,
        need = Need.Optional,
        modifier = modifier,
        doneLabel = "Allowed",
        action = "Allow microphone",
        onAction = { if (!asked) launcher.launch(Manifest.permission.RECORD_AUDIO) else Setup.openAppInfo(context) }
    )
}

/** Shown on Home and the mirror screen once onboarding is done but reflections can't happen. */
@Composable
fun SetupBanner(health: SetupHealth, onFix: () -> Unit, modifier: Modifier = Modifier) {
    if (health.ready) return
    val text = when (health.access) {
        AccessState.EnabledNotRunning ->
            "Android stopped Impulse Mirror's service, so the mirror can't appear. It takes a moment to restart."
        else -> "Accessibility access is off, so the mirror can't appear before your apps."
    }
    Column(
        modifier
            .fillMaxWidth()
            .background(Im.colors.chip.copy(alpha = if (Im.colors.isDark) 0.14f else 0.6f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Reflections are off", style = ImType.label, color = Im.colors.textPrimary)
        Text(text, style = ImType.body, color = Im.colors.textSecondary)
        OutlineAction("Fix it", onClick = onFix)
    }
}

/** On a website's mirror: the main service works, but website access is off. */
@Composable
fun WebsiteBanner(health: SetupHealth, modifier: Modifier = Modifier) {
    if (!health.ready || health.websites == AccessState.Working) return
    WebsitesCard(health, Need.Required, modifier)
}
