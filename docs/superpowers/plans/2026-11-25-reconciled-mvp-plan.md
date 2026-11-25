# Reconciled MVP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the approved local-first digital environment assessment and continuity MVP for Android.

**Architecture:** Establish one Kotlin/Compose application with presentation, domain, Room, repository, Firebase, synchronization, and AI boundaries. Proceed by shared interfaces first, then parallel independent feature workstreams, with independent QA and integration gates.

**Tech Stack:** Kotlin, Jetpack Compose, AndroidX, Room/SQLite, Firebase Authentication, Firestore, App Check, Firebase AI Logic, WorkManager, JUnit, AndroidX Test.

**Spec:** `docs/superpowers/specs/2026-11-25-reconciled-mvp-baseline.md`

## Global Constraints

- Room/SQLite is the local operational source of truth.
- Firestore is the synchronization and shared-record layer.
- Local and cloud AI use distinct, explicitly observable execution modes.
- AI-generated content remains distinguishable from confirmed records.
- Consequential actions require explicit human approval.
- Offline records survive application restart.
- Pending operations remain pending until server acknowledgement.
- Conflicts are preserved and never silently auto-resolved.
- Sensitive configuration and credentials are not committed.
- The MVP remains native Android and stays within approved scope.
- A failing build or acceptance test blocks integration completion.

## Review Focus

- Network-disabled local AI: core retrieval and approved procedures remain usable if inference is unavailable.
- Restart after offline update: the update remains in the local database and pending outbox.
- Retry of a submitted operation: duplicate delivery does not duplicate or apply twice.
- Conflicting local and cloud records: both remain preserved and appear for human review.
- AI response with missing evidence: uncertainty remains visible rather than becoming a confirmed claim.

---

### Task 1: Establish and Verify the Android Repository Foundation

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`
- Create: `README.md`, `docs/setup.md`, `.gitignore`

**Interfaces:**
- Produces: A reproducible Gradle build, application module, and setup documentation.

- [ ] **Step 1: Create the Android project structure and pinned dependency catalogue.**
- [ ] **Step 2: Create the Compose application entry point and placeholder navigation host.**
- [ ] **Step 3: Document JDK, Android SDK, API level, emulator/device, Firebase setup, and build commands.**
- [ ] **Step 4: Run `./gradlew clean assembleDebug testDebugUnitTest` and require a passing result.**
- [ ] **Step 5: Commit the foundation with the required co-author trailer.**

### Task 2: Define Canonical Domain Interfaces

**Files:**
- Create: domain model and repository package files.
- Create: `docs/architecture.md`.

**Interfaces:**
- Produces: Workspace, ledger, assessment, recommendation, preparedness, continuity, synchronization, provenance, and approval contracts.

- [ ] **Step 1: Write domain tests for workspace isolation and provenance states.**
- [ ] **Step 2: Run tests and confirm they fail before implementation.**
- [ ] **Step 3: Implement canonical entities and repository contracts without Compose or Firebase dependencies.**
- [ ] **Step 4: Document module boundaries and prohibited cross-module dependencies.**
- [ ] **Step 5: Run domain tests and commit.**

### Task 3: Implement Local Persistence and Transactional Outbox

**Files:**
- Create: Room entities, DAOs, database, converters, repository implementations, and tests.

**Interfaces:**
- Consumes: Canonical domain contracts from Task 2.
- Produces: Local CRUD, continuity reserve, pending operations, acknowledgements, and conflict storage.

- [ ] **Step 1: Write Room tests for restart recovery and pending-outbox behavior.**
- [ ] **Step 2: Run tests and confirm failure before implementation.**
- [ ] **Step 3: Implement stable IDs, provenance, verification, freshness, workspace ownership, pending operations, and conflicts.**
- [ ] **Step 4: Add a duplicate-operation test using a stable operation identifier.**
- [ ] **Step 5: Run persistence tests and commit.**

### Task 4: Implement Ledger and Guided Discovery

**Files:**
- Create: discovery and ledger Compose screens, ViewModels, and tests.

**Interfaces:**
- Consumes: Ledger repositories from Tasks 2 and 3.
- Produces: Workspace, discovery, service, provider, asset, process, dependency, and readiness views.

- [ ] **Step 1: Write UI-state tests for unknown, stale, unverified, and confirmed records.**
- [ ] **Step 2: Run tests and confirm failure before implementation.**
- [ ] **Step 3: Implement discovery, validation, editing, and relationship inspection.**
- [ ] **Step 4: Run unit and available Compose tests.**
- [ ] **Step 5: Commit the ledger workflow.**

### Task 5: Implement Assessment, Findings, Recommendations, and Approval

**Files:**
- Create: assessment and recommendation feature packages, domain use cases, and tests.

**Interfaces:**
- Consumes: Ledger repositories and canonical domain types.
- Produces: Evidence-linked findings, human approval states, and approved implementation-document data.

- [ ] **Step 1: Write tests for approval transitions and AI self-approval prevention.**
- [ ] **Step 2: Run tests and confirm failure before implementation.**
- [ ] **Step 3: Implement assessment, findings, recommendations, approval, and template-based document generation.**
- [ ] **Step 4: Run tests and commit.**

### Task 6: Implement Strict AI Adapters and Structured Validation

**Files:**
- Create: AI execution policy, prompts, schemas, Firebase adapters, and tests.

**Interfaces:**
- Consumes: Authorized bounded ledger context.
- Produces: Strict local/cloud results and verifiable inference-source telemetry.

- [ ] **Step 1: Write tests for schema rejection, missing evidence, source identity, and no silent fallback.**
- [ ] **Step 2: Run tests and confirm failure before implementation.**
- [ ] **Step 3: Implement Firebase AI Logic strict local and cloud adapters behind domain interfaces.**
- [ ] **Step 4: Verify supported hardware/SDK behavior or record the exact verification limitation.**
- [ ] **Step 5: Run AI tests and commit.**

### Task 7: Implement Continuity Reserve and Offline Workflows

**Files:**
- Create: continuity feature package, Room queries, repository methods, and tests.

**Interfaces:**
- Consumes: Approved Room records and local AI adapters.
- Produces: Offline retrieval, reserve freshness, continuity activation, and eligible updates.

- [ ] **Step 1: Write an airplane-mode test for approved procedure and record retrieval.**
- [ ] **Step 2: Run the test and confirm failure before implementation.**
- [ ] **Step 3: Implement reserve selection, freshness, retrieval, local update, and restart recovery.**
- [ ] **Step 4: Run continuity tests and commit.**

### Task 8: Implement Synchronization and Reconciliation

**Files:**
- Create: connectivity state, outbox worker, reconciler, and synchronization tests.

**Interfaces:**
- Consumes: Pending operations and cloud acknowledgements.
- Produces: Retry state, acknowledgements, conflict proposals, and approved reconciliation.

- [ ] **Step 1: Write tests for reconnect, backend failure, duplicate retry, and conflict preservation.**
- [ ] **Step 2: Run tests and confirm failure before implementation.**
- [ ] **Step 3: Implement WorkManager synchronization and reconciliation use cases.**
- [ ] **Step 4: Run tests and commit.**

### Task 9: Implement Security and Firebase Rules

**Files:**
- Create: `firebase/firestore.rules`, emulator configuration, and rules tests.

**Interfaces:**
- Consumes: Workspace and role/authorization contracts.
- Produces: Deny-by-default workspace access and provider authorization checks.

- [ ] **Step 1: Write rules tests for unauthorized and cross-workspace access.**
- [ ] **Step 2: Run emulator tests and confirm failure before rules implementation.**
- [ ] **Step 3: Implement least-privilege rules and application authorization checks.**
- [ ] **Step 4: Run emulator tests and App Check verification; record environment limits where applicable.**
- [ ] **Step 5: Commit security configuration.**

### Task 10: Independent QA and Acceptance Demonstration

**Files:**
- Create: acceptance tests, demo instructions, evidence index, and test evidence.

**Interfaces:**
- Consumes: Integrated build and all prior task deliverables.
- Produces: Independent acceptance evidence and known-defect report.

- [ ] **Step 1: Run unit, integration, Android, and lint validation.**
- [ ] **Step 2: Execute the fictional Outlook disruption demonstration end to end.**
- [ ] **Step 3: Review each acceptance criterion and attach only observable evidence.**
- [ ] **Step 4: Record unresolved feasibility gates and exclusions.**
- [ ] **Step 5: Complete architecture review before integration approval.**
