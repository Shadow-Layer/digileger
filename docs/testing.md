# Testing and Quality Assurance

**Status:** Existing evidence and known gaps

Existing evidence is summarized in
[Reconciled MVP Acceptance Evidence](acceptance/reconciled-mvp-evidence.md).

## Executed evidence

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
