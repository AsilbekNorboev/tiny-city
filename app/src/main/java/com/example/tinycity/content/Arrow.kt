package com.example.tinycity.content

import com.example.tinycity.domain.Spot
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.EulerAngles
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** The bouncing arrow of the tutorial. It cannot be pinched, so it is never in the way. */
class Arrow {
    /** Its origin is the tip, and it points down. */
    val entity = Entity().apply { enabled = false }
    private var at: Spot? = null
    private var clock = 0f

    init {
        val pink = flat(1f, 0.20f, 0.55f)
        entity.addChild(ModelEntity(MeshResource.createCone(HEAD_M, 0.017f), pink).apply {
            moveTo(0f, HEAD_M / 2f, 0f)
            transform { setEulerAngles(EulerAngles(180f, 0f, 0f)) }
        })
        entity.addChild(ModelEntity(MeshResource.createCylinder(SHAFT_M, 0.006f), pink).apply {
            moveTo(0f, HEAD_M + SHAFT_M / 2f, 0f)
        })
    }

    /** Slides to [tip], so the eye can follow it to the next thing. [sideways] points right instead of down. */
    fun show(tip: Spot?, sideways: Boolean, deltaSeconds: Float) {
        entity.setShown(tip != null)
        if (tip == null) {
            at = null
            return
        }
        clock += deltaSeconds
        val from = at ?: tip
        val keep = exp(-SLIDE_RATE * deltaSeconds)
        val now = Spot(tip.x + (from.x - tip.x) * keep, tip.y + (from.y - tip.y) * keep, tip.z + (from.z - tip.z) * keep)
        at = now
        val back = BOUNCE_M * abs(sin(clock * BOUNCE_RATE))
        if (sideways) entity.moveTo(now.x - back, now.y, now.z) else entity.moveTo(now.x, now.y + back, now.z)
        entity.transform { setEulerAngles(EulerAngles(0f, 0f, if (sideways) 90f else 0f)) }
    }

    private companion object {
        const val HEAD_M = 0.022f
        const val SHAFT_M = 0.024f
        const val BOUNCE_M = 0.012f
        const val BOUNCE_RATE = 4f
        const val SLIDE_RATE = 9f
    }
}