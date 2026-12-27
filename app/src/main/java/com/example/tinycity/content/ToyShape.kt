package com.example.tinycity.content

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Every colour of the solid things on the island. All shapes share one small picture made of these. */
enum class Paint(val red: Float, val green: Float, val blue: Float) {
    GRASS(0.36f, 0.68f, 0.30f), SOIL(0.55f, 0.38f, 0.25f), ROCK(0.45f, 0.40f, 0.38f), SHELF(0.50f, 0.36f, 0.24f),
    WALL(0.96f, 0.86f, 0.70f), BROWN(0.62f, 0.42f, 0.26f), RUG(0.75f, 0.25f, 0.28f), ORANGE(0.92f, 0.40f, 0.14f),
    DOOR(0.42f, 0.26f, 0.16f), WHITE(0.95f, 0.95f, 0.93f), RED(0.80f, 0.20f, 0.16f), HAY(0.93f, 0.78f, 0.30f),
    BLUE(0.22f, 0.48f, 0.90f), STONE(0.78f, 0.76f, 0.70f), LAWN(0.50f, 0.78f, 0.36f), WATER(0.30f, 0.66f, 0.90f),
    PINE(0.10f, 0.42f, 0.22f), LEAVES(0.16f, 0.52f, 0.22f), LIGHT_LEAVES(0.26f, 0.62f, 0.28f), BARK(0.45f, 0.30f, 0.18f),
    GREY(0.55f, 0.56f, 0.62f), DARK_GREY(0.32f, 0.33f, 0.38f), YELLOW(1f, 0.82f, 0.15f), APPLE(0.90f, 0.14f, 0.14f),
    SKIN(0.96f, 0.80f, 0.66f), EYE(0.13f, 0.10f, 0.10f),
    SHIRT_RED(0.85f, 0.25f, 0.30f), SHIRT_BLUE(0.25f, 0.45f, 0.85f), SHIRT_YELLOW(0.95f, 0.80f, 0.25f),
    SHIRT_PURPLE(0.60f, 0.35f, 0.75f), SHIRT_WHITE(0.95f, 0.95f, 0.95f), DOT(0.88f, 0.97f, 0.82f),
    STARLIGHT(1f, 0.90f, 0.55f), GOLD(1f, 0.76f, 0.12f), CLOUD(0.27f, 0.29f, 0.37f), RAIN(0.35f, 0.62f, 0.95f),
}

/**
 * Puts simple solids together into one shape, in metres. The headset draws one shape at a time,
 * so a building made of twenty small ones would cost as much as twenty buildings.
 */
class ToyShape {
    /** Three numbers for each corner. */
    val positions = mutableListOf<Float>()
    val normals = mutableListOf<Float>()

    /** One for each corner. */
    val paints = mutableListOf<Paint>()

    /** Three corners for each triangle, counterclockwise as seen from outside. */
    val triangles = mutableListOf<Int>()

    /** Turns a solid about its own middle: first [roll] about Z, then [pitch] about X, in degrees. Then puts it in place. */
    private class Pose(val x: Float, val y: Float, val z: Float, roll: Float, pitch: Float) {
        private val cr = cos(roll * PI.toFloat() / 180f)
        private val sr = sin(roll * PI.toFloat() / 180f)
        private val cp = cos(pitch * PI.toFloat() / 180f)
        private val sp = sin(pitch * PI.toFloat() / 180f)

        fun turned(a: Float, b: Float, c: Float): FloatArray {
            val x1 = a * cr - b * sr
            val y1 = a * sr + b * cr
            return floatArrayOf(x1, y1 * cp - c * sp, y1 * sp + c * cp)
        }
    }

    private fun corner(pose: Pose, paint: Paint, at: FloatArray, facing: FloatArray): Int {
        val p = pose.turned(at[0], at[1], at[2])
        positions += listOf(p[0] + pose.x, p[1] + pose.y, p[2] + pose.z)
        normals += pose.turned(facing[0], facing[1], facing[2]).toList()
        paints += paint
        return paints.size - 1
    }

    private fun triangle(a: Int, b: Int, c: Int) {
        triangles += listOf(a, b, c)
    }

    fun box(
        paint: Paint, x: Float, y: Float, z: Float, wide: Float, high: Float, deep: Float, roll: Float = 0f, pitch: Float = 0f,
    ) = apply {
        val pose = Pose(x, y, z, roll, pitch)
        val half = floatArrayOf(wide / 2f, high / 2f, deep / 2f)
        for (axis in 0..2) for (way in listOf(-1f, 1f)) {
            val u = (axis + 1) % 3
            val v = (axis + 2) % 3
            val facing = FloatArray(3).also { it[axis] = way }
            val corners = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f).map { (du, dv) ->
                val at = FloatArray(3)
                at[axis] = way * half[axis]
                // Going round the other way on the far side keeps the outside out.
                at[u] = du * way * half[u]
                at[v] = dv * half[v]
                corner(pose, paint, at, facing)
            }
            triangle(corners[0], corners[1], corners[2])
            triangle(corners[0], corners[2], corners[3])
        }
    }

    /** A flat triangle that faces the player. Give the corners counterclockwise. */
    fun sign(paint: Paint, z: Float, vararg corners: Pair<Float, Float>) = apply {
        val pose = Pose(0f, 0f, z, 0f, 0f)
        val (a, b, c) = corners.map { (x, y) -> corner(pose, paint, floatArrayOf(x, y, 0f), floatArrayOf(0f, 0f, 1f)) }
        triangle(a, b, c)
    }

    /** Upright. With a different [top] radius it narrows, and with 0 it is a cone. */
    fun cylinder(
        paint: Paint, x: Float, y: Float, z: Float, high: Float, radius: Float, top: Float = radius, sides: Int = 14, roll: Float = 0f,
    ) = apply {
        val pose = Pose(x, y, z, roll, 0f)
        val h = high / 2f
        val length = sqrt(high * high + (radius - top) * (radius - top))
        val out = high / length
        val up = (radius - top) / length
        val rings = (0..sides).map { i ->
            val angle = 2f * PI.toFloat() * i / sides
            val c = cos(angle)
            val s = sin(angle)
            val facing = floatArrayOf(c * out, up, s * out)
            corner(pose, paint, floatArrayOf(c * radius, -h, s * radius), facing) to
                corner(pose, paint, floatArrayOf(c * top, h, s * top), facing)
        }
        for (i in 0 until sides) {
            val (low, high1) = rings[i]
            val (nextLow, nextHigh) = rings[i + 1]
            if (radius > 0f) triangle(low, high1, nextLow)
            if (top > 0f) triangle(high1, nextHigh, nextLow)
        }
        for ((size, way) in listOf(radius to -1f, top to 1f)) {
            if (size <= 0f) continue
            val facing = floatArrayOf(0f, way, 0f)
            val middle = corner(pose, paint, floatArrayOf(0f, way * h, 0f), facing)
            val rim = (0..sides).map { i ->
                val angle = -way * 2f * PI.toFloat() * i / sides
                corner(pose, paint, floatArrayOf(cos(angle) * size, way * h, sin(angle) * size), facing)
            }
            for (i in 0 until sides) triangle(middle, rim[i], rim[i + 1])
        }
    }

    fun ball(paint: Paint, x: Float, y: Float, z: Float, radius: Float, sides: Int = 14) = apply {
        val pose = Pose(x, y, z, 0f, 0f)
        val rows = sides / 2
        val grid = (0..rows).map { row ->
            val down = PI.toFloat() * row / rows
            (0..sides).map { i ->
                val angle = 2f * PI.toFloat() * i / sides
                val facing = floatArrayOf(sin(down) * cos(angle), cos(down), sin(down) * sin(angle))
                corner(pose, paint, FloatArray(3) { facing[it] * radius }, facing)
            }
        }
        for (row in 0 until rows) for (i in 0 until sides) {
            if (row > 0) triangle(grid[row][i], grid[row][i + 1], grid[row + 1][i])
            if (row < rows - 1) triangle(grid[row][i + 1], grid[row + 1][i + 1], grid[row + 1][i])
        }
    }
}
