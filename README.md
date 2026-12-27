# Routine Tracker

An offline Android app for creating recurring routines, logging checkboxes, numeric values and ratings, and reviewing a daily agenda. Optional reminders use local notifications and alarm access. The app supports English and Spanish, with light, dark and automatic themes.

Routine history and preferences stay on the device. Uninstalling the app removes its data. Analytics and streaks are planned.

## Building and testing

Use the Gradle wrapper with Android SDK 36. The minimum supported version is Android 12 (API 31).

- Run `./gradlew testDebugUnitTest assembleDebug lintDebug` for the local checks and debug APK.
- Use a test device or emulator for `./gradlew connectedDebugAndroidTest`. Instrumentation may replace and remove an existing debug install.
- Run `./gradlew bundleRelease` to inspect a release bundle. Generate a signed Android App Bundle in Android Studio with the original upload key before submitting it.

See the [store artwork](artwork/store-listing/README.md) for the launcher and Play icon sources.
