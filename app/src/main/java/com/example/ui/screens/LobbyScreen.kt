package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.UserProgress
import com.example.domain.model.BotDifficulty
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.ExplorerType
import com.example.domain.model.GameSpeed
import com.example.domain.model.LobbySeatConfig
import com.example.domain.model.MatchLength
import com.example.domain.model.PlayMode
import com.example.ui.MainUiState
import com.example.ui.components.BiomeAmbientParticles
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.EditExplorerDialog
import com.example.ui.components.JewelActionButton
import com.example.ui.components.MatchRulesTuneDialog
import com.example.ui.components.siteBoardArtRes
import com.example.ui.components.explorerPortraitRes
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import kotlin.math.absoluteValue

/**
 * Single-screen carved jungle Expedition Lobby featuring a swipeable Hero Map Carousel,
 * a 2×3 visual party grid with modal seat editor, a compact rules pill bar, and a
 * dynamic START / UNLOCK primary CTA.
 */
@Composable
fun LobbyScreen(
    uiState: MainUiState,
    progress: UserProgress,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onAddConfiguredSeat: (String, ExplorerType, Boolean, BotDifficulty) -> Unit,
    onUpdateSeatConfig: (Int, String, ExplorerType, Boolean, BotDifficulty) -> Unit,
    onRemoveSeat: (Int) -> Unit,
    onSelectOrUnlockSite: (String) -> Unit,
    onWatchAdSiteTrial: (String) -> Unit = {},
    onToggleExactRoll: () -> Unit,
    onSelectPlayMode: (PlayMode) -> Unit,
    onSelectMatchLength: (MatchLength) -> Unit = {},
    onSelectGameSpeed: (GameSpeed) -> Unit = {},
    onStartExpedition: () -> Unit
) {
    val sites = ExpeditionSites.ALL
    val initialPage = remember {
        sites.indexOfFirst { it.id == uiState.selectedSiteId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { sites.size }
    )
    val previewedSite = sites[pagerState.currentPage]
    val isPreviewUnlocked = previewedSite.id in progress.unlockedSiteIds
    val isPreviewTrial = previewedSite.id == uiState.trialSiteId
    val isPreviewPlayable = isPreviewUnlocked || isPreviewTrial

    // Keep playable selection synced as the user swipes through unlocked/trial maps,
    // without auto-charging Gold when peeking at locked sites.
    LaunchedEffect(pagerState.currentPage, isPreviewPlayable) {
        if (isPreviewPlayable && uiState.selectedSiteId != previewedSite.id) {
            onSelectOrUnlockSite(previewedSite.id)
        }
    }

    // Editor dialog state: null = closed; Editing(seat) = edit existing; Creating = new seat.
    var showCreateSeatDialog by remember { mutableStateOf(false) }
    var editingSeatSlot by remember { mutableStateOf<Int?>(null) }
    var showTuneDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(previewedSite.bgTop, previewedSite.bgBottom)))
    ) {
        BiomeAmbientParticles(site = previewedSite, modifier = Modifier.fillMaxSize(), count = 14)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Compact Top Header Bar
            LobbyTopBar(
                bankedGold = progress.bankedGold,
                onBack = onBack,
                onSettings = onSettings,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // 2. Hero Map Carousel with left/right peek + 4 pager dots
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.05f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 28.dp),
                    pageSpacing = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 160.dp, max = 270.dp)
                ) { page ->
                    val site = sites[page]
                    val unlocked = site.id in progress.unlockedSiteIds
                    val trial = site.id == uiState.trialSiteId
                    val pageOffset = (
                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                    val scale = 1f - 0.07f * pageOffset
                    val alpha = 1f - 0.30f * pageOffset

                    HeroSiteCard(
                        site = site,
                        isUnlocked = unlocked,
                        isTrialActive = trial,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            },
                        onWatchAdTrial = { onWatchAdSiteTrial(site.id) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 4 Pager Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sites.forEachIndexed { index, _ ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (active) 20.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) EmeraldGlow else ParchmentMid.copy(alpha = 0.42f)
                                )
                        )
                    }
                }
            }

            // 3. 2×3 Visual Party Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PartySectionDivider(seatCount = uiState.seats.size)

                // Render 2 rows of 3 square slots
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (row in 0..1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (col in 0..2) {
                                val slotIdx = row * 3 + col
                                val seat = uiState.seats.getOrNull(slotIdx)
                                when {
                                    seat != null -> FilledPartyCard(
                                        seat = seat,
                                        modifier = Modifier.weight(1f),
                                        onClick = { editingSeatSlot = seat.slotIndex }
                                    )
                                    slotIdx == uiState.seats.size -> AddExplorerSlotCard(
                                        modifier = Modifier.weight(1f),
                                        onClick = { showCreateSeatDialog = true }
                                    )
                                    else -> EmptyRuneSlotCard(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 4. Sleek Rules Pill Bar + 5. Dynamic Bottom CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LobbyRulesPillBar(
                    playMode = uiState.playMode,
                    matchLength = uiState.matchLength,
                    exactRollRequired = uiState.exactRollRequired,
                    gameSpeed = uiState.gameSpeed,
                    onTogglePlayMode = {
                        val next = if (uiState.playMode == PlayMode.TABLETOP_FLAT) {
                            PlayMode.HANDHELD
                        } else {
                            PlayMode.TABLETOP_FLAT
                        }
                        onSelectPlayMode(next)
                    },
                    onToggleMatchLength = {
                        val next = if (uiState.matchLength == MatchLength.FULL_100) {
                            MatchLength.SPRINT_50
                        } else {
                            MatchLength.FULL_100
                        }
                        onSelectMatchLength(next)
                    },
                    onOpenTune = { showTuneDialog = true }
                )

                if (isPreviewPlayable) {
                    JewelActionButton(
                        text = "START EXPEDITION",
                        isGoldStyle = false,
                        onClick = {
                            if (uiState.selectedSiteId != previewedSite.id) {
                                onSelectOrUnlockSite(previewedSite.id)
                            }
                            onStartExpedition()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_expedition_button")
                    )
                } else {
                    JewelActionButton(
                        text = "UNLOCK ${previewedSite.shortName.uppercase()} (${previewedSite.unlockCost}G)",
                        isGoldStyle = true,
                        leadingIcon = Icons.Rounded.LockOpen,
                        onClick = { onSelectOrUnlockSite(previewedSite.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("unlock_site_button")
                    )
                }
            }
        }
    }

    // Carved Edit Explorer modal (existing seat)
    editingSeatSlot?.let { slotIdx ->
        val seat = uiState.seats.firstOrNull { it.slotIndex == slotIdx }
        if (seat != null) {
            EditExplorerDialog(
                editingSeat = seat,
                allSeats = uiState.seats,
                canRemove = uiState.seats.size > 2,
                onSave = { name, explorer, isBot, difficulty ->
                    onUpdateSeatConfig(slotIdx, name, explorer, isBot, difficulty)
                    editingSeatSlot = null
                },
                onRemove = {
                    onRemoveSeat(slotIdx)
                    editingSeatSlot = null
                },
                onDismiss = { editingSeatSlot = null }
            )
        }
    }

    // Carved Add Explorer modal (tapping dashed "+ ADD EXPLORER" slot)
    if (showCreateSeatDialog) {
        EditExplorerDialog(
            editingSeat = null,
            allSeats = uiState.seats,
            canRemove = false,
            onSave = { name, explorer, isBot, difficulty ->
                onAddConfiguredSeat(name, explorer, isBot, difficulty)
                showCreateSeatDialog = false
            },
            onDismiss = { showCreateSeatDialog = false }
        )
    }

    // Compact Rules Tune modal (Exact Roll + Game Speed)
    if (showTuneDialog) {
        MatchRulesTuneDialog(
            exactRollRequired = uiState.exactRollRequired,
            gameSpeed = uiState.gameSpeed,
            onToggleExactRoll = onToggleExactRoll,
            onSelectSpeed = onSelectGameSpeed,
            onDismiss = { showTuneDialog = false }
        )
    }
}

@Composable
private fun LobbyTopBar(
    bankedGold: Int,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CarvedWoodPanel(
            cornerRadius = 24.dp,
            borderColor = AntiqueGold,
            contentPadding = PaddingValues(0.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("lobby_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = BrightGold
                )
            }
        }

        CarvedWoodPanel(
            cornerRadius = 14.dp,
            borderColor = BrightGold,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 5.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "EMERALD WILDS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
                    color = EmeraldGlow,
                    maxLines = 1
                )
                Text(
                    text = "EXPEDITION",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(MahoganyDark.copy(alpha = 0.92f))
                    .border(1.4.dp, AntiqueGold, RoundedCornerShape(20.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("lobby_gold_bank")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = "Banked gold",
                    tint = BrightGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$bankedGold G",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }

            CarvedWoodPanel(
                cornerRadius = 24.dp,
                borderColor = AntiqueGold,
                contentPadding = PaddingValues(0.dp)
            ) {
                IconButton(
                    onClick = onSettings,
                    modifier = Modifier.testTag("lobby_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = BrightGold
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSiteCard(
    site: ExpeditionSite,
    isUnlocked: Boolean,
    isTrialActive: Boolean,
    modifier: Modifier = Modifier,
    onWatchAdTrial: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val boardRes = siteBoardArtRes(site.id)
    val previewPainter = if (LocalInspectionMode.current) painterResource(boardRes) else null

    Box(
        modifier = modifier
            .shadow(12.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .border(
                width = 2.dp,
                color = if (isUnlocked || isTrialActive) BrightGold else CarvedBronze,
                shape = shape
            )
            .testTag("site_${site.id}")
    ) {
        AsyncImage(
            model = boardRes,
            contentDescription = site.name,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle atmospheric vignette so corner plaque & lock overlay stay crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = if (isUnlocked || isTrialActive) 0.14f else 0.42f),
                        0.55f to Color.Black.copy(alpha = if (isUnlocked || isTrialActive) 0.10f else 0.38f),
                        1.0f to Color.Black.copy(alpha = 0.78f)
                    )
                )
        )

        // Top overlay pills for locked / trial states
        if (!isUnlocked && !isTrialActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MahoganyDark.copy(alpha = 0.90f))
                        .border(1.2.dp, CarvedBronze, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = BrightGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${site.unlockCost} G",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Inline TRY 1 MATCH (AD) badge directly on locked map card
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MahoganyDark.copy(alpha = 0.94f))
                        .border(1.4.dp, EmeraldGlow, RoundedCornerShape(10.dp))
                        .clickable(onClick = onWatchAdTrial)
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("trial_ad_${site.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OndemandVideo,
                        contentDescription = "Watch ad for 1-match trial",
                        tint = EmeraldGlow,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "TRY (AD)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldGlow,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        } else if (isTrialActive && !isUnlocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EmeraldGlow.copy(alpha = 0.92f))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "1-MATCH TRIAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MahoganyDark,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Bottom-left Carved Title Plaque + Twist Pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xE026231D))
                .border(1.2.dp, AntiqueGold.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                .padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = site.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentLight,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(site.templeGlow.copy(alpha = 0.22f))
                        .border(1.dp, site.templeGlow.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Balance,
                        contentDescription = null,
                        tint = site.templeGlow,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = site.twistBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = site.templeGlow,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
                Text(
                    text = "+ ${site.siteRewardTitle}  •  ! ${site.sitePunishmentTitle}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = ParchmentMid,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PartySectionDivider(seatCount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(listOf(Color.Transparent, AntiqueGold))
                )
        )
        Text(
            text = "PARTY ($seatCount/6)",
            style = MaterialTheme.typography.titleSmall,
            color = BrightGold,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(listOf(AntiqueGold, Color.Transparent))
                )
        )
    }
}

@Composable
private fun FilledPartyCard(
    seat: LobbySeatConfig,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val portraitRes = explorerPortraitRes(seat.explorer)
    val previewPainter = if (LocalInspectionMode.current) painterResource(portraitRes) else null
    val isHuman = !seat.isBot
    val statusText = when {
        isHuman -> "HUMAN"
        seat.botDifficulty == BotDifficulty.EASY -> "EASY BOT"
        else -> "SMART BOT"
    }
    val statusBg = when {
        isHuman -> Color(0xFF0E6840)
        seat.botDifficulty == BotDifficulty.EASY -> Color(0xFF7D5D1E)
        else -> Color(0xFF8C4E12)
    }
    val statusAccent = when {
        isHuman -> EmeraldGlow
        seat.botDifficulty == BotDifficulty.EASY -> Color(0xFFFFD479)
        else -> Color(0xFFFFAD5A)
    }
    val frameColor = if (isHuman) AntiqueGold else Color(0xFF9C7A54)
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.96f)
            .clickable(onClick = onClick)
            .testTag("seat_card_${seat.slotIndex}"),
        contentAlignment = Alignment.Center
    ) {
        // Framed portrait tile
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 7.dp, bottom = 7.dp)
                .shadow(6.dp, shape)
                .clip(shape)
                .background(MahoganyDark)
                .border(2.dp, frameColor, shape)
        ) {
            AsyncImage(
                model = portraitRes,
                contentDescription = seat.explorer.displayName,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.45f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                        )
                    )
            )
            Text(
                text = seat.explorer.displayName.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = ParchmentLight,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 4.dp, vertical = 10.dp)
            )
        }

        // Top seat name pill (P1, P2, BOT 1)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-1).dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF282018))
                .border(1.2.dp, AntiqueGold, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 1.dp)
        ) {
            Text(
                text = seat.name.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = BrightGold,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Bottom status pill (HUMAN / EASY BOT / SMART BOT)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 1.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(statusBg)
                .border(1.2.dp, statusAccent, RoundedCornerShape(8.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AddExplorerSlotCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .aspectRatio(0.96f)
            .padding(top = 7.dp, bottom = 7.dp)
            .clip(shape)
            .background(Color(0x992B2924))
            .clickable(onClick = onClick)
            .testTag("add_explorer_card"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = AntiqueGold.copy(alpha = 0.78f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add explorer",
                tint = BrightGold,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = "ADD\nEXPLORER",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                color = BrightGold,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EmptyRuneSlotCard(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .aspectRatio(0.96f)
            .padding(top = 7.dp, bottom = 7.dp)
            .clip(shape)
            .background(Color(0x7023231E)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = CarvedBronze.copy(alpha = 0.42f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )
            // Subtle recessed geometric diamond rune
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.24f
            val outer = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(outer, color = ParchmentMid.copy(alpha = 0.22f), style = Stroke(width = 1.5.dp.toPx()))
            val innerR = r * 0.52f
            val inner = Path().apply {
                moveTo(cx, cy - innerR)
                lineTo(cx + innerR, cy)
                lineTo(cx, cy + innerR)
                lineTo(cx - innerR, cy)
                close()
            }
            drawPath(inner, color = ParchmentMid.copy(alpha = 0.16f), style = Stroke(width = 1.2.dp.toPx()))
            drawCircle(color = ParchmentMid.copy(alpha = 0.18f), radius = 2.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

@Composable
private fun LobbyRulesPillBar(
    playMode: PlayMode,
    matchLength: MatchLength,
    exactRollRequired: Boolean,
    gameSpeed: GameSpeed,
    onTogglePlayMode: () -> Unit,
    onToggleMatchLength: () -> Unit,
    onOpenTune: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xD925231E))
            .border(1.4.dp, CarvedBronze, RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Play Mode toggle chip
        Row(
            modifier = Modifier
                .weight(1.15f)
                .minimumInteractiveComponentSize()
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MahoganyLight.copy(alpha = 0.55f))
                .border(1.dp, AntiqueGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .clickable(onClick = onTogglePlayMode)
                .padding(horizontal = 8.dp)
                .testTag("play_mode_toggle"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (playMode == PlayMode.TABLETOP_FLAT) {
                    Icons.Rounded.Dashboard
                } else {
                    Icons.Rounded.Smartphone
                },
                contentDescription = "Toggle play mode",
                tint = BrightGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (playMode == PlayMode.TABLETOP_FLAT) "TABLETOP FLAT" else "HANDHELD",
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentLight,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Match Length toggle chip
        Row(
            modifier = Modifier
                .weight(0.95f)
                .minimumInteractiveComponentSize()
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MahoganyLight.copy(alpha = 0.55f))
                .border(1.dp, AntiqueGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleMatchLength)
                .padding(horizontal = 8.dp)
                .testTag("match_length_toggle"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = "Toggle match length",
                tint = BrightGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "${matchLength.goalTile} TILES",
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentLight,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }

        // Compact Tune button (Exact Roll + Game Speed)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (exactRollRequired || gameSpeed != GameSpeed.NORMAL) {
                        BrightGold.copy(alpha = 0.24f)
                    } else {
                        MahoganyLight.copy(alpha = 0.65f)
                    }
                )
                .border(
                    width = 1.2.dp,
                    color = if (exactRollRequired || gameSpeed != GameSpeed.NORMAL) BrightGold else AntiqueGold.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable(onClick = onOpenTune)
                .testTag("lobby_tune_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Match rules and speed",
                tint = BrightGold,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
