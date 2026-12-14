package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im

/** A raised card on the paper ground: soft shadow by day, lighter tone alone by night (iOS `Card`). */
@Composable
fun ImCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    val colors = Im.colors
    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (colors.isDark) {
                    Modifier
                } else {
                    Modifier.shadow(elevation = 6.dp, shape = shape, ambientColor = colors.cardShadow, spotColor = colors.cardShadow)
                }
            )
            .clip(shape)
            .background(colors.surfaceRaised),
        content = content
    )
}

/** The hairline between card rows; [inset] clears an avatar chip. */
@Composable
fun CardDivider(inset: Dp = 0.dp) {
    Box(
        Modifier
            .padding(start = inset)
            .fillMaxWidth()
            .height(1.dp)
            .background(Im.colors.divider)
    )
}
