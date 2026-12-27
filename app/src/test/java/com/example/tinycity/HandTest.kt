package com.example.tinycity

import com.example.tinycity.domain.*
import org.junit.Assert.*
import org.junit.Test

class HandTest {
    private val grid = IslandGrid(Sizes.CELL, 0.25f)
    private val city = City(grid)
    private val hand = Hand(city)
    private val eye = Spot(0f, Placement.BELOW_EYES, Placement.DISTANCE)
    private val ada = city.citizens[0]
    private val rim = Spot(0f, Sizes.PERSON_HEIGHT / 2f, 0.275f)

    private fun build(kind: BuildingKind, cell: Cell): Building {
        while (city.deliveries == 0) city.advance(0.1f)
        return city.place(kind, cell)!!
    }

    /** Moves the hand sideways and up only, until it covers a point as seen from the eye. */
    private fun pointAt(from: Spot, to: Spot) {
        val t = (from.z - eye.z) / (to.z - eye.z)
        hand.move(eye.x + (to.x - eye.x) * t - from.x, eye.y + (to.y - eye.y) * t - from.y, 0f)
    }

    private fun wall(b: Building) = Spot(grid.x(b.cell), Sizes.BUILDING_HEIGHT * 0.7f, grid.z(b.cell) + Sizes.BUILDING / 2f)

    @Test fun aPersonCanPointAtAnyBuildingWhoseFrontIsVisible() {
        // Every other row, so each front wall can be seen.
        val built = grid.cells.filter { it.row % 2 == 0 }.map { build(BuildingKind.HOUSE, it) }
        built.forEach { b ->
            hand.grab(Item.Person(ada), rim, eye)
            pointAt(rim, wall(b))
            assertEquals(b, hand.targetBuilding)
            hand.cancel()
        }
    }

    @Test fun droppingOnAHouseMovesThemIn() {
        val house = build(BuildingKind.HOUSE, Cell(-1, 0))
        hand.grab(Item.Person(ada), rim, eye)
        pointAt(rim, wall(house))
        assertEquals(DropResult.MOVED_IN, hand.preview)
        assertNull("nothing happens before release", ada.home)
        assertEquals(Outcome.Dropped(ada, house, DropResult.MOVED_IN, partner = city.citizens[1]), hand.release())
        assertEquals(house, ada.home)
        assertEquals(house, ada.standsOn)
    }

    @Test fun aCancelledDragChangesNothing() {
        val house = build(BuildingKind.HOUSE, Cell(0, 0))
        hand.grab(Item.Person(ada), rim, eye); pointAt(rim, wall(house))
        assertEquals(Outcome.WentBack(Item.Person(ada)), hand.cancel())
        assertNull(ada.home)
        hand.grab(Item.Structure(house), Spot(0f, 0.025f, 0f), eye); hand.move(0.07f, 0f, 0f)
        hand.cancel()
        assertEquals(Cell(0, 0), house.cell)
        assertNull(hand.release())
    }

    @Test fun liftingSomeoneOffARoofAndLettingGoChangesNothing() {
        val front = build(BuildingKind.HOUSE, Cell(0, 1)); build(BuildingKind.HOUSE, Cell(0, 0))
        city.drop(ada, front)
        for ((dx, dy) in listOf(0.004f to 0.004f, 0.018f to 0f, -0.018f to 0f, 0f to 0.018f)) {
            hand.grab(Item.Person(ada), Spot(-0.014f, Sizes.BUILDING_HEIGHT + Sizes.PERSON_HEIGHT / 2f, 0.084f), eye)
            hand.move(dx, dy, 0f)
            assertTrue("$dx $dy", hand.release() is Outcome.WentBack)
            assertEquals(front, ada.home)
        }
    }

    @Test fun aPersonWhoBarelyMovedIsToldApartFromAMiss() {
        val house = build(BuildingKind.HOUSE, Cell(0, 1)); city.drop(ada, house)
        val from = Spot(-0.014f, Sizes.BUILDING_HEIGHT + Sizes.PERSON_HEIGHT / 2f, 0.084f)
        hand.grab(Item.Person(ada), from, eye); hand.move(0.01f, 0f, 0f)
        assertEquals(Outcome.WentBack(Item.Person(ada), barelyMoved = true), hand.release())
        hand.grab(Item.Person(ada), from, eye); hand.move(-0.3f, 0f, 0f)
        assertEquals(Outcome.WentBack(Item.Person(ada), barelyMoved = false), hand.release())
    }

    @Test fun theRaisedBackOfAHouseBelongsToThatHouse() {
        val front = build(BuildingKind.HOUSE, Cell(0, 1)); build(BuildingKind.HOUSE, Cell(0, 0))
        hand.grab(Item.Person(ada), rim, eye)
        pointAt(rim, Spot(0f, Sizes.BUILDING_HEIGHT + Sizes.BACK_STEP * 0.8f, 0.07f))
        assertEquals(front, hand.targetBuilding)
    }

    @Test fun someoneInAFullHouseCanBeSentToTheBuildingBehindFromAnyMarker() {
        val house = build(BuildingKind.HOUSE, Cell(2, 0)); city.citizens.take(4).forEach { city.drop(it, house) }
        val shop = build(BuildingKind.SHOP, Cell(2, -2))
        for ((dx, dy, dz) in listOf(Triple(-0.017f, 0.094f, 0.014f), Triple(0.017f, 0.094f, 0.014f), Triple(-0.017f, 0.118f, -0.014f), Triple(0.017f, 0.118f, -0.014f))) {
            val from = Spot(0.14f + dx, dy, dz)
            hand.grab(Item.Person(ada), from, eye, byMarker = true); pointAt(from, Spot(0.14f, Sizes.BUILDING_HEIGHT, -0.14f))
            assertNull("a tap chooses nothing", hand.targetBuilding)
            hand.advance(0.35f)
            assertEquals("$from", shop, hand.targetBuilding); hand.cancel()
        }
    }

    @Test fun theHouseRightBehindCanStillBeChosen() {
        val front = build(BuildingKind.HOUSE, Cell(0, 1)); val rear = build(BuildingKind.HOUSE, Cell(0, 0))
        city.drop(ada, front)
        hand.grab(Item.Person(ada), Spot(-0.014f, Sizes.BUILDING_HEIGHT + Sizes.PERSON_HEIGHT / 2f, 0.084f), eye)
        hand.move(0.014f, 0.032f, 0f)
        assertEquals(rear, hand.targetBuilding)
    }

    @Test fun missingEveryBuildingSendsThemBack() {
        build(BuildingKind.HOUSE, Cell(-2, 0))
        hand.grab(Item.Person(ada), rim, eye); pointAt(rim, Spot(0.14f, 0f, 0f))
        assertTrue(hand.release() is Outcome.WentBack)
    }

    @Test fun aNearMissSnapsToTheClosestBuilding() {
        val left = build(BuildingKind.HOUSE, Cell(-1, 0)); val right = build(BuildingKind.HOUSE, Cell(1, 0))
        for ((x, expected) in listOf(-0.015f to left, 0.015f to right, 0.125f to right, 0.17f to null)) {
            hand.grab(Item.Person(ada), rim, eye); pointAt(rim, Spot(x, Sizes.BUILDING_HEIGHT, 0f))
            assertEquals("x=$x", expected, hand.targetBuilding)
            hand.cancel()
        }
    }

    @Test fun aBuildingCannotLandOnAnother() {
        val house = build(BuildingKind.HOUSE, Cell(0, 0)); build(BuildingKind.FARM, Cell(1, 0))
        hand.grab(Item.Structure(house), Spot(0f, 0.025f, 0f), eye); hand.move(0.07f, 0f, 0f)
        assertNull(hand.targetCell)
        assertEquals(Cell(1, 0), hand.pointedCell)
        assertEquals(Outcome.Blocked(BuildingKind.HOUSE), hand.release())
        assertEquals(Cell(0, 0), house.cell)
    }

    private val tray = Spot(0.1f, 0.03f, -0.35f)
    private fun takeNew(kind: BuildingKind) = hand.grab(Item.New(kind), tray.copy(y = tray.y + Sizes.BUILDING_HEIGHT / 2f), eye)

    @Test fun aNewBuildingReachesEveryCellAndCostsOneDelivery() {
        grid.cells.forEach { cell ->
            takeNew(BuildingKind.SHOP); pointAt(tray, Spot(grid.x(cell), 0f, grid.z(cell)))
            assertEquals(cell, hand.targetCell)
            hand.cancel()
        }
        assertEquals("cancelling is free", City.START_DELIVERIES, city.deliveries)
        takeNew(BuildingKind.SHOP); pointAt(tray, Spot(0f, 0f, 0f))
        val built = (hand.release() as Outcome.Built).building
        assertEquals(Cell(0, 0), built.cell); assertEquals(BuildingKind.SHOP, built.kind)
        assertEquals(City.START_DELIVERIES - 1, city.deliveries)
    }

    @Test fun aMissedOrBlockedNewBuildingCostsNothing() {
        build(BuildingKind.HOUSE, Cell(0, 0))
        val before = city.deliveries
        takeNew(BuildingKind.FARM); pointAt(tray, Spot(0f, 0f, 0f))
        assertEquals(Outcome.Blocked(BuildingKind.FARM), hand.release())
        takeNew(BuildingKind.FARM); hand.move(2f, 0f, 0f)
        assertEquals(Outcome.WentBack(Item.New(BuildingKind.FARM)), hand.release())
        takeNew(BuildingKind.FARM)
        assertEquals("letting go at the tray", Outcome.WentBack(Item.New(BuildingKind.FARM)), hand.release())
        assertEquals(before, city.deliveries); assertEquals(1, city.buildings.size)
    }

    @Test fun aBuildingReachesEveryFreeCellWithoutMovingForwardOrBack() {
        val house = build(BuildingKind.HOUSE, Cell(0, 0))
        val from = Spot(0f, 0f, 0f)
        grid.cells.forEach { cell ->
            hand.grab(Item.Structure(house), from.copy(y = Sizes.BUILDING_HEIGHT / 2f), eye)
            pointAt(from, Spot(grid.x(cell), 0f, grid.z(cell)))
            assertEquals(cell, hand.targetCell)
            hand.cancel()
        }
    }

    @Test fun heldThingsStayWithinReachWhereverTheHandGoes() {
        hand.grab(Item.Person(ada), rim, eye); hand.move(0f, 9f, 0f)
        val at = hand.holdAt!!
        assertTrue(kotlin.math.hypot(at.x, at.z) <= 0.7f + 1e-3f)
    }

    @Test fun gliderHopsToItsNewSpotAndSettlesThere() {
        val g = Glider(Spot(0f, 0f, 0f))
        fun run(s: Float) = repeat((s * 72).toInt()) { g.advance(1f / 72f) }
        g.holdAt = Spot(0.1f, 0.08f, 0.1f); run(0.5f)
        assertEquals(0.08f, g.y, 0.001f); assertFalse(g.settled)
        g.holdAt = null; g.rest = Spot(-0.1f, 0.05f, 0f); run(1.5f)
        assertTrue(g.settled); assertEquals(0.05f, g.y, 0f); assertEquals(-0.1f, g.x, 0f)
    }
}
