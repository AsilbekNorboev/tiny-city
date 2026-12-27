package com.example.tinycity.content

import com.example.tinycity.domain.Spot
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3

/** A box to pinch: its centre and its size. */
internal typealias GrabBox = Pair<Spot, Vector3>

internal fun box(x: Float, y: Float, z: Float, corner: Float = 0.001f) =
    MeshResource.createBox(Vector3(x, y, z), cornerRadius = corner)

internal fun matte(red: Float, green: Float, blue: Float): PhysicallyBasedMaterial =
    PhysicallyBasedMaterial.create().apply {
        setBaseColor(Color4(red, green, blue, 1f))
        setRoughness(0.85f)
        setMetallic(0f)
    }

internal fun flat(red: Float, green: Float, blue: Float): UnlitMaterial =
    UnlitMaterial.create().apply { setBaseColor(Color4(red, green, blue, 1f)) }

internal fun grabbable(vararg boxes: GrabBox): Entity = Entity().apply {
    components.set(InteractableComponent())
    components.set(HoverEffectComponent())
    setGrabBoxes(*boxes)
}

internal fun Entity.setGrabBoxes(vararg boxes: GrabBox) {
    components.set(
        CollisionComponent(
            collisionShape = boxes.map { (at, size) ->
                ShapeResource.createBox(size).offsetByTranslation(Vector3(at.x, at.y, at.z))
            },
            physicsMaterial = PhysicsMaterialResource(),
        )
    )
}

internal fun Entity.setShown(shown: Boolean) {
    if (selfEnabled != shown) enabled = shown
}

internal fun Entity.isIn(parent: Entity) = parent.isChild(this)

internal fun Entity.moveTo(x: Float, y: Float, z: Float) = transform { setPosition(Vector3(x, y, z)) }

internal inline fun Entity.transform(change: TransformComponent.() -> Unit) {
    components[TransformComponent::class.java]?.change()
}