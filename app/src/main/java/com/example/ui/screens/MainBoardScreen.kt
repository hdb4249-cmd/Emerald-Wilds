package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdaptiveBannerSlot
import com.example.domain.model.DiceSkin
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.ExplorerType
import com.example.domain.model.GameSpeed
import com.example.domain.model.GlobalWeather
import com.example.domain.model.HopTrailStyle
import com.example.domain.model.PlayMode
import com.example.domain.model.PlayerState
import com.example.domain.model.StatusType
import com.example.domain.model.TileType
import com.example.domain.model.TurnPhase
import com.example.engine.BoardGenerator
import com.example.engine.GameEngine
import com.example.ui.MainUiState
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.Die3DCube
import com.example.ui.components.ExplorerAvatarBadge
import com.example.ui.components.JewelActionButton
import com.example.ui.components.TabletopPlayerStation
import com.example.ui.components.VerticalTrailBoard
import com.example.ui.components.VfxBurstOverlay
import com.example.ui.components.WeatherAtmosphereOverlay
import com.example.ui.components.WoodenDiceTray
import com.example.ui.components.siteBoardArtRes
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.MahoganyMid
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RubyHazard
import com.example.ui.theme.SapphireWild
import com.example.ui.theme.TrapViolet
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Adventure Board HUD Layout:
 * - Compact top wooden player bar with auto-scroll, names, tile #, leader crown, bot/status dots & OUT state
 * - Slim floating Round / Site / Tile / Weather pill + live Speed toggle (1x / 1.5x / 2x)
 * - Readable live Status Ticker displaying turn updates, roll totals, modifiers, traps & bot actions
 * - Full-bleed 100-tile 4-zone vertical scrolling S-curve map with smooth parabolic hop physics
 * - Compact Ability / Tactics / clickable Gear & Status strip
 * - Carved bottom dock with Party button, spring-animated WoodenDiceTray, ROLL DICE button & Log
 */
@Composable
fun MainBoardScreen(
    uiState: MainUiState,
    onRollDice: () -> Unit,
    onOpenTactics: () -> Unit,
    onUseAbility: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenLog: () -> Unit,
    onCycleSpeed: () -> Unit = {},
    onTogglePlayMode: () -> Unit = {},
    onSelectDoublesChoice: (Boolean) -> Unit = {},
    onInspectPlayer: (Int) -> Unit = {},
    onPeekTile: (Int) -> Unit = {},
    equippedDiceSkin: DiceSkin = DiceSkin.IVORY_BONE,
    equippedHopTrail: HopTrailStyle = HopTrailStyle.CLASSIC,
    onSelectGearTooltip: (String?) -> Unit = {}
) {
    val gs = uiState.gameState
    val site = ExpeditionSites.byId(gs.siteId)
    val actor = gs.activePlayer
    val canHumanAct = actor != null &&
        !actor.isBot &&
        !actor.isEliminated &&
        gs.turnPhase == TurnPhase.PRE_ROLL &&
        !uiState.isDiceRolling &&
        !uiState.isAnimatingMove

    // Damped screen shake triggered by Hazards, Traps, Backstabs, Eliminations, or Quakes
    val shakeProgress = remember { Animatable(0f) }
    LaunchedEffect(gs.shakeTriggerId) {
        if (gs.shakeTriggerId != 0L) {
            shakeProgress.snapTo(0f)
            shakeProgress.animateTo(1f, animationSpec = tween(durationMillis = 300))
        }
    }
    val shakeAmplitude = if (shakeProgress.value in 0.001f..0.999f) {
        exp(-4.5f * shakeProgress.value) * 20f
    } else 0f
    val shakeOffsetX = (sin(shakeProgress.value * 44f) * shakeAmplitude).roundToInt()
    val shakeOffsetY = (cos(shakeProgress.value * 36f) * shakeAmplitude * 0.6f).roundToInt()

    val isTabletop = uiState.playMode == PlayMode.TABLETOP_FLAT
    val (topPlayers, bottomPlayers) = remember(gs.players) {
        GameEngine.splitTabletopPlayers(gs.players)
    }
    val leaderTile = remember(gs.players) {
        gs.players.filter { !it.isEliminated }.maxOfOrNull { it.tileIndex } ?: -1
    }

    // Pre-warm all 24 event card illustrations once on match launch so first reveals never stutter
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val loader = Coil.imageLoader(context)
        listOf(
            R.drawable.card_r_viper, R.drawable.card_r_quicksand, R.drawable.card_r_rhino,
            R.drawable.card_r_bridge, R.drawable.card_r_boulder, R.drawable.card_r_jaguar,
            R.drawable.card_r_eclipse, R.drawable.card_g_spring, R.drawable.card_g_zipline,
            R.drawable.card_g_idol, R.drawable.card_g_machete, R.drawable.card_g_elephant,
            R.drawable.card_g_compass, R.drawable.card_g_shield, R.drawable.card_b_vortex,
            R.drawable.card_b_chest, R.drawable.card_b_duel, R.drawable.card_b_shaman,
            R.drawable.card_b_drums, R.drawable.card_b_potion, R.drawable.card_b_tablets,
            R.drawable.img_event_hazard_1798479261260, R.drawable.img_event_boon_1798479259306,
            R.drawable.img_event_totem_1798479260257
        ).forEach { resId ->
            loader.enqueue(
                ImageRequest.Builder(context)
                    .data(resId)
                    .size(384, 384)
                    .build()
            )
        }
    }
    LaunchedEffect(site.id) {
        val loader = Coil.imageLoader(context)
        listOf(
            R.drawable.map_canopy_zone_1,
            R.drawable.map_canopy_zone_2,
            R.drawable.map_canopy_zone_3,
            siteBoardArtRes(site.id)
        ).forEach { resId ->
            loader.enqueue(
                ImageRequest.Builder(context)
                    .data(resId)
                    .size(1080, 1920)
                    .crossfade(false)
                    .build()
            )
        }
    }

    // Pause background board infinite animations while any modal/dialog is open
    val isBoardPaused = gs.pendingCard != null ||
        (gs.turnPhase == TurnPhase.ELIMINATED_NOTICE && gs.eliminationMessage != null) ||
        uiState.showTacticsSheet ||
        uiState.showPauseMenu ||
        uiState.inspectedPlayerId != null ||
        uiState.showSettingsDialog ||
        uiState.showHowToPlayDialog ||
        uiState.showMatchLogDialog ||
        uiState.showMatchHistoryDialog ||
        uiState.showVaultDialog ||
        uiState.showDailyChestDialog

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
            if (isTabletop) {
                // 1A. TABLETOP TOP EDGE (180° rotated stations facing players across the table)
                if (topPlayers.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(MahoganyDark, MahoganyMid)))
                            .border(width = 1.dp, color = CarvedBronze.copy(alpha = 0.55f))
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val compactTop = topPlayers.size >= 3
                        topPlayers.forEach { p ->
                            val isActive = p.id == actor?.id && !p.isEliminated
                            TabletopPlayerStation(
                                player = p,
                                isActive = isActive,
                                isLeader = leaderTile > 0 && p.tileIndex == leaderTile,
                                canRoll = isActive && canHumanAct,
                                isRolling = isActive && uiState.isDiceRolling,
                                isMoving = isActive && uiState.isAnimatingMove,
                                die1 = gs.die1,
                                die2 = gs.die2,
                                lastRollTotal = gs.lastRollTotal,
                                rotate180 = true,
                                compactMode = compactTop,
                                onRollDice = onRollDice,
                                onUseAbility = onUseAbility,
                                onOpenTactics = onOpenTactics,
                                onInspectPlayer = onInspectPlayer,
                                turnFlashSeqId = gs.turnFlashSeqId,
                                diceSkin = equippedDiceSkin,
                                showCalloutPill = uiState.showDiceCalloutPill,
                                rollBreakdown = gs.lastRollBreakdown,
                                hasBounty = gs.bountyPlayerId == p.id,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                // 1B. HANDHELD TOP WOODEN PLAYER HUD BAR (2–6 players, clickable to inspect)
                TopPlayerHudBar(
                    players = gs.players,
                    activePlayerId = actor?.id,
                    onOpenMenu = onOpenMenu,
                    onOpenLog = onOpenLog,
                    onInspectPlayer = onInspectPlayer
                )
            }

            // 2. FULL-BLEED 100-TILE (101-NODE) VERTICAL SCROLLING S-CURVE BOARD
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(site.bgBottom)
                    .clipToBounds()
                    .offset { IntOffset(shakeOffsetX, shakeOffsetY) }
            ) {
                VerticalTrailBoard(
                    gameState = gs,
                    site = site,
                    hoppingPlayerId = uiState.hoppingPlayerId,
                    hopBounceFraction = uiState.hopBounceFraction,
                    pawnHopAnim = uiState.pawnHopAnim,
                    pawnTileOverrides = uiState.pawnTileOverrides,
                    trailTiles = uiState.trailTiles,
                    targetBeaconTile = uiState.targetBeaconTile,
                    hopTrailStyle = equippedHopTrail,
                    isPaused = isBoardPaused,
                    onTileClick = onPeekTile,
                    modifier = Modifier.fillMaxSize()
                )

                // Top Overlay Column: Compact Edge Icons (Tabletop) + Floating Info Pill + Speed Chip + Status Ticker
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 8.dp, end = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isTabletop) {
                            IconButton(
                                onClick = onOpenMenu,
                                modifier = Modifier
                                    .size(34.dp)
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(MahoganyDark.copy(alpha = 0.92f))
                                    .border(1.2.dp, BrightGold.copy(alpha = 0.78f), CircleShape)
                                    .testTag("board_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.cd_menu),
                                    tint = BrightGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        val weatherIcon = when (gs.weather) {
                            GlobalWeather.SUNLIT -> Icons.Rounded.WbSunny
                            GlobalWeather.MONSOON -> Icons.Rounded.WaterDrop
                            GlobalWeather.ECLIPSE -> Icons.Rounded.NightsStay
                            GlobalWeather.CLEAR -> Icons.Rounded.Air
                        }
                        val weatherTint = when (gs.weather) {
                            GlobalWeather.SUNLIT -> BrightGold
                            GlobalWeather.MONSOON -> SapphireWild
                            GlobalWeather.ECLIPSE -> RubyHazard
                            GlobalWeather.CLEAR -> site.templeGlow
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .shadow(6.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(MahoganyDark.copy(alpha = 0.94f), MahoganyMid.copy(alpha = 0.94f))))
                                .border(1.3.dp, BrightGold.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = BrightGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "RD ${gs.roundNumber} • ${actor?.tileIndex ?: 0}/${gs.goalTile}",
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Icon(
                                    imageVector = weatherIcon,
                                    contentDescription = gs.weather.displayName,
                                    tint = weatherTint,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (gs.weatherRoundsLeft > 0) "${gs.weather.displayName}(${gs.weatherRoundsLeft})" else gs.weather.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentLight,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Compact live speed toggle chip (1x / 1.5x / 2x)
                        Row(
                            modifier = Modifier
                                .shadow(6.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(MahoganyDark.copy(alpha = 0.94f))
                                .border(
                                    width = 1.2.dp,
                                    color = if (uiState.gameSpeed == GameSpeed.NORMAL) CarvedBronze else EmeraldGlow,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(onClick = onCycleSpeed)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("speed_toggle_chip"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Toggle game speed",
                                tint = if (uiState.gameSpeed == GameSpeed.NORMAL) BrightGold else EmeraldGlow,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = uiState.gameSpeed.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.gameSpeed == GameSpeed.NORMAL) BrightGold else EmeraldGlow,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        // Compact live Tabletop <-> Handheld toggle chip
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .background(MahoganyDark.copy(alpha = 0.94f))
                                .border(
                                    width = 1.2.dp,
                                    color = if (isTabletop) EmeraldGlow else BrightGold.copy(alpha = 0.78f),
                                    shape = CircleShape
                                )
                                .clickable(onClick = onTogglePlayMode)
                                .testTag("play_mode_toggle_chip"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isTabletop) Icons.Rounded.Dashboard else Icons.Rounded.Smartphone,
                                contentDescription = if (isTabletop) "Switch to Handheld mode" else "Switch to Tabletop mode",
                                tint = if (isTabletop) EmeraldGlow else BrightGold,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        if (isTabletop) {
                            IconButton(
                                onClick = onOpenLog,
                                modifier = Modifier
                                    .size(34.dp)
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(MahoganyDark.copy(alpha = 0.92f))
                                    .border(1.2.dp, BrightGold.copy(alpha = 0.78f), CircleShape)
                                    .testTag("board_log_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Leaderboard,
                                    contentDescription = "Standings and expedition log",
                                    tint = BrightGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Live Turn / Roll / Bot Action Ticker Banner
                    if (gs.statusBanner.isNotBlank()) {
                        AnimatedContent(
                            targetState = gs.statusBanner,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "status_ticker"
                        ) { banner ->
                            Box(
                                modifier = Modifier
                                    .shadow(4.dp, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .border(
                                        1.dp,
                                        (actor?.explorer?.accentColor ?: CarvedBronze).copy(alpha = 0.75f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = banner,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentLight,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Active Pre-Roll Status Modifier Warning Pill (so Rooted / Slowed / Confused are unmistakable!)
                    if (actor != null && gs.turnPhase == TurnPhase.PRE_ROLL) {
                        val modifierAlert = when {
                            actor.hasStatus(StatusType.ROOTED) -> "ROOTED — Next roll skipped" to RubyHazard
                            actor.hasStatus(StatusType.CONFUSED) -> "CONFUSED — Next roll moves backward" to RubyHazard
                            actor.hasStatus(StatusType.SLOWED) -> "SLOWED — Rolling 1 die" to RubyHazard
                            actor.hasStatus(StatusType.CAPPED_FOUR) -> "CAPPED — Roll max 4" to RubyHazard
                            actor.hasStatus(StatusType.PHANTOM_DICE) -> "PHANTOM DICE — Match 2 of 3 for +6" to SapphireWild
                            actor.hasStatus(StatusType.TWIN_PATHS) -> "TWIN PATHS — Next Red flips to +4 & +60G" to EmeraldGlow
                            actor.hasStatus(StatusType.DOUBLE_ROLL) -> "LUCKY ROLL — Rolls twice & keeps higher" to EmeraldGlow
                            actor.hasStatus(StatusType.SWIFT) -> "SWIFT — +2 bonus to roll" to EmeraldGlow
                            actor.hasStatus(StatusType.HEXED) -> "HEXED — Next Green acts as Red" to RubyHazard
                            else -> null
                        }
                        if (modifierAlert != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(modifierAlert.second.copy(alpha = 0.22f))
                                    .border(1.dp, modifierAlert.second, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = modifierAlert.first,
                                    fontSize = 9.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Active Final-Stretch Twist pill once any explorer enters the Temple Approach
                    if (gs.templeAwakened) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(BrightGold.copy(alpha = 0.18f))
                                .border(1.dp, BrightGold.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                .testTag("temple_awakened_badge")
                        ) {
                            Text(
                                text = "TEMPLE AWAKENED • 10+ Roll +2 • Relic Counter +80G",
                                fontSize = 9.sp,
                                color = BrightGold,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Mapmaker Passive ("Surveyor"): Live 3-Tile-Ahead Preview Pill
                if (actor != null && actor.explorer == ExplorerType.MAPMAKER && !actor.isEliminated && gs.boardTiles.isNotEmpty()) {
                    val ahead = (1..3).mapNotNull { offset -> gs.boardTiles.getOrNull(actor.tileIndex + offset) }
                    if (ahead.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, bottom = 12.dp)
                                .shadow(6.dp, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .background(MahoganyDark.copy(alpha = 0.90f))
                                .border(1.2.dp, actor.explorer.accentColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("AHEAD:", fontSize = 8.sp, color = BrightGold, fontWeight = FontWeight.ExtraBold)
                            ahead.forEach { t ->
                                val c = when (t.type) {
                                    TileType.RED -> RubyHazard
                                    TileType.GREEN -> EmeraldGlow
                                    TileType.BLUE -> SapphireWild
                                    else -> BrightGold
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(c.copy(alpha = 0.24f))
                                        .border(1.dp, c, RoundedCornerShape(6.dp))
                                        .clickable { onPeekTile(t.index) }
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "#${t.index}",
                                        fontSize = 8.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Full-Screen Weather Atmosphere Overlay (Monsoon rain, Eclipse vignette, Sunlit rays)
                WeatherAtmosphereOverlay(
                    weather = gs.weather,
                    isPaused = isBoardPaused,
                    modifier = Modifier.fillMaxSize()
                )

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
                        .padding(top = 96.dp)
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

                // Center-Board Hero Dice Roll Showcase (two chunky 86dp 3D cubes rotated toward active player!)
                val heroRotateTop = isTabletop && actor != null && topPlayers.any { it.id == actor.id }
                this@Column.AnimatedVisibility(
                    visible = uiState.isDiceRolling,
                    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Column(
                        modifier = Modifier
                            .graphicsLayer { rotationZ = if (heroRotateTop) 180f else 0f }
                            .shadow(18.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(MahoganyMid.copy(alpha = 0.90f), MahoganyDark.copy(alpha = 0.86f))
                                )
                            )
                            .border(2.dp, BrightGold.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (actor != null) {
                            Text(
                                text = "${actor.name.uppercase()} ROLLING",
                                fontSize = 10.sp,
                                color = BrightGold,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Die3DCube(
                                value = gs.die1.coerceIn(1, 6),
                                size = 86.dp,
                                skin = equippedDiceSkin,
                                isRolling = uiState.isDiceRolling,
                                dieSeed = 1
                            )
                            if (gs.die2 > 0) {
                                Die3DCube(
                                    value = gs.die2.coerceIn(1, 6),
                                    size = 86.dp,
                                    skin = equippedDiceSkin,
                                    isRolling = uiState.isDiceRolling,
                                    dieSeed = -1
                                )
                            }
                        }
                    }
                }

                // Compact "Controlled Step" Doubles Choice Overlay (rotates 180° for top-edge Tabletop players)
                val doublesChoice = gs.pendingDoublesChoice
                this@Column.AnimatedVisibility(
                    visible = gs.turnPhase == TurnPhase.DOUBLES_CHOICE && doublesChoice != null,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.90f),
                    exit = fadeOut(tween(140)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    if (doublesChoice != null) {
                        val isBotChoosing = actor?.isBot == true
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 18.dp)
                                .widthIn(max = 320.dp)
                                .graphicsLayer { rotationZ = if (heroRotateTop) 180f else 0f }
                                .shadow(18.dp, RoundedCornerShape(22.dp))
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(MahoganyMid.copy(alpha = 0.97f), MahoganyDark.copy(alpha = 0.97f))
                                    )
                                )
                                .border(2.dp, BrightGold, RoundedCornerShape(22.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("doubles_choice_overlay"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "DOUBLES (${doublesChoice.dieValue} + ${doublesChoice.dieValue})!",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isBotChoosing) "${actor?.name ?: "Bot"} choosing stride..." else "Choose your landing spot",
                                style = MaterialTheme.typography.bodySmall,
                                color = ParchmentLight,
                                textAlign = TextAlign.Center
                            )
                            val fullLabel = buildString {
                                append("FULL SURGE (+${doublesChoice.fullMove} → #${doublesChoice.fullTile})")
                                if (doublesChoice.fullBadge.isNotEmpty()) append(" • ${doublesChoice.fullBadge}")
                            }
                            val halfLabel = buildString {
                                append("CONTROLLED (+${doublesChoice.halfMove} → #${doublesChoice.halfTile})")
                                if (doublesChoice.halfBadge.isNotEmpty()) append(" • ${doublesChoice.halfBadge}")
                            }
                            if (isBotChoosing) {
                                listOf(true to fullLabel, false to halfLabel).forEach { (isFull, lbl) ->
                                    val picked = doublesChoice.botPickFull == isFull
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (picked) BrightGold.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.28f))
                                            .border(
                                                width = if (picked) 2.dp else 1.dp,
                                                color = if (picked) BrightGold else CarvedBronze.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (picked) BrightGold else ParchmentLight,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                JewelActionButton(
                                    text = fullLabel,
                                    isGoldStyle = true,
                                    onClick = { onSelectDoublesChoice(true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("doubles_full_surge_button")
                                )
                                JewelActionButton(
                                    text = halfLabel,
                                    isGoldStyle = false,
                                    onClick = { onSelectDoublesChoice(false) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("doubles_controlled_step_button")
                                )
                            }
                        }
                    }
                }
            }

            if (isTabletop) {
                // 3A. TABLETOP BOTTOM EDGE (Upright player stations facing near players)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(MahoganyMid, MahoganyDark)))
                        .border(width = 1.dp, color = CarvedBronze.copy(alpha = 0.55f))
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val compactBottom = bottomPlayers.size >= 3
                    bottomPlayers.forEach { p ->
                        val isActive = p.id == actor?.id && !p.isEliminated
                        TabletopPlayerStation(
                            player = p,
                            isActive = isActive,
                            isLeader = leaderTile > 0 && p.tileIndex == leaderTile,
                            canRoll = isActive && canHumanAct,
                            isRolling = isActive && uiState.isDiceRolling,
                            isMoving = isActive && uiState.isAnimatingMove,
                            die1 = gs.die1,
                            die2 = gs.die2,
                            lastRollTotal = gs.lastRollTotal,
                            rotate180 = false,
                            compactMode = compactBottom,
                            onRollDice = onRollDice,
                            onUseAbility = onUseAbility,
                            onOpenTactics = onOpenTactics,
                            onInspectPlayer = onInspectPlayer,
                            turnFlashSeqId = gs.turnFlashSeqId,
                            diceSkin = equippedDiceSkin,
                            showCalloutPill = uiState.showDiceCalloutPill,
                            rollBreakdown = gs.lastRollBreakdown,
                            hasBounty = gs.bountyPlayerId == p.id,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                // 3B. HANDHELD SLIM ACTIVE ABILITY / TACTICS / CLICKABLE GEAR & STATUS STRIP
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
                            borderColor = if (actor.statuses.isNotEmpty()) EmeraldGlow.copy(alpha = 0.8f) else CarvedBronze.copy(alpha = 0.7f),
                            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 5.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .clickable { onInspectPlayer(actor.id) }
                                .testTag("active_gear_button")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "GEAR ${actor.inventory.size}/3",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = BrightGold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    actor.statuses.take(2).forEach { st ->
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (st.type.isBuff) EmeraldGlow else RubyHazard)
                                        )
                                    }
                                    Text(
                                        text = when {
                                            actor.inventory.isNotEmpty() -> actor.inventory.joinToString("·") { it.displayName.take(3) }
                                            actor.statuses.isNotEmpty() -> actor.statuses.first().type.displayName
                                            else -> "VIEW"
                                        },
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
                }

                // Tap-to-preview combo tooltip bar when a carried gear chip is tapped
                if (actor != null && uiState.selectedGearTooltip != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmeraldDeep.copy(alpha = 0.96f))
                            .border(1.dp, BrightGold)
                            .clickable { onSelectGearTooltip(null) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.selectedGearTooltip,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                if (actor != null && actor.inventory.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MahoganyDark)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("COMBOS:", fontSize = 8.sp, color = ParchmentMid, fontWeight = FontWeight.Bold)
                        actor.inventory.forEach { item ->
                            val hint = item.comboHint()
                            val active = uiState.selectedGearTooltip == hint
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) BrightGold.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.35f))
                                    .border(0.9.dp, if (active) BrightGold else CarvedBronze, RoundedCornerShape(6.dp))
                                    .clickable { onSelectGearTooltip(hint) }
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(item.displayName, fontSize = 8.5.sp, color = if (active) BrightGold else ParchmentLight, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Handheld dice breakdown callout pill right above the dock
                if (uiState.showDiceCalloutPill && gs.lastRollBreakdown.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmeraldDeep.copy(alpha = 0.96f))
                            .border(1.2.dp, BrightGold)
                            .padding(vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = gs.lastRollBreakdown,
                            style = MaterialTheme.typography.labelMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // 4. HANDHELD CARVED BOTTOM CONTROL DOCK
                BottomDiceDock(
                    actor = actor,
                    die1 = gs.die1,
                    die2 = gs.die2,
                    lastRollTotal = gs.lastRollTotal,
                    isRolling = uiState.isDiceRolling,
                    isMoving = uiState.isAnimatingMove,
                    canRoll = canHumanAct,
                    diceSkin = equippedDiceSkin,
                    onRollDice = onRollDice,
                    onOpenParty = { actor?.let { onInspectPlayer(it.id) } ?: onOpenTactics() },
                    onOpenLog = onOpenLog
                )
            }

            // 5. 8dp MAHOGANY SAFE DIVIDER (prevents mis-taps on the AdMob Banner below)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Brush.verticalGradient(listOf(MahoganyDark, Color(0xFF1A0D07), MahoganyDark)))
                    .border(width = 0.75.dp, color = CarvedBronze.copy(alpha = 0.55f))
            )

            // 6. CLEAN 50dp ADMOB ADAPTIVE BANNER SAFE ZONE (Official Test Ad Unit)
            AdaptiveBannerSlot(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TopPlayerHudBar(
    players: List<PlayerState>,
    activePlayerId: Int?,
    onOpenMenu: () -> Unit,
    onOpenLog: () -> Unit,
    onInspectPlayer: (Int) -> Unit
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val leaderTile = players.filter { !it.isEliminated }.maxOfOrNull { it.tileIndex } ?: -1

    // Automatically scroll active player chip into view in 4–6 player matches
    LaunchedEffect(activePlayerId, players.size) {
        val activeIdx = players.indexOfFirst { it.id == activePlayerId }
        if (activeIdx >= 0) {
            val approxItemWidthPx = with(density) { 80.dp.toPx() }
            val targetPx = ((activeIdx - 1) * approxItemWidthPx).roundToInt().coerceAtLeast(0)
            scrollState.animateScrollTo(targetPx.coerceAtMost(scrollState.maxValue))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(MahoganyLight, MahoganyMid, MahoganyDark)))
            .border(width = 1.5.dp, color = CarvedBronze)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MahoganyDark.copy(alpha = 0.75f))
                .border(1.2.dp, BrightGold.copy(alpha = 0.7f), CircleShape)
                .testTag("board_menu_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_menu),
                tint = BrightGold,
                modifier = Modifier.size(20.dp)
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            players.forEach { player ->
                val isActive = player.id == activePlayerId && !player.isEliminated
                val isLeader = !player.isEliminated && leaderTile > 0 && player.tileIndex == leaderTile
                val chipAlpha = if (player.isEliminated) 0.52f else 1f
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .alpha(chipAlpha)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            when {
                                player.isEliminated -> Color(0xFF2B1313)
                                isActive -> EmeraldDeep.copy(alpha = 0.85f)
                                else -> Color.Black.copy(alpha = 0.28f)
                            }
                        )
                        .border(
                            width = if (isActive) 2.dp else 1.dp,
                            color = when {
                                player.isEliminated -> RubyHazard.copy(alpha = 0.7f)
                                isActive -> BrightGold
                                else -> CarvedBronze.copy(alpha = 0.6f)
                            },
                            shape = RoundedCornerShape(11.dp)
                        )
                        .clickable { onInspectPlayer(player.id) }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag(if (isActive) "hud_active_player" else "hud_player_${player.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (isLeader) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "Leader",
                                tint = BrightGold,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = player.name.take(6),
                            fontSize = 8.sp,
                            color = if (player.isEliminated) Color(0xFFFFA0A0) else if (isActive) BrightGold else ParchmentLight,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    Box(contentAlignment = Alignment.BottomEnd) {
                        ExplorerAvatarBadge(
                            explorer = player.explorer,
                            size = 32.dp,
                            isActive = isActive
                        )
                        // Mini status dot on top-right of avatar
                        if (!player.isEliminated && player.statuses.isNotEmpty()) {
                            val hasDebuff = player.statuses.any { !it.type.isBuff }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (hasDebuff) RubyHazard else EmeraldGlow)
                                    .border(1.dp, MahoganyDark, CircleShape)
                            )
                        }
                        if (player.isEliminated) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xDD7A1414))
                                    .padding(horizontal = 3.dp, vertical = 0.dp)
                            ) {
                                Text("OUT", fontSize = 7.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MahoganyDark)
                                    .border(0.8.dp, RubyHazard, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 3.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = RubyHazard, modifier = Modifier.size(7.dp))
                                Text("${player.hearts}", fontSize = 7.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "#${player.tileIndex}",
                            fontSize = 8.sp,
                            color = siteTileAccent(player.isEliminated, isActive),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(8.dp))
                        Text(
                            text = "${player.gold}",
                            fontSize = 8.sp,
                            color = if (isActive) BrightGold else ParchmentMid,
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
                .size(44.dp)
                .clip(CircleShape)
                .background(MahoganyDark.copy(alpha = 0.75f))
                .border(1.2.dp, BrightGold.copy(alpha = 0.7f), CircleShape)
                .testTag("board_log_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Leaderboard,
                contentDescription = "Standings and expedition log",
                tint = BrightGold,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun siteTileAccent(isEliminated: Boolean, isActive: Boolean): Color = when {
    isEliminated -> Color(0xFFFF8A80)
    isActive -> EmeraldGlow
    else -> ParchmentLight
}

@Composable
private fun BottomDiceDock(
    actor: PlayerState?,
    die1: Int,
    die2: Int,
    lastRollTotal: Int,
    isRolling: Boolean,
    isMoving: Boolean,
    canRoll: Boolean,
    diceSkin: DiceSkin = DiceSkin.IVORY_BONE,
    onRollDice: () -> Unit,
    onOpenParty: () -> Unit,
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
            icon = Icons.Rounded.Groups,
            label = "INFO",
            onClick = onOpenParty,
            modifier = Modifier.testTag("dock_cards_button")
        )

        // Upgraded Carved Mahogany Dice Tray with 3D tumbling dice & unlocked DiceSkin!
        WoodenDiceTray(
            die1 = die1,
            die2 = die2,
            isRolling = isRolling,
            enabled = canRoll,
            onRollClick = onRollDice,
            dieSize = 34.dp,
            lastRollTotal = lastRollTotal,
            skin = diceSkin,
            modifier = Modifier
                .weight(1.05f)
                .height(64.dp)
        )

        val label = when {
            isRolling -> "ROLLING..."
            isMoving -> "MOVING..."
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
