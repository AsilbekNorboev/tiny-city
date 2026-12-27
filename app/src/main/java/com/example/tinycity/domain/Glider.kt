package com.example.tinycity.domain

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max

/** Moves one thing smoothly: it follows [holdAt] while held, otherwise it hops to [rest] and drops. */
class Glider(var rest: Spot) {
    var holdAt: Spot? = null
    var x = rest.x
        private set
    var y = rest.y
        private set
    var z = rest.z
        private set
    private var fallSpeed = 0f

    val settled: Boolean
        get() = holdAt == null && fallSpeed == 0f && x == rest.x && y == rest.y && z == rest.z

    /** Appears at [rest] at once, without gliding there. */
    fun jumpToRest() {
        holdAt = null
        x = rest.x
        y = rest.y
        z = rest.z
        fallSpeed = 0f
    }

    /** A small jump on the spot. */
    fun hop() {
        if (settled) fallSpeed = -HOP_SPEED
    }

    fun advance(deltaSeconds: Float) {
        if (settled) return
        val dt = deltaSeconds.coerceIn(0f, MAX_STEP_SECONDS)
        holdAt?.let {
            x = ease(x, it.x, HOLD_RATE, dt)
            y = ease(y, it.y, HOLD_RATE, dt)
            z = ease(z, it.z, HOLD_RATE, dt)
            fallSpeed = 0f
            return
        }
        x = ease(x, rest.x, SETTLE_RATE, dt)
        z = ease(z, rest.z, SETTLE_RATE, dt)
        if (hypot(rest.x - x, rest.z - z) > DROP_WITHIN) {
            y = ease(y, rest.y + HOP, SETTLE_RATE, dt)
        } else {
            fallSpeed += GRAVITY * dt
            y = max(rest.y, y - fallSpeed * dt)
        }
        if (y == rest.y && abs(rest.x - x) < SNAP && abs(rest.z - z) < SNAP) {
            x = rest.x
            z = rest.z
            fallSpeed = 0f
        }
    }

    private fun ease(from: Float, to: Float, rate: Float, dt: Float): Float =
        to + (from - to) * exp(-rate * dt)

    private companion object {
        const val HOP = 0.05f
        const val HOP_SPEED = 0.42f
        const val HOLD_RATE = 22f
        const val SETTLE_RATE = 14f
        const val DROP_WITHIN = 0.012f
        const val GRAVITY = 3.5f
        const val SNAP = 0.0005f
        const val MAX_STEP_SECONDS = 0.05f
    }
}
