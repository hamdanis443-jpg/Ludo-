package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberMain
import com.example.ui.theme.AmberSoftTint
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.EmeraldSoftTint
import com.example.ui.theme.RubyDeep
import com.example.ui.theme.RubyLight
import com.example.ui.theme.RubyMain
import com.example.ui.theme.RubySoftTint
import com.example.ui.theme.SapphireDeep
import com.example.ui.theme.SapphireLight
import com.example.ui.theme.SapphireMain
import com.example.ui.theme.SapphireSoftTint

enum class PlayerColor(
    val displayName: String,
    val startTrackIndex: Int,
    val turnInTrackIndex: Int,
    val primary: Color,
    val highlight: Color,
    val deep: Color,
    val softTint: Color,
    val defaultName: String
) {
    RED(
        displayName = "Ruby",
        startTrackIndex = 0,
        turnInTrackIndex = 50,
        primary = RubyMain,
        highlight = RubyLight,
        deep = RubyDeep,
        softTint = RubySoftTint,
        defaultName = "Ruby"
    ),
    GREEN(
        displayName = "Emerald",
        startTrackIndex = 13,
        turnInTrackIndex = 11,
        primary = EmeraldMain,
        highlight = EmeraldLight,
        deep = EmeraldDeep,
        softTint = EmeraldSoftTint,
        defaultName = "Emerald"
    ),
    YELLOW(
        displayName = "Amber",
        startTrackIndex = 26,
        turnInTrackIndex = 24,
        primary = AmberMain,
        highlight = AmberLight,
        deep = AmberDeep,
        softTint = AmberSoftTint,
        defaultName = "Amber"
    ),
    BLUE(
        displayName = "Sapphire",
        startTrackIndex = 39,
        turnInTrackIndex = 37,
        primary = SapphireMain,
        highlight = SapphireLight,
        deep = SapphireDeep,
        softTint = SapphireSoftTint,
        defaultName = "Sapphire"
    )
}

enum class PlayerType(val label: String) {
    HUMAN("Human"),
    BOT("Robot"),
    OFF("Off")
}

enum class BotDifficulty(val label: String, val subtitle: String) {
    EASY("Casual", "Relaxed friendly moves"),
    SMART("Tactical", "Balances safety & hunting"),
    MASTER("Grandmaster", "Optimal blockade & kill play")
}

enum class DoubleCaptureMode(val title: String, val summary: String) {
    DOUBLE_ONLY(
        "Double Breaks Double Only",
        "A single token cannot capture a stacked pair. Break it with a pair move."
    ),
    SINGLE_KILLS_ONE(
        "Single Captures One",
        "Landing on a stack sends 1 opponent token back to Home."
    ),
    SINGLE_KILLS_ALL(
        "Single Captures Stack",
        "Landing on a stack captures every opponent token on that square."
    )
}

enum class OpenGotiRule(val title: String, val summary: String) {
    SIX_ONLY("Roll 6 Only", "Classic start on a six"),
    ONE_OR_SIX("Roll 1 or 6", "Faster starts on one or six")
}

enum class ThreeSixesPenalty(val title: String, val summary: String) {
    FORFEIT_TURN("Skip Turn", "Third 6 in a row cancels the roll"),
    SEND_LAST_HOME("Undo Last Move", "Third 6 skips turn and resets last token"),
    NO_PENALTY("No Penalty", "Keep rolling freely on sixes")
}

enum class BoardThemeStyle(val title: String) {
    ROYAL("Royal"),
    WOOD("Wood"),
    NIGHT("Night")
}

enum class GameSpeed(val label: String, val stepMs: Long, val tumbleMs: Long, val botDelayMs: Long) {
    SLOW("Slow", 195L, 74L, 840L),
    NORMAL("Normal", 140L, 56L, 600L),
    FAST("Fast", 82L, 38L, 330L)
}

enum class RulePreset(val title: String, val badge: String) {
    DESI_PRO("Pro Rules", "Capture + Double Rules"),
    CLASSIC("Classic", "Standard Rules"),
    FAST_PARTY("Fast Party", "Quick & Fun"),
    CUSTOM("Custom", "Your Mix")
}

enum class PlayStyle(val title: String, val summary: String) {
    INDIVIDUAL("Solo Play", "Every player plays for themselves."),
    TEAM("Team Play", "4-seat games only. Opposite colors team up (Ruby+Amber vs Emerald+Sapphire).")
}

enum class LobbyCategory {
    ROBOT,
    PLAYERS,
    MIXED
}

enum class SurpriseType(
    val title: String,
    val subtitle: String,
    val badgeColorHex: Long
) {
    ROCKET("Rocket", "Jump 5 boxes forward", 0xFFFF6D00),
    SHIELD("Shield", "Protected from capture for 2 turns", 0xFF00B8D4),
    BOMB("Bomb", "Go back 4 boxes", 0xFFE53935),
    FREEZE("Freeze", "One opponent misses a turn", 0xFF29B6F6),
    SWAP("Swap", "Swap places with an opponent token", 0xFF9C27B0),
    LUCKY_DICE("Lucky Dice", "Roll again right away", 0xFFFFC107)
}

data class LudoRules(
    val tokensPerPlayer: Int = 4,
    val mustKillToEnterHome: Boolean = false,
    val doubleCaptureMode: DoubleCaptureMode = DoubleCaptureMode.DOUBLE_ONLY,
    val canJumpOverDouble: Boolean = false,
    val moveDoubleTogether: Boolean = true,
    val openGotiRule: OpenGotiRule = OpenGotiRule.SIX_ONLY,
    val diceCount: Int = 1,
    val playStyle: PlayStyle = PlayStyle.INDIVIDUAL,
    val threeSixesPenalty: ThreeSixesPenalty = ThreeSixesPenalty.FORFEIT_TURN,
    val safeStarsEnabled: Boolean = true,
    val safeStartSquares: Boolean = true,
    val bonusRollOnKill: Boolean = true,
    val bonusRollOnHome: Boolean = true,
    val exactRollToFinish: Boolean = true,
    val autoMoveSingleOption: Boolean = true,
    val botDifficulty: BotDifficulty = BotDifficulty.SMART,
    val boardTheme: BoardThemeStyle = BoardThemeStyle.ROYAL,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val gameSpeed: GameSpeed = GameSpeed.NORMAL,
    val fastAnimations: Boolean = false,
    val crazyModeEnabled: Boolean = false,
    val crazyRocketEnabled: Boolean = true,
    val crazyShieldEnabled: Boolean = true,
    val crazyBombEnabled: Boolean = true,
    val crazyFreezeEnabled: Boolean = true,
    val crazySwapEnabled: Boolean = true,
    val crazyLuckyDiceEnabled: Boolean = true
) {
    fun isSurpriseEnabled(type: SurpriseType): Boolean = when (type) {
        SurpriseType.ROCKET -> crazyRocketEnabled
        SurpriseType.SHIELD -> crazyShieldEnabled
        SurpriseType.BOMB -> crazyBombEnabled
        SurpriseType.FREEZE -> crazyFreezeEnabled
        SurpriseType.SWAP -> crazySwapEnabled
        SurpriseType.LUCKY_DICE -> crazyLuckyDiceEnabled
    }

    fun enabledSurprises(): List<SurpriseType> = SurpriseType.entries.filter { isSurpriseEnabled(it) }
    fun detectedPreset(): RulePreset {
        return when {
            this.sameGameplayAs(DESI_PRO_RULES) -> RulePreset.DESI_PRO
            this.sameGameplayAs(CLASSIC_RULES) -> RulePreset.CLASSIC
            this.sameGameplayAs(FAST_PARTY_RULES) -> RulePreset.FAST_PARTY
            else -> RulePreset.CUSTOM
        }
    }

    private fun sameGameplayAs(other: LudoRules): Boolean {
        return mustKillToEnterHome == other.mustKillToEnterHome &&
            doubleCaptureMode == other.doubleCaptureMode &&
            canJumpOverDouble == other.canJumpOverDouble &&
            moveDoubleTogether == other.moveDoubleTogether &&
            openGotiRule == other.openGotiRule &&
            threeSixesPenalty == other.threeSixesPenalty &&
            safeStarsEnabled == other.safeStarsEnabled &&
            safeStartSquares == other.safeStartSquares &&
            bonusRollOnKill == other.bonusRollOnKill &&
            bonusRollOnHome == other.bonusRollOnHome &&
            exactRollToFinish == other.exactRollToFinish
    }

    fun applyPreset(preset: RulePreset): LudoRules {
        val base = when (preset) {
            RulePreset.DESI_PRO -> DESI_PRO_RULES
            RulePreset.CLASSIC -> CLASSIC_RULES
            RulePreset.FAST_PARTY -> FAST_PARTY_RULES
            RulePreset.CUSTOM -> this
        }
        return base.copy(
            tokensPerPlayer = tokensPerPlayer.coerceIn(1, 8),
            diceCount = diceCount,
            playStyle = playStyle,
            autoMoveSingleOption = autoMoveSingleOption,
            botDifficulty = botDifficulty,
            boardTheme = boardTheme,
            soundEnabled = soundEnabled,
            musicEnabled = musicEnabled,
            hapticsEnabled = hapticsEnabled,
            gameSpeed = gameSpeed,
            fastAnimations = fastAnimations,
            crazyModeEnabled = crazyModeEnabled,
            crazyRocketEnabled = crazyRocketEnabled,
            crazyShieldEnabled = crazyShieldEnabled,
            crazyBombEnabled = crazyBombEnabled,
            crazyFreezeEnabled = crazyFreezeEnabled,
            crazySwapEnabled = crazySwapEnabled,
            crazyLuckyDiceEnabled = crazyLuckyDiceEnabled
        )
    }

    companion object {
        val DESI_PRO_RULES = LudoRules(
            mustKillToEnterHome = true,
            doubleCaptureMode = DoubleCaptureMode.DOUBLE_ONLY,
            canJumpOverDouble = false,
            moveDoubleTogether = true,
            openGotiRule = OpenGotiRule.SIX_ONLY,
            threeSixesPenalty = ThreeSixesPenalty.FORFEIT_TURN,
            safeStarsEnabled = true,
            safeStartSquares = true,
            bonusRollOnKill = true,
            bonusRollOnHome = true,
            exactRollToFinish = true
        )

        val CLASSIC_RULES = LudoRules(
            mustKillToEnterHome = false,
            doubleCaptureMode = DoubleCaptureMode.SINGLE_KILLS_ONE,
            canJumpOverDouble = true,
            moveDoubleTogether = false,
            openGotiRule = OpenGotiRule.SIX_ONLY,
            threeSixesPenalty = ThreeSixesPenalty.FORFEIT_TURN,
            safeStarsEnabled = true,
            safeStartSquares = true,
            bonusRollOnKill = true,
            bonusRollOnHome = true,
            exactRollToFinish = true
        )

        val FAST_PARTY_RULES = LudoRules(
            mustKillToEnterHome = false,
            doubleCaptureMode = DoubleCaptureMode.SINGLE_KILLS_ALL,
            canJumpOverDouble = true,
            moveDoubleTogether = true,
            openGotiRule = OpenGotiRule.ONE_OR_SIX,
            threeSixesPenalty = ThreeSixesPenalty.NO_PENALTY,
            safeStarsEnabled = true,
            safeStartSquares = true,
            bonusRollOnKill = true,
            bonusRollOnHome = true,
            exactRollToFinish = false
        )
    }
}

data class PlayerSlot(
    val color: PlayerColor,
    val type: PlayerType,
    val name: String
)

enum class PawnZone {
    YARD,
    TRACK,
    HOME_COLUMN,
    FINISHED
}

data class Pawn(
    val id: String,
    val color: PlayerColor,
    val slotIndex: Int, // 0..(tokensPerPlayer - 1), max 7
    val zone: PawnZone = PawnZone.YARD,
    val trackIndex: Int = 0, // 0..51 when TRACK
    val homeStep: Int = 0, // 0..4 when HOME_COLUMN, 5 when FINISHED
    val shieldTurnsLeft: Int = 0 // > 0 means immune to capture for this many owner turns
)

data class BoardCell(val col: Int, val row: Int)

data class GameMove(
    val pawnIds: List<String>,
    val isPairMove: Boolean,
    val isSpawn: Boolean,
    val steps: Int,
    val destinationZone: PawnZone,
    val destinationTrackIndex: Int,
    val destinationHomeStep: Int,
    val capturesPawnIds: List<String>,
    val pathCells: List<BoardCell>
) {
    val primaryPawnId: String get() = pawnIds.first()
}

data class PlayerStats(
    val color: PlayerColor,
    val kills: Int = 0,
    val losses: Int = 0,
    val sixesRolled: Int = 0,
    val turnsTaken: Int = 0,
    val finishRank: Int = 0
)

enum class TurnPhase {
    WAITING_ROLL,
    ROLLING,
    SELECTING_MOVE,
    ANIMATING_MOVE,
    GAME_OVER
}

data class GameState(
    val players: List<PlayerSlot>,
    val pawns: List<Pawn>,
    val currentTurnIndex: Int = 0,
    val diceValue: Int = 6,
    val dicePool: List<Int> = listOf(6),
    val selectedDieIndex: Int = 0,
    val usedDiceIndices: Set<Int> = emptySet(),
    val skippedDiceIndices: Set<Int> = emptySet(),
    val bonusRollPending: Boolean = false,
    val consecutiveSixes: Int = 0,
    val phase: TurnPhase = TurnPhase.WAITING_ROLL,
    val validMoves: List<GameMove> = emptyList(),
    val preferPairMove: Boolean = false,
    val stats: Map<PlayerColor, PlayerStats> = emptyMap(),
    val finishOrder: List<PlayerColor> = emptyList(),
    val winningTeam: Int? = null,
    val lastMovedPawnId: String? = null,
    val statusMessage: String = "",
    val rules: LudoRules = LudoRules(),
    val surpriseTiles: Map<Int, SurpriseType> = emptyMap(),
    val frozenTurns: Map<PlayerColor, Int> = emptyMap(),
    val pendingFreezeCaster: PlayerColor? = null,
    val pendingSwapPawnId: String? = null
) {
    val activePlayer: PlayerSlot get() = players[currentTurnIndex]
    val activeColor: PlayerColor get() = activePlayer.color
    val activeDieValue: Int get() = dicePool.getOrElse(selectedDieIndex) { diceValue }
    val remainingDieIndices: List<Int>
        get() = dicePool.indices.filter { it !in usedDiceIndices && it !in skippedDiceIndices }

    val targetTokenCount: Int
        get() = rules.tokensPerPlayer.coerceIn(1, 8)

    val isTeamGame: Boolean
        get() = rules.playStyle == PlayStyle.TEAM && players.size == 4

    fun teamOf(color: PlayerColor): Int = when (color) {
        PlayerColor.RED, PlayerColor.YELLOW -> 0
        PlayerColor.GREEN, PlayerColor.BLUE -> 1
    }

    fun teammateOf(color: PlayerColor): PlayerColor = when (color) {
        PlayerColor.RED -> PlayerColor.YELLOW
        PlayerColor.YELLOW -> PlayerColor.RED
        PlayerColor.GREEN -> PlayerColor.BLUE
        PlayerColor.BLUE -> PlayerColor.GREEN
    }

    fun areTeammates(a: PlayerColor, b: PlayerColor): Boolean =
        isTeamGame && a != b && teamOf(a) == teamOf(b)

    fun isAllyOrSelf(a: PlayerColor, b: PlayerColor): Boolean =
        a == b || areTeammates(a, b)

    fun controlledColorFor(rollerColor: PlayerColor): PlayerColor {
        if (!isTeamGame) return rollerColor
        val ownRemaining = pawns.any { it.color == rollerColor && it.zone != PawnZone.FINISHED }
        if (ownRemaining) return rollerColor
        val mate = teammateOf(rollerColor)
        val mateRemaining = pawns.any { it.color == mate && it.zone != PawnZone.FINISHED }
        return if (mateRemaining) mate else rollerColor
    }

    val controlledColor: PlayerColor
        get() = controlledColorFor(activeColor)

    fun hasKilled(color: PlayerColor): Boolean = (stats[color]?.kills ?: 0) > 0
    fun isHomeLocked(color: PlayerColor): Boolean = rules.mustKillToEnterHome && !hasKilled(color)
}

data class LifetimeStats(
    val matchesPlayed: Int = 0,
    val totalKills: Int = 0,
    val humanWins: Int = 0,
    val botWins: Int = 0
)

enum class AppScreen {
    HOME,
    RULES,
    HOW_TO_PLAY,
    GAME
}
