package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.RubyMain
import kotlin.math.abs

/**
 * Hardware-accelerated 3D glossy die.
 * All animation values are read strictly inside graphicsLayer lambdas so rolling/pulsing
 * runs at locked 60/120 FPS on the RenderThread with zero recompositions or Canvas redraws.
 */
@Composable
fun RealisticDice(
    faceValue: Int,
    isRolling: Boolean,
    isInteractive: Boolean,
    accentColor: Color,
    size: Dp = 74.dp,
    glowPadding: Dp = 18.dp,
    isDimmed: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shouldPulse = isInteractive && !isDimmed && !isRolling
    val pulseState = if (shouldPulse) {
        val infinite = rememberInfiniteTransition(label = "dice_pulse")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(680, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_t"
        )
    } else {
        null
    }

    val rollAnim = if (isRolling) {
        val rollInf = rememberInfiniteTransition(label = "dice_roll")
        Triple(
            rollInf.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(420, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "roll_z"
            ),
            rollInf.animateFloat(
                initialValue = -28f,
                targetValue = 28f,
                animationSpec = infiniteRepeatable(
                    animation = tween(140, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "roll_xy"
            ),
            rollInf.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(180, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "roll_hop"
            )
        )
    } else {
        null
    }

    val settledScaleState = animateFloatAsState(
        targetValue = when {
            isDimmed -> 0.85f
            isRolling -> 1.14f
            isInteractive -> 1.0f
            else -> 0.94f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dice_settle"
    )

    val settledAlphaState = animateFloatAsState(
        targetValue = if (isDimmed) 0.34f else 1f,
        animationSpec = tween(180),
        label = "dice_alpha"
    )

    val interaction = remember { MutableInteractionSource() }
    val face = faceValue.coerceIn(1, 6)

    Box(
        modifier = modifier
            .size(
                width = (size + glowPadding).coerceAtLeast(38.dp),
                height = (size + glowPadding).coerceAtLeast(48.dp)
            )
            .semantics {
                contentDescription = if (isDimmed) {
                    "Used die, showed $face"
                } else {
                    "Roll dice, showing $face"
                }
            }
            .clickable(
                enabled = isInteractive && !isDimmed,
                interactionSource = interaction,
                indication = ripple(bounded = false, color = GoldBright),
                onClick = onClick
            )
            .testTag("dice_button"),
        contentAlignment = Alignment.Center
    ) {
        // 1. Static cached radial glow halo — animated purely with graphicsLayer scale & opacity
        if (isInteractive && !isDimmed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = pulseState?.value ?: 0f
                        val s = 0.92f + 0.16f * p
                        scaleX = s
                        scaleY = s
                        alpha = 0.55f + 0.45f * p
                    }
                    .drawWithCache {
                        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                        val r = this.size.minDimension * 0.52f
                        val halo = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.46f),
                                GoldBright.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = r
                        )
                        onDrawBehind {
                            drawCircle(brush = halo, radius = r, center = c)
                        }
                    }
            )
        }

        // 2. Grounded soft contact shadow — shrinks & fades cleanly as the die hops in 3D
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    val hop = rollAnim?.third?.value ?: 0f
                    scaleX = 1f - hop * 0.22f
                    scaleY = 1f - hop * 0.18f
                    alpha = if (isDimmed) 0.18f else (0.42f - hop * 0.22f).coerceAtLeast(0.14f)
                }
                .drawWithCache {
                    val shadowOffset = Offset(this.size.width * 0.08f, this.size.height * 0.88f)
                    val shadowSize = Size(this.size.width * 0.84f, this.size.height * 0.16f)
                    onDrawBehind {
                        drawOval(
                            color = Color.Black,
                            topLeft = shadowOffset,
                            size = shadowSize
                        )
                    }
                }
        )

        // 3. Cached 3D glossy cube body & recessed concave enamel pips — pure GPU transform roll!
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    val p = pulseState?.value ?: 0f
                    val baseScale = settledScaleState.value
                    val s = if (shouldPulse) baseScale * (0.98f + 0.07f * p) else baseScale
                    alpha = settledAlphaState.value
                    cameraDistance = 14f * density
                    if (rollAnim != null) {
                        val spin = rollAnim.first.value
                        val tilt = rollAnim.second.value
                        val hop = rollAnim.third.value
                        scaleX = s * (1f - abs(tilt) * 0.002f)
                        scaleY = s * (0.94f + hop * 0.08f)
                        rotationZ = spin
                        rotationX = tilt * 1.15f
                        rotationY = -tilt * 0.95f
                        translationY = -hop * 14f * density
                    } else {
                        scaleX = s
                        scaleY = s
                        rotationZ = 0f
                        rotationX = 0f
                        rotationY = 0f
                        translationY = if (shouldPulse) -p * 2.5f * density else 0f
                    }
                }
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val pad = w * 0.045f
                    val depthOffset = w * 0.075f
                    val bodySize = Size(w - pad * 2f, h - pad * 2f - depthOffset)
                    val corner = CornerRadius(w * 0.24f, w * 0.24f)

                    // Lower 3D cube bevel slab (warm-cool ivory edge thickness)
                    val slabBrush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFC2CEE0), Color(0xFF7B8CA6)),
                        startY = pad + depthOffset,
                        endY = h
                    )
                    // Mid chamfer side bevel
                    val midBevelBrush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF9FB0C8), Color(0xFFE7EEF7), Color(0xFF8C9EB8))
                    )
                    // Outer porcelain rim
                    val rimBrush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFE4ECF6), Color(0xFFBCC9DB)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    // Recessed glossy top face
                    val inset = w * 0.11f
                    val innerSize = Size(w - inset * 2f, bodySize.height - (inset - pad) * 2f)
                    val innerCorner = CornerRadius(w * 0.18f, w * 0.18f)
                    val faceBrush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F9FD), Color(0xFFDFE7F2)),
                        center = Offset(w * 0.28f, h * 0.24f),
                        radius = w * 0.92f
                    )
                    // Curved specular glass sheen along top edge
                    val sheenBrush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.92f), Color.Transparent),
                        startY = inset,
                        endY = inset + innerSize.height * 0.42f
                    )
                    val borderBrush = if (isInteractive && !isDimmed) {
                        Brush.linearGradient(listOf(GoldBright, accentColor, GoldDeep, GoldBright))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFFB3C0D1), Color(0xFF8393A8)))
                    }

                    // Precompute concave pip geometry and brushes once!
                    val pipRadius = if (face == 1) w * 0.125f else w * 0.080f
                    val pipMain = if (face == 1 || face == 6) RubyMain else Color(0xFF13263F)
                    val pipSpec = if (face == 1 || face == 6) Color(0xFFFF8F95) else Color(0xFF4F729B)
                    val pipCenters = pipPositions(face).map { pos ->
                        Offset(inset + innerSize.width * pos.x, inset + innerSize.height * pos.y)
                    }
                    val pipBrushes = pipCenters.map { pc ->
                        Brush.radialGradient(
                            colors = listOf(pipSpec.copy(alpha = 0.78f), pipMain, Color(0xFF0A1421)),
                            center = Offset(pc.x - pipRadius * 0.22f, pc.y + pipRadius * 0.22f),
                            radius = pipRadius * 1.38f
                        )
                    }

                    onDrawBehind {
                        // Grounded lower 3D thickness slab
                        drawRoundRect(
                            brush = slabBrush,
                            topLeft = Offset(pad, pad + depthOffset),
                            size = bodySize,
                            cornerRadius = corner
                        )
                        // Subtle mid bevel highlight
                        drawRoundRect(
                            brush = midBevelBrush,
                            topLeft = Offset(pad, pad + depthOffset * 0.46f),
                            size = bodySize,
                            cornerRadius = corner
                        )
                        // Outer glossy cube shell
                        drawRoundRect(
                            brush = rimBrush,
                            topLeft = Offset(pad, pad),
                            size = bodySize,
                            cornerRadius = corner
                        )
                        // Accent / gold rim stroke
                        drawRoundRect(
                            brush = borderBrush,
                            topLeft = Offset(pad, pad),
                            size = bodySize,
                            cornerRadius = corner,
                            style = Stroke(width = w * (if (isInteractive && !isDimmed) 0.036f else 0.024f))
                        )
                        // Inner pearl-ivory concave face
                        drawRoundRect(
                            brush = faceBrush,
                            topLeft = Offset(inset, inset),
                            size = innerSize,
                            cornerRadius = innerCorner
                        )
                        // Inner recessed bevel outline
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.08f),
                            topLeft = Offset(inset, inset),
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = Stroke(width = w * 0.015f)
                        )
                        // Glossy top sheen highlight
                        drawRoundRect(
                            brush = sheenBrush,
                            topLeft = Offset(inset + 2f, inset + 2f),
                            size = Size(innerSize.width - 4f, innerSize.height * 0.36f),
                            cornerRadius = innerCorner
                        )
                        // Concave enamel pips
                        pipCenters.forEachIndexed { i, pc ->
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.16f),
                                radius = pipRadius * 1.12f,
                                center = Offset(pc.x, pc.y + pipRadius * 0.10f)
                            )
                            drawCircle(
                                brush = pipBrushes[i],
                                radius = pipRadius,
                                center = pc
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.50f),
                                radius = pipRadius * 0.24f,
                                center = Offset(pc.x + pipRadius * 0.28f, pc.y + pipRadius * 0.28f)
                            )
                        }
                    }
                }
        )
    }
}

private fun pipPositions(face: Int): List<Offset> {
    val l = 0.24f
    val c = 0.50f
    val r = 0.76f
    return when (face.coerceIn(1, 6)) {
        1 -> listOf(Offset(c, c))
        2 -> listOf(Offset(l, l), Offset(r, r))
        3 -> listOf(Offset(l, l), Offset(c, c), Offset(r, r))
        4 -> listOf(Offset(l, l), Offset(r, l), Offset(l, r), Offset(r, r))
        5 -> listOf(Offset(l, l), Offset(r, l), Offset(c, c), Offset(l, r), Offset(r, r))
        else -> listOf(
            Offset(l, l), Offset(r, l),
            Offset(l, c), Offset(r, c),
            Offset(l, r), Offset(r, r)
        )
    }
}
