package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.FeltGreen
import com.example.ui.theme.FeltGreenLight
import com.example.ui.theme.IvoryBone
import com.example.ui.theme.IvoryShadow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.MahoganyMid

/**
 * Carved mahogany & green felt dice tray with tumbling ivory bone dice.
 */
@Composable
fun WoodenDiceTray(
    die1: Int,
    die2: Int,
    isRolling: Boolean,
    enabled: Boolean,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isRolling) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dice_scale"
    )
    val tilt1 by animateFloatAsState(
        targetValue = if (isRolling) -18f else -7f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "tilt1"
    )
    val tilt2 by animateFloatAsState(
        targetValue = if (isRolling) 22f else 9f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "tilt2"
    )

    val trayShape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .shadow(8.dp, trayShape)
            .clip(trayShape)
            .background(Brush.verticalGradient(listOf(MahoganyLight, MahoganyMid, MahoganyDark)))
            .border(2.dp, CarvedBronze, trayShape)
            .clickable(enabled = enabled && !isRolling, onClick = onRollClick)
            .testTag("dice_tray")
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.radialGradient(listOf(FeltGreenLight, FeltGreen, Color(0xFF10331F))))
                .border(1.dp, AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IvoryDieFace(
                    value = die1.coerceIn(1, 6),
                    size = 42.dp,
                    modifier = Modifier.scale(scale).rotate(tilt1)
                )
                if (die2 > 0) {
                    IvoryDieFace(
                        value = die2.coerceIn(1, 6),
                        size = 42.dp,
                        modifier = Modifier.scale(scale).rotate(tilt2)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.Black.copy(alpha = 0.3f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "1 DIE", fontSize = 9.sp, color = Color(0xFFFFD9A0), fontWeight = FontWeight.Bold)
                    }
                }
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
