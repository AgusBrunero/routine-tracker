# Routine Tracker

An offline Android app for creating recurring routines, logging checkboxes, numeric values and ratings, and reviewing a daily agenda. Optional reminders use local notifications and alarm access. The app supports English and Spanish, with light, dark and automatic themes.

Routine history and preferences stay on the device. Uninstalling the app removes its data. Analytics and streaks are planned.

## Recurrence

Choose weekdays in a single row or select a day number for monthly and yearly routines. If the selected monthly day does not exist, the routine falls on the last day of that month. Annual February 29 routines appear on February 28 in non-leap years. The same rule applies to reminders.

## Routine appearance

Tap the banner above the title to choose a color, an illustration or a photo. Tap a tab or swipe between tabs. The circle on the lower edge opens the icon picker. You can search in Spanish or English, including without accents. The chosen icon also appears in Routines and Agenda.

After choosing a photo with Android’s system picker, drag it inside the 3:1 frame. Pinch to zoom up to 5× or double-tap to reset. Tap ✓ to preview the crop in the editor or × to keep the previous banner. Long-press or hover over an icon button to see its action.

Saving the routine stores only the selected JPEG crop locally. To include an area outside a saved crop, choose the original again. The app does not index your library or need ongoing access to the source photo. Replacing the photo or deleting the routine removes the stored crop.

## Building and testing

Use the Gradle wrapper with Android SDK 36. The minimum supported version is Android 12 (API 31).

- Run `./gradlew testDebugUnitTest assembleDebug lintDebug` for the local checks and debug APK.
- For device tests, use `./gradlew -PisolatedDeviceTests=true connectedDebugAndroidTest`. This opts into the disposable `.verification` package with its own Room and DataStore files. Running the connected task without the flag can replace and remove the regular debug installation.
- Run `./gradlew bundleRelease` to inspect a release bundle. Generate a signed Android App Bundle in Android Studio with the original upload key before submitting it.

See the [store artwork](artwork/store-listing/README.md) for the launcher and Play icon sources.

### Real reminder tests

The isolated tests exercise the editor, agenda, preferences and actual AlarmManager deliveries. To cover both permission states on a development device, install the two APKs with `./gradlew -PisolatedDeviceTests=true installDebug installDebugAndroidTest`, then use the following commands from a shell with ADB on the path.

```sh
adb shell am start -n com.agusbrunero.routinetracker.verification/com.agusbrunero.routinetracker.MainActivity
adb shell am instrument -w com.agusbrunero.routinetracker.verification.test/androidx.test.runner.AndroidJUnitRunner
```

Run once with notifications blocked. Open the same test app again and allow notifications and exact alarms in Settings, then repeat the instrument command. Tests for the opposite permission state are skipped. Expect real notifications labelled “Test reminder” and a temporary time zone change confined to the instrumented process. Remove only the two test packages when finished.

```sh
adb uninstall com.agusbrunero.routinetracker.verification.test
adb uninstall com.agusbrunero.routinetracker.verification
```
