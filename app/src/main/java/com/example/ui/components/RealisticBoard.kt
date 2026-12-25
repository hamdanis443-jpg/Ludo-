package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BoardGeometry
import com.example.engine.LudoEngine
import com.example.model.DoubleCaptureMode
import com.example.model.GameState
import com.example.model.Pawn
import com.example.model.PawnZone
import com.example.model.PlayerColor
import com.example.model.SurpriseType
import com.example.model.TurnPhase
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.OutfitFamily
import com.example.viewmodel.ActiveMoveAnim
import com.example.viewmodel.BurstEffect
import com.example.viewmodel.SurpriseEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 60/120 FPS Ludo board built strictly with:
 * - drawWithCache static vector board layer (zero per-frame allocations)
 * - Individual cached glossy 3D pawns animated purely via graphicsLayer transforms/opacity
 * - Smooth box-by-box hopping pawn running solely on the GPU RenderThread
 * - Lightweight single-shot burst ring on capture / unlock / finish
 */
@Composable
fun RealisticLudoBoard(
    gameState: GameState,
    activeMoveAnim: ActiveMoveAnim?,
    burstEffect: BurstEffect?,
    onPawnTapped: (String) -> Unit,
    modifier: Modifier = Modifier,
    surpriseEffect: SurpriseEffect? = null
) {
    val palette = boardPaletteFor(gameState.rules.boardTheme)
    val density = LocalDensity.current

    // Notice: we DO NOT read .value in the composable body!
    // Every animation State<Float> is passed down and read strictly inside graphicsLayer lambdas.
    val hasSelectable = gameState.phase == TurnPhase.SELECTING_MOVE && gameState.validMoves.isNotEmpty()
    val pulseState = if (hasSelectable) {
        val infinite = rememberInfiniteTransition(label = "board_glow")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(680, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
    } else {
        null
    }

    // Smooth hardware-vsync box-by-box hop Animatable
    val moveProgress = remember { Animatable(0f) }
    LaunchedEffect(activeMoveAnim?.id) {
        if (activeMoveAnim != null && activeMoveAnim.waypoints.size >= 2) {
            val steps = (activeMoveAnim.waypoints.size - 1)
            moveProgress.snapTo(0f)
            moveProgress.animateTo(
                targetValue = steps.toFloat(),
                animationSpec = tween(
                    durationMillis = (steps * activeMoveAnim.stepDurationMs).toInt().coerceAtLeast(60),
                    easing = LinearEasing
                )
            )
        } else {
            moveProgress.snapTo(0f)
        }
    }

    // Single-shot capture / unlock / finish burst animation
    val burstProgress = remember { Animatable(1f) }
    LaunchedEffect(burstEffect?.id) {
        if (burstEffect != null) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        }
    }

    // Single-shot Crazy Mode surprise animation (pure GPU transform/opacity!)
    val surpriseProgress = remember { Animatable(1f) }
    LaunchedEffect(surpriseEffect?.id) {
        if (surpriseEffect != null) {
            surpriseProgress.snapTo(0f)
            surpriseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
        }
    }

    // Precompute which pawn IDs are selectable right now (honoring Pair vs Single toggle)
    val selectablePawnIds = remember(gameState.validMoves, gameState.preferPairMove, gameState.phase) {
        if (gameState.phase != TurnPhase.SELECTING_MOVE) emptySet()
        else {
            val ids = mutableSetOf<String>()
            val preferred = if (gameState.preferPairMove) {
                gameState.validMoves.filter { it.isPairMove }.ifEmpty { gameState.validMoves }
            } else {
                gameState.validMoves
            }
            preferred.forEach { move -> ids += move.pawnIds }
            ids
        }
    }

    val renderGroups = remember(gameState.pawns, activeMoveAnim?.pawnIds) {
        buildRenderGroups(gameState.pawns, activeMoveAnim?.pawnIds ?: emptySet())
    }
    val stacks = remember(gameState.pawns) { LudoEngine.trackStacks(gameState.pawns) }
    val trackColorSlots = remember(renderGroups) {
        renderGroups
            .filter { it.first().zone == PawnZone.TRACK }
            .groupBy { it.first().trackIndex }
    }
    val destinationHints = remember(gameState.phase, gameState.validMoves, gameState.preferPairMove) {
        if (gameState.phase != TurnPhase.SELECTING_MOVE) emptyList()
        else {
            val activeMoves = if (gameState.preferPairMove) {
                gameState.validMoves.filter { it.isPairMove }.ifEmpty { gameState.validMoves }
            } else {
                gameState.validMoves
            }
            activeMoves.mapNotNull { move ->
                move.pathCells.lastOrNull()?.let { dest ->
                    Triple(dest, move.capturesPawnIds.isNotEmpty(), move.primaryPawnId)
                }
            }.distinctBy { it.first }
        }
    }

    val boardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(boardShape)
            .background(Color.White)
            .border(width = 1.6.dp, color = Color(0xFF232830), shape = boardShape)
            .testTag("ludo_board")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(boardShape)
                .background(Color.White)
                .pointerInput(gameState.pawns, selectablePawnIds, gameState.phase, gameState.targetTokenCount) {
                    detectTapGestures { tapOffset ->
                        if (gameState.phase != TurnPhase.SELECTING_MOVE) return@detectTapGestures
                        val cell = size.width / 15f
                        val tx = tapOffset.x / cell
                        val ty = tapOffset.y / cell

                        var bestId: String? = null
                        var bestDist = 1.25f
                        for (pawn in gameState.pawns) {
                            if (pawn.zone == PawnZone.FINISHED) continue
                            if (pawn.color != gameState.controlledColor) continue
                            val (px, py) = BoardGeometry.pawnCenter(pawn, gameState.targetTokenCount)
                            val d = hypot(tx - px, ty - py)
                            val isSelectable = pawn.id in selectablePawnIds
                            // Extra generous tap forgiveness for big selectable pawns
                            val effectiveDist = if (isSelectable) d * 0.65f else d
                            if (d <= 1.15f && effectiveDist < bestDist) {
                                bestDist = effectiveDist
                                bestId = pawn.id
                            }
                        }
                        bestId?.let(onPawnTapped)
                    }
                }
        ) {
            val boardWidthPx = with(density) { maxWidth.toPx() }
            val cellPx = boardWidthPx / 15f
            val cellDp = maxWidth / 15f

            // LAYER 1: Razor-sharp, cached vector board (zero redraws while pawns animate!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val cell = size.width / 15f
                        onDrawBehind {
                            drawCrispBoardGrid(cell, palette, gameState)
                            drawCrispCornerYards(cell, palette, gameState)
                            drawCrispCenterHomePrism(cell, palette, gameState)
                            if (gameState.rules.mustKillToEnterHome) {
                                gameState.players.forEach { slot ->
                                    if (gameState.isHomeLocked(slot.color)) {
                                        val (gx, gy) = BoardGeometry.homeLockGateCenter(slot.color)
                                        drawPadlockEmblem(Offset(gx * cell, gy * cell), cell * 0.35f, slot.color.flatBoardFill())
                                    }
                                }
                            }
                        }
                    }
            )

            // LAYER 1.5: Original Royal Ludo crown emblem inside unused yards (2 or 3 player games)
            val activeColors = remember(gameState.players) { gameState.players.map { it.color }.toSet() }
            val allYards = listOf(
                Triple(com.example.model.PlayerColor.RED, 0f, 0f),
                Triple(com.example.model.PlayerColor.GREEN, 9f, 0f),
                Triple(com.example.model.PlayerColor.YELLOW, 9f, 9f),
                Triple(com.example.model.PlayerColor.BLUE, 0f, 9f)
            )
            val innerBoxDp = cellDp * 4.56f
            allYards.forEach { (yardColor, col, row) ->
                if (yardColor !in activeColors) {
                    val leftPx = (col + 0.72f) * cellPx
                    val topPx = (row + 0.72f) * cellPx
                    key("unused_yard_${yardColor.name}") {
                        UnusedYardCrownEmblem(
                            color = yardColor,
                            sizeDp = innerBoxDp,
                            modifier = Modifier
                                .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                                .size(innerBoxDp)
                                .testTag("unused_yard_emblem_${yardColor.name.lowercase()}")
                        )
                    }
                }
            }

            // LAYER 2: Destination preview rings (pulsing strictly via graphicsLayer!)
            destinationHints.forEach { (dest, isCapture, hintKey) ->
                val ringColor = if (isCapture) Color(0xFFFF4052) else GoldBright
                val ringSizeDp = cellDp * 1.15f
                val dxPx = (dest.col + 0.5f) * cellPx - with(density) { ringSizeDp.toPx() } / 2f
                val dyPx = (dest.row + 0.5f) * cellPx - with(density) { ringSizeDp.toPx() } / 2f
                key("dest_${dest.col}_${dest.row}_$hintKey") {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dxPx.roundToInt(), dyPx.roundToInt()) }
                            .size(ringSizeDp)
                            .graphicsLayer {
                                val p = pulseState?.value ?: 0f
                                val s = 0.80f + 0.24f * p
                                scaleX = s
                                scaleY = s
                                alpha = 0.50f + 0.45f * p
                            }
                            .drawWithCache {
                                val r = size.minDimension * 0.30f
                                val strokeW = (size.minDimension * 0.08f).coerceAtLeast(2f)
                                onDrawBehind {
                                    drawCircle(color = ringColor, radius = r, center = center, style = Stroke(width = strokeW))
                                }
                            }
                    )
                }
            }

            // LAYER 3: Big glossy 3D stationary & selectable pawns (each cached, animated via graphicsLayer!)
            val totalTokens = gameState.targetTokenCount
            for (group in renderGroups) {
                val sample = group.first()
                val isSelectable = group.any { it.id in selectablePawnIds }
                val isProtectedDouble = sample.zone == PawnZone.TRACK &&
                    group.size >= 2 &&
                    gameState.rules.doubleCaptureMode == DoubleCaptureMode.DOUBLE_ONLY
                val isBlockadeWall = sample.zone == PawnZone.TRACK &&
                    group.size >= 2 &&
                    !gameState.rules.canJumpOverDouble &&
                    (stacks[sample.trackIndex]?.get(sample.color)?.size ?: 0) >= 2

                val (gx, gy) = BoardGeometry.pawnCenter(sample, totalTokens)
                val sharedGroups = if (sample.zone == PawnZone.TRACK) {
                    trackColorSlots[sample.trackIndex].orEmpty()
                } else {
                    emptyList()
                }
                val shareCount = sharedGroups.size
                val shareIdx = sharedGroups.indexOfFirst { it.first().color == sample.color }.coerceAtLeast(0)
                val (offsetX, offsetY) = multiColorCellOffset(shareIdx, shareCount, cellPx)
                val multiScale = when {
                    shareCount >= 3 -> 0.72f
                    shareCount == 2 -> 0.82f
                    else -> 1f
                }
                val pawnBoxSizeDp = cellDp * 1.46f
                val pawnBoxPx = with(density) { pawnBoxSizeDp.toPx() }
                val baseLeftPx = gx * cellPx + offsetX - pawnBoxPx * 0.5f
                val baseTopPx = gy * cellPx + offsetY - pawnBoxPx * 0.5f

                key("grp_${sample.id}_${group.size}_${sample.zone}_${sample.trackIndex}_${sample.homeStep}_$shareCount") {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(baseLeftPx.roundToInt(), baseTopPx.roundToInt()) }
                            .size(pawnBoxSizeDp)
                            .graphicsLayer {
                                val p = if (isSelectable) (pulseState?.value ?: 0f) else 0f
                                val bounceLiftPx = p * cellPx * 0.14f
                                translationY = -bounceLiftPx
                                scaleX = multiScale * (1f + p * 0.05f)
                                scaleY = multiScale * (1f + p * 0.07f)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Simple crisp bouncing ring around movable tokens
                        if (isSelectable) {
                            SelectableGlowRing(
                                accentColor = sample.color.flatBoardDark(),
                                modifier = Modifier
                                    .fillMaxSize(1.0f)
                                    .graphicsLayer {
                                        val p = pulseState?.value ?: 0f
                                        val s = 0.92f + 0.16f * p
                                        scaleX = s
                                        scaleY = s
                                        alpha = 0.72f + 0.28f * p
                                    }
                            )
                        }

                        // Cyan protective bubble around Shielded pawns
                        if (group.any { it.shieldTurnsLeft > 0 }) {
                            val shieldLeft = group.maxOf { it.shieldTurnsLeft }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(0.96f)
                                    .drawWithCache {
                                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                        val r = size.minDimension * 0.47f
                                        val dome = Brush.radialGradient(
                                            colors = listOf(Color(0x3300E5FF), Color(0x6600B8D4), Color(0xAA00E5FF)),
                                            center = c,
                                            radius = r
                                        )
                                        onDrawBehind {
                                            drawCircle(brush = dome, radius = r, center = c)
                                            drawCircle(
                                                color = Color(0xFF80F2FF),
                                                radius = r,
                                                center = c,
                                                style = Stroke(width = (r * 0.12f).coerceAtLeast(1.8f))
                                            )
                                        }
                                    }
                            )
                            if (group.size == 1) {
                                StackCountBadge(
                                    count = shieldLeft,
                                    accent = Color(0xFF00838F),
                                    badgeSize = (cellDp * 0.54f).coerceIn(14.dp, 19.dp),
                                    prefix = "",
                                    modifier = Modifier.offset(x = -cellDp * 0.30f, y = -cellDp * 0.32f)
                                )
                            }
                        }

                        // Shield / fortress ring for protected or blocking Double Tokens
                        if (isProtectedDouble || isBlockadeWall) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(0.86f)
                                    .drawWithCache {
                                        val r = size.minDimension * 0.46f
                                        onDrawBehind {
                                            drawCircle(
                                                color = Color(0xFF1A0F08).copy(alpha = 0.75f),
                                                radius = r,
                                                center = center,
                                                style = Stroke(width = (r * 0.16f).coerceAtLeast(2.2f))
                                            )
                                            drawCircle(
                                                color = GoldBright.copy(alpha = 0.95f),
                                                radius = r,
                                                center = center,
                                                style = Stroke(width = (r * 0.08f).coerceAtLeast(1.2f))
                                            )
                                        }
                                    }
                            )
                        }

                        if (group.size == 1) {
                            val zoneScale = when (sample.zone) {
                                PawnZone.YARD -> when {
                                    totalTokens >= 7 -> 0.80f
                                    totalTokens >= 5 -> 0.96f
                                    else -> 1.24f
                                }
                                PawnZone.FINISHED -> when {
                                    totalTokens >= 7 -> 0.56f
                                    totalTokens >= 5 -> 0.66f
                                    else -> 0.84f
                                }
                                else -> 1.12f // Large glossy drop pawns on the track
                            }
                            GlossyPawnGlyph(
                                color = sample.color,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoneScale
                                        scaleY = zoneScale
                                    }
                            )
                        } else {
                            // Clearly spaced arrangement so every stacked token (up to 8) shows its white ring
                            val count = group.size.coerceAtMost(8)
                            val tokenScale = when {
                                count >= 5 -> 0.56f
                                count >= 3 -> 0.68f
                                else -> 0.80f
                            }
                            for (i in 0 until count) {
                                val (ox, oy) = sameColorStackOffset(i, count, cellPx)
                                GlossyPawnGlyph(
                                    color = group[i].color,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            translationX = ox
                                            translationY = oy
                                            scaleX = tokenScale
                                            scaleY = tokenScale
                                        }
                                )
                            }
                            PawnStackOverlay(
                                count = group.size,
                                color = sample.color,
                                cellDp = cellDp
                            )
                        }
                    }
                }
            }

            // LAYER 4: Smooth Box-by-Box Hopping Pawn (pure GPU graphicsLayer transform — zero redraws!)
            if (activeMoveAnim != null && activeMoveAnim.waypoints.size >= 2) {
                val pts = activeMoveAnim.waypoints
                val maxIdx = (pts.size - 1).coerceAtLeast(1)
                val hopBoxSizeDp = cellDp * 1.54f
                val hopHalfPx = with(density) { hopBoxSizeDp.toPx() } * 0.5f

                key("hop_${activeMoveAnim.id}") {
                    Box(
                        modifier = Modifier
                            .size(hopBoxSizeDp)
                            .graphicsLayer {
                                val raw = moveProgress.value.coerceIn(0f, maxIdx.toFloat())
                                val segIdx = floor(raw).toInt().coerceIn(0, maxIdx - 1)
                                val localT = (raw - segIdx).coerceIn(0f, 1f)
                                val ease = localT * localT * (3f - 2f * localT)
                                val from = pts[segIdx]
                                val to = pts[segIdx + 1]
                                val gx = from.first + (to.first - from.first) * ease
                                val gy = from.second + (to.second - from.second) * ease
                                val arc = sin(localT * PI).toFloat()
                                val hopLiftPx = arc * cellPx * 0.42f
                                val stretch = 1f + arc * 0.16f

                                translationX = gx * cellPx - hopHalfPx
                                translationY = gy * cellPx - hopHalfPx - hopLiftPx
                                scaleX = 1.06f * (1f - arc * 0.05f)
                                scaleY = 1.06f * stretch
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (activeMoveAnim.pawnIds.size >= 2) {
                            GlossyPawnGlyph(
                                color = activeMoveAnim.color,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = -cellPx * 0.15f
                                        translationY = -cellPx * 0.04f
                                        scaleX = 0.88f
                                        scaleY = 0.88f
                                    }
                            )
                            GlossyPawnGlyph(
                                color = activeMoveAnim.color,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = cellPx * 0.15f
                                        translationY = cellPx * 0.04f
                                        scaleX = 0.88f
                                        scaleY = 0.88f
                                    }
                            )
                        } else {
                            GlossyPawnGlyph(
                                color = activeMoveAnim.color,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // LAYER 5: Lightweight single-shot capture / unlock / finish burst (GPU scale & opacity only!)
            if (burstEffect != null) {
                val burstSizeDp = cellDp * 2.8f
                val burstHalfPx = with(density) { burstSizeDp.toPx() } * 0.5f
                val bx = (burstEffect.cell.col + 0.5f) * cellPx - burstHalfPx
                val by = (burstEffect.cell.row + 0.5f) * cellPx - burstHalfPx
                val sparkColor = if (burstEffect.isVictory) GoldBright else burstEffect.color.highlight

                key("burst_${burstEffect.id}") {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(bx.roundToInt(), by.roundToInt()) }
                            .size(burstSizeDp)
                            .graphicsLayer {
                                val t = burstProgress.value.coerceIn(0f, 1f)
                                val s = 0.25f + 0.95f * t
                                scaleX = s
                                scaleY = s
                                alpha = (1f - t).coerceIn(0f, 1f)
                            }
                            .drawWithCache {
                                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                val maxR = size.minDimension * 0.46f
                                val count = if (burstEffect.isVictory) 14 else 8
                                val points = (0 until count).map { i ->
                                    val a = (2.0 * PI * i) / count
                                    Offset(
                                        c.x + (cos(a) * maxR * 0.78f).toFloat(),
                                        c.y + (sin(a) * maxR * 0.78f).toFloat()
                                    )
                                }
                                onDrawBehind {
                                    drawCircle(
                                        color = sparkColor.copy(alpha = 0.72f),
                                        radius = maxR * 0.58f,
                                        center = c,
                                        style = Stroke(width = 4.5f)
                                    )
                                    points.forEachIndexed { idx, pt ->
                                        drawCircle(
                                            color = if (idx % 2 == 0) GoldBright else sparkColor,
                                            radius = maxR * 0.085f,
                                            center = pt
                                        )
                                    }
                                }
                            }
                    )
                }
            }

            // LAYER 6: Crazy Mode floating surprise animation (pure GPU transform & opacity!)
            if (surpriseEffect != null) {
                val fxColor = Color(surpriseEffect.type.badgeColorHex)
                val fxSizeDp = cellDp * 2.4f
                val fxHalfPx = with(density) { fxSizeDp.toPx() } * 0.5f
                val sx = (surpriseEffect.cell.col + 0.5f) * cellPx - fxHalfPx
                val sy = (surpriseEffect.cell.row + 0.5f) * cellPx - fxHalfPx
                val icon = when (surpriseEffect.type) {
                    SurpriseType.ROCKET -> Icons.Rounded.RocketLaunch
                    SurpriseType.SHIELD -> Icons.Rounded.Shield
                    SurpriseType.BOMB -> Icons.Rounded.Whatshot
                    SurpriseType.FREEZE -> Icons.Rounded.AcUnit
                    SurpriseType.SWAP -> Icons.Rounded.SwapHoriz
                    SurpriseType.LUCKY_DICE -> Icons.Rounded.Casino
                }
                key("fx_${surpriseEffect.id}") {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(sx.roundToInt(), sy.roundToInt()) }
                            .size(fxSizeDp)
                            .graphicsLayer {
                                val t = surpriseProgress.value.coerceIn(0f, 1f)
                                val pop = if (t < 0.25f) 0.4f + (t / 0.25f) * 0.9f else 1.3f - ((t - 0.25f) / 0.75f) * 0.35f
                                scaleX = pop
                                scaleY = pop
                                alpha = if (t > 0.65f) ((1f - t) / 0.35f).coerceIn(0f, 1f) else 1f
                                translationY = when (surpriseEffect.type) {
                                    SurpriseType.ROCKET -> -t * cellPx * 1.6f
                                    SurpriseType.BOMB -> sin(t * 28f) * (1f - t) * 8f
                                    else -> -t * cellPx * 0.85f
                                }
                                rotationZ = when (surpriseEffect.type) {
                                    SurpriseType.SWAP -> t * 360f
                                    SurpriseType.FREEZE -> t * 90f
                                    SurpriseType.LUCKY_DICE -> sin(t * 14f) * 18f
                                    else -> 0f
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(cellDp * 1.45f)
                                .clip(CircleShape)
                                .background(fxColor.copy(alpha = 0.92f))
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = surpriseEffect.type.title,
                                tint = Color.White,
                                modifier = Modifier.size(cellDp * 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildRenderGroups(pawns: List<Pawn>, hiddenIds: Set<String>): List<List<Pawn>> {
    val visible = pawns.filter { it.id !in hiddenIds }
    val groups = mutableListOf<List<Pawn>>()
    val byTrack = visible.filter { it.zone == PawnZone.TRACK }.groupBy { it.trackIndex to it.color }
    groups += byTrack.values
    val byHome = visible.filter { it.zone == PawnZone.HOME_COLUMN }.groupBy { it.homeStep to it.color }
    groups += byHome.values
    visible.filter { it.zone == PawnZone.YARD || it.zone == PawnZone.FINISHED }.forEach {
        groups += listOf(it)
    }
    return groups
}

private fun multiColorCellOffset(index: Int, total: Int, cell: Float): Pair<Float, Float> {
    if (total <= 1) return 0f to 0f
    val d = cell * 0.24f
    return when (total) {
        2 -> if (index == 0) -d to -d * 0.22f else d to d * 0.22f
        3 -> when (index) {
            0 -> 0f to -d * 0.95f
            1 -> -d * 0.95f to d * 0.78f
            else -> d * 0.95f to d * 0.78f
        }
        else -> when (index % 4) {
            0 -> -d * 0.9f to -d * 0.82f
            1 -> d * 0.9f to -d * 0.82f
            2 -> -d * 0.9f to d * 0.82f
            else -> d * 0.9f to d * 0.82f
        }
    }
}

private fun sameColorStackOffset(index: Int, total: Int, unit: Float): Pair<Float, Float> {
    val d = unit * 0.20f
    return when {
        total <= 2 -> if (index == 0) -d to -d * 0.2f else d to d * 0.2f
        total == 3 -> when (index) {
            0 -> 0f to -d * 0.9f
            1 -> -d * 0.95f to d * 0.65f
            else -> d * 0.95f to d * 0.65f
        }
        total == 4 -> when (index % 4) {
            0 -> -d * 0.85f to -d * 0.75f
            1 -> d * 0.85f to -d * 0.75f
            2 -> -d * 0.85f to d * 0.75f
            else -> d * 0.85f to d * 0.75f
        }
        else -> {
            // 5..8 tokens arranged in a clean 2-row cluster inside the cell
            val cols = (total + 1) / 2
            val row = if (index < cols) 0 else 1
            val rowCount = if (row == 0) cols else total - cols
            val col = if (row == 0) index else index - cols
            val t = if (rowCount <= 1) 0f else (col.toFloat() / (rowCount - 1)) - 0.5f
            val xSpan = unit * 0.60f
            val yOffset = if (row == 0) -unit * 0.18f else unit * 0.18f
            (t * xSpan) to yOffset
        }
    }
}

/**
 * Clean flat vector crown emblem shown inside the white box of an unused corner yard
 * in 2-player or 3-player games, keeping the yard's original color vibrant and royal.
 */
@Composable
private fun UnusedYardCrownEmblem(
    color: PlayerColor,
    sizeDp: Dp,
    modifier: Modifier = Modifier
) {
    val yardFill = color.flatBoardFill()
    val yardDark = color.flatBoardDark()
    val yardHighlight = color.flatBoardHighlight()
    val crownWidth = sizeDp * 0.56f
    val crownHeight = sizeDp * 0.40f
    val labelSizeSp = (sizeDp.value * 0.135f).coerceIn(11f, 17f).sp

    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier.size(width = crownWidth, height = crownHeight)
        ) {
            val w = size.width
            val h = size.height
            val outlineW = (w * 0.048f).coerceAtLeast(1.8f)
            val baseTop = h * 0.72f
            val baseBottom = h * 0.90f
            val tipR = w * 0.072f

            // Main flat 3-point royal crown silhouette
            val crownPath = Path().apply {
                moveTo(w * 0.11f, baseTop)
                lineTo(w * 0.07f, h * 0.30f)
                lineTo(w * 0.31f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.69f, h * 0.50f)
                lineTo(w * 0.93f, h * 0.30f)
                lineTo(w * 0.89f, baseTop)
                close()
            }
            drawPath(path = crownPath, color = yardFill)

            // Crisp left-facet highlight matching the flat glossy board style
            val leftHighlight = Path().apply {
                moveTo(w * 0.14f, baseTop - h * 0.03f)
                lineTo(w * 0.11f, h * 0.36f)
                lineTo(w * 0.32f, h * 0.54f)
                lineTo(w * 0.50f, h * 0.21f)
                lineTo(w * 0.44f, baseTop - h * 0.03f)
                close()
            }
            drawPath(path = leftHighlight, color = yardHighlight.copy(alpha = 0.42f))

            drawPath(
                path = crownPath,
                color = yardDark,
                style = Stroke(width = outlineW, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )

            // Gold crown base band
            val bandTopLeft = Offset(w * 0.11f, baseTop)
            val bandSize = Size(w * 0.78f, baseBottom - baseTop)
            val bandRadius = CornerRadius(h * 0.06f, h * 0.06f)
            drawRoundRect(
                color = GoldBright,
                topLeft = bandTopLeft,
                size = bandSize,
                cornerRadius = bandRadius
            )
            drawRoundRect(
                color = yardDark,
                topLeft = bandTopLeft,
                size = bandSize,
                cornerRadius = bandRadius,
                style = Stroke(width = outlineW)
            )

            // Small crisp jewels on the gold band
            val bandCy = (baseTop + baseBottom) / 2f
            val jewelR = (bandSize.height * 0.22f).coerceAtLeast(1.8f)
            drawCircle(color = yardFill, radius = jewelR, center = Offset(w * 0.50f, bandCy))
            drawCircle(color = Color.White, radius = jewelR * 0.85f, center = Offset(w * 0.28f, bandCy))
            drawCircle(color = Color.White, radius = jewelR * 0.85f, center = Offset(w * 0.72f, bandCy))

            // Round gold finial pearls on the three crown peaks
            val tips = listOf(
                Offset(w * 0.07f, h * 0.28f),
                Offset(w * 0.50f, h * 0.12f),
                Offset(w * 0.93f, h * 0.28f)
            )
            tips.forEach { tip ->
                drawCircle(color = GoldBright, radius = tipR, center = tip)
                drawCircle(
                    color = yardDark,
                    radius = tipR,
                    center = tip,
                    style = Stroke(width = outlineW * 0.85f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = tipR * 0.30f,
                    center = Offset(tip.x - tipR * 0.28f, tip.y - tipR * 0.28f)
                )
            }
        }

        Spacer(modifier = Modifier.height(sizeDp * 0.055f))

        Text(
            text = "Royal Ludo",
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = labelSizeSp,
            lineHeight = labelSizeSp * 1.08f,
            color = yardDark,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}

