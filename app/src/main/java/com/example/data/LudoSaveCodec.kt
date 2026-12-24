package com.example.data

import com.example.engine.LudoEngine
import com.example.model.BoardThemeStyle
import com.example.model.BotDifficulty
import com.example.model.DoubleCaptureMode
import com.example.model.GameSpeed
import com.example.model.GameState
import com.example.model.LudoRules
import com.example.model.OpenGotiRule
import com.example.model.Pawn
import com.example.model.PawnZone
import com.example.model.PlayStyle
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerStats
import com.example.model.PlayerType
import com.example.model.SurpriseType
import com.example.model.ThreeSixesPenalty
import com.example.model.TurnPhase
import org.json.JSONArray
import org.json.JSONObject

data class SavedLudoMatch(
    val gameState: GameState,
    val lastDiceByColor: Map<PlayerColor, List<Int>>
)

/**
 * Lossless JSON codec for auto-saving and resuming an active Ludo match offline.
 * Uses Android's built-in org.json so zero extra dependencies are required.
 */
object LudoSaveCodec {

    private const val FORMAT_VERSION = 1

    fun encode(saved: SavedLudoMatch): String {
        val gs = saved.gameState
        val root = JSONObject()
        root.put("version", FORMAT_VERSION)

        val playersArr = JSONArray()
        gs.players.forEach { slot ->
            playersArr.put(
                JSONObject()
                    .put("color", slot.color.name)
                    .put("type", slot.type.name)
                    .put("name", slot.name)
            )
        }
        root.put("players", playersArr)

        val pawnsArr = JSONArray()
        gs.pawns.forEach { pawn ->
            pawnsArr.put(
                JSONObject()
                    .put("id", pawn.id)
                    .put("color", pawn.color.name)
                    .put("slotIndex", pawn.slotIndex)
                    .put("zone", pawn.zone.name)
                    .put("trackIndex", pawn.trackIndex)
                    .put("homeStep", pawn.homeStep)
                    .put("shieldTurnsLeft", pawn.shieldTurnsLeft)
            )
        }
        root.put("pawns", pawnsArr)

        root.put("currentTurnIndex", gs.currentTurnIndex)
        root.put("diceValue", gs.diceValue)
        root.put("dicePool", JSONArray().apply { gs.dicePool.forEach { put(it) } })
        root.put("selectedDieIndex", gs.selectedDieIndex)
        root.put("usedDiceIndices", JSONArray().apply { gs.usedDiceIndices.forEach { put(it) } })
        root.put("skippedDiceIndices", JSONArray().apply { gs.skippedDiceIndices.forEach { put(it) } })
        root.put("bonusRollPending", gs.bonusRollPending)
        root.put("consecutiveSixes", gs.consecutiveSixes)

        // Never persist transient animation phases verbatim
        val safePhase = when (gs.phase) {
            TurnPhase.ROLLING -> TurnPhase.WAITING_ROLL
            TurnPhase.ANIMATING_MOVE -> if (gs.remainingDieIndices.isNotEmpty()) TurnPhase.SELECTING_MOVE else TurnPhase.WAITING_ROLL
            else -> gs.phase
        }
        root.put("phase", safePhase.name)
        root.put("preferPairMove", gs.preferPairMove)

        val statsObj = JSONObject()
        gs.stats.forEach { (color, st) ->
            statsObj.put(
                color.name,
                JSONObject()
                    .put("kills", st.kills)
                    .put("losses", st.losses)
                    .put("sixesRolled", st.sixesRolled)
                    .put("turnsTaken", st.turnsTaken)
                    .put("finishRank", st.finishRank)
            )
        }
        root.put("stats", statsObj)

        root.put("finishOrder", JSONArray().apply { gs.finishOrder.forEach { put(it.name) } })
        if (gs.winningTeam != null) root.put("winningTeam", gs.winningTeam)
        if (gs.lastMovedPawnId != null) root.put("lastMovedPawnId", gs.lastMovedPawnId)
        root.put("statusMessage", gs.statusMessage)
        root.put("rules", encodeRules(gs.rules))

        val surpriseObj = JSONObject()
        gs.surpriseTiles.forEach { (idx, type) ->
            surpriseObj.put(idx.toString(), type.name)
        }
        root.put("surpriseTiles", surpriseObj)

        val frozenObj = JSONObject()
        gs.frozenTurns.forEach { (color, turns) ->
            frozenObj.put(color.name, turns)
        }
        root.put("frozenTurns", frozenObj)

        if (gs.pendingFreezeCaster != null) {
            root.put("pendingFreezeCaster", gs.pendingFreezeCaster.name)
        }
        if (gs.pendingSwapPawnId != null) {
            root.put("pendingSwapPawnId", gs.pendingSwapPawnId)
        }

        val lastDiceObj = JSONObject()
        saved.lastDiceByColor.forEach { (color, dice) ->
            lastDiceObj.put(color.name, JSONArray().apply { dice.forEach { put(it) } })
        }
        root.put("lastDiceByColor", lastDiceObj)

        return root.toString()
    }

    fun decode(raw: String?): SavedLudoMatch? {
        if (raw.isNullOrBlank()) return null
        return try {
            val root = JSONObject(raw)
            val playersArr = root.getJSONArray("players")
            val players = buildList {
                for (i in 0 until playersArr.length()) {
                    val o = playersArr.getJSONObject(i)
                    val color = enumOrNull<PlayerColor>(o.optString("color")) ?: return null
                    val type = enumOrDefault(o.optString("type"), PlayerType.BOT)
                    val name = o.optString("name", color.defaultName).ifBlank { color.defaultName }
                    add(PlayerSlot(color, type, name))
                }
            }
            if (players.size < 2) return null

            val pawnsArr = root.getJSONArray("pawns")
            val pawns = buildList {
                for (i in 0 until pawnsArr.length()) {
                    val o = pawnsArr.getJSONObject(i)
                    val color = enumOrNull<PlayerColor>(o.optString("color")) ?: continue
                    val zone = enumOrDefault(o.optString("zone"), PawnZone.YARD)
                    add(
                        Pawn(
                            id = o.getString("id"),
                            color = color,
                            slotIndex = o.optInt("slotIndex", 0).coerceIn(0, 7),
                            zone = zone,
                            trackIndex = o.optInt("trackIndex", 0).coerceIn(0, 51),
                            homeStep = o.optInt("homeStep", 0).coerceIn(0, 5),
                            shieldTurnsLeft = o.optInt("shieldTurnsLeft", 0).coerceAtLeast(0)
                        )
                    )
                }
            }
            if (pawns.isEmpty()) return null

            val rules = decodeRules(root.optJSONObject("rules") ?: JSONObject())
            val dicePool = mutableListOf<Int>()
            val poolArr = root.optJSONArray("dicePool")
            if (poolArr != null) {
                for (i in 0 until poolArr.length()) {
                    val v = poolArr.optInt(i, 6)
                    if (v in 1..6) dicePool.add(v)
                }
            }
            val diceValue = root.optInt("diceValue", dicePool.firstOrNull() ?: 6).coerceIn(1, 6)
            val usedIndices = mutableSetOf<Int>()
            root.optJSONArray("usedDiceIndices")?.let { arr ->
                for (i in 0 until arr.length()) usedIndices.add(arr.optInt(i))
            }
            val skippedIndices = mutableSetOf<Int>()
            root.optJSONArray("skippedDiceIndices")?.let { arr ->
                for (i in 0 until arr.length()) skippedIndices.add(arr.optInt(i))
            }

            val statsMap = mutableMapOf<PlayerColor, PlayerStats>()
            root.optJSONObject("stats")?.let { obj ->
                obj.keys().forEach { key ->
                    val color = enumOrNull<PlayerColor>(key) ?: return@forEach
                    val st = obj.optJSONObject(key) ?: return@forEach
                    statsMap[color] = PlayerStats(
                        color = color,
                        kills = st.optInt("kills", 0),
                        losses = st.optInt("losses", 0),
                        sixesRolled = st.optInt("sixesRolled", 0),
                        turnsTaken = st.optInt("turnsTaken", 0),
                        finishRank = st.optInt("finishRank", 0)
                    )
                }
            }
            players.forEach { slot ->
                if (slot.color !in statsMap) {
                    statsMap[slot.color] = PlayerStats(slot.color)
                }
            }

            val finishOrder = mutableListOf<PlayerColor>()
            root.optJSONArray("finishOrder")?.let { arr ->
                for (i in 0 until arr.length()) {
                    enumOrNull<PlayerColor>(arr.optString(i))?.let { finishOrder.add(it) }
                }
            }

            val surpriseTiles = mutableMapOf<Int, SurpriseType>()
            root.optJSONObject("surpriseTiles")?.let { obj ->
                obj.keys().forEach { key ->
                    val idx = key.toIntOrNull() ?: return@forEach
                    if (idx !in 0..51) return@forEach
                    enumOrNull<SurpriseType>(obj.optString(key))?.let {
                        surpriseTiles[idx] = it
                    }
                }
            }

            val frozenTurns = mutableMapOf<PlayerColor, Int>()
            root.optJSONObject("frozenTurns")?.let { obj ->
                obj.keys().forEach { key ->
                    val color = enumOrNull<PlayerColor>(key) ?: return@forEach
                    val count = obj.optInt(key, 0)
                    if (count > 0) frozenTurns[color] = count
                }
            }

            val lastDiceByColor = mutableMapOf<PlayerColor, List<Int>>()
            root.optJSONObject("lastDiceByColor")?.let { obj ->
                obj.keys().forEach { key ->
                    val color = enumOrNull<PlayerColor>(key) ?: return@forEach
                    val arr = obj.optJSONArray(key) ?: return@forEach
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val v = arr.optInt(i, 6)
                            if (v in 1..6) add(v)
                        }
                    }
                    if (list.isNotEmpty()) lastDiceByColor[color] = list
                }
            }

            val rawPhase = enumOrDefault(root.optString("phase"), TurnPhase.WAITING_ROLL)
            if (rawPhase == TurnPhase.GAME_OVER) return null

            val recoveredPhase = when (rawPhase) {
                TurnPhase.ROLLING, TurnPhase.ANIMATING_MOVE -> TurnPhase.WAITING_ROLL
                else -> rawPhase
            }

            val turnIdx = root.optInt("currentTurnIndex", 0).coerceIn(0, players.lastIndex)
            val selDieIdx = if (dicePool.isEmpty()) 0 else root.optInt("selectedDieIndex", 0).coerceIn(0, dicePool.lastIndex)

            var state = GameState(
                players = players,
                pawns = pawns,
                currentTurnIndex = turnIdx,
                diceValue = diceValue,
                dicePool = dicePool,
                selectedDieIndex = selDieIdx,
                usedDiceIndices = usedIndices,
                skippedDiceIndices = skippedIndices,
                bonusRollPending = root.optBoolean("bonusRollPending", false),
                consecutiveSixes = root.optInt("consecutiveSixes", 0).coerceAtLeast(0),
                phase = recoveredPhase,
                validMoves = emptyList(),
                preferPairMove = root.optBoolean("preferPairMove", false),
                stats = statsMap,
                finishOrder = finishOrder,
                winningTeam = if (root.has("winningTeam")) root.optInt("winningTeam") else null,
                lastMovedPawnId = root.optString("lastMovedPawnId").takeIf { it.isNotBlank() },
                statusMessage = root.optString("statusMessage", ""),
                rules = rules,
                surpriseTiles = surpriseTiles,
                frozenTurns = frozenTurns,
                pendingFreezeCaster = root.optString("pendingFreezeCaster").takeIf { it.isNotBlank() }
                    ?.let { enumOrNull<PlayerColor>(it) },
                pendingSwapPawnId = root.optString("pendingSwapPawnId").takeIf { it.isNotBlank() }
            )

            // Recompute valid moves cleanly if resuming mid-selection (never leave player stuck)
            if (state.phase == TurnPhase.SELECTING_MOVE) {
                if (state.pendingFreezeCaster != null || state.pendingSwapPawnId != null) {
                    // Dialog picker is pending; keep state ready for user decision
                } else if (state.remainingDieIndices.isEmpty()) {
                    state = state.copy(phase = TurnPhase.WAITING_ROLL, validMoves = emptyList())
                } else {
                    val primaryIdx = state.selectedDieIndex.takeIf { it in state.remainingDieIndices }
                        ?: state.remainingDieIndices.first()
                    val primaryMoves = LudoEngine.getLegalMoves(state, state.dicePool[primaryIdx])
                    if (primaryMoves.isNotEmpty()) {
                        state = state.copy(
                            selectedDieIndex = primaryIdx,
                            diceValue = state.dicePool[primaryIdx],
                            validMoves = primaryMoves
                        )
                    } else {
                        val fallbackIdx = state.remainingDieIndices.firstOrNull {
                            LudoEngine.getLegalMoves(state, state.dicePool[it]).isNotEmpty()
                        }
                        if (fallbackIdx != null) {
                            val fbMoves = LudoEngine.getLegalMoves(state, state.dicePool[fallbackIdx])
                            state = state.copy(
                                selectedDieIndex = fallbackIdx,
                                diceValue = state.dicePool[fallbackIdx],
                                validMoves = fbMoves
                            )
                        } else {
                            state = state.copy(phase = TurnPhase.WAITING_ROLL, validMoves = emptyList())
                        }
                    }
                }
            }

            SavedLudoMatch(gameState = state, lastDiceByColor = lastDiceByColor)
        } catch (_: Throwable) {
            null
        }
    }

    private fun encodeRules(rules: LudoRules): JSONObject = JSONObject()
        .put("tokensPerPlayer", rules.tokensPerPlayer.coerceIn(1, 8))
        .put("mustKillToEnterHome", rules.mustKillToEnterHome)
        .put("doubleCaptureMode", rules.doubleCaptureMode.name)
        .put("canJumpOverDouble", rules.canJumpOverDouble)
        .put("moveDoubleTogether", rules.moveDoubleTogether)
        .put("openGotiRule", rules.openGotiRule.name)
        .put("diceCount", rules.diceCount.coerceIn(1, 2))
        .put("playStyle", rules.playStyle.name)
        .put("threeSixesPenalty", rules.threeSixesPenalty.name)
        .put("safeStarsEnabled", rules.safeStarsEnabled)
        .put("safeStartSquares", rules.safeStartSquares)
        .put("bonusRollOnKill", rules.bonusRollOnKill)
        .put("bonusRollOnHome", rules.bonusRollOnHome)
        .put("exactRollToFinish", rules.exactRollToFinish)
        .put("autoMoveSingleOption", rules.autoMoveSingleOption)
        .put("botDifficulty", rules.botDifficulty.name)
        .put("boardTheme", rules.boardTheme.name)
        .put("soundEnabled", rules.soundEnabled)
        .put("musicEnabled", rules.musicEnabled)
        .put("hapticsEnabled", rules.hapticsEnabled)
        .put("gameSpeed", rules.gameSpeed.name)
        .put("fastAnimations", rules.fastAnimations)
        .put("crazyModeEnabled", rules.crazyModeEnabled)
        .put("crazyRocketEnabled", rules.crazyRocketEnabled)
        .put("crazyShieldEnabled", rules.crazyShieldEnabled)
        .put("crazyBombEnabled", rules.crazyBombEnabled)
        .put("crazyFreezeEnabled", rules.crazyFreezeEnabled)
        .put("crazySwapEnabled", rules.crazySwapEnabled)
        .put("crazyLuckyDiceEnabled", rules.crazyLuckyDiceEnabled)

    private fun decodeRules(o: JSONObject): LudoRules = LudoRules(
        tokensPerPlayer = o.optInt("tokensPerPlayer", 4).coerceIn(1, 8),
        mustKillToEnterHome = o.optBoolean("mustKillToEnterHome", false),
        doubleCaptureMode = enumOrDefault(o.optString("doubleCaptureMode"), DoubleCaptureMode.DOUBLE_ONLY),
        canJumpOverDouble = o.optBoolean("canJumpOverDouble", false),
        moveDoubleTogether = o.optBoolean("moveDoubleTogether", true),
        openGotiRule = enumOrDefault(o.optString("openGotiRule"), OpenGotiRule.SIX_ONLY),
        diceCount = o.optInt("diceCount", 1).coerceIn(1, 2),
        playStyle = enumOrDefault(o.optString("playStyle"), PlayStyle.INDIVIDUAL),
        threeSixesPenalty = enumOrDefault(o.optString("threeSixesPenalty"), ThreeSixesPenalty.FORFEIT_TURN),
        safeStarsEnabled = o.optBoolean("safeStarsEnabled", true),
        safeStartSquares = o.optBoolean("safeStartSquares", true),
        bonusRollOnKill = o.optBoolean("bonusRollOnKill", true),
        bonusRollOnHome = o.optBoolean("bonusRollOnHome", true),
        exactRollToFinish = o.optBoolean("exactRollToFinish", true),
        autoMoveSingleOption = o.optBoolean("autoMoveSingleOption", true),
        botDifficulty = enumOrDefault(o.optString("botDifficulty"), BotDifficulty.SMART),
        boardTheme = enumOrDefault(o.optString("boardTheme"), BoardThemeStyle.ROYAL),
        soundEnabled = o.optBoolean("soundEnabled", true),
        musicEnabled = o.optBoolean("musicEnabled", true),
        hapticsEnabled = o.optBoolean("hapticsEnabled", true),
        gameSpeed = enumOrDefault(o.optString("gameSpeed"), GameSpeed.NORMAL),
        fastAnimations = o.optBoolean("fastAnimations", false),
        crazyModeEnabled = o.optBoolean("crazyModeEnabled", false),
        crazyRocketEnabled = o.optBoolean("crazyRocketEnabled", true),
        crazyShieldEnabled = o.optBoolean("crazyShieldEnabled", true),
        crazyBombEnabled = o.optBoolean("crazyBombEnabled", true),
        crazyFreezeEnabled = o.optBoolean("crazyFreezeEnabled", true),
        crazySwapEnabled = o.optBoolean("crazySwapEnabled", true),
        crazyLuckyDiceEnabled = o.optBoolean("crazyLuckyDiceEnabled", true)
    )

    private inline fun <reified T : Enum<T>> enumOrNull(raw: String?): T? {
        if (raw.isNullOrBlank()) return null
        return try {
            enumValueOf<T>(raw)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T =
        enumOrNull<T>(raw) ?: fallback
}
