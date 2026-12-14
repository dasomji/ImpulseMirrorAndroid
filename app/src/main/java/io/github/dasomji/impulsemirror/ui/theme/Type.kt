package io.github.dasomji.impulsemirror.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The iOS type scale (amDisplay, amHeadline, amBody, amAction, amLabel, amCaption) at the iOS default
 * Dynamic Type sizes, in sp so Android font scaling applies. iOS uses SF Rounded; Android has no
 * system rounded face, so the platform sans (Roboto / Google Sans) stands in — see docs/adr/0002-design-system.md.
 */
object ImType {
    private val family = FontFamily.SansSerif

    val display = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 41.sp)
    val headline = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.018).em
    )
    val body = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 24.sp)
    val action = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp)
    val label = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)
    val caption = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
}

internal val ImTypography = Typography(
    displaySmall = ImType.display,
    headlineSmall = ImType.headline,
    titleLarge = ImType.headline,
    titleMedium = ImType.action,
    bodyLarge = ImType.body,
    bodyMedium = ImType.body.copy(fontSize = 15.sp, lineHeight = 20.sp),
    labelLarge = ImType.action,
    labelMedium = ImType.label,
    labelSmall = ImType.caption,
    bodySmall = ImType.caption
)
