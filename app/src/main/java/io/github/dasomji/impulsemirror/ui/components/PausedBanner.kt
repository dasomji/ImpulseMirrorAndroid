package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.domain.PausePhrase
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType

/** "Paused until …" with the still-counted note and a resume action (iOS `PausedBanner`). */
@Composable
fun PausedBanner(untilLabel: String, modifier: Modifier = Modifier, app: String? = null, onResume: () -> Unit) {
    val colors = Im.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.chip.copy(alpha = if (colors.isDark) 0.14f else 0.6f), RoundedCornerShape(Dimens.bannerRadius))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
            Text("Paused $untilLabel", style = ImType.label, color = colors.textPrimary)
        }
        Text(
            PausePhrase.stillCountedNote(app),
            style = ImType.caption.copy(fontSize = ImType.caption.fontSize * 1.08f),
            color = colors.textSecondary
        )
        OutlineAction("Resume reflections", icon = Icons.Filled.PlayArrow, onClick = onResume)
    }
}
