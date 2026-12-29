package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.UserProgress
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.GameState
import com.example.ui.components.BiomeAmbientParticles
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.ExplorerAvatarBadge
import com.example.ui.components.JewelActionButton
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid

@Composable
fun VictoryScreen(
    gameState: GameState,
    progress: UserProgress,
    victoryGoldDoubled: Boolean = false,
    onWatchAdDoubleGold: () -> Unit = {},
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val site = ExpeditionSites.byId(gameState.siteId)
    var exitLocked by remember(gameState.winnerId, gameState.roundNumber) { mutableStateOf(false) }
    val ranked = gameState.players.sortedWith(
        compareByDescending<com.example.domain.model.PlayerState> { it.id == gameState.winnerId }
            .thenBy { it.isEliminated }
            .thenByDescending { it.tileIndex }
            .thenByDescending { it.gold }
    )
    val winner = ranked.firstOrNull()
    val comboChamp = gameState.players.maxByOrNull { it.stats.combosTriggered }
    val trapChamp = gameState.players.maxByOrNull { it.stats.trapsSprung + it.stats.backstabsLanded }
    val helpChamp = gameState.players.maxByOrNull { it.stats.rivalsHelped }
    val nextLocked = ExpeditionSites.ALL.firstOrNull { it.id !in progress.unlockedSiteIds }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(site.bgTop, site.bgBottom)))
    ) {
        BiomeAmbientParticles(site = site, modifier = Modifier.fillMaxSize(), count = 28)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = "Winner", tint = BrightGold, modifier = Modifier.size(64.dp))
                Text(
                    text = if (gameState.victoryByLastStanding) "LAST EXPLORER STANDING" else "EXPEDITION COMPLETE",
                    style = MaterialTheme.typography.labelLarge,
                    color = site.templeGlow
                )
                Text(
                    text = winner?.let { "${it.name} Wins!" } ?: "Victory!",
                    style = MaterialTheme.typography.displayMedium,
                    color = BrightGold,
                    textAlign = TextAlign.Center
                )
                winner?.let {
                    ExplorerAvatarBadge(it.explorer, size = 76.dp, isActive = true)
                }

                // Banked Gold Reward Box
                CarvedWoodPanel(
                    cornerRadius = 16.dp,
                    borderColor = BrightGold,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (victoryGoldDoubled) "GOLD BANKED (2×)" else "GOLD BANKED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (victoryGoldDoubled) EmeraldGlow else ParchmentMid
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val displayedEarned = if (victoryGoldDoubled) gameState.matchGoldEarnedForBank * 2 else gameState.matchGoldEarnedForBank
                                    Text("+$displayedEarned G", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("TOTAL BANK", style = MaterialTheme.typography.labelSmall, color = ParchmentMid)
                                Text("${progress.bankedGold} G", style = MaterialTheme.typography.titleLarge, color = EmeraldGlow)
                                if (nextLocked != null) {
                                    val rem = (nextLocked.unlockCost - progress.bankedGold).coerceAtLeast(0)
                                    Text(
                                        text = if (rem == 0) "${nextLocked.shortName} ready!" else "$rem G to ${nextLocked.shortName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrightGold
                                    )
                                }
                            }
                        }
                        if (gameState.matchGoldEarnedForBank > 0 && !victoryGoldDoubled) {
                            JewelActionButton(
                                text = "2× GOLD (+${gameState.matchGoldEarnedForBank} G) — WATCH AD",
                                leadingIcon = Icons.Rounded.OndemandVideo,
                                isGoldStyle = true,
                                enabled = !exitLocked,
                                onClick = onWatchAdDoubleGold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("victory_double_gold_button")
                            )
                        } else if (victoryGoldDoubled) {
                            Text(
                                text = "✓ Bonus doubled gold added to your bank!",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldGlow,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Podium Standings
                CarvedWoodPanel(
                    cornerRadius = 16.dp,
                    borderColor = CarvedBronze,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${site.name.uppercase()} • ${gameState.roundNumber} ROUNDS", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        ranked.forEachIndexed { idx, player ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            idx == 0 -> BrightGold.copy(alpha = 0.16f)
                                            player.isEliminated -> Color(0xFF331515)
                                            else -> Color.Black.copy(alpha = 0.25f)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            idx == 0 -> BrightGold
                                            player.isEliminated -> Color(0x99D93B3B)
                                            else -> CarvedBronze.copy(alpha = 0.4f)
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("#${idx + 1}", style = MaterialTheme.typography.titleSmall, color = if (idx == 0) BrightGold else ParchmentMid)
                                    ExplorerAvatarBadge(player.explorer, size = 34.dp, isActive = idx == 0 && !player.isEliminated)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(player.name, style = MaterialTheme.typography.titleMedium, color = if (player.isEliminated) Color(0xFFFFB0B0) else ParchmentLight)
                                            if (player.isEliminated) {
                                                Text(
                                                    text = "ELIMINATED",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFFF8A80)
                                                )
                                            }
                                        }
                                        Text("Tile #${player.tileIndex} · ${player.explorer.displayName}", style = MaterialTheme.typography.bodySmall, color = ParchmentMid)
                                    }
                                }
                                Text("${player.gold} G", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                            }
                        }
                    }
                }

                // Match Awards (only crown leaders when value > 0)
                val comboVal = comboChamp?.stats?.combosTriggered ?: 0
                val trapVal = (trapChamp?.stats?.trapsSprung ?: 0) + (trapChamp?.stats?.backstabsLanded ?: 0)
                val helpVal = helpChamp?.stats?.rivalsHelped ?: 0
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AwardChip("Combo King", if (comboVal > 0) comboChamp?.name ?: "—" else "—", "$comboVal", Modifier.weight(1f))
                    AwardChip("Trickster", if (trapVal > 0) trapChamp?.name ?: "—" else "—", "$trapVal", Modifier.weight(1f))
                    AwardChip("Ally", if (helpVal > 0) helpChamp?.name ?: "—" else "—", "$helpVal", Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                JewelActionButton(
                    text = stringResource(R.string.action_back_to_lobby),
                    isGoldStyle = true,
                    enabled = !exitLocked,
                    onClick = {
                        if (!exitLocked) {
                            exitLocked = true
                            onBackToLobby()
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("victory_lobby_button")
                )
                JewelActionButton(
                    text = stringResource(R.string.action_play_again),
                    leadingIcon = Icons.Rounded.Replay,
                    enabled = !exitLocked,
                    onClick = {
                        if (!exitLocked) {
                            exitLocked = true
                            onPlayAgain()
                        }
                    },
                    modifier = Modifier.weight(1.2f).height(52.dp).testTag("victory_replay_button")
                )
            }
        }
    }
}

@Composable
private fun AwardChip(label: String, playerName: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MahoganyDark.copy(alpha = 0.85f))
            .border(1.dp, CarvedBronze, RoundedCornerShape(12.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentMid)
        Text(playerName, style = MaterialTheme.typography.labelMedium, color = ParchmentLight, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, color = EmeraldGlow)
    }
}
