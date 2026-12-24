package com.example.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.data.ChessLessons
import com.example.chess.model.ChessLesson
import com.example.chess.model.ChessTheme
import com.example.chess.model.PieceType
import com.example.chess.model.Square
import com.example.chess.ui.components.BoardArrow
import com.example.chess.ui.components.ChessBoard
import com.example.chess.ui.components.drawChessPiece
import com.example.chess.viewmodel.ChessUiState
import com.example.ui.theme.GoldBright

@Composable
fun ChessLearnScreen(
    uiState: ChessUiState,
    onStartLesson: (ChessLesson) -> Unit,
    onSquareTap: (Square) -> Unit,
    onChoosePromotion: (PieceType) -> Unit,
    onCancelPromotion: () -> Unit,
    onShowHint: () -> Unit,
    onRetry: () -> Unit,
    onNextStep: () -> Unit,
    onBackToLessons: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val activeLesson = uiState.selectedLesson
    val currentStep = uiState.currentLessonStep

    BackHandler {
        if (activeLesson != null) onBackToLessons() else onBackToLobby()
    }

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
        if (activeLesson == null || currentStep == null) {
            // LESSON PICKER
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackToLobby,
                        modifier = Modifier.testTag("chess_learn_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Chess Menu",
                            tint = textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Learn Chess",
                            style = MaterialTheme.typography.headlineSmall,
                            color = textPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${uiState.completedLessonIds.size} of ${ChessLessons.all.size} lessons done",
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary
                        )
                    }
                    Icon(Icons.Rounded.School, null, tint = GoldBright, modifier = Modifier.size(28.dp))
                }

                val categories = listOf("Pieces", "Rules", "Openings", "Puzzles")
                categories.forEach { category ->
                    val items = ChessLessons.all.filter { it.category == category }
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    items.forEach { lesson ->
                        val completed = lesson.id in uiState.completedLessonIds
                        Surface(
                            onClick = { onStartLesson(lesson) },
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(
                                width = if (completed) 1.5.dp else 1.dp,
                                color = if (completed) Color(0xFF34D399) else GoldBright.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lesson_card_${lesson.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.School,
                                    contentDescription = if (completed) "Completed" else "Lesson",
                                    tint = if (completed) Color(0xFF34D399) else GoldBright,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lesson.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = lesson.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textSecondary
                                    )
                                }
                                Text(
                                    text = "${lesson.steps.size} step${if (lesson.steps.size > 1) "s" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // INTERACTIVE LESSON BOARD
            val highlightSquares = currentStep.highlightSquares.mapNotNull { Square.fromAlgebraic(it) }
            val hintArrows = if (uiState.lessonShowHintArrow && currentStep.hintMoveUci != null) {
                val u = currentStep.hintMoveUci
                val from = Square.fromAlgebraic(u.substring(0, 2))
                val to = Square.fromAlgebraic(u.substring(2, 4))
                if (from != null && to != null) {
                    listOf(
                        BoardArrow(
                            from = from,
                            to = to,
                            color = if (uiState.lessonWrongAttempt) Color(0xFFFBBF24) else Color(0xFF10B981)
                        )
                    )
                } else emptyList()
            } else emptyList()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToLessons) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Lessons",
                            tint = textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeLesson.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Step ${uiState.lessonStepIndex + 1} of ${activeLesson.steps.size} · ${currentStep.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldBright
                        )
                    }
                }

                // Instruction banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = currentStep.instruction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                ChessBoard(
                    board = uiState.lessonState.board,
                    theme = uiState.theme,
                    flipped = false,
                    selectedSquare = uiState.lessonSelectedSquare,
                    legalMoves = uiState.lessonLegalMoves,
                    lastMove = uiState.lessonState.lastMove,
                    checkedKingSquare = uiState.lessonState.checkedKingSquare,
                    highlightSquares = highlightSquares,
                    arrows = hintArrows,
                    enabled = !uiState.lessonSolved,
                    onSquareTap = onSquareTap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                )

                // Feedback message
                uiState.lessonFeedback?.let { feedback ->
                    val accent = when {
                        uiState.lessonSolved -> Color(0xFF34D399)
                        uiState.lessonWrongAttempt -> Color(0xFFFBBF24)
                        else -> Color(0xFF38BDF8)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.5.dp, accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = feedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!uiState.lessonSolved) {
                        OutlinedButton(
                            onClick = onShowHint,
                            border = BorderStroke(1.dp, Color(0xFF34D399)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lesson_hint_button")
                        ) {
                            Icon(Icons.Rounded.Lightbulb, null, tint = Color(0xFF34D399))
                            Spacer(Modifier.width(6.dp))
                            Text("Hint", color = textPrimary, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onRetry,
                            border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lesson_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = GoldBright)
                            Spacer(Modifier.width(6.dp))
                            Text("Reset", color = textPrimary)
                        }
                    } else {
                        Button(
                            onClick = onNextStep,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF1F1302)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("lesson_next_button")
                        ) {
                            Text(
                                text = if (uiState.lessonStepIndex + 1 < activeLesson.steps.size) "Next Step" else "Next Lesson",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                        }
                    }
                }
            }
        }
    }

    // Lesson promotion picker
    if (uiState.lessonPendingPromotion != null) {
        val promoColor = uiState.lessonState.turn
        AlertDialog(
            onDismissRequest = onCancelPromotion,
            containerColor = cardBg,
            title = { Text("Promote Pawn", color = textPrimary, fontWeight = FontWeight.Bold) },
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
                        ) {
                            Canvas(modifier = Modifier.size(44.dp)) {
                                drawChessPiece(
                                    type = type,
                                    color = promoColor,
                                    center = Offset(size.width / 2f, size.height * 0.56f),
                                    cellSize = size.width * 0.96f
                                )
                            }
                            Text(type.label, style = MaterialTheme.typography.labelSmall, color = textPrimary)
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
}
