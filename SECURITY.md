# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in **EasyDesign**, please report it responsibly by opening a private security advisory on GitHub or contacting the repository maintainers rather than disclosing exploit details publicly before a patch is released.

## Security & Secret Hygiene Rules

1. **Never commit sensitive credentials or keystores:**
   - `.env`, `local.properties`, `debug.keystore`, `*.jks`, and encrypted user backups (`*.edbak`, `*.pcbak`) are excluded via `.gitignore`.
2. **Backup Encryption:**
   - Optional workspace encryption uses **AES-256-GCM** with random 16-byte salts, random 12-byte IVs, and **PBKDF2WithHmacSHA256** (`120,000` iterations).
   - User-entered third-party API keys are stored locally in private Android `SharedPreferences` and are excluded from unencrypted backup exports.
3. **Supported Versions:**
   - Security fixes target the latest minor release (`1.3.x`).
