package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** The ways to answer a reflection, with the same icons the reflection screen uses. */
@Composable
fun ReflectionGuide(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.l)) {
        GuideRow(
            Icons.Outlined.Mic,
            "Say it",
            "Tap the big round button and say why you're opening the app. Tap it again when you're done."
        )
        GuideRow(
            Icons.AutoMirrored.Outlined.Chat,
            "Quick Reflect",
            "Not in the mood for words? The speech-bubble button asks a few short questions you answer with a tap."
        )
        GuideRow(
            Icons.Outlined.Keyboard,
            "Type it",
            "The keyboard button, or a tap anywhere on the empty space, lets you write instead."
        )
        GuideRow(
            Icons.AutoMirrored.Outlined.ArrowForward,
            "Or skip",
            "Skip & Open always lets you through. The visit still counts in your mirror."
        )
    }
}

@Composable
private fun GuideRow(icon: ImageVector, title: String, body: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Box(Modifier.size(48.dp).background(Im.colors.chip, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Im.colors.onChip, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = ImType.label, color = Im.colors.textPrimary)
            Text(body, style = ImType.body, color = Im.colors.textSecondary)
        }
    }
}
