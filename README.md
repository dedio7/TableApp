# DailyPulse

DailyPulse is a modern Android application built with **Jetpack Compose** that brings together a collection of customizable dashboard widgets, real-time information feeds, and tools (weather, news, clock faces, media controls, calendar, stats, and more).

## Features

- **Desk and bedside dashboard**: Scenes for morning, work, night, and weekend, with clock, weather, calendar, and glanceable widgets.
- **Appearance**: Original animated Aurora, other atmospheres, and an optional slideshow of locally selected photos.
- **Widgets**: News ticker with slow, normal, and fast speeds; calendar agenda; local weather; live cryptocurrency quotes; media controls; quotes; and Discovery picks.
- **Clock collection**: Analog, Binary/BCD, Digital, Flip, Nixie, Pixel, and Word clock styles.
- **Media and radio**: Android media controls and optional web radio streams.
- **Dashboard layout**: Reorder widgets from the dashboard with accessible move-up and move-down controls.

## Screenshots

Screenshots of the application are available in the [store-listing](store-listing/) directory:
- [Screenshot 1](store-listing/screenshot_1.png)
- [Screenshot 2](store-listing/screenshot_2.png)
- [Screenshot 3](store-listing/screenshot_3.png)

## Requirements & Local Build

- **Android Studio** (Koala / Ladybug or newer)
- **JDK 17**
- **Android SDK** (compileSdk 36, minSdk 21)
- **Gradle** 9.x (via Gradle Wrapper)

To build a debug APK locally:
```bash
./gradlew assembleDebug
```

To run unit tests:
```bash
./gradlew testDebugUnitTest
```

## Privacy & Policy

The privacy policy for DailyPulse is available locally in [privacy-policy/index.html](privacy-policy/index.html). It describes direct requests to Open-Meteo, CoinGecko, iTunes RSS, public news feeds, and other optional widget services. Calendar data and selected local photo content stay on-device; DailyPulse has no user account or developer-operated content backend.

## Support DailyPulse (outside the app)

### Italiano

Se DailyPulse ti è utile, puoi lasciare un contributo volontario. Il supporto non sblocca funzioni né cambia l’esperienza nell’app.

https://buymeacoffee.com/dedio78

### English

If DailyPulse is useful to you, you can leave a voluntary contribution. Support does not unlock features or change the in-app experience.

https://buymeacoffee.com/dedio78

This support option is documented here for external channels only; it is not linked from the Android app or the Google Play listing.

## Project Status

Current version: **1.3.4** (Active development / release hardening phase).
