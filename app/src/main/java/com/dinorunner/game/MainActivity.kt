package com.dinorunner.game

import android.app.AlertDialog
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var soundManager: SoundManager
    private lateinit var assetManager: CustomAssetManager
    private lateinit var gameView: GameView

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val success = assetManager.saveCustomImage(uri)
            if (success) {
                gameView.reloadRunnerBitmap()
                Toast.makeText(this, "Custom runner character image updated!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Failed to load selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pickAudioLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val success = assetManager.saveCustomAudio(uri)
            if (success) {
                soundManager.loadSounds()
                soundManager.playJump()
                Toast.makeText(this, "Custom jump sound updated!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Failed to load selected audio", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            // Keep screen on
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            // Punch-hole display cutout support for Poco M6 Pro and modern phones
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        } catch (_: Throwable) {}

        applyFullscreen()

        soundManager = SoundManager(this)
        assetManager = CustomAssetManager(this)

        gameView = GameView(
            context = this,
            soundManager = soundManager,
            assetManager = assetManager,
            onOpenCustomizer = { showCustomizerDialog() }
        )

        setContentView(gameView)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyFullscreen()
        }
    }

    private fun showCustomizerDialog() {
        val options = arrayOf(
            "🖼 Choose Runner Image (Gallery/Photos)",
            "🔊 Choose Jump Sound (Audio/Music)",
            "🔄 Reset to Default Assets"
        )

        AlertDialog.Builder(this)
            .setTitle("Customize Dino Game")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> pickImageLauncher.launch("image/*")
                    1 -> pickAudioLauncher.launch("audio/*")
                    2 -> {
                        assetManager.resetToDefaults()
                        gameView.reloadRunnerBitmap()
                        soundManager.loadSounds()
                        Toast.makeText(this, "Reset to default runner & sound", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun applyFullscreen() {
        try {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        } catch (t: Throwable) {
            Log.e("MainActivity", "Failed to apply fullscreen", t)
        }
    }

    override fun onResume() {
        super.onResume()
        applyFullscreen()
        if (::gameView.isInitialized) {
            gameView.resumeGame()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::gameView.isInitialized) {
            gameView.pauseGame()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        soundManager.release()
    }
}
