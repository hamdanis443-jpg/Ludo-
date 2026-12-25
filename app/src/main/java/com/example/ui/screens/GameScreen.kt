package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.LudoEngine
import com.example.model.GameState
import com.example.model.PawnZone
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerType
import com.example.model.TurnPhase
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LeatherCard
import com.example.ui.components.RealisticDice
import com.example.ui.components.RealisticLudoBoard
import com.example.ui.components.WalnutBackdrop
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalLudoPalette
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.LudoUiState

@Composable
fun GameScreen(
    uiState: LudoUiState,
    onDiceClick: () -> Unit,
    onDieSelected: (Int) -> Unit,
    onPawnTap: (String) -> Unit,
    onTogglePairMode: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHaptics: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onRestartMatch: () -> Unit,
    onRequestExit: () -> Unit,
    onConfirmExit: () -> Unit,
    onDismissExit: () -> Unit,
    onToggleRulesPeek: (Boolean) -> Unit,
    onFreezeTargetSelected: (PlayerColor) -> Unit = {},
    onSwapTargetSelected: (String) -> Unit = {}
) {
    BackHandler(onBack = {
        if (uiState.showPauseDialog) onTogglePause(false) else onRequestExit()
    })
    val palette = LocalLudoPalette.current
    val gs = uiState.gameState ?: return

    WalnutBackdrop(boardTheme = gs.rules.boardTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth > maxHeight
                if (isWide) {
                    WideGameLayout(
                        uiState = uiState,
                        gs = gs,
                        onDiceClick = onDiceClick,
                        onDieSelected = onDieSelected,
                        onPawnTap = onPawnTap,
                        onTogglePairMode = onTogglePairMode,
                        onToggleSound = onToggleSound,
                        onOpenPause = { onTogglePause(true) },
                        onRequestExit = onRequestExit,
                        onToggleRulesPeek = onToggleRulesPeek
                    )
                } else {
                    PortraitGameLayout(
                        uiState = uiState,
                        gs = gs,
                        onDiceClick = onDiceClick,
                        onDieSelected = onDieSelected,
                        onPawnTap = onPawnTap,
                        onTogglePairMode = onTogglePairMode,
                        onToggleSound = onToggleSound,
                        onOpenPause = { onTogglePause(true) },
                        onRequestExit = onRequestExit,
                        onToggleRulesPeek = onToggleRulesPeek
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.toastBanner != null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 62.dp)
            ) {
                uiState.toastBanner?.let { text ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.cardBgElevated,
                        border = BorderStroke(1.5.dp, palette.accent),
                        shadowElevation = 10.dp
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.showPauseDialog && gs.phase != TurnPhase.GAME_OVER,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut()
            ) {
                PauseMenuOverlay(
                    gs = gs,
                    onResume = { onTogglePause(false) },
                    onToggleSound = onToggleSound,
                    onToggleMusic = onToggleMusic,
                    onToggleHaptics = onToggleHaptics,
                    onShowRules = { onToggleRulesPeek(true) },
                    onRestart = onRestartMatch,
                    onHome = onConfirmExit
                )
            }

            AnimatedVisibility(
                visible = gs.phase == TurnPhase.GAME_OVER,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut()
            ) {
                VictoryOverlay(
                    gameState = gs,
                    onRematch = onRestartMatch,
                    onLobby = onConfirmExit
                )
            }
        }
    }

    if (uiState.showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = onDismissExit,
            containerColor = palette.cardBgElevated,
            titleContentColor = palette.textPrimary,
            title = { Text("Leave Current Match?", style = MaterialTheme.typography.headlineMedium) },
            text = { Text("Your board progress will be lost if you return to the lobby.", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = onConfirmExit) {
                    Text("Leave", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissExit) {
                    Text("Keep Playing", color = palette.textPrimary)
                }
            }
        )
    }

    if (uiState.showRulesPeekDialog) {
        AlertDialog(
            onDismissRequest = { onToggleRulesPeek(false) },
            containerColor = palette.cardBgElevated,
            titleContentColor = palette.textPrimary,
            title = { Text("Active Rules", style = MaterialTheme.typography.headlineMedium) },
            text = {
                val r = gs.rules
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PeekLine("Tokens per Player", "${r.tokensPerPlayer}")
                    PeekLine("Capture for Home", if (r.mustKillToEnterHome) "ON (Home locked until 1 capture)" else "OFF")
                    PeekLine("Double Token Capture", r.doubleCaptureMode.title)
                    PeekLine("Jump Over Double", if (r.canJumpOverDouble) "Allowed" else "Blocked (Wall)")
                    PeekLine("Play Style", if (gs.isTeamGame) "Team Play" else "Solo Play")
                    PeekLine("Move Double Together", if (r.moveDoubleTogether) "ON (Even rolls, half steps)" else "OFF")
                    PeekLine("Dice Mode", if (r.diceCount == 2) "2 Dice (Double 6 = Extra Turn)" else "1 Dice (Classic)")
                    PeekLine("Start Token On", if (r.diceCount == 2) "Roll 6 Only" else r.openGotiRule.title)
                    PeekLine("Three 6s Penalty", r.threeSixesPenalty.title)
                    PeekLine("Crazy Mode", if (r.crazyModeEnabled) "ON (${r.enabledSurprises().size} surprises)" else "OFF")
                    PeekLine("Robot Difficulty", r.botDifficulty.label)
                }
            },
            confirmButton = {
                TextButton(onClick = { onToggleRulesPeek(false) }) {
                    Text("Got It", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Crazy Mode: Human Freeze Target Picker
    val freezeCaster = gs.pendingFreezeCaster
    if (freezeCaster != null && gs.activePlayer.type == PlayerType.HUMAN && gs.phase != TurnPhase.GAME_OVER) {
        val targets = LudoEngine.eligibleFreezeTargets(gs, freezeCaster)
        AlertDialog(
            onDismissRequest = {},
            containerColor = palette.cardBgElevated,
            titleContentColor = palette.textPrimary,
            icon = { Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = Color(0xFF4DD0E1), modifier = Modifier.size(32.dp)) },
            title = { Text("Choose Player to Freeze", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "The chosen opponent will skip their next turn.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    targets.forEach { targetColor ->
                        val targetSlot = gs.players.firstOrNull { it.color == targetColor }
                        Surface(
                            onClick = { onFreezeTargetSelected(targetColor) },
                            shape = RoundedCornerShape(14.dp),
                            color = palette.chipBg,
                            border = BorderStroke(1.5.dp, targetColor.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("freeze_target_${targetColor.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(targetColor.primary)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                                Text(
                                    text = targetSlot?.name ?: targetColor.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.AcUnit, contentDescription = "Freeze", tint = Color(0xFF4DD0E1), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Crazy Mode: Human Swap Target Picker
    val swapPawnId = gs.pendingSwapPawnId
    if (swapPawnId != null && gs.activePlayer.type == PlayerType.HUMAN && gs.phase != TurnPhase.GAME_OVER) {
        val myPawn = gs.pawns.firstOrNull { it.id == swapPawnId }
        val oppTargets = if (myPawn != null) LudoEngine.eligibleSwapTargets(gs, myPawn) else emptyList()
        AlertDialog(
            onDismissRequest = {},
            containerColor = palette.cardBgElevated,
            titleContentColor = palette.textPrimary,
            icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Color(0xFFAB47BC), modifier = Modifier.size(32.dp)) },
            title = { Text("Choose Token to Swap", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Swap your token's position with one opponent token on the track.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    oppTargets.forEach { opp ->
                        val oppSlot = gs.players.firstOrNull { it.color == opp.color }
                        val progress = ((opp.trackIndex - opp.color.startTrackIndex + 52) % 52)
                        Surface(
                            onClick = { onSwapTargetSelected(opp.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = palette.chipBg,
                            border = BorderStroke(1.5.dp, opp.color.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("swap_target_${opp.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(opp.color.primary)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = oppSlot?.name ?: opp.color.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Progress: $progress / 51 steps",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap", tint = Color(0xFFCE93D8), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun PortraitGameLayout(
    uiState: LudoUiState,
    gs: GameState,
    onDiceClick: () -> Unit,
    onDieSelected: (Int) -> Unit,
    onPawnTap: (String) -> Unit,
    onTogglePairMode: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenPause: () -> Unit,
    onRequestExit: () -> Unit,
    onToggleRulesPeek: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 3.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
            GameTopBar(
                gs = gs,
                onBack = onRequestExit,
                onRulesPeek = { onToggleRulesPeek(true) },
                onToggleSound = onToggleSound,
                onOpenPause = onOpenPause
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Centered board group with each player card anchored right next to its own colored yard
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Row: Red (top-left), Green (top-right) — unused colors hidden cleanly
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerStatusCard(
                    slot = gs.players.firstOrNull { it.color == PlayerColor.RED },
                    gs = gs,
                    isRolling = uiState.isDiceRolling,
                    alignEnd = false,
                    modifier = Modifier.weight(1f)
                )
                PlayerStatusCard(
                    slot = gs.players.firstOrNull { it.color == PlayerColor.GREEN },
                    gs = gs,
                    isRolling = uiState.isDiceRolling,
                    alignEnd = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Full-width crisp flat 15x15 Ludo Board
            RealisticLudoBoard(
                gameState = gs,
                activeMoveAnim = uiState.activeMoveAnim,
                burstEffect = uiState.burstEffect,
                surpriseEffect = uiState.surpriseEffect,
                onPawnTapped = onPawnTap,
                modifier = Modifier.fillMaxWidth()
            )

            // Bottom Row: Blue (bottom-left), Yellow (bottom-right) — unused colors hidden cleanly
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerStatusCard(
                    slot = gs.players.firstOrNull { it.color == PlayerColor.BLUE },
                    gs = gs,
                    isRolling = uiState.isDiceRolling,
                    alignEnd = false,
                    modifier = Modifier.weight(1f)
                )
                PlayerStatusCard(
                    slot = gs.players.firstOrNull { it.color == PlayerColor.YELLOW },
                    gs = gs,
                    isRolling = uiState.isDiceRolling,
                    alignEnd = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Single Large Active-Player 3D Dice Button Dock (2 large dice in 2 Dice mode)
        ActiveDiceDock(
            uiState = uiState,
            gs = gs,
            onDiceClick = onDiceClick,
            onDieSelected = onDieSelected,
            onTogglePairMode = onTogglePairMode,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp)
        )
    }
}

@Composable
private fun WideGameLayout(
    uiState: LudoUiState,
    gs: GameState,
    onDiceClick: () -> Unit,
    onDieSelected: (Int) -> Unit,
    onPawnTap: (String) -> Unit,
    onTogglePairMode: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenPause: () -> Unit,
    onRequestExit: () -> Unit,
    onToggleRulesPeek: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            RealisticLudoBoard(
                gameState = gs,
                activeMoveAnim = uiState.activeMoveAnim,
                burstEffect = uiState.burstEffect,
                surpriseEffect = uiState.surpriseEffect,
                onPawnTapped = onPawnTap,
                modifier = Modifier.fillMaxHeight(0.96f)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            GameTopBar(
                gs = gs,
                onBack = onRequestExit,
                onRulesPeek = { onToggleRulesPeek(true) },
                onToggleSound = onToggleSound,
                onOpenPause = onOpenPause
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                gs.players.forEach { slot ->
                    PlayerStatusCard(
                        slot = slot,
                        gs = gs,
                        isRolling = uiState.isDiceRolling,
                        alignEnd = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            ActiveDiceDock(
                uiState = uiState,
                gs = gs,
                onDiceClick = onDiceClick,
                onDieSelected = onDieSelected,
                onTogglePairMode = onTogglePairMode,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

internal fun formatGameTopBarTitle(gs: GameState): String {
    val parts = mutableListOf(
        "${gs.players.size} Players",
        "${gs.rules.diceCount} Dice"
    )
    if (gs.isTeamGame) parts.add("Team")
    if (gs.rules.crazyModeEnabled) parts.add("Crazy")
    if (gs.targetTokenCount != 4) parts.add("${gs.targetTokenCount} Tokens")
    if (gs.rules.mustKillToEnterHome) parts.add("Kill Lock")
    return parts.joinToString(" · ")
}

internal fun formatDiceDockHeadline(gs: GameState, isRolling: Boolean): Pair<String, String?> {
    val active = gs.activePlayer
    if (gs.phase == TurnPhase.GAME_OVER) {
        return "Match Complete" to gs.statusMessage.takeIf { it.isNotBlank() }
    }

    val turnLabel = LudoEngine.possessiveTurnLabel(active.name)
    val playingForMate = gs.isTeamGame && gs.controlledColor != active.color
    val mateName = if (playingForMate) {
        gs.players.firstOrNull { it.color == gs.controlledColor }?.name ?: gs.controlledColor.displayName
    } else null

    if (isRolling) {
        return "$turnLabel — Rolling..." to null
    }

    return when (gs.phase) {
        TurnPhase.WAITING_ROLL -> {
            val headline = if (mateName != null) {
                "$turnLabel for $mateName — Roll the Dice"
            } else {
                "$turnLabel — Roll the Dice"
            }
            headline to null
        }
        TurnPhase.SELECTING_MOVE -> {
            val hint = when {
                active.type == PlayerType.HUMAN && gs.rules.diceCount == 2 && gs.dicePool.size == 2 ->
                    "Pick a die & tap a glowing token"
                active.type == PlayerType.HUMAN ->
                    "Tap a glowing token"
                else ->
                    stripTurnPrefix(gs.statusMessage, active.name, turnLabel)
                        .ifBlank { "Choosing a move..." }
            }
            turnLabel to hint
        }
        TurnPhase.GAME_OVER -> "Match Complete" to gs.statusMessage.takeIf { it.isNotBlank() }
        else -> {
            val extra = stripTurnPrefix(gs.statusMessage, active.name, turnLabel)
            turnLabel to extra.takeIf { it.isNotBlank() }
        }
    }
}

private fun stripTurnPrefix(message: String, playerName: String, turnLabel: String): String {
    var cleaned = message.trim()
    val prefixes = listOf(
        "$turnLabel — ",
        "$turnLabel: ",
        "$turnLabel - ",
        "$turnLabel ",
        "${playerName}'s Turn — ",
        "${playerName}'s Turn: ",
        "Your Turn — ",
        "Your Turn: ",
        "Your Turn "
    )
    for (prefix in prefixes) {
        if (cleaned.startsWith(prefix, ignoreCase = true)) {
            cleaned = cleaned.removeRange(0, prefix.length).trim()
            break
        }
    }
    return cleaned
}

@Composable
private fun GameTopBar(
    gs: GameState,
    onBack: () -> Unit,
    onRulesPeek: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenPause: () -> Unit
) {
    val palette = LocalLudoPalette.current
    val topBarTitle = remember(
        gs.players.size,
        gs.rules.diceCount,
        gs.isTeamGame,
        gs.rules.crazyModeEnabled,
        gs.targetTokenCount,
        gs.rules.mustKillToEnterHome
    ) {
        formatGameTopBarTitle(gs)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("game_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to lobby", tint = Color.White)
        }

        Surface(
            onClick = onRulesPeek,
            shape = RoundedCornerShape(999.dp),
            color = palette.cardBg,
            border = BorderStroke(1.4.dp, GoldBright.copy(alpha = 0.65f)),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
                .testTag("game_rules_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = topBarTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onToggleSound, modifier = Modifier.testTag("game_sound_button")) {
            Icon(
                imageVector = if (gs.rules.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = "Toggle sound",
                tint = Color.White
            )
        }
        IconButton(onClick = onOpenPause, modifier = Modifier.testTag("game_pause_button")) {
            Icon(Icons.Rounded.Pause, contentDescription = "Pause menu", tint = GoldBright)
        }
    }
}

/**
 * Spacious player card placed beside its matching yard corner:
 * - Unused colors are hidden cleanly
 * - 20sp bold bright white player name
 * - Larger token progress circles, lock icon, and shield icon
 * - 18sp bold gold "Your Turn" status (all other text >= 14sp bright white or gold)
 */
@Composable
private fun PlayerStatusCard(
    slot: PlayerSlot?,
    gs: GameState,
    isRolling: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    if (slot == null) {
        Spacer(modifier = modifier)
        return
    }
    val palette = LocalLudoPalette.current
    val isActive = gs.activeColor == slot.color && gs.phase != TurnPhase.GAME_OVER
    val isFrozen = (gs.frozenTurns[slot.color] ?: 0) > 0
    val stats = gs.stats[slot.color]
    val kills = stats?.kills ?: 0
    val isLocked = gs.isHomeLocked(slot.color)
    val finishedCount = gs.pawns.count { it.color == slot.color && it.zone == PawnZone.FINISHED }
    val rank = stats?.finishRank ?: 0

    // Glowing pulsing border exclusively on the active player card (pure GPU alpha animation)
    val glowPulse = if (isActive) {
        val infinite = rememberInfiniteTransition(label = "player_card_glow")
        infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(720, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_a"
        )
    } else {
        null
    }

    val playingForMate = isActive && gs.isTeamGame && gs.controlledColor != slot.color
    val mateName = if (playingForMate) {
        gs.players.firstOrNull { it.color == gs.controlledColor }?.name ?: gs.controlledColor.displayName
    } else null
    val teamPrefix = if (gs.isTeamGame) {
        if (gs.teamOf(slot.color) == 0) "Team A · " else "Team B · "
    } else ""

    val isYourTurn = isActive && slot.type == PlayerType.HUMAN && gs.phase == TurnPhase.WAITING_ROLL && !isFrozen && !isRolling
    val statusText = when {
        isFrozen -> "FROZEN"
        playingForMate && gs.phase == TurnPhase.WAITING_ROLL -> "For $mateName"
        playingForMate -> "Move $mateName"
        rank > 0 && !gs.isTeamGame -> "Finished #$rank"
        finishedCount == gs.targetTokenCount && gs.isTeamGame -> "${teamPrefix}Done"
        isActive && isRolling -> "Rolling..."
        isYourTurn -> "Your Turn"
        isActive && gs.phase == TurnPhase.SELECTING_MOVE && slot.type == PlayerType.HUMAN -> "Move Token"
        isActive && slot.type == PlayerType.BOT -> "Robot Turn"
        else -> teamPrefix + if (slot.type == PlayerType.BOT) "Robot" else "Waiting"
    }

    val borderCol = when {
        isFrozen -> Color(0xFF4DD0E1)
        isActive -> GoldBright
        else -> palette.cardBorder.copy(alpha = 0.80f)
    }

    Box(
        modifier = modifier
            .heightIn(min = 90.dp)
            .testTag("player_card_${slot.color.name.lowercase()}")
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = glowPulse?.value ?: 0.85f }
                    .border(3.5.dp, slot.color.highlight.copy(alpha = 0.88f), RoundedCornerShape(18.dp))
                    .background(slot.color.primary.copy(alpha = 0.20f), RoundedCornerShape(18.dp))
            )
        }

        LeatherCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isActive) 2.dp else 0.dp),
            shape = RoundedCornerShape(16.dp),
            borderColor = borderCol,
            borderWidth = if (isActive || isFrozen) 2.4.dp else 1.4.dp,
            elevation = if (isActive) 8.dp else 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        when {
                            isFrozen -> Color(0xFF00838F).copy(alpha = 0.24f)
                            isActive -> slot.color.primary.copy(alpha = 0.22f)
                            else -> Color.Transparent
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Row 1: Compact color medallion + 20sp bold player name (+ optional rank)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val avatar: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(listOf(slot.color.highlight, slot.color.primary, slot.color.deep))
                                )
                                .border(
                                    width = 1.8.dp,
                                    color = if (isActive) GoldBright else Color.White.copy(alpha = 0.85f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isFrozen -> Icons.Rounded.AcUnit
                                    slot.type == PlayerType.BOT -> Icons.Rounded.SmartToy
                                    else -> Icons.Rounded.Person
                                },
                                contentDescription = slot.name,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    val nameRow: @Composable () -> Unit = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            if (rank > 0 && alignEnd) {
                                Text(
                                    text = "#$rank ",
                                    fontSize = 14.sp,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = slot.name,
                                fontSize = 20.sp,
                                lineHeight = 22.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (rank > 0 && !alignEnd) {
                                Text(
                                    text = " #$rank",
                                    fontSize = 14.sp,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (alignEnd) {
                        nameRow()
                        avatar()
                    } else {
                        avatar()
                        nameRow()
                    }
                }

                // Row 2: Larger token progress circles (1 to 8) + lock + larger shield & kill count
                val totalTokens = gs.targetTokenCount
                val gemSize = when {
                    totalTokens >= 7 -> 9.5.dp
                    totalTokens >= 5 -> 11.dp
                    else -> 14.dp
                }
                val gemGap = when {
                    totalTokens >= 7 -> 2.dp
                    totalTokens >= 5 -> 2.5.dp
                    else -> 3.5.dp
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gemGap)
                ) {
                    for (i in 0 until totalTokens) {
                        val done = i < finishedCount
                        Box(
                            modifier = Modifier
                                .size(gemSize)
                                .clip(CircleShape)
                                .background(if (done) slot.color.primary else Color.White.copy(alpha = 0.16f))
                                .border(
                                    width = if (done) 1.5.dp else 1.2.dp,
                                    color = if (done) GoldBright else Color.White.copy(alpha = 0.72f),
                                    shape = CircleShape
                                )
                        )
                    }
                    Spacer(Modifier.width(3.dp))
                    if (gs.rules.mustKillToEnterHome) {
                        Icon(
                            imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (isLocked) "Home locked" else "Home unlocked",
                            tint = if (isLocked) GoldBright else SuccessGreen,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Captures",
                        tint = GoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$kills",
                        fontSize = 14.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Row 3: Clear status text ("Your Turn" 18sp bold gold; all others >= 14sp white or gold)
                Text(
                    text = statusText,
                    fontSize = if (isYourTurn) 18.sp else 14.sp,
                    lineHeight = if (isYourTurn) 20.sp else 16.sp,
                    color = when {
                        isActive || rank > 0 -> GoldBright
                        else -> Color.White
                    },
                    fontWeight = if (isActive || isFrozen) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Single large 3D Dice Button dock for the active player (displays TWO large 3D dice in 2 Dice mode).
 * Displays "Your Turn — Roll the Dice" ONCE only with crisp >= 14sp bright white/gold typography.
 */
@Composable
private fun ActiveDiceDock(
    uiState: LudoUiState,
    gs: GameState,
    onDiceClick: () -> Unit,
    onDieSelected: (Int) -> Unit,
    onTogglePairMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLudoPalette.current
    val active = gs.activePlayer
    val isDual = gs.rules.diceCount == 2
    val isGameOver = gs.phase == TurnPhase.GAME_OVER
    val canRollHere = !isGameOver && gs.phase == TurnPhase.WAITING_ROLL && active.type == PlayerType.HUMAN
    val isRollingHere = !isGameOver && uiState.isDiceRolling
    val isSelectingPool = !isGameOver && gs.phase == TurnPhase.SELECTING_MOVE && gs.dicePool.isNotEmpty()
    val showDiePicker = isSelectingPool && active.type == PlayerType.HUMAN && isDual && gs.dicePool.size == 2
    val playable = if (showDiePicker) LudoEngine.getPlayableDieIndices(gs) else emptyList()
    val orderHint = if (showDiePicker) LudoEngine.analyzeTwoDiceOrder(gs) else null
    val hasPairChoice = !isGameOver &&
        gs.phase == TurnPhase.SELECTING_MOVE &&
        active.type == PlayerType.HUMAN &&
        gs.validMoves.any { it.isPairMove } &&
        gs.validMoves.any { !it.isPairMove }

    val lastFaces = uiState.lastDiceByColor[active.color] ?: List(gs.rules.diceCount) { 6 }
    val (headline, subtitle) = formatDiceDockHeadline(gs, isRollingHere)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnimatedVisibility(visible = orderHint != null) {
            orderHint?.let { hint ->
                Surface(
                    onClick = { onDieSelected(hint.recommendedDieIndex) },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.4.dp, GoldBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_hint_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = "Move order tip",
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = hint.message,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        LeatherCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_dice_dock"),
            shape = RoundedCornerShape(20.dp),
            borderColor = if (canRollHere) GoldBright else active.color.primary.copy(alpha = 0.88f),
            borderWidth = if (canRollHere) 2.5.dp else 1.8.dp,
            elevation = if (canRollHere) 10.dp else 5.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                active.color.primary.copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Single crisp turn headline (no duplicate "Your Turn — Roll the Dice")
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(active.color.primary)
                                .border(1.4.dp, Color.White, CircleShape)
                        )
                        Text(
                            text = headline,
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            color = if (canRollHere || (!isGameOver && active.type == PlayerType.HUMAN)) GoldBright else Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hasPairChoice) {
                        Surface(
                            onClick = onTogglePairMode,
                            shape = RoundedCornerShape(10.dp),
                            color = if (gs.preferPairMove) GoldBright else palette.chipBg,
                            border = BorderStroke(1.2.dp, GoldBright),
                            modifier = Modifier.testTag("toggle_pair_move_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = if (gs.preferPairMove) palette.onAccent else GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (gs.preferPairMove) "Pair ×2 (${gs.diceValue / 2})" else "Pair ×2",
                                    fontSize = 14.sp,
                                    color = if (gs.preferPairMove) palette.onAccent else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // ONE BIG 3D Dice Button (or TWO BIG 3D dice in 2 Dice mode)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (canRollHere) GoldBright.copy(alpha = 0.16f) else palette.chipBg.copy(alpha = 0.65f)
                        )
                        .border(
                            width = if (canRollHere) 2.2.dp else 1.2.dp,
                            color = if (canRollHere) GoldBright else palette.cardBorder.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = if (isDual) 4.dp else 6.dp, vertical = 4.dp)
                        .testTag("corner_dice_pad_${active.color.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDual) {
                        if (isSelectingPool) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                gs.dicePool.forEachIndexed { idx, value ->
                                    val isUsed = idx in gs.usedDiceIndices || idx in gs.skippedDiceIndices
                                    val isSelected = !isUsed && idx == gs.selectedDieIndex
                                    val isPlayable = !isUsed && idx in playable
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) GoldBright.copy(alpha = 0.24f) else Color.Transparent)
                                            .border(
                                                width = if (isSelected) 2.dp else 0.dp,
                                                color = if (isSelected) GoldBright else Color.Transparent,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .testTag("pick_die_chip_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        RealisticDice(
                                            faceValue = value,
                                            isRolling = false,
                                            isInteractive = active.type == PlayerType.HUMAN && !isUsed,
                                            accentColor = if (isPlayable) active.color.primary else Color.Gray,
                                            size = 68.dp,
                                            glowPadding = 8.dp,
                                            isDimmed = isUsed || (!isPlayable && !isSelected),
                                            onClick = { onDieSelected(idx) }
                                        )
                                        if (idx in gs.usedDiceIndices) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(SuccessGreen)
                                                    .border(1.2.dp, Color.White, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Used",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val faces = when {
                                isRollingHere && uiState.displayDiceFaces.size >= 2 -> uiState.displayDiceFaces.take(2)
                                lastFaces.size >= 2 -> lastFaces.take(2)
                                else -> listOf(lastFaces.firstOrNull() ?: 6, 6)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                faces.forEach { face ->
                                    RealisticDice(
                                        faceValue = face,
                                        isRolling = isRollingHere,
                                        isInteractive = canRollHere,
                                        accentColor = active.color.primary,
                                        size = 68.dp,
                                        glowPadding = 8.dp,
                                        onClick = onDiceClick
                                    )
                                }
                            }
                        }
                    } else {
                        val singleFace = when {
                            isRollingHere -> uiState.displayDiceFace
                            isSelectingPool -> gs.dicePool.first()
                            else -> lastFaces.firstOrNull() ?: 6
                        }
                        RealisticDice(
                            faceValue = singleFace,
                            isRolling = isRollingHere,
                            isInteractive = canRollHere,
                            accentColor = active.color.primary,
                            size = 82.dp,
                            glowPadding = 14.dp,
                            onClick = onDiceClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseMenuOverlay(
    gs: GameState,
    onResume: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHaptics: () -> Unit,
    onShowRules: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    val palette = LocalLudoPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.66f))
            .clickable(onClick = onResume)
            .testTag("pause_menu_overlay"),
        contentAlignment = Alignment.Center
    ) {
        LeatherCard(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clickable(enabled = false) {}
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            borderColor = palette.accent,
            borderWidth = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .border(1.6.dp, palette.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Pause, null, tint = palette.accent, modifier = Modifier.size(30.dp))
                }
                Text("Game Paused", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)

                HorizontalDivider(color = palette.divider)

                PauseToggleRow(
                    icon = if (gs.rules.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    label = "Sound Effects",
                    checked = gs.rules.soundEnabled,
                    onCheckedChange = { onToggleSound() }
                )
                PauseToggleRow(
                    icon = if (gs.rules.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                    label = "Music",
                    checked = gs.rules.musicEnabled,
                    onCheckedChange = { onToggleMusic() }
                )
                PauseToggleRow(
                    icon = Icons.Rounded.Vibration,
                    label = "Vibration",
                    checked = gs.rules.hapticsEnabled,
                    onCheckedChange = { onToggleHaptics() }
                )

                HorizontalDivider(color = palette.divider)

                GoldPrimaryButton(
                    onClick = onResume,
                    testTag = "pause_resume_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Rounded.PlayArrow, null, tint = palette.onAccent, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Resume", style = MaterialTheme.typography.titleMedium, color = palette.onAccent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onShowRules,
                        shape = RoundedCornerShape(14.dp),
                        color = palette.chipBg,
                        border = BorderStroke(1.dp, palette.chipBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pause_rules_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Tune, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Rules", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        }
                    }
                    Surface(
                        onClick = onRestart,
                        shape = RoundedCornerShape(14.dp),
                        color = palette.chipBg,
                        border = BorderStroke(1.dp, palette.chipBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pause_restart_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Restart", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        }
                    }
                }

                TextButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("pause_home_button")
                ) {
                    Icon(Icons.Rounded.Home, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Back to Home", color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PauseToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalLudoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (checked) palette.accent else palette.textSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                checkedBorderColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.chipBg,
                uncheckedBorderColor = palette.chipBorder
            )
        )
    }
}

private data class ConfettiPiece(
    val xFrac: Float,
    val startYFrac: Float,
    val speed: Float,
    val width: Float,
    val height: Float,
    val drift: Float,
    val color: Color,
    val spin: Float
)

@Composable
private fun VictoryOverlay(
    gameState: GameState,
    onRematch: () -> Unit,
    onLobby: () -> Unit
) {
    val palette = LocalLudoPalette.current
    val ranked = gameState.finishOrder.mapNotNull { color ->
        gameState.players.firstOrNull { it.color == color }
    }
    val infinite = rememberInfiniteTransition(label = "victory_celebration")
    val confettiProgressState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall"
    )
    val raySpinState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "trophy_rays"
    )
    val confetti = remember {
        val rng = Random(42)
        val colors = listOf(
            Color(0xFFFFD54F),
            Color(0xFFFF3855),
            Color(0xFF1BD17E),
            Color(0xFF2FA4FF),
            Color(0xFFFFF4C2),
            Color(0xFFFF8F3F)
        )
        List(44) {
            ConfettiPiece(
                xFrac = rng.nextFloat(),
                startYFrac = rng.nextFloat(),
                speed = 0.7f + rng.nextFloat() * 0.9f,
                width = 8f + rng.nextFloat() * 10f,
                height = 5f + rng.nextFloat() * 6f,
                drift = (rng.nextFloat() - 0.5f) * 38f,
                color = colors[it % colors.size],
                spin = if (it % 2 == 0) 1f else -1f
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .testTag("victory_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Falling multicolor confetti celebration (reads animation strictly inside draw phase!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val confettiProgress = confettiProgressState.value
            val w = size.width
            val h = size.height
            confetti.forEach { p ->
                val yFrac = (p.startYFrac + confettiProgress * p.speed) % 1.15f - 0.08f
                val cx = p.xFrac * w + sin((confettiProgress * 2.0 * PI) + p.startYFrac * 6.0).toFloat() * p.drift
                val cy = yFrac * h
                rotate(degrees = (confettiProgress * 360f * p.spin), pivot = Offset(cx, cy)) {
                    drawRect(
                        color = p.color.copy(alpha = 0.9f),
                        topLeft = Offset(cx - p.width / 2f, cy - p.height / 2f),
                        size = Size(p.width, p.height)
                    )
                }
            }
        }

        LeatherCard(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            borderColor = palette.accent,
            borderWidth = 2.2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = raySpinState.value }
                            .drawWithCache {
                                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                val r = size.minDimension * 0.5f
                                val rays = (0 until 10).map { i ->
                                    val a1 = (i * 2.0 * PI / 10).toFloat()
                                    val a2 = a1 + 0.24f
                                    Path().apply {
                                        moveTo(c.x, c.y)
                                        lineTo(c.x + cos(a1) * r, c.y + sin(a1) * r)
                                        lineTo(c.x + cos(a2) * r, c.y + sin(a2) * r)
                                        close()
                                    }
                                }
                                val rayColor = palette.accent.copy(alpha = 0.26f)
                                onDrawBehind {
                                    rays.forEach { drawPath(it, rayColor) }
                                }
                            }
                    )
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Winner trophy",
                        tint = palette.accent,
                        modifier = Modifier.size(60.dp)
                    )
                }
                Text(
                    text = if (gameState.winningTeam != null) {
                        val tName = if (gameState.winningTeam == 0) "Team A" else "Team B"
                        "$tName Victory!"
                    } else {
                        "Royal Victory"
                    },
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                if (gameState.winningTeam != null) {
                    val mates = gameState.players.filter { gameState.teamOf(it.color) == gameState.winningTeam }
                    Text(
                        text = "${mates.joinToString(" + ") { it.name }} win together!",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                } else {
                    ranked.firstOrNull()?.let { winner ->
                        Text(
                            text = "${winner.name} claims the Crown!",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ranked.forEachIndexed { idx, slot ->
                        val st = gameState.stats[slot.color]
                        val displayRank = if (gameState.winningTeam != null) {
                            if (gameState.teamOf(slot.color) == gameState.winningTeam) 1 else 2
                        } else {
                            idx + 1
                        }
                        val isWinnerRow = displayRank == 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isWinnerRow) palette.accentSoft else palette.chipBg)
                                .border(
                                    1.dp,
                                    if (isWinnerRow) palette.accent else palette.chipBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#$displayRank",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isWinnerRow) palette.accent else palette.textSecondary,
                                modifier = Modifier.width(34.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(slot.color.primary)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = slot.name + if (gameState.winningTeam != null) {
                                    if (gameState.teamOf(slot.color) == 0) " (Team A)" else " (Team B)"
                                } else "",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${st?.kills ?: 0} Kills · ${st?.sixesRolled ?: 0} Sixes",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                GoldPrimaryButton(
                    onClick = onRematch,
                    testTag = "rematch_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Rounded.Casino, null, tint = palette.onAccent)
                    Spacer(Modifier.width(8.dp))
                    Text("Rematch", style = MaterialTheme.typography.titleMedium, color = palette.onAccent)
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = onLobby, modifier = Modifier.testTag("victory_lobby_button")) {
                    Text("Back to Lobby", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PeekLine(label: String, value: String) {
    val palette = LocalLudoPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, textAlign = TextAlign.End)
    }
}
