# Cloud Gaming Hub — AGENTS.md

Architectural boundaries, visual design tokens, input invariants, and quality rules for **Cloud Gaming Hub** (Android 16:10 landscape tablet, controller-first).

## 1. Platform & Build Rules
- **Language & UI:** 100% Kotlin + Jetpack Compose + Material 3 Expressive (`androidx.compose.material3`).
- **SDK Targets:** `minSdk = 31` (Android 12), `targetSdk = 36`, `compileSdk = 36` (Android 16).
- **Orientation & Display:** Edge-to-edge immersive full-screen, `sensorLandscape` default optimized for 16:10 tablets, responsive layout support for phones and foldables.
- **Serialization:** Use `kotlinx.serialization.json` for all JSON parsing (catalog, WebRTC stats, GitHub Releases) so business logic stays pure JVM-testable without `org.json` Android stubs.
- **Verification Gate:** Both `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` must pass with zero errors and zero unresolved references.

## 2. Locked Visual Design Tokens (Liquid Glass Aesthetic)
Replicate the dark translucent Liquid Glass design system from `docs/screenshots/`:
- **Canvas Background:** Obsidian `#0A0B0F` → `#12141C` with dynamic radial ambient glow sampled from the focused game's artwork via `Palette` (18%–28% opacity upper-right/top wash).
- **Glass Surface Tint:** `#161923` at `0.58f`–`0.78f` alpha with AGSL `RuntimeShader` refraction (`RenderEffect`) on API 33+ and frosted translucent fallback (`alpha` + specular border) on API 31–32.
- **Specular Glass Border:** `1.dp` top/edge linear gradient (`Color.White.copy(alpha = 0.24f)` → `Color.White.copy(alpha = 0.06f)`).
- **Primary Brand Gradient (CTA / Focus Ring / Active Glow):** Coral `#FF6342` → Crimson `#FE2142`.
- **Secondary Action Accent (Resume / Reset / Active Toggles):** Electric Cyan `#26B7E8` → `#1B9FD9`.
- **Telemetry Status:** Healthy Green `#2CE684`, Warning Amber `#FFB020`, Critical/Error `#FF4042`.
- **Notification Accent:** Pure-white silhouette `@drawable/ic_stat_cloud_gaming` with tint `#FFFF4042`. Never use solid colored notification icons.
- **Launcher Icon:** `@mipmap/ic_launcher` and `@mipmap/ic_launcher_round` (adaptive icons extracted verbatim from `CloudGamingHub_Antigravity_Icons.zip`).
- **Focus Motion:** Spring scale `1.06f` (`stiffness = Spring.StiffnessMediumLow`, `dampingRatio = Spring.DampingRatioNoBouncy`) + coral-to-crimson glow border + subtle `12ms–18ms` micro-haptic tick.
- **Typography:** Clean geometric sans (`FontFamily.SansSerif`), uppercase tracked headers (`0.08.em`–`0.12.em`), tabular numerals (`fontFeatureSettings = "tnum"`) for telemetry, clock, ping, FPS, battery, and percentages.

## 3. Package & Module Boundaries (MVI)
Every feature exposes `Contract` (Immutable `UiState`, `Intent`, `Effect`), `ViewModel` (`StateFlow`), and stateless Composable `Screen`. Features MUST NOT import other feature internals:
- `core/ui` — Theme tokens, Liquid Glass AGSL shaders, `GamepadInputBus`, shared UI components (no Room/OkHttp imports).
- `core/data` — Room database, DataStore preferences, `CatalogSyncRepository`, `ArtworkPipeline`, `NativeGamesScanner`, `NetworkTelemetryManager`, `CookieAccountMonitor`, `AppUpdateManager`, `SemVer`.
- `feature/home` — Full-bleed hero banner, `Palette` ambient glow extraction, `CONTINUE PLAYING` & category shelves.
- `feature/library` — Searchable/filterable 5-column tablet game grid, provider chips, sorting dropdown.
- `feature/streaming` — Embedded WebRTC `CloudStreamWebView`, cookie persistence, JS telemetry & rumble bridge, `WebRtcStatsParser`, `StreamingForegroundService`, full-screen stream pill, slide-in `QuickOverlayDrawer`.
- `feature/controller` — `HapticsEngine` (4 layers), `AudioHapticsFilter` DSP, `OverlayAccessibilityService`, `ControllerBlueprintCanvas` X-ray schematic, `ControllerStudioScreen`.
- `feature/settings` — `TelemetryScreen` (real Wi-Fi/node diagnostics), `SettingsScreen` (Linked Cloud Accounts, Artwork/Catalog Sync, Permissions, GitHub Auto-Updater).

## 4. Strict Controller & Streaming Invariants
1. **Home / Guide Button (`KEYCODE_BUTTON_MODE`)** MUST toggle the slide-in **Quick Overlay** over both the Hub and live gameplay without pausing or disconnecting the WebRTC stream.
2. **Menu / Start Button (`KEYCODE_BUTTON_START`)** MUST remain completely untouched and forwarded to games so it opens the game's own pause menu.
3. **Fallback Combo:** `KEYCODE_BUTTON_SELECT` + `KEYCODE_BUTTON_START` pressed together opens the Quick Overlay as a fallback alongside an optional `OverlayAccessibilityService`.
4. **Zero Browser Chrome / Zero Touch Controls:** Embedded WebView must use Desktop Chrome UA spoofing, persist first- and third-party cookies with `CookieManager.flush()` on auth & `onPause()`, and inject CSS/JS to hide provider navigation bars.
5. **Zero Fake Telemetry:** Network standard, band, RSSI, ping, jitter, packet loss, FPS, resolution, bitrate, and controller battery MUST come from real Android APIs (`WifiInfo`, `ConnectivityManager`, `RTCPeerConnection.getStats()`, `InputDevice.getBatteryState()`) or show honest unavailable/probing states (`--`).
6. **Zero Re-Logins:** Enable `setAcceptCookie`, `setAcceptThirdPartyCookies`, `domStorageEnabled`, `databaseEnabled`, and offer Chrome Custom Tab OAuth fallback for Google Sign-In.
7. **Secrets Safety:** Never hardcode API keys or tokens. SteamGridDB / IGDB keys are user-configurable via Settings (or CI secrets) and stored securely in app preferences.
