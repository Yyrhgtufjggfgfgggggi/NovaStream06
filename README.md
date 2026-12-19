# NovaStream 0.6.0

Android IPTV player source project built with Kotlin, Jetpack Compose and AndroidX Media3.

## Owner profile
- Name: YOUCEF
- Telegram: @Y_fvv
- Email: not configured

## Features in this source version
- Independent dark/aqua NovaStream interface
- Add and remove user-owned M3U/M3U8 playlist sources in the app
- Playlist source list saved locally on the device
- M3U channel parsing, including `group-title` categories
- Category filters and channel search
- Favorites tab and counters
- Embedded AndroidX Media3 playback view
- Owner/about screen
- Loading, empty and error states with retry

## Privacy and authorization
No third-party playlist credentials or preset subscription URLs are bundled. Add only playlist URLs and streams you are authorized to use. Playlist URLs are stored locally in the app's private SharedPreferences. This project does not connect to PrimeTV private servers, reuse its private APIs, or bypass access controls.

## Build status
This is an Android Studio source project, not an APK. It has not been compiled or run in this environment. Playback depends on provider availability, stream format, codecs, and device support.

## Build
Open the `NovaStream` directory in Android Studio, sync Gradle, then select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
