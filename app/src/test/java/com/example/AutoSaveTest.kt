package com.example

import com.example.data.LudoSaveCodec
import com.example.data.SavedLudoMatch
import com.example.engine.LudoEngine
import com.example.model.LudoRules
import com.example.model.PawnZone
import com.example.model.PlayStyle
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerType
import com.example.model.SurpriseType
import com.example.model.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutoSaveTest {

    @Test
    fun `ludo save codec round-trips full match state including rules and crazy mode`() {
        val slots = listOf(
            PlayerSlot(PlayerColor.RED, PlayerType.HUMAN, "You"),
            PlayerSlot(PlayerColor.GREEN, PlayerType.BOT, "Bot Emerald"),
            PlayerSlot(PlayerColor.YELLOW, PlayerType.HUMAN, "Friend"),
            PlayerSlot(PlayerColor.BLUE, PlayerType.BOT, "Bot Sapphire")
        )
        val rules = LudoRules(
            tokensPerPlayer = 6,
            mustKillToEnterHome = true,
            diceCount = 2,
            playStyle = PlayStyle.TEAM,
            crazyModeEnabled = true,
            crazyBombEnabled = false
        )
        val base = LudoEngine.createNewGame(slots, rules)
        val modifiedPawns = base.pawns.mapIndexed { idx, p ->
            when {
                idx == 0 -> p.copy(zone = PawnZone.TRACK, trackIndex = 7, shieldTurnsLeft = 2)
                idx == 1 -> p.copy(zone = PawnZone.HOME_COLUMN, homeStep = 3)
                p.color == PlayerColor.YELLOW && p.slotIndex == 0 -> p.copy(zone = PawnZone.TRACK, trackIndex = 26)
                else -> p
            }
        }
        val state = base.copy(
            pawns = modifiedPawns,
            currentTurnIndex = 2,
            diceValue = 4,
            dicePool = listOf(4, 6),
            selectedDieIndex = 0,
            usedDiceIndices = setOf(1),
            bonusRollPending = true,
            consecutiveSixes = 1,
            phase = TurnPhase.SELECTING_MOVE,
            surpriseTiles = mapOf(5 to SurpriseType.ROCKET, 19 to SurpriseType.SHIELD),
            frozenTurns = mapOf(PlayerColor.GREEN to 1)
        )
        val saved = SavedLudoMatch(
            gameState = state,
            lastDiceByColor = mapOf(PlayerColor.RED to listOf(6, 4))
        )

        val json = LudoSaveCodec.encode(saved)
        val restored = LudoSaveCodec.decode(json)

        assertNotNull(restored)
        val gs = restored!!.gameState
        assertEquals(6, gs.rules.tokensPerPlayer)
        assertTrue(gs.rules.mustKillToEnterHome)
        assertEquals(2, gs.rules.diceCount)
        assertEquals(PlayStyle.TEAM, gs.rules.playStyle)
        assertTrue(gs.rules.crazyModeEnabled)
        assertEquals(false, gs.rules.crazyBombEnabled)
        assertEquals(2, gs.currentTurnIndex)
        assertEquals(listOf(4, 6), gs.dicePool)
        assertEquals(setOf(1), gs.usedDiceIndices)
        assertEquals(2, gs.pawns[0].shieldTurnsLeft)
        assertEquals(7, gs.pawns[0].trackIndex)
        assertEquals(PawnZone.HOME_COLUMN, gs.pawns[1].zone)
        assertEquals(3, gs.pawns[1].homeStep)
        assertEquals(SurpriseType.ROCKET, gs.surpriseTiles[5])
        assertEquals(1, gs.frozenTurns[PlayerColor.GREEN])
        assertEquals(listOf(6, 4), restored.lastDiceByColor[PlayerColor.RED])
        assertTrue(gs.validMoves.isNotEmpty())
    }

    @Test
    fun `ludo save codec recovers transient phases and rejects game over or bad json`() {
        val slots = listOf(
            PlayerSlot(PlayerColor.RED, PlayerType.HUMAN, "You"),
            PlayerSlot(PlayerColor.YELLOW, PlayerType.BOT, "Bot Amber")
        )
        val rolling = LudoEngine.createNewGame(slots, LudoRules()).copy(phase = TurnPhase.ROLLING)
        val decodedRolling = LudoSaveCodec.decode(LudoSaveCodec.encode(SavedLudoMatch(rolling, emptyMap())))
        assertNotNull(decodedRolling)
        assertEquals(TurnPhase.WAITING_ROLL, decodedRolling!!.gameState.phase)

        val finished = rolling.copy(phase = TurnPhase.GAME_OVER)
        assertNull(LudoSaveCodec.decode(LudoSaveCodec.encode(SavedLudoMatch(finished, emptyMap()))))
        assertNull(LudoSaveCodec.decode("{not valid json"))
    }
}
