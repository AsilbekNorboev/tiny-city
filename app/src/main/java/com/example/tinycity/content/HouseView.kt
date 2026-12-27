package com.example.tinycity.content

import com.example.tinycity.domain.Building
import com.example.tinycity.domain.BuildingKind
import com.example.tinycity.domain.Roof
import com.example.tinycity.domain.Sizes
import com.example.tinycity.domain.Solid
import com.example.tinycity.domain.Spot
import com.example.tinycity.domain.solidsOf
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3

/**
 * A house. While there is room it is a plain [block] that people stand on. Once full, it becomes a real
 * house with the family inside, and a lid (roof and front wall) that can be lifted off.
 */
class HouseView(val building: Building, private val body: Entity, private val block: Entity, toys: Toys) {
    val roof = Roof()
    /** While it is shut, the walls of the house are in front of the front wall, and pinching those moves the house. */
    val lid = grabbable(
        Spot(0f, WALL + 0.013f, 0f) to Vector3(GRAB, 0.028f, GRAB),
        Spot(0f, WALL / 2f, EDGE) to Vector3(GRAB, WALL, 0.006f),
    )
    private val room = toys.room()

    var full = false
        private set
    private var reachable = false

    /** The family is hidden, so only the markers over the roof can be pinched. */
    val hidesPeople: Boolean
        get() = full && !roof.isOpen

    init {
        toys.addLidTo(lid)
        room.enabled = false
        lid.enabled = false
        body.addChild(room)
        body.addChild(lid)
    }

    fun setFull(isFull: Boolean) {
        if (full == isFull) return
        full = isFull
        if (full) roof.pop() else roof.shut()
        block.setShown(!full)
        room.setShown(full)
        lid.setShown(full)
        updateReach()
    }

    /** [carried] while the player holds this house. Its roof and what can be pinched then stay as they are. */
    fun advance(deltaSeconds: Float, carried: Boolean) {
        if (!full) return
        if (carried) roof.stayOpen()
        roof.advance(deltaSeconds)
        lid.moveTo(0f, roof.lift, 0f)
        if (!carried && reachable != roof.isOpen) updateReach()
    }

    /** With the roof off, only the floor and the back wall move the house, so the people can be pinched. */
    private fun updateReach() {
        reachable = full && roof.isOpen
        if (reachable) {
            body.setGrabBoxes(
                Spot(0f, 0.006f, 0f) to Vector3(GRAB, 0.012f, GRAB),
                Spot(0f, WALL / 2f, -0.031f) to Vector3(GRAB, WALL, 0.004f),
            )
        } else {
            // The roof is there to be lifted, so only the walls move a full house.
            val boxes = closedBoxes(BuildingKind.HOUSE)
            if (full) body.setGrabBoxes(boxes.first()) else body.setGrabBoxes(*boxes)
        }
    }

    companion object {
        const val FLOOR = 0.003f

        /** The back two stand on a step, so their faces show over the heads of the front two. */
        const val STEP = 0.013f
        internal const val WALL = Sizes.BUILDING_HEIGHT
        internal const val THICK = 0.003f
        private const val EDGE = Sizes.BUILDING / 2f - THICK / 2f

        /** No wider than a cell, so neighbours never overlap. */
        const val GRAB = 0.066f

        /** Markers of the people inside float just over the roof, the back two higher. */
        const val MARKERS_Y = 0.083f
        const val BACK_MARKERS_Y = 0.107f

        fun closedBoxes(kind: BuildingKind): Array<GrabBox> = solidsOf(kind).map(::boxOf).toTypedArray()

        private fun boxOf(solid: Solid): GrabBox {
            val high = solid.top - solid.bottom
            val z = if (solid.backHalf) -GRAB / 4f else 0f
            return Spot(0f, solid.bottom + high / 2f, z) to Vector3(GRAB, high, if (solid.backHalf) GRAB / 2f else GRAB)
        }
    }
}
