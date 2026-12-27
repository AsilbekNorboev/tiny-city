package com.example.tinycity.domain

import kotlin.math.hypot

/** Sizes shared by the rules and the 3D scene, in metres. */
object Sizes {
    const val CELL = 0.07f
    const val BUILDING = 0.06f
    const val BUILDING_HEIGHT = 0.05f
    const val PERSON_HEIGHT = 0.045f

    /** Four people fit on a house, so the back half is higher and the back two can still be seen. */
    const val BACK_STEP = 0.02f
}

sealed interface Item {
    data class Structure(val building: Building) : Item
    data class Person(val citizen: Citizen) : Item

    /** A building still in the tray. It costs a delivery only once it is placed. */
    data class New(val kind: BuildingKind) : Item
}

sealed interface Outcome {
    data class Built(val building: Building) : Outcome
    data class Moved(val building: Building) : Outcome
    /** [partner] when they came along. */
    data class Dropped(val citizen: Citizen, val on: Building, val result: DropResult, val partner: Citizen? = null) : Outcome

    data object StormThrown : Outcome

    /** The roof stays up, and these people are at home. */
    data class RoofLifted(val home: List<Citizen>) : Outcome
    data object RoofDropped : Outcome
    data object StormStayed : Outcome
    /** How many hungry people got fruit, and how many went into the store. [empty] when there was none left. */
    data class TreeShaken(val fed: Int, val stored: Int, val empty: Boolean = false) : Outcome
    data object NewIsland : Outcome
    data object StarDropped : Outcome

    /** The spot was taken, so the building went back. */
    data class Blocked(val kind: BuildingKind) : Outcome

    /** Nothing changed: a miss, a cancelled drag or a tap. [barelyMoved] when the hand did not go far enough to choose. */
    data class WentBack(val item: Item, val barelyMoved: Boolean = false) : Outcome
}

/** What the player is holding and where it would go. Nothing changes in the city until [release]. */
class Hand(private val city: City) {
    var item: Item? = null
        private set
    private var aim: Aim? = null
    private var byMarker = false
    private var heldFor = 0f

    /**
     * [center] is the middle of the thing being grabbed. [byMarker] when a person was pulled out of a shut
     * house by the marker over its roof.
     */
    fun grab(item: Item, center: Spot, eye: Spot, byMarker: Boolean = false) {
        this.item = item
        this.byMarker = byMarker
        heldFor = 0f
        // Buildings are steered by their base, so the footprint stays under the hand.
        val grip = if (item is Item.Person) center else center.copy(y = center.y - Sizes.BUILDING_HEIGHT / 2f)
        aim = Aim(eye, grip, maxDistance = if (item is Item.Person) PERSON_REACH else city.grid.buildRadius * MAX_REACH)
    }

    fun advance(deltaSeconds: Float) {
        if (item != null) heldFor += deltaSeconds
    }

    /**
     * Whether the player means to choose a building, and is not just tapping or putting someone back.
     * A marker floats in line with whatever is behind the house, so how far the hand moved says nothing there.
     */
    private val choosing: Boolean
        get() = if (byMarker) heldFor >= MARKER_HOLD_SECONDS else (aim?.moved ?: 0f) >= MIN_MOVE

    fun move(dx: Float, dy: Float, dz: Float) {
        aim?.moveHand(dx, dy, dz)
    }

    /** Where the base of the held thing floats: always on the line of sight, clear of the roofs. */
    val holdAt: Spot?
        get() = when (item) {
            is Item.Structure, is Item.New -> aim?.atHeight(0f)?.copy(y = LIFT)
            is Item.Person -> aim?.atHeight(PERSON_FLOAT + Sizes.PERSON_HEIGHT / 2f)?.copy(y = PERSON_FLOAT)
            null -> null
        }

    /** The cell a held building is pointed at, free or not. */
    val pointedCell: Cell?
        get() = if (item is Item.Person) null else aim?.atHeight(0f)?.let { city.grid.cellAt(it.x, it.z) }

    /** The free cell a held building would land on. */
    val targetCell: Cell?
        get() = pointedCell?.takeIf { it == (item as? Item.Structure)?.building?.cell || city.isFree(it) }

    /** The building a held person is pointed at. Null until the hand has really moved. */
    val targetBuilding: Building?
        get() {
            val from = (item as? Item.Person ?: return null).citizen.standsOn
            val aim = aim?.takeIf { choosing } ?: return null
            // What the player sees comes first: the nearest wall or roof on the line of sight.
            // Then the space just above a roof, where people stand. Then a near miss, which snaps.
            // The building they are leaving comes last, or it would hide the one behind it.
            return nearestSeen(aim)
                ?: nearest(aim, Sizes.CELL, HEAD_HEIGHT, except = from)
                ?: closestNearMiss(aim, except = from)
                ?: from?.takeIf { closestNearMiss(aim, except = null) == it }
        }

    /** The partner who would come along on release, if any. */
    val companion: Citizen?
        get() = targetBuilding?.let { city.companion((item as Item.Person).citizen, it) }

    /** What would happen on release, or null when there is no target. */
    val preview: DropResult?
        get() = targetBuilding?.let { city.preview((item as Item.Person).citizen, it) }

    fun release(): Outcome? {
        val held = item ?: return null
        val outcome = when (held) {
            is Item.Structure -> when (val cell = pointedCell) {
                null, held.building.cell -> null
                else -> if (city.move(held.building, cell)) Outcome.Moved(held.building) else Outcome.Blocked(held.building.kind)
            }
            is Item.New -> pointedCell?.let { cell ->
                city.place(held.kind, cell)?.let { Outcome.Built(it) } ?: Outcome.Blocked(held.kind)
            }
            is Item.Person -> targetBuilding
                ?.let {
                    val partner = city.companion(held.citizen, it)
                    Outcome.Dropped(held.citizen, it, city.drop(held.citizen, it), partner)
                }
        }
        val barelyMoved = held is Item.Person && !choosing
        clear()
        return outcome ?: Outcome.WentBack(held, barelyMoved)
    }

    /** The system took the gesture away, so change nothing. */
    fun cancel(): Outcome? = item?.let { Outcome.WentBack(it) }.also { clear() }

    private fun clear() {
        item = null
        aim = null
    }

    private fun nearestSeen(aim: Aim): Building? = city.buildings.mapNotNull { b ->
        val x = city.grid.x(b.cell)
        val z = city.grid.z(b.cell)
        solidsOf(b.kind).mapNotNull {
            if (it.backHalf) {
                aim.hitBox(x, z - Sizes.CELL / 4f, Sizes.CELL, it.top, depth = Sizes.CELL / 2f)
            } else {
                aim.hitBox(x, z, Sizes.CELL, it.top)
            }
        }.minOrNull()?.let { b to it }
    }.minByOrNull { it.second }?.first

    private fun nearest(aim: Aim, width: Float, height: Float, except: Building? = null): Building? =
        hits(aim, width, height).filter { it.first != except }.minByOrNull { it.second }?.first

    private fun closestNearMiss(aim: Aim, except: Building?): Building? {
        val at = aim.atHeight(Sizes.BUILDING_HEIGHT)
        return hits(aim, Sizes.CELL + 2 * SNAP, HEAD_HEIGHT).filter { it.first != except }
            .minByOrNull { (b, _) -> hypot(at.x - city.grid.x(b.cell), at.z - city.grid.z(b.cell)) }?.first
    }

    /** Buildings on the line of sight, with how far along it they are. */
    private fun hits(aim: Aim, width: Float, height: Float): List<Pair<Building, Float>> =
        city.buildings.mapNotNull { b ->
            val x = city.grid.x(b.cell)
            val z = city.grid.z(b.cell)
            val front = aim.hitBox(x, z, width, height)
            val back = if (b.kind == BuildingKind.HOUSE) {
                aim.hitBox(x, z - width / 4f, width, height + Sizes.BACK_STEP, depth = width / 2f)
            } else {
                null
            }
            listOfNotNull(front, back).minOrNull()?.let { b to it }
        }
    private companion object {
        const val MAX_REACH = 1.6f

        /** People float high, so they need more room to stay on the line of sight. */
        const val PERSON_REACH = 0.7f
        const val LIFT = 0.05f
        const val PERSON_FLOAT = Sizes.BUILDING_HEIGHT + 0.03f
        /** Less than this counts as putting someone back, not as choosing the building behind. */
        const val MIN_MOVE = 0.02f
        const val MARKER_HOLD_SECONDS = 0.3f
        const val HEAD_HEIGHT = Sizes.BUILDING_HEIGHT + Sizes.PERSON_HEIGHT

        /** How far beside a building a person can be dropped and still land on it. */
        const val SNAP = 0.025f
    }
}
