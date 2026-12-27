package com.example.tinycity.content

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Bits of coloured paper that burst from the middle of the island and flutter down. */
class Confetti(toys: Toys) {
    val entity = Entity().apply { enabled = false }

    private class Bit(val entity: Entity, val out: Float, val angle: Float, val up: Float, val spin: Float)

    private val bits: List<Bit>
    private var age = LASTS_S

    init {
        val random = Random(5)
        bits = List(COUNT) { i ->
            Bit(
                toys.bright(ToyShapes.confetti(i)).also(entity::addChild),
                out = 0.06f + 0.22f * random.nextFloat(),
                angle = random.nextFloat() * 6.283f,
                up = 0.45f + 0.35f * random.nextFloat(),
                spin = 6f + 6f * random.nextFloat(),
            )
        }
    }

    fun burst() {
        age = 0f
    }

    fun stop() {
        age = LASTS_S
    }

    fun advance(deltaSeconds: Float) {
        entity.setShown(age < LASTS_S)
        if (age >= LASTS_S) return
        age += deltaSeconds
        val size = min(1f, max(0f, (LASTS_S - age) / 0.6f))
        for (bit in bits) {
            // Up fast, then down slowly, as paper does.
            val top = bit.up * bit.up / (2f * UP_BRAKE)
            val rise = bit.up / UP_BRAKE
            // Once it lies on the grass, it stays there.
            val lands = rise + (top + START_Y - ON_GRASS_Y) / FALL_SPEED
            val t = min(age, lands)
            // It flutters on the way and comes down flat, or part of it would end up under the grass.
            val tilt = FLUTTER_DEGREES * min(1f, (lands - t) / FLATTEN_S)
            val y = if (t < rise) bit.up * t - UP_BRAKE * t * t / 2f else top - FALL_SPEED * (t - rise)
            val reach = bit.out * min(1f, t / 0.9f)
            val sway = 0.012f * sin(t * 5f + bit.angle)
            bit.entity.moveTo(cos(bit.angle) * reach + sway, START_Y + y, sin(bit.angle) * reach)
            bit.entity.transform {
                scaleVector = Vector3(size, size, size)
                setEulerAngles(EulerAngles(tilt * sin(t * bit.spin), bit.angle * 57f, tilt * cos(t * bit.spin * 0.7f)))
            }
        }
    }

    private companion object {
        const val COUNT = 16
        const val LASTS_S = 4.5f
        const val UP_BRAKE = 1.2f
        const val FALL_SPEED = 0.09f
        const val FLUTTER_DEGREES = 50f
        const val FLATTEN_S = 0.4f
        const val START_Y = 0.06f
        const val ON_GRASS_Y = 0.003f
    }
}