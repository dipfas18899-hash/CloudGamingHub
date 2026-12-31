<div align="center">
  <img src="docs/screenshots/playstore-icon-1024.png" alt="Cloud Gaming Hub Icon" width="128" />
  <h1>Cloud Gaming Hub</h1>
  <p><strong>100% Cloud-Only Android 16:10 Tablet & Controller-First Gaming Launcher (v1.1.0)</strong></p>
  <p>Built with Kotlin, Jetpack Compose, Material 3 Expressive, AGSL Liquid Glass Shaders, Room v2, DataStore, Coil 3, and Coroutines/Flow.</p>
  <p>
    <a href="https://github.com/dipfas18899-hash/CloudGamingHub/releases/latest"><strong>Download Latest APK (v1.1.0)</strong></a>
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

| Home Screen | 100% Cloud-Only Library (v1.1.0) |
| :---: | :---: |
| ![Home Screen](docs/screenshots/01-home-screen.png) | ![Cloud-Only Library](docs/screenshots/library.png) |

| Full-Screen Cloud Stream | Slide-In Quick Overlay (Hub) |
| :---: | :---: |
| ![In-Game Stream](docs/screenshots/03-ingame-stream.png) | ![Quick Overlay Hub](docs/screenshots/04-quick-overlay-hub.png) |

| Slide-In Quick Overlay (In-Game) | Controller & Haptics Studio |
| :---: | :---: |
| ![Quick Overlay In-Game](docs/screenshots/05-quick-overlay-ingame.png) | ![Controller & Haptics Studio](docs/screenshots/06-controller-haptics-studio.png) |

---

## Features (v1.1.0 Overhaul)

- **100% Cloud Gaming Only (Zero Local Apps):** No `QUERY_ALL_PACKAGES`, no local Android game scanning, no fake seed lists. Room v2 stores exclusively real cloud titles deduplicated across platforms.
- **Real 3,000+ Game Multi-Platform Catalog (`scripts/sync_catalog.py`):**
  - **GeForce NOW** (`1,240` unique titles from NVIDIA public catalog with Steam fastly high-res art)
  - **Xbox Cloud Gaming** (`615` titles hydrated via Microsoft DisplayCatalog v7.0 + explicit `Fortnite` Free-to-Play)
  - **JioGames Cloud** (`1,188` real cloud titles from `jiogames.com/search`)
  - **OnePlay** (`458` live India cloud titles via `rendermix.oneplay.in`)
  - Live accurate counts & Free-to-Play filters (`Free-to-Play`, `Free on Xbox`, `Free on GeForce NOW`, `Free on JioGames`, `Free on OnePlay`), plus **Browse Live Store** actions for zero missing games.
- **Typo-Tolerant Fuzzy Search:** Damerau-Levenshtein + alias search (`"fornite"` → `"Fortnite"`, `"forza 5"` → `"Forza Horizon 5"`, `"spiderman"` → `"Marvel's Spider-Man"`, `"cod"` → `"Call of Duty: Warzone"`).
- **Zero-Dead-End Controller UX:** Guaranteed initial focus, explicit `focusProperties`, unified `Modifier.gamepadFocusable`, `GamepadSliderRow` (Left/Right ±5%), `GamepadSwitchRow`, `GamepadDropdownButton`, and crisp 240ms/110ms analog stick navigation.
- **Accurate Bluetooth vs USB Controller Detection:** Single-source-of-truth `ActiveControllerRepository` matching real `UsbManager` VID:PID, active `BluetoothAdapter`/`ACL` state, and battery heuristics — never falsely shows Bluetooth Cosmic Byte controllers as `USB`.
- **Configurable Guide / Home Button Mode:** Switch globally, per-platform, or live inside Quick Overlay between **`PLATFORM_FIRST`** (single tap opens Xbox's internal Guide; long-press / double-tap / `View+Menu` opens Quick Overlay) and **`APP_FIRST`** (single tap opens Quick Overlay with a synthetic `buttons[16]` **`OPEN XBOX / GAME GUIDE`** action).
- **Unified WebView Login & Real Session Detection:** Multi-domain `CookieManager` + in-WebView JS `localStorage` observer persisted in DataStore, showing accurate `CONNECTED` (`OPEN` / `SIGN OUT`) vs `SIGN IN` status.
- **4-Layer Haptics Engine & Interactive X-Ray Studio:** Dual-motor rumble, `MediaProjection` Sub-120Hz audio-to-haptics DSP, LT/RT simulated trigger impulse, and `14ms` UI micro-haptics.
- **Built-In GitHub Auto-Updater:** Checks `dipfas18899-hash/CloudGamingHub` Releases, downloads APKs with live progress, and installs via `FileProvider`.

---

## Cosmic Byte X-Input Controls

| Input | Action |
| :--- | :--- |
| **Left Stick / D-Pad** | Navigate cards, shelves, filters, sliders, toggles, and menus (Left/Right adjusts sliders) |
| **A** | Launch / Select / Toggle Switch / Save Profile |
| **B** | Back / Close Overlay / Hide Search Keyboard |
| **X** | Game Options / Sort Library / Test Rumble |
| **Y** | Fuzzy Search / Disconnect Session / Reset Profile |
| **LB / RB** | Switch Cloud categories (`All Cloud`, `Free Games`, `Xbox Cloud`, `GeForce NOW`, `JioGames`, `OnePlay`, `Favorites`) |
| **Home / Guide (`KEYCODE_BUTTON_MODE`)** | Configurable: `PLATFORM_FIRST` (tap = Xbox Guide, long/double-tap = Quick Overlay) or `APP_FIRST` (tap = Quick Overlay) |
| **Menu / Start (`KEYCODE_BUTTON_START`)** | **Untouched** — always opens the game's own pause menu |
| **View + Menu (`SELECT + START`)** | Always opens Cloud Gaming Hub Quick Overlay as OS-safe fallback |

---

## Build & Verify

```bash
python3 scripts/sync_catalog.py
./gradlew assembleDebug testDebugUnitTest --no-daemon
```

## License
MIT License — see [LICENSE](LICENSE).
