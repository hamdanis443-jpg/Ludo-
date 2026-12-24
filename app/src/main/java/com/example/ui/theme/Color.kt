package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Vivid, joyful, high-contrast jewel palettes for tokens & corner yards
val RubyMain = Color(0xFFF0283E)
val RubyLight = Color(0xFFFF7A88)
val RubyDeep = Color(0xFF940D1C)
val RubySoftTint = Color(0xFFFFEAED)

val EmeraldMain = Color(0xFF14BD54)
val EmeraldLight = Color(0xFF6EF5A0)
val EmeraldDeep = Color(0xFF07662B)
val EmeraldSoftTint = Color(0xFFE5FCEF)

val AmberMain = Color(0xFFFFBE12)
val AmberLight = Color(0xFFFFEB7A)
val AmberDeep = Color(0xFFA86F00)
val AmberSoftTint = Color(0xFFFFF9E0)

val SapphireMain = Color(0xFF1E70FF)
val SapphireLight = Color(0xFF78B5FF)
val SapphireDeep = Color(0xFF0B3A9E)
val SapphireSoftTint = Color(0xFFE6F0FF)

// Shared metallic & semantic accents
val GoldBright = Color(0xFFFFD85A)
val AntiqueGold = Color(0xFFF0B429)
val GoldDeep = Color(0xFFA86F05)
val SuccessGreen = Color(0xFF22C55E)
val DangerCrimson = Color(0xFFEF4444)
val SafeStarGold = Color(0xFFE09F10)

// Legacy aliases kept for M3 theme token references
val WalnutDeep = Color(0xFF081A36)
val WalnutDark = Color(0xFF0E2852)
val WalnutLight = Color(0xFF1D4682)
val EspressoCard = Color(0xFF112E5B)
val IvoryText = Color(0xFFF8FAFF)
val IvoryMuted = Color(0xFFAEC4E3)

@Immutable
data class BoardPalette(
    val frameOuter: Color,
    val frameInner: Color,
    val frameTrim: Color,
    val tileTint: Color,
    val tileAltTint: Color,
    val groutLine: Color,
    val backdropTint: Color
)

@Immutable
data class AppThemePalette(
    val isLight: Boolean,
    val useWoodTexture: Boolean,
    val bgTop: Color,
    val bgCenter: Color,
    val bgBottom: Color,
    val patternLine: Color,
    val cardBg: Color,
    val cardBgElevated: Color,
    val cardBorder: Color,
    val cardActiveBorder: Color,
    val chipBg: Color,
    val chipBorder: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val board: BoardPalette
)

/**
 * 1. ROYAL — Rich deep royal blue velvet backdrop, radiant golden borders, glossy ivory board.
 */
val RoyalThemePalette = AppThemePalette(
    isLight = false,
    useWoodTexture = false,
    bgTop = Color(0xFF0B2552),
    bgCenter = Color(0xFF17448A),
    bgBottom = Color(0xFF061530),
    patternLine = Color(0x1CFFE28A),
    cardBg = Color(0xFF0F2D5E),
    cardBgElevated = Color(0xFF173D7A),
    cardBorder = Color(0x88EBB949),
    cardActiveBorder = Color(0xFFFFD85A),
    chipBg = Color(0xFF15386E),
    chipBorder = Color(0x55EBB949),
    divider = Color(0x28FFD97A),
    textPrimary = Color(0xFFF9FBFF),
    textSecondary = Color(0xFFB5CAE8),
    accent = Color(0xFFFFCD3C),
    accentSoft = Color(0x33FFCD3C),
    onAccent = Color(0xFF0A1D3D),
    board = BoardPalette(
        frameOuter = Color(0xFF0D2854),
        frameInner = Color(0xFF1C4B91),
        frameTrim = Color(0xFFFFD45A),
        tileTint = Color(0xFFFFFFFF),
        tileAltTint = Color(0xFFF0F4FA),
        groutLine = Color(0xFFB4C6DC),
        backdropTint = Color(0x00000000)
    )
)

/**
 * 2. WOOD — Warm polished mahogany/walnut tabletop texture with brushed brass trim & warm cream board.
 */
val WoodThemePalette = AppThemePalette(
    isLight = false,
    useWoodTexture = true,
    bgTop = Color(0xFF3E2414),
    bgCenter = Color(0xFF5A341C),
    bgBottom = Color(0xFF23130A),
    patternLine = Color(0x16F5D491),
    cardBg = Color(0xFF3A2213),
    cardBgElevated = Color(0xFF4F2E1A),
    cardBorder = Color(0x99E5B85A),
    cardActiveBorder = Color(0xFFFFD866),
    chipBg = Color(0xFF4A2C19),
    chipBorder = Color(0x66D9AE5B),
    divider = Color(0x2BF0CA82),
    textPrimary = Color(0xFFFFF8EC),
    textSecondary = Color(0xFFDCC39E),
    accent = Color(0xFFF7C84C),
    accentSoft = Color(0x33F7C84C),
    onAccent = Color(0xFF261409),
    board = BoardPalette(
        frameOuter = Color(0xFF47250F),
        frameInner = Color(0xFF6E3D1C),
        frameTrim = Color(0xFFF2C963),
        tileTint = Color(0xFFFFFDF7),
        tileAltTint = Color(0xFFF7EFE0),
        groutLine = Color(0xFFCBB696),
        backdropTint = Color(0x00000000)
    )
)

/**
 * 3. NIGHT — Sleek obsidian-indigo low-glare dark mode with glowing gold borders & twilight board tiles.
 */
val NightThemePalette = AppThemePalette(
    isLight = false,
    useWoodTexture = false,
    bgTop = Color(0xFF0A0D1C),
    bgCenter = Color(0xFF141B36),
    bgBottom = Color(0xFF050711),
    patternLine = Color(0x149AB6FF),
    cardBg = Color(0xFF11162B),
    cardBgElevated = Color(0xFF192140),
    cardBorder = Color(0x666E85CC),
    cardActiveBorder = Color(0xFFFFD452),
    chipBg = Color(0xFF181F3B),
    chipBorder = Color(0x55758EE0),
    divider = Color(0x269AB6FF),
    textPrimary = Color(0xFFF1F5FF),
    textSecondary = Color(0xFF9FB0D4),
    accent = Color(0xFFFFC93C),
    accentSoft = Color(0x2EFFC93C),
    onAccent = Color(0xFF090D1C),
    board = BoardPalette(
        frameOuter = Color(0xFF0B1024),
        frameInner = Color(0xFF1F2B52),
        frameTrim = Color(0xFFEEC155),
        tileTint = Color(0xFFF2F5FC),
        tileAltTint = Color(0xFFE1E7F5),
        groutLine = Color(0xFF9EB0D0),
        backdropTint = Color(0x00000000)
    )
)
