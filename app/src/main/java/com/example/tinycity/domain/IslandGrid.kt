package com.example.tinycity.domain

import kotlin.math.hypot
import kotlin.math.roundToInt

data class Cell(val col: Int, val row: Int)

/** A round island covered in square cells. Positions are metres from the island's centre. */
class IslandGrid(val cellSize: Float, val buildRadius: Float) {
    val cells: List<Cell> = run {
        val reach = (buildRadius / cellSize).toInt()
        (-reach..reach).flatMap { row -> (-reach..reach).map { col -> Cell(col, row) } }.filter(::contains)
    }

    fun x(cell: Cell): Float = cell.col * cellSize

    fun z(cell: Cell): Float = cell.row * cellSize

    fun contains(cell: Cell): Boolean = hypot(x(cell), z(cell)) <= buildRadius

    /** The cell under a point, or null when the point is off the buildable area. */
    fun cellAt(x: Float, z: Float): Cell? =
        Cell((x / cellSize).roundToInt(), (z / cellSize).roundToInt()).takeIf(::contains)
}
