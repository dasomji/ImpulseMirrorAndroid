package io.github.dasomji.impulsemirror.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ErrorOutline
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.data.TargetEntity
import io.github.dasomji.impulsemirror.domain.MirrorStyle
import io.github.dasomji.impulsemirror.interception.ReflectNotification
import io.github.dasomji.impulsemirror.ui.components.AppRow
import io.github.dasomji.impulsemirror.ui.components.CardDivider
import io.github.dasomji.impulsemirror.ui.components.ImCard
import io.github.dasomji.impulsemirror.ui.components.OutlineAction
import io.github.dasomji.impulsemirror.ui.components.SettingsRow
import io.github.dasomji.impulsemirror.ui.mirror.StyleSheet
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space
import kotlinx.coroutines.launch

/**
 * Settings → Mirror styles (iOS `MirrorStylesView`): each mirror with the way it asks, a row to set all of
 * them at once, and a warning where Minimal or Smart lose their notification because notifications are off.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MirrorStylesScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val targets by remember { container.db.targets().observeTracked() }.collectAsStateWithLifecycle(emptyList())
    var notificationsAllowed by remember { mutableStateOf(ReflectNotification.canPost(context)) }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = ReflectNotification.canPost(context)
        onPauseOrDispose {}
    }
    var editing by remember { mutableStateOf<Editing?>(null) }
    val styles = targets.map { it.mirrorStyle }
    val muted = if (notificationsAllowed) emptyList() else styles.distinct().filter { it.usesNotifications }.sortedDescending()
    fun openNotificationSettings() = context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    )

    Scaffold(
        containerColor = Im.colors.surface,
        topBar = {
            TopAppBar(
                title = { Text("Mirror styles", style = ImType.headline) },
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
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.gutter).padding(bottom = Space.xl)
        ) {
            Text(
                "How each mirror asks when you open the app.",
                style = ImType.body,
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(top = Space.s, bottom = Space.m)
            )
            if (targets.isEmpty()) {
                Text("Add a mirror first, then choose how it asks.", style = ImType.body, color = Im.colors.textSecondary)
                return@Column
            }
            ImCard {
                if (targets.size > 1) {
                    SettingsRow(
                        "All mirrors",
                        icon = Icons.Outlined.Apps,
                        trailing = {
                            Text(
                                styles.distinct().singleOrNull()?.label ?: "Mixed",
                                style = ImType.body,
                                color = Im.colors.textSecondary
                            )
                        },
                        onClick = { editing = Editing.All(styles.distinct().singleOrNull() ?: MirrorStyle.Default) }
                    )
                    CardDivider(inset = Dimens.rowDividerInset)
                }
                targets.forEachIndexed { i, target ->
                    if (i > 0) CardDivider(inset = Dimens.rowDividerInset)
                    val rowMuted = !notificationsAllowed && target.mirrorStyle.usesNotifications
                    AppRow(
                        name = target.displayName,
                        icon = remember(target.packageName) { container.iconFor(target.packageName) },
                        detail = target.mirrorStyle.label,
                        trailing = if (rowMuted) {
                            {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = "Notifications are off",
                                    tint = Im.colors.destructive,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            null
                        },
                        onClick = { editing = Editing.One(target) }
                    )
                }
            }
            Text(
                "If pause is enabled, it will override style settings.",
                style = ImType.caption,
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(top = Space.s, start = Space.xs)
            )
            if (muted.isNotEmpty()) {
                Text(
                    "Notifications are off, so " +
                        muted.joinToString(" and ") { "${it.label} mirrors are ${it.withoutNotifications}" } + ".",
                    style = ImType.body,
                    color = Im.colors.textPrimary,
                    modifier = Modifier.padding(top = Space.l)
                )
                OutlineAction("Open Settings", modifier = Modifier.padding(top = Space.s)) { openNotificationSettings() }
            }
        }
    }

    editing?.let { edit ->
        StyleSheet(
            app = (edit as? Editing.One)?.target?.displayName ?: "your apps",
            title = if (edit is Editing.All) "Style for all mirrors" else "Choose a Mirror Style",
            current = edit.current,
            notificationsAllowed = notificationsAllowed,
            onOpenNotificationSettings = ::openNotificationSettings,
            onDismiss = { editing = null }
        ) { style ->
            editing = null
            scope.launch {
                val dao = container.db.targets()
                val chosen = (edit as? Editing.One)?.let { listOf(it.target) } ?: targets
                chosen.forEach { dao.update(it.copy(style = style.raw)) }
            }
        }
    }
}

private sealed interface Editing {
    val current: MirrorStyle

    data class One(val target: TargetEntity) : Editing {
        override val current get() = target.mirrorStyle
    }

    data class All(override val current: MirrorStyle) : Editing
}
