# Gravity Device Control, Preview & Browser Architecture (`v0.6.0-alpha`)

**Access Date:** `2026-12-25`

## 1. Verified References

| Topic | Official Reference | Key Architectural Takeaways |
|---|---|---|
| **Android Intents & Package Visibility** | `https://developer.android.com/guide/components/intents-filters`, `https://developer.android.com/training/package-visibility` | Declare `<queries>` for `https`/`http` `VIEW` intents and `com.termux` rather than requesting `QUERY_ALL_PACKAGES`. |
| **Android WebView Security** | `https://developer.android.com/develop/ui/views/layout/webapps/webview` | Explicitly disable `allowFileAccess`, `allowContentAccess`, and file/universal URL access; never expose `@JavascriptInterface` to untrusted pages. |
| **MediaProjection** | `https://developer.android.com/media/grow/media-projection` | System consent dialog is mandatory and non-bypassable; Gravity captures its own preview WebView directly with user consent and privacy checks. |
| **AccessibilityService** | `https://developer.android.com/guide/topics/ui/accessibility/service` | Must be explicitly enabled by the user in Android Settings; cannot auto-grant permissions or interact with system security/payment dialogs. |
| **Playwright / Puppeteer / Selenium** | `https://github.com/microsoft/playwright`, `https://github.com/puppeteer/puppeteer`, `https://github.com/SeleniumHQ/selenium` | Cannot run natively inside an Android APK; Playwright Android requires host-side ADB/CDP. Gravity uses a hardened native WebView for previews and defines remote browser automation contracts. |

## 2. Separation of Execution Domains
1. **Android Native Operations:** `DeviceInformationProvider` (Build, DisplayMetrics, BatteryManager, ActivityManager, StatFs, ConnectivityManager — no IMEI/MAC/serial/advertising IDs), `ApplicationLauncher` (explicit user/agent intent launch + App Settings).
2. **Gravity Sandbox Operations:** `TerminalEngine` (`APP_SANDBOX`) and `ProjectWorkspaceEngine`.
3. **Termux Operations:** `TermuxAdapter` (`com.termux.RUN_COMMAND`).
4. **Remote Server Operations:** `HermesGatewayRuntime`, `SshExecutionAdapter`, and remote HTTPS previews.
5. **Accessibility-Based Operations (Experimental, Disabled by Default):** `GravityAccessibilityService` with sensitive-package exclusion (`com.android.settings`, `com.android.vending`, banking/auth packages), persistent active indicator, and immediate stop control.

## 3. Localhost & Emulator Networking Rules
- `localhost` / `127.0.0.1` inside Gravity refers to the **Android device** (e.g., Termux dev server).
- `10.0.2.2` inside an Android Emulator refers to the **host machine's `localhost`**.
- Gravity **never silently rewrites** URLs; `PreviewUrlValidator` validates schemes, detects common dev server URLs (Vite, React, Next.js, Flask, FastAPI, static HTTP) from terminal output, and rejects remote `http://` unless explicitly approved by the user.
