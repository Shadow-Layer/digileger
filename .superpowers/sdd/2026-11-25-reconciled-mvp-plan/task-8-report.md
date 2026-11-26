# Task 8 — Synchronization and Reconciliation

**Execution status:** Implementation and automated verification complete. Review findings were addressed; a fresh independent post-fix review was unavailable because the agent quota was exhausted and Traycer was disabled.

## Implementation

- Added validated connectivity state and Android network monitoring.
- Added WorkManager one-shot and periodic workers constrained to connected networks. Backend failures or unvalidated connectivity return retry while Room operations remain pending.
- Added Firestore transactional operation delivery keyed by the stable operation ID. Replays with the same payload acknowledge without another write; a reused operation ID with different content becomes a conflict.
- Added a domain synchronization workflow that acknowledges only successful deliveries and atomically preserves conflicting local/remote payloads while removing them from the pending queue.
- Added human-authorized reconciliation. It stores the chosen side, actor, and timestamp without discarding either payload, and queues the decision as a new pending operation.
- Added ledger-entry payload v2 with record identity and record metadata; normal ledger saves persist the entry and an outbox operation atomically.
- Conflict record identity is extracted from JSON, continuity, reconciliation, and ledger-entry payloads.
- `ACCEPT_REMOTE` applies a valid remote ledger-entry snapshot atomically with the resolution and its outbox operation; `KEEP_LOCAL` preserves the local entry.
- Added Room schema version 3 and migration 2→3 for persisted reconciliation decisions.
- Updated setup documentation for optional Firebase configuration.

## TDD and Validation

The initial synchronization test run failed during test compilation because the synchronization and reconciliation APIs did not exist. Tests were then implemented and run through their red/green cycle, including:

- `pendingOperationWaitsOfflineAndSynchronizesAfterReconnect`
- `backendFailureLeavesOperationPendingForRetry`
- `retryAfterLostAcknowledgementDoesNotApplyOperationTwice`
- `conflictPreservesBothPayloadsAndWaitsForHumanReconciliation`
- `reconciliationRequiresHumanApprovalAndRetainsConflictEvidence`
- `persistedReconciliationKeepsBothPayloadsAndRequiresARecordedHumanChoice`
- `savingWorkflowLedgerEntryAtomicallyQueuesPayloadWithItsRecordId`
- `acceptingRemoteLedgerConflictAppliesRemoteEntryAtomically`
- `keepingLocalLedgerConflictDoesNotApplyRemoteEntry`
- `conflictRecordIdComesFromTheLedgerRecordInAReconciliationPayload`

Final command (JDK 21, Android SDK 35):

`./gradlew :app:testDebugUnitTest :domain:test :app:assembleDebug`

Result: **BUILD SUCCESSFUL**. App tests: 37 passed; domain tests: 30 passed. Debug APK assembly passed. Earlier `--rerun-tasks` runs also passed before the final integration corrections. `git diff --check` passed.

## Limitations

- Firebase/Firestore runtime delivery was not exercised against a configured project or emulator. Cloud sync requires ignored `app/google-services.json` and the workspace rules supplied by Task 9.
- Remote ledger snapshots are applied when they use the supported `digileger-entry-v2` format. Non-ledger operation payloads remain operation-level reconciliation events; they are not projected into a ledger snapshot.
- Existing local-human approval identity remains a placeholder until the authentication/security task.
- Kapt reports its existing Kotlin 2.0→1.9 fallback; APK assembly also reports that two native libraries could not be stripped and were packaged unmodified. Both are non-fatal.
