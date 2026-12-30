package com.example.engine

import com.example.domain.model.BoardTile
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.TileType
import kotlin.math.sin
import kotlin.random.Random

object BoardGenerator {
    const val TOTAL_TILES = 100
    const val SPRINT_TILES = 50
    const val WORLD_HEIGHT = 12.2f
    const val SPRINT_WORLD_HEIGHT = 6.6f

    fun worldHeightForGoal(goalTile: Int): Float =
        if (goalTile <= SPRINT_TILES) SPRINT_WORLD_HEIGHT else WORLD_HEIGHT

    /**
     * Generates a vertical scrolling S-curve expedition trail (101 nodes for Full 100 or 51 nodes for Sprint 50):
     * - Tile #0: Base Camp (bottom center)
     * - Middle tiles: balanced Red, Green, Blue — bound deterministically to unique named cards!
     * - Final tile (#50 or #100): Heart of the Emerald Temple (summit center)
     * Guarantees no 3 consecutive Red tiles AND constant arc-length spacing with zero overlap!
     */
    fun generateBoard(
        site: ExpeditionSite,
        seed: Long = System.currentTimeMillis(),
        goalTile: Int = TOTAL_TILES
    ): List<BoardTile> {
        val random = Random(seed)
        val clampedGoal = goalTile.coerceIn(20, TOTAL_TILES)
        val middleCount = clampedGoal - 1

        val redIds = TileEventRegistry.RED_EVENTS.shuffled(random).map { it.id }.toMutableList()
        val greenIds = TileEventRegistry.GREEN_EVENTS.shuffled(random).map { it.id }.toMutableList()
        val blueIds = TileEventRegistry.BLUE_EVENTS.shuffled(random).map { it.id }.toMutableList()

        // Fold site-exclusive Red & Green events near the front so they appear in BOTH Sprint 50 and Full 100!
        val siteExclusives = TileEventRegistry.SITE_EXCLUSIVE_EVENTS.filter { it.siteExclusiveId == site.id }
        siteExclusives.forEach { excl ->
            when (excl.color) {
                TileType.RED -> if (redIds.size > 3) {
                    val slot = random.nextInt(3, minOf(14, redIds.size))
                    redIds[slot] = excl.id
                }
                TileType.GREEN -> if (greenIds.size > 3) {
                    val slot = random.nextInt(3, minOf(14, greenIds.size))
                    greenIds[slot] = excl.id
                }
                else -> Unit
            }
        }

        val perColor = middleCount / 3
        val remainder = middleCount % 3
        val typePool = MutableList(perColor) { TileType.RED } +
            MutableList(perColor + if (remainder >= 2) 1 else 0) { TileType.GREEN } +
            MutableList(perColor + if (remainder >= 1) 1 else 0) { TileType.BLUE }
        val arranged = arrangeWithoutTripleRed(typePool.toMutableList(), random)

        // Make sure the very first tile isn't a harsh Red hazard
        if (arranged.first() == TileType.RED) {
            val swap = arranged.indexOfFirst { it == TileType.GREEN }.takeIf { it > 0 } ?: 1
            val tmp = arranged[0]
            arranged[0] = arranged[swap]
            arranged[swap] = tmp
        }

        val worldH = worldHeightForGoal(clampedGoal)
        val cycles = if (clampedGoal <= SPRINT_TILES) 1.75f else 3.5f
        val coords = computeVerticalSCurveCoordinates(clampedGoal + 1, worldH, cycles)

        var rCursor = 0
        var gCursor = 0
        var bCursor = 0

        val campGates = setOf(25, 50, 75).filter { it < clampedGoal }.toSet()

        return (0..clampedGoal).map { index ->
            val type = when {
                index == 0 -> TileType.START
                index == clampedGoal -> TileType.TEMPLE
                index in campGates -> TileType.CAMP
                else -> arranged[index - 1]
            }
            val eventId = when (type) {
                TileType.RED -> redIds[rCursor++ % redIds.size]
                TileType.GREEN -> greenIds[gCursor++ % greenIds.size]
                TileType.BLUE -> blueIds[bCursor++ % blueIds.size]
                TileType.START -> "START_0"
                TileType.TEMPLE -> "TEMPLE_$clampedGoal"
                TileType.CAMP -> "CAMP_$index"
            }
            val zoneIndex = if (clampedGoal <= SPRINT_TILES) {
                if (index >= 26) 3 else 0
            } else {
                when {
                    index >= 76 -> 3
                    index >= 51 -> 2
                    index >= 26 -> 1
                    else -> 0
                }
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
     * Produces a tall, generously spaced vertical S-curve resampled by CONSTANT ARC LENGTH
     * across [worldHeight] with [cycles] graceful switchback cycles.
     */
    private fun computeVerticalSCurveCoordinates(
        count: Int,
        worldHeight: Float,
        cycles: Float
    ): List<Pair<Float, Float>> {
        val startY = worldHeight - 0.24f
        val endY = 0.24f
        val denseSamples = if (count <= 55) 2200 else 4000
        val aspectScaleY = 1.20f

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
        // Pin Base Camp (#0) & Heart of the Temple (#goal) dead center
        points[0] = 0.50f to startY
        points[count - 1] = 0.50f to endY
        return points
    }
}
