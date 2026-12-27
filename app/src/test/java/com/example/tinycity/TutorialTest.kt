package com.example.tinycity

import com.example.tinycity.content.statusOf
import com.example.tinycity.domain.*
import com.example.tinycity.domain.Target
import org.junit.Assert.*
import org.junit.Test

class TutorialTest {
    private val city = City(IslandGrid(Sizes.CELL, 0.25f))
    private val tutorial = Tutorial(city)
    private val away = Storm.Phase.AWAY
    private fun lesson(storm: Storm.Phase = away): Lesson? { tutorial.update(storm, 0.1f); return tutorial.lesson }
    private fun target(held: Item? = null, stormHeld: Boolean = false) = tutorial.target(held, stormHeld)
    private fun build(kind: BuildingKind, col: Int, row: Int = 0) = city.place(kind, Cell(col, row))!!

    /** A player who only ever does what the arrow says. */
    @Test fun followingTheArrowTeachesEverythingOnce() {
        val seen = mutableListOf<Lesson>()
        while (lesson() != Lesson.GOAL) {
            seen += tutorial.lesson!!
            assertTrue("stuck on $seen", seen.size <= 4)
            val item = (target() as Target.Grab).item
            when (val to = target(held = item)) {
                is Target.Place -> assertNotNull(city.place((item as Item.New).kind, to.cell))
                is Target.DropOn -> city.drop((item as Item.Person).citizen, to.building)
                else -> fail("nowhere to drop $item")
            }
        }
        assertEquals(listOf(Lesson.BUILD_HOUSE, Lesson.MOVE_IN, Lesson.BUILD_FARM, Lesson.HIRE), seen)
        assertNull(target()); repeat(110) { lesson() }; assertNull("the goal is shown once", lesson())
        assertTrue(tutorial.stormsMayCome)
        assertEquals(Lesson.STORM, lesson(Storm.Phase.ARRIVING)); assertEquals(Target.Cloud, target())
        assertEquals(Lesson.STORM, lesson(Storm.Phase.HELD)); assertNull(target(stormHeld = true))
        tutorial.stormThrown()
        assertNull(lesson(Storm.Phase.THROWN)); assertNull("only the first storm is taught", lesson(Storm.Phase.OVER))
    }

    @Test fun doingThingsInAnotherOrderSkipsWhatIsDone() {
        val farm = build(BuildingKind.FARM, 0); assertEquals(Lesson.BUILD_HOUSE, lesson())
        assertEquals("the usual spot is taken", true, (target(Item.New(BuildingKind.HOUSE)) as Target.Place).cell != Cell(0, 0))
        city.drop(city.citizens[0], farm); assertEquals(Lesson.BUILD_HOUSE, lesson()); assertFalse(tutorial.stormsMayCome)
        val house = build(BuildingKind.HOUSE, 1); assertEquals(Lesson.MOVE_IN, lesson())
        city.drop(city.citizens[0], house); assertEquals(Lesson.GOAL, lesson()); assertTrue(tutorial.stormsMayCome)
    }

    @Test fun itNeverPointsAtSomethingThatCannotBeDone() {
        lesson(); assertNull("holding a park", target(Item.New(BuildingKind.PARK)))
        listOf(-1, 0, 1).forEach { build(BuildingKind.PARK, it) }
        lesson(); assertNull("the tray is empty", target())
        assertEquals("The next building is on its way", statusOf(city, tutorial.lesson).wish)
        repeat(130) { city.advance(0.1f) }
        assertEquals(Target.Grab(Item.New(BuildingKind.HOUSE)), target())
    }

    @Test fun itDoesNotComeBackWhenFarmersChangeJobs() {
        val house = build(BuildingKind.HOUSE, 0); val farm = build(BuildingKind.FARM, 1); val shop = build(BuildingKind.SHOP, 2)
        city.drop(city.citizens[0], house); city.drop(city.citizens[0], farm); assertEquals(Lesson.GOAL, lesson())
        city.citizens.take(2).forEach { city.drop(it, shop) }; assertEquals(0, city.farmers); assertEquals(Lesson.GOAL, lesson())
    }

    @Test fun jobsGoFirstToSomeoneWithAHome() {
        val house = build(BuildingKind.HOUSE, 0); build(BuildingKind.FARM, 1); city.drop(city.citizens[9], house); lesson()
        assertEquals(Target.Grab(Item.Person(city.citizens[8])), target())
    }

    @Test fun nobodyInsideAFullHouseIsPointedAtWhileOthersWaitOutside() {
        val house = build(BuildingKind.HOUSE, 0); build(BuildingKind.FARM, 1)
        city.citizens.drop(3).take(4).forEach { city.drop(it, house) }; lesson()
        assertNull((((target() as Target.Grab).item) as Item.Person).citizen.home)
    }

    @Test fun someoneWhoNeverFarmsStillMeetsAStorm() {
        build(BuildingKind.SHOP, 0); repeat(400) { lesson() }; assertFalse(tutorial.stormsMayCome)
        repeat(60) { lesson() }; assertTrue(tutorial.stormsMayCome); assertEquals(Lesson.BUILD_HOUSE, lesson())
        repeat(1450) { lesson() }; assertNull("it stops insisting", lesson())
    }

    @Test fun nothingStartsBeforeTheFirstBuilding() {
        repeat(3000) { lesson() }; assertEquals(Lesson.BUILD_HOUSE, lesson()); assertFalse(tutorial.stormsMayCome)
    }

    @Test fun thePanelSaysTheSameAsTheArrow() {
        lesson(); assertEquals("Pinch and hold the house. Let go over the island", statusOf(city, tutorial.lesson).wish)
        build(BuildingKind.HOUSE, 0); lesson()
        assertEquals("Pinch and hold a person. Let go over the house", statusOf(city, tutorial.lesson).wish)
    }

    /** Whoever farms last and wins as fast as possible still meets the storm. */
    @Test fun nobodyWinsBeforeTheFirstStorm() {
        val city = City(IslandGrid(Sizes.CELL, 0.25f)); val tutorial = Tutorial(city); val storm = Storm()
        var stormAt = 0f; var t = 0f
        fun run(seconds: Int) = repeat(seconds * 10) {
            storm.advance(0.1f, tutorial.stormsMayCome); city.advance(0.1f); tutorial.update(storm.phase, 0.1f); t += 0.1f
            if (stormAt == 0f && storm.phase == Storm.Phase.OVER) stormAt = t
        }
        var col = -3
        for (kind in listOf(BuildingKind.HOUSE, BuildingKind.PARK, BuildingKind.HOUSE, BuildingKind.SHOP, BuildingKind.HOUSE, BuildingKind.FARM)) {
            while (city.deliveries == 0) run(1)
            val b = city.place(kind, Cell(if (kind == BuildingKind.PARK) 0 else col++, if (kind == BuildingKind.PARK) 1 else 0))!!; run(4)
            while (city.hasRoom(b)) { val p = city.citizens.find { if (kind.homes > 0) it.home == null else it.job == null } ?: break; city.drop(p, b); run(4) }
        }
        while (!city.goalReached && t < 600f) run(1)
        println("FIRST_STORM $stormAt WIN $t")
        assertTrue("storm at $stormAt, win at $t", stormAt > 0f && stormAt < t - 5f)
    }
}
