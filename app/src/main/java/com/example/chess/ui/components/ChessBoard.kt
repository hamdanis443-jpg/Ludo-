package com.example.chess.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessTheme
import com.example.chess.model.Piece
import com.example.chess.model.Square
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class BoardArrow(
    val from: Square,
    val to: Square,
    val color: Color
)

/**
 * High-framerate 2-layer interactive Chessboard supporting Royal Blue & Wooden themes,
 * crisp coordinates, last-move & check highlights, legal-move dots/rings, smooth piece sliding,
 * board flipping, and hint/review arrows.
 */
@Composable
fun ChessBoard(
    board: List<Piece?>,
    theme: ChessTheme,
    flipped: Boolean,
    selectedSquare: Square?,
    legalMoves: List<ChessMove>,
    lastMove: ChessMove?,
    checkedKingSquare: Square?,
    highlightSquares: List<Square> = emptyList(),
    arrows: List<BoardArrow> = emptyList(),
    enabled: Boolean = true,
    onSquareTap: (Square) -> Unit,
    modifier: Modifier = Modifier
) {
    // Rich maple & walnut wood squares inside a thick sculpted mahogany-walnut frame with gold trim
    val lightSquare = Color(0xFFF0D2A2)
    val darkSquare = Color(0xFF8C5327)
    val lightGrain = Color(0xFFDAB176).copy(alpha = 0.24f)
    val darkGrain = Color(0xFF5C3213).copy(alpha = 0.30f)
    val frameLight = Color(0xFF6B3E1E)
    val frameDark = Color(0xFF2B1609)
    val frameTrim = Color(0xFFF7D36B)
    val lastMoveLight = Color(0xFFF8D866).copy(alpha = 0.56f)
    val lastMoveDark = Color(0xFFEFC13E).copy(alpha = 0.48f)
    val selectedColor = Color(0xFFFFD452).copy(alpha = 0.72f)
    val highlightAccent = Color(0xFF38BDF8).copy(alpha = 0.42f)

    // Smooth sliding animation for the last moved piece
    val slideProgress = remember { Animatable(1f) }
    val animatedMoveKey = lastMove?.toUci()
    LaunchedEffect(animatedMoveKey) {
        if (animatedMoveKey != null) {
            slideProgress.snapTo(0f)
            slideProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            )
        }
    }

    val legalTargets = remember(legalMoves) { legalMoves.associateBy { it.to } }
    val coordPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(frameLight, Color(0xFF4A2811), frameDark, Color(0xFF42220E))
                )
            )
            .border(
                width = 2.8.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFEB9C), frameTrim, Color(0xFFA87721), frameTrim)
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.8.dp, frameTrim.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
            .testTag("chess_board")
    ) {
        // Layer 1: Static rich wood squares with subtle grain, crisp dark edge line, coordinates & highlights
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / 8f
            coordPaint.textSize = cell * 0.21f

            for (vr in 0..7) {
                for (vc in 0..7) {
                    val row = if (flipped) 7 - vr else vr
                    val col = if (flipped) 7 - vc else vc
                    val sq = Square(row, col)
                    val isLight = (row + col) % 2 == 0
                    val x = vc * cell
                    val y = vr * cell

                    drawRect(
                        color = if (isLight) lightSquare else darkSquare,
                        topLeft = Offset(x, y),
                        size = Size(cell, cell)
                    )

                    // Subtle horizontal wood grain streaks for authentic carved wood feel
                    val grainColor = if (isLight) lightGrain else darkGrain
                    val seed = ((row * 7 + col * 13) % 5) * 0.04f
                    drawLine(
                        color = grainColor,
                        start = Offset(x, y + cell * (0.24f + seed)),
                        end = Offset(x + cell, y + cell * (0.20f + seed)),
                        strokeWidth = 1.6f
                    )
                    drawLine(
                        color = grainColor,
                        start = Offset(x, y + cell * (0.58f - seed * 0.5f)),
                        end = Offset(x + cell, y + cell * (0.64f - seed * 0.5f)),
                        strokeWidth = 2.0f
                    )
                    drawLine(
                        color = grainColor.copy(alpha = grainColor.alpha * 0.7f),
                        start = Offset(x, y + cell * 0.83f),
                        end = Offset(x + cell, y + cell * 0.80f),
                        strokeWidth = 1.3f
                    )

                    // Diagonal satin lacquer sheen per square
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isLight) 0.16f else 0.08f),
                                Color.Black.copy(alpha = if (isLight) 0.04f else 0.12f)
                            ),
                            start = Offset(x, y),
                            end = Offset(x + cell, y + cell)
                        ),
                        topLeft = Offset(x, y),
                        size = Size(cell, cell)
                    )

                    // Subtle crisp inlay seam between wood squares
                    drawRect(
                        color = Color(0xFF2B180B).copy(alpha = 0.28f),
                        topLeft = Offset(x, y),
                        size = Size(cell, cell),
                        style = Stroke(width = 1.0f)
                    )

                    if (sq in highlightSquares) {
                        drawRect(color = highlightAccent, topLeft = Offset(x, y), size = Size(cell, cell))
                    }

                    if (lastMove != null && (sq == lastMove.from || sq == lastMove.to)) {
                        drawRect(
                            color = if (isLight) lastMoveLight else lastMoveDark,
                            topLeft = Offset(x, y),
                            size = Size(cell, cell)
                        )
                    }

                    if (selectedSquare == sq) {
                        drawRect(color = selectedColor, topLeft = Offset(x, y), size = Size(cell, cell))
                        drawRect(
                            color = Color(0xFFFFF3B0),
                            topLeft = Offset(x + 1.5f, y + 1.5f),
                            size = Size(cell - 3f, cell - 3f),
                            style = Stroke(width = 3f)
                        )
                    }

                    if (checkedKingSquare == sq) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF2E4C).copy(alpha = 0.92f),
                                    Color(0xFFD5001E).copy(alpha = 0.55f),
                                    Color.Transparent
                                ),
                                center = Offset(x + cell * 0.5f, y + cell * 0.5f),
                                radius = cell * 0.62f
                            ),
                            center = Offset(x + cell * 0.5f, y + cell * 0.5f),
                            radius = cell * 0.62f
                        )
                    }

                    // High-contrast coordinates on left & bottom edges
                    val coordColor = if (isLight) darkSquare else lightSquare
                    if (vc == 0) {
                        coordPaint.color = android.graphics.Color.argb(
                            235,
                            (coordColor.red * 255).toInt(),
                            (coordColor.green * 255).toInt(),
                            (coordColor.blue * 255).toInt()
                        )
                        coordPaint.textAlign = Paint.Align.LEFT
                        drawContext.canvas.nativeCanvas.drawText(
                            "${8 - row}",
                            x + cell * 0.08f,
                            y + cell * 0.25f,
                            coordPaint
                        )
                    }
                    if (vr == 7) {
                        coordPaint.color = android.graphics.Color.argb(
                            235,
                            (coordColor.red * 255).toInt(),
                            (coordColor.green * 255).toInt(),
                            (coordColor.blue * 255).toInt()
                        )
                        coordPaint.textAlign = Paint.Align.RIGHT
                        drawContext.canvas.nativeCanvas.drawText(
                            "${'a' + col}",
                            x + cell * 0.92f,
                            y + cell * 0.92f,
                            coordPaint
                        )
                    }
                }
            }
        }

        // Layer 2: Dynamic animated pieces, legal move hints, arrows, and tap input
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled, flipped) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val cell = size.width / 8f
                        val vc = (offset.x / cell).toInt().coerceIn(0, 7)
                        val vr = (offset.y / cell).toInt().coerceIn(0, 7)
                        val row = if (flipped) 7 - vr else vr
                        val col = if (flipped) 7 - vc else vc
                        onSquareTap(Square(row, col))
                    }
                }
        ) {
            val cell = size.width / 8f
            val t = slideProgress.value

            // Draw stationary pieces first, then the sliding piece on top
            var slidingPiece: Piece? = null
            var slidingCenter: Offset? = null
            var slidingScale = 1f

            for (row in 0..7) {
                for (col in 0..7) {
                    val sq = Square(row, col)
                    val piece = board.getOrNull(sq.index) ?: continue
                    val targetCenter = squareCenter(sq, cell, flipped)

                    if (lastMove != null && sq == lastMove.to && t < 1f) {
                        val fromCenter = squareCenter(lastMove.from, cell, flipped)
                        slidingPiece = piece
                        slidingCenter = Offset(
                            x = fromCenter.x + (targetCenter.x - fromCenter.x) * t,
                            y = fromCenter.y + (targetCenter.y - fromCenter.y) * t
                        )
                        // Subtle lift while sliding
                        slidingScale = 1f + sin(t * Math.PI).toFloat() * 0.12f
                    } else {
                        val isSelected = selectedSquare == sq
                        drawChessPiece(
                            type = piece.type,
                            color = piece.color,
                            center = targetCenter,
                            cellSize = cell,
                            elevationScale = if (isSelected) 1.12f else 1f
                        )
                    }
                }
            }

            // Legal move dots & capture rings
            for ((targetSq, move) in legalTargets) {
                val c = squareCenter(targetSq, cell, flipped)
                if (move.isCapture || board.getOrNull(targetSq.index) != null) {
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = 0.85f),
                        radius = cell * 0.42f,
                        center = c,
                        style = Stroke(width = cell * 0.085f)
                    )
                } else {
                    drawCircle(
                        color = Color(0xFF0F172A).copy(alpha = 0.28f),
                        radius = cell * 0.17f,
                        center = c
                    )
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = 0.80f),
                        radius = cell * 0.13f,
                        center = c
                    )
                }
            }

            // Draw the moving piece on top of dots/stationary pieces
            if (slidingPiece != null && slidingCenter != null) {
                drawChessPiece(
                    type = slidingPiece.type,
                    color = slidingPiece.color,
                    center = slidingCenter,
                    cellSize = cell,
                    elevationScale = slidingScale
                )
            }

            // Draw hint / review arrows
            arrows.forEach { arrow ->
                drawChessArrow(
                    from = squareCenter(arrow.from, cell, flipped),
                    to = squareCenter(arrow.to, cell, flipped),
                    color = arrow.color,
                    cellSize = cell
                )
            }
        }
    }
}

private fun squareCenter(square: Square, cell: Float, flipped: Boolean): Offset {
    val vr = if (flipped) 7 - square.row else square.row
    val vc = if (flipped) 7 - square.col else square.col
    return Offset((vc + 0.5f) * cell, (vr + 0.5f) * cell)
}

private fun DrawScope.drawChessArrow(
    from: Offset,
    to: Offset,
    color: Color,
    cellSize: Float
) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val angle = atan2(dy, dx)
    val headLen = cellSize * 0.34f
    val shaftWidth = cellSize * 0.15f
    val shorten = cellSize * 0.14f

    val endX = to.x - cos(angle) * shorten
    val endY = to.y - sin(angle) * shorten
    val shaftEndX = endX - cos(angle) * headLen * 0.72f
    val shaftEndY = endY - sin(angle) * headLen * 0.72f

    // Subtle dark halo for legibility on both light and dark squares
    drawLine(
        color = Color.Black.copy(alpha = 0.30f),
        start = from,
        end = Offset(shaftEndX, shaftEndY),
        strokeWidth = shaftWidth + 4f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color.copy(alpha = 0.90f),
        start = from,
        end = Offset(shaftEndX, shaftEndY),
        strokeWidth = shaftWidth,
        cap = StrokeCap.Round
    )

    val wingAngle = Math.toRadians(34.0).toFloat()
    val headWidth = headLen * 0.92f
    val path = Path().apply {
        moveTo(endX, endY)
        lineTo(endX - cos(angle - wingAngle) * headWidth, endY - sin(angle - wingAngle) * headWidth)
        lineTo(endX - cos(angle + wingAngle) * headWidth, endY - sin(angle + wingAngle) * headWidth)
        close()
    }
    drawPath(path, color = color.copy(alpha = 0.94f))
}
