package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType

/** A tappable answer (iOS `Chip`): outline at rest, sand fill when chosen, no shadow. */
@Composable
fun AnswerChip(label: String, selected: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = Im.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.chip else colors.surface.copy(alpha = 0f),
        contentColor = if (selected) colors.onChip else colors.textPrimary,
        border = BorderStroke(Dimens.outlineWidth, if (selected) colors.outlineOnChip else colors.outline),
        modifier = modifier
            .heightIn(min = Dimens.secondaryHeight)
            .semantics {
                this.selected = selected
                role = Role.Button
            }
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.padding(horizontal = 20.dp).heightIn(min = Dimens.secondaryHeight),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = ImType.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
