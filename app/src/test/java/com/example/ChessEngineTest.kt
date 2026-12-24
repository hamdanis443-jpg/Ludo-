package com.example

import com.example.chess.engine.ChessEngine
import com.example.chess.model.ChessGameStatus
import com.example.chess.model.ChessMove
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.model.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun startingPositionHas20LegalMoves() {
        val engine = ChessEngine()
        assertEquals(20, engine.generateLegalMoves().size)
        assertEquals(ChessEngine.STARTING_FEN, engine.toFen())
    }

    @Test
    fun foolsMateEndsInCheckmate() {
        val engine = ChessEngine()
        assertNotNull(engine.makeMove(engine.findMoveByUci("f2f3")!!))
        assertNotNull(engine.makeMove(engine.findMoveByUci("e7e5")!!))
        assertNotNull(engine.makeMove(engine.findMoveByUci("g2g4")!!))
        val mate = engine.makeMove(engine.findMoveByUci("d8h4")!!)
        assertNotNull(mate)
        assertTrue(mate!!.isCheckmate)
        assertEquals("Qh4#", mate.san)
        assertEquals(ChessGameStatus.Checkmate(PieceColor.BLACK), engine.getStatus())
    }

    @Test
    fun scholarsMateAndUndoRestoresState() {
        val engine = ChessEngine()
        val ucis = listOf("e2e4", "e7e5", "f1c4", "b8c6", "d1h5", "g8f6", "h5f7")
        for (uci in ucis) {
            assertNotNull("Expected legal move $uci", engine.findMoveByUci(uci))
            engine.makeMove(engine.findMoveByUci(uci)!!)
        }
        assertEquals(ChessGameStatus.Checkmate(PieceColor.WHITE), engine.getStatus())
        assertEquals("Qxf7#", engine.getHistory().last().san)

        engine.undoMove()
        assertEquals(ChessGameStatus.Active, engine.getStatus())
        assertEquals(PieceColor.WHITE, engine.turn)
    }

    @Test
    fun castlingAllowedAndBlockedWhenThroughCheck() {
        val canCastle = ChessEngine("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val kingMoves = canCastle.legalMovesFrom(Square.fromAlgebraic("e1")!!)
        assertTrue(kingMoves.any { it.isCastleKingSide && it.to == Square.fromAlgebraic("g1") })
        assertTrue(kingMoves.any { it.isCastleQueenSide && it.to == Square.fromAlgebraic("c1") })

        val record = canCastle.makeMove(canCastle.findMoveByUci("e1g1")!!)
        assertEquals("O-O", record!!.san)
        assertEquals(PieceType.ROOK, canCastle.board[Square.fromAlgebraic("f1")!!.index]?.type)

        // Attacking f1 blocks kingside castling, attacking c1 blocks queenside
        val blocked = ChessEngine("4k3/8/8/8/8/8/5r2/R3K2R w KQ - 0 1")
        val blockedMoves = blocked.legalMovesFrom(Square.fromAlgebraic("e1")!!)
        assertFalse(blockedMoves.any { it.isCastleKingSide })
        assertTrue(blockedMoves.any { it.isCastleQueenSide })
    }

    @Test
    fun enPassantCaptureWorksAndRemovesPassedPawn() {
        val engine = ChessEngine()
        listOf("e2e4", "a7a6", "e4e5", "d7d5").forEach {
            engine.makeMove(engine.findMoveByUci(it)!!)
        }
        val epMove = engine.findMoveByUci("e5d6")
        assertNotNull(epMove)
        assertTrue(epMove!!.isEnPassant)
        engine.makeMove(epMove)
        assertNull(engine.board[Square.fromAlgebraic("d5")!!.index])
        assertEquals(PieceType.PAWN, engine.board[Square.fromAlgebraic("d6")!!.index]?.type)
        assertEquals(PieceColor.WHITE, engine.board[Square.fromAlgebraic("d6")!!.index]?.color)
    }

    @Test
    fun pawnPromotionSupportsAllFourPieces() {
        val engine = ChessEngine("4k3/P7/8/8/8/8/8/4K3 w - - 0 1")
        val promos = engine.legalMovesFrom(Square.fromAlgebraic("a7")!!)
        assertEquals(4, promos.size)
        val queenPromo = engine.makeMove(engine.findMoveByUci("a7a8q")!!)
        assertNotNull(queenPromo)
        assertEquals(PieceType.QUEEN, engine.board[Square.fromAlgebraic("a8")!!.index]?.type)
        assertTrue(queenPromo!!.san.contains("=Q"))
    }

    @Test
    fun stalemateIsDetectedAsDraw() {
        val engine = ChessEngine("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(ChessGameStatus.Stalemate, engine.getStatus())
    }

    @Test
    fun insufficientMaterialDetectsKingVsKingAndMinor() {
        assertEquals(
            ChessGameStatus.DrawInsufficientMaterial,
            ChessEngine("4k3/8/8/8/8/8/8/4K3 w - - 0 1").getStatus()
        )
        assertEquals(
            ChessGameStatus.DrawInsufficientMaterial,
            ChessEngine("4k3/8/8/8/8/8/3N4/4K3 w - - 0 1").getStatus()
        )
        assertEquals(
            ChessGameStatus.DrawInsufficientMaterial,
            ChessEngine("4k3/8/8/3b4/8/8/4B3/4K3 w - - 0 1").getStatus()
        )
    }

    @Test
    fun fiftyMoveRuleTriggersDraw() {
        val engine = ChessEngine("4k3/8/8/8/8/8/4R3/4K3 w - - 100 60")
        assertEquals(ChessGameStatus.DrawFiftyMove, engine.getStatus())
    }

    @Test
    fun threefoldRepetitionTriggersDraw() {
        val engine = ChessEngine()
        val cycle = listOf("g1f3", "g8f6", "f3g1", "f6g8")
        repeat(2) {
            for (u in cycle) {
                engine.makeMove(engine.findMoveByUci(u)!!)
            }
        }
        assertEquals(ChessGameStatus.DrawRepetition, engine.getStatus())
    }

    @Test
    fun fenRoundtripPreservesBoardCastlingAndEnPassant() {
        val fen = "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3"
        val engine = ChessEngine(fen)
        assertEquals(fen, engine.toFen())
    }
}
