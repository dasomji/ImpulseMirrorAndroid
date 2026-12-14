package io.github.dasomji.impulsemirror.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The app's semantic colour tokens, ported from the iOS `Tokens` (upstream ImpulseMirror/DesignSystem/Tokens.swift).
 * Views name semantics only; the primitives stay private so a colour is never spent without a meaning.
 *
 * Night keeps the warm cast (never pure black/white/grey) and drops shadows. Sand does not darken at night,
 * which is why [onChip] is always dark ink.
 */
@Immutable
data class ImColors(
    val surface: Color,
    val surfaceRaised: Color,
    val chip: Color,
    val onChip: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val onInk: Color,
    val cursor: Color,
    val divider: Color,
    val outline: Color,
    val outlineOnChip: Color,
    val chartPrimary: Color,
    val chartMuted: Color,
    val cardShadow: Color,
    val destructive: Color,
    val isDark: Boolean
)

private val paper50 = Color(0xFFFBFAF7)
private val paper100 = Color(0xFFFFFFFF)
private val sand200 = Color(0xFFECE5D8)
private val ink900 = Color(0xFF1D1D1F)
private val ink600 = Color(0xFF3C3C43)
private val night900 = Color(0xFF171614)
private val night800 = Color(0xFF211F1C)
private val bone100 = Color(0xFFF4F1EA)
private val bone300 = Color(0xFFEBE6DA)

val LightImColors = ImColors(
    surface = paper50,
    surfaceRaised = paper100,
    chip = sand200,
    onChip = ink900,
    textPrimary = ink900,
    textSecondary = ink600.copy(alpha = 0.55f),
    textTertiary = ink600.copy(alpha = 0.45f),
    onInk = paper100,
    cursor = ink900.copy(alpha = 0.60f),
    divider = ink600.copy(alpha = 0.12f),
    outline = ink900.copy(alpha = 0.35f),
    outlineOnChip = ink900.copy(alpha = 0.35f),
    chartPrimary = ink900,
    chartMuted = ink600.copy(alpha = 0.30f),
    cardShadow = ink900.copy(alpha = 0.06f),
    destructive = Color(0xFFD93025),
    isDark = false
)

val DarkImColors = ImColors(
    surface = night900,
    surfaceRaised = night800,
    chip = sand200,
    onChip = ink900,
    textPrimary = bone100,
    textSecondary = bone300.copy(alpha = 0.55f),
    textTertiary = bone300.copy(alpha = 0.40f),
    onInk = night900,
    cursor = bone100.copy(alpha = 0.60f),
    divider = bone300.copy(alpha = 0.10f),
    outline = bone100.copy(alpha = 0.32f),
    outlineOnChip = ink900.copy(alpha = 0.35f),
    chartPrimary = bone100,
    chartMuted = bone300.copy(alpha = 0.30f),
    cardShadow = Color.Transparent,
    destructive = Color(0xFFFF6B5E),
    isDark = true
)

/** Layout constants from the iOS tokens (points map 1:1 to dp). */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 34.dp
}

object Dimens {
    val gutter = 16.dp
    val cardRadius = 20.dp
    val bannerRadius = 16.dp
    val primaryHeight = 50.dp
    val secondaryHeight = 48.dp // iOS 44pt; Android's minimum touch target is 48dp
    val rowHeight = 60.dp
    val rowDividerInset = 76.dp
    val outlineWidth = 1.5.dp
    val chipSize = 44.dp
}

internal val LocalImColors = staticCompositionLocalOf { LightImColors }

object Im {
    val colors: ImColors
        @Composable @ReadOnlyComposable
        get() = LocalImColors.current
}
