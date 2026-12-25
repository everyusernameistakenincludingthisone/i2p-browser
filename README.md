# i2p Browser

A hardened, everyday consumer Android browser built exclusively to surf `.i2p` sites—delivering full modern browser comfort on top of a **Cyberpunk Edgerunner AMOLED black** interface while connecting safely to an **external I2P router** (never bundled inside the app).

---

## Key Highlights

- **Strict `.i2p`-Only Fail-Closed Isolation** — Allows only `.i2p` / `.b32.i2p` addresses (plus optional user-allowed local router console ports). Blocks clearnet domains, direct IPs, userinfo `@` spoofing, backslash host confusion, and unsafe URL schemes. Never falls back to normal internet if the router goes offline.
- **External I2P Router Only** — Auto-detects standard loopback ports for `i2pd`, `Java I2P / I2P+`, and `I2pk` (`127.0.0.1:4444` HTTP, `4447` SOCKS5, `7657` / `7070` consoles), with a plain-English **Connection Helper**.
- **Complete Everyday Browser Features** — Smart `.i2p` address/search bar, tabs, Private tabs, color-coded Tab Groups, pinned & reopened tabs, Bookmarks with Folders & Speed Dial, Reading List, Offline Saved Pages, toggleable History, full I2P Download Manager (pause/resume/cancel/retry), built-in PDF/image/text/offline-HTML Viewer, Reader Mode, Force Dark, Page Zoom (`75%–200%`), Find in Page, Desktop Site toggle, Local Addressbook & jump-link confirmation, and per-site Privacy Shields.
- **Maximum Defense-in-Depth Hardening** — Loopback-only OkHttp DNS (`UnknownHostException` on clearnet), `androidx.webkit.ProxyController` enforcement with zero bypass rules, WebRTC blocking, normalized headers (`DNT: 1`, `Sec-GPC: 1`), canvas/WebGL/navigator anti-fingerprinting, tracker & third-party blocking presets (`Standard`, `Safer`, `Strictest`), Android Keystore AES-256-GCM vault, PBKDF2-HMAC-SHA256 PIN hashing (120,000 iterations) with progressive lockout, optional Biometric + PIN App Lock & Per-Profile Lock, optional `FLAG_SECURE` screenshot blocking, cloud backup disabled, one-tap **Burn Session**, and an **App-Wide Emergency Kill Switch** (in-app panic button + persistent foreground notification + Quick Settings Tile).
- **Cyberpunk Edgerunner AMOLED UI** — Pure `#000000` black canvas with Material 3 Expressive components, local `Chakra Petch` / `Space Grotesk` / `JetBrains Mono` typography, and 6 selectable accent colors (`Cyan`, `Red`, `Yellow`, `Pink`, `Green`, `Purple`).
- **Portability, QR & Tools** — Offline ZXing QR generation & CameraX QR scanning, SAF import/export (JSON backups, Netscape Bookmark HTML, I2P `hosts.txt`), Battery Saver power modes (`Fast`, `Balanced`, `Battery Saver`), quick Portrait/Landscape orientation toggle, 2 Android Quick Settings Tiles, and in-Settings **Share APK / Save APK** tools.

---

## Architecture & Technical Decisions

| Layer | Choice | Why Chosen Over Alternatives |
| --- | --- | --- |
| **Network Isolation** | `I2pUrlPolicy` + `WebProxyEnforcer` + `RouterConnector` | Enforces fail-closed isolation across **both** WebView and OkHttp downloads. Blocks clearnet DNS lookups directly in the app process (`LOOPBACK_ONLY_DNS`). |
| **Router Strategy** | External loopback proxy only (`127.0.0.1:4444`) | Embedding an I2P router bloats APK size, drains battery, complicates updates, and duplicates existing trusted routers (`i2pd`, `I2P Java`, `I2pk`). |
| **Local Storage** | Room (structured data) + DataStore (prefs) + Android Keystore | Strictly local—zero cloud sync, zero clearnet telemetry, `allowBackup="false"`, and zero plaintext PINs. |
| **QR & Scanning** | Pure ZXing core + CameraX | Works 100% offline with zero Google Play Services model downloads or network calls. |
| **PDF Viewer** | Android `PdfRenderer` | Renders PDFs privately inside the app without firing external `Intent` leaks to clearnet-enabled viewers. |
| **Authentication** | PBKDF2-HMAC-SHA256 + `androidx.biometric` | NIST-aligned salted key derivation with constant-time comparison and exponential lockout cooldowns. |
| **Fonts & Assets** | Bundled static `.ttf` fonts + adaptive cyan icon | Eliminates runtime Google Fonts network calls that would violate `.i2p`-only isolation. |
| **ABI Target** | `arm64-v8a` for production releases | Delivers smaller, faster ARMv8+ release APKs with modern instruction performance. |

---

## Protocol & Specification Compliance

1. I2P Client HTTP/HTTPS Proxy Specification (`127.0.0.1:4444`)
2. RFC 1928 / I2P SOCKS5 Proxy Probe (`127.0.0.1:4447`)
3. I2P Naming & Base32 (`.b32.i2p`) & Addresshelper Jump Links / `hosts.txt`
4. RFC 3986 URI Syntax & Strict Host Isolation
5. RFC 9110 / RFC 9112 HTTP Semantics
6. HTML5 / CSS3 / ECMAScript / Content Security Policy Level 3
7. W3C Global Privacy Control (`Sec-GPC: 1`) & DNT (`DNT: 1`)
8. Android Keystore AES-256-GCM & PBKDF2-HMAC-SHA256 (NIST SP 800-132)
9. ISO/IEC 18004 QR Code
10. Netscape Bookmark HTML v1 & JSON Backup Portability
11. PDF 1.7 (`PdfRenderer`)
12. Android `TileService` & Foreground Service (`specialUse`)
13. Material Design 3 & WCAG 2.2 AA touch/contrast standards

---

## Testing & Verification

Run local JVM unit and Robolectric tests:
```bash
./gradlew :app:testDebugUnitTest
```

Tests verify:
- Strict `.i2p` / `.b32.i2p` allowlisting and blocking of clearnet domains, direct IPs, userinfo `@` spoofing, backslash host confusion, and unsafe schemes.
- Router console opt-in loopback rules and jump-link parsing.
- Offline JSON / Netscape HTML / `hosts.txt` import/export round-trips rejecting non-`.i2p` entries.
- Progressive PIN lockout timing.
- App context resources and branding.

---

## Automated Releases & Persistent APK Signing

The GitHub Actions workflow `.github/workflows/android-release.yml` builds, tests, signs, and publishes ARMv8+ release APKs on version tags (`v*`) using:
- `KEYSTORE_BASE64` — Persistent signing keystore encoded in Base64 (ensures seamless in-place updates without uninstalling).
- `STORE_PASSWORD` — Keystore password.
- `KEY_ALIAS` — Signing key alias (`upload`).
- `KEY_PASSWORD` — Private key password.

Progressive semantic versioning is tracked via `versionName` (e.g., `1.0.0`, `1.0.1`, `1.1.0`) and monotonically increasing `versionCode` in `app/build.gradle.kts`.
