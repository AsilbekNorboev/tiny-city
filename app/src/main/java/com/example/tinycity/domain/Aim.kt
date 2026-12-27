package com.example.tinycity.domain

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * A point in island space, in metres. The centre of the island's top surface is (0, 0, 0),
 * +Y is up and -Z is away from the user.
 */
data class Spot(val x: Float, val y: Float, val z: Float)

/**
 * The line from the user's eye through the hand. Raising the hand points further away, so everything
 * can be reached even when the hand cannot move forward or back, as with the emulator's simulated hand.
 */
class Aim(eye: Spot, private var hand: Spot, private val maxDistance: Float) {
    // An eye level with the island has no useful line of sight to it, so keep a sensible height.
    private val eye = eye.copy(y = max(eye.y, MIN_EYE_Y))
    private val start = hand

    /** How far the hand is from where it grabbed. */
    val moved: Float
        get() = hypot(hypot(hand.x - start.x, hand.y - start.y), hand.z - start.z)

    fun moveHand(dx: Float, dy: Float, dz: Float) {
        hand = Spot(hand.x + dx, hand.y + dy, hand.z + dz)
    }

    /** Where the line crosses a height, kept within reach of the island. */
    fun atHeight(y: Float): Spot {
        // Near the horizon the line barely comes down, so stop it running away.
        val scale = (eye.y - y) / max(eye.y - hand.y, MIN_DROP)
        val x = eye.x + (hand.x - eye.x) * scale
        val z = eye.z + (hand.z - eye.z) * scale
        val distance = hypot(x, z)
        val keep = if (distance > maxDistance) maxDistance / distance else 1f
        return Spot(x * keep, y, z * keep)
    }

    /** How far along the line a box is hit, or null when it is missed. The box stands on the ground. */
    fun hitBox(x: Float, z: Float, width: Float, height: Float, depth: Float = width): Float? {
        var near = 0f
        var far = Float.MAX_VALUE
        fun clip(from: Float, direction: Float, low: Float, high: Float): Boolean {
            if (direction == 0f) return from in low..high
            val a = (low - from) / direction
            val b = (high - from) / direction
            near = max(near, min(a, b))
            far = min(far, max(a, b))
            return near <= far
        }
        val half = width / 2f
        val halfDepth = depth / 2f
        val hit = clip(eye.x, hand.x - eye.x, x - half, x + half) &&
            clip(eye.y, hand.y - eye.y, 0f, height) &&
            clip(eye.z, hand.z - eye.z, z - halfDepth, z + halfDepth)
        return near.takeIf { hit }
    }

    private companion object {
        const val MIN_EYE_Y = 0.15f
        const val MIN_DROP = 0.05f
    }
}
