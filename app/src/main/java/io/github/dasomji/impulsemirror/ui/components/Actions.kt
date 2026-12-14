package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** The bottom action column of a full-screen flow (iOS `ActionStack`). */
@Composable
fun ActionStack(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Dimens.gutter).padding(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(Space.m),
        content = content
    )
}

/** The ink capsule: one primary action per screen. */
@Composable
fun PrimaryAction(title: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(Dimens.primaryHeight),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Im.colors.textPrimary,
            contentColor = Im.colors.onInk,
            disabledContainerColor = Im.colors.textPrimary.copy(alpha = 0.3f),
            disabledContentColor = Im.colors.onInk
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Space.s))
        }
        Text(title, style = ImType.action)
    }
}

/** A quiet text action under the primary one. */
@Composable
fun SecondaryAction(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.secondaryHeight),
        colors = ButtonDefaults.textButtonColors(contentColor = Im.colors.textSecondary)
    ) {
        Text(title, style = ImType.body)
    }
}

@Composable
fun DestructiveAction(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.secondaryHeight),
        colors = ButtonDefaults.textButtonColors(contentColor = Im.colors.destructive)
    ) {
        Text(title, style = ImType.body)
    }
}

/** An outlined capsule for secondary choices on a card or banner. */
@Composable
fun OutlineAction(title: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = Dimens.secondaryHeight),
        shape = CircleShape,
        border = BorderStroke(Dimens.outlineWidth, Im.colors.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Im.colors.textPrimary)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Space.s))
            }
            Text(title, style = ImType.action)
        }
    }
}
