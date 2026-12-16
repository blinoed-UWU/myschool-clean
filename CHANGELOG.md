# Changelog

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
