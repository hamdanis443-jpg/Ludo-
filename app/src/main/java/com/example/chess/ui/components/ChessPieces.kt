package com.example.chess.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType

/**
 * Original 3D-style Staunton vector chess pieces rendered cleanly at any DPI on Compose Canvas.
 * Ivory-Gold finish for White pieces and Obsidian-Bronze finish for Black pieces,
 * with soft contact shadows, metallic collars, and specular sheen.
 */
fun DrawScope.drawChessPiece(
    type: PieceType,
    color: PieceColor,
    center: Offset,
    cellSize: Float,
    elevationScale: Float = 1f
) {
    val isWhite = color == PieceColor.WHITE
    val s = cellSize * 0.88f * elevationScale
    val cx = center.x
    val cy = center.y

    // Strong grounded elliptical contact shadow for solid 3D weight
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = if (isWhite) 0.50f else 0.62f),
                Color.Black.copy(alpha = 0f)
            ),
            center = Offset(cx, cy + s * 0.39f),
            radius = s * 0.41f
        ),
        topLeft = Offset(cx - s * 0.40f, cy + s * 0.26f),
        size = Size(s * 0.80f, s * 0.23f)
    )

    val fillBrush = if (isWhite) {
        // Warm sculpted solid ivory white
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFFBF5E8),
                Color(0xFFE7D7BA),
                Color(0xFFCBB189)
            ),
            start = Offset(cx - s * 0.28f, cy - s * 0.44f),
            end = Offset(cx + s * 0.32f, cy + s * 0.42f)
        )
    } else {
        // Deep glossy obsidian black with subtle specular reflection band
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF474E5C),
                Color(0xFF1F232C),
                Color(0xFF0D0F14),
                Color(0xFF040507)
            ),
            start = Offset(cx - s * 0.28f, cy - s * 0.44f),
            end = Offset(cx + s * 0.32f, cy + s * 0.42f)
        )
    }

    // Crisp dark outline on ivory white; gleaming gold edge on glossy black
    val strokeColor = if (isWhite) Color(0xFF1E140B) else Color(0xFFF7D36B)
    val rimColor = if (isWhite) Color(0xFFFFFFFF).copy(alpha = 0.88f) else Color(0xFFFFF0B8).copy(alpha = 0.65f)
    val collarColor = if (isWhite) Color(0xFFC99B3E) else Color(0xFFF2C859)
    val strokeWidth = (s * if (isWhite) 0.044f else 0.042f).coerceAtLeast(1.6f)

    // Helper for silhouette drawing with clean rim & bold crisp outline
    fun paintSilhouette(path: Path) {
        drawPath(path, brush = fillBrush)
        drawPath(
            path,
            color = strokeColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Standard sculpted pedestal base shared by every piece for cohesive Staunton proportions
    val baseY = cy + s * 0.35f
    fun drawPedestal(widthFactor: Float) {
        val bw = s * widthFactor
        val bh = s * 0.105f
        val basePath = Path().apply {
            moveTo(cx - bw * 0.5f, baseY)
            quadraticTo(cx - bw * 0.48f, baseY - bh * 1.1f, cx - bw * 0.34f, baseY - bh * 1.15f)
            lineTo(cx + bw * 0.34f, baseY - bh * 1.15f)
            quadraticTo(cx + bw * 0.48f, baseY - bh * 1.1f, cx + bw * 0.5f, baseY)
            quadraticTo(cx, baseY + bh * 0.68f, cx - bw * 0.5f, baseY)
            close()
        }
        paintSilhouette(basePath)
        // Gold decorative collar stripe
        drawLine(
            color = collarColor.copy(alpha = if (isWhite) 0.82f else 0.96f),
            start = Offset(cx - bw * 0.34f, baseY - bh * 0.78f),
            end = Offset(cx + bw * 0.34f, baseY - bh * 0.78f),
            strokeWidth = (s * 0.025f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }

    when (type) {
        PieceType.PAWN -> {
            drawPedestal(0.60f)
            val body = Path().apply {
                moveTo(cx - s * 0.21f, baseY - s * 0.09f)
                quadraticTo(cx - s * 0.14f, cy - s * 0.04f, cx - s * 0.08f, cy - s * 0.10f)
                lineTo(cx + s * 0.08f, cy - s * 0.10f)
                quadraticTo(cx + s * 0.14f, cy - s * 0.04f, cx + s * 0.21f, baseY - s * 0.09f)
                close()
            }
            paintSilhouette(body)
            // Collar ring
            drawRoundRect(
                color = collarColor,
                topLeft = Offset(cx - s * 0.125f, cy - s * 0.12f),
                size = Size(s * 0.25f, s * 0.055f),
                cornerRadius = CornerRadius(s * 0.03f, s * 0.03f)
            )
            // Spherical head
            val headR = s * 0.155f
            val headCenter = Offset(cx, cy - s * 0.23f)
            drawCircle(brush = fillBrush, radius = headR, center = headCenter)
            drawCircle(color = strokeColor, radius = headR, center = headCenter, style = Stroke(strokeWidth))
            // Specular highlight
            drawCircle(
                color = rimColor,
                radius = headR * 0.32f,
                center = Offset(cx - headR * 0.36f, headCenter.y - headR * 0.32f)
            )
        }

        PieceType.ROOK -> {
            drawPedestal(0.68f)
            val body = Path().apply {
                moveTo(cx - s * 0.24f, baseY - s * 0.09f)
                lineTo(cx - s * 0.17f, cy - s * 0.14f)
                lineTo(cx - s * 0.25f, cy - s * 0.22f)
                lineTo(cx - s * 0.25f, cy - s * 0.38f)
                lineTo(cx - s * 0.14f, cy - s * 0.38f)
                lineTo(cx - s * 0.14f, cy - s * 0.29f)
                lineTo(cx - s * 0.06f, cy - s * 0.29f)
                lineTo(cx - s * 0.06f, cy - s * 0.38f)
                lineTo(cx + s * 0.06f, cy - s * 0.38f)
                lineTo(cx + s * 0.06f, cy - s * 0.29f)
                lineTo(cx + s * 0.14f, cy - s * 0.29f)
                lineTo(cx + s * 0.14f, cy - s * 0.38f)
                lineTo(cx + s * 0.25f, cy - s * 0.38f)
                lineTo(cx + s * 0.25f, cy - s * 0.22f)
                lineTo(cx + s * 0.17f, cy - s * 0.14f)
                lineTo(cx + s * 0.24f, baseY - s * 0.09f)
                close()
            }
            paintSilhouette(body)
            drawLine(
                color = collarColor,
                start = Offset(cx - s * 0.18f, cy - s * 0.15f),
                end = Offset(cx + s * 0.18f, cy - s * 0.15f),
                strokeWidth = strokeWidth * 1.1f,
                cap = StrokeCap.Round
            )
            // Vertical specular sheen
            drawLine(
                color = rimColor,
                start = Offset(cx - s * 0.11f, cy - s * 0.06f),
                end = Offset(cx - s * 0.15f, baseY - s * 0.16f),
                strokeWidth = strokeWidth * 1.4f,
                cap = StrokeCap.Round
            )
        }

        PieceType.KNIGHT -> {
            drawPedestal(0.68f)
            val horse = Path().apply {
                moveTo(cx - s * 0.23f, baseY - s * 0.09f)
                cubicTo(cx - s * 0.24f, cy + s * 0.06f, cx - s * 0.08f, cy - s * 0.03f, cx - s * 0.09f, cy - s * 0.09f)
                lineTo(cx - s * 0.20f, cy - s * 0.05f)
                quadraticTo(cx - s * 0.30f, cy - s * 0.09f, cx - s * 0.27f, cy - s * 0.19f)
                lineTo(cx - s * 0.10f, cy - s * 0.33f)
                lineTo(cx - s * 0.06f, cy - s * 0.42f)
                lineTo(cx + s * 0.02f, cy - s * 0.35f)
                lineTo(cx + s * 0.09f, cy - s * 0.41f)
                cubicTo(cx + s * 0.25f, cy - s * 0.32f, cx + s * 0.29f, cy - s * 0.04f, cx + s * 0.23f, baseY - s * 0.09f)
                close()
            }
            paintSilhouette(horse)
            // Sculpted mane highlight
            val mane = Path().apply {
                moveTo(cx + s * 0.08f, cy - s * 0.30f)
                quadraticTo(cx + s * 0.19f, cy - s * 0.14f, cx + s * 0.15f, baseY - s * 0.16f)
            }
            drawPath(mane, color = collarColor, style = Stroke(strokeWidth * 1.1f, cap = StrokeCap.Round))
            // Eye dot
            drawCircle(
                color = if (isWhite) Color(0xFF3E2B15) else Color(0xFFF3CF6B),
                radius = s * 0.026f,
                center = Offset(cx - s * 0.09f, cy - s * 0.23f)
            )
            // Specular forehead curve
            drawLine(
                color = rimColor,
                start = Offset(cx - s * 0.21f, cy - s * 0.17f),
                end = Offset(cx - s * 0.07f, cy - s * 0.30f),
                strokeWidth = strokeWidth * 1.2f,
                cap = StrokeCap.Round
            )
        }

        PieceType.BISHOP -> {
            drawPedestal(0.64f)
            val body = Path().apply {
                moveTo(cx - s * 0.22f, baseY - s * 0.09f)
                quadraticTo(cx - s * 0.16f, cy + s * 0.02f, cx - s * 0.08f, cy - s * 0.06f)
                lineTo(cx + s * 0.08f, cy - s * 0.06f)
                quadraticTo(cx + s * 0.16f, cy + s * 0.02f, cx + s * 0.22f, baseY - s * 0.09f)
                close()
            }
            paintSilhouette(body)
            // Mitre head
            val head = Path().apply {
                moveTo(cx, cy - s * 0.39f)
                cubicTo(cx + s * 0.20f, cy - s * 0.28f, cx + s * 0.19f, cy - s * 0.09f, cx + s * 0.09f, cy - s * 0.06f)
                lineTo(cx - s * 0.09f, cy - s * 0.06f)
                cubicTo(cx - s * 0.19f, cy - s * 0.09f, cx - s * 0.20f, cy - s * 0.28f, cx, cy - s * 0.39f)
                close()
            }
            paintSilhouette(head)
            // Diagonal mitre slit
            drawLine(
                color = collarColor,
                start = Offset(cx - s * 0.01f, cy - s * 0.28f),
                end = Offset(cx + s * 0.10f, cy - s * 0.17f),
                strokeWidth = strokeWidth * 1.15f,
                cap = StrokeCap.Round
            )
            // Collar & finial
            drawRoundRect(
                color = collarColor,
                topLeft = Offset(cx - s * 0.125f, cy - s * 0.08f),
                size = Size(s * 0.25f, s * 0.052f),
                cornerRadius = CornerRadius(s * 0.03f, s * 0.03f)
            )
            drawCircle(brush = fillBrush, radius = s * 0.048f, center = Offset(cx, cy - s * 0.415f))
            drawCircle(color = strokeColor, radius = s * 0.048f, center = Offset(cx, cy - s * 0.415f), style = Stroke(strokeWidth * 0.9f))
            // Sheen
            drawLine(
                color = rimColor,
                start = Offset(cx - s * 0.07f, cy - s * 0.30f),
                end = Offset(cx - s * 0.11f, cy - s * 0.16f),
                strokeWidth = strokeWidth * 1.2f,
                cap = StrokeCap.Round
            )
        }

        PieceType.QUEEN -> {
            drawPedestal(0.72f)
            val body = Path().apply {
                moveTo(cx - s * 0.25f, baseY - s * 0.09f)
                quadraticTo(cx - s * 0.18f, cy + s * 0.02f, cx - s * 0.13f, cy - s * 0.05f)
                lineTo(cx - s * 0.28f, cy - s * 0.29f)
                lineTo(cx - s * 0.13f, cy - s * 0.17f)
                lineTo(cx - s * 0.14f, cy - s * 0.36f)
                lineTo(cx - s * 0.04f, cy - s * 0.19f)
                lineTo(cx, cy - s * 0.40f)
                lineTo(cx + s * 0.04f, cy - s * 0.19f)
                lineTo(cx + s * 0.14f, cy - s * 0.36f)
                lineTo(cx + s * 0.13f, cy - s * 0.17f)
                lineTo(cx + s * 0.28f, cy - s * 0.29f)
                lineTo(cx + s * 0.13f, cy - s * 0.05f)
                quadraticTo(cx + s * 0.18f, cy + s * 0.02f, cx + s * 0.25f, baseY - s * 0.09f)
                close()
            }
            paintSilhouette(body)
            // Crown collar
            drawRoundRect(
                color = collarColor,
                topLeft = Offset(cx - s * 0.16f, cy - s * 0.06f),
                size = Size(s * 0.32f, s * 0.058f),
                cornerRadius = CornerRadius(s * 0.03f, s * 0.03f)
            )
            // 5 royal crown pearls
            val pearls = listOf(
                Offset(cx - s * 0.29f, cy - s * 0.31f),
                Offset(cx - s * 0.145f, cy - s * 0.385f),
                Offset(cx, cy - s * 0.425f),
                Offset(cx + s * 0.145f, cy - s * 0.385f),
                Offset(cx + s * 0.29f, cy - s * 0.31f)
            )
            pearls.forEach { pt ->
                drawCircle(color = collarColor, radius = s * 0.042f, center = pt)
                drawCircle(color = strokeColor, radius = s * 0.042f, center = pt, style = Stroke(strokeWidth * 0.7f))
                drawCircle(color = rimColor, radius = s * 0.014f, center = Offset(pt.x - s * 0.012f, pt.y - s * 0.012f))
            }
        }

        PieceType.KING -> {
            drawPedestal(0.74f)
            // Cross finial
            drawLine(
                color = collarColor,
                start = Offset(cx, cy - s * 0.47f),
                end = Offset(cx, cy - s * 0.28f),
                strokeWidth = strokeWidth * 2.1f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = collarColor,
                start = Offset(cx - s * 0.095f, cy - s * 0.39f),
                end = Offset(cx + s * 0.095f, cy - s * 0.39f),
                strokeWidth = strokeWidth * 2.0f,
                cap = StrokeCap.Round
            )
            val body = Path().apply {
                moveTo(cx - s * 0.26f, baseY - s * 0.09f)
                quadraticTo(cx - s * 0.18f, cy + s * 0.02f, cx - s * 0.15f, cy - s * 0.05f)
                cubicTo(cx - s * 0.30f, cy - s * 0.18f, cx - s * 0.22f, cy - s * 0.34f, cx, cy - s * 0.26f)
                cubicTo(cx + s * 0.22f, cy - s * 0.34f, cx + s * 0.30f, cy - s * 0.18f, cx + s * 0.15f, cy - s * 0.05f)
                quadraticTo(cx + s * 0.18f, cy + s * 0.02f, cx + s * 0.26f, baseY - s * 0.09f)
                close()
            }
            paintSilhouette(body)
            // Center vertical seam + gold band
            drawLine(
                color = collarColor.copy(alpha = 0.85f),
                start = Offset(cx, cy - s * 0.25f),
                end = Offset(cx, cy - s * 0.06f),
                strokeWidth = strokeWidth * 1.1f
            )
            drawRoundRect(
                color = collarColor,
                topLeft = Offset(cx - s * 0.17f, cy - s * 0.065f),
                size = Size(s * 0.34f, s * 0.06f),
                cornerRadius = CornerRadius(s * 0.03f, s * 0.03f)
            )
            // Specular highlight arc
            drawArc(
                color = rimColor,
                startAngle = 190f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx - s * 0.20f, cy - s * 0.25f),
                size = Size(s * 0.22f, s * 0.20f),
                style = Stroke(strokeWidth * 1.2f, cap = StrokeCap.Round)
            )
        }
    }
}
