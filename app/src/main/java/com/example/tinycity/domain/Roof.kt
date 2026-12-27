package com.example.tinycity.domain

import kotlin.math.exp
import kotlin.math.max

/** The roof of a full house. Lifted high enough it stays up for a while, so the player can look inside. */
class Roof {
    private enum class Phase { SHUT, HELD, OPEN, CLOSING }

    private var phase = Phase.SHUT
    private var wanted = 0f
    private var openFor = 0f
    private var fallSpeed = 0f

    /** How far it is above the walls, in metres. */
    var lift = 0f
        private set
    val held: Boolean
        get() = phase == Phase.HELD

    /** High enough to see and reach the people inside. */
    val isOpen: Boolean
        get() = lift >= OPEN_ABOVE

    fun grab() {
        phase = Phase.HELD
        wanted = lift
    }

    /** Only up and down counts, so a hand that drifts sideways still lifts it straight. */
    fun move(dy: Float) {
        if (held) wanted = (wanted + dy).coerceIn(0f, MAX_LIFT)
    }

    /** True when it stays up. */
    fun release(): Boolean {
        if (!held) return false
        val stays = wanted >= OPEN_ABOVE
        if (stays) {
            phase = Phase.OPEN
            openFor = 0f
        } else {
            shut()
        }
        return stays
    }

    /** Opens by itself for a moment, to show off the family. */
    fun pop() {
        if (held) return
        phase = Phase.OPEN
        openFor = OPEN_SECONDS - POP_SECONDS
    }

    /** Someone reached inside, so give them the full time again. */
    fun stayOpen() {
        openFor = 0f
    }

    fun shut() {
        phase = Phase.CLOSING
        fallSpeed = 0f
    }

    fun advance(deltaSeconds: Float) {
        val dt = deltaSeconds.coerceIn(0f, MAX_STEP_SECONDS)
        when (phase) {
            Phase.SHUT -> Unit
            Phase.HELD -> lift = ease(wanted, HOLD_RATE, dt)
            Phase.OPEN -> {
                lift = ease(HOVER, SETTLE_RATE, dt)
                openFor += dt
                if (openFor >= OPEN_SECONDS) shut()
            }
            Phase.CLOSING -> {
                fallSpeed += GRAVITY * dt
                lift = max(0f, lift - fallSpeed * dt)
                if (lift == 0f) phase = Phase.SHUT
            }
        }
    }

    private fun ease(to: Float, rate: Float, dt: Float) = to + (lift - to) * exp(-rate * dt)

    companion object {
        const val OPEN_ABOVE = 0.04f
        const val MAX_LIFT = 0.13f
        const val HOVER = 0.10f
        const val OPEN_SECONDS = 8f
        const val POP_SECONDS = 4f
        private const val HOLD_RATE = 22f
        private const val SETTLE_RATE = 8f
        private const val GRAVITY = 1.5f
        private const val MAX_STEP_SECONDS = 0.1f
    }
}