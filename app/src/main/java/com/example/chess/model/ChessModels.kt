package com.example.chess.model

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val symbol: Char, val value: Int, val label: String) {
    PAWN('P', 100, "Pawn"),
    KNIGHT('N', 320, "Knight"),
    BISHOP('B', 330, "Bishop"),
    ROOK('R', 500, "Rook"),
    QUEEN('Q', 900, "Queen"),
    KING('K', 20000, "King");

    fun fenChar(color: PieceColor): Char = if (color == PieceColor.WHITE) symbol else symbol.lowercaseChar()

    companion object {
        fun fromChar(c: Char): Pair<PieceColor, PieceType>? {
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            val type = when (c.uppercaseChar()) {
                'P' -> PAWN
                'N' -> KNIGHT
                'B' -> BISHOP
                'R' -> ROOK
                'Q' -> QUEEN
                'K' -> KING
                else -> return null
            }
            return color to type
        }
    }
}

data class Piece(
    val color: PieceColor,
    val type: PieceType
) {
    fun fenChar(): Char = type.fenChar(color)
}

/**
 * 0-indexed square where row 0 is rank 8 (top / Black back rank) and row 7 is rank 1 (bottom / White back rank).
 * col 0 is file 'a', col 7 is file 'h'.
 */
data class Square(val row: Int, val col: Int) {
    val index: Int get() = row * 8 + col
    val isValid: Boolean get() = row in 0..7 && col in 0..7

    fun toAlgebraic(): String {
        val file = ('a' + col)
        val rank = (8 - row)
        return "$file$rank"
    }

    companion object {
        fun fromIndex(index: Int): Square = Square(index / 8, index % 8)

        fun fromAlgebraic(str: String): Square? {
            if (str.length != 2) return null
            val col = str[0] - 'a'
            val rank = str[1] - '0'
            if (col !in 0..7 || rank !in 1..8) return null
            return Square(8 - rank, col)
        }
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFen(): String {
        val sb = StringBuilder()
        if (whiteKingSide) sb.append('K')
        if (whiteQueenSide) sb.append('Q')
        if (blackKingSide) sb.append('k')
        if (blackQueenSide) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        val NONE = CastlingRights(false, false, false, false)

        fun fromFen(str: String): CastlingRights {
            if (str == "-") return NONE
            return CastlingRights(
                whiteKingSide = 'K' in str,
                whiteQueenSide = 'Q' in str,
                blackKingSide = 'k' in str,
                blackQueenSide = 'q' in str
            )
        }
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCapture: Boolean = false,
    val isEnPassant: Boolean = false,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false
) {
    fun toUci(): String {
        val promo = promotion?.symbol?.lowercaseChar()?.toString() ?: ""
        return "${from.toAlgebraic()}${to.toAlgebraic()}$promo"
    }
}

sealed class ChessGameStatus {
    data object Active : ChessGameStatus()
    data class Checkmate(val winner: PieceColor) : ChessGameStatus()
    data class Timeout(val winner: PieceColor) : ChessGameStatus()
    data class Resigned(val winner: PieceColor) : ChessGameStatus()
    data object Stalemate : ChessGameStatus()
    data object DrawFiftyMove : ChessGameStatus()
    data object DrawRepetition : ChessGameStatus()
    data object DrawInsufficientMaterial : ChessGameStatus()

    val isGameOver: Boolean get() = this !is Active
}

data class MoveRecord(
    val move: ChessMove,
    val san: String,
    val fenBefore: String,
    val fenAfter: String,
    val movedPiece: Piece,
    val capturedPiece: Piece?,
    val isCheck: Boolean,
    val isCheckmate: Boolean
)

data class ChessSnapshot(
    val board: Array<Piece?>,
    val turn: PieceColor,
    val castling: CastlingRights,
    val enPassantTarget: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int,
    val lastMove: ChessMove?,
    val positionCounts: Map<String, Int>
)

data class ChessState(
    val board: List<Piece?>,
    val turn: PieceColor,
    val castling: CastlingRights,
    val enPassantTarget: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int,
    val lastMove: ChessMove?,
    val status: ChessGameStatus,
    val inCheck: Boolean,
    val checkedKingSquare: Square?,
    val history: List<MoveRecord>
) {
    fun pieceAt(square: Square): Piece? =
        if (square.isValid) board[square.index] else null

    fun pieceAt(row: Int, col: Int): Piece? =
        if (row in 0..7 && col in 0..7) board[row * 8 + col] else null
}

enum class ChessMode(val label: String) {
    PVP("Player vs Player"),
    PVE("Player vs Robot"),
    LEARN("Learn Chess")
}

enum class ChessTimerPreset(val label: String, val initialMillis: Long?) {
    NONE("No Timer", null),
    MIN_3("3 min", 3 * 60_000L),
    MIN_5("5 min", 5 * 60_000L),
    MIN_10("10 min", 10 * 60_000L),
    MIN_30("30 min", 30 * 60_000L)
}

enum class ChessTheme(val label: String) {
    ROYAL_BLUE("Royal Blue"),
    WOODEN("Wooden")
}

enum class PlayerColorChoice(val label: String) {
    WHITE("White"),
    BLACK("Black"),
    RANDOM("Random")
}

enum class MoveQuality(val label: String) {
    GOOD("Good"),
    INACCURACY("Inaccuracy"),
    MISTAKE("Mistake"),
    BLUNDER("Blunder")
}

data class ReviewedMove(
    val plyIndex: Int,
    val fullMoveNumber: Int,
    val color: PieceColor,
    val san: String,
    val playedMove: ChessMove,
    val bestMove: ChessMove?,
    val bestMoveSan: String?,
    val quality: MoveQuality,
    val centipawnLoss: Int,
    val evalBeforeCp: Int,
    val evalAfterCp: Int,
    val fenBefore: String,
    val fenAfter: String,
    val explanation: String
)

data class ChessReviewSummary(
    val moves: List<ReviewedMove>,
    val whiteAccuracy: Int,
    val blackAccuracy: Int,
    val whiteCounts: Map<MoveQuality, Int>,
    val blackCounts: Map<MoveQuality, Int>
)

data class LessonStep(
    val title: String,
    val instruction: String,
    val fen: String,
    val expectedMovesUci: List<String>,
    val hintMoveUci: String?,
    val hintText: String,
    val successText: String,
    val highlightSquares: List<String> = emptyList(),
    val showArrowUci: String? = null
)

data class ChessLesson(
    val id: String,
    val category: String,
    val title: String,
    val summary: String,
    val steps: List<LessonStep>
)
