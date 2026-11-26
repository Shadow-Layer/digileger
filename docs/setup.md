# Development setup

## Requirements

- JDK 17. Gradle is configured to compile source and bytecode for Java 17.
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
