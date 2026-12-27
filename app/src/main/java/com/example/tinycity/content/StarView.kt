package com.example.tinycity.content

import com.example.tinycity.domain.Spot
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.sin

/** A chunky gold star that slowly swings from side to side. */
class StarView(toys: Toys) {
    val entity = grabbable(Spot(0f, 0f, 0f) to Vector3(0.09f, 0.09f, 0.05f)).apply { enabled = false }
    private val shape = toys.solid(ToyShapes.goldStar())
    private var clock = 0f

    init {
        entity.addChild(shape)
    }

    fun show(at: Spot, size: Float, deltaSeconds: Float) {
        clock += deltaSeconds
        entity.moveTo(at.x, at.y + 0.004f * sin(clock * 2f), at.z)
        shape.transform {
            scaleVector = Vector3(size, size, size)
            setEulerAngles(EulerAngles(0f, 25f * sin(clock * 1.5f), 0f))
        }
    }
}
