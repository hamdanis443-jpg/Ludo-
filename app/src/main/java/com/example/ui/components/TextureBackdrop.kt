package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BoardThemeStyle
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.LocalLudoPalette
import com.example.ui.theme.appPaletteFor

fun boardPaletteFor(style: BoardThemeStyle): BoardPalette = appPaletteFor(style).board

/**
 * Shared design tokens so buttons, cards, and spacing match across every screen.
 */
object LudoDesignTokens {
    val ScreenHorizontalPadding = 16.dp
    val CardCorner = 18.dp
    val ButtonCorner = 16.dp
    val ChipCorner = 12.dp
    val CardGap = 12.dp
}

@Composable
fun WalnutBackdrop(
    boardTheme: BoardThemeStyle = BoardThemeStyle.ROYAL,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = appPaletteFor(boardTheme)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgCenter, palette.bgBottom)
                )
                val spotlightRadius = size.maxDimension * 0.62f
                val spotlightCenter = Offset(size.width * 0.5f, size.height * 0.32f)
                val spotlightBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE59E).copy(alpha = if (boardTheme == BoardThemeStyle.ROYAL) 0.14f else 0.08f),
                        Color.Transparent
                    ),
                    center = spotlightCenter,
                    radius = spotlightRadius
                )
                val step = 56.dp.toPx()
                val strokeColor = palette.patternLine
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawCircle(
                        brush = spotlightBrush,
                        radius = spotlightRadius,
                        center = spotlightCenter
                    )
                    // Cached subtle diagonal lattice — zero allocation on redraw
                    var x = -size.height
                    while (x < size.width + size.height) {
                        drawLine(
                            color = strokeColor,
                            start = Offset(x, 0f),
                            end = Offset(x + size.height, size.height),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = strokeColor,
                            start = Offset(x, size.height),
                            end = Offset(x + size.height, 0f),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                }
            }
    ) {
        if (palette.useWoodTexture) {
            Image(
                painter = painterResource(id = R.drawable.img_walnut_table),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier.fillMaxSize()
            )
        }
        content()
    }
}

@Composable
fun LeatherCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LudoDesignTokens.CardCorner),
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    overlayAlpha: Float = 0.48f,
    elevation: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLudoPalette.current
    val resolvedBorder = borderColor ?: palette.cardBorder
    val shadowAlpha = if (palette.isLight) 0.12f else 0.34f
    Box(
        modifier = modifier
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = shadowAlpha),
                        spotColor = Color.Black.copy(alpha = shadowAlpha)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(palette.cardBgElevated, palette.cardBg)
                )
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (palette.isLight) 0.35f else 0.06f),
                        Color.Transparent
                    ),
                    endY = size.height * 0.45f
                )
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawRect(brush = sheenBrush)
                }
            }
            .border(borderWidth, resolvedBorder, shape)
    ) {
        content()
    }
}

@Composable
fun GoldPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "gold_primary_button",
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(LudoDesignTokens.ButtonCorner)
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .shadow(8.dp, shape, ambientColor = Color(0xFFD9820B), spotColor = Color(0xFFF5A623))
            .clip(shape)
            .drawWithCache {
                val brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFE373), Color(0xFFF8BA28), Color(0xFFDC8C08))
                )
                onDrawBehind {
                    drawRect(brush = brush)
                    // Crisp top highlight bevel
                    drawRect(
                        color = Color.White.copy(alpha = 0.28f),
                        size = size.copy(height = size.height * 0.22f)
                    )
                }
            }
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(1.2.dp, Color(0xFFFFF4C2).copy(alpha = 0.9f))
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun SecondaryPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val palette = LocalLudoPalette.current
    val shape = RoundedCornerShape(LudoDesignTokens.ChipCorner)
    Surface(
        onClick = onClick,
        shape = shape,
        color = palette.chipBg,
        border = BorderStroke(1.dp, palette.chipBorder),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}
