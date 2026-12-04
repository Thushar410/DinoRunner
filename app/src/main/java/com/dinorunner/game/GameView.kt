package com.dinorunner.game

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

enum class GameState {
    IDLE,
    RUNNING,
    GAME_OVER
}

class GameView(
    context: Context,
    private val soundManager: SoundManager,
    private val assetManager: CustomAssetManager,
    private val onOpenCustomizer: () -> Unit
) : SurfaceView(context), SurfaceHolder.Callback, Runnable {

    private val gameLock = Any()
    private var gameThread: Thread? = null
    @Volatile private var isPlaying: Boolean = false
    @Volatile private var hasValidSurface: Boolean = false

    private val prefs: SharedPreferences = context.getSharedPreferences("DinoRunnerPrefs", Context.MODE_PRIVATE)
    private var highScore: Int = prefs.getInt("high_score", 0)

    private var gameState: GameState = GameState.IDLE

    // Display & Layout
    private var screenWidth: Float = 0f
    private var screenHeight: Float = 0f
    private var groundY: Float = 0f

    // Entities
    private var player: DinoPlayer? = null
    private var scenery: Scenery? = null
    private val obstacles = mutableListOf<Obstacle>()

    // Game dynamic variables
    private val baseSpeed: Float get() = (screenWidth * 0.42f).coerceAtLeast(300f)
    private var currentSpeed: Float = 400f
    private var score: Float = 0f
    private var obstacleSpawnTimer: Float = 0f
    private var nextSpawnTime: Float = 2.0f

    // Day / Night transition
    private var nightProgress: Float = 0f
    private val dayBgColor = 0xFFF7F7F7.toInt()
    private val nightBgColor = 0xFF202124.toInt()
    private val dayFgColor = 0xFF535353.toInt()
    private val nightFgColor = 0xFFE0E0E0.toInt()

    // Milestone flash
    private var milestoneFlashTimer: Float = 0f
    private var lastMilestoneScore: Int = 0

    // Paints
    private val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
    }
    private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }
    private val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }

    // Touch gesture handling
    private var touchDownY: Float = 0f
    private val customizeButtonRect = RectF()
    private val tryAgainButtonRect = RectF()
    private var violetPersonBmp: Bitmap? = null
    private var gameOverTimer: Float = 0f
    private var hasPlayedEnthPaade: Boolean = false

    init {
        holder.addCallback(this)
        holder.setFormat(PixelFormat.RGBA_8888)
        isFocusable = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        hasValidSurface = true
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        hasValidSurface = true

        synchronized(gameLock) {
            screenWidth = width.toFloat()
            screenHeight = height.toFloat()
            groundY = screenHeight * 0.78f
            initEntities()
        }

        resumeGame()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        hasValidSurface = false
        pauseGame()
    }

    private fun initEntities() {
        val runFrames = assetManager.getRunFrames()
        val jumpFrames = assetManager.getJumpFrames()
        player = DinoPlayer(runFrames, jumpFrames, screenWidth, screenHeight, groundY)
        scenery = Scenery(screenWidth, screenHeight, groundY)
        violetPersonBmp = assetManager.getVioletPersonBitmap()
        currentSpeed = baseSpeed
        obstacles.clear()

        // Setup customize button in top-left
        val btnPadding = (screenHeight * 0.04f).coerceAtLeast(16f)
        val btnH = (screenHeight * 0.12f).coerceAtLeast(40f)
        val btnW = (btnH * 2.8f).coerceAtLeast(120f)
        customizeButtonRect.set(btnPadding, btnPadding, btnPadding + btnW, btnPadding + btnH)
    }

    fun reloadRunnerBitmap() {
        synchronized(gameLock) {
            val runFrames = assetManager.getRunFrames()
            val jumpFrames = assetManager.getJumpFrames()
            player?.updateFrames(runFrames, jumpFrames)
            violetPersonBmp = assetManager.getVioletPersonBitmap()
        }
    }

    fun resumeGame() {
        if (isPlaying) return
        isPlaying = true
        gameThread = Thread(this, "DinoGameThread").apply { start() }
    }

    fun pauseGame() {
        isPlaying = false
        try {
            gameThread?.join(500)
        } catch (_: InterruptedException) {}
        gameThread = null
    }

    override fun run() {
        var lastTime = System.nanoTime()

        while (isPlaying) {
            try {
                val now = System.nanoTime()
                val deltaTime = ((now - lastTime) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
                lastTime = now

                if (hasValidSurface && holder.surface.isValid) {
                    synchronized(gameLock) {
                        update(deltaTime)
                    }

                    var canvas: Canvas? = null
                    try {
                        canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            try {
                                holder.lockHardwareCanvas()
                            } catch (_: Throwable) {
                                holder.lockCanvas()
                            }
                        } else {
                            holder.lockCanvas()
                        }
                        if (canvas != null) {
                            synchronized(gameLock) {
                                drawGame(canvas)
                            }
                        }
                    } finally {
                        if (canvas != null) {
                            try {
                                holder.unlockCanvasAndPost(canvas)
                            } catch (_: Exception) {}
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.e("GameView", "Exception in game loop", t)
            }

            try {
                Thread.sleep(14)
            } catch (_: InterruptedException) {}
        }
    }

    private fun update(deltaTime: Float) {
        val p = player ?: return
        val sc = scenery ?: return

        when (gameState) {
            GameState.IDLE -> {}
            GameState.RUNNING -> {
                currentSpeed = baseSpeed + (score * 0.35f).coerceAtMost(baseSpeed * 1.5f)
                score += deltaTime * 10f
                val currentIntScore = score.toInt()

                if (currentIntScore >= lastMilestoneScore + 100) {
                    lastMilestoneScore = (currentIntScore / 100) * 100
                    milestoneFlashTimer = 1.6f
                    soundManager.playScoreMilestone()
                }

                if (milestoneFlashTimer > 0f) {
                    milestoneFlashTimer -= deltaTime
                }

                val cyclePos = (currentIntScore % 1400)
                nightProgress = when {
                    cyclePos in 700..950 -> ((cyclePos - 700) / 250f).coerceIn(0f, 1f)
                    cyclePos in 951..1200 -> 1.0f
                    cyclePos in 1201..1399 -> (1.0f - ((cyclePos - 1200) / 200f)).coerceIn(0f, 1f)
                    else -> 0.0f
                }

                p.update(deltaTime, (currentSpeed / baseSpeed).coerceAtLeast(1f))
                sc.update(deltaTime, currentSpeed)

                obstacleSpawnTimer += deltaTime
                if (obstacleSpawnTimer >= nextSpawnTime) {
                    spawnObstacle()
                    obstacleSpawnTimer = 0f
                    val minInterval = (1.1f - (score / 2500f)).coerceIn(0.65f, 1.1f)
                    val maxInterval = (2.4f - (score / 2500f)).coerceIn(1.2f, 2.4f)
                    nextSpawnTime = minInterval + Random.nextFloat() * (maxInterval - minInterval)
                }

                val pBox = p.getHitBox()
                val iterator = obstacles.iterator()
                while (iterator.hasNext()) {
                    val obs = iterator.next()
                    obs.update(deltaTime, currentSpeed)

                    if (RectF.intersects(pBox, obs.getHitBox())) {
                        gameOver()
                        break
                    }

                    if (obs.isOffscreen()) {
                        iterator.remove()
                    }
                }
            }
            GameState.GAME_OVER -> {
                gameOverTimer += deltaTime
                if (gameOverTimer >= 2.65f && !hasPlayedEnthPaade) {
                    hasPlayedEnthPaade = true
                    soundManager.playEnthPaade()
                }
            }
        }
    }

    private fun spawnObstacle() {
        val scoreInt = score.toInt()
        val types = mutableListOf(
            ObstacleType.CACTUS_SMALL_SINGLE,
            ObstacleType.CACTUS_SMALL_DOUBLE,
            ObstacleType.CACTUS_SMALL_TRIPLE,
            ObstacleType.CACTUS_LARGE_SINGLE,
            ObstacleType.CACTUS_LARGE_DOUBLE
        )

        if (scoreInt > 350) {
            types.add(ObstacleType.BIRD_LOW)
            types.add(ObstacleType.BIRD_MID)
            types.add(ObstacleType.BIRD_HIGH)
        }

        val chosenType = types[Random.nextInt(types.size)]
        val spawnX = screenWidth + Random.nextFloat() * 50f
        obstacles.add(Obstacle(chosenType, spawnX, groundY, screenHeight))
    }

    private fun gameOver() {
        gameState = GameState.GAME_OVER
        player?.isDead = true
        soundManager.playHit()
        gameOverTimer = 0f
        hasPlayedEnthPaade = false

        val finalScore = score.toInt()
        if (finalScore > highScore) {
            highScore = finalScore
            prefs.edit().putInt("high_score", highScore).apply()
        }
    }

    private fun restartGame() {
        score = 0f
        lastMilestoneScore = 0
        milestoneFlashTimer = 0f
        currentSpeed = baseSpeed
        obstacleSpawnTimer = 0f
        nextSpawnTime = 1.8f
        nightProgress = 0f
        gameOverTimer = 0f
        hasPlayedEnthPaade = false
        obstacles.clear()
        player?.reset()
        gameState = GameState.RUNNING
    }

    private fun drawGame(canvas: Canvas) {
        val currentBgColor = lerpColor(dayBgColor, nightBgColor, nightProgress)
        val currentFgColor = lerpColor(dayFgColor, nightFgColor, nightProgress)

        canvas.drawColor(currentBgColor)
        fgPaint.color = currentFgColor

        val sc = scenery ?: return
        val p = player ?: return

        sc.drawNightSky(canvas, fgPaint, nightProgress)
        sc.drawClouds(canvas, fgPaint)
        sc.drawGround(canvas, fgPaint)

        for (obs in obstacles) {
            obs.draw(canvas, fgPaint)
        }

        p.draw(canvas)
        drawHud(canvas, currentFgColor)
        drawCustomizeButton(canvas, currentFgColor)

        when (gameState) {
            GameState.IDLE -> drawStartPrompt(canvas, currentFgColor)
            GameState.GAME_OVER -> drawGameOver(canvas, currentFgColor)
            GameState.RUNNING -> {}
        }
    }

    private fun drawHud(canvas: Canvas, color: Int) {
        hudPaint.color = color
        hudPaint.textSize = (screenHeight * 0.055f).coerceAtLeast(24f)

        val scoreInt = score.toInt()
        val scoreStr = "%05d".format(scoreInt)
        val hiScoreStr = "HI %05d".format(highScore)

        val fullText = "$hiScoreStr  $scoreStr"
        val textX = screenWidth - screenHeight * 0.05f - hudPaint.measureText(fullText)
        val textY = (screenHeight * 0.12f).coerceAtLeast(36f)

        val shouldDrawScore = if (milestoneFlashTimer > 0f) {
            (milestoneFlashTimer * 4f).toInt() % 2 == 0
        } else {
            true
        }

        if (highScore > 0) {
            canvas.drawText(hiScoreStr, textX, textY, hudPaint)
        }
        if (shouldDrawScore) {
            val offset = if (highScore > 0) hudPaint.measureText("$hiScoreStr  ") else 0f
            canvas.drawText(scoreStr, textX + offset, textY, hudPaint)
        }
    }

    private fun drawCustomizeButton(canvas: Canvas, color: Int) {
        val btnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(customizeButtonRect, 12f, 12f, btnPaint)

        btnPaint.style = Paint.Style.FILL
        btnPaint.textSize = (screenHeight * 0.04f).coerceAtLeast(18f)
        btnPaint.typeface = Typeface.MONOSPACE
        btnPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(
            "⚙ CUSTOMIZE",
            customizeButtonRect.centerX(),
            customizeButtonRect.centerY() + btnPaint.textSize * 0.35f,
            btnPaint
        )
    }

    private fun drawStartPrompt(canvas: Canvas, color: Int) {
        overlayPaint.color = color
        overlayPaint.textSize = (screenHeight * 0.075f).coerceAtLeast(32f)
        canvas.drawText("TAP TO RUN", screenWidth / 2f, screenHeight * 0.42f, overlayPaint)

        overlayPaint.textSize = (screenHeight * 0.040f).coerceAtLeast(18f)
        canvas.drawText("Tap anywhere to jump over obstacles!", screenWidth / 2f, screenHeight * 0.52f, overlayPaint)

        creditPaint.color = color
        creditPaint.textSize = (screenHeight * 0.036f).coerceIn(16f, 26f)
        creditPaint.alpha = 210
        canvas.drawText("Developed by Thushar", screenWidth / 2f, screenHeight * 0.65f, creditPaint)
    }

    private fun drawGameOver(canvas: Canvas, color: Int) {
        val vpBmp = violetPersonBmp

        if (gameOverTimer >= 2.65f && vpBmp != null && !vpBmp.isRecycled) {
            // Slide up smoothly from below
            val slideProgress = ((gameOverTimer - 2.65f) / 0.45f).coerceIn(0f, 1f)
            val ease = kotlin.math.sin(slideProgress * Math.PI.toFloat() / 2f)

            // Dimensions:
            val personH = (screenHeight * 0.50f).coerceAtLeast(160f)
            val personW = personH * (vpBmp.width.toFloat() / vpBmp.height.toFloat().coerceAtLeast(1f))
            val personX = (screenWidth / 2f) - (personW / 2f)

            // Rest Y: head at ~screenHeight * 0.16f
            val restY = screenHeight * 0.16f
            val startY = screenHeight + 20f
            val currentY = startY - (startY - restY) * ease

            // Draw violet person
            val matrix = Matrix()
            val scaleX = personW / vpBmp.width.toFloat()
            val scaleY = personH / vpBmp.height.toFloat()
            matrix.postScale(scaleX, scaleY)
            matrix.postTranslate(personX, currentY)
            canvas.drawBitmap(vpBmp, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

            // Draw "CLICK TO TRY AGAIN" button below the image
            val btnW = (screenHeight * 0.64f).coerceAtLeast(240f)
            val btnH = (screenHeight * 0.105f).coerceAtLeast(42f)
            val btnCenterX = screenWidth / 2f
            val btnCenterY = (currentY + personH + (btnH * 0.58f)).coerceAtMost(screenHeight - btnH * 1.2f)

            tryAgainButtonRect.set(
                btnCenterX - btnW / 2f,
                btnCenterY - btnH / 2f,
                btnCenterX + btnW / 2f,
                btnCenterY + btnH / 2f
            )

            // Button background fill
            val btnFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = if (nightProgress > 0.5f) 0xFF2B2D30.toInt() else 0xFF202124.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(tryAgainButtonRect, 18f, 18f, btnFillPaint)

            // Button border stroke
            val btnStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = 0xFF4CAF50.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawRoundRect(tryAgainButtonRect, 18f, 18f, btnStrokePaint)

            // Button text
            val btnTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = 0xFFFFFFFF.toInt()
                typeface = Typeface.MONOSPACE
                isFakeBoldText = true
                textSize = (btnH * 0.40f).coerceAtLeast(17f)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "↻ CLICK TO TRY AGAIN",
                tryAgainButtonRect.centerX(),
                tryAgainButtonRect.centerY() + btnTextPaint.textSize * 0.35f,
                btnTextPaint
            )

            // "Developed by Thushar" text below the button
            creditPaint.color = color
            creditPaint.textSize = (screenHeight * 0.036f).coerceIn(16f, 26f)
            creditPaint.alpha = 220
            val creditY = (tryAgainButtonRect.bottom + (screenHeight * 0.062f)).coerceAtMost(screenHeight - 14f)
            canvas.drawText("Developed by Thushar", screenWidth / 2f, creditY, creditPaint)

            // Header text
            overlayPaint.color = color
            overlayPaint.textSize = (screenHeight * 0.065f).coerceAtLeast(26f)
            canvas.drawText("G A M E  O V E R", screenWidth / 2f, screenHeight * 0.12f, overlayPaint)
        } else {
            overlayPaint.color = color
            overlayPaint.textSize = (screenHeight * 0.085f).coerceAtLeast(36f)
            canvas.drawText("G A M E  O V E R", screenWidth / 2f, screenHeight * 0.38f, overlayPaint)

            val iconY = screenHeight * 0.50f
            val radius = (screenHeight * 0.042f).coerceAtLeast(18f)
            val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            val oval = RectF(screenWidth / 2f - radius, iconY - radius, screenWidth / 2f + radius, iconY + radius)
            canvas.drawArc(oval, 40f, 280f, false, iconPaint)
            iconPaint.style = Paint.Style.FILL
            canvas.drawCircle(screenWidth / 2f + radius * 0.8f, iconY - radius * 0.5f, 7f, iconPaint)

            overlayPaint.textSize = (screenHeight * 0.04f).coerceAtLeast(18f)
            canvas.drawText("TAP TO RESTART", screenWidth / 2f, screenHeight * 0.62f, overlayPaint)

            creditPaint.color = color
            creditPaint.textSize = (screenHeight * 0.036f).coerceIn(16f, 26f)
            creditPaint.alpha = 220
            canvas.drawText("Developed by Thushar", screenWidth / 2f, screenHeight * 0.74f, creditPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchDownY = event.y

                if (customizeButtonRect.contains(event.x, event.y)) {
                    onOpenCustomizer()
                    return true
                }

                synchronized(gameLock) {
                    when (gameState) {
                        GameState.IDLE -> {
                            gameState = GameState.RUNNING
                            soundManager.playStart()
                        }
                        GameState.RUNNING -> {
                            player?.jump(soundManager)
                        }
                        GameState.GAME_OVER -> {
                            restartGame()
                            soundManager.playStart()
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                synchronized(gameLock) {
                    if (gameState == GameState.RUNNING) {
                        if (event.y - touchDownY > screenHeight * 0.15f) {
                            player?.isDucking = true
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                synchronized(gameLock) {
                    player?.isDucking = false
                }
            }
        }
        return true
    }

    private fun lerpColor(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val a = (Color.alpha(c1) + (Color.alpha(c2) - Color.alpha(c1)) * r).toInt().coerceIn(0, 255)
        val red = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * r).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * r).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * r).toInt().coerceIn(0, 255)
        return Color.argb(a, red, g, b)
    }
}
