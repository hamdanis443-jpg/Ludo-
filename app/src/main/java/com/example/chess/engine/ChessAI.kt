package com.example.chess.engine

import com.example.chess.model.ChessMove
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import kotlin.math.abs
import kotlin.random.Random

/**
 * Offline native Kotlin Chess AI with PeSTO tapered midgame/endgame evaluation,
 * Zobrist transposition table, iterative deepening alpha-beta negamax,
 * quiescence search, MVV-LVA + killer move ordering, and a curated opening book.
 *
 * Clearly scaled across 7 star levels (1 = very easy, 7 = very hard).
 */
class ChessAI {

    data class SearchResult(
        val bestMove: ChessMove?,
        val scoreCp: Int, // From the perspective of the side to move
        val depthReached: Int
    )

    data class LevelProfile(
        val level: Int,
        val title: String,
        val subtitle: String,
        val maxDepth: Int,
        val timeBudgetMs: Long,
        val useQuiescence: Boolean,
        val useBook: Boolean,
        val noiseCp: Int,
        val blunderChance: Float
    )

    private class TTEntry(
        val key: Long,
        val depth: Int,
        val score: Int,
        val flag: Int, // 0 = exact, 1 = lowerbound, 2 = upperbound
        val bestMoveUci: String?
    )

    private val ttSize = 1 shl 16 // 65,536 entries
    private val ttMask = ttSize - 1
    private val tt = arrayOfNulls<TTEntry>(ttSize)
    private val killerMoves = Array(MAX_PLY) { arrayOfNulls<String>(2) }
    private var deadlineMs: Long = Long.MAX_VALUE
    private var aborted: Boolean = false
    private var nodes: Int = 0

    fun chooseMove(engine: ChessEngine, level: Int, rng: Random = Random.Default): ChessMove? {
        val profile = profileFor(level)
        val legal = engine.generateLegalMoves()
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        // Opening book for stronger levels so games feel authentic and varied
        if (profile.useBook && engine.getHistory().size < 10) {
            bookMoveFor(engine, rng)?.let { return it }
        }

        // Level 1 intentional beginner randomness (still avoids illegal moves)
        if (rng.nextFloat() < profile.blunderChance && level == 1) {
            return legal[rng.nextInt(legal.size)]
        }

        val scored = scoreAllRootMoves(
            engine = engine,
            maxDepth = profile.maxDepth,
            timeBudgetMs = profile.timeBudgetMs,
            useQuiescence = profile.useQuiescence,
            fullWindowRoot = profile.noiseCp >= 20
        )
        if (scored.isEmpty()) return legal.first()

        // Always take an immediate forced checkmate at level 3+
        if (level >= 3 && scored.first().second >= MATE_SCORE - 50) {
            return scored.first().first
        }

        if (profile.noiseCp > 0) {
            val bestScore = scored.first().second
            if (profile.noiseCp >= 20) {
                val noisy = scored.map { (m, s) ->
                    val jitter = rng.nextInt(-profile.noiseCp, profile.noiseCp + 1)
                    m to (s + jitter)
                }.sortedByDescending { it.second }
                return noisy.first().first
            } else {
                // Only add tiny variety among genuinely equal top moves
                val nearBest = scored.filter { it.second >= bestScore - profile.noiseCp }
                return nearBest[rng.nextInt(nearBest.size)].first
            }
        }

        return scored.first().first
    }

    /**
     * Deterministic best move + centipawn score for game review and hints.
     */
    fun analyzePosition(
        engine: ChessEngine,
        depth: Int = 3,
        timeBudgetMs: Long = 300L
    ): SearchResult {
        val legal = engine.generateLegalMoves()
        if (legal.isEmpty()) {
            val score = if (engine.isInCheck(engine.turn)) -MATE_SCORE else 0
            return SearchResult(null, score, 0)
        }
        val (best, score, reached) = searchIterative(engine, depth, timeBudgetMs, useQuiescence = true)
        return SearchResult(best ?: legal.first(), score, reached)
    }

    /**
     * Evaluates the current position from White's perspective in centipawns (positive = White better).
     */
    fun evaluateWhitePerspective(engine: ChessEngine): Int {
        val raw = evaluateSideToMove(engine)
        return if (engine.turn == PieceColor.WHITE) raw else -raw
    }

    private fun scoreAllRootMoves(
        engine: ChessEngine,
        maxDepth: Int,
        timeBudgetMs: Long,
        useQuiescence: Boolean,
        fullWindowRoot: Boolean
    ): List<Pair<ChessMove, Int>> {
        val work = engine.copy()
        val legal = work.generateLegalMoves()
        if (legal.isEmpty()) return emptyList()

        clearKillers()
        deadlineMs = System.currentTimeMillis() + timeBudgetMs
        aborted = false
        nodes = 0

        var bestList: List<Pair<ChessMove, Int>> = legal.map { it to 0 }
        var orderedMoves = orderMoves(work, legal, 0, null)

        for (depth in 1..maxDepth) {
            if (depth > 1 && System.currentTimeMillis() >= deadlineMs) break
            val currentList = ArrayList<Pair<ChessMove, Int>>(orderedMoves.size)
            var alpha = -INF
            val beta = INF

            for (move in orderedMoves) {
                work.makeMoveFast(move)
                val searchAlpha = if (fullWindowRoot) -INF else -beta
                val searchBeta = if (fullWindowRoot) INF else -alpha
                val score = -negamax(work, depth - 1, searchAlpha, searchBeta, 1, useQuiescence)
                work.undoMoveFast()
                if (aborted && depth > 1) break
                currentList.add(move to score)
                if (score > alpha) alpha = score
            }

            if (!aborted || depth == 1) {
                currentList.sortByDescending { it.second }
                bestList = currentList
                orderedMoves = currentList.map { it.first }
                if (bestList.first().second >= MATE_SCORE - 50) break
            }
        }
        return bestList
    }

    private fun searchIterative(
        engine: ChessEngine,
        maxDepth: Int,
        timeBudgetMs: Long,
        useQuiescence: Boolean
    ): Triple<ChessMove?, Int, Int> {
        val work = engine.copy()
        val legal = work.generateLegalMoves()
        if (legal.isEmpty()) return Triple(null, 0, 0)

        clearKillers()
        deadlineMs = System.currentTimeMillis() + timeBudgetMs
        aborted = false
        nodes = 0

        var bestMove: ChessMove? = legal.first()
        var bestScore = 0
        var reached = 0

        for (depth in 1..maxDepth) {
            if (depth > 1 && System.currentTimeMillis() >= deadlineMs) break
            val result = negamaxRoot(work, depth, bestMove?.toUci(), useQuiescence)
            if (!aborted || depth == 1) {
                bestMove = result.first ?: bestMove
                bestScore = result.second
                reached = depth
                if (abs(bestScore) >= MATE_SCORE - 50) break
            }
        }
        return Triple(bestMove, bestScore, reached)
    }

    private fun negamaxRoot(
        engine: ChessEngine,
        depth: Int,
        ttMoveUci: String?,
        useQuiescence: Boolean
    ): Pair<ChessMove?, Int> {
        val legal = orderMoves(engine, engine.generateLegalMoves(), 0, ttMoveUci)
        var alpha = -INF
        val beta = INF
        var bestMove: ChessMove? = legal.firstOrNull()
        var bestScore = -INF

        for (move in legal) {
            engine.makeMoveFast(move)
            val score = -negamax(engine, depth - 1, -beta, -alpha, 1, useQuiescence)
            engine.undoMoveFast()
            if (aborted && depth > 1) break
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            if (score > alpha) alpha = score
        }
        return bestMove to bestScore
    }

    private fun negamax(
        engine: ChessEngine,
        depth: Int,
        alphaInit: Int,
        betaInit: Int,
        ply: Int,
        useQuiescence: Boolean
    ): Int {
        nodes++
        if ((nodes and 1023) == 0 && System.currentTimeMillis() >= deadlineMs) {
            aborted = true
            return 0
        }

        if (ply >= MAX_PLY - 1) return evaluateSideToMove(engine)

        val alphaOrig = alphaInit
        var alpha = alphaInit
        var beta = betaInit
        val key = computeHash(engine)
        val ttIdx = (key and ttMask.toLong()).toInt()
        val entry = tt[ttIdx]
        var ttMoveUci: String? = null

        if (entry != null && entry.key == key) {
            ttMoveUci = entry.bestMoveUci
            if (entry.depth >= depth) {
                when (entry.flag) {
                    0 -> return entry.score
                    1 -> if (entry.score > alpha) alpha = entry.score
                    2 -> if (entry.score < beta) beta = entry.score
                }
                if (alpha >= beta) return entry.score
            }
        }

        val inCheck = engine.isInCheck(engine.turn)
        if (depth <= 0) {
            return if (useQuiescence) {
                quiescence(engine, alpha, beta, ply, 4)
            } else {
                evaluateSideToMove(engine)
            }
        }

        val legal = engine.generateLegalMoves()
        if (legal.isEmpty()) {
            return if (inCheck) -MATE_SCORE + ply else 0
        }

        if (engine.halfMoveClock >= 100) return 0

        val ordered = orderMoves(engine, legal, ply, ttMoveUci)
        var bestScore = -INF
        var bestMoveUci: String? = null

        for (i in ordered.indices) {
            val move = ordered[i]
            engine.makeMoveFast(move)
            val ext = if (inCheck && ply < 10) 1 else 0
            val score = if (i == 0) {
                -negamax(engine, depth - 1 + ext, -beta, -alpha, ply + 1, useQuiescence)
            } else {
                // Simple PVS + light LMR for late quiet moves
                val reduce = if (depth >= 3 && i >= 4 && !move.isCapture && move.promotion == null && !inCheck) 1 else 0
                var s = -negamax(engine, depth - 1 - reduce + ext, -alpha - 1, -alpha, ply + 1, useQuiescence)
                if (s > alpha && (reduce > 0 || s < beta)) {
                    s = -negamax(engine, depth - 1 + ext, -beta, -alpha, ply + 1, useQuiescence)
                }
                s
            }
            engine.undoMoveFast()

            if (aborted) return 0

            if (score > bestScore) {
                bestScore = score
                bestMoveUci = move.toUci()
            }
            if (score > alpha) alpha = score
            if (alpha >= beta) {
                if (!move.isCapture && move.promotion == null) {
                    recordKiller(ply, move.toUci())
                }
                break
            }
        }

        val flag = when {
            bestScore <= alphaOrig -> 2
            bestScore >= beta -> 1
            else -> 0
        }
        tt[ttIdx] = TTEntry(key, depth, bestScore, flag, bestMoveUci)
        return bestScore
    }

    private fun quiescence(
        engine: ChessEngine,
        alphaInit: Int,
        beta: Int,
        ply: Int,
        maxExtra: Int
    ): Int {
        nodes++
        if ((nodes and 1023) == 0 && System.currentTimeMillis() >= deadlineMs) {
            aborted = true
            return 0
        }

        var alpha = alphaInit
        val standPat = evaluateSideToMove(engine)
        if (standPat >= beta) return standPat
        var bestScore = standPat
        if (standPat > alpha) alpha = standPat
        if (maxExtra <= 0 || ply >= MAX_PLY - 1) return bestScore

        val tactics = engine.generateLegalMoves()
            .filter { it.isCapture || it.promotion != null }
            .sortedByDescending { moveScoreQuick(engine, it) }

        for (move in tactics) {
            engine.makeMoveFast(move)
            val score = -quiescence(engine, -beta, -alpha, ply + 1, maxExtra - 1)
            engine.undoMoveFast()
            if (aborted) return 0
            if (score >= beta) return score
            if (score > bestScore) bestScore = score
            if (score > alpha) alpha = score
        }
        return bestScore
    }

    private fun orderMoves(
        engine: ChessEngine,
        moves: List<ChessMove>,
        ply: Int,
        ttMoveUci: String?
    ): List<ChessMove> {
        val k1 = if (ply < MAX_PLY) killerMoves[ply][0] else null
        val k2 = if (ply < MAX_PLY) killerMoves[ply][1] else null

        return moves.sortedByDescending { move ->
            val uci = move.toUci()
            when {
                uci == ttMoveUci -> 1_000_000
                move.promotion != null -> 900_000 + move.promotion.value
                move.isCapture -> 800_000 + mvvLva(engine, move)
                uci == k1 -> 700_000
                uci == k2 -> 690_000
                move.isCastleKingSide || move.isCastleQueenSide -> 600_000
                else -> pstDelta(engine, move)
            }
        }
    }

    private fun moveScoreQuick(engine: ChessEngine, move: ChessMove): Int {
        var score = 0
        if (move.isCapture) score += mvvLva(engine, move)
        if (move.promotion != null) score += move.promotion.value
        return score
    }

    private fun mvvLva(engine: ChessEngine, move: ChessMove): Int {
        val attacker = engine.board[move.from.index]?.type?.value ?: 100
        val victim = if (move.isEnPassant) {
            100
        } else {
            engine.board[move.to.index]?.type?.value ?: 0
        }
        return victim * 10 - attacker
    }

    private fun pstDelta(engine: ChessEngine, move: ChessMove): Int {
        val p = engine.board[move.from.index] ?: return 0
        val fromIdx = if (p.color == PieceColor.WHITE) move.from.index else mirrorIndex(move.from.index)
        val toIdx = if (p.color == PieceColor.WHITE) move.to.index else mirrorIndex(move.to.index)
        return pstValue(p.type, toIdx, false) - pstValue(p.type, fromIdx, false)
    }

    private fun recordKiller(ply: Int, uci: String) {
        if (ply >= MAX_PLY) return
        if (killerMoves[ply][0] != uci) {
            killerMoves[ply][1] = killerMoves[ply][0]
            killerMoves[ply][0] = uci
        }
    }

    private fun clearKillers() {
        for (i in 0 until MAX_PLY) {
            killerMoves[i][0] = null
            killerMoves[i][1] = null
        }
    }

    /**
     * Tapered midgame/endgame evaluation with material, PeSTO piece-square tables,
     * bishop pair bonus, and simple center/king-safety terms.
     */
    private fun evaluateSideToMove(engine: ChessEngine): Int {
        var mgWhite = 0
        var egWhite = 0
        var mgBlack = 0
        var egBlack = 0
        var gamePhase = 0
        var whiteBishops = 0
        var blackBishops = 0

        for (i in 0..63) {
            val p = engine.board[i] ?: continue
            val isWhite = p.color == PieceColor.WHITE
            val idx = if (isWhite) i else mirrorIndex(i)
            val mgVal = mgBase(p.type) + pstValue(p.type, idx, endgame = false)
            val egVal = egBase(p.type) + pstValue(p.type, idx, endgame = true)
            if (isWhite) {
                mgWhite += mgVal
                egWhite += egVal
                if (p.type == PieceType.BISHOP) whiteBishops++
            } else {
                mgBlack += mgVal
                egBlack += egVal
                if (p.type == PieceType.BISHOP) blackBishops++
            }
            gamePhase += phaseWeight(p.type)
        }

        if (whiteBishops >= 2) {
            mgWhite += 30
            egWhite += 45
        }
        if (blackBishops >= 2) {
            mgBlack += 30
            egBlack += 45
        }

        val mgPhase = gamePhase.coerceIn(0, 24)
        val egPhase = 24 - mgPhase
        val mgScore = mgWhite - mgBlack
        val egScore = egWhite - egBlack
        val tapered = (mgScore * mgPhase + egScore * egPhase) / 24

        return if (engine.turn == PieceColor.WHITE) tapered else -tapered
    }

    private fun computeHash(engine: ChessEngine): Long {
        var h = 0L
        for (i in 0..63) {
            val p = engine.board[i] ?: continue
            val pIdx = pieceZobristIndex(p.color, p.type)
            h = h xor ZOBRIST_PIECES[pIdx][i]
        }
        if (engine.turn == PieceColor.BLACK) h = h xor ZOBRIST_TURN
        if (engine.castling.whiteKingSide) h = h xor ZOBRIST_CASTLE[0]
        if (engine.castling.whiteQueenSide) h = h xor ZOBRIST_CASTLE[1]
        if (engine.castling.blackKingSide) h = h xor ZOBRIST_CASTLE[2]
        if (engine.castling.blackQueenSide) h = h xor ZOBRIST_CASTLE[3]
        engine.enPassantTarget?.let { h = h xor ZOBRIST_EP[it.col] }
        return h
    }

    private fun pieceZobristIndex(color: PieceColor, type: PieceType): Int {
        val base = if (color == PieceColor.WHITE) 0 else 6
        return base + type.ordinal
    }

    private fun bookMoveFor(engine: ChessEngine, rng: Random): ChessMove? {
        val key = engine.toFen().split(" ").take(3).joinToString(" ")
        val candidates = OPENING_BOOK[key] ?: return null
        val pick = candidates[rng.nextInt(candidates.size)]
        return engine.findMoveByUci(pick)
    }

    private fun mirrorIndex(i: Int): Int {
        val r = 7 - (i / 8)
        val c = i % 8
        return r * 8 + c
    }

    private fun phaseWeight(type: PieceType): Int = when (type) {
        PieceType.PAWN, PieceType.KING -> 0
        PieceType.KNIGHT, PieceType.BISHOP -> 1
        PieceType.ROOK -> 2
        PieceType.QUEEN -> 4
    }

    private fun mgBase(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 82
        PieceType.KNIGHT -> 337
        PieceType.BISHOP -> 365
        PieceType.ROOK -> 477
        PieceType.QUEEN -> 1025
        PieceType.KING -> 0
    }

    private fun egBase(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 94
        PieceType.KNIGHT -> 281
        PieceType.BISHOP -> 297
        PieceType.ROOK -> 512
        PieceType.QUEEN -> 936
        PieceType.KING -> 0
    }

    private fun pstValue(type: PieceType, idx: Int, endgame: Boolean): Int = when (type) {
        PieceType.PAWN -> if (endgame) EG_PAWN_PST[idx] else MG_PAWN_PST[idx]
        PieceType.KNIGHT -> if (endgame) EG_KNIGHT_PST[idx] else MG_KNIGHT_PST[idx]
        PieceType.BISHOP -> if (endgame) EG_BISHOP_PST[idx] else MG_BISHOP_PST[idx]
        PieceType.ROOK -> if (endgame) EG_ROOK_PST[idx] else MG_ROOK_PST[idx]
        PieceType.QUEEN -> if (endgame) EG_QUEEN_PST[idx] else MG_QUEEN_PST[idx]
        PieceType.KING -> if (endgame) EG_KING_PST[idx] else MG_KING_PST[idx]
    }

    companion object {
        const val MATE_SCORE = 30_000
        private const val INF = 100_000
        private const val MAX_PLY = 32

        val LEVELS: List<LevelProfile> = listOf(
            LevelProfile(1, "Beginner", "Very easy, great for first games", 1, 80L, false, false, 480, 0.50f),
            LevelProfile(2, "Novice", "Learns basic captures", 1, 100L, false, false, 190, 0.18f),
            LevelProfile(3, "Casual", "Spots simple threats & mates", 2, 160L, false, true, 65, 0.05f),
            LevelProfile(4, "Club", "Solid tactics and safe play", 2, 240L, true, true, 24, 0.0f),
            LevelProfile(5, "Skilled", "Plans ahead with openings", 3, 420L, true, true, 6, 0.0f),
            LevelProfile(6, "Expert", "Strong deep calculation", 4, 750L, true, true, 0, 0.0f),
            LevelProfile(7, "Master", "Maximum offline strength", 5, 1350L, true, true, 0, 0.0f)
        )

        fun profileFor(level: Int): LevelProfile =
            LEVELS.firstOrNull { it.level == level } ?: LEVELS[3]

        private val ZOBRIST_PIECES: Array<LongArray>
        private val ZOBRIST_TURN: Long
        private val ZOBRIST_CASTLE: LongArray
        private val ZOBRIST_EP: LongArray

        init {
            val zRng = Random(0x5F3759DF_CAFEBABEL)
            ZOBRIST_PIECES = Array(12) { LongArray(64) { zRng.nextLong() } }
            ZOBRIST_TURN = zRng.nextLong()
            ZOBRIST_CASTLE = LongArray(4) { zRng.nextLong() }
            ZOBRIST_EP = LongArray(8) { zRng.nextLong() }
        }

        // Compact opening book keyed by "board turn castling"
        private val OPENING_BOOK = mapOf(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq" to listOf("e2e4", "d2d4", "g1f3", "c2c4"),
            "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq" to listOf("e7e5", "c7c5", "e7e6", "c7c6"),
            "rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq" to listOf("d7d5", "g8f6", "e7e6"),
            "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq" to listOf("g1f3", "f1c4", "b1c3"),
            "rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq" to listOf("b8c6", "g8f6"),
            "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq" to listOf("f1b5", "f1c4", "d2d4"),
            "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R b KQkq" to listOf("f8c5", "g8f6"),
            "r1bqkbnr/pppp1ppp/2n5/1B2p3/4P3/5N2/PPPP1PPP/RNBQK2R b KQkq" to listOf("a7a6", "g8f6"),
            "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq" to listOf("g1f3", "b1c3"),
            "rnbqkbnr/ppp1pppp/8/3p4/3P4/8/PPP1PPPP/RNBQKBNR w KQkq" to listOf("c2c4", "g1f3", "c1f4"),
            "rnbqkbnr/pppppppp/8/8/3P4/5N2/PPP1PPPP/RNBQKB1R b KQkq" to listOf("d7d5", "g8f6"),
            "rnbqkb1r/pppppppp/5n2/8/3P4/8/PPP1PPPP/RNBQKBNR w KQkq" to listOf("c2c4", "g1f3", "c1f4")
        )

        // PeSTO tapered piece-square tables (from White's perspective, index 0 = a8, 63 = h1)
        private val MG_PAWN_PST = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            98, 134, 61, 95, 68, 126, 34, -11,
            -6, 7, 26, 31, 65, 56, 25, -20,
            -14, 13, 6, 21, 23, 12, 17, -23,
            -27, -2, -5, 12, 17, 6, 10, -25,
            -26, -4, -4, -10, 3, 3, 33, -12,
            -35, -1, -20, -23, -15, 24, 38, -22,
            0, 0, 0, 0, 0, 0, 0, 0
        )

        private val EG_PAWN_PST = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            178, 173, 158, 134, 147, 132, 165, 187,
            94, 100, 85, 67, 56, 53, 82, 84,
            32, 24, 13, 5, -2, 4, 17, 17,
            13, 9, -3, -7, -7, -8, 3, -1,
            4, 7, -6, 1, 0, -5, -1, -8,
            13, 8, 8, 10, 13, 0, 2, -7,
            0, 0, 0, 0, 0, 0, 0, 0
        )

        private val MG_KNIGHT_PST = intArrayOf(
            -167, -89, -34, -49, 61, -97, -15, -107,
            -73, -41, 72, 36, 23, 62, 7, -17,
            -47, 60, 37, 65, 84, 129, 73, 44,
            -9, 17, 19, 53, 37, 69, 18, 22,
            -13, 4, 16, 13, 28, 19, 21, -8,
            -23, -9, 12, 10, 19, 17, 25, -16,
            -29, -53, -12, -3, -1, 18, -14, -19,
            -105, -21, -58, -33, -17, -28, -19, -23
        )

        private val EG_KNIGHT_PST = intArrayOf(
            -58, -38, -13, -28, -31, -27, -63, -99,
            -25, -8, -25, -2, -9, -25, -24, -52,
            -24, -20, 10, 9, -1, -9, -19, -41,
            -17, 3, 22, 22, 22, 11, 8, -18,
            -18, -6, 16, 25, 16, 17, 4, -18,
            -23, -3, -1, 15, 10, -3, -20, -22,
            -42, -20, -10, -5, -2, -20, -23, -44,
            -29, -51, -23, -15, -22, -18, -50, -64
        )

        private val MG_BISHOP_PST = intArrayOf(
            -29, 4, -82, -37, -25, -42, 7, -8,
            -26, 16, -18, -13, 30, 59, 18, -47,
            -16, 37, 43, 40, 35, 50, 37, -2,
            -4, 5, 19, 50, 37, 37, 7, -2,
            -6, 13, 13, 26, 34, 12, 10, 4,
            0, 15, 15, 15, 14, 27, 18, 10,
            4, 15, 16, 0, 7, 21, 33, 1,
            -33, -3, -14, -21, -13, -12, -39, -21
        )

        private val EG_BISHOP_PST = intArrayOf(
            -14, -21, -11, -8, -7, -9, -17, -24,
            -8, -4, 7, -12, -3, -13, -4, -14,
            2, -8, 0, -1, -2, 6, 0, 4,
            -3, 9, 12, 9, 14, 10, 3, 2,
            -6, 3, 13, 19, 7, 10, -3, -9,
            -12, -3, 8, 10, 13, 3, -7, -15,
            -14, -18, -7, -1, 4, -9, -15, -27,
            -23, -9, -23, -5, -9, -16, -5, -17
        )

        private val MG_ROOK_PST = intArrayOf(
            32, 42, 32, 51, 63, 9, 31, 43,
            27, 32, 58, 62, 80, 67, 26, 44,
            -5, 19, 26, 36, 17, 45, 61, 16,
            -24, -11, 7, 26, 24, 35, -8, -20,
            -36, -26, -12, -1, 9, -7, 6, -23,
            -45, -25, -16, -17, 3, 0, -5, -33,
            -44, -16, -20, -9, -1, 11, -6, -71,
            -19, -13, 1, 17, 16, 7, -37, -26
        )

        private val EG_ROOK_PST = intArrayOf(
            13, 10, 18, 15, 12, 12, 8, 5,
            11, 13, 13, 11, -3, 3, 8, 3,
            7, 7, 7, 5, 4, -3, -5, -3,
            4, 3, 13, 1, 2, 1, -1, 2,
            3, 5, 8, 4, -5, -6, -8, -11,
            -4, 0, -5, -1, -7, -12, -8, -16,
            -6, -6, 0, 2, -9, -9, -11, -3,
            -9, 2, 3, -1, -5, -13, 4, -20
        )

        private val MG_QUEEN_PST = intArrayOf(
            -28, 0, 29, 12, 59, 44, 43, 45,
            -24, -39, -5, 1, -16, 57, 28, 54,
            -13, -17, 7, 8, 29, 56, 47, 57,
            -27, -27, -16, -16, -1, 17, -2, 1,
            -9, -26, -9, -10, -2, -4, 3, -3,
            -14, 2, -11, -2, -5, 2, 14, 5,
            -35, -8, 11, 2, 8, 15, -3, 1,
            -1, -18, -9, 10, -15, -25, -31, -50
        )

        private val EG_QUEEN_PST = intArrayOf(
            -9, 22, 22, 27, 27, 19, 10, 20,
            -17, 20, 32, 41, 58, 25, 30, 0,
            -20, 6, 9, 49, 47, 35, 19, 9,
            3, 22, 24, 45, 57, 40, 57, 36,
            -18, 28, 19, 47, 31, 34, 39, 23,
            -16, -27, 15, 6, 9, 17, 10, 5,
            -22, -23, -30, -16, -16, -23, -36, -32,
            -33, -28, -22, -43, -5, -32, -20, -41
        )

        private val MG_KING_PST = intArrayOf(
            -65, 23, 16, -15, -56, -34, 2, 13,
            29, -1, -20, -7, -8, -4, -38, -29,
            -9, 24, 2, -16, -20, 6, 22, -22,
            -17, -20, -12, -27, -30, -25, -14, -36,
            -49, -1, -27, -39, -46, -44, -33, -51,
            -14, -14, -22, -46, -44, -30, -15, -27,
            1, 7, -8, -64, -43, -16, 9, 8,
            -15, 36, 12, -54, 8, -28, 24, 14
        )

        private val EG_KING_PST = intArrayOf(
            -74, -35, -18, -18, -11, 15, 4, -17,
            -12, 17, 14, 17, 17, 38, 23, 11,
            10, 17, 23, 15, 20, 45, 44, 13,
            -8, 22, 24, 27, 26, 33, 26, 3,
            -18, -4, 21, 24, 27, 23, 9, -11,
            -19, -3, 11, 21, 23, 16, 7, -9,
            -27, -11, 4, 13, 14, 4, -5, -17,
            -53, -34, -21, -11, -28, -14, -24, -43
        )
    }
}
