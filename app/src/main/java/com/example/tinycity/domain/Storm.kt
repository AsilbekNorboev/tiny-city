package com.example.tinycity.domain

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** A cloud that drifts over the island and stays until it is thrown off. Positions are in island space. */
class Storm(private val firstAfter: Float = 25f, private val every: Float = 45f) {
    enum class Phase { AWAY, ARRIVING, OVER, HELD, THROWN }

    var phase = Phase.AWAY
        private set
    var at = ENTRY
        private set

    /** 1 at full size, shrinking to 0 as a thrown cloud disappears. */
    var size = 1f
        private set

    /** Bad weather lasts until the cloud is thrown, so holding on to it does not help. */
    val overIsland: Boolean
        get() = phase == Phase.OVER || phase == Phase.HELD
    val canGrab: Boolean
        get() = phase == Phase.ARRIVING || phase == Phase.OVER

    private class Sample(val time: Float, val at: Spot)

    private var untilNext = firstAfter
    private var clock = 0f
    private var thrownFor = 0f
    private var speed = Spot(0f, 0f, 0f)
    private var grabbedAt = HOME
    private val samples = ArrayDeque<Sample>()

    /** [running] is false until the player knows the basics, so no storm interrupts their first steps. */
    fun advance(deltaSeconds: Float, running: Boolean) {
        val dt = deltaSeconds.coerceIn(0f, MAX_STEP_SECONDS)
        // Not capped, or a slow frame would make a slow movement look fast.
        clock += max(0f, deltaSeconds)
        when (phase) {
            Phase.AWAY -> if (running) {
                untilNext -= dt
                if (untilNext <= 0f) {
                    at = ENTRY
                    size = 1f
                    phase = Phase.ARRIVING
                }
            }
            Phase.ARRIVING -> {
                ease(ARRIVE_RATE, dt)
                if (distance(at, HOME) < ARRIVED_WITHIN) phase = Phase.OVER
            }
            Phase.OVER -> ease(SPRING_RATE, dt)
            Phase.HELD -> remember(clock)
            Phase.THROWN -> {
                thrownFor += dt
                at = Spot(at.x + speed.x * dt, at.y + speed.y * dt, at.z + speed.z * dt)
                size = max(0f, 1f - thrownFor / THROW_SECONDS)
                if (size == 0f) {
                    phase = Phase.AWAY
                    untilNext = every
                }
            }
        }
    }

    fun grab(): Boolean {
        if (!canGrab) return false
        phase = Phase.HELD
        grabbedAt = at
        samples.clear()
        remember(clock)
        return true
    }

    fun move(dx: Float, dy: Float, dz: Float) {
        if (phase != Phase.HELD) return
        at = Spot(at.x + dx, max(MIN_HEIGHT, at.y + dy), at.z + dz)
    }

    /**
     * True when the cloud was thrown, or carried off the island. Otherwise it springs back.
     * [sinceFrame] is the time since the last [advance] began. When a frame is slow, a whole swipe can
     * arrive after it, so the place where the cloud was let go is measured too.
     */
    fun release(sinceFrame: Float = 0f): Boolean {
        if (phase != Phase.HELD) return false
        remember(clock + max(0f, sinceFrame))
        val flick = fastest()
        val pace = length(flick)
        val thrown = pace >= FLICK_SPEED && flick.y > -pace * MAX_DOWNWARD
        // It may have been grabbed on its way in, so it must also have been carried.
        val carriedOff = (hypot(at.x, at.z) > OFF_ISLAND || at.y > OFF_TOP) && distance(at, grabbedAt) > CARRIED
        if (!thrown && !carriedOff) {
            phase = Phase.OVER
            return false
        }
        // A carried cloud leaves the way it was carried. A thrown one goes further than the hand threw it.
        val wanted = if (thrown) flick else Spot(at.x, max(0f, at.y - HOME.y), at.z)
        // Never towards the user's face. Pulled straight at them, it goes up instead.
        val away = wanted.copy(z = min(0f, wanted.z))
        val way = if (length(away) > length(wanted) / 2f) away else Spot(away.x, length(wanted), away.z)
        val scale = max(MIN_THROW_SPEED, pace * BOOST) / max(length(way), 0.001f)
        speed = Spot(way.x * scale, way.y * scale + LIFT_SPEED, way.z * scale)
        thrownFor = 0f
        phase = Phase.THROWN
        return true
    }

    fun cancel() {
        if (phase == Phase.HELD) phase = Phase.OVER
    }

    private fun remember(now: Float) {
        samples.addLast(Sample(now, at))
        // Keeps one older sample, so there is something to compare with after a very slow frame.
        while (samples.size > 2 && samples[1].time < now - RECENT_SECONDS) samples.removeFirst()
    }

    /**
     * The fastest recent movement. Opening the fingers slows the hand and shakes it a little, so the
     * speed at the exact moment of release says little about the throw.
     */
    private fun fastest(): Spot {
        var best = Spot(0f, 0f, 0f)
        for (i in samples.indices) {
            val from = samples[i]
            val to = (i + 1 until samples.size).firstOrNull { samples[it].time - from.time >= SPAN_SECONDS } ?: break
            val end = samples[to]
            val seconds = end.time - from.time
            val v = Spot((end.at.x - from.at.x) / seconds, (end.at.y - from.at.y) / seconds, (end.at.z - from.at.z) / seconds)
            if (length(v) > length(best)) best = v
        }
        return best
    }

    private fun ease(rate: Float, dt: Float) {
        val keep = exp(-rate * dt)
        at = Spot(
            HOME.x + (at.x - HOME.x) * keep,
            HOME.y + (at.y - HOME.y) * keep,
            HOME.z + (at.z - HOME.z) * keep,
        )
    }

    private fun length(s: Spot) = hypot(hypot(s.x, s.y), s.z)
    private fun distance(a: Spot, b: Spot) = length(Spot(a.x - b.x, a.y - b.y, a.z - b.z))

    companion object {
        /** High enough that the tray behind it can still be seen and pinched, and below the panel. */
        val HOME = Spot(0f, 0.29f, 0f)
        private val ENTRY = Spot(-0.8f, 0.42f, -0.15f)

        /** Metres per second of the cloud itself. Needs tuning with a real hand. */
        const val FLICK_SPEED = 0.5f
        private const val RECENT_SECONDS = 0.3f
        private const val SPAN_SECONDS = 0.045f

        /** A throw this steeply down would go into the city, so it does not count. */
        private const val MAX_DOWNWARD = 0.8f
        private const val OFF_ISLAND = 0.34f
        private const val CARRIED = 0.1f
        private const val OFF_TOP = 0.55f
        private const val MIN_HEIGHT = 0.12f
        private const val BOOST = 1.6f
        private const val MIN_THROW_SPEED = 1.2f
        private const val LIFT_SPEED = 0.25f
        private const val THROW_SECONDS = 1.1f
        private const val ARRIVE_RATE = 1.3f
        private const val SPRING_RATE = 9f
        private const val ARRIVED_WITHIN = 0.06f
        private const val MAX_STEP_SECONDS = 0.1f
    }
}