package com.dinorunner.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

enum class ObstacleType {
    CACTUS_SMALL_SINGLE,
    CACTUS_SMALL_DOUBLE,
    CACTUS_SMALL_TRIPLE,
    CACTUS_LARGE_SINGLE,
    CACTUS_LARGE_DOUBLE,
    BIRD_LOW,
    BIRD_MID,
    BIRD_HIGH
}

class Obstacle(
    val type: ObstacleType,
    var x: Float,
    val groundY: Float,
    val screenHeight: Float
) {
    val width: Float
    val height: Float
    val y: Float

    private var wingAnimTimer: Float = 0f
    private var wingUp: Boolean = false

    init {
        when (type) {
            ObstacleType.CACTUS_SMALL_SINGLE -> {
                width = screenHeight * 0.045f
                height = screenHeight * 0.11f
                y = groundY - height
            }
            ObstacleType.CACTUS_SMALL_DOUBLE -> {
                width = screenHeight * 0.085f
                height = screenHeight * 0.11f
                y = groundY - height
            }
            ObstacleType.CACTUS_SMALL_TRIPLE -> {
                width = screenHeight * 0.125f
                height = screenHeight * 0.11f
                y = groundY - height
            }
            ObstacleType.CACTUS_LARGE_SINGLE -> {
                width = screenHeight * 0.065f
                height = screenHeight * 0.17f
                y = groundY - height
            }
            ObstacleType.CACTUS_LARGE_DOUBLE -> {
                width = screenHeight * 0.12f
                height = screenHeight * 0.17f
                y = groundY - height
            }
            ObstacleType.BIRD_LOW -> {
                width = screenHeight * 0.10f
                height = screenHeight * 0.08f
                y = groundY - screenHeight * 0.12f
            }
            ObstacleType.BIRD_MID -> {
                width = screenHeight * 0.10f
                height = screenHeight * 0.08f
                y = groundY - screenHeight * 0.20f
            }
            ObstacleType.BIRD_HIGH -> {
                width = screenHeight * 0.10f
                height = screenHeight * 0.08f
                y = groundY - screenHeight * 0.28f
            }
        }
    }

    fun update(deltaTime: Float, speed: Float) {
        x -= speed * deltaTime
        if (isBird()) {
            wingAnimTimer += deltaTime
            if (wingAnimTimer >= 0.18f) {
                wingAnimTimer = 0f
                wingUp = !wingUp
            }
        }
    }

    fun isOffscreen(): Boolean = x + width < -50f

    fun isBird(): Boolean = type == ObstacleType.BIRD_LOW || type == ObstacleType.BIRD_MID || type == ObstacleType.BIRD_HIGH

    fun getHitBox(): RectF {
        val insetX = width * 0.15f
        val insetY = height * 0.12f
        return RectF(
            x + insetX,
            y + insetY,
            x + width - insetX,
            y + height - insetY
        )
    }

    fun draw(canvas: Canvas, paint: Paint) {
        when (type) {
            ObstacleType.CACTUS_SMALL_SINGLE -> drawCactus(canvas, paint, x, y, width, height)
            ObstacleType.CACTUS_SMALL_DOUBLE -> {
                val singleW = width / 2f
                drawCactus(canvas, paint, x, y, singleW * 0.9f, height)
                drawCactus(canvas, paint, x + singleW, y, singleW * 0.9f, height * 0.95f)
            }
            ObstacleType.CACTUS_SMALL_TRIPLE -> {
                val singleW = width / 3f
                drawCactus(canvas, paint, x, y, singleW * 0.88f, height * 0.9f)
                drawCactus(canvas, paint, x + singleW, y, singleW * 0.88f, height)
                drawCactus(canvas, paint, x + singleW * 2f, y, singleW * 0.88f, height * 0.95f)
            }
            ObstacleType.CACTUS_LARGE_SINGLE -> drawLargeCactus(canvas, paint, x, y, width, height)
            ObstacleType.CACTUS_LARGE_DOUBLE -> {
                val singleW = width / 2f
                drawLargeCactus(canvas, paint, x, y, singleW * 0.9f, height)
                drawLargeCactus(canvas, paint, x + singleW, y, singleW * 0.9f, height * 0.92f)
            }
            ObstacleType.BIRD_LOW, ObstacleType.BIRD_MID, ObstacleType.BIRD_HIGH -> drawBird(canvas, paint, x, y, width, height, wingUp)
        }
    }

    private fun drawCactus(canvas: Canvas, paint: Paint, startX: Float, startY: Float, w: Float, h: Float) {
        val stemW = w * 0.38f
        val stemLeft = startX + (w - stemW) / 2f

        // Center trunk
        canvas.drawRoundRect(stemLeft, startY, stemLeft + stemW, startY + h, 6f, 6f, paint)

        // Left arm
        val armW = stemW * 0.65f
        val armH = h * 0.45f
        val leftArmX = startX
        val armBottom = startY + h * 0.65f
        // horizontal connector
        canvas.drawRect(leftArmX, armBottom - armW, stemLeft + 1f, armBottom, paint)
        // vertical arm tip
        canvas.drawRoundRect(leftArmX, armBottom - armH, leftArmX + armW, armBottom, 4f, 4f, paint)

        // Right arm
        val rightArmX = startX + w - armW
        val rArmBottom = startY + h * 0.55f
        // horizontal connector
        canvas.drawRect(stemLeft + stemW - 1f, rArmBottom - armW, rightArmX + armW, rArmBottom, paint)
        // vertical arm tip
        canvas.drawRoundRect(rightArmX, rArmBottom - armH * 0.9f, rightArmX + armW, rArmBottom, 4f, 4f, paint)
    }

    private fun drawLargeCactus(canvas: Canvas, paint: Paint, startX: Float, startY: Float, w: Float, h: Float) {
        drawCactus(canvas, paint, startX, startY, w, h)
        // Add ribs/lines for large cactus texture
        val stemW = w * 0.38f
        val stemLeft = startX + (w - stemW) / 2f
        val origColor = paint.color
        paint.color = if (origColor == 0xFF535353.toInt()) 0xFF707070.toInt() else 0xFF909090.toInt()
        val ribX = stemLeft + stemW * 0.5f
        canvas.drawLine(ribX, startY + 8f, ribX, startY + h - 4f, paint)
        paint.color = origColor
    }

    private fun drawBird(canvas: Canvas, paint: Paint, startX: Float, startY: Float, w: Float, h: Float, isWingUp: Boolean) {
        val path = Path()
        // Torso / beak
        val bodyY = startY + h * 0.5f
        val beakX = startX
        val tailX = startX + w

        // Bird head & beak
        path.moveTo(beakX, bodyY)
        path.lineTo(startX + w * 0.35f, bodyY - h * 0.25f)
        path.lineTo(startX + w * 0.55f, bodyY - h * 0.15f)

        // Wing
        if (isWingUp) {
            path.lineTo(startX + w * 0.45f, startY)
            path.lineTo(startX + w * 0.65f, startY + h * 0.05f)
            path.lineTo(startX + w * 0.60f, bodyY)
        } else {
            path.lineTo(startX + w * 0.50f, startY + h)
            path.lineTo(startX + w * 0.70f, startY + h * 0.95f)
            path.lineTo(startX + w * 0.60f, bodyY)
        }

        // Tail
        path.lineTo(tailX, bodyY - h * 0.1f)
        path.lineTo(startX + w * 0.75f, bodyY + h * 0.2f)
        path.lineTo(startX + w * 0.25f, bodyY + h * 0.15f)
        path.close()

        canvas.drawPath(path, paint)
    }
}
