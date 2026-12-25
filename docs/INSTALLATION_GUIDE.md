# Gravity v1.0.0 — Installation Guide

## Requirements
- Android 8.0 (API 26) or higher (Target SDK 35 / Android 15)
- ~60 MB free internal storage

## Installing the Debug-Signed APK (Directly Installable)
1. Download `Gravity-v1.0.0-debug.apk` from the [GitHub Releases](https://github.com/KoushikDesu/Gravity/releases) page or `release/Gravity-v1.0.0-debug.apk`.
2. Open the `.apk` file on your Android device.
3. If prompted, enable **Install unknown apps** for your browser or file manager.
4. Tap **Install** and open **Gravity**.

## Release Unsigned APK Note
- `Gravity-v1.0.0-release-unsigned.apk` is R8-minified and resource-shrunk, but **unsigned** because no private production keystore is committed to the repository. Sign it with `apksigner` using your own keystore before distributing on Google Play or sideloading.

## Weekly Auto-Updates
- Gravity checks `https://github.com/KoushikDesu/Gravity/releases/latest` every **Wednesday** (and on-demand via **Settings -> About & Updates -> Check for Updates**).
- When a newer release with an `.apk` asset is found, Gravity prompts with **Update** or **Cancel**.
