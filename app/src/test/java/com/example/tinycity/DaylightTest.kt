package com.example.tinycity

import com.example.tinycity.domain.Daylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DaylightTest {
    private val fullDay = Daylight.DAY_SECONDS + Daylight.NIGHT_SECONDS

    @Test fun aGameStartsInFullDaylight() {
        val day = Daylight()
        assertTrue(day.isDay)
        assertEquals(1f, day.brightness, 1e-4f)
    }

    @Test fun nightFollowsDayAndDayFollowsNight() {
        val day = Daylight()
        day.advance(Daylight.DAY_SECONDS)
        assertTrue(!day.isDay)
        day.advance(Daylight.NIGHT_SECONDS / 2f - Daylight.MORNING)
        assertEquals("the middle of the night", 0f, day.brightness, 1e-4f)
        day.advance(fullDay / 2f)
        assertTrue(day.isDay)
    }

    @Test fun theLightNeverJumps() {
        val day = Daylight(0f)
        var last = day.brightness
        repeat((3 * fullDay * 50).toInt()) {
            day.advance(0.02f)
            assertTrue(abs(day.brightness - last) < 0.01f)
            assertTrue(day.brightness in 0f..1f && day.crossed in 0f..1f && day.glow in 0f..1f)
            last = day.brightness
        }
    }

    @Test fun lightIsOrangeOnlyAroundSunset() {
        val day = Daylight(Daylight.DAY_SECONDS - 0.01f)
        assertEquals(1f, day.glow, 0.01f)
        assertEquals(0f, Daylight().glow, 1e-4f)
    }
}
