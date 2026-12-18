# Security & Privacy Policy

## On-Device Privacy Guarantee

**Lazzy Scroll** is designed to run 100% offline on your device:

- **Camera frames** are processed locally in memory via MediaPipe Hand Landmarker and are immediately discarded—no images or video are ever saved or transmitted.
- **Accessibility Service** (`android:canRetrieveWindowContent="false"`) does **not** read screen text, passwords, messages, or feed content. It only detects the foreground app package name and dispatches touchless swipe/tap gestures.
- **No Internet Permission:** The app does not declare `INTERNET` permission in `AndroidManifest.xml`.

## Supported Versions

| Version | Supported |
| ------- | --------- |
| v1.0.x  | Yes       |

## Reporting a Vulnerability

If you discover a security or privacy issue, please do **not** open a public issue with exploit details. Instead, open a private security advisory on GitHub (**Security → Advisories → Report a vulnerability**) or contact the maintainer (`@priiyanshu07`).
