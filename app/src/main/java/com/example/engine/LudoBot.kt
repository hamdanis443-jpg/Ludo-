package com.example.engine

import com.example.model.BotDifficulty
import com.example.model.DoubleCaptureMode
import com.example.model.GameMove
import com.example.model.GameState
import com.example.model.Pawn
import com.example.model.PawnZone
import com.example.model.PlayerColor
import com.example.model.SurpriseType
import kotlin.random.Random

/**
 * Rule-aware AI Bot for Casual, Tactical, and Grandmaster difficulties.
 * Adapts intelligently to Kill-to-Win, Double Goti protection, Blockades, and Pair Moves.
 */
object LudoBot {

    fun chooseBestDieAndMove(state: GameState): Pair<Int, GameMove>? {
        val candidates = mutableListOf<Triple<Int, GameMove, Float>>()
        val difficulty = state.rules.botDifficulty
        val availableIndices = state.remainingDieIndices
        val hasTwoRemaining = availableIndices.size == 2

        for (dieIdx in availableIndices) {
            val moves = LudoEngine.getLegalMoves(state, state.dicePool[dieIdx])
            for (move in moves) {
                var score = scoreMove(state, move, difficulty)
                if (hasTwoRemaining) {
                    val outcome = LudoEngine.applyMove(state, move, spentDieIndex = dieIdx)
                    if (outcome.playerWonNow) {
                        score += 500f
                    } else if (outcome.hasRemainingDieMove) {
                        // Strongly prefer die orders that let the AI use BOTH dice!
                        score += 140f
                        if (difficulty != BotDifficulty.EASY) {
                            val followUpBest = outcome.state.validMoves.maxOfOrNull { followMove ->
                                scoreMove(outcome.state, followMove, difficulty)
                            } ?: 0f
                            score += followUpBest * 0.55f
                        }
                    }
                }
                candidates += Triple(dieIdx, move, score)
            }
        }
        if (candidates.isEmpty()) return null
        if (difficulty == BotDifficulty.EASY && Random.nextFloat() < 0.35f) {
            val pick = candidates.random()
            return pick.first to pick.second
        }
        val best = candidates.maxByOrNull { it.third } ?: return null
        return best.first to best.second
    }

    fun chooseMove(state: GameState, moves: List<GameMove>): GameMove {
        if (moves.size == 1) return moves.first()
        val difficulty = state.rules.botDifficulty
        if (difficulty == BotDifficulty.EASY && Random.nextFloat() < 0.45f) {
            return moves.random()
        }

        val scored = moves.map { move -> move to scoreMove(state, move, difficulty) }
        val sorted = scored.sortedByDescending { it.second }
        return if (difficulty == BotDifficulty.EASY) {
            sorted.take(2).random().first
        } else {
            sorted.first().first
        }
    }

    private fun scoreMove(state: GameState, move: GameMove, difficulty: BotDifficulty): Float {
        val color = state.controlledColor
        val rules = state.rules
        val homeLocked = state.isHomeLocked(color)
        val masterBoost = if (difficulty == BotDifficulty.MASTER) 1.35f else 1.0f
        var score = 0f

        // 1. Finishing a pawn is always top priority
        if (move.destinationZone == PawnZone.FINISHED) {
            score += if (move.isPairMove) 180f else 120f
        }

        // 2. Captures (massively boosted if Home is currently LOCKED, and extra bonus if saving a teammate!)
        if (move.capturesPawnIds.isNotEmpty()) {
            score += (if (homeLocked) 220f else 95f) * move.capturesPawnIds.size * masterBoost
            if (state.isTeamGame) {
                val savesTeammate = move.capturesPawnIds.any { capId ->
                    val victim = state.pawns.firstOrNull { it.id == capId } ?: return@any false
                    if (victim.zone != PawnZone.TRACK) return@any false
                    state.pawns.any { ally ->
                        ally.zone == PawnZone.TRACK &&
                            state.areTeammates(color, ally.color) &&
                            !LudoEngine.isSafeSquare(ally.trackIndex, rules) &&
                            ((ally.trackIndex - victim.trackIndex + 52) % 52) in 1..6
                    }
                }
                if (savesTeammate) {
                    score += 48f * masterBoost
                }
            }
        }

        // 3. Spawning pawns out of yard to maximize options
        if (move.isSpawn) {
            val activeOnBoard = state.pawns.count { it.color == color && it.zone != PawnZone.YARD && it.zone != PawnZone.FINISHED }
            score += when {
                activeOnBoard == 0 -> 85f
                activeOnBoard == 1 -> 45f
                else -> 28f
            }
        }

        // 4. Entering home column safely
        val movingPawn = state.pawns.first { it.id == move.primaryPawnId }
        if (movingPawn.zone == PawnZone.TRACK && move.destinationZone == PawnZone.HOME_COLUMN) {
            score += 72f * masterBoost
        } else if (move.destinationZone == PawnZone.HOME_COLUMN) {
            score += 20f + move.destinationHomeStep * 6f
        }

        // 5. Forming a Double Goti (stacking with an ally pawn on TRACK)
        if (move.destinationZone == PawnZone.TRACK && !move.isPairMove) {
            val alliesAtDest = state.pawns.count {
                it.color == color && it.zone == PawnZone.TRACK && it.trackIndex == move.destinationTrackIndex && it.id !in move.pawnIds
            }
            if (alliesAtDest >= 1) {
                var stackBonus = 32f
                if (rules.doubleCaptureMode == DoubleCaptureMode.DOUBLE_ONLY) stackBonus += 28f
                if (!rules.canJumpOverDouble) stackBonus += 22f
                score += stackBonus * masterBoost
            }
        }

        // 6. Safe stars
        if (move.destinationZone == PawnZone.TRACK && LudoEngine.isSafeSquare(move.destinationTrackIndex, rules)) {
            score += 26f
        }

        // 7. Breaking own double goti penalty (unless capturing or finishing)
        if (movingPawn.zone == PawnZone.TRACK && !move.isPairMove && move.capturesPawnIds.isEmpty()) {
            val alliesLeftBehind = state.pawns.count {
                it.color == color && it.zone == PawnZone.TRACK && it.trackIndex == movingPawn.trackIndex && it.id != movingPawn.id
            }
            if (alliesLeftBehind == 1) {
                val breakPenalty = if (rules.doubleCaptureMode == DoubleCaptureMode.DOUBLE_ONLY) 24f else 10f
                score -= breakPenalty
            }
        }

        // 8. Escaping immediate danger
        if (movingPawn.zone == PawnZone.TRACK && !LudoEngine.isSafeSquare(movingPawn.trackIndex, rules)) {
            val threatNow = countImmediateThreats(state, movingPawn.trackIndex, color)
            score += threatNow * 22f * masterBoost
        }

        // 9. Avoid stepping into enemy range (unless forming protected double or safe square)
        if (move.destinationZone == PawnZone.TRACK && !LudoEngine.isSafeSquare(move.destinationTrackIndex, rules)) {
            val alliesAtDest = state.pawns.count {
                it.color == color && it.zone == PawnZone.TRACK && it.trackIndex == move.destinationTrackIndex && it.id !in move.pawnIds
            }
            val isNowProtectedDouble = move.isPairMove || (alliesAtDest >= 1 && rules.doubleCaptureMode == DoubleCaptureMode.DOUBLE_ONLY)
            if (!isNowProtectedDouble) {
                val threatAfter = countImmediateThreats(state, move.destinationTrackIndex, color)
                score -= threatAfter * (if (move.isPairMove) 10f else 24f) * masterBoost
            }
        }

        // 10. Prefer advancing pawn closest to finish when unlocked, or chasing enemies when locked
        if (move.destinationZone == PawnZone.TRACK) {
            if (homeLocked) {
                val closestEnemy = nearestEnemyAhead(state, move.destinationTrackIndex, color)
                if (closestEnemy in 1..6) score += (48f - closestEnemy * 4f) * masterBoost
            } else {
                val progress = (move.destinationTrackIndex - color.startTrackIndex + 52) % 52
                score += progress * 0.45f
            }
        }

        // 11. Slight preference for pair moves when safe & attacking
        if (move.isPairMove && move.capturesPawnIds.isEmpty()) {
            score += 8f
        }

        // 12. Crazy Mode surprise box awareness (never runs when Crazy Mode is Off)
        if (rules.crazyModeEnabled && !move.isSpawn && move.destinationZone == PawnZone.TRACK) {
            val surprise = state.surpriseTiles[move.destinationTrackIndex]
            if (surprise != null && rules.isSurpriseEnabled(surprise)) {
                score += when (surprise) {
                    SurpriseType.ROCKET -> 48f * masterBoost
                    SurpriseType.LUCKY_DICE -> 52f * masterBoost
                    SurpriseType.SHIELD -> {
                        val danger = countImmediateThreats(state, move.destinationTrackIndex, color)
                        (26f + danger * 24f) * masterBoost
                    }
                    SurpriseType.FREEZE -> 42f * masterBoost
                    SurpriseType.SWAP -> {
                        val myProg = (move.destinationTrackIndex - color.startTrackIndex + 52) % 52
                        val hasBetterTarget = LudoEngine.eligibleSwapTargets(state, movingPawn).any { opp ->
                            val oppDist = LudoEngine.distanceToFinish(opp, !state.isHomeLocked(opp.color))
                            val myDist = 52 - myProg
                            oppDist + 4 < myDist
                        }
                        if (hasBetterTarget) 36f * masterBoost else -12f
                    }
                    SurpriseType.BOMB -> {
                        val progress = (move.destinationTrackIndex - color.startTrackIndex + 52) % 52
                        if (progress > 12) -42f * masterBoost else -14f
                    }
                }
            }
        }

        // Tiny jitter so bot doesn't play robotically identical lines
        score += Random.nextFloat() * 4f
        return score
    }

    /**
     * Picks the opponent closest to winning when a Robot triggers Freeze.
     */
    fun chooseFreezeTarget(state: GameState, casterColor: PlayerColor): PlayerColor? {
        val targets = LudoEngine.eligibleFreezeTargets(state, casterColor)
        if (targets.isEmpty()) return null
        return targets.minByOrNull { opp ->
            state.pawns
                .filter { it.color == opp }
                .sumOf { LudoEngine.distanceToFinish(it, !state.isHomeLocked(opp)) }
        }
    }

    /**
     * Picks the opponent track token farthest along the board when a Robot triggers Swap.
     */
    fun chooseSwapTarget(state: GameState, myPawn: Pawn): Pawn? {
        val targets = LudoEngine.eligibleSwapTargets(state, myPawn)
        if (targets.isEmpty()) return null
        return targets.minByOrNull { opp ->
            LudoEngine.distanceToFinish(opp, !state.isHomeLocked(opp.color))
        }
    }

    private fun countImmediateThreats(state: GameState, targetTrackIndex: Int, myColor: com.example.model.PlayerColor): Int {
        return state.pawns.count { p ->
            if (p.zone != PawnZone.TRACK || state.isAllyOrSelf(p.color, myColor)) return@count false
            val dist = (targetTrackIndex - p.trackIndex + 52) % 52
            dist in 1..6
        }
    }

    private fun nearestEnemyAhead(state: GameState, fromTrackIndex: Int, myColor: com.example.model.PlayerColor): Int {
        return state.pawns
            .filter { p ->
                p.zone == PawnZone.TRACK &&
                    p.shieldTurnsLeft <= 0 &&
                    !state.isAllyOrSelf(p.color, myColor) &&
                    !LudoEngine.isSafeSquare(p.trackIndex, state.rules)
            }
            .map { (it.trackIndex - fromTrackIndex + 52) % 52 }
            .filter { it in 1..12 }
            .minOrNull() ?: 99
    }
}
