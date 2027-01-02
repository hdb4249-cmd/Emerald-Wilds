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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.MatchRecordEntity
import com.example.data.repository.UserProgress
import com.example.domain.model.CardRarity
import com.example.domain.model.EventEffectType
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.GameSpeed
import com.example.domain.model.GameState
import com.example.domain.model.PendingCardKind
import com.example.domain.model.PendingCardState
import com.example.domain.model.PlayerState
import com.example.domain.model.TacticalActionType
import com.example.domain.model.TileEvent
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
import com.example.ui.theme.ObstructSlate
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RubyHazard
import com.example.ui.theme.SapphireWild
import com.example.ui.theme.TrapViolet

/**
 * Ornate Event Card & Combo Modal with 3D Y-axis flip, gold foil shimmer,
 * rarity badge, unique card illustration, scrollable body, negative/positive outcome coloring,
 * highlighted bot choice preview, and optional Watch-Ad Re-Roll button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventCardModal(
    pending: PendingCardState,
    site: ExpeditionSite,
    isChoiceMode: Boolean,
    isBotTurn: Boolean,
    adRerollUsed: Boolean = false,
    rotate180: Boolean = false,
    isRelicHunter: Boolean = false,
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
    val frameOuterColor = when (pending.event.rarity) {
        CardRarity.COMMON -> Color(0xFFA67C52)   // Bronze
        CardRarity.RARE -> Color(0xFF2E95E0)     // Sapphire
        CardRarity.EPIC -> Color(0xFFFFD97D)     // Gold
        CardRarity.CURSED -> Color(0xFFE04848)   // Crimson
    }
    val frameInnerColor = when (pending.event.rarity) {
        CardRarity.COMMON -> Color(0xFFE0C097)
        CardRarity.RARE -> Color(0xFF8BE2FF)
        CardRarity.EPIC -> Color(0xFFFFF2B2)
        CardRarity.CURSED -> Color(0xFFFF8F8B)
    }
    val (categoryLabel, categoryIcon, categoryColor) = eventCategoryBadge(pending.event)
    val headerLabel = when (pending.kind) {
        PendingCardKind.CAMPFIRE_BAZAAR -> "CAMPFIRE BAZAAR"
        PendingCardKind.JUNGLE_CLASH -> "JUNGLE CLASH"
        PendingCardKind.TILE_EVENT -> when (pending.event.color) {
            TileType.RED -> "HAZARD CARD"
            TileType.GREEN -> "BOON CARD"
            TileType.BLUE -> "MYSTERY CARD"
            else -> "CAMP EVENT"
        }
    }

    val flipRotation = remember(pending.event.id) { Animatable(-68f) }
    var flipComplete by remember(pending.event.id) { mutableStateOf(false) }
    LaunchedEffect(pending.event.id) {
        flipComplete = false
        flipRotation.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        flipComplete = true
    }

    val isHighRarity = pending.event.rarity == CardRarity.EPIC || pending.event.rarity == CardRarity.CURSED
    val shouldShimmer = isHighRarity && flipComplete
    val shimmerPos: Float? = if (shouldShimmer) {
        val shimmerTransition = rememberInfiniteTransition(label = "card_foil_${pending.event.id}")
        shimmerTransition.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                tween(durationMillis = 2200, easing = LinearEasing),
                RepeatMode.Restart
            ),
            label = "foil_pos"
        ).value
    } else null
    val density = LocalDensity.current.density

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .graphicsLayer {
                    rotationZ = if (rotate180) 180f else 0f
                    rotationY = flipRotation.value
                    cameraDistance = 14f * density
                    alpha = if (flipRotation.value < -64f) 0.15f else 1f
                },
            contentAlignment = Alignment.Center
        ) {
            CarvedWoodPanel(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = frameOuterColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 640.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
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
                                .background(frameOuterColor.copy(alpha = 0.24f))
                                .border(1.2.dp, frameInnerColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = pending.event.rarity.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = rarityColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // Unique Category Emblem Stamp Pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(categoryColor.copy(alpha = 0.20f))
                                .border(1.2.dp, categoryColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = categoryLabel,
                                tint = categoryColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = categoryColor,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = pending.event.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ParchmentLight,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val artRes = eventCardArtRes(pending.event)
                    val previewPainter = if (LocalInspectionMode.current) painterResource(artRes) else null
                    val shimmerAlpha = when (pending.event.rarity) {
                        CardRarity.EPIC -> 0.36f
                        CardRarity.RARE -> 0.28f
                        CardRarity.CURSED -> 0.24f
                        CardRarity.COMMON -> 0.16f
                    }
                    // Double Metallic Rarity Frame (outer bevel + inner bright filigree rim)
                    Box(
                        modifier = Modifier
                            .size(170.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(frameOuterColor, frameInnerColor, frameOuterColor)
                                )
                            )
                            .border(2.dp, frameOuterColor, RoundedCornerShape(20.dp))
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(15.dp))
                                .background(MahoganyDark)
                                .border(1.5.dp, frameInnerColor.copy(alpha = 0.85f), RoundedCornerShape(15.dp))
                        ) {
                            val context = LocalContext.current
                            val cardArtRequest = remember(artRes) {
                                ImageRequest.Builder(context)
                                    .data(artRes)
                                    .size(384, 384)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = cardArtRequest,
                                contentDescription = pending.event.title,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (shimmerPos != null) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val startX = size.width * shimmerPos
                                    val bandW = size.width * 0.30f
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                frameInnerColor.copy(alpha = shimmerAlpha),
                                                Color.White.copy(alpha = shimmerAlpha * 0.72f),
                                                Color.Transparent
                                            ),
                                            start = Offset(startX - bandW, 0f),
                                            end = Offset(startX + bandW, size.height)
                                        )
                                    )
                                }
                            }
                            // Corner embossed category emblem stamp
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MahoganyDark.copy(alpha = 0.90f))
                                    .border(1.5.dp, categoryColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon,
                                    contentDescription = categoryLabel,
                                    tint = categoryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Antique Parchment Effect Box with semantic gain/loss summary color
                    val outcomeColor = if (pending.outcomeIsNegative) Color(0xFFA61C1C) else Color(0xFF165734)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(ParchmentLight, ParchmentMid)))
                            .border(1.5.dp, CarvedBronze, RoundedCornerShape(14.dp))
                            .padding(12.dp)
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
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(outcomeColor.copy(alpha = 0.12f))
                                        .border(1.dp, outcomeColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = pending.resolvedSummary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = outcomeColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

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
                                        modifier = Modifier.size(22.dp)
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

                    Spacer(modifier = Modifier.height(12.dp))

                    val isChestGambleEvent = isChoiceMode &&
                        pending.event.color == TileType.BLUE &&
                        pending.event.choices.size in 2..3 && (
                            pending.event.id in setOf("B01", "B02", "B03", "B10", "B12", "B14", "B17", "B20", "B24", "B25", "B29", "B33") ||
                                pending.event.tags.any { it in setOf("GAMBLE", "TREASURE", "MYSTERY", "CHEST") }
                            )

                    if (isChestGambleEvent) {
                        TempleChestGambleSection(
                            choices = pending.event.choices,
                            isRelicHunter = isRelicHunter,
                            isBotTurn = isBotTurn,
                            botSelectedChoiceId = pending.botSelectedChoiceId,
                            onPickChoice = onSelectChoice
                        )
                    } else if (isChoiceMode && !isBotTurn) {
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
                        if (isChoiceMode) {
                            // Visually show choices and highlight the one the bot picks!
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                pending.event.choices.forEach { choice ->
                                    val chosen = pending.botSelectedChoiceId == choice.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (chosen) BrightGold.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.28f))
                                            .border(
                                                width = if (chosen) 2.dp else 1.dp,
                                                color = if (chosen) BrightGold else CarvedBronze.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = choice.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (chosen) BrightGold else ParchmentLight
                                            )
                                            Text(
                                                text = choice.subLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ParchmentMid
                                            )
                                        }
                                        if (chosen) {
                                            Text(
                                                text = "CHOSEN",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldGlow,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(
                            text = when {
                                isChoiceMode && pending.botSelectedChoiceId != null -> "Bot locked in choice..."
                                isChoiceMode -> "Bot Explorer weighing choices..."
                                else -> "Reading card..."
                            },
                            style = MaterialTheme.typography.labelMedium,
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
                            if (!adRerollUsed &&
                                pending.kind == PendingCardKind.TILE_EVENT &&
                                pending.tileIndex in 1 until BoardGenerator.TOTAL_TILES
                            ) {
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
 * Filters out eliminated players and scrolls cleanly when 4–5 rivals are active.
 */
@Composable
fun TacticsActionDialog(
    gameState: GameState,
    rotate180: Boolean = false,
    onExecute: (TacticalActionType, Int?, Int?, TrapType, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val actor = gameState.activePlayer ?: return
    val rivals = gameState.players.filter { it.id != actor.id && !it.isEliminated }
    var selectedAction by remember { mutableStateOf(TacticalActionType.SET_TRAP) }
    var selectedRivalId by remember(rivals) { mutableStateOf(rivals.maxByOrNull { it.tileIndex }?.id) }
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
                .graphicsLayer { if (rotate180) rotationZ = 180f }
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

                if (selectedAction != TacticalActionType.SET_TRAP) {
                    Text("CHOOSE ACTIVE EXPLORER", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (rivals.isEmpty()) {
                        Text("No active rivals left!", style = MaterialTheme.typography.bodySmall, color = ParchmentMid)
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            rivals.forEach { rival ->
                                val picked = selectedRivalId == rival.id
                                Column(
                                    modifier = Modifier
                                        .width(82.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (picked) rival.explorer.accentColor.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.25f))
                                        .border(if (picked) 2.dp else 1.dp, if (picked) BrightGold else CarvedBronze, RoundedCornerShape(10.dp))
                                        .clickable { selectedRivalId = rival.id }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ExplorerAvatarBadge(rival.explorer, size = 34.dp, isActive = picked)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(rival.name, style = MaterialTheme.typography.labelSmall, color = ParchmentLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("#${rival.tileIndex} · ${rival.gold}G", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = ParchmentMid, maxLines = 1)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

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
                        val hasExistingTrap = gameState.traps.any { it.tileIndex == targetTile }
                        val hasExistingObs = gameState.obstructions.any { it.tileIndex == targetTile }
                        Column {
                            Text("TARGET TILE: #$targetTile", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                            if (selectedAction == TacticalActionType.SET_TRAP && hasExistingTrap) {
                                Text("Already trapped (will replace)", fontSize = 10.sp, color = Color(0xFFFFB74D))
                            } else if (selectedAction == TacticalActionType.OBSTRUCT && hasExistingObs) {
                                Text("Already blocked (will refresh)", fontSize = 10.sp, color = Color(0xFFFFB74D))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CarvedWoodPanel(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.clickable { targetTile = (targetTile - 2).coerceAtLeast(2) }
                            ) { Text("-2", color = ParchmentLight, fontWeight = FontWeight.Bold) }
                            CarvedWoodPanel(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.clickable { targetTile = (targetTile + 2).coerceAtMost(BoardGenerator.TOTAL_TILES - 2) }
                            ) { Text("+2", color = ParchmentLight, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                val canAfford = hasCharge || actor.gold >= selectedAction.goldCost
                val needsRival = selectedAction != TacticalActionType.SET_TRAP
                val hasValidTarget = !needsRival || selectedRivalId != null
                JewelActionButton(
                    text = if (hasCharge) "USE ${selectedAction.title.uppercase()} (1 CHARGE)"
                    else "USE ${selectedAction.title.uppercase()} (${selectedAction.goldCost}G)",
                    enabled = canAfford && !actor.preRollActionUsed && hasValidTarget,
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
    isBotTurn: Boolean = false,
    canRevive: Boolean = false,
    rotate180: Boolean = false,
    onWatchAdRevive: () -> Unit = {},
    onContinue: () -> Unit
) {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        CarvedWoodPanel(
            cornerRadius = 20.dp,
            borderColor = RubyHazard,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { if (rotate180) rotationZ = 180f }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.HeartBroken, contentDescription = null, tint = RubyHazard, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("ELIMINATED!", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodyLarge, color = ParchmentLight, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(14.dp))
                if (isBotTurn) {
                    Text(
                        text = "Advancing expedition...",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrightGold
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (canRevive) {
                            JewelActionButton(
                                text = "REVIVE (+1 ♥ & SHIELD) — AD",
                                leadingIcon = Icons.Rounded.OndemandVideo,
                                isGoldStyle = true,
                                onClick = onWatchAdRevive,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("elimination_revive_button")
                            )
                        }
                        JewelActionButton(
                            text = "CONTINUE",
                            onClick = onContinue,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("elimination_continue_button")
                        )
                    }
                }
            }
        }
    }
}

private fun eventCategoryBadge(event: TileEvent): Triple<String, ImageVector, Color> {
    val tags = event.tags.map { it.uppercase() }.toSet()
    return when {
        tags.any { it.contains("TRAP") || it.contains("FALL") || it.contains("SNARE") || it.contains("DART") } ->
            Triple("TRAP", Icons.Rounded.Warning, Color(0xFFFF7A59))
        tags.any { it.contains("BEAST") || it.contains("AMBUSH") || it.contains("POISON") || it.contains("VENOM") } ->
            Triple("BEAST", Icons.Rounded.Pets, Color(0xFFFF6B81))
        tags.any { it.contains("WEATHER") || it.contains("STORM") || it.contains("WATER") || it.contains("FLOOD") } ||
            event.effectType == EventEffectType.SET_WEATHER || event.effectType == EventEffectType.FLASH_FLOOD ->
            Triple("WEATHER", Icons.Rounded.Cloud, Color(0xFF68C3FF))
        tags.any { it.contains("PORTAL") || it.contains("MAGIC") || it.contains("WARP") || it.contains("TELEPORT") } ||
            event.effectType == EventEffectType.TELEPORT_RANDOM || event.effectType == EventEffectType.TIME_WARP ->
            Triple("PORTAL", Icons.Rounded.Bolt, Color(0xFFB388FF))
        tags.any { it.contains("SHORTCUT") || it.contains("SPEED") || it.contains("LEAP") || it.contains("CHART") } ||
            event.effectType == EventEffectType.NEXT_GREEN ->
            Triple("SHORTCUT", Icons.Rounded.DirectionsRun, Color(0xFF4BE8D8))
        tags.any { it.contains("HEAL") || it.contains("MEDIC") || it.contains("BLESS") || it.contains("PLANT") } ||
            (event.effectType == EventEffectType.HEART_DELTA && event.magnitude > 0) ||
            event.effectType == EventEffectType.CLEAR_DEBUFFS ->
            Triple("HEAL", Icons.Rounded.Favorite, Color(0xFF4CE88A))
        tags.any { it.contains("RELIC") || it.contains("ITEM") || it.contains("GEAR") || it.contains("RUINS") } ||
            event.effectType == EventEffectType.ADD_ITEM ->
            Triple("RELIC", Icons.Rounded.Diamond, Color(0xFFFFD97D))
        tags.any { it.contains("FORTUNE") || it.contains("GOLD") || it.contains("GAMBLE") || it.contains("TREASURE") } ||
            event.effectType == EventEffectType.GOLD_DELTA ->
            Triple("FORTUNE", Icons.Rounded.MonetizationOn, Color(0xFFF6C851))
        else -> Triple("MYSTERY", Icons.Rounded.AutoAwesome, Color(0xFF9AD0FF))
    }
}

@Composable
fun PlayerInspectDialog(
    player: PlayerState,
    rotate180: Boolean = false,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(
            cornerRadius = 20.dp,
            borderColor = player.explorer.accentColor,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { if (rotate180) rotationZ = 180f }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExplorerAvatarBadge(player.explorer, size = 48.dp, isActive = !player.isEliminated)
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(player.name, style = MaterialTheme.typography.titleLarge, color = BrightGold)
                                if (player.isBot) {
                                    Text(
                                        text = player.botDifficulty.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MahoganyDark,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(BrightGold)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${player.explorer.displayName} • ${if (player.isEliminated) "ELIMINATED" else "Tile #${player.tileIndex}"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (player.isEliminated) RubyHazard else EmeraldGlow
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = ParchmentLight)
                    }
                }

                // Vitals Row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniPill("HEARTS", "${player.hearts}/${player.maxHearts}", RubyHazard, Modifier.weight(1f))
                    StatMiniPill("GOLD", "${player.gold}G", BrightGold, Modifier.weight(1f))
                    StatMiniPill("CHARGES", "${player.tacticalCharges}/2", TrapViolet, Modifier.weight(1f))
                }

                // Abilities
                GuideBullet("Passive: ${player.explorer.passiveName}", player.explorer.passiveDesc)
                val cdText = if (player.activeCooldown > 0) " (Cooldown: ${player.activeCooldown}T)" else " (READY)"
                GuideBullet("Active: ${player.explorer.activeName}$cdText", player.explorer.activeDesc)

                // Inventory Gear (tappable for crisp 1-line combo counter tooltips!)
                var selectedGearHint by remember { mutableStateOf<String?>(null) }
                Text("RELICS & GEAR (${player.inventory.size}/3) • tap for combo", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                if (player.inventory.isEmpty()) {
                    Text("No gear carried yet.", style = MaterialTheme.typography.bodySmall, color = ParchmentMid)
                } else {
                    player.inventory.forEach { item ->
                        val hint = item.comboHint()
                        val expanded = selectedGearHint == hint
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (expanded) EmeraldGlow.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.25f))
                                .border(1.dp, if (expanded) BrightGold else CarvedBronze.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .clickable { selectedGearHint = if (expanded) null else hint }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(item.displayName, style = MaterialTheme.typography.labelMedium, color = BrightGold, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (expanded) hint else item.shortDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (expanded) ParchmentLight else ParchmentMid
                            )
                        }
                    }
                }

                // Active Statuses
                if (player.statuses.isNotEmpty()) {
                    Text("ACTIVE STATUSES", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        player.statuses.forEach { st ->
                            val c = if (st.type.isBuff) EmeraldGlow else RubyHazard
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.copy(alpha = 0.14f))
                                    .border(1.dp, c.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(st.type.displayName, style = MaterialTheme.typography.labelMedium, color = c)
                                Text("${st.turnsRemaining}T left", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                            }
                        }
                    }
                }

                // Match Stats
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniPill("COMBOS", "${player.stats.combosTriggered}", BrightGold, Modifier.weight(1f))
                    StatMiniPill("TRAPS", "${player.stats.trapsSprung}", TrapViolet, Modifier.weight(1f))
                    StatMiniPill("STABS", "${player.stats.backstabsLanded}", RubyHazard, Modifier.weight(1f))
                    StatMiniPill("HELPS", "${player.stats.rivalsHelped}", EmeraldGlow, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatMiniPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 8.sp, color = ParchmentMid, fontWeight = FontWeight.Bold)
        Text(value, style = MaterialTheme.typography.titleSmall, color = color)
    }
}

@Composable
fun SettingsDialog(
    progress: UserProgress,
    exactRoll: Boolean,
    gameSpeed: GameSpeed = GameSpeed.NORMAL,
    onToggleMusic: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleExactRoll: () -> Unit,
    onSelectSpeed: (GameSpeed) -> Unit = {},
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

                // Bot & Piece Pacing Speed Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Game & Bot Speed", style = MaterialTheme.typography.bodyLarge, color = ParchmentLight)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        GameSpeed.entries.forEach { sp ->
                            val selected = sp == gameSpeed
                            val desc = when (sp) {
                                GameSpeed.NORMAL -> "1x Normal"
                                GameSpeed.BRISK -> "1.5x Brisk"
                                GameSpeed.FAST -> "2x Fast"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) EmeraldPrimary else Color.Black.copy(alpha = 0.35f))
                                    .border(1.dp, if (selected) BrightGold else CarvedBronze.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .clickable { onSelectSpeed(sp) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else ParchmentMid,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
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

private data class GuidePage(
    val title: String,
    val badge: String,
    val body: String,
    val imageRes: Int
)

/**
 * 4-slide visual "How to Play" guide styled with the carved mahogany/bronze panel
 * and spring-animated JewelActionButton theme.
 */
@Composable
fun HowToPlayDialog(
    onDismiss: () -> Unit,
    siteArtRes: Int = R.drawable.img_board_emerald_1798479702586
) {
    val pages = remember(siteArtRes) {
        listOf(
            GuidePage(
                title = "Roll & Climb the Trail",
                badge = "STEP 1 OF 4",
                body = "Tap ROLL DICE to race toward Tile #100 (or #50 in Sprint). Green Boons grant gold and relics, Red Hazards bring jungle dangers, and Blue Mystery stones trigger wild surprises.",
                imageRes = R.drawable.guide_1_tiles
            ),
            GuidePage(
                title = "Gear Relics & 19 Combos",
                badge = "STEP 2 OF 4",
                body = "Carry up to 3 Gear Relics at once. Matching gear automatically intercepts hazards and triggers 19 secret combos—turning deadly ambushes into bonus gold and forward leaps.",
                imageRes = R.drawable.guide_2_combos
            ),
            GuidePage(
                title = "Gates, Traps & Tactics",
                badge = "STEP 3 OF 4",
                body = "Crossing Milestone Gates (#25, #50, #75) awards bonus gold and camp rest. Spend Tactics charges to plant hidden snare traps, sabotage rivals, or fire your Explorer's unique power.",
                imageRes = R.drawable.guide_3_tactics
            ),
            GuidePage(
                title = "Handheld or Tabletop Flat",
                badge = "STEP 4 OF 4",
                body = "Play solo against Smart Bots or pass-and-play with friends. Switch between Handheld and Tabletop (Flat) anytime from the top bar so everyone gets their own facing controls.",
                imageRes = siteArtRes
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CarvedWoodPanel(
            cornerRadius = 22.dp,
            borderColor = BrightGold,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HOW TO PLAY",
                        style = MaterialTheme.typography.titleLarge,
                        color = BrightGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("guide_skip_button")
                    ) {
                        Text(
                            text = "SKIP",
                            style = MaterialTheme.typography.labelMedium,
                            color = ParchmentMid,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { index ->
                    val page = pages[index]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MahoganyDark)
                                .border(1.5.dp, AntiqueGold, RoundedCornerShape(14.dp))
                        ) {
                            val req = remember(page.imageRes) {
                                ImageRequest.Builder(context)
                                    .data(page.imageRes)
                                    .size(960, 540)
                                    .crossfade(true)
                                    .build()
                            }
                            AsyncImage(
                                model = req,
                                contentDescription = page.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(BrightGold)
                                    .border(1.dp, MahoganyDark, RoundedCornerShape(7.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = page.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MahoganyDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = page.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = ParchmentLight,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = page.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentMid,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Pager indicator dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pages.size) { dotIndex ->
                        val active = dotIndex == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(7.dp)
                                .width(if (active) 22.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) BrightGold else CarvedBronze.copy(alpha = 0.55f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                JewelActionButton(
                    text = if (isLastPage) "GOT IT, LET'S PLAY!" else "NEXT",
                    isGoldStyle = !isLastPage,
                    onClick = {
                        if (isLastPage) {
                            onDismiss()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guide_next_button")
                )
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
fun MatchLogDialog(
    logs: List<String>,
    onDismiss: () -> Unit,
    players: List<PlayerState> = emptyList()
) {
    val ranked = remember(players) {
        players.sortedWith(
            compareBy<PlayerState> { it.isEliminated }
                .thenByDescending { it.tileIndex }
                .thenByDescending { it.gold }
        )
    }
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(cornerRadius = 20.dp, borderColor = CarvedBronze, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("STANDINGS & LOG", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = ParchmentLight)
                    }
                }
                if (ranked.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                        ranked.forEachIndexed { idx, p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (p.isEliminated) Color(0xFF331515) else Color.Black.copy(alpha = 0.28f))
                                    .border(1.dp, if (idx == 0 && !p.isEliminated) BrightGold else CarvedBronze.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium, color = if (p.isEliminated) RubyHazard else BrightGold)
                                    Text(p.name, style = MaterialTheme.typography.labelMedium, color = if (p.isEliminated) Color(0xFFFFB0B0) else ParchmentLight)
                                    if (p.isEliminated) {
                                        Text("OUT", fontSize = 8.sp, color = RubyHazard, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Text(
                                    text = "Tile #${p.tileIndex} · ${p.hearts}♥ · ${p.gold}G",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentMid
                                )
                            }
                        }
                    }
                    Text("RECENT EVENTS", style = MaterialTheme.typography.labelMedium, color = BrightGold, modifier = Modifier.padding(bottom = 4.dp))
                }
                if (logs.isEmpty()) {
                    Text("No events yet — roll the dice!", color = ParchmentMid, style = MaterialTheme.typography.bodyMedium)
                } else {
                    LazyColumn(modifier = Modifier.height(210.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

@Composable
fun MatchHistoryDialog(
    matches: List<MatchRecordEntity>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(cornerRadius = 20.dp, borderColor = BrightGold, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = BrightGold, modifier = Modifier.size(20.dp))
                        Text("EXPEDITION HISTORY", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = ParchmentLight)
                    }
                }
                if (matches.isEmpty()) {
                    Text(
                        text = "No completed expeditions yet. Finish a match to record your victory here!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentMid
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matches) { rec ->
                            val site = ExpeditionSites.byId(rec.siteId)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.28f))
                                    .border(1.dp, site.templeGlow.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rec.winnerName} Won • ${site.shortName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = BrightGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${rec.playerCount}P • ${rec.rounds} rds • ${rec.combosTriggered} combos • ${rec.trapsSprung} traps",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchmentMid
                                    )
                                }
                                Text(
                                    text = "+${rec.goldEarned}G",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldGlow
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
