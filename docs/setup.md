# Development setup

**Status:** Current repository setup
**Last reconciled:** 2026-12-01

## Repository modules

- `domain` - pure Kotlin domain entities, invariants, use cases, and repository contracts.
- `app` - Android UI, Room adapters, Firebase adapters, authentication, App Check, and synchronization.
- `firebase` - Firestore rules and emulator tests.
- `docs` - product and operational documentation.

## Requirements

- JDK for Gradle. `domain` uses JVM toolchain 21. Android app source and bytecode compatibility are Java 17.
- The repository's original development target is JDK 21. The rerun environment exposes OpenJDK 25.0.4.1 and Gradle 8.11.1/Kotlin 2.0.21 currently fail while evaluating Kotlin DSL with `IllegalArgumentException: 25.0.4.1`. Do not interpret this as a successful build; install or select JDK 21/17 as supported by the local toolchain before rerunning Gradle.
- The repository's Gradle wrapper is Gradle 8.11.1.
- Android Studio with Android SDK Platform 35 and Android SDK Build-Tools
  installed. Set `ANDROID_HOME` or `ANDROID_SDK_ROOT` to the SDK location, or
  use Android Studio's SDK configuration.
- An Android emulator using API 26 or newer, or a physical Android device using
  API 26 or newer with developer options and USB debugging enabled.
- Node.js 20 or newer and npm for Firestore emulator rules tests.

The app's `minSdk` is 26; `compileSdk` and `targetSdk` are pinned to 35.
Gradle itself is pinned by the repository wrapper.

## Build and test

From the repository root:

```shell
./gradlew clean
./gradlew :domain:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

To build the release APK without claiming deployment readiness:

```shell
./gradlew :app:assembleRelease
```

To run the modules/lint used by the acceptance evidence:

```shell
./gradlew :app:lintDebug :app:lintRelease
npm ci
npm run test:rules
```

To install the debug build on a connected emulator or device:

```shell
./gradlew installDebug
```

On Windows, use `gradlew.bat` with the same task names.

## Repository setup

```shell
git clone <repository-url>
cd digileger
./gradlew tasks
```

No application-level environment variables are required for local-only use.
The Google Services plugin is absent from activation unless
`app/google-services.json` exists.

## Individual module builds

```shell
./gradlew :domain:build
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Android source compatibility is Java 17. The domain JVM toolchain is 21, so a
developer can have JDK 21 available even though Android compilation targets
Java 17 bytecode. The repository currently does not add a toolchain for the app.

## Clean and rebuild

```shell
./gradlew clean
./gradlew :domain:test :app:testDebugUnitTest :app:assembleDebug
```

Remove no repository source or build configuration to clear dependencies.
Android Studio SDK configuration and Gradle cache state are the normal local
recovery points.

## Debugging common failures

- `SDK location not found`: set `ANDROID_HOME` or `ANDROID_SDK_ROOT`, or configure
  the Android SDK in Android Studio.
- `Google services`/`google-services.json` warning: expected until Firebase is
  configured; it does not block local-only use.
- JDK compatibility error: verify the Gradle launcher JDK and Android
  source/target levels above.
- Emulator/device unavailable: automated tests and builds can still run, but
  UI and physical AI/sync behavior remain Not Verified.
- Firestore emulator test failure: run `npm ci`, ensure Java/ports are available,
  and rerun `npm run test:rules`.
- App starts but synchronization does not run: verify sign-in, workspace
  membership/provider grant, validated network, and Firebase App Check.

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

## Firebase authentication and workspace authorization

Enable the Email/Password provider in Firebase Authentication. When a Firebase
configuration is present, the app requires an account before opening the
workspace; without Firebase configuration it remains local-only. Creating an
account does not grant workspace access.

Provision authorization records through a trusted administrative process, not
from the Android client:

- `workspaces/{workspaceId}/members/{uid}` with `role: "owner"` or
  `role: "member"` grants workspace synchronization access.
- `workspaces/{workspaceId}/provider_grants/{providerUid}` with
  `status: "approved"` and `permissions: ["read"]` or
  `permissions: ["read", "write"]` grants customer-approved provider access.
  Write access also permits reads because idempotent synchronization checks
  the existing operation before creating it.

Client writes to membership and provider-grant documents are denied. Firestore
rules are deny-by-default and restrict synchronization operations to the
workspace in their document path; operations are create-only and immutable.
Deploy the rules with:

```shell
npm ci
npm run test:rules
npx firebase deploy --only firestore:rules --project your-project-id
```

The debug build uses the Firebase App Check debug provider; register its
generated debug token in the Firebase console for local development. Release
builds use Play Integrity. Configure the Android app in App Check and enforce
App Check for Cloud Firestore before production use. Enable App Check enforcement
for every backend product used by the project where the product supports it.
The Firestore emulator does not enforce App Check, so emulator tests verify
Firestore authorization rules only. App Check enforcement still requires a
configured Firebase project and a suitable device/build.
