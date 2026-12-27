package com.example.tinycity

import com.example.tinycity.domain.*
import com.example.tinycity.domain.Storm.Phase
import org.junit.Assert.*
import org.junit.Test

class StormTest {
    private val frame = 1f / 72f
    private val storm = Storm(firstAfter = 1f, every = 2f)
    private fun wait(seconds: Float) = repeat((seconds / frame).toInt() + 1) { storm.advance(frame, true) }
    private fun arrive() { wait(1.1f); while (storm.phase != Phase.OVER) wait(0.1f); wait(1f) }

    /** Moves the held cloud at a steady speed, in metres per second. */
    private fun swipe(x: Float, y: Float, z: Float, seconds: Float) =
        repeat((seconds / frame).toInt()) { storm.move(x * frame, y * frame, z * frame); storm.advance(frame, true) }

    @Test fun itWaitsForTheGameThenComesAndStays() {
        repeat(5000) { storm.advance(frame, false) }
        assertEquals(Phase.AWAY, storm.phase)
        arrive(); wait(60f)
        assertTrue(storm.overIsland)
        assertEquals(Storm.HOME.y, storm.at.y, 0.001f)
    }

    @Test fun aFastSwipeThrowsItInAnyDirectionButDown() {
        for ((x, y, z) in listOf(Triple(1f, 0f, 0f), Triple(-1f, 0f, 0f), Triple(0f, 1f, 0f), Triple(0f, 0f, -1f), Triple(-0.6f, 0.4f, 0f))) {
            arrive(); assertTrue(storm.grab()); swipe(x, y, z, 0.15f)
            assertTrue("$x $y $z", storm.release())
            assertFalse("the sun is back at once", storm.overIsland)
            wait(0.3f)
            assertTrue("flies the way it was thrown", storm.at.x * x >= 0 && storm.at.z * z >= 0)
            wait(1f); assertEquals(Phase.AWAY, storm.phase)
        }
        arrive(); storm.grab(); storm.move(0f, 0.2f, 0f); wait(0.5f); swipe(0f, -1f, 0f, 0.15f)
        assertFalse("down goes into the city", storm.release())
    }

    @Test fun aShortPauseWhileTheFingersOpenStillCounts() {
        arrive(); storm.grab(); swipe(0.6f, 0f, 0f, 0.2f); wait(0.12f)
        assertTrue(storm.release())
    }

    @Test fun aSlowMoveOrAStopSpringsBack() {
        arrive(); storm.grab(); swipe(0.4f, 0f, 0f, 0.5f); assertFalse("under the threshold", storm.release())
        assertTrue(storm.overIsland); wait(2f); assertEquals(0f, storm.at.x, 0.001f)
        storm.grab(); swipe(1f, 0f, 0f, 0.15f); wait(0.4f); assertFalse("stopped before letting go", storm.release())
        storm.grab(); assertFalse("a tap", storm.release())
        storm.grab(); swipe(1f, 0f, 0f, 0.15f); storm.cancel(); assertTrue(storm.overIsland)
    }

    @Test fun carryingItSlowlyOffTheIslandCounts() {
        arrive(); storm.grab(); swipe(0.2f, 0f, 0f, 2f); wait(0.5f)
        assertTrue("the weather is bad while it is held", storm.overIsland)
        assertTrue(storm.release()); wait(0.5f); assertTrue(storm.at.x > 0.5f)
    }

    @Test fun shakyHandsDoNotThrowIt() {
        arrive(); storm.grab()
        repeat(60) { storm.move(if (it % 2 == 0) 0.004f else -0.004f, 0f, 0f); storm.advance(frame, true) }
        assertFalse(storm.release())
    }

    @Test fun aSlowFrameRateStillThrows() {
        arrive(); storm.grab()
        repeat(4) { storm.move(0.05f, 0f, 0f); storm.advance(0.05f, true) }
        assertTrue(storm.release())
    }

    @Test fun aSwipeThatArrivesAfterASlowFrameStillThrows() {
        for (late in listOf(0.12f, 0.2f)) {
            arrive(); storm.grab(); storm.advance(0.08f, true); storm.move(0.113f, 0f, 0f)
            assertTrue("$late s late", storm.release(sinceFrame = late)); wait(2f)
        }
    }

    @Test fun aSwipeDuringOneVerySlowFrameStillThrows() {
        arrive(); storm.grab(); wait(0.1f); storm.move(0.2f, 0f, 0f)
        assertTrue(storm.release(sinceFrame = 0.35f))
    }

    @Test fun aSlowMoveThatArrivesAfterASlowFrameDoesNotThrow() {
        arrive(); storm.grab(); swipe(0.2f, 0f, 0f, 0.3f); storm.move(0.2f * 0.12f, 0f, 0f)
        assertFalse(storm.release(sinceFrame = 0.12f))
    }

    @Test fun movingInTheLastMomentIsNotEnoughToMeasure() {
        arrive(); storm.grab(); wait(0.5f); storm.move(0.01f, 0f, 0f)
        assertFalse(storm.release(sinceFrame = 0.002f))
    }

    @Test fun aTapOnAnArrivingCloudDoesNotThrowIt() {
        while (storm.phase != Phase.ARRIVING) wait(0.05f)
        assertTrue(storm.grab()); assertFalse(storm.release())
    }

    @Test fun aHitchDoesNotTurnASlowMoveIntoAThrow() {
        arrive(); storm.grab(); swipe(0.2f, 0f, 0f, 0.3f)
        storm.move(0.2f * 0.3f, 0f, 0f); storm.advance(0.3f, true)
        assertFalse(storm.release())
    }

    @Test fun itNeverFliesAtTheUser() {
        arrive(); storm.grab(); swipe(0f, 0f, 1f, 0.15f); val z = storm.at.z
        assertTrue(storm.release()); wait(0.5f)
        assertTrue(storm.at.z <= z + 1e-4f); assertTrue("up and away", storm.at.y > Storm.HOME.y + 0.3f)
    }

    @Test fun peopleHopAndLandWhereTheyStood() {
        val glider = Glider(Spot(0.1f, 0.05f, 0.1f)); glider.hop()
        var top = 0f
        repeat(72) { glider.advance(frame); top = maxOf(top, glider.y) }
        assertTrue("$top", top in 0.065f..0.085f); assertTrue(glider.settled); assertEquals(0.05f, glider.y, 0f)
    }

    @Test fun aStormPausesTheCountdownWithoutLosingIt() {
        val city = City(IslandGrid(Sizes.CELL, 0.25f))
        fun build(kind: BuildingKind, col: Int): Building { while (city.deliveries == 0) city.advance(0.1f); return city.place(kind, Cell(col, 0))!! }
        val houses = listOf(-1, 0, 1).map { build(BuildingKind.HOUSE, it) }
        city.citizens.forEachIndexed { i, c -> city.drop(c, houses[i / 4]) }
        val farm = build(BuildingKind.FARM, 2); val shop = build(BuildingKind.SHOP, 3)
        city.citizens.take(2).forEach { city.drop(it, farm) }; city.citizens.drop(2).take(2).forEach { city.drop(it, shop) }
        while (city.goalHeld < 5f) city.advance(0.1f)
        val held = city.goalHeld; city.stormy = true
        repeat(50) { city.advance(0.1f) }
        assertEquals(held, city.goalHeld, 0.001f)
        // Long enough for the hunger that comes after it, too.
        city.stormy = false; repeat(600) { city.advance(0.1f) }
        assertTrue(city.goalReached)
    }

    @Test fun badWeatherStopsHappinessGrowing() {
        val city = City(IslandGrid(Sizes.CELL, 0.25f))
        val house = city.place(BuildingKind.HOUSE, Cell(0, 0))!!
        city.citizens.take(4).forEach { city.drop(it, house) }
        val ada = city.citizens[0]
        repeat(50) { city.advance(0.1f) }
        val before = ada.happiness
        city.stormy = true
        repeat(50) { city.advance(0.1f) }
        assertEquals(before, ada.happiness, 0.01f)
        city.stormy = false
        repeat(20) { city.advance(0.1f) }
        assertTrue(ada.happiness > before)
    }
}