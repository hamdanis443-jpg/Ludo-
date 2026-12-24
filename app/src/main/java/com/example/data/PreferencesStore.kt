package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.BoardThemeStyle
import com.example.model.BotDifficulty
import com.example.model.DoubleCaptureMode
import com.example.model.GameSpeed
import com.example.model.LifetimeStats
import com.example.model.LobbyCategory
import com.example.model.LudoRules
import com.example.model.OpenGotiRule
import com.example.model.PlayStyle
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerType
import com.example.model.ThreeSixesPenalty

class PreferencesStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadRules(): LudoRules {
        return LudoRules(
            tokensPerPlayer = prefs.getInt("tokensPerPlayer", 4).coerceIn(1, 8),
            mustKillToEnterHome = prefs.getBoolean("mustKillToEnterHome", false),
            doubleCaptureMode = enumValueOrDefault(
                prefs.getString("doubleCaptureMode", null),
                DoubleCaptureMode.DOUBLE_ONLY
            ),
            canJumpOverDouble = prefs.getBoolean("canJumpOverDouble", false),
            moveDoubleTogether = prefs.getBoolean("moveDoubleTogether", true),
            openGotiRule = enumValueOrDefault(
                prefs.getString("openGotiRule", null),
                OpenGotiRule.SIX_ONLY
            ),
            diceCount = prefs.getInt("diceCount", 1).coerceIn(1, 2),
            playStyle = enumValueOrDefault(
                prefs.getString("playStyle", null),
                PlayStyle.INDIVIDUAL
            ),
            threeSixesPenalty = enumValueOrDefault(
                prefs.getString("threeSixesPenalty", null),
                ThreeSixesPenalty.FORFEIT_TURN
            ),
            safeStarsEnabled = prefs.getBoolean("safeStarsEnabled", true),
            safeStartSquares = prefs.getBoolean("safeStartSquares", true),
            bonusRollOnKill = prefs.getBoolean("bonusRollOnKill", true),
            bonusRollOnHome = prefs.getBoolean("bonusRollOnHome", true),
            exactRollToFinish = prefs.getBoolean("exactRollToFinish", true),
            autoMoveSingleOption = prefs.getBoolean("autoMoveSingleOption", true),
            botDifficulty = enumValueOrDefault(
                prefs.getString("botDifficulty", null),
                BotDifficulty.SMART
            ),
            boardTheme = when (prefs.getString("boardTheme", null)) {
                "WOOD", "EMERALD_PARLOR", "ROYAL_WALNUT" -> BoardThemeStyle.WOOD
                "NIGHT", "SUNLIT_IVORY", "IVORY_MARBLE" -> BoardThemeStyle.NIGHT
                else -> BoardThemeStyle.ROYAL
            },
            soundEnabled = prefs.getBoolean("soundEnabled", true),
            musicEnabled = prefs.getBoolean("musicEnabled", true),
            hapticsEnabled = prefs.getBoolean("hapticsEnabled", true),
            gameSpeed = enumValueOrDefault(
                prefs.getString("gameSpeed", null),
                if (prefs.getBoolean("fastAnimations", false)) GameSpeed.FAST else GameSpeed.NORMAL
            ),
            fastAnimations = prefs.getBoolean("fastAnimations", false),
            crazyModeEnabled = prefs.getBoolean("crazyModeEnabled", false),
            crazyRocketEnabled = prefs.getBoolean("crazyRocketEnabled", true),
            crazyShieldEnabled = prefs.getBoolean("crazyShieldEnabled", true),
            crazyBombEnabled = prefs.getBoolean("crazyBombEnabled", true),
            crazyFreezeEnabled = prefs.getBoolean("crazyFreezeEnabled", true),
            crazySwapEnabled = prefs.getBoolean("crazySwapEnabled", true),
            crazyLuckyDiceEnabled = prefs.getBoolean("crazyLuckyDiceEnabled", true)
        )
    }

    fun saveRules(rules: LudoRules) {
        prefs.edit()
            .putInt("tokensPerPlayer", rules.tokensPerPlayer.coerceIn(1, 8))
            .putBoolean("mustKillToEnterHome", rules.mustKillToEnterHome)
            .putString("doubleCaptureMode", rules.doubleCaptureMode.name)
            .putBoolean("canJumpOverDouble", rules.canJumpOverDouble)
            .putBoolean("moveDoubleTogether", rules.moveDoubleTogether)
            .putString("openGotiRule", rules.openGotiRule.name)
            .putInt("diceCount", rules.diceCount.coerceIn(1, 2))
            .putString("playStyle", rules.playStyle.name)
            .putString("threeSixesPenalty", rules.threeSixesPenalty.name)
            .putBoolean("safeStarsEnabled", rules.safeStarsEnabled)
            .putBoolean("safeStartSquares", rules.safeStartSquares)
            .putBoolean("bonusRollOnKill", rules.bonusRollOnKill)
            .putBoolean("bonusRollOnHome", rules.bonusRollOnHome)
            .putBoolean("exactRollToFinish", rules.exactRollToFinish)
            .putBoolean("autoMoveSingleOption", rules.autoMoveSingleOption)
            .putString("botDifficulty", rules.botDifficulty.name)
            .putString("boardTheme", rules.boardTheme.name)
            .putBoolean("soundEnabled", rules.soundEnabled)
            .putBoolean("musicEnabled", rules.musicEnabled)
            .putBoolean("hapticsEnabled", rules.hapticsEnabled)
            .putString("gameSpeed", rules.gameSpeed.name)
            .putBoolean("fastAnimations", rules.gameSpeed == GameSpeed.FAST)
            .putBoolean("crazyModeEnabled", rules.crazyModeEnabled)
            .putBoolean("crazyRocketEnabled", rules.crazyRocketEnabled)
            .putBoolean("crazyShieldEnabled", rules.crazyShieldEnabled)
            .putBoolean("crazyBombEnabled", rules.crazyBombEnabled)
            .putBoolean("crazyFreezeEnabled", rules.crazyFreezeEnabled)
            .putBoolean("crazySwapEnabled", rules.crazySwapEnabled)
            .putBoolean("crazyLuckyDiceEnabled", rules.crazyLuckyDiceEnabled)
            .apply()
    }

    fun loadLobbyCategory(): LobbyCategory = enumValueOrDefault(
        prefs.getString("lobbyCategory", null),
        LobbyCategory.ROBOT
    )

    fun loadRobotOpponents(): Int = prefs.getInt("robotOpponents", 3).coerceIn(1, 3)
    fun loadPlayersOnlyCount(): Int = prefs.getInt("playersOnlyCount", 2).coerceIn(2, 4)
    fun loadMixedSeatCount(): Int = prefs.getInt("mixedSeatCount", 4).coerceIn(2, 4)

    fun saveLobbyConfig(
        category: LobbyCategory,
        robotOpponents: Int,
        playersOnlyCount: Int,
        mixedSeatCount: Int
    ) {
        prefs.edit()
            .putString("lobbyCategory", category.name)
            .putInt("robotOpponents", robotOpponents.coerceIn(1, 3))
            .putInt("playersOnlyCount", playersOnlyCount.coerceIn(2, 4))
            .putInt("mixedSeatCount", mixedSeatCount.coerceIn(2, 4))
            .apply()
    }

    fun loadPlayerSlots(): List<PlayerSlot> {
        val defaults = listOf(
            PlayerSlot(PlayerColor.RED, PlayerType.HUMAN, "You"),
            PlayerSlot(PlayerColor.GREEN, PlayerType.BOT, "Bot Emerald"),
            PlayerSlot(PlayerColor.YELLOW, PlayerType.BOT, "Bot Amber"),
            PlayerSlot(PlayerColor.BLUE, PlayerType.BOT, "Bot Sapphire")
        )
        return defaults.map { def ->
            val type = enumValueOrDefault(
                prefs.getString("slot_type_${def.color.name}", null),
                def.type
            )
            val name = prefs.getString("slot_name_${def.color.name}", def.name)
                ?.takeIf { it.isNotBlank() }
                ?: def.name
            PlayerSlot(def.color, type, name)
        }
    }

    fun savePlayerSlots(slots: List<PlayerSlot>) {
        val editor = prefs.edit()
        slots.forEach { slot ->
            editor.putString("slot_type_${slot.color.name}", slot.type.name)
            editor.putString("slot_name_${slot.color.name}", slot.name)
        }
        editor.apply()
    }

    fun loadStats(): LifetimeStats {
        return LifetimeStats(
            matchesPlayed = prefs.getInt("matchesPlayed", 0),
            totalKills = prefs.getInt("totalKills", 0),
            humanWins = prefs.getInt("humanWins", 0),
            botWins = prefs.getInt("botWins", 0)
        )
    }

    fun recordMatchResult(winnerIsHuman: Boolean, matchKills: Int): LifetimeStats {
        val current = loadStats()
        val updated = current.copy(
            matchesPlayed = current.matchesPlayed + 1,
            totalKills = current.totalKills + matchKills,
            humanWins = current.humanWins + if (winnerIsHuman) 1 else 0,
            botWins = current.botWins + if (winnerIsHuman) 0 else 1
        )
        prefs.edit()
            .putInt("matchesPlayed", updated.matchesPlayed)
            .putInt("totalKills", updated.totalKills)
            .putInt("humanWins", updated.humanWins)
            .putInt("botWins", updated.botWins)
            .apply()
        return updated
    }

    fun hasSavedMatch(): Boolean =
        !prefs.getString(KEY_SAVED_MATCH, null).isNullOrBlank()

    fun saveMatch(saved: SavedLudoMatch) {
        val json = LudoSaveCodec.encode(saved)
        prefs.edit().putString(KEY_SAVED_MATCH, json).apply()
    }

    fun loadSavedMatch(): SavedLudoMatch? {
        val raw = prefs.getString(KEY_SAVED_MATCH, null) ?: return null
        val decoded = LudoSaveCodec.decode(raw)
        if (decoded == null) {
            clearSavedMatch()
        }
        return decoded
    }

    fun clearSavedMatch() {
        prefs.edit().remove(KEY_SAVED_MATCH).apply()
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, fallback: T): T {
        if (raw == null) return fallback
        return try {
            enumValueOf<T>(raw)
        } catch (_: IllegalArgumentException) {
            fallback
        }
    }

    companion object {
        private const val PREFS_NAME = "royal_ludo_prefs"
        private const val KEY_SAVED_MATCH = "saved_ludo_match_json"
    }
}
