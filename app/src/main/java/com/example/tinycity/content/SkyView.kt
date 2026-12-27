package com.example.tinycity.content

import com.example.tinycity.domain.Daylight
import com.example.tinycity.domain.Spot
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.EnvironmentLightingSettingsComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A little sun, moon and stars that cross behind the island, and the light that falls on it. */
class SkyView(toys: Toys) {
    val entity = Entity()
    private val sun = ball(0.024f, 1f, 0.80f, 0.25f)
    private val moon = ball(0.018f, 0.74f, 0.80f, 1f)
    private val stars = toys.bright(ToyShapes.nightSky(STARS.map { (x, y) -> Spot(x, y, BEHIND_M - 0.02f) }))
    private val light = Entity().apply { components.set(DirectionalLightComponent(Color4.WHITE, SUNLIGHT, castsShadowEnabled = true)) }

    init {
        listOf(sun, moon, stars, light).forEach(entity::addChild)
    }

    private var roomLight = -1f
    private val waiting = ArrayDeque<Entity>()

    /** Something new on the island gets the same light as everything else. */
    fun welcome(thing: Entity) {
        if (passLight != 1f) letIn(thing, passLight)
    }

    /** Call before things on the island are destroyed. */
    fun forgetAll() {
        waiting.clear()
        roomLight = -1f
    }

    /**
     * The light of the real room falls on the island too, so at night let less of it through.
     * Every single shape has to be told, which takes too long for one frame, so do a few things at a time.
     * [except] are things with no need of light, which would only take time.
     */
    fun dim(island: Entity, day: Daylight, except: List<Entity>) {
        if (waiting.isEmpty()) {
            val wanted = Math.round((ROOM_AT_NIGHT + (1f - ROOM_AT_NIGHT) * day.brightness) * DIM_STEPS) / DIM_STEPS
            if (wanted == roomLight) return
            roomLight = wanted
            passLight = wanted
            waiting.addAll(island.getChildren().filter { it != entity && it !in except })
        }
        repeat(THINGS_PER_FRAME) { waiting.removeFirstOrNull()?.let { letIn(it, passLight) } }
    }

    private var passLight = 1f
    private fun letIn(entity: Entity, light: Float) {
        if (entity is ModelEntity) entity.components.set(EnvironmentLightingSettingsComponent(light))
        entity.getChildren().forEach { letIn(it, light) }
    }

    fun show(day: Daylight) {
        val angle = PI.toFloat() * day.crossed
        val x = -cos(angle)
        val up = sin(angle)
        val shown = if (day.isDay) sun else moon
        sun.setShown(day.isDay)
        moon.setShown(!day.isDay)
        shown.moveTo(x * WIDE_M, up * HIGH_M, BEHIND_M)
        // It grows as it rises and shrinks as it sets, because there is no horizon to hide behind.
        shown.scaleTo((up * 4f).coerceIn(0.01f, 1f))
        val night = 1f - day.brightness
        stars.setShown(night > 0.5f)

        // The shadows turn with the sun, and at night turn back again, so they never jump from one side to the other.
        val turn = if (day.isDay) x else -x
        light.transform { setEulerAngles(EulerAngles(-60f, turn * TURN_DEGREES, 0f)) }
        light.components[DirectionalLightComponent::class.java]?.let {
            it.intensity = MOONLIGHT + (SUNLIGHT - MOONLIGHT) * day.brightness
            it.color = Color4(
                mix(0.55f, 1f, day.brightness),
                mix(0.68f, 1f, day.brightness) - 0.18f * day.glow,
                1f - 0.45f * day.glow,
                1f,
            )
        }
    }

    private fun mix(night: Float, day: Float, brightness: Float) = night + (day - night) * brightness

    private fun ball(radius: Float, red: Float, green: Float, blue: Float): Entity =
        ModelEntity(MeshResource.createSphere(radius), flat(red, green, blue))

    private fun Entity.scaleTo(size: Float) = transform { scaleVector = Vector3(size, size, size) }

    private companion object {
        const val ROOM_AT_NIGHT = 0.4f
        const val DIM_STEPS = 20f
        const val THINGS_PER_FRAME = 2
        const val SUNLIGHT = 700f
        const val MOONLIGHT = 60f
        const val TURN_DEGREES = 35f

        /** The arc goes over the panel with the text, never across it. */
        const val WIDE_M = 0.50f
        const val HIGH_M = 0.50f
        const val BEHIND_M = -0.46f

        val STARS = listOf(
            -0.42f to 0.40f, -0.36f to 0.49f, -0.31f to 0.33f, -0.27f to 0.44f, -0.17f to 0.53f, -0.06f to 0.48f,
            0.07f to 0.55f, 0.16f to 0.47f, 0.25f to 0.52f, 0.29f to 0.37f, 0.35f to 0.45f, 0.43f to 0.35f,
        )
    }
}
