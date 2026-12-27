package com.example.tinycity

import com.example.tinycity.domain.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class CueTest {
    private val folder = File("src/main/assets/audio")

    @Test fun everySoundExistsAndIsShortMonoAt48Khz() {
        for (name in Cue.entries.map { it.file } + "rain") {
            val wav = ByteBuffer.wrap(File(folder, "$name.wav").readBytes()).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(name, 1, wav.getShort(22).toInt()); assertEquals(name, 48000, wav.getInt(24))
            assertTrue(name, (wav.capacity() - 44) / 2 in 38400..4 * 48000)
            val loudest = (44 until wav.capacity() - 1 step 2).maxOf { abs(wav.getShort(it).toInt()) }
            assertTrue("$name is $loudest", loudest in 6000..24000)
        }
        assertEquals("a file nobody plays", Cue.entries.size + 1, folder.listFiles()!!.size)
    }

    @Test fun successAndRefusalSoundDifferent() {
        val city = City(IslandGrid(Sizes.CELL, 0.25f)); val house = city.place(BuildingKind.HOUSE, Cell(0, 0))!!
        val who = city.citizens[0]
        assertEquals(Cue.PLACE, cueFor(Outcome.Built(house)))
        assertEquals(Cue.MOVE_IN, cueFor(Outcome.Dropped(who, house, DropResult.MOVED_IN)))
        assertEquals(Cue.HIRED, cueFor(Outcome.Dropped(who, house, DropResult.HIRED)))
        for (nothing in listOf(Outcome.Dropped(who, house, DropResult.FULL), Outcome.Blocked(BuildingKind.FARM), Outcome.WentBack(Item.Person(who)), Outcome.StormStayed)) {
            assertEquals(Cue.BACK, cueFor(nothing))
        }
        assertEquals(Cue.BACK, cueFor(Outcome.Dropped(who, house, DropResult.NOTHING_TO_DO_HERE)))
        assertEquals(Cue.THROWN, cueFor(Outcome.StormThrown)); assertEquals(Cue.PLACE, cueFor(Outcome.Moved(house)))
        assertEquals(Cue.ROOF_UP, cueFor(Outcome.RoofLifted(emptyList()))); assertNull("it thuds on landing", cueFor(Outcome.RoofDropped))
    }
}