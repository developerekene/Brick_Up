package com.devekene.brickup.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SoundEffect {
  WALL_BOUNCE,
  PADDLE_HIT,
  BRICK_0,
  BRICK_1,
  BRICK_2,
  BRICK_3,
  BRICK_4,
  BRICK_5,
  BRICK_6,
  BRICK_7,
  ARMORED_CLANG,
  EXPLOSION,
  BUMPER_DING,
  POWER_UP,
  LIFE_LOST,
  STAGE_CLEAR,
}

class ArcadeAudioEngine {

  companion object {
    private const val SAMPLE_RATE = 22050
    private const val BUFFER_SAMPLES = 256
    private const val MAX_VOICES = 10
  }

  private class Voice {
    @Volatile var clip: ShortArray? = null
    @Volatile var cursor: Int = 0
    @Volatile var gain: Float = 1f
  }

  private val clips: Map<SoundEffect, ShortArray> by lazy { buildAllClips() }
  private val voices = Array(MAX_VOICES) { Voice() }
  private val voiceLock = Any()
  private var nextVoiceSlot = 0

  @Volatile var enabled: Boolean = true
  @Volatile private var running: Boolean = false
  private var mixerThread: Thread? = null

  fun start() {
    if (running) return
    running = true
    runCatching {
      clips // Warm up pre-baked PCM buffers
      val thread = Thread(::mixerLoop, "BrickUpAudioMixer").apply {
        isDaemon = true
        priority = Thread.MAX_PRIORITY
      }
      mixerThread = thread
      thread.start()
    }.onFailure {
      running = false
    }
  }

  fun stop() {
    running = false
    mixerThread?.interrupt()
    mixerThread = null
  }

  fun play(effect: SoundEffect, gain: Float = 0.85f) {
    if (!enabled) return
    if (!running) start()
    val clip = clips[effect] ?: return
    synchronized(voiceLock) {
      val voice = voices[nextVoiceSlot]
      nextVoiceSlot = (nextVoiceSlot + 1) % MAX_VOICES
      voice.clip = clip
      voice.cursor = 0
      voice.gain = gain.coerceIn(0.1f, 1.2f)
    }
  }

  fun playComboBrick(combo: Int) {
    val idx = (combo - 1).coerceIn(0, 7)
    val sfx = when (idx) {
      0 -> SoundEffect.BRICK_0
      1 -> SoundEffect.BRICK_1
      2 -> SoundEffect.BRICK_2
      3 -> SoundEffect.BRICK_3
      4 -> SoundEffect.BRICK_4
      5 -> SoundEffect.BRICK_5
      6 -> SoundEffect.BRICK_6
      else -> SoundEffect.BRICK_7
    }
    play(sfx, 0.8f)
  }

  private fun mixerLoop() {
    val minBufBytes = AudioTrack.getMinBufferSize(
      SAMPLE_RATE,
      AudioFormat.CHANNEL_OUT_MONO,
      AudioFormat.ENCODING_PCM_16BIT,
    ).coerceAtLeast(BUFFER_SAMPLES * 4)

    val track = runCatching {
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(minBufBytes)
        .setTransferMode(AudioTrack.MODE_STREAM)
        .build()
    }.getOrNull()

    if (track == null) {
      running = false
      return
    }

    val mixAccum = FloatArray(BUFFER_SAMPLES)
    val outBuffer = ShortArray(BUFFER_SAMPLES)

    runCatching {
      track.play()
      while (running && !Thread.currentThread().isInterrupted) {
        mixAccum.fill(0f)
        var anyActive = false

        synchronized(voiceLock) {
          for (v in voices) {
            val clip = v.clip ?: continue
            var pos = v.cursor
            if (pos >= clip.size) {
              v.clip = null
              continue
            }
            anyActive = true
            val gain = v.gain
            var i = 0
            while (i < BUFFER_SAMPLES && pos < clip.size) {
              mixAccum[i] += clip[pos] * gain
              i++
              pos++
            }
            v.cursor = pos
            if (pos >= clip.size) {
              v.clip = null
            }
          }
        }

        if (anyActive) {
          for (i in 0 until BUFFER_SAMPLES) {
            val sample = mixAccum[i]
            val clamped = when {
              sample > 32767f -> 32767
              sample < -32768f -> -32768
              else -> sample.toInt()
            }
            outBuffer[i] = clamped.toShort()
          }
        } else {
          outBuffer.fill(0)
        }

        track.write(outBuffer, 0, BUFFER_SAMPLES)
      }
    }

    runCatching {
      track.pause()
      track.flush()
      track.release()
    }
  }

  private fun buildAllClips(): Map<SoundEffect, ShortArray> {
    val map = mutableMapOf<SoundEffect, ShortArray>()
    map[SoundEffect.WALL_BOUNCE] = synthSweep(0.040f, 270f, 175f, wave = Wave.TRIANGLE, amp = 0.42f)
    map[SoundEffect.PADDLE_HIT] = synthSweep(0.060f, 330f, 520f, wave = Wave.SINE, amp = 0.58f)

    // Pentatonic scale ascending chimes for combo multiplier hits
    val pentatonic = floatArrayOf(523.25f, 587.33f, 659.25f, 783.99f, 880.00f, 1046.50f, 1174.66f, 1318.51f)
    val brickSounds = listOf(
      SoundEffect.BRICK_0, SoundEffect.BRICK_1, SoundEffect.BRICK_2, SoundEffect.BRICK_3,
      SoundEffect.BRICK_4, SoundEffect.BRICK_5, SoundEffect.BRICK_6, SoundEffect.BRICK_7,
    )
    brickSounds.forEachIndexed { index, effect ->
      map[effect] = synthChime(0.085f, pentatonic[index], amp = 0.52f)
    }

    map[SoundEffect.ARMORED_CLANG] = synthClang(0.095f, 620f, 945f, amp = 0.50f)
    map[SoundEffect.EXPLOSION] = synthExplosion(0.260f, amp = 0.78f)
    map[SoundEffect.BUMPER_DING] = synthClang(0.130f, 880f, 1320f, amp = 0.52f)
    map[SoundEffect.POWER_UP] = synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.048f, amp = 0.52f)
    map[SoundEffect.LIFE_LOST] = synthSweep(0.320f, 440f, 110f, wave = Wave.SAW, amp = 0.55f)
    map[SoundEffect.STAGE_CLEAR] = synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.51f), 0.085f, amp = 0.58f)
    return map
  }

  private enum class Wave { SINE, TRIANGLE, SAW }

  private fun synthSweep(
    durationSec: Float,
    startFreq: Float,
    endFreq: Float,
    wave: Wave,
    amp: Float,
  ): ShortArray {
    val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = startFreq + (endFreq - startFreq) * t
      phase += 2.0 * PI * freq / SAMPLE_RATE
      val raw = when (wave) {
        Wave.SINE -> sin(phase)
        Wave.TRIANGLE -> {
          val p = (phase / (2.0 * PI)) % 1.0
          if (p < 0.5) 4.0 * p - 1.0 else 3.0 - 4.0 * p
        }
        Wave.SAW -> {
          val p = (phase / (2.0 * PI)) % 1.0
          2.0 * p - 1.0
        }
      }
      val env = exp(-4.5 * t) * (1.0 - t * 0.25)
      out[i] = (raw * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
    }
    return out
  }

  private fun synthChime(durationSec: Float, freq: Float, amp: Float): ShortArray {
    val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val time = i.toDouble() / SAMPLE_RATE
      val fundamental = sin(2.0 * PI * freq * time)
      val harmonic = 0.35 * sin(2.0 * PI * (freq * 2.0) * time)
      val env = exp(-5.5 * t)
      out[i] = ((fundamental + harmonic) * env * amp * Short.MAX_VALUE * 0.75)
        .toInt().coerceIn(-32768, 32767).toShort()
    }
    return out
  }

  private fun synthClang(durationSec: Float, freqA: Float, freqB: Float, amp: Float): ShortArray {
    val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val time = i.toDouble() / SAMPLE_RATE
      val s1 = sin(2.0 * PI * freqA * time)
      val s2 = sin(2.0 * PI * freqB * time)
      val env = exp(-6.0 * t)
      out[i] = (((s1 + s2) * 0.5) * env * amp * Short.MAX_VALUE)
        .toInt().coerceIn(-32768, 32767).toShort()
    }
    return out
  }

  private fun synthExplosion(durationSec: Float, amp: Float): ShortArray {
    val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    val rng = Random(42)
    var phase = 0.0
    var lpNoise = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = 145f * exp(-3.5f * t) + 32f
      phase += 2.0 * PI * freq / SAMPLE_RATE
      val sub = sin(phase)
      val white = rng.nextDouble() * 2.0 - 1.0
      lpNoise = lpNoise * 0.72 + white * 0.28
      val env = exp(-4.8 * t)
      val mixed = (sub * 0.55 + lpNoise * 0.65) * env
      out[i] = (mixed * amp * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
    }
    return out
  }

  private fun synthArpeggio(freqs: FloatArray, noteSec: Float, amp: Float): ShortArray {
    val perNote = (SAMPLE_RATE * noteSec).toInt().coerceAtLeast(1)
    val out = ShortArray(perNote * freqs.size)
    freqs.forEachIndexed { idx, freq ->
      val note = synthChime(noteSec, freq, amp)
      note.copyInto(out, destinationOffset = idx * perNote)
    }
    return out
  }
}
