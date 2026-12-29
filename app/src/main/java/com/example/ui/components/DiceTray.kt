package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.IvoryBone
import com.example.ui.theme.IvoryShadow
import com.example.ui.theme.MahoganyDark

/**
 * Carved mahogany wooden dice tray with tumbling ivory bone dice, spring bounce,
 * single-die (Slowed) badge, and optional roll-total badge.
 */
@Composable
fun WoodenDiceTray(
    die1: Int,
    die2: Int,
    isRolling: Boolean,
    enabled: Boolean,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    dieSize: Dp = 34.dp,
    lastRollTotal: Int = 0
) {
    val scale by animateFloatAsState(
        targetValue = if (isRolling) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dice_scale"
    )
    val tilt1 by animateFloatAsState(
        targetValue = if (isRolling) -22f + (die1 % 3) * 8f else -6f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "tilt1"
    )
    val tilt2 by animateFloatAsState(
        targetValue = if (isRolling) 24f - (die2 % 3) * 8f else 8f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "tilt2"
    )

    val trayShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .shadow(6.dp, trayShape)
            .clip(trayShape)
            .border(1.5.dp, if (enabled && !isRolling) BrightGold.copy(alpha = 0.85f) else CarvedBronze, trayShape)
            .clickable(enabled = enabled && !isRolling, onClick = onRollClick)
            .testTag("dice_tray"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ui_dice_tray_wood),
            contentDescription = "Dice Tray",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IvoryDieFace(
                value = die1.coerceIn(1, 6),
                size = dieSize,
                modifier = Modifier.scale(scale).rotate(tilt1)
            )
            if (die2 > 0) {
                IvoryDieFace(
                    value = die2.coerceIn(1, 6),
                    size = dieSize,
                    modifier = Modifier.scale(scale).rotate(tilt2)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(dieSize)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, Color(0xFFFFD9A0).copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "1 DIE",
                        fontSize = 8.sp,
                        color = Color(0xFFFFD9A0),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        // Subtle total pill in bottom-right when settled
        if (!isRolling && lastRollTotal != 0) {
            val isDoubles = die2 > 0 && die1 == die2
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MahoganyDark.copy(alpha = 0.90f))
                    .border(0.8.dp, if (isDoubles) BrightGold else CarvedBronze, RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (lastRollTotal > 0) "=$lastRollTotal" else "$lastRollTotal",
                    fontSize = 8.sp,
                    color = if (lastRollTotal > 0) BrightGold else Color(0xFFFF8A80),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun IvoryDieFace(
    value: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = CornerRadius(w * 0.2f, w * 0.2f)

        // Subtle drop shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.06f, h * 0.08f),
            size = androidx.compose.ui.geometry.Size(w * 0.92f, h * 0.92f),
            cornerRadius = r
        )
        // Carved ivory body
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFFFFAF0), IvoryBone, IvoryShadow)),
            topLeft = Offset.Zero,
            size = androidx.compose.ui.geometry.Size(w * 0.94f, h * 0.94f),
            cornerRadius = r
        )
        drawRoundRect(
            color = Color(0xFF8C7352),
            topLeft = Offset.Zero,
            size = androidx.compose.ui.geometry.Size(w * 0.94f, h * 0.94f),
            cornerRadius = r,
            style = Stroke(width = w * 0.045f)
        )

        val pipRadius = w * 0.085f
        val pipColor = Color(0xFF2D1E12)
        val c = w * 0.47f
        val lo = w * 0.25f
        val hi = w * 0.69f

        val pips = when (value) {
            1 -> listOf(Offset(c, c))
            2 -> listOf(Offset(lo, lo), Offset(hi, hi))
            3 -> listOf(Offset(lo, lo), Offset(c, c), Offset(hi, hi))
            4 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, hi), Offset(hi, hi))
            5 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(c, c), Offset(lo, hi), Offset(hi, hi))
            else -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, c), Offset(hi, c), Offset(lo, hi), Offset(hi, hi))
        }
        pips.forEach { pos ->
            drawCircle(color = pipColor, radius = pipRadius, center = pos)
        }
    }
}
