# 🦖 Dino Runner 2D (Chrome Dino Game for Android)

A high-performance, 60 FPS 2D Chrome Dino style endless runner game built with Android Studio and Kotlin.

---

## 📱 Generated APK Location
Your compiled Android APK is ready to install:
- **Root APK file**: `C:\Users\Thushar\.gemini\antigravity\scratch\DinoRunner\DinoRunner.apk`
- **Gradle output**: `C:\Users\Thushar\.gemini\antigravity\scratch\DinoRunner\app\build\outputs\apk\debug\app-debug.apk`

---

## 🎨 How to Customize the Runner Image & Jump Sound

You have **two flexible ways** to add your custom runner image and jump sound:

### Method 1: Drop Files Directly into the Project (Compile into APK)
1. **Runner Character Image**:
   - Place your character/person image at:
     `app/src/main/res/drawable/custom_runner.png`
   - *Tip*: A transparent PNG with the person running or facing right works best.
2. **Jump Sound**:
   - Place your custom sound file (`.wav` or `.mp3`) at:
     `app/src/main/res/raw/jump_sound.wav` (or `.mp3`)
3. **Rebuild the APK**:
   - Double-click `build_apk.bat` in this folder, or open in Android Studio and click **Build > Build APK(s)**.

---

### Method 2: Change In-App Directly from Your Phone!
We built an **in-game customizer**:
1. Open the game on your Android device.
2. Tap the **`⚙ CUSTOMIZE`** button in the top-left corner.
3. Choose:
   - **🖼 Choose Runner Image**: Pick any photo directly from your device gallery!
   - **🔊 Choose Jump Sound**: Pick any audio or music file directly from your device storage!
   - **🔄 Reset to Default Assets**: Revert back anytime.

---

## 🎮 Game Features
- **60 FPS SurfaceView Game Loop**: Ultra-smooth physics and zero lag.
- **Classic Chrome Dino Dynamics**:
  - Small & Large Cacti obstacles in single, double, and triple variations.
  - Flying Pterodactyl birds (at low, mid, and high flight levels after 350 points).
  - Infinite procedural ground scrolling with rocks and dirt specks.
  - Parallax clouds drifting in the background.
  - Authentic Day/Night cycle every 700 points with stars and moon.
  - Score milestone chime & score flashing every 100 points.
  - High score saved automatically in persistent storage.
  - Low-latency sound engine using Android `SoundPool` with haptic vibration.
