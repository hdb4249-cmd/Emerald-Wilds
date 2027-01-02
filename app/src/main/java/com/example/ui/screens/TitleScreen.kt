package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.UserProgress
import com.example.domain.model.ExpeditionSites
import com.example.ui.components.BiomeAmbientParticles
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.JewelActionButton
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import kotlin.math.sin

@Composable
fun TitleScreen(
    progress: UserProgress,
    canClaimDailyFree: Boolean = false,
    canClaimDailyAdBonus: Boolean = false,
    onPlayClick: () -> Unit,
    onVaultClick: () -> Unit = {},
    onSitesClick: () -> Unit,
    onDailyChestClick: () -> Unit = {},
    onHowToPlayClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHistoryClick: () -> Unit = {}
) {
    val activeTheme = ExpeditionSites.EMERALD_CANOPY
    val isPreview = LocalInspectionMode.current
    val pulse = rememberInfiniteTransition(label = "title_fx")
    val gemScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "gem_scale"
    )
    val parallaxPhase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "parallax_phase"
    )
    val chestPulse by pulse.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "chest_pulse"
    )
    val driftX = sin(parallaxPhase * 2f * Math.PI.toFloat()) * 10f
    val driftY = sin(parallaxPhase * 4f * Math.PI.toFloat()) * 5f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(activeTheme.bgBottom)
    ) {
        // Plane 1 (Far): Painted twilight emerald temple artwork with gentle micro-parallax drift
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.06f
                    scaleY = 1.06f
                    translationX = driftX
                    translationY = driftY
                }
        ) {
            if (isPreview) {
                Image(
                    painter = painterResource(R.drawable.img_title_bg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = R.drawable.img_title_bg,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Plane 2 (Mid): Atmospheric temple vignette + radial emerald light wash + drifting fireflies
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.56f),
                        0.38f to Color.Black.copy(alpha = 0.24f),
                        0.72f to Color.Black.copy(alpha = 0.42f),
                        1f to Color.Black.copy(alpha = 0.78f)
                    )
                )
        )
        BiomeAmbientParticles(site = activeTheme, modifier = Modifier.fillMaxSize(), count = 26)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Gold Bank + Sites counter + Guide/Settings bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarvedWoodPanel(
                    cornerRadius = 14.dp,
                    borderColor = BrightGold,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = "Banked gold", tint = BrightGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${progress.bankedGold} G", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CarvedWoodPanel(
                        cornerRadius = 14.dp,
                        borderColor = EmeraldGlow,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${progress.unlockedSiteIds.size}/4 SITES",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldGlow
                        )
                    }
                    CarvedWoodPanel(cornerRadius = 12.dp, contentPadding = PaddingValues(0.dp)) {
                        IconButton(
                            onClick = onHowToPlayClick,
                            modifier = Modifier.testTag("guide_button")
                        ) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = "How to play", tint = BrightGold)
                        }
                    }
                    CarvedWoodPanel(cornerRadius = 12.dp, contentPadding = PaddingValues(0.dp)) {
                        IconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier.testTag("title_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings), tint = BrightGold)
                        }
                    }
                }
            }

            // Center Hero Emblem + Title Typography
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .scale(gemScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(EmeraldGlow.copy(alpha = 0.34f), Color.Transparent)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(124.dp)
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

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "EMERALD WILDS",
                    style = MaterialTheme.typography.displayLarge,
                    color = BrightGold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.title_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentLight,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MahoganyDark.copy(alpha = 0.78f))
                        .border(1.dp, CarvedBronze, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("2–6 Players", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                    Text("•", color = BrightGold)
                    Text("Sprint 50 & Full 100", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                    Text("•", color = BrightGold)
                    Text("19 Combos", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                }
            }

            // Bottom Action Menu + Pulsing Daily Chest Badge
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        text = "DICE & VAULT",
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        isGoldStyle = true,
                        onClick = onVaultClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("vault_button")
                    )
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
                }

                // Plane 3 (Near): Match History bar + glowing Daily Chest floating badge on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CarvedWoodPanel(
                        cornerRadius = 14.dp,
                        borderColor = CarvedBronze,
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onHistoryClick)
                            .testTag("title_history_card")
                    ) {
                        Column {
                            Text(
                                text = "Matches: ${progress.totalMatches}  •  Combos: ${progress.totalCombos}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentLight,
                                maxLines = 1
                            )
                            Text(
                                text = "Tap for Match History • Pass & Play + AI",
                                style = MaterialTheme.typography.bodySmall,
                                color = ParchmentMid,
                                maxLines = 1
                            )
                        }
                    }

                    // Daily Chest Badge (stays active while either free +75G OR ad bonus +50G is unclaimed)
                    val hasAnyDailyReward = canClaimDailyFree || canClaimDailyAdBonus
                    val badgeLabel = when {
                        canClaimDailyFree -> "DAILY CHEST"
                        canClaimDailyAdBonus -> "BONUS +50G"
                        else -> "CLAIMED"
                    }
                    val badgeAccent = if (canClaimDailyFree) BrightGold else Color(0xFF4BE3C1)
                    Box(
                        modifier = Modifier
                            .scale(if (hasAnyDailyReward) chestPulse else 1f)
                            .clickable(onClick = onDailyChestClick)
                            .testTag("daily_chest_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box {
                                if (hasAnyDailyReward) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(badgeAccent.copy(alpha = 0.45f), Color.Transparent)
                                                )
                                            )
                                    )
                                }
                                if (isPreview) {
                                    Image(
                                        painter = painterResource(R.drawable.img_daily_chest),
                                        contentDescription = "Daily Chest",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(54.dp)
                                    )
                                } else {
                                    AsyncImage(
                                        model = R.drawable.img_daily_chest,
                                        contentDescription = "Daily Chest",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(54.dp)
                                    )
                                }
                                if (hasAnyDailyReward) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 2.dp, y = (-2).dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(badgeAccent)
                                            .border(1.5.dp, MahoganyDark, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (canClaimDailyFree) "!" else "+",
                                            fontSize = 12.sp,
                                            color = MahoganyDark,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .offset(y = (-4).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MahoganyDark.copy(alpha = 0.94f))
                                    .border(1.dp, if (hasAnyDailyReward) badgeAccent else CarvedBronze, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    fontSize = 8.sp,
                                    color = if (hasAnyDailyReward) badgeAccent else ParchmentMid,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
