package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

data class EqualizerUiState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val bandCount: Int = 5,
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val centerFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val selectedPreset: String = "Normal",
    val bassBoostSupported: Boolean = false,
    val bassBoostStrength: Int = 0,
    val virtualizerSupported: Boolean = false,
    val virtualizerStrength: Int = 0,
    val loudnessSupported: Boolean = false,
    val loudnessGainMb: Int = 0,
    val balance: Float = 0f,
    val audioSessionId: Int = 0,
)

class EqualizerController {

    companion object {
        val BUILT_IN_PRESETS: Map<String, List<Float>> = linkedMapOf(
            "Normal" to listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
            "Flat" to listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
            "Classical" to listOf(0.35f, 0.20f, -0.10f, 0.25f, 0.40f),
            "Dance" to listOf(0.50f, 0.25f, 0.05f, 0.30f, 0.40f),
            "Electronic" to listOf(0.55f, 0.30f, -0.15f, 0.35f, 0.55f),
            "Hip-Hop" to listOf(0.65f, 0.35f, 0.0f, 0.15f, 0.30f),
            "Jazz" to listOf(0.30f, 0.15f, -0.15f, 0.25f, 0.35f),
            "Pop" to listOf(-0.10f, 0.25f, 0.40f, 0.20f, -0.10f),
            "Rock" to listOf(0.45f, 0.25f, -0.10f, 0.30f, 0.45f),
            "Acoustic" to listOf(0.25f, 0.15f, 0.20f, 0.30f, 0.20f),
            "Vocal" to listOf(-0.20f, 0.0f, 0.55f, 0.45f, 0.10f),
            "Bass Boost" to listOf(0.80f, 0.50f, 0.10f, 0.0f, 0.0f),
            "Custom" to listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
        )
    }

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val _state = MutableStateFlow(EqualizerUiState())
    val state: StateFlow<EqualizerUiState> = _state.asStateFlow()

    fun attachToSession(
        audioSessionId: Int,
        savedEnabled: Boolean,
        savedPreset: String,
        savedBandLevels: List<Int>,
        savedBassBoost: Int,
        savedVirtualizer: Int,
        savedLoudnessMb: Int,
        savedBalance: Float,
    ) {
        if (audioSessionId == 0) return
        releaseEffects()

        var eqSupported = false
        var bands = 5
        var minMb = -1500
        var maxMb = 1500
        val freqs = mutableListOf<Int>()
        val levels = mutableListOf<Int>()

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            eqSupported = true
            bands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            minMb = range[0].toInt()
            maxMb = range[1].toInt()
            for (i in 0 until bands) {
                freqs += (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(20)
                val targetLevel = savedBandLevels.getOrNull(i)?.coerceIn(minMb, maxMb)
                    ?: eq.getBandLevel(i.toShort()).toInt()
                levels += targetLevel
                eq.setBandLevel(i.toShort(), targetLevel.toShort())
            }
            eq.enabled = savedEnabled
        }

        if (!eqSupported) {
            freqs.addAll(listOf(60, 230, 910, 3600, 14000))
            levels.addAll(
                if (savedBandLevels.size == 5) savedBandLevels else listOf(0, 0, 0, 0, 0),
            )
        }

        val bassOk = runCatching {
            val bb = BassBoost(0, audioSessionId)
            bassBoost = bb
            val ok = bb.strengthSupported
            if (ok) {
                bb.setStrength(savedBassBoost.coerceIn(0, 1000).toShort())
            }
            bb.enabled = savedEnabled && savedBassBoost > 0
            ok
        }.getOrDefault(false)

        val virtOk = runCatching {
            val v = Virtualizer(0, audioSessionId)
            virtualizer = v
            val ok = v.strengthSupported
            if (ok) {
                v.setStrength(savedVirtualizer.coerceIn(0, 1000).toShort())
            }
            v.enabled = savedEnabled && savedVirtualizer > 0
            ok
        }.getOrDefault(false)

        val loudOk = runCatching {
            val le = LoudnessEnhancer(audioSessionId)
            loudnessEnhancer = le
            le.setTargetGain(savedLoudnessMb.coerceIn(0, 1500))
            le.enabled = savedEnabled && savedLoudnessMb > 0
            true
        }.getOrDefault(false)

        _state.value = EqualizerUiState(
            isSupported = eqSupported,
            isEnabled = savedEnabled,
            bandCount = bands,
            minLevelMb = minMb,
            maxLevelMb = maxMb,
            centerFreqsHz = freqs,
            bandLevelsMb = levels,
            selectedPreset = savedPreset,
            bassBoostSupported = bassOk,
            bassBoostStrength = savedBassBoost,
            virtualizerSupported = virtOk,
            virtualizerStrength = savedVirtualizer,
            loudnessSupported = loudOk,
            loudnessGainMb = savedLoudnessMb,
            balance = savedBalance,
            audioSessionId = audioSessionId,
        )
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.bassBoostStrength > 0 }
        runCatching { virtualizer?.enabled = enabled && _state.value.virtualizerStrength > 0 }
        runCatching { loudnessEnhancer?.enabled = enabled && _state.value.loudnessGainMb > 0 }
        _state.update { it.copy(isEnabled = enabled) }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _state.value
        val clamped = levelMb.coerceIn(current.minLevelMb, current.maxLevelMb)
        runCatching {
            equalizer?.setBandLevel(bandIndex.toShort(), clamped.toShort())
        }
        val updatedLevels = current.bandLevelsMb.toMutableList()
        if (bandIndex in updatedLevels.indices) {
            updatedLevels[bandIndex] = clamped
        }
        _state.update { it.copy(bandLevelsMb = updatedLevels, selectedPreset = "Custom") }
    }

    fun applyPreset(presetName: String): List<Int> {
        val current = _state.value
        val curve = BUILT_IN_PRESETS[presetName] ?: BUILT_IN_PRESETS["Normal"]!!
        val count = current.bandCount.coerceAtLeast(1)
        val halfSpan = (current.maxLevelMb - current.minLevelMb) / 2f
        val mid = (current.maxLevelMb + current.minLevelMb) / 2f

        val newLevels = List(count) { idx ->
            val curvePos = if (count == 1) 0f else idx.toFloat() / (count - 1).toFloat() * (curve.size - 1)
            val lowIdx = curvePos.toInt().coerceIn(0, curve.lastIndex)
            val highIdx = (lowIdx + 1).coerceIn(0, curve.lastIndex)
            val frac = curvePos - lowIdx
            val normalized = curve[lowIdx] * (1f - frac) + curve[highIdx] * frac
            val targetMb = (mid + normalized * halfSpan).roundToInt().coerceIn(current.minLevelMb, current.maxLevelMb)
            runCatching { equalizer?.setBandLevel(idx.toShort(), targetMb.toShort()) }
            targetMb
        }
        _state.update { it.copy(bandLevelsMb = newLevels, selectedPreset = presetName) }
        return newLevels
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.setStrength(clamped.toShort())
            bassBoost?.enabled = _state.value.isEnabled && clamped > 0
        }
        _state.update { it.copy(bassBoostStrength = clamped) }
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            virtualizer?.setStrength(clamped.toShort())
            virtualizer?.enabled = _state.value.isEnabled && clamped > 0
        }
        _state.update { it.copy(virtualizerStrength = clamped) }
    }

    fun setLoudnessGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1500)
        runCatching {
            loudnessEnhancer?.setTargetGain(clamped)
            loudnessEnhancer?.enabled = _state.value.isEnabled && clamped > 0
        }
        _state.update { it.copy(loudnessGainMb = clamped) }
    }

    fun setBalance(balance: Float) {
        _state.update { it.copy(balance = balance.coerceIn(-1f, 1f)) }
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }
}
