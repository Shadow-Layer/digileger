# Domain and Data Model

**Status:** Implemented domain model
**Authority:** `domain/src/main/kotlin/com/digileger/domain/Domain.kt`
**Storage:** `app/src/main/kotlin/com/digileger/app/data/local/`

## Identifier model

Typed value classes: `WorkspaceId`, `RecordId`, and `OperationId`. Stable IDs
support Room composite keys, relationship references, acknowledgements,
conflict identities, and Firestore operation document IDs.

## Core entities

| Concept | Purpose | Important invariants |
|---|---|---|
| `Workspace` | Tenant/workspace boundary | ID scopes records and operations |
| `LedgerRecord` | Shared ledger metadata | Carries workspace, provenance, verification, freshness, state |
| `LedgerEntry` | Named item and relationships | Relationship IDs must belong to selected workspace |
| `Service` / `Provider` / `Asset` / `BusinessProcess` | Guided ledger concepts | Stored in ledger category/payload model |
| `Dependency` | Relationship between records | Source/target and foreign-workspace validation |
| `Responsibility` | Human/organizational responsibility | Owner and description |
| `Evidence` | Descriptive provenance reference | Workspace-scoped |
| `Assessment` | Named assessment session | Workspace-scoped and timestamped |
| `Finding` | Assessment result | Evidence IDs/statuses, unknown data, severity |
| `Recommendation` | Proposed consequential action | Linked findings; proposed until human decision |
| `PreparednessPlan` | Preparedness objective | Domain entity; limited persistence evidence |
| `ContinuityRecord` | Approved continuity data | Last synchronization time |
| `Approval` | Immutable review decision | Human actor, target, workspace, timestamp |
| `SyncConflict` | Preserved disagreement | Local/remote payload and single resolution |
| `PendingOperation` | Outbox operation | Operation ID, workspace, sync state |

## Provenance

`HUMAN`, `USER`, `AI`, `IMPORTED`, and `SYSTEM` distinguish origin. AI findings
and recommendations remain proposals and require human approval.

## Verification and freshness

`Verification` is `CONFIRMED`, `PROPOSED`, `UNKNOWN`, `UNVERIFIED`, or `STALE`.
`Freshness` is `CURRENT`, `STALE`, `UNKNOWN`, or `UNVERIFIED`.

New user entries begin unverified. Explicit unknown entries begin unknown.
Editing resets verification/freshness to unverified. Confirmation sets both
confirmed/current; stale marking sets both stale.

## Record lifecycle

`RecordState` values are `ACTIVE`, `SUPERSEDED`, `DELETED`,
`PENDING_APPROVAL`, `APPROVED`, and `REJECTED`.

Approved recommendations become approved; rejected recommendations become
rejected; deferred recommendations remain pending approval.

## Approval lifecycle

`RecommendationStatus` is proposed, approved, rejected, or deferred.
`ApprovalDecision` is approve, reject, or defer.

Review is permitted only for proposed or deferred recommendations. The Room
repository updates status and inserts approval in one transaction. Approved and
rejected decisions are terminal; deferred decisions may be reviewed again.
Document generation requires status, decision, record state, and human approval.

## Synchronization lifecycle

`SyncState` is `LOCAL_ONLY`, `PENDING`, `ACKNOWLEDGED`, `CONFLICT`, or `FAILED`.
Room outbox operations are inserted with stable IDs and can remain pending or
be acknowledged/conflicted. `FAILED` is a domain state but not every failure is
persisted distinctly in current repositories.

## Persistence schema

Room database version 3 contains workspaces, ledger records, continuity records,
outbox operations, sync conflicts, assessments, assessment findings,
recommendations, and approval records.

`MIGRATION_1_2` adds assessment/recommendation data. `MIGRATION_2_3` adds
conflict resolution fields.

## Workspace isolation

All ledger and assessment Room rows use workspace keys or foreign keys. Domain
operations validate actor and record workspace matches. Firestore rules enforce
workspace-path authorization and deny direct membership/grant writes.
