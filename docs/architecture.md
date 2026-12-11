# Architecture Boundaries

**Status:** Implemented architecture plus approved future boundaries
**Last reconciled:** 2026-12-01

For product scope, see [product.md](product.md). For synchronization behavior,
see [offline-sync.md](offline-sync.md).

## High-level architecture

```mermaid
flowchart LR
    UI[Compose screens and ViewModels] --> DOM[Pure Kotlin domain workflows]
    DOM --> LR[Repository interfaces]
    LR --> ROOM[Room/SQLite]
    LR --> SYNC[Sync repository adapters]
    DOM --> AI[AI adapter interface]
    AI --> ODAI[Strict on-device executor]
    AI --> CAI[Strict cloud executor]
    SYNC --> WM[WorkManager]
    WM --> FB[Firestore operations]
    AUTH[Firebase Auth] --> GATE[Authentication gate]
    APPCHECK[App Check] --> FB
    GATE --> UI
```

## Runtime entry points

- `app/src/main/java/com/digileger/app/MainActivity.kt` owns Compose navigation
  and authentication gate selection.
- `DigiLedgerApplication` owns the Room database, repositories, connectivity
  monitor, Firebase authorization, synchronization use case, and ViewModels.
- `domain` owns canonical entities and workflows independent of Android SDK
  implementation types.

## Emergency continuity packages

IP-01 through IP-07 are implemented as local domain and Room workflows:

- IP-01 incident intake and incident-to-assessment handoff.
- IP-02 dependency-impact proposals.
- IP-03 recovery options and alternatives.
- IP-04 contingency-task lifecycle and approval.
- IP-05 permanent registry services/functions/processes/relationships.
- IP-06 contingency preparation plans.
- IP-07 evidence-derived readiness.

These packages do not create incident synchronization operations or live
provider integrations.

- `app` owns Android startup and Jetpack Compose presentation.
- `app.data.local` implements local repository contracts with Room/SQLite.
- `domain` owns canonical entities, invariants, use-case contracts, and repository interfaces.
- Data modules implement domain repository interfaces using Room and approved cloud adapters.
- Feature modules consume domain contracts and must not depend on data or Firebase implementation types.
- `domain` must not depend on Android, Compose, Firebase, or Room.
- Room/SQLite is the local operational source of truth.
- Local mutations and their outbox operations are committed in one database transaction; acknowledged operation identifiers remain recorded for duplicate protection.
- Repository methods follow the current synchronous domain contracts, so Android callers must invoke them off the main thread.
- Firestore is the synchronization and shared-record layer.
- AI adapters belong behind domain interfaces and must expose `InferenceSource`.
- Synchronization adapters own outbox state and server acknowledgements.
- UI and domain code preserve confirmed, proposed, unknown, stale, and unverified information as distinct states.
- The app starts from a local Room database and exposes a workspace-scoped manual ledger workflow; discovery does not scan or connect to external systems.
- New and edited ledger records remain unverified until a person explicitly confirms them. Unknown and stale records retain separate status labels.
- Assessment sessions, findings, evidence/ledger references, recommendations, and approval history are stored locally in Room. Database version 2 adds these tables through a preserving migration from version 1, and database version 3 adds conflict resolution fields.
- Continuity mode reads only procedures and operational records marked approved and confirmed. Reserve freshness is current only when operational records are current and every selected procedure has a valid synchronization time within seven days; stale, unknown, and unverified states remain visible.
- Local continuity observations are non-consequential updates attached to an approved record. They are stored as pending outbox operations and never overwrite the approved record; the observation and pending operation are recovered together after restart.
- Continuity activation checks Android's validated network state, but approved procedures and records are retrieved from Room without network or AI dependencies.
- Recommendation review is a domain use case: the actor must be a human, belong to the requested workspace, and pass the workspace approver policy. A proposed recommendation can be approved, rejected, or deferred; approved/rejected decisions are terminal, while deferred recommendations can be reviewed again.
- Approval history and recommendation status are written atomically. Document generation reads the saved assessment data and includes only recommendations whose status, decision, and record state all indicate approval. Missing evidence and unknown information remain labeled in generated output.
- The current single-device workflow uses a local human actor scoped to an existing workspace. Authenticated workspace membership and role-based approver authorization remain part of the later Firebase security task.
