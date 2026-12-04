package com.dinorunner.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import java.io.File

class SoundManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private var jumpSoundId: Int = 0
    private var startSoundId: Int = 0
    private var hitSoundId: Int = 0
    private var scoreSoundId: Int = 0
    private var enthPaadeSoundId: Int = 0

    private var lastJumpStreamId: Int = 0

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (t: Throwable) {
            Log.e("SoundManager", "Error initializing vibrator", t)
            null
        }
    }

    init {
        try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            soundPool = SoundPool.Builder()
                .setMaxStreams(5)
                .setAudioAttributes(audioAttributes)
                .build()

            loadSounds()
        } catch (t: Throwable) {
            Log.e("SoundManager", "Failed to initialize SoundPool", t)
        }
    }

    fun loadSounds() {
        val sp = soundPool ?: return
        try {
            // 1st: kazhiveri (jump)
            val customAudio = File(context.filesDir, "custom_jump.wav")
            jumpSoundId = if (customAudio.exists()) {
                sp.load(customAudio.absolutePath, 1)
            } else {
                sp.load(context, R.raw.jump_sound, 1)
            }

            // 2nd: dhuva (start)
            startSoundId = sp.load(context, R.raw.start_sound, 1)

            // 3rd (ombi) + 4th (njn ponilla) (hit / game over)
            hitSoundId = sp.load(context, R.raw.hit_sound, 1)

            // 5th: enth paade (after 4th voice ends)
            enthPaadeSoundId = sp.load(context, R.raw.enth_paade_sound, 1)

            // Milestone
            scoreSoundId = sp.load(context, R.raw.score_sound, 1)
        } catch (t: Throwable) {
            Log.e("SoundManager", "Error loading sounds", t)
        }
    }

    fun playEnthPaade() {
        try {
            if (enthPaadeSoundId != 0) {
                soundPool?.play(enthPaadeSoundId, 1.0f, 1.0f, 4, 0, 1.0f)
            }
        } catch (t: Throwable) {
            Log.e("SoundManager", "Error playing enth paade sound", t)
        }
    }

    fun playJump() {
        try {
            if (jumpSoundId != 0) {
                if (lastJumpStreamId != 0) {
                    soundPool?.stop(lastJumpStreamId)
                }
                lastJumpStreamId = soundPool?.play(jumpSoundId, 1.0f, 1.0f, 1, 0, 1.0f) ?: 0
            }
        } catch (t: Throwable) {
            Log.e("SoundManager", "Error playing jump sound", t)
        }
        vibrate(25)
    }

    fun playStart() {
        try {
            if (startSoundId != 0) {
                soundPool?.play(startSoundId, 1.0f, 1.0f, 2, 0, 1.0f)
            }
        } catch (t: Throwable) {
            Log.e("SoundManager", "Error playing start sound", t)
        }
    }

    fun playHit() {
        try {
            // Stop jump sound so game over voice (ombi + njn ponilla) is crystal clear
            if (lastJumpStreamId != 0) {
                soundPool?.stop(lastJumpStreamId)
                lastJumpStreamId = 0
            }
            if (hitSoundId != 0) {
                soundPool?.play(hitSoundId, 1.0f, 1.0f, 3, 0, 1.0f)
            }
        } catch (t: Throwable) {
            Log.e("SoundManager", "Error playing hit sound", t)
        }
        vibrate(100)
    }

    fun playScoreMilestone() {
        try {
            if (scoreSoundId != 0) {
                soundPool?.play(scoreSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            }
        } catch (t: Throwable) {
            Log.e("SoundManager", "Error playing score sound", t)
        }
    }

    private fun vibrate(durationMs: Long) {
        try {
            vibrator?.let {
                if (it.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        it.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        it.vibrate(durationMs)
                    }
                }
            }
        } catch (_: Throwable) {}
    }

    fun release() {
        try {
            soundPool?.release()
            soundPool = null
        } catch (_: Throwable) {}
    }
}
