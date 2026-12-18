# Lazzy Scroll

Touchless **Instagram Reels**, **YouTube Shorts**, and **TikTok** controller for Android powered by on-device **MediaPipe Hand Landmarker**, **CameraX**, and **Android Accessibility Service**.

## Features

- **100% On-Device Hand Tracking:** Front-camera frames are processed locally via MediaPipe (`hand_landmarker.task`)—no video or screen content leaves your device.
- **3 Control Modes:**
  - **Air Wave:** Wave/flick your hand **up** for Next Reel, **down** for Previous Reel, hold **✌️ Peace** to Double-Tap Like, and hold **✋ Open Palm** to Pause/Resume detection.
  - **Finger Pose:** Hold **☝️ 1 Finger** for Next Reel, **✌️ 2 Fingers** for Previous Reel, **🤟 3 Fingers** to Like, and **✋ Open Palm** to Pause/Resume.
  - **Custom Mode:** Map any specific gesture (`Wave Up`, `Wave Down`, `1 Finger`, `2 Fingers`, `3 Fingers`, `Thumbs Up`, `Closed Fist`, `Open Palm`) to any feature:
    - Next Reel (Swipe Up) / Previous Reel (Swipe Down)
    - Double-Tap Like / Play-Pause Video
    - Volume Up / Volume Down / Mute-Unmute
    - Navigate Back / Pause-Resume Detection / Disabled
- **App Filter:** Restrict gesture actions to **Instagram Only**, **Reels, Shorts & TikTok**, or **Any App**.
- **Live 21-Point Hand Skeleton Visualizer** + **Floating Status Pill** + **Built-in Test Reels Playground**.

## Download & Install APK

Download the prebuilt APK directly from:
- [`releases/lazzy-scroll-v1.0.apk`](releases/lazzy-scroll-v1.0.apk)

### First-Time Setup on Android
1. Install `lazzy-scroll-v1.0.apk` on your phone (Android 8.0+ / API 26+).
2. Open **Lazzy Scroll** and allow **Front Camera** and **Notifications**.
3. Tap **Enable** on **Accessibility Gesture Service** and enable **Lazzy Scroll Hand Scroller**.
   - **Android 13+ Sideload Tip:** If *Lazzy Scroll Hand Scroller* appears greyed out with *"Restricted setting"*, tap **Open App Info** inside Lazzy Scroll → tap the **⋮** menu (top-right) → **Allow restricted settings**, then return to Accessibility Settings.
4. Tap **Start Hand Control** and open Instagram Reels (or try the built-in **Test Feed**).

## Build from Source

```bash
./gradlew assembleDebug testDebugUnitTest
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
