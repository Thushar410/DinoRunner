package com.dinorunner.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.random.Random

class Scenery(
    private val screenWidth: Float,
    private val screenHeight: Float,
    val groundY: Float
) {

    // Ground bumps and pebbles
    private class Pebble(var x: Float, val y: Float, val length: Float)

    private val pebbles = mutableListOf<Pebble>()
    private var groundOffset: Float = 0f

    // Clouds
    private class Cloud(var x: Float, var y: Float, val scale: Float, val speedFactor: Float)
    private val clouds = mutableListOf<Cloud>()

    // Stars
    private class Star(val x: Float, val y: Float, val size: Float, var alpha: Float)
    private val stars = mutableListOf<Star>()

    init {
        // Initialize ground pebbles
        val random = Random(12345)
        for (i in 0 until 50) {
            val px = (i * (screenWidth / 30f)) + random.nextFloat() * 20f
            val py = groundY + 4f + random.nextFloat() * (screenHeight - groundY - 10f)
            val len = 3f + random.nextFloat() * 12f
            pebbles.add(Pebble(px, py, len))
        }

        // Initialize clouds
        for (i in 0 until 5) {
            val cx = random.nextFloat() * screenWidth * 1.5f
            val cy = screenHeight * 0.12f + random.nextFloat() * (screenHeight * 0.25f)
            val scale = 0.8f + random.nextFloat() * 0.5f
            val speed = 0.15f + random.nextFloat() * 0.15f
            clouds.add(Cloud(cx, cy, scale, speed))
        }

        // Initialize stars for night mode
        for (i in 0 until 30) {
            val sx = random.nextFloat() * screenWidth
            val sy = random.nextFloat() * (groundY * 0.65f)
            val size = 2f + random.nextFloat() * 3f
            val alpha = 0.4f + random.nextFloat() * 0.6f
            stars.add(Star(sx, sy, size, alpha))
        }
    }

    fun update(deltaTime: Float, speed: Float) {
        // Move ground
        groundOffset = (groundOffset + speed * deltaTime) % screenWidth

        for (pebble in pebbles) {
            pebble.x -= speed * deltaTime
            if (pebble.x < -20f) {
                pebble.x += screenWidth + 40f
            }
        }

        // Move clouds parallax
        for (cloud in clouds) {
            cloud.x -= speed * cloud.speedFactor * deltaTime
            if (cloud.x < -screenWidth * 0.2f) {
                cloud.x = screenWidth + Random.nextFloat() * 100f
                cloud.y = screenHeight * 0.12f + Random.nextFloat() * (screenHeight * 0.25f)
            }
        }
    }

    fun drawGround(canvas: Canvas, paint: Paint) {
        // Main ground line
        paint.strokeWidth = 3f
        canvas.drawLine(0f, groundY, screenWidth, groundY, paint)

        // Draw ground bumps / cracks
        for (pebble in pebbles) {
            canvas.drawLine(pebble.x, pebble.y, pebble.x + pebble.length, pebble.y, paint)
        }
    }

    fun drawClouds(canvas: Canvas, paint: Paint) {
        val origAlpha = paint.alpha
        paint.alpha = (origAlpha * 0.65f).toInt()

        for (cloud in clouds) {
            drawCloud(canvas, paint, cloud.x, cloud.y, cloud.scale)
        }
        paint.alpha = origAlpha
    }

    private fun drawCloud(canvas: Canvas, paint: Paint, x: Float, y: Float, scale: Float) {
        val w = screenHeight * 0.12f * scale
        val h = screenHeight * 0.045f * scale

        // Simple retro puffy cloud
        canvas.drawRoundRect(x, y + h * 0.3f, x + w, y + h, 8f, 8f, paint)
        canvas.drawCircle(x + w * 0.35f, y + h * 0.45f, h * 0.45f, paint)
        canvas.drawCircle(x + w * 0.65f, y + h * 0.35f, h * 0.55f, paint)
    }

    fun drawNightSky(canvas: Canvas, paint: Paint, nightOpacity: Float) {
        if (nightOpacity <= 0f) return

        val origAlpha = paint.alpha
        val origColor = paint.color

        // Draw Moon
        paint.color = 0xFFFFFFFF.toInt()
        paint.alpha = (255 * nightOpacity).toInt()

        val moonX = screenWidth * 0.82f
        val moonY = screenHeight * 0.18f
        val moonRadius = screenHeight * 0.05f

        // Crescent moon
        canvas.drawCircle(moonX, moonY, moonRadius, paint)
        paint.color = 0xFF202124.toInt() // Cutout with night bg color
        canvas.drawCircle(moonX + moonRadius * 0.45f, moonY - moonRadius * 0.2f, moonRadius * 0.85f, paint)

        // Draw Stars
        paint.color = 0xFFFFFFFF.toInt()
        for (star in stars) {
            paint.alpha = (255 * star.alpha * nightOpacity).toInt()
            canvas.drawRect(star.x, star.y, star.x + star.size, star.y + star.size, paint)
        }

        paint.alpha = origAlpha
        paint.color = origColor
    }
}
