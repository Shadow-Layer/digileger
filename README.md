# DigiLedger

DigiLedger is a native Android application built with Kotlin and Jetpack Compose.
The initial repository foundation includes a single Android app module and a
placeholder Compose navigation destination.

## Get started

See [docs/setup.md](docs/setup.md) for JDK and Android SDK requirements, Firebase
configuration guidance, and build/run instructions.

```shell
./gradlew clean assembleDebug testDebugUnitTest
```

The local database (Room/SQLite) is intended to remain the source of truth.
Firestore is reserved for cloud synchronization; synchronization is not
implemented in this foundation.
