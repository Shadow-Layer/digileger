# Requirements Traceability

**Status:** Reconciled implementation and evidence index

| Requirement | Implementation | Verification |
|---|---|---|
| Workspace scope | `Workspace`, Room entities/DAOs, Ledger ViewModel | Room/ViewModel tests |
| Guided ledger | `LedgerCategory`, Ledger ViewModel/screens | Ledger/ViewModel tests |
| Relationships/dependencies | Ledger payload and relationship validation | Automated coverage |
| Verification/freshness | Domain enums and status presentation | Automated state tests |
| Assessment/evidence | Domain assessment workflow and Room repositories | Workflow/persistence/ViewModel tests |
| Human recommendation approval | `ReviewRecommendationUseCase`, Room atomic approval | Workflow/persistence tests |
| Approved implementation document | `ImplementationDocumentGenerator` | Domain workflow tests |
| Approved local continuity | Room continuity repositories and activation use case | Continuity tests and Outlook acceptance |
| Offline updates | Continuity update/outbox operation | Acceptance test with restart |
| Outbox acknowledgement | Room outbox and Firestore backend | Sync/backend tests |
| Duplicate prevention | Operation primary ID, insert-if-new, Firestore transaction | Domain/backend tests |
| Conflict preservation | Sync conflict entity/use case/repository | Synchronization tests |
| Conflict reconciliation | `ReconcileConflictUseCase` | Domain tests |
| Firebase Auth | Authentication gate/MainActivity | Code present; live Not Verified |
| App Check | Variant provider installers | Code present; live Not Verified |
| Workspace authorization | Rules and authorization client | 7/7 emulator rules tests |
| Strict on-device AI | Strict Firebase adapter/use case | Mocked tests; device Not Verified |
| Strict cloud AI | Strict Firebase adapter/use case | Mocked tests; live Not Verified |
| Structured uncertain AI | Schema and response validator | Domain/adapter tests |
| Firestore sync | Backend and Worker | Emulator rules; live Not Verified |
| WorkManager retry | Worker/scheduler | Code present; device Not Verified |
| Compose journey | MainActivity and feature screens | No UI/E2E evidence |

See [limitations](limitations.md).
