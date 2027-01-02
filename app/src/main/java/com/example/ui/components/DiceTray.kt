package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.ui.theme.MahoganyDark
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class CubeFace(val value: Int, val n: Vec3, val u: Vec3, val v: Vec3)
private data class DieSkinPalette(
    val baseLight: Color,
    val baseDark: Color,
    val border: Color,
    val pip: Color
)

// Standard opposite-7 die layout: 1↔6, 2↔5, 3↔4
private val DIE_FACES = listOf(
    CubeFace(1, Vec3(0f, 0f, 1f), Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f)),   // Front
    CubeFace(6, Vec3(0f, 0f, -1f), Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f)), // Back
    CubeFace(2, Vec3(0f, -1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f)),  // Top
    CubeFace(5, Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f)),  // Bottom
    CubeFace(3, Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f)),  // Right
    CubeFace(4, Vec3(-1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f))   // Left
)

private fun targetAnglesForValue(value: Int): Pair<Float, Float> = when (value.coerceIn(1, 6)) {
    1 -> 0f to 0f
    2 -> -90f to 0f
    3 -> 0f to -90f
    4 -> 0f to 90f
    5 -> 90f to 0f
    else -> 0f to 180f
}

private fun rotateVec(v: Vec3, rxDeg: Float, ryDeg: Float, rzDeg: Float): Vec3 {
    val rx = Math.toRadians(rxDeg.toDouble()).toFloat()
    val ry = Math.toRadians(ryDeg.toDouble()).toFloat()
    val rz = Math.toRadians(rzDeg.toDouble()).toFloat()
    // X
    val y1 = v.y * cos(rx) - v.z * sin(rx)
    val z1 = v.y * sin(rx) + v.z * cos(rx)
    // Y
    val x2 = v.x * cos(ry) + z1 * sin(ry)
    val z2 = -v.x * sin(ry) + z1 * cos(ry)
    // Z
    val x3 = x2 * cos(rz) - y1 * sin(rz)
    val y3 = x2 * sin(rz) + y1 * cos(rz)
    return Vec3(x3, y3, z2)
}

private fun roundedQuadPath(p0: Offset, p1: Offset, p2: Offset, p3: Offset, cornerFrac: Float = 0.18f): Path {
    val pts = arrayOf(p0, p1, p2, p3)
    fun lerp(a: Offset, b: Offset, f: Float) = Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
    return Path().apply {
        for (i in 0 until 4) {
            val prev = pts[(i + 3) % 4]
            val curr = pts[i]
            val next = pts[(i + 1) % 4]
            val enter = lerp(curr, prev, cornerFrac)
            val exit = lerp(curr, next, cornerFrac)
            if (i == 0) moveTo(enter.x, enter.y) else lineTo(enter.x, enter.y)
            quadraticTo(curr.x, curr.y, exit.x, exit.y)
        }
        close()
    }
}

private fun skinPalette(skin: DiceSkin): DieSkinPalette = when (skin) {
    DiceSkin.IVORY_BONE -> DieSkinPalette(
        baseLight = Color(0xFFFFFAF0),
        baseDark = Color(0xFFD2C0A0),
        border = Color(0xFF7D6344),
        pip = Color(0xFF2B1C10)
    )
    DiceSkin.GLOWING_JADE -> DieSkinPalette(
        baseLight = Color(0xFF56F2A6),
        baseDark = Color(0xFF0E683F),
        border = Color(0xFFA7FFEB),
        pip = Color(0xFFE8FFF8)
    )
    DiceSkin.MOLTEN_OBSIDIAN -> DieSkinPalette(
        baseLight = Color(0xFF4B3D42),
        baseDark = Color(0xFF140E10),
        border = Color(0xFFFF6E24),
        pip = Color(0xFFFFC14D)
    )
    DiceSkin.SUN_GOLD -> DieSkinPalette(
        baseLight = Color(0xFFFFF0A6),
        baseDark = Color(0xFFB57B14),
        border = Color(0xFFFFF6CC),
        pip = Color(0xFF1565C0)
    )
}

/**
 * Carved mahogany wooden dice tray containing true 6-faced 3D projected cubes (`Die3DCube`).
 * Runs ZERO idle animation frames when settled — only one-shot tumble animations while rolling
 * and an optional mounted `DoublesSparkleOverlay` when a settled doubles roll is showing.
 */
@Composable
fun WoodenDiceTray(
    die1: Int,
    die2: Int,
    isRolling: Boolean,
    enabled: Boolean,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    dieSize: Dp = 36.dp,
    lastRollTotal: Int = 0,
    skin: DiceSkin = DiceSkin.IVORY_BONE
) {
    val density = LocalDensity.current
    val trayShake = remember { Animatable(1f) }
    LaunchedEffect(isRolling) {
        if (isRolling) {
            trayShake.snapTo(0f)
            trayShake.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        } else {
            trayShake.snapTo(1f)
        }
    }

    val shakeT = trayShake.value
    val shakeAmp = if (isRolling && shakeT < 1f) (1f - shakeT) else 0f
    val twoPi = (Math.PI * 2.0).toFloat()
    val cupShakeX = sin(shakeT * twoPi * 4f) * 3.2f * shakeAmp
    val cupShakeRot = sin(shakeT * twoPi * 3f) * 1.4f * shakeAmp

    val trayShape = RoundedCornerShape(12.dp)
    val isSettledDoubles = !isRolling && lastRollTotal != 0 && die2 > 0 && die1 == die2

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
            horizontalArrangement = Arrangement.spacedBy(if (dieSize >= 34.dp) 6.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Die3DCube(
                value = die1.coerceIn(1, 6),
                size = dieSize,
                skin = skin,
                isRolling = isRolling,
                dieSeed = 1
            )
            if (die2 > 0) {
                Die3DCube(
                    value = die2.coerceIn(1, 6),
                    size = dieSize,
                    skin = skin,
                    isRolling = isRolling,
                    dieSeed = -1
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(dieSize * 0.86f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, Color(0xFFFFD9A0).copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "1 DIE",
                        fontSize = 7.5.sp,
                        color = Color(0xFFFFD9A0),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Only mount the infinite sparkle transition while settled doubles are displayed
        if (isSettledDoubles) {
            DoublesSparkleOverlay(modifier = Modifier.fillMaxSize())
        }

        // Subtle total pill in bottom-right when settled
        if (!isRolling && lastRollTotal != 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MahoganyDark.copy(alpha = 0.90f))
                    .border(0.8.dp, if (isSettledDoubles) BrightGold else CarvedBronze, RoundedCornerShape(6.dp))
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
private fun DoublesSparkleOverlay(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "doubles_sparkle")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "doubles_spin"
    )
    val twoPi = (Math.PI * 2.0).toFloat()

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = (minOf(size.width, size.height) * 0.42f) + sin(spin * twoPi) * 2.2f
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
            for (i in 0 until 4) {
                val ang = spin * twoPi + i * (Math.PI.toFloat() / 2f)
                val sx = center.x + cos(ang) * r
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
}

/**
 * True 6-faced 3D projected cube rendered on Canvas with back-face culling, depth sorting,
 * directional Lambertian shading, foreshortened pips, skin details, and dynamic contact shadow.
 * Driven by a one-shot Animatable so resting dice consume zero idle GPU/CPU frames.
 */
@Composable
fun Die3DCube(
    value: Int,
    size: Dp,
    skin: DiceSkin,
    isRolling: Boolean,
    dieSeed: Int = 1,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(isRolling) {
        if (isRolling) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        } else {
            progress.snapTo(1f)
        }
    }

    val t = progress.value
    val (goalRx, goalRy) = targetAnglesForValue(value)
    val curRx = goalRx - (1f - t) * 720f * dieSeed
    val curRy = goalRy - (1f - t) * 540f * dieSeed
    val curRz = (1f - t) * 360f * dieSeed + (if (dieSeed > 0) -6f else 7f)
    val bounceSin = if (t < 1f) abs(sin(t * Math.PI.toFloat() * 2.5f)) else 0f
    val bounce = if (t < 1f) bounceSin * (1f - t) else 0f
    val tossScatter = if (t < 1f) sin(t * Math.PI.toFloat() * 1.5f) * (1f - t) * dieSeed else 0f
    val palette = skinPalette(skin)

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.5f + tossScatter * this.size.width * 0.08f
        val cy = this.size.height * 0.52f - bounce * this.size.height * 0.24f
        val half = this.size.width * 0.37f
        val focal = 4.2f
        val lightDir = Vec3(-0.35f, -0.55f, 0.75f)

        // Dynamic felt contact shadow (shrinks & softens as cube bounces upward)
        val shadowScale = (1f - bounce * 0.45f).coerceIn(0.45f, 1f)
        val shadowCenterY = this.size.height * 0.78f
        drawOval(
            color = Color.Black.copy(alpha = 0.44f * shadowScale),
            topLeft = Offset(cx - half * 1.12f * shadowScale, shadowCenterY - half * 0.26f * shadowScale),
            size = Size(half * 2.24f * shadowScale, half * 0.56f * shadowScale)
        )

        // Subtle impact dust puff ring when the die hits felt near bounce nadirs
        if (t in 0.22f..0.95f && bounceSin < 0.24f) {
            val puffAlpha = ((0.24f - bounceSin) / 0.24f) * (1f - t * 0.7f) * 0.38f
            val puffR = half * (1.05f + (0.24f - bounceSin) * 1.8f)
            drawOval(
                color = Color(0xFFFFE5B4).copy(alpha = puffAlpha),
                topLeft = Offset(cx - puffR, shadowCenterY - puffR * 0.28f),
                size = Size(puffR * 2f, puffR * 0.56f),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        fun transform(p: Vec3): Vec3 {
            // Rotate to rolled face, then apply subtle 3/4 isometric resting tilt
            val oriented = rotateVec(p, curRx, curRy, 0f)
            return rotateVec(oriented, -15f, 17f * dieSeed, curRz)
        }

        fun project(p: Vec3): Offset {
            val scale = focal / (focal - p.z)
            return Offset(cx + p.x * half * scale, cy + p.y * half * scale)
        }

        val visibleFaces = DIE_FACES.map { face ->
            val rn = transform(face.n)
            val ru = transform(face.u)
            val rv = transform(face.v)
            Triple(face, rn, ru to rv)
        }.filter { it.second.z > 0.02f }
            .sortedBy { it.second.z }

        val strokeWidthPx = (this.size.width * 0.030f).coerceIn(0.9.dp.toPx(), 1.9.dp.toPx())

        visibleFaces.forEach { (face, rn, axes) ->
            val (ru, rv) = axes
            val c0 = Vec3(rn.x - ru.x - rv.x, rn.y - ru.y - rv.y, rn.z - ru.z - rv.z)
            val c1 = Vec3(rn.x + ru.x - rv.x, rn.y + ru.y - rv.y, rn.z + ru.z - rv.z)
            val c2 = Vec3(rn.x + ru.x + rv.x, rn.y + ru.y + rv.y, rn.z + ru.z + rv.z)
            val c3 = Vec3(rn.x - ru.x + rv.x, rn.y - ru.y + rv.y, rn.z - ru.z + rv.z)

            val p0 = project(c0)
            val p1 = project(c1)
            val p2 = project(c2)
            val p3 = project(c3)
            val facePath = roundedQuadPath(p0, p1, p2, p3, cornerFrac = 0.18f)

            // Directional Lambertian lighting + per-face specular gloss gradient
            val ndl = (rn.x * lightDir.x + rn.y * lightDir.y + rn.z * lightDir.z).coerceIn(0f, 1f)
            val shade = 0.44f + 0.56f * ndl
            val shadedColor = Color(
                red = (palette.baseDark.red + (palette.baseLight.red - palette.baseDark.red) * shade).coerceIn(0f, 1f),
                green = (palette.baseDark.green + (palette.baseLight.green - palette.baseDark.green) * shade).coerceIn(0f, 1f),
                blue = (palette.baseDark.blue + (palette.baseLight.blue - palette.baseDark.blue) * shade).coerceIn(0f, 1f),
                alpha = 1f
            )
            val faceHighlight = Color(
                red = (shadedColor.red + 0.15f * ndl).coerceIn(0f, 1f),
                green = (shadedColor.green + 0.15f * ndl).coerceIn(0f, 1f),
                blue = (shadedColor.blue + 0.13f * ndl).coerceIn(0f, 1f),
                alpha = 1f
            )
            val faceShadow = Color(
                red = (shadedColor.red * 0.78f).coerceIn(0f, 1f),
                green = (shadedColor.green * 0.78f).coerceIn(0f, 1f),
                blue = (shadedColor.blue * 0.76f).coerceIn(0f, 1f),
                alpha = 1f
            )
            drawPath(
                path = facePath,
                brush = Brush.linearGradient(
                    colors = listOf(faceHighlight, shadedColor, faceShadow),
                    start = p0,
                    end = p2
                )
            )

            // Skin-specific surface texture projected onto each visible 3D face
            when (skin) {
                DiceSkin.GLOWING_JADE -> {
                    val i0 = project(Vec3(rn.x - ru.x * 0.70f - rv.x * 0.70f, rn.y - ru.y * 0.70f - rv.y * 0.70f, rn.z - ru.z * 0.70f - rv.z * 0.70f))
                    val i1 = project(Vec3(rn.x + ru.x * 0.70f - rv.x * 0.70f, rn.y + ru.y * 0.70f - rv.y * 0.70f, rn.z + ru.z * 0.70f - rv.z * 0.70f))
                    val i2 = project(Vec3(rn.x + ru.x * 0.70f + rv.x * 0.70f, rn.y + ru.y * 0.70f + rv.y * 0.70f, rn.z + ru.z * 0.70f + rv.z * 0.70f))
                    val i3 = project(Vec3(rn.x - ru.x * 0.70f + rv.x * 0.70f, rn.y - ru.y * 0.70f + rv.y * 0.70f, rn.z - ru.z * 0.70f + rv.z * 0.70f))
                    val inner = roundedQuadPath(i0, i1, i2, i3, cornerFrac = 0.20f)
                    drawPath(inner, color = Color(0xFFB9F6CA).copy(alpha = 0.24f * shade))
                }
                DiceSkin.MOLTEN_OBSIDIAN -> {
                    val vA = project(Vec3(rn.x - ru.x * 0.72f - rv.x * 0.14f, rn.y - ru.y * 0.72f - rv.y * 0.14f, rn.z - ru.z * 0.72f - rv.z * 0.14f))
                    val vB = project(Vec3(rn.x + ru.x * 0.06f + rv.x * 0.14f, rn.y + ru.y * 0.06f + rv.y * 0.14f, rn.z + ru.z * 0.06f + rv.z * 0.14f))
                    val vC = project(Vec3(rn.x + ru.x * 0.72f - rv.x * 0.32f, rn.y + ru.y * 0.72f - rv.y * 0.32f, rn.z + ru.z * 0.72f - rv.z * 0.32f))
                    val vein = Path().apply { moveTo(vA.x, vA.y); lineTo(vB.x, vB.y); lineTo(vC.x, vC.y) }
                    drawPath(vein, color = Color(0xFFFF5722).copy(alpha = 0.76f), style = Stroke(width = strokeWidthPx * 1.15f, cap = StrokeCap.Round))
                    drawPath(vein, color = Color(0xFFFFD54F).copy(alpha = 0.82f), style = Stroke(width = strokeWidthPx * 0.45f, cap = StrokeCap.Round))
                }
                DiceSkin.SUN_GOLD -> {
                    val i0 = project(Vec3(rn.x - ru.x * 0.76f - rv.x * 0.76f, rn.y - ru.y * 0.76f - rv.y * 0.76f, rn.z - ru.z * 0.76f - rv.z * 0.76f))
                    val i1 = project(Vec3(rn.x + ru.x * 0.76f - rv.x * 0.76f, rn.y + ru.y * 0.76f - rv.y * 0.76f, rn.z + ru.z * 0.76f - rv.z * 0.76f))
                    val i2 = project(Vec3(rn.x + ru.x * 0.76f + rv.x * 0.76f, rn.y + ru.y * 0.76f + rv.y * 0.76f, rn.z + ru.z * 0.76f + rv.z * 0.76f))
                    val i3 = project(Vec3(rn.x - ru.x * 0.76f + rv.x * 0.76f, rn.y - ru.y * 0.76f + rv.y * 0.76f, rn.z - ru.z * 0.76f + rv.z * 0.76f))
                    val filigree = roundedQuadPath(i0, i1, i2, i3, cornerFrac = 0.18f)
                    drawPath(filigree, color = Color(0xFFFFF8D6).copy(alpha = 0.56f), style = Stroke(width = strokeWidthPx * 0.65f, join = StrokeJoin.Round))
                }
                DiceSkin.IVORY_BONE -> Unit
            }

            // Crisp rounded edge bevel outline
            drawPath(
                facePath,
                color = palette.border,
                style = Stroke(width = strokeWidthPx, join = StrokeJoin.Round)
            )

            // Top-left bevel sheen on bright camera-facing edges
            if (ndl > 0.52f) {
                val topMid = Offset((p0.x + p1.x) * 0.5f, (p0.y + p1.y) * 0.5f)
                val leftMid = Offset((p0.x + p3.x) * 0.5f, (p0.y + p3.y) * 0.5f)
                drawLine(
                    color = Color.White.copy(alpha = 0.34f * ndl),
                    start = leftMid,
                    end = topMid,
                    strokeWidth = strokeWidthPx * 0.85f,
                    cap = StrokeCap.Round
                )
            }

            // Carved concave 3D pips (foreshortened + bottom-right rim highlight + inner shadow)
            val pipCoords = when (face.value) {
                1 -> listOf(0f to 0f)
                2 -> listOf(-0.46f to -0.46f, 0.46f to 0.46f)
                3 -> listOf(-0.46f to -0.46f, 0f to 0f, 0.46f to 0.46f)
                4 -> listOf(-0.46f to -0.46f, 0.46f to -0.46f, -0.46f to 0.46f, 0.46f to 0.46f)
                5 -> listOf(-0.46f to -0.46f, 0.46f to -0.46f, 0f to 0f, -0.46f to 0.46f, 0.46f to 0.46f)
                else -> listOf(-0.46f to -0.46f, 0.46f to -0.46f, -0.46f to 0f, 0.46f to 0f, -0.46f to 0.46f, 0.46f to 0.46f)
            }
            val pipBaseR = this.size.width * 0.064f * (0.68f + 0.32f * rn.z)
            pipCoords.forEach { (px, py) ->
                val p3d = Vec3(
                    rn.x + ru.x * px + rv.x * py,
                    rn.y + ru.y * px + rv.y * py,
                    rn.z + ru.z * px + rv.z * py
                )
                val c2d = project(p3d)
                // Bright bottom-right lip catch-light (concave dimple illusion)
                drawCircle(
                    color = Color.White.copy(alpha = if (skin == DiceSkin.MOLTEN_OBSIDIAN) 0.22f else 0.46f),
                    radius = pipBaseR * 1.04f,
                    center = Offset(c2d.x + pipBaseR * 0.22f, c2d.y + pipBaseR * 0.24f)
                )
                if (skin != DiceSkin.IVORY_BONE) {
                    drawCircle(color = palette.pip.copy(alpha = 0.28f), radius = pipBaseR * 1.38f, center = c2d)
                }
                // Dark recessed pip well
                drawCircle(color = palette.pip.copy(alpha = 0.96f), radius = pipBaseR, center = c2d)
                // Inner upper-left deeper shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.30f),
                    radius = pipBaseR * 0.56f,
                    center = Offset(c2d.x - pipBaseR * 0.14f, c2d.y - pipBaseR * 0.14f)
                )
            }
        }
    }
}

/** Convenience wrapper so Vault previews and any callers render the true 3D resting cube. */
@Composable
fun IvoryDieFace(
    value: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    skin: DiceSkin = DiceSkin.IVORY_BONE
) {
    Die3DCube(
        value = value,
        size = size,
        skin = skin,
        isRolling = false,
        dieSeed = if (value % 2 == 0) -1 else 1,
        modifier = modifier
    )
}
