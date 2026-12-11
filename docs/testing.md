# Testing and Quality Assurance

**Status:** Existing evidence and known gaps
**Last reconciled:** 2026-12-01

Existing evidence is summarized in
[Reconciled MVP Acceptance Evidence](acceptance/reconciled-mvp-evidence.md).

## Executed evidence

### 2026-12-01 rerun evidence

- Firestore emulator rules passed 7/7 using `npm run test:rules`.
- The environment exposed OpenJDK 25.0.4.1. Gradle 8.11.1/Kotlin 2.0.21 failed
  while parsing Java 25 in Kotlin DSL evaluation, so unit tests and assemblies
  were not rerun successfully.
- `google-services.json` was absent, so no live Firebase project test was run.
- The rerun did not assemble or execute Android UI/device tests.

### IP-01 session evidence

The 2026-11-30 implementation session used JDK 21 and Android SDK 35. It
verified incident domain tests, incident Room persistence and migration tests,
signed-out local-access policy tests, incident ViewModel tests, and the debug
APK assembly. Live Firebase, provider status, Copilot runtime, emulator UI,
and physical offline behavior remain Not Verified.

### IP-02 through IP-07 evidence

The continuity implementation added deterministic domain tests for email
impact proposals, recovery validation, task evidence, registry reuse and
readiness derivation. Room persistence tests cover restart, workspace
isolation and v3-to-v10 migration preservation. Live device UI and external
provider evidence remain Not Verified.

The acceptance record reports:

- 43 app tests and 30 domain tests passing for the recorded run.
- 7/7 Firestore emulator rule tests passing.
- Debug/release lint and assembly completing with warnings.
- Outlook disruption acceptance test passing as an automated Room/domain/demo workflow.

Do not reuse historical output as evidence of a new session.

## Test layers

- Pure domain invariants: `domain/src/test/kotlin/com/digileger/domain`.
- Android Room/ViewModel/adapters: `app/src/test/kotlin/com/digileger/app`.
- Firestore rules: `firebase/firestore.rules.test.mjs`.
- Automated acceptance: `OutlookDisruptionAcceptanceTest`.

Important invariants include workspace matching, human-only approval,
proposed/deferred lifecycle, approved document inclusion, evidence uncertainty,
strict inference source matching, context limits, operation/acknowledgement,
and conflict invariants.

## Commands

```shell
./gradlew :domain:test :app:testDebugUnitTest
./gradlew :app:lintDebug :app:lintRelease
./gradlew :app:assembleDebug :app:assembleRelease
npm ci
npm run test:rules
```

## Not Verified

- Android UI end-to-end on emulator/device.
- Live Firebase Auth.
- Live App Check enforcement.
- Live Firestore synchronization/conflicts.
- Strict on-device AI on supported hardware.
- Strict cloud AI against project/model.
- Physical airplane mode/restart.
- Live WorkManager scheduling/retry.
- Security/backup threat testing.
