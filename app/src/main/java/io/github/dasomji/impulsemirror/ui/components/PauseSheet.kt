package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.dasomji.impulsemirror.domain.PausePhrase
import io.github.dasomji.impulsemirror.domain.PausePreset
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** Pause all reflections, or one app's (iOS `PauseOptionsSheet`), as a Material bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PauseSheet(app: String?, onDismiss: () -> Unit, onPick: (PausePreset) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Im.colors.surface,
        contentColor = Im.colors.textPrimary
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Dimens.gutter).padding(bottom = Space.xl)) {
            Text(PausePhrase.sheetTitle(app), style = ImType.headline, color = Im.colors.textPrimary)
            Text(
                PausePhrase.stillCountedNote(app),
                style = ImType.body.copy(fontSize = ImType.label.fontSize),
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(top = Space.s, bottom = Space.m)
            )
            ImCard {
                PausePreset.entries.forEachIndexed { i, preset ->
                    if (i > 0) CardDivider(inset = Space.m)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onPick(preset) }
                            .heightIn(min = Dimens.rowHeight)
                            .padding(horizontal = Space.m),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(preset.label, style = ImType.body, color = Im.colors.textPrimary)
                    }
                }
            }
        }
    }
}
