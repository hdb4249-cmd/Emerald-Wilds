package com.example.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.EventChoice
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.RubyHazard
import kotlinx.coroutines.delay
import kotlin.math.sin

private data class ChestVisualSpec(
    val resId: Int,
    val title: String,
    val accent: Color
)

/**
 * Interactive 3-Chest "Temple Treasure Gamble" selector shown on Blue Wildcard gamble/mystery events.
 * Features idle shaking wobble, Relic Hunter +15% LUCK badge, and a 300ms crack-open burst before resolving.
 */
@Composable
fun TempleChestGambleSection(
    choices: List<EventChoice>,
    isRelicHunter: Boolean,
    isBotTurn: Boolean,
    botSelectedChoiceId: String?,
    onPickChoice: (String) -> Unit
) {
    val isPreview = LocalInspectionMode.current
    var crackingIndex by remember { mutableStateOf<Int?>(null) }
    val infinite = rememberInfiniteTransition(label = "chest_wobble")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "chest_phase"
    )

    val specs = listOf(
        ChestVisualSpec(R.drawable.img_chest_jade, "JADE CHEST", EmeraldGlow),
        ChestVisualSpec(R.drawable.img_chest_gold, "SUN-GOLD IDOL", BrightGold),
        ChestVisualSpec(R.drawable.img_chest_obsidian, "OBSIDIAN CURSED", RubyHazard)
    )

    // Brief dramatic crack-open animation before firing callback
    LaunchedEffect(crackingIndex) {
        val idx = crackingIndex ?: return@LaunchedEffect
        val chosen = choices.getOrNull(idx % choices.size) ?: return@LaunchedEffect
        delay(280L)
        onPickChoice(chosen.id)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Tap one ancient chest to seal your fate!",
            style = MaterialTheme.typography.bodySmall,
            color = ParchmentLight,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        if (isRelicHunter) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldGlow.copy(alpha = 0.22f))
                    .border(1.3.dp, BrightGold, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrightGold, modifier = Modifier.size(14.dp))
                Text(
                    text = "RELIC HUNTER +15% LUCK!",
                    fontSize = 10.sp,
                    color = BrightGold,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // 3 Interactive Shaking Carved Chests
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val chestCount = if (choices.size >= 3) 3 else choices.size.coerceAtLeast(2)
            for (i in 0 until chestCount) {
                val spec = specs[i % specs.size]
                val mappedChoice = choices.getOrNull(i) ?: choices.last()
                val isCracking = crackingIndex == i
                val isBotPick = isBotTurn && botSelectedChoiceId == mappedChoice.id
                val wobble = if (isCracking) 0f else sin((phase + i * 0.33f) * 2f * Math.PI.toFloat()) * 3.8f
                val scale = when {
                    isCracking -> 1.18f
                    isBotPick -> 1.10f
                    else -> 1f
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            rotationZ = wobble
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(spec.accent.copy(alpha = if (isCracking || isBotPick) 0.30f else 0.14f), MahoganyDark.copy(alpha = 0.85f))
                            )
                        )
                        .border(
                            width = if (isCracking || isBotPick) 2.2.dp else 1.2.dp,
                            color = if (isCracking || isBotPick) BrightGold else spec.accent.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = !isBotTurn && crackingIndex == null) {
                            crackingIndex = i
                        }
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                        .testTag("mystery_chest_$i"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isPreview) {
                        Image(
                            painter = painterResource(spec.resId),
                            contentDescription = spec.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(68.dp)
                        )
                    } else {
                        AsyncImage(
                            model = spec.resId,
                            contentDescription = spec.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(68.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(MahoganyDark.copy(alpha = 0.92f))
                            .border(0.8.dp, spec.accent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 3.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (choices.size <= 3) mappedChoice.label.uppercase() else spec.title,
                            fontSize = 8.sp,
                            color = BrightGold,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Optional safe PASS button when a 2-choice event has a safe gold/walk choice
        if (choices.size == 2) {
            val safe = choices.lastOrNull { !it.isRisky } ?: choices.last()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MahoganyDark.copy(alpha = 0.92f))
                    .border(1.4.dp, CarvedBronze, RoundedCornerShape(12.dp))
                    .clickable(enabled = !isBotTurn && crackingIndex == null) { onPickChoice(safe.id) }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("choice_${safe.id}"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = BrightGold, modifier = Modifier.size(16.dp))
                Text(
                    text = "  ${safe.label.uppercase()} (${safe.subLabel})",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
