# DigiLedger

DigiLedger is a native Android application built with Kotlin and Jetpack Compose.
It provides a workspace-scoped manual ledger for services, providers, assets,
processes, dependencies, and readiness information, backed by local Room storage.
Discovery is user-entered and never scans external systems.

## Get started

See [docs/setup.md](docs/setup.md) for JDK and Android SDK requirements, Firebase
configuration guidance, and build/run instructions.

```shell
./gradlew clean assembleDebug testDebugUnitTest
```

The local database (Room/SQLite) is the source of truth. Firestore is reserved
for future cloud synchronization; external integrations are not enabled in the
current workflow.
