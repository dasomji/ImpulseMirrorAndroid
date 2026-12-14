package io.github.dasomji.impulsemirror.ui.mirror

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.domain.MirrorStyle
import io.github.dasomji.impulsemirror.ui.components.CardDivider
import io.github.dasomji.impulsemirror.ui.components.DestructiveAction
import io.github.dasomji.impulsemirror.ui.components.ImCard
import io.github.dasomji.impulsemirror.ui.components.OutlineAction
import io.github.dasomji.impulsemirror.ui.components.SecondaryAction
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** Choose how this mirror asks (iOS `StylePickerView`). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyleSheet(
    app: String,
    current: MirrorStyle,
    notificationsAllowed: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onDismiss: () -> Unit,
    onPick: (MirrorStyle) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Im.colors.surface,
        contentColor = Im.colors.textPrimary
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Dimens.gutter).padding(bottom = Space.xl)) {
            Text("Choose a Mirror Style", style = ImType.headline)
            Text(
                "You can change it any time.",
                style = ImType.body,
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(top = Space.xs, bottom = Space.m)
            )
            ImCard {
                MirrorStyle.entries.forEachIndexed { i, style ->
                    if (i > 0) CardDivider(inset = Space.m)
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = style == current, role = Role.RadioButton) {
                            onPick(style)
                        }.padding(Space.m),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.m)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(style.label, style = ImType.label, color = Im.colors.textPrimary)
                            Text(
                                style.blurb(app),
                                style = ImType.caption.copy(fontSize = ImType.caption.fontSize * 1.08f),
                                color = Im.colors.textSecondary
                            )
                        }
                        if (style == current) Icon(Icons.Outlined.Check, contentDescription = "Selected", modifier = Modifier.size(22.dp))
                    }
                }
            }
            Text(
                "If pause is enabled, it will override style settings.",
                style = ImType.caption,
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(top = Space.s, start = Space.xs)
            )
            if (!notificationsAllowed) {
                Text(
                    "Notifications are off. Turn them on in Settings to use ${MirrorStyle.Notification.label}.",
                    style = ImType.caption,
                    color = Im.colors.textSecondary,
                    modifier = Modifier.padding(top = Space.m, start = Space.xs)
                )
                OutlineAction("Open Settings", modifier = Modifier.padding(top = Space.s), onClick = onOpenNotificationSettings)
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
