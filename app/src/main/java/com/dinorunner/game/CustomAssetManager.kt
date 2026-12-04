package com.dinorunner.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream

class CustomAssetManager(private val context: Context) {

    private val customImageFile = File(context.filesDir, "custom_runner.png")
    private val customAudioFile = File(context.filesDir, "custom_jump.wav")

    private val runDrawableIds = listOf(
        R.drawable.runner_run_0,
        R.drawable.runner_run_1,
        R.drawable.runner_run_2,
        R.drawable.runner_run_3,
        R.drawable.runner_run_4,
        R.drawable.runner_run_5,
        R.drawable.runner_run_6,
        R.drawable.runner_run_7,
        R.drawable.runner_run_8,
        R.drawable.runner_run_9
    )

    private val jumpDrawableIds = listOf(
        R.drawable.runner_jump_0,
        R.drawable.runner_jump_1,
        R.drawable.runner_jump_2,
        R.drawable.runner_jump_3,
        R.drawable.runner_jump_4,
        R.drawable.runner_jump_5,
        R.drawable.runner_jump_6,
        R.drawable.runner_jump_7,
        R.drawable.runner_jump_8,
        R.drawable.runner_jump_9
    )

    private var cachedRunFrames: List<Bitmap>? = null
    private var cachedJumpFrames: List<Bitmap>? = null

    fun getRunFrames(): List<Bitmap> {
        cachedRunFrames?.let { if (it.isNotEmpty()) return it }

        if (customImageFile.exists()) {
            try {
                val bmp = BitmapFactory.decodeFile(customImageFile.absolutePath)
                if (bmp != null) {
                    val list = listOf(bmp)
                    cachedRunFrames = list
                    return list
                }
            } catch (t: Throwable) {
                Log.e("CustomAssetManager", "Failed to load custom runner image", t)
            }
        }

        val loaded = runDrawableIds.mapNotNull { resId ->
            try {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(context.resources, resId, opts)
            } catch (t: Throwable) {
                Log.e("CustomAssetManager", "Failed to decode run frame $resId", t)
                null
            }
        }

        val result = if (loaded.isNotEmpty()) loaded else listOf(createFallbackBitmap())
        cachedRunFrames = result
        return result
    }

    fun getJumpFrames(): List<Bitmap> {
        cachedJumpFrames?.let { if (it.isNotEmpty()) return it }

        if (customImageFile.exists()) {
            try {
                val bmp = BitmapFactory.decodeFile(customImageFile.absolutePath)
                if (bmp != null) {
                    val list = listOf(bmp)
                    cachedJumpFrames = list
                    return list
                }
            } catch (t: Throwable) {
                Log.e("CustomAssetManager", "Failed to load custom runner image for jump", t)
            }
        }

        val loaded = jumpDrawableIds.mapNotNull { resId ->
            try {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(context.resources, resId, opts)
            } catch (t: Throwable) {
                Log.e("CustomAssetManager", "Failed to decode jump frame $resId", t)
                null
            }
        }

        val result = if (loaded.isNotEmpty()) loaded else getRunFrames()
        cachedJumpFrames = result
        return result
    }

    private fun createFallbackBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(120, 180, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            color = Color.DKGRAY
            isAntiAlias = true
        }
        canvas.drawCircle(60f, 40f, 30f, paint)
        canvas.drawRect(40f, 75f, 80f, 130f, paint)
        canvas.drawRect(45f, 130f, 58f, 175f, paint)
        canvas.drawRect(62f, 130f, 75f, 175f, paint)
        return bmp
    }

    private var cachedVioletPerson: Bitmap? = null

    fun getVioletPersonBitmap(): Bitmap {
        cachedVioletPerson?.let { if (!it.isRecycled) return it }
        val bmp = try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.meme_violet_person, opts)
        } catch (t: Throwable) {
            Log.e("CustomAssetManager", "Failed to decode meme_violet_person", t)
            null
        }
        val result = bmp ?: createFallbackBitmap()
        cachedVioletPerson = result
        return result
    }

    fun clearCache() {
        cachedRunFrames = null
        cachedJumpFrames = null
        cachedVioletPerson = null
    }

    fun saveCustomImage(uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(customImageFile).use { output ->
                    input.copyTo(output)
                }
            }
            clearCache()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun saveCustomAudio(uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(customAudioFile).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun resetToDefaults() {
        if (customImageFile.exists()) customImageFile.delete()
        if (customAudioFile.exists()) customAudioFile.delete()
        clearCache()
    }

    fun hasCustomRunner(): Boolean = customImageFile.exists()
    fun hasCustomAudio(): Boolean = customAudioFile.exists()
}
