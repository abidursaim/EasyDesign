# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in **EasyDesign**, please report it responsibly by opening a private security advisory on GitHub or contacting the repository maintainers rather than disclosing exploit details publicly before a patch is released.

## Security & Secret Hygiene Rules

1. **Never commit sensitive credentials or keystores:**
   - `.env`, `local.properties`, `debug.keystore`, `*.jks`, and encrypted user backups (`*.edbak`, `*.pcbak`) are excluded via `.gitignore`.
2. **Privacy-First Local Storage & Backup Encryption:**
   - `android:allowBackup="false"` is enforced in `AndroidManifest.xml`, with explicit exclusions for `sharedpref`, `file`, and `database` in `backup_rules.xml` and `data_extraction_rules.xml`, so Android cloud backup and device transfers never extract user projects or keys.
   - Zero analytics, zero trackers, and strictly opt-in network calls (only user-configured AI providers or user-triggered GitHub update checks).
   - Optional workspace encryption (`easydesign-backup-v3`) uses **AES-256-GCM** with random 32-byte salts, random 12-byte IVs, AAD metadata binding, **PBKDF2WithHmacSHA256** (`210,000` iterations), in-memory key/char zeroing, strict one-time passphrase display on save, and authenticated restore with cooldown protection (while preserving read compatibility for legacy v1/v2 backups).
   - Restoring any backup automatically captures a local pre-restore safety snapshot before overwriting workspace state.
   - User-entered third-party API keys are stored locally in private Android `SharedPreferences` and are excluded from unencrypted backup exports.
3. **Supported Versions:**
   - Security fixes target the latest minor release (`1.7.x`).
