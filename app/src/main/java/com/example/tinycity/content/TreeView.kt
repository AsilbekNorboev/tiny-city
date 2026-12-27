package com.example.tinycity.content

import com.example.tinycity.domain.Citizen
import com.example.tinycity.domain.Spot
import com.example.tinycity.domain.Tree
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The fruit tree, and the fruit that flies off it. */
class TreeView(toys: Toys) {
    val entity = grabbable(Spot(0f, 0.062f, 0f) to Vector3(0.078f, 0.105f, 0.075f)).apply { moveTo(AT.x, AT.y, AT.z) }

    /** Fruit in the air, in island space. */
    val flying = Entity()

    private class Flight(val entity: Entity, val from: Spot, val to: Citizen?, val delay: Float) {
        var age = 0f
    }

    /** One for each number of apples. Only one shows. */
    private val trees = toys.trees()
    private val pool: ArrayDeque<Entity>
    private val flights = mutableListOf<Flight>()

    init {
        trees.forEach(entity::addChild)
        val red = matte(0.90f, 0.14f, 0.14f)
        val apple = MeshResource.createSphere(0.0065f)
        pool = ArrayDeque(List(POOL) { ModelEntity(apple, red).apply { enabled = false }.also(flying::addChild) })
    }

    /** Whether fruit is already on its way to them. */
    fun isFlyingTo(citizen: Citizen) = flights.any { it.to == citizen }

    /** Null as [to] drops it on the grass below. */
    fun send(to: Citizen?, lean: Float, order: Int) {
        val fruit = pool.removeFirstOrNull() ?: return
        flights += Flight(fruit, Spot(AT.x + lean, CROWN_Y, AT.z + 0.02f), to, delay = order * 0.08f)
    }

    /** Calls [landed] for each fruit that arrives. [spotOf] is where a person is now. */
    fun advance(tree: Tree, deltaSeconds: Float, spotOf: (Citizen) -> Spot, landed: (Citizen?, Spot) -> Unit) {
        entity.transform { setEulerAngles(EulerAngles(0f, 0f, -Math.toDegrees((tree.lean / CROWN_Y).toDouble()).toFloat())) }
        trees.forEachIndexed { apples, view -> view.setShown(apples == tree.fruit) }
        val done = mutableListOf<Pair<Flight, Spot>>()
        flights.forEach {
            it.age += deltaSeconds
            val t = min(1f, (it.age - it.delay) / FLIGHT_S)
            if (t < 0f) return@forEach
            val to = it.to?.let(spotOf) ?: Spot(AT.x + 0.03f, 0.006f, AT.z + 0.05f)
            val arc = (if (it.to == null) 0f else ARC_M) * 4f * t * (1f - t)
            // Falling speeds up. Flying to someone does not.
            val down = if (it.to == null) t * t else t
            it.entity.moveTo(it.from.x + (to.x - it.from.x) * t, it.from.y + (to.y - it.from.y) * down + arc, it.from.z + (to.z - it.from.z) * t)
            it.entity.setShown(true)
            if (t >= 1f) done += it to to
        }
        done.forEach { (flight, at) ->
            putBack(flight)
            landed(flight.to, at)
        }
    }

    fun clear() = flights.toList().forEach(::putBack)

    private fun putBack(flight: Flight) {
        flights -= flight
        flight.entity.setShown(false)
        pool += flight.entity
    }

    companion object {
        /** On the left edge, where nothing can be built. */
        val AT = Spot(-0.278f, 0f, -0.055f)
        const val CROWN_Y = 0.075f
        private const val POOL = 24
        private const val FLIGHT_S = 0.7f
        private const val ARC_M = 0.09f
    }
}