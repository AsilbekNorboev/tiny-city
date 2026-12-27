package com.example.tinycity.content

import com.example.tinycity.domain.Need
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.EulerAngles

/** The icon of a need, to float over someone's head. Its origin is at the bottom. */
class WishIcons(private val toys: Toys) {
    fun create(need: Need): Entity = toys.wish(need).apply {
        // The user looks down on the island, so lean back to face them.
        transform { setEulerAngles(EulerAngles(LEAN_BACK_DEGREES, 0f, 0f)) }
    }

    companion object {
        const val HEIGHT_M = 0.021f
        private const val LEAN_BACK_DEGREES = -30f
    }
}
