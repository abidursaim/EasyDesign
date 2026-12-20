# Contributing to EasyDesign

Thank you for helping improve **EasyDesign**! This project is open-source under the **[MIT License](LICENSE)** and welcomes bug fixes, architectural improvements, CAD exporter enhancements, and tests.

## 1. Security & Secrets Hygiene
- **Never commit** `.env`, `local.properties`, `*.jks`, `debug.keystore`, `google-services.json`, or user backups (`*.edbak`, `*.pcbak`).
- Never bundle or hardcode API keys, tokens, Firebase configs, or encryption passphrases inside source files.
- Keep `.env.example` free of real or placeholder API keys.

## 2. Versioning & Release Workflow
- Update `versionCode` and `versionName` in `app/build.gradle.kts` for every release.
- Document user-facing changes in `CHANGELOG.md`, update `README.md` when needed, and keep the in-app `ChangelogDialog` synced.
- Pushing to `main`, pushing a `v*` tag, or manually triggering **Build & Release Installable APK** (`.github/workflows/build-apk.yml`) automatically runs tests, builds an installable `.apk`, and publishes a GitHub Release.
  - Optional repository secrets for release-key signing: `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (otherwise CI signs a valid installable debug APK automatically).

## 3. Code & Architecture Standards
- Keep UI in Jetpack Compose using Material 3 color tokens and crisp `AppShapes` from `ui/theme/` (avoid hardcoding hex colors inside Composables).
- Keep reusable workspace overlays (like `TopRightHamburgerDrawer` and `FloatingAiBubble`) inside `ui/components/`.
- Preserve privacy-first defaults (`android:allowBackup="false"`, zero trackers, opt-in network calls only).
- Keep layout/clearance geometry pure inside `domain/GeometryEngine.kt` and export/crypto helpers in `data/` so JVM unit tests run fast without an emulator.
- Maintain `testTag` and accessibility `contentDescription` attributes on interactive controls.

## 4. Pre-Push Verification
```bash
./gradlew :app:testDebugUnitTest
./gradlew assembleDebug
```
