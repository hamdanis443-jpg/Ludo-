package com.example.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.engine.ChessEngine
import com.example.chess.model.ChessTheme
import com.example.chess.model.MoveQuality
import com.example.chess.model.PieceColor
import com.example.chess.ui.components.BoardArrow
import com.example.chess.ui.components.ChessBoard
import com.example.chess.viewmodel.ChessUiState
import com.example.ui.theme.GoldBright

@Composable
fun ChessReviewScreen(
    uiState: ChessUiState,
    onSelectPly: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val bgBrush = chessBackdropBrush(uiState.theme)
    val cardBg = Color(0xFF0D2856)
    val textPrimary = Color(0xFFFDF8EE)
    val textSecondary = Color(0xFFB8CCE8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chess_review_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Game Review",
                        style = MaterialTheme.typography.titleLarge,
                        color = textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Tap any move to see tips & better options",
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                }
            }

            if (uiState.isReviewLoading || uiState.reviewSummary == null) {
                Spacer(Modifier.height(48.dp))
                CircularProgressIndicator(color = GoldBright, strokeWidth = 3.dp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Analyzing your game offline...",
                    style = MaterialTheme.typography.titleMedium,
                    color = textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Checking every move for mistakes & better ideas",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )
                return@Column
            }

            val summary = uiState.reviewSummary
            val moves = summary.moves
            val selectedMove = moves.getOrNull(uiState.selectedReviewPly)

            // Accuracy summary cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccuracyCard(
                    label = "White",
                    accuracy = summary.whiteAccuracy,
                    counts = summary.whiteCounts,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    modifier = Modifier.weight(1f)
                )
                AccuracyCard(
                    label = "Black",
                    accuracy = summary.blackAccuracy,
                    counts = summary.blackCounts,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Board showing the position BEFORE the mistake (with played move + better move arrow!)
            // or AFTER the move if it was Good.
            if (selectedMove != null) {
                val displayFen = if (selectedMove.quality == MoveQuality.GOOD) {
                    selectedMove.fenAfter
                } else {
                    selectedMove.fenBefore
                }
                val reviewState = remember(displayFen) {
                    ChessEngine(displayFen).getState()
                }
                val arrows = buildList {
                    if (selectedMove.quality != MoveQuality.GOOD) {
                        add(BoardArrow(selectedMove.playedMove.from, selectedMove.playedMove.to, qualityColor(selectedMove.quality)))
                        selectedMove.bestMove?.let { best ->
                            add(BoardArrow(best.from, best.to, Color(0xFF10B981)))
                        }
                    }
                }

                ChessBoard(
                    board = reviewState.board,
                    theme = uiState.theme,
                    flipped = uiState.flipped,
                    selectedSquare = null,
                    legalMoves = emptyList(),
                    lastMove = selectedMove.playedMove,
                    checkedKingSquare = reviewState.checkedKingSquare,
                    arrows = arrows,
                    enabled = false,
                    onSquareTap = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                )

                // Feedback card with quality badge & one-line explanation
                val badgeColor = qualityColor(selectedMove.quality)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.5.dp, badgeColor.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = when (selectedMove.quality) {
                                    MoveQuality.GOOD -> Icons.Rounded.CheckCircle
                                    MoveQuality.INACCURACY -> Icons.Rounded.AutoAwesome
                                    MoveQuality.MISTAKE -> Icons.Rounded.WarningAmber
                                    MoveQuality.BLUNDER -> Icons.Rounded.ErrorOutline
                                },
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "${selectedMove.fullMoveNumber}. ${if (selectedMove.color == PieceColor.BLACK) "... " else ""}${selectedMove.san}",
                                style = MaterialTheme.typography.titleMedium,
                                color = textPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = badgeColor.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = selectedMove.quality.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = selectedMove.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textPrimary
                        )

                        if (selectedMove.quality != MoveQuality.GOOD && selectedMove.bestMoveSan != null) {
                            Text(
                                text = "Green arrow = better move (${selectedMove.bestMoveSan}) · Colored arrow = played move",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                    }
                }

                // Prev / Next stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onSelectPly(uiState.selectedReviewPly - 1) },
                        enabled = uiState.selectedReviewPly > 0,
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("review_prev_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = GoldBright)
                            Text("Prev", color = textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "${uiState.selectedReviewPly + 1} / ${moves.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        onClick = { onSelectPly(uiState.selectedReviewPly + 1) },
                        enabled = uiState.selectedReviewPly < moves.lastIndex,
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("review_next_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Next", color = textPrimary, fontWeight = FontWeight.Bold)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = GoldBright)
                        }
                    }
                }

                // Horizontal scrollable move chip list
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    moves.forEachIndexed { idx, mv ->
                        val active = idx == uiState.selectedReviewPly
                        val qc = qualityColor(mv.quality)
                        Surface(
                            onClick = { onSelectPly(idx) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) qc.copy(alpha = 0.28f) else cardBg,
                            border = BorderStroke(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) qc else qc.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("review_move_$idx")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${mv.fullMoveNumber}${if (mv.color == PieceColor.WHITE) "." else "..."} ${mv.san}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mv.quality.label,
                                    fontSize = 10.sp,
                                    color = qc,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccuracyCard(
    label: String,
    accuracy: Int,
    counts: Map<MoveQuality, Int>,
    cardBg: Color,
    textPrimary: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = textPrimary, fontWeight = FontWeight.Bold)
                Text("$accuracy%", style = MaterialTheme.typography.titleMedium, color = GoldBright, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                text = "Good ${counts[MoveQuality.GOOD] ?: 0} · Inacc. ${counts[MoveQuality.INACCURACY] ?: 0}",
                fontSize = 11.sp,
                color = Color(0xFF93C5FD)
            )
            Text(
                text = "Mist. ${counts[MoveQuality.MISTAKE] ?: 0} · Blun. ${counts[MoveQuality.BLUNDER] ?: 0}",
                fontSize = 11.sp,
                color = Color(0xFFFCA5A5)
            )
        }
    }
}

private fun qualityColor(quality: MoveQuality): Color = when (quality) {
    MoveQuality.GOOD -> Color(0xFF34D399)
    MoveQuality.INACCURACY -> Color(0xFFFBBF24)
    MoveQuality.MISTAKE -> Color(0xFFFB923C)
    MoveQuality.BLUNDER -> Color(0xFFF87171)
}
