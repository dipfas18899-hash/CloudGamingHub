<div align="center">
  <img src="docs/screenshots/playstore-icon-1024.png" alt="Cloud Gaming Hub Icon" width="128" />
  <h1>Cloud Gaming Hub</h1>
  <p><strong>Native Android 16:10 Landscape Tablet & Controller-First Cloud Gaming Launcher</strong></p>
  <p>Built with Kotlin, Jetpack Compose, Material 3 Expressive, AGSL Liquid Glass Shaders, Room, DataStore, Coil 3, and Coroutines/Flow.</p>
  <p>
    <a href="https://github.com/dipfas18899-hash/CloudGamingHub/releases/latest"><strong>Download Latest APK</strong></a>
    •
    <a href="#features">Features</a>
    •
    <a href="#cosmic-byte-x-input-controls">Controls</a>
    •
    <a href="#screenshots">Screenshots</a>
  </p>
</div>

---

## Screenshots

| Home Screen | Unified Library |
| :---: | :---: |
| ![Home Screen](docs/screenshots/01-home-screen.png) | ![Library Screen](docs/screenshots/02-library-screen.png) |

| Full-Screen Cloud Stream | Slide-In Quick Overlay (Hub) |
| :---: | :---: |
| ![In-Game Stream](docs/screenshots/03-ingame-stream.png) | ![Quick Overlay Hub](docs/screenshots/04-quick-overlay-hub.png) |

| Slide-In Quick Overlay (In-Game) | Controller & Haptics Studio |
| :---: | :---: |
| ![Quick Overlay In-Game](docs/screenshots/05-quick-overlay-ingame.png) | ![Controller & Haptics Studio](docs/screenshots/06-controller-haptics-studio.png) |

---

## Features

- **Liquid Glass Visual System:** Deep obsidian canvas with dynamic `Palette` radial ambient glow, coral-to-crimson primary gradients (`#FF6342` → `#FE2142`), electric cyan secondary accents (`#26B7E8`), and a custom Android 13+ AGSL `RuntimeShader` modifier (`Modifier.liquidGlass()`) with graceful Android 12 fallback.
- **Self-Contained India Cloud Streaming (Zero External Browsers):**
  - **Xbox Cloud Gaming**, **GeForce NOW**, **OnePlay**, **JioGames Cloud**, and **Native Android Games** (`PackageManager` + live `ACTION_PACKAGE_ADDED`/`REMOVED` receiver).
  - Embedded hardware-accelerated WebRTC `WebView` with Desktop Chrome UA spoofing, persistent first/third-party cookies (`CookieManager.flush()`), Chrome Custom Tab OAuth fallback, and CSS/JS chrome-hiding scripts.
- **100% Real Telemetry (Zero Fake Data):**
  - Detects exact Wi-Fi standard (`Wi-Fi 7`, `Wi-Fi 6E`, `Wi-Fi 6`, `Wi-Fi 5`, `Ethernet`, `5G/Cellular`), frequency band, RSSI, and link speed.
  - Real TCP/HTTP latency & jitter probes to India/SE Asia edge nodes (Mumbai, Pune, Singapore).
  - In-game `RTCPeerConnection.getStats()` JS bridge reporting live RTT ping, jitter, packet loss %, FPS, resolution, and bitrate.
  - Live controller battery percentage via `InputDevice.getBatteryState()`.
- **4-Layer Cosmic Byte X-Input Controller & Haptics Engine:**
  1. **Native Dual-Motor Rumble** (`InputDevice.getVibratorManager()` + HTML5 Gamepad rumble bridge)
  2. **Audio-to-Haptics Synthesis** (`AudioPlaybackCaptureConfiguration` + Sub-120Hz low-pass DSP filter)
  3. **Simulated Trigger Impulse** (live analog LT/RT tactile pulses)
  4. **Dashboard Micro-Haptics** (crisp `12ms–18ms` ticks on focus moves and tab switches)
- **Automated Catalog Sync & GitHub In-App Auto-Updater:**
  - Scheduled GitHub Actions workflow (`.github/workflows/sync-catalog.yml`) refreshes `catalog/games.json` every 6 hours.
  - Built-in `AppUpdateManager` checks GitHub Releases, displays a controller-navigable Liquid Glass Update Modal, downloads APKs with live progress, and launches the installer via `FileProvider`.

---

## Cosmic Byte X-Input Controls

| Input | Action |
| :--- | :--- |
| **Left Stick / D-Pad** | Navigate cards, shelves, tabs, and menus |
| **A** | Launch / Select / Save Profile / Resume Game |
| **B** | Back / Close Overlay / Later |
| **X** | Game Options / Sort Library / Test Rumble |
| **Y** | Search Library / Disconnect Session / Reset Profile |
| **LB / RB** | Switch top categories (`All Games`, `Cloud Library`, `Installed`, `Favorites`) |
| **L2 / R2** | Jump shelves on Home screen (triggers impulse haptics in-game) |
| **Home / Guide (`KEYCODE_BUTTON_MODE`)** | Toggle slide-in **Quick Overlay** over Hub or active gameplay |
| **Menu / Start (`KEYCODE_BUTTON_START`)** | **Untouched** — always opens the game's own pause menu |
| **SELECT + START** | Fallback chord to open Quick Overlay if OS reserves Guide key |

---

## Build & Verify

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

### Configuration (`app/build.gradle.kts`)
Update `GITHUB_OWNER` and `GITHUB_REPO` (or pass `-PGITHUB_OWNER=... -PGITHUB_REPO=...`) to point the catalog feed and GitHub Releases Auto-Updater at your fork. Optional `STEAMGRIDDB_API_KEY`, `IGDB_CLIENT_ID`, and `IGDB_ACCESS_TOKEN` can be entered directly in **Settings → Artwork & Catalog Sync**.

## License
MIT License — see [LICENSE](LICENSE).
