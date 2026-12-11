# DigiLedger

**BuildHybridAI / DigiLedger** is a native Android MVP for workspace-scoped
digital-services assessment and preparedness. The app lets a user build a
ledger, assess evidence, review AI-assisted findings and recommendations, and
maintain an approved local continuity reserve.

**Status:** Reconciled MVP implementation with automated verification.
**Approved baseline:** [Reconciled MVP Baseline](docs/superpowers/specs/2026-11-25-reconciled-mvp-baseline.md)
**Implementation evidence:** [Reconciled MVP Acceptance Evidence](docs/acceptance/reconciled-mvp-evidence.md)

## Documentation

- [Product definition](docs/product.md)
- [Architecture](docs/architecture.md)
- [Domain and data model](docs/data-model.md)
- [AI and Firebase integration](docs/ai-firebase.md)
- [Offline and synchronization](docs/offline-sync.md)
- [Security and privacy](docs/security.md)
- [Development and build setup](docs/setup.md)
- [Testing and quality assurance](docs/testing.md)
- [Deployment and demonstration](docs/deployment.md)
- [Traceability](docs/traceability.md)
- [Limitations and outstanding work](docs/limitations.md)

## What is implemented

- Kotlin and Jetpack Compose Android application.
- Room/SQLite as the local operational source of truth.
- Workspace-scoped ledger discovery and relationship inspection.
- Assessment findings, evidence status, recommendations, and human approval.
- Approved continuity retrieval and durable offline operational updates.
- Transactional synchronization outbox, acknowledgements, conflicts, and
  human reconciliation.
- Firebase Authentication gate, App Check providers, Firestore synchronization,
  and strict on-device/cloud Firebase AI Logic adapters.

These integrations must be distinguished from live runtime verification:
see [acceptance evidence](docs/acceptance/reconciled-mvp-evidence.md) and
[limitations](docs/limitations.md).

## IP-01 emergency incident intake

- A local workspace can report a provider-neutral email or other service
  disruption while signed out of Firebase.
- Incidents preserve missing diagnostic answers as unknown/null and produce a
  conservative proposed cause assessment.
- Incidents are stored in Room with composite workspace/incident identity and
  can be linked to an impact assessment in a separate transaction.
- Incident persistence is local-only; it does not create a synchronization
  outbox operation.
- Live Firebase, Copilot, Android UI, and provider-status verification remain
  outside current evidence.

## IP-02 through IP-07 continuity extensions

- Dependency impacts, recovery alternatives, contingency tasks, permanent
  registry records, contingency preparation, and evidence readiness are
  implemented as local domain and Room workflows.
- These proposals remain separate from approved business records until human
  review.
- Cloud incident synchronization, live provider status, Copilot runtime,
  external recovery actions, and device UI remain outside current evidence.

## Quick start

```shell
./gradlew :domain:test :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Firebase is optional for local-only use. The Google Services plugin is enabled
only when `app/google-services.json` exists. See [setup](docs/setup.md) before
enabling cloud features.
