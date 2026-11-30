package com.davoa.musiccollision.player

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.davoa.musiccollision.data.AppSettings
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Little mechanical sounds, synthesised in code (no sound files):
 * cassette key click, cassette clack, coin clink, needle drop with crackle.
 */
object Sfx {
    enum class Kind { KEY, CLACK, COIN, NEEDLE, FLIP }

    private const val RATE = 44_100
    private var settings: AppSettings? = null
    private val cache = HashMap<Kind, ShortArray>()
    private val worker = Executors.newSingleThreadExecutor()

    fun init(settings: AppSettings) {
        this.settings = settings
    }

    fun play(kind: Kind) {
        if (settings?.sfx != true) return
        worker.execute {
            runCatching {
                val pcm = synchronized(cache) { cache.getOrPut(kind) { synth(kind) } }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(pcm.size * 1000L / RATE + 60)
                track.release()
            }
        }
    }

    private fun synth(kind: Kind): ShortArray {
        val rnd = Random(kind.ordinal + 7)
        fun buf(sec: Double) = DoubleArray((RATE * sec).toInt())
        val out: DoubleArray = when (kind) {
            Kind.KEY -> buf(0.09).also { b ->
                // plastic click: noise burst + low thump
                for (i in b.indices) {
                    val t = i / RATE.toDouble()
                    b[i] = (rnd.nextDouble() * 2 - 1) * exp(-t * 180) * 0.7 + sin(2 * PI * 140 * t) * exp(-t * 60) * 0.5
                }
            }
            Kind.CLACK, Kind.FLIP -> buf(0.28).also { b ->
                // two hard clicks (cassette seating)
                for (hit in listOf(0.0, if (kind == Kind.FLIP) 0.12 else 0.07)) {
                    val start = (hit * RATE).toInt()
                    for (i in start until b.size) {
                        val t = (i - start) / RATE.toDouble()
                        b[i] += (rnd.nextDouble() * 2 - 1) * exp(-t * 120) * 0.6 + sin(2 * PI * 95 * t) * exp(-t * 40) * 0.45
                    }
                }
            }
            Kind.COIN -> buf(0.9).also { b ->
                // metallic ring: inharmonic partials, then a second bounce
                val partials = doubleArrayOf(2093.0, 3520.0, 4870.0, 6280.0)
                for (bounce in listOf(0.0 to 1.0, 0.18 to 0.5)) {
                    val start = (bounce.first * RATE).toInt()
                    for (i in start until b.size) {
                        val t = (i - start) / RATE.toDouble()
                        var v = 0.0
                        partials.forEachIndexed { k, f -> v += sin(2 * PI * f * t) * exp(-t * (6 + k * 4)) / (k + 1) }
                        b[i] += v * 0.45 * bounce.second
                    }
                }
            }
            Kind.NEEDLE -> buf(1.2).also { b ->
                // thump of the needle, then surface crackle fading out
                for (i in b.indices) {
                    val t = i / RATE.toDouble()
                    var v = sin(2 * PI * 70 * t) * exp(-t * 25) * 0.6
                    v += (rnd.nextDouble() * 2 - 1) * 0.05 * exp(-t * 2.5)
                    if (rnd.nextDouble() < 0.0025) v += (rnd.nextDouble() * 2 - 1) * 0.6 * exp(-t * 2)
                    b[i] = v
                }
            }
        }
        val peak = out.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-6)
        return ShortArray(out.size) { i -> (out[i] / peak * 0.55 * Short.MAX_VALUE).toInt().toShort() }
    }
}
