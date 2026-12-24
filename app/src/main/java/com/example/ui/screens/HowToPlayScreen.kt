package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BoardThemeStyle
import com.example.model.PlayerColor
import com.example.model.SurpriseType
import com.example.ui.components.GlossyPawnGlyph
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LeatherCard
import com.example.ui.components.StackCountBadge
import com.example.ui.components.WalnutBackdrop
import com.example.ui.components.drawFacetedStar
import com.example.ui.components.drawPadlockEmblem
import com.example.ui.components.drawSurpriseBadge
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalLudoPalette
import com.example.ui.theme.SafeStarGold

/**
 * Simple-English illustrated guide explaining all current Ludo rules and settings.
 */
@Composable
fun HowToPlayScreen(
    boardTheme: BoardThemeStyle,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalLudoPalette.current

    WalnutBackdrop(boardTheme = boardTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("how_to_play_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "How to Play",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "All Ludo rules & settings made simple",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Goal & Tokens (1 to 8)
                    GuideCard(
                        title = "1. Goal & Tokens (1 to 8)",
                        body = "Move all your tokens out of your Yard, around the board, and into the Home center. The first player to bring every token home wins.\n\nIn Settings, choose 1 to 8 tokens per player (default is 4). It works in 1 Dice, 2 Dice, Robot, and Team modes.",
                        picture = { GoalTokensPicture() }
                    )

                    // 2. Starting a Token
                    GuideCard(
                        title = "2. Opening a Token",
                        body = "Tokens wait inside your Yard until you roll a starting number.\n• Default: Roll a 6 to move a token out.\n• In 1 Dice mode, Settings lets you choose \"Roll 1 or 6\" for faster starts.\n• In 2 Dice mode, tokens always open only on a 6.",
                        picture = { MiniDiePairPicture(values = listOf(6)) }
                    )

                    // 3. 1 Dice Mode
                    GuideCard(
                        title = "3. 1 Dice Mode",
                        body = "Roll one die on your turn. Roll a 6 to get an extra turn!\n\nThree 6s in a row penalty (pick in Settings):\n• Skip Turn — cancels the third 6.\n• Undo Last Move — skips turn and resets your last token.\n• No Penalty — keep rolling freely.",
                        picture = { MiniDiePairPicture(values = listOf(6, 6, 6), compact = true) }
                    )

                    // 4. 2 Dice Mode
                    GuideCard(
                        title = "4. 2 Dice Mode",
                        body = "Roll two dice together and play each die separately — their numbers are never added.\n• Extra turn ONLY on double 6 (6 + 6).\n• Both 6s can open 2 tokens at once.\n• A used die dims; tap either die to pick which to play first.\n• If a die has no legal move, it is skipped automatically.",
                        picture = { MiniDiePairPicture(values = listOf(4, 6)) }
                    )

                    // 5. Safe Spots & Captures
                    GuideCard(
                        title = "5. Safe Spots & Captures",
                        body = "Star squares and colored start squares protect tokens from capture (you can turn either off in Settings).\n\nLand on an opponent's unprotected token to send it back to their Yard!\n• Bonus Roll on Capture & Reaching Home (On/Off in Settings).\n• Exact Roll to Finish: when On, you need the exact number to enter the Home center.",
                        picture = { SafeStarPicture() }
                    )

                    // 6. Double Tokens & Walls
                    GuideCard(
                        title = "6. Double Tokens & Walls",
                        body = "Two of your tokens on the same square form a Double Token:\n• Move Double Together: move a pair together on even rolls (half the steps).\n• Jump Over Double: when Off, enemy doubles act like a wall you cannot cross.\n• Capturing Double: choose Double Breaks Double Only, Single Captures One, or Single Captures Stack.",
                        picture = { DoubleStackPicture() }
                    )

                    // 7. Capture to Enter Home
                    GuideCard(
                        title = "7. Capture to Enter Home",
                        body = "When this setting is turned On (default Off), a padlock sits on your Home path.\n\nYou must capture at least one opponent token before your tokens can turn into Home. Until then, they keep circling the board.",
                        picture = { HomeLockPicture() }
                    )

                    // 8. Team Play
                    GuideCard(
                        title = "8. Solo Play vs Team Play",
                        body = "In Solo Play, everyone plays for themselves.\n\nIn Team Play (4-seat games only), opposite colors are teammates:\n• Ruby + Amber vs Emerald + Sapphire.\n• Teammates cannot capture each other.\n• When your tokens all reach Home, you move your teammate's tokens.\n• The team whose players both finish first wins!",
                        picture = { TeamPairsPicture() }
                    )

                    // 9. Crazy Mode (6 Surprises)
                    LeatherCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = palette.cardActiveBorder.copy(alpha = 0.7f),
                        borderWidth = 1.4.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "9. Crazy Mode Surprises (Default Off)",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Turn Crazy Mode On in Settings to place fun surprise badges on the outer track. Yards and Home paths are never affected. Each surprise has its own On/Off switch, and Robots use them too!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                lineHeight = 20.sp
                            )
                            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.45f))
                            SurpriseType.entries.forEach { surprise ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Canvas(modifier = Modifier.size(34.dp)) {
                                        drawSurpriseBadge(
                                            center = Offset(size.width / 2f, size.height / 2f),
                                            radius = size.minDimension * 0.44f,
                                            type = surprise
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = surprise.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = surprise.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 10. Modes & Other Settings
                    LeatherCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "10. Modes & Settings",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            SettingsGuideRow(
                                icon = Icons.Rounded.Groups,
                                title = "Player Modes",
                                detail = "Robot (1 vs 1, 2, or 3), Players (2–4 on one phone), or Players + Robots (choose Player or Robot for each seat; at least 1 of each)."
                            )
                            SettingsGuideRow(
                                icon = Icons.Rounded.SmartToy,
                                title = "Robot Strength",
                                detail = "Pick Casual, Tactical, or Grandmaster AI difficulty."
                            )
                            SettingsGuideRow(
                                icon = Icons.Rounded.Palette,
                                title = "Board Themes",
                                detail = "Switch between Royal (blue & gold), Wood, and Night anytime."
                            )
                            SettingsGuideRow(
                                icon = Icons.Rounded.Speed,
                                title = "Game Speed & Auto-Move",
                                detail = "Choose Slow, Normal, or Fast hops. Auto-Move plays automatically when only one move is possible."
                            )
                            SettingsGuideRow(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                title = "Sound, Music & Vibration",
                                detail = "Turn effects, background music, and haptics On or Off anytime."
                            )
                            SettingsGuideRow(
                                icon = Icons.Rounded.TouchApp,
                                title = "Presets & When Rules Apply",
                                detail = "Use Pro Rules, Classic, or Fast Party presets. Theme, speed, and audio apply right away; match rules apply from the next new game."
                            )
                            SettingsGuideRow(
                                icon = Icons.Rounded.BookmarkAdded,
                                title = "Auto-Save & Resume",
                                detail = "Both Ludo and Chess save automatically after every move. Tap \"Resume Game\" anytime to pick up where you left off."
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                }

                // Bottom Got It button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    GoldPrimaryButton(
                        onClick = onBack,
                        testTag = "how_to_play_done_button",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Got It",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideCard(
    title: String,
    body: String,
    picture: @Composable () -> Unit
) {
    val palette = LocalLudoPalette.current
    LeatherCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.chipBg)
                    .border(1.2.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                picture()
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun SettingsGuideRow(
    icon: ImageVector,
    title: String,
    detail: String
) {
    val palette = LocalLudoPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accentSoft)
                .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun GoalTokensPicture() {
    Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
        GlossyPawnGlyph(color = PlayerColor.RED, modifier = Modifier.size(28.dp).align(Alignment.TopStart))
        GlossyPawnGlyph(color = PlayerColor.GREEN, modifier = Modifier.size(28.dp).align(Alignment.TopEnd))
        GlossyPawnGlyph(color = PlayerColor.BLUE, modifier = Modifier.size(28.dp).align(Alignment.BottomStart))
        GlossyPawnGlyph(color = PlayerColor.YELLOW, modifier = Modifier.size(28.dp).align(Alignment.BottomEnd))
    }
}

@Composable
private fun SafeStarPicture() {
    Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(52.dp)) {
            drawFacetedStar(
                center = Offset(size.width / 2f, size.height / 2f),
                outerRadius = size.minDimension * 0.46f,
                fillColor = SafeStarGold,
                strokeColor = Color(0xFF6B460B)
            )
        }
        GlossyPawnGlyph(color = PlayerColor.GREEN, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun DoubleStackPicture() {
    Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
        GlossyPawnGlyph(
            color = PlayerColor.BLUE,
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.CenterStart)
                .padding(start = 2.dp)
        )
        GlossyPawnGlyph(
            color = PlayerColor.BLUE,
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp)
        )
        StackCountBadge(
            count = 2,
            accent = PlayerColor.BLUE.deep,
            badgeSize = 20.dp,
            modifier = Modifier.align(Alignment.TopEnd)
        )
    }
}

@Composable
private fun HomeLockPicture() {
    Canvas(modifier = Modifier.size(56.dp)) {
        // Colored home lane strip behind lock
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(PlayerColor.RED.highlight, PlayerColor.RED.deep)),
            topLeft = Offset(size.width * 0.22f, size.height * 0.06f),
            size = Size(size.width * 0.56f, size.height * 0.88f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = Color(0xFF141824),
            topLeft = Offset(size.width * 0.22f, size.height * 0.06f),
            size = Size(size.width * 0.56f, size.height * 0.88f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2.2f)
        )
        drawPadlockEmblem(
            center = Offset(size.width / 2f, size.height / 2f),
            radius = size.minDimension * 0.28f,
            color = Color(0xFF7B1C2E)
        )
    }
}

@Composable
private fun TeamPairsPicture() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            GlossyPawnGlyph(color = PlayerColor.RED, modifier = Modifier.size(22.dp))
            Text("+", color = GoldBright, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            GlossyPawnGlyph(color = PlayerColor.YELLOW, modifier = Modifier.size(22.dp))
        }
        Text("VS", color = Color(0xFFFDF8EE), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            GlossyPawnGlyph(color = PlayerColor.GREEN, modifier = Modifier.size(22.dp))
            Text("+", color = GoldBright, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            GlossyPawnGlyph(color = PlayerColor.BLUE, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun MiniDiePairPicture(
    values: List<Int>,
    compact: Boolean = false
) {
    when (values.size) {
        1 -> MiniDieFace(value = values[0], size = 40.dp)
        2 -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MiniDieFace(value = values[0], size = 28.dp)
            MiniDieFace(value = values[1], size = 28.dp)
        }
        else -> Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)) {
            values.take(3).forEach { v ->
                MiniDieFace(value = v, size = 19.dp)
            }
        }
    }
}

@Composable
private fun MiniDieFace(value: Int, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cr = w * 0.22f
        drawRoundRect(
            color = Color(0xFFFFFDF7),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(cr, cr)
        )
        drawRoundRect(
            color = Color(0xFFD4A237),
            topLeft = Offset(1f, 1f),
            size = Size(w - 2f, h - 2f),
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = (w * 0.08f).coerceAtLeast(1.4f))
        )
        val pipColor = if (value == 6) Color(0xFFB3261E) else Color(0xFF1F1B18)
        val r = w * 0.095f
        val lo = w * 0.27f
        val mid = w * 0.50f
        val hi = w * 0.73f
        val pips = when (value) {
            1 -> listOf(Offset(mid, mid))
            2 -> listOf(Offset(lo, lo), Offset(hi, hi))
            3 -> listOf(Offset(lo, lo), Offset(mid, mid), Offset(hi, hi))
            4 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, hi), Offset(hi, hi))
            5 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(mid, mid), Offset(lo, hi), Offset(hi, hi))
            else -> listOf(
                Offset(lo, lo), Offset(hi, lo),
                Offset(lo, mid), Offset(hi, mid),
                Offset(lo, hi), Offset(hi, hi)
            )
        }
        pips.forEach { pt -> drawCircle(pipColor, r, pt) }
    }
}
