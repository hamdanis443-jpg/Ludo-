package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BoardThemeStyle
import com.example.model.DoubleCaptureMode
import com.example.model.LobbyCategory
import com.example.model.PlayStyle
import com.example.model.PlayerColor
import com.example.model.PlayerSlot
import com.example.model.PlayerType
import com.example.model.RulePreset
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LeatherCard
import com.example.ui.components.WalnutBackdrop
import com.example.ui.theme.LocalLudoPalette
import com.example.ui.theme.appPaletteFor
import com.example.viewmodel.LudoUiState
import com.example.viewmodel.LudoViewModel

@Composable
fun HomeScreen(
    uiState: LudoUiState,
    onSelectCategory: (LobbyCategory) -> Unit,
    onSelectRobotOpponents: (Int) -> Unit,
    onSelectPlayersOnlyCount: (Int) -> Unit,
    onSelectMixedSeatCount: (Int) -> Unit,
    onToggleMixedSeatRole: (PlayerColor) -> Unit,
    onApplyMixedTeamCombo: (Boolean) -> Unit,
    onRenameSlot: (PlayerColor, String) -> Unit,
    onSelectRulePreset: (RulePreset) -> Unit,
    onSelectBoardTheme: (BoardThemeStyle) -> Unit,
    onOpenRules: () -> Unit,
    onPlayClick: () -> Unit,
    onBackToHub: (() -> Unit)? = null,
    onResumeGame: (() -> Unit)? = null,
    onOpenHowToPlay: (() -> Unit)? = null
) {
    if (onBackToHub != null) {
        BackHandler(onBack = onBackToHub)
    }
    val palette = LocalLudoPalette.current
    var editingSlot by remember { mutableStateOf<PlayerSlot?>(null) }
    var expandedCategory by remember { mutableStateOf<LobbyCategory?>(uiState.lobbyCategory) }
    val activePreset = uiState.rules.detectedPreset()
    val previewSlots = remember(
        uiState.lobbyCategory,
        uiState.robotOpponents,
        uiState.playersOnlyCount,
        uiState.mixedSeatCount,
        uiState.configuredSlots
    ) {
        LudoViewModel.resolveActiveSlots(uiState)
    }
    val isTeamPreviewActive = uiState.rules.playStyle == PlayStyle.TEAM && previewSlots.size == 4

    WalnutBackdrop(boardTheme = uiState.rules.boardTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onBackToHub != null || onOpenHowToPlay != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (onBackToHub != null) {
                            Surface(
                                onClick = onBackToHub,
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cardBg.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, palette.cardBorder.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("ludo_back_to_hub_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to Games Hub",
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "All Games",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.width(4.dp))
                        }

                        if (onOpenHowToPlay != null) {
                            Surface(
                                onClick = onOpenHowToPlay,
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cardBg.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("ludo_how_to_play_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MenuBook,
                                        contentDescription = "How to Play",
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "How to Play",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                HeroBannerCard(
                    matches = uiState.lifetimeStats.matchesPlayed,
                    kills = uiState.lifetimeStats.totalKills,
                    wins = uiState.lifetimeStats.humanWins,
                    themeBg = palette.bgBottom,
                    onOpenRules = onOpenRules
                )

                // Quick Theme Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    BoardThemeStyle.entries.forEach { style ->
                        val themePal = appPaletteFor(style)
                        val selected = uiState.rules.boardTheme == style
                        Surface(
                            onClick = { onSelectBoardTheme(style) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) palette.accentSoft else palette.chipBg,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.cardActiveBorder else palette.chipBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_chip_${style.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(themePal.bgCenter)
                                        .border(1.dp, themePal.accent, CircleShape)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = style.title.substringBefore(" "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.textPrimary else palette.textSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 3 SEPARATE EXPANDABLE MODE MENUS (Only 1 open at a time)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 1. ROBOT
                    ExpandableModeCard(
                        icon = Icons.Rounded.SmartToy,
                        title = "Robot",
                        subtitle = "1 vs ${uiState.robotOpponents} Robot${if (uiState.robotOpponents > 1) "s" else ""}",
                        isSelected = uiState.lobbyCategory == LobbyCategory.ROBOT,
                        isExpanded = expandedCategory == LobbyCategory.ROBOT,
                        testTag = "lobby_category_robot",
                        onHeaderClick = {
                            if (expandedCategory == LobbyCategory.ROBOT) {
                                expandedCategory = null
                            } else {
                                expandedCategory = LobbyCategory.ROBOT
                                onSelectCategory(LobbyCategory.ROBOT)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 2, 3).forEach { botCount ->
                                val selected = uiState.lobbyCategory == LobbyCategory.ROBOT && uiState.robotOpponents == botCount
                                ModeOptionChip(
                                    label = if (botCount == 1) "1 vs 1\nRobot" else "1 vs $botCount\nRobots",
                                    selected = selected,
                                    testTag = "robot_option_${botCount}",
                                    onClick = { onSelectRobotOpponents(botCount) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 2. PLAYERS
                    ExpandableModeCard(
                        icon = Icons.Rounded.Group,
                        title = "Players",
                        subtitle = "${uiState.playersOnlyCount} Players · Same Phone",
                        isSelected = uiState.lobbyCategory == LobbyCategory.PLAYERS,
                        isExpanded = expandedCategory == LobbyCategory.PLAYERS,
                        testTag = "lobby_category_players",
                        onHeaderClick = {
                            if (expandedCategory == LobbyCategory.PLAYERS) {
                                expandedCategory = null
                            } else {
                                expandedCategory = LobbyCategory.PLAYERS
                                onSelectCategory(LobbyCategory.PLAYERS)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(2, 3, 4).forEach { count ->
                                val selected = uiState.lobbyCategory == LobbyCategory.PLAYERS && uiState.playersOnlyCount == count
                                ModeOptionChip(
                                    label = "$count\nPlayers",
                                    selected = selected,
                                    testTag = "players_option_${count}",
                                    onClick = { onSelectPlayersOnlyCount(count) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 3. PLAYERS + ROBOTS
                    val mixedPreview = if (uiState.lobbyCategory == LobbyCategory.MIXED) previewSlots else {
                        LudoViewModel.resolveActiveSlots(uiState.copy(lobbyCategory = LobbyCategory.MIXED))
                    }
                    val mixedHumans = mixedPreview.count { it.type == PlayerType.HUMAN }
                    val mixedBots = mixedPreview.count { it.type == PlayerType.BOT }
                    ExpandableModeCard(
                        icon = Icons.Rounded.Groups,
                        title = "Players + Robots",
                        subtitle = "${uiState.mixedSeatCount} Seats · $mixedHumans Player${if (mixedHumans > 1) "s" else ""}, $mixedBots Robot${if (mixedBots > 1) "s" else ""}",
                        isSelected = uiState.lobbyCategory == LobbyCategory.MIXED,
                        isExpanded = expandedCategory == LobbyCategory.MIXED,
                        testTag = "lobby_category_mixed",
                        onHeaderClick = {
                            if (expandedCategory == LobbyCategory.MIXED) {
                                expandedCategory = null
                            } else {
                                expandedCategory = LobbyCategory.MIXED
                                onSelectCategory(LobbyCategory.MIXED)
                            }
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Total Seats:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textSecondary
                                )
                                listOf(2, 3, 4).forEach { seats ->
                                    val selected = uiState.mixedSeatCount == seats
                                    Surface(
                                        onClick = { onSelectMixedSeatCount(seats) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) palette.accent else palette.chipBg,
                                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.chipBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mixed_seats_$seats")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$seats Seats",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) palette.onAccent else palette.textPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            // Quick team formation buttons when 4-seat Team mode is active
                            if (uiState.rules.playStyle == PlayStyle.TEAM && uiState.mixedSeatCount == 4) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { onApplyMixedTeamCombo(true) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.accentSoft,
                                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("team_combo_pp_rr")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "P+P vs R+R",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { onApplyMixedTeamCombo(false) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.accentSoft,
                                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("team_combo_pr_pr")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "P+R vs P+R",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Per-seat Player / Robot selector rows
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                mixedPreview.forEach { slot ->
                                    MixedSeatRow(
                                        slot = slot,
                                        isTeamMode = uiState.rules.playStyle == PlayStyle.TEAM && uiState.mixedSeatCount == 4,
                                        onSetRole = { wantBot ->
                                            val isBot = slot.type == PlayerType.BOT
                                            if (isBot != wantBot) onToggleMixedSeatRole(slot.color)
                                        },
                                        onEditName = { editingSlot = slot }
                                    )
                                }
                            }

                            uiState.lobbyNotice?.let { notice ->
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("lobby_notice_text")
                                )
                            }
                        }
                    }

                    // 4. SETTINGS (prominent big button matching Robot / Players / Players + Robots)
                    LeatherCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = palette.cardBorder.copy(alpha = 0.9f),
                        borderWidth = 1.2.dp,
                        elevation = 5.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenRules)
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("home_big_settings_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.accentSoft)
                                    .border(1.2.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Settings",
                                    tint = palette.accent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${uiState.rules.boardTheme.title} · ${if (uiState.rules.diceCount == 2) "2 Dice" else "1 Dice"} · ${uiState.rules.gameSpeed.label} Speed",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = palette.accent
                            )
                        }
                    }
                }

                // Team Pairing Preview right before Start Game
                if (uiState.rules.playStyle == PlayStyle.TEAM) {
                    if (isTeamPreviewActive) {
                        TeamPreviewCard(slots = previewSlots)
                    } else {
                        LeatherCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = palette.accent.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Team Play works with 4 seats — this ${previewSlots.size}-seat match will use Solo Play.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }

                // House Rules Quick Summary & Customize Card
                LeatherCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "House Rules",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                            }
                            Surface(
                                onClick = onOpenRules,
                                shape = RoundedCornerShape(12.dp),
                                color = palette.accentSoft,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("customize_rules_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = "Customize Rules",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Settings",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(RulePreset.DESI_PRO, RulePreset.CLASSIC, RulePreset.FAST_PARTY).forEach { preset ->
                                val selected = activePreset == preset
                                Surface(
                                    onClick = { onSelectRulePreset(preset) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) palette.accent else palette.chipBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) palette.accent else palette.chipBorder
                                    ),
                                    modifier = Modifier.testTag("rule_preset_${preset.name.lowercase()}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                                        Text(
                                            text = preset.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) palette.onAccent else palette.textPrimary
                                        )
                                        Text(
                                            text = preset.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) palette.onAccent.copy(alpha = 0.78f) else palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RuleStatusPill(
                                icon = Icons.Rounded.Shield,
                                label = if (isTeamPreviewActive) "Team Play" else "Solo Play",
                                active = isTeamPreviewActive
                            )
                            RuleStatusPill(
                                icon = Icons.Rounded.Casino,
                                label = if (uiState.rules.diceCount == 2) "2 Dice Mode" else "1 Dice Mode",
                                active = uiState.rules.diceCount == 2
                            )
                            RuleStatusPill(
                                icon = Icons.Rounded.Lock,
                                label = if (uiState.rules.mustKillToEnterHome) "Capture for Home: ON" else "Capture for Home: OFF",
                                active = uiState.rules.mustKillToEnterHome
                            )
                            RuleStatusPill(
                                icon = Icons.Rounded.Block,
                                label = if (uiState.rules.canJumpOverDouble) "Jump Double: ON" else "Blockade Wall",
                                active = !uiState.rules.canJumpOverDouble
                            )
                            RuleStatusPill(
                                icon = Icons.Rounded.Shield,
                                label = when (uiState.rules.doubleCaptureMode) {
                                    DoubleCaptureMode.DOUBLE_ONLY -> "Double Shield"
                                    DoubleCaptureMode.SINGLE_KILLS_ONE -> "Capture 1"
                                    DoubleCaptureMode.SINGLE_KILLS_ALL -> "Capture All"
                                },
                                active = uiState.rules.doubleCaptureMode == DoubleCaptureMode.DOUBLE_ONLY
                            )
                        }
                    }
                }

                // Resume saved match button (auto-saved)
                if (uiState.hasSavedGame && onResumeGame != null) {
                    Surface(
                        onClick = onResumeGame,
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF157A4E),
                        border = BorderStroke(1.6.dp, Color(0xFF8BE8BE)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ludo_resume_button")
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
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Resume Game",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Start Game CTA
                GoldPrimaryButton(
                    onClick = onPlayClick,
                    testTag = "play_match_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Spacer(Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTeamPreviewActive) "Start Game · Team" else "Start Game (${previewSlots.size}P)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.onAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                }

                Spacer(Modifier.height(10.dp))
            }
        }
    }

    editingSlot?.let { slot ->
        var text by remember(slot) { mutableStateOf(slot.name) }
        AlertDialog(
            onDismissRequest = { editingSlot = null },
            containerColor = palette.cardBgElevated,
            titleContentColor = palette.textPrimary,
            title = {
                Text(
                    text = "Rename ${slot.color.displayName} Seat",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 14) text = it },
                    singleLine = true,
                    label = { Text("Player Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.cardActiveBorder,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.accent,
                        unfocusedLabelColor = palette.textSecondary
                    ),
                    modifier = Modifier.testTag("rename_player_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameSlot(slot.color, text.trim().ifBlank { slot.color.defaultName })
                        editingSlot = null
                    }
                ) {
                    Text("Save", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSlot = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ExpandableModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isExpanded: Boolean,
    testTag: String,
    onHeaderClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalLudoPalette.current
    LeatherCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isSelected) palette.accent else palette.cardBorder,
        borderWidth = if (isSelected) 2.dp else 1.dp,
        elevation = if (isSelected) 8.dp else 3.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHeaderClick)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) palette.accentSoft else palette.chipBg)
                        .border(
                            1.2.dp,
                            if (isSelected) palette.accent.copy(alpha = 0.85f) else palette.chipBorder,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.accent)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Selected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
                    tint = if (isSelected) palette.accent else palette.textSecondary
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = palette.divider)
                    Box(modifier = Modifier.padding(14.dp)) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeOptionChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLudoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.accent else palette.chipBg,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) palette.accent else palette.chipBorder
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.onAccent else palette.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                lineHeight = 16.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun MixedSeatRow(
    slot: PlayerSlot,
    isTeamMode: Boolean,
    onSetRole: (Boolean) -> Unit,
    onEditName: () -> Unit
) {
    val palette = LocalLudoPalette.current
    val teamLabel = if (isTeamMode) {
        when (slot.color) {
            PlayerColor.RED, PlayerColor.YELLOW -> "A"
            PlayerColor.GREEN, PlayerColor.BLUE -> "B"
        }
    } else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.chipBg.copy(alpha = 0.72f))
            .border(1.dp, palette.chipBorder, RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(slot.color.highlight, slot.color.primary, slot.color.deep)))
                .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (teamLabel != null) {
                Text(teamLabel, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = slot.name,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = slot.color.displayName + if (teamLabel != null) " · Team $teamLabel" else "",
                style = MaterialTheme.typography.labelSmall,
                color = slot.color.primary
            )
        }
        IconButton(onClick = onEditName, modifier = Modifier.testTag("rename_seat_${slot.color.name.lowercase()}")) {
            Icon(Icons.Outlined.Edit, contentDescription = "Rename ${slot.name}", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(palette.cardBg)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(9.dp))
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val isHuman = slot.type == PlayerType.HUMAN
            Surface(
                onClick = { onSetRole(false) },
                shape = RoundedCornerShape(7.dp),
                color = if (isHuman) palette.accent else Color.Transparent,
                modifier = Modifier.testTag("seat_human_${slot.color.name.lowercase()}")
            ) {
                Text(
                    text = "Player",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isHuman) palette.onAccent else palette.textSecondary,
                    fontWeight = if (isHuman) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            Surface(
                onClick = { onSetRole(true) },
                shape = RoundedCornerShape(7.dp),
                color = if (!isHuman) palette.accent else Color.Transparent,
                modifier = Modifier.testTag("seat_robot_${slot.color.name.lowercase()}")
            ) {
                Text(
                    text = "Robot",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!isHuman) palette.onAccent else palette.textSecondary,
                    fontWeight = if (!isHuman) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun TeamPreviewCard(slots: List<PlayerSlot>) {
    val palette = LocalLudoPalette.current
    val teamA = slots.filter { it.color == PlayerColor.RED || it.color == PlayerColor.YELLOW }
    val teamB = slots.filter { it.color == PlayerColor.GREEN || it.color == PlayerColor.BLUE }

    LeatherCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("team_preview_card"),
        borderColor = palette.accent,
        borderWidth = 1.4.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Shield, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Text("Team Pairs", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            TeamPreviewRow("Team A", teamA)
            HorizontalDivider(color = palette.divider)
            TeamPreviewRow("Team B", teamB)
        }
    }
}

@Composable
private fun TeamPreviewRow(label: String, members: List<PlayerSlot>) {
    val palette = LocalLudoPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = palette.accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(54.dp)
        )
        members.forEachIndexed { idx, slot ->
            if (idx > 0) {
                Text("+", style = MaterialTheme.typography.titleMedium, color = palette.textSecondary)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.chipBg)
                    .border(1.dp, slot.color.primary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(slot.color.primary)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slot.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (slot.type == PlayerType.BOT) "Robot" else "Player",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    matches: Int,
    kills: Int,
    wins: Int,
    themeBg: Color,
    onOpenRules: () -> Unit
) {
    val palette = LocalLudoPalette.current
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(198.dp)
            .shadow(16.dp, shape, ambientColor = palette.accent.copy(alpha = 0.45f), spotColor = palette.accent.copy(alpha = 0.45f))
            .clip(shape)
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    listOf(palette.accent, Color(0xFFFFF4C2), palette.accent.copy(alpha = 0.75f), palette.accent)
                ),
                shape = shape
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_home_hero),
            contentDescription = "Ludo board with glossy jewel pawns",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x28081433),
                            Color(0x880B1A42),
                            themeBg.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        IconButton(
            onClick = onOpenRules,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .testTag("home_settings_button")
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0x990B1A2E))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Game Rules & Settings",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val heroTitleColor = if (palette.isLight) palette.textPrimary else Color.White
            val heroSubColor = if (palette.isLight) palette.textSecondary else Color(0xFFD5E3F2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "PREMIUM EDITION",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
            }
            Text(
                text = "Royal Ludo",
                style = MaterialTheme.typography.displayMedium,
                color = heroTitleColor
            )
            if (matches > 0) {
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MiniStatBadge(Icons.Rounded.EmojiEvents, "$wins Wins", heroTitleColor)
                    MiniStatBadge(Icons.Rounded.Casino, "$matches Games", heroTitleColor)
                    MiniStatBadge(Icons.Rounded.Shield, "$kills Captures", heroTitleColor)
                }
            } else {
                Text(
                    text = "1–4 Players · Smart Robots · Team & Pro Rules",
                    style = MaterialTheme.typography.bodyMedium,
                    color = heroSubColor
                )
            }
        }
    }
}

@Composable
private fun MiniStatBadge(icon: ImageVector, text: String, textColor: Color) {
    val palette = LocalLudoPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = textColor)
    }
}

@Composable
private fun RuleStatusPill(
    icon: ImageVector,
    label: String,
    active: Boolean
) {
    val palette = LocalLudoPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) palette.accentSoft else palette.chipBg)
            .border(
                1.dp,
                if (active) palette.accent.copy(alpha = 0.65f) else palette.chipBorder,
                RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (active) palette.accent else palette.textSecondary,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) palette.textPrimary else palette.textSecondary,
            fontWeight = FontWeight.SemiBold
        )
    }
}
