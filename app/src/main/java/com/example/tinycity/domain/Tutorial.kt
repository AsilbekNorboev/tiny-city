package com.example.tinycity.domain

import kotlin.math.abs
import kotlin.math.hypot

/** What a new player learns, one thing at a time. */
enum class Lesson { BUILD_HOUSE, MOVE_IN, BUILD_FARM, HIRE, GOAL, STORM, HUNGER }

/** What the arrow points at. */
sealed interface Target {
    data class Grab(val item: Item) : Target
    data class Place(val cell: Cell) : Target
    data class DropOn(val building: Building) : Target
    data object Cloud : Target
    data object Star : Target
    data object Tree : Target
}

/**
 * Teaches by pointing at the next thing to do. It looks only at the city, never at a script, so a player
 * who does things in another order is never stuck or told to repeat something.
 */
class Tutorial(private val city: City) {
    var lesson: Lesson? = Lesson.BUILD_HOUSE
        private set

    /** Nothing more to teach but the storm. */
    private var basicsDone = false
    private var stormDone = false

    /** Seconds since the first building. */
    var playedFor = 0f
        private set
    private var goalShownFor = 0f

    /** Storms do not interrupt the first steps, but someone who plays their own way still gets to throw one. */
    val stormsMayCome: Boolean
        get() = !city.goalReached && (basicsDone || playedFor >= STORMS_ANYWAY_SECONDS)

    fun stormThrown() {
        stormDone = true
    }

    fun update(storm: Storm.Phase, deltaSeconds: Float) {
        if (city.buildings.isNotEmpty()) playedFor += deltaSeconds
        val runs = city.farmers > 0 && city.citizens.any { it.home != null }
        if (city.goalReached || runs || playedFor >= GIVE_UP_SECONDS) basicsDone = true
        val stormHere = storm == Storm.Phase.ARRIVING || storm == Storm.Phase.OVER || storm == Storm.Phase.HELD
        lesson = when {
            stormHere && !stormDone -> Lesson.STORM
            city.famine && !stormHere -> Lesson.HUNGER
            basicsDone -> Lesson.GOAL.takeIf { goalShownFor < GOAL_SECONDS && !city.goalReached }
            !has(BuildingKind.HOUSE) -> Lesson.BUILD_HOUSE
            city.citizens.none { it.home != null } -> Lesson.MOVE_IN
            !has(BuildingKind.FARM) -> Lesson.BUILD_FARM
            else -> Lesson.HIRE
        }
        if (lesson == Lesson.GOAL) goalShownFor += deltaSeconds
    }

    /** Null when there is nothing to point at, such as while the player holds something else. */
    fun target(held: Item?, stormHeld: Boolean, treeHeld: Boolean = false): Target? = when (lesson) {
        null, Lesson.GOAL -> null
        Lesson.BUILD_HOUSE -> build(BuildingKind.HOUSE, Cell(0, 0), held)
        Lesson.BUILD_FARM -> build(BuildingKind.FARM, Cell(-2, 0), held)
        Lesson.MOVE_IN -> send(BuildingKind.HOUSE, held)
        Lesson.HIRE -> send(BuildingKind.FARM, held)
        Lesson.STORM -> Target.Cloud.takeIf { held == null && !stormHeld }
        Lesson.HUNGER -> Target.Tree.takeIf { held == null && !treeHeld }
    }

    private fun has(kind: BuildingKind) = city.buildings.any { it.kind == kind }

    private fun build(kind: BuildingKind, near: Cell, held: Item?): Target? = when (held) {
        null -> Target.Grab(Item.New(kind)).takeIf { city.deliveries > 0 }
        Item.New(kind) -> city.grid.cells.filter(city::isFree)
            .minByOrNull { hypot((it.col - near.col).toFloat(), (it.row - near.row).toFloat()) }?.let(Target::Place)
        else -> null
    }

    private fun send(to: BuildingKind, held: Item?): Target? = when (held) {
        null -> Target.Grab(Item.Person(whoToSend()))
        is Item.Person -> city.buildings.find { it.kind == to && city.hasRoom(it) }?.let(Target::DropOn)
        else -> null
    }

    /** Someone without a job who is easy to see, so not inside a full house, and near the middle of the row. */
    private fun whoToSend(): Citizen {
        val middle = (city.citizens.size - 1) / 2f
        return city.citizens.minWith(compareBy({ it.job != null }, ::hiddenness, { abs(it.id - middle) }))
    }

    private fun hiddenness(citizen: Citizen): Int {
        val home = citizen.home ?: return 1
        return if (city.hasRoom(home)) 0 else 2
    }

    companion object {
        const val STORMS_ANYWAY_SECONDS = 45f
        const val GIVE_UP_SECONDS = 180f
        const val GOAL_SECONDS = 10f
    }
}