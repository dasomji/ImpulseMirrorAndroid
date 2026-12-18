package io.github.dasomji.impulsemirror.ui.mirror

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dasomji.impulsemirror.domain.MirrorStats
import io.github.dasomji.impulsemirror.domain.PausePhrase
import io.github.dasomji.impulsemirror.interception.ReflectNotification
import io.github.dasomji.impulsemirror.ui.components.CardDivider
import io.github.dasomji.impulsemirror.ui.components.DailyBars
import io.github.dasomji.impulsemirror.ui.components.DestructiveAction
import io.github.dasomji.impulsemirror.ui.components.DotPlot
import io.github.dasomji.impulsemirror.ui.components.HourLine
import io.github.dasomji.impulsemirror.ui.components.ImCard
import io.github.dasomji.impulsemirror.ui.components.PauseSheet
import io.github.dasomji.impulsemirror.ui.components.PausedBanner
import io.github.dasomji.impulsemirror.ui.components.PrimaryAction
import io.github.dasomji.impulsemirror.ui.components.SectionLabel
import io.github.dasomji.impulsemirror.ui.components.SettingsDivider
import io.github.dasomji.impulsemirror.ui.components.SettingsRow
import io.github.dasomji.impulsemirror.ui.components.StatHeadline
import io.github.dasomji.impulsemirror.ui.components.Zzz
import io.github.dasomji.impulsemirror.ui.components.relativeTime
import io.github.dasomji.impulsemirror.ui.setup.WebsiteBanner
import io.github.dasomji.impulsemirror.ui.setup.rememberSetupHealth
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space
import java.time.ZoneId

/** One app's mirror (iOS `MirrorView`). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MirrorScreen(
    vm: MirrorViewModel,
    onBack: () -> Unit,
    onJournal: () -> Unit,
    onWrite: () -> Unit,
    banner: @Composable () -> Unit = {}
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val target = state.target ?: return
    val app = target.displayName
    var pausing by remember { mutableStateOf(false) }
    var styling by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val notificationsAllowed = ReflectNotification.canPost(context)

    Scaffold(
        containerColor = Im.colors.surface,
        topBar = {
            TopAppBar(
                title = { Text("$app Mirror", style = ImType.headline, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (state.pausedUntil == null) {
                        IconButton(onClick = {
                            pausing = true
                        }) { Icon(Icons.Outlined.Zzz, contentDescription = "Pause $app reflections") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Im.colors.surface,
                    titleContentColor = Im.colors.textPrimary,
                    navigationIconContentColor = Im.colors.textPrimary,
                    actionIconContentColor = Im.colors.textPrimary
                )
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).verticalScroll(rememberScrollState()).padding(horizontal = Dimens.gutter).padding(bottom = Space.l)
        ) {
            banner()
            if (target.needsWebsiteAccess) WebsiteBanner(rememberSetupHealth(), Modifier.padding(top = Space.s, bottom = Space.m))
            state.pausedUntil?.let {
                PausedBanner(
                    PausePhrase.describe(it, state.now, ZoneId.systemDefault()),
                    app = app,
                    modifier = Modifier.padding(top = Space.s)
                ) {
                    vm.resume()
                }
            }
            StatHeadline(MirrorStats.todayHeadline(app, state.todayCount), modifier = Modifier.padding(top = Space.s))
            if (state.todayCount > 0) DotPlot(state.todayHourly, modifier = Modifier.padding(top = Space.l))

            if (state.hasReaches) {
                SectionLabel("How often you reach for $app each day", strong = true, modifier = Modifier.padding(top = Space.xl))
                ImCard(Modifier.padding(top = 12.dp)) {
                    Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        DailyBars(
                            state.daily,
                            highlightFrom = state.daily.size - state.thisWeekFrom,
                            modifier = Modifier.semantics { contentDescription = state.trendNote }
                        )
                        Text(state.trendNote, style = ImType.caption, color = Im.colors.textSecondary)
                        state.unobservedNote?.let { Text(it, style = ImType.caption, color = Im.colors.textSecondary) }
                    }
                }
                SectionLabel("When you reach for $app", strong = true, modifier = Modifier.padding(top = Space.xl))
                ImCard(Modifier.padding(top = 12.dp)) {
                    Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        HourLine(state.hourly, modifier = Modifier.semantics { contentDescription = state.peakNote ?: "No reaches yet." })
                        state.peakNote?.let { Text(it, style = ImType.caption, color = Im.colors.textSecondary) }
                    }
                }
            }

            if (state.recentWords.isNotEmpty()) {
                SectionLabel("Why you reach for $app", strong = true, modifier = Modifier.padding(top = Space.xl))
                ImCard(Modifier.padding(top = 12.dp)) {
                    state.recentWords.forEach { reach ->
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = Space.m, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(Space.xs)
                        ) {
                            Text(
                                "“${reach.reflection}”",
                                style = ImType.body,
                                color = Im.colors.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(relativeTime(reach.atMillis), style = ImType.caption, color = Im.colors.textSecondary)
                        }
                        CardDivider()
                    }
                    Text(
                        "See all entries for $app",
                        style = ImType.body,
                        color = Im.colors.textPrimary,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onJournal).padding(horizontal = Space.m, vertical = 14.dp)
                    )
                }
            }

            SectionLabel("This mirror", strong = true, modifier = Modifier.padding(top = Space.xl))
            ImCard(Modifier.padding(top = 12.dp)) {
                SettingsRow(
                    "Mirror style",
                    icon = Icons.Outlined.Contrast,
                    trailing = { Text(target.mirrorStyle.label, style = ImType.body, color = Im.colors.textSecondary) },
                    onClick = { styling = true }
                )
                state.skipsWebApps?.let { skips ->
                    SettingsDivider()
                    SettingsRow(
                        "Skip web apps",
                        icon = Icons.Outlined.InstallMobile,
                        subtitle = "Sites you installed on your home screen open without asking or counting",
                        modifier = Modifier.toggleable(value = skips, role = Role.Switch, onValueChange = vm::setSkipsWebApps),
                        trailing = {
                            Switch(
                                checked = skips,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = Im.colors.textPrimary,
                                    checkedThumbColor = Im.colors.onInk
                                )
                            )
                        }
                    )
                }
            }
            val withoutNotifications = target.mirrorStyle.withoutNotifications
            if (withoutNotifications != null && !notificationsAllowed) {
                Text(
                    "Notifications are off, so this one is $withoutNotifications.",
                    style = ImType.caption,
                    color = Im.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = Space.xs).padding(top = Space.s)
                )
            }
            PrimaryAction(
                "Write a Reflection",
                icon = Icons.Outlined.EditNote,
                modifier = Modifier.padding(top = Space.xl),
                onClick = onWrite
            )
            DestructiveAction("Remove Mirror", modifier = Modifier.padding(top = Space.m)) { removing = true }
        }
    }

    if (pausing) {
        PauseSheet(app = app, onDismiss = { pausing = false }) {
            vm.pause(it)
            pausing = false
        }
    }
    if (styling) {
        StyleSheet(
            app = app,
            current = target.mirrorStyle,
            notificationsAllowed = notificationsAllowed,
            onOpenNotificationSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            },
            onDismiss = { styling = false }
        ) {
            vm.setStyle(it)
            styling = false
        }
    }
    if (removing) {
        RemoveSheet(app = app, onDismiss = { removing = false }) {
            removing = false
            vm.remove(onBack)
        }
    }
}
