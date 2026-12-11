# Offline-First and Synchronization

**Status:** Implemented local behavior with live synchronization unverified
**Last reconciled:** 2026-12-01

## Local data authority

Room/SQLite is the operational source of truth. Ledger mutations and eligible
outbox operations are committed transactionally where implemented.

IP-01 incident records are also local-authoritative and are not inserted into
the synchronization outbox. They remain Room-only until a later approved
incident synchronization package defines an explicit payload and conflict
behavior.

## Offline capture

- Ledger entries create pending operations.
- Assessment and recommendation records persist locally.
- Approved continuity procedures and approved/confirmed operational records stay in Room.
- Continuity updates require an approved, confirmed workspace record and are persisted as outbox operations.
- IP-01 incidents, IP-02 impacts, IP-03 recovery options, IP-04 tasks,
  IP-05 registry records, IP-06 preparation plans, and IP-07 readiness records
  persist in Room. They do not create incident or continuity-program
  synchronization operations in the current implementation.

## Continuity lifecycle

Activation reads approved Room procedures and records. Android validated network
state labels activation offline/online but is not required to retrieve local
reserve content.

Reserve freshness is stale if any selected procedure or record is stale,
unverified, unknown, or lacks a valid synchronization time. Procedures older
than seven days are stale. No reserve content yields unknown freshness.

## Synchronization lifecycle

```mermaid
sequenceDiagram
    participant UI
    participant Room
    participant Outbox
    participant Worker
    participant Firestore
    UI->>Room: Save local change
    Room->>Outbox: Transactionally insert operation
    Worker->>Outbox: Fetch pending operations
    Worker->>Firestore: Deliver with workspace authorization
    Firestore-->>Worker: Ack, existing payload, or conflict
    Worker->>Room: Ack or preserve conflict
```

WorkManager is constrained to connected network and scheduled immediately plus
every 15 minutes. It retries for missing authentication, no validated network,
or retryable synchronization failure.

## Idempotency

Stable operation IDs are primary keys. Duplicate inserts are ignored.
Firestore stores operations at `workspaces/{workspaceId}/sync_operations/{operationId}`.
The same payload becomes acknowledged; a different stored payload becomes conflict.

## Conflict handling

The synchronizer preserves local/remote payload, record ID, timestamp, and
deterministic conflict ID. Conflicts require an authorized human and support
`KEEP_LOCAL` or `ACCEPT_REMOTE`. Resolution creates a deterministic resolution
operation. Live application of resolution operations is Not Verified.

## Failure and retry

- No validated network: deferred.
- Missing operation payload: retryable.
- Backend exception: retryable.
- Worker: `Result.retry()` for retryable conditions.
- Pending operations remain durable until acknowledged.

No dead-letter flow or separate failed-operation UI is implemented.
