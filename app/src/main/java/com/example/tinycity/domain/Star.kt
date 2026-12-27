package com.example.tinycity.domain

import kotlin.math.exp

/**
 * The star that starts a new island. It must be lifted high and let go, so a stray pinch never clears a city.
 */
class Star {
    enum class Phase { HIDDEN, RESTING, HELD, FLYING }

    var phase = Phase.HIDDEN
        private set
    private var wanted = 0f

    /** How far it is above its place, in metres. */
    var lift = 0f
        private set

    /** 0 to 1 while it flies off and the old city disappears. */
    var gone = 0f
        private set

    fun show() {
        if (phase == Phase.HIDDEN) phase = Phase.RESTING
    }

    fun grab(): Boolean {
        if (phase != Phase.RESTING) return false
        phase = Phase.HELD
        wanted = lift
        return true
    }

    fun move(dy: Float) {
        if (phase == Phase.HELD) wanted = (wanted + dy).coerceIn(0f, MAX_LIFT)
    }

    /** True when it flies off. Otherwise it sinks back, and nothing changes. */
    fun release(): Boolean {
        if (phase != Phase.HELD) return false
        if (wanted < FLIES_ABOVE) {
            cancel()
            return false
        }
        phase = Phase.FLYING
        gone = 0f
        return true
    }

    fun cancel() {
        if (phase == Phase.HELD) phase = Phase.RESTING
    }

    /** True once, when the star is out of sight and the new island can begin. */
    fun advance(deltaSeconds: Float): Boolean {
        val dt = deltaSeconds.coerceIn(0f, MAX_STEP_SECONDS)
        when (phase) {
            Phase.HIDDEN -> Unit
            Phase.RESTING -> lift *= exp(-SINK_RATE * dt)
            Phase.HELD -> lift = wanted + (lift - wanted) * exp(-HOLD_RATE * dt)
            Phase.FLYING -> {
                gone += dt / FLIGHT_SECONDS
                lift += FLIGHT_SPEED * dt
                if (gone >= 1f) {
                    phase = Phase.HIDDEN
                    lift = 0f
                    gone = 0f
                    return true
                }
            }
        }
        return false
    }

    companion object {
        const val FLIES_ABOVE = 0.08f
        const val MAX_LIFT = 0.16f
        private const val HOLD_RATE = 22f
        private const val SINK_RATE = 8f
        private const val FLIGHT_SPEED = 0.7f
        private const val FLIGHT_SECONDS = 0.8f
        private const val MAX_STEP_SECONDS = 0.1f
    }
}