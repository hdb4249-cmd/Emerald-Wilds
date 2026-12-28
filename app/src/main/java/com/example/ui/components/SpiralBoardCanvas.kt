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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.BoardTile
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.FloatingPopup
import com.example.domain.model.GameState
import com.example.domain.model.GlobalWeather
import com.example.domain.model.PlayerState
import com.example.domain.model.StatusType
import com.example.domain.model.TileType
import com.example.engine.BoardGenerator
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.RubyHazard
import com.example.ui.theme.TrapViolet
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100-Tile Vertical Scrolling 4-Zone S-Curve Expedition Board:
 * - Seamless painted zone backdrops (Outer Canopy -> River Gorge -> Mossy Ruins -> Temple Ascent)
 * - Auto-following smooth camera + manual drag/pinch-zoom + RE-CENTER button
 * - Carved stone tile medallions with Cinzel Gold tile numbers & glowing active ring
 * - Trap Rune & Fallen Log overlays
 * - Sculpted miniature wooden/brass explorer figurine pawns with parabolic hop & shrinking shadow
 * - World-space rising floating popups (+100G, -1 ♥, COMBO!, TRAP!)
 * - Live weather overlay (Monsoon rain, Sunlit god-rays, Eclipse crimson vignette)
 */
@Composable
fun VerticalTrailBoard(
    gameState: GameState,
    site: ExpeditionSite,
    hoppingPlayerId: Int?,
    hopBounceFraction: Float,
    modifier: Modifier = Modifier
) {
    val tiles = gameState.boardTiles
    if (tiles.isEmpty()) return

    val activePlayer = gameState.activePlayer
    val activeTileIdx = (activePlayer?.tileIndex ?: 0).coerceIn(0, tiles.lastIndex)
    val activeTile = tiles[activeTileIdx]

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

    var isManualPanning by remember { mutableStateOf(false) }
    var manualOffsetYNorm by remember { mutableFloatStateOf(activeTile.normY) }
    var userZoom by remember { mutableFloatStateOf(1f) }

    // Re-center automatically when the active player changes or begins hopping
    LaunchedEffect(activePlayer?.id, hoppingPlayerId) {
        if (hoppingPlayerId != null || !isManualPanning) {
            isManualPanning = false
        }
    }
    LaunchedEffect(activeTileIdx) {
        if (!isManualPanning) {
            manualOffsetYNorm = activeTile.normY
        }
    }

    val targetCameraNormY = if (isManualPanning) manualOffsetYNorm else activeTile.normY
    val cameraNormY by animateFloatAsState(
        targetValue = targetCameraNormY,
        animationSpec = tween(durationMillis = if (hoppingPlayerId != null) 140 else 420, easing = FastOutSlowInEasing),
        label = "camera_follow_y"
    )
    val animatedZoom by animateFloatAsState(
        targetValue = userZoom,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "camera_zoom"
    )

    val density = LocalDensity.current
    val isPreview = LocalInspectionMode.current

    // Atmospheric tint wash to differentiate Sunken Ruins / Volcanic Cavern / Mystic Swamp slices
    val siteTint = remember(site.id) {
        when (site.id) {
            "sunken_ruins" -> Color(0xFF147C88).copy(alpha = 0.28f)
            "volcanic_cavern" -> Color(0xFF9C2E0E).copy(alpha = 0.34f)
            "mystic_swamp" -> Color(0xFF4F2B82).copy(alpha = 0.30f)
            else -> Color.Transparent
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

        // Keep active tile slightly below center so upcoming road ahead is richly visible!
        val desiredScreenY = viewportH * 0.60f
        val clampedCamY = cameraNormY.coerceIn(0.55f, BoardGenerator.WORLD_HEIGHT - 0.40f)
        val worldTranslateY = (desiredScreenY - clampedCamY * viewportH * animatedZoom)
            .coerceIn(viewportH - worldH * animatedZoom, 0f)

        // Precompute pixel positions for visible-range culling
        val visibleMinY = (-worldTranslateY / animatedZoom) - tileSizePx * 2.5f
        val visibleMaxY = ((viewportH - worldTranslateY) / animatedZoom) + tileSizePx * 2.5f

        // Group pawns per tile for crisp side-by-side fan spacing
        val pawnsByTile = remember(gameState.players) {
            gameState.players.groupBy { it.tileIndex }
        }
        val trapsByTile = remember(gameState.traps) {
            gameState.traps.associateBy { it.tileIndex }
        }
        val obsByTile = remember(gameState.obstructions) {
            gameState.obstructions.associateBy { it.tileIndex }
        }

        // World Container (translated + scaled uniformly)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { worldH.toDp() })
                .graphicsLayer {
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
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
                        .height(sliceHDp + 2.dp) // +2dp overlap avoids hairline seams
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
                    // Subtle warm atmospheric gradient blending slice seams together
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

            // 2. Winding Carved Cobblestone & Gold-Edge Trail Ribbon connecting Tiles #0..#100
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path()
                tiles.forEachIndexed { idx, tile ->
                    val px = tile.normX * worldW
                    val py = tile.normY * viewportH
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                // Soft earthy drop shadow beneath the road
                drawPath(
                    path = path,
                    color = Color.Black.copy(alpha = 0.42f),
                    style = Stroke(width = tileSizePx * 0.62f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Warm dirt & moss stepping-path base
                drawPath(
                    path = path,
                    color = Color(0xFF6B5A3E).copy(alpha = 0.84f),
                    style = Stroke(width = tileSizePx * 0.46f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Inner golden lantern guide seam
                drawPath(
                    path = path,
                    color = BrightGold.copy(alpha = 0.38f + pulse * 0.16f),
                    style = Stroke(width = tileSizePx * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 3. Scenic Zone Divider Banners (Tiles #1, #26, #51, #76)
            val zoneLabels = listOf(
                0 to "BASE CAMP • OUTER CANOPY",
                26 to "ZONE II • RIVER GORGE & FALLS",
                51 to "ZONE III • ANCIENT MOSSY RUINS",
                76 to "ZONE IV • INNER TEMPLE ASCENT"
            )
            zoneLabels.forEach { (startTileIdx, label) ->
                val anchor = tiles.getOrNull(startTileIdx) ?: return@forEach
                val py = anchor.normY * viewportH + tileSizePx * 0.66f
                if (py in visibleMinY..visibleMaxY) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(((worldW - with(density) { 230.dp.toPx() }) / 2f).roundToInt(), py.roundToInt()) }
                            .size(width = 230.dp, height = 22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MahoganyDark.copy(alpha = 0.82f))
                            .border(1.dp, BrightGold.copy(alpha = 0.65f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4. Visible Carved Stone Tile Medallions + Cinzel Numbers + Trap/Log Overlays
            tiles.forEach { tile ->
                val cx = tile.normX * worldW
                val cy = tile.normY * viewportH
                if (cy < visibleMinY || cy > visibleMaxY) return@forEach

                val isTemple = tile.type == TileType.TEMPLE
                val isStart = tile.type == TileType.START
                val drawSizePx = when {
                    isTemple -> tileSizePx * 1.38f
                    isStart -> tileSizePx * 1.16f
                    else -> tileSizePx
                }
                val drawSizeDp = with(density) { drawSizePx.toDp() }
                val isActiveTile = tile.index == activeTileIdx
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
                        .size(drawSizeDp),
                    contentAlignment = Alignment.Center
                ) {
                    // Pulsing golden selection halo on active player's tile & Temple finish
                    if (isActiveTile || isTemple) {
                        val haloColor = if (isTemple) BrightGold else EmeraldGlow
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 1.14f + pulse * 0.14f
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(haloColor.copy(alpha = 0.58f), Color.Transparent)
                                    )
                                )
                        )
                    }

                    // Baked carved stone octagonal tile PNG medallion
                    val tileRes = tileMedallionRes(tile.type)
                    Image(
                        painter = painterResource(tileRes),
                        contentDescription = "Tile ${tile.index}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Crisp Cinzel Gold tile number anchored on lower stone rim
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
                            .background(Color.Black.copy(alpha = 0.62f))
                            .border(0.75.dp, BrightGold.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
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

                    // Trap Rune Overlay (visible subtly as glowing hazard badge)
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

                    // Fallen Log Obstruction Overlay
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

            // 5. Sculpted Wooden/Brass Explorer Figurine Pawns with Parabolic Hop & Shrinking Ground Shadow
            pawnsByTile.forEach { (tileIdx, occupants) ->
                val tile = tiles.getOrNull(tileIdx) ?: return@forEach
                val cx = tile.normX * worldW
                val cy = tile.normY * viewportH
                if (cy < visibleMinY || cy > visibleMaxY) return@forEach

                val count = occupants.size
                occupants.forEachIndexed { idx, player ->
                    val fanSpread = if (count == 1) 0f else (idx - (count - 1) / 2f) * (tileSizePx * 0.44f)
                    val isHopping = player.id == hoppingPlayerId
                    val isActive = player.id == activePlayer?.id
                    val liftPx = if (isHopping) {
                        hopBounceFraction * tileSizePx * 0.78f
                    } else if (isActive) {
                        pulse * 6f
                    } else 0f

                    val shadowScale = (1f - (liftPx / (tileSizePx * 1.35f))).coerceIn(0.45f, 1f)
                    val pawnX = cx + fanSpread
                    val pawnFootY = cy - tileSizePx * 0.08f

                    // Elliptical Ground Shadow (shrinks & softens as pawn arcs upward!)
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pawnX - pawnW * 0.42f).roundToInt(),
                                    (pawnFootY - pawnW * 0.16f).roundToInt()
                                )
                            }
                            .size(width = pawnWDp * 0.84f, height = pawnWDp * 0.30f)
                    ) {
                        drawOval(
                            color = Color.Black.copy(alpha = 0.48f * shadowScale),
                            topLeft = Offset(
                                x = size.width * (1f - shadowScale) * 0.5f,
                                y = size.height * (1f - shadowScale) * 0.5f
                            ),
                            size = Size(size.width * shadowScale, size.height * shadowScale)
                        )
                    }

                    // Active Player Spotlight Ring beneath figurine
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

                    // Sculpted Tabletop Figurine PNG
                    val pawnRes = explorerPawnRes(player.explorer)
                    val bobScale = if (isActive && !isHopping) 1.03f + pulse * 0.05f else 1f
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
                                scaleX = bobScale
                                scaleY = bobScale
                                rotationZ = if (isHopping) (hopBounceFraction - 0.5f) * 14f else 0f
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Image(
                            painter = painterResource(pawnRes),
                            contentDescription = "${player.name} pawn on tile ${player.tileIndex}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Tiny status halo indicator dot (Shield / Poison / Slow)
                        if (player.hasStatus(StatusType.SHIELDED) || player.hasStatus(StatusType.POISONED)) {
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

        // 7. Live Screen-Space Weather Layer (Monsoon rain streaks, Sunlit god-rays, Eclipse vignette)
        LiveWeatherOverlay(
            weather = gameState.weather,
            phase = weatherPhase,
            modifier = Modifier.fillMaxSize()
        )

        // 8. Re-Center Camera FAB Pill when user manually scrolls/zooms away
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
private fun FloatingWorldPopup(
    popup: FloatingPopup,
    modifier: Modifier = Modifier
) {
    val anim = remember(popup.id) { Animatable(0f) }
    LaunchedEffect(popup.id) {
        anim.animateTo(1f, animationSpec = tween(1450, easing = FastOutSlowInEasing))
    }
    val t = anim.value
    val accent = Color(popup.colorHex)
    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = -t * 78f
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
                .background(Color.Black.copy(alpha = 0.72f))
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
