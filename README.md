<div align="center">

# EasyDesign

**Architectural 2D Floor-Plan, 3D Cutaway & Cost-Sheet Studio for Android**

[![License: MIT](https://img.shields.io/badge/License-MIT-E04F33.svg?style=for-the-badge)](LICENSE)
[![Version](https://img.shields.io/badge/Version-v1.3.0-111111.svg?style=for-the-badge)](CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84.svg?style=for-the-badge&logo=android&logoColor=white)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20%2B%20OpenGL%20ES%202.0-7F52FF.svg?style=for-the-badge&logo=kotlin&logoColor=white)](app/build.gradle.kts)
[![APK Release](https://img.shields.io/badge/Workflow-Build%20%26%20Release%20APK-E04F33.svg?style=for-the-badge)](.github/workflows/build-apk.yml)

Design shops, rooms, houses, offices, and kitchens **100% offline** with blueprint drafting accuracy, real-time 3D cutaway visualization, top-of-layout **Space View** & **Overall Space** clearance overlays, itemized **Price Shortlist** cost sheets exported as **PNG & PDF**, optional user-supplied **OpenRouter / Custom AI**, toggleable AES-256 encrypted backups, and industry-standard CAD export—**zero bundled APIs or credentials, 100% open source under the MIT License**.

</div>

---

## Navigation & User Flow

```text
[ Welcome Guide ] ──▶ [ Projects Dashboard ] ──(Tap Project)──▶ [ 2D / 3D / Split Workspace ]
   (First Launch)       • Translucent Floating Nav Bar            • Top Header: Space View | Overall Space | Price Shortlist
                        • All / Category Filter & Search          • Top-Right Hamburger Menu (≡)
                        • Full Delete + Starter Recovery          • Double-Tap Object (2D/3D) ──▶ Maximized Edit Sheet
```

---

## Key Capabilities

| Area | Highlights |
| :--- | :--- |
| **Welcome & Dashboard** | Architectural **Welcome Screen** on first launch; organize **Shop**, **Room**, **House**, **Office**, and **Kitchen** layouts with live mini-blueprint previews, total project cost badges, unrestricted deletion, and **Start with Starter Projects / Create New Project** recovery. |
| **Adaptive Navigation** | Google Photos–style **translucent floating pill bottom bar** (`Projects`, `AI`, `Vault`, `More`) on the Dashboard; automatically transitions into a clean **top-right Hamburger Menu (`≡`)** inside the 2D/3D Workspace. |
| **Locked 2D Precision Canvas** | Layout frame stays anchored (no accidental 1-finger panning) while supporting **2-finger pinch zoom** and `Fit` reset, dot-matrix & crosshair grid, magnetic snap guides, `1"` / `6"` snap toggle, Undo/Redo stack, and shutter handle resizing. |
| **3D OpenGL ES 2.0** | Live cutaway architectural scale model with floor-plane shadows, edge outlines, orbit/pinch/pan gestures, 4 camera presets (`Isometric`, `Top-Down`, `Eye-Level`, `Entrance`), and **long-press + haptic vibration 3D dragging**. |
| **Double-Tap Maximized Edit** | Single tap shows a compact inspector pill; **double-tapping any object in 2D or 3D** (or tapping Tune) opens a full-height Edit Sheet with Name, Unit Price, Finish Swatches, `W / D / H / Elev`, Rotate 90°, Copy, Delete, clearances, and `1"` Nudge pad. |
| **Dual Space Controls** | Top-of-layout buttons for **Space View** (0 selected prompt, 1 selected = 4-way surrounding space, 2+ selected = pairwise object-to-object gaps in 2D & 3D) and **Overall Space** (entire layout clearances + Room Area, Occupied Area, Free Area & %, and Tightest Gap). |
| **Price Shortlist & 2D Priced Sheet** | Select currency (`USD $`, `INR ₹`, `EUR €`, `GBP £`, `BDT ৳`, `JPY ¥`, or custom symbol), edit item unit prices inline, track grand totals, and export/share a **2D Layout with Full Price** as high-res **PNG** or **A4 PDF**. |
| **Optional AI Architect** | Starts **100% Offline** with no bundled keys. Optionally add **OpenRouter Free** (`openrouter/free` + live `:free` model sync), **Groq**, **OpenAI**, **Together AI**, local **Ollama**, or any custom OpenAI-compatible URL with your own key. |
| **Encrypted Vault** | Toggleable **AES-256-GCM + PBKDF2WithHmacSHA256** (`120,000` iterations) encryption with **4 backup methods**: Save File (SAF), Share File, Device Snapshot Vault, and Clipboard Copy/Paste. |
| **CAD Software Export** | Export any project to **AutoCAD / LibreCAD 2D DXF (`AC1015`)**, **Wavefront 3D OBJ**, and **Vector SVG** with selectable physical scale (`in`, `cm`, `mm`, `m`). |
| **About & Privacy** | Dedicated **About EasyDesign** sheet in Dashboard & Editor Menu detailing MIT license, offline privacy, and AI setup. |

---

## AI Space Architect Providers (100% Optional)

| Provider | Default State | Notes |
| :--- | :--- | :--- |
| **Offline Mode** *(Default)* | **Active on First Launch** | Zero network calls, zero developer API keys, zero Firebase/cloud dependencies. |
| **OpenRouter Free** | User-configured key (`openrouter.ai/keys`) | Pre-configured for `openrouter/free` auto-router plus **Sync Live List** to pull active `:free` models. |
| **Groq / OpenAI / Together** | User-configured key | Pre-filled endpoints ready for your own API key. |
| **Ollama / LM Studio / Custom** | Optional local URL | Point to any OpenAI-compatible `/v1/chat/completions` URL (e.g., `http://10.0.2.2:11434/v1/chat/completions`). |

---

## Installable APK & GitHub Releases

Every push to `main`/`master`, tag push (`v*`), or manual dispatch runs [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) to:
1. Execute JVM unit tests (`GeometryEngineTest`).
2. Build an **installable `.apk`** (signed automatically via `KEYSTORE_BASE64` release secrets when configured, or signed with a CI debug keystore otherwise).
3. Upload `EasyDesign-v<version>.apk` both as a **GitHub Actions Artifact** and onto **GitHub Releases**.

---

## Project Architecture

```text
├── .github/workflows/
│   ├── build-apk.yml                  # Automated test + installable APK + GitHub Release upload
│   └── android-ci.yml                 # Pull request & push unit test + debug APK check
├── app/src/main/java/com/example/
│   ├── MainActivity.kt                # Edge-to-edge activity entry point
│   ├── data/
│   │   ├── AiClient.kt                # Offline-guarded OpenRouter & OpenAI-compatible HTTP client
│   │   ├── BackupCrypto.kt            # Toggleable AES-256-GCM + PBKDF2 backup encryption
│   │   ├── CadExporter.kt             # 2D DXF (AC1015), 3D OBJ & Vector SVG exporters
│   │   ├── PricedLayoutExporter.kt    # High-res PNG & A4 PDF 2D priced layout sheet exporter
│   │   └── LayoutStorage.kt           # Workspace v2 JSON persistence & snapshot vault
│   ├── domain/
│   │   └── GeometryEngine.kt          # Boundary clamping, 3D clearances, pairwise & overall area math
│   ├── model/                         # LayoutModels, AiModels, CurrencyOption, UnitFormat
│   ├── ui/
│   │   ├── EasyDesignApp.kt           # App state coordinator & modal hosts
│   │   ├── welcome/                   # WelcomeScreen architectural onboarding
│   │   ├── dashboard/                 # DashboardScreen + translucent floating pill nav bar
│   │   ├── components/                # TopRightHamburgerDrawer (Editor navigation)
│   │   ├── canvas2d/                  # FloorPlan2DView (locked frame, 2-finger pinch zoom, double-tap)
│   │   ├── view3d/                    # Room3DView & RoomGLRenderer (OpenGL ES 2.0 + 3D clearances)
│   │   ├── panels/                    # Maximized Edit Sheet, Price Shortlist, Room Setup, AI, Vault, CAD
│   │   └── theme/                     # Material 3 Light/Dark studio palettes & typography
│   └── viewmodel/
│       └── EasyDesignViewModel.kt     # StateFlow state, Undo/Redo, spatial & pricing actions
├── CHANGELOG.md                       # Versioned release notes
├── CONTRIBUTING.md                    # Open-source contribution & security guidelines
├── SECURITY.md                        # Security reporting & cryptography disclosure
├── CODE_OF_CONDUCT.md                 # Community standards
└── LICENSE                            # MIT License
```

---

## Build Locally from Source

### Prerequisites
- **JDK 17** and **Android SDK (API 36)**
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
