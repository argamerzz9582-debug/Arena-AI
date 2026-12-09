# AGENTS.md

Instructions and map for anyone — human or AI — working on **Arena AI**.

This file is the operational reference of the repository. `README.md` is for
users; this is for whoever edits the code. If the two disagree, this file wins
and the README gets corrected.

---

## 1. Project overview

**Arena AI** is an unofficial, MIT-licensed Android shell for
[LMSYS Chatbot Arena](https://arena.ai). It is a native Kotlin/Jetpack Compose
app around a tuned `WebView`, plus the things a mobile browser cannot give:
native downloads with progress notifications, an in-app GitHub release check,
a custom in-page control menu and a dark Material 3 interface.

- **Language / build**: Kotlin 2.2.10, Jetpack Compose (BOM 2024.09.00),
 AGP 9.1.1, Gradle Kotlin DSL wrapped at 9.3.1, JDK 21 in CI.
- **Android**: `applicationId = "com.arenaai.app"`, `minSdk 24`,
  `targetSdk 36`, `compileSdk 36` (AGP `release(36) { minorApiLevel = 1 }`).
- **Namespace / source package**: `com.example` (historical, from the AI Studio
 template). Do not rename it in isolation: `applicationId` already differs and
 the release keystore is tied to the current package metadata.
- **No backend**: the app talks only to `arena.ai` through the WebView and to
 the public GitHub API for updates.
- **Not affiliated** with LMSYS, UC Berkeley or arena.ai. Keep that disclaimer
 wherever the project describes itself.

---

## 2. Repository layout

| Path | Role |
|---|---|
| `version.txt` | **single source of truth** for version name, versionCode and channel |
| `app/build.gradle.kts` | Android config, version parsing, signing configs, dependencies |
| `app/src/main/java/com/example/MainActivity.kt` | entry activity: shell layout, network monitoring, deep links, settings host |
| `app/src/main/java/com/example/core/AppPreferences.kt` | `arena_prefs` accessors (appearance, immersive mode) |
| `app/src/main/java/com/example/web/ArenaHostPolicy.kt` | host policy: which pages stay in the WebView, which get the Ultra theme |
| `app/src/main/java/com/example/web/ArenaUltraInjector.kt` | the only injection path (assets → `evaluateJavascript`), idempotent + host-gated |
| `app/src/main/java/com/example/web/ArenaWebView.kt` | tuned WebView container + traffic policy + download listener |
| `app/src/main/java/com/example/web/WebAppInterface.kt` | `AndroidApp` JS bridge (`goBack`/`goForward`/`reload`/`goHome`/`openSettings`) |
| `app/src/main/java/com/example/downloads/DownloadTracker.kt` | native download progress notifications (polling, change detection) |
| `app/src/main/java/com/example/ReleaseUpdateChecker.kt` | GitHub release fetch and version comparison |
| `app/src/main/java/com/example/MyFirebaseMessagingService.kt` | FCM entry point and notification builder (see §9) |
| `app/src/main/java/com/example/ui/theme/` | `Color.kt`, `Type.kt`, `Dimens.kt`, `Theme.kt` — Arena Ultra tokens (`UltraColors`, `UltraTypography`, `ArenaUltraTheme`) |
| `app/src/main/java/com/example/ui/components/` | `Glass.kt`, `UltraButtons.kt`, `UltraControls.kt`, `UltraTopBar.kt`, `LoadingStates.kt` |
| `app/src/main/java/com/example/ui/screens/` | `OfflineScreen.kt`, `LoadErrorScreen.kt`, `SettingsSheet.kt`, `UpdateDialog.kt` |
| `app/src/main/assets/arena-ultra/` | `arena-ultra.css`, `arena-ultra.js`, `arena-ultra-theme.js` (in-page restyle + bridge menu) |
| `tools/arena-ultra/test-injection.mjs` | jsdom harness for the web assets (run with node; see §3) |
| `app/src/main/AndroidManifest.xml` | permissions, activity, FCM service, `adjustResize` |
| `app/src/main/res/drawable/ic_launcher_foreground_scaled.xml` | inset wrapper that shrinks the adaptive launcher logo |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml` | adaptive icon (background + scaled foreground + monochrome) |
| `.github/workflows/auto-release.yml` | builds the APK and publishes the GitHub release |
| `CHANGELOG.md` | user-facing release notes (source of the GitHub release body) |
| `CHANGELOG.dev.md` | engineering log: internals, CI, signing, gotchas |
| `docs/APK-BUILD.md` | long-form signing/build guide (partly AI-Studio era, see §10) |
| `README.md` | user documentation, badges, install and build instructions |
| `LICENSE` | MIT, Pietro Bonaldo (PiBOH), 2026 |

Only `README.md`, `AGENTS.md`, `CHANGELOG.md`, `CHANGELOG.dev.md` and `LICENSE`
live at the repository root. New long-form documents go under `docs/`.

---

## 3. Build, run and test

Local requirements: **JDK 17+** (JDK 21 recommended; Gradle 9 refuses Java 8),
Android SDK 36, and Android Studio or the command-line tools.

```bash
./gradlew assembleDebug # debug APK, signed with debugConfig
./gradlew assembleRelease # release APK, needs the env vars below
./gradlew test # JVM tests (JUnit4 + Robolectric)
./gradlew testDebugUnitTest --tests '*ExampleRobolectricTest*'
```

Web assets are plain CSS/JS and cannot use the Android toolchain; they are
verified with the jsdom harness instead:

```bash
npm install --no-save --prefix /tmp/jsd jsdom   # once, or any jsdom ≥ 22
ln -s /tmp/jsd/node_modules node_modules        # dev-only symlink, gitignored
node tools/arena-ultra/test-injection.mjs       # exits non-zero on failure
```

The harness asserts host policy, idempotency, sidebar detection and the
light/dark `data-arena-theme` contract of the injected scripts. It does not
prove anything about the Kotlin side; see §10.

Release signing is read from the environment, never from the repository:

```bash
export KEYSTORE_PATH="$PWD/.secrets/arena-upload.jks" # alias: upload
export STORE_PASSWORD='…'
export KEY_PASSWORD='…'
./gradlew assembleRelease
```

Outputs: `app/build/outputs/apk/debug/app-debug.apk` and
`app/build/outputs/apk/release/app-release.apk`.

`app/build.gradle.kts` also creates a `debugConfig` signing config: it uses
`<root>/debug.keystore` when present, otherwise `$HOME/.android/debug.keystore`.
**A fresh CI runner has neither**, which is why the workflow creates a throwaway
debug keystore before `assembleDebug` (see §7 and `CHANGELOG.dev.md`).

The Secrets Gradle Plugin reads `.env` with `.env.example` as fallback
(`secrets { propertiesFileName = ".env" … }`). `.env` is gitignored; never
commit real keys. `google-services` uses `WARN` on a missing
`google-services.json` so the build works without Firebase config.

---

## 4. Versioning

`version.txt` has **three value lines**, preceded by comment lines:

```text
1.1.9
14
stable
```

- Comments start with `#`; blank lines and comments are ignored.
- Line 1 = version name (SemVer), line 2 = versionCode (monotonic integer),
 line 3 = channel (`stable` → normal release, anything else → pre-release).
- `app/build.gradle.kts` (top of file) strips comments and reads the three
 values into `versionName` / `versionCode`. **Never hard-code a version**
 anywhere else — not in Kotlin, not in the README, not in the workflow.
- Bump both line 1 and line 2 for a release; Android rejects a lower
  `versionCode` on update.

The same parsing exists in the workflow's *Resolve version* step. Both must
ignore comment lines: an earlier workflow version read line 1 literally, got
the first comment, and published a release tagged `v` with an empty version.
Do not reintroduce positional `sed` reads that skip the filtering.

---

## 5. How the app works

### 5.1 `MainActivity.kt` + the Ultra shell

**`MainActivity`** (`ComponentActivity`) owns the window and the shell only. The
page itself, downloads and the injectors all live in their own files; see the
layout in §2.

- Activity state: `webView`, `isOnline` (`mutableStateOf`), `backPressedTime`,
  `targetUrl` (`WebAppInterface.HOME_URL`), `filePathCallback` and
  `fileChooserLauncher` (`GetMultipleContents`).
- `onCreate`:
  1. `enableEdgeToEdge()`.
  2. Deletes `cacheDir/WebView/Default/HTTP Cache/Code Cache` and recreates
     `wasm/` and `js/`, silencing Chromium `simple_file_enumerator` errors.
  3. Initialises `isOnline` from `isHasNetworkConnection` **before** composing,
     then registers the network callback.
  4. `setContent { ArenaUltraTheme(darkTheme = …) }` with the palette from
     `AppPreferences.resolveDarkTheme(preference, isSystemInDarkTheme())`.
  5. Hoists UI state: `canGoBack`, `canGoForward`, `isLoading`,
     `loadingProgress` (float), `showSettings`, `isHardwareAccelerated`,
     `currentUrl`, `immersiveMode`, `mainFrameError`, `showBootOverlay` and the
     update state.
  6. Deep link from `intent.getStringExtra(EXTRA_URL)` becomes the initial URL.
  7. Warns once if `POST_NOTIFICATIONS` is not granted (API 33+).
  8. Runs the update check once and exposes the same lambda to Settings.
  9. `BackHandler`: WebView back, otherwise two presses within 2 s to exit.
  10. Layout: a `Column` — `UltraTopBar` (unless immersive) above a weighted
      `Box` that hosts the `ArenaWebViewContainer`, `OfflineScreen` or
      `LoadErrorScreen`; `ArenaBootOverlay` sits on top only until the first
      `onPageFinished`. `imePadding` keeps the WebView above the keyboard.
  11. Hosts `ArenaSettingsSheet` and `UpdateAvailableDialog`.
- `onNewIntent` reloads the URL carried by a notification tap.
- `registerNetworkCallback` prefers `registerDefaultNetworkCallback` with a
  `NetworkRequest` fallback; `onLost` re-checks the active network.
- `isHasNetworkConnection` = `activeNetwork` + `NetworkCapabilities` with
  `NET_CAPABILITY_INTERNET`.

**`web/ArenaWebView.kt`** builds the view tree. Behaviour is unchanged from
1.1.x unless listed: `SwipeRefreshLayout` stays disabled (pull-to-refresh
would lose an active chat); cookies flush on `onPageFinished`; desktop UA so
arena.ai serves its mobile layout; popups render in the same WebView (captcha);
`onShowFileChooser` → `MainActivity.fileChooserLauncher`; downloads go to
`DownloadManager` with `VISIBILITY_HIDDEN` and a fallback to the system
browser. New in Ultra: the WebView is destroyed in `onRelease`, the backdrop
follows the resolved appearance, and `onPageFinished` calls the Ultra injector
(`stylePage` then `syncTheme`, stylesheet first so the polarity probe sees the
Ultra palette). `doUpdateVisitedHistory` re-applies the stylesheet on SPA
route changes — injection is idempotent.

**`web/ArenaUltraInjector.kt`** is the *only* injection path. It reads
`assets/arena-ultra/*.{css,js}` once per process, refuses non-Arena hosts via
`ArenaHostPolicy`, and appends the `__ArenaUltra.apply(<json css>)` /
`__ArenaUltraTheme(<mode>)` calls. Missing assets no-op instead of crashing:
the site then renders with its own styling.

**`web/WebAppInterface.kt`** is the `AndroidApp` bridge, unchanged in surface:
`goBack`, `goForward`, `reload`, `goHome`, `openSettings` — each posts to the
UI thread. It exposes no filesystem, intent or URL surface.

**`downloads/DownloadTracker.kt`** polls `DownloadManager.Query` on
`Dispatchers.IO` (3 s running / 6 s paused / 5 s other), computes speed and
ETA, notifies only on change, and posts terminal completed/failed alerts.
Extracted from `MainActivity` verbatim; keep `formatSpeed`,
`formatTimeRemaining` and `formatSize` free of Android types.

**The injected assets** (`assets/arena-ultra/`) restyle the existing DOM in
place; they never fabricate content:

- `arena-ultra.css` — tokens (AMOLED `#080810` background, violet `#A78BFA` /
  cyan `#65D5FF` accents), glass panels over the site's own surfaces,
  readable light polarity via `html[data-arena-theme="light"]`.
- `arena-ultra.js` — idempotent: one `<style>`, one panel, one observer per
  document; three-dots sidebar buttons stay visible; an "ULTRA" action panel
  (Back/Forward/Reload/Home/Settings) calls `AndroidApp.*`. Domain-gated to
  `arena.ai` / `lmarena.ai` (and subdomains); re-injected by
  `doUpdateVisitedHistory` when the URL changes.
- `arena-ultra-theme.js` — appearance sync: writes the site's own theme keys,
  mirrors polarity on `<html>`, inverts only on mismatch, one guarded reload
  via `sessionStorage['arena-theme-sync']`. Host-gated the same way.

**Native components** (`ui/components/`) are drawn from `UltraColors`, never
hardcoded hex: `GlassPanel` (translucent fill + hairline border, no
`Modifier.blur`), `UltraTopBar` (56 dp, above the WebView — never an overlay),
`UltraIconButton` (48 dp targets, no ripple), `UltraProgressLine`,
`ArenaBootOverlay`, `UltraSegmented` (selection = fill + border + dot),
`UltraSwitchRow`, `UltraSectionCard`, `GlassDivider`, `AuroraBackdrop`.

**Screens** (`ui/screens/`): `OfflineScreen(onRetryClick)` (signature kept for
the Roborazzi test), `LoadErrorScreen` (main-frame errors only),
`ArenaSettingsSheet`, `UpdateAvailableDialog`.

**`ArenaSettingsSheet`** keeps every capability of the old sheet: appearance
System/Light/Dark, notification permission + mock push, hardware acceleration,
clear cache & cookies, version + manual update check, author/community links,
active-page footer. The only addition is the persisted **Immersive** toggle.

### 5.2 `ReleaseUpdateChecker.kt`

`object` with one suspend entry point and two pure functions:

- `fetchLatestRelease()` calls
  `https://api.github.com/repos/PiBOH/Arena-AI/releases/latest` with
  `HttpURLConnection`, 10 s timeouts, GitHub JSON accept header and a custom
 user agent. It returns `null` on any non-2xx response or exception — an update
 check must never crash or block the app. It picks the first asset whose name
 ends in `.apk` and returns `GitHubRelease(version, pageUrl, notes, apkUrl)`.
- `normalizeVersion` strips a leading `v` and any `-suffix`.
- `isNewerVersion` compares dotted components numerically (so `1.10.0` beats
  `1.9.9`) and pads missing components with `0`.

No token is used and no dependency was added.

### 5.3 `MyFirebaseMessagingService.kt`

Standard `FirebaseMessagingService`: `onMessageReceived` reads title/body from
the notification payload or the data map, reads `url`/`link`, and calls
`sendNotification`; `onNewToken` only logs (there is no backend to register
with). `sendNotification` creates the `arena_push_notifications` channel, builds
a `PendingIntent` to `MainActivity` carrying `EXTRA_URL` (`target_url`), and
posts the notification. The same function backs the in-app test button.

**Important**: the repository has **no `google-services.json`**, so the
`google-services` plugin only warns and FCM cannot receive real pushes until a
Firebase project is configured. Treat push as optional/experimental. The
Downloads channel never depends on it.

### 5.4 Theme

Arena Ultra has one source of truth for colour and geometry:
`ui/theme/`.

- `Color.kt` — `UltraPalette` (raw values) and `UltraColors` (role tokens:
  `background #080810`, `backgroundElevated #0D0D18`, `surface #12121D`,
  `glassOverlay` white at 5.5 %, `glassBorder` white at 10 %, `accent #A78BFA`,
  `accentDeep #7C3AED`, `accentSecondary #65D5FF`, muted text scale, semantic
  success/warning/error). Light polarity exists because the appearance
  preference must also reach the page. `UltraTheme.colors` returns the active
  set via `LocalUltraColors`.
- `Type.kt` — `UltraTypography` (system stack, tight headline tracking,
  `UltraEyebrow` for uppercase micro-labels).
- `Dimens.kt` — `UltraRadius` (hairline/control/card/panel/sheet/pill),
  `UltraSpacing` (4 dp grid), `UltraElevation`, `UltraShapes`.
- `Theme.kt` — `ArenaUltraTheme` provides the Material 3 schemes built from
  the same tokens; dynamic colour is intentionally unused. `MyApplicationTheme`
  is kept as a compatibility wrapper for the Roborazzi test.

Screens and components read `UltraTheme.colors`; they never hardcode hex. The
old inline slate/sky palettes were removed. `isSystemInDarkTheme()` only feeds
`AppPreferences.resolveDarkTheme` — the selection always wins.

---

## 6. Launcher icon

The adaptive icon is a 108 dp canvas; only the inner 72 dp is guaranteed
visible. The logo lives in `ic_arena_logo.xml` and is wrapped by
`ic_launcher_foreground_scaled.xml`:

```xml
<inset android:drawable="@drawable/ic_arena_logo" android:inset="27.5%" />
```

Inset per side `i` leaves `1 - 2i` of the canvas: `27.5%` → **45% of the
original size**, i.e. **55% smaller** (the first release shrank it 25% with a
12.5% inset; 1.1.9 adds another 30%, and the changelog states 25 + 30 = 55).
Both `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml` point only
the foreground at the scaled wrapper. They intentionally have **no
`<monochrome>` layer**: the launcher icon keeps the same white mark on its dark
background instead of being recolored as a themed icon when the app theme
changes. To resize again, change only the inset, never the source drawable.

The legacy `mipmap-*/ic_launcher*.webp` files (API 24–25) are **corrupt**: their
VP8X headers declare impossible canvas sizes, so Pillow and Android tooling
cannot decode them. They are unused on Android 8+; do not "fix" them blindly and
do not regenerate them unless you can verify the output on a real API 24 device.

---

## 7. Release pipeline (`.github/workflows/auto-release.yml`)

Triggers:

- **push to `main`** whose head commit message starts with `v` (for example
  `v1.1.9 …`) — same signal as the other PiBOH repositories. A push has no
  workflow inputs, so it builds **both** the signed release and the debug APK;
- **manual dispatch**, with inputs:

| Input | Values | Meaning |
|---|---|---|
| `version` | string | override the version read from `version.txt` |
| `build_type` | `release` (manual default), `debug`, `both` | what to build and publish (a `v` push always uses `both`) |
| `allow_unsigned` | boolean, default `true` | with no signing secret, publish a debug APK instead of failing |
| `dry_run` | boolean, default `false` | compile only, skip the release step |

Steps:

1. **Checkout** (full history, needed by the changelog fallback) and
 **JDK 21**.
2. **Resolve version**: strips comments/blanks from `version.txt`, refuses an
 empty version or versionCode, computes `prerelease` from the channel and
  `tag = v<version>`.
3. **Build APK**:
 - `release`: decode `KEYSTORE_BASE64` to `my-upload-key.jks`, export
  `KEYSTORE_PATH`, run `assembleRelease`;
 - `debug`: create `~/.android/debug.keystore` if missing, run
  `assembleDebug`;
 - `both` (the default for a `v` push): both builds;
 - no keystore + `allow_unsigned`: debug build only, with a warning;
 - no keystore + `allow_unsigned=false`: hard failure.
4. **Assets**: the built file is copied under the published names —
 - release: `Arena-AI.apk` and `Arena-AI_v<version>.apk` (byte-identical);
 - debug: `Arena-AI-debug.apk` and `Arena-AI_v<version>-debug.apk`;
 - both: all four.
5. **Changelog**: extracts the `## [<version>]` section from `CHANGELOG.md`;
 if absent, falls back to the last 30 commit subjects. It also writes the
 same section, heading included, to `changelog.md` for the release asset.
6. **Publish**: `softprops/action-gh-release@v2` with tag, title
  `Arena AI v<version>`, `prerelease` from the channel, the APKs above plus
  `changelog.md`, and a body that starts with the standard
 "Watch > Custom > Releases" notice and then channel, versionCode, build
 variant and notes. Every release opens with that notice, scrcpy-style:

  ```markdown
 ## Arena AI v1.1.9

 _To receive a notification when a new release is available, click on **Watch > Custom > Releases** at the top._

 **Channel:** `stable` · **versionCode:** `14` · **Build:** signed release

 <the `## [1.1.9]` section of CHANGELOG.md, heading excluded>

 ---
 Automatic build from commit `<sha>`.
  ```

  `changelog.md` holds the same section **including** its heading, so a 1.1.9
 release ships exactly the 1.1.9 notes. Keep the 1.1.9 wording (55% icon,
 captcha fix) unless `version.txt` itself is bumped.

Signing secrets (repository settings):

| Secret | Content |
|---|---|
| `KEYSTORE_BASE64` | base64 of the upload keystore (`alias upload`) |
| `STORE_PASSWORD` | keystore password |
| `KEY_PASSWORD` | key password |

The keystore itself lives **only** in the gitignored `.secrets/` folder of the
owner's machine and in GitHub secrets. Never commit it, never print it, never
attach it to a release. Losing it means future APKs cannot update existing
installations.

The workflow logs a benign KSP/AWT `NullPointerException`
(`ApplicationManager.getApplication()` in `BinaryFileTypeDecompilers`) on the
release build; the build still succeeds. Do not "fix" it by disabling KSP or by
turning the annotation into a failure.

---

## 8. Changelog policy

Two files, two audiences:

- **`CHANGELOG.md`** — user-facing, [Keep a Changelog](https://keepachangelog.com)
 sections `Added` / `Changed` / `Fixed`, short sentences, no internal class
 names. **The release workflow reads its `## [<version>]` section as the
 GitHub release body**, so the heading format is part of the contract.
- **`CHANGELOG.dev.md`** — engineering log: root causes, implementation
 details, CI/signing changes, gotchas worth remembering. Anything that would
 confuse a user belongs here.

Both are updated in the same commit as the change. A release that adds detail
only to one of them is incomplete. The release publishes the matching
`CHANGELOG.md` section as the `changelog.md` asset: never attach the whole
file, only the section for that version.

---

## 9. Conventions

- **Language**: English for code, comments, commit messages, docs and release
 notes. Italian only in owner-facing chat/instructions.
- **Kotlin**: official style (`kotlin.code.style=official`), 2-space indent in
 Gradle files, 4-space in Kotlin. Keep functions small and pure when possible.
- **Comments explain why**, not what. The WebView workarounds especially need
 the reason (site DOM, Chromium quirks) or they get "cleaned up" and break.
- **No new dependencies** for something the platform already provides: the
 updater uses `HttpURLConnection` + `org.json`, downloads use
  `DownloadManager`, notifications use `NotificationCompat`.
- **Do not** re-enable pull-to-refresh, `onProgressChanged` JS injection,
 swipe gestures, or send captcha URLs to the external browser: each of those
 was a bug fixed in 1.1.x.
- **Do not** change `versionName`/`versionCode` outside `version.txt`.
- **Do not** commit `.secrets/`, `*.jks`, `*.keystore`, `.env`,
  `google-services.json` (if it ever exists) or `local.properties`.
- Commit messages are short, imperative, and **do not start with `v`** unless
 the commit is meant to publish a release immediately.
- Do not add AI attribution or `Co-Authored-By` trailers to commits in this
 repository: the owner asked for clean messages.

---

## 10. Known limitations and traps

- **Kotlin is currently unverified by a compiler in this repository's
  automation**: the redesign was produced in an environment with no JDK and no
  Android SDK (dl.google.com is unreachable), so nothing under `app/src/main`
  has been assembled. First thing after pulling: `./gradlew assembleDebug`.
  The web assets *were* verified (jsdom harness, §3); the Kotlin side was only
  cross-checked symbolically (tree-sitter parse + repository-wide reference
  scan). Treat any compile error as a bug in the redesign commit, not as
  environment noise.
- **Local builds need JDK 17+.** The only JDK on the owner's Windows machine is
 1.8, so compile errors cannot be reproduced locally; CI is the source of
 truth.
- **`docs/APK-BUILD.md` predates the current setup** (it mentions Google AI
 Studio export and "unsigned" release output). The real behaviour is in this
 file and `app/build.gradle.kts`.
- **`package com.example`** is intentional legacy; renaming it touches every
 file, the namespace, the manifest and the JS bridge — do it as a dedicated
 change, not as cleanup.
- **Legacy webp icons are corrupt** (see §6).
- **Firebase** has no configuration in the repo (§5.3): do not advertise push
 notifications in user-facing docs until a `google-services.json` exists.
- **In-page selectors are fragile by nature**: `arena-ultra.js` depends on
  arena.ai's class names for the sidebar/history (it only ever *adds*
  attributes and styles; the hard fallbacks — native top bar and full-screen
  error/empty states — do not depend on the page DOM). If the site changes its
  markup, the panel and three-dots patches stop applying; the app keeps
  working. The jsdom harness pins the contract the selectors rely on.
- **GitHub API rate limit**: anonymous requests are limited to 60/h per IP; the
 updater fails silently, which is acceptable for a once-per-launch check.
- **Release assets are overwritten** when the same tag is republished: this is
 how 1.1.9 was re-cut after the icon change, and `Arena-AI.apk` is the stable
 download URL used by the updater.

---

## 11. Reusing this project as a starting point

This app is a small, dependency-light template for "native shell around a web
app". The reusable parts:

1. **WebView hardening**: cookie persistence, mixed content, popup handling in
 the same WebView, a whitelist for auth and bot-verification domains, and an
 external-browser hand-off for everything else.
2. **Download pipeline**: `DownloadManager` + `VISIBILITY_HIDDEN` + a custom
 low-importance progress notification with speed/ETA and change detection.
3. **Self-update**: GitHub `releases/latest` + numeric version comparison +
 an in-app dialog, no dependency and no token.
4. **JS bridge**: expose only the few actions you need, post every call back to
 the UI thread, and inject the UI from a `MutationObserver` rather than a
 timer.
5. **CI release**: `version.txt` → single source of truth, `v`-prefixed commits,
 optional signing with a graceful debug fallback, and stable + versioned asset
 names.
6. **Docs split**: user changelog vs engineering log vs agent instructions.

When adapting it, change `targetUrl`, the domain whitelist, `applicationId`,
the icon drawables and `version.txt` first, then delete the FCM service if the
new app has no push backend.

---

## 12. Appearance: theme preference, web sync and logo

The appearance preference lives in `arena_prefs` under `app_theme` (plus the
new `immersive_mode` boolean, same file):

| Value | Meaning |
|---|---|
| `system` (default) | follow the Android light/dark mode |
| `light` | always light |
| `dark` | always dark |

Access goes through `core/AppPreferences.kt` (`loadThemePreference`,
`saveThemePreference`, `resolveDarkTheme`) — no other file reads the raw
`SharedPreferences`. Resolution happens in `MainActivity.setContent`; the
resolved boolean feeds three things that must stay in sync:

1. **Compose chrome** — `ArenaUltraTheme(darkTheme = …)` and
   `UltraTheme.colors`. Do not reintroduce hardcoded hex in screens.
2. **System bars** — `WindowCompat.getInsetsController` with
   `isAppearanceLightStatusBars/NavigationBars = !darkTheme`.
3. **Rendered site** — `ArenaUltraInjector` (see §5.1): stylesheet first
   (`arena-ultra.css`), then `arena-ultra-theme.js`, which only runs on
   `arena.ai`/`lmarena.ai`. It asks the site for its **native** theme first,
   mirrors polarity via `data-arena-theme`/`class=light|dark`, inverts only on
   mismatch, and allows one guarded reload per resolved theme (sessionStorage
   `arena-theme-sync`). Light inversion lives in `arena-ultra-theme.js` as
   `#android-app-theme`, matching the previous behaviour.

Theme assets for chrome:

- `drawable/ic_arena_logo.xml` — white mark (dark surfaces, boot overlay);
- `drawable/ic_arena_logo_light.xml` — same geometry, dark ink (light chrome).

The **launcher icon** is deliberately theme-independent (see §6). Never point
it at the theme-dependent drawables.

**Emoji policy**: emojis are **required** in `README.md` and `CHANGELOG.md`
(section headings and user-facing bullets). Do not add them to Kotlin/UI
strings, other docs, templates or release notes.
