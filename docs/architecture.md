# Architecture Boundaries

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
