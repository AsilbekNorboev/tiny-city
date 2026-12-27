package com.example.tinycity

import com.example.tinycity.domain.Roof
import org.junit.Assert.*
import org.junit.Test

class RoofTest {
    private val roof = Roof()
    private fun wait(seconds: Float) = repeat((seconds * 72).toInt() + 1) { roof.advance(1f / 72f) }
    private fun raise(by: Float) { roof.grab(); repeat(10) { roof.move(by / 10f); wait(0.02f) } }

    @Test fun liftedHighItStaysUpThenShuts() {
        raise(0.08f); assertTrue(roof.release()); wait(1f)
        assertTrue(roof.isOpen); assertEquals(Roof.HOVER, roof.lift, 0.002f)
        wait(Roof.OPEN_SECONDS - 2f); assertTrue(roof.isOpen)
        wait(2f); assertEquals(0f, roof.lift, 0f)
    }

    @Test fun aSmallLiftOrATapDropsShut() {
        raise(0.03f); assertFalse(roof.release()); wait(1f); assertEquals(0f, roof.lift, 0f)
        roof.grab(); assertFalse(roof.release()); wait(1f); assertEquals(0f, roof.lift, 0f)
    }

    @Test fun aQuickLiftCountsEvenBeforeTheRoofCatchesUp() {
        roof.grab(); roof.move(0.09f); assertTrue(roof.release()); wait(1f); assertTrue(roof.isOpen)
    }

    @Test fun itNeverGoesThroughTheHouseOrOutOfReach() {
        raise(-0.5f); assertTrue(roof.lift >= 0f)
        roof.move(5f); wait(1f); assertEquals(Roof.MAX_LIFT, roof.lift, 0.002f)
    }

    @Test fun anOpenRoofCanBePushedBackDown() {
        raise(0.08f); roof.release(); wait(1f)
        roof.grab(); roof.move(-0.09f); assertFalse(roof.release()); wait(1f); assertEquals(0f, roof.lift, 0f)
    }

    @Test fun reachingInsideKeepsItOpenLonger() {
        raise(0.08f); roof.release(); wait(Roof.OPEN_SECONDS - 1f)
        roof.stayOpen(); wait(Roof.OPEN_SECONDS - 1f); assertTrue(roof.isOpen)
        wait(2f); assertFalse(roof.isOpen)
    }

    @Test fun justHighEnoughStaysUp() {
        raise(0.045f); assertTrue(roof.release()); wait(1f); assertTrue(roof.isOpen)
    }

    @Test fun itPopsOpenBrieflyButNeverOutOfTheHand() {
        roof.pop(); wait(1f); assertTrue(roof.isOpen); wait(Roof.POP_SECONDS); assertEquals(0f, roof.lift, 0f)
        roof.grab(); roof.pop(); assertTrue(roof.held)
    }

    @Test fun nothingMovesItUnlessHeld() {
        roof.move(0.1f); wait(1f); assertEquals(0f, roof.lift, 0f); assertFalse(roof.release())
    }
}