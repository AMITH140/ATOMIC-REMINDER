# Atomic Reminder: Focus & Habit

A lightweight Android app for daily habits, timed reminders, and deep-work focus sessions. Data stays on device. Package name: `com.avero.atomicreminder`.

## Requirements

- Android Studio Ladybug or newer
- JDK 17+
- Android SDK 36

## Open and run

1. Clone the repo and open it in Android Studio.
2. Let Gradle sync.
3. Run the `app` configuration on a device or emulator with API 26+.

Debug builds work without a release keystore.

## AdMob IDs

By default the app uses Google's official **test** AdMob IDs:

- App ID: `ca-app-pub-3940256099942544~3347511713`
- Banner unit: `ca-app-pub-3940256099942544/6300978111`

To plug in production IDs without changing code, add either of the following.

`local.properties`:

```properties
ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
ADMOB_BANNER_UNIT_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
```

Or environment variables with the same names:

```bash
export ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
export ADMOB_BANNER_UNIT_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
```

The App ID is injected through `manifestPlaceholders`. The banner unit ID is exposed as `BuildConfig.ADMOB_BANNER_UNIT_ID`.

Ads initialize only after the Google User Messaging Platform (UMP) consent flow. Create a GDPR / European regulations message in AdMob for the same App ID before shipping production ads. If consent is required and not granted, the banner slot stays collapsed.

## Release signing

Create a root `keystore.properties` file (gitignored):

```properties
storeFile=upload-keystore.jks
storePassword=your-store-password
keyAlias=upload
keyPassword=your-key-password
```

Place the keystore at the path given by `storeFile` (relative to the repo root, or an absolute path). Then build:

```bash
./gradlew bundleRelease
```

If `keystore.properties` is missing, release minification still runs and debug builds remain unaffected. Sign the unsigned AAB before uploading to Play Console, or add the properties file first.

Keep `keystore.properties`, `*.jks`, `*.keystore`, and `local.properties` out of git.

## Useful commands

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew bundleRelease
./gradlew lint
```

## Features

- Today hub for habits and reminders
- Focus timer with 25/5, 50/10, and custom sessions
- Streaks, monthly heatmap, and focus totals
- Local notifications with Complete / Snooze
- JSON backup and restore
- One adaptive banner on Today and Progress
- versionCode 3 / versionName 1.2.0, targetSdk 36
