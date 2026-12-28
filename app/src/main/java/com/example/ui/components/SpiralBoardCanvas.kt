package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.BoardTile
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.GameState
import com.example.domain.model.TileType
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive zoomable/pannable 60-tile carved spiral board layered directly over
 * the generated painterly jungle/ruins/volcano/swamp tabletop artwork!
 */
@Composable
fun SpiralBoardCanvas(
    gameState: GameState,
    site: ExpeditionSite,
    hoppingPlayerId: Int?,
    hopBounceFraction: Float,
    modifier: Modifier = Modifier,
    highlightTilesForTrap: Boolean = false,
    onTileTapped: ((Int) -> Unit)? = null
) {
    var scale by remember(gameState.siteId) { mutableFloatStateOf(1f) }
    var offsetX by remember(gameState.siteId) { mutableFloatStateOf(0f) }
    var offsetY by remember(gameState.siteId) { mutableFloatStateOf(0f) }

    val pulseAnim = rememberInfiniteTransition(label = "board_pulse")
    val glowPulse by pulseAnim.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1350, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "temple_glow"
    )
    val spinAngle by pulseAnim.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "temple_rays"
    )
    val pawnBob by pulseAnim.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(tween(880, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pawn_bob"
    )

    val activeId = gameState.activePlayer?.id
    val boardArtRes = siteBoardArtRes(site.id)
    val previewPainter = if (LocalInspectionMode.current) painterResource(boardArtRes) else null

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(0.95f, 2.35f)
                    val maxPan = (newScale - 0.9f) * 260f
                    scale = newScale
                    offsetX = (offsetX + pan.x).coerceIn(-maxPan, maxPan)
                    offsetY = (offsetY + pan.y).coerceIn(-maxPan, maxPan)
                }
            }
            .pointerInput(highlightTilesForTrap, gameState.boardTiles) {
                if (onTileTapped != null) {
                    detectTapGestures { tap ->
                        val minDim = min(size.width.toFloat(), size.height.toFloat())
                        val boardSize = minDim * 0.98f
                        val boardLeft = (size.width - boardSize) / 2f
                        val boardTop = (size.height - boardSize) / 2f
                        val pad = boardSize * 0.085f
                        val innerLeft = boardLeft + pad
                        val innerTop = boardTop + pad
                        val innerSize = boardSize - pad * 2f
                        val adjX = (tap.x - size.width / 2f - offsetX) / scale + size.width / 2f
                        val adjY = (tap.y - size.height / 2f - offsetY) / scale + size.height / 2f

                        var bestIdx = -1
                        var bestDist = innerSize * 0.065f
                        gameState.boardTiles.forEach { t ->
                            val cx = innerLeft + t.normX * innerSize
                            val cy = innerTop + t.normY * innerSize
                            val d = hypot(adjX - cx, adjY - cy)
                            if (d < bestDist) {
                                bestDist = d
                                bestIdx = t.index
                            }
                        }
                        if (bestIdx in 1..59) onTileTapped(bestIdx)
                    }
                }
            }
    ) {
        val containerW = maxWidth
        val containerH = maxHeight
        val boardSizeDp = minOf(containerW, containerH) * 0.98f
        val leftDp = (containerW - boardSizeDp) / 2f
        val topDp = (containerH - boardSizeDp) / 2f
        // Spiral sits neatly inside the painted wooden frame margin, framing the glowing central shrine!
        val padDp = boardSizeDp * 0.085f
        val innerLeftDp = leftDp + padDp
        val innerTopDp = topDp + padDp
        val innerSizeDp = boardSizeDp - padDp * 2f
        val tileSizeDp = innerSizeDp * 0.064f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                )
        ) {
            // LAYER 1: Painted Top-Down Tabletop Artwork (Mahogany frame, vines, torches, central temple shrine!)
            Box(
                modifier = Modifier
                    .offset(x = leftDp, y = topDp)
                    .size(boardSizeDp)
                    .shadow(14.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.5.dp, CarvedBronze, RoundedCornerShape(18.dp))
            ) {
                AsyncImage(
                    model = boardArtRes,
                    contentDescription = site.name,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Gentle dark vignette so the 3D carved tiles pop richly against the painted courtyard
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.22f))
                )
            }

            // LAYER 2: Carved 3D-Style Spiral Track, Beveled Stone Tiles, Traps, Obstructions & Glowing Rays
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boardSize = min(size.width, size.height) * 0.98f
                val left = (size.width - boardSize) / 2f
                val top = (size.height - boardSize) / 2f
                val pad = boardSize * 0.085f
                val innerLeft = left + pad
                val innerTop = top + pad
                val innerSize = boardSize - pad * 2f

                val tiles = gameState.boardTiles
                if (tiles.size >= 2) {
                    val trackPath = Path()
                    tiles.forEachIndexed { idx, tile ->
                        if (tile.type == TileType.TEMPLE) return@forEachIndexed
                        val cx = innerLeft + tile.normX * innerSize
                        val cy = innerTop + tile.normY * innerSize
                        if (idx == 0) trackPath.moveTo(cx, cy) else trackPath.lineTo(cx, cy)
                    }
                    // Extruded stone path bed beneath tiles
                    drawPath(
                        path = trackPath,
                        color = Color.Black.copy(alpha = 0.62f),
                        style = Stroke(width = innerSize * 0.072f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = trackPath,
                        color = Color(0xFF9C7A4C).copy(alpha = 0.52f),
                        style = Stroke(width = innerSize * 0.048f, cap = StrokeCap.Round)
                    )
                }

                // Draw pulsing mystical rays behind center temple shrine (let the painted shrine shine through!)
                val center = Offset(innerLeft + innerSize * 0.5f, innerTop + innerSize * 0.5f)
                val rayR = innerSize * 0.21f
                for (i in 0 until 8) {
                    val a = spinAngle + i * (6.283f / 8f)
                    drawLine(
                        color = site.templeGlow.copy(alpha = 0.22f * glowPulse),
                        start = center,
                        end = Offset(center.x + cos(a) * rayR, center.y + sin(a) * rayR),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(site.templeGlow.copy(alpha = 0.34f * glowPulse), Color.Transparent),
                        center = center,
                        radius = rayR
                    ),
                    radius = rayR,
                    center = center
                )

                // Warm flickering corner torchlight pools across the painted mahogany frame
                val torchR = boardSize * 0.22f
                val torchColor = when (site.id) {
                    "sunken_ruins" -> Color(0xFF4BE8D8)
                    "volcanic_cavern" -> Color(0xFFFF7A26)
                    "mystic_swamp" -> Color(0xFFA76BFF)
                    else -> Color(0xFFFFB74D)
                }
                val torchCorners = listOf(
                    Offset(left + boardSize * 0.05f, top + boardSize * 0.05f),
                    Offset(left + boardSize * 0.95f, top + boardSize * 0.05f),
                    Offset(left + boardSize * 0.05f, top + boardSize * 0.95f),
                    Offset(left + boardSize * 0.95f, top + boardSize * 0.95f)
                )
                torchCorners.forEach { tc ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(torchColor.copy(alpha = 0.30f * glowPulse), Color.Transparent),
                            center = tc,
                            radius = torchR
                        ),
                        radius = torchR,
                        center = tc
                    )
                }

                // Subtle golden forward breadcrumb trail ahead of the active explorer
                gameState.activePlayer?.let { actor ->
                    val startIdx = actor.tileIndex
                    for (step in 1..4) {
                        val tA = tiles.getOrNull(startIdx + step - 1) ?: break
                        val tB = tiles.getOrNull(startIdx + step) ?: break
                        val aOff = Offset(innerLeft + tA.normX * innerSize, innerTop + tA.normY * innerSize)
                        val bOff = Offset(innerLeft + tB.normX * innerSize, innerTop + tB.normY * innerSize)
                        val mid = Offset((aOff.x + bOff.x) * 0.5f, (aOff.y + bOff.y) * 0.5f)
                        drawCircle(
                            color = BrightGold.copy(alpha = (0.9f - step * 0.16f) * glowPulse),
                            radius = innerSize * 0.009f,
                            center = mid
                        )
                    }
                }

                // Draw 3D-extruded carved tiles
                val tileSize = innerSize * 0.064f
                tiles.forEach { tile ->
                    if (tile.type == TileType.TEMPLE) return@forEach
                    val cx = innerLeft + tile.normX * innerSize
                    val cy = innerTop + tile.normY * innerSize
                    val isTrapCandidate = highlightTilesForTrap && tile.index in 1..58
                    val isActiveTile = gameState.activePlayer?.tileIndex == tile.index
                    drawCarved3DTile(tile, Offset(cx, cy), tileSize, site, isTrapCandidate, isActiveTile, glowPulse)
                }

                // Placed Traps (glowing rune indicator)
                gameState.traps.forEach { trap ->
                    val tile = tiles.getOrNull(trap.tileIndex) ?: return@forEach
                    val cx = innerLeft + tile.normX * innerSize
                    val cy = innerTop + tile.normY * innerSize
                    val isOwner = trap.ownerId == activeId
                    val trapColor = if (isOwner) Color(0xFFD98BFF) else Color(0xFFD98BFF).copy(alpha = 0.28f)
                    drawCircle(color = trapColor, radius = tileSize * 0.7f, center = Offset(cx, cy), style = Stroke(width = if (isOwner) 4.5f else 2f))
                    if (isOwner) {
                        drawCircle(color = Color(0xFFFF6FE3).copy(alpha = 0.9f * glowPulse), radius = tileSize * 0.24f, center = Offset(cx + tileSize * 0.38f, cy - tileSize * 0.38f))
                    }
                }

                // Obstructions (sculpted wooden log barriers)
                gameState.obstructions.forEach { obs ->
                    val tile = tiles.getOrNull(obs.tileIndex) ?: return@forEach
                    val cx = innerLeft + tile.normX * innerSize
                    val cy = innerTop + tile.normY * innerSize
                    val r = tileSize * 0.54f
                    drawLine(Color(0xFF2B1609), Offset(cx - r, cy - r * 0.42f), Offset(cx + r, cy + r * 0.42f), strokeWidth = 9f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFB57C4B), Offset(cx - r, cy - r * 0.42f), Offset(cx + r, cy + r * 0.42f), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF2B1609), Offset(cx - r, cy + r * 0.42f), Offset(cx + r, cy - r * 0.42f), strokeWidth = 9f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFB57C4B), Offset(cx - r, cy + r * 0.42f), Offset(cx + r, cy - r * 0.42f), strokeWidth = 5f, cap = StrokeCap.Round)
                }

                // Active VFX highlight ring on target tile
                gameState.activeVfx?.tileIndex?.let { fxTile ->
                    tiles.getOrNull(fxTile)?.let { tile ->
                        val cx = innerLeft + tile.normX * innerSize
                        val cy = innerTop + tile.normY * innerSize
                        drawCircle(
                            color = Color(gameState.activeVfx.accentHex).copy(alpha = 0.88f * glowPulse),
                            radius = tileSize * (0.95f + glowPulse * 0.25f),
                            center = Offset(cx, cy),
                            style = Stroke(width = 6f)
                        )
                    }
                }
            }

            // LAYER 3: Animated Illustrated Explorer Portrait Tokens hopping along the spiral!
            val grouped = gameState.players.groupBy { it.tileIndex }
            grouped.forEach { (tileIdx, occupants) ->
                val tile = gameState.boardTiles.getOrNull(tileIdx) ?: return@forEach
                val baseX = innerLeftDp + innerSizeDp * tile.normX
                val baseY = innerTopDp + innerSizeDp * tile.normY

                occupants.forEachIndexed { occIdx, player ->
                    val spread = if (occupants.size == 1) 0.dp else tileSizeDp * 0.40f
                    val ox = when (occupants.size) {
                        1 -> 0.dp
                        2 -> if (occIdx == 0) -spread else spread
                        else -> {
                            val angle = occIdx * (2f * Math.PI.toFloat() / occupants.size)
                            spread * cos(angle)
                        }
                    }
                    val oy = when {
                        occupants.size <= 2 -> 0.dp
                        else -> {
                            val angle = occIdx * (2f * Math.PI.toFloat() / occupants.size)
                            spread * sin(angle)
                        }
                    }
                    val isActive = player.id == activeId
                    val isHopping = player.id == hoppingPlayerId
                    val tokenSize = if (isActive) tileSizeDp * 1.52f else tileSizeDp * 1.22f
                    val hopLift = if (isHopping) (tileSizeDp * 0.9f) * hopBounceFraction else 0.dp
                    val idleBob = if (isActive && !isHopping) pawnBob.dp else 0.dp

                    val animX by animateDpAsState(
                        targetValue = baseX + ox - tokenSize / 2f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
                        label = "px_${player.id}"
                    )
                    val animY by animateDpAsState(
                        targetValue = baseY + oy - tokenSize * 0.65f - hopLift + idleBob,
                        animationSpec = spring(dampingRatio = 0.60f, stiffness = 440f),
                        label = "py_${player.id}"
                    )

                    val portraitRes = explorerPortraitRes(player.explorer)
                    val pawnPreview = if (LocalInspectionMode.current) painterResource(portraitRes) else null

                    Box(
                        modifier = Modifier
                            .offset(x = animX, y = animY)
                            .size(tokenSize)
                            .graphicsLayer {
                                val squash = if (isHopping) 1f + hopBounceFraction * 0.16f else if (isActive) 1.0f + (glowPulse - 0.85f) * 0.25f else 1f
                                scaleX = squash
                                scaleY = squash
                            }
                            .shadow(
                                elevation = if (isActive) 12.dp else 5.dp,
                                shape = CircleShape,
                                ambientColor = if (isActive) BrightGold else Color.Black,
                                spotColor = if (isActive) BrightGold else Color.Black
                            )
                            .clip(CircleShape)
                            .background(player.explorer.secondaryColor)
                            .border(
                                width = if (isActive) 2.6.dp else 1.6.dp,
                                color = if (isActive) BrightGold else player.explorer.accentColor,
                                shape = CircleShape
                            )
                    ) {
                        AsyncImage(
                            model = portraitRes,
                            contentDescription = player.name,
                            placeholder = pawnPreview,
                            error = pawnPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draws a rich 3D-extruded carved stone tile with dark side base, bevel face, inner rim, and crisp glyph.
 */
private fun DrawScope.drawCarved3DTile(
    tile: BoardTile,
    center: Offset,
    tileSize: Float,
    site: ExpeditionSite,
    highlightForTrap: Boolean,
    isActiveTile: Boolean,
    pulse: Float
) {
    val fill = when (tile.type) {
        TileType.RED -> site.redTileColor
        TileType.GREEN -> site.greenTileColor
        TileType.BLUE -> site.blueTileColor
        TileType.CAMP -> site.campTileColor
        TileType.START -> Color(0xFFE3BD6B)
        TileType.TEMPLE -> site.templeGlow
    }
    val half = tileSize * 0.50f
    val extrude = tileSize * 0.14f
    val cr = CornerRadius(tileSize * 0.22f, tileSize * 0.22f)

    // 1. Thick extruded dark base lip for genuine 3D tabletop thickness
    drawRoundRect(
        color = Color(0xFF140D08).copy(alpha = 0.88f),
        topLeft = Offset(center.x - half, center.y - half + extrude + 2f),
        size = Size(half * 2f, half * 2f),
        cornerRadius = cr
    )
    drawRoundRect(
        color = Color(
            red = (fill.red * 0.48f).coerceIn(0f, 1f),
            green = (fill.green * 0.48f).coerceIn(0f, 1f),
            blue = (fill.blue * 0.48f).coerceIn(0f, 1f),
            alpha = 1f
        ),
        topLeft = Offset(center.x - half, center.y - half + extrude * 0.82f),
        size = Size(half * 2f, half * 2f),
        cornerRadius = cr
    )

    // 2. Sculpted beveled stone top face
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(fill.copy(alpha = 1f), fill.copy(alpha = 0.82f))
        ),
        topLeft = Offset(center.x - half, center.y - half),
        size = Size(half * 2f, half * 2f),
        cornerRadius = cr
    )

    // 3. Top highlight rim / active tile golden beacon
    val borderColor = when {
        highlightForTrap -> BrightGold.copy(alpha = 0.7f + pulse * 0.3f)
        isActiveTile -> BrightGold
        else -> Color(0xFFFFF0C9).copy(alpha = 0.72f)
    }
    drawRoundRect(
        color = borderColor,
        topLeft = Offset(center.x - half, center.y - half),
        size = Size(half * 2f, half * 2f),
        cornerRadius = cr,
        style = Stroke(width = if (isActiveTile || highlightForTrap) 3.8f else 1.9f)
    )

    // 4. Crisp inset carved emblem
    val sym = Color(0xFFFFF9EA).copy(alpha = 0.95f)
    val s = tileSize * 0.21f
    when (tile.type) {
        TileType.RED -> {
            drawLine(sym, Offset(center.x - s, center.y - s), Offset(center.x + s, center.y + s), strokeWidth = 2.8f, cap = StrokeCap.Round)
            drawLine(sym, Offset(center.x + s, center.y - s), Offset(center.x - s, center.y + s), strokeWidth = 2.8f, cap = StrokeCap.Round)
        }
        TileType.GREEN -> {
            val leaf = Path().apply {
                moveTo(center.x, center.y - s * 1.15f)
                lineTo(center.x + s * 0.9f, center.y)
                lineTo(center.x, center.y + s * 1.15f)
                lineTo(center.x - s * 0.9f, center.y)
                close()
            }
            drawPath(leaf, sym.copy(alpha = 0.35f))
            drawPath(leaf, sym, style = Stroke(width = 2.2f))
        }
        TileType.BLUE -> {
            drawCircle(sym, radius = s * 0.85f, center = center, style = Stroke(width = 2.3f))
            drawCircle(sym, radius = s * 0.34f, center = center)
        }
        TileType.CAMP -> {
            drawRoundRect(
                color = sym.copy(alpha = 0.9f),
                topLeft = Offset(center.x - s * 0.8f, center.y - s * 0.8f),
                size = Size(s * 1.6f, s * 1.6f),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 2.2f)
            )
            drawLine(sym, Offset(center.x - s * 0.8f, center.y), Offset(center.x + s * 0.8f, center.y), strokeWidth = 1.9f)
        }
        TileType.START -> {
            drawCircle(Color(0xFF3A2412), radius = s * 1.1f, center = center)
            drawCircle(BrightGold, radius = s * 0.56f, center = center)
        }
        TileType.TEMPLE -> Unit
    }
}
