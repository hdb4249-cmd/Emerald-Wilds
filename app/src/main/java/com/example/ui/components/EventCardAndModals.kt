package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.UserProgress
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.GameState
import com.example.domain.model.PendingCardState
import com.example.domain.model.PlayerState
import com.example.domain.model.TacticalActionType
import com.example.domain.model.TileType
import com.example.domain.model.TrapType
import com.example.engine.BoardGenerator
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BackstabCrimson
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HelpEmerald
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyMid
import com.example.ui.theme.ObstructSlate
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RubyHazard
import com.example.ui.theme.SapphireWild
import com.example.ui.theme.TrapViolet

/**
 * Ornate Event Card & Combo Modal with 3D Y-axis flip, gold foil shimmer,
 * rarity badge, unique card illustration, and optional Watch-Ad Re-Roll button.
 */
@Composable
fun EventCardModal(
    pending: PendingCardState,
    site: ExpeditionSite,
    isChoiceMode: Boolean,
    isBotTurn: Boolean,
    adRerollUsed: Boolean = false,
    onSelectChoice: (String) -> Unit,
    onWatchAdReroll: () -> Unit = {},
    onContinue: () -> Unit
) {
    val glowColor = when (pending.event.color) {
        TileType.RED -> RubyHazard
        TileType.GREEN -> EmeraldGlow
        TileType.BLUE -> SapphireWild
        else -> AntiqueGold
    }
    val rarityColor = Color(pending.event.rarity.accentHex)
    val headerLabel = when (pending.event.color) {
        TileType.RED -> "HAZARD CARD"
        TileType.GREEN -> "BOON CARD"
        TileType.BLUE -> "MYSTERY CARD"
        else -> "CAMP EVENT"
    }

    // 3D Y-axis card flip entrance whenever the revealed event changes
    val flipRotation = remember(pending.event.id) { Animatable(-88f) }
    LaunchedEffect(pending.event.id) {
        flipRotation.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    // Diagonal gold foil shimmer across card artwork
    val shimmerTransition = rememberInfiniteTransition(label = "card_foil_${pending.event.id}")
    val shimmerPos by shimmerTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 2200, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "foil_pos"
    )
    val density = LocalDensity.current.density

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .graphicsLayer {
                    rotationY = flipRotation.value
                    cameraDistance = 14f * density
                    alpha = if (flipRotation.value < -84f) 0.1f else 1f
                },
            contentAlignment = Alignment.Center
        ) {
            CarvedWoodPanel(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = glowColor
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Banner: Tile # + Type + Rarity Badge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(glowColor.copy(alpha = 0.22f))
                                .border(1.4.dp, glowColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "TILE #${pending.tileIndex} • $headerLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(rarityColor.copy(alpha = 0.2f))
                                .border(1.2.dp, rarityColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = pending.event.rarity.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = rarityColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Title Ribbon
                    Text(
                        text = pending.event.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ParchmentLight,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Unique Illustrated Card Artwork with Diagonal Gold Foil Shimmer
                    val artRes = eventCardArtRes(pending.event)
                    val previewPainter = if (LocalInspectionMode.current) painterResource(artRes) else null
                    Box(
                        modifier = Modifier
                            .size(176.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MahoganyDark)
                            .border(2.5.dp, glowColor, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = artRes,
                            contentDescription = pending.event.title,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val startX = size.width * shimmerPos
                            val bandW = size.width * 0.28f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        BrightGold.copy(alpha = 0.26f),
                                        Color.White.copy(alpha = 0.20f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX - bandW, 0f),
                                    end = Offset(startX + bandW, size.height)
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Antique Parchment Effect Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(ParchmentLight, ParchmentMid)))
                            .border(1.5.dp, CarvedBronze, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = pending.event.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = ParchmentInk,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            if (!isChoiceMode && pending.resolvedSummary != pending.event.description) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = pending.resolvedSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF1D4E34),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Glowing Combo Trigger Banner
                    AnimatedVisibility(visible = pending.combos.isNotEmpty(), enter = scaleIn()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pending.combos.forEach { combo ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF145E38), Color(0xFF0E472A))
                                            )
                                        )
                                        .border(2.dp, BrightGold, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = BrightGold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "COMBO: ${combo.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = BrightGold
                                        )
                                        Text(
                                            text = "${combo.sourceLabel} + ${combo.targetLabel} • ${combo.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentLight
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isChoiceMode && !isBotTurn) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pending.event.choices.forEach { choice ->
                                JewelActionButton(
                                    text = "${choice.label}  (${choice.subLabel})",
                                    isGoldStyle = choice.isRisky,
                                    onClick = { onSelectChoice(choice.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("choice_${choice.id}")
                                )
                            }
                        }
                    } else if (isBotTurn) {
                        Text(
                            text = if (isChoiceMode) "AI Explorer choosing fate..." else "Advancing turn...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrightGold
                        )
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            JewelActionButton(
                                text = stringResource(R.string.action_continue),
                                onClick = onContinue,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("event_continue_button")
                            )
                            if (!adRerollUsed && pending.tileIndex in 1 until BoardGenerator.TOTAL_TILES) {
                                JewelActionButton(
                                    text = "RE-ROLL (WATCH AD)",
                                    isGoldStyle = true,
                                    leadingIcon = Icons.Rounded.OndemandVideo,
                                    onClick = onWatchAdReroll,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("event_watch_ad_reroll_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pass-and-play handoff modal so multiple human players on one device never peek at traps!
 */
@Composable
fun PassDeviceModal(
    player: PlayerState,
    roundNumber: Int,
    onReady: () -> Unit
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        CarvedWoodPanel(
            cornerRadius = 22.dp,
            borderColor = player.explorer.accentColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ROUND $roundNumber • PASS DEVICE",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrightGold
                )
                Spacer(modifier = Modifier.height(12.dp))
                ExplorerAvatarBadge(explorer = player.explorer, size = 76.dp, isActive = true)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${player.name}'s Turn",
                    style = MaterialTheme.typography.displayMedium,
                    color = ParchmentLight,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${player.explorer.displayName} • Tile #${player.tileIndex} • ${player.gold}G",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentMid
                )
                Spacer(modifier = Modifier.height(16.dp))
                JewelActionButton(
                    text = "I AM READY",
                    onClick = onReady,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pass_device_ready")
                )
            }
        }
    }
}

/**
 * Pre-Roll Tactical Action Sheet: Help / Backstab / Obstruct / Set Trap using Charges or Gold!
 */
@Composable
fun TacticsActionDialog(
    gameState: GameState,
    onExecute: (TacticalActionType, Int?, Int?, TrapType, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val actor = gameState.activePlayer ?: return
    val rivals = gameState.players.filter { it.id != actor.id }
    var selectedAction by remember { mutableStateOf(TacticalActionType.SET_TRAP) }
    var selectedRivalId by remember { mutableStateOf(rivals.maxByOrNull { it.tileIndex }?.id) }
    var selectedTrapType by remember { mutableStateOf(TrapType.SNARE_TRAP) }
    val suggestedTile = remember(gameState.players, actor.id) {
        val leader = rivals.maxByOrNull { it.tileIndex }
        ((leader?.tileIndex ?: actor.tileIndex) + 3).coerceIn(2, BoardGenerator.TOTAL_TILES - 2)
    }
    var targetTile by remember { mutableIntStateOf(suggestedTile) }
    val hasCharge = actor.tacticalCharges > 0

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CarvedWoodPanel(
            cornerRadius = 20.dp,
            borderColor = BrightGold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TACTICAL ACTION", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                        Text(
                            text = if (hasCharge) "1 FREE Charge available (${actor.tacticalCharges} left)" else "Using Gold (${actor.gold}G banked)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasCharge) EmeraldGlow else ParchmentMid
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = ParchmentLight)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4 Action Pills
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    TacticalActionType.entries.forEach { action ->
                        val active = selectedAction == action
                        val tint = when (action) {
                            TacticalActionType.HELP -> HelpEmerald
                            TacticalActionType.BACKSTAB -> BackstabCrimson
                            TacticalActionType.OBSTRUCT -> ObstructSlate
                            TacticalActionType.SET_TRAP -> TrapViolet
                        }
                        val icon = when (action) {
                            TacticalActionType.HELP -> Icons.Rounded.Handshake
                            TacticalActionType.BACKSTAB -> Icons.Rounded.GppMaybe
                            TacticalActionType.OBSTRUCT -> Icons.Rounded.Block
                            TacticalActionType.SET_TRAP -> Icons.Rounded.Warning
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) tint.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.28f))
                                .border(if (active) 2.dp else 1.dp, if (active) tint else CarvedBronze, RoundedCornerShape(12.dp))
                                .clickable { selectedAction = action }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("tactic_${action.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(icon, contentDescription = action.title, tint = if (active) Color.White else tint, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(action.title.split(" ").first(), style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                            Text(if (hasCharge) "FREE" else "${action.goldCost}G", style = MaterialTheme.typography.labelSmall, color = if (hasCharge) EmeraldGlow else BrightGold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(selectedAction.summary, style = MaterialTheme.typography.bodyMedium, color = ParchmentLight)
                Spacer(modifier = Modifier.height(10.dp))

                // Rival selector for Help / Backstab / Obstruct
                if (selectedAction != TacticalActionType.SET_TRAP) {
                    Text("CHOOSE EXPLORER", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        rivals.forEach { rival ->
                            val picked = selectedRivalId == rival.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) rival.explorer.accentColor.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.25f))
                                    .border(if (picked) 2.dp else 1.dp, if (picked) BrightGold else CarvedBronze, RoundedCornerShape(10.dp))
                                    .clickable { selectedRivalId = rival.id }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ExplorerAvatarBadge(rival.explorer, size = 32.dp, isActive = picked)
                                Text(rival.name, style = MaterialTheme.typography.labelSmall, color = ParchmentLight, maxLines = 1)
                                Text("#${rival.tileIndex} · ${rival.gold}G", style = MaterialTheme.typography.labelSmall, color = ParchmentMid)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Trap Type & Tile Picker
                if (selectedAction == TacticalActionType.SET_TRAP || selectedAction == TacticalActionType.OBSTRUCT) {
                    if (selectedAction == TacticalActionType.SET_TRAP) {
                        Text("TRAP TYPE", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            TrapType.entries.forEach { tt ->
                                val picked = selectedTrapType == tt
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (picked) TrapViolet.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.25f))
                                        .border(if (picked) 2.dp else 1.dp, if (picked) TrapViolet else CarvedBronze, RoundedCornerShape(10.dp))
                                        .clickable { selectedTrapType = tt }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(tt.displayName, style = MaterialTheme.typography.labelSmall, color = ParchmentLight, textAlign = TextAlign.Center)
                                    Text(tt.shortDesc, style = MaterialTheme.typography.bodySmall, color = ParchmentMid, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TARGET TILE: #$targetTile", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CarvedWoodPanel(
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.clickable { targetTile = (targetTile - 2).coerceAtLeast(2) }
                            ) { Text("-2", color = ParchmentLight, fontWeight = FontWeight.Bold) }
                            CarvedWoodPanel(
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.clickable { targetTile = (targetTile + 2).coerceAtMost(BoardGenerator.TOTAL_TILES - 2) }
                            ) { Text("+2", color = ParchmentLight, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                val canAfford = hasCharge || actor.gold >= selectedAction.goldCost
                JewelActionButton(
                    text = if (hasCharge) "USE ${selectedAction.title.uppercase()} (1 CHARGE)"
                    else "USE ${selectedAction.title.uppercase()} (${selectedAction.goldCost}G)",
                    enabled = canAfford && !actor.preRollActionUsed,
                    isGoldStyle = selectedAction == TacticalActionType.BACKSTAB,
                    onClick = {
                        onExecute(selectedAction, selectedRivalId, targetTile, selectedTrapType, hasCharge)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_tactical_action")
                )
            }
        }
    }
}

@Composable
fun EliminationModal(
    message: String,
    onContinue: () -> Unit
) {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        CarvedWoodPanel(cornerRadius = 20.dp, borderColor = RubyHazard, modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = RubyHazard, modifier = Modifier.size(44.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("KNOCKED OUT!", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodyLarge, color = ParchmentLight, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(14.dp))
                JewelActionButton(text = "RESPAWN & CONTINUE", onClick = onContinue, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun SettingsDialog(
    progress: UserProgress,
    exactRoll: Boolean,
    onToggleMusic: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleExactRoll: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(cornerRadius = 20.dp, borderColor = AntiqueGold, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = ParchmentLight)
                    }
                }
                SettingRow("Expedition Music", progress.musicEnabled, onToggleMusic)
                SettingRow("Sound Effects", progress.sfxEnabled, onToggleSfx)
                SettingRow("Haptic Feedback", progress.hapticsEnabled, onToggleHaptics)
                SettingRow("Exact Roll to Win", exactRoll) { onToggleExactRoll() }
            }
        }
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.25f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = ParchmentLight)
        Switch(
            checked = checked,
            onCheckedChange = onChanged,
            colors = SwitchDefaults.colors(checkedThumbColor = BrightGold, checkedTrackColor = EmeraldPrimary)
        )
    }
}

@Composable
fun HowToPlayDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(cornerRadius = 20.dp, borderColor = EmeraldGlow, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("EXPEDITION GUIDE", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = ParchmentLight)
                    }
                }
                GuideBullet("100-Tile S-Curve", "Scroll across 4 lush jungle zones to reach Tile #100 (Heart of the Temple) first with at least 1 Heart.")
                GuideBullet("99 Unique Cards", "Every tile #1–99 holds its own named card: 33 Red Hazards · 33 Green Boons · 33 Blue Mysteries!")
                GuideBullet("Pre-Roll Tactics", "Once per turn, spend 1 Charge or Gold to Help, Backstab, Obstruct, or Set Traps.")
                GuideBullet("Dual Abilities", "Every explorer has a Passive Perk AND a cooldown Active Ability button.")
                GuideBullet("Combo Engine", "18+ synergies chain Items, Buffs, Weather, and Passives for massive rewards!")
                GuideBullet("Site Unlocks", "Bank earned Gold to unlock Sunken Ruins, Volcanic Cavern, and Mystic Swamp — each with unique music, visuals, punishments & rewards.")
                Spacer(modifier = Modifier.height(6.dp))
                JewelActionButton(text = "GOT IT", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun GuideBullet(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.25f))
            .padding(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = BrightGold)
        Text(body, style = MaterialTheme.typography.bodySmall, color = ParchmentLight)
    }
}

@Composable
fun MatchLogDialog(logs: List<String>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(cornerRadius = 20.dp, borderColor = CarvedBronze, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("EXPEDITION LOG", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = ParchmentLight)
                    }
                }
                if (logs.isEmpty()) {
                    Text("No events yet — roll the dice!", color = ParchmentMid, style = MaterialTheme.typography.bodyMedium)
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(logs) { line ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(line, style = MaterialTheme.typography.bodySmall, color = ParchmentLight)
                            }
                        }
                    }
                }
            }
        }
    }
}
