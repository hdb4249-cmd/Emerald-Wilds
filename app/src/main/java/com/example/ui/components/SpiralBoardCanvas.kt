package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.FloatingPopup
import com.example.domain.model.GameState
import com.example.domain.model.GlobalWeather
import com.example.domain.model.StatusType
import com.example.domain.model.TileType
import com.example.engine.BoardGenerator
import com.example.ui.PawnHopAnim
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.RubyHazard
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100-Tile Vertical Scrolling 4-Zone S-Curve Expedition Board:
 * - Seamless painted zone backdrops with site-specific atmospheric color washes & ambient particles
 * - Vsync 60/120fps parabolic pawn hopping (fromTile -> toTile) with squash-and-stretch & dust puff
 * - Glowing breadcrumb trail & destination beacon during movement
 * - Smooth damped camera tracking interpolated pawn coordinates + manual pan/zoom + RE-CENTER
 * - Active explorer nameplate tag + eliminated translucent marker
 */
@Composable
fun VerticalTrailBoard(
    gameState: GameState,
    site: ExpeditionSite,
    hoppingPlayerId: Int?,
    hopBounceFraction: Float,
    modifier: Modifier = Modifier,
    pawnHopAnim: PawnHopAnim? = null,
    pawnTileOverrides: Map<Int, Int> = emptyMap(),
    trailTiles: List<Int> = emptyList(),
    targetBeaconTile: Int? = null,
    onTileClick: ((Int) -> Unit)? = null
) {
    val tiles = gameState.boardTiles
    if (tiles.isEmpty()) return

    val activePlayer = gameState.activePlayer
    val activeTileIdx = ((activePlayer?.let { pawnTileOverrides[it.id] ?: it.tileIndex }) ?: 0)
        .coerceIn(0, tiles.lastIndex)
    val activeTile = tiles[activeTileIdx]

    // True vsync 0f -> 1f animation progress for the current hop or card displacement
    val hopProgressAnim = remember { Animatable(0f) }
    LaunchedEffect(pawnHopAnim?.seqId) {
        if (pawnHopAnim != null) {
            hopProgressAnim.snapTo(0f)
            hopProgressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = pawnHopAnim.durationMs.toInt().coerceAtLeast(100),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            hopProgressAnim.snapTo(0f)
        }
    }
    val hopT = if (pawnHopAnim != null) hopProgressAnim.value else 0f

    val infinite = rememberInfiniteTransition(label = "trail_fx")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val weatherPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "weather_phase"
    )

    // Smooth camera focus Y follows the interpolated hop Y instead of snapping tile-to-tile!
    val liveActiveNormY = if (pawnHopAnim != null && pawnHopAnim.playerId == activePlayer?.id) {
        val fromY = tiles.getOrNull(pawnHopAnim.fromTile.coerceIn(0, tiles.lastIndex))?.normY ?: activeTile.normY
        val toY = tiles.getOrNull(pawnHopAnim.toTile.coerceIn(0, tiles.lastIndex))?.normY ?: activeTile.normY
        fromY + (toY - fromY) * hopT
    } else {
        activeTile.normY
    }

    var isManualPanning by remember { mutableStateOf(false) }
    var manualOffsetYNorm by remember { mutableFloatStateOf(activeTile.normY) }
    var userZoom by remember { mutableFloatStateOf(1f) }

    // Re-center automatically when the active player changes or begins hopping
    LaunchedEffect(activePlayer?.id, hoppingPlayerId, pawnHopAnim?.seqId) {
        if (hoppingPlayerId != null || pawnHopAnim != null || !isManualPanning) {
            isManualPanning = false
        }
    }
    LaunchedEffect(liveActiveNormY) {
        if (!isManualPanning) {
            manualOffsetYNorm = liveActiveNormY
        }
    }

    val targetCameraNormY = if (isManualPanning) manualOffsetYNorm else liveActiveNormY
    val cameraNormY by animateFloatAsState(
        targetValue = targetCameraNormY,
        animationSpec = tween(
            durationMillis = if (pawnHopAnim != null) 80 else 520,
            easing = FastOutSlowInEasing
        ),
        label = "camera_follow_y"
    )
    val animatedZoom by animateFloatAsState(
        targetValue = userZoom,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "camera_zoom"
    )

    val density = LocalDensity.current
    val isPreview = LocalInspectionMode.current

    // Site-distinct atmospheric tint & road palette
    val siteTint = remember(site.id) {
        when (site.id) {
            "sunken_ruins" -> Color(0xFF147C88).copy(alpha = 0.28f)
            "volcanic_cavern" -> Color(0xFF9C2E0E).copy(alpha = 0.34f)
            "mystic_swamp" -> Color(0xFF4F2B82).copy(alpha = 0.30f)
            else -> Color.Transparent
        }
    }
    val roadBaseColor = remember(site.id) {
        when (site.id) {
            "sunken_ruins" -> Color(0xFF3E6366).copy(alpha = 0.86f)
            "volcanic_cavern" -> Color(0xFF4C332D).copy(alpha = 0.88f)
            "mystic_swamp" -> Color(0xFF433A5C).copy(alpha = 0.86f)
            else -> Color(0xFF6B5A3E).copy(alpha = 0.84f)
        }
    }
    val roadGlowColor = remember(site.id) {
        when (site.id) {
            "emerald_canopy" -> BrightGold
            else -> site.templeGlow
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(0.dp))
            .background(site.bgBottom)
            .pointerInput(tiles.size) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (abs(pan.y) > 1.5f || abs(zoom - 1f) > 0.01f) {
                        isManualPanning = true
                        val newZoom = (userZoom * zoom).coerceIn(0.85f, 1.45f)
                        userZoom = newZoom
                        val worldPxPerNormY = (size.height.toFloat() * newZoom).coerceAtLeast(1f)
                        manualOffsetYNorm = (manualOffsetYNorm - pan.y / worldPxPerNormY)
                            .coerceIn(0.45f, BoardGenerator.WORLD_HEIGHT - 0.45f)
                    }
                }
            }
    ) {
        val viewportW = constraints.maxWidth.toFloat()
        val viewportH = constraints.maxHeight.toFloat()
        val worldW = viewportW
        val worldH = viewportH * BoardGenerator.WORLD_HEIGHT
        val sliceH = worldH / 4f
        val sliceHDp = with(density) { sliceH.toDp() }
        val tileSizePx = (viewportW * 0.145f).coerceIn(with(density) { 46.dp.toPx() }, with(density) { 64.dp.toPx() })
        val tileSizeDp = with(density) { tileSizePx.toDp() }
        val pawnW = tileSizePx * 0.88f
        val pawnH = tileSizePx * 1.18f
        val pawnWDp = with(density) { pawnW.toDp() }
        val pawnHDp = with(density) { pawnH.toDp() }

        // Keep active tile slightly below center so upcoming road ahead is richly visible
        val desiredScreenY = viewportH * 0.60f
        val clampedCamY = cameraNormY.coerceIn(0.48f, BoardGenerator.WORLD_HEIGHT - 0.40f)
        val worldTranslateY = (desiredScreenY - clampedCamY * viewportH * animatedZoom)
            .coerceIn(viewportH - worldH * animatedZoom, 0f)

        // Precompute pixel positions for visible-range culling
        val visibleMinY = (-worldTranslateY / animatedZoom) - tileSizePx * 2.5f
        val visibleMaxY = ((viewportH - worldTranslateY) / animatedZoom) + tileSizePx * 2.5f

        // Group static pawns per tile (exclude currently hopping pawn so it smoothly interpolates separately)
        val staticPawnsByTile = remember(gameState.players, pawnTileOverrides, pawnHopAnim?.playerId) {
            gameState.players
                .filter { it.id != pawnHopAnim?.playerId }
                .groupBy { (pawnTileOverrides[it.id] ?: it.tileIndex).coerceIn(0, tiles.lastIndex) }
        }
        val trapsByTile = remember(gameState.traps) {
            gameState.traps.associateBy { it.tileIndex }
        }
        val obsByTile = remember(gameState.obstructions) {
            gameState.obstructions.associateBy { it.tileIndex }
        }
        val trailSet = remember(trailTiles) { trailTiles.toSet() }

        // World Container (translated + scaled uniformly)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { worldH.toDp() })
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    scaleX = animatedZoom
                    scaleY = animatedZoom
                    translationY = worldTranslateY
                }
        ) {
            // 1. 4 Stacked Seamless Painted Terrain Zone Slices (Zone 3 Temple top -> Zone 0 Camp bottom)
            for (sliceRow in 0..3) {
                val zoneIdx = 3 - sliceRow
                val res = canopyZoneSliceRes(zoneIdx)
                val previewPainter = if (isPreview) painterResource(res) else null
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, (sliceRow * sliceH).roundToInt()) }
                        .fillMaxWidth()
                        .height(sliceHDp + 2.dp)
                ) {
                    AsyncImage(
                        model = res,
                        contentDescription = null,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (siteTint.alpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(siteTint)
                        )
                    }
                    if (sliceRow > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(site.bgTop.copy(alpha = 0.25f), Color.Transparent)
                                    )
                                )
                        )
                    }
                }
            }

            // 2. Winding Carved Cobblestone & Glowing Guide Trail Ribbon connecting Tiles #0..#100
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path()
                tiles.forEachIndexed { idx, tile ->
                    val px = tile.normX * worldW
                    val py = tile.normY * viewportH
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = Color.Black.copy(alpha = 0.44f),
                    style = Stroke(width = tileSizePx * 0.62f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = roadBaseColor,
                    style = Stroke(width = tileSizePx * 0.46f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = roadGlowColor.copy(alpha = 0.36f + pulse * 0.16f),
                    style = Stroke(width = tileSizePx * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Highlighted golden breadcrumb trail for the active roll's path
                if (trailTiles.size >= 2) {
                    val trailPath = Path()
                    trailTiles.forEachIndexed { idx, tileIdx ->
                        val t = tiles.getOrNull(tileIdx.coerceIn(0, tiles.lastIndex)) ?: return@forEachIndexed
                        val px = t.normX * worldW
                        val py = t.normY * viewportH
                        if (idx == 0) trailPath.moveTo(px, py) else trailPath.lineTo(px, py)
                    }
                    drawPath(
                        path = trailPath,
                        color = BrightGold.copy(alpha = 0.65f),
                        style = Stroke(width = tileSizePx * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 3. Scenic Zone Divider Markers (placed neatly toward the open side margin so they don't cover tiles)
            val zoneLabels = listOf(
                0 to "BASE CAMP • OUTER CANOPY",
                26 to "ZONE II • RIVER GORGE & FALLS",
                51 to "ZONE III • ANCIENT MOSSY RUINS",
                76 to "ZONE IV • INNER TEMPLE ASCENT"
            )
            zoneLabels.forEach { (startTileIdx, label) ->
                val anchor = tiles.getOrNull(startTileIdx) ?: return@forEach
                val py = if (startTileIdx == 0) {
                    anchor.normY * viewportH + tileSizePx * 0.72f
                } else {
                    anchor.normY * viewportH - tileSizePx * 0.88f
                }
                if (py in visibleMinY..visibleMaxY) {
                    val bannerW = with(density) { 216.dp.toPx() }
                    val sideX = if (startTileIdx == 0) {
                        (worldW - bannerW) / 2f
                    } else if (anchor.normX > 0.5f) {
                        with(density) { 12.dp.toPx() }
                    } else {
                        (worldW - bannerW - with(density) { 12.dp.toPx() }).coerceAtLeast(12f)
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(sideX.roundToInt(), py.roundToInt()) }
                            .size(width = 216.dp, height = 22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MahoganyDark.copy(alpha = 0.86f))
                            .border(1.dp, roadGlowColor.copy(alpha = 0.70f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = roadGlowColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4. Visible Carved Stone Tile Medallions + Cinzel Numbers + Beacons + Trap/Log Overlays
            tiles.forEach { tile ->
                val cx = tile.normX * worldW
                val cy = tile.normY * viewportH
                if (cy < visibleMinY || cy > visibleMaxY) return@forEach

                val isTemple = tile.type == TileType.TEMPLE
                val isStart = tile.type == TileType.START
                val drawSizePx = when {
                    isTemple -> tileSizePx * 1.40f
                    isStart -> tileSizePx * 1.18f
                    else -> tileSizePx
                }
                val drawSizeDp = with(density) { drawSizePx.toDp() }
                val isActiveTile = tile.index == activeTileIdx && pawnHopAnim == null
                val isTargetBeacon = tile.index == targetBeaconTile
                val isOnTrail = tile.index in trailSet
                val hasTrap = trapsByTile.containsKey(tile.index)
                val hasObs = obsByTile.containsKey(tile.index)

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (cx - drawSizePx / 2f).roundToInt(),
                                (cy - drawSizePx / 2f).roundToInt()
                            )
                        }
                        .size(drawSizeDp)
                        .clickable(enabled = onTileClick != null) { onTileClick?.invoke(tile.index) },
                    contentAlignment = Alignment.Center
                ) {
                    // Pulsing selection halo on active tile, destination beacon, or Temple finish
                    if (isActiveTile || isTemple || isTargetBeacon || isOnTrail) {
                        val haloColor = when {
                            isTemple || isTargetBeacon -> BrightGold
                            isActiveTile -> EmeraldGlow
                            else -> BrightGold.copy(alpha = 0.45f)
                        }
                        val haloScale = when {
                            isTargetBeacon -> 1.24f + pulse * 0.22f
                            isTemple || isActiveTile -> 1.14f + pulse * 0.14f
                            else -> 1.04f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = haloScale
                                    scaleY = haloScale
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(haloColor.copy(alpha = 0.60f), Color.Transparent)
                                    )
                                )
                        )
                    }

                    // Destination beacon dashed/crisp gold ring
                    if (isTargetBeacon) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = BrightGold.copy(alpha = 0.72f + pulse * 0.28f),
                                radius = size.minDimension * (0.48f + pulse * 0.08f),
                                style = Stroke(width = 3.5f)
                            )
                        }
                    }

                    val tileRes = tileMedallionRes(tile.type)
                    Image(
                        painter = painterResource(tileRes),
                        contentDescription = "Tile ${tile.index}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    val labelText = when {
                        isStart -> "GO"
                        isTemple -> "100"
                        else -> "${tile.index}"
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (-2).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.66f))
                            .border(0.75.dp, BrightGold.copy(alpha = 0.76f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = if (isTemple) 11.sp else 9.sp,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (hasTrap) {
                        Image(
                            painter = painterResource(R.drawable.badge_trap_rune),
                            contentDescription = "Trap on tile ${tile.index}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(drawSizeDp * 0.72f)
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-6).dp)
                                .graphicsLayer {
                                    alpha = 0.78f + pulse * 0.22f
                                    scaleX = 0.96f + pulse * 0.1f
                                    scaleY = 0.96f + pulse * 0.1f
                                }
                        )
                    }

                    if (hasObs) {
                        Image(
                            painter = painterResource(R.drawable.badge_fallen_log),
                            contentDescription = "Obstruction on tile ${tile.index}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(drawSizeDp * 0.78f)
                                .align(Alignment.Center)
                        )
                    }
                }
            }

            // 5A. Static Pawns (resting on their tiles)
            staticPawnsByTile.forEach { (tileIdx, occupants) ->
                val tile = tiles.getOrNull(tileIdx) ?: return@forEach
                val cx = tile.normX * worldW
                val cy = tile.normY * viewportH
                if (cy < visibleMinY || cy > visibleMaxY) return@forEach

                val count = occupants.size
                occupants.forEachIndexed { idx, player ->
                    val fanSpread = if (count == 1) 0f else (idx - (count - 1) / 2f) * (tileSizePx * 0.44f)
                    val isActive = player.id == activePlayer?.id && !player.isEliminated
                    val idleBobPx = if (isActive) pulse * 5f else 0f
                    val shadowScale = (1f - (idleBobPx / (tileSizePx * 1.4f))).coerceIn(0.6f, 1f)
                    val pawnX = cx + fanSpread
                    val pawnFootY = cy - tileSizePx * 0.08f
                    val pawnAlpha = if (player.isEliminated) 0.42f else 1f

                    // Elliptical Ground Shadow
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pawnX - pawnW * 0.42f).roundToInt(),
                                    (pawnFootY - pawnW * 0.16f).roundToInt()
                                )
                            }
                            .size(width = pawnWDp * 0.84f, height = pawnWDp * 0.30f)
                            .alpha(pawnAlpha)
                    ) {
                        drawOval(
                            color = Color.Black.copy(alpha = 0.48f * shadowScale),
                            topLeft = Offset(size.width * (1f - shadowScale) * 0.5f, size.height * (1f - shadowScale) * 0.5f),
                            size = Size(size.width * shadowScale, size.height * shadowScale)
                        )
                    }

                    // Active Spotlight Ring
                    if (isActive) {
                        Canvas(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (pawnX - pawnW * 0.5f).roundToInt(),
                                        (pawnFootY - pawnW * 0.22f).roundToInt()
                                    )
                                }
                                .size(width = pawnWDp, height = pawnWDp * 0.36f)
                        ) {
                            drawOval(
                                color = BrightGold.copy(alpha = 0.65f + pulse * 0.35f),
                                style = Stroke(width = 3.2f)
                            )
                        }
                    }

                    // Tabletop Figurine PNG
                    val pawnRes = explorerPawnRes(player.explorer)
                    val bobScale = if (isActive) 1.03f + pulse * 0.045f else 1f
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pawnX - pawnW / 2f).roundToInt(),
                                    (pawnFootY - pawnH - idleBobPx).roundToInt()
                                )
                            }
                            .size(width = pawnWDp, height = pawnHDp)
                            .alpha(pawnAlpha)
                            .graphicsLayer {
                                scaleX = bobScale
                                scaleY = bobScale
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Image(
                            painter = painterResource(pawnRes),
                            contentDescription = "${player.name} pawn on tile $tileIdx",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (player.isEliminated) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xCC5A0F0F))
                                    .border(1.dp, RubyHazard, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text("OUT", fontSize = 7.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                        } else if (player.hasStatus(StatusType.SHIELDED) || player.hasStatus(StatusType.POISONED)) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(if (player.hasStatus(StatusType.POISONED)) RubyHazard else EmeraldGlow)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                    }

                    // Active Player Compact Floating Nameplate
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (pawnX - with(density) { 28.dp.toPx() }).roundToInt(),
                                        (pawnFootY - pawnH - idleBobPx - with(density) { 18.dp.toPx() }).roundToInt()
                                    )
                                }
                                .size(width = 56.dp, height = 16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MahoganyDark.copy(alpha = 0.90f))
                                .border(1.dp, player.explorer.accentColor, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = player.name,
                                fontSize = 8.sp,
                                color = BrightGold,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 5B. Actively Hopping / Swooshing Pawn (True 60/120fps parabolic interpolation!)
            if (pawnHopAnim != null) {
                val mover = gameState.players.firstOrNull { it.id == pawnHopAnim.playerId }
                val fromT = tiles.getOrNull(pawnHopAnim.fromTile.coerceIn(0, tiles.lastIndex))
                val toT = tiles.getOrNull(pawnHopAnim.toTile.coerceIn(0, tiles.lastIndex))
                if (mover != null && fromT != null && toT != null) {
                    val x0 = fromT.normX * worldW
                    val y0 = fromT.normY * viewportH
                    val x1 = toT.normX * worldW
                    val y1 = toT.normY * viewportH

                    val pawnX = x0 + (x1 - x0) * hopT
                    val groundY = y0 + (y1 - y0) * hopT
                    val arcHeight = if (pawnHopAnim.isTeleport) tileSizePx * 1.18f else tileSizePx * 0.72f
                    val arcFactor = sin(hopT * PI.toFloat())
                    val liftPx = arcFactor * arcHeight
                    val pawnFootY = groundY - tileSizePx * 0.08f
                    val shadowScale = (1f - arcFactor * 0.52f).coerceIn(0.42f, 1f)

                    // Natural squash-and-stretch on takeoff & landing + directional lean
                    val squash = when {
                        hopT < 0.14f -> 0.10f * (1f - hopT / 0.14f)
                        hopT > 0.86f -> 0.12f * ((hopT - 0.86f) / 0.14f)
                        else -> 0f
                    }
                    val stretch = arcFactor * 0.08f
                    val dir = sign(x1 - x0)
                    val tiltDeg = if (pawnHopAnim.isTeleport) (hopT - 0.5f) * 20f else dir * (0.5f - hopT) * 18f

                    // Expanding dust/gold puff ring as pawn lands (t > 0.72)
                    if (hopT > 0.72f) {
                        val puffT = ((hopT - 0.72f) / 0.28f).coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (x1 - tileSizePx * 0.55f).roundToInt(),
                                        (y1 - tileSizePx * 0.28f).roundToInt()
                                    )
                                }
                                .size(width = tileSizeDp * 1.1f, height = tileSizeDp * 0.42f)
                        ) {
                            drawOval(
                                color = (if (pawnHopAnim.isTeleport) EmeraldGlow else BrightGold).copy(alpha = (1f - puffT) * 0.65f),
                                topLeft = Offset(size.width * (0.5f - 0.25f - puffT * 0.25f), size.height * (0.5f - 0.25f - puffT * 0.25f)),
                                size = Size(size.width * (0.5f + puffT * 0.5f), size.height * (0.5f + puffT * 0.5f)),
                                style = Stroke(width = 3.5f * (1f - puffT) + 1f)
                            )
                        }
                    }

                    // Moving Ground Shadow
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pawnX - pawnW * 0.44f).roundToInt(),
                                    (pawnFootY - pawnW * 0.16f).roundToInt()
                                )
                            }
                            .size(width = pawnWDp * 0.88f, height = pawnWDp * 0.30f)
                    ) {
                        drawOval(
                            color = Color.Black.copy(alpha = 0.52f * shadowScale),
                            topLeft = Offset(size.width * (1f - shadowScale) * 0.5f, size.height * (1f - shadowScale) * 0.5f),
                            size = Size(size.width * shadowScale, size.height * shadowScale)
                        )
                    }

                    // Moving Spotlight Ring
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pawnX - pawnW * 0.5f).roundToInt(),
                                    (pawnFootY - pawnW * 0.22f).roundToInt()
                                )
                            }
                            .size(width = pawnWDp, height = pawnWDp * 0.36f)
                    ) {
                        drawOval(
                            color = BrightGold.copy(alpha = 0.88f),
                            style = Stroke(width = 3.4f)
                        )
                    }

                    val pawnRes = explorerPawnRes(mover.explorer)
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pawnX - pawnW / 2f).roundToInt(),
                                    (pawnFootY - pawnH - liftPx).roundToInt()
                                )
                            }
                            .size(width = pawnWDp, height = pawnHDp)
                            .graphicsLayer {
                                scaleX = 1.05f + squash - stretch * 0.4f
                                scaleY = 1.05f - squash + stretch
                                rotationZ = tiltDeg
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Image(
                            painter = painterResource(pawnRes),
                            contentDescription = "${mover.name} moving",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // 6. World-Space Floating Popups (+100G, -1 ♥, COMBO!, TRAP!, RE-ROLLED!)
            gameState.floatingPopups.forEachIndexed { idx, popup ->
                val anchorTile = tiles.getOrNull(popup.tileIndex.coerceIn(0, tiles.lastIndex)) ?: return@forEachIndexed
                val px = anchorTile.normX * worldW
                val py = anchorTile.normY * viewportH - tileSizePx * 1.15f - idx * 32f
                FloatingWorldPopup(
                    popup = popup,
                    modifier = Modifier.offset {
                        IntOffset((px - with(density) { 58.dp.toPx() }).roundToInt(), py.roundToInt())
                    }
                )
            }
        }

        // 7. Subtle Drifting Biome Particles over the Live Board
        BiomeAmbientParticles(
            site = site,
            count = 14,
            modifier = Modifier.fillMaxSize()
        )

        // 8. Live Screen-Space Weather Layer (Monsoon rain streaks, Sunlit god-rays, Eclipse vignette)
        LiveWeatherOverlay(
            weather = gameState.weather,
            phase = weatherPhase,
            modifier = Modifier.fillMaxSize()
        )

        // 9. Compact Vertical Race Progress Minimap Rail (shows all alive/eliminated positions from #0 to #100)
        RaceProgressRail(
            players = gameState.players,
            activePlayerId = activePlayer?.id,
            pawnTileOverrides = pawnTileOverrides,
            accentColor = roadGlowColor,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp, top = 74.dp, bottom = 58.dp)
        )

        // 10. Re-Center Camera FAB Pill when user manually scrolls/zooms away
        AnimatedVisibility(
            visible = isManualPanning,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .shadow(6.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(MahoganyDark.copy(alpha = 0.94f))
                    .border(1.5.dp, BrightGold, RoundedCornerShape(20.dp))
                    .clickable {
                        isManualPanning = false
                        userZoom = 1f
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("recenter_board_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.cd_zoom_reset),
                    tint = BrightGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "RE-CENTER",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RaceProgressRail(
    players: List<com.example.domain.model.PlayerState>,
    activePlayerId: Int?,
    pawnTileOverrides: Map<Int, Int>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (players.isEmpty()) return
    Box(
        modifier = modifier
            .size(width = 18.dp, height = 186.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(MahoganyDark.copy(alpha = 0.72f))
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val topY = 4f
            val botY = size.height - 4f
            val span = (botY - topY).coerceAtLeast(1f)

            // Vertical track line
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = Offset(cx, topY),
                end = Offset(cx, botY),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            // Zone divider ticks (#25, #50, #75)
            listOf(0.25f, 0.50f, 0.75f).forEach { frac ->
                val y = botY - frac * span
                drawLine(
                    color = accentColor.copy(alpha = 0.5f),
                    start = Offset(cx - 4f, y),
                    end = Offset(cx + 4f, y),
                    strokeWidth = 1.5f
                )
            }
            // Temple summit star dot (#100)
            drawCircle(
                color = BrightGold,
                radius = 5.5f,
                center = Offset(cx, topY)
            )
            // Base Camp dot (#0)
            drawCircle(
                color = Color(0xFFB5A48A),
                radius = 3.5f,
                center = Offset(cx, botY)
            )
            // Player markers (non-active first, active drawn last on top with glow ring)
            val ordered = players.sortedBy { if (it.id == activePlayerId) 1 else 0 }
            ordered.forEach { p ->
                val tileIdx = (pawnTileOverrides[p.id] ?: p.tileIndex).coerceIn(0, BoardGenerator.TOTAL_TILES)
                val frac = tileIdx.toFloat() / BoardGenerator.TOTAL_TILES.toFloat()
                val y = botY - frac * span
                val isActive = p.id == activePlayerId && !p.isEliminated
                val dotColor = if (p.isEliminated) Color(0x88D93B3B) else p.explorer.accentColor
                if (isActive) {
                    drawCircle(
                        color = BrightGold,
                        radius = 7.5f,
                        center = Offset(cx, y)
                    )
                }
                drawCircle(
                    color = dotColor,
                    radius = if (isActive) 5.5f else 4.2f,
                    center = Offset(cx, y)
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.75f),
                    radius = if (isActive) 5.5f else 4.2f,
                    center = Offset(cx, y),
                    style = Stroke(width = 1f)
                )
            }
        }
    }
}

@Composable
private fun FloatingWorldPopup(
    popup: FloatingPopup,
    modifier: Modifier = Modifier
) {
    val anim = remember(popup.id) { Animatable(0f) }
    LaunchedEffect(popup.id) {
        anim.animateTo(1f, animationSpec = tween(1650, easing = FastOutSlowInEasing))
    }
    val t = anim.value
    val accent = Color(popup.colorHex)
    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = -t * 82f
                alpha = (1f - t * t).coerceIn(0f, 1f)
                scaleX = if (t < 0.18f) 0.7f + (t / 0.18f) * 0.45f else 1.15f - t * 0.15f
                scaleY = scaleX
            }
            .size(width = 116.dp, height = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.78f))
                .border(1.2.dp, accent, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = popup.text,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveWeatherOverlay(
    weather: GlobalWeather,
    phase: Float,
    modifier: Modifier = Modifier
) {
    val rainSeeds = remember {
        val rng = Random(404)
        List(36) { floatArrayOf(rng.nextFloat(), rng.nextFloat(), rng.nextFloat() * 0.6f + 0.7f) }
    }
    when (weather) {
        GlobalWeather.MONSOON -> {
            Canvas(modifier = modifier) {
                val w = size.width
                val h = size.height
                drawRect(color = Color(0xFF0E2938).copy(alpha = 0.20f))
                rainSeeds.forEach { s ->
                    val y = ((s[1] + phase * s[2] * 1.4f) % 1f) * h
                    val x = ((s[0] - phase * 0.22f + 1f) % 1f) * w
                    drawLine(
                        color = Color(0xFFB3E5FC).copy(alpha = 0.36f),
                        start = Offset(x, y),
                        end = Offset(x - 14f, y + 34f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        GlobalWeather.SUNLIT -> {
            Canvas(modifier = modifier) {
                val w = size.width
                val h = size.height
                val drift = sin(phase * 6.283f) * w * 0.04f
                for (i in 0..2) {
                    val startX = w * (0.18f + i * 0.28f) + drift
                    drawPath(
                        path = Path().apply {
                            moveTo(startX, 0f)
                            lineTo(startX + w * 0.14f, 0f)
                            lineTo(startX - w * 0.16f, h)
                            lineTo(startX - w * 0.30f, h)
                            close()
                        },
                        color = BrightGold.copy(alpha = 0.09f)
                    )
                }
            }
        }
        GlobalWeather.ECLIPSE -> {
            Canvas(modifier = modifier) {
                val pulseAlpha = 0.24f + ((sin(phase * 6.283f) + 1f) * 0.5f) * 0.16f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xFF7B1014).copy(alpha = pulseAlpha)),
                        radius = size.maxDimension * 0.72f
                    )
                )
            }
        }
        GlobalWeather.CLEAR -> Unit
    }
}

/**
 * Compatibility alias if any caller still references the previous composable name.
 */
@Composable
fun SpiralBoardCanvas(
    gameState: GameState,
    site: ExpeditionSite,
    hoppingPlayerId: Int?,
    hopBounceFraction: Float,
    modifier: Modifier = Modifier
) {
    VerticalTrailBoard(
        gameState = gameState,
        site = site,
        hoppingPlayerId = hoppingPlayerId,
        hopBounceFraction = hopBounceFraction,
        modifier = modifier
    )
}
