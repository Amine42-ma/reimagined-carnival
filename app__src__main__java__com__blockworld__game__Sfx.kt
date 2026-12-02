package com.blockworld.game

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** Tiny generated sound effects and creature voices (no audio files). */
class Sfx {
    @Volatile var enabled = true
    private val rate = 22050
    private val breakPcm = gen(0.17f, true)
    private val placePcm = gen(0.11f, false)
    private val hurtPcm = synth(0.22f, 320f, 140f, 0.6f, 0.45f, 0f, 0f, 0.02f)
    private val hitPcm = synth(0.09f, 200f, 90f, 0.3f, 0.8f, 0f, 0f, 0.01f)
    private val eatPcm = synth(0.14f, 500f, 800f, 0f, 0.1f, 0f, 0f, 0.02f)

    // ---- sounds of the materials: 0 stone, 1 wood, 2 earth, 3 sand, 4 leaves, 5 glass, 6 soft, 7 metal ----
    private val breakMat: Array<ShortArray> = arrayOf(
        mix(0.20f, 0.50f, 2.2f, 95f, 60f, 0.55f, 0.9f, 0.55f, 11L),
        mix(0.20f, 0.22f, 2.0f, 150f, 80f, 0.9f, 0.55f, 0.6f, 12L),
        mix(0.18f, 0.12f, 2.4f, 80f, 50f, 0.6f, 0.9f, 0.6f, 13L),
        mix(0.26f, 0.80f, 1.4f, 60f, 60f, 0.0f, 0.75f, 0.35f, 14L),
        mix(0.16f, 0.92f, 1.6f, 300f, 200f, 0.0f, 0.55f, 0.28f, 15L),
        glass(0.34f),
        mix(0.16f, 0.07f, 2.0f, 70f, 50f, 0.5f, 0.5f, 0.45f, 17L),
        metalRing(0.30f, 880f)
    )
    private val digMat: Array<ShortArray> = arrayOf(
        mix(0.075f, 0.75f, 2.0f, 700f, 500f, 0.30f, 0.9f, 0.50f, 21L),
        mix(0.085f, 0.20f, 2.2f, 210f, 120f, 0.85f, 0.4f, 0.55f, 22L),
        mix(0.075f, 0.10f, 2.0f, 90f, 60f, 0.5f, 0.8f, 0.5f, 23L),
        mix(0.09f, 0.85f, 1.6f, 60f, 60f, 0.0f, 0.7f, 0.28f, 24L),
        mix(0.07f, 0.95f, 1.5f, 200f, 200f, 0.0f, 0.5f, 0.22f, 25L),
        mix(0.07f, 0.9f, 2.5f, 2600f, 2200f, 0.5f, 0.3f, 0.30f, 26L),
        mix(0.07f, 0.06f, 2.0f, 70f, 50f, 0.4f, 0.4f, 0.35f, 27L),
        metalRing(0.12f, 1250f)
    )
    private val stepMat: Array<ShortArray> = arrayOf(
        mix(0.07f, 0.45f, 2.6f, 110f, 80f, 0.5f, 0.6f, 0.32f, 31L),
        mix(0.07f, 0.20f, 2.6f, 170f, 100f, 0.7f, 0.4f, 0.34f, 32L),
        mix(0.07f, 0.10f, 2.4f, 75f, 55f, 0.45f, 0.6f, 0.34f, 33L),
        mix(0.09f, 0.80f, 1.8f, 60f, 60f, 0.0f, 0.6f, 0.2f, 34L),
        mix(0.08f, 0.9f, 1.6f, 200f, 200f, 0.0f, 0.45f, 0.18f, 35L),
        mix(0.06f, 0.9f, 2.5f, 1800f, 1500f, 0.4f, 0.3f, 0.2f, 36L),
        mix(0.07f, 0.06f, 2.2f, 70f, 50f, 0.4f, 0.4f, 0.22f, 37L),
        metalRing(0.08f, 700f)
    )
    private val swingPcm = whoosh(0.20f)
    private val bowPcm = mix(0.24f, 0.55f, 3.0f, 420f, 110f, 0.8f, 0.35f, 0.55f, 41L)
    private val crossbowPcm = mix(0.20f, 0.65f, 3.4f, 260f, 90f, 0.8f, 0.75f, 0.65f, 42L)
    private val pickupPcm = mix(0.09f, 0.0f, 1.2f, 620f, 1150f, 1.0f, 0.0f, 0.38f, 43L)
    private val craftPcm = chime(0.34f)
    private val clickPcm = mix(0.035f, 0.0f, 1.0f, 1300f, 1300f, 1.0f, 0.0f, 0.28f, 45L)
    private val chestPcm = synth(0.30f, 120f, 230f, 0.8f, 0.30f, 6f, 0.05f, 0.12f)
    private val equipPcm = metalRing(0.16f, 1500f)
    private val toolBreakPcm = mix(0.32f, 0.5f, 2.0f, 320f, 70f, 0.5f, 0.8f, 0.6f, 48L)
    private val stompPcm = mix(0.38f, 0.07f, 2.4f, 58f, 28f, 0.95f, 0.5f, 0.9f, 49L)
    private val splashPcm = mix(0.34f, 0.45f, 1.6f, 200f, 120f, 0.0f, 0.9f, 0.5f, 50L)
    private val sizzlePcm = mix(0.40f, 0.85f, 1.3f, 100f, 100f, 0.0f, 0.8f, 0.3f, 51L)
    private val roarPcm = synth(1.00f, 85f, 38f, 0.9f, 0.55f, 17f, 0.18f, 0.08f)
    private val healPcm = chime(0.30f)

    /** Noise through a one pole filter plus a gliding tone; both fade out. */
    private fun mix(
        sec: Float, lp: Float, decay: Float, f0: Float, f1: Float,
        tone: Float, noise: Float, gain: Float, seed: Long
    ): ShortArray {
        val n = (rate * sec).toInt()
        val out = ShortArray(n)
        val rnd = java.util.Random(seed)
        var low = 0f
        var ph = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = Math.pow((1f - t).toDouble(), decay.toDouble()).toFloat()
            val f = f0 + (f1 - f0) * t
            ph += f.toDouble() / rate
            val tn = Math.sin(2.0 * Math.PI * ph).toFloat()
            val r = rnd.nextFloat() * 2f - 1f
            low += (r - low) * (if (lp <= 0f) 1f else lp)
            val v = tn * tone + low * noise
            out[i] = (v * env * gain * 32000f).toInt().coerceIn(-32000, 32000).toShort()
        }
        return out
    }

    /** A ringing metal hit: two partials that die away, a little noise at the start. */
    private fun metalRing(sec: Float, f: Float): ShortArray {
        val n = (rate * sec).toInt()
        val out = ShortArray(n)
        val rnd = java.util.Random(77)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = Math.pow((1f - t).toDouble(), 2.5).toFloat()
            val a = Math.sin(2.0 * Math.PI * f * i / rate).toFloat()
            val b = Math.sin(2.0 * Math.PI * f * 2.41 * i / rate).toFloat() * 0.5f
            val click = if (t < 0.05f) (rnd.nextFloat() * 2f - 1f) * 0.6f else 0f
            out[i] = ((a + b + click) * env * 0.38f * 32000f).toInt().coerceIn(-32000, 32000).toShort()
        }
        return out
    }

    /** Glass: a burst of high pings and noise. */
    private fun glass(sec: Float): ShortArray {
        val n = (rate * sec).toInt()
        val out = ShortArray(n)
        val rnd = java.util.Random(99)
        val fr = floatArrayOf(2300f, 3100f, 4100f, 5200f)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = Math.pow((1f - t).toDouble(), 2.2).toFloat()
            var v = (rnd.nextFloat() * 2f - 1f) * 0.45f * (if (t < 0.25f) 1f else 0.3f)
            for (k in fr.indices) {
                val on = if (((i / 700 + k) % 3) == 0) 1f else 0.4f
                v += Math.sin(2.0 * Math.PI * fr[k] * i / rate).toFloat() * 0.2f * on
            }
            out[i] = (v * env * 0.5f * 32000f).toInt().coerceIn(-32000, 32000).toShort()
        }
        return out
    }

    /** A sweep of air for a swung weapon. */
    private fun whoosh(sec: Float): ShortArray {
        val n = (rate * sec).toInt()
        val out = ShortArray(n)
        val rnd = java.util.Random(55)
        var low = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val bell = Math.sin(Math.PI * t).toFloat()
            val k = 0.08f + 0.5f * bell
            low += ((rnd.nextFloat() * 2f - 1f) - low) * k
            out[i] = (low * bell * bell * 0.8f * 32000f).toInt().coerceIn(-32000, 32000).toShort()
        }
        return out
    }

    /** Two bells, for crafting and healing. */
    private fun chime(sec: Float): ShortArray {
        val n = (rate * sec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env1 = Math.pow((1f - t).toDouble(), 2.0).toFloat()
            val t2 = Math.max(0f, t - 0.25f) / 0.75f
            val env2 = Math.pow((1f - t2).toDouble(), 2.0).toFloat() * (if (t > 0.25f) 1f else 0f)
            val a = Math.sin(2.0 * Math.PI * 880.0 * i / rate).toFloat() * env1
            val b = Math.sin(2.0 * Math.PI * 1320.0 * i / rate).toFloat() * env2
            out[i] = ((a + b) * 0.30f * 32000f).toInt().coerceIn(-32000, 32000).toShort()
        }
        return out
    }

    /** One voice per creature kind, in the order of the voice column of the creature table. */
    private val voices: Array<ShortArray> = arrayOf(
        synth(0.28f, 220f, 160f, 0.6f, 0.15f, 18f, 0.15f, 0.05f),    // 0 pig
        synth(0.90f, 110f, 95f, 0.3f, 0.05f, 5f, 0.04f, 0.20f),      // 1 cow
        synth(0.60f, 300f, 260f, 0.5f, 0.10f, 28f, 0.12f, 0.05f),    // 2 sheep
        synth(0.18f, 700f, 900f, 0.4f, 0.10f, 30f, 0.10f, 0.02f),    // 3 chicken
        synth(0.08f, 1200f, 1500f, 0f, 0f, 0f, 0f, 0.02f),           // 4 rabbit
        synth(0.35f, 400f, 300f, 0.3f, 0.20f, 0f, 0f, 0.05f),        // 5 deer
        synth(0.80f, 600f, 350f, 0.5f, 0.20f, 12f, 0.10f, 0.05f),    // 6 horse
        synth(0.70f, 90f, 70f, 0.8f, 0.45f, 22f, 0.20f, 0.05f),      // 7 wolf
        synth(0.12f, 1800f, 2400f, 0f, 0.05f, 0f, 0f, 0.02f),        // 8 compsognathus
        synth(0.50f, 900f, 1500f, 0.6f, 0.30f, 40f, 0.15f, 0.03f),   // 9 raptor
        synth(1.30f, 70f, 45f, 0.9f, 0.50f, 14f, 0.12f, 0.10f),      // 10 t-rex
        synth(0.45f, 140f, 90f, 0.5f, 0.50f, 0f, 0f, 0.03f),         // 11 triceratops
        synth(1.40f, 70f, 90f, 0.1f, 0.05f, 3f, 0.03f, 0.35f),       // 12 brachiosaurus
        synth(0.40f, 100f, 70f, 0.7f, 0.35f, 0f, 0f, 0.03f),         // 13 stegosaurus
        synth(0.35f, 1400f, 2600f, 0.5f, 0.25f, 35f, 0.10f, 0.03f)  // 14 pterodactyl
    )

    private val busy = AtomicInteger(0)
    private val pool = Executors.newFixedThreadPool(4) { r ->
        val t = Thread(r)
        t.isDaemon = true
        t
    }

    private fun gen(sec: Float, noisy: Boolean): ShortArray {
        val n = (rate * sec).toInt()
        val out = ShortArray(n)
        val rnd = java.util.Random(42)
        var low = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = (1f - t) * (1f - t)
            val v = if (noisy) {
                // crunchy noise, softened a little
                val r = rnd.nextFloat() * 2f - 1f
                low += (r - low) * 0.45f
                low
            } else {
                // short low thump
                Math.sin(2.0 * Math.PI * (150.0 - 70.0 * t) * i / rate).toFloat() + (rnd.nextFloat() - 0.5f) * 0.25f
            }
            out[i] = (v * env * 14000f).toInt().coerceIn(-32000, 32000).toShort()
        }
        return out
    }

    /** A voice: a tone that glides from f0 to f1, part saw wave, part noise, with vibrato. */
    private fun synth(
        sec: Float, f0: Float, f1: Float, saw: Float, noise: Float,
        vibHz: Float, vibDepth: Float, attack: Float
    ): ShortArray {
        val n = (rate * sec).toInt()
        val out = ShortArray(n)
        val rnd = java.util.Random(7)
        var phase = 0.0
        var low = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val vib = 1.0 + vibDepth * Math.sin(2.0 * Math.PI * vibHz * i / rate)
            val f = (f0 + (f1 - f0) * t) * vib
            phase += f / rate
            val ph = phase - Math.floor(phase)
            val sn = Math.sin(2.0 * Math.PI * phase).toFloat()
            val sw = (ph * 2.0 - 1.0).toFloat()
            var v = sn * (1f - saw) + sw * saw
            val r = rnd.nextFloat() * 2f - 1f
            low += (r - low) * 0.3f
            v = v * (1f - noise) + low * noise
            val rise = if (t < attack) t / attack else 1f
            val env = rise * (1f - t)
            out[i] = (v * env * 12000f).toInt().coerceIn(-32000, 32000).toShort()
        }
        return out
    }

    fun playBreak() = play(breakPcm, 0.6f)

    fun playPlace() = play(placePcm, 0.6f)

    fun playHurt() = play(hurtPcm, 0.8f)

    fun playHit() = play(hitPcm, 0.7f)

    fun playEat() = play(eatPcm, 0.6f)

    private fun mi(m: Int): Int = if (m < 0) 0 else if (m > 7) 7 else m

    /** A block breaks. m is Items.material(block). */
    fun playBreakMat(m: Int) = play(breakMat[mi(m)], 0.75f)

    /** A hit on a block that is being mined. */
    fun playDig(m: Int) = play(digMat[mi(m)], 0.6f)

    fun playStep(m: Int, vol: Float) = play(stepMat[mi(m)], vol)

    fun playSwing() = play(swingPcm, 0.5f)

    fun playBow() = play(bowPcm, 0.7f)

    fun playCrossbow() = play(crossbowPcm, 0.8f)

    fun playPickup() = play(pickupPcm, 0.5f)

    fun playCraft() = play(craftPcm, 0.6f)

    fun playClick() = play(clickPcm, 0.5f)

    fun playChest() = play(chestPcm, 0.6f)

    fun playEquip() = play(equipPcm, 0.6f)

    fun playToolBreak() = play(toolBreakPcm, 0.8f)

    fun playStomp(vol: Float) = play(stompPcm, vol)

    fun playSplash() = play(splashPcm, 0.6f)

    fun playSizzle() = play(sizzlePcm, 0.5f)

    fun playRoar(vol: Float) = play(roarPcm, vol)

    fun playHeal() = play(healPcm, 0.5f)

    /** A creature voice; vol is 0..1 (the caller lowers it with distance). */
    fun playVoice(voice: Int, vol: Float) {
        if (voice < 0 || voice >= voices.size) return
        play(voices[voice], vol)
    }

    private fun play(pcm: ShortArray, vol: Float) {
        if (!enabled || vol <= 0.03f) return
        if (busy.get() >= 5) return
        busy.incrementAndGet()
        pool.execute {
            try {
                @Suppress("DEPRECATION")
                val t = AudioTrack(
                    AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, pcm.size * 2, AudioTrack.MODE_STATIC
                )
                t.write(pcm, 0, pcm.size)
                t.setVolume(if (vol > 1f) 1f else vol)
                t.play()
                Thread.sleep(pcm.size * 1000L / rate + 150L)
                t.release()
            } catch (e: Throwable) {
                // sound is optional
            } finally {
                busy.decrementAndGet()
            }
        }
    }
}
