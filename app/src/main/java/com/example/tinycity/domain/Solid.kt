package com.example.tinycity.domain

/**
 * A block that a building roughly fills, for pinching and pointing at it. As wide as the building,
 * from [bottom] to [top], and either as deep as the building or only its [backHalf].
 */
data class Solid(val bottom: Float, val top: Float, val backHalf: Boolean)

/** What the player can see and pinch: people stand in front, so what is on a roof is at the back. */
fun solidsOf(kind: BuildingKind): List<Solid> = when (kind) {
    // Over the lawn, the building behind can be seen, so it must be possible to pinch it too.
    BuildingKind.PARK -> listOf(Solid(0f, PARK_FRONT, backHalf = false), Solid(PARK_FRONT, PARK_TREES, backHalf = true))
    else -> listOf(
        Solid(0f, Sizes.BUILDING_HEIGHT, backHalf = false),
        Solid(Sizes.BUILDING_HEIGHT, Sizes.BUILDING_HEIGHT + Sizes.BACK_STEP, backHalf = true),
    )
}

/** The top of the bench. */
private const val PARK_FRONT = 0.023f

/** Below the tips of the trees, which are thin and would block what can be seen between them. */
private const val PARK_TREES = 0.038f
