# Contributing to Lazzy Scroll

Thank you for your interest in improving **Lazzy Scroll**! Contributions, bug reports, gesture ideas, and device-compatibility feedback are all welcome.

## Ways to Contribute

- **Report a Bug:** Open an issue with your Android version, phone model, and steps to reproduce.
- **Suggest a Gesture or Action:** Share ideas for new hand poses or custom accessibility actions.
- **Improve Compatibility:** Help tune MediaPipe thresholds, swipe timings, or UI polish across devices.

## Development Setup

1. Fork and clone the repository:
   ```bash
   git clone https://github.com/priiyanshu07/lazzy-scroll.git
   cd lazzy-scroll
   ```
2. Open the project in Android Studio (or build via Gradle CLI with JDK 17 & Android SDK 36).
3. Run unit tests and build the debug APKs:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Pull Request Checklist

- Keep code formatted using standard Kotlin official style (`kotlin.code.style=official`).
- Add or update unit tests in `app/src/test/` for any changes to `HandGestureRecognizer` or settings logic.
- Verify `./gradlew testDebugUnitTest assembleDebug` passes cleanly before submitting your PR.
