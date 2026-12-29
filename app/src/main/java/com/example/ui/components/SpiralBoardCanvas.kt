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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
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
import com.example.domain.model.ExplorerType
import com.example.domain.model.FloatingPopup
import com.example.domain.model.GameState
import com.example.domain.model.GlobalWeather
import com.example.domain.model.HopTrailStyle
import com.example.domain.model.StatusType
import com.example.domain.model.TileType
import com.example.engine.BoardGenerator
import com.example.ui.PawnHopAnim
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.RubyHazard
import com.example.ui.theme.SapphireWild
import com.example.ui.theme.playerIdentityColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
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
    hopTrailStyle: HopTrailStyle = HopTrailStyle.CLASSIC,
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

    val boardWorldHeight = remember(gameState.goalTile) {
        BoardGenerator.worldHeightForGoal(gameState.goalTile)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(0.dp))
            .background(site.bgBottom)
            .pointerInput(tiles.size, boardWorldHeight) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (abs(pan.y) > 1.5f || abs(zoom - 1f) > 0.01f) {
                        isManualPanning = true
                        val newZoom = (userZoom * zoom).coerceIn(0.85f, 1.45f)
                        userZoom = newZoom
                        val worldPxPerNormY = (size.height.toFloat() * newZoom).coerceAtLeast(1f)
                        manualOffsetYNorm = (manualOffsetYNorm - pan.y / worldPxPerNormY)
                            .coerceIn(0.45f, boardWorldHeight - 0.45f)
                    }
                }
            }
    ) {
        val viewportW = constraints.maxWidth.toFloat()
        val viewportH = constraints.maxHeight.toFloat()
        val worldW = viewportW
        val worldH = viewportH * boardWorldHeight
        val tileSizePx = (viewportW * 0.172f).coerceIn(with(density) { 54.dp.toPx() }, with(density) { 74.dp.toPx() })
        val tileSizeDp = with(density) { tileSizePx.toDp() }
        val pawnW = tileSizePx * 0.80f
        val pawnH = tileSizePx * 1.10f
        val pawnWDp = with(density) { pawnW.toDp() }
        val pawnHDp = with(density) { pawnH.toDp() }

        // Keep active tile slightly below center so upcoming road ahead is richly visible
        val desiredScreenY = viewportH * 0.60f
        val clampedCamY = cameraNormY.coerceIn(0.48f, boardWorldHeight - 0.40f)
        val worldTranslateY = (desiredScreenY - clampedCamY * viewportH * animatedZoom)
            .coerceIn(viewportH - worldH * animatedZoom, 0f)

        // Precompute pixel positions for visible-range culling
        val visibleMinY = (-worldTranslateY / animatedZoom) - tileSizePx * 3.0f
        val visibleMaxY = ((viewportH - worldTranslateY) / animatedZoom) + tileSizePx * 3.0f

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

        // 6 slices for 50-tile Sprint, 12 slices for 100-tile Full Expedition
        val sliceCount = if (gameState.goalTile <= BoardGenerator.SPRINT_TILES) 6 else 12
        val sliceH = worldH / sliceCount
        val overlapPx = (sliceH * 0.16f).coerceAtLeast(with(density) { 80.dp.toPx() })
        val topBleedPx = with(density) { 40.dp.toPx() }
        val botBleedPx = with(density) { 40.dp.toPx() }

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
            // 1. 12 Unique Upright Painted Terrain Panels (Zero duplicates, zero inversion, feathered crossfade seams!)
            for (sliceRow in 0 until sliceCount) {
                val baseTop = sliceRow * sliceH
                val panelTop = if (sliceRow == 0) baseTop - topBleedPx else baseTop - overlapPx * 0.55f
                val panelBot = if (sliceRow == sliceCount - 1) baseTop + sliceH + botBleedPx else baseTop + sliceH + overlapPx * 0.55f
                if (panelBot < visibleMinY - sliceH * 0.2f || panelTop > visibleMaxY + sliceH * 0.2f) continue

                val panelH = (panelBot - panelTop).coerceAtLeast(1f)
                val panelHDp = with(density) { panelH.toDp() }
                val res = canopyTrailSegmentRes(sliceRow)
                val topFeatherFrac = if (sliceRow == 0) 0f else (overlapPx / panelH).coerceIn(0f, 0.24f)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, panelTop.roundToInt()) }
                        .fillMaxWidth()
                        .height(panelHDp)
                        .graphicsLayer {
                            // Offscreen compositing enables clean DstIn alpha-gradient feathering over the panel above
                            if (sliceRow > 0) compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            if (topFeatherFrac > 0f) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        topFeatherFrac to Color.Black,
                                        1f to Color.Black
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        }
                ) {
                    Image(
                        painter = painterResource(res),
                        contentDescription = null,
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
                }
            }

            // 1b. Lightweight Procedural Biome Landmarks & Atmosphere (Volcano fissures/embers, Ruins ripples/arches, Swamp spore fog)
            if (site.id != "emerald_canopy") {
                BiomeWorldOverlay(
                    siteId = site.id,
                    pulse = pulse,
                    phase = weatherPhase,
                    visibleMinY = visibleMinY,
                    visibleMaxY = visibleMaxY,
                    worldW = worldW,
                    sliceH = sliceH,
                    sliceCount = sliceCount,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. Subtle Winding Dirt Path & Glowing Golden Stepping Pebbles connecting Tiles #0..#100
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path()
                tiles.forEachIndexed { idx, tile ->
                    val px = tile.normX * worldW
                    val py = tile.normY * viewportH
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = Color.Black.copy(alpha = 0.42f),
                    style = Stroke(width = tileSizePx * 0.56f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = roadBaseColor.copy(alpha = 0.72f),
                    style = Stroke(width = tileSizePx * 0.36f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Glowing golden trail pebbles between adjacent tiles for unmistakable S-curve flow
                for (i in 0 until tiles.lastIndex) {
                    val a = tiles[i]
                    val b = tiles[i + 1]
                    val ay = a.normY * viewportH
                    val by = b.normY * viewportH
                    if (maxOf(ay, by) < visibleMinY || minOf(ay, by) > visibleMaxY) continue
                    val ax = a.normX * worldW
                    val bx = b.normX * worldW
                    for (step in listOf(0.36f, 0.50f, 0.64f)) {
                        val px = ax + (bx - ax) * step
                        val py = ay + (by - ay) * step
                        val r = if (step == 0.50f) 4.4f else 2.8f
                        drawCircle(
                            color = roadGlowColor.copy(alpha = 0.30f + pulse * 0.16f),
                            radius = r * 2.1f,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = BrightGold.copy(alpha = 0.78f + pulse * 0.20f),
                            radius = r,
                            center = Offset(px, py)
                        )
                    }
                }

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
                        color = BrightGold.copy(alpha = 0.78f),
                        style = Stroke(width = tileSizePx * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 3. Scenic Zone Divider Markers (Sprint vs Full)
            val zoneLabels = if (gameState.goalTile <= BoardGenerator.SPRINT_TILES) {
                listOf(
                    0 to "BASE CAMP • SPRINT 50",
                    26 to "INNER TEMPLE ASCENT"
                )
            } else {
                listOf(
                    0 to "BASE CAMP • OUTER CANOPY",
                    26 to "ZONE II • RIVER GORGE & FALLS",
                    51 to "ZONE III • ANCIENT MOSSY RUINS",
                    76 to "ZONE IV • INNER TEMPLE ASCENT"
                )
            }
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

            // 3b. Milestone Landmark Gates (#25 Rope Bridge, #50 Mossy Arch, #75 Obsidian Guardian)
            gameState.matchLength.gateTiles.forEach { gateTile ->
                val anchor = tiles.getOrNull(gateTile) ?: return@forEach
                val gx = anchor.normX * worldW
                val gy = anchor.normY * viewportH - tileSizePx * 0.62f
                if (gy in visibleMinY..visibleMaxY) {
                    val isClaimed = gateTile in gameState.claimedGates
                    val gateRes = when (gateTile) {
                        25 -> R.drawable.img_gate_bridge
                        50 -> R.drawable.img_gate_arch
                        else -> R.drawable.img_gate_obsidian
                    }
                    val gateW = tileSizePx * 1.48f
                    val gateH = tileSizePx * 1.08f
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (gx - gateW / 2f).roundToInt(),
                                    (gy - gateH * 0.42f).roundToInt()
                                )
                            }
                            .size(width = with(density) { gateW.toDp() }, height = with(density) { gateH.toDp() })
                            .alpha(if (isClaimed) 0.72f else 1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isClaimed) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val s = 1.04f + pulse * 0.08f
                                        scaleX = s; scaleY = s
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(BrightGold.copy(alpha = 0.36f), Color.Transparent)
                                        )
                                    )
                            )
                        }
                        if (isPreview) {
                            Image(
                                painter = painterResource(gateRes),
                                contentDescription = "Milestone Gate $gateTile",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = gateRes,
                                contentDescription = "Milestone Gate $gateTile",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-6).dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MahoganyDark.copy(alpha = 0.90f))
                                .border(1.dp, if (isClaimed) EmeraldGlow else BrightGold, RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (isClaimed) "CAMP #$gateTile ✓" else "CAMP #$gateTile +60G",
                                fontSize = 7.5.sp,
                                color = if (isClaimed) EmeraldGlow else BrightGold,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            val mapmakerSonarSet = remember(activePlayer?.id, activePlayer?.explorer, activePlayer?.tileIndex, activePlayer?.isEliminated, gameState.goalTile) {
                if (activePlayer != null && activePlayer.explorer == ExplorerType.MAPMAKER && !activePlayer.isEliminated) {
                    (1..3).map { activePlayer.tileIndex + it }.filter { it in 1..gameState.goalTile }.toSet()
                } else {
                    emptySet()
                }
            }

            // 4. Visible Large Carved Mystery Stone Slabs (Hidden until landed on!) + Flip Reveal + Beacons
            tiles.forEach { tile ->
                val cx = tile.normX * worldW
                val cy = tile.normY * viewportH
                if (cy < visibleMinY || cy > visibleMaxY) return@forEach

                val isTemple = tile.type == TileType.TEMPLE
                val isStart = tile.type == TileType.START
                val isCamp = tile.type == TileType.CAMP
                val isMapmakerSonar = tile.index in mapmakerSonarSet
                val isRevealed = isStart || isTemple || isCamp || gameState.isTileRevealed(tile.index)
                val drawSizePx = when {
                    isTemple -> tileSizePx * 1.38f
                    isStart -> tileSizePx * 1.16f
                    else -> tileSizePx * 1.06f
                }
                val drawSizeDp = with(density) { drawSizePx.toDp() }
                val isActiveTile = tile.index == activeTileIdx && pawnHopAnim == null
                val isTargetBeacon = tile.index == targetBeaconTile
                val isOnTrail = tile.index in trailSet
                val hasTrap = trapsByTile.containsKey(tile.index)
                val hasObs = obsByTile.containsKey(tile.index)

                // Smooth 3D horizontal flip animation when a mystery stone slab is uncovered
                val revealFlip = remember(tile.index) { Animatable(if (isRevealed) 0f else 180f) }
                LaunchedEffect(isRevealed) {
                    if (isRevealed && revealFlip.value > 0f) {
                        revealFlip.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                        )
                    } else if (!isRevealed) {
                        revealFlip.snapTo(180f)
                    }
                }
                val showRevealedFace = isRevealed && revealFlip.value < 90f
                val revealGlowColor = when (tile.type) {
                    TileType.RED -> RubyHazard
                    TileType.GREEN -> EmeraldGlow
                    TileType.BLUE -> SapphireWild
                    else -> BrightGold
                }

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
                    // Soft 2.5D dark contact shadow beneath every slab so it sits embedded on the jungle floor
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(y = 5.dp)
                    ) {
                        if (isMapmakerSonar) {
                            val sonarColor = Color(0xFF4BE3C1)
                            val outerR = size.minDimension * (0.50f + pulse * 0.14f)
                            drawCircle(
                                color = sonarColor.copy(alpha = (0.55f - pulse * 0.35f).coerceAtLeast(0.12f)),
                                radius = outerR,
                                center = Offset(center.x, center.y - 5.dp.toPx()),
                                style = Stroke(width = 2.2.dp.toPx())
                            )
                            drawCircle(
                                color = sonarColor.copy(alpha = 0.24f),
                                radius = size.minDimension * 0.44f,
                                center = Offset(center.x, center.y - 5.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                        drawOval(
                            color = Color.Black.copy(alpha = 0.48f),
                            topLeft = Offset(size.width * 0.04f, size.height * 0.16f),
                            size = Size(size.width * 0.92f, size.height * 0.78f)
                        )
                    }

                    // Pulsing selection halo on active tile, destination beacon, revealed color rim, or Temple finish
                    if (isActiveTile || isTemple || isTargetBeacon || isOnTrail || (showRevealedFace && !isStart)) {
                        val haloColor = when {
                            isTemple || isTargetBeacon -> BrightGold
                            isActiveTile -> EmeraldGlow
                            showRevealedFace -> revealGlowColor.copy(alpha = 0.65f)
                            else -> BrightGold.copy(alpha = 0.42f)
                        }
                        val haloScale = when {
                            isTargetBeacon -> 1.24f + pulse * 0.22f
                            isTemple || isActiveTile -> 1.15f + pulse * 0.12f
                            else -> 1.04f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = haloScale
                                    scaleY = haloScale * 0.88f
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(haloColor.copy(alpha = 0.56f), Color.Transparent)
                                    )
                                )
                        )
                    }

                    // Destination beacon gold ring
                    if (isTargetBeacon) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawOval(
                                color = BrightGold.copy(alpha = 0.76f + pulse * 0.24f),
                                topLeft = Offset(size.width * 0.02f, size.height * 0.08f),
                                size = Size(size.width * 0.96f, size.height * 0.84f),
                                style = Stroke(width = 3.5f)
                            )
                        }
                    }

                    val tileRes = if (showRevealedFace) tileMedallionRes(tile.type) else mysteryStoneTileRes(tile.index)
                    val visualRotY = if (showRevealedFace) revealFlip.value else (180f - revealFlip.value)
                    Image(
                        painter = painterResource(tileRes),
                        contentDescription = if (showRevealedFace) "Tile ${tile.index}" else "Unexplored Tile ${tile.index}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleY = 0.88f
                                rotationY = visualRotY
                                cameraDistance = 12f * density.density
                            }
                    )

                    val labelText = when {
                        isStart -> "GO"
                        isTemple -> "${gameState.goalTile}"
                        else -> "${tile.index}"
                    }
                    val badgeBorder = if (showRevealedFace && !isStart && !isTemple) revealGlowColor else BrightGold.copy(alpha = 0.76f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (-1).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.74f))
                            .border(0.9.dp, badgeBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 0.dp)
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
                                .size(drawSizeDp * 0.62f)
                                .align(Alignment.TopEnd)
                                .offset(x = 5.dp, y = (-5).dp)
                                .graphicsLayer {
                                    alpha = 0.82f + pulse * 0.18f
                                    scaleX = 0.96f + pulse * 0.08f
                                    scaleY = 0.96f + pulse * 0.08f
                                }
                        )
                    }

                    if (hasObs) {
                        Image(
                            painter = painterResource(R.drawable.badge_fallen_log),
                            contentDescription = "Obstruction on tile ${tile.index}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(drawSizeDp * 0.72f)
                                .align(Alignment.Center)
                        )
                    }
                }
            }

            // 5A. Static Pawns with 4-Layer High-Visibility System (Shadow + Glowing Pedestal + Cluster Fan-Out + ▼ P1–P6 Chevron)
            staticPawnsByTile.forEach { (tileIdx, occupants) ->
                val tile = tiles.getOrNull(tileIdx) ?: return@forEach
                val cx = tile.normX * worldW
                val cy = tile.normY * viewportH
                if (cy < visibleMinY || cy > visibleMaxY) return@forEach

                val count = occupants.size
                // Compute smart cluster fan-out offsets (triangle/hexagon) and sort back-to-front by Y!
                val positioned = occupants.mapIndexed { idx, player ->
                    val (ox, oy) = when (count) {
                        1 -> 0f to 0f
                        2 -> {
                            val dir = if (idx == 0) -1f else 1f
                            (dir * tileSizePx * 0.28f) to (if (idx == 0) -tileSizePx * 0.06f else tileSizePx * 0.06f)
                        }
                        else -> {
                            val angle = -PI / 2.0 + (idx.toDouble() / count.toDouble()) * (2.0 * PI)
                            val radius = tileSizePx * 0.34f
                            (cos(angle).toFloat() * radius) to (sin(angle).toFloat() * radius * 0.62f)
                        }
                    }
                    Triple(player, cx + ox, cy + oy)
                }.sortedWith(compareBy({ it.third }, { if (it.first.id == activePlayer?.id) 1 else 0 }))

                positioned.forEach { (player, pawnX, baseY) ->
                    val isActive = player.id == activePlayer?.id && !player.isEliminated
                    val identityColor = playerIdentityColor(player.id)
                    val idleBobPx = if (isActive) pulse * 5f else 0f
                    val shadowScale = (1f - (idleBobPx / (tileSizePx * 1.4f))).coerceIn(0.6f, 1f)
                    val pawnFootY = baseY - tileSizePx * 0.06f
                    val pawnAlpha = if (player.isEliminated) 0.42f else 1f

                    // Layer 1 & 2: Elliptical Ground Shadow + Glowing Player-Colored Pedestal Ring
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pawnX - pawnW * 0.56f).roundToInt(),
                                    (pawnFootY - pawnW * 0.26f).roundToInt()
                                )
                            }
                            .size(width = pawnWDp * 1.12f, height = pawnWDp * 0.44f)
                            .alpha(pawnAlpha)
                    ) {
                        // Soft radial identity aura under base
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(identityColor.copy(alpha = if (isActive) 0.62f + pulse * 0.24f else 0.36f), Color.Transparent)
                            )
                        )
                        // Ground contact shadow
                        drawOval(
                            color = Color.Black.copy(alpha = 0.56f * shadowScale),
                            topLeft = Offset(size.width * 0.14f, size.height * 0.22f),
                            size = Size(size.width * 0.72f, size.height * 0.56f)
                        )
                        // Crisp glowing pedestal ring (2.5dp+)
                        drawOval(
                            color = identityColor.copy(alpha = if (isActive) 0.96f else 0.80f),
                            topLeft = Offset(size.width * 0.10f, size.height * 0.18f),
                            size = Size(size.width * 0.80f, size.height * 0.62f),
                            style = Stroke(width = if (isActive) 6.5f else 4.5f)
                        )
                    }

                    // Layer 3: Sculpted Explorer Figurine PNG
                    val pawnRes = explorerPawnRes(player.explorer)
                    val bobScale = if (isActive) 1.05f + pulse * 0.05f else 1f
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

                    // Layer 4: Floating Color-Coded ▼ P1–P6 Chevron Pointer + Bounty Crown if leader!
                    if (!player.isEliminated) {
                        val pointerBob = if (isActive) pulse * 7f else pulse * 2.5f
                        val labelTag = "P${player.id + 1}"
                        val pillW = if (isActive) 34.dp else 28.dp
                        val pillWpx = with(density) { pillW.toPx() }
                        val pointerTopY = pawnFootY - pawnH - idleBobPx - with(density) { (if (isActive) 26.dp else 21.dp).toPx() } - pointerBob
                        ColumnPointerTag(
                            label = labelTag,
                            color = identityColor,
                            isActive = isActive,
                            modifier = Modifier.offset {
                                IntOffset(
                                    (pawnX - pillWpx / 2f).roundToInt(),
                                    pointerTopY.roundToInt()
                                )
                            }
                        )
                        if (gameState.bountyPlayerId == player.id) {
                            val crownW = with(density) { 42.dp.toPx() }
                            val crownTopY = pointerTopY - with(density) { 30.dp.toPx() } - pulse * 4f
                            androidx.compose.foundation.layout.Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.offset {
                                    IntOffset(
                                        (pawnX - crownW / 2f).roundToInt(),
                                        crownTopY.roundToInt()
                                    )
                                }
                            ) {
                                if (isPreview) {
                                    Image(
                                        painter = painterResource(R.drawable.img_bounty_crown),
                                        contentDescription = "Leader Bounty",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(26.dp)
                                    )
                                } else {
                                    AsyncImage(
                                        model = R.drawable.img_bounty_crown,
                                        contentDescription = "Leader Bounty",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xE67E1118))
                                        .border(0.8.dp, BrightGold, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                ) {
                                    Text(
                                        text = "+75G",
                                        fontSize = 6.5.sp,
                                        color = BrightGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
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

                    // Equipped Hop Trail VFX wake behind moving pawn
                    if (hopTrailStyle != HopTrailStyle.CLASSIC) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            for (i in 1..6) {
                                val backT = (hopT - i * 0.11f).coerceIn(0f, 1f)
                                if (backT <= 0.01f || backT >= hopT) continue
                                val tx = x0 + (x1 - x0) * backT
                                val gy = y0 + (y1 - y0) * backT
                                val arc = sin(backT * PI.toFloat()) * arcHeight
                                val fade = (1f - i / 7f) * 0.88f
                                when (hopTrailStyle) {
                                    HopTrailStyle.FIREFLY_GLOW -> {
                                        val jx = sin((backT * 18f + i).toDouble()).toFloat() * 14f
                                        drawCircle(
                                            color = Color(0xFFFFEE58).copy(alpha = fade * 0.42f),
                                            radius = 16f * (1f - i * 0.1f),
                                            center = Offset(tx + jx, gy - arc - 14f)
                                        )
                                        drawCircle(
                                            color = Color(0xFFFFFDE7).copy(alpha = fade),
                                            radius = 5.5f,
                                            center = Offset(tx + jx, gy - arc - 14f)
                                        )
                                    }
                                    HopTrailStyle.JADE_SPARKS -> {
                                        val jx = cos((backT * 16f + i * 2).toDouble()).toFloat() * 16f
                                        val cx = tx + jx
                                        val cy = gy - arc - 12f
                                        val r = 9f * (1f - i * 0.08f)
                                        val shard = Path().apply {
                                            moveTo(cx, cy - r * 1.4f)
                                            lineTo(cx + r * 0.7f, cy)
                                            lineTo(cx, cy + r * 1.4f)
                                            lineTo(cx - r * 0.7f, cy)
                                            close()
                                        }
                                        drawPath(shard, color = EmeraldGlow.copy(alpha = fade * 0.85f))
                                    }
                                    HopTrailStyle.EMBER_FOOTPRINTS -> {
                                        val side = if (i % 2 == 0) -7f else 7f
                                        drawOval(
                                            color = Color(0xFFFF5722).copy(alpha = fade * 0.65f),
                                            topLeft = Offset(tx + side - 9f, gy - 8f),
                                            size = Size(18f, 10f)
                                        )
                                        drawOval(
                                            color = Color(0xFFFFD54F).copy(alpha = fade * 0.85f),
                                            topLeft = Offset(tx + side - 5f, gy - 6f),
                                            size = Size(10f, 6f)
                                        )
                                    }
                                    HopTrailStyle.CLASSIC -> Unit
                                }
                            }
                        }
                    }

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

        // 9. Compact Vertical Race Progress Minimap Rail (dynamic goalTile #50 or #100)
        RaceProgressRail(
            players = gameState.players,
            activePlayerId = activePlayer?.id,
            pawnTileOverrides = pawnTileOverrides,
            accentColor = roadGlowColor,
            goalTile = gameState.goalTile,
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
    goalTile: Int = BoardGenerator.TOTAL_TILES,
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
                val maxT = goalTile.coerceAtLeast(1)
                val tileIdx = (pawnTileOverrides[p.id] ?: p.tileIndex).coerceIn(0, maxT)
                val frac = tileIdx.toFloat() / maxT.toFloat()
                val y = botY - frac * span
                val isActive = p.id == activePlayerId && !p.isEliminated
                val dotColor = if (p.isEliminated) Color(0x88D93B3B) else playerIdentityColor(p.id)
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
 * Floating P1–P6 chevron pointer rendered above each explorer figurine on the board.
 */
@Composable
private fun ColumnPointerTag(
    label: String,
    color: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(if (isActive) MahoganyDark else MahoganyDark.copy(alpha = 0.88f))
                .border(if (isActive) 1.6.dp else 1.1.dp, color, RoundedCornerShape(7.dp))
                .padding(horizontal = if (isActive) 6.dp else 4.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = if (isActive) 9.sp else 7.5.sp,
                color = if (isActive) BrightGold else color,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
        Canvas(modifier = Modifier.size(width = 10.dp, height = 6.dp)) {
            val tri = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(tri, color = color)
        }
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

@Composable
private fun BiomeWorldOverlay(
    siteId: String,
    pulse: Float,
    phase: Float,
    visibleMinY: Float,
    visibleMaxY: Float,
    worldW: Float,
    sliceH: Float,
    sliceCount: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val twoPi = (Math.PI * 2.0).toFloat()
        for (row in 0 until sliceCount) {
            val top = row * sliceH
            val bot = top + sliceH
            if (bot < visibleMinY || top > visibleMaxY) continue

            when (siteId) {
                "volcanic_cavern" -> {
                    val magmaAlpha = 0.34f + pulse * 0.24f
                    val fromLeft = row % 2 == 0
                    val yStart = top + sliceH * (0.22f + (row % 3) * 0.14f)
                    val xEdge = if (fromLeft) 0f else worldW
                    val dir = if (fromLeft) 1f else -1f

                    // Jagged glowing magma fissure branching from rocky flank
                    val fissure = Path().apply {
                        moveTo(xEdge, yStart)
                        lineTo(xEdge + dir * worldW * 0.11f, yStart + sliceH * 0.06f)
                        lineTo(xEdge + dir * worldW * 0.19f, yStart + sliceH * 0.03f)
                        lineTo(xEdge + dir * worldW * 0.27f, yStart + sliceH * 0.11f)
                    }
                    drawPath(
                        path = fissure,
                        color = Color(0xFFFF5722).copy(alpha = magmaAlpha * 0.55f),
                        style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = fissure,
                        color = Color(0xFFFFC107).copy(alpha = magmaAlpha * 0.90f),
                        style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Opposite bank lava pool glow crescent
                    val poolX = if (fromLeft) worldW * 0.96f else worldW * 0.04f
                    val poolY = top + sliceH * 0.68f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF9800).copy(alpha = 0.30f + pulse * 0.18f),
                                Color(0xFFD84315).copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(poolX, poolY),
                            radius = worldW * 0.24f
                        ),
                        radius = worldW * 0.24f,
                        center = Offset(poolX, poolY)
                    )

                    // Rising glowing embers inside the visible slice
                    for (e in 0 until 4) {
                        val drift = (phase + row * 0.19f + e * 0.27f) % 1f
                        val ex = worldW * (0.14f + ((row * 3 + e * 17) % 72) / 100f) +
                            kotlin.math.sin(drift * twoPi).toFloat() * 14f
                        val ey = bot - drift * sliceH
                        drawCircle(
                            color = Color(0xFFFFAB40).copy(alpha = (1f - drift) * 0.72f),
                            radius = 3.2f + (e % 2) * 2.1f,
                            center = Offset(ex, ey)
                        )
                    }
                }

                "sunken_ruins" -> {
                    val rippleColor = Color(0xFF4DD0E1)
                    // Expanding concentric water-ripple rings along left/right channels
                    for (k in 0 until 2) {
                        val p = (phase * 0.75f + row * 0.23f + k * 0.5f) % 1f
                        val cx = if ((row + k) % 2 == 0) worldW * 0.18f else worldW * 0.82f
                        val cy = top + sliceH * (0.30f + k * 0.42f)
                        val r = 18f + p * worldW * 0.19f
                        drawCircle(
                            color = rippleColor.copy(alpha = (1f - p) * 0.44f),
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.0f)
                        )
                    }

                    // Mossy submerged stone arch silhouette on outer edge
                    val archLeft = row % 2 == 0
                    val archX = if (archLeft) -worldW * 0.08f else worldW * 0.82f
                    val archY = top + sliceH * 0.52f
                    drawArc(
                        color = Color(0xFF104952).copy(alpha = 0.52f),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(archX, archY),
                        size = Size(worldW * 0.26f, sliceH * 0.28f),
                        style = Stroke(width = 22f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFF80DEEA).copy(alpha = 0.26f + pulse * 0.12f),
                        startAngle = 185f,
                        sweepAngle = 170f,
                        useCenter = false,
                        topLeft = Offset(archX, archY),
                        size = Size(worldW * 0.26f, sliceH * 0.28f),
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                    )

                    // Diagonal drifting aqua caustic shimmer band
                    val bandShift = ((phase * 0.45f + row * 0.15f) % 1f) * worldW * 1.4f - worldW * 0.2f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF84FFFF).copy(alpha = 0.11f),
                                Color.Transparent
                            ),
                            start = Offset(bandShift, top),
                            end = Offset(bandShift + worldW * 0.24f, bot)
                        ),
                        topLeft = Offset(0f, top),
                        size = Size(worldW, sliceH)
                    )
                }

                "mystic_swamp" -> {
                    // Drifting layered violet spore fog wisps
                    for (w in 0 until 2) {
                        val sway = kotlin.math.sin((phase + row * 0.21f + w * 0.45f) * twoPi).toFloat() * worldW * 0.08f
                        val cx = (if (w == 0) worldW * 0.22f else worldW * 0.78f) + sway
                        val cy = top + sliceH * (0.28f + w * 0.44f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF9C6ADE).copy(alpha = 0.24f + pulse * 0.10f),
                                    Color(0xFF4A2575).copy(alpha = 0.12f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = worldW * 0.34f
                            ),
                            radius = worldW * 0.34f,
                            center = Offset(cx, cy)
                        )
                    }

                    // Glowing bioluminescent spore clusters clinging to swamp banks
                    for (s in 0 until 4) {
                        val sx = if (s % 2 == 0) worldW * (0.06f + (s * 0.03f)) else worldW * (0.94f - ((s - 1) * 0.03f))
                        val sy = top + sliceH * (0.16f + s * 0.22f)
                        val glowAlpha = 0.26f + kotlin.math.abs(kotlin.math.sin((phase + s * 0.31f + row * 0.17f) * twoPi)).toFloat() * 0.44f
                        drawCircle(
                            color = Color(0xFFCE93D8).copy(alpha = glowAlpha * 0.55f),
                            radius = 16f,
                            center = Offset(sx, sy)
                        )
                        drawCircle(
                            color = Color(0xFFE1BEE7).copy(alpha = glowAlpha),
                            radius = 5.0f,
                            center = Offset(sx, sy)
                        )
                    }
                }
            }
        }
    }
}
