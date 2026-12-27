package com.example.tinycity.domain

/** A moment that has its own sound. [file] is its name in assets/audio. */
enum class Cue(val file: String) {
    PICK("pick"),
    PLACE("place"),
    MOVE_IN("move_in"),
    HIRED("hired"),
    BACK("back"),
    STORM("storm"),
    THROWN("thrown"),
    ROOF_UP("roof_up"),
    ROOF_DOWN("roof_down"),
    DELIVERY("delivery"),
    WIN("win"),
    HUNGRY("hungry"),
    RUSTLE("rustle"),
    MUNCH("munch"),
}

/** What letting go sounds like. Everything that did not work shares one gentle sound. */
fun cueFor(outcome: Outcome): Cue? = when (outcome) {
    is Outcome.Built, is Outcome.Moved -> Cue.PLACE
    is Outcome.Dropped -> when (outcome.result) {
        DropResult.MOVED_IN -> Cue.MOVE_IN
        DropResult.HIRED -> Cue.HIRED
        DropResult.FULL, DropResult.NOTHING_TO_DO_HERE -> Cue.BACK
    }
    Outcome.StormThrown, Outcome.NewIsland -> Cue.THROWN
    is Outcome.RoofLifted -> Cue.ROOF_UP
    is Outcome.TreeShaken -> if (outcome.fed + outcome.stored > 0) null else Cue.BACK
    // It thuds when it lands, whoever let it fall.
    Outcome.RoofDropped -> null
    Outcome.StormStayed, Outcome.StarDropped, is Outcome.Blocked, is Outcome.WentBack -> Cue.BACK
}