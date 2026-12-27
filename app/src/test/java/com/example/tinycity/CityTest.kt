package com.example.tinycity

import com.example.tinycity.domain.Building
import com.example.tinycity.domain.BuildingKind
import com.example.tinycity.domain.BuildingKind.*
import com.example.tinycity.domain.Cell
import com.example.tinycity.domain.City
import com.example.tinycity.domain.DropResult
import com.example.tinycity.domain.IslandGrid
import com.example.tinycity.domain.Need
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SENSIBLE_SECONDS = 100

class CityTest {
    private val grid = IslandGrid(cellSize = 0.07f, buildRadius = 0.25f)
    private val city = City(grid)
    private fun City.run(seconds: Int) = repeat(seconds * 10) { advance(0.1f) }

    /** Places as soon as a delivery allows. */
    private fun City.build(kind: BuildingKind, col: Int, row: Int): Building {
        while (deliveries == 0) run(1)
        return place(kind, Cell(col, row))!!
    }

    @Test fun needsAddUpToOneHundred() = assertEquals(100, Need.entries.sumOf { it.points })

    @Test fun placingNeedsAFreeCellAndADelivery() {
        assertNotNull(city.place(HOUSE, Cell(0, 0)))
        assertNull(city.place(FARM, Cell(0, 0)))
        assertNull(city.place(FARM, Cell(9, 9)))
        assertEquals("a refused placement costs nothing", City.START_DELIVERIES - 1, city.deliveries)
        city.place(FARM, Cell(1, 0)); city.place(SHOP, Cell(2, 0))
        assertNull(city.place(PARK, Cell(0, 1)))
        city.run(City.DELIVERY_SECONDS.toInt() + 1)
        assertNotNull(city.place(PARK, Cell(0, 1)))
    }

    @Test fun deliveriesArriveAndStopPilingUp() {
        listOf(0, 1, 2).forEach { city.place(PARK, Cell(it, 0)) }
        assertEquals(0, city.deliveries)
        city.run(City.DELIVERY_SECONDS.toInt() + 1)
        assertEquals(1, city.deliveries)
        city.run(300)
        assertEquals(City.MAX_DELIVERIES, city.deliveries)
    }

    @Test fun droppingPeopleRespectsRoom() {
        val house = city.build(HOUSE, 0, 0); val farm = city.build(FARM, 1, 0); val park = city.build(PARK, 2, 0)
        city.citizens.take(4).forEach { assertEquals(DropResult.MOVED_IN, city.drop(it, house)) }
        assertEquals(DropResult.FULL, city.drop(city.citizens[4], house))
        assertNull(city.citizens[4].home)
        assertEquals("already lives there", DropResult.MOVED_IN, city.drop(city.citizens[0], house))
        city.citizens.take(2).forEach { assertEquals(DropResult.HIRED, city.drop(it, farm)) }
        assertEquals(DropResult.FULL, city.drop(city.citizens[2], farm))
        assertEquals(DropResult.NOTHING_TO_DO_HERE, city.drop(city.citizens[2], park))
    }

    @Test fun changingJobsFreesTheOldOne() {
        val a = city.build(POWER, 0, 0); val b = city.build(FARM, 1, 0)
        city.drop(city.citizens[0], a); city.drop(city.citizens[0], b)
        assertEquals(DropResult.HIRED, city.drop(city.citizens[1], a))
    }

    @Test fun partnersComeAlongWhenThereIsRoom() {
        val (ada, ben, cleo, dov) = city.citizens
        val house = city.build(HOUSE, 0, 0); val farm = city.build(FARM, 1, 0); val power = city.build(POWER, 2, 0); val shop = city.build(SHOP, 3, 0)
        assertEquals(ben, city.companion(ada, house)); city.drop(ada, house)
        assertEquals(listOf(ada, ben), city.residents(house)); assertEquals(house, ben.standsOn)
        assertNull("both are home already", city.companion(ada, house))
        assertNull("one job, so one goes", city.companion(ada, power)); city.drop(ada, power)
        assertNull(ben.job); assertEquals(house, ben.standsOn)
        city.drop(ben, farm); assertEquals("Ada keeps her own job", power, ada.job)
        assertNull("only one place left", city.companion(cleo, farm)); city.drop(cleo, farm); assertNull(dov.job)
    }

    @Test fun couplesMoveHouseTogetherButChangeJobsAlone() {
        val (ada, ben) = city.citizens
        val a = city.build(HOUSE, 0, 0); val b = city.build(HOUSE, 1, 0); val farm = city.build(FARM, 2, 0); val shop = city.build(SHOP, 3, 0)
        city.drop(ada, a); city.drop(ben, b); assertEquals(listOf(ada, ben), city.residents(b)); assertTrue(city.residents(a).isEmpty())
        city.drop(ada, farm); assertEquals(2, city.farmers); city.drop(ben, shop); assertEquals("the farm keeps running", 1, city.farmers)
        assertEquals("work does not change the home", b, ada.home)
        city.drop(ben, a); assertEquals(a, ada.home); assertEquals("Ada stays at work", farm, ada.standsOn); assertEquals(a, ben.standsOn)
    }

    @Test fun nobodyEverOverfillsABuilding() {
        val random = kotlin.random.Random(1)
        val all = listOf(HOUSE, HOUSE, FARM, SHOP, POWER, PARK).mapIndexed { i, kind -> city.build(kind, i - 3, 0) }
        repeat(5000) {
            val who = city.citizens.random(random); val on = all.random(random); val partner = city.companion(who, on)
            val result = city.drop(who, on)
            if (partner != null) assertTrue((partner.home == on || partner.job == on) && (result == DropResult.MOVED_IN || result == DropResult.HIRED))
            all.forEach { b -> assertTrue(city.residents(b).size <= b.kind.homes && city.workers(b).size <= b.kind.jobs) }
        }
    }

    @Test fun movingKeepsPeopleAndChangesWhatIsNear() {
        val house = city.build(HOUSE, 0, 0); city.build(PARK, 3, 0); val farm = city.build(FARM, 0, 1)
        val ada = city.citizens[0]; city.drop(ada, house)
        assertFalse(city.isMet(Need.PARK, ada))
        assertFalse(city.move(house, farm.cell))
        assertTrue(city.move(house, Cell(1, -1)))
        assertTrue(city.isMet(Need.PARK, ada))
        assertEquals(house, ada.home)
    }

    @Test fun twoFarmersFeedEveryoneAndNoFarmersStarveThem() {
        val farm = city.build(FARM, 0, 0)
        city.run(200)
        assertTrue(city.citizens.all { city.wish(it) == Need.FOOD })
        city.citizens.take(2).forEach { city.drop(it, farm) }
        city.run(120)
        repeat(300) { city.run(1); assertTrue(city.citizens.all { city.isMet(Need.FOOD, it) }) }
    }

    @Test fun frameRateDoesNotChangeTheOutcome() {
        fun play(fps: Int) = City(grid).apply {
            drop(citizens[0], place(HOUSE, Cell(0, 0))!!); drop(citizens[0], place(FARM, Cell(1, 0))!!)
            repeat(100 * fps) { advance(1f / fps) }
        }
        assertEquals(play(90).happiness, play(30).happiness, 0.2f)
    }

    @Test fun aShortageIsSharedFairly() {
        val farm = city.build(FARM, 0, 0)
        city.drop(city.citizens[1], city.build(POWER, 1, 0)); city.drop(city.citizens[0], farm)
        assertEquals(1, city.farmers)
        city.run(120)
        val secondsFed = IntArray(city.citizens.size)
        repeat(600) { city.run(1); city.citizens.forEachIndexed { i, c -> if (c.fed > 0f) secondsFed[i]++ } }
        assertTrue(secondsFed.joinToString(), secondsFed.min() > 0.8f * secondsFed.max())
    }

    @Test fun shopsWithoutHomesNeverWin() {
        repeat(5) { n -> val shop = city.build(SHOP, n - 2, 0); repeat(2) { city.drop(city.citizens[n * 2 + it], shop) } }
        city.run(1200)
        assertFalse(city.goalReached)
    }

    /** Players who build anything anywhere, but do fill each building. Careless play should cost time. */
    @Test fun randomPlayersAreSlowerButNotStuck() {
        val times = (1..200).map { seed ->
            val random = kotlin.random.Random(seed)
            val c = City(grid)
            var t = 0
            fun act(action: () -> Unit) { c.run(5); t += 5; action() }
            while (!c.goalReached && t < 900) {
                val free = grid.cells.filter(c::isFree)
                if (c.deliveries == 0 || free.isEmpty()) { act {}; continue }
                lateinit var b: Building
                act { b = c.place(BuildingKind.entries.random(random), free.random(random))!! }
                while (c.hasRoom(b)) {
                    val p = c.citizens.find { if (b.kind.homes > 0) it.home == null else it.job == null } ?: break
                    act { c.drop(p, b) }
                }
            }
            if (c.goalReached) t else 9999
        }.sorted()
        println("RANDOM p10=${times[20]} median=${times[100]} p90=${times[180]} worst=${times.last()} stuck=${times.count { it == 9999 }}")
        // A sensible player needs 100 s, see below.
        assertTrue("median ${times[100]}", times[100] >= 1.1 * SENSIBLE_SECONDS)
        assertTrue("stuck", times.count { it == 9999 } <= 10)
    }

    @Test fun theMostWantedNeedComesFirst() {
        assertEquals(Need.HOME to 10, city.mostWanted())
        val house = city.build(HOUSE, 0, 0); city.citizens.take(4).forEach { city.drop(it, house) }
        assertEquals(Need.HOME to 6, city.mostWanted())
        city.run(200)
        assertEquals(Need.FOOD to 10, city.mostWanted())
    }

    @Test fun doingNothingNeverWins() {
        city.run(1200)
        assertFalse(city.goalReached)
    }

    @Test fun housesAloneNeverWin() {
        listOf(0, 1, 2).map { city.build(HOUSE, it, 0) }.let { h -> city.citizens.forEachIndexed { i, c -> city.drop(c, h[i / 4]) } }
        city.run(1200)
        assertFalse(city.goalReached)
    }

    /** One action every five seconds, about how fast a new player drags things. */
    @Test fun aSensiblePlayerWinsInAFewMinutes() {
        var seconds = 0
        var drags = 0
        fun act(action: () -> Unit) {
            city.run(5); seconds += 5
            if (city.famine) { city.hungry.forEach(city::giveFruit); drags++; city.run(5); seconds += 5 }
            action()
        }
        val plan = listOf(HOUSE to Cell(0, 0), FARM to Cell(3, 0), POWER to Cell(-3, 0), HOUSE to Cell(1, 0),
            HOUSE to Cell(0, 1), PARK to Cell(1, 1), SHOP to Cell(2, 2), FARM to Cell(3, 1), SHOP to Cell(2, -2), SHOP to Cell(1, -3))
        for ((kind, cell) in plan) {
            while (city.deliveries == 0) act {}
            var built: Building? = null
            act { built = city.place(kind, cell)!! }; drags++
            while (city.hasRoom(built!!)) {
                val next = city.citizens.find { if (kind.homes > 0) it.home == null else it.job == null } ?: break
                act { city.drop(next, built!!) }; drags++
            }
            if (city.goalReached) break
        }
        while (!city.goalReached && seconds < 900) act {}
        println("WIN_AT ${seconds}s drags=$drags buildings=${city.buildings.size} happiness=${city.happiness}")
        assertTrue("won in $seconds s", city.goalReached && seconds in 90..360)
        assertEquals("keep SENSIBLE_SECONDS up to date", SENSIBLE_SECONDS, seconds)
        assertTrue("drags $drags", drags <= 22)
    }

    @Test fun aFinishedCityMakesEveryoneContent() {
        val houses = listOf(Cell(0, 0), Cell(1, 0), Cell(0, 1)).map { city.build(HOUSE, it.col, it.row) }
        val work = listOf(city.build(FARM, 3, 0), city.build(SHOP, 2, 2), city.build(POWER, -3, 0),
            city.build(FARM, 3, 1), city.build(SHOP, 2, -2), city.build(SHOP, 1, -3))
        city.build(PARK, 1, 1)
        city.citizens.forEachIndexed { i, c -> city.drop(c, houses[i / 4]) }
        for (w in work) repeat(w.kind.jobs) { city.citizens.find { it.job == null }?.let { c -> city.drop(c, w) } }
        city.run(300)
        assertTrue(city.citizens.all { city.wish(it) == null })
        assertEquals(100f, city.happiness, 0.5f)
    }
}
