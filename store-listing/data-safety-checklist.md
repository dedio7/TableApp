# DailyPulse — Data Safety preparation (not a Play Console submission)

Use this as evidence for Alfredo's later Play Console review. Confirm the current Play Console questions and inspect the release artifact before answering the form.

## Data paths to disclose and verify

- **Location:** when the user enables GPS weather, the app obtains coordinates for weather lookup and sends the coordinates to Open-Meteo. If GPS is off, the user-entered city is used for lookup.
- **Calendar:** calendar events are accessed through Android Calendar Provider with permission. DailyPulse does not send event content in its own requests; the system provider may sync it according to device/account settings.
- **Photos and videos:** the user selects photo URIs or a folder through Android Photo Picker/SAF. URI references and grants are stored locally for the slideshow; DailyPulse does not upload the selected image content.
- **App activity/preferences:** widget settings, selected coins/currency, scene and layout preferences are stored locally in DataStore. Current backup rules exclude DataStore and SharedPreferences.
- **Financial info:** the Crypto widget requests public market quotes from CoinGecko using selected coin IDs and currency. It has no wallet, holdings, trading, or payment feature.
- **News and Discovery:** enabled RSS sources receive feed requests. Discovery requests public iTunes RSS using the selected storefront. No account identifier is sent by these features.
- **Media/lyrics:** LRCLIB receives the current track title and artist only when the lyrics widget is used. Media controls use Android MediaSession.
- **Quotes and links:** ZenQuotes and (for translation) MyMemory may receive quote text; Wikipedia is contacted by On This Day. A selected preset radio provider or a user-entered HTTPS stream is contacted only when playback starts. No billing SDK, in-app purchases, or tip jar is included in this RC.

## Before completing the form

- Recheck merged manifest permissions and actual release build behavior.
- Confirm all data types, purpose, optionality, retention, and third-party sharing against the current Play Console taxonomy.
- Verify that external providers' policies and network requests still match this document.
- Do not claim that third-party services collect no IP or request logs; those services have their own handling.
- Keep Buy Me a Coffee out of the app and Google Play listing. The README support section is an external developer channel only.
- Capture fresh phone/tablet screenshots for actual current UI. Existing screenshots must be checked before reuse.

This file is preparation, not a declaration submitted to Google Play.
