package com.example

import com.example.chess.engine.ChessAI
import com.example.chess.engine.ChessEngine
import com.example.chess.engine.ChessReviewer
import com.example.chess.model.MoveQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessAITest {

    @Test
    fun allSevenLevelsReturnLegalMoves() {
        val ai = ChessAI()
        val engine = ChessEngine()
        val legalUcis = engine.generateLegalMoves().map { it.toUci() }.toSet()

        for (level in 1..7) {
            val move = ai.chooseMove(engine, level)
            assertNotNull("Level $level should return a move", move)
            assertTrue("Level $level move must be legal", move!!.toUci() in legalUcis)
        }
    }

    @Test
    fun levelThreeAndAboveFindMateInOne() {
        val ai = ChessAI()
        // White Queen on h5, Bishop on c4, Qxf7# is mate in 1
        val engine = ChessEngine("r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4")
        for (level in 3..6) {
            val move = ai.chooseMove(engine, level)
            assertNotNull(move)
            assertEquals("Level $level should play Qxf7#", "h5f7", move!!.toUci())
        }
    }

    @Test
    fun strongerRobotIsClearlyBetterThanBeginner() {
        val ai = ChessAI()
        // Position where White hangs a Queen on d4 to e5xd4 or Black can win the Queen
        val engine = ChessEngine("rnb1kbnr/ppp2ppp/8/3qp3/3Q4/5N2/PPP1PPPP/RNB1KB1R b KQkq - 0 4")
        val strongMove = ai.chooseMove(engine, 5)
        assertNotNull(strongMove)
        assertEquals("e5d4", strongMove!!.toUci())
    }

    @Test
    fun reviewerFlagsQueenBlunderWithBestMoveAndExplanation() {
        val engine = ChessEngine()
        // Play a normal opening then hang the queen blatantly on h5 -> actually onto e5? Let's hang Queen on d5 captured by pawn
        val moves = listOf("e2e4", "e7e5", "d1f3", "b8c6", "f3f7")
        moves.forEach { u ->
            val m = engine.findMoveByUci(u)
            assertNotNull("Move $u should be legal", m)
            engine.makeMove(m!!)
        }
        val reviewer = ChessReviewer()
        val summary = reviewer.reviewGame(engine.getHistory(), analysisDepth = 2)

        assertEquals(moves.size, summary.moves.size)
        val blunder = summary.moves.last()
        assertEquals(MoveQuality.BLUNDER, blunder.quality)
        assertNotNull("Blunder should suggest a better move", blunder.bestMove)
        assertTrue("Explanation should be non-empty", blunder.explanation.isNotBlank())
        assertTrue("White accuracy should drop after queen blunder", summary.whiteAccuracy < 95)
    }
}
