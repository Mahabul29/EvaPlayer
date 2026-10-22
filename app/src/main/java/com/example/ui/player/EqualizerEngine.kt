package com.example.ui.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Real audio effects for the player (system Equalizer + BassBoost + LoudnessEnhancer), attached to the
 * ExoPlayer audio session. The settings live here so they survive switching videos / re-creating the player.
 */
object EqualizerEngine {
    var enabled by mutableStateOf(true)
    var preset by mutableStateOf("Normal")
    var bassPercent by mutableFloatStateOf(0f)        // 0..100
    var boostPercent by mutableFloatStateOf(100f)     // 100..200
    /** Band levels in millibel (1 dB = 100 mB). Filled with the device's band count on first attach. */
    val bandLevels = mutableStateListOf<Int>()

    var bandCount by mutableStateOf(5)
        private set
    var minLevel by mutableStateOf(-1500)
        private set
    var maxLevel by mutableStateOf(1500)
        private set
    var centerFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000)
        private set
    var available by mutableStateOf(true)
        private set

    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var loud: LoudnessEnhancer? = null
    private var sessionId = 0

    val presets = listOf("Normal", "Bass", "Treble", "Vocal", "Rock", "Pop", "Jazz", "Classical")

    /** Preset curves in dB, from low to high frequency (stretched to the device's band count). */
    private fun curve(name: String): List<Float> = when (name) {
        "Bass" -> listOf(6f, 4f, 0f, 0f, -1f)
        "Treble" -> listOf(-2f, 0f, 1f, 4f, 6f)
        "Vocal" -> listOf(-2f, 1f, 5f, 3f, 0f)
        "Rock" -> listOf(5f, 3f, -1f, 3f, 5f)
        "Pop" -> listOf(-1f, 3f, 5f, 2f, -1f)
        "Jazz" -> listOf(3f, 1f, -1f, 2f, 4f)
        "Classical" -> listOf(4f, 2f, -1f, 2f, 3f)
        else -> listOf(0f, 0f, 0f, 0f, 0f)
    }

    fun applyPreset(name: String) {
        preset = name
        val c = curve(name)
        for (i in 0 until bandCount) {
            val pos = if (bandCount == 1) 0f else i * (c.size - 1).toFloat() / (bandCount - 1)
            val lo = pos.toInt().coerceIn(0, c.size - 1)
            val hi = (lo + 1).coerceAtMost(c.size - 1)
            val db = c[lo] + (c[hi] - c[lo]) * (pos - lo)
            setBand(i, (db * 100).toInt(), fromPreset = true)
        }
        bassPercent = if (name == "Bass") 60f else if (name == "Normal") 0f else bassPercent
        apply()
    }

    fun setBand(index: Int, millibel: Int, fromPreset: Boolean = false) {
        if (index !in 0 until bandLevels.size) return
        bandLevels[index] = millibel.coerceIn(minLevel, maxLevel)
        if (!fromPreset) { preset = "Custom"; apply() }
    }

    fun reset() {
        enabled = true
        bassPercent = 0f
        boostPercent = 100f
        applyPreset("Normal")
    }

    /** (Re)creates the effects for the given audio session. Safe to call repeatedly. */
    fun attach(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == -1) return
        if (audioSessionId == sessionId && eq != null) { apply(); return }
        release()
        sessionId = audioSessionId
        try {
            val e = Equalizer(0, audioSessionId)
            eq = e
            bandCount = e.numberOfBands.toInt()
            val range = e.bandLevelRange
            minLevel = range[0].toInt()
            maxLevel = range[1].toInt()
            centerFreqsHz = (0 until bandCount).map { e.getCenterFreq(it.toShort()) / 1000 }
            if (bandLevels.size != bandCount) {
                bandLevels.clear()
                repeat(bandCount) { bandLevels.add(0) }
                applyPresetLevelsOnly(preset)
            }
            available = true
        } catch (_: Throwable) {
            eq = null
            available = false
        }
        try { bass = BassBoost(0, audioSessionId) } catch (_: Throwable) { bass = null }
        try { loud = LoudnessEnhancer(audioSessionId) } catch (_: Throwable) { loud = null }
        apply()
    }

    private fun applyPresetLevelsOnly(name: String) {
        if (name == "Custom") return
        val keepPreset = preset
        val keepBass = bassPercent
        applyPreset(name)
        preset = keepPreset
        bassPercent = keepBass
    }

    /** Pushes the current settings to the effects. */
    fun apply() {
        try {
            eq?.let { e ->
                e.setEnabled(enabled)
                for (i in 0 until minOf(bandCount, bandLevels.size)) {
                    e.setBandLevel(i.toShort(), bandLevels[i].coerceIn(minLevel, maxLevel).toShort())
                }
            }
        } catch (_: Throwable) { }
        try {
            bass?.let { b ->
                b.setEnabled(enabled && bassPercent > 0f)
                if (b.strengthSupported) b.setStrength((bassPercent * 10).toInt().coerceIn(0, 1000).toShort())
            }
        } catch (_: Throwable) { }
        try {
            loud?.let { l ->
                // 100% = no gain, 200% = about +6 dB
                l.setTargetGain(((boostPercent - 100f) * 6f).toInt().coerceIn(0, 600))
                l.setEnabled(boostPercent > 100f)
            }
        } catch (_: Throwable) { }
    }

    fun release() {
        try { eq?.release() } catch (_: Throwable) { }
        try { bass?.release() } catch (_: Throwable) { }
        try { loud?.release() } catch (_: Throwable) { }
        eq = null; bass = null; loud = null; sessionId = 0
    }

    fun bandLabel(i: Int): String {
        val hz = centerFreqsHz.getOrNull(i) ?: return ""
        return if (hz >= 1000) "${(hz / 100) / 10f}k".replace(".0k", "k") else "${hz}Hz"
    }
}
