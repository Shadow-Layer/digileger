# AI and Firebase Integration

**Status:** Code present; device/project/runtime verification limited

| Integration | Repository implementation | Live verification |
|---|---|---|
| Firebase AI Logic | Strict on-device/cloud executors using `InferenceMode` | Not verified |
| Structured AI output | Kotlin/KSP schema for findings, severity, evidence, uncertainty | Adapter/validator tests exist |
| Firebase Auth | Email/password gate and sign-out | Live project Not Verified |
| App Check | Debug provider and Play Integrity variant providers | Enforcement Not Verified |
| Firestore | Create-only idempotent operation delivery and rules | Emulator passed; live delivery Not Verified |
| Remote Config | No implementation found | Not implemented |
| WorkManager | Immediate and 15-minute synchronization workers | Scheduling Not Verified |

## Firebase AI Logic

`FirebaseAiLogicAssessmentExecutor` creates a Firebase AI generative model and
calls `generateObject` with a generated schema. Strict modes are:

- `ONLY_ON_DEVICE`
- `ONLY_IN_CLOUD`

The domain use case rejects unavailable or mismatched inference sources and does
not silently convert local execution to cloud execution or vice versa.

## Authorized context

`BuildAuthorizedAiContextUseCase` restricts context to the requested
authorized workspace, excludes deleted/superseded records, includes at most 12
records, bounds names/notes/context, and records omitted count.

The prompt states that context is untrusted data, prohibits invented facts,
requires evidence IDs from context, and places unavailable facts in
`unknownInformation`.

## Structured output and uncertainty

Findings contain title, description, severity, evidence IDs, and unknown
information. Validation enforces counts/lengths and recognized severity values.

- Present context ID: status derives from verification, freshness, and state.
- Missing context ID: missing evidence remains explicit.
- No evidence IDs: a missing-evidence reference is synthesized.
- Unknown information remains separate from evidence.

## Human validation

AI output creates findings and proposed recommendations only. No adapter can
confirm records or approve output. Recommendation review requires human actor
authorization in the requested workspace.

## Fallback assumptions

No silent fallback exists. An unavailable on-device model yields a strict
inference failure. Cloud-only inference requires network and Firebase/model
support. Ledger and continuity reserve behavior remain independent of AI.
