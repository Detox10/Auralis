# Auralis Source and License Register

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for master implementation status and backlog.

## Third-Party Components & License Register

| Library / Service | Version | License | Source / Upstream | Purpose |
|---|---|---|---|---|
| **AndroidX Media3** | `1.4.1` | Apache 2.0 | Google / AndroidX | Core audio player, session, caching |
| **NewPipeExtractor** | `v0.26.5` | GNU GPLv3 | [TeamNewPipe](https://github.com/TeamNewPipe/NewPipeExtractor) | Remote YouTube stream metadata extraction |
| **LRCLIB** | REST API | MIT (API client) / Open Data | [LRCLIB](https://lrclib.net) | Synchronized lyrics provider |
| **Room / SQLite** | `2.6.1` | Apache 2.0 | Google / AndroidX | Structured relational persistence |
| **DataStore** | `1.2.1` | Apache 2.0 | Google / AndroidX | Key-value settings storage |
| **Coil** | `2.6.0` | Apache 2.0 | Coil-kt | Asynchronous image loading |
| **Jetpack Compose** | BOM `2024.06.00` | Apache 2.0 | Google / AndroidX | Declarative UI toolkit |
| **AndroidX Palette** | `1.0.0` | Apache 2.0 | Google / AndroidX | Dynamic album art color extraction |
| **AppAuth for Android** | `0.11.1` | Apache 2.0 | OpenID Foundation | OAuth 2.0 PKCE authentication |
| **SMBJ** | `0.13.0` | Apache 2.0 | Jeroen van Erp / hierynomus | Read-only SMB2/3 LAN music source |

---

## Inspiration Reference Register

### BitChord
- Reference repository: `https://github.com/kushagrasinghx/BitChord`
- Role: Functional inspiration and UI feature categories only.
- Strict Constraint: No code, branding, logos, or assets have been cloned or copied. All Auralis application code and package structures are original.

---

## Unresolved Legal & Distribution Release Checks (AUR-010 / AUR-012)

1. **GPLv3 Compliance:**
   - NewPipeExtractor is licensed under GNU GPLv3. Incorporating it as a compiled dependency carries license obligations for derivative works if distributed.
   - The application must display appropriate license notices and provide source availability per GPLv3 requirements.
2. **Provider Terms of Service:**
   - Remote YouTube stream extraction via NewPipe operates without official API keys.
   - The app must maintain clear disclaimers that remote extraction is an optional, pluggable source subject to upstream service availability and platform policy.
   - Downloading raw temporary YouTube stream URLs to persistent disk is prohibited in the core architecture (ADR-0010).

---

## Open Source Licenses Screen (AUR-010)
An in-app "About & Open Source" screen must be implemented in sprint AUR-010 to render third-party license texts and attributions directly in the application settings.
