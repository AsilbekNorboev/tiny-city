package com.example.tinycity.content

import android.util.Log
import com.example.tinycity.domain.Cue
import com.example.tinycity.domain.Spot
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.LoadType
import com.pico.spatial.core.ecs.ObjectAudioComponent
import com.pico.spatial.core.ecs.audio.AudioPlayerController
import com.pico.spatial.core.ecs.audio.AudioResourceConfig
import com.pico.spatial.core.ecs.audio.DistanceAttenuationMode
import com.pico.spatial.core.ecs.resource.AudioResource
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Plays every sound from the place on the island where it happens. A sound that fails to load is just silent. */
class Sounds(private val root: Entity) {
    private inner class Voice(file: String, loop: Boolean = false) {
        val entity = Entity().apply {
            // The island is always about as far away, so only the direction should change.
            components.set(ObjectAudioComponent(distanceAttenuationMode = DistanceAttenuationMode.FIXED, reverbVolume = 0.3f))
        }
        private val resource: AudioResource
        val player: AudioPlayerController

        init {
            root.addChild(entity)
            val config = AudioResourceConfig(mixerGroupID = "", loopEnable = loop)
            resource = AudioResource.load(file, "asset://audio/$file.wav", LoadType.FROM_ASSETS, config)
            player = entity.prepareAudio(resource)
            if (!player.valid) Log.w(TAG, "$file did not load")
        }

        fun close() {
            player.close()
            resource.close()
        }
    }

    private val voices = Cue.entries.associateWith { Voice(it.file) }
    private val rain = Voice("rain", loop = true)
    private var rainLevel = 0f
    private var muted = false
    private var played = 0
    private var checking: Cue? = null
    private var checkFor = 0f

    fun play(cue: Cue, at: Spot) {
        if (muted) return
        val voice = voices.getValue(cue)
        voice.entity.moveTo(at.x, at.y, at.z)
        // Stopping a sound makes its next start slow, so one that is still playing jumps back instead.
        val again = voice.player.isPlaying()
        val started = if (again) voice.player.seekTo(0) else voice.player.play()
        // The common sounds are never quite the same twice.
        if (cue == Cue.PICK || cue == Cue.PLACE) voice.player.setPlaybackSpeed(SPEEDS[played++ % SPEEDS.size])
        if (testing(TAG)) {
            Log.i(TAG, "$cue started=$started again=$again")
            checking = cue
            checkFor = 0f
        }
    }

    /** Fades the rain in and out. */
    fun advance(deltaSeconds: Float, raining: Boolean, cloud: Spot) {
        if (muted) return
        val wanted = if (raining) 1f else 0f
        if (rainLevel != wanted) {
            if (rainLevel == 0f) rain.player.play()
            val step = min(abs(wanted - rainLevel), deltaSeconds / RAIN_FADE_S)
            rainLevel = if (raining) rainLevel + step else max(0f, rainLevel - step)
            rain.player.setVolume(rainLevel)
            if (rainLevel == 0f) rain.player.stop()
        }
        if (rainLevel > 0f) rain.entity.moveTo(cloud.x, cloud.y, cloud.z)
        checking?.let {
            checkFor += deltaSeconds
            val player = voices.getValue(it).player
            val at = player.getCurrentPosition()
            if (at <= 0 && checkFor < 1f) return
            Log.i(TAG, "$it playing=${player.isPlaying()} at $at ms after ${(checkFor * 1000).toInt()} ms, rain=${rain.player.isPlaying()}")
            checking = null
        }
    }

    /** Silent while the app is out of sight. The rain fades back in afterwards. */
    fun mute(on: Boolean) {
        muted = on
        if (!on) return
        voices.values.forEach { it.player.stop() }
        rain.player.stop()
        rainLevel = 0f
    }

    fun close() {
        voices.values.forEach { it.close() }
        rain.close()
    }

    private companion object {
        const val TAG = "TinyCitySound"
        const val RAIN_FADE_S = 0.8f
        val SPEEDS = listOf(1f, 1.04f, 0.97f, 1.02f, 0.95f)
    }
}