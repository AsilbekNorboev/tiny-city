package com.example.tinycity.content

import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.tinycity.domain.BuildingKind
import com.example.tinycity.domain.Outcome
import com.example.tinycity.domain.cueFor
import com.pico.spatial.core.ecs.event.SceneEvents
import com.pico.spatial.tracking.hmd.HMDTrackingProvider
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.AttachmentPanelStyle
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.data.InteractionKind
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.geometry.Offset3D
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.spatial.ui.platform.LocalSpatialContainerRecenterManager
import com.pico.spatial.ui.platform.Material
import com.pico.spatial.ui.platform.SpatialContainerRecenterListener

private const val HINT_PANEL = "hint"
private const val STAR_PANEL = "star"
private const val STATUS_EVERY_SECONDS = 0.25f

@Composable
fun HomeStage() {
    val context = LocalContext.current
    val density by rememberUpdatedState(LocalDensity.current)
    val lengths by rememberUpdatedState(LocalPhysicalLengthConverter.current)
    val headTracking = remember { HMDTrackingProvider() }
    val scene = remember { IslandScene { headTracking.latestData?.hmdPose } }
    val subscription = remember { arrayOfNulls<AutoCloseable>(1) }
    var hint by remember { mutableStateOf(FIRST_HINT) }
    val hintStyle = AttachmentPanelStyle(backgroundMaterial = Material.Regular, cornerRadius = 24.dp)
    val labelStyle = AttachmentPanelStyle(backgroundMaterial = Material.Regular, cornerRadius = 10.dp)

    var status by remember { mutableStateOf(statusOf(scene.city, scene.lesson, scene.halfDone)) }

    fun say(text: String) {
        hint = text
        Log.i("TinyCity", text)
    }

    fun finish(outcome: Outcome?) {
        outcome?.let { say(describe(it, scene.city)) }
    }

    fun letGo(outcome: Outcome?) {
        outcome?.let { cueFor(it)?.let(scene::playAtHand) }
        finish(outcome)
    }

    DisposableEffect(scene) {
        headTracking.start()
        onDispose {
            headTracking.stop()
            subscription[0]?.close()
            scene.destroy()
        }
    }

    // A pause can end a drag without telling us, so let go of anything held.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                finish(scene.cancel())
                scene.mute(true)
                scene.paused = true
            }
            if (event == Lifecycle.Event.ON_RESUME) {
                scene.mute(false)
                scene.paused = false
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val recentering = LocalSpatialContainerRecenterManager.current
    DisposableEffect(recentering) {
        val listener = object : SpatialContainerRecenterListener {
            override fun onRecenter() {
                finish(scene.cancel())
                scene.placeAgain()
            }
        }
        recentering.register(listener)
        onDispose { recentering.unregister(listener) }
    }

    SpatialView(
        // Key on the scene only: restarting this during a drag would drop the block's release event.
        modifier = Modifier.fillMaxSize().pointerInput(scene) {
            fun metres(pixels: Float): Float =
                with(density) { lengths.dpToLength(pixels.toDp(), LengthUnit.Meters) }
            var lastHand = Offset3D.Zero
            detectSpatialDragGesture(
                context = context,
                targetedToEntity = TargetEntity.any { scene.canGrab(it) },
                onDragStart = start@{ _, start ->
                    // The island is within reach, and brushing it with a finger is not picking it up.
                    if (start.interactionKind == InteractionKind.Poke) return@start
                    if (scene.grabStorm(start.targetEntity)) {
                        lastHand = start.inputDevicePose.rawPosition
                        say(STORM_HELD)
                    }
                    if (scene.grabStar(start.targetEntity)) {
                        lastHand = start.inputDevicePose.rawPosition
                        say(STAR_HELD)
                    }
                    if (scene.grabTree(start.targetEntity)) {
                        lastHand = start.inputDevicePose.rawPosition
                        say(TREE_HELD)
                    }
                    if (scene.grabRoof(start.targetEntity)) {
                        lastHand = start.inputDevicePose.rawPosition
                        say(ROOF_HELD)
                    }
                    scene.grab(start.targetEntity)?.let {
                        lastHand = start.inputDevicePose.rawPosition
                        say(describe(it, scene.city))
                    }
                },
                onDragEnd = { if (scene.isHolding(it.targetEntity)) letGo(scene.release()) },
                onDragCancel = { if (scene.isHolding(it.targetEntity)) letGo(scene.dragLost()) },
            ) { drag ->
                if (!scene.isHolding(drag.targetEntity)) return@detectSpatialDragGesture
                // Screen pixels grow downwards; the scene's Y axis points up.
                if (drag.interactionKind == InteractionKind.GazePinch) {
                    // The system enlarges this movement by an amount that changes with distance,
                    // so use the hand's own movement instead.
                    val now = drag.inputDevicePose.rawPosition
                    scene.movePinchedHand(metres(now.x - lastHand.x), -metres(now.y - lastHand.y), metres(now.z - lastHand.z))
                    lastHand = now
                } else {
                    scene.moveHand(metres(drag.dragAmount.x), -metres(drag.dragAmount.y), metres(drag.dragAmount.z))
                }
            }
        },
        attachments = {
            AttachmentPanel(id = HINT_PANEL, style = hintStyle) {
                PicoTheme {
                    // A fixed width, so the panel does not jump about as the words change.
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(640.dp).padding(horizontal = 24.dp, vertical = 16.dp),
                    ) {
                        Line(status.title, 34)
                        Line(status.wish, 24)
                        Line(status.tray, 20)
                        Line(hint, 20)
                    }
                }
            }
            AttachmentPanel(id = STAR_PANEL, style = labelStyle) {
                PicoTheme { Line("New island", 18, Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
            }
            BuildingKind.entries.forEach { kind ->
                AttachmentPanel(id = kind.name, style = labelStyle) {
                    PicoTheme { Line(kind.trayLabel, 18, Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                }
            }
        },
        initial = { content, attachments ->
            content.addEntity(scene.root)
            attachments.entity(HINT_PANEL)?.let(scene::addPanel)
            attachments.entity(STAR_PANEL)?.let(scene::addStarLabel)
            BuildingKind.entries.forEach { kind -> attachments.entity(kind.name)?.let { scene.addTrayLabel(kind, it) } }
            var sinceStatus = 0f
            val updates = content.subscribe(SceneEvents.Update::class.java) {
                scene.advance(it.deltaTime)
                sinceStatus += it.deltaTime
                if (sinceStatus < STATUS_EVERY_SECONDS) return@subscribe
                sinceStatus = 0f
                val now = statusOf(scene.city, scene.lesson, scene.halfDone)
                if (now != status) {
                    if (now.title != status.title || now.wish != status.wish) Log.i("TinyCityStatus", "${now.title}. ${now.wish}")
                    status = now
                }
            }
            subscription[0] = AutoCloseable { updates.cancel() }
        },
    )
}

@Composable
private fun Line(text: String, size: Int, modifier: Modifier = Modifier) =
    Text(text = text, fontSize = size.sp, color = PicoTheme.colorScheme.labelPrimary, modifier = modifier)
