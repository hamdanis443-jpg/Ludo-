package com.example

import com.example.engine.LudoEngine
import com.example.model.DoubleCaptureMode
import com.example.model.LudoRules
import com.example.model.OpenGotiRule
import com.example.model.PawnZone
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerStats
import com.example.model.PlayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

    private fun twoPlayers() = listOf(
        PlayerSlot(PlayerColor.RED, PlayerType.HUMAN, "Red"),
        PlayerSlot(PlayerColor.GREEN, PlayerType.BOT, "Green")
    )

    @Test
    fun mustKillToEnterHome_loopsOuterTrackWhenLocked() {
        val rules = LudoRules(mustKillToEnterHome = true)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            if (it.id == "RED_0") it.copy(zone = PawnZone.TRACK, trackIndex = 49) else it
        }
        val state = base.copy(pawns = pawns)
        val moves = LudoEngine.getLegalMoves(state, 3)
        assertEquals(1, moves.size)
        // Must continue looping around track (49 -> 50 -> 51 -> 0) instead of entering home column
        assertEquals(PawnZone.TRACK, moves.first().destinationZone)
        assertEquals(0, moves.first().destinationTrackIndex)
    }

    @Test
    fun mustKillToEnterHome_entersHomeOncePlayerHasKill() {
        val rules = LudoRules(mustKillToEnterHome = true)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            if (it.id == "RED_0") it.copy(zone = PawnZone.TRACK, trackIndex = 49) else it
        }
        val stats = base.stats.toMutableMap().apply {
            put(PlayerColor.RED, PlayerStats(PlayerColor.RED, kills = 1))
        }
        val state = base.copy(pawns = pawns, stats = stats)
        val moves = LudoEngine.getLegalMoves(state, 3)
        assertEquals(1, moves.size)
        assertEquals(PawnZone.HOME_COLUMN, moves.first().destinationZone)
        assertEquals(1, moves.first().destinationHomeStep)
    }

    @Test
    fun blockade_blocksJumpWhenDisabled_allowsWhenEnabled() {
        val base = LudoEngine.createNewGame(twoPlayers(), LudoRules(canJumpOverDouble = false))
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 2)
                "GREEN_0", "GREEN_1" -> it.copy(zone = PawnZone.TRACK, trackIndex = 4)
                else -> it
            }
        }
        val blockedState = base.copy(pawns = pawns)
        assertTrue(LudoEngine.getLegalMoves(blockedState, 4).isEmpty())

        val jumpState = blockedState.copy(rules = base.rules.copy(canJumpOverDouble = true))
        val jumpMoves = LudoEngine.getLegalMoves(jumpState, 4)
        assertEquals(1, jumpMoves.size)
        assertEquals(6, jumpMoves.first().destinationTrackIndex)
    }

    @Test
    fun doubleCapture_doubleOnlyProtectsFromSingle_brokenByPair() {
        val rules = LudoRules(
            doubleCaptureMode = DoubleCaptureMode.DOUBLE_ONLY,
            canJumpOverDouble = false,
            moveDoubleTogether = true
        )
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0", "RED_1" -> it.copy(zone = PawnZone.TRACK, trackIndex = 2)
                "GREEN_0", "GREEN_1" -> it.copy(zone = PawnZone.TRACK, trackIndex = 4)
                else -> it
            }
        }
        val state = base.copy(pawns = pawns)
        // Roll 2: single move would land on 4 (blocked!), pair move steps 1 to 3 (safe!)
        val movesOn2 = LudoEngine.getLegalMoves(state, 2)
        assertFalse(movesOn2.any { !it.isPairMove && it.destinationTrackIndex == 4 })
        assertTrue(movesOn2.any { it.isPairMove && it.destinationTrackIndex == 3 })

        // Roll 4: pair move steps 2 -> lands directly on Green double at 4 and CAPTURES BOTH!
        val movesOn4 = LudoEngine.getLegalMoves(state, 4)
        val pairKill = movesOn4.firstOrNull { it.isPairMove && it.destinationTrackIndex == 4 }
        assertNotNull(pairKill)
        assertEquals(2, pairKill!!.capturesPawnIds.size)
    }

    @Test
    fun doubleCapture_singleKillsOne_vs_singleKillsAll() {
        val base = LudoEngine.createNewGame(
            twoPlayers(),
            LudoRules(doubleCaptureMode = DoubleCaptureMode.SINGLE_KILLS_ONE, moveDoubleTogether = false)
        )
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 2)
                "GREEN_0", "GREEN_1" -> it.copy(zone = PawnZone.TRACK, trackIndex = 5)
                else -> it
            }
        }
        val oneState = base.copy(pawns = pawns)
        assertEquals(1, LudoEngine.getLegalMoves(oneState, 3).first().capturesPawnIds.size)

        val allState = oneState.copy(
            rules = base.rules.copy(doubleCaptureMode = DoubleCaptureMode.SINGLE_KILLS_ALL)
        )
        assertEquals(2, LudoEngine.getLegalMoves(allState, 3).first().capturesPawnIds.size)
    }

    @Test
    fun openOnOneOrSix_spawnsCorrectly() {
        val sixOnly = LudoEngine.createNewGame(twoPlayers(), LudoRules(openGotiRule = OpenGotiRule.SIX_ONLY))
        assertTrue(LudoEngine.getLegalMoves(sixOnly, 1).isEmpty())
        assertTrue(LudoEngine.getLegalMoves(sixOnly, 6).any { it.isSpawn })

        val oneOrSix = sixOnly.copy(rules = sixOnly.rules.copy(openGotiRule = OpenGotiRule.ONE_OR_SIX))
        assertTrue(LudoEngine.getLegalMoves(oneOrSix, 1).any { it.isSpawn })
        assertTrue(LudoEngine.getLegalMoves(oneOrSix, 6).any { it.isSpawn })
    }

    @Test
    fun twoDice_singleSixNoBonus_andPlayerCanPlaySecondDieFirst() {
        val rules = LudoRules(diceCount = 2, mustKillToEnterHome = false)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            if (it.id == "RED_0") it.copy(zone = PawnZone.TRACK, trackIndex = 2) else it
        }
        // Single 6 + 3: bonusRollPending must be FALSE
        val state = base.copy(
            pawns = pawns,
            dicePool = listOf(6, 3),
            selectedDieIndex = 1, // Player chooses to spend 3 FIRST!
            diceValue = 3,
            bonusRollPending = false
        )
        val threeMove = LudoEngine.getLegalMoves(state, 3).first { it.primaryPawnId == "RED_0" }
        val afterFirst = LudoEngine.applyMove(state, threeMove, spentDieIndex = 1)
        assertTrue(afterFirst.hasRemainingDieMove)
        assertEquals(listOf(6, 3), afterFirst.state.dicePool) // Kept intact so UI dims used die
        assertEquals(setOf(1), afterFirst.state.usedDiceIndices)
        assertEquals(listOf(0), afterFirst.state.remainingDieIndices)
        assertEquals(PlayerColor.RED, afterFirst.state.activeColor)
        assertFalse(afterFirst.state.bonusRollPending)

        val sixMove = LudoEngine.getLegalMoves(afterFirst.state, 6).first { it.primaryPawnId == "RED_0" }
        val afterSecond = LudoEngine.applyMove(afterFirst.state, sixMove, spentDieIndex = 0)
        assertFalse(afterSecond.hasRemainingDieMove)
        assertFalse(afterSecond.grantsBonusRoll) // No extra turn on single 6 in 2-dice mode!
        assertEquals(PlayerColor.GREEN, afterSecond.state.activeColor)
    }

    @Test
    fun twoDice_doubleSixGrantsBonusRollAfterBothPlayed() {
        val rules = LudoRules(diceCount = 2, mustKillToEnterHome = false)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            if (it.id == "RED_0") it.copy(zone = PawnZone.TRACK, trackIndex = 2) else it
        }
        val state = base.copy(
            pawns = pawns,
            dicePool = listOf(6, 6),
            selectedDieIndex = 0,
            diceValue = 6,
            bonusRollPending = true
        )
        val firstSix = LudoEngine.getLegalMoves(state, 6).first { it.primaryPawnId == "RED_0" }
        val afterFirst = LudoEngine.applyMove(state, firstSix, spentDieIndex = 0)
        assertTrue(afterFirst.hasRemainingDieMove)
        assertEquals(setOf(0), afterFirst.state.usedDiceIndices)
        assertTrue(afterFirst.state.bonusRollPending)

        val secondSix = LudoEngine.getLegalMoves(afterFirst.state, 6).first { it.primaryPawnId == "RED_0" }
        val afterSecond = LudoEngine.applyMove(afterFirst.state, secondSix, spentDieIndex = 1)
        assertFalse(afterSecond.hasRemainingDieMove)
        assertTrue(afterSecond.grantsBonusRoll)
        assertEquals(PlayerColor.RED, afterSecond.state.activeColor)
    }

    @Test
    fun twoDice_allInYard_roll6And3_spawnsOneThenMovesThree_noExtraTurn() {
        // Even if openGotiRule = ONE_OR_SIX, 2-dice mode strictly opens ONLY on 6!
        val rules = LudoRules(diceCount = 2, openGotiRule = OpenGotiRule.ONE_OR_SIX, mustKillToEnterHome = false)
        assertFalse(LudoEngine.canOpenFromYard(1, rules))
        assertTrue(LudoEngine.canOpenFromYard(6, rules))

        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val state = base.copy(dicePool = listOf(6, 3), selectedDieIndex = 0, diceValue = 6, bonusRollPending = false)

        assertTrue(LudoEngine.getLegalMoves(state, 3).isEmpty())
        val spawnMoves = LudoEngine.getLegalMoves(state, 6)
        assertEquals(1, spawnMoves.size)
        assertTrue(spawnMoves.first().isSpawn)

        val afterSix = LudoEngine.applyMove(state, spawnMoves.first(), spentDieIndex = 0)
        assertTrue(afterSix.hasRemainingDieMove)
        assertEquals(setOf(0), afterSix.state.usedDiceIndices)
        assertEquals(listOf(1), afterSix.state.remainingDieIndices)
        assertEquals(3, afterSix.state.activeDieValue)

        val moveThree = afterSix.state.validMoves.first()
        val afterThree = LudoEngine.applyMove(afterSix.state, moveThree, spentDieIndex = 1)
        assertFalse(afterThree.hasRemainingDieMove)
        assertFalse(afterThree.grantsBonusRoll)
        assertEquals(PlayerColor.GREEN, afterThree.state.activeColor)
        val spawned = afterThree.state.pawns.first { it.id == spawnMoves.first().primaryPawnId }
        assertEquals(PawnZone.TRACK, spawned.zone)
        assertEquals(3, spawned.trackIndex)
    }

    @Test
    fun twoDice_allInYard_roll6And6_canSpawnTwoOrMoveOne_grantsExtraTurn() {
        val rules = LudoRules(diceCount = 2, mustKillToEnterHome = false)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val state = base.copy(dicePool = listOf(6, 6), selectedDieIndex = 0, diceValue = 6, bonusRollPending = true)

        val spawnFirst = LudoEngine.getLegalMoves(state, 6).first { it.isSpawn }
        val afterFirst = LudoEngine.applyMove(state, spawnFirst, spentDieIndex = 0)
        assertTrue(afterFirst.hasRemainingDieMove)
        assertEquals(setOf(0), afterFirst.state.usedDiceIndices)

        // Second 6 offers BOTH spawning a 2nd goti AND moving the 1st goti forward by 6!
        assertTrue(afterFirst.state.validMoves.any { it.isSpawn })
        assertTrue(afterFirst.state.validMoves.any { !it.isSpawn && it.steps == 6 })

        val spawnSecond = afterFirst.state.validMoves.first { it.isSpawn }
        val afterSecond = LudoEngine.applyMove(afterFirst.state, spawnSecond, spentDieIndex = 1)
        assertEquals(2, afterSecond.state.pawns.count { it.color == PlayerColor.RED && it.zone == PawnZone.TRACK })
        assertTrue(afterSecond.grantsBonusRoll)
        assertEquals(PlayerColor.RED, afterSecond.state.activeColor)
    }

    @Test
    fun twoDice_allInYard_roll2And4_noMovesPossible() {
        val rules = LudoRules(diceCount = 2)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val state = base.copy(dicePool = listOf(2, 4), bonusRollPending = false)
        assertTrue(LudoEngine.getPlayableDieIndices(state).isEmpty())
        assertTrue(LudoEngine.getLegalMoves(state, 2).isEmpty())
        assertTrue(LudoEngine.getLegalMoves(state, 4).isEmpty())
    }

    @Test
    fun twoDice_lastPawnRemaining_6And3_finishesAndWins() {
        val rules = LudoRules(diceCount = 2, mustKillToEnterHome = false, exactRollToFinish = true)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0", "RED_1", "RED_2" -> it.copy(zone = PawnZone.FINISHED, homeStep = 5)
                "RED_3" -> it.copy(zone = PawnZone.HOME_COLUMN, homeStep = 2) // Needs exact 3 to finish
                else -> it
            }
        }
        val state = base.copy(pawns = pawns, dicePool = listOf(6, 3), selectedDieIndex = 1, diceValue = 3)
        assertTrue(LudoEngine.getLegalMoves(state, 6).isEmpty())
        val winMove = LudoEngine.getLegalMoves(state, 3).first()
        val outcome = LudoEngine.applyMove(state, winMove, spentDieIndex = 1)
        assertTrue(outcome.playerWonNow)
        assertFalse(outcome.hasRemainingDieMove)
        assertEquals(PlayerColor.RED, outcome.state.finishOrder.first())
    }

    @Test
    fun twoDice_lastPawnRemaining_2And4_skipsUnplayableFourAndPassesTurn() {
        val rules = LudoRules(diceCount = 2, mustKillToEnterHome = false, exactRollToFinish = true)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0", "RED_1", "RED_2" -> it.copy(zone = PawnZone.FINISHED, homeStep = 5)
                "RED_3" -> it.copy(zone = PawnZone.HOME_COLUMN, homeStep = 2) // Needs 3
                else -> it
            }
        }
        val state = base.copy(pawns = pawns, dicePool = listOf(2, 4), selectedDieIndex = 0, diceValue = 2)
        val moveTwo = LudoEngine.getLegalMoves(state, 2).first()
        val outcome = LudoEngine.applyMove(state, moveTwo, spentDieIndex = 0)
        assertFalse(outcome.hasRemainingDieMove)
        assertEquals(listOf(4), outcome.skippedDieValues)
        assertEquals(PlayerColor.GREEN, outcome.state.activeColor)
    }

    @Test
    fun twoDice_lastPawnOnTrack_canUseBothValuesInEitherOrder() {
        val rules = LudoRules(diceCount = 2, mustKillToEnterHome = false)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0", "RED_1", "RED_2" -> it.copy(zone = PawnZone.FINISHED, homeStep = 5)
                "RED_3" -> it.copy(zone = PawnZone.TRACK, trackIndex = 10)
                else -> it
            }
        }
        val state = base.copy(pawns = pawns, dicePool = listOf(2, 4), bonusRollPending = false)
        val first2 = LudoEngine.applyMove(state, LudoEngine.getLegalMoves(state, 2).first(), spentDieIndex = 0)
        val end24 = LudoEngine.applyMove(first2.state, LudoEngine.getLegalMoves(first2.state, 4).first(), spentDieIndex = 1)
        assertEquals(16, end24.state.pawns.first { it.id == "RED_3" }.trackIndex)

        val first4 = LudoEngine.applyMove(state, LudoEngine.getLegalMoves(state, 4).first(), spentDieIndex = 1)
        val end42 = LudoEngine.applyMove(first4.state, LudoEngine.getLegalMoves(first4.state, 2).first(), spentDieIndex = 0)
        assertEquals(16, end42.state.pawns.first { it.id == "RED_3" }.trackIndex)
    }

    @Test
    fun twoDice_asymmetricOrderHint_recommendsKillFirstToUnlockHomeAndUseBoth() {
        val rules = LudoRules(
            diceCount = 2,
            mustKillToEnterHome = true,
            doubleCaptureMode = DoubleCaptureMode.DOUBLE_ONLY,
            canJumpOverDouble = false,
            moveDoubleTogether = true
        )
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 49)
                "GREEN_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 50) // Killable single -> unlocks Home!
                "GREEN_1", "GREEN_2" -> it.copy(zone = PawnZone.TRACK, trackIndex = 0) // Blockade at 0 (Wait: 0 is safe start)
                else -> it
            }
        }
        // Use safeStartSquares = false so track 0 is a protected non-safe Double Goti blockade
        val state = base.copy(
            pawns = pawns,
            rules = rules.copy(safeStartSquares = false),
            dicePool = listOf(1, 2),
            selectedDieIndex = 1,
            diceValue = 2
        )
        val hint = LudoEngine.analyzeTwoDiceOrder(state)
        assertNotNull(hint)
        assertEquals(1, hint!!.recommendedValue)
        assertEquals(0, hint.recommendedDieIndex)

        // Verify Bot also picks die 1 (index 0) to capture, unlock Home, and play both dice!
        val botPick = com.example.engine.LudoBot.chooseBestDieAndMove(
            state.copy(rules = state.rules.copy(botDifficulty = com.example.model.BotDifficulty.MASTER))
        )
        assertNotNull(botPick)
        assertEquals(0, botPick!!.first)
    }

    @Test
    fun twoDice_captureOnFirstDie_carriesBonusRollAfterSecondDie() {
        val rules = LudoRules(diceCount = 2, mustKillToEnterHome = false, bonusRollOnKill = true)
        val base = LudoEngine.createNewGame(twoPlayers(), rules)
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 2)
                "GREEN_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 6) // 2 + 4 = 6 (capture!)
                else -> it
            }
        }
        val state = base.copy(pawns = pawns, dicePool = listOf(4, 2), bonusRollPending = false)
        val captureMove = LudoEngine.getLegalMoves(state, 4).first { it.capturesPawnIds.isNotEmpty() }
        val afterCapture = LudoEngine.applyMove(state, captureMove, spentDieIndex = 0)
        assertTrue(afterCapture.hasRemainingDieMove)
        assertTrue(afterCapture.state.bonusRollPending)

        val moveTwo = LudoEngine.getLegalMoves(afterCapture.state, 2).first()
        val afterSecond = LudoEngine.applyMove(afterCapture.state, moveTwo, spentDieIndex = 1)
        assertTrue(afterSecond.grantsBonusRoll)
        assertEquals(PlayerColor.RED, afterSecond.state.activeColor)
    }

    private fun fourPlayers(
        r: PlayerType = PlayerType.HUMAN,
        g: PlayerType = PlayerType.BOT,
        y: PlayerType = PlayerType.HUMAN,
        b: PlayerType = PlayerType.BOT
    ) = listOf(
        PlayerSlot(PlayerColor.RED, r, "Ruby"),
        PlayerSlot(PlayerColor.GREEN, g, "Emerald"),
        PlayerSlot(PlayerColor.YELLOW, y, "Amber"),
        PlayerSlot(PlayerColor.BLUE, b, "Sapphire")
    )

    @Test
    fun lobbyModes_robotPlayersAndMixed_resolveCorrectly() {
        val base = com.example.viewmodel.LudoUiState(
            configuredSlots = fourPlayers(PlayerType.HUMAN, PlayerType.BOT, PlayerType.BOT, PlayerType.BOT)
        )
        // Robot 1v1, 1v2, 1v3
        listOf(1 to 2, 2 to 3, 3 to 4).forEach { (bots, total) ->
            val resolved = com.example.viewmodel.LudoViewModel.resolveActiveSlots(
                base.copy(lobbyCategory = com.example.model.LobbyCategory.ROBOT, robotOpponents = bots)
            )
            assertEquals(total, resolved.size)
            assertEquals(1, resolved.count { it.type == PlayerType.HUMAN })
            assertEquals(bots, resolved.count { it.type == PlayerType.BOT })
        }
        // Players 2, 3, 4
        listOf(2, 3, 4).forEach { count ->
            val resolved = com.example.viewmodel.LudoViewModel.resolveActiveSlots(
                base.copy(lobbyCategory = com.example.model.LobbyCategory.PLAYERS, playersOnlyCount = count)
            )
            assertEquals(count, resolved.size)
            assertTrue(resolved.all { it.type == PlayerType.HUMAN })
        }
        // Mixed: guardrail ensures at least 1 Player and 1 Robot even if stored slots are all one type
        val allBots = com.example.viewmodel.LudoViewModel.resolveActiveSlots(
            base.copy(
                lobbyCategory = com.example.model.LobbyCategory.MIXED,
                mixedSeatCount = 3,
                configuredSlots = fourPlayers(PlayerType.BOT, PlayerType.BOT, PlayerType.BOT, PlayerType.BOT)
            )
        )
        assertEquals(3, allBots.size)
        assertTrue(allBots.any { it.type == PlayerType.HUMAN })
        assertTrue(allBots.any { it.type == PlayerType.BOT })
    }

    @Test
    fun teamMode_onlyActiveInFourSeatGames_andNoFriendlyFireOrBlockade() {
        val teamRules = LudoRules(playStyle = com.example.model.PlayStyle.TEAM, canJumpOverDouble = false)
        val twoSeat = LudoEngine.createNewGame(twoPlayers(), teamRules)
        assertFalse(twoSeat.isTeamGame)

        val fourSeat = LudoEngine.createNewGame(fourPlayers(), teamRules)
        assertTrue(fourSeat.isTeamGame)
        assertTrue(fourSeat.areTeammates(PlayerColor.RED, PlayerColor.YELLOW))
        assertTrue(fourSeat.areTeammates(PlayerColor.GREEN, PlayerColor.BLUE))
        assertFalse(fourSeat.areTeammates(PlayerColor.RED, PlayerColor.GREEN))

        // Teammate Yellow has a Double Goti at track 4; Red lands on 4 (no kill) and jumps over 4 (no blockade!)
        val pawns = fourSeat.pawns.map {
            when (it.id) {
                "RED_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 2)
                "YELLOW_0", "YELLOW_1" -> it.copy(zone = PawnZone.TRACK, trackIndex = 4)
                else -> it
            }
        }
        val state = fourSeat.copy(pawns = pawns)
        val landOnMate = LudoEngine.getLegalMoves(state, 2).first { it.primaryPawnId == "RED_0" }
        assertTrue(landOnMate.capturesPawnIds.isEmpty())
        val jumpOverMate = LudoEngine.getLegalMoves(state, 4).firstOrNull { it.primaryPawnId == "RED_0" }
        assertNotNull(jumpOverMate)
        assertEquals(6, jumpOverMate!!.destinationTrackIndex)
    }

    @Test
    fun teamMode_finishedPlayerControlsTeammate_andTeamWinsWhenBothFinish() {
        val teamRules = LudoRules(playStyle = com.example.model.PlayStyle.TEAM, mustKillToEnterHome = false)
        val base = LudoEngine.createNewGame(
            fourPlayers(PlayerType.HUMAN, PlayerType.BOT, PlayerType.HUMAN, PlayerType.BOT),
            teamRules
        )
        // RED already finished all 4 pawns; YELLOW has 3 finished and 1 at homeStep = 4 (needs 1 to win!)
        val pawns = base.pawns.map {
            when {
                it.color == PlayerColor.RED -> it.copy(zone = PawnZone.FINISHED, homeStep = 5)
                it.id in setOf("YELLOW_0", "YELLOW_1", "YELLOW_2") -> it.copy(zone = PawnZone.FINISHED, homeStep = 5)
                it.id == "YELLOW_3" -> it.copy(zone = PawnZone.HOME_COLUMN, homeStep = 4)
                else -> it
            }
        }
        val state = base.copy(pawns = pawns, currentTurnIndex = 0) // RED's turn!
        assertEquals(PlayerColor.RED, state.activeColor)
        assertEquals(PlayerColor.YELLOW, state.controlledColor) // Must control teammate YELLOW!

        val finishMoves = LudoEngine.getLegalMoves(state, 1)
        assertEquals(1, finishMoves.size)
        assertEquals("YELLOW_3", finishMoves.first().primaryPawnId)

        val outcome = LudoEngine.applyMove(state, finishMoves.first())
        assertEquals(com.example.model.TurnPhase.GAME_OVER, outcome.state.phase)
        assertEquals(0, outcome.state.winningTeam) // Team A (RED + YELLOW) wins!
        assertTrue(outcome.state.finishOrder.take(2).toSet() == setOf(PlayerColor.RED, PlayerColor.YELLOW))
    }

    @Test
    fun teamMode_botPrioritizesSavingTeammateFromThreat() {
        val teamRules = LudoRules(
            playStyle = com.example.model.PlayStyle.TEAM,
            mustKillToEnterHome = false,
            botDifficulty = com.example.model.BotDifficulty.MASTER
        )
        val base = LudoEngine.createNewGame(
            fourPlayers(PlayerType.BOT, PlayerType.HUMAN, PlayerType.BOT, PlayerType.HUMAN),
            teamRules
        )
        // RED (bot) can either advance safe RED_1 OR kill GREEN_0 who is right behind teammate YELLOW_0!
        val pawns = base.pawns.map {
            when (it.id) {
                "RED_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 14)
                "RED_1" -> it.copy(zone = PawnZone.TRACK, trackIndex = 30)
                "GREEN_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 17) // 3 steps ahead of RED_0, 2 behind YELLOW_0!
                "YELLOW_0" -> it.copy(zone = PawnZone.TRACK, trackIndex = 19)
                else -> it
            }
        }
        val state = base.copy(pawns = pawns, currentTurnIndex = 0, diceValue = 3, dicePool = listOf(3))
        val moves = LudoEngine.getLegalMoves(state, 3)
        val chosen = com.example.engine.LudoBot.chooseMove(state, moves)
        assertEquals("RED_0", chosen.primaryPawnId)
        assertTrue("GREEN_0" in chosen.capturesPawnIds)
    }

    @Test
    fun defaultRules_haveFourTokensAndCaptureLockOff() {
        val defaults = LudoRules()
        assertEquals(4, defaults.tokensPerPlayer)
        assertFalse(defaults.mustKillToEnterHome)

        val base = LudoEngine.createNewGame(twoPlayers(), defaults)
        val pawns = base.pawns.map {
            if (it.id == "RED_0") it.copy(zone = PawnZone.TRACK, trackIndex = 49) else it
        }
        val state = base.copy(pawns = pawns)
        assertFalse(state.isHomeLocked(PlayerColor.RED))
        val moves = LudoEngine.getLegalMoves(state, 3)
        assertEquals(1, moves.size)
        assertEquals(PawnZone.HOME_COLUMN, moves.first().destinationZone)
        assertEquals(1, moves.first().destinationHomeStep)
    }

    @Test
    fun customTokenCounts_spawnAndClampingWork() {
        listOf(2, 6, 8).forEach { count ->
            val game = LudoEngine.createNewGame(twoPlayers(), LudoRules(tokensPerPlayer = count))
            assertEquals(count, game.targetTokenCount)
            assertEquals(count, game.pawns.count { it.color == PlayerColor.RED })
            assertEquals(count, game.pawns.count { it.color == PlayerColor.GREEN })
            assertEquals((0 until count).toList(), game.pawns.filter { it.color == PlayerColor.RED }.map { it.slotIndex })
        }

        val clampedLow = LudoEngine.createNewGame(twoPlayers(), LudoRules(tokensPerPlayer = 0))
        assertEquals(1, clampedLow.targetTokenCount)
        assertEquals(1, clampedLow.pawns.count { it.color == PlayerColor.RED })

        val clampedHigh = LudoEngine.createNewGame(twoPlayers(), LudoRules(tokensPerPlayer = 12))
        assertEquals(8, clampedHigh.targetTokenCount)
        assertEquals(8, clampedHigh.pawns.count { it.color == PlayerColor.RED })
    }

    @Test
    fun soloWin_requiresAllTokensFor2And6And8() {
        listOf(2, 6, 8).forEach { count ->
            val base = LudoEngine.createNewGame(twoPlayers(), LudoRules(tokensPerPlayer = count))
            // Put count-1 tokens already FINISHED and the last token 1 step from Home
            val lastId = "RED_${count - 1}"
            val pawns = base.pawns.map { p ->
                when {
                    p.color == PlayerColor.RED && p.id != lastId -> p.copy(zone = PawnZone.FINISHED, homeStep = 5)
                    p.id == lastId -> p.copy(zone = PawnZone.HOME_COLUMN, homeStep = 4)
                    else -> p
                }
            }
            val state = base.copy(pawns = pawns, currentTurnIndex = 0)
            // Not won yet with count-1 tokens home
            assertTrue(state.finishOrder.isEmpty())
            assertEquals(com.example.model.TurnPhase.WAITING_ROLL, state.phase)

            val finishMoves = LudoEngine.getLegalMoves(state, 1)
            assertEquals(1, finishMoves.size)
            assertEquals(lastId, finishMoves.first().primaryPawnId)

            val outcome = LudoEngine.applyMove(state, finishMoves.first())
            assertEquals(com.example.model.TurnPhase.GAME_OVER, outcome.state.phase)
            assertEquals(listOf(PlayerColor.RED), outcome.state.finishOrder.take(1))
        }
    }

    @Test
    fun teamWin_requiresBothTeammatesToFinishAllTokensFor2And6And8() {
        listOf(2, 6, 8).forEach { count ->
            val teamRules = LudoRules(
                playStyle = com.example.model.PlayStyle.TEAM,
                tokensPerPlayer = count
            )
            val base = LudoEngine.createNewGame(
                fourPlayers(PlayerType.HUMAN, PlayerType.BOT, PlayerType.HUMAN, PlayerType.BOT),
                teamRules
            )
            val lastMateId = "YELLOW_${count - 1}"
            val pawns = base.pawns.map { p ->
                when {
                    p.color == PlayerColor.RED -> p.copy(zone = PawnZone.FINISHED, homeStep = 5)
                    p.color == PlayerColor.YELLOW && p.id != lastMateId -> p.copy(zone = PawnZone.FINISHED, homeStep = 5)
                    p.id == lastMateId -> p.copy(zone = PawnZone.HOME_COLUMN, homeStep = 4)
                    else -> p
                }
            }
            val state = base.copy(pawns = pawns, currentTurnIndex = 0) // RED's turn, all RED done!
            assertEquals(PlayerColor.YELLOW, state.controlledColor)

            val finishMoves = LudoEngine.getLegalMoves(state, 1)
            assertEquals(1, finishMoves.size)
            assertEquals(lastMateId, finishMoves.first().primaryPawnId)

            val outcome = LudoEngine.applyMove(state, finishMoves.first())
            assertEquals(com.example.model.TurnPhase.GAME_OVER, outcome.state.phase)
            assertEquals(0, outcome.state.winningTeam)
        }
    }

    @Test
    fun twoDiceMode_worksWith2And6And8Tokens() {
        listOf(2, 6, 8).forEach { count ->
            val rules = LudoRules(diceCount = 2, tokensPerPlayer = count)
            val base = LudoEngine.createNewGame(twoPlayers(), rules)
            // Roll (6, 3) with all tokens in yard -> only 6 opens a token
            val state63 = base.copy(dicePool = listOf(6, 3), diceValue = 6)
            val movesFor6 = LudoEngine.getLegalMoves(state63, 6)
            val movesFor3 = LudoEngine.getLegalMoves(state63, 3)
            assertEquals(1, movesFor6.size)
            assertTrue(movesFor6.first().isSpawn)
            assertTrue(movesFor3.isEmpty())

            // After moving 1 token out with 6, the remaining 3 advances that token
            val after6 = LudoEngine.applyMove(state63, movesFor6.first()).state
            val movesAfter6 = LudoEngine.getLegalMoves(after6, 3)
            assertEquals(1, movesAfter6.size)
            assertEquals(movesFor6.first().primaryPawnId, movesAfter6.first().primaryPawnId)

            // Double 6 (6, 6) can open 2 separate tokens
            val state66 = base.copy(dicePool = listOf(6, 6), diceValue = 6)
            val firstOpen = LudoEngine.getLegalMoves(state66, 6).first { it.isSpawn }
            val afterFirstOpen = LudoEngine.applyMove(state66, firstOpen).state
            val secondOpen = LudoEngine.getLegalMoves(afterFirstOpen, 6).firstOrNull { it.isSpawn }
            assertNotNull(secondOpen)
            assertTrue(secondOpen!!.primaryPawnId != firstOpen.primaryPawnId)
        }
    }

    @Test
    fun boardGeometry_yardAndFinishSlotsAreDistinctAndInBoundsFor2And6And8() {
        listOf(2, 6, 8).forEach { count ->
            PlayerColor.entries.forEach { color ->
                val yardPts = (0 until count).map {
                    com.example.engine.BoardGeometry.yardSlotCenter(color, it, count)
                }
                for (i in yardPts.indices) {
                    val (x, y) = yardPts[i]
                    assertTrue("Yard x out of bounds: $x", x in 0f..15f)
                    assertTrue("Yard y out of bounds: $y", y in 0f..15f)
                    for (j in i + 1 until yardPts.size) {
                        val (x2, y2) = yardPts[j]
                        val dist = kotlin.math.hypot(x - x2, y - y2)
                        assertTrue("Yard slots $i and $j overlap for count=$count color=$color: dist=$dist", dist >= 0.7f)
                    }
                }

                val finishPts = (0 until count).map {
                    com.example.engine.BoardGeometry.finishSlotCenter(color, it, count)
                }
                for (i in finishPts.indices) {
                    val (x, y) = finishPts[i]
                    assertTrue("Finish x out of bounds: $x", x in 6f..9f)
                    assertTrue("Finish y out of bounds: $y", y in 6f..9f)
                    for (j in i + 1 until finishPts.size) {
                        val (x2, y2) = finishPts[j]
                        val dist = kotlin.math.hypot(x - x2, y - y2)
                        assertTrue("Finish slots $i and $j overlap for count=$count color=$color: dist=$dist", dist >= 0.2f)
                    }
                }
            }
        }
    }

    @Test
    fun possessiveTurnLabel_formatsYouAsYourTurn() {
        assertEquals("Your Turn", LudoEngine.possessiveTurnLabel("You"))
        assertEquals("Your Turn", LudoEngine.possessiveTurnLabel("you"))
        assertEquals("Robot 1's Turn", LudoEngine.possessiveTurnLabel("Robot 1"))
        val state = LudoEngine.createNewGame(
            players = listOf(
                PlayerSlot(PlayerColor.RED, PlayerType.HUMAN, "You"),
                PlayerSlot(PlayerColor.YELLOW, PlayerType.BOT, "Robot 1")
            ),
            rules = LudoRules()
        )
        assertTrue("Expected 'Your Turn' in status message but was: ${state.statusMessage}", state.statusMessage.contains("Your Turn"))
        assertFalse(state.statusMessage.contains("You's"))
    }

    @Test
    fun crazyModeOff_generatesNoSurpriseTiles() {
        val state = LudoEngine.createNewGame(
            players = listOf(
                PlayerSlot(PlayerColor.RED, PlayerType.HUMAN, "You"),
                PlayerSlot(PlayerColor.YELLOW, PlayerType.BOT, "Robot")
            ),
            rules = LudoRules(crazyModeEnabled = false)
        )
        assertTrue(state.surpriseTiles.isEmpty())
    }

    @Test
    fun crazyModeOn_tilesAvoidStartAndStarSquaresAndRespectSwitches() {
        val rules = LudoRules(
            crazyModeEnabled = true,
            crazyRocketEnabled = true,
            crazyShieldEnabled = false,
            crazyBombEnabled = false,
            crazyFreezeEnabled = false,
            crazySwapEnabled = false,
            crazyLuckyDiceEnabled = true
        )
        val tiles = LudoEngine.generateSurpriseTiles(rules, kotlin.random.Random(7), desiredCount = 10)
        assertTrue(tiles.isNotEmpty())
        tiles.forEach { (idx, type) ->
            assertTrue("Tile out of outer track bounds: $idx", idx in 0..51)
            assertFalse("Surprise should not sit on safe start/star square $idx", LudoEngine.isSafeSquare(idx, rules))
            assertTrue(
                "Only enabled surprises should spawn, found $type",
                type == com.example.model.SurpriseType.ROCKET || type == com.example.model.SurpriseType.LUCKY_DICE
            )
        }
    }

    @Test
    fun crazyMode_rocketBombShieldFreezeSwapLuckyDiceAndBotPickers() {
        val players = listOf(
            PlayerSlot(PlayerColor.RED, PlayerType.HUMAN, "You"),
            PlayerSlot(PlayerColor.GREEN, PlayerType.BOT, "Bot G"),
            PlayerSlot(PlayerColor.YELLOW, PlayerType.BOT, "Bot Y")
        )
        val rules = LudoRules(crazyModeEnabled = true)
        val base = LudoEngine.createNewGame(players, rules)
        val redPawn = base.pawns.first { it.color == PlayerColor.RED }.copy(zone = PawnZone.TRACK, trackIndex = 10)
        val greenPawn = base.pawns.first { it.color == PlayerColor.GREEN }.copy(zone = PawnZone.TRACK, trackIndex = 20)
        val yellowPawn = base.pawns.first { it.color == PlayerColor.YELLOW }.copy(zone = PawnZone.TRACK, trackIndex = 42)
        val pawns = base.pawns.map {
            when (it.id) {
                redPawn.id -> redPawn
                greenPawn.id -> greenPawn
                yellowPawn.id -> yellowPawn
                else -> it
            }
        }
        val state = base.copy(pawns = pawns, surpriseTiles = mapOf(10 to com.example.model.SurpriseType.ROCKET))

        // Rocket moves +5 forward
        val rocketRes = LudoEngine.applySurprise(
            state = state,
            movingPawnIds = setOf(redPawn.id),
            surprise = com.example.model.SurpriseType.ROCKET,
            triggeredTrackIndex = 10,
            actorColor = PlayerColor.RED,
            wasTurnAlreadyAdvanced = true,
            previousTurnIndex = 0,
            hasRemainingDieMove = false
        )
        assertEquals(15, rocketRes.state.pawns.first { it.id == redPawn.id }.trackIndex)

        // Bomb moves -4 backward (never enters yard)
        val bombRes = LudoEngine.applySurprise(
            state = state.copy(pawns = state.pawns.map { if (it.id == redPawn.id) it.copy(trackIndex = 2) else it }),
            movingPawnIds = setOf(redPawn.id),
            surprise = com.example.model.SurpriseType.BOMB,
            triggeredTrackIndex = 2,
            actorColor = PlayerColor.RED,
            wasTurnAlreadyAdvanced = true,
            previousTurnIndex = 0,
            hasRemainingDieMove = false
        )
        assertEquals(PawnZone.TRACK, bombRes.state.pawns.first { it.id == redPawn.id }.zone)
        assertEquals(50, bombRes.state.pawns.first { it.id == redPawn.id }.trackIndex)

        // Shield protects for 2 turns
        val shieldRes = LudoEngine.applySurprise(
            state = state,
            movingPawnIds = setOf(redPawn.id),
            surprise = com.example.model.SurpriseType.SHIELD,
            triggeredTrackIndex = 10,
            actorColor = PlayerColor.RED,
            wasTurnAlreadyAdvanced = true,
            previousTurnIndex = 0,
            hasRemainingDieMove = false
        )
        assertEquals(2, shieldRes.state.pawns.first { it.id == redPawn.id }.shieldTurnsLeft)

        // Freeze choice skips target turn
        val frozenState = LudoEngine.applyFreezeChoice(state.copy(currentTurnIndex = 1), PlayerColor.GREEN)
        assertEquals(1, frozenState.frozenTurns[PlayerColor.GREEN])
        val (afterSkip, skippedColor) = LudoEngine.consumeFreezeIfActive(frozenState)
        assertEquals(PlayerColor.GREEN, skippedColor)
        assertEquals(2, afterSkip.currentTurnIndex)

        // Swap ignores shielded opponents and swaps track positions
        val shieldedGreen = state.pawns.map { if (it.id == greenPawn.id) it.copy(shieldTurnsLeft = 2) else it }
        val swapTargets = LudoEngine.eligibleSwapTargets(state.copy(pawns = shieldedGreen), redPawn)
        assertFalse(swapTargets.any { it.id == greenPawn.id })
        val (swappedState, _) = LudoEngine.applySwapChoice(state, redPawn.id, yellowPawn.id)
        assertEquals(42, swappedState.pawns.first { it.id == redPawn.id }.trackIndex)
        assertEquals(10, swappedState.pawns.first { it.id == yellowPawn.id }.trackIndex)

        // Lucky Dice returns turn back to actor for immediate bonus roll
        val luckyRes = LudoEngine.applySurprise(
            state = state.copy(currentTurnIndex = 1, phase = com.example.model.TurnPhase.WAITING_ROLL),
            movingPawnIds = setOf(redPawn.id),
            surprise = com.example.model.SurpriseType.LUCKY_DICE,
            triggeredTrackIndex = 10,
            actorColor = PlayerColor.RED,
            wasTurnAlreadyAdvanced = true,
            previousTurnIndex = 0,
            hasRemainingDieMove = false
        )
        assertEquals(0, luckyRes.state.currentTurnIndex)
        assertEquals(com.example.model.TurnPhase.WAITING_ROLL, luckyRes.state.phase)

        // Bot AI pickers return valid targets
        assertNotNull(com.example.engine.LudoBot.chooseFreezeTarget(state, PlayerColor.RED))
        assertNotNull(com.example.engine.LudoBot.chooseSwapTarget(state, redPawn))
    }
}
