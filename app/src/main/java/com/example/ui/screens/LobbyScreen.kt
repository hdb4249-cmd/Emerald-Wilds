package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.UserProgress
import com.example.domain.model.BotDifficulty
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.ExplorerType
import com.example.domain.model.LobbySeatConfig
import com.example.domain.model.MatchLength
import com.example.domain.model.PlayMode
import com.example.ui.MainUiState
import com.example.ui.components.BiomeAmbientParticles
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.ExplorerAvatarBadge
import com.example.ui.components.JewelActionButton
import com.example.ui.components.explorerPortraitRes
import com.example.ui.components.siteBoardArtRes
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RubyHazard

/**
 * Upgraded Expedition Lobby with explicit Add/Remove players & bots (2–6 seats),
 * per-seat Human / Easy Bot / Smart Bot switches, editable names, visual 2x3 Explorer Picker,
 * and painted board preview cards for every Expedition Site.
 */
@Composable
fun LobbyScreen(
    uiState: MainUiState,
    progress: UserProgress,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onAddSeat: (Boolean) -> Unit,
    onRemoveSeat: (Int) -> Unit,
    onSetSeatMode: (Int, Boolean, BotDifficulty) -> Unit,
    onRenameSeat: (Int, String) -> Unit,
    onAssignExplorerToSeat: (Int, ExplorerType) -> Unit,
    onSelectOrUnlockSite: (String) -> Unit,
    onWatchAdSiteTrial: (String) -> Unit = {},
    onToggleExactRoll: () -> Unit,
    onSelectPlayMode: (PlayMode) -> Unit,
    onSelectMatchLength: (MatchLength) -> Unit = {},
    onStartExpedition: () -> Unit
) {
    val activeSite = ExpeditionSites.byId(uiState.selectedSiteId)
    var pickingForSeat by remember { mutableStateOf<Int?>(null) }
    var renamingSeat by remember { mutableStateOf<LobbySeatConfig?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(activeSite.bgTop, activeSite.bgBottom)))
    ) {
        BiomeAmbientParticles(site = activeSite, modifier = Modifier.fillMaxSize(), count = 16)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Top Carved Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarvedWoodPanel(cornerRadius = 12.dp, contentPadding = PaddingValues(0.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("lobby_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = BrightGold)
                    }
                }
                CarvedWoodPanel(
                    cornerRadius = 14.dp,
                    borderColor = BrightGold,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("EXPEDITION LOBBY", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                }
                CarvedWoodPanel(cornerRadius = 12.dp, contentPadding = PaddingValues(0.dp)) {
                    IconButton(onClick = onSettings, modifier = Modifier.testTag("lobby_settings_button")) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings), tint = BrightGold)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Play Mode Toggle: Tabletop Flat (default — 180° top & upright bottom dice stations) vs Handheld
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MahoganyDark.copy(alpha = 0.85f))
                        .border(1.2.dp, CarvedBronze, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayMode.entries.forEach { mode ->
                        val selected = uiState.playMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (selected) EmeraldGlow.copy(alpha = 0.24f) else Color.Transparent
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) EmeraldGlow else CarvedBronze.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable { onSelectPlayMode(mode) }
                                .testTag("play_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (mode == PlayMode.TABLETOP_FLAT) "TABLETOP (FLAT)" else "HANDHELD",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) BrightGold else ParchmentMid,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Match Length Toggle: Sprint (50 Tiles, ~6 min) vs Full Expedition (100 Tiles, ~15 min)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MahoganyDark.copy(alpha = 0.85f))
                        .border(1.2.dp, CarvedBronze, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MatchLength.entries.forEach { length ->
                        val selected = uiState.matchLength == length
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (selected) BrightGold.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) BrightGold else CarvedBronze.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable { onSelectMatchLength(length) }
                                .testTag("match_length_${length.goalTile}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${length.label.uppercase()} (${length.goalTile}T • ${length.approxMinutes})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) BrightGold else ParchmentMid,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Header: Seat Counter + Explicit Add Human / Add Bot Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SEATS (${uiState.seats.size}/6)", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                        Text("Tap portrait to change explorer • tap name to edit", style = MaterialTheme.typography.bodySmall, color = ParchmentMid)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .border(1.dp, if (uiState.exactRollRequired) EmeraldGlow else CarvedBronze, RoundedCornerShape(8.dp))
                            .clickable { onToggleExactRoll() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (uiState.exactRollRequired) "Exact Roll: ON" else "Exact Roll: OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.exactRollRequired) EmeraldGlow else ParchmentMid
                        )
                    }
                }

                // Dynamic Add Human / Add Bot Action Row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    JewelActionButton(
                        text = "+ ADD HUMAN",
                        leadingIcon = Icons.Rounded.Person,
                        enabled = uiState.seats.size < 6,
                        onClick = { onAddSeat(false) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_human_button")
                    )
                    JewelActionButton(
                        text = "+ ADD BOT",
                        leadingIcon = Icons.Rounded.SmartToy,
                        isGoldStyle = true,
                        enabled = uiState.seats.size < 6,
                        onClick = { onAddSeat(true) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_bot_button")
                    )
                }

                // Dynamic Seat Cards — tap portrait to choose explorer, toggle Human/Bot/Easy/Smart, or remove!
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.seats.forEach { seat ->
                        LobbySeatRowCard(
                            seat = seat,
                            canRemove = uiState.seats.size > 2,
                            onPickExplorer = { pickingForSeat = seat.slotIndex },
                            onEditName = { renamingSeat = seat },
                            onSetMode = { isBot, diff -> onSetSeatMode(seat.slotIndex, isBot, diff) },
                            onRemove = { onRemoveSeat(seat.slotIndex) }
                        )
                    }
                }

                // Expedition Site Selector Strip with Painted Board Art Thumbnails!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("EXPEDITION SITE", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${progress.bankedGold} G", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    ExpeditionSites.ALL.forEach { site ->
                        val isUnlocked = site.id in progress.unlockedSiteIds
                        val isTrialActive = site.id == uiState.trialSiteId
                        val isSelected = uiState.selectedSiteId == site.id
                        SiteCard(
                            site = site,
                            isUnlocked = isUnlocked,
                            isTrialActive = isTrialActive,
                            isSelected = isSelected,
                            canAfford = progress.bankedGold >= site.unlockCost,
                            onClick = { onSelectOrUnlockSite(site.id) }
                        )
                    }
                }

                // 1-Match Site Trial (Rewarded Ad) strip for locked sites
                val lockedSites = ExpeditionSites.ALL.filter { it.id !in progress.unlockedSiteIds }
                if (lockedSites.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        lockedSites.forEach { site ->
                            val trialReady = site.id == uiState.trialSiteId
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (trialReady) EmeraldGlow.copy(alpha = 0.24f)
                                        else MahoganyDark.copy(alpha = 0.90f)
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        color = if (trialReady) EmeraldGlow else BrightGold.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = !trialReady) { onWatchAdSiteTrial(site.id) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("trial_ad_${site.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OndemandVideo,
                                    contentDescription = "Watch ad for trial",
                                    tint = if (trialReady) EmeraldGlow else BrightGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (trialReady) "${site.shortName}: TRIAL READY" else "TRY ${site.shortName.uppercase()} (AD)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (trialReady) EmeraldGlow else BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Selected Site Punishment & Reward Preview
                CarvedWoodPanel(
                    cornerRadius = 12.dp,
                    borderColor = activeSite.templeGlow,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${activeSite.name.uppercase()} • ${activeSite.twistBadge}", style = MaterialTheme.typography.titleSmall, color = activeSite.templeGlow)
                        Text("Punishment: ${activeSite.sitePunishmentTitle} — ${activeSite.sitePunishmentDesc}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB8B8))
                        Text("Reward: ${activeSite.siteRewardTitle} — ${activeSite.siteRewardDesc}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFA8F5C8))
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            JewelActionButton(
                text = "START EXPEDITION (${uiState.seats.size}P • ${uiState.matchLength.goalTile}T)",
                isGoldStyle = true,
                onClick = onStartExpedition,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_expedition_button")
            )
        }
    }

    // Visual 2x3 Explorer Picker Dialog for whichever seat was tapped
    pickingForSeat?.let { slotIdx ->
        val seat = uiState.seats.firstOrNull { it.slotIndex == slotIdx }
        if (seat != null) {
            ExplorerPickerDialog(
                seat = seat,
                allSeats = uiState.seats,
                onSelect = { explorer ->
                    onAssignExplorerToSeat(slotIdx, explorer)
                    pickingForSeat = null
                },
                onDismiss = { pickingForSeat = null }
            )
        }
    }

    // Quick Rename Dialog for any seat
    renamingSeat?.let { seat ->
        RenameSeatDialog(
            initialName = seat.name,
            onSave = { newName ->
                onRenameSeat(seat.slotIndex, newName)
                renamingSeat = null
            },
            onDismiss = { renamingSeat = null }
        )
    }
}

@Composable
private fun LobbySeatRowCard(
    seat: LobbySeatConfig,
    canRemove: Boolean,
    onPickExplorer: () -> Unit,
    onEditName: () -> Unit,
    onSetMode: (Boolean, BotDifficulty) -> Unit,
    onRemove: () -> Unit
) {
    CarvedWoodPanel(
        cornerRadius = 14.dp,
        borderColor = seat.explorer.accentColor,
        contentPadding = PaddingValues(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tappable Illustrated Portrait to pick ANY Explorer!
            Box(
                modifier = Modifier
                    .clickable(onClick = onPickExplorer)
                    .testTag("pick_explorer_seat_${seat.slotIndex}")
            ) {
                ExplorerAvatarBadge(
                    explorer = seat.explorer,
                    size = 56.dp,
                    isActive = true,
                    badgeLabel = "P${seat.slotIndex + 1}"
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onEditName)
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = seat.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit name",
                        tint = BrightGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = seat.explorer.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = seat.explorer.accentColor,
                        maxLines = 1
                    )
                }

                // 3-Way Mode Selector Pill: HUMAN | BOT EASY | BOT SMART
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    ModeChip(
                        label = "HUMAN",
                        selected = !seat.isBot,
                        activeColor = EmeraldGlow,
                        onClick = { onSetMode(false, BotDifficulty.TACTICAL) },
                        modifier = Modifier.weight(1f)
                    )
                    ModeChip(
                        label = "EASY BOT",
                        selected = seat.isBot && seat.botDifficulty == BotDifficulty.EASY,
                        activeColor = Color(0xFFFFC16B),
                        onClick = { onSetMode(true, BotDifficulty.EASY) },
                        modifier = Modifier.weight(1f)
                    )
                    ModeChip(
                        label = "SMART BOT",
                        selected = seat.isBot && seat.botDifficulty == BotDifficulty.TACTICAL,
                        activeColor = Color(0xFFFF8844),
                        onClick = { onSetMode(true, BotDifficulty.TACTICAL) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (canRemove) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_seat_${seat.slotIndex}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove player", tint = RubyHazard)
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) activeColor.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.3f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) activeColor else CarvedBronze.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else ParchmentMid,
            maxLines = 1
        )
    }
}

@Composable
private fun ExplorerPickerDialog(
    seat: LobbySeatConfig,
    allSeats: List<LobbySeatConfig>,
    onSelect: (ExplorerType) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CarvedWoodPanel(
            cornerRadius = 20.dp,
            borderColor = BrightGold,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PICK EXPLORER • ${seat.name}", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = ParchmentLight)
                    }
                }
                val rows = ExplorerType.entries.chunked(2)
                rows.forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { explorer ->
                            val holder = allSeats.firstOrNull { it.explorer == explorer }
                            val isCurrent = holder?.slotIndex == seat.slotIndex
                            val portraitRes = explorerPortraitRes(explorer)
                            val previewPainter = if (LocalInspectionMode.current) painterResource(portraitRes) else null

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.3f))
                                    .border(
                                        if (isCurrent) 2.5.dp else 1.5.dp,
                                        if (isCurrent) BrightGold else explorer.accentColor,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelect(explorer) }
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                ) {
                                    AsyncImage(
                                        model = portraitRes,
                                        contentDescription = explorer.displayName,
                                        placeholder = previewPainter,
                                        error = previewPainter,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (holder != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (isCurrent) BrightGold else MahoganyDark.copy(alpha = 0.9f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = if (isCurrent) "PICKED" else holder.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCurrent) MahoganyDark else BrightGold
                                            )
                                        }
                                    }
                                }
                                Text(explorer.displayName, style = MaterialTheme.typography.labelMedium, color = ParchmentLight, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("P: ${explorer.passiveDesc}", style = MaterialTheme.typography.bodySmall, color = ParchmentMid, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("A (${explorer.activeCooldownTurns}T): ${explorer.activeName}", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameSeatDialog(
    initialName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialName) }
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(cornerRadius = 18.dp, borderColor = BrightGold) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("EXPLORER NAME", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(12) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrightGold,
                        unfocusedBorderColor = CarvedBronze,
                        focusedTextColor = ParchmentLight,
                        unfocusedTextColor = ParchmentLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    JewelActionButton(text = "CANCEL", isGoldStyle = true, onClick = onDismiss, modifier = Modifier.weight(1f))
                    JewelActionButton(text = "SAVE", onClick = { onSave(text) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SiteCard(
    site: ExpeditionSite,
    isUnlocked: Boolean,
    isTrialActive: Boolean = false,
    isSelected: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val boardRes = siteBoardArtRes(site.id)
    val previewPainter = if (LocalInspectionMode.current) painterResource(boardRes) else null

    Box(
        modifier = Modifier
            .width(142.dp)
            .height(106.dp)
            .clip(shape)
            .border(
                width = if (isSelected) 2.5.dp else 1.5.dp,
                color = if (isSelected) BrightGold else if (isUnlocked || isTrialActive) site.templeGlow else CarvedBronze,
                shape = shape
            )
            .clickable(onClick = onClick)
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.80f))
                    )
                )
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                isSelected -> BrightGold
                                isTrialActive -> EmeraldGlow.copy(alpha = 0.26f)
                                else -> Color.Black.copy(alpha = 0.65f)
                            }
                        )
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = when {
                            isSelected && isTrialActive -> "TRIAL"
                            isSelected -> "SELECTED"
                            isTrialActive -> "TRIAL"
                            isUnlocked -> "OPEN"
                            else -> "${site.unlockCost}G"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isSelected -> MahoganyDark
                            isTrialActive -> EmeraldGlow
                            isUnlocked -> site.templeGlow
                            canAfford -> BrightGold
                            else -> Color(0xFFFFB2B2)
                        }
                    )
                }
                if (!isUnlocked && !isTrialActive) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = BrightGold, modifier = Modifier.size(16.dp))
                }
            }
            Column {
                Text(site.name, style = MaterialTheme.typography.titleSmall, color = ParchmentLight, maxLines = 1)
                Text(site.twistBadge, style = MaterialTheme.typography.labelSmall, color = site.templeGlow, maxLines = 1)
            }
        }
    }
}
