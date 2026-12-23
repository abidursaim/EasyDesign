# Changelog

All notable changes to **EasyDesign** are documented in this file.  
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.8.0] - 2026-12-23

### Added & Changed
- **Native Google Gemini & Anthropic Claude APIs:** Added direct REST support for **Google Gemini** (`x-goog-api-key` header, `gemini-2.5-flash` / `gemini-2.5-pro` / `gemini-2.0-flash`, thought-part filtering) and **Anthropic Claude** (`x-api-key` + `anthropic-version: 2023-06-01`, `claude-sonnet-4-20250514` / `claude-3-7-sonnet-20250219` / `claude-3-5-haiku-20241022`, thinking-block filtering) alongside OpenRouter, Groq, OpenAI, Together AI, and local servers.
- **Saved AIs Manager & Quick Switcher:** Save, nickname, test, edit, and delete multiple AI provider profiles privately on device (never exported in backups). Switch instantly between saved AIs from the **Architect** tab or pause into **Offline Mode** without deleting stored profiles or keys.
- **Layout-Aware AI Prompting & Multi-Turn Memory:** Forwarded recent non-error conversation turns plus structured room briefs containing exact wall coordinates, door swing `KEEP_CLEAR` rectangle, rotated effective footprints, existing item prices/colors, free space percentage, and explicit overlap/tight-gap warnings.
- **Automatic Overlap & Doorway Resolution (`AiLayoutOrganizer`):** Parsed AI layouts now preserve prices/colors on matching item names, support **`mode: "add"`** merging vs **`mode: "replace"`**, clamp to room bounds, relocate colliding floor items and doorway intrusions automatically, and show a live layout health badge (e.g., `0 overlaps · 58% free`) on each AI plan card.

---

## [1.7.0] - 2026-12-22

### Added & Changed
- **New Isometric Store Logo & Launcher Icon:** Replaced the app and launcher icons with a crisp isometric retail cutaway logo on pure white, sized cleanly inside the 66dp adaptive safe zone (and circular legacy mipmaps) so it stays centered and balanced across every Android system launcher.
- **Logo-Derived Color Palette (Light & Dark):** Rebuilt the Material 3 color system, 2D floor-plan overlays, Welcome illustration, and 3D OpenGL ES cutaway around colors sampled directly from the new logo—warm coral (`#CC573F` / `#F08A72`), sage teal (`#3E7D7B` / `#74A9A7`), drafting arrow blue (`#2B9BCF` / `#55BBE8`), glass ice (`#D3E2EA`), and deep interior ink navy (`#1F2938` / `#121922`) with borderless dark surfaces.
- **Redesigned Accessible Backup & Restore Menu:** Removed the clipboard Copy Code and Paste Code options and reorganized **Backup & Restore** into three clear tabs (**Backup**, **Restore**, **Auto**) with status badges, large touch-friendly action cards, and `48.dp` minimum targets throughout.
- **Hardened Backup Encryption v3 (`easydesign-backup-v3`):** Upgraded to **AES-256-GCM** with **210,000** PBKDF2-HMAC-SHA256 iterations, 32-byte random salts, AAD metadata binding, 8-character minimum passphrase validation with strength meter, a 19-character unambiguous generator, in-memory key/char zeroing, strict **one-time passphrase reveal** on every encrypted save, and backward compatibility with legacy v2/v1 backups.
- **Authenticated Restore & Automatic Safety Snapshot:** Restoring encrypted backups requires passphrase authentication with 5-attempt cooldown protection; plain backups require device lock verification (`KeyguardManager`) or explicit confirmation. EasyDesign automatically saves a local **Before Restore (Safety)** snapshot before applying any restore.
- **Custom Auto-Backup Folder (SAF):** Choose and manage a dedicated device folder via Android Storage Access Framework for automatic local backups alongside scheduled interval and retention controls.
- **Gesture-Safe Bottom-Right `+ Add` Pill:** Replaced the bottom horizontal scrolling objects dock with a floating corner `+ Add` pill opening a compact vertical preset popover so Android edge gesture navigation no longer conflicts with adding objects.
- **16 Door, Shutter & Gate Types:** Expanded architectural opening options (including perforated roll-up shutter, clear roll shutter, sectional overhead, collapsible grille, and accordion gate) with matching 2D/3D symbols.
- **Auto-Update from Main Source:** GitHub Actions builds now automatically embed the main repository (`UPDATE_REPO`) into `BuildConfig.DEFAULT_UPDATE_REPO` with auto-check enabled by default, plus `versionCode` tie-breaking, `/releases` fallback for pre-releases, HTTPS GitHub host allowlisting, APK ZIP header + SHA-256 verification, rate-limit messaging, reset-to-default source control, and automatic install resume after granting install permission.

---

## [1.6.0] - 2026-12-20

### Added & Changed
- **Maximized Viewport & Slim Toolbars:** Slimmed the top viewing bar and bottom quick-add objects bar, tightened 2D fit padding, and expanded the `2D | 3D | Split` switcher into a full-width non-sliding segmented row so all 3 view options remain visible at all times.
- **Export or Share (Layout + Spaces PNG/PDF + Optional Price Shortlist):** Renamed **Price Shortlist & 2D Estimate** to **Export or Share** in the Editor header, Hamburger Menu, and Dashboard. Users can export or share a high-resolution Photo (PNG) or A4 PDF of the 2D floor plan with spacing lines between objects and choose via confirmation prompt whether to attach the itemized **Price Shortlist** (`Include Price Shortlist` vs `Layout Only`).
- **Select 2+ Multi-Object Spacing:** Replaced the compact Space View label with **Select 2+** plus a live bottom banner (`select_multi_banner`) with `Clear` and `Done` actions to pick two or more objects in 2D/3D and view exact distances between them.
- **Non-Movable 3D View (`Room3DView`):** Disabled long-press object dragging in 3D view so objects stay locked while keeping 1-finger orbit, 2-finger pan/zoom, single-tap selection, and double-tap gap reveal.
- **Vertical Labels on Vertical Objects:** Automatically rotates labels `-90°` vertically on tall vertical objects (`height > width * 1.15`) in both the live 2D canvas (`FloorPlan2DView`) and exported PNG/PDF sheets (`PricedLayoutExporter`).
- **Floating Inspector Delete Button (`ContextualInspectorCard`):** Added a `Delete` icon button (`mini_delete_button`) directly in the selected object's floating bar alongside `Rotate`, `Tune`, and `Close`, while preserving `48.dp` M3 touch targets.
- **Tighter Editor Spacing & UI Polish:** Reduced vertical gaps between top header rows and bottom tray sections while preserving `48.dp` touch targets across chips, project menus, and color swatches, with a crisp `8.dp` preset card style.
- **More Shop & Studio Objects:** Added `Chair`, `Small Sitting Stool`, `Customer Bench`, `Computer / POS`, `Printer / Billing Stand`, `Shelfed Almirah`, `Cashier Counter`, and `Display Showcase` presets plus expanded quick-add dock buttons.
- **Blank Room Size on New Project:** Removed pre-filled default width/length values in `CreateProjectDialog` and validate inputs (`24–1200 in`) before enabling **Create & Open Studio**.
- **Light-Theme App Icon:** Updated the adaptive and legacy launcher icons to a clean light-theme architectural cutaway room design (`#F5F6F7`).
- **OpenRouter Auto-Model & Reasoning Fixes:** Increased token budgets (`1024` ping / `4096` layout with `reasoning.effort = "low"`), handles HTTP-200 embedded provider errors and unclosed `<think>` blocks, automatically retries once on reasoning-budget exhaustion (`6144` tokens), unsupported `reasoning` param (`400`), or transient auto-router errors (`429/502/503/504`), filters non-text/guard models from live sync, and instructs AI to generate efficient, non-overlapping wall-aligned layouts with `>=30in` walkways.

---

## [1.5.0] - 2026-12-19

### Added & Changed
- **Privacy-First Hardening:** Disabled OS cloud and device-transfer backups (`android:allowBackup="false"`, excluding `sharedpref`, `file`, and `database` in `backup_rules.xml` and `data_extraction_rules.xml`). Zero trackers, zero bundled keys, and strictly opt-in network calls.
- **5-Page Interactive Welcome Onboarding (`WelcomeScreen`):** Swipeable onboarding covering Privacy-First Hero, Core 2D/3D/CAD features, Live Preferences (Unit, Currency + Auto-Detect, Theme), Local Vault & Auto-Backup toggle, and Optional AI setup.
- **Unified Compact Swipeable Viewing Options Stack:** Moved **Space View** and **Overall** directly into the swipeable viewing options bar (`Space View | Overall | Off | Nearest | To Endings | All`).
- **Removed `To Others` Mode:** Removed `ClearanceMode.TO_OTHERS` from the viewing options stack and renderers while keeping double-tap gap reveal intact.
- **Compact Swipeable `2D | 3D | Split` + `Price Shortlist` Row:** Placed the compact swipeable view-mode stack and `Price Shortlist` button together in one row directly below the room measurement pill.
- **Streamlined Editor Menu:** While editing a project, removed Navigation, Backup & Encryption, Space View, Overall Space View, Space Viewing Mode, Room Reset (`Clear`/`Reset`), and bottom buttons except **Quick Guides & Tips**.
- **Moveable, Removable Realtime Floating AI Button (`FloatingAiBubble`):** When an AI provider is configured, displays a draggable floating pill in the bottom-right corner of the working area showing live stage status and elapsed time, with a remove (`×`) button and a toggle inside the AI sheet to restore it.
- **2x Optional AI Suggestion for Fresh Installs:** Displays a dismissible optional AI setup card on the Dashboard up to 2 times when no AI provider is configured (`ai_suggest_shown_count`).
- **Crisper Low-Radius Studio UI (`AppShapes`):** Reduced oversized pill (`50%`, `36.dp`) and card (`16.dp–20.dp`) corner radii to sharper architectural radii (`4.dp–12.dp`) across the app.

---

## [1.4.0] - 2026-12-19

### Added & Changed
- **System Theme Support (`ThemeMode`):** Defaults to **System** (`isSystemInDarkTheme()`) across Material 3 surfaces, 2D dot-matrix grid, and 3D OpenGL ES cutaway; added **System | Light | Dark** selector chips in Dashboard Options and Editor Menu.
- **Reliable Device Currency Auto-Detection (`CurrencyDetector`):** Detects currency automatically using zero-permission Network Country ISO, SIM Country ISO, and Android Configuration Locale fallback, with an **Auto-Detect** button inside **Price Shortlist**.
- **In-App Auto-Updater (`AppUpdater`):** Checks GitHub Releases (configurable `owner/repo` and auto-check toggle in **About -> App Updates**), streams `.apk` downloads with progress indicator, handles Android 8+ install-unknown-apps permission, and launches Android Package Installer via `FileProvider`.
- **Auto-Backup (Local Vault):** Added local snapshot auto-backup toggle, frequency selector (`Every change`, `5 min`, `15 min`, `1 hour`), retention limit (`5`, `10`, `20`), and `Run Now` inside **Backup & Vault** without overwriting manual snapshots.
- **Vault Moved to Three-Dot Options:** Simplified Dashboard floating bottom bar and surfaced **Backup & Vault** (with encryption & auto-backup status) at the top of the three-dot Options sheet.
- **Vertical Editor Header & Shrinking Viewport:** Stacked `2D | 3D | Split` directly under the room measurements pill; converted Editor body to a `Column` so the 2D/3D canvas shrinks cleanly when the bottom bar appears instead of being overlapped.
- **Space Viewing Modes & Double-Tap Reveal:** Added `Off`, `Nearest`, `To Others`, `To Endings`, and `All` clearance modes; double-tapping any object in 2D/3D toggles spaces from that object to all others; removed the Space View and Overall Space floating readout bars.
- **11 Customizable Door / Shop Opening Types:** Expanded `DoorSwingType` with normal sideways doors (In-L, In-R, Out-L, Out-R), double swing, sliding, double glass slider, roll-up shutter, glass shop door, folding/bi-fold, and open archway with distinct 2D/3D/CAD rendering.
- **AI Key Privacy UX & Low-Token Prompt:** Saving/testing an AI provider clears the pasted API key from the input box immediately and switches straight to the Prompt tab; replaced verbose system prompt with a compact, low-token EasyDesign-aware prompt instructing the model to ask brief clarifying questions.
- **Suggested Guides (`GuidesSheet`):** Added dismissible contextual guide banner on the Dashboard and a dedicated **Quick Guides & Tips** sheet in Dashboard and Editor menus.
- **Smooth In-Place APK Updates (CI Signing):** Updated `.github/workflows/build-apk.yml` and `android-ci.yml` to restore `debug.keystore.base64` when `KEYSTORE_BASE64` is absent (guaranteeing identical SHA-256 signing certs so updates install cleanly over existing installs), run full unit/Robolectric tests, and publish `EasyDesign-latest.apk` alongside versioned APKs with cert SHA-256 notes.
- **README Screenshots:** Added four v1.4.0 screenshots (`dashboard.jpg`, `editor_2d.jpg`, `editor_3d.jpg`, `vault_updates.jpg`) under `docs/screenshots/`.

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
