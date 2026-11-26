# Development setup

## Requirements

- JDK 17. Gradle is configured to compile source and bytecode for Java 17.
- Android Studio with Android SDK Platform 35 and Android SDK Build-Tools
  installed. Set `ANDROID_HOME` or `ANDROID_SDK_ROOT` to the SDK location, or
  use Android Studio's SDK configuration.
- An Android emulator using API 26 or newer, or a physical Android device using
  API 26 or newer with developer options and USB debugging enabled.

The app's `minSdk` is 26; `compileSdk` and `targetSdk` are pinned to 35.
Gradle itself is pinned by the repository wrapper.

## Build and test

From the repository root:

```shell
./gradlew clean assembleDebug testDebugUnitTest
```

To install the debug build on a connected emulator or device:

```shell
./gradlew installDebug
```

On Windows, use `gradlew.bat` with the same task names.

## Firebase configuration

Cloud synchronization requires a Firebase project and a matching Android app
with application ID `com.digileger.app`. Keep its `google-services.json` at
`app/google-services.json`; the Google Services Gradle plugin is enabled only
when that file exists. The file is ignored by Git. Do not commit Firebase
configuration, service-account files, private keys, or credentials, and never
embed privileged credentials in the Android app.

WorkManager waits for a connected network and retries operations when Firestore
is unavailable. Until Firebase is configured, local records and the Room
outbox remain usable and pending operations are retained. Apply the workspace
access rules before using a configured Firestore project.

Room/SQLite remains the local source of truth. Firestore stores idempotent
operation deliveries for synchronization and must not become the authority for
local app state.
