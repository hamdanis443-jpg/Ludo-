package com.example.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.engine.ChessAI
import com.example.chess.model.ChessGameStatus
import com.example.chess.model.ChessMode
import com.example.chess.model.ChessTheme
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.model.Square
import com.example.chess.ui.components.BoardArrow
import com.example.chess.ui.components.ChessBoard
import com.example.chess.model.MoveRecord
import com.example.chess.ui.components.drawChessPiece
import com.example.chess.viewmodel.ChessUiState
import com.example.model.BoardThemeStyle
import com.example.ui.components.WalnutBackdrop
import com.example.ui.theme.GoldBright
import java.util.Locale

@Composable
fun ChessGameScreen(
    uiState: ChessUiState,
    onSquareTap: (Square) -> Unit,
    onChoosePromotion: (PieceType) -> Unit,
    onCancelPromotion: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onFlip: () -> Unit,
    onToggleSound: () -> Unit,
    onTogglePause: () -> Unit,
    onResign: () -> Unit,
    onRestart: () -> Unit,
    onReviewGame: () -> Unit,
    onBackToLobby: () -> Unit
) {
    BackHandler {
        if (uiState.paused) {
            onTogglePause()
        } else {
            onTogglePause()
        }
    }

    // Deep royal blue with gold accents — exact same style as Ludo!
    val cardBg = Color(0xFF0D2856)
    val textPrimary = Color(0xFFFDF8EE)
    val textSecondary = Color(0xFFB8CCE8)

    val topColor = if (uiState.flipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite()

    val arrows = uiState.hintMove?.let {
        listOf(BoardArrow(it.from, it.to, Color(0xFF10B981)))
    } ?: emptyList()

    WalnutBackdrop(boardTheme = BoardThemeStyle.ROYAL) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val isWide = maxWidth >= 700.dp

            val topBar: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("chess_game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Pause and menu",
                            tint = textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val title = when (uiState.mode) {
                            ChessMode.PVE -> {
                                val prof = ChessAI.profileFor(uiState.robotLevel)
                                "vs Robot · ${uiState.robotLevel}★ ${prof.title}"
                            }
                            ChessMode.PVP -> "Player vs Player"
                            ChessMode.LEARN -> "Learn Chess"
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        val statusText = when {
                            uiState.isBotThinking -> "Robot is thinking..."
                            uiState.effectiveStatus.isGameOver -> statusSummaryText(uiState.effectiveStatus)
                            uiState.gameState.inCheck -> "${uiState.gameState.turn.name.lowercase().replaceFirstChar { it.uppercase() }} is in check!"
                            else -> "${uiState.gameState.turn.name.lowercase().replaceFirstChar { it.uppercase() }}'s Turn"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.gameState.inCheck) Color(0xFFFF8A98) else textSecondary
                        )
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("chess_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (uiState.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Toggle Sound",
                            tint = GoldBright
                        )
                    }
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("chess_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause Game",
                            tint = textPrimary
                        )
                    }
                }
            }

            val topPlayerCard: @Composable () -> Unit = {
                PlayerStatusStrip(
                    color = topColor,
                    name = playerDisplayName(uiState, topColor),
                    isTurn = uiState.gameState.turn == topColor && !uiState.effectiveStatus.isGameOver,
                    isRobot = uiState.mode == ChessMode.PVE && topColor != uiState.humanColor,
                    isThinking = uiState.isBotThinking && uiState.gameState.turn == topColor,
                    captured = if (topColor == PieceColor.WHITE) uiState.capturedByWhite else uiState.capturedByBlack,
                    advantage = if (topColor == PieceColor.WHITE) uiState.materialAdvantage else -uiState.materialAdvantage,
                    clockMs = if (topColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }

            val bottomPlayerCard: @Composable () -> Unit = {
                PlayerStatusStrip(
                    color = bottomColor,
                    name = playerDisplayName(uiState, bottomColor),
                    isTurn = uiState.gameState.turn == bottomColor && !uiState.effectiveStatus.isGameOver,
                    isRobot = uiState.mode == ChessMode.PVE && bottomColor != uiState.humanColor,
                    isThinking = uiState.isBotThinking && uiState.gameState.turn == bottomColor,
                    captured = if (bottomColor == PieceColor.WHITE) uiState.capturedByWhite else uiState.capturedByBlack,
                    advantage = if (bottomColor == PieceColor.WHITE) uiState.materialAdvantage else -uiState.materialAdvantage,
                    clockMs = if (bottomColor == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }

            val actionBar: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameToolButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        label = "Undo",
                        enabled = uiState.gameState.history.isNotEmpty(),
                        cardBg = cardBg,
                        testTag = "chess_undo_button",
                        onClick = onUndo,
                        modifier = Modifier.weight(1f)
                    )
                    GameToolButton(
                        icon = Icons.Rounded.Lightbulb,
                        label = if (uiState.isHintLoading) "..." else "Hint",
                        enabled = !uiState.effectiveStatus.isGameOver && !uiState.isBotThinking && !uiState.isHintLoading,
                        cardBg = cardBg,
                        tint = Color(0xFF34D399),
                        testTag = "chess_hint_button",
                        onClick = onHint,
                        modifier = Modifier.weight(1f)
                    )
                    GameToolButton(
                        icon = Icons.Rounded.Cached,
                        label = "Flip",
                        enabled = true,
                        cardBg = cardBg,
                        testTag = "chess_flip_button",
                        onClick = onFlip,
                        modifier = Modifier.weight(1f)
                    )
                    GameToolButton(
                        icon = Icons.Rounded.Assessment,
                        label = "Review",
                        enabled = uiState.gameState.history.isNotEmpty(),
                        cardBg = cardBg,
                        tint = GoldBright,
                        testTag = "chess_review_button",
                        onClick = onReviewGame,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val moveListCard: @Composable () -> Unit = {
                LiveMoveListCard(
                    history = uiState.gameState.history,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChessBoard(
                        board = uiState.gameState.board,
                        theme = uiState.theme,
                        flipped = uiState.flipped,
                        selectedSquare = uiState.selectedSquare,
                        legalMoves = uiState.legalMovesForSelection,
                        lastMove = uiState.gameState.lastMove,
                        checkedKingSquare = uiState.gameState.checkedKingSquare,
                        arrows = arrows,
                        enabled = !uiState.paused && !uiState.effectiveStatus.isGameOver,
                        onSquareTap = onSquareTap,
                        modifier = Modifier
                            .weight(1.15f)
                            .widthIn(max = 560.dp)
                    )
                    Column(
                        modifier = Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        topBar()
                        topPlayerCard()
                        moveListCard()
                        bottomPlayerCard()
                        actionBar()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    topBar()
                    Spacer(Modifier.height(4.dp))
                    topPlayerCard()
                    ChessBoard(
                        board = uiState.gameState.board,
                        theme = uiState.theme,
                        flipped = uiState.flipped,
                        selectedSquare = uiState.selectedSquare,
                        legalMoves = uiState.legalMovesForSelection,
                        lastMove = uiState.gameState.lastMove,
                        checkedKingSquare = uiState.gameState.checkedKingSquare,
                        arrows = arrows,
                        enabled = !uiState.paused && !uiState.effectiveStatus.isGameOver,
                        onSquareTap = onSquareTap,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    )
                    bottomPlayerCard()
                    moveListCard()
                    actionBar()
                }
            }
        }
        }
    }

    // Promotion picker dialog
    val promotionPending = uiState.pendingPromotion
    if (promotionPending != null) {
        val promoColor = uiState.gameState.turn
        AlertDialog(
            onDismissRequest = onCancelPromotion,
            containerColor = cardBg,
            title = {
                Text("Promote Pawn", color = textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, GoldBright.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .clickable { onChoosePromotion(type) }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("promo_${type.name.lowercase()}")
                        ) {
                            Canvas(modifier = Modifier.size(46.dp)) {
                                drawChessPiece(
                                    type = type,
                                    color = promoColor,
                                    center = Offset(size.width / 2f, size.height * 0.56f),
                                    cellSize = size.width * 0.96f
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onCancelPromotion) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }

    // Pause menu dialog
    if (uiState.paused && !uiState.effectiveStatus.isGameOver) {
        AlertDialog(
            onDismissRequest = onTogglePause,
            containerColor = cardBg,
            title = {
                Text("Game Paused", color = textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onTogglePause,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF1F1302)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Resume", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRestart,
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = GoldBright)
                        Spacer(Modifier.width(6.dp))
                        Text("Restart Game", color = textPrimary)
                    }
                    OutlinedButton(
                        onClick = onResign,
                        border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Flag, null, tint = Color(0xFFF87171))
                        Spacer(Modifier.width(6.dp))
                        Text("Resign", color = Color(0xFFFFB4B4))
                    }
                    TextButton(
                        onClick = onBackToLobby,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Back to Chess Menu", color = textSecondary)
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Game Over dialog with Review Game button
    if (uiState.effectiveStatus.isGameOver) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = cardBg,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = gameOverHeadline(uiState.effectiveStatus),
                    color = textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = statusSummaryText(uiState.effectiveStatus),
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onReviewGame,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF1F1302)),
                        enabled = uiState.gameState.history.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chess_gameover_review_button")
                    ) {
                        Icon(Icons.Rounded.Assessment, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Review Game", fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = onRestart,
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chess_gameover_rematch_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = GoldBright)
                        Spacer(Modifier.width(8.dp))
                        Text("Play Again", color = textPrimary)
                    }
                    TextButton(
                        onClick = onBackToLobby,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Chess Menu", color = textSecondary)
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun PlayerStatusStrip(
    color: PieceColor,
    name: String,
    isTurn: Boolean,
    isRobot: Boolean,
    isThinking: Boolean,
    captured: List<PieceType>,
    advantage: Int,
    clockMs: Long?,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    val glowPulse = if (isTurn) {
        val infinite = rememberInfiniteTransition(label = "chess_turn_glow")
        infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(720, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "chess_glow_alpha"
        )
    } else {
        null
    }
    val capturedColor = color.opposite()

    Box(modifier = Modifier.fillMaxWidth()) {
        if (isTurn) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = glowPulse?.value ?: 0.85f }
                    .border(3.dp, GoldBright, RoundedCornerShape(18.dp))
                    .background(GoldBright.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(
                width = if (isTurn) 2.4.dp else 1.2.dp,
                color = if (isTurn) GoldBright else GoldBright.copy(alpha = 0.30f)
            ),
            shadowElevation = if (isTurn) 8.dp else 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isTurn) 2.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Sculpted piece emblem medallion
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (color == PieceColor.WHITE) Color(0xFF1A3B73) else Color(0xFF0A1D3D))
                        .border(2.dp, if (isTurn) GoldBright else GoldBright.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(34.dp)) {
                        drawChessPiece(
                            type = PieceType.KING,
                            color = color,
                            center = Offset(size.width * 0.5f, size.height * 0.54f),
                            cellSize = size.width * 0.96f
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isRobot) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (isTurn && !isThinking) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = GoldBright.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, GoldBright)
                            ) {
                                Text(
                                    text = "TURN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isThinking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = GoldBright
                            )
                        }
                    }

                    // Crisp vector captured pieces tray + material advantage badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        val sortedCaps = captured.sortedByDescending { it.value }.take(10)
                        if (sortedCaps.isEmpty()) {
                            Text(
                                text = "No captures yet",
                                style = MaterialTheme.typography.labelMedium,
                                color = textSecondary.copy(alpha = 0.8f)
                            )
                        } else {
                            sortedCaps.forEach { pieceType ->
                                Canvas(modifier = Modifier.size(18.dp)) {
                                    drawChessPiece(
                                        type = pieceType,
                                        color = capturedColor,
                                        center = Offset(size.width * 0.5f, size.height * 0.55f),
                                        cellSize = size.width * 1.02f
                                    )
                                }
                            }
                            if (advantage > 0) {
                                Spacer(Modifier.width(5.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldBright.copy(alpha = 0.22f),
                                    border = BorderStroke(0.8.dp, GoldBright.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "+$advantage",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldBright,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (clockMs != null) {
                    val low = clockMs < 20_000L
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            low && isTurn -> Color(0xFF991B1B)
                            isTurn -> GoldBright
                            else -> Color.Black.copy(alpha = 0.34f)
                        },
                        border = BorderStroke(1.dp, if (isTurn) Color.White.copy(alpha = 0.4f) else GoldBright.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = formatClock(clockMs),
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (isTurn && !low) Color(0xFF1F1302) else Color.White,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMoveListCard(
    history: List<MoveRecord>,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) {
            listState.animateScrollToItem((history.size - 1) / 2)
        }
    }

    val pairs = history.chunked(2)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg.copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.36f)),
        modifier = modifier.height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "MOVES",
                style = MaterialTheme.typography.labelMedium,
                color = GoldBright,
                fontWeight = FontWeight.Bold
            )
            if (pairs.isEmpty()) {
                Text(
                    text = "Make the opening move to start tracking",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textSecondary.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(pairs) { index, pair ->
                        val isLatestPair = index == pairs.lastIndex
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isLatestPair) GoldBright.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(
                                1.dp,
                                if (isLatestPair) GoldBright else GoldBright.copy(alpha = 0.18f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldBright
                                )
                                Text(
                                    text = pair[0].san,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textPrimary
                                )
                                if (pair.size > 1) {
                                    Text(
                                        text = pair[1].san,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameToolButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    cardBg: Color,
    tint: Color = Color(0xFFFDF8EE),
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.6.dp, GoldBright.copy(alpha = if (enabled) 0.65f else 0.18f)),
        shadowElevation = if (enabled) 5.dp else 0.dp,
        modifier = modifier
            .height(64.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else tint.copy(alpha = 0.35f),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) Color(0xFFFDF8EE) else Color(0xFFFDF8EE).copy(alpha = 0.35f),
                maxLines = 1
            )
        }
    }
}

private fun playerDisplayName(state: ChessUiState, color: PieceColor): String {
    return if (state.mode == ChessMode.PVE) {
        if (color == state.humanColor) "You (${color.name.lowercase().replaceFirstChar { it.uppercase() }})"
        else "Robot (${state.robotLevel}★)"
    } else {
        color.name.lowercase().replaceFirstChar { it.uppercase() }
    }
}

private fun formatClock(ms: Long): String {
    val totalSec = ((ms + 999) / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}

private fun gameOverHeadline(status: ChessGameStatus): String = when (status) {
    is ChessGameStatus.Checkmate -> "${status.winner.name.lowercase().replaceFirstChar { it.uppercase() }} Wins!"
    is ChessGameStatus.Timeout -> "${status.winner.name.lowercase().replaceFirstChar { it.uppercase() }} Wins!"
    is ChessGameStatus.Resigned -> "${status.winner.name.lowercase().replaceFirstChar { it.uppercase() }} Wins!"
    ChessGameStatus.Stalemate -> "Draw!"
    ChessGameStatus.DrawFiftyMove -> "Draw!"
    ChessGameStatus.DrawRepetition -> "Draw!"
    ChessGameStatus.DrawInsufficientMaterial -> "Draw!"
    ChessGameStatus.Active -> ""
}

private fun statusSummaryText(status: ChessGameStatus): String = when (status) {
    is ChessGameStatus.Checkmate -> "Victory by checkmate"
    is ChessGameStatus.Timeout -> "Opponent ran out of time"
    is ChessGameStatus.Resigned -> "Opponent resigned"
    ChessGameStatus.Stalemate -> "Stalemate — no legal moves"
    ChessGameStatus.DrawFiftyMove -> "50-move rule draw"
    ChessGameStatus.DrawRepetition -> "Threefold repetition draw"
    ChessGameStatus.DrawInsufficientMaterial -> "Not enough pieces to checkmate"
    ChessGameStatus.Active -> ""
}
