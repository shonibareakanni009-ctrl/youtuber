# Youtuber

Youtuber is a lightweight Android WebView app that provides a custom launcher screen for YouTube mobile, the regular YouTube website, and YouTube Music.

## Compatibility

- Minimum Android version: **Android 7.0 (API 24)**
- Compile SDK: **36**
- Target SDK: **35**
- Language: Kotlin
- Build system: Gradle 8.13 + Android Gradle Plugin 8.13.2
- No third-party runtime libraries
- Native Android UI; no JavaScript injection or JavaScript bridge

## What it does

- Opens `https://m.youtube.com/` by default from the YouTube card.
- Opens `https://www.youtube.com/` from the desktop-site shortcut.
- Opens `https://music.youtube.com/` from the YouTube Music card.
- Displays websites in Android's native `WebView` component.
- Supports browser back/forward, refresh, home navigation, cookies, DOM storage, and full-screen HTML5 video playback.
- Uses the device's installed Android System WebView provider; it does not bundle a separate browser engine.

## No injected scripts

The app does not inject JavaScript, evaluate custom JavaScript, add a JavaScript bridge, or modify YouTube's pages. JavaScript is enabled in WebView because YouTube's own website needs it to render and operate.

## Important Android 7 note

The app's minimum SDK is Android 7, but that does not guarantee every current YouTube page or video format will work on every Android 7 device. WebView uses the browser engine supplied by the device. On older phones, update **Android System WebView** and/or **Chrome** from the Play Store when updates are available. Google sign-in and some YouTube features may also be restricted in embedded browsers by Google's security checks.

## Build locally

Install JDK 17, Android SDK Platform 36, Android Build Tools 36.0.0, and Gradle 8.13. Then run:

```bash
gradle --no-daemon :app:assembleDebug
```

The debug APK is created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Open the project folder in Android Studio and allow it to sync using the same Gradle and Android SDK versions.

## GitHub Actions

`.github/workflows/android-build.yml` builds the debug APK on pushes to `main`, pull requests to `main`, and manual workflow dispatch. Each successful run uploads an artifact named **Youtuber-debug-APK** for 30 days.

## Project layout

```text
Youtuber/
├── .github/workflows/android-build.yml
├── app/
│   ├── src/main/AndroidManifest.xml
│   ├── src/main/java/app/youtuber/mobile/
│   │   ├── MainActivity.kt
│   │   └── BrowserActivity.kt
│   └── src/main/res/
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## Known limitations

- Playback and site compatibility depend on the Android System WebView provider installed on the device. Android 7 support is a minimum-OS target, not a guarantee that current YouTube features will work on every older WebView build.
- Google may restrict sign-in from embedded WebViews.
- Background audio, downloads, offline playback, and ad-blocking are not implemented. The app does not bypass YouTube subscriptions, ads, DRM, or regional restrictions.

## Branding

Youtuber is an independent third-party browser app. It is not affiliated with, endorsed by, or sponsored by YouTube or Google. YouTube and YouTube Music are trademarks of Google LLC.

## Status
[![Android APK](https://github.com/shonibareakanni009-ctrl/youtuber/actions/workflows/android-build.yml/badge.svg)](https://github.com/shonibareakanni009-ctrl/youtuber/actions/workflows/android-build.yml)
