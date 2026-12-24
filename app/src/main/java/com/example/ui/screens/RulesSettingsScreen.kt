package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BoardThemeStyle
import com.example.model.BotDifficulty
import com.example.model.DoubleCaptureMode
import com.example.model.GameSpeed
import com.example.model.LudoRules
import com.example.model.OpenGotiRule
import com.example.model.RulePreset
import com.example.model.ThreeSixesPenalty
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LeatherCard
import com.example.ui.components.WalnutBackdrop
import com.example.ui.theme.LocalLudoPalette
import com.example.ui.theme.appPaletteFor

private enum class SettingsTab(val label: String, val icon: ImageVector) {
    RULES("Rules", Icons.Rounded.Shield),
    FLOW("Dice & Flow", Icons.Rounded.Casino),
    LOOK("Look & Sound", Icons.Rounded.Palette)
}

@Composable
fun RulesSettingsScreen(
    rules: LudoRules,
    onUpdateRules: (LudoRules) -> Unit,
    onSelectPreset: (RulePreset) -> Unit,
    onBack: () -> Unit,
    onOpenHowToPlay: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val palette = LocalLudoPalette.current
    val activePreset = rules.detectedPreset()
    var activeTab by remember { mutableStateOf(SettingsTab.RULES) }

    WalnutBackdrop(boardTheme = rules.boardTheme) {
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
            ) {
                // Clean Minimal Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("rules_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Preset: ${activePreset.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    if (onOpenHowToPlay != null) {
                        IconButton(
                            onClick = onOpenHowToPlay,
                            modifier = Modifier.testTag("settings_how_to_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = "How to Play",
                                tint = palette.accent
                            )
                        }
                    }
                    Surface(
                        onClick = { onSelectPreset(RulePreset.CLASSIC) },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.chipBg,
                        border = BorderStroke(1.dp, palette.chipBorder),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("reset_rules_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                        }
                    }
                }

                // Quick Preset Pills (Always visible at top)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(RulePreset.DESI_PRO, RulePreset.CLASSIC, RulePreset.FAST_PARTY).forEach { preset ->
                        val selected = activePreset == preset
                        Surface(
                            onClick = { onSelectPreset(preset) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) palette.accent else palette.cardBg,
                            border = BorderStroke(1.2.dp, if (selected) palette.accent else palette.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_preset_${preset.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 3-Tab Segmented Bar (eliminates long confusing scroll walls!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.chipBg)
                        .border(1.dp, palette.chipBorder, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.cardBgElevated else palette.chipBg,
                            border = if (selected) BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) palette.accent else palette.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.textPrimary else palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Active Tab Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "settings_tab_content"
                    ) { tab ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (tab) {
                                SettingsTab.RULES -> CoreRulesTab(rules, onUpdateRules)
                                SettingsTab.FLOW -> DiceAndFlowTab(rules, onUpdateRules)
                                SettingsTab.LOOK -> LookAndSoundTab(rules, onUpdateRules)
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                // Sticky Bottom Done CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    GoldPrimaryButton(
                        onClick = onBack,
                        testTag = "settings_done_button",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Rounded.Check, null, tint = palette.onAccent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Save & Done",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onAccent
                        )
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CoreRulesTab(
    rules: LudoRules,
    onUpdateRules: (LudoRules) -> Unit
) {
    val palette = LocalLudoPalette.current

    // Highlighted Kill & Blockade Card
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Main House Rules", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }

            SimpleToggleRow(
                icon = Icons.Rounded.Lock,
                title = "Capture to Enter Home",
                subtitle = "ON: capture 1 token before Home (lock icon shown). Applies to next new game.",
                checked = rules.mustKillToEnterHome,
                testTag = "switch_must_kill",
                onCheckedChange = { onUpdateRules(rules.copy(mustKillToEnterHome = it)) }
            )

            HorizontalDivider(color = palette.divider)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tokens per Player",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Choose 1 to 8 tokens (default: 4). Applies from the next new game.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accentSoft,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${rules.tokensPerPlayer}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                val rows = listOf(1..4, 5..8)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { range ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (count in range) {
                                SegmentedChip(
                                    label = "$count",
                                    selected = rules.tokensPerPlayer == count,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("tokens_per_player_$count"),
                                    onClick = { onUpdateRules(rules.copy(tokensPerPlayer = count)) }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.divider)

            SimpleToggleRow(
                icon = Icons.Rounded.Block,
                title = "Jump Over Double Token",
                subtitle = "OFF = 2 stacked tokens block the path",
                checked = rules.canJumpOverDouble,
                testTag = "switch_jump_double",
                onCheckedChange = { onUpdateRules(rules.copy(canJumpOverDouble = it)) }
            )

            HorizontalDivider(color = palette.divider)

            SimpleToggleRow(
                icon = Icons.Rounded.Shield,
                title = "Move Double Together",
                subtitle = "Move 2 stacked tokens on even rolls",
                checked = rules.moveDoubleTogether,
                testTag = "switch_move_pair",
                onCheckedChange = { onUpdateRules(rules.copy(moveDoubleTogether = it)) }
            )
        }
    }

    // Double Token Capture Compact Segmented Card
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Capturing a Double Token",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    Triple(DoubleCaptureMode.DOUBLE_ONLY, "Double Only", "double_only"),
                    Triple(DoubleCaptureMode.SINGLE_KILLS_ONE, "Capture 1", "single_kills_one"),
                    Triple(DoubleCaptureMode.SINGLE_KILLS_ALL, "Capture All", "single_kills_all")
                )
                options.forEach { (mode, label, tag) ->
                    SegmentedChip(
                        label = label,
                        selected = rules.doubleCaptureMode == mode,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("double_mode_$tag"),
                        onClick = { onUpdateRules(rules.copy(doubleCaptureMode = mode)) }
                    )
                }
            }
            Text(
                text = rules.doubleCaptureMode.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }

    // Play Style Card (Solo Play vs Team Play)
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Play Style", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SegmentedChip(
                    label = "Solo Play",
                    selected = rules.playStyle == com.example.model.PlayStyle.INDIVIDUAL,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("play_style_individual"),
                    onClick = { onUpdateRules(rules.copy(playStyle = com.example.model.PlayStyle.INDIVIDUAL)) }
                )
                SegmentedChip(
                    label = "Team Play",
                    selected = rules.playStyle == com.example.model.PlayStyle.TEAM,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("play_style_team"),
                    onClick = { onUpdateRules(rules.copy(playStyle = com.example.model.PlayStyle.TEAM)) }
                )
            }
            Text(
                text = if (rules.playStyle == com.example.model.PlayStyle.TEAM) {
                    "4-seat games only. Opposite colors team up (Ruby + Amber vs Emerald + Sapphire). Teammates never capture each other; when finished, move your teammate's tokens."
                } else {
                    "Every player plays independently to finish first."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }

    // Dice Mode Card (1 Dice vs 2 Dice) right on main tab for instant access
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Casino, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Dice Mode", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SegmentedChip(
                    label = "1 Dice",
                    selected = rules.diceCount == 1,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dice_count_1"),
                    onClick = { onUpdateRules(rules.copy(diceCount = 1)) }
                )
                SegmentedChip(
                    label = "2 Dice",
                    selected = rules.diceCount == 2,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dice_count_2"),
                    onClick = { onUpdateRules(rules.copy(diceCount = 2)) }
                )
            }
            Text(
                text = if (rules.diceCount == 2) {
                    "Both dice roll separately. Extra turn only on double 6 (6+6). Open from home only on 6."
                } else {
                    "Classic single die. Extra turn whenever you roll a 6."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }

    // Crazy Mode Card (Default Off) with individual switches for all 6 surprises
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Crazy Mode", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }

            SimpleToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Enable Crazy Mode",
                subtitle = "Random surprise boxes on the outer track (default: Off). Applies from the next new game.",
                checked = rules.crazyModeEnabled,
                testTag = "switch_crazy_mode",
                onCheckedChange = { onUpdateRules(rules.copy(crazyModeEnabled = it)) }
            )

            AnimatedVisibility(visible = rules.crazyModeEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = palette.divider)
                    SimpleToggleRow(
                        icon = Icons.Rounded.RocketLaunch,
                        title = "Rocket",
                        subtitle = "Jump 5 boxes forward",
                        checked = rules.crazyRocketEnabled,
                        testTag = "switch_crazy_rocket",
                        onCheckedChange = { onUpdateRules(rules.copy(crazyRocketEnabled = it)) }
                    )
                    HorizontalDivider(color = palette.divider)
                    SimpleToggleRow(
                        icon = Icons.Rounded.Shield,
                        title = "Shield",
                        subtitle = "Protected from capture for 2 turns",
                        checked = rules.crazyShieldEnabled,
                        testTag = "switch_crazy_shield",
                        onCheckedChange = { onUpdateRules(rules.copy(crazyShieldEnabled = it)) }
                    )
                    HorizontalDivider(color = palette.divider)
                    SimpleToggleRow(
                        icon = Icons.Rounded.Whatshot,
                        title = "Bomb",
                        subtitle = "Move 4 boxes back on outer track",
                        checked = rules.crazyBombEnabled,
                        testTag = "switch_crazy_bomb",
                        onCheckedChange = { onUpdateRules(rules.copy(crazyBombEnabled = it)) }
                    )
                    HorizontalDivider(color = palette.divider)
                    SimpleToggleRow(
                        icon = Icons.Rounded.AcUnit,
                        title = "Freeze",
                        subtitle = "Pick an opponent to skip 1 turn",
                        checked = rules.crazyFreezeEnabled,
                        testTag = "switch_crazy_freeze",
                        onCheckedChange = { onUpdateRules(rules.copy(crazyFreezeEnabled = it)) }
                    )
                    HorizontalDivider(color = palette.divider)
                    SimpleToggleRow(
                        icon = Icons.Rounded.SwapHoriz,
                        title = "Swap",
                        subtitle = "Swap places with an opponent token",
                        checked = rules.crazySwapEnabled,
                        testTag = "switch_crazy_swap",
                        onCheckedChange = { onUpdateRules(rules.copy(crazySwapEnabled = it)) }
                    )
                    HorizontalDivider(color = palette.divider)
                    SimpleToggleRow(
                        icon = Icons.Rounded.Casino,
                        title = "Lucky Dice",
                        subtitle = "Roll again immediately",
                        checked = rules.crazyLuckyDiceEnabled,
                        testTag = "switch_crazy_lucky_dice",
                        onCheckedChange = { onUpdateRules(rules.copy(crazyLuckyDiceEnabled = it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DiceAndFlowTab(
    rules: LudoRules,
    onUpdateRules: (LudoRules) -> Unit
) {
    val palette = LocalLudoPalette.current

    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Start Token On", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OpenGotiRule.entries.forEach { rule ->
                    SegmentedChip(
                        label = rule.title,
                        selected = rules.openGotiRule == rule,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateRules(rules.copy(openGotiRule = rule)) }
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
            Text("Three 6s Penalty", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThreeSixesPenalty.entries.forEach { pen ->
                    SegmentedChip(
                        label = pen.title,
                        selected = rules.threeSixesPenalty == pen,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateRules(rules.copy(threeSixesPenalty = pen)) }
                    )
                }
            }
        }
    }

    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SimpleToggleRow(
                icon = Icons.Rounded.Star,
                title = "Safe Star Squares",
                subtitle = "No captures on star squares",
                checked = rules.safeStarsEnabled,
                testTag = "switch_safe_stars",
                onCheckedChange = { onUpdateRules(rules.copy(safeStarsEnabled = it)) }
            )
            HorizontalDivider(color = palette.divider)
            SimpleToggleRow(
                icon = Icons.Rounded.Shield,
                title = "Safe Start Squares",
                subtitle = "No captures on launch squares",
                checked = rules.safeStartSquares,
                testTag = "switch_safe_starts",
                onCheckedChange = { onUpdateRules(rules.copy(safeStartSquares = it)) }
            )
            HorizontalDivider(color = palette.divider)
            SimpleToggleRow(
                icon = Icons.Rounded.Bolt,
                title = "Bonus Roll on Capture",
                subtitle = "Roll again after capturing a token",
                checked = rules.bonusRollOnKill,
                testTag = "switch_bonus_kill",
                onCheckedChange = { onUpdateRules(rules.copy(bonusRollOnKill = it)) }
            )
            HorizontalDivider(color = palette.divider)
            SimpleToggleRow(
                icon = Icons.Rounded.CheckCircle,
                title = "Bonus Roll on Home",
                subtitle = "Roll again when reaching center",
                checked = rules.bonusRollOnHome,
                testTag = "switch_bonus_home",
                onCheckedChange = { onUpdateRules(rules.copy(bonusRollOnHome = it)) }
            )
            HorizontalDivider(color = palette.divider)
            SimpleToggleRow(
                icon = Icons.Rounded.Casino,
                title = "Exact Roll to Finish",
                subtitle = "Need exact number to enter Home",
                checked = rules.exactRollToFinish,
                testTag = "switch_exact_finish",
                onCheckedChange = { onUpdateRules(rules.copy(exactRollToFinish = it)) }
            )
            HorizontalDivider(color = palette.divider)
            SimpleToggleRow(
                icon = Icons.Rounded.Bolt,
                title = "Auto-Move Single Choice",
                subtitle = "Moves automatically if 1 option",
                checked = rules.autoMoveSingleOption,
                testTag = "switch_auto_move",
                onCheckedChange = { onUpdateRules(rules.copy(autoMoveSingleOption = it)) }
            )
        }
    }
}

@Composable
private fun LookAndSoundTab(
    rules: LudoRules,
    onUpdateRules: (LudoRules) -> Unit
) {
    val palette = LocalLudoPalette.current

    // Visual Theme Swatch Cards
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Board Theme", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BoardThemeStyle.entries.forEach { style ->
                    val tp = appPaletteFor(style)
                    val selected = rules.boardTheme == style
                    Surface(
                        onClick = { onUpdateRules(rules.copy(boardTheme = style)) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.accentSoft else palette.chipBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) palette.accent else palette.chipBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_option_${style.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(tp.bgTop, tp.bgCenter)))
                                    .border(2.dp, tp.accent, CircleShape)
                            )
                            Text(
                                text = style.title.substringBefore(" "),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    // Robot Difficulty
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SmartToy, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Robot Difficulty", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotDifficulty.entries.forEach { diff ->
                    SegmentedChip(
                        label = diff.label,
                        selected = rules.botDifficulty == diff,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateRules(rules.copy(botDifficulty = diff)) }
                    )
                }
            }
            Text(
                text = rules.botDifficulty.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }

    // Sound, Music & Vibration
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SimpleToggleRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = "Sound Effects",
                subtitle = "Dice clacks, steps & chimes",
                checked = rules.soundEnabled,
                testTag = "switch_sound",
                onCheckedChange = { onUpdateRules(rules.copy(soundEnabled = it)) }
            )
            HorizontalDivider(color = palette.divider)
            SimpleToggleRow(
                icon = Icons.Rounded.MusicNote,
                title = "Music",
                subtitle = "Soft royal background melody",
                checked = rules.musicEnabled,
                testTag = "switch_music",
                onCheckedChange = { onUpdateRules(rules.copy(musicEnabled = it)) }
            )
            HorizontalDivider(color = palette.divider)
            SimpleToggleRow(
                icon = Icons.Rounded.Vibration,
                title = "Vibration",
                subtitle = "Haptic tick on rolls & captures",
                checked = rules.hapticsEnabled,
                testTag = "switch_haptics",
                onCheckedChange = { onUpdateRules(rules.copy(hapticsEnabled = it)) }
            )
        }
    }

    // Game Speed selector
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Game Speed", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameSpeed.entries.forEach { spd ->
                    SegmentedChip(
                        label = spd.label,
                        selected = rules.gameSpeed == spd,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_speed_${spd.name.lowercase()}"),
                        onClick = {
                            onUpdateRules(
                                rules.copy(
                                    gameSpeed = spd,
                                    fastAnimations = spd == GameSpeed.FAST
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalLudoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (checked) palette.accentSoft else palette.chipBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) palette.accent else palette.textSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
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

@Composable
private fun SegmentedChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalLudoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.accent else palette.chipBg,
        border = BorderStroke(1.dp, if (selected) palette.accent else palette.chipBorder),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.onAccent else palette.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
