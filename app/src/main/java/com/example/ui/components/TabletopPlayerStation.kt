package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DiceSkin
import com.example.domain.model.PlayerState
import com.example.domain.model.StatusType
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.CreamGoldText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.ForestBtnBottom
import com.example.ui.theme.ForestBtnTop
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.MahoganyMid
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RubyHazard
import com.example.ui.theme.TrapViolet
import com.example.ui.theme.playerIdentityColor

/**
 * Individual Tabletop Flat-on-Table player station housing portrait, Hearts, Gold, tile #,
 * embedded wooden dice tray, ROLL trigger, and compact ABL / TAC controls on the active station.
 * Rotated 180° when placed along the top edge so across-table players read right-side-up.
 */
@Composable
fun TabletopPlayerStation(
    player: PlayerState,
    isActive: Boolean,
    isLeader: Boolean,
    canRoll: Boolean,
    isRolling: Boolean,
    isMoving: Boolean,
    die1: Int,
    die2: Int,
    lastRollTotal: Int,
    rotate180: Boolean,
    compactMode: Boolean,
    onRollDice: () -> Unit,
    onUseAbility: () -> Unit,
    onOpenTactics: () -> Unit,
    onInspectPlayer: (Int) -> Unit,
    modifier: Modifier = Modifier,
    turnFlashSeqId: Long = 0L,
    diceSkin: DiceSkin = DiceSkin.IVORY_BONE,
    showCalloutPill: Boolean = false,
    rollBreakdown: String = "",
    hasBounty: Boolean = false
) {
    val identityColor = playerIdentityColor(player.id)
    val stationScale by animateFloatAsState(
        targetValue = if (isActive && !player.isEliminated) 1.04f else 0.98f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "station_scale_${player.id}"
    )
    val stationAlpha by animateFloatAsState(
        targetValue = when {
            player.isEliminated -> 0.42f
            isActive -> 1f
            else -> 0.56f
        },
        animationSpec = tween(220),
        label = "station_alpha_${player.id}"
    )
    val pulseInf = rememberInfiniteTransition(label = "station_pulse_${player.id}")
    val glowPulse by pulseInf.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "glow_pulse"
    )

    // 400ms color-coded turn-start border flash pulse on handoff!
    val turnFlash = remember { Animatable(0f) }
    LaunchedEffect(turnFlashSeqId, isActive) {
        if (isActive && !player.isEliminated && turnFlashSeqId != 0L) {
            turnFlash.snapTo(1f)
            turnFlash.animateTo(0f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
    }

    val borderColor = when {
        player.isEliminated -> RubyHazard.copy(alpha = 0.6f)
        turnFlash.value > 0.1f -> identityColor
        isActive -> EmeraldGlow
        else -> CarvedBronze.copy(alpha = 0.72f)
    }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (rotate180) 180f else 0f
                scaleX = stationScale + turnFlash.value * 0.04f
                scaleY = stationScale + turnFlash.value * 0.04f
                alpha = stationAlpha
            }
            .shadow(if (isActive) 10.dp else 3.dp, shape, ambientColor = if (turnFlash.value > 0.1f) identityColor else if (isActive) EmeraldGlow else Color.Black, spotColor = if (isActive) EmeraldGlow else Color.Black)
            .clip(shape)
            .background(
                if (isActive) {
                    Brush.verticalGradient(listOf(EmeraldDeep.copy(alpha = 0.92f), MahoganyMid, MahoganyDark))
                } else {
                    Brush.verticalGradient(listOf(MahoganyLight.copy(alpha = 0.85f), MahoganyDark))
                }
            )
            .border(
                width = if (turnFlash.value > 0.1f) 3.2.dp else if (isActive) 2.2.dp else 1.2.dp,
                color = if (isActive) borderColor.copy(alpha = if (turnFlash.value > 0.1f) 1f else glowPulse) else borderColor,
                shape = shape
            )
            .padding(horizontal = if (compactMode) 5.dp else 7.dp, vertical = 5.dp)
            .testTag(if (isActive) "tabletop_station_active" else "tabletop_station_${player.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Row: Portrait (tap to inspect) + Name/P# + Hearts + Gold + Tile #
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onInspectPlayer(player.id) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactMode) 4.dp else 6.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    ExplorerAvatarBadge(
                        explorer = player.explorer,
                        size = if (compactMode) 28.dp else 34.dp,
                        isActive = isActive
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MahoganyDark)
                            .border(1.dp, identityColor, RoundedCornerShape(4.dp))
                            .padding(horizontal = 2.5.dp)
                    ) {
                        Text(
                            text = "P${player.id + 1}",
                            fontSize = 6.5.sp,
                            color = identityColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (!player.isEliminated && player.statuses.isNotEmpty()) {
                        val hasDebuff = player.statuses.any { !it.type.isBuff }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (hasDebuff) RubyHazard else EmeraldGlow)
                                .border(1.dp, MahoganyDark, CircleShape)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (isLeader && !player.isEliminated) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "Leader",
                                tint = BrightGold,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = if (compactMode) 9.sp else 10.sp,
                            color = if (isActive) BrightGold else ParchmentLight,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (player.isEliminated) {
                            Text("OUT", fontSize = 8.sp, color = RubyHazard, fontWeight = FontWeight.ExtraBold)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = RubyHazard, modifier = Modifier.size(9.dp))
                                Text("${player.hearts}", fontSize = 8.5.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(9.dp))
                                Text("${player.gold}", fontSize = 8.5.sp, color = BrightGold, fontWeight = FontWeight.Bold)
                            }
                            if (!compactMode) {
                                Text(
                                    text = "#${player.tileIndex}",
                                    fontSize = 8.sp,
                                    color = EmeraldGlow,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (hasBounty && !player.isEliminated) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xE67E1118))
                                    .border(0.7.dp, BrightGold, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 3.dp)
                            ) {
                                Text("👑+75", fontSize = 6.5.sp, color = BrightGold, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            // Crisp roll math callout pill (e.g. "4 + 5 = 9 (+2 Swift)") before hopping
            if (isActive && showCalloutPill && rollBreakdown.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(EmeraldDeep.copy(alpha = 0.94f))
                        .border(1.2.dp, BrightGold, RoundedCornerShape(8.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = rollBreakdown,
                        fontSize = 8.5.sp,
                        color = BrightGold,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Middle Row: Embedded Wooden Dice Tray (scales up ~1.25x while active player is rolling!)
            val activeRolling = isActive && isRolling
            val targetDieSize = when {
                activeRolling && compactMode -> 30.dp
                activeRolling -> 38.dp
                compactMode -> 24.dp
                else -> 31.dp
            }
            val targetTrayHeight = when {
                activeRolling && compactMode -> 46.dp
                activeRolling -> 56.dp
                compactMode -> 38.dp
                else -> 46.dp
            }
            val animDieSize by animateDpAsState(targetValue = targetDieSize, animationSpec = tween(220), label = "die_zoom")
            val animTrayHeight by animateDpAsState(targetValue = targetTrayHeight, animationSpec = tween(220), label = "tray_zoom")
            WoodenDiceTray(
                die1 = if (isActive) die1 else 3,
                die2 = if (isActive) die2 else 5,
                isRolling = activeRolling,
                enabled = isActive && canRoll,
                onRollClick = onRollDice,
                dieSize = animDieSize,
                lastRollTotal = if (isActive) lastRollTotal else 0,
                skin = diceSkin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animTrayHeight)
            )

            // Bottom Row: Active station shows ROLL + compact ABL & TAC buttons; inactive shows tile/waiting badge
            if (isActive && !player.isEliminated) {
                val rollLabel = when {
                    isRolling -> "..."
                    isMoving -> "MOVE"
                    player.isBot -> "BOT"
                    else -> "ROLL"
                }
                val silenced = player.hasStatus(StatusType.SILENCED)
                val abilityReady = canRoll && player.activeCooldown == 0 && !silenced
                val tacticReady = canRoll && !player.preRollActionUsed && (player.tacticalCharges > 0 || player.gold >= 40)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Compact ABL button
                    Box(
                        modifier = Modifier
                            .weight(if (compactMode) 0.72f else 0.78f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (abilityReady) player.explorer.accentColor.copy(alpha = 0.28f) else MahoganyDark.copy(alpha = 0.75f))
                            .border(1.dp, if (abilityReady) player.explorer.accentColor else CarvedBronze.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                            .clickable(enabled = abilityReady, onClick = onUseAbility)
                            .testTag("station_ability_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Active ability",
                                tint = if (abilityReady) player.explorer.accentColor else Color.Gray,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (player.activeCooldown > 0) "${player.activeCooldown}T" else "ABL",
                                fontSize = 8.sp,
                                color = if (abilityReady) ParchmentLight else ParchmentMid.copy(alpha = 0.6f),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Forest-Emerald Primary ROLL Pill
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (canRoll) {
                                    Brush.verticalGradient(listOf(ForestBtnTop, ForestBtnBottom))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFF3A3028), Color(0xFF241C17)))
                                }
                            )
                            .border(1.4.dp, if (canRoll) BrightGold else CarvedBronze.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                            .clickable(enabled = canRoll, onClick = onRollDice)
                            .testTag("roll_dice_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = rollLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = if (compactMode) 10.sp else 11.sp,
                            color = if (canRoll) CreamGoldText else ParchmentMid.copy(alpha = 0.7f),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    // Compact TAC button
                    Box(
                        modifier = Modifier
                            .weight(if (compactMode) 0.72f else 0.78f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (tacticReady) TrapViolet.copy(alpha = 0.28f) else MahoganyDark.copy(alpha = 0.75f))
                            .border(1.dp, if (tacticReady) TrapViolet else CarvedBronze.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                            .clickable(enabled = tacticReady, onClick = onOpenTactics)
                            .testTag("station_tactics_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.FlashOn,
                                contentDescription = "Tactical action",
                                tint = if (tacticReady) BrightGold else Color.Gray,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "TAC",
                                fontSize = 8.sp,
                                color = if (tacticReady) BrightGold else ParchmentMid.copy(alpha = 0.6f),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.30f)),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (player.isEliminated) "ELIMINATED" else "TILE #${player.tileIndex} • WAIT",
                        fontSize = 8.sp,
                        color = if (player.isEliminated) RubyHazard else ParchmentMid,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
