# IP-01 Emergency Incident Intake Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add an offline-first, workspace-scoped incident intake for a failing business service and hand the saved incident into a linked assessment without requiring Firebase sign-in.

**Architecture:** Add typed incident workflows to the pure Kotlin domain and persist incidents in Room with an explicit v3→v4 migration. Reuse the current Compose/ViewModel/repository structure, make local mode available when Firebase is configured but the user is signed out, and retain cloud authorization as a separate authenticated membership check.

**Tech Stack:** Kotlin/JVM 21 domain; Android Kotlin/Compose targeting Java 17 and API 26+; Room 2.6.1; Firebase Auth/Firestore adapters already in the repository; JUnit 4 and Robolectric.

**Spec:** `docs/superpowers/specs/2026-11-30-ip01-emergency-intake-design.md`

## Global Constraints

- Emergency intake must be local-first.
- Local persistence is authoritative for the local-first workflow.
- Firebase authentication does not automatically grant workspace access.
- Cloud operations require valid authentication, independently verified workspace membership, and appropriate permissions.
- Keep the application functional without Firebase and AI connectivity.
- Never request passwords or service credentials; do not store secrets in ordinary business records.
- Minimize diagnostic information, AI context, logs, and unrelated workspace data.
- Do not send information to an AI service in IP-01.
- Keep AI-generated suggestions separate from approved business records.
- Existing local-human approval may remain for local operations; it is not verified Firebase identity.
- New synchronized operations, if added, must use stable IDs, explicit schema versions, idempotency, workspace isolation, explicit conflicts, and human resolution. Do not introduce silent last-write-wins behavior.
- Enable Room schema export; preserve the current v3 schema with explicit migrations and no destructive migration.
- Test migration preservation, relationship integrity, workspace isolation, offline persistence, and synchronization compatibility.
- Report automated/local test evidence separately from live Firebase, provider, AI-runtime, device, and demonstrated evidence.

## Review Focus

- **Firebase configured, user signed out:** local workspace and incident capture remain reachable, while cloud sync is unavailable. Test in Task 3.
- **Partially completed diagnostic report:** optional unknown/skipped fields do not prevent save or handoff. Test in Task 1 and Task 4.
- **Contradictory or ambiguous diagnostic signals:** cause remains Unknown with an explanation rather than a confident false diagnosis. Test in Task 1.
- **Cross-workspace incident/assessment identifiers:** persistence and links cannot disclose or attach another workspace's data. Test in Task 2.
- **Migration from the actual v3 schema:** existing records and relationships survive the upgrade without fallback/destructive migration. Test in Task 2.

---

## File map

| File | Responsibility |
|---|---|
| `domain/src/main/kotlin/com/digileger/domain/IncidentWorkflow.kt` | Incident types, diagnostic follow-up selection, provisional deterministic classification, create workflow, and repository contract. |
| `domain/src/main/kotlin/com/digileger/domain/Domain.kt` | Add optional incident linkage to `Assessment`; retain existing assessment semantics. |
| `domain/src/test/kotlin/com/digileger/domain/IncidentWorkflowTest.kt` | Incomplete-report validation, follow-up selection, conservative cause classification, and create workflow tests. |
| `app/src/main/kotlin/com/digileger/app/data/local/Entities.kt` | Workspace-scoped incident Room entity and any minimal converters. |
| `app/src/main/kotlin/com/digileger/app/data/local/AssessmentEntities.kt` | Workspace-scoped incident-to-assessment link entity with composite foreign keys. |
| `app/src/main/kotlin/com/digileger/app/data/local/LocalDaos.kt` | Incident and assessment-link DAO queries, all workspace-scoped. |
| `app/src/main/kotlin/com/digileger/app/data/local/IncidentPayload.kt` | Versioned encoding/decoding of optional diagnostic fields and affected activity values. |
| `app/src/main/kotlin/com/digileger/app/data/local/IncidentRepository.kt` | Room implementation of the incident repository and atomic local incident save. |
| `app/src/main/kotlin/com/digileger/app/data/local/LocalDatabase.kt` | Register new entities and schema version 4; enable schema export. |
| `app/src/main/kotlin/com/digileger/app/data/local/AssessmentMigrations.kt` | Explicit `MIGRATION_3_4`, preserving all existing v3 records. |
| `app/src/main/kotlin/com/digileger/app/DigiLedgerApplication.kt` | Register migration, incident repository, and ViewModel factory. |
| `app/build.gradle.kts` | Configure Room KAPT schema export to `app/schemas`. |
| `app/schemas/com.digileger.app.data.local.LocalDatabase/3.json` | Generated baseline snapshot of the existing v3 schema. |
| `app/schemas/com.digileger.app.data.local.LocalDatabase/4.json` | Generated schema for v4. |
| `app/src/test/kotlin/com/digileger/app/data/local/IncidentPersistenceTest.kt` | Round-trip, offline/restart, relation integrity, workspace isolation, v3 migration preservation, and no unintended outbox behavior. |
| `app/src/main/kotlin/com/digileger/app/data/security/FirebaseWorkspaceAuthorization.kt` | Add a local/cloud access-capability policy while retaining current cloud authorization checks. |
| `app/src/main/kotlin/com/digileger/app/feature/auth/FirebaseAuthenticationGate.kt` | Offer a clear continue-locally path when Firebase is configured and no user is signed in. |
| `app/src/test/kotlin/com/digileger/app/data/security/FirebaseAuthorizationPolicyTest.kt` | Pin local access while signed out and keep cloud access dependent on authentication/authorization. |
| `app/src/main/kotlin/com/digileger/app/feature/incident/IncidentViewModel.kt` | Intake state, validation messages, persistence call, and assessment handoff. |
| `app/src/main/kotlin/com/digileger/app/feature/incident/IncidentViewModelFactory.kt` | Construct incident ViewModel using the repository contract. |
| `app/src/main/kotlin/com/digileger/app/feature/incident/IncidentScreen.kt` | Compose intake screen with skippable targeted diagnostic fields and provisional cause explanation. |
| `app/src/test/kotlin/com/digileger/app/feature/incident/IncidentViewModelTest.kt` | ViewModel validation, saving, incomplete reports, and handoff tests. |
| `app/src/main/java/com/digileger/app/MainActivity.kt` | Register incident route and optional incident context for assessment; preserve existing routes. |
| `app/src/main/kotlin/com/digileger/app/feature/ledger/LedgerScreens.kt` | Add an emergency-report entry point to ledger overview. |
| `app/src/main/kotlin/com/digileger/app/feature/assessment/AssessmentViewModel.kt` | Create an assessment linked to an incident when launched from intake. |
| `app/src/main/kotlin/com/digileger/app/feature/assessment/AssessmentScreen.kt` | Display linked incident context without implying IP-02 impact inference exists. |
| `app/src/main/kotlin/com/digileger/app/data/local/AssessmentRepositories.kt` | Persist and load optional incident-assessment link atomically and validate workspace identity. |
| `docs/{product,architecture,data-model,security,offline-sync,testing,traceability,limitations}.md` | Reconcile current documentation with implemented IP-01 behavior and explicit unverified boundaries. |
| `README.md` | Update the product summary and implemented-capability list without overstating live integrations. |

## Interfaces

### Domain output

In `IncidentWorkflow.kt`, define:

- `IncidentServiceCategory { EMAIL, OTHER }`
- `AffectedUserScope { SINGLE_USER, MULTIPLE_USERS, UNKNOWN }`
- `IncidentIntermittency { INTERMITTENT, COMPLETE, UNKNOWN }`
- `IncidentDiagnosticClue { AUTHENTICATION_ERROR, RECENT_CONFIGURATION_CHANGE }`
- `IncidentCause { PROVIDER_WIDE, ACCOUNT_AUTHENTICATION, CONFIGURATION, NETWORK, DEVICE_SPECIFIC, UNKNOWN }`
- `IncidentReport(serviceCategory: IncidentServiceCategory, providerName: String?, reportedFailure: String, approximateStartTimeMillis: Long?, affectedUserScope: AffectedUserScope, affectedUserDetails: String?, severity: FindingSeverity, affectedActivities: List<String>?, otherInternetServicesAvailable: Boolean?, intermittency: IncidentIntermittency, sameAccountWorksOnAnotherDevice: Boolean?, diagnosticClues: List<IncidentDiagnosticClue>?)`. Default omitted scope/severity/intermittency to `UNKNOWN`; null optional answers remain null.
- `IncidentCauseAssessment(cause: IncidentCause, explanation: String, provenance: Provenance = Provenance.SYSTEM, verification: Verification = Verification.PROPOSED)`.
- `Incident(record: LedgerRecord, report: IncidentReport, causeAssessment: IncidentCauseAssessment, createdAtMillis: Long, updatedAtMillis: Long, reportedByActorId: RecordId)`. New incident records use `Provenance.USER`, `Verification.UNVERIFIED`, `Freshness.UNKNOWN`, and `RecordState.ACTIVE`; local actor ID is `RecordId("local-device-user")` and is not a Firebase identity.
- `IncidentRepository.save(incident: Incident): Unit`, `find(workspaceId: WorkspaceId, incidentId: RecordId): Incident?`, and `incidents(workspaceId: WorkspaceId): List<Incident>`.
- `ClassifyIncidentCauseUseCase.execute(report: IncidentReport): IncidentCauseAssessment`.
- `CreateIncidentUseCase.execute(workspaceId: WorkspaceId, report: IncidentReport): Incident`, with constructor parameters `repository: IncidentRepository`, `idGenerator: () -> RecordId`, `clock: () -> Long`, and `actorId: RecordId = RecordId("local-device-user")`.
- A typed `IncidentFollowUpQuestion` and `IncidentFollowUpSelector.questions(report: IncidentReport): List<IncidentFollowUpQuestion>` that returns only unanswered questions relevant to the current answers.
- `AccessCapabilities(localAccessAvailable: Boolean, authenticatedCloudIdentityAvailable: Boolean)` from `resolveAccessCapabilities(firebaseConfigured: Boolean, userId: String?): AccessCapabilities`; membership and role authorization remain separately checked by `FirebaseWorkspaceAuthorization.canSynchronize`.

In `Domain.kt`, add `incidentId: RecordId? = null` to `Assessment`; existing call sites remain source-compatible.

### Persistence output

- Store incidents under composite workspace/ID identity.
- Keep the assessment association in a separate `IncidentAssessmentLinkEntity` keyed by `(workspaceId, assessmentId)` and foreign-keyed to both the incident and assessment composite keys. An incident may link to more than one assessment; an assessment links to at most one incident.
- `RoomAssessmentRepository.saveAssessment` must validate any `Assessment.incidentId` in the same workspace and persist the assessment and link in one Room transaction. A null incident ID preserves existing assessment behavior.
- IP-01 does **not** enqueue a new cloud operation. It remains local until a later package explicitly implements incident synchronization; this avoids introducing an unreviewed payload/application contract.
- `IncidentPayload` uses an explicit `digileger-incident-v1` marker and round-trips optional values without converting absent answers to defaults.

### UI output

- `IncidentUiState(workspaceId: WorkspaceId?, isSaving: Boolean, savedIncident: Incident?, followUpQuestions: List<IncidentFollowUpQuestion>, errorMessage: String?)`.
- `IncidentViewModel.save(report: IncidentReport): Boolean` returns whether the asynchronous save was accepted for execution and publishes the saved incident/error through `StateFlow`.
- Successful save calls `onContinueToAssessment(incidentId)` from the screen.
- `AssessmentViewModel.createAssessment(title, incidentId: RecordId? = null)` preserves the existing no-incident path.
- The signed-out Firebase gate presents both sign-in and “Continue locally” choices. Cloud worker/auth behavior remains unchanged and continues to require independently verified workspace authorization.

---

### Task 1: Define incident domain workflow

**Files:**
- Create: `domain/src/main/kotlin/com/digileger/domain/IncidentWorkflow.kt`
- Modify: `domain/src/main/kotlin/com/digileger/domain/Domain.kt`
- Test: `domain/src/test/kotlin/com/digileger/domain/IncidentWorkflowTest.kt`

**Interfaces:**
- Consumes: Existing `LedgerRecord`, `WorkspaceId`, `RecordId`, `Provenance`, `Verification`, and `FindingSeverity`.
- Produces: The incident types and exact workflow signatures in the Interfaces section; later tasks must not duplicate the cause classifier or report validation.

- [x] **Step 1: Write failing domain tests**

Add tests named:

- `createIncidentAcceptsIncompleteReportAndPreservesUnknownAnswers`
- `causeClassifierIdentifiesNetworkProviderAccountConfigurationAndDeviceSignals`
- `causeClassifierReturnsUnknownForSkippedOrContradictorySignals`
- `followUpQuestionsIncludeOnlyRelevantMissingAnswers`
- `createIncidentRejectsBlankWorkspaceAndFailureDescription`
- `createIncidentSetsProposedSystemCauseAndTimestamps`

Assert that omitted optional fields stay `null`/`UNKNOWN`, every cause remains `Verification.PROPOSED` with `Provenance.SYSTEM`, a nonblank explanation accompanies all cause results, and report text/category/provider are not rewritten as confirmed ledger facts.

- [x] **Step 2: Run the domain test and verify it fails**

Run: `./gradlew :domain:test --tests com.digileger.domain.IncidentWorkflowTest`

Expected: compilation/test failure because incident types and workflows do not yet exist.

- [x] **Step 3: Implement typed report, classifier, follow-up selector, repository contract, and create use case**

Use this rule precedence: if other internet services are unavailable while multiple users are affected, or that signal conflicts with an authentication/configuration clue, return Unknown; otherwise unavailable internet maps to network. If both authentication and configuration clues are present, return Unknown. A single explicit authentication/configuration clue maps to its corresponding provisional cause. Multiple affected users plus available internet maps to provider-wide. A single affected user plus available internet and the same account working on another device maps to device-specific. Conflicting or insufficient signals return Unknown with an explanation.

- [x] **Step 4: Run domain tests**

Run: `./gradlew :domain:test`

Expected: all domain tests pass, including the new incident workflow tests.

### Task 2: Persist incidents and migrate Room v3 safely

**Files:**
- Create: `app/src/main/kotlin/com/digileger/app/data/local/IncidentPayload.kt`
- Create: `app/src/main/kotlin/com/digileger/app/data/local/IncidentRepository.kt`
- Create: `app/src/test/kotlin/com/digileger/app/data/local/IncidentPersistenceTest.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/data/local/Entities.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/data/local/AssessmentEntities.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/data/local/LocalDaos.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/data/local/LocalDatabase.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/data/local/AssessmentMigrations.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/data/local/AssessmentRepositories.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/DigiLedgerApplication.kt`
- Modify: `app/build.gradle.kts`
- Create: generated Room schema snapshots for versions 3 and 4 under `app/schemas/com.digileger.app.data.local.LocalDatabase/`.

**Interfaces:**
- Consumes: Task 1 incident domain contract.
- Produces: `RoomIncidentRepository(LocalDatabase)` implementing `IncidentRepository`; `MIGRATION_3_4`; schema snapshots; assessment-link persistence.

- [x] **Step 1: Enable schema export and generate the unchanged v3 snapshot**

Configure the existing Room compiler to export schemas into `app/schemas`, set `LocalDatabase.exportSchema = true`, and run the existing app compile/test task before changing entities.

Run: `./gradlew :app:compileDebugKotlin`

Expected: generated v3 JSON matches the current annotations and is checked in as the migration source of truth.

- [x] **Step 2: Write failing Room persistence and v3 migration tests**

Add tests named:

- `incidentRoundTripsWithSkippedAnswersAfterDatabaseRestart`
- `incidentsAndAssessmentLinksAreIsolatedByWorkspace`
- `incidentAssessmentLinkRejectsMissingAndCrossWorkspaceRows`
- `migration3To4PreservesExistingRecordsAndRelationships`
- `incidentSaveDoesNotCreateUnversionedSyncOperation`

Use the v3 schema snapshot to create a version-3 database with representative workspace, ledger, continuity, outbox, conflict, assessment, finding, recommendation, and approval rows. Run the real migration and assert those rows and relationships remain intact, then create/read an incident and verify composite workspace isolation. Use the existing Room runtime's `FrameworkSQLiteOpenHelperFactory` to create the checked-in v3 schema fixture in the Robolectric test; no new migration-test dependency is needed. Do not recreate or simplify the old schema in the production migration.

- [x] **Step 3: Implement v4 schema and repository**

Add the incident and assessment-link entities/DAOs, versioned incident payload codec, atomic incident save, assessment-link validation in `RoomAssessmentRepository`, and explicit migration. Register `MIGRATION_3_4` alongside the existing migrations in application startup. Keep incident persistence local-only in this package.

- [x] **Step 4: Run migration and persistence tests**

Run: `./gradlew :app:testDebugUnitTest --tests com.digileger.app.data.local.IncidentPersistenceTest`

Expected: all new Room tests pass and verify v3 record preservation, payload round-trip, offline restart, relation integrity, and workspace isolation.

- [x] **Step 5: Verify the full app test suite**

Run: `./gradlew :app:testDebugUnitTest :domain:test`

Expected: existing persistence, approval, continuity, synchronization, and domain tests remain green; v4 schema JSON is generated and included.

### Task 3: Keep local mode available while signed out

**Files:**
- Modify: `app/src/main/kotlin/com/digileger/app/data/security/FirebaseWorkspaceAuthorization.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/feature/auth/FirebaseAuthenticationGate.kt`
- Modify: `app/src/main/java/com/digileger/app/MainActivity.kt`
- Test: `app/src/test/kotlin/com/digileger/app/data/security/FirebaseAuthorizationPolicyTest.kt`

**Interfaces:**
- Consumes: Existing authentication gate and workspace authorization policy.
- Produces: A tested local-access/authenticated-cloud-identity policy and explicit signed-out “Continue locally” action. `canSynchronize(workspaceId)` remains the worker-side workspace authorization check.

- [x] **Step 1: Add failing policy tests**

Add tests named:

- `configuredFirebaseSignedOutUserCanContinueLocallyButCannotUseCloud`
- `authenticatedIdentityDoesNotReplaceWorkspaceMembershipCheck`
- `localOnlyConfigurationKeepsCurrentLocalAccess`

Assert local access remains available regardless of Firebase configuration, while authenticated cloud identity is false without a configured Firebase app and nonblank UID. Assert that an authenticated UID with no member/provider grant still fails the separate workspace permission policy. Do not equate authentication with workspace membership.

- [x] **Step 2: Run policy tests and verify failure**

Run: `./gradlew :app:testDebugUnitTest --tests com.digileger.app.data.security.FirebaseAuthorizationPolicyTest`

Expected: the new local/cloud capability contract is missing or fails for configured-but-signed-out state.

- [x] **Step 3: Add the explicit local continuation path**

Keep the existing sign-in form and add a clearly visible “Continue locally” action when sign-in is not completed. The gate must retain this local-mode choice while auth state is signed out, expose “Sign in to sync” from the local app, and return to local mode after sign-out. Local navigation must remain usable; signing in must not grant workspace access or bypass `FirebaseWorkspaceAuthorization.canSynchronize`. Extract `resolveAccessCapabilities(firebaseConfigured, userId)` so the UI and policy tests share the same local/cloud decision: local access is always available, cloud identity is available only with configured Firebase plus a nonblank authenticated UID, and workspace membership is still checked separately.

- [x] **Step 4: Run authorization and app regression tests**

Run: `./gradlew :app:testDebugUnitTest --tests com.digileger.app.data.security.FirebaseAuthorizationPolicyTest --tests com.digileger.app.data.sync.FirestoreSynchronizationBackendTest`

Expected: local access policy tests pass and existing authenticated workspace authorization/sync behavior is unchanged.

### Task 4: Add incident intake UI and linked assessment handoff

**Files:**
- Create: `app/src/main/kotlin/com/digileger/app/feature/incident/IncidentViewModel.kt`
- Create: `app/src/main/kotlin/com/digileger/app/feature/incident/IncidentViewModelFactory.kt`
- Create: `app/src/main/kotlin/com/digileger/app/feature/incident/IncidentScreen.kt`
- Create: `app/src/test/kotlin/com/digileger/app/feature/incident/IncidentViewModelTest.kt`
- Modify: `app/src/main/java/com/digileger/app/MainActivity.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/feature/ledger/LedgerScreens.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/feature/assessment/AssessmentViewModel.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/feature/assessment/AssessmentScreen.kt`
- Modify: `app/src/main/kotlin/com/digileger/app/DigiLedgerApplication.kt`

**Interfaces:**
- Consumes: `IncidentRepository`, `CreateIncidentUseCase`, `IncidentFollowUpSelector`, `Assessment.incidentId`, and Task 3 local mode.
- Produces: `IncidentUiState` and `IncidentViewModel.save(report): Boolean`, incident entry point, skippable intake screen, saved incident persistence, and a navigation handoff to create an associated assessment. Existing non-incident assessment behavior remains unchanged.

- [x] **Step 1: Write failing ViewModel tests**

Add tests named:

- `saveAcceptsIncompleteReportAndPersistsIncident`
- `saveSurfacesRepositoryFailureWithoutSuccessState`
- `questionsUpdateFromAnswersAndAllowUnknownCause`
- `successfulSavePublishesIncidentForAssessmentHandoff`
- `switchingWorkspaceDoesNotExposePreviousWorkspaceIncidents`

Assert the save path preserves missing fields, errors do not look like successful saves, and handoff passes the exact workspace-scoped incident ID.

- [x] **Step 2: Run ViewModel tests and verify failure**

Run: `./gradlew :app:testDebugUnitTest --tests com.digileger.app.feature.incident.IncidentViewModelTest`

Expected: compilation/test failure because the incident ViewModel and screen integration do not yet exist.

- [x] **Step 3: Implement ViewModel, screen, and navigation**

Provide email and other provider-neutral categories; provider is optional free text. Allow skipping start time, affected users, severity, activities, connectivity, intermittency, and follow-up diagnostics. Show a missing-information summary and provisional cause with explanation/source. Never request credentials. Save before invoking the assessment callback.

Add the report-disruption action to the ledger overview. Register `incident` and `assessment?incidentId={incidentId}` routes. Create an `Assessment` with its optional `incidentId` only when launched from the intake handoff; `RoomAssessmentRepository` writes the assessment/link atomically. Preserve the current assessment route for all other cases.

- [x] **Step 4: Run focused app tests**

Run: `./gradlew :app:testDebugUnitTest --tests com.digileger.app.feature.incident.IncidentViewModelTest --tests com.digileger.app.data.local.IncidentPersistenceTest`

Expected: both UI-state and persistence/handoff tests pass.

- [x] **Step 5: Build the Android app**

Run: `./gradlew :app:assembleDebug`

Expected: debug APK assembles with the new routes and no Compose/Kotlin compilation failures.

### Task 5: Reconcile documentation and verify IP-01

**Files:**
- Modify: `README.md`
- Modify: `docs/product.md`
- Modify: `docs/architecture.md`
- Modify: `docs/data-model.md`
- Modify: `docs/security.md`
- Modify: `docs/offline-sync.md`
- Modify: `docs/testing.md`
- Modify: `docs/traceability.md`
- Modify: `docs/limitations.md`
- Test: Existing app, domain, and Firestore rule suites.

**Interfaces:**
- Consumes: Completed implementation and actual test output from Tasks 1–4.
- Produces: Documentation that distinguishes locally implemented and automated-tested behavior from live integrations and unimplemented IP-02+ capabilities.

- [x] **Step 1: Update product and architecture documentation**

Describe local-first emergency intake, optional local continuation while signed out, authenticated membership-gated cloud sync, incident/assessment relationship, schema v4, the conservative diagnostic rules, and the fact that incident records are local-only in IP-01.

- [x] **Step 2: Update security, sync, traceability, testing, and limitations**

State that there is no incident sync operation yet; existing sync behavior remains unchanged. Record no AI/provider information is queried in IP-01. Mark live Firebase, Copilot backend, provider status, Android device UI, and physical offline behavior Not Verified unless newly supported by actual evidence.

- [x] **Step 3: Run complete targeted verification**

Run: `./gradlew :domain:test :app:testDebugUnitTest :app:assembleDebug`

Expected: all tests pass and the debug build succeeds. Record actual test totals, not historical counts.

- [x] **Step 4: Check the final diff and scope**

Run: `git diff --check && git status --short && git diff --stat`

Expected: no whitespace errors; changes limited to IP-01 implementation, migration/schema, focused tests, and directly related documentation. Inspect the diff for regressions and confirm no Firebase credentials or secrets were added.

## Completion report

Report:

- Changed files and user-visible behavior.
- Test commands and actual pass/fail results.
- Migration and workspace-isolation evidence.
- What is implemented and unit-tested versus integration/live-tested or demonstrated.
- Explicit limitations: no Copilot backend runtime in IP-01, no provider integration, incident sync deferred, and no live Firebase/device evidence unless actually obtained.
- Any unresolved product or architecture decision.
