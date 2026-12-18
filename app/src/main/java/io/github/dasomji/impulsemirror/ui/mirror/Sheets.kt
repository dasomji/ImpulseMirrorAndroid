package io.github.dasomji.impulsemirror.ui.mirror

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.dasomji.impulsemirror.container
import io.github.dasomji.impulsemirror.domain.MirrorStyle
import io.github.dasomji.impulsemirror.ui.components.DestructiveAction
import io.github.dasomji.impulsemirror.ui.components.MirrorStylePicker
import io.github.dasomji.impulsemirror.ui.components.OutlineAction
import io.github.dasomji.impulsemirror.ui.components.PrimaryAction
import io.github.dasomji.impulsemirror.ui.components.ReflectionGuide
import io.github.dasomji.impulsemirror.ui.components.SecondaryAction
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/**
 * Choose how a mirror asks (iOS `StylePickerView`): a preview of the selected style, the Smart switch and the
 * three choices, and what each does. Nothing changes until Done. [app] names the mirror, or reads "your apps" for all of them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyleSheet(
    app: String,
    current: MirrorStyle,
    notificationsAllowed: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onDismiss: () -> Unit,
    title: String = "Choose a Mirror Style",
    onPick: (MirrorStyle) -> Unit
) {
    var picked by rememberSaveable(current) { mutableStateOf(current) }
    val settings = LocalContext.current.container.settings
    var guiding by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Im.colors.surface,
        contentColor = Im.colors.textPrimary
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.gutter).padding(bottom = Space.xl)
        ) {
            // The first time someone chooses Standard, show how a reflection is answered before closing.
            if (guiding) {
                Text("How a reflection works", style = ImType.headline)
                Text(
                    "Each time you open $app, one question appears first. Answer it however suits you:",
                    style = ImType.body,
                    color = Im.colors.textSecondary,
                    modifier = Modifier.padding(top = Space.xs, bottom = Space.l)
                )
                ReflectionGuide()
                PrimaryAction("Got it", modifier = Modifier.padding(top = Space.xl)) {
                    settings.reflectionGuideSeen = true
                    onPick(picked)
                }
                return@Column
            }
            Text(title, style = ImType.headline)
            Text(
                "You can change it any time.",
                style = ImType.body,
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(top = Space.xs, bottom = Space.l)
            )
            MirrorStylePicker(app = app, picked = picked, onPick = { picked = it })
            val withoutNotifications = picked.withoutNotifications
            if (withoutNotifications != null && !notificationsAllowed) {
                Text(
                    "Notifications are off, so ${picked.label} would be $withoutNotifications. Turn them on in Settings to use it fully.",
                    style = ImType.body,
                    color = Im.colors.textPrimary,
                    modifier = Modifier.padding(top = Space.m)
                )
                OutlineAction("Open Settings", modifier = Modifier.padding(top = Space.s), onClick = onOpenNotificationSettings)
            }
            Text(
                "If pause is enabled, it will override style settings.",
                style = ImType.caption,
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(top = Space.l)
            )
            PrimaryAction("Done", modifier = Modifier.padding(top = Space.l)) {
                if (picked.showsScreen && !settings.reflectionGuideSeen) guiding = true else onPick(picked)
            }
        }
    }
}

/** Confirm removing a mirror (iOS `RemoveMirrorSheet`): tracking stops, history stays. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoveSheet(app: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Im.colors.surface,
        contentColor = Im.colors.textPrimary
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Dimens.gutter).padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Text("Remove the $app mirror?", style = ImType.headline)
            listOf(
                "No more reflections or tracking going forward",
                "Your history will not be deleted",
                "You can turn it back on at any time"
            ).forEach {
                Text("•  $it", style = ImType.body, color = Im.colors.textSecondary)
            }
            DestructiveAction("Remove Mirror", modifier = Modifier.padding(top = Space.m), onClick = onConfirm)
            SecondaryAction("Cancel", onClick = onDismiss)
        }
    }
}
