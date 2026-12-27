package com.example.tinycity

import com.example.tinycity.domain.*
import org.junit.Assert.assertEquals
import org.junit.Test

class PlacementTest {
    /** Heads are in the same space as the island, as if the app's origin were anywhere. */
    private fun place(from: Spot, head: Spot) =
        Placement.inFrontOf(from, Spot(head.x - from.x, head.y - from.y, head.z - from.z))

    /** As measured from an island that was placed for someone at the origin. */
    private fun strayedTo(x: Float, y: Float, z: Float) =
        Placement.strayed(Spot(x, y + Placement.BELOW_EYES, z + Placement.DISTANCE))

    @Test fun theIslandFollowsOnlySomeoneWhoWentElsewhere() {
        assertEquals(false, strayedTo(0f, 0f, 0f))
        assertEquals("sitting down", false, strayedTo(0f, -0.45f, 0.2f))
        assertEquals("another chair", true, strayedTo(1.2f, 0f, 0f))
        assertEquals("picked up from a desk", true, strayedTo(0.2f, 0.75f, 0.3f))
    }

    @Test fun theIslandIsAlwaysTheSameDistanceFromTheHead() {
        val heads = listOf(Spot(0f, 1.65f, 0f), Spot(0.5f, 1.15f, -0.48f), Spot(-0.3f, 1.8f, 0.7f))
        var island = Spot(0f, 1.2f, -1.1f)
        // Each one starts from where the last left it, as after a recentre.
        (heads + heads.first()).forEach { head ->
            island = place(island, head)
            assertEquals(head.x, island.x, 1e-4f)
            assertEquals(head.y - Placement.BELOW_EYES, island.y, 1e-4f)
            assertEquals(head.z - Placement.DISTANCE, island.z, 1e-4f)
        }
    }
}