package com.example.tinycity.domain

import kotlin.math.min

/**
 * Day and night over the island. It is only for looks: the city's rules are the same at any hour.
 * Time starts in the morning, with the first building.
 */
class Daylight(startAt: Float = MORNING) {
    private var clock = startAt

    fun advance(deltaSeconds: Float) {
        clock = (clock + deltaSeconds.coerceAtLeast(0f)) % (DAY_SECONDS + NIGHT_SECONDS)
    }

    val isDay: Boolean get() = clock < DAY_SECONDS

    /** How far the sun, or at night the moon, has crossed the sky: 0 as it rises, 1 as it sets. */
    val crossed: Float
        get() = if (isDay) clock / DAY_SECONDS else (clock - DAY_SECONDS) / NIGHT_SECONDS

    /** 1 by day and 0 by night, with a slow change around sunrise and sunset. */
    val brightness: Float
        get() {
            val length = if (isDay) DAY_SECONDS else NIGHT_SECONDS
            val fromHorizon = min(crossed, 1f - crossed) * length
            val half = 0.5f * min(fromHorizon / TWILIGHT_SECONDS, 1f)
            return if (isDay) 0.5f + half else 0.5f - half
        }

    /** 1 at sunrise and sunset, when the light is orange, and 0 the rest of the time. */
    val glow: Float get() = 1f - 2f * kotlin.math.abs(brightness - 0.5f)

    companion object {
        const val DAY_SECONDS = 45f
        const val NIGHT_SECONDS = 25f
        const val TWILIGHT_SECONDS = 4f
        const val MORNING = 6f

        /** For testing: a little before sunset. */
        const val EVENING = DAY_SECONDS - 16f
    }
}
