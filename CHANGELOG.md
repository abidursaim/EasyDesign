# Changelog

All notable changes to **EasyDesign** are documented in this file.  
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.3.0] - 2026-12-17

### Added & Changed
- **Full Rebrand to EasyDesign:**
  - Unified app title, UI themes, storage/backup format headers (`easydesign-*` with seamless read fallback for older workspaces), CAD exports, AI prompts, GitHub Actions APK/Release workflows, and open-source documentation under **EasyDesign**.
- **100% Offline-First Start & Zero Bundled Credentials:**
  - Removed all developer API keys, `.env` secret injection, Firebase AI Logic, Firebase App Check, and `google-services.json`.
  - Users start completely offline with zero pre-created projects and zero required accounts, and can optionally add **OpenRouter** (`openrouter/free` + live `:free` model sync), **Groq**, **OpenAI**, **Together AI**, or local **Ollama / LM Studio** inside **AI Space Architect -> Add Provider**, or remove their key anytime.
- **Dedicated About EasyDesign Section:**
  - Added `AboutSheetContent` accessible from both the Dashboard and the Editor Hamburger Menu detailing version info, MIT open-source license, offline/zero-credential privacy guarantees, and quick links to AI Setup, Welcome Guide, and Changelog.
- **Double-Tap Object -> Maximized Edit Sheet (`2D` & `3D`):**
  - Double-tapping any object in 2D or 3D (or tapping Tune) opens a full-height Edit bottom sheet with Name, Unit Price, Finish Swatches, `W / D / H / Elev`, Rotate 90°, Copy, Delete, 4-way clearance chips, and a `1"` Nudge pad.
- **Top-of-Layout `Space View` & `Overall Space` Controls:**
  - Added prominent top header buttons for **Space View** (0 selected prompt, 1 selected = 4-way surrounding space, 2+ selected = pairwise spacing lines in 2D & 3D) and **Overall Space** (all-layout clearances + exact Room Area, Occupied Footprint, Free Floor Area & %, and Tightest Gap).
- **Locked 2D Layout Box with Pinch Zoom:**
  - Locked accidental 1-finger background panning on the 2D canvas while keeping 1-finger object/shutter dragging and smooth 2-finger pinch zoom (`Fit` resets framing).
- **Price Shortlist & 2D Priced Layout Exporter (`PNG` & `PDF`):**
  - Added item pricing, selectable currency (`USD`, `INR`, `EUR`, `GBP`, `BDT`, `JPY`, or custom symbol), grand total summary, and **Get 2D Layout with Full Price** export/share as high-resolution **PNG** or **A4 PDF**.

---

## [1.2.0] - 2026-12-15

### Added
- **Open-Source MIT Release & GitHub Automation:**
  - Added `LICENSE` (MIT License), `SECURITY.md`, and `CODE_OF_CONDUCT.md`.
  - Added `.github/workflows/build-apk.yml` to run unit tests, generate an installable `.apk`, upload build artifacts, and publish directly to **GitHub Releases**.
  - Updated `.github/workflows/android-ci.yml` to provision an ephemeral CI debug keystore when needed.
- **Architectural Welcome Screen (`WelcomeScreen`):**
  - First-launch guide introducing 2D/3D drafting, Space View clearances, Optional AI, CAD export, and Encrypted Vault—re-accessible anytime from Dashboard or Editor menus.
- **Multi-Project Dashboard (`DashboardScreen`) & Adaptive Navigation:**
  - Google Photos–style **translucent floating pill bottom navigation bar** (`Projects`, `AI`, `Vault`, `Tools/More`) on the Dashboard that smoothly transitions into the **top-right Hamburger Menu (`≡`)** while working inside the 2D/3D Workspace.
  - Shop, Room, House, Office, and Kitchen project categories with live mini architectural blueprint previews, search, filter chips, rename, duplicate, and CAD export actions.
  - Starts with an empty guided workspace so users create their first project cleanly.
- **AI Space Architect (`AiClient`, `AiAssistantSheet`):**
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
