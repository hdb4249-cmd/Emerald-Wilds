package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.AdaptiveBannerSlot
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.PlayerState
import com.example.domain.model.StatusType
import com.example.domain.model.TurnPhase
import com.example.engine.BoardGenerator
import com.example.ui.MainUiState
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.ExplorerAvatarBadge
import com.example.ui.components.IvoryDieFace
import com.example.ui.components.JewelActionButton
import com.example.ui.components.VerticalTrailBoard
import com.example.ui.components.VfxBurstOverlay
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.MahoganyMid
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RubyHazard
import com.example.ui.theme.TrapViolet
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Approved Adventure Board HUD Layout:
 * - Single compact top wooden player bar (Settings, 2–6 circular portraits + hearts + gold, Trophy/Log)
 * - Slim floating Zone / Tile / Weather banner over full-bleed 100-tile 4-zone vertical scrolling S-curve map
 * - 250ms damped screen shake on Hazards, Traps, Backstabs & Quakes
 * - Compact Ability / Tactics / Gear strip
 * - Carved bottom dock with mahogany felt dice tray, large emerald-and-gold ROLL DICE button, CARDS & LOG buttons
 * - 50dp AdMob Adaptive Banner safe zone anchored cleanly at the very bottom
 */
@Composable
fun MainBoardScreen(
    uiState: MainUiState,
    onRollDice: () -> Unit,
    onOpenTactics: () -> Unit,
    onUseAbility: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenLog: () -> Unit
) {
    val gs = uiState.gameState
    val site = ExpeditionSites.byId(gs.siteId)
    val actor = gs.activePlayer
    val canHumanAct = actor != null && !actor.isBot && gs.turnPhase == TurnPhase.PRE_ROLL && !uiState.isDiceRolling

    // 250ms damped screen shake triggered by Hazards, Traps, Backstabs, or Quakes
    val shakeProgress = remember { Animatable(0f) }
    LaunchedEffect(gs.shakeTriggerId) {
        if (gs.shakeTriggerId != 0L) {
            shakeProgress.snapTo(0f)
            shakeProgress.animateTo(1f, animationSpec = tween(durationMillis = 280))
        }
    }
    val shakeAmplitude = if (shakeProgress.value in 0.001f..0.999f) {
        exp(-4.5f * shakeProgress.value) * 20f
    } else 0f
    val shakeOffsetX = (sin(shakeProgress.value * 44f) * shakeAmplitude).roundToInt()
    val shakeOffsetY = (cos(shakeProgress.value * 36f) * shakeAmplitude * 0.6f).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MahoganyDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // 1. TOP WOODEN PLAYER HUD BAR (2–6 players)
            TopPlayerHudBar(
                players = gs.players,
                activePlayerId = actor?.id,
                onOpenMenu = onOpenMenu,
                onOpenLog = onOpenLog
            )

            // 2. FULL-BLEED 100-TILE VERTICAL SCROLLING S-CURVE BOARD
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .offset { IntOffset(shakeOffsetX, shakeOffsetY) }
            ) {
                VerticalTrailBoard(
                    gameState = gs,
                    site = site,
                    hoppingPlayerId = uiState.hoppingPlayerId,
                    hopBounceFraction = uiState.hopBounceFraction,
                    modifier = Modifier.fillMaxSize()
                )

                // Slim Floating Zone / Tile / Weather Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp, start = 10.dp, end = 10.dp)
                        .shadow(6.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(MahoganyDark.copy(alpha = 0.94f), MahoganyMid.copy(alpha = 0.94f))))
                        .border(1.3.dp, BrightGold.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${site.shortName.uppercase()} • TILE ${actor?.tileIndex ?: 0}/${BoardGenerator.TOTAL_TILES}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(CarvedBronze)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = site.templeGlow,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (gs.weatherRoundsLeft > 0) "${gs.weather.displayName}(${gs.weatherRoundsLeft})" else gs.weather.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentLight,
                            maxLines = 1
                        )
                    }
                }

                // Kinetic Full-Screen VFX Burst Layer
                VfxBurstOverlay(
                    vfx = gs.activeVfx,
                    modifier = Modifier.fillMaxSize()
                )

                // Floating VFX Announcement Pill
                this@Column.AnimatedVisibility(
                    visible = gs.activeVfx != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 42.dp)
                ) {
                    gs.activeVfx?.let { vfx ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MahoganyDark.copy(alpha = 0.94f))
                                .border(2.dp, Color(vfx.accentHex), RoundedCornerShape(14.dp))
                                .padding(horizontal = 16.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = vfx.message,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(vfx.accentHex)
                            )
                        }
                    }
                }
            }

            // 3. SLIM ACTIVE ABILITY / TACTICS / GEAR STRIP
            if (actor != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MahoganyDark)
                        .border(width = 1.dp, color = CarvedBronze.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val silenced = actor.hasStatus(StatusType.SILENCED)
                    val abilityReady = canHumanAct && actor.activeCooldown == 0 && !silenced
                    CarvedWoodPanel(
                        cornerRadius = 10.dp,
                        borderColor = if (abilityReady) actor.explorer.accentColor else CarvedBronze.copy(alpha = 0.48f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .clickable(enabled = abilityReady, onClick = onUseAbility)
                            .testTag("active_ability_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (abilityReady) actor.explorer.accentColor else Color.Gray,
                                modifier = Modifier.size(15.dp)
                            )
                            Column {
                                Text(actor.explorer.activeName, style = MaterialTheme.typography.labelSmall, color = ParchmentLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (silenced) "SILENCED" else if (actor.activeCooldown > 0) "CD ${actor.activeCooldown}T" else "READY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = if (abilityReady) EmeraldGlow else ParchmentMid
                                )
                            }
                        }
                    }

                    val tacticReady = canHumanAct && !actor.preRollActionUsed && (actor.tacticalCharges > 0 || actor.gold >= 40)
                    CarvedWoodPanel(
                        cornerRadius = 10.dp,
                        borderColor = if (tacticReady) TrapViolet else CarvedBronze.copy(alpha = 0.48f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                        modifier = Modifier
                            .weight(1.05f)
                            .clickable(enabled = tacticReady, onClick = onOpenTactics)
                            .testTag("tactics_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Rounded.FlashOn,
                                contentDescription = null,
                                tint = if (tacticReady) BrightGold else Color.Gray,
                                modifier = Modifier.size(15.dp)
                            )
                            Column {
                                Text("TACTICS", style = MaterialTheme.typography.labelSmall, color = ParchmentLight, maxLines = 1)
                                Text(
                                    text = if (actor.preRollActionUsed) "USED" else if (actor.tacticalCharges > 0) "${actor.tacticalCharges} FREE" else "40–60G",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = if (tacticReady) BrightGold else ParchmentMid
                                )
                            }
                        }
                    }

                    CarvedWoodPanel(
                        cornerRadius = 10.dp,
                        borderColor = CarvedBronze.copy(alpha = 0.7f),
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 5.dp),
                        modifier = Modifier.weight(0.85f)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text("GEAR ${actor.inventory.size}/3", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = BrightGold)
                            Text(
                                text = actor.statuses.firstOrNull()?.type?.displayName
                                    ?: actor.inventory.firstOrNull()?.displayName
                                    ?: "RD ${gs.roundNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = ParchmentLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. CARVED BOTTOM CONTROL DOCK (Cards + Mahogany Dice Tray + ROLL DICE + Log)
            BottomDiceDock(
                actor = actor,
                die1 = gs.die1,
                die2 = gs.die2,
                isRolling = uiState.isDiceRolling,
                canRoll = canHumanAct,
                onRollDice = onRollDice,
                onOpenTactics = onOpenTactics,
                onOpenLog = onOpenLog
            )

            // 5. CLEAN 50dp ADMOB ADAPTIVE BANNER SAFE ZONE (Official Test Ad Unit)
            AdaptiveBannerSlot(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TopPlayerHudBar(
    players: List<PlayerState>,
    activePlayerId: Int?,
    onOpenMenu: () -> Unit,
    onOpenLog: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(MahoganyLight, MahoganyMid, MahoganyDark)))
            .border(width = 1.5.dp, color = CarvedBronze)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MahoganyDark.copy(alpha = 0.75f))
                .border(1.2.dp, BrightGold.copy(alpha = 0.7f), CircleShape)
                .testTag("board_menu_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_menu),
                tint = BrightGold,
                modifier = Modifier.size(22.dp)
            )
        }

        // Scrollable Row accommodating 2–6 explorer medallions cleanly
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            players.forEach { player ->
                val isActive = player.id == activePlayerId
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isActive) EmeraldDeep.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.25f))
                        .border(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) BrightGold else CarvedBronze.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag(if (isActive) "hud_active_player" else "hud_player_${player.id}")
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        ExplorerAvatarBadge(
                            explorer = player.explorer,
                            size = 36.dp,
                            isActive = isActive
                        )
                        // Mini heart badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MahoganyDark)
                                .border(0.8.dp, RubyHazard, RoundedCornerShape(6.dp))
                                .padding(horizontal = 3.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = RubyHazard, modifier = Modifier.size(8.dp))
                            Text("${player.hearts}", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(9.dp))
                        Text(
                            text = "${player.gold}",
                            fontSize = 9.sp,
                            color = if (isActive) BrightGold else ParchmentLight,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        IconButton(
            onClick = onOpenLog,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MahoganyDark.copy(alpha = 0.75f))
                .border(1.2.dp, BrightGold.copy(alpha = 0.7f), CircleShape)
                .testTag("board_log_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = stringResource(R.string.cd_cards),
                tint = BrightGold,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun BottomDiceDock(
    actor: PlayerState?,
    die1: Int,
    die2: Int,
    isRolling: Boolean,
    canRoll: Boolean,
    onRollDice: () -> Unit,
    onOpenTactics: () -> Unit,
    onOpenLog: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "dock_roll_pulse")
    val rollScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "roll_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(MahoganyMid, MahoganyDark)))
            .border(width = 1.5.dp, color = CarvedBronze)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DockSideButton(
            icon = Icons.Rounded.Style,
            label = "CARDS",
            onClick = onOpenTactics,
            modifier = Modifier.testTag("dock_cards_button")
        )

        // Carved Mahogany Red-Felt Dice Tray
        Box(
            modifier = Modifier
                .weight(1.05f)
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.5.dp, CarvedBronze, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ui_dice_tray_wood),
                contentDescription = "Dice Tray",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IvoryDieFace(
                    value = die1.coerceIn(1, 6),
                    size = 34.dp,
                    modifier = Modifier.rotate(if (isRolling) -22f else -6f)
                )
                if (die2 > 0) {
                    IvoryDieFace(
                        value = die2.coerceIn(1, 6),
                        size = 34.dp,
                        modifier = Modifier.rotate(if (isRolling) 24f else 8f)
                    )
                }
            }
        }

        // Giant Emerald-and-Gold ROLL DICE Button
        val label = when {
            isRolling -> "ROLLING..."
            actor?.isBot == true -> "${actor.name}..."
            else -> stringResource(R.string.action_roll_dice)
        }
        JewelActionButton(
            text = label,
            enabled = canRoll,
            leadingIcon = Icons.Rounded.Casino,
            onClick = onRollDice,
            modifier = Modifier
                .weight(1.25f)
                .height(60.dp)
                .scale(if (canRoll) rollScale else 1f)
                .testTag("roll_dice_button")
        )

        DockSideButton(
            icon = Icons.Rounded.MenuBook,
            label = "LOG",
            onClick = onOpenLog,
            modifier = Modifier.testTag("dock_log_button")
        )
    }
}

@Composable
private fun DockSideButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .size(width = 50.dp, height = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MahoganyDark.copy(alpha = 0.86f))
            .border(1.2.dp, CarvedBronze, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = BrightGold, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = ParchmentLight, fontWeight = FontWeight.Bold)
    }
}
