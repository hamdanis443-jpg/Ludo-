package com.example.engine

import com.example.model.BoardCell
import com.example.model.Pawn
import com.example.model.PawnZone
import com.example.model.PlayerColor

/**
 * Exact 15x15 classic Ludo board coordinates.
 * Row 0 is top, Col 0 is left.
 */
object BoardGeometry {

    const val GRID_SIZE = 15

    // 52 clockwise outer track cells starting from RED's launch square (6, 1).
    val OUTER_TRACK: List<BoardCell> = listOf(
        // 0..4: Red arm top row going right
        BoardCell(1, 6), BoardCell(2, 6), BoardCell(3, 6), BoardCell(4, 6), BoardCell(5, 6),
        // 5..10: Green arm left col going up
        BoardCell(6, 5), BoardCell(6, 4), BoardCell(6, 3), BoardCell(6, 2), BoardCell(6, 1), BoardCell(6, 0),
        // 11: Green home entry
        BoardCell(7, 0),
        // 12: Top right turn
        BoardCell(8, 0),
        // 13..17: Green arm right col going down (13 = GREEN START)
        BoardCell(8, 1), BoardCell(8, 2), BoardCell(8, 3), BoardCell(8, 4), BoardCell(8, 5),
        // 18..23: Yellow arm top row going right
        BoardCell(9, 6), BoardCell(10, 6), BoardCell(11, 6), BoardCell(12, 6), BoardCell(13, 6), BoardCell(14, 6),
        // 24: Yellow home entry
        BoardCell(14, 7),
        // 25: Right bottom turn
        BoardCell(14, 8),
        // 26..30: Yellow arm bottom row going left (26 = YELLOW START)
        BoardCell(13, 8), BoardCell(12, 8), BoardCell(11, 8), BoardCell(10, 8), BoardCell(9, 8),
        // 31..36: Blue arm right col going down
        BoardCell(8, 9), BoardCell(8, 10), BoardCell(8, 11), BoardCell(8, 12), BoardCell(8, 13), BoardCell(8, 14),
        // 37: Blue home entry
        BoardCell(7, 14),
        // 38: Bottom left turn
        BoardCell(6, 14),
        // 39..43: Blue arm left col going up (39 = BLUE START)
        BoardCell(6, 13), BoardCell(6, 12), BoardCell(6, 11), BoardCell(6, 10), BoardCell(6, 9),
        // 44..49: Red arm bottom row going left
        BoardCell(5, 8), BoardCell(4, 8), BoardCell(3, 8), BoardCell(2, 8), BoardCell(1, 8), BoardCell(0, 8),
        // 50: Red home entry
        BoardCell(0, 7),
        // 51: Left top turn
        BoardCell(0, 6)
    )

    val HOME_COLUMNS: Map<PlayerColor, List<BoardCell>> = mapOf(
        PlayerColor.RED to listOf(
            BoardCell(1, 7), BoardCell(2, 7), BoardCell(3, 7), BoardCell(4, 7), BoardCell(5, 7)
        ),
        PlayerColor.GREEN to listOf(
            BoardCell(7, 1), BoardCell(7, 2), BoardCell(7, 3), BoardCell(7, 4), BoardCell(7, 5)
        ),
        PlayerColor.YELLOW to listOf(
            BoardCell(13, 7), BoardCell(12, 7), BoardCell(11, 7), BoardCell(10, 7), BoardCell(9, 7)
        ),
        PlayerColor.BLUE to listOf(
            BoardCell(7, 13), BoardCell(7, 12), BoardCell(7, 11), BoardCell(7, 10), BoardCell(7, 9)
        )
    )

    val START_SQUARES: Set<Int> = setOf(0, 13, 26, 39)
    val MID_STAR_SQUARES: Set<Int> = setOf(8, 21, 34, 47)

    fun startOwner(trackIndex: Int): PlayerColor? = when (trackIndex) {
        0 -> PlayerColor.RED
        13 -> PlayerColor.GREEN
        26 -> PlayerColor.YELLOW
        39 -> PlayerColor.BLUE
        else -> null
    }

    /**
     * Exact floating-point center position (in 0f..15f board grid units) for a pawn resting in its yard.
     * Supports 1 to 8 tokens arranged symmetrically inside the 6x6 yard inner court (approx 0.90..5.10).
     */
    fun yardSlotCenter(color: PlayerColor, slotIndex: Int, totalTokens: Int = 4): Pair<Float, Float> {
        val (baseX, baseY) = when (color) {
            PlayerColor.RED -> 0f to 0f
            PlayerColor.GREEN -> 9f to 0f
            PlayerColor.YELLOW -> 9f to 9f
            PlayerColor.BLUE -> 0f to 9f
        }
        val n = totalTokens.coerceIn(1, 8)
        val idx = slotIndex.coerceIn(0, n - 1)
        val (dx, dy) = when (n) {
            1 -> 3.0f to 3.0f
            2 -> (if (idx == 0) 2.02f else 3.98f) to 3.0f
            3 -> when (idx) {
                0 -> 2.0f to 2.25f
                1 -> 4.0f to 2.25f
                else -> 3.0f to 3.95f
            }
            4 -> {
                val x = if (idx % 2 == 0) 2.02f else 3.98f
                val y = if (idx < 2) 2.02f else 3.98f
                x to y
            }
            5 -> when (idx) {
                0 -> 1.82f to 2.15f
                1 -> 3.0f to 2.15f
                2 -> 4.18f to 2.15f
                3 -> 2.35f to 3.85f
                else -> 3.65f to 3.85f
            }
            6 -> {
                val col = idx % 3
                val row = idx / 3
                val x = 1.78f + col * 1.22f
                val y = if (row == 0) 2.15f else 3.85f
                x to y
            }
            7 -> when (idx) {
                0 -> 1.78f to 2.15f
                1 -> 3.0f to 2.15f
                2 -> 4.22f to 2.15f
                3 -> 1.50f to 3.85f
                4 -> 2.50f to 3.85f
                5 -> 3.50f to 3.85f
                else -> 4.50f to 3.85f
            }
            else -> {
                // 8 tokens: crisp 4x2 grid inside the 6x6 inner court
                val col = idx % 4
                val row = idx / 4
                val x = 1.52f + col * 0.99f
                val y = if (row == 0) 2.18f else 3.82f
                x to y
            }
        }
        return (baseX + dx) to (baseY + dy)
    }

    /**
     * Center cell inside the central 3x3 royal home triangle for finished pawns (supports 1 to 8 tokens).
     */
    fun finishSlotCenter(color: PlayerColor, slotIndex: Int, totalTokens: Int = 4): Pair<Float, Float> {
        val (cx, cy) = when (color) {
            PlayerColor.RED -> 6.52f to 7.5f
            PlayerColor.GREEN -> 7.5f to 6.52f
            PlayerColor.YELLOW -> 8.48f to 7.5f
            PlayerColor.BLUE -> 7.5f to 8.48f
        }
        val n = totalTokens.coerceIn(1, 8)
        val idx = slotIndex.coerceIn(0, n - 1)
        val (alongBase, depthOffset) = if (n <= 4) {
            val offsetA = when (idx) {
                0 -> -0.22f
                1 -> 0.22f
                2 -> -0.22f
                else -> 0.22f
            }
            val offsetB = when (idx) {
                0, 1 -> -0.14f
                else -> 0.16f
            }
            offsetA to offsetB
        } else {
            // Two neat rows tucked cleanly inside each colored home triangle
            val outerCount = if (n <= 6) 3 else 4
            if (idx < outerCount) {
                val span = if (outerCount == 3) 0.64f else 0.78f
                val t = if (outerCount == 1) 0f else (idx.toFloat() / (outerCount - 1)) - 0.5f
                (t * span * 1.4f) to -0.26f
            } else {
                val innerIdx = idx - outerCount
                val innerCount = (n - outerCount).coerceAtLeast(1)
                val span = when (innerCount) {
                    1 -> 0f
                    2 -> 0.34f
                    3 -> 0.50f
                    else -> 0.60f
                }
                val t = if (innerCount == 1) 0f else (innerIdx.toFloat() / (innerCount - 1)) - 0.5f
                (t * span * 1.4f) to 0.14f
            }
        }
        return when (color) {
            PlayerColor.RED -> (cx + depthOffset) to (cy + alongBase)
            PlayerColor.YELLOW -> (cx - depthOffset) to (cy + alongBase)
            PlayerColor.GREEN -> (cx + alongBase) to (cy + depthOffset)
            PlayerColor.BLUE -> (cx + alongBase) to (cy - depthOffset)
        }
    }

    fun cellFor(zone: PawnZone, color: PlayerColor, trackIndex: Int, homeStep: Int): BoardCell {
        return when (zone) {
            PawnZone.TRACK -> OUTER_TRACK[trackIndex.floorMod(52)]
            PawnZone.HOME_COLUMN -> HOME_COLUMNS[color]!![homeStep.coerceIn(0, 4)]
            PawnZone.FINISHED -> when (color) {
                PlayerColor.RED -> BoardCell(6, 7)
                PlayerColor.GREEN -> BoardCell(7, 6)
                PlayerColor.YELLOW -> BoardCell(8, 7)
                PlayerColor.BLUE -> BoardCell(7, 8)
            }
            PawnZone.YARD -> OUTER_TRACK[color.startTrackIndex]
        }
    }

    fun pawnCenter(pawn: Pawn, totalTokens: Int = 4): Pair<Float, Float> {
        return when (pawn.zone) {
            PawnZone.YARD -> yardSlotCenter(pawn.color, pawn.slotIndex, totalTokens)
            PawnZone.TRACK -> {
                val cell = OUTER_TRACK[pawn.trackIndex.floorMod(52)]
                (cell.col + 0.5f) to (cell.row + 0.5f)
            }
            PawnZone.HOME_COLUMN -> {
                val cell = HOME_COLUMNS[pawn.color]!![pawn.homeStep.coerceIn(0, 4)]
                (cell.col + 0.5f) to (cell.row + 0.5f)
            }
            PawnZone.FINISHED -> finishSlotCenter(pawn.color, pawn.slotIndex, totalTokens)
        }
    }

    fun homeLockGateCenter(color: PlayerColor): Pair<Float, Float> {
        return when (color) {
            PlayerColor.RED -> 1.0f to 7.5f
            PlayerColor.GREEN -> 7.5f to 1.0f
            PlayerColor.YELLOW -> 14.0f to 7.5f
            PlayerColor.BLUE -> 7.5f to 14.0f
        }
    }

    private fun Int.floorMod(mod: Int): Int = ((this % mod) + mod) % mod
}
