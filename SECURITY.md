# Security Policy

## Supported Versions

| Version | Supported |
|---|---|
| `1.0.x` | Yes |
| `< 1.0.0` | No |

## Security Architecture

- **Encrypted Credential Storage:** OAuth 2.0 tokens, scrobbler session keys, Discord webhook URLs, SMB passwords, and optional translation API keys are encrypted at rest using **Android Keystore AES-256-GCM** (`SecureCredentialStore`).
- **Transport Security:** All remote requests (YouTube extraction, LRCLIB lyrics, GitHub update checks, scrobbling, and Google OAuth 2.0 PKCE) use **HTTPS**.
- **Zero Telemetry:** Auralis collects no analytics, crash telemetry, or tracking identifiers.
- **Backup Isolation:** `BackupRestoreManager` exports only playlists, favorites, and listening history to user-chosen SAF JSON files and **never** exports OAuth tokens, SMB passwords, scrobbler keys, or API keys.

## Reporting a Vulnerability

Please report security vulnerabilities privately via **GitHub Security Advisories** (`Security -> Advisories -> Report a vulnerability` on the repository) rather than opening a public issue. Include steps to reproduce, affected version, and potential impact.
