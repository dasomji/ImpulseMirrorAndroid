package io.github.dasomji.impulsemirror.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.ui.components.MirrorMark
import io.github.dasomji.impulsemirror.ui.components.PrimaryAction
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** Covers the app while it's locked; asks once on arrival, then waits for a tap. */
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    Column(
        Modifier.fillMaxSize().background(Im.colors.surface).navigationBarsPadding().padding(Dimens.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MirrorMark(Im.colors.textPrimary, height = 32.dp)
        Text("Impulse Mirror is locked", style = ImType.headline, color = Im.colors.textPrimary, modifier = Modifier.padding(top = Space.l))
        Text(
            "Your reflections stay private until you unlock.",
            style = ImType.body,
            color = Im.colors.textSecondary,
            modifier = Modifier.padding(top = Space.s, bottom = Space.xl)
        )
        PrimaryAction("Unlock", icon = Icons.Outlined.Lock, onClick = onUnlock)
    }
}
