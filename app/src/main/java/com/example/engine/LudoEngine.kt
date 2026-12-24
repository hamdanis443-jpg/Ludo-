package com.example.engine

import com.example.model.BoardCell
import com.example.model.DoubleCaptureMode
import com.example.model.GameMove
import com.example.model.GameState
import com.example.model.LudoRules
import com.example.model.OpenGotiRule
import com.example.model.Pawn
import com.example.model.PawnZone
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerStats
import com.example.model.SurpriseType
import com.example.model.TurnPhase
import kotlin.random.Random

/**
 * Pure, deterministic Ludo rules engine supporting:
 * - Kill required to enter home & win (loops outer track until first capture)
 * - Double goti capture protection (double-only / kill one / kill stack)
 * - Double goti blockade jump restriction
 * - Moving a double goti pair together on even rolls (roll / 2 steps)
 * - Opening on 6 only vs 1 or 6
 * - Three sixes penalty (skip / undo last / none)
 * - Safe stars & start squares, bonus rolls on kill & home, exact roll to finish
 */
object LudoEngine {

    fun createNewGame(players: List<PlayerSlot>, rules: LudoRules): GameState {
        val tokenCount = rules.tokensPerPlayer.coerceIn(1, 8)
        val pawns = players.flatMap { slot ->
            (0 until tokenCount).map { idx ->
                Pawn(
                    id = "${slot.color.name}_$idx",
                    color = slot.color,
                    slotIndex = idx,
                    zone = PawnZone.YARD,
                    trackIndex = slot.color.startTrackIndex,
                    homeStep = 0
                )
            }
        }
        val stats = players.associate { slot ->
            slot.color to PlayerStats(color = slot.color)
        }
        val first = players.first()
        val isTeam = rules.playStyle == com.example.model.PlayStyle.TEAM && players.size == 4
        return GameState(
            players = players,
            pawns = pawns,
            currentTurnIndex = 0,
            diceValue = 6,
            consecutiveSixes = 0,
            phase = TurnPhase.WAITING_ROLL,
            validMoves = emptyList(),
            preferPairMove = false,
            stats = stats,
            finishOrder = emptyList(),
            winningTeam = null,
            lastMovedPawnId = null,
            statusMessage = if (isTeam) {
                "${possessiveTurnLabel(first.name)} (Team A) — Roll ${if (rules.diceCount == 2) "the dice" else "the die"}"
            } else {
                "${possessiveTurnLabel(first.name)} — Roll ${if (rules.diceCount == 2) "the dice" else "the die"}"
            },
            rules = rules,
            surpriseTiles = if (rules.crazyModeEnabled) generateSurpriseTiles(rules) else emptyMap()
        )
    }

    /**
     * Generates a balanced spread of surprise boxes across non-start, non-star outer track squares.
     * Returns empty map when Crazy Mode is Off or all surprise switches are Off.
     */
    fun generateSurpriseTiles(
        rules: LudoRules,
        random: Random = Random.Default,
        desiredCount: Int = 9
    ): Map<Int, SurpriseType> {
        if (!rules.crazyModeEnabled) return emptyMap()
        val enabled = rules.enabledSurprises()
        if (enabled.isEmpty()) return emptyMap()

        val eligible = (0 until 52).filter { idx ->
            idx !in BoardGeometry.START_SQUARES && idx !in BoardGeometry.MID_STAR_SQUARES
        }.shuffled(random)

        val count = desiredCount.coerceIn(1, eligible.size)
        val result = linkedMapOf<Int, SurpriseType>()
        // Spread picks so players see a fun variety of enabled surprises on the board
        val bag = enabled.shuffled(random).toMutableList()
        for (i in 0 until count) {
            if (bag.isEmpty()) bag.addAll(enabled.shuffled(random))
            result[eligible[i]] = bag.removeAt(0)
        }
        return result
    }

    fun respawnOneSurprise(
        current: Map<Int, SurpriseType>,
        triggeredTrackIndex: Int,
        rules: LudoRules,
        random: Random = Random.Default
    ): Map<Int, SurpriseType> {
        val next = current.toMutableMap()
        next.remove(triggeredTrackIndex)
        if (!rules.crazyModeEnabled) return emptyMap()
        val enabled = rules.enabledSurprises()
        if (enabled.isEmpty()) return emptyMap()

        val candidates = (0 until 52).filter { idx ->
            idx != triggeredTrackIndex &&
                idx !in next &&
                idx !in BoardGeometry.START_SQUARES &&
                idx !in BoardGeometry.MID_STAR_SQUARES
        }
        if (candidates.isNotEmpty()) {
            next[candidates.random(random)] = enabled.random(random)
        }
        return next
    }

    fun isSafeSquare(trackIndex: Int, rules: LudoRules): Boolean {
        val norm = ((trackIndex % 52) + 52) % 52
        if (rules.safeStartSquares && norm in BoardGeometry.START_SQUARES) return true
        if (rules.safeStarsEnabled && norm in BoardGeometry.MID_STAR_SQUARES) return true
        return false
    }

    fun canOpenFromYard(diceValue: Int, rules: LudoRules): Boolean {
        // In 2-dice mode, pieces always leave home strictly on a 6.
        if (rules.diceCount == 2) return diceValue == 6
        return when (rules.openGotiRule) {
            OpenGotiRule.SIX_ONLY -> diceValue == 6
            OpenGotiRule.ONE_OR_SIX -> diceValue == 1 || diceValue == 6
        }
    }

    /**
     * Returns indices in [state.dicePool] that are unspent and currently have at least one legal move.
     */
    fun getPlayableDieIndices(state: GameState): List<Int> {
        return state.remainingDieIndices.filter { idx ->
            getLegalMoves(state, state.dicePool[idx]).isNotEmpty()
        }
    }

    /**
     * Hint displayed when choosing one die order allows using BOTH dice while the other order plays only one.
     */
    data class DieOrderHint(
        val recommendedDieIndex: Int,
        val recommendedValue: Int,
        val otherValue: Int,
        val message: String
    )

    fun analyzeTwoDiceOrder(state: GameState): DieOrderHint? {
        if (state.rules.diceCount != 2) return null
        val rem = state.remainingDieIndices
        if (rem.size != 2) return null

        val idxA = rem[0]
        val idxB = rem[1]
        val valA = state.dicePool[idxA]
        val valB = state.dicePool[idxB]
        if (valA == valB) return null

        val movesA = getLegalMoves(state, valA)
        val movesB = getLegalMoves(state, valB)
        if (movesA.isEmpty() || movesB.isEmpty()) return null

        val canBothAFirst = movesA.any { move ->
            val after = applyMove(state, move, spentDieIndex = idxA)
            after.hasRemainingDieMove || after.playerWonNow
        }
        val canBothBFirst = movesB.any { move ->
            val after = applyMove(state, move, spentDieIndex = idxB)
            after.hasRemainingDieMove || after.playerWonNow
        }

        return when {
            canBothAFirst && !canBothBFirst -> DieOrderHint(
                recommendedDieIndex = idxA,
                recommendedValue = valA,
                otherValue = valB,
                message = "Tip: Play $valA first so you can use both dice ($valA & $valB)"
            )
            canBothBFirst && !canBothAFirst -> DieOrderHint(
                recommendedDieIndex = idxB,
                recommendedValue = valB,
                otherValue = valA,
                message = "Tip: Play $valB first so you can use both dice ($valB & $valA)"
            )
            else -> null
        }
    }

    /**
     * Returns true if any opponent (excluding teammates in Team mode) holds a blockade (2+ same-color pawns) at [trackIndex].
     */
    fun isEnemyBlockadeAt(
        pawns: List<Pawn>,
        trackIndex: Int,
        movingColor: PlayerColor,
        isTeamGame: Boolean = false
    ): Boolean {
        val norm = ((trackIndex % 52) + 52) % 52
        return pawns
            .asSequence()
            .filter {
                it.zone == PawnZone.TRACK &&
                    it.trackIndex == norm &&
                    !isSameOrTeam(it.color, movingColor, isTeamGame)
            }
            .groupBy { it.color }
            .any { (_, list) -> list.size >= 2 }
    }

    private fun isSameOrTeam(a: PlayerColor, b: PlayerColor, isTeamGame: Boolean): Boolean {
        if (a == b) return true
        if (!isTeamGame) return false
        val teamA = if (a == PlayerColor.RED || a == PlayerColor.YELLOW) 0 else 1
        val teamB = if (b == PlayerColor.RED || b == PlayerColor.YELLOW) 0 else 1
        return teamA == teamB
    }

    /**
     * Returns stacked counts per color at each outer track square (size >= 2 means Double Goti).
     */
    fun trackStacks(pawns: List<Pawn>): Map<Int, Map<PlayerColor, List<Pawn>>> {
        return pawns
            .filter { it.zone == PawnZone.TRACK }
            .groupBy { it.trackIndex }
            .mapValues { (_, list) -> list.groupBy { it.color } }
    }

    /**
     * Computes all legal moves (both single and pair moves if enabled) for the active player's controlled color.
     */
    fun getLegalMoves(state: GameState, diceValue: Int): List<GameMove> {
        val color = state.controlledColor
        val rules = state.rules
        val isTeamGame = state.isTeamGame
        val myPawns = state.pawns.filter { it.color == color && it.zone != PawnZone.FINISHED }
        if (myPawns.isEmpty()) return emptyList()

        val moves = mutableListOf<GameMove>()
        val homeUnlocked = !state.isHomeLocked(color)

        // 1. Yard spawn (one representative move per yard if allowed)
        if (canOpenFromYard(diceValue, rules)) {
            val yardPawn = myPawns.firstOrNull { it.zone == PawnZone.YARD }
            if (yardPawn != null) {
                val startIdx = color.startTrackIndex
                val startCell = BoardGeometry.OUTER_TRACK[startIdx]
                val captures = if (!isSafeSquare(startIdx, rules)) {
                    resolveCaptures(state.pawns, startIdx, color, isPairMove = false, rules = rules, isTeamGame = isTeamGame)
                } else {
                    emptyList()
                }
                moves += GameMove(
                    pawnIds = listOf(yardPawn.id),
                    isPairMove = false,
                    isSpawn = true,
                    steps = 1,
                    destinationZone = PawnZone.TRACK,
                    destinationTrackIndex = startIdx,
                    destinationHomeStep = 0,
                    capturesPawnIds = captures ?: emptyList(),
                    pathCells = listOf(startCell)
                )
            }
        }

        // 2. Single pawn moves grouped by exact tile to avoid duplicate identical options
        val trackGroups = myPawns.filter { it.zone == PawnZone.TRACK }.groupBy { it.trackIndex }
        for ((_, group) in trackGroups) {
            val rep = group.first()
            computeStepMove(
                pawnsToMove = listOf(rep),
                isPairMove = false,
                steps = diceValue,
                allPawns = state.pawns,
                color = color,
                homeUnlocked = homeUnlocked,
                rules = rules,
                isTeamGame = isTeamGame
            )?.let { moves += it }

            // 3. Double Goti pair move (2 pawns move together for roll / 2 steps on even rolls)
            if (rules.moveDoubleTogether && diceValue % 2 == 0 && group.size >= 2) {
                computeStepMove(
                    pawnsToMove = group.take(2),
                    isPairMove = true,
                    steps = diceValue / 2,
                    allPawns = state.pawns,
                    color = color,
                    homeUnlocked = homeUnlocked,
                    rules = rules,
                    isTeamGame = isTeamGame
                )?.let { moves += it }
            }
        }

        // 4. Home column moves
        val homeGroups = myPawns.filter { it.zone == PawnZone.HOME_COLUMN }.groupBy { it.homeStep }
        for ((_, group) in homeGroups) {
            val rep = group.first()
            computeStepMove(
                pawnsToMove = listOf(rep),
                isPairMove = false,
                steps = diceValue,
                allPawns = state.pawns,
                color = color,
                homeUnlocked = true,
                rules = rules,
                isTeamGame = isTeamGame
            )?.let { moves += it }

            if (rules.moveDoubleTogether && diceValue % 2 == 0 && group.size >= 2) {
                computeStepMove(
                    pawnsToMove = group.take(2),
                    isPairMove = true,
                    steps = diceValue / 2,
                    allPawns = state.pawns,
                    color = color,
                    homeUnlocked = true,
                    rules = rules,
                    isTeamGame = isTeamGame
                )?.let { moves += it }
            }
        }

        return moves
    }

    private fun computeStepMove(
        pawnsToMove: List<Pawn>,
        isPairMove: Boolean,
        steps: Int,
        allPawns: List<Pawn>,
        color: PlayerColor,
        homeUnlocked: Boolean,
        rules: LudoRules,
        isTeamGame: Boolean
    ): GameMove? {
        val sample = pawnsToMove.first()
        var zone = sample.zone
        var trackIndex = sample.trackIndex
        var homeStep = sample.homeStep
        val path = mutableListOf<BoardCell>()

        for (step in 1..steps) {
            val isLastStep = step == steps
            when (zone) {
                PawnZone.TRACK -> {
                    if (trackIndex == color.turnInTrackIndex && homeUnlocked) {
                        zone = PawnZone.HOME_COLUMN
                        homeStep = 0
                    } else {
                        trackIndex = (trackIndex + 1) % 52
                        // Blockade check on intermediate outer track squares (ignores teammates!)
                        if (!isLastStep && !rules.canJumpOverDouble) {
                            if (isEnemyBlockadeAt(allPawns, trackIndex, color, isTeamGame)) {
                                return null
                            }
                        }
                    }
                    path += BoardGeometry.cellFor(zone, color, trackIndex, homeStep)
                }
                PawnZone.HOME_COLUMN -> {
                    homeStep += 1
                    if (homeStep == 5) {
                        zone = PawnZone.FINISHED
                        path += BoardGeometry.cellFor(zone, color, trackIndex, homeStep)
                        if (!isLastStep && rules.exactRollToFinish) {
                            return null
                        }
                        if (!isLastStep && !rules.exactRollToFinish) {
                            break
                        }
                    } else if (homeStep > 5) {
                        return if (rules.exactRollToFinish) null else {
                            zone = PawnZone.FINISHED
                            homeStep = 5
                            break
                        }
                    } else {
                        path += BoardGeometry.cellFor(zone, color, trackIndex, homeStep)
                    }
                }
                PawnZone.FINISHED, PawnZone.YARD -> return null
            }
        }

        // Capture resolution on final square
        val captures: List<String>
        if (zone == PawnZone.TRACK) {
            val resolved = resolveCaptures(allPawns, trackIndex, color, isPairMove, rules, isTeamGame)
            if (resolved == null) {
                // Blocked by protected Double Goti when strict rule applies
                return null
            }
            captures = resolved
        } else {
            captures = emptyList()
        }

        return GameMove(
            pawnIds = pawnsToMove.map { it.id },
            isPairMove = isPairMove,
            isSpawn = false,
            steps = steps,
            destinationZone = zone,
            destinationTrackIndex = trackIndex,
            destinationHomeStep = homeStep,
            capturesPawnIds = captures,
            pathCells = path
        )
    }

    /**
     * Returns:
     * - emptyList() if no capture happens (including peaceful safe zone / coexist)
     * - non-empty list of captured enemy pawn IDs
     * - null if a strict protected Double Goti BLOCKS a single pawn from landing there
     */
    private fun resolveCaptures(
        allPawns: List<Pawn>,
        trackIndex: Int,
        movingColor: PlayerColor,
        isPairMove: Boolean,
        rules: LudoRules,
        isTeamGame: Boolean = false
    ): List<String>? {
        if (isSafeSquare(trackIndex, rules)) return emptyList()

        val enemiesByColor = allPawns
            .filter {
                it.zone == PawnZone.TRACK &&
                    it.trackIndex == trackIndex &&
                    it.shieldTurnsLeft <= 0 &&
                    !isSameOrTeam(it.color, movingColor, isTeamGame)
            }
            .groupBy { it.color }

        if (enemiesByColor.isEmpty()) return emptyList()

        val captured = mutableListOf<String>()
        for ((_, enemyList) in enemiesByColor) {
            if (enemyList.size >= 2) {
                when (rules.doubleCaptureMode) {
                    DoubleCaptureMode.DOUBLE_ONLY -> {
                        if (isPairMove) {
                            // Double breaks Double! Captures up to 2 enemy pawns (classic Desi Ludo)
                            captured += enemyList.take(2).map { it.id }
                        } else if (rules.moveDoubleTogether) {
                            // Strict protection: Single cannot kill or stomp an enemy double goti
                            return null
                        } else {
                            // Without pair movement enabled, single lands peacefully without killing
                            continue
                        }
                    }
                    DoubleCaptureMode.SINGLE_KILLS_ONE -> {
                        val takeCount = if (isPairMove) 2 else 1
                        captured += enemyList.take(takeCount).map { it.id }
                    }
                    DoubleCaptureMode.SINGLE_KILLS_ALL -> {
                        captured += enemyList.map { it.id }
                    }
                }
            } else {
                // Single exposed enemy pawn is always capturable
                captured += enemyList.first().id
            }
        }
        return captured
    }

    /**
     * Explains why a single pawn might be blocked from moving so UI can display crisp feedback.
     */
    fun hasAnyEnemyDoubleOnBoard(state: GameState, color: PlayerColor): Boolean {
        return state.pawns
            .filter { it.zone == PawnZone.TRACK && !state.isAllyOrSelf(it.color, color) }
            .groupBy { it.trackIndex to it.color }
            .any { it.value.size >= 2 }
    }

    /**
     * Applies a chosen move, updates kills/stats/finish rank, and returns updated state + bonus roll flag.
     */
    data class MoveOutcome(
        val state: GameState,
        val capturedCount: Int,
        val reachedHome: Boolean,
        val unlockedHomeNow: Boolean,
        val playerWonNow: Boolean,
        val grantsBonusRoll: Boolean,
        val hasRemainingDieMove: Boolean = false,
        val skippedDieValues: List<Int> = emptyList(),
        val triggeredSurprise: SurpriseType? = null,
        val triggeredTrackIndex: Int? = null
    )

    fun applyMove(
        state: GameState,
        move: GameMove,
        spentDieIndex: Int = state.selectedDieIndex
    ): MoveOutcome {
        val rollerColor = state.activeColor
        val color = state.controlledColor
        val rules = state.rules
        val isTeamGame = state.isTeamGame
        val wasLocked = state.isHomeLocked(color)
        val usedDieValue = state.dicePool.getOrElse(spentDieIndex) { state.diceValue }

        val movingIds = move.pawnIds.toSet()
        val capturedIds = move.capturesPawnIds.toSet()

        val updatedPawns = state.pawns.map { pawn ->
            when {
                pawn.id in movingIds -> pawn.copy(
                    zone = move.destinationZone,
                    trackIndex = if (move.destinationZone == PawnZone.TRACK) move.destinationTrackIndex else pawn.trackIndex,
                    homeStep = if (move.destinationZone == PawnZone.HOME_COLUMN || move.destinationZone == PawnZone.FINISHED) move.destinationHomeStep else 0
                )
                pawn.id in capturedIds -> pawn.copy(
                    zone = PawnZone.YARD,
                    trackIndex = pawn.color.startTrackIndex,
                    homeStep = 0,
                    shieldTurnsLeft = 0
                )
                else -> pawn
            }
        }

        val updatedStats = state.stats.toMutableMap()
        if (capturedIds.isNotEmpty()) {
            val activeStats = updatedStats[color] ?: PlayerStats(color)
            updatedStats[color] = activeStats.copy(kills = activeStats.kills + capturedIds.size)
            // Increment losses on captured opponents
            capturedIds.forEach { id ->
                val victimColor = state.pawns.firstOrNull { it.id == id }?.color
                if (victimColor != null) {
                    val vStats = updatedStats[victimColor] ?: PlayerStats(victimColor)
                    updatedStats[victimColor] = vStats.copy(losses = vStats.losses + 1)
                }
            }
        }

        val reachedHome = move.destinationZone == PawnZone.FINISHED
        val unlockedHomeNow = wasLocked && capturedIds.isNotEmpty()

        // Check if this pawn color finished all configured tokens (1..8)
        val targetTokens = state.targetTokenCount
        val finishedCount = updatedPawns.count { it.color == color && it.zone == PawnZone.FINISHED }
        val updatedFinishOrder = state.finishOrder.toMutableList()
        var playerWonNow = false
        var winningTeam: Int? = state.winningTeam
        val isMatchOver: Boolean

        if (isTeamGame) {
            if (finishedCount == targetTokens && color !in updatedFinishOrder) {
                updatedFinishOrder += color
                playerWonNow = true
            }
            val teamIdx = state.teamOf(color)
            val teammate = state.teammateOf(color)
            val teammateFinished = updatedPawns.count { it.color == teammate && it.zone == PawnZone.FINISHED }
            if (finishedCount == targetTokens && teammateFinished == targetTokens) {
                winningTeam = teamIdx
                isMatchOver = true
                // Order winning team #1 and runners-up #2
                val winners = listOf(color, teammate)
                val losers = state.players.map { it.color }.filter { it !in winners }
                updatedFinishOrder.clear()
                updatedFinishOrder.addAll(winners)
                updatedFinishOrder.addAll(losers)
                winners.forEach { w ->
                    val ws = updatedStats[w] ?: PlayerStats(w)
                    updatedStats[w] = ws.copy(finishRank = 1)
                }
                losers.forEach { l ->
                    val ls = updatedStats[l] ?: PlayerStats(l)
                    updatedStats[l] = ls.copy(finishRank = 2)
                }
            } else {
                isMatchOver = false
            }
        } else {
            if (finishedCount == targetTokens && color !in updatedFinishOrder) {
                updatedFinishOrder += color
                playerWonNow = true
                val pStats = updatedStats[color] ?: PlayerStats(color)
                updatedStats[color] = pStats.copy(finishRank = updatedFinishOrder.size)
            }
            // Match ends when only 1 unfinished player remains
            val remainingPlayers = state.players.filter { it.color !in updatedFinishOrder }
            isMatchOver = remainingPlayers.size <= 1
            if (isMatchOver && remainingPlayers.size == 1) {
                val lastColor = remainingPlayers.first().color
                updatedFinishOrder += lastColor
                val lStats = updatedStats[lastColor] ?: PlayerStats(lastColor)
                updatedStats[lastColor] = lStats.copy(finishRank = updatedFinishOrder.size)
            }
        }

        val dieBonusFromMove = rules.diceCount == 1 && usedDieValue == 6
        val moveEarnedBonus = dieBonusFromMove ||
            (capturedIds.isNotEmpty() && rules.bonusRollOnKill) ||
            (reachedHome && rules.bonusRollOnHome)
        val totalBonusPending = state.bonusRollPending || moveEarnedBonus

        // Track spent index while keeping dicePool intact so UI shows the used die dimmed
        val updatedUsedIndices = if (spentDieIndex in state.dicePool.indices) {
            state.usedDiceIndices + spentDieIndex
        } else {
            state.usedDiceIndices
        }
        val unspentIndices = state.dicePool.indices.filter {
            it !in updatedUsedIndices && it !in state.skippedDiceIndices
        }

        // Re-evaluate all remaining unspent dice against the updated board state
        var nextSelectableIdx = -1
        var nextValidMoves: List<GameMove> = emptyList()
        val newlySkippedIndices = mutableSetOf<Int>()
        if (!isMatchOver && !(playerWonNow && !isTeamGame) && unspentIndices.isNotEmpty()) {
            val probeBase = state.copy(
                pawns = updatedPawns,
                stats = updatedStats,
                finishOrder = updatedFinishOrder,
                winningTeam = winningTeam,
                usedDiceIndices = updatedUsedIndices
            )
            for (idx in unspentIndices) {
                val cand = getLegalMoves(probeBase, state.dicePool[idx])
                if (cand.isNotEmpty() && nextSelectableIdx < 0) {
                    nextSelectableIdx = idx
                    nextValidMoves = cand
                }
            }
            if (nextSelectableIdx < 0) {
                newlySkippedIndices += unspentIndices
            }
        }

        val updatedSkippedIndices = state.skippedDiceIndices + newlySkippedIndices
        val skippedDieValues = newlySkippedIndices.map { state.dicePool[it] }
        val hasRemainingDieMove = nextSelectableIdx >= 0
        val grantsBonusRoll = !isMatchOver && !(playerWonNow && !isTeamGame) && !hasRemainingDieMove && totalBonusPending

        val nextTurnIndex = when {
            isMatchOver -> state.currentTurnIndex
            hasRemainingDieMove -> state.currentTurnIndex
            grantsBonusRoll -> state.currentTurnIndex
            else -> findNextActivePlayerIndex(state.players, state.currentTurnIndex, updatedFinishOrder, isTeamGame)
        }

        val nextRoller = state.players[nextTurnIndex]
        val nextControlled = state.copy(
            pawns = updatedPawns,
            currentTurnIndex = nextTurnIndex,
            winningTeam = winningTeam
        ).controlledColorFor(nextRoller.color)
        val nextMateName = if (isTeamGame && nextControlled != nextRoller.color) {
            state.players.firstOrNull { it.color == nextControlled }?.name
        } else null
        val activeActorLabel = if (rollerColor != color) {
            val mateName = state.players.firstOrNull { it.color == color }?.name ?: color.displayName
            "${state.activePlayer.name} (for $mateName)"
        } else {
            state.activePlayer.name
        }

        val message = when {
            isMatchOver && winningTeam != null -> {
                val teamName = if (winningTeam == 0) "Team A" else "Team B"
                "$teamName wins the Royal Crown!"
            }
            isMatchOver -> {
                val winner = state.players.first { it.color == updatedFinishOrder.first() }
                "${winner.name} wins the Royal Crown!"
            }
            hasRemainingDieMove -> {
                val remVal = state.dicePool[nextSelectableIdx]
                "$activeActorLabel: Now play your remaining $remVal!"
            }
            unlockedHomeNow -> "$activeActorLabel captured & UNLOCKED Home! Bonus roll!"
            capturedIds.size >= 2 -> "$activeActorLabel smashed a Double Token! (+${capturedIds.size})"
            capturedIds.size == 1 && grantsBonusRoll -> "$activeActorLabel captured a token! Bonus roll!"
            isTeamGame && reachedHome && playerWonNow -> {
                val mateName = state.players.firstOrNull { it.color == state.teammateOf(color) }?.name ?: "Teammate"
                "$activeActorLabel finished! Now helps $mateName!"
            }
            reachedHome && playerWonNow -> "$activeActorLabel finished in #${updatedFinishOrder.size}!"
            reachedHome && grantsBonusRoll -> "$activeActorLabel reached Home! Bonus roll!"
            skippedDieValues.isNotEmpty() && grantsBonusRoll ->
                "No move for ${skippedDieValues.joinToString(", ")} (skipped) — Bonus roll!"
            skippedDieValues.isNotEmpty() ->
                "No move for ${skippedDieValues.joinToString(", ")} (skipped) → ${possessiveTurnLabel(nextRoller.name)}"
            move.isPairMove -> "$activeActorLabel moved Double Token (${move.steps} steps)"
            grantsBonusRoll -> "$activeActorLabel gets a bonus roll!"
            nextMateName != null -> "${nextRoller.name} (for $nextMateName) — Roll ${if (rules.diceCount == 2) "the dice" else "the die"}"
            else -> "${possessiveTurnLabel(nextRoller.name)} — Roll ${if (rules.diceCount == 2) "the dice" else "the die"}"
        }

        val triggeredTrackIdx = if (
            rules.crazyModeEnabled &&
            !isMatchOver &&
            !move.isSpawn &&
            move.destinationZone == PawnZone.TRACK &&
            move.destinationTrackIndex in state.surpriseTiles
        ) {
            move.destinationTrackIndex
        } else {
            null
        }
        val triggeredSurprise = triggeredTrackIdx?.let { state.surpriseTiles[it] }
            ?.takeIf { rules.isSurpriseEnabled(it) }

        val tickedPawns = if (!isMatchOver && nextTurnIndex != state.currentTurnIndex) {
            decrementShieldsFor(updatedPawns, nextControlled)
        } else {
            updatedPawns
        }

        val nextState = state.copy(
            pawns = tickedPawns,
            currentTurnIndex = nextTurnIndex,
            diceValue = if (hasRemainingDieMove) state.dicePool[nextSelectableIdx] else usedDieValue,
            dicePool = if (hasRemainingDieMove) state.dicePool else emptyList(),
            selectedDieIndex = if (hasRemainingDieMove) nextSelectableIdx else 0,
            usedDiceIndices = if (hasRemainingDieMove) updatedUsedIndices else emptySet(),
            skippedDiceIndices = if (hasRemainingDieMove) updatedSkippedIndices else emptySet(),
            bonusRollPending = if (hasRemainingDieMove) totalBonusPending else false,
            consecutiveSixes = when {
                hasRemainingDieMove -> state.consecutiveSixes
                grantsBonusRoll && usedDieValue == 6 -> state.consecutiveSixes
                else -> 0
            },
            phase = when {
                isMatchOver -> TurnPhase.GAME_OVER
                hasRemainingDieMove -> TurnPhase.SELECTING_MOVE
                else -> TurnPhase.WAITING_ROLL
            },
            validMoves = nextValidMoves,
            preferPairMove = if (hasRemainingDieMove) nextValidMoves.none { !it.isPairMove } else false,
            stats = updatedStats,
            finishOrder = updatedFinishOrder,
            winningTeam = winningTeam,
            lastMovedPawnId = move.primaryPawnId,
            statusMessage = message
        )

        return MoveOutcome(
            state = nextState,
            capturedCount = capturedIds.size,
            reachedHome = reachedHome,
            unlockedHomeNow = unlockedHomeNow,
            playerWonNow = playerWonNow,
            grantsBonusRoll = grantsBonusRoll,
            hasRemainingDieMove = hasRemainingDieMove,
            skippedDieValues = skippedDieValues,
            triggeredSurprise = triggeredSurprise,
            triggeredTrackIndex = if (triggeredSurprise != null) triggeredTrackIdx else null
        )
    }

    private fun decrementShieldsFor(pawns: List<Pawn>, color: PlayerColor): List<Pawn> {
        return pawns.map { p ->
            if (p.color == color && p.shieldTurnsLeft > 0) {
                p.copy(shieldTurnsLeft = (p.shieldTurnsLeft - 1).coerceAtLeast(0))
            } else {
                p
            }
        }
    }

    /**
     * Resolves a Crazy Mode surprise landed on by [movingPawnIds] on the outer track.
     * Never affects pawns in YARD or HOME_COLUMN / FINISHED.
     */
    data class SurpriseResolution(
        val state: GameState,
        val message: String,
        val extraWaypoints: List<BoardCell> = emptyList(),
        val movedPawnIds: Set<String> = emptySet(),
        val capturedBySurprise: Int = 0,
        val needsFreezePicker: Boolean = false,
        val needsSwapPicker: Boolean = false,
        val frozenTarget: PlayerColor? = null,
        val swappedTargetPawnId: String? = null
    )

    fun eligibleFreezeTargets(state: GameState, casterColor: PlayerColor): List<PlayerColor> {
        return state.players
            .map { it.color }
            .filter { c ->
                c != casterColor &&
                    !state.areTeammates(casterColor, c) &&
                    c !in state.finishOrder
            }
    }

    fun eligibleSwapTargets(state: GameState, myPawn: Pawn): List<Pawn> {
        if (myPawn.zone != PawnZone.TRACK) return emptyList()
        return state.pawns.filter { p ->
            p.zone == PawnZone.TRACK &&
                p.shieldTurnsLeft <= 0 &&
                !state.isAllyOrSelf(p.color, myPawn.color)
        }
    }

    fun applySurprise(
        state: GameState,
        movingPawnIds: Set<String>,
        surprise: SurpriseType,
        triggeredTrackIndex: Int,
        actorColor: PlayerColor,
        wasTurnAlreadyAdvanced: Boolean,
        previousTurnIndex: Int,
        hasRemainingDieMove: Boolean,
        random: Random = Random.Default
    ): SurpriseResolution {
        val refreshedTiles = respawnOneSurprise(state.surpriseTiles, triggeredTrackIndex, state.rules, random)
        val base = state.copy(surpriseTiles = refreshedTiles)
        val primary = base.pawns.firstOrNull { it.id in movingPawnIds }
            ?: return SurpriseResolution(base, "")
        if (primary.zone != PawnZone.TRACK) {
            return SurpriseResolution(base, "")
        }

        val actorName = base.players.firstOrNull { it.color == actorColor }?.name ?: actorColor.displayName

        return when (surprise) {
            SurpriseType.ROCKET -> {
                val turnIn = primary.color.turnInTrackIndex
                val homeUnlocked = !base.isHomeLocked(primary.color)
                val path = mutableListOf<BoardCell>()
                var cur = primary.trackIndex
                for (step in 1..5) {
                    if (homeUnlocked && cur == turnIn) break
                    cur = (cur + 1) % 52
                    path += BoardGeometry.OUTER_TRACK[cur]
                }
                val destIdx = cur
                val captures = if (path.isNotEmpty() && !isSafeSquare(destIdx, base.rules)) {
                    resolveCaptures(base.pawns, destIdx, primary.color, movingPawnIds.size >= 2, base.rules, base.isTeamGame).orEmpty()
                } else {
                    emptyList()
                }
                val capSet = captures.toSet()
                val updatedPawns = base.pawns.map { p ->
                    when {
                        p.id in movingPawnIds -> p.copy(trackIndex = destIdx)
                        p.id in capSet -> p.copy(zone = PawnZone.YARD, trackIndex = p.color.startTrackIndex, homeStep = 0, shieldTurnsLeft = 0)
                        else -> p
                    }
                }
                val updatedStats = if (capSet.isNotEmpty()) {
                    base.stats.toMutableMap().apply {
                        val aStats = this[primary.color] ?: PlayerStats(primary.color)
                        this[primary.color] = aStats.copy(kills = aStats.kills + capSet.size)
                        capSet.forEach { id ->
                            val vc = base.pawns.firstOrNull { it.id == id }?.color ?: return@forEach
                            val vs = this[vc] ?: PlayerStats(vc)
                            this[vc] = vs.copy(losses = vs.losses + 1)
                        }
                    }
                } else base.stats
                val msg = if (captures.isNotEmpty()) {
                    "$actorName hit a Rocket (+${path.size}) & captured!"
                } else {
                    "$actorName blasted forward +${path.size} boxes!"
                }
                val nextValid = if (hasRemainingDieMove) {
                    val remState = base.copy(pawns = updatedPawns, stats = updatedStats)
                    getLegalMoves(remState, remState.activeDieValue)
                } else base.validMoves
                SurpriseResolution(
                    state = base.copy(pawns = updatedPawns, stats = updatedStats, validMoves = nextValid, statusMessage = msg),
                    message = msg,
                    extraWaypoints = path,
                    movedPawnIds = movingPawnIds,
                    capturedBySurprise = captures.size
                )
            }

            SurpriseType.SHIELD -> {
                val updatedPawns = base.pawns.map { p ->
                    if (p.id in movingPawnIds) p.copy(shieldTurnsLeft = 2) else p
                }
                val msg = "$actorName gained a Shield (safe for 2 turns)!"
                SurpriseResolution(
                    state = base.copy(pawns = updatedPawns, statusMessage = msg),
                    message = msg
                )
            }

            SurpriseType.BOMB -> {
                val path = mutableListOf<BoardCell>()
                var cur = primary.trackIndex
                for (step in 1..4) {
                    cur = (cur - 1 + 52) % 52
                    path += BoardGeometry.OUTER_TRACK[cur]
                }
                val updatedPawns = base.pawns.map { p ->
                    if (p.id in movingPawnIds) p.copy(trackIndex = cur) else p
                }
                val msg = "$actorName hit a Bomb! Back 4 boxes!"
                val nextValid = if (hasRemainingDieMove) {
                    val remState = base.copy(pawns = updatedPawns)
                    getLegalMoves(remState, remState.activeDieValue)
                } else base.validMoves
                SurpriseResolution(
                    state = base.copy(pawns = updatedPawns, validMoves = nextValid, statusMessage = msg),
                    message = msg,
                    extraWaypoints = path,
                    movedPawnIds = movingPawnIds
                )
            }

            SurpriseType.FREEZE -> {
                val targets = eligibleFreezeTargets(base, actorColor)
                when {
                    targets.isEmpty() -> {
                        val msg = "Freeze — no opponent to freeze!"
                        SurpriseResolution(base.copy(statusMessage = msg), msg)
                    }
                    targets.size == 1 -> {
                        val victim = targets.first()
                        val frozen = applyFreezeChoice(base, victim)
                        val vName = base.players.firstOrNull { it.color == victim }?.name ?: victim.displayName
                        SurpriseResolution(frozen, "$actorName froze $vName!", frozenTarget = victim)
                    }
                    else -> {
                        SurpriseResolution(
                            state = base.copy(
                                pendingFreezeCaster = actorColor,
                                statusMessage = "$actorName: Choose an opponent to Freeze!"
                            ),
                            message = "Freeze! Pick an opponent",
                            needsFreezePicker = true
                        )
                    }
                }
            }

            SurpriseType.SWAP -> {
                val targets = eligibleSwapTargets(base, primary)
                when {
                    targets.isEmpty() -> {
                        val msg = "Swap — no unshielded opponent on track!"
                        SurpriseResolution(base.copy(statusMessage = msg), msg)
                    }
                    targets.size == 1 -> {
                        val target = targets.first()
                        val (swapped, msg) = applySwapChoice(base, primary.id, target.id)
                        SurpriseResolution(swapped, msg, swappedTargetPawnId = target.id)
                    }
                    else -> {
                        SurpriseResolution(
                            state = base.copy(
                                pendingSwapPawnId = primary.id,
                                statusMessage = "$actorName: Pick an opponent token to Swap!"
                            ),
                            message = "Swap! Pick an opponent token",
                            needsSwapPicker = true
                        )
                    }
                }
            }

            SurpriseType.LUCKY_DICE -> {
                // Grant an extra roll immediately (either right after this move or after the remaining 2nd die finishes)
                val updated = if (wasTurnAlreadyAdvanced && !hasRemainingDieMove) {
                    base.copy(
                        currentTurnIndex = previousTurnIndex,
                        dicePool = emptyList(),
                        usedDiceIndices = emptySet(),
                        skippedDiceIndices = emptySet(),
                        bonusRollPending = false,
                        phase = TurnPhase.WAITING_ROLL,
                        validMoves = emptyList(),
                        statusMessage = "Lucky Dice! $actorName rolls again!"
                    )
                } else {
                    base.copy(
                        bonusRollPending = true,
                        statusMessage = "Lucky Dice! $actorName gets a bonus roll!"
                    )
                }
                SurpriseResolution(updated, "Lucky Dice! Roll again!")
            }
        }
    }

    fun applyFreezeChoice(state: GameState, targetColor: PlayerColor): GameState {
        val currentFreeze = state.frozenTurns[targetColor] ?: 0
        val updatedFrozen = state.frozenTurns.toMutableMap().apply {
            this[targetColor] = currentFreeze + 1
        }
        val targetName = state.players.firstOrNull { it.color == targetColor }?.name ?: targetColor.displayName
        return state.copy(
            frozenTurns = updatedFrozen,
            pendingFreezeCaster = null,
            statusMessage = "$targetName is frozen and will miss their next turn!"
        )
    }

    fun applySwapChoice(state: GameState, myPawnId: String, targetPawnId: String): Pair<GameState, String> {
        val mine = state.pawns.firstOrNull { it.id == myPawnId } ?: return state to ""
        val target = state.pawns.firstOrNull { it.id == targetPawnId } ?: return state to ""
        if (mine.zone != PawnZone.TRACK || target.zone != PawnZone.TRACK) return state to ""

        val myOldIdx = mine.trackIndex
        val targetOldIdx = target.trackIndex
        val updatedPawns = state.pawns.map { p ->
            when (p.id) {
                mine.id -> p.copy(trackIndex = targetOldIdx)
                target.id -> p.copy(trackIndex = myOldIdx)
                else -> p
            }
        }
        val targetName = state.players.firstOrNull { it.color == target.color }?.name ?: target.color.displayName
        val nextValid = if (state.phase == TurnPhase.SELECTING_MOVE && state.dicePool.isNotEmpty()) {
            getLegalMoves(state.copy(pawns = updatedPawns), state.activeDieValue)
        } else state.validMoves
        val msg = "Swapped places with $targetName!"
        return state.copy(
            pawns = updatedPawns,
            pendingSwapPawnId = null,
            validMoves = nextValid,
            statusMessage = msg
        ) to msg
    }

    /**
     * If the current active player is frozen, consume 1 freeze turn and skip to the next player.
     * Returns Pair(updatedState, skippedPlayerColorOrNull).
     */
    fun consumeFreezeIfActive(state: GameState): Pair<GameState, PlayerColor?> {
        val color = state.activeColor
        val left = state.frozenTurns[color] ?: 0
        if (left <= 0 || state.phase == TurnPhase.GAME_OVER) return state to null

        val updatedFrozen = state.frozenTurns.toMutableMap().apply {
            if (left <= 1) remove(color) else this[color] = left - 1
        }
        val frozenName = state.activePlayer.name
        val nextIdx = findNextActivePlayerIndex(state.players, state.currentTurnIndex, state.finishOrder, state.isTeamGame)
        val nextRoller = state.players[nextIdx]
        val tickedPawns = decrementShieldsFor(state.pawns, state.controlledColorFor(nextRoller.color))
        val updated = state.copy(
            pawns = tickedPawns,
            frozenTurns = updatedFrozen,
            currentTurnIndex = nextIdx,
            dicePool = emptyList(),
            usedDiceIndices = emptySet(),
            skippedDiceIndices = emptySet(),
            bonusRollPending = false,
            consecutiveSixes = 0,
            phase = TurnPhase.WAITING_ROLL,
            validMoves = emptyList(),
            statusMessage = "$frozenName is frozen — turn skipped! ${possessiveTurnLabel(nextRoller.name)}"
        )
        return updated to color
    }

    fun advanceTurn(state: GameState, reasonMessage: String? = null): GameState {
        val nextIdx = findNextActivePlayerIndex(state.players, state.currentTurnIndex, state.finishOrder, state.isTeamGame)
        val nextPlayer = state.players[nextIdx]
        val nextControlled = state.controlledColorFor(nextPlayer.color)
        val rollNoun = if (state.rules.diceCount == 2) "the dice" else "the die"
        val defaultMsg = if (state.isTeamGame && nextControlled != nextPlayer.color) {
            val mateName = state.players.firstOrNull { it.color == nextControlled }?.name ?: nextControlled.displayName
            "${nextPlayer.name} (for $mateName) — Roll $rollNoun"
        } else {
            "${possessiveTurnLabel(nextPlayer.name)} — Roll $rollNoun"
        }
        val tickedPawns = if (nextIdx != state.currentTurnIndex) {
            decrementShieldsFor(state.pawns, nextControlled)
        } else {
            state.pawns
        }
        return state.copy(
            pawns = tickedPawns,
            currentTurnIndex = nextIdx,
            dicePool = emptyList(),
            selectedDieIndex = 0,
            usedDiceIndices = emptySet(),
            skippedDiceIndices = emptySet(),
            bonusRollPending = false,
            consecutiveSixes = 0,
            phase = TurnPhase.WAITING_ROLL,
            validMoves = emptyList(),
            preferPairMove = false,
            statusMessage = reasonMessage ?: defaultMsg
        )
    }

    fun sendLastMovedBackAndAdvance(state: GameState): GameState {
        val lastId = state.lastMovedPawnId
        val activeColor = state.controlledColor
        val updatedPawns = state.pawns.map { pawn ->
            if (pawn.id == lastId && pawn.color == activeColor && pawn.zone == PawnZone.TRACK) {
                pawn.copy(zone = PawnZone.YARD, trackIndex = pawn.color.startTrackIndex, homeStep = 0)
            } else {
                pawn
            }
        }
        val nextIdx = findNextActivePlayerIndex(state.players, state.currentTurnIndex, state.finishOrder, state.isTeamGame)
        val nextControlled = state.controlledColorFor(state.players[nextIdx].color)
        return state.copy(
            pawns = decrementShieldsFor(updatedPawns, nextControlled),
            currentTurnIndex = nextIdx,
            dicePool = emptyList(),
            selectedDieIndex = 0,
            usedDiceIndices = emptySet(),
            skippedDiceIndices = emptySet(),
            bonusRollPending = false,
            consecutiveSixes = 0,
            phase = TurnPhase.WAITING_ROLL,
            validMoves = emptyList(),
            preferPairMove = false,
            statusMessage = "Three 6s! ${state.activePlayer.name} lost last move → ${possessiveTurnLabel(state.players[nextIdx].name)}"
        )
    }

    fun possessiveTurnLabel(name: String): String =
        if (name.trim().equals("You", ignoreCase = true)) "Your Turn" else "$name's Turn"

    private fun findNextActivePlayerIndex(
        players: List<PlayerSlot>,
        currentIndex: Int,
        finishOrder: List<PlayerColor>,
        isTeamGame: Boolean = false
    ): Int {
        // In Team mode, finished players still take turns moving their teammate's pawns
        if (isTeamGame) return (currentIndex + 1) % players.size
        var idx = currentIndex
        for (attempt in 1..players.size) {
            idx = (currentIndex + attempt) % players.size
            if (players[idx].color !in finishOrder) return idx
        }
        return currentIndex
    }

    /**
     * How many steps remain for a pawn before entering its home finish (approximate progress score for UI & Bot).
     */
    fun distanceToFinish(pawn: Pawn, homeUnlocked: Boolean): Int {
        return when (pawn.zone) {
            PawnZone.YARD -> 57
            PawnZone.FINISHED -> 0
            PawnZone.HOME_COLUMN -> 5 - pawn.homeStep
            PawnZone.TRACK -> {
                val turnIn = pawn.color.turnInTrackIndex
                val trackSteps = (turnIn - pawn.trackIndex + 52) % 52
                val base = trackSteps + 6
                if (!homeUnlocked) base + 20 else base
            }
        }
    }
}
