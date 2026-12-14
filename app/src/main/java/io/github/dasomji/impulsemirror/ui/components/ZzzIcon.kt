package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The pause glyph: three Z's rising from large to small, as iOS shows for "Pause reflections".
 * Drawn here (Apple's symbol isn't ours to ship) so pausing never reads as a dark-mode moon.
 */
val Icons.Outlined.Zzz: ImageVector by lazy {
    ImageVector.Builder(name = "Outlined.Zzz", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            zee(left = 2.5f, top = 12.5f, size = 8f, stroke = 2f)
            zee(left = 12f, top = 7.5f, size = 5.5f, stroke = 1.8f)
            zee(left = 18.5f, top = 3f, size = 3.5f, stroke = 1.6f)
        }
        .build()
}

private fun ImageVector.Builder.zee(left: Float, top: Float, size: Float, stroke: Float) {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = stroke,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(left, top)
        lineTo(left + size, top)
        lineTo(left, top + size)
        lineTo(left + size, top + size)
    }
}
