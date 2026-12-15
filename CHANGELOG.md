# Changelog

All notable changes to **PlanCraft** are documented in this file.  
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.2.0] - 2026-12-15

### Added
- **Open-Source MIT Release & GitHub Automation:**
  - Added `LICENSE` (MIT License), `SECURITY.md`, and `CODE_OF_CONDUCT.md`.
  - Added `.github/workflows/build-apk.yml` to run unit tests, generate an installable `.apk`, upload build artifacts, and publish directly to **GitHub Releases**.
  - Updated `.github/workflows/android-ci.yml` to provision an ephemeral CI debug keystore when needed.
- **Architectural Welcome Screen (`WelcomeScreen`):**
  - First-launch guide introducing 2D/3D drafting, Space View clearances, AI Architect, CAD export, and Encrypted Vault—re-accessible anytime from Dashboard or Editor menus.
- **Multi-Project Dashboard (`DashboardScreen`) & Adaptive Navigation:**
  - Google Photos–style **translucent floating pill bottom navigation bar** (`Projects`, `AI`, `Vault`, `Tools/More`) on the Dashboard that smoothly transitions into the **top-right Hamburger Menu (`≡`)** while working inside the 2D/3D Workspace.
  - Shop, Room, House, Office, and Kitchen project categories with live mini architectural blueprint previews, search, filter chips, rename, duplicate, and CAD export actions.
  - Removed the minimum-one-project lock so every project can be deleted cleanly, displaying **Start with Starter Projects** and **Create New Project** actions on empty workspaces.
- **AI Space Architect (`AiClient`, `AiAssistantSheet`):**
  - **Zero-Key Built-in Free AI Default** powered by Firebase AI Logic (`gemini-4-hydrogen` with automatic `gemini-3.5-flash-lite` failover) + App Check so downloaded APKs work immediately without user API key setup.
  - Full support for **OpenRouter Free** (`openrouter/free` + **Sync Live List** for active `:free` models) and **Custom Providers** (`Groq`, `OpenAI`, `Together AI`, `Ollama`, or custom `/v1/chat/completions` endpoint with your own API key), plus an interactive in-app **Setup Manual**.
- **Toggleable Encrypted Backup Center (`BackupCrypto`, `BackupCenterSheet`):**
  - Switch **AES-256-GCM + PBKDF2WithHmacSHA256** (`120,000` iterations) ON or OFF across **4 backup methods**: Device File Export (SAF), Share Sheet (`FileProvider`), Local Device Snapshot Vault, and Clipboard Copy/Paste.
- **CAD Software Export (`CadExporter`, `CadExportSheet`):**
  - Layered **2D DXF (`AC1015`)**, **3D OBJ**, and **Vector SVG** export with selectable physical scale units (`in`, `cm`, `mm`, `m`).

---

## [1.1.0] - 2026-12-15

### Added
- **Space View:** Multi-select one or more objects in 2D and 3D to measure pairwise edge-to-edge and diagonal clearances with live laser callouts.
- **Multi-Unit Switcher:** Dynamic unit conversion (`ft/in`, `in`, `cm`, `m`) across rulers, objects, clearance badges, and room setup controls.
- **3D Long-Press Relocation:** Long-press objects in 3D view with haptic vibration to drag them across the floor plane.
- **Interactive 2D Shutter Handles & Minimized Inspector:** Direct wall-edge shutter resizing and compact pill inspector while selecting/moving objects.

---

## [1.0.0] - 2026-12-14

### Added
- Initial architectural 2D floor plan and OpenGL ES 2.0 3D cutaway workspace with live clearance overlays, magnetic snap guides, `1"`/`6"` grid snap, Undo/Redo history, and custom presets.
