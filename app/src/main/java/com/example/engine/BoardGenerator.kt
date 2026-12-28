package com.example.engine

import com.example.domain.model.BoardTile
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.TileType
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object BoardGenerator {
    const val TOTAL_TILES = 60

    /**
     * Generates a balanced 60-tile carved spiral board (0 = Base Camp, 1..59 = Event Tiles, 60 = Temple).
     * Guarantees no 3 identical Red tiles appear consecutively.
     */
    fun generateBoard(site: ExpeditionSite, seed: Long = System.currentTimeMillis()): List<BoardTile> {
        val random = Random(seed)
        val pool = mutableListOf<TileType>()
        repeat(site.redBias) { pool.add(TileType.RED) }
        repeat(site.greenBias) { pool.add(TileType.GREEN) }
        repeat(site.blueBias) { pool.add(TileType.BLUE) }
        val remaining = (TOTAL_TILES - 1) - pool.size
        repeat(remaining.coerceAtLeast(0)) { pool.add(TileType.CAMP) }

        val arranged = arrangeWithoutTripleRed(pool, random)
        val coords = computeSpiralCoordinates(TOTAL_TILES + 1)

        return (0..TOTAL_TILES).map { index ->
            val type = when (index) {
                0 -> TileType.START
                TOTAL_TILES -> TileType.TEMPLE
                else -> arranged[index - 1]
            }
            val (x, y) = coords[index]
            BoardTile(
                index = index,
                type = type,
                normX = x,
                normY = y,
                emblemIndex = (index + random.nextInt(3)) % 3
            )
        }
    }

    private fun arrangeWithoutTripleRed(source: MutableList<TileType>, random: Random): List<TileType> {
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
     * Generates a clean square-rounded Archimedean spiral in normalized 0..1 space,
     * starting along the outer bottom edge and converging gracefully into the center temple.
     */
    private fun computeSpiralCoordinates(count: Int): List<Pair<Float, Float>> {
        val points = mutableListOf<Pair<Float, Float>>()
        val totalTurns = 2.65f
        val startRadius = 0.455f
        val endRadius = 0.145f
        val startAngle = Math.PI.toFloat() * 0.62f

        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1).toFloat()
            val eased = t * 0.92f + t * t * 0.08f
            val angle = startAngle + eased * totalTurns * 2f * Math.PI.toFloat()
            val radius = startRadius + (endRadius - startRadius) * t

            // Blend circle with soft rounded-square contour to match carved wooden tabletop frame
            val cx = cos(angle)
            val sy = sin(angle)
            val maxAbs = maxOf(kotlin.math.abs(cx), kotlin.math.abs(sy)).coerceAtLeast(0.001f)
            val squareBlend = 0.38f * (1f - t * 0.7f)
            val rx = cx * (1f - squareBlend) + (cx / maxAbs) * squareBlend
            val ry = sy * (1f - squareBlend) + (sy / maxAbs) * squareBlend

            val x = (0.5f + rx * radius).coerceIn(0.055f, 0.945f)
            val y = (0.5f + ry * radius).coerceIn(0.055f, 0.945f)
            points.add(x to y)
        }
        // Center Tile 60 precisely in the Temple heart
        points[count - 1] = 0.5f to 0.5f
        return points
    }
}
