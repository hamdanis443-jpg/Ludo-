package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlayerColor
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.IvoryText
import com.example.ui.theme.PlusJakartaSansFamily

/**
 * Tall, glossy drop-shaped pawn with a round head, crisp white highlights, and dark base ring.
 * Cached inside drawWithCache for locked 60/120 FPS animation via graphicsLayer.
 */
@Composable
fun GlossyPawnGlyph(
    color: PlayerColor,
    modifier: Modifier = Modifier,
    showShadow: Boolean = true
) {
    Box(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val fill = color.flatBoardFill()
                val highlight = color.flatBoardHighlight()
                val dark = color.flatBoardDark()

                val baseW = w * 0.68f
                val baseH = h * 0.25f
                val baseTop = h * 0.64f
                val outlineW = (w * 0.036f).coerceAtLeast(1.3f)

                val shadowTopLeft = Offset(cx - baseW * 0.52f, baseTop + baseH * 0.16f)
                val shadowSize = Size(baseW * 1.04f, baseH * 0.92f)

                val baseRingTL = Offset(cx - baseW * 0.50f, baseTop)
                val baseRingSize = Size(baseW, baseH)

                // Tall smooth teardrop/drop-shaped body rising to the neck
                val bodyBottomY = baseTop + baseH * 0.52f
                val neckY = h * 0.34f
                val bodyPath = Path().apply {
                    moveTo(cx, neckY - h * 0.03f)
                    cubicTo(
                        cx - w * 0.18f, h * 0.37f,
                        cx - w * 0.30f, h * 0.56f,
                        cx - w * 0.27f, baseTop + baseH * 0.26f
                    )
                    quadraticTo(cx, bodyBottomY + h * 0.07f, cx + w * 0.27f, baseTop + baseH * 0.26f)
                    cubicTo(
                        cx + w * 0.30f, h * 0.56f,
                        cx + w * 0.18f, h * 0.37f,
                        cx, neckY - h * 0.03f
                    )
                    close()
                }
                val bodyBrush = Brush.radialGradient(
                    colors = listOf(highlight, fill, dark),
                    center = Offset(cx - w * 0.10f, h * 0.48f),
                    radius = w * 0.44f
                )

                // Subtle white curved gloss highlight on left flank of body
                val bodyHighlightPath = Path().apply {
                    moveTo(cx - w * 0.07f, h * 0.42f)
                    cubicTo(
                        cx - w * 0.16f, h * 0.49f,
                        cx - w * 0.18f, h * 0.58f,
                        cx - w * 0.15f, h * 0.65f
                    )
                }

                // Crisp round glossy head resting smoothly atop the drop body
                val headRadius = w * 0.195f
                val headCenter = Offset(cx, h * 0.225f)
                val headBrush = Brush.radialGradient(
                    colors = listOf(Color.White, highlight, fill, dark),
                    center = Offset(headCenter.x - headRadius * 0.36f, headCenter.y - headRadius * 0.36f),
                    radius = headRadius * 1.45f
                )
                val glintCenter = Offset(headCenter.x - headRadius * 0.32f, headCenter.y - headRadius * 0.30f)

                onDrawBehind {
                    if (showShadow) {
                        drawOval(
                            color = Color.Black.copy(alpha = 0.24f),
                            topLeft = shadowTopLeft,
                            size = shadowSize
                        )
                    }
                    // Dark colored flat base ring
                    drawOval(
                        color = dark,
                        topLeft = baseRingTL,
                        size = baseRingSize
                    )
                    // Tall glossy drop-shaped body
                    drawPath(path = bodyPath, brush = bodyBrush)
                    drawPath(
                        path = bodyPath,
                        color = dark,
                        style = Stroke(width = outlineW)
                    )
                    // Clean white glossy highlight streak on body
                    drawPath(
                        path = bodyHighlightPath,
                        color = Color.White.copy(alpha = 0.80f),
                        style = Stroke(
                            width = (w * 0.048f).coerceAtLeast(1.8f),
                            cap = StrokeCap.Round
                        )
                    )
                    // Round glossy pawn head
                    drawCircle(brush = headBrush, radius = headRadius, center = headCenter)
                    drawCircle(
                        color = dark,
                        radius = headRadius,
                        center = headCenter,
                        style = Stroke(width = outlineW)
                    )
                    // Crisp white specular dot highlight on head
                    drawCircle(
                        color = Color.White.copy(alpha = 0.94f),
                        radius = headRadius * 0.28f,
                        center = glintCenter
                    )
                }
            }
    )
}

/**
 * Compact stack/shield counter badge ("×2", "2", etc.) rendered as a native Compose Text.
 */
@Composable
fun StackCountBadge(
    count: Int,
    accent: Color,
    badgeSize: Dp,
    modifier: Modifier = Modifier,
    prefix: String = "×"
) {
    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(accent)
            .border(1.4.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$prefix$count",
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 8.sp,
            color = IvoryText,
            lineHeight = 9.sp
        )
    }
}

/**
 * Simple, crisp bouncing ring shown around movable tokens (animated via graphicsLayer).
 */
@Composable
fun SelectableGlowRing(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val c = Offset(size.width * 0.5f, size.height * 0.58f)
                val r = size.minDimension * 0.36f
                val strokeW = (size.minDimension * 0.065f).coerceAtLeast(2.2f)
                onDrawBehind {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.90f),
                        radius = r,
                        center = c,
                        style = Stroke(width = strokeW * 1.45f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = r,
                        center = c,
                        style = Stroke(width = strokeW * 0.72f)
                    )
                }
            }
    )
}

/**
 * Helper to place a small stack badge cleanly at the top-right corner of a pawn cell.
 */
@Composable
internal fun PawnStackOverlay(
    count: Int,
    color: PlayerColor,
    cellDp: Dp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        StackCountBadge(
            count = count,
            accent = color.flatBoardFill(),
            badgeSize = (cellDp * 0.56f).coerceIn(14.dp, 20.dp),
            modifier = Modifier.offset(x = cellDp * 0.28f, y = -cellDp * 0.30f)
        )
    }
}
