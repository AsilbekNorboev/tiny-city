package com.example.tinycity.content

import com.example.tinycity.domain.BuildingKind
import com.example.tinycity.domain.City
import com.example.tinycity.domain.DropResult
import com.example.tinycity.domain.Item
import com.example.tinycity.domain.Lesson
import com.example.tinycity.domain.Need
import com.example.tinycity.domain.Outcome
import kotlin.math.ceil

/** Everything the panel says about the city. */
data class Status(val title: String, val wish: String, val tray: String)

val BuildingKind.label: String
    get() = when (this) {
        BuildingKind.HOUSE -> "house"
        BuildingKind.FARM -> "farm"
        BuildingKind.SHOP -> "shop"
        BuildingKind.PARK -> "park"
        BuildingKind.POWER -> "power station"
    }

/** What the tray says under each building. */
val BuildingKind.trayLabel: String
    get() = when (this) {
        BuildingKind.HOUSE -> "House"
        BuildingKind.FARM -> "Farm"
        BuildingKind.SHOP -> "Shop"
        BuildingKind.PARK -> "Park"
        BuildingKind.POWER -> "Power"
    }

const val FIRST_HINT = "Welcome! The pink arrow shows what to do next"

/** The one thing to do now. It takes the place of the usual advice, so the panel and the arrow agree. */
private fun describe(lesson: Lesson, halfDone: Boolean, city: City): String = when (lesson) {
    Lesson.BUILD_HOUSE, Lesson.BUILD_FARM -> when {
        halfDone -> "Keep pinching. Let go over a free spot"
        city.deliveries == 0 -> "The next building is on its way"
        lesson == Lesson.BUILD_HOUSE -> "Pinch and hold the house. Let go over the island"
        else -> "Build a farm to grow food"
    }
    Lesson.MOVE_IN -> if (halfDone) "Let go over the house. Their partner comes too" else "Pinch and hold a person. Let go over the house"
    Lesson.HIRE -> if (halfDone) "Let go over the farm" else "Drop someone on the farm to work there"
    Lesson.GOAL -> "Give people what their icons show. Reach 50 to win!"
    Lesson.STORM -> if (halfDone) "Swipe it away fast, and let go" else STORM_HERE
    Lesson.HUNGER -> if (halfDone) "Shake it from side to side!" else "Birds ate all the food! Pinch the tree and shake it"
}
fun statusOf(city: City, lesson: Lesson? = null, halfDone: Boolean = false): Status {
    val goal = City.GOAL_HAPPINESS.toInt()
    // Rounded down, so it never says 50 before the goal counts.
    val happiness = "Happiness ${city.happiness.toInt()}, goal $goal"
    val title = when {
        city.goalReached -> "You did it! $happiness"
        city.goalHeld > 0f && (city.famine || city.stormy) -> "$happiness. Countdown paused"
        city.goalHeld > 0f -> "$happiness. Hold it for ${ceil(City.GOAL_HOLD_SECONDS - city.goalHeld).toInt()}"
        else -> happiness
    }
    val wish = when {
        lesson != null -> describe(lesson, halfDone, city)
        city.stormy -> STORM_HERE
        city.goalReached -> "Keep playing, or lift the star for a new island"
        city.isFull && city.goalHeld == 0f -> "The island is full. Move people, or lift the star"
        else -> city.mostWanted()?.let { (need, count) -> describe(need, count, city) } ?: "Everyone has all they need"
    }
    val tray = when (city.deliveries) {
        0 -> "Next building in ${ceil(city.nextDeliveryIn).toInt()} seconds"
        1 -> "You can place 1 building"
        else -> "You can place ${city.deliveries} buildings"
    }
    return Status(title, wish, tray)
}

/** Says what is missing, then the next useful thing to do about it. */
private fun describe(need: Need, count: Int, city: City): String {
    val one = count == 1
    val who = if (one) "1 person" else "$count people"
    val needs = if (one) "needs" else "need"
    val wants = if (one) "wants" else "want"
    fun has(kind: BuildingKind) = city.buildings.any { it.kind == kind }
    fun hasRoom(kind: BuildingKind) = city.buildings.any { it.kind == kind && city.hasRoom(it) }
    return when (need) {
        Need.FOOD -> "$who ${if (one) "is" else "are"} hungry. " + when {
            city.farmers >= City.FARMERS_FOR_ALL -> "Food is on its way"
            has(BuildingKind.FARM) -> "Put someone to work on the farm"
            else -> "Build a farm"
        }
        Need.HOME -> "$who $needs a home. " +
            if (hasRoom(BuildingKind.HOUSE)) "Drop them on a house" else "Build a house"
        Need.JOB -> "$who $needs a job. " + (
            city.buildings.find { it.kind.jobs > 0 && city.hasRoom(it) }?.let { "The ${it.kind.label} needs workers" }
                ?: "Build a farm or a shop"
            )
        Need.POWER -> "$who $wants electricity. " +
            if (has(BuildingKind.POWER)) "Put someone to work at the power station" else "Build a power station"
        Need.SHOP -> "$who $wants to go shopping. " +
            if (has(BuildingKind.SHOP)) "Put someone to work at the shop" else "Build a shop"
        Need.PARK -> "$who $wants a park. " +
            if (has(BuildingKind.PARK)) "Move a park closer to their home" else "Build one near their home"
    }
}

fun describe(item: Item, city: City): String = when (item) {
    is Item.Person ->
        if (city.buildings.isEmpty()) BUILD_FIRST else "Drop ${item.citizen.name} on a building"
    is Item.Structure -> "Move the ${item.building.kind.label} to a free spot"
    is Item.New -> "Drop the ${item.kind.label} on a free spot"
}

fun describe(outcome: Outcome, city: City): String = when (outcome) {
    is Outcome.Built -> when (outcome.building.kind) {
        BuildingKind.HOUSE -> "A new house! Drop someone on it to live there"
        BuildingKind.PARK -> "A new park! Homes close to it are happier"
        else -> "A new ${outcome.building.kind.label}! Drop someone on it to work there"
    }
    Outcome.StormThrown -> "You threw the storm away! The sky is clear again"
    is Outcome.RoofLifted -> when (outcome.home.size) {
        0 -> "Nobody is home. They are all at work"
        1 -> "${outcome.home[0].name} is home and says hello!"
        else -> outcome.home.map { it.name }.let { "${it.dropLast(1).joinToString()} and ${it.last()} say hello!" }
    }
    is Outcome.TreeShaken -> when {
        outcome.fed == 1 -> "Fruit for 1 hungry person!"
        outcome.fed > 1 -> "Fruit for ${outcome.fed} hungry people!"
        outcome.stored > 0 -> "Nobody is hungry, so the fruit is saved for later"
        outcome.empty -> "No fruit left. It grows back slowly"
        else -> "Keep pinching and shake the tree from side to side"
    }
    Outcome.NewIsland -> "A new island! Everyone is waiting for a home"
    Outcome.StarDropped -> "Lift the star higher to start a new island"
    Outcome.RoofDropped -> "Lift the roof higher to look inside"
    Outcome.StormStayed -> "The storm is still here. Swipe it away fast, then let go"
    is Outcome.Moved -> "The ${outcome.building.kind.label} has a new spot"
    is Outcome.Dropped -> {
        val who = outcome.citizen.name
        val place = outcome.on.kind.label
        val both = outcome.partner?.let { "$who and ${it.name}" }
        when (outcome.result) {
            DropResult.MOVED_IN -> (both?.let { "$it live" } ?: "$who lives") + " in this $place now" +
                if (city.hasRoom(outcome.on)) "" else ". Lift the roof and say hello!"
            // People stand where they were last dropped, so say that they keep their home.
            DropResult.HIRED -> (both?.let { "$it work" } ?: "$who works") + " at the $place now" + when {
                outcome.on.kind == BuildingKind.POWER -> ". One worker is enough. Homes light up at night!"
                outcome.citizen.home == null || outcome.partner?.let { it.home == null } == true -> ""
                both != null -> " and still have a home"
                else -> " and still has a home"
            }
            DropResult.FULL ->
                if (outcome.on.kind.homes > 0) {
                    "${outcome.on.kind.homes} people already live here, so $who went back"
                } else {
                    "This $place has all its workers, so $who went back"
                }
            DropResult.NOTHING_TO_DO_HERE -> "Nobody lives or works at the $place, so $who went back"
        }
    }
    is Outcome.Blocked -> "That spot is taken, so the ${outcome.kind.label} went back"
    is Outcome.WentBack -> when (val item = outcome.item) {
        is Item.Person ->
            when {
                city.buildings.isEmpty() -> BUILD_FIRST
                outcome.barelyMoved -> "${item.citizen.name} stayed put. Move your hand further to pick a building"
                else -> "${item.citizen.name} went back. Drop people on a building"
            }
        is Item.Structure -> "The ${item.building.kind.label} went back to its spot"
        is Item.New -> "Back to the tray. Keep pinching until it is over the island"
    }
}

const val STORM_HELD = "You have the storm. Throw it off the island!"
const val TREE_HELD = "You have the tree. Shake it from side to side!"
const val STAR_HELD = "Lift the star high and let go to start a new island"
const val ROOF_HELD = "Raise your hand to lift the roof"
private const val STORM_HERE = "A storm! Pinch the cloud and swipe it away fast"
private const val BUILD_FIRST = "Build a house first. Pinch one at the back"
