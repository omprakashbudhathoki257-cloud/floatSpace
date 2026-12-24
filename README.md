# FloatSpace

FloatSpace is a small Android launcher for opening installed apps with Android's native floating-window launch request. It provides a movable overlay bubble, app search, favorites, recent apps, and a clear compatibility view.

## Important limitation

Android and ColorOS own external application windows. FloatSpace can request a window size with the public `ActivityOptions.setLaunchBounds()` API, but it cannot force an app to be freeform. Instagram, YouTube, and other apps may open floating, split-screen, or fullscreen depending on the OPPO device policy and each app's own configuration. FloatSpace reports the request honestly and never pretends that a fullscreen launch was floating.

## Features

- Real overlay bubble backed by a foreground service.
- Drag the bubble; its position is remembered.
- Bubble size and opacity controls.
- Launcher-app discovery through Android's normal launcher query (no `QUERY_ALL_PACKAGES`).
- Search, favorites, and recently launched apps.
- Native launch-bounds request using `setLaunchBounds()`.
- Light/dark theme and clear permission/error feedback.
- GitHub Actions workflows for a downloadable debug APK and tag-based release APK.

## Device requirements

- Android 8.0 (API 26) or newer.
- OPPO/ColorOS 14 is supported as a target environment, but floating behavior remains system- and app-dependent.
- The app must be allowed to appear on top of other apps for the bubble.

## Install the APK without Android Studio

1. Open the repository's **Actions** tab on GitHub and select **Build FloatSpace APK**.
2. Open the newest successful run and download the `FloatSpace-debug-apk` artifact. GitHub may require you to be signed in.
3. Unzip the download on your phone or computer and open `app-debug.apk` on the phone.
4. If Android asks, allow the browser or file manager to install unknown apps, then install FloatSpace.
5. Open FloatSpace, allow notifications, and turn on **Floating bubble**. Android will open the overlay-permission page; enable FloatSpace there and return to the app.

For a tag such as `v1.0.0`, the **Release FloatSpace APK** workflow attaches an APK to a GitHub Release instead. A first debug APK is suitable for personal installation. A public/distributable release should be built with a persistent signing key stored in GitHub Actions secrets; never commit the key or password to this repository.

## Using FloatSpace

Open **Apps**, search for an installed app, and tap its row or launch icon. The request uses sensible bounds for the current display. If ColorOS opens the app fullscreen, that app/device combination does not expose a usable freeform result through the public API. Use the **Compatibility** page for the exact limitation.

The bubble can be enabled or disabled on the home page or under Settings. On some phones, battery optimization may stop a foreground bubble service; if prompted, allow FloatSpace background activity in the phone's battery settings.

## Updating

Download and install a newer APK over the existing app. Keep the same signing key for release builds so Android accepts updates without uninstalling the old version. Debug builds from a different signing environment may require uninstalling the previous debug build first.

## Troubleshooting

**The bubble does not appear:** confirm overlay access in Android Settings and that the switch is enabled in FloatSpace. Also check notification and battery/background restrictions.

**An app opens fullscreen:** this is expected for unsupported app/device combinations. FloatSpace cannot use root, hidden APIs, private OPPO APIs, or screen mirroring to override Android's decision.

**An app is missing:** FloatSpace lists apps with a normal launcher activity. Apps without a public launcher entry are intentionally not shown.

**The APK cannot install:** remove an older build signed by a different key, or download the complete APK artifact again. On a managed phone, installation of unknown apps may be blocked by device policy.

## Project layout

- `app/src/main/java/com/floatspace/app/` — Compose UI, DataStore settings, app discovery, bubble service, and launch engine.
- `.github/workflows/android-build.yml` — debug build and artifact upload on pushes to `main`.
- `.github/workflows/release.yml` — release APK attached when a `v*` tag is pushed.
