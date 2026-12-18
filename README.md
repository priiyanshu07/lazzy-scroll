<p align="center">
  <img src="docs/logo.png" width="128" height="128" alt="Lazzy Scroll Logo" />
</p>

<h1 align="center">Lazzy Scroll</h1>

<p align="center">
  <strong>Touchless Instagram Reels, YouTube Shorts &amp; TikTok controller for Android using on-device hand gestures.</strong>
</p>

<p align="center">
  <a href="https://github.com/priiyanshu07/lazzy-scroll/releases/latest">
    <img src="https://img.shields.io/github/v/release/priiyanshu07/lazzy-scroll?style=flat-square&color=E1306C" alt="Latest Release" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/license-MIT-40C4FF?style=flat-square" alt="MIT License" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/On--Device-MediaPipe%20Hands-00C853?style=flat-square" alt="MediaPipe Hands" />
  <a href="https://github.com/priiyanshu07/lazzy-scroll/actions/workflows/android-ci.yml">
    <img src="https://github.com/priiyanshu07/lazzy-scroll/actions/workflows/android-ci.yml/badge.svg" alt="Android CI" />
  </a>
  <a href="https://github.com/priiyanshu07/lazzy-scroll/releases">
    <img src="https://img.shields.io/github/downloads/priiyanshu07/lazzy-scroll/total?style=flat-square&color=833AB4" alt="Downloads" />
  </a>
</p>

<h3 align="center">
  <a href="https://github.com/priiyanshu07/lazzy-scroll/releases/download/v1.0.0/lazzy-scroll-v1.0-arm64.apk">⬇️ Download Lazzy Scroll APK (64-bit Phones)</a>
</h3>

<p align="center">
  <sub>
    Older 32-bit phone? <a href="https://github.com/priiyanshu07/lazzy-scroll/releases/download/v1.0.0/lazzy-scroll-v1.0-armeabi-v7a.apk">Download armv7 APK</a> ·
    Want the full code? <a href="https://github.com/priiyanshu07/lazzy-scroll/releases/download/v1.0.0/lazzy-scroll-v1.0-source.zip">Download Source ZIP</a> ·
    <a href="https://github.com/priiyanshu07/lazzy-scroll/releases">All Releases</a>
  </sub>
</p>

> **100% Free, Open Source & Offline.** Lazzy Scroll runs MediaPipe hand landmark tracking completely on your phone. It does **not** request `INTERNET` permission, never records video, and never reads screen text.

---

<p align="center">
  <a href="#install">Install</a> ·
  <a href="#gesture-modes">Gesture Modes</a> ·
  <a href="#custom-gesture-mapping">Custom Mapping</a> ·
  <a href="#features">Features</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#build-it-yourself">Build It Yourself</a> ·
  <a href="#contributing">Contributing</a> ·
  <a href="#license">License</a>
</p>

---

## Install

1. Download **`lazzy-scroll-v1.0-arm64.apk`** from the [Latest Release](https://github.com/priiyanshu07/lazzy-scroll/releases/latest) *(fits 99% of modern Android 8.0+ phones)*.
2. Open the APK on your phone to install **Lazzy Scroll**.
3. Open **Lazzy Scroll** and complete the 3-step checklist:
   - Allow **Front Camera Access**
   - Allow **Status Notification** (Android 13+)
   - Tap **Enable** on **Accessibility Gesture Service** and switch on **Lazzy Scroll Hand Scroller**

> [!TIP]
> **Android 13+ "Restricted setting" dialog?**
> Because the APK is installed outside Google Play, Android protects Accessibility toggles by default:
> 1. Tap **OK** on the *Restricted setting* popup.
> 2. Inside Lazzy Scroll, tap **Open App Info** (or go to **Settings → Apps → Lazzy Scroll**).
> 3. Tap the **⋮** menu in the top-right corner → **Allow restricted settings**.
> 4. Return to **Settings → Accessibility → Downloaded apps → Lazzy Scroll Hand Scroller** and toggle it **ON**.

4. Tap **Start Hand Control**, try the built-in **Test Feed**, or tap **Open Instagram** and scroll Reels hands-free!

---

## Gesture Modes

Switch between three control modes anytime from the home screen:

| Mode | Best For | Default Gestures |
| :--- | :--- | :--- |
| **Air Wave** *(Default)* | Casual lounging or cooking | Wave hand **Up** → Next Reel · Wave **Down** → Prev Reel · **✌️ Peace** (0.6s) → Like · **✋ Palm** (0.9s) → Pause/Resume |
| **Finger Pose** | Phone propped on a desk/stand | **☝️ 1 Finger** → Next Reel · **✌️ 2 Fingers** → Prev Reel · **🤟 3 Fingers** → Like · **✋ Palm** (0.9s) → Pause/Resume |
| **Custom** | Full personalization | Map **any of 8 gestures** to **any of 10 actions** |

---

## Custom Gesture Mapping

In **Gesture Tuning → Control Mode → Custom**, you can bind each specific gesture to a specific feature:

- **Supported Gestures:**
  - `👋 Wave Up` · `👋 Wave Down` · `☝️ 1 Finger` · `✌️ 2 Fingers` · `🤟 3 Fingers` · `👍 Thumbs Up` · `✊ Closed Fist` · `✋ Open Palm`
- **Assignable Features:**
  - `Next Reel (Swipe Up)` · `Previous Reel (Swipe Down)` · `Double-Tap Like` · `Play / Pause Video`
  - `Volume Up` · `Volume Down` · `Mute / Unmute` · `Navigate Back`
  - `Pause / Resume Detection` · `Disabled`

---

## Features

- **App Filter:** Choose **Instagram Only**, **Reels, Shorts & TikTok**, or **Any App**.
- **Live 21-Point Hand Skeleton Visualizer:** Real-time landmark preview, FPS meter, and scroll counter inside the app.
- **Floating Status Pill:** Subtle non-touchable overlay (`Watching` / `Hand Ready` / `Paused` / `↑ Next Reel`) that never blocks taps.
- **Built-In Test Reels Playground:** Test swipes and double-tap likes immediately inside Lazzy Scroll before opening Instagram.
- **Tunable Controls:** Adjustable sensitivity (`20%–100%`), cooldown (`0.6s–2.5s`), direction invert, and optional haptic feedback.

---

## Privacy

- **Zero Network Traffic:** `AndroidManifest.xml` does **not** request `INTERNET`.
- **Zero Screen Scraping:** `accessibility_service_config.xml` sets `android:canRetrieveWindowContent="false"`. Lazzy Scroll only checks the active app package name and dispatches swipe/tap gestures.
- **Local Inference Only:** Hand landmarks are computed in RAM using the bundled `hand_landmarker.task` model and discarded frame-by-frame.

---

## Build It Yourself

Requires **JDK 17** and **Android SDK 36**.

```bash
git clone https://github.com/priiyanshu07/lazzy-scroll.git
cd lazzy-scroll
./gradlew testDebugUnitTest assembleDebug
```

Generated phone APKs:
- `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`
- `app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk`

---

## Contributing

Contributions are welcome! Check out [CONTRIBUTING.md](CONTRIBUTING.md) and our [Code of Conduct](CODE_OF_CONDUCT.md) before opening a pull request or issue.

If you like this project, consider giving it a **Star ⭐** on GitHub so more Android users can discover it!

---

## License

Released under the [MIT License](LICENSE).
