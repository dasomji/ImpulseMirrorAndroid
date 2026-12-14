package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The logo mark: a phone outline with its home bar, 11:17, tinted by the caller. Decorative. */
@Composable
fun MirrorMark(color: Color, height: Dp = 14.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = height * (11f / 17f), height = height)) {
        val stroke = size.width * 0.13f
        val inset = stroke / 2
        drawRoundRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(size.width * 0.22f),
            style = Stroke(width = stroke)
        )
        val barY = size.height * 0.84f
        drawLine(
            color,
            Offset(size.width * 0.34f, barY),
            Offset(size.width * 0.66f, barY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
