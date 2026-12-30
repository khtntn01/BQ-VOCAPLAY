package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Sound effects engine for games and 1vs1 Arena (Đấu trường 1vs1).
 * Uses custom MP3 resource for final match victory and synthesized waveforms for quick round cues,
 * while respecting the user's game sound toggle in Settings.
 */
object DuelSoundEffectManager {

    private val sampleRate = 22050

    @Volatile
    private var soundEnabledCache: Boolean = true

    private var activeMediaPlayer: MediaPlayer? = null

    fun isSoundEnabled(context: Context): Boolean {
        return try {
            val enabled = context.applicationContext
                .getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .getBoolean("game_sound_enabled", true)
            soundEnabledCache = enabled
            enabled
        } catch (e: Exception) {
            soundEnabledCache
        }
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        soundEnabledCache = enabled
        try {
            context.applicationContext
                .getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("game_sound_enabled", enabled)
                .apply()
        } catch (_: Exception) {}
        if (!enabled) {
            stopActiveMediaPlayer()
        }
    }

    fun stopActiveMediaPlayer() {
        try {
            activeMediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            }
        } catch (_: Exception) {
        } finally {
            activeMediaPlayer = null
        }
    }

    fun playRoundWin(context: Context, scope: CoroutineScope) {
        if (isSoundEnabled(context)) {
            scope.launch(Dispatchers.Default) {
                playMelody(
                    listOf(
                        Tone(523.25f, 100), // C5
                        Tone(659.25f, 100), // E5
                        Tone(783.99f, 120), // G5
                        Tone(1046.50f, 250) // C6
                    )
                )
            }
        }
        vibrateWin(context)
    }

    fun playRoundLoss(context: Context, scope: CoroutineScope) {
        if (isSoundEnabled(context)) {
            scope.launch(Dispatchers.Default) {
                playMelody(
                    listOf(
                        Tone(440.00f, 140), // A4
                        Tone(392.00f, 140), // G4
                        Tone(349.23f, 140), // F4
                        Tone(293.66f, 280)  // D4
                    )
                )
            }
        }
        vibrateEncourage(context)
    }

    fun playRoundDraw(context: Context, scope: CoroutineScope) {
        if (isSoundEnabled(context)) {
            scope.launch(Dispatchers.Default) {
                playMelody(
                    listOf(
                        Tone(440.00f, 120),
                        Tone(554.37f, 180)
                    )
                )
            }
        }
    }

    fun playMatchChampion(context: Context, scope: CoroutineScope) {
        if (isSoundEnabled(context)) {
            scope.launch(Dispatchers.Main) {
                try {
                    stopActiveMediaPlayer()
                    val mp = MediaPlayer.create(context.applicationContext, R.raw.match_victory_sound)
                    if (mp != null) {
                        activeMediaPlayer = mp
                        mp.setOnCompletionListener { player ->
                            try {
                                player.release()
                            } catch (_: Exception) {}
                            if (activeMediaPlayer === player) {
                                activeMediaPlayer = null
                            }
                        }
                        mp.start()
                    } else {
                        // Fallback if MediaPlayer creation returns null
                        launch(Dispatchers.Default) {
                            playFallbackChampionFanfare()
                        }
                    }
                } catch (e: Exception) {
                    scope.launch(Dispatchers.Default) {
                        playFallbackChampionFanfare()
                    }
                }
            }
        }
        vibrateChampion(context)
    }

    private fun playFallbackChampionFanfare() {
        val fanfare = listOf(
            Tone(523.25f, 120),
            Tone(523.25f, 120),
            Tone(523.25f, 120),
            Tone(659.25f, 300),
            Tone(587.33f, 120),
            Tone(659.25f, 120),
            Tone(783.99f, 400),
            Tone(1046.50f, 600)
        )
        playMelody(fanfare)
    }

    fun playMatchDefeat(context: Context, scope: CoroutineScope) {
        if (isSoundEnabled(context)) {
            scope.launch(Dispatchers.Default) {
                val defeatTune = listOf(
                    Tone(392.00f, 200), // G4
                    Tone(369.99f, 200), // F#4
                    Tone(329.63f, 250), // E4
                    Tone(261.63f, 450)  // C4
                )
                playMelody(defeatTune)
            }
        }
    }

    fun playFireworkPop(scope: CoroutineScope) {
        if (!soundEnabledCache) return
        scope.launch(Dispatchers.Default) {
            val freq = (800..1600).random().toFloat()
            playToneSweep(freq, freq * 1.5f, 90)
        }
    }

    private data class Tone(val frequencyHz: Float = 440f, val durationMs: Int)

    private val activeAudioTracks = java.util.concurrent.atomic.AtomicInteger(0)

    private fun playMelody(tones: List<Tone>) {
        if (!soundEnabledCache) return
        try {
            tones.forEach { tone ->
                if (!soundEnabledCache) return
                playToneSweep(tone.frequencyHz, tone.frequencyHz, tone.durationMs)
                Thread.sleep(25) // small pause between notes
            }
        } catch (e: Exception) {
            // ignore audio glitch
        }
    }

    private fun playToneSweep(startFreq: Float, endFreq: Float, durationMs: Int) {
        if (!soundEnabledCache) return
        // Prevent exhausting native AudioTrack client slots if too many sounds overlap
        if (activeAudioTracks.get() >= 4) return
        activeAudioTracks.incrementAndGet()
        var track: AudioTrack? = null
        try {
            val numSamples = (sampleRate * (durationMs / 1000f)).toInt()
            if (numSamples <= 0) return

            val buffer = ShortArray(numSamples)
            var currentPhase = 0.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / numSamples
                val currentFreq = startFreq + (endFreq - startFreq) * t
                val phaseIncrement = 2.0 * PI * currentFreq / sampleRate
                currentPhase += phaseIncrement

                // Apply Hann envelope to prevent clicking
                val envelope = 0.5 * (1.0 - kotlin.math.cos(2.0 * PI * i / numSamples))
                val sampleValue = (sin(currentPhase) * envelope * Short.MAX_VALUE * 0.75).toInt()
                buffer[i] = sampleValue.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val audioFormat = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()

            Thread.sleep(durationMs.toLong())
        } catch (e: Exception) {
            // audio track unavailable or interrupted
        } finally {
            try {
                track?.stop()
            } catch (_: Exception) {}
            try {
                track?.release()
            } catch (_: Exception) {}
            activeAudioTracks.decrementAndGet()
        }
    }

    private fun vibrateWin(context: Context) {
        val vibrator = getVibrator(context) ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 100, 70, 150), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 100, 70, 150), -1)
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun vibrateEncourage(context: Context) {
        val vibrator = getVibrator(context) ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(180)
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun vibrateChampion(context: Context) {
        val vibrator = getVibrator(context) ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 80, 50, 120, 60, 200, 80, 300), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 80, 50, 120, 60, 200, 80, 300), -1)
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (e: Exception) {
            null
        }
    }
}
