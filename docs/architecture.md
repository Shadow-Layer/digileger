# Architecture Boundaries

- `app` owns Android startup and Jetpack Compose presentation.
- `domain` owns canonical entities, invariants, use-case contracts, and repository interfaces.
- Data modules implement domain repository interfaces using Room and approved cloud adapters.
- Feature modules consume domain contracts and must not depend on data or Firebase implementation types.
- `domain` must not depend on Android, Compose, Firebase, or Room.
- Room/SQLite is the local operational source of truth.
- Firestore is the synchronization and shared-record layer.
- AI adapters belong behind domain interfaces and must expose `InferenceSource`.
- Synchronization adapters own outbox state and server acknowledgements.
- UI and domain code preserve confirmed, proposed, unknown, stale, and unverified information as distinct states.
