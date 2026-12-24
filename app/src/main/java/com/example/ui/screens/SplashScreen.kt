package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BoardThemeStyle
import com.example.ui.components.RealisticDice
import com.example.ui.components.WalnutBackdrop
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.LocalLudoPalette
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    boardTheme: BoardThemeStyle,
    onFinished: () -> Unit
) {
    val palette = LocalLudoPalette.current
    var progress by remember { mutableFloatStateOf(0f) }

    val infinite = rememberInfiniteTransition(label = "splash_anim")
    val rayAngleState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ray_angle"
    )
    val glowPulseState = infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    LaunchedEffect(Unit) {
        val steps = 26
        val stepDelay = 48L
        for (i in 1..steps) {
            progress = i.toFloat() / steps
            delay(stepDelay)
        }
        delay(120L)
        onFinished()
    }

    WalnutBackdrop(boardTheme = boardTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("splash_screen"),
            contentAlignment = Alignment.Center
        ) {
            // Rotating golden sunburst rays cached once & animated purely via graphicsLayer
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .graphicsLayer {
                        val s = glowPulseState.value
                        rotationZ = rayAngleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .drawWithCache {
                        val c = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f)
                        val count = 12
                        val maxR = size.minDimension * 0.5f
                        val rayBrush = Brush.radialGradient(
                            colors = listOf(GoldBright.copy(alpha = 0.16f), Color.Transparent),
                            center = c,
                            radius = maxR
                        )
                        val rays = (0 until count).map { i ->
                            val a1 = (i * 2.0 * PI / count).toFloat()
                            val a2 = a1 + 0.20f
                            Path().apply {
                                moveTo(c.x, c.y)
                                lineTo(c.x + cos(a1) * maxR, c.y + sin(a1) * maxR)
                                lineTo(c.x + cos(a2) * maxR, c.y + sin(a2) * maxR)
                                close()
                            }
                        }
                        onDrawBehind {
                            rays.forEach { drawPath(path = it, brush = rayBrush) }
                        }
                    }
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Ornate Original Royal Crown Medallion
                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .shadow(20.dp, CircleShape, ambientColor = GoldDeep, spotColor = GoldBright)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF2858B8),
                                    Color(0xFF132D69),
                                    Color(0xFF0A1638)
                                )
                            )
                        )
                        .border(
                            width = 3.dp,
                            brush = Brush.linearGradient(
                                listOf(GoldBright, AntiqueGold, GoldDeep, GoldBright)
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ludo_crown),
                        contentDescription = "Royal Ludo Crown",
                        modifier = Modifier.size(84.dp)
                    )
                }

                Spacer(Modifier.height(22.dp))

                Text(
                    text = "Royal Ludo",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 36.sp,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "CLASSIC · PRO · TEAM",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.4.sp),
                    color = GoldBright,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(28.dp))

                // Glossy tumbling die animation
                RealisticDice(
                    faceValue = ((progress * 10).toInt() % 6) + 1,
                    isRolling = true,
                    isInteractive = false,
                    accentColor = GoldBright,
                    size = 54.dp,
                    glowPadding = 12.dp,
                    onClick = {}
                )

                Spacer(Modifier.height(24.dp))

                // Golden shimmer progress track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.chipBg)
                        .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.06f, 1f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(GoldDeep, GoldBright, Color(0xFFFFF2B5))
                                )
                            )
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Preparing the board…",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }
        }
    }
}
