package io.github.dasomji.impulsemirror.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

/**
 * Material 3 theme carrying the iOS palette. Material components (dialogs, switches, sheets, menus) pick up the
 * warm paper/ink roles; custom components read [Im.colors] directly. Dynamic colour is deliberately off: the
 * brand is the warm paper and ink, not the wallpaper (docs/adr/0002-design-system.md).
 */
@Composable
fun ImpulseMirrorTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val im = if (darkTheme) DarkImColors else LightImColors
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = im.textPrimary,
            onPrimary = im.onInk,
            primaryContainer = im.chip,
            onPrimaryContainer = im.onChip,
            secondary = im.textPrimary,
            onSecondary = im.onInk,
            secondaryContainer = im.chip,
            onSecondaryContainer = im.onChip,
            background = im.surface,
            onBackground = im.textPrimary,
            surface = im.surface,
            onSurface = im.textPrimary,
            surfaceVariant = im.surfaceRaised,
            onSurfaceVariant = im.textSecondary,
            surfaceContainerLowest = im.surface,
            surfaceContainerLow = im.surfaceRaised,
            surfaceContainer = im.surfaceRaised,
            surfaceContainerHigh = im.surfaceRaised,
            surfaceContainerHighest = im.surfaceRaised,
            outline = im.outline,
            outlineVariant = im.divider,
            error = im.destructive
        )
    } else {
        lightColorScheme(
            primary = im.textPrimary,
            onPrimary = im.onInk,
            primaryContainer = im.chip,
            onPrimaryContainer = im.onChip,
            secondary = im.textPrimary,
            onSecondary = im.onInk,
            secondaryContainer = im.chip,
            onSecondaryContainer = im.onChip,
            background = im.surface,
            onBackground = im.textPrimary,
            surface = im.surface,
            onSurface = im.textPrimary,
            surfaceVariant = im.surfaceRaised,
            onSurfaceVariant = im.textSecondary,
            surfaceContainerLowest = im.surfaceRaised,
            surfaceContainerLow = im.surfaceRaised,
            surfaceContainer = im.surfaceRaised,
            surfaceContainerHigh = im.surfaceRaised,
            surfaceContainerHighest = im.surfaceRaised,
            outline = im.outline,
            outlineVariant = im.divider,
            error = im.destructive
        )
    }
    CompositionLocalProvider(LocalImColors provides im) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ImTypography,
            shapes = Shapes(
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(Dimens.bannerRadius),
                large = RoundedCornerShape(Dimens.cardRadius),
                extraLarge = RoundedCornerShape(28.dp)
            ),
            content = content
        )
    }
}
