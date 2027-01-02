package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.ActiveVfx
import com.example.domain.model.AmbientParticleKind
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.ExplorerType
import com.example.domain.model.TileEvent
import com.example.domain.model.TileType
import com.example.domain.model.VfxKind
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.CreamGoldText
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ForestBtnBottom
import com.example.ui.theme.ForestBtnTop
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.MahoganyMid
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Returns the generated painterly portrait resource for each explorer.
 */
fun explorerPortraitRes(explorer: ExplorerType): Int = when (explorer) {
    ExplorerType.SAFARI_SCOUT -> R.drawable.img_char_scout_1798479240618
    ExplorerType.JUNGLE_BOTANIST -> R.drawable.img_char_botanist_1798479239751
    ExplorerType.RELIC_HUNTER -> R.drawable.img_char_hunter_1798479240322
    ExplorerType.SHADOW_TRACKER -> R.drawable.img_char_tracker_1798479240548
    ExplorerType.MAPMAKER -> R.drawable.img_char_mapmaker_1798479243181
    ExplorerType.MYSTIC_GUIDE -> R.drawable.img_char_mystic_1798479241695
}

/**
 * Returns the sculpted miniature wooden/brass tabletop pawn PNG for each explorer.
 */
fun explorerPawnRes(explorer: ExplorerType): Int = when (explorer) {
    ExplorerType.SAFARI_SCOUT -> R.drawable.pawn_scout
    ExplorerType.JUNGLE_BOTANIST -> R.drawable.pawn_botanist
    ExplorerType.RELIC_HUNTER -> R.drawable.pawn_hunter
    ExplorerType.SHADOW_TRACKER -> R.drawable.pawn_tracker
    ExplorerType.MAPMAKER -> R.drawable.pawn_mapmaker
    ExplorerType.MYSTIC_GUIDE -> R.drawable.pawn_mystic
}

/**
 * Returns the carved stone octagonal medallion PNG for each tile type.
 */
fun tileMedallionRes(type: TileType): Int = when (type) {
    TileType.RED -> R.drawable.tile_red_hazard
    TileType.GREEN -> R.drawable.tile_green_boon
    TileType.BLUE -> R.drawable.tile_blue_mystery
    TileType.START, TileType.CAMP -> R.drawable.tile_camp_neutral
    TileType.TEMPLE -> R.drawable.tile_temple_100
}

/**
 * Returns one of 3 weathered mossy carved rune-stone mystery slab PNGs for unrevealed tiles.
 */
fun mysteryStoneTileRes(tileIndex: Int): Int = when (tileIndex.mod(3)) {
    0 -> R.drawable.tile_mystery_stone_1
    1 -> R.drawable.tile_mystery_stone_2
    else -> R.drawable.tile_mystery_stone_3
}

/**
 * Returns the seamless vertical zone map slice (0=Canopy/Camp .. 3=Inner Temple Ascent).
 */
fun canopyZoneSliceRes(zoneIndex: Int): Int = when (zoneIndex.coerceIn(0, 3)) {
    0 -> R.drawable.map_canopy_zone_1
    1 -> R.drawable.map_canopy_zone_2
    2 -> R.drawable.map_canopy_zone_3
    else -> R.drawable.map_canopy_zone_4
}

/**
 * 12 completely UNIQUE, upright, non-inverted painted jungle scenes spanning
 * the entire 101-tile expedition from Tile #100 (index 0, Emerald Temple Summit)
 * down to Tile #0 (index 11, Base Camp).
 */
fun canopyTrailSegmentRes(segmentIndex: Int): Int = when (segmentIndex.coerceIn(0, 11)) {
    0 -> R.drawable.map_canopy_zone_4   // Temple Summit (#92..#100)
    1 -> R.drawable.map_canopy_seg_11   // Glowing Jade Monolith Ascent
    2 -> R.drawable.map_canopy_seg_10   // Moss-Draped Obelisk Terrace
    3 -> R.drawable.map_canopy_seg_09   // Serpent Sanctuary Courtyard
    4 -> R.drawable.map_canopy_zone_3   // Ancient Totem Ruins
    5 -> R.drawable.map_canopy_seg_07   // Cliffside Grotto Stair
    6 -> R.drawable.map_canopy_seg_06   // Turquoise Canyon Rapids
    7 -> R.drawable.map_canopy_zone_2   // Rope Bridge & Waterfalls
    8 -> R.drawable.map_canopy_seg_04   // Misty Canyon Ridge Lanterns
    9 -> R.drawable.map_canopy_seg_03   // Colossal Banyan Root Arch
    10 -> R.drawable.map_canopy_seg_02  // Sunlit Emerald Fern Clearing
    else -> R.drawable.map_canopy_zone_1 // Base Camp & Outer Canopy (#0..#8)
}

/**
 * Returns the generated card artwork resource for Red/Green/Blue event cards (fallback).
 */
fun eventArtworkRes(type: TileType): Int = when (type) {
    TileType.RED -> R.drawable.img_event_hazard_1798479261260
    TileType.GREEN -> R.drawable.img_event_boon_1798479259306
    else -> R.drawable.img_event_totem_1798479260257
}

/**
 * Compile-time resolver for all 24 unique illustrated event cards (21 dedicated + 3 iconic fallbacks).
 */
fun eventCardArtRes(event: TileEvent): Int = when (event.artResName) {
    // Red Hazard Cards
    "card_r_viper" -> R.drawable.card_r_viper
    "card_r_quicksand" -> R.drawable.card_r_quicksand
    "card_r_rhino" -> R.drawable.card_r_rhino
    "card_r_bridge" -> R.drawable.card_r_bridge
    "card_r_boulder" -> R.drawable.card_r_boulder
    "card_r_jaguar" -> R.drawable.card_r_jaguar
    "card_r_eclipse" -> R.drawable.card_r_eclipse
    // Green Boon Cards
    "card_g_spring" -> R.drawable.card_g_spring
    "card_g_zipline" -> R.drawable.card_g_zipline
    "card_g_idol" -> R.drawable.card_g_idol
    "card_g_machete" -> R.drawable.card_g_machete
    "card_g_elephant" -> R.drawable.card_g_elephant
    "card_g_compass" -> R.drawable.card_g_compass
    "card_g_shield" -> R.drawable.card_g_shield
    // Blue Mystery Cards
    "card_b_vortex" -> R.drawable.card_b_vortex
    "card_b_chest" -> R.drawable.card_b_chest
    "card_b_duel" -> R.drawable.card_b_duel
    "card_b_shaman" -> R.drawable.card_b_shaman
    "card_b_drums" -> R.drawable.card_b_drums
    "card_b_potion" -> R.drawable.card_b_potion
    "card_b_tablets" -> R.drawable.card_b_tablets
    else -> eventArtworkRes(event.color)
}

/**
 * Returns the generated top-down painted board backdrop artwork for each expedition site.
 */
fun siteBoardArtRes(siteId: String): Int = when (siteId) {
    "sunken_ruins" -> R.drawable.img_board_ruins_1798479705169
    "volcanic_cavern" -> R.drawable.img_board_volcano_1798479705690
    "mystic_swamp" -> R.drawable.img_board_swamp_1798479706642
    else -> R.drawable.img_board_emerald_1798479702586
}

/**
 * Carved mahogany & bronze surface matching the tabletop adventure art direction.
 */
@Composable
fun CarvedWoodPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    borderColor: Color = CarvedBronze,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(MahoganyLight, MahoganyMid, MahoganyDark)
                )
            )
            .border(1.5.dp, borderColor, shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Signature beveled forest-emerald-and-gold CTA button with high-contrast cream-gold Cinzel text.
 */
@Composable
fun JewelActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isGoldStyle: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (!enabled) {
        Brush.verticalGradient(listOf(Color(0xFF4A4A46), Color(0xFF2D2D2A)))
    } else if (isGoldStyle) {
        Brush.verticalGradient(listOf(BrightGold, AntiqueGold, Color(0xFF9F6E1A)))
    } else {
        Brush.verticalGradient(listOf(ForestBtnTop, Color(0xFF0A4E2C), ForestBtnBottom))
    }
    val borderColor = if (!enabled) Color(0xFF6B6B66) else if (isGoldStyle) Color(0xFFFFF2C2) else AntiqueGold
    val textColor = if (!enabled) Color(0xFFB5B2A8) else if (isGoldStyle) MahoganyDark else CreamGoldText
    val textShadow = if (enabled && !isGoldStyle) {
        androidx.compose.ui.graphics.Shadow(
            color = Color.Black.copy(alpha = 0.9f),
            offset = Offset(0f, 2f),
            blurRadius = 3f
        )
    } else null

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "jewel_press_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(if (enabled) 10.dp else 2.dp, shape)
            .clip(shape)
            .background(bgBrush)
            .border(2.5.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(19.dp).padding(end = 4.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(shadow = textShadow),
                color = textColor,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

fun explorerIcon(explorer: ExplorerType): ImageVector = when (explorer) {
    ExplorerType.SAFARI_SCOUT -> Icons.Rounded.Explore
    ExplorerType.JUNGLE_BOTANIST -> Icons.Rounded.Forest
    ExplorerType.RELIC_HUNTER -> Icons.Rounded.LocalFireDepartment
    ExplorerType.SHADOW_TRACKER -> Icons.Rounded.Pets
    ExplorerType.MAPMAKER -> Icons.Rounded.Map
    ExplorerType.MYSTIC_GUIDE -> Icons.Rounded.AutoAwesome
}

/**
 * Animated illustrated explorer portrait medallion with breathing scale,
 * subtle float bobbing, and glowing ring halo when active.
 */
@Composable
fun ExplorerAvatarBadge(
    explorer: ExplorerType,
    size: Dp = 44.dp,
    isActive: Boolean = false,
    badgeLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val breathe: Float
    val glowAlpha: Float
    if (isActive) {
        val infinite = rememberInfiniteTransition(label = "avatar_${explorer.id}")
        breathe = infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                tween(1150, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "breathe"
        ).value
        glowAlpha = infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
            label = "glow_alpha"
        ).value
    } else {
        breathe = 1f
        glowAlpha = 0f
    }

    val portraitRes = explorerPortraitRes(explorer)
    val previewPainter = if (LocalInspectionMode.current) painterResource(portraitRes) else null

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(size + 8.dp)
                    .graphicsLayer {
                        scaleX = breathe * 1.04f
                        scaleY = breathe * 1.04f
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(BrightGold.copy(alpha = glowAlpha * 0.55f), Color.Transparent)
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                }
                .shadow(
                    elevation = if (isActive) 10.dp else 3.dp,
                    shape = CircleShape,
                    ambientColor = explorer.accentColor,
                    spotColor = explorer.accentColor
                )
                .clip(CircleShape)
                .background(explorer.secondaryColor)
                .border(
                    width = if (isActive) 2.5.dp else 1.6.dp,
                    color = if (isActive) BrightGold else explorer.accentColor,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = portraitRes,
                contentDescription = explorer.displayName,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (badgeLabel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isActive) BrightGold else MahoganyDark)
                    .border(1.dp, if (isActive) MahoganyDark else CarvedBronze, RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) MahoganyDark else BrightGold
                )
            }
        }
    }
}

/**
 * Tile-anchored kinetic VFX burst overlay fired on Backstab, Help, Obstruct,
 * Trap Snap, Active Ability, Combo Trigger, and Gold Gains!
 * Pass [anchorFraction] (0..1 screen coords of the landed tile) to erupt directly from that tile.
 */
@Composable
fun VfxBurstOverlay(
    vfx: ActiveVfx?,
    modifier: Modifier = Modifier,
    anchorFraction: Offset = Offset(0.5f, 0.5f)
) {
    if (vfx == null) return
    val infinite = rememberInfiniteTransition(label = "vfx_${vfx.id}")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "vfx_prog"
    )
    val accent = Color(vfx.accentHex)
    val sparks = remember(vfx.id) {
        val rng = Random(vfx.id)
        List(22) {
            floatArrayOf(
                rng.nextFloat() * 6.283f, // angle
                rng.nextFloat() * 0.42f + 0.14f, // distance fraction
                rng.nextFloat() * 5f + 3f // radius
            )
        }
    }

    Canvas(modifier = modifier) {
        val cx = (anchorFraction.x.coerceIn(0.1f, 0.9f)) * size.width
        val cy = (anchorFraction.y.coerceIn(0.1f, 0.9f)) * size.height
        val maxR = size.minDimension * 0.44f
        val alpha = (1f - progress * 0.85f).coerceIn(0f, 1f)

        // Expanding energy shockwave rings
        drawCircle(
            color = accent.copy(alpha = alpha * 0.65f),
            radius = maxR * (0.2f + progress * 0.8f),
            center = Offset(cx, cy),
            style = Stroke(width = (10f * (1f - progress)).coerceAtLeast(2f))
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.45f),
            radius = maxR * (0.12f + progress * 0.62f),
            center = Offset(cx, cy),
            style = Stroke(width = 4f)
        )

        // Signature geometry per VFX type
        when (vfx.kind) {
            VfxKind.BACKSTAB -> {
                val len = maxR * 0.88f
                val slide = (progress - 0.5f) * 60f
                drawLine(
                    color = accent.copy(alpha = alpha),
                    start = Offset(cx - len + slide, cy - len * 0.6f),
                    end = Offset(cx + len + slide, cy + len * 0.6f),
                    strokeWidth = 14f * (1f - progress * 0.5f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = alpha * 0.9f),
                    start = Offset(cx - len * 0.85f + slide, cy - len * 0.5f),
                    end = Offset(cx + len * 0.85f + slide, cy + len * 0.5f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
            VfxKind.TRAP_SNAP -> {
                val spikes = 10
                for (i in 0 until spikes) {
                    val a = i * (6.283f / spikes) + progress * 0.5f
                    val inner = maxR * 0.22f
                    val outer = maxR * (0.55f + (i % 2) * 0.16f)
                    drawLine(
                        color = accent.copy(alpha = alpha),
                        start = Offset(cx + cos(a) * inner, cy + sin(a) * inner),
                        end = Offset(cx + cos(a) * outer, cy + sin(a) * outer),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }
            }
            VfxKind.COMBO, VfxKind.ABILITY, VfxKind.HELP, VfxKind.HEAL -> {
                val rays = 12
                for (i in 0 until rays) {
                    val a = i * (6.283f / rays) + progress * 0.9f
                    val r1 = maxR * 0.15f
                    val r2 = maxR * (0.45f + progress * 0.42f)
                    drawLine(
                        color = accent.copy(alpha = alpha * 0.72f),
                        start = Offset(cx + cos(a) * r1, cy + sin(a) * r1),
                        end = Offset(cx + cos(a) * r2, cy + sin(a) * r2),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
            else -> Unit
        }

        // Radial spark burst particles
        sparks.forEach { sp ->
            val angle = sp[0]
            val dist = sp[1] * maxR * (0.3f + progress * 1.1f)
            val px = cx + cos(angle) * dist
            val py = cy + sin(angle) * dist
            drawCircle(
                color = accent.copy(alpha = alpha),
                radius = sp[2] * (1f - progress * 0.45f),
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.85f),
                radius = sp[2] * 0.45f,
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Ambient drifting particles themed uniquely per expedition site (fireflies, mist drops, embers, spores).
 */
@Composable
fun BiomeAmbientParticles(
    site: ExpeditionSite,
    modifier: Modifier = Modifier,
    count: Int = 22
) {
    val seeds = remember(site.id) {
        val rng = Random(site.id.hashCode())
        List(count) {
            floatArrayOf(
                rng.nextFloat(),
                rng.nextFloat(),
                rng.nextFloat() * 0.8f + 0.4f,
                rng.nextFloat() * 6.28f,
                rng.nextFloat() * 4.0f + 2.2f
            )
        }
    }
    val infinite = rememberInfiniteTransition(label = "biome_particles")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8500, easing = LinearEasing), RepeatMode.Restart),
        label = "particle_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        seeds.forEach { s ->
            val bx = s[0]
            val by = s[1]
            val spd = s[2]
            val offsetPhase = s[3]
            val rad = s[4]

            val t = (phase * spd + offsetPhase / 6.28f) % 1f
            val px: Float
            val py: Float
            when (site.particleKind) {
                AmbientParticleKind.FIREFLY -> {
                    px = ((bx + sin(t * 6.28f) * 0.055f) * w).coerceIn(0f, w)
                    py = ((by + cos(t * 6.28f) * 0.045f) * h).coerceIn(0f, h)
                }
                AmbientParticleKind.EMBER -> {
                    px = ((bx + sin(t * 9.0f) * 0.032f) * w).coerceIn(0f, w)
                    py = ((1f - (by + t) % 1f) * h)
                }
                AmbientParticleKind.MIST_DROP -> {
                    px = ((bx + t * 0.08f) % 1f) * w
                    py = ((by + t * 0.25f) % 1f) * h
                }
                AmbientParticleKind.SPORE -> {
                    px = ((bx + sin(t * 6.28f) * 0.065f) * w).coerceIn(0f, w)
                    py = ((1f - (by + t * 0.45f) % 1f) * h)
                }
            }
            val pulse = ((sin(t * 6.28f * 2f) + 1f) * 0.5f)
            drawCircle(
                color = site.particleColor.copy(alpha = 0.24f + pulse * 0.48f),
                radius = rad * (1f + pulse * 0.65f),
                center = Offset(px, py)
            )
            drawCircle(
                color = site.particleColor.copy(alpha = 0.55f + pulse * 0.4f),
                radius = rad * 0.5f,
                center = Offset(px, py)
            )
        }
    }
}
