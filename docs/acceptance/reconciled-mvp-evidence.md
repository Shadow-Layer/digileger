# Reconciled MVP Acceptance Evidence

**Status:** Historical evidence plus 2026-12-01 rerun status

## 2026-12-01 rerun

- `npm run test:rules` passed all 7 Firestore rules tests.
- The rerun environment exposed OpenJDK 25.0.4.1 only. Gradle 8.11.1 and
  Kotlin 2.0.21 failed during Kotlin DSL evaluation with
  `IllegalArgumentException: 25.0.4.1`, so no current Gradle unit test or build
  result is claimed from this rerun.
- `app/google-services.json` was absent; no live Firebase project or App Check
  verification was attempted.
- Source and test inventory show local incident and continuity packages, but
  UI/device execution and live provider/runtime verification remain Not Verified.

## Fictional Outlook disruption demonstration

The bounded scenario uses the fictional Northstar Design workspace and a
fictional Microsoft 365 Outlook service. It demonstrates local continuity
retrieval during simulated loss of connectivity, durable recording of an
operational update, restart recovery, and acknowledgement after simulated
reconnection.

Run the automated demonstration from the repository root:

```sh
./gradlew :app:testDebugUnitTest --tests com.digileger.app.acceptance.OutlookDisruptionAcceptanceTest
```

The test seeds a previously approved Outlook record and continuity procedure
in Room, activates continuity with connectivity unavailable, records a local
update, closes and reopens the database, then delivers the persisted outbox
operation through a deterministic fake backend after validated connectivity is
restored. It verifies the local procedure and record, the pending update after
restart, the delivery identity, and removal from the pending queue after
acknowledgement. The test removes its database when complete.

This is an automated integration demonstration, not a live Outlook outage,
Microsoft Graph integration, physical airplane-mode test, or live Firestore
delivery. The backend acknowledgement is simulated. No infrastructure or
Microsoft 365 configuration is changed.

## Evidence index

The following figures are from the historical pre-IP-01/IP-02–IP-07 acceptance
run. They must not be read as a 2026-12-01 rerun total or as coverage of the
continuity-extension packages.

The final automated run passed **43 app tests and 30 domain tests**, both
debug and release lint tasks, and debug and release builds. Firestore emulator
authorization tests passed **7/7**. The lint tasks completed with warnings,
from dependency/plugin version recommendations, a missing app icon, manifest
data-extraction rules, and the Kapt/KSP recommendation; no lint errors blocked
the build.

The Android verification command was:

```sh
./gradlew :app:testDebugUnitTest :domain:test :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease
```

Lint reported 69 debug and 47 release warning entries. Firestore rules were
verified with `npm run test:rules`, and `git diff --check` passed.

| Acceptance area | Status | Evidence |
|---|---|---|
| Workspace, ledger and guided-discovery user journey | Partial | `LedgerViewModelTest`, `RoomPersistenceTest`; no device-based UI journey was available |
| Assessment findings, evidence and recommendations | Automated component coverage | `AssessmentWorkflowTest`, `AssessmentPersistenceTest`, `AssessmentViewModelTest` |
| Approved continuity retrieval and offline reserve | Automated | `ContinuityOfflineTest`, `ContinuityWorkflowTest`, `OutlookDisruptionAcceptanceTest` |
| Offline update durability and reconnect delivery | Automated with simulated connectivity and backend | `OutlookDisruptionAcceptanceTest`, `SynchronizationWorkflowTest` |
| Strict AI source selection, schema validation and uncertainty | Automated code-level coverage | `StrictAiValidationTest`, `FirebaseStrictAiAdapterTest`; runtime on supported hardware not verified |
| Inference-source telemetry | Automated code-level coverage | `FirebaseStrictAiAdapterTest`; live inference not exercised |
| Conflict preservation and human reconciliation | Automated domain coverage | `SynchronizationWorkflowTest` |
| Authentication and workspace isolation | Firestore emulator coverage | `firebase/firestore.rules.test.mjs`; live Firebase configuration and App Check enforcement not exercised |
| Debug/release compilation and lint | Passed with warnings | Full command and lint warning categories above |
| Android UI/E2E on emulator or device | Not verified | No connected device or Android emulator binary was available |

Generated Gradle test reports are under `app/build/test-results/testDebugUnitTest`
and `domain/build/test-results/test`. Firebase emulator test results are
reported by `npm run test:rules`.

## Verification limitations and architecture review

- The acceptance test uses Room and production domain workflows, but fakes the
  network state and remote acknowledgement. Live Firestore synchronization
  still requires a configured Firebase project and workspace provisioning.
- The target device was unavailable, so physical airplane mode, Compose
  rendering, Firebase App Check, and strict on-device inference could not be
  verified. The implementation must not be presented as having passed those
  runtime checks.
- The accepted scope excludes live Microsoft Graph/Outlook integration and
  autonomous service recovery. The demo records an operational observation and
  retrieves a human-approved procedure; it does not detect or repair an outage.
- The architecture retains Room as the local source of truth, domain workflows
  behind repository interfaces, and WorkManager/Firestore for controlled
  synchronization. No architectural boundary change was needed for this
  acceptance scenario.
- Local human approval remains represented by the Task 5 `local-human` actor
  and is not yet bound to the Firebase Authentication UID. Treat this as a
  local-device trust limitation; do not interpret Firebase sign-in as proof
  that approval audit records identify the signed-in person.

The limitations and architecture review above distinguish automated evidence
from runtime checks that could not be exercised.
