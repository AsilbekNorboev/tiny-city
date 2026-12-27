package com.example.tinycity.content

import com.example.tinycity.domain.BuildingKind
import com.example.tinycity.domain.Need
import com.example.tinycity.domain.Sizes
import com.example.tinycity.domain.Spot
import com.example.tinycity.domain.Tree
import kotlin.math.cos
import kotlin.math.sin

/**
 * How everything on the island looks. Chunky and toy-like, and easy to swap for real models later.
 * People stand on the front half of a flat top at [Sizes.BUILDING_HEIGHT], so anything taller goes at the back.
 */
object ToyShapes {
    private const val SIZE = Sizes.BUILDING
    private const val HIGH = Sizes.BUILDING_HEIGHT

    /** Just in front of the front wall. */
    private const val FRONT = SIZE / 2f + 0.0005f

    fun building(kind: BuildingKind): ToyShape = when (kind) {
        BuildingKind.HOUSE -> openHouse()
        BuildingKind.FARM -> farm()
        BuildingKind.SHOP -> shop()
        BuildingKind.PARK -> park()
        BuildingKind.POWER -> powerStation()
    }

    /** The windows of a building, which are a shape of their own because they light up at night. */
    fun windows(kind: BuildingKind): ToyShape? = when (kind) {
        BuildingKind.HOUSE -> houseWindows()
        BuildingKind.SHOP -> ToyShape().box(Paint.WHITE, -0.010f, 0.015f, FRONT, 0.028f, 0.017f, 0.002f)
        else -> null
    }

    /** While there is room, the roof is flat, in two steps for up to four people. */
    private fun openHouse() = ToyShape()
        .box(Paint.WALL, 0f, (HIGH - 0.004f) / 2f, 0f, SIZE, HIGH - 0.004f, SIZE)
        .box(Paint.ORANGE, 0f, HIGH - 0.002f, 0f, SIZE + 0.003f, 0.004f, SIZE + 0.003f)
        .box(Paint.WALL, 0f, HIGH + 0.008f, -SIZE / 4f, SIZE, 0.016f, SIZE / 2f)
        .box(Paint.ORANGE, 0f, HIGH + Sizes.BACK_STEP - 0.002f, -SIZE / 4f, SIZE + 0.003f, 0.004f, SIZE / 2f + 0.003f)
        .door()

    fun houseWindows() = ToyShape().apply {
        for (x in listOf(-0.018f, 0.018f)) box(Paint.WHITE, x, 0.030f, FRONT, 0.013f, 0.013f, 0.002f)
    }

    private fun ToyShape.door() = box(Paint.DOOR, 0f, 0.012f, FRONT, 0.012f, 0.024f, 0.002f)

    /** A full house without its lid. */
    fun room(): ToyShape {
        val edge = SIZE / 2f - HouseView.THICK / 2f
        return ToyShape()
            // Between the walls, or it would flicker through them.
            .box(Paint.BROWN, 0f, HouseView.FLOOR / 2f, 0f, SIZE - 2 * HouseView.THICK, HouseView.FLOOR, SIZE - 2 * HouseView.THICK)
            .box(Paint.BROWN, 0f, (HouseView.FLOOR + HouseView.STEP) / 2f, -0.014f, SIZE - 2 * HouseView.THICK, HouseView.STEP - HouseView.FLOOR, 0.026f)
            .box(Paint.RUG, 0f, HouseView.FLOOR + 0.0004f, 0.014f, 0.044f, 0.0008f, 0.022f)
            .box(Paint.WALL, -edge, HIGH / 2f, 0f, HouseView.THICK, HIGH, SIZE)
            .box(Paint.WALL, edge, HIGH / 2f, 0f, HouseView.THICK, HIGH, SIZE)
            .box(Paint.WALL, 0f, HIGH / 2f, -edge, SIZE, HIGH, HouseView.THICK)
    }

    /** The roof and the front wall of a full house. */
    fun lid(): ToyShape {
        val edge = SIZE / 2f - HouseView.THICK / 2f
        val shape = ToyShape().box(Paint.WALL, 0f, HIGH / 2f, edge, SIZE, HIGH, HouseView.THICK).door()
        // The pointed end of the roof, filled in with shorter and shorter strips.
        listOf(0.050f, 0.034f, 0.017f).forEachIndexed { i, wide ->
            shape.box(Paint.WALL, 0f, HIGH + 0.003f + i * 0.0055f, edge, wide, 0.006f, HouseView.THICK)
        }
        for (way in listOf(-1f, 1f)) {
            shape.box(Paint.ORANGE, way * 0.0165f, HIGH + 0.011f, 0f, 0.040f, 0.004f, 0.068f, roll = -way * 32f)
        }
        return shape
    }

    /** A red barn with hay on top, a big white door and a silo. */
    private fun farm() = ToyShape()
        .box(Paint.RED, 0f, 0.0225f, 0f, SIZE, 0.045f, SIZE)
        .box(Paint.HAY, 0f, 0.0475f, 0f, SIZE + 0.003f, 0.005f, SIZE + 0.003f)
        .box(Paint.WHITE, 0f, 0.0155f, FRONT, 0.030f, 0.031f, 0.002f)
        .box(Paint.RED, 0f, 0.0140f, FRONT + 0.0006f, 0.024f, 0.026f, 0.002f)
        .box(Paint.WHITE, 0f, 0.0140f, FRONT + 0.0012f, 0.003f, 0.033f, 0.002f, roll = 42f)
        .box(Paint.WHITE, 0f, 0.0140f, FRONT + 0.0014f, 0.003f, 0.033f, 0.002f, roll = -42f)
        .cylinder(Paint.STONE, -0.019f, HIGH + 0.0075f, -0.017f, 0.015f, 0.011f)
        .cylinder(Paint.RED, -0.019f, HIGH + 0.0195f, -0.017f, 0.009f, 0.0122f, top = 0f)
        .cylinder(Paint.HAY, 0.013f, HIGH + 0.008f, -0.018f, 0.024f, 0.008f, roll = 90f)

    /** Blue, with a striped awning over the window and a sign with a shopping bag. */
    private fun shop() = ToyShape()
        .box(Paint.BLUE, 0f, 0.0225f, 0f, SIZE, 0.045f, SIZE)
        .box(Paint.WHITE, 0f, 0.0475f, 0f, SIZE + 0.003f, 0.005f, SIZE + 0.003f)
        .box(Paint.WHITE, 0.017f, 0.0120f, FRONT, 0.013f, 0.024f, 0.002f)
        .apply {
            repeat(6) { i ->
                box(if (i % 2 == 0) Paint.RED else Paint.WHITE, -0.025f + i * 0.010f, 0.0325f, 0.0305f, 0.010f, 0.002f, 0.009f, pitch = 35f)
            }
        }
        .box(Paint.WHITE, 0f, HIGH + 0.015f, -0.020f, 0.034f, 0.030f, 0.004f)
        .box(Paint.BLUE, 0f, HIGH + 0.013f, -0.0175f, 0.015f, 0.012f, 0.002f)
        .box(Paint.BLUE, 0f, HIGH + 0.0225f, -0.0175f, 0.009f, 0.002f, 0.002f)
        .box(Paint.BLUE, -0.0035f, HIGH + 0.0205f, -0.0175f, 0.002f, 0.004f, 0.002f)
        .box(Paint.BLUE, 0.0035f, HIGH + 0.0205f, -0.0175f, 0.002f, 0.004f, 0.002f)

    /** Low, because nobody has to stand on it: a lawn with a pond, a bench and trees. */
    private fun park() = ToyShape()
        .box(Paint.STONE, 0f, 0.0030f, 0f, 0.062f, 0.006f, 0.062f)
        .box(Paint.LAWN, 0f, 0.0060f, 0f, 0.056f, 0.004f, 0.056f)
        .cylinder(Paint.STONE, 0.013f, 0.0082f, 0.012f, 0.002f, 0.0135f, sides = 18)
        .cylinder(Paint.WATER, 0.013f, 0.0088f, 0.012f, 0.002f, 0.0115f, sides = 18)
        .cylinder(Paint.BARK, -0.014f, 0.0130f, -0.012f, 0.012f, 0.003f)
        .cylinder(Paint.PINE, -0.014f, 0.0270f, -0.012f, 0.022f, 0.0135f, top = 0f)
        .cylinder(Paint.PINE, -0.014f, 0.0400f, -0.012f, 0.018f, 0.0095f, top = 0f)
        .cylinder(Paint.BARK, 0.015f, 0.0150f, -0.015f, 0.016f, 0.0028f)
        .ball(Paint.LIGHT_LEAVES, 0.015f, 0.0320f, -0.015f, 0.0125f)
        .box(Paint.BROWN, -0.013f, 0.0140f, 0.015f, 0.021f, 0.002f, 0.007f)
        .box(Paint.BROWN, -0.013f, 0.0190f, 0.0112f, 0.021f, 0.007f, 0.0018f)
        .box(Paint.DARK_GREY, -0.021f, 0.0105f, 0.015f, 0.002f, 0.006f, 0.006f)
        .box(Paint.DARK_GREY, -0.005f, 0.0105f, 0.015f, 0.002f, 0.006f, 0.006f)

    /** Grey, with a lightning bolt, a chimney and the same light bulb as the icon that asks for it. */
    private fun powerStation() = ToyShape()
        .box(Paint.GREY, 0f, 0.0225f, 0f, SIZE, 0.045f, SIZE)
        .box(Paint.DARK_GREY, 0f, 0.0475f, 0f, SIZE + 0.003f, 0.005f, SIZE + 0.003f)
        .box(Paint.DOOR, -0.018f, 0.0120f, FRONT, 0.013f, 0.024f, 0.002f)
        .sign(Paint.YELLOW, FRONT + 0.001f, 0.0135f to 0.0400f, 0.0010f to 0.0215f, 0.0115f to 0.0215f)
        .sign(Paint.YELLOW, FRONT + 0.001f, 0.0065f to 0.0060f, 0.0190f to 0.0245f, 0.0085f to 0.0245f)
        // Far apart, so two workers in front do not hide them.
        .cylinder(Paint.STONE, -0.021f, HIGH + 0.012f, -0.017f, 0.024f, 0.0085f, top = 0.0065f)
        .cylinder(Paint.RED, -0.021f, HIGH + 0.019f, -0.017f, 0.005f, 0.0076f, top = 0.0074f)
        .cylinder(Paint.DARK_GREY, 0.020f, HIGH + 0.003f, -0.017f, 0.006f, 0.0055f)
        .ball(Paint.YELLOW, 0.020f, HIGH + 0.013f, -0.017f, 0.0095f)

    /** Two small eyes show which way a person faces. */
    fun person(shirt: Paint): ToyShape {
        val body = Sizes.PERSON_HEIGHT - HEAD_RADIUS * 1.6f
        val head = Sizes.PERSON_HEIGHT - HEAD_RADIUS
        return ToyShape()
            .cylinder(shirt, 0f, body / 2f, 0f, body, 0.010f, sides = 16)
            .ball(Paint.SKIN, 0f, head, 0f, HEAD_RADIUS, sides = 16)
            .ball(Paint.EYE, -0.0035f, head + 0.0015f, 0.0088f, 0.0014f, sides = 6)
            .ball(Paint.EYE, 0.0035f, head + 0.0015f, 0.0088f, 0.0014f, sides = 6)
    }

    /** The top of the grass is at 0. The tray's [shelves] belong to it. */
    fun island(radius: Float, shelves: List<Spot>, shelf: Float) = ToyShape()
        .cylinder(Paint.GRASS, 0f, -0.015f, 0f, 0.03f, radius, sides = 56)
        .cylinder(Paint.SOIL, 0f, -0.055f, 0f, 0.05f, radius * 0.92f, sides = 40)
        .cylinder(Paint.ROCK, 0f, -0.180f, 0f, 0.20f, 0f, top = radius * 0.86f, sides = 24)
        .apply { shelves.forEach { box(Paint.SHELF, it.x, it.y - 0.005f, it.z, shelf, 0.01f, shelf) } }

    fun nightSky(at: List<Spot>) = ToyShape().apply { at.forEach { ball(Paint.STARLIGHT, it.x, it.y, it.z, 0.0045f, sides = 10) } }

    /** A chunky star with five points. */
    fun goldStar() = ToyShape().ball(Paint.GOLD, 0f, 0f, 0f, 0.016f, sides = 18).apply {
        repeat(5) { i ->
            val turn = i * 72f
            val radians = Math.toRadians(turn.toDouble()).toFloat()
            cylinder(Paint.GOLD, -sin(radians) * 0.024f, cos(radians) * 0.024f, 0f, 0.032f, 0.013f, top = 0f, sides = 18, roll = turn)
        }
    }

    /** Its origin is the middle of the cloud. */
    fun stormCloud() = ToyShape()
        .ball(Paint.CLOUD, 0f, 0.010f, 0f, 0.036f, sides = 20)
        .ball(Paint.CLOUD, -0.038f, 0f, 0.004f, 0.027f, sides = 18)
        .ball(Paint.CLOUD, 0.040f, 0.002f, 0f, 0.029f, sides = 18)
        .ball(Paint.CLOUD, -0.016f, -0.004f, 0.022f, 0.026f, sides = 18)
        .ball(Paint.CLOUD, 0.020f, -0.005f, 0.020f, 0.024f, sides = 18)
        .ball(Paint.CLOUD, 0.012f, 0.006f, -0.024f, 0.028f, sides = 18)

    /** The drops that fall together as one of [of] showers. Drops next to each other are never at the same height. */
    fun shower(number: Int, of: Int, drops: Int) = ToyShape().apply {
        for (i in number until drops step of) {
            cylinder(Paint.RAIN, (i % 5 - 2) * 0.024f, -0.004f * (i / of), (i / of % 3 - 1) * 0.028f, 0.014f, 0.0012f, sides = 6)
        }
    }

    /** Three bits of paper that flutter down together. */
    fun confetti(number: Int) = ToyShape().apply {
        repeat(3) { i ->
            val angle = 2.1f * i + number
            val paint = PAPER[(number + i * 2) % PAPER.size]
            box(paint, 0.013f * cos(angle), 0.002f * (i - 1), 0.013f * sin(angle), 0.007f, 0.0006f, 0.005f, roll = 25f * (i - 1))
        }
    }

    /** Shows where buildings can go. */
    fun dots(at: List<Spot>) = ToyShape().apply {
        at.forEach { cylinder(Paint.DOT, it.x, 0.001f, it.z, 0.001f, 0.004f, sides = 10) }
    }

    /** With so many apples, spread over the front, where the player looks. */
    fun tree(apples: Int) = ToyShape()
        .cylinder(Paint.BARK, 0f, 0.0275f, 0f, 0.055f, 0.006f)
        .ball(Paint.LEAVES, 0f, 0.080f, 0f, 0.030f, sides = 18)
        .ball(Paint.LIGHT_LEAVES, -0.017f, 0.066f, 0.006f, 0.022f, sides = 16)
        .ball(Paint.LIGHT_LEAVES, 0.018f, 0.068f, 0.002f, 0.022f, sides = 16)
        .apply {
            repeat(minOf(apples, Tree.MAX_FRUIT)) { i ->
                val across = -1.15f + 2.3f * (i % 4) / 3f
                val up = -0.45f + 0.55f * (i / 4)
                ball(Paint.APPLE, 0.034f * sin(across) * cos(up), 0.074f + 0.030f * sin(up), 0.034f * cos(across) * cos(up), 0.0065f, sides = 10)
            }
        }

    /** A small object for each need, to float over someone's head. Shapes differ as well as colours. */
    fun wish(need: Need): ToyShape = when (need) {
        Need.HOME -> ToyShape()
            .box(Paint.WALL, 0f, 0.005f, 0f, 0.016f, 0.010f, 0.013f)
            // A box on its corner makes a pointed roof.
            .box(Paint.ORANGE, 0f, 0.011f, 0f, 0.0125f, 0.0125f, 0.010f, roll = 45f)
            .box(Paint.DOOR, 0f, 0.003f, 0f, 0.004f, 0.006f, 0.0136f)
        Need.FOOD -> ToyShape().ball(Paint.APPLE, 0f, 0.0085f, 0f, 0.0085f).cylinder(Paint.BARK, 0f, 0.019f, 0f, 0.006f, 0.0013f)
        Need.JOB -> ToyShape()
            .cylinder(Paint.BROWN, 0f, 0.008f, 0f, 0.016f, 0.002f)
            .box(Paint.DARK_GREY, 0f, 0.0175f, 0f, 0.018f, 0.007f, 0.007f)
        Need.POWER -> ToyShape().cylinder(Paint.GREY, 0f, 0.003f, 0f, 0.006f, 0.004f).ball(Paint.YELLOW, 0f, 0.0125f, 0f, 0.008f)
        Need.SHOP -> ToyShape()
            .box(Paint.BLUE, 0f, 0.007f, 0f, 0.016f, 0.014f, 0.008f)
            .box(Paint.WHITE, 0f, 0.0165f, 0f, 0.008f, 0.005f, 0.0015f)
        Need.PARK -> ToyShape()
            .cylinder(Paint.BARK, 0f, 0.003f, 0f, 0.006f, 0.002f)
            .cylinder(Paint.PINE, 0f, 0.014f, 0f, 0.016f, 0.009f, top = 0f)
    }

    private const val HEAD_RADIUS = 0.010f
    private val PAPER = listOf(Paint.APPLE, Paint.YELLOW, Paint.WATER, Paint.LAWN, Paint.WHITE)
}
