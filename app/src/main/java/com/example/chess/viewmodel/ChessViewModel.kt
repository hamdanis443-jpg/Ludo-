package com.example.chess.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.chess.data.ChessLessons
import com.example.chess.engine.ChessAI
import com.example.chess.engine.ChessEngine
import com.example.chess.engine.ChessReviewer
import com.example.chess.model.ChessGameStatus
import com.example.chess.model.ChessLesson
import com.example.chess.model.ChessMode
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessReviewSummary
import com.example.chess.model.ChessState
import com.example.chess.model.ChessTheme
import com.example.chess.model.ChessTimerPreset
import com.example.chess.model.LessonStep
import com.example.chess.model.MoveRecord
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.model.PlayerColorChoice
import com.example.chess.model.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

enum class ChessScreen {
    LOBBY,
    GAME,
    REVIEW,
    LEARN
}

data class ChessUiState(
    val screen: ChessScreen = ChessScreen.LOBBY,
    val mode: ChessMode = ChessMode.PVE,
    val robotLevel: Int = 3,
    val timerPreset: ChessTimerPreset = ChessTimerPreset.NONE,
    val colorChoice: PlayerColorChoice = PlayerColorChoice.WHITE,
    val theme: ChessTheme = ChessTheme.ROYAL_BLUE,
    val humanColor: PieceColor = PieceColor.WHITE,
    val flipped: Boolean = false,
    val paused: Boolean = false,
    val gameState: ChessState = ChessEngine().getState(),
    val statusOverride: ChessGameStatus? = null,
    val capturedByWhite: List<PieceType> = emptyList(),
    val capturedByBlack: List<PieceType> = emptyList(),
    val materialAdvantage: Int = 0,
    val selectedSquare: Square? = null,
    val legalMovesForSelection: List<ChessMove> = emptyList(),
    val hintMove: ChessMove? = null,
    val isHintLoading: Boolean = false,
    val pendingPromotion: Pair<Square, Square>? = null,
    val isBotThinking: Boolean = false,
    val whiteTimeMs: Long? = null,
    val blackTimeMs: Long? = null,
    // Game Review
    val isReviewLoading: Boolean = false,
    val reviewSummary: ChessReviewSummary? = null,
    val selectedReviewPly: Int = 0,
    // Learn Chess
    val selectedLesson: ChessLesson? = null,
    val lessonStepIndex: Int = 0,
    val lessonState: ChessState = ChessEngine().getState(),
    val lessonSelectedSquare: Square? = null,
    val lessonLegalMoves: List<ChessMove> = emptyList(),
    val lessonPendingPromotion: Pair<Square, Square>? = null,
    val lessonFeedback: String? = null,
    val lessonSolved: Boolean = false,
    val lessonShowHintArrow: Boolean = false,
    val lessonWrongAttempt: Boolean = false,
    val completedLessonIds: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val hasSavedGame: Boolean = false
) {
    val effectiveStatus: ChessGameStatus get() = statusOverride ?: gameState.status
    val currentLessonStep: LessonStep?
        get() = selectedLesson?.steps?.getOrNull(lessonStepIndex)
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("royal_chess_prefs", Context.MODE_PRIVATE)
    private val soundEngine = SoundEngine(application).apply { musicEnabled = false }
    private val engine = ChessEngine()
    private val lessonEngine = ChessEngine()
    private val ai = ChessAI()
    private val reviewer = ChessReviewer(ai)

    private var botJob: Job? = null
    private var timerJob: Job? = null
    private var reviewJob: Job? = null
    private var hintJob: Job? = null

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private fun loadInitialState(): ChessUiState {
        val savedLevel = prefs.getInt("robotLevel", 3).coerceIn(1, 7)
        val savedTimer = runCatching {
            ChessTimerPreset.valueOf(prefs.getString("timerPreset", ChessTimerPreset.NONE.name) ?: ChessTimerPreset.NONE.name)
        }.getOrDefault(ChessTimerPreset.NONE)
        val savedTheme = runCatching {
            ChessTheme.valueOf(prefs.getString("theme", ChessTheme.ROYAL_BLUE.name) ?: ChessTheme.ROYAL_BLUE.name)
        }.getOrDefault(ChessTheme.ROYAL_BLUE)
        val savedColor = runCatching {
            PlayerColorChoice.valueOf(prefs.getString("colorChoice", PlayerColorChoice.WHITE.name) ?: PlayerColorChoice.WHITE.name)
        }.getOrDefault(PlayerColorChoice.WHITE)
        val completed = prefs.getStringSet("completedLessons", emptySet())?.toSet() ?: emptySet()
        val soundOn = prefs.getBoolean("chessSoundEnabled", true)
        soundEngine.soundEnabled = soundOn
        soundEngine.hapticsEnabled = soundOn

        val hasSaved = !prefs.getString(KEY_SAVED_MATCH, null).isNullOrBlank()
        return ChessUiState(
            robotLevel = savedLevel,
            timerPreset = savedTimer,
            theme = savedTheme,
            colorChoice = savedColor,
            completedLessonIds = completed,
            soundEnabled = soundOn,
            hasSavedGame = hasSaved,
            gameState = engine.getState()
        )
    }

    fun syncSoundEnabled(enabled: Boolean) {
        soundEngine.soundEnabled = enabled
        soundEngine.hapticsEnabled = enabled
        prefs.edit().putBoolean("chessSoundEnabled", enabled).apply()
        _uiState.update { it.copy(soundEnabled = enabled) }
    }

    fun toggleSound() {
        syncSoundEnabled(!_uiState.value.soundEnabled)
    }

    fun selectMode(mode: ChessMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun selectRobotLevel(level: Int) {
        val clamped = level.coerceIn(1, 7)
        prefs.edit().putInt("robotLevel", clamped).apply()
        _uiState.update { it.copy(robotLevel = clamped) }
    }

    fun selectTimerPreset(preset: ChessTimerPreset) {
        prefs.edit().putString("timerPreset", preset.name).apply()
        _uiState.update { it.copy(timerPreset = preset) }
    }

    fun selectColorChoice(choice: PlayerColorChoice) {
        prefs.edit().putString("colorChoice", choice.name).apply()
        _uiState.update { it.copy(colorChoice = choice) }
    }

    fun selectTheme(theme: ChessTheme) {
        prefs.edit().putString("theme", theme.name).apply()
        _uiState.update { it.copy(theme = theme) }
    }

    fun openLobby() {
        saveActiveGameNow()
        stopActiveJobs()
        _uiState.update {
            it.copy(
                screen = ChessScreen.LOBBY,
                paused = false,
                isBotThinking = false,
                pendingPromotion = null,
                hintMove = null
            )
        }
    }

    fun startNewGame(modeOverride: ChessMode? = null) {
        stopActiveJobs()
        val state = _uiState.value
        val activeMode = modeOverride ?: state.mode
        if (activeMode == ChessMode.LEARN) {
            openLearnScreen()
            return
        }

        engine.reset()
        val assignedHuman = if (activeMode == ChessMode.PVE) {
            when (state.colorChoice) {
                PlayerColorChoice.WHITE -> PieceColor.WHITE
                PlayerColorChoice.BLACK -> PieceColor.BLACK
                PlayerColorChoice.RANDOM -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
            }
        } else {
            PieceColor.WHITE
        }

        val initialClock = state.timerPreset.initialMillis
        _uiState.update {
            it.copy(
                screen = ChessScreen.GAME,
                mode = activeMode,
                humanColor = assignedHuman,
                flipped = activeMode == ChessMode.PVE && assignedHuman == PieceColor.BLACK,
                paused = false,
                gameState = engine.getState(),
                statusOverride = null,
                capturedByWhite = emptyList(),
                capturedByBlack = emptyList(),
                materialAdvantage = 0,
                selectedSquare = null,
                legalMovesForSelection = emptyList(),
                hintMove = null,
                isHintLoading = false,
                pendingPromotion = null,
                isBotThinking = false,
                whiteTimeMs = initialClock,
                blackTimeMs = initialClock,
                reviewSummary = null,
                isReviewLoading = false,
                selectedReviewPly = 0
            )
        }

        saveActiveGameNow()
        startClockIfNeeded()
        maybeTriggerBotTurn()
    }

    fun saveActiveGameNow() {
        val state = _uiState.value
        if (state.effectiveStatus.isGameOver) {
            clearSavedGame()
            return
        }
        // Only save when a live game is active (on GAME or REVIEW screen)
        if (state.screen != ChessScreen.GAME && state.screen != ChessScreen.REVIEW) return
        val history = engine.getHistory()
        runCatching {
            val movesArr = JSONArray()
            history.forEach { movesArr.put(it.move.toUci()) }
            val json = JSONObject()
                .put("mode", state.mode.name)
                .put("robotLevel", state.robotLevel.coerceIn(1, 7))
                .put("timerPreset", state.timerPreset.name)
                .put("colorChoice", state.colorChoice.name)
                .put("humanColor", state.humanColor.name)
                .put("flipped", state.flipped)
                .put("fen", engine.toFen())
                .put("moves", movesArr)
            if (state.whiteTimeMs != null) json.put("whiteTimeMs", state.whiteTimeMs)
            if (state.blackTimeMs != null) json.put("blackTimeMs", state.blackTimeMs)
            prefs.edit().putString(KEY_SAVED_MATCH, json.toString()).apply()
            if (!state.hasSavedGame) {
                _uiState.update { it.copy(hasSavedGame = true) }
            }
        }
    }

    private fun clearSavedGame() {
        prefs.edit().remove(KEY_SAVED_MATCH).apply()
        if (_uiState.value.hasSavedGame) {
            _uiState.update { it.copy(hasSavedGame = false) }
        }
    }

    fun resumeSavedGame() {
        stopActiveJobs()
        val raw = prefs.getString(KEY_SAVED_MATCH, null)
        if (raw.isNullOrBlank()) {
            clearSavedGame()
            return
        }
        val restored = runCatching {
            val root = JSONObject(raw)
            val mode = runCatching { ChessMode.valueOf(root.getString("mode")) }.getOrDefault(ChessMode.PVE)
                .let { if (it == ChessMode.LEARN) ChessMode.PVE else it }
            val level = root.optInt("robotLevel", 3).coerceIn(1, 7)
            val timerPreset = runCatching {
                ChessTimerPreset.valueOf(root.optString("timerPreset", ChessTimerPreset.NONE.name))
            }.getOrDefault(ChessTimerPreset.NONE)
            val colorChoice = runCatching {
                PlayerColorChoice.valueOf(root.optString("colorChoice", PlayerColorChoice.WHITE.name))
            }.getOrDefault(PlayerColorChoice.WHITE)
            val humanColor = runCatching {
                PieceColor.valueOf(root.optString("humanColor", PieceColor.WHITE.name))
            }.getOrDefault(PieceColor.WHITE)
            val flipped = root.optBoolean("flipped", mode == ChessMode.PVE && humanColor == PieceColor.BLACK)
            val fallbackFen = root.optString("fen", "")
            val whiteMs = if (root.has("whiteTimeMs")) root.optLong("whiteTimeMs").coerceAtLeast(0L) else timerPreset.initialMillis
            val blackMs = if (root.has("blackTimeMs")) root.optLong("blackTimeMs").coerceAtLeast(0L) else timerPreset.initialMillis

            engine.reset()
            val movesArr = root.optJSONArray("moves")
            var replayedOk = true
            if (movesArr != null) {
                for (i in 0 until movesArr.length()) {
                    val uci = movesArr.optString(i)
                    val matched = engine.findMoveByUci(uci)
                    if (matched != null) {
                        engine.makeMove(matched)
                    } else {
                        replayedOk = false
                        break
                    }
                }
            }
            if (!replayedOk && fallbackFen.isNotBlank()) {
                engine.loadFen(fallbackFen)
            }
            val newState = engine.getState()
            if (newState.status.isGameOver) {
                return@runCatching false
            }
            val (capWhite, capBlack) = engine.getCapturedPieces()
            val mat = engine.getMaterialAdvantage()
            _uiState.update {
                it.copy(
                    screen = ChessScreen.GAME,
                    mode = mode,
                    robotLevel = level,
                    timerPreset = timerPreset,
                    colorChoice = colorChoice,
                    humanColor = humanColor,
                    flipped = flipped,
                    paused = false,
                    gameState = newState,
                    statusOverride = null,
                    capturedByWhite = capWhite,
                    capturedByBlack = capBlack,
                    materialAdvantage = mat,
                    selectedSquare = null,
                    legalMovesForSelection = emptyList(),
                    hintMove = null,
                    isHintLoading = false,
                    pendingPromotion = null,
                    isBotThinking = false,
                    whiteTimeMs = whiteMs,
                    blackTimeMs = blackMs,
                    reviewSummary = null,
                    isReviewLoading = false,
                    selectedReviewPly = 0,
                    hasSavedGame = true
                )
            }
            true
        }.getOrDefault(false)

        if (!restored) {
            clearSavedGame()
            return
        }
        startClockIfNeeded()
        maybeTriggerBotTurn()
    }

    fun flipBoard() {
        _uiState.update { it.copy(flipped = !it.flipped) }
        saveActiveGameNow()
    }

    fun setPaused(paused: Boolean) {
        if (paused) saveActiveGameNow()
        _uiState.update { it.copy(paused = paused) }
    }

    fun resignGame() {
        val current = _uiState.value
        if (current.effectiveStatus.isGameOver) return
        stopActiveJobs()
        val resigning = if (current.mode == ChessMode.PVE) current.humanColor else current.gameState.turn
        _uiState.update {
            it.copy(
                statusOverride = ChessGameStatus.Resigned(resigning.opposite()),
                paused = false,
                selectedSquare = null,
                legalMovesForSelection = emptyList(),
                isBotThinking = false
            )
        }
        clearSavedGame()
    }

    fun onSquareTapped(square: Square) {
        val state = _uiState.value
        if (state.paused || state.effectiveStatus.isGameOver || state.isBotThinking) return
        if (state.pendingPromotion != null) return
        if (state.mode == ChessMode.PVE && state.gameState.turn != state.humanColor) return

        val tappedPiece = engine.board[square.index]
        val currentSelected = state.selectedSquare

        // If tapping a legal destination for the currently selected piece
        if (currentSelected != null) {
            val matching = state.legalMovesForSelection.filter { it.to == square }
            if (matching.isNotEmpty()) {
                if (matching.any { it.promotion != null }) {
                    _uiState.update { it.copy(pendingPromotion = currentSelected to square) }
                } else {
                    applyGameMove(matching.first())
                }
                return
            }
        }

        // Otherwise select/deselect own piece
        if (tappedPiece != null && tappedPiece.color == engine.turn) {
            if (currentSelected == square) {
                _uiState.update { it.copy(selectedSquare = null, legalMovesForSelection = emptyList()) }
            } else {
                val legal = engine.legalMovesFrom(square)
                _uiState.update {
                    it.copy(
                        selectedSquare = square,
                        legalMovesForSelection = legal
                    )
                }
            }
        } else {
            _uiState.update { it.copy(selectedSquare = null, legalMovesForSelection = emptyList()) }
        }
    }

    fun choosePromotion(type: PieceType) {
        val pending = _uiState.value.pendingPromotion ?: return
        val move = engine.legalMovesFrom(pending.first)
            .firstOrNull { it.to == pending.second && it.promotion == type }
            ?: return
        _uiState.update { it.copy(pendingPromotion = null) }
        applyGameMove(move)
    }

    fun cancelPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    private fun applyGameMove(move: ChessMove) {
        val record = engine.makeMove(move) ?: return
        playMoveSound(record)
        refreshGameStateAfterMove()
        maybeTriggerBotTurn()
    }

    private fun refreshGameStateAfterMove() {
        val newState = engine.getState()
        val (capWhite, capBlack) = engine.getCapturedPieces()
        val mat = engine.getMaterialAdvantage()

        if (newState.status.isGameOver) {
            timerJob?.cancel()
            if (newState.status is ChessGameStatus.Checkmate) {
                soundEngine.playVictoryFanfare()
            }
        }

        _uiState.update {
            it.copy(
                gameState = newState,
                capturedByWhite = capWhite,
                capturedByBlack = capBlack,
                materialAdvantage = mat,
                selectedSquare = null,
                legalMovesForSelection = emptyList(),
                hintMove = null,
                isHintLoading = false,
                pendingPromotion = null
            )
        }
        if (newState.status.isGameOver) {
            clearSavedGame()
        } else {
            saveActiveGameNow()
        }
    }

    private fun maybeTriggerBotTurn() {
        val state = _uiState.value
        if (state.screen != ChessScreen.GAME || state.mode != ChessMode.PVE) return
        if (state.paused || state.effectiveStatus.isGameOver) return
        if (state.gameState.turn == state.humanColor) return

        botJob?.cancel()
        _uiState.update { it.copy(isBotThinking = true) }
        val snapshot = engine.copy()
        val level = state.robotLevel

        botJob = viewModelScope.launch {
            delay(280L)
            val chosen = withContext(Dispatchers.Default) {
                ai.chooseMove(snapshot, level)
            }
            if (_uiState.value.screen != ChessScreen.GAME || _uiState.value.paused) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            if (chosen != null) {
                val record = engine.makeMove(chosen)
                if (record != null) {
                    playMoveSound(record)
                }
            }
            _uiState.update { it.copy(isBotThinking = false) }
            refreshGameStateAfterMove()
        }
    }

    fun undoMove() {
        val state = _uiState.value
        if (state.screen != ChessScreen.GAME) return
        if (engine.getHistory().isEmpty()) return

        botJob?.cancel()
        hintJob?.cancel()

        // In PvE, pop both the robot reply and player's last move so it returns to player's turn
        if (state.mode == ChessMode.PVE) {
            if (state.isBotThinking) {
                engine.undoMove()
            } else {
                engine.undoMove()
                if (engine.turn != state.humanColor && engine.getHistory().isNotEmpty()) {
                    engine.undoMove()
                }
            }
        } else {
            engine.undoMove()
        }

        val (capWhite, capBlack) = engine.getCapturedPieces()
        _uiState.update {
            it.copy(
                gameState = engine.getState(),
                statusOverride = null,
                capturedByWhite = capWhite,
                capturedByBlack = capBlack,
                materialAdvantage = engine.getMaterialAdvantage(),
                selectedSquare = null,
                legalMovesForSelection = emptyList(),
                hintMove = null,
                isHintLoading = false,
                isBotThinking = false,
                pendingPromotion = null
            )
        }
        saveActiveGameNow()
        startClockIfNeeded()
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.effectiveStatus.isGameOver || state.isBotThinking || state.isHintLoading) return
        if (state.mode == ChessMode.PVE && state.gameState.turn != state.humanColor) return

        hintJob?.cancel()
        _uiState.update { it.copy(isHintLoading = true) }
        val snapshot = engine.copy()
        hintJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                ai.analyzePosition(snapshot, depth = 3, timeBudgetMs = 350L)
            }
            _uiState.update {
                it.copy(
                    hintMove = result.bestMove,
                    isHintLoading = false
                )
            }
        }
    }

    fun openGameReview() {
        val history = engine.getHistory()
        if (history.isEmpty()) return
        stopActiveJobs()
        _uiState.update {
            it.copy(
                screen = ChessScreen.REVIEW,
                isReviewLoading = true,
                reviewSummary = null,
                selectedReviewPly = 0,
                paused = false
            )
        }
        reviewJob = viewModelScope.launch {
            val summary = withContext(Dispatchers.Default) {
                reviewer.reviewGame(history, analysisDepth = 2)
            }
            // Jump automatically to the first Mistake or Blunder if one exists
            val firstInteresting = summary.moves.indexOfFirst {
                it.quality.name == "BLUNDER" || it.quality.name == "MISTAKE"
            }.takeIf { it >= 0 } ?: 0
            _uiState.update {
                it.copy(
                    isReviewLoading = false,
                    reviewSummary = summary,
                    selectedReviewPly = firstInteresting
                )
            }
        }
    }

    fun selectReviewPly(index: Int) {
        val summary = _uiState.value.reviewSummary ?: return
        val clamped = index.coerceIn(0, (summary.moves.size - 1).coerceAtLeast(0))
        _uiState.update { it.copy(selectedReviewPly = clamped) }
    }

    fun backToGameFromReview() {
        _uiState.update { it.copy(screen = ChessScreen.GAME) }
    }

    // --- LEARN CHESS ---

    fun openLearnScreen() {
        stopActiveJobs()
        _uiState.update {
            it.copy(
                screen = ChessScreen.LEARN,
                mode = ChessMode.LEARN,
                selectedLesson = null,
                lessonStepIndex = 0,
                lessonFeedback = null,
                lessonSolved = false,
                lessonShowHintArrow = false,
                lessonWrongAttempt = false
            )
        }
    }

    fun startLesson(lesson: ChessLesson) {
        val first = lesson.steps.firstOrNull() ?: return
        lessonEngine.loadFen(first.fen)
        _uiState.update {
            it.copy(
                selectedLesson = lesson,
                lessonStepIndex = 0,
                lessonState = lessonEngine.getState(),
                lessonSelectedSquare = null,
                lessonLegalMoves = emptyList(),
                lessonPendingPromotion = null,
                lessonFeedback = null,
                lessonSolved = false,
                lessonShowHintArrow = false,
                lessonWrongAttempt = false
            )
        }
    }

    fun closeLessonToList() {
        _uiState.update {
            it.copy(
                selectedLesson = null,
                lessonSelectedSquare = null,
                lessonLegalMoves = emptyList(),
                lessonPendingPromotion = null
            )
        }
    }

    fun retryLessonStep() {
        val step = _uiState.value.currentLessonStep ?: return
        lessonEngine.loadFen(step.fen)
        _uiState.update {
            it.copy(
                lessonState = lessonEngine.getState(),
                lessonSelectedSquare = null,
                lessonLegalMoves = emptyList(),
                lessonPendingPromotion = null,
                lessonFeedback = null,
                lessonSolved = false,
                lessonShowHintArrow = false,
                lessonWrongAttempt = false
            )
        }
    }

    fun showLessonHint() {
        val step = _uiState.value.currentLessonStep ?: return
        _uiState.update {
            it.copy(
                lessonShowHintArrow = true,
                lessonFeedback = step.hintText,
                lessonWrongAttempt = false
            )
        }
    }

    fun nextLessonStep() {
        val state = _uiState.value
        val lesson = state.selectedLesson ?: return
        val nextIdx = state.lessonStepIndex + 1
        if (nextIdx < lesson.steps.size) {
            val step = lesson.steps[nextIdx]
            lessonEngine.loadFen(step.fen)
            _uiState.update {
                it.copy(
                    lessonStepIndex = nextIdx,
                    lessonState = lessonEngine.getState(),
                    lessonSelectedSquare = null,
                    lessonLegalMoves = emptyList(),
                    lessonPendingPromotion = null,
                    lessonFeedback = null,
                    lessonSolved = false,
                    lessonShowHintArrow = false,
                    lessonWrongAttempt = false
                )
            }
        } else {
            // Advance to next lesson if available, else return to lesson picker
            val currentIdx = ChessLessons.all.indexOfFirst { it.id == lesson.id }
            val nextLesson = ChessLessons.all.getOrNull(currentIdx + 1)
            if (nextLesson != null) {
                startLesson(nextLesson)
            } else {
                closeLessonToList()
            }
        }
    }

    fun onLessonSquareTap(square: Square) {
        val state = _uiState.value
        val step = state.currentLessonStep ?: return
        if (state.lessonSolved || state.lessonPendingPromotion != null) return

        val currentSel = state.lessonSelectedSquare
        if (currentSel != null) {
            val matching = state.lessonLegalMoves.filter { it.to == square }
            if (matching.isNotEmpty()) {
                if (matching.any { it.promotion != null }) {
                    _uiState.update { it.copy(lessonPendingPromotion = currentSel to square) }
                } else {
                    attemptLessonMove(matching.first(), step)
                }
                return
            }
        }

        val piece = lessonEngine.board[square.index]
        if (piece != null && piece.color == lessonEngine.turn) {
            _uiState.update {
                it.copy(
                    lessonSelectedSquare = square,
                    lessonLegalMoves = lessonEngine.legalMovesFrom(square)
                )
            }
        } else {
            _uiState.update { it.copy(lessonSelectedSquare = null, lessonLegalMoves = emptyList()) }
        }
    }

    fun chooseLessonPromotion(type: PieceType) {
        val state = _uiState.value
        val pending = state.lessonPendingPromotion ?: return
        val step = state.currentLessonStep ?: return
        val move = lessonEngine.legalMovesFrom(pending.first)
            .firstOrNull { it.to == pending.second && it.promotion == type }
            ?: return
        _uiState.update { it.copy(lessonPendingPromotion = null) }
        attemptLessonMove(move, step)
    }

    fun cancelLessonPromotion() {
        _uiState.update { it.copy(lessonPendingPromotion = null) }
    }

    private fun attemptLessonMove(move: ChessMove, step: LessonStep) {
        val uci = move.toUci()
        val isCorrect = uci in step.expectedMovesUci
        if (isCorrect) {
            val record = lessonEngine.makeMove(move)
            if (record != null) playMoveSound(record)
            soundEngine.playChessSuccess()
            val lesson = _uiState.value.selectedLesson
            val updatedCompleted = if (lesson != null && _uiState.value.lessonStepIndex == lesson.steps.lastIndex) {
                (_uiState.value.completedLessonIds + lesson.id).also {
                    prefs.edit().putStringSet("completedLessons", it).apply()
                }
            } else {
                _uiState.value.completedLessonIds
            }
            _uiState.update {
                it.copy(
                    lessonState = lessonEngine.getState(),
                    lessonSelectedSquare = null,
                    lessonLegalMoves = emptyList(),
                    lessonFeedback = step.successText,
                    lessonSolved = true,
                    lessonShowHintArrow = false,
                    lessonWrongAttempt = false,
                    completedLessonIds = updatedCompleted
                )
            }
        } else {
            // Brief wrong-move hint arrow so user learns immediately
            _uiState.update {
                it.copy(
                    lessonSelectedSquare = null,
                    lessonLegalMoves = emptyList(),
                    lessonFeedback = "Not quite! Try again — ${step.hintText}",
                    lessonShowHintArrow = true,
                    lessonWrongAttempt = true
                )
            }
        }
    }

    private fun startClockIfNeeded() {
        timerJob?.cancel()
        if (_uiState.value.timerPreset.initialMillis == null) return
        timerJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (true) {
                delay(150L)
                val now = System.currentTimeMillis()
                val delta = now - lastTick
                lastTick = now

                val state = _uiState.value
                if (state.screen != ChessScreen.GAME || state.paused || state.effectiveStatus.isGameOver) {
                    continue
                }
                if (state.gameState.turn == PieceColor.WHITE) {
                    val remaining = ((state.whiteTimeMs ?: 0L) - delta).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        _uiState.update {
                            it.copy(
                                whiteTimeMs = 0L,
                                statusOverride = ChessGameStatus.Timeout(PieceColor.BLACK),
                                isBotThinking = false
                            )
                        }
                        botJob?.cancel()
                        clearSavedGame()
                        break
                    } else {
                        _uiState.update { it.copy(whiteTimeMs = remaining) }
                    }
                } else {
                    val remaining = ((state.blackTimeMs ?: 0L) - delta).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        _uiState.update {
                            it.copy(
                                blackTimeMs = 0L,
                                statusOverride = ChessGameStatus.Timeout(PieceColor.WHITE),
                                isBotThinking = false
                            )
                        }
                        botJob?.cancel()
                        clearSavedGame()
                        break
                    } else {
                        _uiState.update { it.copy(blackTimeMs = remaining) }
                    }
                }
            }
        }
    }

    private fun playMoveSound(record: MoveRecord) {
        when {
            record.isCheckmate -> soundEngine.playVictoryFanfare()
            record.isCheck -> soundEngine.playChessCheck()
            record.move.isCastleKingSide || record.move.isCastleQueenSide -> soundEngine.playChessCastle()
            record.capturedPiece != null -> soundEngine.playChessCapture()
            else -> soundEngine.playChessMove()
        }
    }

    private fun stopActiveJobs() {
        botJob?.cancel()
        timerJob?.cancel()
        reviewJob?.cancel()
        hintJob?.cancel()
    }

    override fun onCleared() {
        saveActiveGameNow()
        stopActiveJobs()
        super.onCleared()
    }

    companion object {
        private const val KEY_SAVED_MATCH = "saved_chess_match_json"
    }
}
