package com.example.tinycity

import com.example.tinycity.content.describe
import com.example.tinycity.content.statusOf
import com.example.tinycity.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HudTest {
    private val city = City(IslandGrid(Sizes.CELL, 0.25f))
    private val ada = city.citizens[0]
    private fun City.run(seconds: Int) = repeat(seconds * 10) { advance(0.1f) }
    private fun build(kind: BuildingKind, col: Int, row: Int): Building {
        while (city.deliveries == 0) city.run(1)
        return city.place(kind, Cell(col, row))!!
    }
    private fun drop(c: Citizen, on: Building) = city.companion(c, on).let { describe(Outcome.Dropped(c, on, city.drop(c, on), it), city) }

    @Test fun anEmptyIslandAsksForAHouseAndWaits() {
        assertEquals("10 people need a home. Build a house", statusOf(city).wish)
        assertEquals("Build a house first. Pinch one at the back", describe(Item.Person(ada), city))
        assertEquals("Build a house first. Pinch one at the back", describe(Outcome.WentBack(Item.Person(ada)), city))
        city.run(600)
        assertEquals("nobody suffers before the game starts", "Happiness 15, goal 50", statusOf(city).title)
    }

    @Test fun hungerNamesTheStepThatHelps() {
        build(BuildingKind.HOUSE, 0, 0); city.run(120)
        assertEquals("10 people are hungry. Build a farm", statusOf(city).wish)
        val farm = build(BuildingKind.FARM, 1, 0)
        assertEquals("10 people are hungry. Put someone to work on the farm", statusOf(city).wish)
        city.citizens.take(2).forEach { city.drop(it, farm) }
        assertEquals("10 people are hungry. Food is on its way", statusOf(city).wish)
    }

    @Test fun aHouseWhoseResidentsAreAtWorkExplainsItself() {
        val house = build(BuildingKind.HOUSE, 0, 0); val farm = build(BuildingKind.FARM, 1, 0)
        assertEquals("Ada and Ben live in this house now", drop(ada, house))
        assertEquals("Dov and Cleo live in this house now. Lift the roof and say hello!", drop(city.citizens[3], house))
        val power = build(BuildingKind.POWER, 2, 0)
        assertEquals("Ada works at the power station now. One worker is enough. Homes light up at night!", drop(ada, power))
        assertEquals("4 people already live here, so Esme went back", drop(city.citizens[4], house))
        assertEquals("Finn and Esme work at the farm now", drop(city.citizens[5], farm))
        assertEquals("This farm has all its workers, so Gus went back", drop(city.citizens[6], farm))
    }

    @Test fun aLiftedRoofNamesTheFamily() {
        val c = city.citizens
        assertEquals("Ada, Ben and Cleo say hello!", describe(Outcome.RoofLifted(c.take(3)), city))
        assertEquals("Ada is home and says hello!", describe(Outcome.RoofLifted(c.take(1)), city))
        assertEquals("Nobody is home. They are all at work", describe(Outcome.RoofLifted(emptyList()), city))
    }

    @Test fun theTrayLineMatchesWhatCanBePlaced() {
        assertEquals("You can place 3 buildings", statusOf(city).tray)
        listOf(0, 1).forEach { build(BuildingKind.PARK, it, 0) }
        assertEquals("You can place 1 building", statusOf(city).tray)
        build(BuildingKind.PARK, 2, 0)
        assertEquals("Next building in 12 seconds", statusOf(city).tray)
    }

    @Test fun theGoalMustBeHeldAndADipStartsAgain() {
        val houses = listOf(-1, 0, 1).map { build(BuildingKind.HOUSE, it, 0) }
        city.citizens.forEachIndexed { i, c -> city.drop(c, houses[i / 4]) }
        val farm = build(BuildingKind.FARM, 3, 0); val shop = build(BuildingKind.SHOP, -3, 0); val park = build(BuildingKind.PARK, 0, 1)
        city.citizens.take(2).forEach { city.drop(it, farm) }; city.citizens.drop(2).take(2).forEach { city.drop(it, shop) }
        while (city.goalHeld < 10f) city.run(1)
        assertTrue(statusOf(city).title, Regex("Happiness 5\\d, goal 50\\. Hold it for (9|10)").matches(statusOf(city).title))
        city.move(park, Cell(0, -3)); city.drop(city.citizens[2], farm); city.drop(city.citizens[2], houses[0])
        listOf(city.citizens[0], city.citizens[1]).forEach { city.drop(it, shop) }
        var dipped = false
        repeat(120) { city.run(1); if (city.goalHeld == 0f) dipped = true }
        assertTrue("the city got worse", dipped || city.goalReached)
        city.move(park, Cell(0, 1)); city.citizens.take(2).forEach { city.drop(it, farm) }
        city.run(200)
        assertTrue(statusOf(city).title.startsWith("You did it! Happiness "))
    }
}