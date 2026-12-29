package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.UserProgress
import com.example.domain.model.ExpeditionSites
import com.example.ui.components.BiomeAmbientParticles
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.JewelActionButton
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid

@Composable
fun TitleScreen(
    progress: UserProgress,
    onPlayClick: () -> Unit,
    onSitesClick: () -> Unit,
    onHowToPlayClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHistoryClick: () -> Unit = {}
) {
    val activeTheme = ExpeditionSites.EMERALD_CANOPY
    val pulse = rememberInfiniteTransition(label = "title_gem")
    val gemScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "gem_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(activeTheme.bgTop, activeTheme.bgBottom)))
    ) {
        BiomeAmbientParticles(site = activeTheme, modifier = Modifier.fillMaxSize(), count = 26)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Gold Bank + Sites counter bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarvedWoodPanel(
                    cornerRadius = 14.dp,
                    borderColor = BrightGold,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = "Banked gold", tint = BrightGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${progress.bankedGold} G", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                    }
                }
                CarvedWoodPanel(
                    cornerRadius = 14.dp,
                    borderColor = EmeraldGlow,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${progress.unlockedSiteIds.size}/4 SITES",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldGlow
                    )
                }
            }

            // Center Hero Emblem
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(186.dp)
                            .scale(gemScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(EmeraldGlow.copy(alpha = 0.28f), Color.Transparent)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .scale(gemScale)
                            .shadow(22.dp, CircleShape, ambientColor = EmeraldGlow, spotColor = EmeraldGlow)
                            .clip(CircleShape)
                            .border(3.dp, BrightGold, CircleShape)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_art_1798478471503),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "EMERALD WILDS",
                    style = MaterialTheme.typography.displayLarge,
                    color = BrightGold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.title_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentMid,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .border(1.dp, CarvedBronze, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("2–6 Players", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                    Text("•", color = BrightGold)
                    Text("99 Unique Tiles", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                    Text("•", color = BrightGold)
                    Text("19 Combos", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                }
            }

            // Action Menu
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                JewelActionButton(
                    text = stringResource(R.string.action_play_expedition),
                    leadingIcon = Icons.Rounded.PlayArrow,
                    onClick = onPlayClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("play_expedition_button")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    JewelActionButton(
                        text = stringResource(R.string.action_sites),
                        leadingIcon = Icons.Rounded.Map,
                        isGoldStyle = true,
                        onClick = onSitesClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sites_button")
                    )
                    JewelActionButton(
                        text = "GUIDE",
                        leadingIcon = Icons.Rounded.HelpOutline,
                        isGoldStyle = true,
                        onClick = onHowToPlayClick,
                        modifier = Modifier
                            .weight(0.75f)
                            .height(50.dp)
                            .testTag("guide_button")
                    )
                }

                CarvedWoodPanel(
                    cornerRadius = 14.dp,
                    borderColor = CarvedBronze,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onHistoryClick)
                        .testTag("title_history_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Matches: ${progress.totalMatches}  •  Combos: ${progress.totalCombos}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentLight
                            )
                            Text(
                                text = "Tap for Match History • Pass & Play + AI Bots",
                                style = MaterialTheme.typography.bodySmall,
                                color = ParchmentMid
                            )
                        }
                        androidx.compose.material3.IconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier.testTag("title_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings), tint = BrightGold)
                        }
                    }
                }
            }
        }
    }
}
