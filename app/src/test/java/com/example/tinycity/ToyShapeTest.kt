package com.example.tinycity

import com.example.tinycity.content.Paint
import com.example.tinycity.content.ToyShape
import com.example.tinycity.content.ToyShapes
import com.example.tinycity.domain.BuildingKind
import com.example.tinycity.domain.Need
import com.example.tinycity.domain.Sizes
import com.example.tinycity.domain.Spot
import com.example.tinycity.domain.Tree
import com.example.tinycity.domain.solidsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToyShapeTest {
    private fun ToyShape.at(corner: Int) = positions.subList(corner * 3, corner * 3 + 3)
    private fun ToyShape.facing(corner: Int) = normals.subList(corner * 3, corner * 3 + 3)

    /** Otherwise the headset would not draw them, or light them from the wrong side. */
    private fun assertAllFaceOut(name: String, shape: ToyShape) {
        assertEquals(shape.positions.size, shape.normals.size)
        assertEquals(shape.positions.size, shape.paints.size * 3)
        shape.triangles.chunked(3).forEach { (a, b, c) ->
            val (ax, ay, az) = shape.at(a)
            val (bx, by, bz) = shape.at(b)
            val (cx, cy, cz) = shape.at(c)
            val (ux, uy, uz) = listOf(bx - ax, by - ay, bz - az)
            val (vx, vy, vz) = listOf(cx - ax, cy - ay, cz - az)
            val cross = listOf(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx)
            assertTrue("$name has an empty triangle", cross.any { it != 0f })
            for (corner in listOf(a, b, c)) {
                val along = shape.facing(corner).zip(cross).sumOf { (n, k) -> (n * k).toDouble() }
                assertTrue("$name faces in", along > 0.0)
            }
        }
    }

    private val everything = BuildingKind.entries.associate { it.name to ToyShapes.building(it) } + mapOf(
        "room" to ToyShapes.room(), "lid" to ToyShapes.lid(), "windows" to ToyShapes.houseWindows(),
        "person" to ToyShapes.person(Paint.SHIRT_RED), "sky" to ToyShapes.nightSky(listOf(Spot(0f, 0f, 0f))),
        "star" to ToyShapes.goldStar(), "cloud" to ToyShapes.stormCloud(), "rain" to ToyShapes.shower(0, of = 5, drops = 15),
        "confetti" to ToyShapes.confetti(3), "shop window" to ToyShapes.windows(BuildingKind.SHOP)!!,
        "island" to ToyShapes.island(0.3f, listOf(Spot(0f, 0.03f, -0.37f)), 0.08f), "dots" to ToyShapes.dots(listOf(Spot(0f, 0f, 0f))),
        "turned" to ToyShape().box(Paint.RED, 0.1f, 0.2f, 0.3f, 1f, 2f, 3f, roll = 40f, pitch = 25f),
    ) + Need.entries.associate { "wish $it" to ToyShapes.wish(it) } + (0..Tree.MAX_FRUIT).associate { "tree $it" to ToyShapes.tree(it) }

    @Test fun everySurfaceFacesOut() = everything.forEach { (name, shape) -> assertAllFaceOut(name, shape) }

    @Test fun buildingsStayInTheirCell() = BuildingKind.entries.forEach { kind ->
        val shape = ToyShapes.building(kind)
        shape.positions.chunked(3).forEach { (x, y, z) ->
            assertTrue("$kind $x $z", x in -Sizes.CELL / 2..Sizes.CELL / 2 && z in -Sizes.CELL / 2..Sizes.CELL / 2)
            // Higher would reach the name behind it in the tray.
            assertTrue("$kind $y", y in -1e-4f..0.081f)
        }
    }

    /** Two workers, or the front two residents, stand here. */
    @Test fun thereIsRoomToStandOnTheFrontHalf() = BuildingKind.entries.filter { it.homes + it.jobs > 0 }.forEach { kind ->
        val above = ToyShapes.building(kind).positions.chunked(3).filter { (_, y, _) -> y > Sizes.BUILDING_HEIGHT + 1e-4f }
        assertTrue("$kind", above.all { (_, _, z) -> z < 0.0025f })
    }

    /** Players look at the most colourful part of a building and pinch, so that must be the building. */
    @Test fun whatStandsOnARoofCanBePinched() = BuildingKind.entries.filter { it != BuildingKind.PARK }.forEach { kind ->
        val shape = ToyShapes.building(kind)
        shape.paints.indices.filter { shape.at(it)[1] >= Sizes.BUILDING_HEIGHT - 1e-5f }.groupBy { shape.paints[it] }.forEach { (paint, corners) ->
            val y = corners.map { shape.at(it)[1] }.average().toFloat()
            val z = corners.map { shape.at(it)[2] }.average().toFloat()
            assertTrue("$kind $paint $y $z", solidsOf(kind).any { y in it.bottom..it.top && (!it.backHalf || z <= 0f) })
        }
    }

    /** Pointing over the lawn must reach the building behind the park. */
    @Test fun theFrontOfTheParkIsLow() {
        val front = ToyShapes.building(BuildingKind.PARK).positions.chunked(3).filter { (_, _, z) -> z > 0.003f }.maxOf { (_, y, _) -> y }
        val solid = solidsOf(BuildingKind.PARK).first { !it.backHalf }
        assertEquals(front, solid.top, 0.002f)
    }

    @Test fun everythingTogetherIsLight() {
        val triangles = everything.values.sumOf { it.triangles.size / 3 }
        assertTrue("$triangles", triangles < 40_000)
    }
}
