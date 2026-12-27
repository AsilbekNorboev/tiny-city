package com.example.tinycity

import com.example.tinycity.content.describe
import com.example.tinycity.content.statusOf
import com.example.tinycity.domain.*
import com.example.tinycity.domain.Target
import org.junit.Assert.*
import org.junit.Test

class TreeTest {
    private val tree = Tree()
    private fun City.run(seconds: Float) = repeat((seconds * 10).toInt()) { advance(0.1f) }

    /** Moves the hand in 1 cm steps, and counts how often that loosened fruit. */
    private fun shake(vararg metres: Float) = metres.sumOf { m -> val n = (kotlin.math.abs(m) / 0.01f).toInt(); (1..n).count { tree.shake(m / n) } }

    @Test fun everyTurnOfTheHandCounts() {
        tree.grab(); assertEquals(3, shake(0.05f, -0.08f, 0.08f, -0.08f))
        tree.release(); assertFalse("let go", tree.shake(-0.1f))
    }

    @Test fun aSmallShakeAroundThePinchCounts() {
        tree.grab(); assertEquals(5, shake(0.02f, -0.04f, 0.04f, -0.04f, 0.04f, -0.04f, 0.04f))
        tree.grab(); assertEquals(1, shake(-0.02f, 0.04f, -0.04f))
    }

    @Test fun pullingOrTremblingDropsNothing() {
        tree.grab(); assertEquals(0, shake(0.4f)); tree.grab(); assertEquals(0, shake(-0.4f))
        tree.grab(); assertEquals(0, shake(0.05f, -0.02f, 0.02f, -0.02f, 0.02f))
    }

    @Test fun theTreeRunsOutAndGrowsBack() {
        assertEquals(Tree.MAX_FRUIT, tree.drop(99)); assertEquals(0, tree.drop(3))
        repeat(310) { tree.advance(0.1f) }; assertEquals(2, tree.fruit)
        tree.ripen(); assertEquals(Tree.MAX_FRUIT, tree.fruit)
    }

    @Test fun itSwingsWithTheHandAndComesToRestUpright() {
        tree.grab(); shake(0.3f); repeat(60) { tree.advance(1f / 72f) }; assertEquals(Tree.MAX_LEAN, tree.lean, 0.003f)
        tree.release(); repeat(300) { tree.advance(1f / 30f); assertTrue(kotlin.math.abs(tree.lean) <= Tree.MAX_LEAN * 1.1f) }
        assertEquals(0f, tree.lean, 0.0005f)
    }

    /** A city that wins by itself. */
    private fun happyCity(farmers: Int = 2) = City(IslandGrid(Sizes.CELL, 0.25f)).apply {
        fun build(kind: BuildingKind, col: Int, row: Int = 0): Building { while (deliveries == 0) advance(0.1f); return place(kind, Cell(col, row))!! }
        val houses = listOf(-1, 0, 1).map { build(BuildingKind.HOUSE, it) }
        val farm = build(BuildingKind.FARM, 3); val shop = build(BuildingKind.SHOP, -3); build(BuildingKind.PARK, 0, 1); val power = build(BuildingKind.POWER, 0, 2)
        citizens.forEachIndexed { i, c -> drop(c, houses[i / 4]) }
        if (farmers == 1) drop(citizens[1], power)
        drop(citizens[0], farm); drop(citizens[2], shop)
        while (!famine) { advance(0.1f); check(!goalReached) }
    }

    @Test fun hungerComesDuringTheCountdownAndFruitEndsIt() {
        val city = happyCity(); val held = city.goalHeld
        assertTrue(held >= City.FAMINE_AFTER_SECONDS); assertEquals(10, city.hungry.size)
        city.run(1f); assertEquals("the countdown waits", held, city.goalHeld, 0.11f)
        while (city.hungry.isNotEmpty()) city.giveFruit(city.hungry[0])
        city.run(0.2f); assertFalse(city.famine); city.run(16f); assertTrue(city.goalReached); city.run(120f); assertFalse("once is enough", city.famine)
    }

    @Test fun farmersAloneEndItSlowly() {
        val city = happyCity(); var seconds = 0
        while (city.famine) { city.run(1f); seconds++ }
        println("FAMINE without fruit $seconds s, happiness ${city.happiness}")
        assertTrue("$seconds", seconds in 15..40); city.run(60f); assertTrue(city.goalReached)
    }

    @Test fun itWaitsForAClearSky() {
        val city = City(IslandGrid(Sizes.CELL, 0.25f)); city.skyClear = false
        val houses = listOf(-1, 0, 1).map { city.place(BuildingKind.HOUSE, Cell(it, 0))!! }; city.citizens.forEachIndexed { i, c -> city.drop(c, houses[i / 4]) }
        for ((kind, col) in listOf(BuildingKind.FARM to 3, BuildingKind.SHOP to -3)) { while (city.deliveries == 0) city.run(1f); val b = city.place(kind, Cell(col, 0))!!; city.drop(city.citizens.first { it.job == null }, b) }
        repeat(100) { city.advance(0.1f) }
        while (city.goalHeld < 8f) { city.advance(0.1f); assertFalse(city.famine) }
        city.skyClear = true; city.run(City.CALM_SECONDS - 1f); assertFalse("not right after a storm", city.famine)
        city.run(2f); assertTrue(city.famine); assertFalse(city.calm)
        city.hungry.forEach(city::giveFruit); city.run(1f); assertFalse(city.famine); assertFalse("no storm right after hunger", city.calm)
        city.run(City.CALM_SECONDS); assertTrue(city.calm)
    }

    @Test fun thePanelAndTheArrowPointAtTheTree() {
        val city = happyCity(); val tutorial = Tutorial(city); tutorial.update(Storm.Phase.AWAY, 0.1f)
        assertTrue(statusOf(city).title, statusOf(city).title.endsWith("Countdown paused"))
        assertEquals("No fruit left. It grows back slowly", describe(Outcome.TreeShaken(0, 0, empty = true), city))
        assertEquals(Lesson.HUNGER, tutorial.lesson); assertEquals(Target.Tree, tutorial.target(null, false)); assertNull(tutorial.target(null, false, treeHeld = true))
        assertEquals("Birds ate all the food! Pinch the tree and shake it", statusOf(city, tutorial.lesson).wish)
    }
}