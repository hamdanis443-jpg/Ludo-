package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.ui.components.drawChessPiece
import com.example.model.BoardThemeStyle
import com.example.ui.components.LudoDesignTokens
import com.example.ui.components.WalnutBackdrop
import com.example.ui.theme.AmberMain
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.LocalLudoPalette
import com.example.ui.theme.RubyMain
import com.example.ui.theme.SapphireMain

/**
 * Main app Hub screen presenting two bold, premium cards: "Ludo" and "Chess".
 */
@Composable
fun GameHubScreen(
    boardTheme: BoardThemeStyle,
    onOpenLudo: () -> Unit,
    onOpenChess: () -> Unit,
    hasSavedLudo: Boolean = false,
    hasSavedChess: Boolean = false,
    onResumeLudo: (() -> Unit)? = null,
    onResumeChess: (() -> Unit)? = null
) {
    val palette = LocalLudoPalette.current

    WalnutBackdrop(boardTheme = boardTheme) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 680.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isWide) 860.dp else 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Crown emblem & title
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(14.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(GoldBright, AntiqueGold, GoldDeep))
                        )
                        .border(2.5.dp, Color(0xFFFFF4C4), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ludo_crown),
                        contentDescription = "Royal Games Crown",
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Royal Board Games",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Choose a game to play offline",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(26.dp))

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        HubGameCard(
                            title = "Ludo",
                            subtitle = "1 or 2 Dice · Team Play · Up to 4 Players",
                            badgeText = "Classic Dice Game",
                            gradientColors = listOf(Color(0xFF7D1631), Color(0xFF3E0B1A)),
                            accentColor = GoldBright,
                            testTag = "hub_ludo_button",
                            onClick = onOpenLudo,
                            artwork = { LudoHubArtwork() },
                            showResume = hasSavedLudo && onResumeLudo != null,
                            onResume = onResumeLudo,
                            resumeTestTag = "hub_ludo_resume_button",
                            modifier = Modifier.weight(1f)
                        )
                        HubGameCard(
                            title = "Chess",
                            subtitle = "7 Robot Levels · Review · Lessons",
                            badgeText = "Strategy & Puzzles",
                            gradientColors = listOf(Color(0xFF1B4587), Color(0xFF0A1D40)),
                            accentColor = GoldBright,
                            testTag = "hub_chess_button",
                            onClick = onOpenChess,
                            artwork = { ChessHubArtwork() },
                            showResume = hasSavedChess && onResumeChess != null,
                            onResume = onResumeChess,
                            resumeTestTag = "hub_chess_resume_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        HubGameCard(
                            title = "Ludo",
                            subtitle = "1 or 2 Dice · Team Play · Up to 4 Players",
                            badgeText = "Classic Dice Game",
                            gradientColors = listOf(Color(0xFF7D1631), Color(0xFF3E0B1A)),
                            accentColor = GoldBright,
                            testTag = "hub_ludo_button",
                            onClick = onOpenLudo,
                            artwork = { LudoHubArtwork() },
                            showResume = hasSavedLudo && onResumeLudo != null,
                            onResume = onResumeLudo,
                            resumeTestTag = "hub_ludo_resume_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        HubGameCard(
                            title = "Chess",
                            subtitle = "7 Robot Levels · Review · Lessons",
                            badgeText = "Strategy & Puzzles",
                            gradientColors = listOf(Color(0xFF1B4587), Color(0xFF0A1D40)),
                            accentColor = GoldBright,
                            testTag = "hub_chess_button",
                            onClick = onOpenChess,
                            artwork = { ChessHubArtwork() },
                            showResume = hasSavedChess && onResumeChess != null,
                            onResume = onResumeChess,
                            resumeTestTag = "hub_chess_resume_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.cardBg.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, palette.cardBorder.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Works 100% Offline",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubGameCard(
    title: String,
    subtitle: String,
    badgeText: String,
    gradientColors: List<Color>,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    artwork: @Composable () -> Unit,
    showResume: Boolean = false,
    onResume: (() -> Unit)? = null,
    resumeTestTag: String = "",
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(LudoDesignTokens.CardCorner + 4.dp)
    Box(
        modifier = modifier
            .shadow(10.dp, cardShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(cardShape)
            .background(Brush.linearGradient(gradientColors))
            .border(
                width = 1.8.dp,
                brush = Brush.linearGradient(listOf(GoldBright, AntiqueGold, GoldDeep)),
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(20.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .border(1.2.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                artwork()
            }

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.48f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    letterSpacing = 0.2.sp
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f),
                    lineHeight = 19.sp
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.linearGradient(listOf(GoldBright, AntiqueGold)))
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Play $title",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF1F1302),
                            fontWeight = FontWeight.ExtraBold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF1F1302),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (showResume && onResume != null) {
                        Surface(
                            onClick = onResume,
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF1B8A5A),
                            border = BorderStroke(1.2.dp, Color(0xFF9BF0C7)),
                            modifier = Modifier.testTag(resumeTestTag)
                        ) {
                            Text(
                                text = "Resume",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LudoHubArtwork() {
    Canvas(modifier = Modifier.size(84.dp)) {
        val w = size.width
        val h = size.height
        val colors = listOf(RubyMain, EmeraldMain, AmberMain, SapphireMain)
        val cell = w * 0.42f
        val gap = w * 0.06f
        val startX = (w - (cell * 2 + gap)) / 2f
        val startY = (h - (cell * 2 + gap)) / 2f

        for (r in 0..1) {
            for (c in 0..1) {
                val color = colors[r * 2 + c]
                val x = startX + c * (cell + gap)
                val y = startY + r * (cell + gap)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawCircle(
                    color = Color.White,
                    radius = cell * 0.25f,
                    center = Offset(x + cell * 0.5f, y + cell * 0.5f)
                )
                drawCircle(
                    color = color,
                    radius = cell * 0.16f,
                    center = Offset(x + cell * 0.5f, y + cell * 0.5f)
                )
            }
        }
        // Center ivory die pip badge
        val dieSize = w * 0.34f
        val dieLeft = (w - dieSize) / 2f
        val dieTop = (h - dieSize) / 2f
        drawRoundRect(
            color = Color(0xFFFFFDF7),
            topLeft = Offset(dieLeft, dieTop),
            size = Size(dieSize, dieSize),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color(0xFFD4A237),
            topLeft = Offset(dieLeft, dieTop),
            size = Size(dieSize, dieSize),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2.4f)
        )
        val d = dieSize * 0.24f
        val cx = w / 2f
        val cy = h / 2f
        listOf(
            Offset(cx, cy),
            Offset(cx - d, cy - d),
            Offset(cx + d, cy + d),
            Offset(cx + d, cy - d),
            Offset(cx - d, cy + d)
        ).forEach { pip ->
            drawCircle(color = Color(0xFF2B1C0E), radius = dieSize * 0.085f, center = pip)
        }
    }
}

@Composable
private fun ChessHubArtwork() {
    Canvas(modifier = Modifier.size(84.dp)) {
        val sq = size.width / 2f
        // Subtle 2x2 checkered plinth
        val light = Color(0xFFEDF2FA).copy(alpha = 0.22f)
        val dark = Color(0xFF0E2348).copy(alpha = 0.45f)
        drawRect(light, Offset(0f, 0f), Size(sq, sq))
        drawRect(dark, Offset(sq, 0f), Size(sq, sq))
        drawRect(dark, Offset(0f, sq), Size(sq, sq))
        drawRect(light, Offset(sq, sq), Size(sq, sq))

        // Black Knight slightly back-left
        drawChessPiece(
            type = PieceType.KNIGHT,
            color = PieceColor.BLACK,
            center = Offset(size.width * 0.34f, size.height * 0.50f),
            cellSize = size.width * 0.58f
        )
        // White Queen prominent front-right
        drawChessPiece(
            type = PieceType.QUEEN,
            color = PieceColor.WHITE,
            center = Offset(size.width * 0.64f, size.height * 0.55f),
            cellSize = size.width * 0.66f
        )
    }
}
