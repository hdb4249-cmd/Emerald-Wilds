package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.DiceSkin
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.IvoryBone
import com.example.ui.theme.IvoryShadow
import com.example.ui.theme.MahoganyDark
import kotlin.math.abs
import kotlin.math.sin

/**
 * Carved mahogany wooden dice tray with real 3D tumbling dice (rotationX/Y/Z + cameraDistance),
 * cup-shake jitter, dynamic felt contact shadow, squash-and-stretch settle bounce,
 * and 4 unlockable Dice Skins (Ivory Bone, Glowing Jade, Molten Obsidian, Sun-Gold Filigree).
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
    lastRollTotal: Int = 0,
    skin: DiceSkin = DiceSkin.IVORY_BONE
) {
    val density = LocalDensity.current
    val infinite = rememberInfiniteTransition(label = "dice_tumble_loop")
    val spinPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Restart),
        label = "spin_phase"
    )

    // Spring squash & bounce settle impulse when rolling stops
    val settleBounce = remember { Animatable(0f) }
    LaunchedEffect(isRolling) {
        if (!isRolling) {
            settleBounce.snapTo(1f)
            settleBounce.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        } else {
            settleBounce.snapTo(0f)
        }
    }

    val twoPi = (Math.PI * 2.0).toFloat()
    val cupShakeX = if (isRolling) sin(spinPhase * twoPi * 3f) * 3.5f else 0f
    val cupShakeRot = if (isRolling) sin(spinPhase * twoPi * 2f) * 1.4f else 0f

    val die1RotX = if (isRolling) spinPhase * 720f else 0f
    val die1RotY = if (isRolling) spinPhase * 360f + 40f else 0f
    val die1RotZ = if (isRolling) -180f + spinPhase * 360f else -6f
    val die1Lift = if (isRolling) -abs(sin(spinPhase * twoPi)) * 12f else -settleBounce.value * 4f

    val die2RotX = if (isRolling) -spinPhase * 720f else 0f
    val die2RotY = if (isRolling) -spinPhase * 360f - 30f else 0f
    val die2RotZ = if (isRolling) 180f - spinPhase * 360f else 8f
    val die2Lift = if (isRolling) -abs(sin((spinPhase + 0.35f) * twoPi)) * 12f else -settleBounce.value * 4f

    val squash = settleBounce.value * 0.14f
    val trayShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = cupShakeX * density.density
                rotationZ = cupShakeRot
            }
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
            TumblingDieSlot(
                value = die1.coerceIn(1, 6),
                size = dieSize,
                skin = skin,
                liftDp = die1Lift,
                rotX = die1RotX,
                rotY = die1RotY,
                rotZ = die1RotZ,
                scaleX = if (isRolling) 1.08f else 1f + squash,
                scaleY = if (isRolling) 1.08f else 1f - squash
            )
            if (die2 > 0) {
                TumblingDieSlot(
                    value = die2.coerceIn(1, 6),
                    size = dieSize,
                    skin = skin,
                    liftDp = die2Lift,
                    rotX = die2RotX,
                    rotY = die2RotY,
                    rotZ = die2RotZ,
                    scaleX = if (isRolling) 1.08f else 1f + squash,
                    scaleY = if (isRolling) 1.08f else 1f - squash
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
        // Doubles celebration: gold sparkle ring + crisp DOUBLES! micro-tag
        val isSettledDoubles = !isRolling && lastRollTotal != 0 && die2 > 0 && die1 == die2
        if (isSettledDoubles) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = (minOf(size.width, size.height) * 0.42f) + sin(spinPhase * twoPi) * 2.5f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BrightGold.copy(alpha = 0.28f), BrightGold.copy(alpha = 0.0f)),
                        center = center,
                        radius = r * 1.35f
                    ),
                    radius = r * 1.35f,
                    center = center
                )
                drawCircle(
                    color = BrightGold.copy(alpha = 0.72f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Four tiny orbiting sparkle dots
                for (i in 0 until 4) {
                    val ang = spinPhase * twoPi + i * (Math.PI.toFloat() / 2f)
                    val sx = center.x + kotlin.math.cos(ang) * r
                    val sy = center.y + sin(ang) * r
                    drawCircle(
                        color = Color(0xFFFFF5CC),
                        radius = 2.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF4A3306).copy(alpha = 0.94f))
                    .border(1.dp, BrightGold, RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "DOUBLES!",
                    fontSize = 7.sp,
                    color = BrightGold,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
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
private fun TumblingDieSlot(
    value: Int,
    size: Dp,
    skin: DiceSkin,
    liftDp: Float,
    rotX: Float,
    rotY: Float,
    rotZ: Float,
    scaleX: Float,
    scaleY: Float
) {
    val density = LocalDensity.current
    val shadowFactor = (1f + liftDp / 24f).coerceIn(0.45f, 1.0f)
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Grounded felt contact shadow shrinks as die bounces upward
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawOval(
                color = Color.Black.copy(alpha = 0.42f * shadowFactor),
                topLeft = Offset(
                    this.size.width * (0.5f - 0.40f * shadowFactor),
                    this.size.height * 0.72f
                ),
                size = Size(
                    this.size.width * 0.80f * shadowFactor,
                    this.size.height * 0.24f * shadowFactor
                )
            )
        }
        IvoryDieFace(
            value = value,
            size = size,
            skin = skin,
            modifier = Modifier.graphicsLayer {
                translationY = liftDp * density.density
                rotationX = rotX
                rotationY = rotY
                rotationZ = rotZ
                this.scaleX = scaleX
                this.scaleY = scaleY
                cameraDistance = 12f * density.density
            }
        )
    }
}

@Composable
fun IvoryDieFace(
    value: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    skin: DiceSkin = DiceSkin.IVORY_BONE
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = CornerRadius(w * 0.2f, w * 0.2f)

        // Subtle side bevel shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.06f, h * 0.08f),
            size = Size(w * 0.92f, h * 0.92f),
            cornerRadius = r
        )

        val bodyBrush: Brush
        val borderColor: Color
        val pipColor: Color
        when (skin) {
            DiceSkin.IVORY_BONE -> {
                bodyBrush = Brush.linearGradient(listOf(Color(0xFFFFFAF0), IvoryBone, IvoryShadow))
                borderColor = Color(0xFF8C7352)
                pipColor = Color(0xFF2D1E12)
            }
            DiceSkin.GLOWING_JADE -> {
                bodyBrush = Brush.linearGradient(listOf(Color(0xFF56F2A6), Color(0xFF159B5E), Color(0xFF0A4B2E)))
                borderColor = Color(0xFFA7FFEB)
                pipColor = Color(0xFFE0FFF5)
            }
            DiceSkin.MOLTEN_OBSIDIAN -> {
                bodyBrush = Brush.linearGradient(listOf(Color(0xFF3E3538), Color(0xFF1B1517), Color(0xFF0E090B)))
                borderColor = Color(0xFFFF6E24)
                pipColor = Color(0xFFFFC14D)
            }
            DiceSkin.SUN_GOLD -> {
                bodyBrush = Brush.linearGradient(listOf(Color(0xFFFFF0A6), Color(0xFFE5AC2E), Color(0xFF8A5908)))
                borderColor = Color(0xFFFFF4C2)
                pipColor = Color(0xFF1565C0)
            }
        }

        // Die body
        drawRoundRect(
            brush = bodyBrush,
            topLeft = Offset.Zero,
            size = Size(w * 0.94f, h * 0.94f),
            cornerRadius = r
        )

        // Skin-specific surface details
        when (skin) {
            DiceSkin.GLOWING_JADE -> {
                // Inner glowing rune aura
                drawRoundRect(
                    color = Color(0xFFB9F6CA).copy(alpha = 0.22f),
                    topLeft = Offset(w * 0.10f, h * 0.10f),
                    size = Size(w * 0.74f, h * 0.74f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                )
            }
            DiceSkin.MOLTEN_OBSIDIAN -> {
                // Jagged orange lava veins
                val crack = Path().apply {
                    moveTo(w * 0.08f, h * 0.30f)
                    lineTo(w * 0.34f, h * 0.44f)
                    lineTo(w * 0.56f, h * 0.38f)
                    lineTo(w * 0.86f, h * 0.66f)
                    moveTo(w * 0.56f, h * 0.38f)
                    lineTo(w * 0.70f, h * 0.12f)
                }
                drawPath(crack, color = Color(0xFFFF5722).copy(alpha = 0.78f), style = Stroke(width = w * 0.06f, cap = StrokeCap.Round))
                drawPath(crack, color = Color(0xFFFFD54F).copy(alpha = 0.85f), style = Stroke(width = w * 0.024f, cap = StrokeCap.Round))
            }
            DiceSkin.SUN_GOLD -> {
                // Delicate filigree inner rim
                drawRoundRect(
                    color = Color(0xFFFFF8D6).copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.08f, h * 0.08f),
                    size = Size(w * 0.78f, h * 0.78f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = Stroke(width = w * 0.028f)
                )
            }
            DiceSkin.IVORY_BONE -> Unit
        }

        drawRoundRect(
            color = borderColor,
            topLeft = Offset.Zero,
            size = Size(w * 0.94f, h * 0.94f),
            cornerRadius = r,
            style = Stroke(width = w * 0.048f)
        )

        val pipRadius = w * 0.085f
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
            if (skin == DiceSkin.SUN_GOLD || skin == DiceSkin.GLOWING_JADE || skin == DiceSkin.MOLTEN_OBSIDIAN) {
                drawCircle(color = pipColor.copy(alpha = 0.35f), radius = pipRadius * 1.45f, center = pos)
            }
            drawCircle(color = pipColor, radius = pipRadius, center = pos)
        }
    }
}
