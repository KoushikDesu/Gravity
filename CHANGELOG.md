# Changelog

## [1.0.0] - 2026-12-25 (Build 10)
- Completed Phase 10 final application audit, security hardening, and release build preparation.
- Replaced destructive Room migration fallback with explicit non-destructive `MIGRATION_1_2`, `MIGRATION_2_3`, and `MIGRATION_3_4`.
- Processed `gravity_intro.mp4` and Gravity launcher icon to remove bottom-right watermarks and generated all mipmap densities (`mdpi`–`xxxhdpi`) plus adaptive icon foreground.
- Updated `KingTechSplashScreen` to play `R.raw.gravity_intro` full-screen while initializing preferences in parallel, with `reducedMotion` fallback.
- Added `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` and dark edge-to-edge system bar styling for punch-hole / middle camera displays.
- Implemented `GitHubUpdateManager` for Wednesday weekly update checks (`https://github.com/KoushikDesu/Gravity/releases/latest`), Update/Cancel notifications & dialogs, `FileProvider` APK installer handoff, and Settings -> About & Updates controls.
- Verified R8 release minification + resource shrinking (`assembleRelease`), debug APK (`assembleDebug`), Android Lint (`:app:lintDebug`), and 45 JVM unit tests across 11 suites.
- Generated `docs/Gravity_User_Guide.pdf`, `docs/FINAL_APPLICATION_AUDIT.md`, `docs/RELEASE_TESTING_REPORT.md`, `docs/INSTALLATION_GUIDE.md`, and `docs/ARCHITECTURE_OVERVIEW.md`.

## [0.8.0-alpha] - 2026-12-25 (Build 8)
- Implemented Phase 09: Streamable HTTP MCP client, HTTP integration engine, Unified Integration Registry, `UntrustedToolResponseGuard`, Room schema v4, and Integrations UI.
