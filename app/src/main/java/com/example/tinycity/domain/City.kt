package com.example.tinycity.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** [homes] and [jobs] are how many citizens can live or work in one building. */
enum class BuildingKind(val homes: Int, val jobs: Int) {
    HOUSE(homes = 4, jobs = 0),
    FARM(homes = 0, jobs = 2),
    SHOP(homes = 0, jobs = 2),
    PARK(homes = 0, jobs = 0),
    POWER(homes = 0, jobs = 1),
}

/** What a citizen can want, in the order they ask for it. The points add up to 100. */
enum class Need(val points: Int) {
    FOOD(15),
    HOME(15),
    JOB(20),
    POWER(10),
    SHOP(20),
    PARK(20),
}

class Building internal constructor(val id: Int, val kind: BuildingKind, cell: Cell) {
    var cell: Cell = cell
        internal set
}

class Citizen internal constructor(val id: Int, val name: String) {
    var home: Building? = null
        internal set
    var job: Building? = null
        internal set

    /** The building they were last dropped on, or null while waiting at the island's edge. */
    var standsOn: Building? = null
        internal set

    /** 1 is full, 0 is starving. */
    var fed: Float = 1f
        internal set
    internal var secondsSinceMeal: Float = 0f
    var happiness: Float = START_HAPPINESS
        internal set

    internal companion object {
        /** Someone fed but homeless, so happiness does not drop while the player learns. */
        const val START_HAPPINESS = 15f
    }
}

enum class DropResult { MOVED_IN, HIRED, FULL, NOTHING_TO_DO_HERE }

/**
 * The whole city: buildings, citizens and the rules that make them happy.
 * Plain Kotlin with no randomness, so the same actions always give the same city.
 */
class City(val grid: IslandGrid) {
    private val _buildings = mutableListOf<Building>()
    val buildings: List<Building> get() = _buildings
    val citizens: List<Citizen> = NAMES.mapIndexed(::Citizen)

    /** Meals in store. */
    var food: Float = START_FOOD
        private set

    /** Buildings the player may place now. Another is delivered every [DELIVERY_SECONDS]. */
    var deliveries: Int = START_DELIVERIES
        private set
    private var deliveryClock = 0f

    /** Stays true once the goal has been held, so a later dip cannot take the win away. */
    var goalReached: Boolean = false
        private set

    /** How long the goal has been held without a break, in seconds. */
    var goalHeld: Float = 0f
        private set

    val happiness: Float get() = citizens.map { it.happiness }.average().toFloat()

    fun buildingAt(cell: Cell): Building? = _buildings.find { it.cell == cell }

    fun isFree(cell: Cell): Boolean = grid.contains(cell) && buildingAt(cell) == null

    /** No spot is left to build on. */
    val isFull: Boolean
        get() = grid.cells.none(::isFree)

    /** Returns the new building, or null when the cell is taken or nothing is left to place. */
    fun place(kind: BuildingKind, cell: Cell): Building? {
        if (deliveries == 0 || !isFree(cell)) return null
        deliveries--
        return Building(_buildings.size, kind, cell).also(_buildings::add)
    }

    /** People keep their home and job when a building moves. */
    fun move(building: Building, to: Cell): Boolean {
        if (building.cell != to && !isFree(to)) return false
        building.cell = to
        return true
    }

    fun residents(building: Building): List<Citizen> = citizens.filter { it.home == building }

    fun workers(building: Building): List<Citizen> = citizens.filter { it.job == building }

    /** What [drop] would do, without doing it. */
    fun preview(citizen: Citizen, on: Building): DropResult = when {
        citizen.home == on -> DropResult.MOVED_IN
        citizen.job == on -> DropResult.HIRED
        on.kind.homes > 0 -> if (residents(on).size < on.kind.homes) DropResult.MOVED_IN else DropResult.FULL
        on.kind.jobs > 0 -> if (workers(on).size < on.kind.jobs) DropResult.HIRED else DropResult.FULL
        else -> DropResult.NOTHING_TO_DO_HERE
    }

    val farmers: Int
        get() = buildings.filter { it.kind == BuildingKind.FARM }.sumOf { workers(it).size }

    /** Whether another person could live or work here. */
    fun hasRoom(building: Building): Boolean =
        residents(building).size < building.kind.homes || workers(building).size < building.kind.jobs

    /** The ten citizens are five couples: 0 and 1, 2 and 3, and so on. */
    fun partnerOf(citizen: Citizen): Citizen = citizens[citizen.id xor 1]

    /**
     * The partner, if they would come along when [citizen] is dropped here. If there is room, a partner
     * follows to a new home when they have none or shared the old one, and to work only when they have no job.
     */
    fun companion(citizen: Citizen, on: Building): Citizen? {
        val partner = partnerOf(citizen)
        return when (preview(citizen, on)) {
            DropResult.MOVED_IN -> partner.takeIf {
                it.home != on && (it.home == null || it.home == citizen.home) && residents(on).count { r -> r != citizen } + 2 <= on.kind.homes
            }
            DropResult.HIRED -> partner.takeIf {
                it.job == null && workers(on).count { w -> w != citizen } + 2 <= on.kind.jobs
            }
            else -> null
        }
    }

    /** What happens when the player drops a citizen on a building. The [companion] comes along. */
    fun drop(citizen: Citizen, on: Building): DropResult {
        val result = preview(citizen, on)
        for (who in listOfNotNull(citizen, companion(citizen, on))) {
            when (result) {
                DropResult.MOVED_IN -> who.home = on
                DropResult.HIRED -> who.job = on
                else -> return result
            }
            // A partner who is at work stays there when the couple gets a new home.
            if (who == citizen || who.job == null || who.job != who.standsOn || result == DropResult.HIRED) who.standsOn = on
        }
        return result
    }

    fun isMet(need: Need, citizen: Citizen): Boolean = when (need) {
        Need.HOME -> citizen.home != null
        Need.FOOD -> citizen.fed > HUNGRY_BELOW
        Need.JOB -> citizen.job != null
        Need.POWER -> citizen.home != null && isStaffed(BuildingKind.POWER)
        // Shops and parks are for residents, so a city without homes cannot win.
        Need.SHOP -> citizen.home != null && isStaffed(BuildingKind.SHOP)
        Need.PARK -> isNear(citizen.home, BuildingKind.PARK, PARK_REACH)
    }

    /** The first thing this citizen would ask for, or null when content. */
    fun wish(citizen: Citizen): Need? = Need.entries.firstOrNull { !isMet(it, citizen) }

    /** What the most people are asking for, and how many of them, or null when all are content. */
    fun mostWanted(): Pair<Need, Int>? = citizens.mapNotNull(::wish).groupingBy { it }.eachCount()
        .maxWithOrNull(compareBy({ it.value }, { -it.key.ordinal }))?.toPair()

    /** Seconds until the next building is delivered, or 0 when the tray is full. */
    val nextDeliveryIn: Float
        get() = if (deliveries < MAX_DELIVERIES) DELIVERY_SECONDS - deliveryClock else 0f

    /** Where this citizen's happiness is heading. */
    fun mood(citizen: Citizen): Int = Need.entries.filter { isMet(it, citizen) }.sumOf { it.points }

    /** Runs in small fixed steps, so the result does not depend on the frame rate. */
    fun advance(deltaSeconds: Float) {
        // Time starts with the first building, so nobody gets hungry while the player looks around.
        if (_buildings.isEmpty()) return
        unspent += deltaSeconds.coerceIn(0f, MAX_CATCH_UP_SECONDS)
        while (unspent >= STEP_SECONDS) {
            unspent -= STEP_SECONDS
            step()
        }
    }

    private var unspent = 0f

    /** In bad weather nobody gets happier, and the countdown to the goal waits. */
    var stormy = false

    /** False while a cloud is anywhere near. */
    var skyClear = true
    private var clearFor = 0f
    private var sinceFamine = CALM_SECONDS

    /** Whether a new storm may start to gather. Events keep their distance from each other. */
    val calm: Boolean
        get() = !famine && sinceFamine >= CALM_SECONDS

    /**
     * Once per game, soon after the city first reaches the goal, all food is gone. Fruit helps at once.
     * Farmers help too, but slowly. Until everyone has eaten, happiness and the countdown stand still.
     */
    var famine = false
        private set
    private var famineCame = false
    private var famineFor = 0f

    fun startFamine() {
        famineCame = true
        famine = true
        famineFor = 0f
        food = 0f
        citizens.forEach {
            it.fed = min(it.fed, STARVED)
            it.secondsSinceMeal += 1f
        }
    }

    /** Hungriest first. */
    val hungry: List<Citizen>
        get() = citizens.filter { !isMet(Need.FOOD, it) }.sortedBy { it.fed }

    /** Fruit for one person, or for the store when [citizen] is null. */
    fun giveFruit(citizen: Citizen?) {
        if (citizen == null) {
            food = min(MAX_FOOD, food + 1f)
        } else {
            citizen.fed = 1f
            citizen.secondsSinceMeal = 0f
        }
    }

    private fun step() {
        if (deliveries < MAX_DELIVERIES) {
            deliveryClock += STEP_SECONDS
            if (deliveryClock >= DELIVERY_SECONDS) {
                deliveryClock = 0f
                deliveries++
            }
        }
        val farmers = citizens.count { it.job?.kind == BuildingKind.FARM }
        food = min(MAX_FOOD, food + farmers * MEALS_PER_FARMER_SECOND * STEP_SECONDS)
        citizens.forEach {
            it.fed = max(0f, it.fed - STEP_SECONDS / SECONDS_TO_STARVE)
            it.secondsSinceMeal += STEP_SECONDS
        }
        // Whoever ate longest ago eats first, so a shortage is shared fairly.
        citizens.filter { it.fed <= EAT_BELOW }.sortedByDescending { it.secondsSinceMeal }.forEach {
            if (food >= 1f) {
                food -= 1f
                it.fed += MEAL
                it.secondsSinceMeal = 0f
            }
        }
        citizens.forEach {
            val target = mood(it).toFloat()
            val change = HAPPINESS_PER_SECOND * STEP_SECONDS
            if (!famine) it.happiness += (target - it.happiness).coerceIn(-change, if (stormy) 0f else change)
        }
        clearFor = if (skyClear && !stormy) clearFor + STEP_SECONDS else 0f
        if (!famine) sinceFamine += STEP_SECONDS
        if (famine) {
            sinceFamine = 0f
            famineFor += STEP_SECONDS
            if (citizens.all { it.secondsSinceMeal <= famineFor } || famineFor >= FAMINE_SECONDS) famine = false
        } else if (!famineCame && clearFor >= CALM_SECONDS && goalHeld >= FAMINE_AFTER_SECONDS) {
            startFamine()
        }
        goalHeld = when {
            happiness < GOAL_HAPPINESS -> 0f
            stormy || famine -> goalHeld
            else -> goalHeld + STEP_SECONDS
        }
        if (goalHeld >= GOAL_HOLD_SECONDS) goalReached = true
    }

    /** Someone runs the power station, so homes have light at night. */
    val hasPower: Boolean get() = isStaffed(BuildingKind.POWER)

    private fun isStaffed(kind: BuildingKind) = citizens.any { it.job?.kind == kind }

    private fun isNear(home: Building?, kind: BuildingKind, reach: Int): Boolean =
        home != null && _buildings.any {
            it.kind == kind &&
                max(abs(it.cell.col - home.cell.col), abs(it.cell.row - home.cell.row)) <= reach
        }

    companion object {
        const val GOAL_HAPPINESS = 50f

        /** The goal must be held this long, so a brief spike does not win. */
        const val GOAL_HOLD_SECONDS = 20f
        const val START_DELIVERIES = 3
        const val MAX_DELIVERIES = 3
        const val DELIVERY_SECONDS = 12f
        const val PARK_REACH = 2
        private const val START_FOOD = 10f
        private const val MAX_FOOD = 20f
        private const val SECONDS_TO_STARVE = 60f
        private const val EAT_BELOW = 0.5f
        private const val MEAL = 0.5f
        private const val HUNGRY_BELOW = 0.25f
        private const val STARVED = 0.1f

        /** Into the countdown, which is otherwise only waiting. */
        const val FAMINE_AFTER_SECONDS = 5f

        const val CALM_SECONDS = 8f

        /** Without any help it ends by itself, so nobody is ever stuck. */
        const val FAMINE_SECONDS = 40f

        /**
         * One farmer grows enough for six people, who each eat every 30 seconds.
         * Two farmers must grow more than ten people eat, or a hungry city could never recover.
         */
        private const val MEALS_PER_FARMER_SECOND = 6f / 30f
        const val FARMERS_FOR_ALL = 2
        private const val HAPPINESS_PER_SECOND = 1f
        private const val STEP_SECONDS = 0.1f
        private const val MAX_CATCH_UP_SECONDS = 1f
        private val NAMES = listOf("Ada", "Ben", "Cleo", "Dov", "Esme", "Finn", "Gus", "Hana", "Ivo", "Juno")
    }
}
