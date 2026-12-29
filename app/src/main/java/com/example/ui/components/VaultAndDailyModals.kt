package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.UserProgress
import com.example.domain.model.DiceSkin
import com.example.domain.model.HopTrailStyle
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid

@Composable
fun VaultDialog(
    progress: UserProgress,
    onBuyOrEquipDice: (DiceSkin) -> Unit,
    onBuyOrEquipTrail: (HopTrailStyle) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Dice Skins, 1 = Hop Trails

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
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("vault_dialog")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DICE & VAULT", style = MaterialTheme.typography.headlineSmall, color = BrightGold)
                        Text("Equip unlocked cosmetics with banked Gold", style = MaterialTheme.typography.bodySmall, color = ParchmentMid)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .border(1.dp, BrightGold, RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${progress.bankedGold} G", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("vault_close_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close vault", tint = ParchmentLight)
                        }
                    }
                }

                // Category tabs: Dice Skins | Hop Trails
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MahoganyDark.copy(alpha = 0.90f))
                        .border(1.dp, CarvedBronze, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("DICE SKINS", "HOP TRAILS").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) EmeraldGlow.copy(alpha = 0.25f) else Color.Transparent)
                                .border(1.2.dp, if (active) EmeraldGlow else Color.Transparent, RoundedCornerShape(9.dp))
                                .clickable { selectedTab = idx }
                                .testTag("vault_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) BrightGold else ParchmentMid,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedTab == 0) {
                        DiceSkin.entries.forEach { skin ->
                            val owned = skin.id in progress.ownedDiceSkinIds
                            val equipped = progress.equippedDiceSkin == skin
                            VaultDiceCard(
                                skin = skin,
                                owned = owned,
                                equipped = equipped,
                                canAfford = progress.bankedGold >= skin.costGold,
                                onClick = { onBuyOrEquipDice(skin) }
                            )
                        }
                    } else {
                        HopTrailStyle.entries.forEach { trail ->
                            val owned = trail.id in progress.ownedHopTrailIds
                            val equipped = progress.equippedHopTrail == trail
                            VaultTrailCard(
                                trail = trail,
                                owned = owned,
                                equipped = equipped,
                                canAfford = progress.bankedGold >= trail.costGold,
                                onClick = { onBuyOrEquipTrail(trail) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultDiceCard(
    skin: DiceSkin,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.36f))
            .border(
                width = if (equipped) 2.dp else 1.2.dp,
                color = if (equipped) EmeraldGlow else CarvedBronze,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("vault_dice_${skin.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MahoganyDark.copy(alpha = 0.8f))
                .padding(8.dp)
        ) {
            IvoryDieFace(value = 5, size = 34.dp, skin = skin)
            IvoryDieFace(value = 6, size = 34.dp, skin = skin)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(skin.displayName, style = MaterialTheme.typography.titleSmall, color = ParchmentLight, fontWeight = FontWeight.Bold)
            Text(skin.desc, style = MaterialTheme.typography.bodySmall, color = ParchmentMid)
        }
        VaultActionPill(
            owned = owned,
            equipped = equipped,
            cost = skin.costGold,
            canAfford = canAfford
        )
    }
}

@Composable
private fun VaultTrailCard(
    trail: HopTrailStyle,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.36f))
            .border(
                width = if (equipped) 2.dp else 1.2.dp,
                color = if (equipped) EmeraldGlow else CarvedBronze,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("vault_trail_${trail.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 82.dp, height = 50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0E1D15))
                .border(1.dp, CarvedBronze.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                val w = size.width
                val h = size.height
                when (trail) {
                    HopTrailStyle.CLASSIC -> {
                        for (i in 0..4) {
                            drawCircle(
                                color = BrightGold.copy(alpha = 0.4f + i * 0.14f),
                                radius = 4f + i * 0.6f,
                                center = Offset(w * (0.16f + i * 0.17f), h * 0.55f)
                            )
                        }
                    }
                    HopTrailStyle.FIREFLY_GLOW -> {
                        for (i in 0..5) {
                            val cx = w * (0.12f + i * 0.15f)
                            val cy = h * (0.5f + (if (i % 2 == 0) -0.18f else 0.16f))
                            drawCircle(color = Color(0xFFFFEE58).copy(alpha = 0.36f), radius = 10f, center = Offset(cx, cy))
                            drawCircle(color = Color(0xFFFFFDE7), radius = 3.8f, center = Offset(cx, cy))
                        }
                    }
                    HopTrailStyle.JADE_SPARKS -> {
                        for (i in 0..4) {
                            val cx = w * (0.15f + i * 0.17f)
                            val cy = h * (0.5f + (if (i % 2 == 0) -0.14f else 0.12f))
                            val r = 6.5f
                            val p = Path().apply {
                                moveTo(cx, cy - r * 1.3f)
                                lineTo(cx + r * 0.7f, cy)
                                lineTo(cx, cy + r * 1.3f)
                                lineTo(cx - r * 0.7f, cy)
                                close()
                            }
                            drawPath(p, color = EmeraldGlow.copy(alpha = 0.85f))
                        }
                    }
                    HopTrailStyle.EMBER_FOOTPRINTS -> {
                        for (i in 0..4) {
                            val cx = w * (0.15f + i * 0.17f)
                            val cy = h * (0.5f + (if (i % 2 == 0) -0.16f else 0.16f))
                            drawCircle(color = Color(0xFFFF5722).copy(alpha = 0.75f), radius = 7.5f, center = Offset(cx, cy))
                            drawCircle(color = Color(0xFFFFD54F), radius = 3.5f, center = Offset(cx, cy))
                        }
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(trail.displayName, style = MaterialTheme.typography.titleSmall, color = ParchmentLight, fontWeight = FontWeight.Bold)
            Text(trail.desc, style = MaterialTheme.typography.bodySmall, color = ParchmentMid)
        }
        VaultActionPill(
            owned = owned,
            equipped = equipped,
            cost = trail.costGold,
            canAfford = canAfford
        )
    }
}

@Composable
private fun VaultActionPill(
    owned: Boolean,
    equipped: Boolean,
    cost: Int,
    canAfford: Boolean
) {
    val bg = when {
        equipped -> EmeraldGlow.copy(alpha = 0.25f)
        owned -> MahoganyDark.copy(alpha = 0.90f)
        canAfford -> BrightGold
        else -> Color.Black.copy(alpha = 0.45f)
    }
    val border = when {
        equipped -> EmeraldGlow
        owned -> BrightGold.copy(alpha = 0.7f)
        canAfford -> BrightGold
        else -> Color(0xFF7B5B4A)
    }
    val fg = when {
        equipped -> EmeraldGlow
        owned -> BrightGold
        canAfford -> MahoganyDark
        else -> Color(0xFFFFB2B2)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.2.dp, border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (equipped) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(13.dp))
            }
            Text(
                text = when {
                    equipped -> "ON"
                    owned -> "EQUIP"
                    else -> "${cost}G"
                },
                fontSize = 10.sp,
                color = fg,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun DailyChestDialog(
    canClaimFree: Boolean,
    canClaimAdBonus: Boolean,
    bankedGold: Int,
    onClaimFree: () -> Unit,
    onWatchAdBonus: () -> Unit,
    onDismiss: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(
            cornerRadius = 22.dp,
            borderColor = BrightGold,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_chest_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DAILY CHEST", style = MaterialTheme.typography.headlineSmall, color = BrightGold)
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("daily_chest_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ParchmentLight)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(142.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(BrightGold.copy(alpha = 0.28f), Color.Transparent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPreview) {
                        Image(
                            painter = painterResource(R.drawable.img_daily_chest),
                            contentDescription = "Daily Expedition Chest",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(128.dp)
                        )
                    } else {
                        AsyncImage(
                            model = R.drawable.img_daily_chest,
                            contentDescription = "Daily Expedition Chest",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(128.dp)
                        )
                    }
                }

                Text(
                    text = "Return every day to grow your expedition treasury for Sites, Dice Skins & Hop Trails!",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentMid,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Current Balance: $bankedGold G",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrightGold
                )

                JewelActionButton(
                    text = if (canClaimFree) "CLAIM +75G FREE" else "CLAIMED TODAY",
                    leadingIcon = if (canClaimFree) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                    enabled = canClaimFree,
                    onClick = onClaimFree,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("daily_chest_claim_free")
                )

                JewelActionButton(
                    text = if (canClaimAdBonus) "+50G BONUS (WATCH AD)" else "BONUS CLAIMED TODAY",
                    leadingIcon = Icons.Rounded.OndemandVideo,
                    isGoldStyle = true,
                    enabled = canClaimAdBonus,
                    onClick = onWatchAdBonus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("daily_chest_watch_ad")
                )
            }
        }
    }
}
