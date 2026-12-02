# Youtuber

Youtuber is a lightweight Android WebView app with a custom home screen for YouTube mobile, YouTube desktop, and YouTube Music.

## Compatibility

- Minimum Android version: **Android 7.0 (API 24)**
- Compile SDK: **36**
- Target SDK: **35**
- Language: Kotlin
- Build system: Gradle 8.13 + Android Gradle Plugin 8.13.2
- No third-party runtime libraries
- Native Android UI and Android's installed WebView engine

## Features

- Custom home screen with YouTube, YouTube Music, and desktop-site shortcuts.
- Local bookmarks and recently visited pages.
- Continue-browsing shortcut for the last visited page.
- Persistent WebView cookies and website storage, plus WebView state restoration across activity recreation.
- HTML5 video full-screen support, with an app-level exit control and Android Back handling.
- Browser back, forward, refresh, home, bookmarks, history, and settings controls.
- Device-default, desktop, and custom user-agent options.
- System, light, and dark app themes.
- Offline and page-load error screen with a retry action.
- Optional downloads for normal downloadable file links exposed by websites, using Android DownloadManager and an app-specific Downloads folder.
- Download support does **not** extract or download YouTube video/audio streams, bypass DRM, subscriptions, ads, or regional restrictions.

## No injected scripts

Youtuber does not inject JavaScript, evaluate custom JavaScript, add a JavaScript bridge, or modify YouTube's pages. JavaScript is enabled in WebView because YouTube's own website requires it to render and operate.

## Android 7 note

The app's minimum SDK is Android 7.0. This does not guarantee every current YouTube page or video format will work on every Android 7 device. WebView uses the browser engine supplied by the device. Updating **Android System WebView** or **Chrome**, when updates are available for the phone, can improve compatibility. Changing the user-agent only changes the browser identity sent to websites; it does not update the underlying WebView engine.

Some Google sign-in flows or site features may restrict embedded browsers. That is controlled by Google and the website, not by Youtuber.

## Local data and privacy

Bookmarks, history, theme preferences, user-agent preferences, and the last visited page are stored locally in the app's private preferences. Android automatic app backup is disabled. Website cookies and local storage are maintained by Android WebView. The app does not upload this information to a Youtuber server.

Downloaded files are saved in the app-specific external Downloads directory managed by Android DownloadManager. They may be removed when the app is uninstalled.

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
│   │   ├── AppPrefs.kt
│   │   ├── BrowserActivity.kt
│   │   ├── BrowserDataStore.kt
│   │   ├── LibraryActivity.kt
│   │   ├── MainActivity.kt
│   │   └── SettingsActivity.kt
│   └── src/main/res/
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## Known limitations

- Playback and website compatibility depend on the Android System WebView provider installed on the phone.
- Full-screen playback depends on the web page's own HTML5 player and WebView support.
- Download handling is for regular file downloads initiated by a website. It is not a YouTube video downloader.
- Background audio, offline YouTube playback, video extraction, and ad-blocking are not implemented.

## Branding

Youtuber is an independent third-party browser app. It is not affiliated with, endorsed by, or sponsored by YouTube or Google. YouTube and YouTube Music are trademarks of Google LLC.
