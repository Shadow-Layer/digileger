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

Firebase is not initialized by this foundation. When a Firebase project is
created for a development environment:

1. Register an Android app in the Firebase console with application ID
   `com.digileger.app`.
2. Add the required Firebase Android configuration and SDK dependencies through
   the Gradle version catalog as part of the synchronization implementation.
3. Keep `google-services.json` local at `app/google-services.json`; it is
   ignored by Git. Do not commit Firebase configuration, service-account files,
   private keys, or credentials. Never embed privileged credentials in the
   Android app.

Room/SQLite remains the local source of truth. Firestore is intended only for
cloud synchronization and must not become the authority for local app state.
