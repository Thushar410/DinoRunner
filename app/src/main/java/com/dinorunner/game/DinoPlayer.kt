package com.dinorunner.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF

class DinoPlayer(
    private var runFrames: List<Bitmap>,
    private var jumpFrames: List<Bitmap>,
    private val screenWidth: Float,
    private val screenHeight: Float,
    val groundY: Float
) {

    // Scaled player size
    val playerHeight: Float = (screenHeight * 0.28f).coerceAtLeast(60f)
    private val firstBmp = runFrames.firstOrNull() ?: jumpFrames.first()
    private val aspectRatio = firstBmp.width.toFloat() / firstBmp.height.toFloat().coerceAtLeast(1f)
    val playerWidth: Float = (playerHeight * aspectRatio).coerceAtLeast(40f)

    // Position
    val x: Float = screenWidth * 0.12f
    var y: Float = groundY - playerHeight
        private set

    // Physics
    private var velocityY: Float = 0f
    private val gravity: Float = (screenHeight * 3.4f).coerceAtLeast(500f)
    private val jumpImpulse: Float = -((screenHeight * 1.35f).coerceAtLeast(300f))
    private val maxJumpHeight: Float = ((jumpImpulse * jumpImpulse) / (2f * gravity)).coerceAtLeast(20f)

    // States
    var isGrounded: Boolean = true
        private set
    var isDucking: Boolean = false
    var isDead: Boolean = false

    // Animation state
    private var runAnimTime: Float = 0f
    private var currentRunIndex: Int = 0
    private var currentJumpIndex: Int = 0

    private val matrix = Matrix()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun updateFrames(newRunFrames: List<Bitmap>, newJumpFrames: List<Bitmap>) {
        if (newRunFrames.isNotEmpty()) runFrames = newRunFrames
        if (newJumpFrames.isNotEmpty()) jumpFrames = newJumpFrames
    }

    fun jump(soundManager: SoundManager): Boolean {
        if (isGrounded && !isDead) {
            velocityY = jumpImpulse
            isGrounded = false
            currentJumpIndex = 0
            soundManager.playJump()
            return true
        }
        return false
    }

    fun update(deltaTime: Float, gameSpeedRatio: Float = 1.0f) {
        if (isDead) return
        val dt = deltaTime.coerceIn(0.001f, 0.05f)

        if (!isGrounded) {
            // In air
            velocityY += gravity * dt
            y += velocityY * dt

            // Land on ground
            if (y >= groundY - playerHeight) {
                y = groundY - playerHeight
                velocityY = 0f
                isGrounded = true
            } else {
                // Map jump phase to jump frame index
                val totalJumpFrames = jumpFrames.size
                if (totalJumpFrames > 1) {
                    val jumpFraction = ((groundY - playerHeight - y) / maxJumpHeight).coerceIn(0f, 1f)
                    currentJumpIndex = if (velocityY < 0f) {
                        // Ascending: first half of frames
                        ((1f - jumpFraction) * (totalJumpFrames / 2f)).toInt().coerceIn(0, totalJumpFrames / 2)
                    } else {
                        // Descending: second half of frames
                        (totalJumpFrames / 2 + ((1f - jumpFraction) * (totalJumpFrames / 2f)).toInt()).coerceIn(0, totalJumpFrames - 1)
                    }
                }
            }
        } else {
            // Running on ground
            val fps = (14f * gameSpeedRatio).coerceIn(8f, 30f)
            runAnimTime += dt * fps
            if (runFrames.isNotEmpty()) {
                currentRunIndex = (runAnimTime.toInt() % runFrames.size).coerceIn(0, runFrames.size - 1)
            }
        }
    }

    fun getHitBox(): RectF {
        val currentHeight = if (isDucking && isGrounded) playerHeight * 0.6f else playerHeight
        val currentY = if (isDucking && isGrounded) groundY - currentHeight else y
        val insetX = playerWidth * 0.20f
        val insetY = currentHeight * 0.12f
        return RectF(
            x + insetX,
            currentY + insetY,
            x + playerWidth - insetX,
            currentY + currentHeight - insetY
        )
    }

    fun draw(canvas: Canvas) {
        val activeBitmap = when {
            !isGrounded && jumpFrames.isNotEmpty() -> jumpFrames[currentJumpIndex.coerceIn(0, jumpFrames.size - 1)]
            runFrames.isNotEmpty() -> runFrames[currentRunIndex.coerceIn(0, runFrames.size - 1)]
            else -> firstBmp
        }

        if (activeBitmap.isRecycled) return

        val currentHeight = if (isDucking && isGrounded) playerHeight * 0.6f else playerHeight
        val currentWidth = playerWidth
        val drawY = if (isDucking && isGrounded) groundY - currentHeight else y

        matrix.reset()
        val scaleX = currentWidth / activeBitmap.width.toFloat().coerceAtLeast(1f)
        val scaleY = currentHeight / activeBitmap.height.toFloat().coerceAtLeast(1f)
        matrix.postScale(scaleX, scaleY)

        val pivotX = currentWidth / 2f
        val pivotY = currentHeight / 2f

        if (isDead) {
            matrix.postRotate(-25f, pivotX, pivotY)
        }

        matrix.postTranslate(x, drawY)
        canvas.drawBitmap(activeBitmap, matrix, paint)
    }

    fun reset() {
        y = groundY - playerHeight
        velocityY = 0f
        isGrounded = true
        isDucking = false
        isDead = false
        runAnimTime = 0f
        currentRunIndex = 0
        currentJumpIndex = 0
    }
}
