package com.example.tinycity.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A fruit tree. Every change of direction while the player shakes it loosens some fruit. */
class Tree {
    var fruit = MAX_FRUIT
        private set
    var held = false
        private set

    /** How far the crown is pulled to the right, in metres. It swings back when let go. */
    var lean = 0f
        private set
    private var leanSpeed = 0f
    private var growing = 0f

    /** How far the hand has gone from where it took hold. */
    private var offset = 0f
    private var turnedAt = 0f
    private var way = 0f
    private var lowest = 0f
    private var highest = 0f

    fun grab() {
        held = true
        offset = 0f
        turnedAt = 0f
        way = 0f
        lowest = 0f
        highest = 0f
    }

    /** True each time the hand has clearly turned back. Pulling the tree one way does nothing. */
    fun shake(dx: Float): Boolean {
        if (!held) return false
        offset += dx
        val since = offset - turnedAt
        when {
            // The first swing may start anywhere, so a small shake around the pinch counts as well.
            way == 0f -> {
                lowest = min(lowest, offset)
                highest = max(highest, offset)
                if (highest - lowest >= SWING) start(if (offset == highest) 1f else -1f)
            }
            since * way > 0f -> turnedAt = offset
            abs(since) >= SWING -> {
                start(-way)
                return true
            }
        }
        return false
    }

    private fun start(direction: Float) {
        way = direction
        turnedAt = offset
    }

    /** Takes up to [wanted] off the tree, and says how many there were. */
    fun drop(wanted: Int): Int = min(wanted, fruit).also { fruit -= it }

    fun ripen() {
        fruit = MAX_FRUIT
    }

    fun release() {
        held = false
    }

    fun advance(deltaSeconds: Float) {
        val dt = deltaSeconds.coerceIn(0f, MAX_STEP_SECONDS)
        if (fruit < MAX_FRUIT) {
            growing += dt
            if (growing >= GROW_SECONDS) {
                growing = 0f
                fruit++
            }
        }
        // A bouncy spring towards the hand, or back upright. Small steps keep it stable.
        val goal = if (held) offset.coerceIn(-MAX_LEAN, MAX_LEAN) else 0f
        repeat(SPRING_STEPS) {
            val h = dt / SPRING_STEPS
            leanSpeed += ((goal - lean) * STIFFNESS - leanSpeed * (if (held) HELD_DAMPING else FREE_DAMPING)) * h
            lean += leanSpeed * h
        }
    }

    companion object {
        const val MAX_FRUIT = 12
        const val FRUIT_PER_SWING = 3
        const val SWING = 0.03f
        const val MAX_LEAN = 0.045f
        /** Too slow to feed the city without a farm. */
        private const val GROW_SECONDS = 15f
        private const val STIFFNESS = 400f
        private const val HELD_DAMPING = 32f
        private const val FREE_DAMPING = 5f
        private const val SPRING_STEPS = 8
        private const val MAX_STEP_SECONDS = 0.1f
    }
}