package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.engine.BoardGeometry
import com.example.engine.LudoEngine
import com.example.model.GameState
import com.example.model.PlayerColor
import com.example.model.SurpriseType
import com.example.model.TurnPhase
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.SafeStarGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Flat, bright, high-contrast board palette (inspired by classic print Ludo styling)
internal fun PlayerColor.flatBoardFill(): Color = when (this) {
    PlayerColor.RED -> Color(0xFFEF1A1A)
    PlayerColor.GREEN -> Color(0xFF33A300)
    PlayerColor.YELLOW -> Color(0xFFFFC107)
    PlayerColor.BLUE -> Color(0xFF0088FF)
}

internal fun PlayerColor.flatBoardHighlight(): Color = when (this) {
    PlayerColor.RED -> Color(0xFFFF7A7A)
    PlayerColor.GREEN -> Color(0xFF84F03C)
    PlayerColor.YELLOW -> Color(0xFFFFF176)
    PlayerColor.BLUE -> Color(0xFF70CEFF)
}

internal fun PlayerColor.flatBoardDark(): Color = when (this) {
    PlayerColor.RED -> Color(0xFFA80D0D)
    PlayerColor.GREEN -> Color(0xFF1E6300)
    PlayerColor.YELLOW -> Color(0xFFB88400)
    PlayerColor.BLUE -> Color(0xFF0051A8)
}

private val BoardGridStroke = Color(0xFF232830)
private val NeutralSafeSquare = Color(0xFFA8B0BA)
private val InactiveYardFill = Color(0xFF9AA4B2)

/**
 * Clean, sharp, flat vector art for the 15x15 Ludo board.
 * Rendered inside drawWithCache so animating pawns never trigger board redraws.
 */
internal fun DrawScope.drawCrispBoardGrid(
    cell: Float,
    @Suppress("UNUSED_PARAMETER") palette: BoardPalette,
    state: GameState
) {
    val borderW = (cell * 0.036f).coerceAtLeast(1.35f)

    // 1. Pure white outer track boxes with thin dark borders
    BoardGeometry.OUTER_TRACK.forEachIndexed { idx, coord ->
        val tl = Offset(coord.col * cell, coord.row * cell)
        val startOwner = BoardGeometry.startOwner(idx)
        val isSafe = LudoEngine.isSafeSquare(idx, state.rules)

        val tileFill = when {
            startOwner != null -> startOwner.flatBoardFill()
            isSafe -> NeutralSafeSquare
            else -> Color.White
        }
        drawRect(color = tileFill, topLeft = tl, size = Size(cell, cell))

        // Thin, crisp dark border around every track box
        drawRect(
            color = BoardGridStroke,
            topLeft = tl,
            size = Size(cell, cell),
            style = Stroke(width = borderW)
        )

        // Clean pure-white 5-point star on safe squares
        if (isSafe) {
            drawWhiteFivePointStar(
                center = Offset(tl.x + cell * 0.5f, tl.y + cell * 0.5f),
                outerRadius = cell * 0.34f
            )
        }

        // Small clean colored chevron arrow at home entry squares
        val arrowColor = when (idx) {
            50 -> PlayerColor.RED.flatBoardFill()
            11 -> PlayerColor.GREEN.flatBoardFill()
            24 -> PlayerColor.YELLOW.flatBoardFill()
            37 -> PlayerColor.BLUE.flatBoardFill()
            else -> null
        }
        if (arrowColor != null) {
            val dirAngle = when (idx) {
                50 -> 0f
                11 -> 90f
                24 -> 180f
                else -> 270f
            }
            drawCleanChevronArrow(
                center = Offset(tl.x + cell * 0.5f, tl.y + cell * 0.5f),
                radius = cell * 0.23f,
                angleDeg = dirAngle,
                color = arrowColor,
                strokeWidth = (cell * 0.095f).coerceAtLeast(2.2f)
            )
        }

        // Crazy Mode surprise medallion on outer track square (when enabled)
        val surprise = if (state.rules.crazyModeEnabled) state.surpriseTiles[idx] else null
        if (surprise != null) {
            drawSurpriseBadge(
                center = Offset(tl.x + cell * 0.5f, tl.y + cell * 0.5f),
                radius = cell * 0.36f,
                type = surprise
            )
        }
    }

    // 2. Clean solid flat colored Home Columns with thin dark borders
    BoardGeometry.HOME_COLUMNS.forEach { (color, cells) ->
        val fill = color.flatBoardFill()
        cells.forEach { coord ->
            val tl = Offset(coord.col * cell, coord.row * cell)
            drawRect(color = fill, topLeft = tl, size = Size(cell, cell))
            drawRect(
                color = BoardGridStroke,
                topLeft = tl,
                size = Size(cell, cell),
                style = Stroke(width = borderW)
            )
        }
    }
}

internal fun DrawScope.drawCrispCornerYards(
    cell: Float,
    @Suppress("UNUSED_PARAMETER") palette: BoardPalette,
    state: GameState
) {
    val activeColors = state.players.map { it.color }.toSet()
    val borderW = (cell * 0.036f).coerceAtLeast(1.35f)
    val yards = listOf(
        Triple(PlayerColor.RED, 0f, 0f),
        Triple(PlayerColor.GREEN, 9f, 0f),
        Triple(PlayerColor.YELLOW, 9f, 9f),
        Triple(PlayerColor.BLUE, 0f, 9f)
    )

    yards.forEach { (color, col, row) ->
        val tl = Offset(col * cell, row * cell)
        val yardSize = cell * 6f
        val isActive = color in activeColors
        val yardFill = if (isActive) color.flatBoardFill() else InactiveYardFill

        // Solid flat color yard square
        drawRect(color = yardFill, topLeft = tl, size = Size(yardSize, yardSize))

        // Crisp subtle divider border separating yard from track
        drawRect(
            color = BoardGridStroke.copy(alpha = 0.55f),
            topLeft = tl,
            size = Size(yardSize, yardSize),
            style = Stroke(width = borderW)
        )

        // Large pure white rounded box inside each yard (fits 1 to 8 tokens cleanly)
        val pad = cell * 0.72f
        val innerCorner = CornerRadius(cell * 1.15f, cell * 1.15f)
        val innerTopLeft = Offset(tl.x + pad, tl.y + pad)
        val innerSize = Size(yardSize - pad * 2f, yardSize - pad * 2f)
        drawRoundRect(
            color = Color.White,
            topLeft = innerTopLeft,
            size = innerSize,
            cornerRadius = innerCorner
        )
    }
}

internal fun DrawScope.drawCrispCenterHomePrism(
    cell: Float,
    @Suppress("UNUSED_PARAMETER") palette: BoardPalette,
    @Suppress("UNUSED_PARAMETER") state: GameState
) {
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val cx = 7.5f * cell
    val cy = 7.5f * cell
    val borderW = (cell * 0.042f).coerceAtLeast(1.5f)

    // Four clean flat bright colored triangles meeting at center
    val triangles = listOf(
        Triple(PlayerColor.RED.flatBoardFill(), Offset(left, top), Offset(left, bottom)),
        Triple(PlayerColor.GREEN.flatBoardFill(), Offset(left, top), Offset(right, top)),
        Triple(PlayerColor.YELLOW.flatBoardFill(), Offset(right, top), Offset(right, bottom)),
        Triple(PlayerColor.BLUE.flatBoardFill(), Offset(left, bottom), Offset(right, bottom))
    )

    triangles.forEach { (fill, p1, p2) ->
        val path = Path().apply {
            moveTo(cx, cy)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            close()
        }
        drawPath(path = path, color = fill)
        drawPath(path = path, color = BoardGridStroke, style = Stroke(width = borderW))
    }

    // Crisp outer border around the center square
    drawRect(
        color = BoardGridStroke,
        topLeft = Offset(left, top),
        size = Size(cell * 3f, cell * 3f),
        style = Stroke(width = borderW)
    )
}

private fun DrawScope.drawWhiteFivePointStar(
    center: Offset,
    outerRadius: Float
) {
    val points = 5
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (i * PI / points) - PI / 2.0
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = Color.White)
}

private fun DrawScope.drawCleanChevronArrow(
    center: Offset,
    radius: Float,
    angleDeg: Float,
    color: Color,
    strokeWidth: Float
) {
    val rad = angleDeg * PI / 180.0
    val ca = cos(rad).toFloat()
    val sa = sin(rad).toFloat()
    fun rot(x: Float, y: Float) = Offset(
        center.x + x * ca - y * sa,
        center.y + x * sa + y * ca
    )
    val path = Path().apply {
        val top = rot(-radius * 0.55f, -radius * 0.85f)
        val tip = rot(radius * 0.65f, 0f)
        val bot = rot(-radius * 0.55f, radius * 0.85f)
        moveTo(top.x, top.y)
        lineTo(tip.x, tip.y)
        lineTo(bot.x, bot.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )
    )
}

internal fun DrawScope.drawFacetedStar(
    center: Offset,
    outerRadius: Float,
    fillColor: Color,
    strokeColor: Color
) {
    val points = 8
    val innerRadius = outerRadius * 0.43f
    val shadowPath = Path()
    val path = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (i * PI / points) - PI / 2.0
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) {
            path.moveTo(x, y)
            shadowPath.moveTo(x, y + outerRadius * 0.12f)
        } else {
            path.lineTo(x, y)
            shadowPath.lineTo(x, y + outerRadius * 0.12f)
        }
    }
    path.close()
    shadowPath.close()
    drawPath(shadowPath, Color.Black.copy(alpha = 0.25f))
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color.White, fillColor, GoldDeep.copy(alpha = 0.90f)),
            center = Offset(center.x - outerRadius * 0.22f, center.y - outerRadius * 0.22f),
            radius = outerRadius * 1.35f
        )
    )
    drawPath(path, strokeColor.copy(alpha = 0.92f), style = Stroke(width = 1.4f))
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = outerRadius * 0.13f,
        center = center
    )
}

internal fun DrawScope.drawEntryArrow(
    center: Offset,
    radius: Float,
    angleDeg: Float,
    color: Color
) {
    val rad = angleDeg * PI / 180.0
    val ca = cos(rad).toFloat()
    val sa = sin(rad).toFloat()
    fun rot(x: Float, y: Float) = Offset(
        center.x + x * ca - y * sa,
        center.y + x * sa + y * ca
    )
    val path = Path().apply {
        moveTo(rot(radius, 0f).x, rot(radius, 0f).y)
        lineTo(rot(-radius * 0.55f, -radius * 0.72f).x, rot(-radius * 0.55f, -radius * 0.72f).y)
        lineTo(rot(-radius * 0.18f, 0f).x, rot(-radius * 0.18f, 0f).y)
        lineTo(rot(-radius * 0.55f, radius * 0.72f).x, rot(-radius * 0.55f, radius * 0.72f).y)
        close()
    }
    drawPath(path, color.copy(alpha = 0.95f))
    drawPath(path, GoldBright.copy(alpha = 0.85f), style = Stroke(width = 1.3f))
}

internal fun DrawScope.drawPadlockEmblem(
    center: Offset,
    radius: Float,
    color: Color
) {
    drawCircle(Color(0xFF1A0F08).copy(alpha = 0.88f), radius * 1.18f, center)
    drawCircle(GoldBright, radius * 1.18f, center, style = Stroke(width = 1.7f))
    // Shackle
    drawArc(
        color = GoldBright,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.42f, center.y - radius * 0.72f),
        size = Size(radius * 0.84f, radius * 0.82f),
        style = Stroke(width = radius * 0.24f)
    )
    // Lock body
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - radius * 0.56f, center.y - radius * 0.12f),
        size = Size(radius * 1.12f, radius * 0.86f),
        cornerRadius = CornerRadius(radius * 0.20f, radius * 0.20f)
    )
    drawCircle(GoldBright, radius * 0.16f, Offset(center.x, center.y + radius * 0.30f))
}

internal fun DrawScope.drawSurpriseBadge(
    center: Offset,
    radius: Float,
    type: SurpriseType
) {
    val badgeColor = Color(type.badgeColorHex)
    // Crisp dark shadow under circular token badge
    drawCircle(Color.Black.copy(alpha = 0.28f), radius * 1.06f, Offset(center.x, center.y + radius * 0.10f))
    // Jewel radial coin fill
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.90f), badgeColor, badgeColor.copy(alpha = 0.92f)),
            center = Offset(center.x - radius * 0.26f, center.y - radius * 0.26f),
            radius = radius * 1.38f
        ),
        radius = radius,
        center = center
    )
    drawCircle(Color.White, radius, center, style = Stroke(width = (radius * 0.14f).coerceAtLeast(1.4f)))
    drawCircle(Color(0xFF141824).copy(alpha = 0.72f), radius * 1.06f, center, style = Stroke(width = 1.6f))

    val s = radius * 0.58f
    when (type) {
        SurpriseType.ROCKET -> {
            val rocket = Path().apply {
                moveTo(center.x, center.y - s * 1.05f)
                lineTo(center.x + s * 0.55f, center.y + s * 0.25f)
                lineTo(center.x + s * 0.20f, center.y + s * 0.25f)
                lineTo(center.x + s * 0.20f, center.y + s * 0.85f)
                lineTo(center.x - s * 0.20f, center.y + s * 0.85f)
                lineTo(center.x - s * 0.20f, center.y + s * 0.25f)
                lineTo(center.x - s * 0.55f, center.y + s * 0.25f)
                close()
            }
            drawPath(rocket, Color.White)
        }
        SurpriseType.SHIELD -> {
            val shield = Path().apply {
                moveTo(center.x, center.y - s * 0.88f)
                lineTo(center.x + s * 0.72f, center.y - s * 0.45f)
                lineTo(center.x + s * 0.58f, center.y + s * 0.30f)
                lineTo(center.x, center.y + s * 0.92f)
                lineTo(center.x - s * 0.58f, center.y + s * 0.30f)
                lineTo(center.x - s * 0.72f, center.y - s * 0.45f)
                close()
            }
            drawPath(shield, Color.White)
        }
        SurpriseType.BOMB -> {
            drawCircle(Color(0xFF1F1616), s * 0.68f, Offset(center.x, center.y + s * 0.14f))
            drawLine(
                color = GoldBright,
                start = Offset(center.x + s * 0.24f, center.y - s * 0.38f),
                end = Offset(center.x + s * 0.56f, center.y - s * 0.76f),
                strokeWidth = (radius * 0.18f).coerceAtLeast(1.8f)
            )
            drawCircle(Color(0xFFFFEE58), s * 0.24f, Offset(center.x + s * 0.62f, center.y - s * 0.82f))
        }
        SurpriseType.FREEZE -> {
            val strokeW = (radius * 0.16f).coerceAtLeast(1.6f)
            for (k in 0 until 3) {
                val angle = (k * PI / 3.0)
                val dx = (cos(angle) * s * 0.90f).toFloat()
                val dy = (sin(angle) * s * 0.90f).toFloat()
                drawLine(Color.White, Offset(center.x - dx, center.y - dy), Offset(center.x + dx, center.y + dy), strokeW)
            }
            drawCircle(Color.White, s * 0.22f, center)
        }
        SurpriseType.SWAP -> {
            val strokeW = (radius * 0.16f).coerceAtLeast(1.6f)
            // Top right-pointing arrow
            drawLine(Color.White, Offset(center.x - s * 0.68f, center.y - s * 0.32f), Offset(center.x + s * 0.56f, center.y - s * 0.32f), strokeW)
            drawLine(Color.White, Offset(center.x + s * 0.26f, center.y - s * 0.64f), Offset(center.x + s * 0.62f, center.y - s * 0.32f), strokeW)
            // Bottom left-pointing arrow
            drawLine(Color.White, Offset(center.x + s * 0.68f, center.y + s * 0.32f), Offset(center.x - s * 0.56f, center.y + s * 0.32f), strokeW)
            drawLine(Color.White, Offset(center.x - s * 0.26f, center.y + s * 0.64f), Offset(center.x - s * 0.62f, center.y + s * 0.32f), strokeW)
        }
        SurpriseType.LUCKY_DICE -> {
            val d = s * 0.68f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(center.x - d, center.y - d),
                size = Size(d * 2f, d * 2f),
                cornerRadius = CornerRadius(d * 0.35f, d * 0.35f)
            )
            val pipR = d * 0.24f
            drawCircle(Color(0xFF6A4800), pipR, Offset(center.x - d * 0.42f, center.y - d * 0.42f))
            drawCircle(Color(0xFF6A4800), pipR, Offset(center.x + d * 0.42f, center.y + d * 0.42f))
            drawCircle(Color(0xFFFF1744), pipR, center)
        }
    }
}
