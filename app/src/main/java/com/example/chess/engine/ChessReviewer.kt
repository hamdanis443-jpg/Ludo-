package com.example.chess.engine

import com.example.chess.model.ChessMove
import com.example.chess.model.ChessReviewSummary
import com.example.chess.model.MoveQuality
import com.example.chess.model.MoveRecord
import com.example.chess.model.PieceColor
import com.example.chess.model.ReviewedMove
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Post-game reviewer that evaluates each played move offline using ChessAI,
 * labels every move as Good, Inaccuracy, Mistake, or Blunder, computes the best move arrow,
 * and writes a short simple-English explanation.
 */
class ChessReviewer(private val ai: ChessAI = ChessAI()) {

    fun reviewGame(history: List<MoveRecord>, analysisDepth: Int = 2): ChessReviewSummary {
        if (history.isEmpty()) {
            return ChessReviewSummary(
                moves = emptyList(),
                whiteAccuracy = 100,
                blackAccuracy = 100,
                whiteCounts = MoveQuality.entries.associateWith { 0 },
                blackCounts = MoveQuality.entries.associateWith { 0 }
            )
        }

        val reviewed = ArrayList<ReviewedMove>(history.size)
        val whiteLosses = mutableListOf<Int>()
        val blackLosses = mutableListOf<Int>()
        val whiteCounts = MoveQuality.entries.associateWith { 0 }.toMutableMap()
        val blackCounts = MoveQuality.entries.associateWith { 0 }.toMutableMap()

        history.forEachIndexed { idx, record ->
            val beforeEngine = ChessEngine(record.fenBefore)
            val moverColor = record.movedPiece.color
            val bestResult = ai.analyzePosition(beforeEngine, depth = analysisDepth, timeBudgetMs = 140L)
            val bestMove = bestResult.bestMove
            val evalBeforeMoverCp = bestResult.scoreCp

            val afterEngine = ChessEngine(record.fenAfter)
            val afterLegal = afterEngine.generateLegalMoves()
            val evalAfterMoverCp = if (afterLegal.isEmpty()) {
                if (afterEngine.isInCheck(afterEngine.turn)) ChessAI.MATE_SCORE else 0
            } else {
                // Negate because it is now the opponent's turn
                -ai.analyzePosition(afterEngine, depth = (analysisDepth - 1).coerceAtLeast(1), timeBudgetMs = 100L).scoreCp
            }

            val playedMatchesBest = bestMove != null && bestMove.toUci() == record.move.toUci()
            val cpLoss = if (playedMatchesBest) 0 else (evalBeforeMoverCp - evalAfterMoverCp).coerceAtLeast(0)
            val quality = classify(cpLoss, evalBeforeMoverCp, evalAfterMoverCp)

            val bestSan = bestMove?.let { ChessEngine.sanForMove(record.fenBefore, it) }
            val explanation = buildExplanation(
                beforeEngine = beforeEngine,
                afterEngine = afterEngine,
                record = record,
                bestMove = bestMove,
                bestSan = bestSan,
                quality = quality,
                evalBeforeMoverCp = evalBeforeMoverCp,
                evalAfterMoverCp = evalAfterMoverCp,
                cpLoss = cpLoss
            )

            val evalBeforeWhite = if (moverColor == PieceColor.WHITE) evalBeforeMoverCp else -evalBeforeMoverCp
            val evalAfterWhite = if (moverColor == PieceColor.WHITE) evalAfterMoverCp else -evalAfterMoverCp

            reviewed.add(
                ReviewedMove(
                    plyIndex = idx,
                    fullMoveNumber = (idx / 2) + 1,
                    color = moverColor,
                    san = record.san,
                    playedMove = record.move,
                    bestMove = if (playedMatchesBest) null else bestMove,
                    bestMoveSan = if (playedMatchesBest) null else bestSan,
                    quality = quality,
                    centipawnLoss = cpLoss,
                    evalBeforeCp = evalBeforeWhite,
                    evalAfterCp = evalAfterWhite,
                    fenBefore = record.fenBefore,
                    fenAfter = record.fenAfter,
                    explanation = explanation
                )
            )

            if (moverColor == PieceColor.WHITE) {
                whiteLosses.add(cpLoss)
                whiteCounts[quality] = (whiteCounts[quality] ?: 0) + 1
            } else {
                blackLosses.add(cpLoss)
                blackCounts[quality] = (blackCounts[quality] ?: 0) + 1
            }
        }

        return ChessReviewSummary(
            moves = reviewed,
            whiteAccuracy = accuracyFromLosses(whiteLosses),
            blackAccuracy = accuracyFromLosses(blackLosses),
            whiteCounts = whiteCounts,
            blackCounts = blackCounts
        )
    }

    private fun classify(cpLoss: Int, evalBefore: Int, evalAfter: Int): MoveQuality {
        // Missing a forced checkmate or allowing one is always severe
        if (evalAfter <= -ChessAI.MATE_SCORE + 50 && evalBefore > -ChessAI.MATE_SCORE + 50) {
            return MoveQuality.BLUNDER
        }
        return when {
            cpLoss <= 45 -> MoveQuality.GOOD
            cpLoss <= 115 -> MoveQuality.INACCURACY
            cpLoss <= 250 -> MoveQuality.MISTAKE
            else -> MoveQuality.BLUNDER
        }
    }

    private fun buildExplanation(
        beforeEngine: ChessEngine,
        afterEngine: ChessEngine,
        record: MoveRecord,
        bestMove: ChessMove?,
        bestSan: String?,
        quality: MoveQuality,
        evalBeforeMoverCp: Int,
        evalAfterMoverCp: Int,
        cpLoss: Int
    ): String {
        val movedLabel = record.movedPiece.type.label
        val destSquare = record.move.to
        val oppColor = record.movedPiece.color.opposite()

        if (record.isCheckmate) {
            return "Checkmate! That wins the game right away."
        }
        if (quality == MoveQuality.GOOD) {
            return when {
                record.capturedPiece != null -> "Good capture winning the ${record.capturedPiece.type.label.lowercase()}."
                record.isCheck -> "Good forcing move that puts the king in check."
                record.move.isCastleKingSide || record.move.isCastleQueenSide -> "Good move! Castling keeps your king safe."
                else -> "Solid move that keeps your position strong."
            }
        }

        // Did the move allow a forced mate?
        if (evalAfterMoverCp <= -ChessAI.MATE_SCORE + 50 && evalBeforeMoverCp > -ChessAI.MATE_SCORE + 50) {
            val hint = bestSan?.let { " Play $it instead." } ?: ""
            return "Allows checkmate!$hint"
        }

        // Did the player miss a forced mate?
        if (evalBeforeMoverCp >= ChessAI.MATE_SCORE - 50 && evalAfterMoverCp < ChessAI.MATE_SCORE - 50 && bestSan != null) {
            return "Missed checkmate! $bestSan was a winning move."
        }

        // Did the player leave the moved piece hanging?
        val movedAttacked = afterEngine.isSquareAttacked(destSquare.row, destSquare.col, oppColor)
        val movedDefended = afterEngine.isSquareAttacked(destSquare.row, destSquare.col, record.movedPiece.color)
        if (movedAttacked && !movedDefended && record.movedPiece.type.value >= 300) {
            val hint = bestSan?.let { " Try $it instead." } ?: ""
            return "Leaves your $movedLabel unprotected on ${destSquare.toAlgebraic()}.$hint"
        }

        // Did the player miss a strong capture?
        if (bestMove != null && bestMove.isCapture && bestSan != null) {
            val target = beforeEngine.board[bestMove.to.index]
            if (target != null && target.type.value >= 300) {
                return "Missed a chance to win the ${target.type.label.lowercase()} with $bestSan."
            }
        }

        // Generic material / positional reason
        val bestHint = bestSan?.let { " $it was better." } ?: ""
        return when {
            cpLoss >= 250 -> "Drops big material or lets the opponent attack.$bestHint"
            cpLoss >= 115 -> "Gives the opponent a clear advantage.$bestHint"
            else -> "Slightly weakens your position.$bestHint"
        }
    }

    private fun accuracyFromLosses(losses: List<Int>): Int {
        if (losses.isEmpty()) return 100
        val avgLoss = losses.average()
        // Smooth curve: 0 avg loss = 100%, 50cp = ~81%, 100cp = ~67%, 200cp = ~49%
        val pct = 103.0 * exp(-0.0042 * avgLoss)
        return pct.roundToInt().coerceIn(10, 100)
    }
}
