<div align="center">

# PlanCraft

**Architectural 2D Floor-Plan & Real-Time 3D Space Studio for Android**

[![License: MIT](https://img.shields.io/badge/License-MIT-E04F33.svg?style=for-the-badge)](LICENSE)
[![Version](https://img.shields.io/badge/Version-v1.2.0-111111.svg?style=for-the-badge)](CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84.svg?style=for-the-badge&logo=android&logoColor=white)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20%2B%20OpenGL%20ES%202.0-7F52FF.svg?style=for-the-badge&logo=kotlin&logoColor=white)](app/build.gradle.kts)
[![APK Release](https://img.shields.io/badge/Workflow-Build%20%26%20Release%20APK-E04F33.svg?style=for-the-badge)](.github/workflows/build-apk.yml)

Design shops, rooms, houses, offices, and kitchens with blueprint drafting accuracy, real-time 3D cutaway visualization, multi-select clearance measurements, built-in free AI layout planning, toggleable AES-256 encrypted backups, and industry-standard CAD export—**100% open source under the MIT License**.

</div>

---

## Navigation & User Flow

```text
[ Welcome Guide ] ──▶ [ Projects Dashboard ] ──(Tap Project)──▶ [ 2D / 3D / Split Workspace ]
   (First Launch)       • Translucent Floating Nav Bar            • Top-Right Hamburger Menu (≡)
                        • All / Category Filter & Search          • Contextual Object Inspector
                        • Full Delete + Starter Recovery          • Space View & Quick-Add Dock
```

---

## Key Capabilities

| Area | Highlights |
| :--- | :--- |
| **Welcome & Dashboard** | Architectural **Welcome Screen** on first launch; organize **Shop**, **Room**, **House**, **Office**, and **Kitchen** layouts with live mini-blueprint previews, unrestricted project deletion, and **Start with Starter Projects / Create New Project** recovery. |
| **Adaptive Navigation** | Google Photos–style **translucent floating pill bottom bar** (`Projects`, `AI`, `Vault`, `More`) on the Dashboard; automatically transitions into a clean **top-right Hamburger Menu (`≡`)** inside the 2D/3D Workspace. |
| **2D Precision Canvas** | Dot-matrix & blueprint crosshair grid, smart magnetic alignment snap guides, `1"` / `6"` snap toggle, Undo/Redo stack, Tidy-to-Grid, rotated boundary clamping, and interactive shutter/door handle resizing. |
| **3D OpenGL ES 2.0** | Live cutaway architectural scale model with floor-plane shadows, edge outlines, orbit/pinch/pan gestures, 4 camera presets (`Isometric`, `Top-Down`, `Eye-Level`, `Entrance`), and **long-press + haptic vibration 3D dragging**. |
| **Space View & Units** | Multi-select 1 or more objects in 2D or 3D to compute exact edge-to-edge & diagonal pairwise clearances, switching live between `ft/in`, `in`, `cm`, and `m`. |
| **AI Space Architect** | **Zero-key Built-in Free AI default** (works immediately when installing the APK) plus **OpenRouter Free** (`openrouter/free` + live model sync), **Groq**, **OpenAI**, **Together AI**, local **Ollama**, or any custom OpenAI-compatible URL with your own API key. |
| **Encrypted Vault** | Toggleable **AES-256-GCM + PBKDF2WithHmacSHA256** (`120,000` iterations) encryption with **4 backup methods**: Save File (SAF), Share File, Device Snapshot Vault, and Clipboard Copy/Paste. |
| **CAD Software Export** | Export any project to **AutoCAD / LibreCAD 2D DXF (`AC1015`)**, **Wavefront 3D OBJ**, and **Vector SVG** with selectable physical scale (`in`, `cm`, `mm`, `m`). |

---

## AI Space Architect Providers

| Provider | API Key Needed? | Notes |
| :--- | :--- | :--- |
| **Built-in Free AI** *(Default)* | **No** | Works out of the box in downloaded APKs via Firebase AI Logic + App Check (`gemini-4-hydrogen` with automatic `gemini-3.5-flash-lite` failover). |
| **OpenRouter Free** | Yes *(Free at openrouter.ai)* | Includes `openrouter/free` auto-router plus **Sync Live List** to pull active `:free` models. |
| **Groq / OpenAI / Together** | Yes | Pre-filled endpoints ready for your own API key. |
| **Ollama / LM Studio / Custom** | Optional | Point to any OpenAI-compatible `/v1/chat/completions` URL (e.g., `http://10.0.2.2:11434/v1/chat/completions`). |

---

## Installable APK & GitHub Releases

Every push to `main`/`master`, tag push (`v*`), or manual dispatch runs [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) to:
1. Execute JVM unit tests (`GeometryEngineTest`).
2. Build an **installable `.apk`** (signed automatically via `KEYSTORE_BASE64` release secrets when configured, or signed with a CI debug keystore otherwise).
3. Upload the `.apk` both as a **GitHub Actions Artifact** and onto **GitHub Releases**.

---

## Project Architecture

```text
├── .github/workflows/
│   ├── build-apk.yml                  # Automated test + installable APK + GitHub Release upload
│   └── android-ci.yml                 # Pull request & push unit test + debug APK check
├── app/src/main/java/com/example/
│   ├── MainActivity.kt                # Edge-to-edge activity & App Check entry point
│   ├── data/
│   │   ├── AiClient.kt                # Built-in Free AI + OpenRouter/Custom OpenAI-compatible client
│   │   ├── AppCheckInitializer.kt     # Debug/Release Firebase App Check configuration
│   │   ├── BackupCrypto.kt            # Toggleable AES-256-GCM + PBKDF2 backup encryption
│   │   ├── CadExporter.kt             # 2D DXF (AC1015), 3D OBJ & Vector SVG exporters
│   │   └── LayoutStorage.kt           # Workspace v2 JSON persistence & snapshot vault
│   ├── domain/
│   │   └── GeometryEngine.kt          # Boundary clamping, 3D clearances & pairwise Space View math
│   ├── model/                         # LayoutModels, AiModels, MeasurementUnit, UnitFormat
│   ├── ui/
│   │   ├── PlanCraftApp.kt            # App state coordinator & modal hosts
│   │   ├── welcome/                   # WelcomeScreen architectural onboarding
│   │   ├── dashboard/                 # DashboardScreen + translucent floating pill nav bar
│   │   ├── components/                # TopRightHamburgerDrawer (Editor navigation)
│   │   ├── canvas2d/                  # FloorPlan2DView drafting canvas
│   │   ├── view3d/                    # Room3DView & RoomGLRenderer (OpenGL ES 2.0)
│   │   ├── panels/                    # Inspector, Room Setup, Presets, AI, Vault, CAD, Changelog
│   │   └── theme/                     # Material 3 Light/Dark studio palettes & typography
│   └── viewmodel/
│       └── PlanCraftViewModel.kt      # StateFlow state, Undo/Redo, CRUD & async integrations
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
- *(Optional)* Copy `.env.example` to `.env` if setting a build-time `OPENROUTER_API_KEY`. Never commit `.env` or keystores.

### Commands
```bash
# Run core geometry, unit formatting, CAD export, and AI config/parser unit tests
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
