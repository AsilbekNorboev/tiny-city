package com.example.tinycity.content

import android.util.Log
import com.example.tinycity.BuildConfig
import com.example.tinycity.domain.Building
import com.example.tinycity.domain.BuildingKind
import com.example.tinycity.domain.Citizen
import com.example.tinycity.domain.City
import com.example.tinycity.domain.Cue
import com.example.tinycity.domain.Daylight
import com.example.tinycity.domain.DropResult
import com.example.tinycity.domain.Glider
import com.example.tinycity.domain.Hand
import com.example.tinycity.domain.IslandGrid
import com.example.tinycity.domain.Item
import com.example.tinycity.domain.Need
import com.example.tinycity.domain.Outcome
import com.example.tinycity.domain.Placement
import com.example.tinycity.domain.Sizes
import com.example.tinycity.domain.Spot
import com.example.tinycity.domain.Star
import com.example.tinycity.domain.Storm
import com.example.tinycity.domain.Target
import com.example.tinycity.domain.Tree
import com.example.tinycity.domain.Tutorial
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.hmd.HMDPose
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Shows the [City] on a floating island and lets the hand move things. It holds no game rules.
 * Create and use on the main thread.
 *
 * [headPose] gives the headset pose in Stage space, or null when there is none yet.
 */
class IslandScene(private val headPose: () -> HMDPose?) {
    var city = City(IslandGrid(Sizes.CELL, BUILD_RADIUS_M))
        private set
    private var hand = Hand(city)

    /** Origin is the centre of the island's top surface. Stage space has a floor origin, +Y up. */
    val root: Entity = Entity().apply {
        setName("island")
        moveTo(0f, DEFAULT_HEIGHT_M, -DEFAULT_DISTANCE_M)
    }
    private var rootAt = Spot(0f, DEFAULT_HEIGHT_M, -DEFAULT_DISTANCE_M)
    private var placing = true

    /** One movable thing. [height] is measured from its base to its top. */
    private inner class Prop(var item: Item, val entity: Entity, val height: Float, spot: Spot, val body: Entity? = null) {
        val glider = Glider(spot)
        val icons = mutableMapOf<Need, Entity>()
        var grabHeight = 0f to Sizes.PERSON_HEIGHT

        fun show() = entity.moveTo(glider.x, glider.y, glider.z)
    }

    /** First, because everything below is made of these. */
    private val toys = Toys()
    private val props = mutableListOf<Prop>()
    private val houses = mutableListOf<HouseView>()
    private var heldHouse: HouseView? = null
    private val wishIcons = WishIcons(toys)
    private val cloud = Cloud(toys)
    private val stormTest = testing("TinyCityStorms")
    private val slowTest = testing("TinyCitySlow")
    private var frameBegan = System.nanoTime()
    private var storm = newStorm()
    private var tutorial = Tutorial(city)
    private val star = Star()
    private val starView = StarView(toys)
    private val starTest = testing("TinyCityStar")
    private var starLabel: Entity? = null
    private var starAge = 0f
    private val confetti = Confetti(toys)
    private val sky = SkyView(toys)
    private val nightTest = testing("TinyCityNight")
    private var daylight = newDay()
    private var windowLight = 0f
    private var slowestDim = 0f
    private var tree = Tree()
    private val treeView = TreeView(toys)
    private var fruitFed = 0
    private var fruitStored = 0
    private var hungerTest = testing("TinyCityHunger")
    val lesson get() = tutorial.lesson

    /** True while the player holds what the lesson is about, so only the second half is left to do. */
    val halfDone get() = storm.phase == Storm.Phase.HELD || tree.held || target is Target.Place || target is Target.DropOn
    private val arrow = Arrow()
    private var target: Target? = null
    private val sounds = Sounds(root)

    /** Where the hand's last sound comes from. */
    private var handAt = Spot(0f, 0f, 0f)
    private var deliveriesHeard = city.deliveries
    private var sinceWishes = WISHES_EVERY_S
    private val goodMarker = marker(0.30f, 1f, 0.55f)
    private val badMarker = marker(1f, 0.55f, 0.15f)
    private val dots = toys.bright(ToyShapes.dots(city.grid.cells.map { Spot(city.grid.x(it), 0f, city.grid.z(it)) })).apply { enabled = false }
    private val unlit = listOf(dots, confetti.entity)
    private var placed = false
    private var waited = 0f
    private var backAgain = false

    /** Nothing moves and no clock runs while the app is paused. */
    var paused = false
        set(value) {
            if (field && !value && placed && !placing) {
                backAgain = true
                waited = 0f
            }
            field = value
        }
    private var pinchScale = 1f
    private var cheerLeft = 0f
    private var cheered = 0f
    /** Panels with text, and where they go. */
    private val panels = mutableListOf<Entity>()

    init {
        // The top of the grass is at y = 0.
        root.addChild(toys.solid(ToyShapes.island(GRASS_RADIUS_M, BuildingKind.entries.map(::traySpot), SHELF_M)))
        root.addChild(sky.entity)
        sky.show(daylight)
        root.addChild(dots)
        root.addChild(cloud.entity)
        root.addChild(arrow.entity)
        root.addChild(starView.entity)
        root.addChild(confetti.entity)
        root.addChild(treeView.entity)
        root.addChild(treeView.flying)
        root.addChild(goodMarker)
        root.addChild(badMarker)
        BuildingKind.entries.forEach { kind ->
            add(Prop(Item.New(kind), buildingEntity(kind), Sizes.BUILDING_HEIGHT, traySpot(kind)))
        }
        city.citizens.forEach(::addCitizen)
        root.enabled = false
    }

    /** Shows the main panel above the back of the island. */
    fun addPanel(panel: Entity) = addPanel(panel, Spot(0f, 0.34f, -0.42f))

    /** Names a building in the tray, just behind and above it. */
    fun addTrayLabel(kind: BuildingKind, panel: Entity) =
        addPanel(panel, traySpot(kind).let { Spot(it.x, it.y + 0.095f, it.z - 0.035f) })

    /** Shown under the star, and only together with it. */
    fun addStarLabel(panel: Entity) {
        panel.moveTo(STAR.x, STAR.y - 0.065f, STAR.z)
        starLabel = panel
    }

    private fun addPanel(panel: Entity, at: Spot) {
        panel.moveTo(at.x, at.y, at.z)
        panels += panel
        if (placed) root.addChild(panel)
    }

    /** False for a second hand's drag, which must not disturb the first. */
    fun isHolding(entity: Entity?): Boolean =
        heldEntity()?.let { entity == null || entity == it } ?: false

    private fun heldEntity(): Entity? = when {
        star.phase == Star.Phase.HELD || star.phase == Star.Phase.FLYING -> starView.entity
        storm.phase == Storm.Phase.HELD -> cloud.entity
        tree.held -> treeView.entity
        heldHouse != null -> heldHouse?.lid
        hand.item != null -> props.find { it.item == hand.item }?.entity
        else -> null
    }

    fun canGrab(entity: Entity?): Boolean = entity == cloud.entity || entity == starView.entity || entity == treeView.entity || houses.any { it.lid == entity } || props.any { it.entity == entity }

    /** True when the star was picked up. */
    fun grabStar(entity: Entity?): Boolean {
        if (entity != starView.entity || heldEntity() != null || !star.grab()) return false
        setPinchScale(STAR, eyeSpot())
        play(Cue.PICK, STAR)
        return true
    }

    /** True when the tree was taken hold of. */
    fun grabTree(entity: Entity?): Boolean {
        if (entity != treeView.entity || heldEntity() != null) return false
        tree.grab()
        fruitFed = 0
        fruitStored = 0
        val crown = TreeView.AT.copy(y = TreeView.CROWN_Y)
        setPinchScale(crown, eyeSpot())
        play(Cue.PICK, crown)
        return true
    }

    /** Every swing sends fruit to whoever needs it most. */
    private fun shakeTree(dx: Float) {
        if (!tree.shake(dx)) return
        sounds.play(Cue.RUSTLE, TreeView.AT.copy(y = TreeView.CROWN_Y))
        val waiting = city.hungry.filterNot(treeView::isFlyingTo)
        val dropped = tree.drop(if (waiting.isEmpty()) 1 else minOf(Tree.FRUIT_PER_SWING, waiting.size))
        repeat(dropped) { treeView.send(waiting.getOrNull(it), tree.lean, order = it) }
        if (waiting.isEmpty()) fruitStored += dropped else fruitFed += dropped
    }

    private fun showTree(deltaSeconds: Float) {
        tree.advance(deltaSeconds)
        treeView.advance(tree, deltaSeconds, ::fruitSpotOf) { citizen, at ->
            city.giveFruit(citizen)
            if (citizen == null) return@advance
            sounds.play(Cue.MUNCH, at)
            props.find { (it.item as? Item.Person)?.citizen == citizen && hidingHouse(citizen) == null }?.glider?.hop()
        }
    }

    /** At their head, or on the roof they are under. */
    private fun fruitSpotOf(citizen: Citizen): Spot {
        val glider = props.first { (it.item as? Item.Person)?.citizen == citizen }.glider
        val y = if (hidingHouse(citizen) != null) HouseView.MARKERS_Y else glider.y + Sizes.PERSON_HEIGHT
        return Spot(glider.x, y, glider.z)
    }

    /** True when the storm cloud was picked up. */
    fun grabStorm(entity: Entity?): Boolean {
        if (entity != cloud.entity || heldEntity() != null || !storm.grab()) return false
        setPinchScale(storm.at, eyeSpot())
        play(Cue.PICK, storm.at)
        return true
    }

    /** True when a roof was taken hold of. */
    fun grabRoof(entity: Entity?): Boolean {
        val house = houses.find { it.lid == entity && it.full } ?: return false
        if (heldEntity() != null) return false
        heldHouse = house
        house.roof.grab()
        val at = spotOf(house.building)
        setPinchScale(at.copy(y = Sizes.BUILDING_HEIGHT + house.roof.lift), eyeSpot())
        play(Cue.PICK, at)
        return true
    }

    /** Picks up a building or a person. Returns what was picked up, or null while something else is held. */
    fun grab(entity: Entity?): Item? {
        if (heldEntity() != null) return null
        val prop = props.find { it.entity == entity } ?: return null
        if (prop.item is Item.New && city.deliveries == 0) return null
        val eye = eyeSpot()
        // Someone inside a closed house was pinched by the marker over its roof, so start from there.
        val hidden = (prop.item as? Item.Person)?.let { hidingHouse(it.citizen) } != null
        val height = if (hidden) prop.grabHeight.first + prop.grabHeight.second / 2f else prop.height / 2f
        val center = Spot(prop.glider.x, prop.glider.y + height, prop.glider.z)
        hand.grab(prop.item, center, eye, byMarker = hidden)
        val wish = (prop.item as? Item.Person)?.let { city.wish(it.citizen) }
        // In an open house it may never have been shown yet.
        if (wish != null) prop.icons.getOrPut(wish) { wishIcons.create(wish).also(prop.entity::addChild) }
        prop.icons.forEach { (need, icon) ->
            icon.moveTo(0f, Sizes.PERSON_HEIGHT + ICON_GAP_M, 0f)
            icon.setShown(need == wish)
        }
        (prop.item as? Item.Person)?.let { person -> houses.find { it.building == person.citizen.standsOn }?.roof?.stayOpen() }
        setPinchScale(center, eye)
        follow()
        play(Cue.PICK, center)
        return prop.item
    }

    /** The user's eyes, measured from the island. */
    private fun eyeSpot(): Spot =
        headPose()?.let { root.convertPositionFrom(it.position, null) }?.takeIf { it.y > 0.05f }?.let { Spot(it.x, it.y, it.z) }
            ?: Spot(0f, Placement.BELOW_EYES, Placement.DISTANCE)

    private fun setPinchScale(center: Spot, eye: Spot) {
        val forward = headPose()?.rotation?.rotateVector(Vector3(0f, 0f, -1f)) ?: Vector3(0f, 0f, -1f)
        val depth = (center.x - eye.x) * forward.x + (center.y - eye.y) * forward.y + (center.z - eye.z) * forward.z
        pinchScale = depth.coerceAtLeast(MIN_DEPTH_M) / ARM_M
    }

    fun moveHand(dx: Float, dy: Float, dz: Float) {
        if (heldEntity() == starView.entity) return star.move(dy)
        if (tree.held) return shakeTree(dx)
        if (storm.phase == Storm.Phase.HELD) {
            storm.move(dx, dy, dz)
            handAt = storm.at
            return
        }
        heldHouse?.let { return it.roof.move(dy) }
        hand.move(dx, dy, dz)
        follow()
        hand.holdAt?.let { handAt = it }
    }

    private fun play(cue: Cue, at: Spot) {
        handAt = at
        sounds.play(cue, at)
    }

    /** The sound of what the hand just did, from where the hand was. */
    fun playAtHand(cue: Cue) = sounds.play(cue, handAt)

    fun mute(on: Boolean) = sounds.mute(on)

    /**
     * For look-and-pinch, where the hand is nowhere near the thing it holds. The hand moves as if it were
     * [ARM_M] from the eye, and the held thing follows the line through it, near or far.
     */
    fun movePinchedHand(dx: Float, dy: Float, dz: Float) = moveHand(dx * pinchScale, dy * pinchScale, dz * pinchScale)

    fun release(): Outcome? {
        if (star.phase == Star.Phase.FLYING) return null
        if (star.phase == Star.Phase.HELD) return if (star.release()) Outcome.NewIsland else Outcome.StarDropped
        if (tree.held) {
            tree.release()
            return Outcome.TreeShaken(fruitFed, fruitStored, empty = tree.fruit == 0)
        }
        heldHouse?.let { return releaseRoof(it) }
        if (storm.phase == Storm.Phase.HELD) return if (storm.release((System.nanoTime() - frameBegan) / 1e9f)) {
            tutorial.stormThrown()
            cheerFor(CHEER_S)
            Outcome.StormThrown
        } else {
            Outcome.StormStayed
        }
        return hand.release().also {
            if (it is Outcome.Built) showNewBuilding(it.building)
            settle()
        }
    }

    private fun releaseRoof(house: HouseView): Outcome {
        heldHouse = null
        if (!house.roof.release()) return Outcome.RoofDropped
        val home = city.citizens.filter { it.standsOn == house.building }
        props.filter { (it.item as? Item.Person)?.citizen in home }.forEach { it.glider.hop() }
        return Outcome.RoofLifted(home)
    }

    /**
     * The system ended the drag. A fast hand can outrun tracking, so a throw or a lifted roof still counts.
     * The star does not: nobody let go of it, and a new island cannot be undone.
     */
    fun dragLost(): Outcome? = 
        if (storm.phase == Storm.Phase.HELD || heldHouse != null || tree.held) release() else cancel()

    /** Changes nothing, for when the app pauses or the view moves. */
    fun cancel(): Outcome? {
        if (star.phase == Star.Phase.HELD) {
            star.cancel()
            return Outcome.StarDropped
        }
        if (tree.held) return release()
        heldHouse?.let {
            it.roof.shut()
            heldHouse = null
            return null
        }
        if (storm.phase == Storm.Phase.HELD) {
            storm.cancel()
            return Outcome.StormStayed
        }
        return hand.cancel().also { settle() }
    }

    /** The user recentred their view, so bring the island back in front of them. */
    fun placeAgain() {
        waited = 0f
        placing = true
    }

    fun advance(sinceLast: Float) {
        if (paused) return
        // One long gap, as after a pause, must not count as playing time.
        val deltaSeconds = min(sinceLast, LONGEST_STEP_S)
        if (backAgain) checkPlace(deltaSeconds)
        if (placing) placeIsland(deltaSeconds)
        if (!placed) return
        frameBegan = System.nanoTime()
        // For testing throws when the headset is busy.
        if (slowTest && storm.phase == Storm.Phase.HELD) Thread.sleep(SLOW_FRAME_MS)
        val stormBefore = storm.phase
        storm.advance(deltaSeconds, running = tutorial.stormsMayCome && city.calm || stormTest && city.buildings.isNotEmpty())
        if (stormBefore == Storm.Phase.AWAY && storm.phase == Storm.Phase.ARRIVING) sounds.play(Cue.STORM, storm.at)
        sounds.advance(deltaSeconds, raining = storm.overIsland, storm.at)
        city.stormy = storm.overIsland
        city.skyClear = storm.phase == Storm.Phase.AWAY
        cloud.entity.setShown(storm.phase != Storm.Phase.AWAY)
        if (storm.phase != Storm.Phase.AWAY) {
            cloud.show(storm.at.x, storm.at.y, storm.at.z, storm.size * (1f - star.gone), storm.overIsland, deltaSeconds)
        }
        hand.advance(deltaSeconds)
        val wonBefore = city.goalReached
        val famineBefore = city.famine
        city.advance(deltaSeconds)
        if (hungerTest && city.citizens.any { it.home != null }) {
            hungerTest = false
            city.startFamine()
        }
        if (city.famine && !famineBefore) {
            tree.ripen()
            sounds.play(Cue.HUNGRY, Spot(0f, Sizes.BUILDING_HEIGHT, 0f))
        }
        if (city.famine != famineBefore) Log.i("TinyCityLesson", "famine ${city.famine}")
        if (city.goalReached && !wonBefore) {
            cheerFor(WIN_CHEER_S)
            confetti.burst()
            sounds.play(Cue.WIN, Spot(0f, Sizes.BUILDING_HEIGHT, 0f))
        }
        if (city.deliveries > deliveriesHeard) sounds.play(Cue.DELIVERY, traySpot(BuildingKind.SHOP))
        deliveriesHeard = city.deliveries
        cheer(deltaSeconds)
        // The partner who would come along can hardly wait.
        hand.companion?.takeIf { hidingHouse(it) == null }?.let { eager ->
            props.find { (it.item as? Item.Person)?.citizen == eager }?.glider?.hop()
        }
        houses.forEach {
            val before = it.roof.lift
            it.advance(deltaSeconds, carried = (hand.item as? Item.Structure)?.building == it.building)
            if (before > 0f && it.roof.lift == 0f && !it.roof.held) sounds.play(Cue.ROOF_DOWN, spotOf(it.building))
        }
        teach(deltaSeconds)
        confetti.advance(deltaSeconds)
        showDaylight(deltaSeconds)
        showTree(deltaSeconds)
        showStar(deltaSeconds)
        sinceWishes += deltaSeconds
        if (sinceWishes >= WISHES_EVERY_S) {
            sinceWishes = 0f
            props.forEach(::showWish)
            if (BuildConfig.DEBUG) mostShapes = max(mostShapes, shapesShown(root))
        }
        props.forEach {
            // Nothing ready means an empty tray.
            if (it.item is Item.New) it.entity.setShown(city.deliveries > 0)
            if (!it.glider.settled) {
                it.glider.advance(deltaSeconds)
                it.show()
            }
            // Nobody can see who is at home under a shut roof, so the headset need not draw them.
            it.body?.setShown(!it.glider.settled || (it.item as Item.Person).citizen.standsOn?.let(::isShut) != true)
        }
    }

    fun destroy() {
        sounds.close()
        root.destroy()
        toys.close()
    }

    private fun newDay() = if (nightTest) Daylight(Daylight.EVENING) else Daylight()

    /** The most shapes the headset ever had to draw at once, without text. PICO advises about 30. */
    private var mostShapes = 0
        set(value) {
            if (value > field) Log.i("TinyCityLoad", "most shapes $value")
            field = value
        }

    private fun shapesShown(entity: Entity): Int =
        if (!entity.selfEnabled) 0 else (if (entity is ModelEntity) 1 else 0) + entity.getChildren().sumOf(::shapesShown)

    /** With electricity, windows light up at night. */
    private fun showDaylight(deltaSeconds: Float) {
        val wasDay = daylight.isDay
        // Time waits for the first building, but a new island may still have to get its daylight back.
        if (city.buildings.isNotEmpty()) daylight.advance(deltaSeconds)
        sky.show(daylight)
        val started = System.nanoTime()
        sky.dim(root, daylight, except = unlit)
        slowestDim = max(slowestDim, (System.nanoTime() - started) / 1_000_000f)
        val wanted = if (city.hasPower) 1f - daylight.brightness else 0f
        val step = deltaSeconds / WINDOWS_FADE_S
        windowLight += (wanted - windowLight).coerceIn(-step, step)
        toys.showWindows(daylight.brightness, windowLight)
        if (daylight.isDay != wasDay) Log.i("TinyCityLesson", "day=${daylight.isDay} power=${city.hasPower} slowest dim $slowestDim ms")
    }

    private fun newStorm() = if (stormTest) Storm(3f, 3f) else Storm()

    /** The star comes after the win, when there is no room left, or when a game has gone on for long. */
    private fun showStar(deltaSeconds: Float) {
        // After a win, let the cheering finish first.
        val finished = city.goalReached && cheerLeft <= 0f || city.isFull
        if (star.phase == Star.Phase.HIDDEN && (finished || tutorial.playedFor >= STAR_ANYWAY_S || starTest && city.buildings.isNotEmpty())) {
            star.show()
            starAge = 0f
            sounds.play(Cue.DELIVERY, STAR)
        }
        starAge += deltaSeconds
        val done = star.advance(deltaSeconds)
        if (done) startOver()
        val shown = star.phase != Star.Phase.HIDDEN
        starView.entity.setShown(shown)
        starLabel?.let {
            if (shown && !it.isIn(root)) root.addChild(it)
            it.setShown(shown && star.phase != Star.Phase.FLYING)
        }
        if (!shown) return
        val size = (1f - star.gone).coerceAtLeast(0.01f)
        val grown = (starAge / STAR_GROWS_S).coerceIn(0.01f, 1f)
        starView.show(STAR.copy(y = STAR.y + star.lift), size * grown, deltaSeconds)
        if (star.phase == Star.Phase.FLYING) {
            props.filter { it.item !is Item.New }.forEach { it.entity.transform { scaleVector = Vector3(size, size, size) } }
        }
    }

    /** A new city on the same island. */
    private fun startOver() {
        val started = System.nanoTime()
        val buildings = props.filter { it.item is Item.Structure }
        props.removeAll(buildings)
        sky.forgetAll()
        buildings.forEach { it.entity.destroy() }
        houses.clear()
        city = City(IslandGrid(Sizes.CELL, BUILD_RADIUS_M))
        hand = Hand(city)
        tutorial = Tutorial(city)
        storm = newStorm()
        tree = Tree()
        treeView.clear()
        deliveriesHeard = city.deliveries
        cheerLeft = 0f
        confetti.stop()
        daylight = newDay()
        sky.show(daylight)
        sinceWishes = WISHES_EVERY_S
        // The same ten people, but with nothing yet.
        props.forEach { prop ->
            val citizen = (prop.item as? Item.Person)?.let { city.citizens[it.citizen.id] } ?: return@forEach
            prop.item = Item.Person(citizen)
            prop.glider.rest = spotOf(citizen)
            prop.glider.jumpToRest()
            prop.show()
            prop.entity.transform { scaleVector = Vector3(1f, 1f, 1f) }
        }
        showMarkers()
        Log.i("TinyCityPlace", "new island took ${(System.nanoTime() - started) / 1_000_000} ms")
    }

    private fun teach(deltaSeconds: Float) {
        tutorial.update(storm.phase, deltaSeconds)
        val next = tutorial.target(hand.item, stormHeld = storm.phase == Storm.Phase.HELD, treeHeld = tree.held).takeIf { heldHouse == null } ?: Target.Star.takeIf { pointAtStar() }
        val tip = next?.let(::tipFor)
        arrow.show(tip, sideways = next == Target.Cloud, deltaSeconds)
        if (next != target) {
            target = next
            Log.i("TinyCityLesson", "$lesson ${next?.javaClass?.simpleName} ${tip?.x} ${tip?.y} ${tip?.z}")
        }
    }

    /** For a while, because it comes up at the side, where nobody is looking. */
    private fun pointAtStar() = star.phase == Star.Phase.RESTING && starAge < STAR_ARROW_S && heldEntity() == null &&
        (city.goalReached || city.isFull)

    /** Just above the thing itself, and above its label or marker. */
    private fun tipFor(target: Target): Spot = when (target) {
        is Target.Grab -> props.first { it.item == target.item }.let { prop ->
            val rest = prop.glider.rest
            if (prop.item is Item.New) {
                rest.copy(y = rest.y + OVER_LABEL_M)
            } else {
                rest.copy(y = rest.y + prop.grabHeight.first + prop.grabHeight.second + ARROW_GAP_M)
            }
        }
        is Target.Place -> Spot(city.grid.x(target.cell), OVER_CARRIED_M, city.grid.z(target.cell))
        is Target.DropOn -> spotOf(target.building).copy(y = OVER_CROWD_M)
        Target.Star -> STAR.copy(y = STAR.y + 0.06f)
        Target.Tree -> TreeView.AT.copy(y = 0.115f)
        Target.Cloud -> storm.at.copy(x = storm.at.x - BESIDE_CLOUD_M)
    }

    /** Roofs stay shut, or they would jump in front of a marker the player is about to pinch. */
    private fun cheerFor(seconds: Float) {
        cheerLeft = seconds
        cheered = 0f
    }

    /** Everyone hops for joy, one just after another. */
    private fun cheer(deltaSeconds: Float) {
        if (cheerLeft <= 0f) return
        cheerLeft -= deltaSeconds
        cheered += deltaSeconds
        props.forEach { prop ->
            val citizen = (prop.item as? Item.Person)?.citizen ?: return@forEach
            // Nobody jumps through a shut roof.
            if (cheered >= citizen.id * CHEER_STAGGER_S && hidingHouse(citizen) == null) prop.glider.hop()
        }
    }

    /**
     * Sets the island within reach, in front of and below the user's eyes, seated or standing.
     * The app's own origin can be anywhere near the user, so measure from the head.
     * The first poses after a start can be stale for about a second, so wait before trusting them.
     */
    private fun placeIsland(deltaSeconds: Float) {
        waited += deltaSeconds
        if (waited < POSE_WAIT_S) return
        val head = headPose()?.position
        if (head != null && head.y > MIN_EYE_HEIGHT_M) {
            val fromRoot = root.convertPositionFrom(head, null)
            rootAt = Placement.inFrontOf(rootAt, Spot(fromRoot.x, fromRoot.y, fromRoot.z))
            root.moveTo(rootAt.x, rootAt.y, rootAt.z)
            Log.i("TinyCityPlace", "head ${head.x} ${head.y} ${head.z}, island ${rootAt.x} ${rootAt.y} ${rootAt.z}")
        } else if (waited < POSE_TIMEOUT_S) {
            return
        }
        placing = false
        if (placed) return
        placed = true
        root.enabled = true
        // Attached only now: a panel added under a hidden parent does not appear.
        panels.forEach(root::addChild)
    }

    /** After a pause: someone may have walked off or put the headset on elsewhere, so bring the island along. */
    private fun checkPlace(deltaSeconds: Float) {
        waited += deltaSeconds
        if (waited < POSE_WAIT_S) return
        backAgain = false
        val head = headPose()?.position ?: return
        val fromRoot = root.convertPositionFrom(head, null)
        val strayed = head.y > MIN_EYE_HEIGHT_M && Placement.strayed(Spot(fromRoot.x, fromRoot.y, fromRoot.z))
        Log.i("TinyCityPlace", "back again, strayed=$strayed")
        if (strayed) placing = true
    }

    /** The one from the tray stays where it was dropped, and a fresh one appears in the tray. */
    private fun showNewBuilding(building: Building) {
        val started = System.nanoTime()
        val sample = props.first { it.item == Item.New(building.kind) }
        val from = Spot(sample.glider.x, sample.glider.y, sample.glider.z)
        val block = toys.building(building.kind)
        val entity = buildingEntity(building.kind, block)
        if (building.kind == BuildingKind.HOUSE) houses += HouseView(building, entity, block, toys)
        add(Prop(Item.Structure(building), entity, Sizes.BUILDING_HEIGHT, from))
        sample.glider.jumpToRest()
        sample.show()
        Log.i("TinyCityPlace", "${building.kind} took ${(System.nanoTime() - started) / 1_000_000} ms")
    }

    private fun buildingEntity(kind: BuildingKind, block: Entity = toys.building(kind)): Entity =
        grabbable(*HouseView.closedBoxes(kind)).apply { addChild(block) }

    private fun addCitizen(citizen: Citizen) {
        val entity = grabbable(Spot(0f, Sizes.PERSON_HEIGHT / 2f, 0f) to Vector3(GRAB_PERSON_M, Sizes.PERSON_HEIGHT, GRAB_PERSON_M))
        val body = toys.person(couple = citizen.id / 2)
        entity.addChild(body)
        add(Prop(Item.Person(citizen), entity, Sizes.PERSON_HEIGHT, spotOf(citizen), body))
    }

    private fun add(prop: Prop) {
        props += prop
        root.addChild(prop.entity)
        sky.welcome(prop.entity)
        prop.show()
    }

    /** Floats what this person wants most over their head. */
    private fun showWish(prop: Prop) {
        val citizen = (prop.item as? Item.Person)?.citizen ?: return
        if (prop.item == hand.item) return
        // With the roof off, the icons of the front two would cover the faces of the back two.
        val roofOff = houses.any { it.building == citizen.standsOn && it.full && it.roof.isOpen }
        val wish = city.wish(citizen).takeUnless { roofOff }
        val hidden = hidingHouse(citizen) != null
        // Markers over a roof are all there is to pinch, so they stand further apart and are easier to hit.
        val iconX = if (!hidden) 0f else if (prop.glider.rest.x < spotOf(citizen.standsOn!!).x) -MARKER_SPREAD_M else MARKER_SPREAD_M
        // Heights are measured from the person's feet.
        val iconY = when {
            !hidden -> Sizes.PERSON_HEIGHT + ICON_GAP_M
            prop.glider.rest.z < spotOf(citizen.standsOn!!).z -> HouseView.BACK_MARKERS_Y - prop.glider.rest.y
            else -> HouseView.MARKERS_Y - prop.glider.rest.y
        }
        if (wish != null) {
            prop.icons.getOrPut(wish) { wishIcons.create(wish).also(prop.entity::addChild) }.moveTo(iconX, iconY, 0f)
        }
        // The icon counts as part of the person, or pinching it would grab whatever is behind.
        val grabHeight = when {
            wish == null -> 0f to Sizes.PERSON_HEIGHT
            hidden -> iconY to WishIcons.HEIGHT_M
            else -> 0f to iconY + WishIcons.HEIGHT_M
        }
        if (prop.grabHeight != grabHeight) {
            prop.grabHeight = grabHeight
            val (from, height) = grabHeight
            val size = if (hidden) Vector3(GRAB_MARKER_M, height, 0.012f) else Vector3(GRAB_PERSON_M, height, GRAB_PERSON_M)
            prop.entity.setGrabBoxes(Spot(iconX, from + height / 2f, 0f) to size)
        }
        prop.icons.forEach { (need, icon) -> icon.setShown(need == wish) }
    }

    /** The tray curves around the back of the island, just off the grass. */
    private fun traySpot(kind: BuildingKind): Spot {
        val angle = (kind.ordinal - (BuildingKind.entries.size - 1) / 2f) * TRAY_STEP_RADIANS
        return Spot(sin(angle) * TRAY_RADIUS_M, TRAY_HEIGHT_M, -cos(angle) * TRAY_RADIUS_M)
    }

    private fun spotOf(building: Building) = Spot(city.grid.x(building.cell), 0f, city.grid.z(building.cell))

    /** On the roof of where they were last dropped, or waiting along the front edge. */
    private fun spotOf(citizen: Citizen): Spot {
        val building = citizen.standsOn
        if (building == null) {
            val angle = (citizen.id - (city.citizens.size - 1) / 2f) * RIM_STEP_RADIANS
            return Spot(sin(angle) * RIM_RADIUS_M, 0f, cos(angle) * RIM_RADIUS_M)
        }
        val place = city.citizens.filter { it.standsOn == building }.indexOf(citizen)
        val dx = if (place % 2 == 0) -ROOF_STEP_M else ROOF_STEP_M
        val dz = if (place < 2) ROOF_STEP_M else -ROOF_STEP_M
        val inside = houses.any { it.building == building && it.full }
        val y = when {
            inside -> if (place < 2) HouseView.FLOOR else HouseView.STEP
            else -> Sizes.BUILDING_HEIGHT + if (place < 2) 0f else Sizes.BACK_STEP
        }
        return Spot(city.grid.x(building.cell) + dx, y, city.grid.z(building.cell) + dz)
    }

    /** Held things follow the hand, and people ride along on a held building. */
    private fun follow() {
        val item = hand.item ?: return
        val at = hand.holdAt ?: return
        props.forEach { prop ->
            val rider = (prop.item as? Item.Person)?.citizen
            if (prop.item == item) {
                prop.glider.holdAt = at
            } else if (item is Item.Structure && rider?.standsOn == item.building) {
                val base = spotOf(item.building)
                prop.glider.holdAt = Spot(prop.glider.rest.x - base.x + at.x, prop.glider.rest.y + at.y, prop.glider.rest.z - base.z + at.z)
            }
        }
        showMarkers()
    }

    /** The closed house this person is inside of, if any. */
    private fun hidingHouse(citizen: Citizen): HouseView? = houses.find { it.building == citizen.standsOn && it.hidesPeople }

    private fun isShut(building: Building) = houses.any { it.building == building && it.full && it.roof.lift == 0f }

    private fun settle() {
        houses.forEach { it.setFull(city.residents(it.building).size == BuildingKind.HOUSE.homes) }
        props.forEach {
            it.glider.holdAt = null
            it.glider.rest = when (val item = it.item) {
                is Item.Structure -> spotOf(item.building)
                is Item.Person -> spotOf(item.citizen)
                is Item.New -> traySpot(item.kind)
            }
        }
        showMarkers()
    }

    private fun showMarkers() {
        val building = hand.targetBuilding
        val cell = hand.pointedCell ?: building?.cell
        val good = hand.targetCell != null || hand.preview == DropResult.MOVED_IN || hand.preview == DropResult.HIRED
        dots.setShown(hand.item is Item.Structure || hand.item is Item.New)
        goodMarker.setShown(cell != null && good)
        badMarker.setShown(cell != null && !good)
        cell?.let { (if (good) goodMarker else badMarker).moveTo(city.grid.x(it), MARKER_Y_M, city.grid.z(it)) }
    }

    /** Wider than a building, so it still shows around one. */
    private fun marker(red: Float, green: Float, blue: Float): Entity =
        ModelEntity(MeshResource.createBox(Vector3(MARKER_M, 0.002f, MARKER_M)), flat(red, green, blue))
            .apply { enabled = false }

    private companion object {
        const val BUILD_RADIUS_M = 0.25f
        const val GRASS_RADIUS_M = 0.30f
        const val DEFAULT_HEIGHT_M = 1.2f
        const val MIN_EYE_HEIGHT_M = 0.6f
        const val POSE_WAIT_S = 1.5f
        const val LONGEST_STEP_S = 0.5f
        const val WINDOWS_FADE_S = 1.5f

        /** Matches the emulator's simulated hand (6.3.1). Check it on a real headset. */
        const val ARM_M = 0.49f
        const val MIN_DEPTH_M = 0.2f
        const val POSE_TIMEOUT_S = 3f
        const val DEFAULT_DISTANCE_M = 1.1f
        const val MARKER_Y_M = 0.0015f
        const val MARKER_M = 0.085f
        const val ARROW_GAP_M = 0.008f
        const val OVER_LABEL_M = 0.12f
        const val OVER_CROWD_M = 0.13f

        /** Or the building in the player's hand would hide the arrow. */
        const val OVER_CARRIED_M = 0.15f
        const val SLOW_FRAME_MS = 120L
        const val BESIDE_CLOUD_M = 0.095f

        /** People on one roof stand 2.8 cm apart, so this is as wide as it can be. */
        const val GRAB_PERSON_M = 0.028f
        const val ROOF_STEP_M = 0.014f
        const val MARKER_SPREAD_M = 0.003f
        const val GRAB_MARKER_M = 0.034f
        const val ICON_GAP_M = 0.012f
        const val WISHES_EVERY_S = 0.25f
        const val CHEER_S = 1.2f
        const val WIN_CHEER_S = 5f
        const val CHEER_STAGGER_S = 0.05f
        const val RIM_RADIUS_M = 0.275f
        const val RIM_STEP_RADIANS = 0.23f
        const val TRAY_RADIUS_M = 0.37f
        const val TRAY_HEIGHT_M = 0.03f
        const val TRAY_STEP_RADIANS = 0.30f
        const val SHELF_M = 0.08f

        /** To the right of the island, away from everything else that can be pinched. */
        val STAR = Spot(0.37f, 0.09f, 0.02f)
        const val STAR_ANYWAY_S = 240f
        const val STAR_GROWS_S = 0.6f
        const val STAR_ARROW_S = 15f
    }
}