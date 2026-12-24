package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.chess.ui.screens.ChessGameScreen
import com.example.chess.ui.screens.ChessLearnScreen
import com.example.chess.ui.screens.ChessLobbyScreen
import com.example.chess.ui.screens.ChessReviewScreen
import com.example.chess.viewmodel.ChessScreen
import com.example.chess.viewmodel.ChessViewModel
import com.example.model.AppScreen
import com.example.ui.screens.GameHubScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.RulesSettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.RoyalLudoTheme
import com.example.ui.theme.appPaletteFor
import com.example.viewmodel.LudoViewModel

private enum class RootSection {
    HUB,
    LUDO,
    CHESS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val ludoVm: LudoViewModel = viewModel()
            val chessVm: ChessViewModel = viewModel()
            val ludoState by ludoVm.uiState.collectAsStateWithLifecycle()
            val chessState by chessVm.uiState.collectAsStateWithLifecycle()

            val activeTheme = ludoState.rules.boardTheme
            val isLight = appPaletteFor(activeTheme).isLight
            var showSplash by rememberSaveable { mutableStateOf(true) }
            var rootSection by rememberSaveable { mutableStateOf(RootSection.HUB) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> ludoVm.setMusicActive(rootSection != RootSection.CHESS)
                        Lifecycle.Event.ON_PAUSE -> {
                            ludoVm.setMusicActive(false)
                            ludoVm.saveActiveGameNow()
                            chessVm.saveActiveGameNow()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    ludoVm.setMusicActive(false)
                }
            }

            // Pause Ludo background music while focusing inside Chess
            LaunchedEffect(rootSection) {
                ludoVm.setMusicActive(rootSection != RootSection.CHESS)
            }

            LaunchedEffect(isLight) {
                enableEdgeToEdge(
                    statusBarStyle = if (isLight) {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isLight) {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    }
                )
            }

            RoyalLudoTheme(boardTheme = activeTheme) {
                val navKey = when {
                    showSplash -> "SPLASH"
                    rootSection == RootSection.HUB -> "HUB"
                    rootSection == RootSection.LUDO -> "LUDO_${ludoState.screen.name}"
                    else -> "CHESS_${chessState.screen.name}"
                }

                AnimatedContent(
                    targetState = navKey,
                    transitionSpec = {
                        if (initialState == "SPLASH" || targetState == "SPLASH") {
                            fadeIn() togetherWith fadeOut()
                        } else if (targetState == "LUDO_${AppScreen.GAME.name}" || targetState == "CHESS_${ChessScreen.GAME.name}") {
                            (fadeIn() + slideInHorizontally { it / 6 }) togetherWith fadeOut()
                        } else {
                            fadeIn() togetherWith (fadeOut() + slideOutHorizontally { it / 6 })
                        }
                    },
                    label = "screen_transition"
                ) { key ->
                    when (key) {
                        "SPLASH" -> SplashScreen(
                            boardTheme = activeTheme,
                            onFinished = { showSplash = false }
                        )

                        "HUB" -> GameHubScreen(
                            boardTheme = activeTheme,
                            onOpenLudo = { rootSection = RootSection.LUDO },
                            onOpenChess = {
                                chessVm.openLobby()
                                rootSection = RootSection.CHESS
                            },
                            hasSavedLudo = ludoState.hasSavedGame,
                            hasSavedChess = chessState.hasSavedGame,
                            onResumeLudo = {
                                ludoVm.resumeSavedGame()
                                rootSection = RootSection.LUDO
                            },
                            onResumeChess = {
                                chessVm.resumeSavedGame()
                                rootSection = RootSection.CHESS
                            }
                        )

                        // --- LUDO FLOW (unchanged rules & features) ---
                        "LUDO_${AppScreen.HOME.name}" -> HomeScreen(
                            uiState = ludoState,
                            onSelectCategory = ludoVm::selectLobbyCategory,
                            onSelectRobotOpponents = ludoVm::selectRobotOpponents,
                            onSelectPlayersOnlyCount = ludoVm::selectPlayersOnlyCount,
                            onSelectMixedSeatCount = ludoVm::selectMixedSeatCount,
                            onToggleMixedSeatRole = ludoVm::toggleMixedSeatRole,
                            onApplyMixedTeamCombo = ludoVm::applyMixedTeamCombo,
                            onRenameSlot = ludoVm::updateSlotName,
                            onSelectRulePreset = ludoVm::applyRulePreset,
                            onSelectBoardTheme = { style ->
                                ludoVm.updateRules(ludoState.rules.copy(boardTheme = style))
                            },
                            onOpenRules = ludoVm::openRules,
                            onPlayClick = ludoVm::startNewMatch,
                            onBackToHub = { rootSection = RootSection.HUB },
                            onResumeGame = ludoVm::resumeSavedGame,
                            onOpenHowToPlay = ludoVm::openHowToPlay
                        )

                        "LUDO_${AppScreen.RULES.name}" -> RulesSettingsScreen(
                            rules = ludoState.rules,
                            onUpdateRules = ludoVm::updateRules,
                            onSelectPreset = ludoVm::applyRulePreset,
                            onBack = ludoVm::backToHome,
                            onOpenHowToPlay = ludoVm::openHowToPlay
                        )

                        "LUDO_${AppScreen.HOW_TO_PLAY.name}" -> HowToPlayScreen(
                            boardTheme = activeTheme,
                            onBack = ludoVm::closeHowToPlay
                        )

                        "LUDO_${AppScreen.GAME.name}" -> GameScreen(
                            uiState = ludoState,
                            onDiceClick = ludoVm::onDiceClicked,
                            onDieSelected = ludoVm::onDieSelected,
                            onPawnTap = ludoVm::onPawnTapped,
                            onTogglePairMode = ludoVm::togglePairMode,
                            onToggleSound = ludoVm::toggleSound,
                            onToggleMusic = ludoVm::toggleMusic,
                            onToggleHaptics = ludoVm::toggleHaptics,
                            onTogglePause = ludoVm::togglePauseMenu,
                            onRestartMatch = ludoVm::startNewMatch,
                            onRequestExit = ludoVm::requestExitGame,
                            onConfirmExit = ludoVm::backToHome,
                            onDismissExit = ludoVm::dismissExitDialog,
                            onToggleRulesPeek = ludoVm::toggleRulesPeek,
                            onFreezeTargetSelected = ludoVm::confirmFreezeTarget,
                            onSwapTargetSelected = ludoVm::confirmSwapTarget
                        )

                        // --- CHESS FLOW ---
                        "CHESS_${ChessScreen.LOBBY.name}" -> ChessLobbyScreen(
                            uiState = chessState,
                            onBackToHub = { rootSection = RootSection.HUB },
                            onSelectMode = chessVm::selectMode,
                            onSelectRobotLevel = chessVm::selectRobotLevel,
                            onSelectTimerPreset = chessVm::selectTimerPreset,
                            onSelectColorChoice = chessVm::selectColorChoice,
                            onSelectTheme = chessVm::selectTheme,
                            onStartGame = { chessVm.startNewGame() },
                            onOpenLearn = chessVm::openLearnScreen,
                            onResumeGame = chessVm::resumeSavedGame
                        )

                        "CHESS_${ChessScreen.GAME.name}" -> ChessGameScreen(
                            uiState = chessState,
                            onSquareTap = chessVm::onSquareTapped,
                            onChoosePromotion = chessVm::choosePromotion,
                            onCancelPromotion = chessVm::cancelPromotion,
                            onUndo = chessVm::undoMove,
                            onHint = chessVm::requestHint,
                            onFlip = chessVm::flipBoard,
                            onToggleSound = chessVm::toggleSound,
                            onTogglePause = { chessVm.setPaused(!chessState.paused) },
                            onResign = chessVm::resignGame,
                            onRestart = { chessVm.startNewGame() },
                            onReviewGame = chessVm::openGameReview,
                            onBackToLobby = chessVm::openLobby
                        )

                        "CHESS_${ChessScreen.REVIEW.name}" -> ChessReviewScreen(
                            uiState = chessState,
                            onSelectPly = chessVm::selectReviewPly,
                            onBack = chessVm::backToGameFromReview
                        )

                        "CHESS_${ChessScreen.LEARN.name}" -> ChessLearnScreen(
                            uiState = chessState,
                            onStartLesson = chessVm::startLesson,
                            onSquareTap = chessVm::onLessonSquareTap,
                            onChoosePromotion = chessVm::chooseLessonPromotion,
                            onCancelPromotion = chessVm::cancelLessonPromotion,
                            onShowHint = chessVm::showLessonHint,
                            onRetry = chessVm::retryLessonStep,
                            onNextStep = chessVm::nextLessonStep,
                            onBackToLessons = chessVm::closeLessonToList,
                            onBackToLobby = chessVm::openLobby
                        )
                    }
                }
            }
        }
    }
}
