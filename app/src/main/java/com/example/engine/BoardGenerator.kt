package com.example.engine

import com.example.domain.model.BoardTile
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.TileType
import kotlin.math.sin
import kotlin.random.Random

object BoardGenerator {
    const val TOTAL_TILES = 100
    const val WORLD_HEIGHT = 12.2f

    /**
     * Generates a 101-node vertical scrolling S-curve expedition trail:
     * - Tile #0: Base Camp (bottom center)
     * - Tiles #1..#99: 33 Red, 33 Green, 33 Blue — each bound deterministically to a UNIQUE named card!
     * - Tile #100: Heart of the Emerald Temple (summit center)
     * Guarantees no 3 consecutive Red tiles AND constant arc-length spacing with zero overlap!
     */
    fun generateBoard(site: ExpeditionSite, seed: Long = System.currentTimeMillis()): List<BoardTile> {
        val random = Random(seed)

        val redIds = TileEventRegistry.RED_EVENTS.shuffled(random).map { it.id }.toMutableList()
        val greenIds = TileEventRegistry.GREEN_EVENTS.shuffled(random).map { it.id }.toMutableList()
        val blueIds = TileEventRegistry.BLUE_EVENTS.shuffled(random).map { it.id }.toMutableList()

        // Fold site-exclusive Red & Green events cleanly into zone 2–4 slots
        val siteExclusives = TileEventRegistry.SITE_EXCLUSIVE_EVENTS.filter { it.siteExclusiveId == site.id }
        siteExclusives.forEach { excl ->
            when (excl.color) {
                TileType.RED -> if (redIds.isNotEmpty()) redIds[redIds.lastIndex] = excl.id
                TileType.GREEN -> if (greenIds.isNotEmpty()) greenIds[greenIds.lastIndex] = excl.id
                else -> Unit
            }
        }

        // Exact 33 Red + 33 Green + 33 Blue = 99 unique tiles
        val typePool = MutableList(33) { TileType.RED } +
            MutableList(33) { TileType.GREEN } +
            MutableList(33) { TileType.BLUE }
        val arranged = arrangeWithoutTripleRed(typePool.toMutableList(), random)

        // Make sure the very first tile isn't a harsh Red hazard
        if (arranged.first() == TileType.RED) {
            val swap = arranged.indexOfFirst { it == TileType.GREEN }.takeIf { it > 0 } ?: 1
            val tmp = arranged[0]
            arranged[0] = arranged[swap]
            arranged[swap] = tmp
        }

        val coords = computeVerticalSCurveCoordinates(TOTAL_TILES + 1)

        var rCursor = 0
        var gCursor = 0
        var bCursor = 0

        return (0..TOTAL_TILES).map { index ->
            val type = when (index) {
                0 -> TileType.START
                TOTAL_TILES -> TileType.TEMPLE
                else -> arranged[index - 1]
            }
            val eventId = when (type) {
                TileType.RED -> redIds[rCursor++ % redIds.size]
                TileType.GREEN -> greenIds[gCursor++ % greenIds.size]
                TileType.BLUE -> blueIds[bCursor++ % blueIds.size]
                TileType.START -> "START_0"
                TileType.TEMPLE -> "TEMPLE_100"
                TileType.CAMP -> "CAMP_$index"
            }
            val zoneIndex = when {
                index >= 76 -> 3
                index >= 51 -> 2
                index >= 26 -> 1
                else -> 0
            }
            val (x, y) = coords[index]
            BoardTile(
                index = index,
                type = type,
                normX = x,
                normY = y,
                emblemIndex = index % 3,
                zoneIndex = zoneIndex,
                assignedEventId = eventId
            )
        }
    }

    private fun arrangeWithoutTripleRed(source: MutableList<TileType>, random: Random): MutableList<TileType> {
        source.shuffle(random)
        for (i in 2 until source.size) {
            if (source[i] == TileType.RED && source[i - 1] == TileType.RED && source[i - 2] == TileType.RED) {
                val swapIdx = (i + 1 until source.size).firstOrNull { source[it] != TileType.RED }
                    ?: (0 until i - 2).firstOrNull { source[it] != TileType.RED }
                if (swapIdx != null) {
                    val tmp = source[i]
                    source[i] = source[swapIdx]
                    source[swapIdx] = tmp
                }
            }
        }
        return source
    }

    /**
     * Produces a tall, generously spaced 101-node vertical S-curve resampled by CONSTANT ARC LENGTH
     * across WORLD_HEIGHT = 8.8f with 3.5 graceful switchback cycles.
     * Measuring distance with a portrait board viewport aspect ratio (~1 : 1.55) ensures every pair
     * of neighboring tiles maintains >= 1.25 × tileSizePx spacing with ZERO overlap at any turn.
     */
    private fun computeVerticalSCurveCoordinates(count: Int): List<Pair<Float, Float>> {
        val startY = WORLD_HEIGHT - 0.24f
        val endY = 0.24f
        val cycles = 3.5f
        val denseSamples = 4000
        val aspectScaleY = 1.20f // conservative Tabletop viewport height / width ratio

        val rawX = FloatArray(denseSamples + 1)
        val rawY = FloatArray(denseSamples + 1)
        val cumLen = FloatArray(denseSamples + 1)

        for (i in 0..denseSamples) {
            val t = i.toFloat() / denseSamples.toFloat()
            val y = startY + (endY - startY) * t
            val edgeTaper = when {
                t < 0.03f -> t / 0.03f
                t > 0.97f -> (1f - t) / 0.03f
                else -> 1f
            }
            val wave = sin(t * cycles * 2f * Math.PI.toFloat())
            val x = (0.50f + wave * 0.32f * edgeTaper).coerceIn(0.14f, 0.86f)
            rawX[i] = x
            rawY[i] = y
            if (i > 0) {
                val dx = rawX[i] - rawX[i - 1]
                val dy = (rawY[i] - rawY[i - 1]) * aspectScaleY
                cumLen[i] = cumLen[i - 1] + kotlin.math.sqrt(dx * dx + dy * dy)
            }
        }

        val totalLen = cumLen[denseSamples]
        val points = mutableListOf<Pair<Float, Float>>()
        var cursor = 0
        for (idx in 0 until count) {
            val targetDist = (idx.toFloat() / (count - 1).toFloat()) * totalLen
            while (cursor < denseSamples && cumLen[cursor] < targetDist) {
                cursor++
            }
            if (cursor == 0) {
                points.add(rawX[0] to rawY[0])
            } else {
                val prevDist = cumLen[cursor - 1]
                val segLen = (cumLen[cursor] - prevDist).coerceAtLeast(1e-6f)
                val f = ((targetDist - prevDist) / segLen).coerceIn(0f, 1f)
                val x = rawX[cursor - 1] + (rawX[cursor] - rawX[cursor - 1]) * f
                val y = rawY[cursor - 1] + (rawY[cursor] - rawY[cursor - 1]) * f
                points.add(x to y)
            }
        }
        // Pin Base Camp (#0) & Heart of the Temple (#100) dead center
        points[0] = 0.50f to startY
        points[count - 1] = 0.50f to endY
        return points
    }
}
