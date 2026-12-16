# Changelog

## v8.1.0 (2026-12-16)

### Wear OS Smart Watch Edition (`ru.myschool.clean.wear`)
- Unified Android project into two Gradle product flavors (`phone` and `watch`, `versionCode = 181`) with clean flavor-specific manifests, themes, and resources.
- Built full Wear OS round AMOLED shell (`WATCH_ROUND`, tested on Xiaomi Watch 2 466x466 / Wear OS 4): non-clipping top/bottom arc capsules, optional 60-tick bezel overlay, `windowSwipeToDismiss=false`, `WatchFullScreenModal` round-safe overlays for every lesson/homework/planet dialog, and full rotary crown scrolling (`onRotaryScrollEvent`).
- Added **Wrist Lesson Chronograph (`WatchLessonChronograph`)**: pure `#000000` AMOLED radial bezel progress arc, center Nothing dot-matrix `MM:SS` countdown, cabinet pill, keep-awake toggle, and optional silent double wrist vibration 2 minutes before the bell.
- Added **Wrist Grade Simulator (`WatchGradeSimulator`)**: weighted average projection with `+5 / +4 / +3 / +2` pills and exact count of `5`s needed to reach `4.50` / `3.50`.
- Added rotary crown 3D zoom and right-chord `+`/`-` zoom pills on the 3D Solar System marks screen.
- Added resilient Wear OS DNS resolver with wake-backoff retry and verified IPv4 fallback preserving TLS SNI hostnames, plus crash-safe `hasWatchWebView()` guards.
- Disabled intrusive self-update checks/UI and removed `REQUEST_INSTALL_PACKAGES` / `FileProvider` from the `watch` flavor; hardened `AppUpdater.parseReleaseJson` on `phone` builds to ignore watch APKs.

### 1-Click Phone & Desktop Watch Pairing
- Added local LAN auto-discovery (`GET /ping` on port `8788`) and private-LAN IPv4 validation in `WatchPairingServer`, `WatchCompanionClient`, and Desktop IPC (`watch:discover` / `watch:pair`).
- Added **«Смарт-часы Wear OS»** 1-click pairing panel in Android Phone (`Настройки → Сеть и фон`) and Desktop (`Настройки → Часы Wear OS`), plus [scripts/sync-watch-login.sh](scripts/sync-watch-login.sh) for ADB sync.

### CI & Documentation
- Upgraded `.github/workflows/android-ci.yml` to build and test both `phone` and `watch` flavors.
- Updated `README.md`, `CHANGELOG.md`, `desktop/package.json`, and `desktop/arch/PKGBUILD` to `8.1.0`.

## v8.0.0 (2026-12-16)

### Android Core & Security
- Eliminated all `lateinit var` fields in `DataService`, replacing them with safe defaults, `configureSession(...)`, `currentChildOrNull()`, reactive `StateFlow<DiaryUiState>`, and `dataVersion`.
- Added Android Keystore AES-256/GCM token encryption (`SecureTokenStore`) for `access_token`, `mos_refresh_token`, and `client_secret` with transparent legacy plaintext migration.
- Added single-flight `TokenRefreshCoordinator` to prevent parallel token refresh races.
- Replaced reflection-based cache serialization with explicit R8-safe `DiaryCacheManager` (`SCHEMA_VERSION = 2`).
- Migrated background sync from `AlarmManager` to `WorkManager` (`DiarySyncWorker`) with network constraints, HTTP 401 refresh retry, notification deduplication, main-thread `DataService` sync, and `StatusWidget` updates.

### Android Features & Visuals
- Added Quarter GPA Radar (`GradeRadarEngine`) card on Dashboard with customizable visibility toggle.
- Upgraded Focus Timer to persistent app-scoped `FocusTimerController` with `15/25/45/60` min presets, daily completed session & streak statistics, and a live `MM:SS` TopAppBar pill.
- Added 3D Solar System Orbital Time Machine (`-30d / -7d / Today / +7d / +30d`), Saturn Cassini dual-ring division, depth-sorted 3D orbiting Earth Moon, and Mars polar ice caps.
- Added one-tap plain-text copy for daily schedule and active homeworks plus homework urgency badges (`Просрочено`, `Сегодня`, `Завтра`).

### Desktop & Cross-Platform Packaging
- Added 3rd lesson view mode `"Лента"` (cable timeline with breaks), rubber-band bubble dragging with live SVG Bezier updates, and liquid-glass shockwave ripple on stage click.
- Added Quarter GPA Radar on Home, 3D Orbital Time Machine with J2000 planetary longitudes + Cassini division + 3D Moon, one-tap day/homework copy, homework urgency badges, `60 min` + custom focus presets, daily focus statistics, and single-flight token refresh mutex.
- Expanded cross-platform packaging to Linux (`AppImage` + `.deb`), Windows (`portable .exe` + `NSIS Setup .exe`), Arch Linux (`PKGBUILD`), and macOS (`.dmg`).
- Added `.github/workflows/android-ci.yml` and upgraded `.github/workflows/desktop-release.yml`.

## v7.0.1 (2026-12-16)

- Hardened offline-first cache fallback, PIN hashing/lockout, Electron SSRF host allowlist, XSS escaping, and JUnit + Electron smoke test coverage.
