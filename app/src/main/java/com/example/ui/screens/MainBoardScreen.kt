package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.GlobalWeather
import com.example.domain.model.PlayerState
import com.example.domain.model.StatusType
import com.example.domain.model.TurnPhase
import com.example.ui.MainUiState
import com.example.ui.components.BiomeAmbientParticles
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.ExplorerAvatarBadge
import com.example.ui.components.IvoryDieFace
import com.example.ui.components.SpiralBoardCanvas
import com.example.ui.components.VfxBurstOverlay
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.FeltGreen
import com.example.ui.theme.FeltGreenLight
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RubyHazard
import com.example.ui.theme.TrapViolet

/**
 * Ludo-Style Perimeter Main Board Screen:
 * - Up to 6 fixed carved player boxes arranged around the top & bottom of the painted board!
 * - Zero Pass-Device popup: when it's your turn, YOUR box lights up and the interactive dice appear right INSIDE your box!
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

    // Dynamic Ludo perimeter split: keeps every box spacious and readable for 2–6 players!
    val topCount = when (gs.players.size) {
        2 -> 1
        3 -> 2
        4 -> 2
        5 -> 3
        else -> 3
    }
    val topPlayers = gs.players.take(topCount)
    val bottomPlayers = gs.players.drop(topCount)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(site.bgTop, site.bgBottom)))
    ) {
        BiomeAmbientParticles(site = site, modifier = Modifier.fillMaxSize(), count = 18)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Compact Top Round / Weather / Menu Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarvedWoodPanel(
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("board_menu_button")) {
                        Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_menu), tint = BrightGold)
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MahoganyDark.copy(alpha = 0.85f))
                        .border(1.dp, CarvedBronze, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "RD ${gs.roundNumber} • ${site.shortName.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrightGold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = site.templeGlow, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (gs.weatherRoundsLeft > 0) "${gs.weather.displayName}(${gs.weatherRoundsLeft})" else gs.weather.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentLight
                        )
                    }
                }
                CarvedWoodPanel(
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    IconButton(onClick = onOpenLog, modifier = Modifier.testTag("board_log_button")) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = stringResource(R.string.cd_cards), tint = BrightGold)
                    }
                }
            }

            // TOP PERIMETER PLAYER BOXES (Ludo-style with inline dice on active box!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topPlayers.forEach { player ->
                    PlayerCornerBox(
                        player = player,
                        isActive = player.id == actor?.id,
                        isCompact = topPlayers.size >= 3,
                        die1 = gs.die1,
                        die2 = gs.die2,
                        isRolling = uiState.isDiceRolling && player.id == actor?.id,
                        canTapToRoll = canHumanAct && player.id == actor?.id,
                        onRollClick = onRollDice,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // CENTER: Painted Tabletop Jungle Board + 3D Carved Spiral + Animated Portrait Pawns + VFX Bursts
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                SpiralBoardCanvas(
                    gameState = gs,
                    site = site,
                    hoppingPlayerId = uiState.hoppingPlayerId,
                    hopBounceFraction = uiState.hopBounceFraction,
                    modifier = Modifier.fillMaxSize()
                )

                VfxBurstOverlay(
                    vfx = gs.activeVfx,
                    modifier = Modifier.fillMaxSize()
                )

                this@Column.AnimatedVisibility(
                    visible = gs.activeVfx != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                ) {
                    gs.activeVfx?.let { vfx ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MahoganyDark.copy(alpha = 0.94f))
                                .border(2.dp, Color(vfx.accentHex), RoundedCornerShape(14.dp))
                                .padding(horizontal = 16.dp, vertical = 7.dp)
                        ) {
                            Text(vfx.message, style = MaterialTheme.typography.titleSmall, color = Color(vfx.accentHex))
                        }
                    }
                }
            }

            // Active Player Quick Command Strip (Ability + Tactics + Gear)
            if (actor != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val silenced = actor.hasStatus(StatusType.SILENCED)
                    val abilityReady = canHumanAct && actor.activeCooldown == 0 && !silenced
                    CarvedWoodPanel(
                        cornerRadius = 11.dp,
                        borderColor = if (abilityReady) actor.explorer.accentColor else CarvedBronze.copy(alpha = 0.48f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .clickable(enabled = abilityReady, onClick = onUseAbility)
                            .testTag("active_ability_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = if (abilityReady) actor.explorer.accentColor else Color.Gray, modifier = Modifier.size(16.dp))
                            Column {
                                Text(actor.explorer.activeName, style = MaterialTheme.typography.labelSmall, color = ParchmentLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (silenced) "SILENCED" else if (actor.activeCooldown > 0) "CD ${actor.activeCooldown}T" else "READY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (abilityReady) EmeraldGlow else ParchmentMid
                                )
                            }
                        }
                    }

                    val tacticReady = canHumanAct && !actor.preRollActionUsed && (actor.tacticalCharges > 0 || actor.gold >= 40)
                    CarvedWoodPanel(
                        cornerRadius = 11.dp,
                        borderColor = if (tacticReady) TrapViolet else CarvedBronze.copy(alpha = 0.48f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .clickable(enabled = tacticReady, onClick = onOpenTactics)
                            .testTag("tactics_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.FlashOn, contentDescription = null, tint = if (tacticReady) BrightGold else Color.Gray, modifier = Modifier.size(16.dp))
                            Column {
                                Text("TACTICS", style = MaterialTheme.typography.labelSmall, color = ParchmentLight, maxLines = 1)
                                Text(
                                    text = if (actor.preRollActionUsed) "USED" else if (actor.tacticalCharges > 0) "${actor.tacticalCharges} FREE" else "40–60G",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (tacticReady) BrightGold else ParchmentMid
                                )
                            }
                        }
                    }

                    CarvedWoodPanel(
                        cornerRadius = 11.dp,
                        borderColor = CarvedBronze,
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 6.dp),
                        modifier = Modifier.weight(0.85f)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text("GEAR ${actor.inventory.size}/3", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                            Text(
                                text = actor.statuses.firstOrNull()?.type?.displayName
                                    ?: actor.inventory.firstOrNull()?.displayName
                                    ?: "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // BOTTOM PERIMETER PLAYER BOXES (Ludo-style with inline dice on active box!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bottomPlayers.forEach { player ->
                    PlayerCornerBox(
                        player = player,
                        isActive = player.id == actor?.id,
                        isCompact = bottomPlayers.size >= 3,
                        die1 = gs.die1,
                        die2 = gs.die2,
                        isRolling = uiState.isDiceRolling && player.id == actor?.id,
                        canTapToRoll = canHumanAct && player.id == actor?.id,
                        onRollClick = onRollDice,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Fixed carved Ludo-style player station box.
 * When it is this player's turn, the box lights up and the interactive carved ivory dice appear RIGHT INSIDE IT!
 */
@Composable
private fun PlayerCornerBox(
    player: PlayerState,
    isActive: Boolean,
    isCompact: Boolean,
    die1: Int,
    die2: Int,
    isRolling: Boolean,
    canTapToRoll: Boolean,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "box_${player.id}")
    val dicePulse by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "dice_pulse"
    )
    val borderColor = if (isActive) BrightGold else player.explorer.accentColor.copy(alpha = 0.55f)
    val bgBrush = if (isActive) {
        Brush.verticalGradient(listOf(Color(0xFF1A5B3A), Color(0xFF113522)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF472A1A), MahoganyDark))
    }

    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(if (isActive) 2.5.dp else 1.2.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(enabled = canTapToRoll, onClick = onRollClick)
            .testTag(if (isActive) "active_player_box" else "player_box_${player.id}")
            .padding(6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Portrait + Name + Tile #
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ExplorerAvatarBadge(
                    explorer = player.explorer,
                    size = 30.dp,
                    isActive = isActive
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) BrightGold else ParchmentLight,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (player.hasStatus(StatusType.SHIELDED)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(10.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = RubyHazard, modifier = Modifier.size(9.dp))
                            Text("${player.hearts}", fontSize = 9.sp, color = ParchmentLight, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(9.dp))
                            Text("${player.gold}", fontSize = 9.sp, color = BrightGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Bottom Zone: Inline Turn Dice (when ACTIVE) OR Standby Tile Badge (when waiting)
            if (isActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.horizontalGradient(listOf(FeltGreen, FeltGreenLight)))
                        .border(1.2.dp, BrightGold.copy(alpha = 0.85f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.scale(if (canTapToRoll || isRolling) dicePulse else 1f)
                    ) {
                        IvoryDieFace(
                            value = die1.coerceIn(1, 6),
                            size = if (isCompact) 22.dp else 27.dp,
                            modifier = Modifier.rotate(if (isRolling) -18f else -4f)
                        )
                        if (die2 > 0) {
                            IvoryDieFace(
                                value = die2.coerceIn(1, 6),
                                size = if (isCompact) 22.dp else 27.dp,
                                modifier = Modifier.rotate(if (isRolling) 20f else 5f)
                            )
                        }
                    }
                    Text(
                        text = when {
                            isRolling -> "..."
                            player.isBot -> "BOT"
                            canTapToRoll -> if (isCompact) "ROLL" else "ROLL!"
                            else -> "#${player.tileIndex}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = if (isCompact) 10.sp else 11.sp,
                        color = if (canTapToRoll) Color.White else BrightGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.30f))
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            player.hasStatus(StatusType.POISONED) -> "PSN"
                            player.hasStatus(StatusType.SLOWED) -> "SLOW"
                            player.isBot -> "BOT"
                            else -> "WAIT"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            player.hasStatus(StatusType.POISONED) -> RubyHazard
                            player.hasStatus(StatusType.SLOWED) -> Color(0xFFFFC16B)
                            else -> ParchmentMid
                        },
                        maxLines = 1
                    )
                    Text(
                        text = if (isCompact) "#${player.tileIndex}" else "Tile #${player.tileIndex}",
                        style = MaterialTheme.typography.labelSmall,
                        color = player.explorer.accentColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
