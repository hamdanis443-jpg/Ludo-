package com.example.chess.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.engine.ChessAI
import com.example.chess.model.ChessMode
import com.example.chess.model.ChessTheme
import com.example.chess.model.ChessTimerPreset
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.model.PlayerColorChoice
import com.example.chess.ui.components.drawChessPiece
import com.example.chess.viewmodel.ChessUiState
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep

@Composable
fun ChessLobbyScreen(
    uiState: ChessUiState,
    onBackToHub: () -> Unit,
    onSelectMode: (ChessMode) -> Unit,
    onSelectRobotLevel: (Int) -> Unit,
    onSelectTimerPreset: (ChessTimerPreset) -> Unit,
    onSelectColorChoice: (PlayerColorChoice) -> Unit,
    onSelectTheme: (ChessTheme) -> Unit,
    onStartGame: () -> Unit,
    onOpenLearn: () -> Unit,
    onResumeGame: (() -> Unit)? = null
) {
    BackHandler(onBack = onBackToHub)

    val bgBrush = chessBackdropBrush(uiState.theme)
    val cardBg = Color(0xFF0D2856)
    val chipBg = Color(0xFF163A73)
    val textPrimary = Color(0xFFFDF8EE)
    val textSecondary = Color(0xFFB8CCE8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row with Back button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToHub,
                    modifier = Modifier.testTag("chess_lobby_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Games Hub",
                        tint = textPrimary
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Royal Chess",
                        style = MaterialTheme.typography.headlineSmall,
                        color = textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Offline chess with robot, review & lessons",
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                }
                Canvas(modifier = Modifier.size(44.dp)) {
                    drawChessPiece(
                        type = PieceType.KING,
                        color = PieceColor.WHITE,
                        center = Offset(size.width / 2f, size.height * 0.56f),
                        cellSize = size.width * 0.92f
                    )
                }
            }

            // Theme toggle: Royal Blue / Wooden
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleSmall,
                        color = textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(4.dp))
                    ChessTheme.entries.forEach { t ->
                        val selected = uiState.theme == t
                        val swatchColor = if (t == ChessTheme.ROYAL_BLUE) Color(0xFF28559E) else Color(0xFF9E6B3F)
                        Surface(
                            onClick = { onSelectTheme(t) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) GoldBright.copy(alpha = 0.22f) else chipBg,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) GoldBright else GoldBright.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("chess_theme_${t.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.dp, GoldBright, CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = t.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) textPrimary else textSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 3 Modes: Player vs Player, Player vs Robot, Learn Chess
            Text(
                text = "Choose Mode",
                style = MaterialTheme.typography.titleMedium,
                color = textPrimary,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ChessModeCard(
                    icon = Icons.Rounded.SmartToy,
                    title = "Player vs Robot",
                    subtitle = "Play offline against 7 skill levels",
                    selected = uiState.mode == ChessMode.PVE,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    testTag = "chess_mode_pve",
                    onClick = { onSelectMode(ChessMode.PVE) }
                )
                ChessModeCard(
                    icon = Icons.Rounded.Group,
                    title = "Player vs Player",
                    subtitle = "Two players on the same phone",
                    selected = uiState.mode == ChessMode.PVP,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    testTag = "chess_mode_pvp",
                    onClick = { onSelectMode(ChessMode.PVP) }
                )
                ChessModeCard(
                    icon = Icons.Rounded.School,
                    title = "Learn Chess",
                    subtitle = "Animated lessons, rules & mini puzzles",
                    selected = uiState.mode == ChessMode.LEARN,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    testTag = "chess_mode_learn",
                    onClick = {
                        onSelectMode(ChessMode.LEARN)
                        onOpenLearn()
                    }
                )
            }

            // Robot Difficulty (1 to 7 stars) & Color picker when PvE selected
            AnimatedVisibility(visible = uiState.mode == ChessMode.PVE) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f))
                ) {
                    val profile = ChessAI.profileFor(uiState.robotLevel)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Robot Level",
                                style = MaterialTheme.typography.titleMedium,
                                color = textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = GoldBright.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "${uiState.robotLevel}★ · ${profile.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // 7 Star buttons with >= 48.dp touch target height
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            (1..7).forEach { star ->
                                val filled = star <= uiState.robotLevel
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (star == uiState.robotLevel) GoldBright.copy(alpha = 0.18f) else Color.Transparent)
                                        .clickable { onSelectRobotLevel(star) }
                                        .testTag("chess_robot_star_$star"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "Robot level $star",
                                            tint = if (filled) GoldBright else textSecondary.copy(alpha = 0.55f),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = "$star",
                                            fontSize = 10.sp,
                                            color = if (filled) GoldBright else textSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = profile.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Side picker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerColorChoice.entries.forEach { choice ->
                                val selected = uiState.colorChoice == choice
                                Surface(
                                    onClick = { onSelectColorChoice(choice) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) GoldBright.copy(alpha = 0.22f) else chipBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) GoldBright else GoldBright.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("chess_color_${choice.name.lowercase()}")
                                ) {
                                    Text(
                                        text = choice.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) textPrimary else textSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Timer selector (default No Timer)
            AnimatedVisibility(visible = uiState.mode != ChessMode.LEARN) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Timer",
                                style = MaterialTheme.typography.titleMedium,
                                color = textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChessTimerPreset.entries.forEach { preset ->
                                val selected = uiState.timerPreset == preset
                                Surface(
                                    onClick = { onSelectTimerPreset(preset) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) GoldBright.copy(alpha = 0.24f) else chipBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) GoldBright else GoldBright.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("chess_timer_${preset.name.lowercase()}")
                                ) {
                                    Text(
                                        text = if (preset == ChessTimerPreset.NONE) "Off" else preset.label.replace(" min", "m"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) textPrimary else textSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (uiState.timerPreset == ChessTimerPreset.NONE) {
                                "Selected: No Timer (relaxed play)"
                            } else {
                                "Selected: ${uiState.timerPreset.label} per player"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Resume saved Chess match button (auto-saved)
            if (uiState.hasSavedGame && onResumeGame != null) {
                Surface(
                    onClick = onResumeGame,
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF157A4E),
                    border = BorderStroke(1.6.dp, Color(0xFF8BE8BE)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chess_resume_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 15.dp, horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Resume Game",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Primary Start button
            GoldPrimaryButton(
                onClick = {
                    if (uiState.mode == ChessMode.LEARN) onOpenLearn() else onStartGame()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chess_start_button")
            ) {
                Icon(
                    imageVector = if (uiState.mode == ChessMode.LEARN) Icons.Rounded.School else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF1F1302),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (uiState.mode == ChessMode.LEARN) "Open Lessons" else "Start Chess",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1F1302)
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ChessModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) GoldBright else GoldBright.copy(alpha = 0.28f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) Brush.linearGradient(listOf(GoldBright, AntiqueGold, GoldDeep))
                        else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.06f)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color(0xFF1F1302) else GoldBright,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )
            }
        }
    }
}

fun chessBackdropBrush(@Suppress("UNUSED_PARAMETER") theme: ChessTheme): Brush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0A214A),
        Color(0xFF123673),
        Color(0xFF081B3E),
        Color(0xFF051128)
    )
)
