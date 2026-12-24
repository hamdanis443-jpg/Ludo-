package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.model.BoardThemeStyle

val LocalLudoPalette = staticCompositionLocalOf { RoyalThemePalette }

fun appPaletteFor(style: BoardThemeStyle): AppThemePalette = when (style) {
    BoardThemeStyle.ROYAL -> RoyalThemePalette
    BoardThemeStyle.WOOD -> WoodThemePalette
    BoardThemeStyle.NIGHT -> NightThemePalette
}

private val RoyalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun RoyalLudoTheme(
    boardTheme: BoardThemeStyle = BoardThemeStyle.ROYAL,
    content: @Composable () -> Unit
) {
    val palette = appPaletteFor(boardTheme)
    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = SapphireMain,
            onSecondary = palette.cardBg,
            tertiary = EmeraldMain,
            background = palette.bgTop,
            onBackground = palette.textPrimary,
            surface = palette.cardBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardBgElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.cardBorder
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = SapphireLight,
            onSecondary = palette.bgBottom,
            tertiary = EmeraldLight,
            background = palette.bgTop,
            onBackground = palette.textPrimary,
            surface = palette.cardBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardBgElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.cardBorder
        )
    }

    CompositionLocalProvider(LocalLudoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RoyalTypography,
            shapes = RoyalShapes,
            content = content
        )
    }
}
