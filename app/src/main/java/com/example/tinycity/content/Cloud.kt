package com.example.tinycity.content

import com.example.tinycity.domain.Spot
import com.pico.spatial.core.math.Vector3

/** The storm cloud and its rain. Create and use on the main thread. */
class Cloud(toys: Toys) {
    /** Its origin is the middle of the cloud. */
    val entity = grabbable(Spot(0f, 0f, 0f) to Vector3(0.16f, 0.09f, 0.12f)).apply { enabled = false }
    private val showers = List(SHOWERS) { toys.bright(ToyShapes.shower(it, of = SHOWERS, drops = DROPS)) }
    private var time = 0f

    init {
        entity.addChild(toys.solid(ToyShapes.stormCloud()))
        showers.forEach(entity::addChild)
    }

    fun show(x: Float, y: Float, z: Float, size: Float, raining: Boolean, deltaSeconds: Float) {
        time += deltaSeconds
        entity.moveTo(x, y, z)
        entity.transform { scaleVector = Vector3(size, size, size) }
        showers.forEachIndexed { i, shower ->
            shower.setShown(raining)
            // Each shower starts at its own moment and falls from the cloud to the ground.
            val fallen = (time * 1.6f + i.toFloat() / SHOWERS) % 1f
            if (raining) shower.moveTo(0f, -0.035f - fallen * (y - 0.045f).coerceAtLeast(0f), 0f)
        }
    }

    private companion object {
        const val DROPS = 15
        const val SHOWERS = 5
    }
}
