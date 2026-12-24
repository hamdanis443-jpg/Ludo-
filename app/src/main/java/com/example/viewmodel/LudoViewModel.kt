package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.PreferencesStore
import com.example.data.SavedLudoMatch
import com.example.engine.BoardGeometry
import com.example.engine.LudoBot
import com.example.engine.LudoEngine
import com.example.model.AppScreen
import com.example.model.BoardCell
import com.example.model.GameMove
import com.example.model.GameState
import com.example.model.LifetimeStats
import com.example.model.LobbyCategory
import com.example.model.LudoRules
import com.example.model.PlayStyle
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerType
import com.example.model.RulePreset
import com.example.model.SurpriseType
import com.example.model.ThreeSixesPenalty
import com.example.model.TurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class BurstEffect(
    val id: Long,
    val cell: BoardCell,
    val color: PlayerColor,
    val isVictory: Boolean = false
)

data class ActiveMoveAnim(
    val id: Long,
    val pawnIds: Set<String>,
    val waypoints: List<Pair<Float, Float>>,
    val color: PlayerColor,
    val stepDurationMs: Long
)

data class SurpriseEffect(
    val id: Long,
    val type: SurpriseType,
    val cell: BoardCell
)

data class LudoUiState(
    val screen: AppScreen = AppScreen.HOME,
    val rules: LudoRules = LudoRules(),
    val lobbyCategory: LobbyCategory = LobbyCategory.ROBOT,
    val robotOpponents: Int = 3,
    val playersOnlyCount: Int = 2,
    val mixedSeatCount: Int = 4,
    val lobbyNotice: String? = null,
    val configuredSlots: List<PlayerSlot> = emptyList(),
    val lifetimeStats: LifetimeStats = LifetimeStats(),
    val gameState: GameState? = null,
    val displayDiceFace: Int = 6,
    val displayDiceFaces: List<Int> = listOf(6),
    val lastDiceByColor: Map<PlayerColor, List<Int>> = emptyMap(),
    val isDiceRolling: Boolean = false,
    val activeMoveAnim: ActiveMoveAnim? = null,
    val burstEffect: BurstEffect? = null,
    val surpriseEffect: SurpriseEffect? = null,
    val toastBanner: String? = null,
    val showRulesPeekDialog: Boolean = false,
    val showExitConfirmDialog: Boolean = false,
    val showPauseDialog: Boolean = false,
    val hasSavedGame: Boolean = false
)

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val store = PreferencesStore(application)
    private val sound = SoundEngine(application)
    private var isAppActive: Boolean = false

    private val _uiState = MutableStateFlow(
        LudoUiState(
            rules = store.loadRules(),
            lobbyCategory = store.loadLobbyCategory(),
            robotOpponents = store.loadRobotOpponents(),
            playersOnlyCount = store.loadPlayersOnlyCount(),
            mixedSeatCount = store.loadMixedSeatCount(),
            configuredSlots = store.loadPlayerSlots(),
            lifetimeStats = store.loadStats(),
            hasSavedGame = store.hasSavedMatch()
        )
    )
    val uiState: StateFlow<LudoUiState> = _uiState.asStateFlow()

    private var turnJob: Job? = null
    private var toastJob: Job? = null
    private var burstSeq = 0L
    private var howToPlayReturnScreen: AppScreen = AppScreen.HOME

    init {
        val rules = _uiState.value.rules
        sound.soundEnabled = rules.soundEnabled
        sound.hapticsEnabled = rules.hapticsEnabled
        sound.musicEnabled = false // started when lifecycle enters ON_RESUME
    }

    override fun onCleared() {
        sound.stopMusic()
        super.onCleared()
    }

    fun setMusicActive(active: Boolean) {
        isAppActive = active
        val wantMusic = active && _uiState.value.rules.musicEnabled
        sound.musicEnabled = wantMusic
    }

    // --- Navigation ---

    fun openRules() {
        _uiState.update { it.copy(screen = AppScreen.RULES, showPauseDialog = false) }
    }

    fun openHowToPlay() {
        val cur = _uiState.value.screen
        howToPlayReturnScreen = if (cur == AppScreen.RULES || cur == AppScreen.HOME) cur else AppScreen.HOME
        _uiState.update { it.copy(screen = AppScreen.HOW_TO_PLAY, showPauseDialog = false) }
    }

    fun closeHowToPlay() {
        val target = if (howToPlayReturnScreen == AppScreen.RULES) AppScreen.RULES else AppScreen.HOME
        _uiState.update { it.copy(screen = target) }
    }

    fun backToHome() {
        turnJob?.cancel()
        saveActiveGameNow()
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                showExitConfirmDialog = false,
                showRulesPeekDialog = false,
                showPauseDialog = false,
                burstEffect = null,
                activeMoveAnim = null
            )
        }
    }

    fun requestExitGame() {
        val gs = _uiState.value.gameState
        if (gs == null || gs.phase == TurnPhase.GAME_OVER) {
            backToHome()
        } else {
            _uiState.update { it.copy(showExitConfirmDialog = true, showPauseDialog = false) }
        }
    }

    fun dismissExitDialog() {
        _uiState.update { it.copy(showExitConfirmDialog = false) }
    }

    fun toggleRulesPeek(show: Boolean) {
        _uiState.update { it.copy(showRulesPeekDialog = show, showPauseDialog = false) }
    }

    fun togglePauseMenu(show: Boolean) {
        if (show) saveActiveGameNow()
        _uiState.update { it.copy(showPauseDialog = show) }
    }

    // --- Lobby Mode & Seat Configuration ---

    fun selectLobbyCategory(category: LobbyCategory) {
        _uiState.update { ui ->
            val updatedSlots = if (category == LobbyCategory.MIXED) {
                ensureMixedValid(ui.configuredSlots, ui.mixedSeatCount)
            } else {
                ui.configuredSlots
            }
            store.saveLobbyConfig(category, ui.robotOpponents, ui.playersOnlyCount, ui.mixedSeatCount)
            if (updatedSlots !== ui.configuredSlots) store.savePlayerSlots(updatedSlots)
            ui.copy(lobbyCategory = category, configuredSlots = updatedSlots, lobbyNotice = null)
        }
    }

    fun selectRobotOpponents(botCount: Int) {
        val safe = botCount.coerceIn(1, 3)
        _uiState.update { ui ->
            store.saveLobbyConfig(LobbyCategory.ROBOT, safe, ui.playersOnlyCount, ui.mixedSeatCount)
            ui.copy(lobbyCategory = LobbyCategory.ROBOT, robotOpponents = safe, lobbyNotice = null)
        }
    }

    fun selectPlayersOnlyCount(count: Int) {
        val safe = count.coerceIn(2, 4)
        _uiState.update { ui ->
            store.saveLobbyConfig(LobbyCategory.PLAYERS, ui.robotOpponents, safe, ui.mixedSeatCount)
            ui.copy(lobbyCategory = LobbyCategory.PLAYERS, playersOnlyCount = safe, lobbyNotice = null)
        }
    }

    fun selectMixedSeatCount(count: Int) {
        val safe = count.coerceIn(2, 4)
        _uiState.update { ui ->
            val updatedSlots = ensureMixedValid(ui.configuredSlots, safe)
            store.saveLobbyConfig(LobbyCategory.MIXED, ui.robotOpponents, ui.playersOnlyCount, safe)
            store.savePlayerSlots(updatedSlots)
            ui.copy(
                lobbyCategory = LobbyCategory.MIXED,
                mixedSeatCount = safe,
                configuredSlots = updatedSlots,
                lobbyNotice = null
            )
        }
    }

    fun toggleMixedSeatRole(color: PlayerColor) {
        val ui = _uiState.value
        val activeColors = activeColorsForCount(ui.mixedSeatCount)
        if (color !in activeColors) return

        val normalized = ensureMixedValid(ui.configuredSlots, ui.mixedSeatCount)
        val currentTarget = normalized.first { it.color == color }
        val newType = if (currentTarget.type == PlayerType.HUMAN) PlayerType.BOT else PlayerType.HUMAN
        val candidateSlots = normalized.map { slot ->
            if (slot.color == color) {
                val cleanName = when {
                    newType == PlayerType.BOT && (slot.name == "You" || slot.name.startsWith("Player")) ->
                        "Bot ${slot.color.displayName}"
                    newType == PlayerType.HUMAN && slot.name.startsWith("Bot") ->
                        if (slot.color == PlayerColor.RED) "Player 1" else slot.color.defaultName
                    else -> slot.name
                }
                slot.copy(type = newType, name = cleanName)
            } else {
                slot
            }
        }
        val activeList = candidateSlots.filter { it.color in activeColors }
        val humans = activeList.count { it.type == PlayerType.HUMAN }
        val bots = activeList.count { it.type == PlayerType.BOT }
        if (humans == 0 || bots == 0) {
            _uiState.update {
                it.copy(lobbyNotice = "At least 1 Player and 1 Robot are required.")
            }
            return
        }
        store.savePlayerSlots(candidateSlots)
        _uiState.update { it.copy(configuredSlots = candidateSlots, lobbyNotice = null) }
    }

    /**
     * Quick 4-seat team presets:
     * [sameSideHumanVsBots] = true -> Ruby+Amber (Players) vs Emerald+Sapphire (Robots)
     * [sameSideHumanVsBots] = false -> Ruby+Amber (Player+Robot) vs Emerald+Sapphire (Player+Robot)
     */
    fun applyMixedTeamCombo(sameSideHumanVsBots: Boolean) {
        val ui = _uiState.value
        val updated = ui.configuredSlots.map { slot ->
            val type = if (sameSideHumanVsBots) {
                when (slot.color) {
                    PlayerColor.RED, PlayerColor.YELLOW -> PlayerType.HUMAN
                    PlayerColor.GREEN, PlayerColor.BLUE -> PlayerType.BOT
                }
            } else {
                when (slot.color) {
                    PlayerColor.RED, PlayerColor.GREEN -> PlayerType.HUMAN
                    PlayerColor.YELLOW, PlayerColor.BLUE -> PlayerType.BOT
                }
            }
            val cleanName = when {
                type == PlayerType.BOT && !slot.name.startsWith("Bot") -> "Bot ${slot.color.displayName}"
                type == PlayerType.HUMAN && slot.name.startsWith("Bot") -> slot.color.defaultName
                else -> slot.name
            }
            slot.copy(type = type, name = cleanName)
        }
        store.saveLobbyConfig(LobbyCategory.MIXED, ui.robotOpponents, ui.playersOnlyCount, 4)
        store.savePlayerSlots(updated)
        _uiState.update {
            it.copy(
                lobbyCategory = LobbyCategory.MIXED,
                mixedSeatCount = 4,
                configuredSlots = updated,
                lobbyNotice = null
            )
        }
    }

    fun clearLobbyNotice() {
        _uiState.update { it.copy(lobbyNotice = null) }
    }

    fun updateSlotName(color: PlayerColor, newName: String) {
        val clean = newName.take(14)
        val updated = _uiState.value.configuredSlots.map {
            if (it.color == color) it.copy(name = clean) else it
        }
        saveSlots(updated)
    }

    private fun saveSlots(slots: List<PlayerSlot>) {
        store.savePlayerSlots(slots)
        _uiState.update { it.copy(configuredSlots = slots) }
    }

    private fun ensureMixedValid(slots: List<PlayerSlot>, seatCount: Int): List<PlayerSlot> {
        val activeColors = activeColorsForCount(seatCount)
        val base = slots.map { slot ->
            if (slot.color in activeColors && slot.type == PlayerType.OFF) {
                slot.copy(type = if (slot.color == PlayerColor.RED) PlayerType.HUMAN else PlayerType.BOT)
            } else {
                slot
            }
        }
        val active = base.filter { it.color in activeColors }
        val humans = active.count { it.type == PlayerType.HUMAN }
        val bots = active.count { it.type == PlayerType.BOT }
        return when {
            humans == 0 -> base.map {
                if (it.color == activeColors.first()) it.copy(type = PlayerType.HUMAN, name = if (it.name.startsWith("Bot")) "Player 1" else it.name) else it
            }
            bots == 0 -> base.map {
                if (it.color == activeColors.last()) it.copy(type = PlayerType.BOT, name = "Bot ${it.color.displayName}") else it
            }
            else -> base
        }
    }

    // --- Rules Management ---

    fun applyRulePreset(preset: RulePreset) {
        updateRules(_uiState.value.rules.applyPreset(preset))
    }

    fun updateRules(newRules: LudoRules) {
        val synced = newRules.copy(fastAnimations = newRules.gameSpeed == com.example.model.GameSpeed.FAST)
        sound.soundEnabled = synced.soundEnabled
        sound.hapticsEnabled = synced.hapticsEnabled
        sound.musicEnabled = isAppActive && synced.musicEnabled
        store.saveRules(synced)
        _uiState.update { state ->
            val liveGameState = state.gameState?.let { active ->
                // Audio, theme, speed, and convenience settings apply immediately.
                // Match rules (including tokensPerPlayer and mustKillToEnterHome) apply from the next new game.
                active.copy(
                    rules = active.rules.copy(
                        soundEnabled = synced.soundEnabled,
                        musicEnabled = synced.musicEnabled,
                        hapticsEnabled = synced.hapticsEnabled,
                        boardTheme = synced.boardTheme,
                        gameSpeed = synced.gameSpeed,
                        fastAnimations = synced.fastAnimations,
                        autoMoveSingleOption = synced.autoMoveSingleOption,
                        botDifficulty = synced.botDifficulty
                    )
                )
            }
            state.copy(
                rules = synced,
                gameState = liveGameState
            )
        }
        saveActiveGameNow()
    }

    fun toggleSound() {
        val current = _uiState.value.rules
        updateRules(current.copy(soundEnabled = !current.soundEnabled))
    }

    fun toggleMusic() {
        val current = _uiState.value.rules
        updateRules(current.copy(musicEnabled = !current.musicEnabled))
    }

    fun toggleHaptics() {
        val current = _uiState.value.rules
        updateRules(current.copy(hapticsEnabled = !current.hapticsEnabled))
    }

    // --- Match Lifecycle ---

    fun startNewMatch() {
        turnJob?.cancel()
        val ui = _uiState.value
        val activeSlots = resolveActiveSlots(ui)
        val game = LudoEngine.createNewGame(activeSlots, ui.rules)
        val initialCount = ui.rules.diceCount.coerceIn(1, 2)
        val initialMap = activeSlots.associate { it.color to List(initialCount) { 6 } }
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameState = game,
                displayDiceFace = 6,
                displayDiceFaces = List(initialCount) { 6 },
                lastDiceByColor = initialMap,
                isDiceRolling = false,
                activeMoveAnim = null,
                burstEffect = null,
                showExitConfirmDialog = false,
                showRulesPeekDialog = false,
                showPauseDialog = false,
                lobbyNotice = null
            )
        }
        saveActiveGameNow()
        maybeScheduleBotTurn()
    }

    fun saveActiveGameNow() {
        val ui = _uiState.value
        val gs = ui.gameState ?: return
        if (gs.phase == TurnPhase.GAME_OVER) {
            store.clearSavedMatch()
            if (ui.hasSavedGame) {
                _uiState.update { it.copy(hasSavedGame = false) }
            }
            return
        }
        store.saveMatch(SavedLudoMatch(gameState = gs, lastDiceByColor = ui.lastDiceByColor))
        if (!ui.hasSavedGame) {
            _uiState.update { it.copy(hasSavedGame = true) }
        }
    }

    fun resumeSavedGame() {
        turnJob?.cancel()
        val saved = store.loadSavedMatch()
        if (saved == null) {
            _uiState.update { it.copy(hasSavedGame = false) }
            return
        }
        val gs = saved.gameState
        val diceFaces = when {
            gs.dicePool.isNotEmpty() -> gs.dicePool
            else -> saved.lastDiceByColor[gs.activeColor] ?: List(gs.rules.diceCount.coerceIn(1, 2)) { gs.diceValue }
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameState = gs,
                displayDiceFace = gs.diceValue,
                displayDiceFaces = diceFaces,
                lastDiceByColor = saved.lastDiceByColor,
                isDiceRolling = false,
                activeMoveAnim = null,
                burstEffect = null,
                surpriseEffect = null,
                showExitConfirmDialog = false,
                showRulesPeekDialog = false,
                showPauseDialog = false,
                hasSavedGame = true
            )
        }
        when {
            gs.phase == TurnPhase.WAITING_ROLL -> maybeScheduleNextTurn()
            gs.phase == TurnPhase.SELECTING_MOVE &&
                gs.activePlayer.type == PlayerType.BOT &&
                gs.pendingFreezeCaster == null &&
                gs.pendingSwapPawnId == null &&
                gs.validMoves.isNotEmpty() -> {
                turnJob = viewModelScope.launch {
                    delay(gs.rules.gameSpeed.botDelayMs)
                    val best = LudoBot.chooseBestDieAndMove(gs)
                    if (best != null) {
                        executeMove(best.second, best.first)
                    } else {
                        executeMove(LudoBot.chooseMove(gs, gs.validMoves), gs.selectedDieIndex)
                    }
                }
            }
        }
    }

    companion object {
        fun activeColorsForCount(count: Int): List<PlayerColor> = when (count) {
            2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
            3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
            else -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
        }

        fun resolveActiveSlots(ui: LudoUiState): List<PlayerSlot> {
            val byColor = ui.configuredSlots.associateBy { it.color }
            fun humanName(color: PlayerColor, fallback: String): String {
                val raw = byColor[color]?.name.orEmpty()
                return if (raw.isBlank() || raw.startsWith("Bot")) fallback else raw
            }
            fun botName(color: PlayerColor): String {
                val raw = byColor[color]?.name.orEmpty()
                return if (raw.startsWith("Bot") && raw.isNotBlank()) raw else "Bot ${color.displayName}"
            }

            return when (ui.lobbyCategory) {
                LobbyCategory.ROBOT -> {
                    val colors = activeColorsForCount(ui.robotOpponents + 1)
                    colors.mapIndexed { idx, color ->
                        if (idx == 0) PlayerSlot(color, PlayerType.HUMAN, humanName(color, "You"))
                        else PlayerSlot(color, PlayerType.BOT, botName(color))
                    }
                }
                LobbyCategory.PLAYERS -> {
                    val colors = activeColorsForCount(ui.playersOnlyCount)
                    colors.mapIndexed { idx, color ->
                        PlayerSlot(color, PlayerType.HUMAN, humanName(color, "Player ${idx + 1}"))
                    }
                }
                LobbyCategory.MIXED -> {
                    val colors = activeColorsForCount(ui.mixedSeatCount)
                    val list = colors.map { color ->
                        val raw = byColor[color]
                        val type = if (raw?.type == PlayerType.BOT) PlayerType.BOT else PlayerType.HUMAN
                        val name = if (type == PlayerType.BOT) botName(color) else humanName(color, color.defaultName)
                        PlayerSlot(color, type, name)
                    }.toMutableList()
                    if (list.none { it.type == PlayerType.HUMAN }) {
                        list[0] = list[0].copy(type = PlayerType.HUMAN, name = "Player 1")
                    }
                    if (list.none { it.type == PlayerType.BOT }) {
                        val lastIdx = list.lastIndex
                        list[lastIdx] = list[lastIdx].copy(type = PlayerType.BOT, name = "Bot ${list[lastIdx].color.displayName}")
                    }
                    list
                }
            }
        }
    }

    // --- Gameplay Controls ---

    fun togglePairMode() {
        _uiState.update { ui ->
            val gs = ui.gameState ?: return@update ui
            if (gs.phase != TurnPhase.SELECTING_MOVE) return@update ui
            val hasPair = gs.validMoves.any { it.isPairMove }
            if (!hasPair) return@update ui
            ui.copy(gameState = gs.copy(preferPairMove = !gs.preferPairMove))
        }
        saveActiveGameNow()
    }

    fun onDiceClicked() {
        val ui = _uiState.value
        val gs = ui.gameState ?: return
        if (gs.phase != TurnPhase.WAITING_ROLL || gs.activePlayer.type != PlayerType.HUMAN) return
        performDiceRoll()
    }

    fun onDieSelected(poolIndex: Int) {
        val ui = _uiState.value
        val gs = ui.gameState ?: return
        if (gs.phase != TurnPhase.SELECTING_MOVE || gs.activePlayer.type != PlayerType.HUMAN) return
        if (poolIndex !in gs.remainingDieIndices || poolIndex == gs.selectedDieIndex) return

        val chosenValue = gs.dicePool[poolIndex]
        val moves = LudoEngine.getLegalMoves(gs, chosenValue)
        if (moves.isEmpty()) {
            val otherVal = gs.remainingDieIndices
                .firstOrNull { it != poolIndex }
                ?.let { gs.dicePool[it] }
            val msg = if (otherVal != null) {
                "No move for $chosenValue right now — play $otherVal first!"
            } else {
                "No valid move for $chosenValue right now"
            }
            showToast(msg)
            return
        }
        val hasSingle = moves.any { !it.isPairMove }
        val baseSelected = gs.copy(
            diceValue = chosenValue,
            selectedDieIndex = poolIndex,
            validMoves = moves,
            preferPairMove = !hasSingle
        )
        _uiState.update {
            it.copy(gameState = baseSelected.copy(statusMessage = buildSelectionHint(baseSelected, moves)))
        }
        saveActiveGameNow()
    }

    fun onPawnTapped(pawnId: String) {
        val ui = _uiState.value
        val gs = ui.gameState ?: return
        if (gs.phase != TurnPhase.SELECTING_MOVE || gs.activePlayer.type != PlayerType.HUMAN) return

        val tappedPawn = gs.pawns.firstOrNull { it.id == pawnId } ?: return
        if (tappedPawn.color != gs.controlledColor) return

        // Match either exact pawnId or another pawn sharing the exact same tile
        val candidates = gs.validMoves.filter { move ->
            val mover = gs.pawns.firstOrNull { it.id == move.primaryPawnId } ?: return@filter false
            move.pawnIds.contains(pawnId) || (
                mover.zone == tappedPawn.zone &&
                    ((mover.zone == com.example.model.PawnZone.TRACK && mover.trackIndex == tappedPawn.trackIndex) ||
                        (mover.zone == com.example.model.PawnZone.HOME_COLUMN && mover.homeStep == tappedPawn.homeStep) ||
                        mover.zone == com.example.model.PawnZone.YARD && tappedPawn.zone == com.example.model.PawnZone.YARD)
                )
        }

        if (candidates.isEmpty()) {
            // Friendly contextual explanation when a rule blocks a move
            if (gs.rules.mustKillToEnterHome && !gs.hasKilled(gs.controlledColor) &&
                LudoEngine.hasAnyEnemyDoubleOnBoard(gs, gs.controlledColor)
            ) {
                showToast("Capture an opponent token first to unlock Home!")
            } else if (!gs.rules.canJumpOverDouble && LudoEngine.hasAnyEnemyDoubleOnBoard(gs, gs.controlledColor)) {
                showToast("Blocked by opponent's Double Token!")
            }
            return
        }

        val chosen = if (gs.preferPairMove) {
            candidates.firstOrNull { it.isPairMove } ?: candidates.first()
        } else {
            candidates.firstOrNull { !it.isPairMove } ?: candidates.first()
        }
        executeMove(chosen)
    }

    private fun performDiceRoll() {
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            val gsStart = _uiState.value.gameState ?: return@launch
            val rules = gsStart.rules
            val speed = rules.gameSpeed
            val fast = speed == com.example.model.GameSpeed.FAST

            val numDice = rules.diceCount.coerceIn(1, 2)
            _uiState.update {
                it.copy(
                    isDiceRolling = true,
                    gameState = gsStart.copy(phase = TurnPhase.ROLLING)
                )
            }
            sound.playDiceRoll()

            val tumbleSteps = when (speed) {
                com.example.model.GameSpeed.SLOW -> 9
                com.example.model.GameSpeed.NORMAL -> 8
                com.example.model.GameSpeed.FAST -> 5
            }
            val stepMs = speed.tumbleMs
            repeat(tumbleSteps) { idx ->
                val fakeRoll = List(numDice) { Random.nextInt(1, 7) }
                _uiState.update {
                    it.copy(
                        displayDiceFace = fakeRoll.first(),
                        displayDiceFaces = fakeRoll
                    )
                }
                // Natural deceleration curve: fast early tumble, easing gently before landing
                val ratio = if (tumbleSteps <= 1) 1f else idx.toFloat() / (tumbleSteps - 1)
                val easedDelay = (stepMs * (0.68f + ratio * ratio * 0.92f)).toLong().coerceAtLeast(24L)
                delay(easedDelay)
            }

            // Fair random dice roll (1 or 2 dice)
            val rolledPool = List(numDice) { Random.nextInt(1, 7) }
            val isAllSixes = rolledPool.all { it == 6 }
            val sixCountThisRoll = rolledPool.count { it == 6 }

            val afterRollState = _uiState.value.gameState ?: return@launch
            val activeColor = afterRollState.activeColor
            val curStats = afterRollState.stats[activeColor] ?: com.example.model.PlayerStats(activeColor)
            val newConsecSixes = if (isAllSixes) afterRollState.consecutiveSixes + 1 else 0
            val updatedStats = afterRollState.stats.toMutableMap().apply {
                put(
                    activeColor,
                    curStats.copy(
                        turnsTaken = curStats.turnsTaken + 1,
                        sixesRolled = curStats.sixesRolled + sixCountThisRoll
                    )
                )
            }

            // Check 3 consecutive 6s (or triple double-6s in 2-dice mode)
            if (isAllSixes && newConsecSixes >= 3 && rules.threeSixesPenalty != ThreeSixesPenalty.NO_PENALTY) {
                _uiState.update { ui ->
                    ui.copy(
                        displayDiceFace = rolledPool.first(),
                        displayDiceFaces = rolledPool,
                        lastDiceByColor = ui.lastDiceByColor + (activeColor to rolledPool),
                        isDiceRolling = false,
                        gameState = afterRollState.copy(
                            diceValue = rolledPool.first(),
                            dicePool = rolledPool,
                            consecutiveSixes = newConsecSixes,
                            stats = updatedStats
                        )
                    )
                }
                showToast(if (numDice == 2) "Three double 6s in a row!" else "Three 6s in a row!")
                delay(if (fast) 480L else 850L)
                val nextState = when (rules.threeSixesPenalty) {
                    ThreeSixesPenalty.SEND_LAST_HOME -> LudoEngine.sendLastMovedBackAndAdvance(
                        afterRollState.copy(stats = updatedStats)
                    )
                    else -> LudoEngine.advanceTurn(
                        afterRollState.copy(stats = updatedStats),
                        "Three 6s! ${afterRollState.activePlayer.name}'s turn skipped"
                    )
                }
                _uiState.update { it.copy(gameState = nextState) }
                saveActiveGameNow()
                maybeScheduleBotTurn()
                return@launch
            }

            val bonusFromRoll = if (numDice == 2) {
                isAllSixes
            } else {
                rolledPool.any { it == 6 }
            }
            val withDice = afterRollState.copy(
                diceValue = rolledPool.first(),
                dicePool = rolledPool,
                selectedDieIndex = 0,
                usedDiceIndices = emptySet(),
                skippedDiceIndices = emptySet(),
                bonusRollPending = bonusFromRoll,
                consecutiveSixes = newConsecSixes,
                stats = updatedStats
            )

            // Pick first die index that has legal moves
            var chosenIdx = -1
            var legalMoves: List<GameMove> = emptyList()
            for (idx in rolledPool.indices) {
                val cand = LudoEngine.getLegalMoves(withDice, rolledPool[idx])
                if (cand.isNotEmpty()) {
                    chosenIdx = idx
                    legalMoves = cand
                    break
                }
            }

            if (chosenIdx < 0) {
                val blockedHint = if (!rules.canJumpOverDouble && LudoEngine.hasAnyEnemyDoubleOnBoard(withDice, activeColor)) {
                    "No moves — Double Token blocked!"
                } else {
                    "No valid move for ${withDice.activePlayer.name}"
                }
                _uiState.update { ui ->
                    ui.copy(
                        displayDiceFace = rolledPool.first(),
                        displayDiceFaces = rolledPool,
                        lastDiceByColor = ui.lastDiceByColor + (activeColor to rolledPool),
                        isDiceRolling = false,
                        gameState = withDice.copy(statusMessage = blockedHint)
                    )
                }
                delay(if (fast) 460L else 820L)
                val next = if (bonusFromRoll) {
                    withDice.copy(
                        dicePool = emptyList(),
                        usedDiceIndices = emptySet(),
                        skippedDiceIndices = emptySet(),
                        bonusRollPending = false,
                        phase = TurnPhase.WAITING_ROLL,
                        validMoves = emptyList(),
                        statusMessage = "${withDice.activePlayer.name} gets a bonus roll!"
                    )
                } else {
                    LudoEngine.advanceTurn(withDice)
                }
                _uiState.update { it.copy(gameState = next) }
                saveActiveGameNow()
                maybeScheduleBotTurn()
                return@launch
            }

            val hasSingle = legalMoves.any { !it.isPairMove }
            val selectState = withDice.copy(
                diceValue = rolledPool[chosenIdx],
                selectedDieIndex = chosenIdx,
                phase = TurnPhase.SELECTING_MOVE,
                validMoves = legalMoves,
                preferPairMove = !hasSingle,
                statusMessage = buildSelectionHint(withDice.copy(selectedDieIndex = chosenIdx), legalMoves)
            )
            _uiState.update { ui ->
                ui.copy(
                    displayDiceFace = rolledPool[chosenIdx],
                    displayDiceFaces = rolledPool,
                    lastDiceByColor = ui.lastDiceByColor + (activeColor to rolledPool),
                    isDiceRolling = false,
                    gameState = selectState
                )
            }
            saveActiveGameNow()

            if (selectState.activePlayer.type == PlayerType.BOT) {
                delay(if (fast) 280L else 540L)
                val best = LudoBot.chooseBestDieAndMove(selectState)
                if (best != null) {
                    val prepared = selectState.copy(
                        selectedDieIndex = best.first,
                        diceValue = selectState.dicePool[best.first]
                    )
                    _uiState.update { it.copy(gameState = prepared) }
                    executeMove(best.second, best.first)
                } else {
                    executeMove(LudoBot.chooseMove(selectState, legalMoves), chosenIdx)
                }
                return@launch
            }

            // Auto-move only when a single die remains (in 2-dice mode, let player freely choose die order!)
            val distinctDestinations = legalMoves.map {
                Triple(it.destinationZone, it.destinationTrackIndex, it.destinationHomeStep)
            }.distinct()
            if (rules.autoMoveSingleOption && rolledPool.size == 1 && (legalMoves.size == 1 || distinctDestinations.size == 1)) {
                delay(if (fast) 200L else 380L)
                val onlyMove = legalMoves.firstOrNull { !it.isPairMove } ?: legalMoves.first()
                executeMove(onlyMove, chosenIdx)
            }
        }
    }

    private fun buildSelectionHint(state: GameState, moves: List<GameMove>): String {
        val hasPair = moves.any { it.isPairMove }
        val hasKill = moves.any { it.capturesPawnIds.isNotEmpty() }
        val remaining = state.remainingDieIndices
        val orderHint = LudoEngine.analyzeTwoDiceOrder(state)
        val actorLabel = if (state.activeColor != state.controlledColor) {
            val mateName = state.players.firstOrNull { it.color == state.controlledColor }?.name ?: state.controlledColor.displayName
            "${state.activePlayer.name} (for $mateName)"
        } else {
            state.activePlayer.name
        }
        return when {
            orderHint != null -> orderHint.message
            remaining.size == 2 -> {
                val v0 = state.dicePool[remaining[0]]
                val v1 = state.dicePool[remaining[1]]
                "$actorLabel: Pick die ($v0 or $v1) & tap token"
            }
            hasKill -> "$actorLabel: Capture available! Tap glowing token"
            hasPair -> "$actorLabel: Tap token or toggle Pair ×2"
            remaining.size == 1 && state.usedDiceIndices.isNotEmpty() -> {
                val v = state.dicePool[remaining.first()]
                "$actorLabel: Play remaining $v"
            }
            else -> "$actorLabel: Select a glowing token"
        }
    }

    private fun executeMove(
        move: GameMove,
        spentDieIndex: Int = _uiState.value.gameState?.selectedDieIndex ?: 0
    ) {
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            val startState = _uiState.value.gameState ?: return@launch
            val rules = startState.rules
            val speed = rules.gameSpeed
            val fast = speed == com.example.model.GameSpeed.FAST
            val movingColor = startState.controlledColor
            val movingIds = move.pawnIds.toSet()

            // Emit ONE path animation object — RealisticLudoBoard animates smoothly at 60/120fps via Animatable
            val samplePawn = startState.pawns.first { it.id == move.primaryPawnId }
            val startPos = BoardGeometry.pawnCenter(samplePawn, startState.targetTokenCount)
            val waypoints = buildList {
                add(startPos)
                move.pathCells.forEach { cell ->
                    add((cell.col + 0.5f) to (cell.row + 0.5f))
                }
            }
            val hopDurationMs = speed.stepMs
            val animId = ++burstSeq

            _uiState.update {
                it.copy(
                    gameState = startState.copy(phase = TurnPhase.ANIMATING_MOVE, validMoves = emptyList()),
                    activeMoveAnim = ActiveMoveAnim(
                        id = animId,
                        pawnIds = movingIds,
                        waypoints = waypoints,
                        color = movingColor,
                        stepDurationMs = hopDurationMs
                    )
                )
            }

            // Pace step sound effects without triggering UI recompositions
            for (step in move.pathCells.indices) {
                sound.playPawnStep()
                delay(hopDurationMs)
            }

            // Apply final state via engine (passing exact die index spent)
            val outcome = LudoEngine.applyMove(startState, move, spentDieIndex)
            var currentState = outcome.state
            _uiState.update {
                it.copy(
                    activeMoveAnim = null,
                    displayDiceFace = currentState.diceValue,
                    gameState = currentState
                )
            }
            saveActiveGameNow()

            // Celebrate captures, unlocks, reaching home, and winning!
            val landingCell = move.pathCells.lastOrNull()
            when {
                currentState.phase == TurnPhase.GAME_OVER -> {
                    sound.playVictoryFanfare()
                    val winTeam = currentState.winningTeam
                    val winnerIsHuman = if (winTeam != null) {
                        currentState.players.any { currentState.teamOf(it.color) == winTeam && it.type == PlayerType.HUMAN }
                    } else {
                        val winnerColor = currentState.finishOrder.first()
                        currentState.players.first { it.color == winnerColor }.type == PlayerType.HUMAN
                    }
                    val totalKills = currentState.stats.values.sumOf { it.kills }
                    val updatedLifetime = store.recordMatchResult(winnerIsHuman, totalKills)
                    _uiState.update { it.copy(lifetimeStats = updatedLifetime) }
                    val burstColor = currentState.finishOrder.firstOrNull() ?: movingColor
                    if (landingCell != null) emitBurst(landingCell, burstColor, isVictory = true)
                }
                outcome.unlockedHomeNow -> {
                    sound.playHomeUnlock()
                    if (landingCell != null) emitBurst(landingCell, movingColor, isVictory = true)
                    showToast("HOME UNLOCKED! First capture made!")
                    delay(120L)
                }
                outcome.capturedCount > 0 -> {
                    sound.playCapture()
                    if (landingCell != null) emitBurst(landingCell, movingColor, isVictory = false)
                    showToast(
                        if (outcome.capturedCount >= 2) "Double Token Smashed!" else "Captured!"
                    )
                    delay(110L)
                }
                outcome.reachedHome -> {
                    sound.playReachedHome()
                    if (landingCell != null) emitBurst(landingCell, movingColor, isVictory = true)
                    showToast(if (outcome.playerWonNow) "${startState.activePlayer.name} Finished!" else "Safe Home!")
                    delay(90L)
                }
                outcome.skippedDieValues.isNotEmpty() -> {
                    showToast("No move for ${outcome.skippedDieValues.joinToString(", ")} — skipped!")
                }
            }

            // Crazy Mode surprise activation (only when crazyModeEnabled is On & landed on outer track surprise!)
            val surprise = outcome.triggeredSurprise
            val surpriseIdx = outcome.triggeredTrackIndex
            if (surprise != null && surpriseIdx != null && currentState.phase != TurnPhase.GAME_OVER) {
                playSurpriseSound(surprise)
                val sCell = BoardGeometry.OUTER_TRACK[surpriseIdx]
                emitSurpriseEffect(sCell, surprise)
                val res = LudoEngine.applySurprise(
                    state = currentState,
                    movingPawnIds = movingIds,
                    surprise = surprise,
                    triggeredTrackIndex = surpriseIdx,
                    actorColor = startState.activeColor,
                    wasTurnAlreadyAdvanced = currentState.currentTurnIndex != startState.currentTurnIndex,
                    previousTurnIndex = startState.currentTurnIndex,
                    hasRemainingDieMove = outcome.hasRemainingDieMove
                )
                if (res.message.isNotBlank()) showToast(res.message)

                // Secondary smooth hop animation for Rocket (+5) or Bomb (-4)
                if (res.extraWaypoints.isNotEmpty()) {
                    val secStart = BoardGeometry.OUTER_TRACK[surpriseIdx]
                    val secPts = buildList {
                        add((secStart.col + 0.5f) to (secStart.row + 0.5f))
                        res.extraWaypoints.forEach { c -> add((c.col + 0.5f) to (c.row + 0.5f)) }
                    }
                    val secStepMs = (if (fast) 56L else 85L)
                    val secId = ++burstSeq
                    _uiState.update {
                        it.copy(
                            gameState = currentState.copy(phase = TurnPhase.ANIMATING_MOVE, validMoves = emptyList()),
                            activeMoveAnim = ActiveMoveAnim(
                                id = secId,
                                pawnIds = res.movedPawnIds,
                                waypoints = secPts,
                                color = movingColor,
                                stepDurationMs = secStepMs
                            )
                        )
                    }
                    delay((res.extraWaypoints.size * secStepMs) + 40L)
                    currentState = res.state
                    _uiState.update { it.copy(activeMoveAnim = null, gameState = currentState) }
                    if (res.capturedBySurprise > 0) {
                        sound.playCapture()
                        res.extraWaypoints.lastOrNull()?.let { emitBurst(it, movingColor, isVictory = false) }
                        showToast("Rocket Capture!")
                    }
                } else {
                    delay(if (fast) 240L else 420L)
                    currentState = res.state
                    _uiState.update { it.copy(gameState = currentState) }
                }

                // Handle Freeze picker (auto-pick for Robot, dialog for Human)
                if (res.needsFreezePicker) {
                    if (startState.activePlayer.type == PlayerType.BOT) {
                        val pick = LudoBot.chooseFreezeTarget(currentState, startState.activeColor)
                        if (pick != null) {
                            currentState = LudoEngine.applyFreezeChoice(currentState, pick)
                            val vName = currentState.players.firstOrNull { it.color == pick }?.name ?: pick.displayName
                            _uiState.update { it.copy(gameState = currentState) }
                            showToast("${startState.activePlayer.name} froze $vName!")
                            delay(if (fast) 180L else 320L)
                        }
                    } else {
                        return@launch // Wait for human to pick opponent in dialog
                    }
                }

                // Handle Swap picker (auto-pick for Robot, dialog for Human)
                if (res.needsSwapPicker) {
                    val myPawnId = currentState.pendingSwapPawnId
                    val myPawn = currentState.pawns.firstOrNull { it.id == myPawnId }
                    if (startState.activePlayer.type == PlayerType.BOT && myPawn != null) {
                        val pick = LudoBot.chooseSwapTarget(currentState, myPawn)
                        if (pick != null) {
                            val (swappedState, msg) = LudoEngine.applySwapChoice(currentState, myPawn.id, pick.id)
                            currentState = swappedState
                            _uiState.update { it.copy(gameState = currentState) }
                            showToast(msg)
                            delay(if (fast) 180L else 320L)
                        }
                    } else {
                        return@launch // Wait for human to pick opponent token in dialog
                    }
                }
            }

            saveActiveGameNow()
            continueAfterMoveResolution(currentState, outcome.hasRemainingDieMove, rules, fast)
        }
    }

    private fun playSurpriseSound(type: SurpriseType) {
        when (type) {
            SurpriseType.ROCKET -> sound.playRocket()
            SurpriseType.SHIELD -> sound.playShield()
            SurpriseType.BOMB -> sound.playBomb()
            SurpriseType.FREEZE -> sound.playFreeze()
            SurpriseType.SWAP -> sound.playSwap()
            SurpriseType.LUCKY_DICE -> sound.playLuckyDice()
        }
    }

    private fun emitSurpriseEffect(cell: BoardCell, type: SurpriseType) {
        val id = ++burstSeq
        _uiState.update { it.copy(surpriseEffect = SurpriseEffect(id, type, cell)) }
        viewModelScope.launch {
            delay(880L)
            _uiState.update { ui ->
                if (ui.surpriseEffect?.id == id) ui.copy(surpriseEffect = null) else ui
            }
        }
    }

    fun confirmFreezeTarget(targetColor: PlayerColor) {
        val gs = _uiState.value.gameState ?: return
        if (gs.pendingFreezeCaster == null) return
        sound.playFreeze()
        val updated = LudoEngine.applyFreezeChoice(gs, targetColor)
        val vName = updated.players.firstOrNull { it.color == targetColor }?.name ?: targetColor.displayName
        _uiState.update { it.copy(gameState = updated) }
        saveActiveGameNow()
        showToast("$vName is frozen for 1 turn!")
        val fast = updated.rules.gameSpeed == com.example.model.GameSpeed.FAST
        val hasRem = updated.phase == TurnPhase.SELECTING_MOVE && updated.remainingDieIndices.isNotEmpty()
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            delay(if (fast) 160L else 280L)
            continueAfterMoveResolution(updated, hasRem, updated.rules, fast)
        }
    }

    fun confirmSwapTarget(targetPawnId: String) {
        val gs = _uiState.value.gameState ?: return
        val myPawnId = gs.pendingSwapPawnId ?: return
        sound.playSwap()
        val (updated, msg) = LudoEngine.applySwapChoice(gs, myPawnId, targetPawnId)
        val target = gs.pawns.firstOrNull { it.id == targetPawnId }
        if (target != null && target.zone == com.example.model.PawnZone.TRACK) {
            emitSurpriseEffect(BoardGeometry.OUTER_TRACK[target.trackIndex], SurpriseType.SWAP)
        }
        _uiState.update { it.copy(gameState = updated) }
        saveActiveGameNow()
        if (msg.isNotBlank()) showToast(msg)
        val fast = updated.rules.gameSpeed == com.example.model.GameSpeed.FAST
        val hasRem = updated.phase == TurnPhase.SELECTING_MOVE && updated.remainingDieIndices.isNotEmpty()
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            delay(if (fast) 160L else 280L)
            continueAfterMoveResolution(updated, hasRem, updated.rules, fast)
        }
    }

    private suspend fun continueAfterMoveResolution(
        remState: GameState,
        hasRemainingDieMove: Boolean,
        rules: LudoRules,
        fast: Boolean
    ) {
        if (remState.phase == TurnPhase.GAME_OVER) return
        if (hasRemainingDieMove && remState.validMoves.isNotEmpty()) {
            delay(if (fast) 220L else 420L)
            if (remState.activePlayer.type == PlayerType.BOT) {
                val best = LudoBot.chooseBestDieAndMove(remState)
                if (best != null) {
                    executeMove(best.second, best.first)
                } else {
                    executeMove(LudoBot.chooseMove(remState, remState.validMoves), remState.selectedDieIndex)
                }
                return
            }
            val distinctDest = remState.validMoves.map {
                Triple(it.destinationZone, it.destinationTrackIndex, it.destinationHomeStep)
            }.distinct()
            if (rules.autoMoveSingleOption && (remState.validMoves.size == 1 || distinctDest.size == 1)) {
                val only = remState.validMoves.firstOrNull { !it.isPairMove } ?: remState.validMoves.first()
                executeMove(only, remState.selectedDieIndex)
            }
            return
        }

        delay(if (fast) 160L else 280L)
        maybeScheduleNextTurn()
    }

    private fun maybeScheduleNextTurn() {
        val gs = _uiState.value.gameState ?: return
        if (gs.phase != TurnPhase.WAITING_ROLL) return
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            // Skip any frozen player automatically with chilly effect + sound
            var current = gs
            var safety = 0
            while (current.phase == TurnPhase.WAITING_ROLL && safety < 4) {
                val (afterFreeze, skippedColor) = LudoEngine.consumeFreezeIfActive(current)
                if (skippedColor == null) break
                safety++
                val skippedName = current.players.firstOrNull { it.color == skippedColor }?.name ?: skippedColor.displayName
                sound.playFreeze()
                emitSurpriseEffect(BoardGeometry.OUTER_TRACK[skippedColor.startTrackIndex], SurpriseType.FREEZE)
                _uiState.update { it.copy(gameState = afterFreeze) }
                saveActiveGameNow()
                showToast("$skippedName is frozen — skipped!")
                current = afterFreeze
                delay(if (current.rules.gameSpeed == com.example.model.GameSpeed.FAST) 360L else 620L)
            }
            if (current.activePlayer.type == PlayerType.BOT && current.phase == TurnPhase.WAITING_ROLL) {
                delay(current.rules.gameSpeed.botDelayMs)
                performDiceRoll()
            }
        }
    }

    private fun maybeScheduleBotTurn() {
        maybeScheduleNextTurn()
    }

    private fun emitBurst(cell: BoardCell, color: PlayerColor, isVictory: Boolean) {
        val id = ++burstSeq
        _uiState.update { it.copy(burstEffect = BurstEffect(id, cell, color, isVictory)) }
        viewModelScope.launch {
            delay(650L)
            _uiState.update { ui ->
                if (ui.burstEffect?.id == id) ui.copy(burstEffect = null) else ui
            }
        }
    }

    private fun showToast(text: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastBanner = text) }
        toastJob = viewModelScope.launch {
            delay(2100L)
            _uiState.update { ui ->
                if (ui.toastBanner == text) ui.copy(toastBanner = null) else ui
            }
        }
    }
}
