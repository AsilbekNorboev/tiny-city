package com.example.tinycity

import com.example.tinycity.content.statusOf
import com.example.tinycity.domain.*
import org.junit.Assert.*
import org.junit.Test

class StarTest {
    private val star = Star()
    private fun wait(seconds: Float): Int = (0..(seconds * 72).toInt()).count { star.advance(1f / 72f) }
    private fun lift(by: Float) { star.show(); star.grab(); repeat(10) { star.move(by / 10f); wait(0.02f) } }

    @Test fun liftedHighItStartsOneNewIslandAndHides() {
        lift(0.10f); assertTrue(star.release()); assertEquals("once", 1, wait(3f)); assertEquals(Star.Phase.HIDDEN, star.phase)
        star.show(); assertTrue("ready for the next win", star.grab())
    }

    @Test fun aTapOrASmallLiftChangesNothing() {
        for (by in listOf(0f, 0.03f, 0.07f, -0.2f)) {
            lift(by); assertFalse("$by", star.release()); assertEquals(0, wait(2f)); assertEquals(0f, star.lift, 0.001f)
        }
    }

    @Test fun losingItPutsItBackAndItCannotBeGrabbedInFlight() {
        lift(0.12f); star.cancel(); assertFalse(star.release()); assertEquals(0, wait(2f))
        lift(0.12f); star.release(); assertFalse(star.grab())
    }

    @Test fun itCannotBeGrabbedWhileHidden() = assertFalse(star.grab())

    @Test fun aFullIslandSaysHowToStartAgain() {
        val city = City(IslandGrid(Sizes.CELL, 0.25f))
        while (!city.isFull) { while (city.deliveries == 0) city.advance(0.1f); city.place(BuildingKind.PARK, city.grid.cells.first(city::isFree)) }
        assertEquals("The island is full. Move people, or lift the star", statusOf(city).wish)
    }
}