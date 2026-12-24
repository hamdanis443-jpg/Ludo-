package com.example.chess.engine

import com.example.chess.model.CastlingRights
import com.example.chess.model.ChessGameStatus
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessSnapshot
import com.example.chess.model.ChessState
import com.example.chess.model.MoveRecord
import com.example.chess.model.Piece
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.model.Square
import kotlin.math.abs

/**
 * Pure Kotlin, offline FIDE Chess Rules Engine with full parity to chess.js:
 * legal move generation, check, checkmate, stalemate, castling (including through-check checks),
 * en passant, promotion, 50-move rule, threefold repetition, insufficient material,
 * undo history, SAN notation, and FEN serialization/parsing.
 */
class ChessEngine(initialFen: String = STARTING_FEN) {

    var board: Array<Piece?> = arrayOfNulls(64)
        private set
    var turn: PieceColor = PieceColor.WHITE
        private set
    var castling: CastlingRights = CastlingRights()
        private set
    var enPassantTarget: Square? = null
        private set
    var halfMoveClock: Int = 0
        private set
    var fullMoveNumber: Int = 1
        private set
    var lastMove: ChessMove? = null
        private set

    private val snapshots = ArrayDeque<ChessSnapshot>()
    private val moveHistory = mutableListOf<MoveRecord>()
    private val positionCounts = mutableMapOf<String, Int>()

    init {
        loadFen(initialFen)
    }

    fun copy(): ChessEngine {
        val clone = ChessEngine(STARTING_FEN)
        clone.board = board.copyOf()
        clone.turn = turn
        clone.castling = castling
        clone.enPassantTarget = enPassantTarget
        clone.halfMoveClock = halfMoveClock
        clone.fullMoveNumber = fullMoveNumber
        clone.lastMove = lastMove
        clone.positionCounts.clear()
        clone.positionCounts.putAll(positionCounts)
        clone.moveHistory.clear()
        clone.moveHistory.addAll(moveHistory)
        clone.snapshots.clear()
        clone.snapshots.addAll(snapshots.map { it.copy(board = it.board.copyOf(), positionCounts = it.positionCounts.toMap()) })
        return clone
    }

    fun reset(fen: String = STARTING_FEN) {
        loadFen(fen)
    }

    fun loadFen(fen: String) {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size >= 4) { "Invalid FEN: $fen" }

        val newBoard = arrayOfNulls<Piece?>(64)
        val rows = parts[0].split("/")
        require(rows.size == 8) { "Invalid FEN ranks: $fen" }

        for (r in 0..7) {
            var c = 0
            for (ch in rows[r]) {
                if (ch.isDigit()) {
                    c += ch - '0'
                } else {
                    val pair = PieceType.fromChar(ch) ?: error("Invalid FEN piece '$ch'")
                    if (c in 0..7) {
                        newBoard[r * 8 + c] = Piece(pair.first, pair.second)
                    }
                    c++
                }
            }
            require(c == 8) { "Invalid rank width in FEN rank $r" }
        }

        board = newBoard
        turn = if (parts[1] == "b") PieceColor.BLACK else PieceColor.WHITE
        castling = CastlingRights.fromFen(parts[2])
        enPassantTarget = if (parts[3] == "-") null else Square.fromAlgebraic(parts[3])
        halfMoveClock = parts.getOrNull(4)?.toIntOrNull() ?: 0
        fullMoveNumber = parts.getOrNull(5)?.toIntOrNull() ?: 1
        lastMove = null

        snapshots.clear()
        moveHistory.clear()
        positionCounts.clear()
        val key = repetitionKey()
        positionCounts[key] = 1
    }

    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 0..7) {
            var empty = 0
            for (c in 0..7) {
                val p = board[r * 8 + c]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.fenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (r < 7) sb.append('/')
        }
        sb.append(' ')
        sb.append(if (turn == PieceColor.WHITE) 'w' else 'b')
        sb.append(' ')
        sb.append(castling.toFen())
        sb.append(' ')
        sb.append(enPassantTarget?.toAlgebraic() ?: "-")
        sb.append(' ')
        sb.append(halfMoveClock)
        sb.append(' ')
        sb.append(fullMoveNumber)
        return sb.toString()
    }

    /**
     * Key used for threefold repetition (board + turn + castling + valid en passant).
     */
    fun repetitionKey(): String {
        val sb = StringBuilder(72)
        for (i in 0..63) {
            val p = board[i]
            sb.append(p?.fenChar() ?: '.')
        }
        sb.append(if (turn == PieceColor.WHITE) 'w' else 'b')
        sb.append(castling.toFen())
        sb.append(enPassantTarget?.toAlgebraic() ?: "-")
        return sb.toString()
    }

    fun getState(): ChessState {
        val inCheck = isInCheck(turn)
        val kingSq = if (inCheck) findKing(turn) else null
        return ChessState(
            board = board.toList(),
            turn = turn,
            castling = castling,
            enPassantTarget = enPassantTarget,
            halfMoveClock = halfMoveClock,
            fullMoveNumber = fullMoveNumber,
            lastMove = lastMove,
            status = getStatus(inCheck),
            inCheck = inCheck,
            checkedKingSquare = kingSq,
            history = moveHistory.toList()
        )
    }

    fun getHistory(): List<MoveRecord> = moveHistory.toList()

    fun getStatus(precomputedInCheck: Boolean? = null): ChessGameStatus {
        val inCheck = precomputedInCheck ?: isInCheck(turn)
        val legal = generateLegalMoves(turn)
        if (legal.isEmpty()) {
            return if (inCheck) ChessGameStatus.Checkmate(turn.opposite()) else ChessGameStatus.Stalemate
        }
        if (halfMoveClock >= 100) return ChessGameStatus.DrawFiftyMove
        if ((positionCounts[repetitionKey()] ?: 0) >= 3) return ChessGameStatus.DrawRepetition
        if (isInsufficientMaterial()) return ChessGameStatus.DrawInsufficientMaterial
        return ChessGameStatus.Active
    }

    fun isInsufficientMaterial(): Boolean {
        var whiteBishops = 0
        var blackBishops = 0
        var whiteKnights = 0
        var blackKnights = 0
        var bishopSquareColorWhite: Int? = null
        var bishopSquareColorBlack: Int? = null

        for (i in 0..63) {
            val p = board[i] ?: continue
            when (p.type) {
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                PieceType.BISHOP -> {
                    val sqColor = ((i / 8) + (i % 8)) % 2
                    if (p.color == PieceColor.WHITE) {
                        whiteBishops++
                        bishopSquareColorWhite = sqColor
                    } else {
                        blackBishops++
                        bishopSquareColorBlack = sqColor
                    }
                }
                PieceType.KNIGHT -> {
                    if (p.color == PieceColor.WHITE) whiteKnights++ else blackKnights++
                }
                PieceType.KING -> {}
            }
        }

        val totalMinor = whiteBishops + blackBishops + whiteKnights + blackKnights
        if (totalMinor == 0) return true // K vs K
        if (totalMinor == 1) return true // K+B vs K or K+N vs K
        // K+B vs K+B on same-colored squares
        if (whiteBishops == 1 && blackBishops == 1 && whiteKnights == 0 && blackKnights == 0) {
            return bishopSquareColorWhite == bishopSquareColorBlack
        }
        return false
    }

    fun findKing(color: PieceColor): Square? {
        for (i in 0..63) {
            val p = board[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    fun isInCheck(color: PieceColor): Boolean {
        val kingSq = findKing(color) ?: return false
        return isSquareAttacked(kingSq.row, kingSq.col, color.opposite())
    }

    fun isSquareAttacked(row: Int, col: Int, byColor: PieceColor): Boolean {
        // Pawn attacks
        val pawnRow = if (byColor == PieceColor.WHITE) row + 1 else row - 1
        if (pawnRow in 0..7) {
            for (dc in intArrayOf(-1, 1)) {
                val pc = col + dc
                if (pc in 0..7) {
                    val p = board[pawnRow * 8 + pc]
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        for (d in KNIGHT_OFFSETS) {
            val nr = row + d[0]
            val nc = col + d[1]
            if (nr in 0..7 && nc in 0..7) {
                val p = board[nr * 8 + nc]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = row + dr
                val nc = col + dc
                if (nr in 0..7 && nc in 0..7) {
                    val p = board[nr * 8 + nc]
                    if (p != null && p.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        // Orthogonal rays (Rook / Queen)
        for (d in ORTHO_DIRS) {
            var nr = row + d[0]
            var nc = col + d[1]
            while (nr in 0..7 && nc in 0..7) {
                val p = board[nr * 8 + nc]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                nr += d[0]
                nc += d[1]
            }
        }

        // Diagonal rays (Bishop / Queen)
        for (d in DIAG_DIRS) {
            var nr = row + d[0]
            var nc = col + d[1]
            while (nr in 0..7 && nc in 0..7) {
                val p = board[nr * 8 + nc]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                nr += d[0]
                nc += d[1]
            }
        }

        return false
    }

    fun legalMovesFrom(square: Square): List<ChessMove> {
        if (!square.isValid) return emptyList()
        val p = board[square.index] ?: return emptyList()
        if (p.color != turn) return emptyList()
        return generateLegalMoves(turn).filter { it.from == square }
    }

    fun generateLegalMoves(color: PieceColor = turn): List<ChessMove> {
        val pseudo = generatePseudoMoves(color)
        val legal = ArrayList<ChessMove>(pseudo.size)
        for (move in pseudo) {
            if (isMoveLegal(move, color)) {
                legal.add(move)
            }
        }
        return legal
    }

    fun findMoveByUci(uci: String): ChessMove? {
        if (uci.length < 4) return null
        val from = Square.fromAlgebraic(uci.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(uci.substring(2, 4)) ?: return null
        val promoChar = uci.getOrNull(4)?.uppercaseChar()
        val promoType = when (promoChar) {
            'Q' -> PieceType.QUEEN
            'R' -> PieceType.ROOK
            'B' -> PieceType.BISHOP
            'N' -> PieceType.KNIGHT
            else -> null
        }
        return generateLegalMoves(turn).firstOrNull {
            it.from == from && it.to == to && it.promotion == promoType
        }
    }

    private fun isMoveLegal(move: ChessMove, color: PieceColor): Boolean {
        val prevBoard = board
        val testBoard = prevBoard.copyOf()
        applyToBoardArray(testBoard, move)
        board = testBoard
        val inCheck = isInCheck(color)
        board = prevBoard
        return !inCheck
    }

    private fun applyToBoardArray(target: Array<Piece?>, move: ChessMove) {
        val moving = target[move.from.index] ?: return
        target[move.from.index] = null

        if (move.isEnPassant) {
            val capturedRow = if (moving.color == PieceColor.WHITE) move.to.row + 1 else move.to.row - 1
            target[capturedRow * 8 + move.to.col] = null
        }

        if (move.isCastleKingSide) {
            val row = move.from.row
            val rook = target[row * 8 + 7]
            target[row * 8 + 7] = null
            target[row * 8 + 5] = rook
        } else if (move.isCastleQueenSide) {
            val row = move.from.row
            val rook = target[row * 8 + 0]
            target[row * 8 + 0] = null
            target[row * 8 + 3] = rook
        }

        target[move.to.index] = if (move.promotion != null) {
            Piece(moving.color, move.promotion)
        } else {
            moving
        }
    }

    private fun generatePseudoMoves(color: PieceColor): List<ChessMove> {
        val moves = ArrayList<ChessMove>(48)
        for (i in 0..63) {
            val p = board[i] ?: continue
            if (p.color != color) continue
            val r = i / 8
            val c = i % 8
            when (p.type) {
                PieceType.PAWN -> addPawnMoves(moves, r, c, color)
                PieceType.KNIGHT -> addKnightMoves(moves, r, c, color)
                PieceType.BISHOP -> addSlidingMoves(moves, r, c, color, DIAG_DIRS)
                PieceType.ROOK -> addSlidingMoves(moves, r, c, color, ORTHO_DIRS)
                PieceType.QUEEN -> {
                    addSlidingMoves(moves, r, c, color, ORTHO_DIRS)
                    addSlidingMoves(moves, r, c, color, DIAG_DIRS)
                }
                PieceType.KING -> addKingMoves(moves, r, c, color)
            }
        }
        return moves
    }

    private fun addPawnMoves(moves: MutableList<ChessMove>, r: Int, c: Int, color: PieceColor) {
        val dir = if (color == PieceColor.WHITE) -1 else 1
        val startRow = if (color == PieceColor.WHITE) 6 else 1
        val promoRow = if (color == PieceColor.WHITE) 0 else 7
        val from = Square(r, c)

        val oneStepR = r + dir
        if (oneStepR in 0..7 && board[oneStepR * 8 + c] == null) {
            val to = Square(oneStepR, c)
            if (oneStepR == promoRow) {
                addPromotions(moves, from, to, false)
            } else {
                moves.add(ChessMove(from, to))
                val twoStepR = r + 2 * dir
                if (r == startRow && twoStepR in 0..7 && board[twoStepR * 8 + c] == null) {
                    moves.add(ChessMove(from, Square(twoStepR, c)))
                }
            }
        }

        // Captures & en passant
        for (dc in intArrayOf(-1, 1)) {
            val nc = c + dc
            if (nc !in 0..7 || oneStepR !in 0..7) continue
            val to = Square(oneStepR, nc)
            val target = board[to.index]
            if (target != null && target.color != color) {
                if (oneStepR == promoRow) {
                    addPromotions(moves, from, to, true)
                } else {
                    moves.add(ChessMove(from, to, isCapture = true))
                }
            } else if (enPassantTarget != null && enPassantTarget == to) {
                moves.add(ChessMove(from, to, isCapture = true, isEnPassant = true))
            }
        }
    }

    private fun addPromotions(moves: MutableList<ChessMove>, from: Square, to: Square, isCapture: Boolean) {
        for (promo in PROMO_TYPES) {
            moves.add(ChessMove(from, to, promotion = promo, isCapture = isCapture))
        }
    }

    private fun addKnightMoves(moves: MutableList<ChessMove>, r: Int, c: Int, color: PieceColor) {
        val from = Square(r, c)
        for (d in KNIGHT_OFFSETS) {
            val nr = r + d[0]
            val nc = c + d[1]
            if (nr !in 0..7 || nc !in 0..7) continue
            val target = board[nr * 8 + nc]
            if (target == null) {
                moves.add(ChessMove(from, Square(nr, nc)))
            } else if (target.color != color) {
                moves.add(ChessMove(from, Square(nr, nc), isCapture = true))
            }
        }
    }

    private fun addSlidingMoves(
        moves: MutableList<ChessMove>,
        r: Int,
        c: Int,
        color: PieceColor,
        dirs: Array<IntArray>
    ) {
        val from = Square(r, c)
        for (d in dirs) {
            var nr = r + d[0]
            var nc = c + d[1]
            while (nr in 0..7 && nc in 0..7) {
                val target = board[nr * 8 + nc]
                if (target == null) {
                    moves.add(ChessMove(from, Square(nr, nc)))
                } else {
                    if (target.color != color) {
                        moves.add(ChessMove(from, Square(nr, nc), isCapture = true))
                    }
                    break
                }
                nr += d[0]
                nc += d[1]
            }
        }
    }

    private fun addKingMoves(moves: MutableList<ChessMove>, r: Int, c: Int, color: PieceColor) {
        val from = Square(r, c)
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = r + dr
                val nc = c + dc
                if (nr !in 0..7 || nc !in 0..7) continue
                val target = board[nr * 8 + nc]
                if (target == null) {
                    moves.add(ChessMove(from, Square(nr, nc)))
                } else if (target.color != color) {
                    moves.add(ChessMove(from, Square(nr, nc), isCapture = true))
                }
            }
        }

        // Castling
        val homeRow = if (color == PieceColor.WHITE) 7 else 0
        if (r == homeRow && c == 4 && !isSquareAttacked(homeRow, 4, color.opposite())) {
            val canKingSide = if (color == PieceColor.WHITE) castling.whiteKingSide else castling.blackKingSide
            if (canKingSide &&
                board[homeRow * 8 + 5] == null &&
                board[homeRow * 8 + 6] == null &&
                board[homeRow * 8 + 7]?.let { it.color == color && it.type == PieceType.ROOK } == true &&
                !isSquareAttacked(homeRow, 5, color.opposite()) &&
                !isSquareAttacked(homeRow, 6, color.opposite())
            ) {
                moves.add(ChessMove(from, Square(homeRow, 6), isCastleKingSide = true))
            }

            val canQueenSide = if (color == PieceColor.WHITE) castling.whiteQueenSide else castling.blackQueenSide
            if (canQueenSide &&
                board[homeRow * 8 + 3] == null &&
                board[homeRow * 8 + 2] == null &&
                board[homeRow * 8 + 1] == null &&
                board[homeRow * 8 + 0]?.let { it.color == color && it.type == PieceType.ROOK } == true &&
                !isSquareAttacked(homeRow, 3, color.opposite()) &&
                !isSquareAttacked(homeRow, 2, color.opposite())
            ) {
                moves.add(ChessMove(from, Square(homeRow, 2), isCastleQueenSide = true))
            }
        }
    }

    /**
     * Plays a legal move and returns the recorded move metadata. Returns null if illegal.
     */
    fun makeMove(move: ChessMove, recordSan: Boolean = true): MoveRecord? {
        val legal = generateLegalMoves(turn).firstOrNull {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        } ?: return null

        val fenBefore = if (recordSan) toFen() else ""
        val movingPiece = board[legal.from.index] ?: return null
        val capturedPiece = if (legal.isEnPassant) {
            val capRow = if (movingPiece.color == PieceColor.WHITE) legal.to.row + 1 else legal.to.row - 1
            board[capRow * 8 + legal.to.col]
        } else {
            board[legal.to.index]
        }

        val disambiguation = if (recordSan) computeDisambiguation(legal, movingPiece) else ""

        // Save undo snapshot
        snapshots.addLast(
            ChessSnapshot(
                board = board.copyOf(),
                turn = turn,
                castling = castling,
                enPassantTarget = enPassantTarget,
                halfMoveClock = halfMoveClock,
                fullMoveNumber = fullMoveNumber,
                lastMove = lastMove,
                positionCounts = positionCounts.toMap()
            )
        )

        // Apply board update
        applyToBoardArray(board, legal)

        // Update castling rights
        var newCastling = castling
        if (movingPiece.type == PieceType.KING) {
            newCastling = if (movingPiece.color == PieceColor.WHITE) {
                newCastling.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                newCastling.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (legal.from == Square(7, 0) || legal.to == Square(7, 0)) newCastling = newCastling.copy(whiteQueenSide = false)
        if (legal.from == Square(7, 7) || legal.to == Square(7, 7)) newCastling = newCastling.copy(whiteKingSide = false)
        if (legal.from == Square(0, 0) || legal.to == Square(0, 0)) newCastling = newCastling.copy(blackQueenSide = false)
        if (legal.from == Square(0, 7) || legal.to == Square(0, 7)) newCastling = newCastling.copy(blackKingSide = false)
        castling = newCastling

        // Update en passant target
        enPassantTarget = if (movingPiece.type == PieceType.PAWN && abs(legal.to.row - legal.from.row) == 2) {
            Square((legal.from.row + legal.to.row) / 2, legal.from.col)
        } else {
            null
        }

        // Update clocks
        halfMoveClock = if (movingPiece.type == PieceType.PAWN || legal.isCapture) 0 else halfMoveClock + 1
        if (turn == PieceColor.BLACK) fullMoveNumber++

        turn = turn.opposite()
        lastMove = legal

        val repKey = repetitionKey()
        positionCounts[repKey] = (positionCounts[repKey] ?: 0) + 1

        val inCheck = isInCheck(turn)
        val isMate = inCheck && generateLegalMoves(turn).isEmpty()
        val san = if (recordSan) formatSan(legal, movingPiece, disambiguation, inCheck, isMate) else legal.toUci()
        val fenAfter = if (recordSan) toFen() else ""

        val record = MoveRecord(
            move = legal,
            san = san,
            fenBefore = fenBefore,
            fenAfter = fenAfter,
            movedPiece = movingPiece,
            capturedPiece = capturedPiece,
            isCheck = inCheck,
            isCheckmate = isMate
        )
        moveHistory.add(record)
        return record
    }

    /**
     * Fast push/pop for AI search (skips SAN & FEN string building).
     */
    fun makeMoveFast(move: ChessMove): Boolean {
        val movingPiece = board[move.from.index] ?: return false
        snapshots.addLast(
            ChessSnapshot(
                board = board.copyOf(),
                turn = turn,
                castling = castling,
                enPassantTarget = enPassantTarget,
                halfMoveClock = halfMoveClock,
                fullMoveNumber = fullMoveNumber,
                lastMove = lastMove,
                positionCounts = emptyMap()
            )
        )
        applyToBoardArray(board, move)

        var newCastling = castling
        if (movingPiece.type == PieceType.KING) {
            newCastling = if (movingPiece.color == PieceColor.WHITE) {
                newCastling.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                newCastling.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) newCastling = newCastling.copy(whiteQueenSide = false)
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) newCastling = newCastling.copy(whiteKingSide = false)
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) newCastling = newCastling.copy(blackQueenSide = false)
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) newCastling = newCastling.copy(blackKingSide = false)
        castling = newCastling

        enPassantTarget = if (movingPiece.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else {
            null
        }
        halfMoveClock = if (movingPiece.type == PieceType.PAWN || move.isCapture) 0 else halfMoveClock + 1
        if (turn == PieceColor.BLACK) fullMoveNumber++
        turn = turn.opposite()
        lastMove = move
        return true
    }

    fun undoMoveFast(): Boolean {
        val snap = snapshots.removeLastOrNull() ?: return false
        board = snap.board
        turn = snap.turn
        castling = snap.castling
        enPassantTarget = snap.enPassantTarget
        halfMoveClock = snap.halfMoveClock
        fullMoveNumber = snap.fullMoveNumber
        lastMove = snap.lastMove
        return true
    }

    fun undoMove(): MoveRecord? {
        val snap = snapshots.removeLastOrNull() ?: return null
        board = snap.board
        turn = snap.turn
        castling = snap.castling
        enPassantTarget = snap.enPassantTarget
        halfMoveClock = snap.halfMoveClock
        fullMoveNumber = snap.fullMoveNumber
        lastMove = snap.lastMove
        positionCounts.clear()
        positionCounts.putAll(snap.positionCounts)
        return if (moveHistory.isNotEmpty()) moveHistory.removeAt(moveHistory.lastIndex) else null
    }

    private fun computeDisambiguation(move: ChessMove, moving: Piece): String {
        if (moving.type == PieceType.PAWN || moving.type == PieceType.KING) return ""
        val ambiguous = generateLegalMoves(turn).filter {
            it.to == move.to &&
                it.from != move.from &&
                board[it.from.index]?.let { p -> p.type == moving.type && p.color == moving.color } == true
        }
        if (ambiguous.isEmpty()) return ""
        val sameFile = ambiguous.any { it.from.col == move.from.col }
        val sameRank = ambiguous.any { it.from.row == move.from.row }
        return when {
            !sameFile -> ('a' + move.from.col).toString()
            !sameRank -> (8 - move.from.row).toString()
            else -> move.from.toAlgebraic()
        }
    }

    private fun formatSan(
        move: ChessMove,
        moving: Piece,
        disambiguation: String,
        inCheck: Boolean,
        isMate: Boolean
    ): String {
        val base = when {
            move.isCastleKingSide -> "O-O"
            move.isCastleQueenSide -> "O-O-O"
            moving.type == PieceType.PAWN -> {
                val cap = if (move.isCapture) "${'a' + move.from.col}x" else ""
                val promo = move.promotion?.let { "=${it.symbol}" } ?: ""
                "$cap${move.to.toAlgebraic()}$promo"
            }
            else -> {
                val cap = if (move.isCapture) "x" else ""
                "${moving.type.symbol}$disambiguation$cap${move.to.toAlgebraic()}"
            }
        }
        return when {
            isMate -> "$base#"
            inCheck -> "$base+"
            else -> base
        }
    }

    fun getCapturedPieces(): Pair<List<PieceType>, List<PieceType>> {
        val capturedByWhite = mutableListOf<PieceType>()
        val capturedByBlack = mutableListOf<PieceType>()
        val remaining = mutableMapOf<Pair<PieceColor, PieceType>, Int>()
        for (p in board) {
            if (p != null) {
                val key = p.color to p.type
                remaining[key] = (remaining[key] ?: 0) + 1
            }
        }
        val expected = mapOf(
            PieceType.QUEEN to 1,
            PieceType.ROOK to 2,
            PieceType.BISHOP to 2,
            PieceType.KNIGHT to 2,
            PieceType.PAWN to 8
        )
        for ((type, count) in expected) {
            val missingBlack = (count - (remaining[PieceColor.BLACK to type] ?: 0)).coerceAtLeast(0)
            repeat(missingBlack) { capturedByWhite.add(type) }
            val missingWhite = (count - (remaining[PieceColor.WHITE to type] ?: 0)).coerceAtLeast(0)
            repeat(missingWhite) { capturedByBlack.add(type) }
        }
        return capturedByWhite to capturedByBlack
    }

    fun getMaterialAdvantage(): Int {
        var whiteScore = 0
        var blackScore = 0
        for (p in board) {
            if (p == null || p.type == PieceType.KING) continue
            val pts = when (p.type) {
                PieceType.PAWN -> 1
                PieceType.KNIGHT, PieceType.BISHOP -> 3
                PieceType.ROOK -> 5
                PieceType.QUEEN -> 9
                PieceType.KING -> 0
            }
            if (p.color == PieceColor.WHITE) whiteScore += pts else blackScore += pts
        }
        return whiteScore - blackScore
    }

    companion object {
        const val STARTING_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        private val PROMO_TYPES = arrayOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
        private val KNIGHT_OFFSETS = arrayOf(
            intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
            intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1)
        )
        private val ORTHO_DIRS = arrayOf(
            intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1)
        )
        private val DIAG_DIRS = arrayOf(
            intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1)
        )

        fun sanForMove(fenBefore: String, move: ChessMove): String {
            val engine = ChessEngine(fenBefore)
            return engine.makeMove(move, recordSan = true)?.san ?: move.toUci()
        }
    }
}
