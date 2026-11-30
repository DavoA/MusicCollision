package com.davoa.musiccollision.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Visualizer
import com.davoa.musiccollision.data.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

data class EqBand(val index: Int, val centerHz: Int, val levelMb: Int)

data class EqUi(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val preset: String = EqPresets.FLAT,
    val bands: List<EqBand> = emptyList(),
    val minMb: Int = -1500,
    val maxMb: Int = 1500,
    val bass: Int = 0,
)

/** Our own presets as gains (dB) at reference frequencies; any band count is interpolated. */
object EqPresets {
    const val FLAT = "Ровно"
    const val CUSTOM = "Своя"
    private val anchors = intArrayOf(60, 230, 910, 3600, 14000)
    val all: Map<String, IntArray> = linkedMapOf(
        FLAT to intArrayOf(0, 0, 0, 0, 0),
        "Бас" to intArrayOf(7, 4, 0, 0, 1),
        "Вокал" to intArrayOf(-2, 0, 4, 3, 0),
        "Рок" to intArrayOf(5, 2, -2, 3, 5),
        "Поп" to intArrayOf(-1, 3, 5, 2, -1),
        "Джаз" to intArrayOf(3, 1, -1, 2, 4),
        "Электроника" to intArrayOf(6, 3, 0, 2, 6),
        "Классика" to intArrayOf(4, 2, -1, 2, 3),
        "Хип-хоп" to intArrayOf(6, 4, 1, 1, 2),
    )

    fun gainMb(preset: String, hz: Int): Int {
        val g = all[preset] ?: return 0
        val x = log10(hz.coerceAtLeast(20).toDouble())
        val xs = anchors.map { log10(it.toDouble()) }
        if (x <= xs.first()) return g.first() * 100
        if (x >= xs.last()) return g.last() * 100
        for (i in 0 until xs.size - 1) {
            if (x in xs[i]..xs[i + 1]) {
                val t = (x - xs[i]) / (xs[i + 1] - xs[i])
                return ((g[i] + (g[i + 1] - g[i]) * t) * 100).toInt()
            }
        }
        return 0
    }
}

/**
 * Sound effects bound to the player's audio session: equalizer, bass boost and the
 * spectrum visualizer. Lives in the app container so the UI and the service share it.
 */
class AudioFx(private val settings: AppSettings) {
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var viz: Visualizer? = null
    private var session = 0

    private val _ui = MutableStateFlow(EqUi())
    val ui: StateFlow<EqUi> = _ui.asStateFlow()

    /** 0..1 levels for [SPECTRUM_BANDS] bands, low → high. */
    private val _spectrum = MutableStateFlow(FloatArray(SPECTRUM_BANDS))
    val spectrum: StateFlow<FloatArray> = _spectrum.asStateFlow()

    private val _visualizerOn = MutableStateFlow(false)
    val visualizerOn: StateFlow<Boolean> = _visualizerOn.asStateFlow()

    fun attach(sessionId: Int) {
        release()
        session = sessionId
        runCatching {
            eq = Equalizer(0, sessionId)
            bass = runCatching { BassBoost(0, sessionId) }.getOrNull()
        }
        applySaved()
        if (settings.visualizer) setVisualizer(true)
    }

    private fun applySaved() {
        val e = eq ?: run {
            _ui.value = EqUi(available = false)
            return
        }
        val range = e.bandLevelRange
        val saved = settings.eqBands
        val preset = settings.eqPreset
        val bands = (0 until e.numberOfBands).map { i ->
            val hz = e.getCenterFreq(i.toShort()) / 1000
            val level = if (preset == EqPresets.CUSTOM) saved.getOrNull(i) ?: 0 else EqPresets.gainMb(preset, hz)
            val clamped = level.coerceIn(range[0].toInt(), range[1].toInt())
            runCatching { e.setBandLevel(i.toShort(), clamped.toShort()) }
            EqBand(i, hz, clamped)
        }
        runCatching { e.enabled = settings.eqEnabled }
        bass?.let { b -> runCatching { if (b.strengthSupported) b.setStrength(settings.bassBoost.toShort()); b.enabled = settings.eqEnabled && settings.bassBoost > 0 } }
        _ui.value = EqUi(true, settings.eqEnabled, preset, bands, range[0].toInt(), range[1].toInt(), settings.bassBoost)
    }

    fun setEnabled(on: Boolean) {
        settings.eqEnabled = on
        applySaved()
    }

    fun setPreset(name: String) {
        settings.eqPreset = name
        settings.eqEnabled = true
        applySaved()
    }

    fun setBand(index: Int, levelMb: Int) {
        val current = _ui.value.bands.map { it.levelMb }.toMutableList()
        if (index !in current.indices) return
        current[index] = levelMb
        settings.eqBands = current
        settings.eqPreset = EqPresets.CUSTOM
        settings.eqEnabled = true
        applySaved()
    }

    fun setBass(strength: Int) {
        settings.bassBoost = strength.coerceIn(0, 1000)
        settings.eqEnabled = true
        applySaved()
    }

    /** Needs the RECORD_AUDIO permission (Android rule for reading the output spectrum). */
    fun setVisualizer(on: Boolean) {
        settings.visualizer = on
        runCatching { viz?.release() }
        viz = null
        _visualizerOn.value = false
        if (!on || session == 0) return
        runCatching {
            val v = Visualizer(session)
            val size = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
            v.captureSize = size
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(visualizer: Visualizer?, waveform: ByteArray?, samplingRate: Int) = Unit
                override fun onFftDataCapture(visualizer: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                    if (fft != null) onFft(fft)
                }
            }, Visualizer.getMaxCaptureRate() / 2, false, true)
            v.enabled = true
            viz = v
            _visualizerOn.value = true
        }
    }

    private val smooth = FloatArray(SPECTRUM_BANDS)

    private fun onFft(fft: ByteArray) {
        val n = fft.size / 2
        if (n < 8) return
        val out = FloatArray(SPECTRUM_BANDS)
        for (b in 0 until SPECTRUM_BANDS) {
            // log-spaced bins
            val lo = (2.0.pow(b * ln(n.toDouble()) / ln(2.0) / SPECTRUM_BANDS)).toInt().coerceIn(1, n - 1)
            val hi = (2.0.pow((b + 1) * ln(n.toDouble()) / ln(2.0) / SPECTRUM_BANDS)).toInt().coerceIn(lo + 1, n)
            var peak = 0f
            for (k in lo until hi) {
                val re = fft[2 * k].toFloat()
                val im = fft[2 * k + 1].toFloat()
                peak = maxOf(peak, hypot(re, im))
            }
            val db = (20 * log10((peak + 1f).toDouble())).toFloat()
            val level = ((db - 8f) / 34f).coerceIn(0f, 1f)
            smooth[b] = if (level > smooth[b]) level else smooth[b] * 0.82f + level * 0.18f
            out[b] = smooth[b]
        }
        _spectrum.value = out
    }

    fun release() {
        runCatching { eq?.release() }
        runCatching { bass?.release() }
        runCatching { viz?.release() }
        eq = null
        bass = null
        viz = null
        _visualizerOn.value = false
    }

    companion object {
        const val SPECTRUM_BANDS = 32
    }
}
