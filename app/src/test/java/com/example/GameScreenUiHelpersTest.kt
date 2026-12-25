package com.example

import com.example.engine.LudoEngine
import com.example.model.LudoRules
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerType
import com.example.model.TurnPhase
import com.example.ui.screens.formatDiceDockHeadline
import com.example.ui.screens.formatGameTopBarTitle
import com.example.viewmodel.LudoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameScreenUiHelpersTest {

    private fun playersFor(count: Int): List<PlayerSlot> =
        LudoViewModel.activeColorsForCount(count).mapIndexed { idx, color ->
            PlayerSlot(
                color = color,
                name = if (idx == 0) "You" else color.displayName,
                type = if (idx == 0) PlayerType.HUMAN else PlayerType.BOT
            )
        }

    @Test
    fun twoPlayers_topBarAndUnusedYardsAreClean() {
        val gs = LudoEngine.createNewGame(
            players = playersFor(2),
            rules = LudoRules(diceCount = 1)
        )
        val title = formatGameTopBarTitle(gs)
        assertEquals("2 Players · 1 Dice", title)
        assertFalse(title.contains("Custom", ignoreCase = true))

        val activeColors = gs.players.map { it.color }.toSet()
        assertEquals(setOf(PlayerColor.RED, PlayerColor.YELLOW), activeColors)

        val unusedColors = PlayerColor.entries.toSet() - activeColors
        assertEquals(setOf(PlayerColor.GREEN, PlayerColor.BLUE), unusedColors)
        assertTrue(gs.pawns.none { it.color in unusedColors })
    }

    @Test
    fun threePlayers_topBarAndUnusedYardAreClean() {
        val gs = LudoEngine.createNewGame(
            players = playersFor(3),
            rules = LudoRules(diceCount = 1, mustKillToEnterHome = true)
        )
        val title = formatGameTopBarTitle(gs)
        assertEquals("3 Players · 1 Dice · Kill Lock", title)
        assertFalse(title.contains("Custom", ignoreCase = true))

        val activeColors = gs.players.map { it.color }.toSet()
        assertEquals(setOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW), activeColors)

        val unusedColors = PlayerColor.entries.toSet() - activeColors
        assertEquals(setOf(PlayerColor.BLUE), unusedColors)
        assertTrue(gs.pawns.none { it.color in unusedColors })
    }

    @Test
    fun fourPlayers_topBarAndAllYardsActive() {
        val gs = LudoEngine.createNewGame(
            players = playersFor(4),
            rules = LudoRules(diceCount = 2, crazyModeEnabled = true, tokensPerPlayer = 6)
        )
        val title = formatGameTopBarTitle(gs)
        assertEquals("4 Players · 2 Dice · Crazy · 6 Tokens", title)
        assertFalse(title.contains("Custom", ignoreCase = true))

        val activeColors = gs.players.map { it.color }.toSet()
        assertEquals(PlayerColor.entries.toSet(), activeColors)
    }

    @Test
    fun diceDock_showsYourTurnRollTheDiceOnceOnly() {
        val gs = LudoEngine.createNewGame(
            players = playersFor(3),
            rules = LudoRules(diceCount = 1)
        )
        val (headline, subtitle) = formatDiceDockHeadline(gs, isRolling = false)
        assertEquals("Your Turn — Roll the Dice", headline)
        assertNull(subtitle)

        val (rollingHeadline, rollingSubtitle) = formatDiceDockHeadline(gs, isRolling = true)
        assertEquals("Your Turn — Rolling...", rollingHeadline)
        assertNull(rollingSubtitle)
    }

    @Test
    fun diceDock_selectingMoveDoesNotRepeatYourTurn() {
        val base = LudoEngine.createNewGame(
            players = playersFor(4),
            rules = LudoRules(diceCount = 1)
        )
        val selecting = base.copy(
            phase = TurnPhase.SELECTING_MOVE,
            statusMessage = "Your Turn — Select a pawn to move"
        )
        val (headline, subtitle) = formatDiceDockHeadline(selecting, isRolling = false)
        assertEquals("Your Turn", headline)
        assertEquals("Tap a glowing token", subtitle)
        assertFalse(subtitle.orEmpty().contains("Your Turn", ignoreCase = true))
    }

    @Test
    fun diceDock_botTurnUsesCleanLabel() {
        val base = LudoEngine.createNewGame(
            players = playersFor(2),
            rules = LudoRules(diceCount = 1)
        )
        val botTurn = base.copy(currentTurnIndex = 1, phase = TurnPhase.WAITING_ROLL)
        val (headline, subtitle) = formatDiceDockHeadline(botTurn, isRolling = false)
        assertEquals("Amber's Turn — Roll the Dice", headline)
        assertNull(subtitle)
    }
}
