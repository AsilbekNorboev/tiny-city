package com.example.tinycity.domain

/** Where the island goes: in front of the user and below their eyes, wherever the app's own origin is. */
import kotlin.math.sqrt

object Placement {
    const val DISTANCE = 0.6f
    const val BELOW_EYES = 0.42f

    /** More than sitting down or leaning over, so the island only follows someone who went elsewhere. */
    const val STRAYED = 0.7f

    /** True when a [head], measured from the island, is no longer about where the island was placed for. */
    fun strayed(head: Spot): Boolean {
        val up = head.y - BELOW_EYES
        val back = head.z - DISTANCE
        return sqrt(head.x * head.x + up * up + back * back) > STRAYED
    }

    /** [island] is where the island is now, and [head] is the head measured from it. */
    fun inFrontOf(island: Spot, head: Spot) =
        Spot(island.x + head.x, island.y + head.y - BELOW_EYES, island.z + head.z - DISTANCE)
}