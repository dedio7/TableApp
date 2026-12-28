# DailyPulse

DailyPulse is a modern Android application built with **Jetpack Compose** that brings together a collection of customizable dashboard widgets, real-time information feeds, and tools (weather, news, clock faces, media controls, calendar, stats, and more).

## Features

- **Widgets & Dashboards**: Weather, News Ticker, Calendar details, Battery status, Sunrise manager, and custom clock displays.
- **Clock Collection**: Analog, Binary, Digital, Flip, Nixie, Pixel, Word clocks, and Enhanced Binary clock.
- **Media & Radio**: Media controller and notification listener integration (e.g. Spotify), and radio streaming support.
- **News Reader**: Real-time RSS/news feeds and visual news widgets.
- **Inspiration & Discovery**: Daily discovery and inspiration feeds.
- **Settings & Localization**: Comprehensive settings panel, widget ordering, and localization support.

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

The privacy policy for DailyPulse is available locally in [privacy-policy/index.html](privacy-policy/index.html).

## Project Status

Current version: **1.3.4** (Active development / release hardening phase).
