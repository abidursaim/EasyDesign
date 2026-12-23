<div align="center">

<img src="app/src/main/res/drawable/app_logo.png" alt="EasyDesign Logo" width="96" />

# EasyDesign

**Architectural 2D Floor-Plan, 3D Cutaway & Cost-Sheet Studio for Android**

[![License: MIT](https://img.shields.io/badge/License-MIT-CC573F.svg?style=for-the-badge)](LICENSE)
[![Version](https://img.shields.io/badge/Version-v1.8.0-1F2938.svg?style=for-the-badge)](CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-API%2024%2B-3E7D7B.svg?style=for-the-badge&logo=android&logoColor=white)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20%2B%20OpenGL%20ES%202.0-2B9BCF.svg?style=for-the-badge&logo=kotlin&logoColor=white)](app/build.gradle.kts)
[![APK Release](https://img.shields.io/badge/Workflow-Build%20%26%20Release%20APK-CC573F.svg?style=for-the-badge)](.github/workflows/build-apk.yml)

Design shops, rooms, houses, offices, and kitchens **privacy-first & offline** with crisp drafting accuracy, real-time 3D cutaway visualization, **Select 2+** multi-object spacing, **Export or Share** (PNG/PDF layout sheets with object clearances and optional itemized **Price Shortlist**), optional user-supplied **Gemini / Claude / OpenRouter / Custom AI** with a **Saved AIs switcher** and automatic overlap resolution, **AES-256-GCM v3** encrypted local backups (one-time passphrase reveal, authenticated restore, custom SAF auto-backup folder, and redesigned 3-tab Vault), `allowBackup="false"`, and industry-standard CAD export—**zero trackers, zero bundled APIs or credentials, 100% open source under the MIT License**.

</div>

---

## Screenshots (v1.4.0–v1.8.0)

| Projects Dashboard | 2D Floor Plan & Space Modes | 3D Cutaway & Clearances | Auto-Updates & Local Vault |
| :---: | :---: | :---: | :---: |
| ![Projects Dashboard](docs/screenshots/dashboard.jpg) | ![2D Workspace](docs/screenshots/editor_2d.jpg) | ![3D Cutaway](docs/screenshots/editor_3d.jpg) | ![About, Updates & Vault](docs/screenshots/vault_updates.jpg) |
| *Floating `Projects / AI / More` bar, system theme & quick guides* | *2D drafting with live clearance overlays & corner `+ Add` pill* | *Isometric 3D cutaway with roll-up shutter & live clearances* | *In-app APK auto-updater, 3-tab Backup & Restore, & Auto-Backup* |

---

## Navigation & User Flow

```text
[ 5-Page Welcome Setup ] ──▶ [ Projects Dashboard ] ──(Tap Project)──▶ [ 2D / 3D / Split Workspace ]
  (Privacy + Preferences)     • Floating Nav Bar (low-radius)           • Row 1: [Dashboard] [Room] [Unit] [Export/Share] [Menu]
                              • Optional AI Nudge (max 2x)              • Row 2: [   2D   |   3D   |   Split   ] (full-width)
                              • Full Delete + Starter Recovery          • Row 3: [Select 2+ | Overall | Off | Nearest | Endings | All]
                                                                        • Bottom-Right: Gesture-safe floating [+ Add] corner pill
```

---

## Key Capabilities

| Area | Highlights |
| :--- | :--- |
| **Isometric Logo & Cohesive Palette** | Small, centered isometric store cutaway adaptive launcher icon (`66dp` safe zone) paired with a full light & borderless dark palette derived directly from the logo (warm coral, sage teal, drafting arrow blue, glass ice, and deep navy ink). |
| **Privacy-First Posture** | `android:allowBackup="false"` with explicit exclusions in `backup_rules.xml` & `data_extraction_rules.xml`. Zero analytics, zero trackers, zero bundled keys, and strictly opt-in network calls. |
| **5-Page Welcome Setup** | Swipeable onboarding covering privacy guarantees, core features, live preference setup (**Unit**, **Currency + Auto-Detect**, **Theme**), **Auto-Backup**, and optional **AI** setup. |
| **Gesture-Safe Workspace & Mode Bar** | Slim top viewing bar, full-width non-sliding **`2D \| 3D \| Split`** bar, and a bottom-right floating **`+ Add`** pill opening a vertical preset popover so Android edge gestures never conflict with adding objects. |
| **Select 2+ & Vertical Labels** | Tap **`Select 2+`** to pick multiple objects and inspect exact spacing between them in 2D/3D with a live banner; tall vertical objects render rotated vertical labels in 2D and exports. |
| **Non-Movable 3D & Floating Delete** | 3D view supports orbit, zoom, pan, tap-select, and double-tap gap reveal with objects locked against accidental moves; the selected-item floating bar includes a direct **Delete** button. |
| **Export or Share (PNG/PDF + Price Shortlist)** | Export or share a high-res Photo (**PNG**) or **A4 PDF** of your layout with object spacing callouts, then choose whether to attach your auto-currency **Price Shortlist**. |
| **Streamlined Editor Menu** | Focused hamburger menu while editing—removes Navigation, Backup & Encryption, Space View/Mode toggles, Room Reset, and extra bottom buttons except **Quick Guides & Tips**. |
| **Realtime Floating AI Button** | Moveable, removable floating AI pill inside the working area showing live progress and elapsed seconds when an AI provider is added (restore anytime inside AI sheet). |
| **16 Door, Shutter & Gate Types** | Normal sideways In/Out doors, double swing, slider, double glass slider, roll-up shutter, perforated shutter, clear roll shutter, sectional overhead, collapsible grille, accordion gate, glass shop door, bi-fold, and open archway with distinct 2D/3D/CAD symbols. |
| **Double-Tap Gap Reveal** | **Double-tap any object** in 2D/3D to toggle spacing lines to other objects (even with the streamlined viewing modes). |
| **Redesigned 3-Tab Vault & Encryption v3** | Accessible **Backup / Restore / Auto** tabs (paste/copy code removed, `48dp` targets), **AES-256-GCM v3** encryption (`210,000` PBKDF2-HMAC-SHA256 iterations, 32-byte salt, AAD binding, strict **one-time passphrase reveal** on save, authenticated restore with cooldown, **Before Restore (Safety)** snapshot), custom SAF **Auto-Backup folder picker**, and built-in **GitHub Releases Auto-Updater**. |
| **CAD Software Export** | Export any project to **AutoCAD / LibreCAD 2D DXF (`AC1015`)**, **Wavefront 3D OBJ**, and **Vector SVG** with selectable physical scale (`in`, `cm`, `mm`, `m`). |
| **Shop Presets & Clean New Projects** | Built-in shop/studio presets (`Chair`, `Small Sitting Stool`, `Customer Bench`, `Computer / POS`, `Shelfed Almirah`, `Cashier Counter`, `Display Showcase`, etc.) and blank room-size fields when creating a project (validated `24–1200 in`). |

---

## AI Space Architect Providers (100% Optional)

| Provider | Default State | Notes |
| :--- | :--- | :--- |
| **Offline Mode** *(Default)* | **Active on First Launch** | Zero network calls, zero developer API keys, zero Firebase/cloud dependencies. |
| **OpenRouter Free** | User-configured key (`openrouter.ai/keys`) | Pre-configured for `openrouter/free` auto-router with **Sync Live List**, automatic reasoning-budget/error retries, unclosed `<think>` recovery, and efficient layout prompting. |
| **Groq / OpenAI / Together** | User-configured key | Pre-filled endpoints ready for your own API key. |
| **Ollama / LM Studio / Custom** | Optional local URL | Point to any OpenAI-compatible `/v1/chat/completions` URL (e.g., `http://10.0.2.2:11434/v1/chat/completions`). |

---

## Installable APK & Smooth In-Place Updates

Every push to `main`/`master`, tag push (`v*`), or manual dispatch runs [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) to:
1. Restore the **shared signing keystore** (`secrets.KEYSTORE_BASE64` when set, otherwise `debug.keystore.base64` committed to the repo) so every new build has the **exact same SHA-256 certificate** and installs smoothly **right over existing EasyDesign installs** without uninstalling or losing saved projects.
2. Execute the full JVM unit & Robolectric test suite (`./gradlew :app:testDebugUnitTest`).
3. Build and upload a single `EasyDesign-v<version>.apk` (or `-release.apk` when release secrets are configured) as a **GitHub Actions Artifact** and on **GitHub Releases** (along with `versionCode`, `versionName`, and the certificate SHA-256 fingerprint).
4. Inside EasyDesign (**About → App Updates**), builds from GitHub Actions automatically connect to the main source repository (`UPDATE_REPO`), verify HTTPS GitHub downloads + APK SHA-256 digests, and download & install updates cleanly in place.

---

## Project Architecture

```text
├── .github/workflows/
│   ├── build-apk.yml                  # Automated test + installable APK + GitHub Release upload
│   └── android-ci.yml                 # Pull request unit test + debug APK check
├── app/src/main/java/com/example/
│   ├── MainActivity.kt                # Edge-to-edge activity entry point
│   ├── data/
│   │   ├── AiClient.kt                # Offline-guarded OpenRouter & OpenAI-compatible HTTP client
│   │   ├── BackupCrypto.kt            # v3 AES-256-GCM + PBKDF2-HMAC-SHA256 (210k) + AAD encryption
│   │   ├── CadExporter.kt             # 2D DXF (AC1015), 3D OBJ & Vector SVG exporters
│   │   ├── PricedLayoutExporter.kt    # High-res PNG & A4 PDF 2D priced layout sheet exporter
│   │   └── LayoutStorage.kt           # Workspace v2 JSON persistence, SAF auto-backup & snapshot vault
│   ├── domain/
│   │   └── GeometryEngine.kt          # Boundary clamping, 3D clearances, pairwise & overall area math
│   ├── model/                         # LayoutModels, AiModels, CurrencyOption, UnitFormat
│   ├── ui/
│   │   ├── EasyDesignApp.kt           # App state coordinator, corner + Add pill & modal hosts
│   │   ├── welcome/                   # 5-page privacy-first WelcomeScreen onboarding
│   │   ├── dashboard/                 # DashboardScreen + low-radius floating nav bar + 2x AI nudge
│   │   ├── components/                # TopRightHamburgerDrawer & FloatingAiBubble (draggable realtime pill)
│   │   ├── canvas2d/                  # FloorPlan2DView (locked frame, 2-finger pinch zoom, double-tap)
│   │   ├── view3d/                    # Room3DView & RoomGLRenderer (OpenGL ES 2.0 + 3D clearances)
│   │   ├── panels/                    # Edit Sheet, Price Shortlist, 3-Tab Backup & Restore, Encrypt/Auth Dialogs, CAD, Guides
│   │   └── theme/                     # Logo-derived Material 3 Light/Dark studio palettes, typography & AppShapes
│   └── viewmodel/
│       └── EasyDesignViewModel.kt     # StateFlow state, Undo/Redo, async backup/restore & spatial actions
├── CHANGELOG.md                       # Versioned release notes
├── CONTRIBUTING.md                    # Open-source contribution & security guidelines
├── SECURITY.md                        # Security reporting & cryptography disclosure
├── CODE_OF_CONDUCT.md                 # Community standards
└── LICENSE                            # MIT License
```

---

## Build Locally from Source

### Prerequisites
- **JDK 21** and **Android SDK (API 36)**
- No `.env` file, Firebase project, or API keys are required to build or run.

### Commands
```bash
# Run core geometry, overall space area, unit/currency, CAD export, and AI config unit tests
./gradlew :app:testDebugUnitTest --tests "com.example.GeometryEngineTest"

# Build an installable debug APK
./gradlew assembleDebug
```

---

## License & Community

- **License:** Released under the **[MIT License](LICENSE)**.
- **Changelog:** See [CHANGELOG.md](CHANGELOG.md).
- **Contributing:** Read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
- **Security:** See [SECURITY.md](SECURITY.md).
