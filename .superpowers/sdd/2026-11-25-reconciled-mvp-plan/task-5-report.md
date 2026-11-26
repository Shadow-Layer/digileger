# Task 5 Report: Assessment, Findings, Recommendations, and Approval

## Status

Complete on `feature/reconciled-mvp`.

## Delivered

- Added assessment sessions and richer finding/recommendation contracts while retaining existing domain type names and constructors.
- Added evidence-status and unknown-data tracking. User-entered evidence/ledger IDs are retained even when a matching ledger record is missing; the finding and generated document mark that state explicitly.
- Added a domain review use case with proposed → approved/rejected/deferred transitions. Deferred recommendations can be reviewed again; approved and rejected decisions are terminal.
- Approval requires a human actor in the requested workspace and a positive injected workspace-authorization check. The Room implementation writes the decision and audit record together and rejects direct non-human decisions.
- Added Room tables for assessments, findings, recommendations, and approvals, plus a v1→v2 migration that preserves existing workspace and ledger records.
- Added an assessment/recommendation screen accessible from the ledger, with evidence/unknown entry, recommendation review actions, and a generated implementation document. The document requires consistent approved status, decision, and record state, and includes only approved recommendations.
- Updated `docs/architecture.md` with the persistence, approval, document-generation, and local-identity boundaries.

## Technical Decisions

- Findings and recommendations are stored in dedicated workspace-scoped Room tables; approval history has a composite workspace key and a recommendation foreign key.
- Approval and recommendation state changes are one Room transaction. The domain repository default throws rather than silently pretending to persist an approval.
- Evidence references are ledger IDs. Missing/unverified/stale/unknown states remain distinct; unrecognized IDs are not discarded.
- The app currently uses a local `local-human` actor for its single-device workflow. The injectable authorization boundary is ready for authenticated role checks in the later Firebase security task; this task does not claim that local identity is authenticated.

## Test-Driven Development

- Wrote domain lifecycle and document tests first. The initial focused run failed to compile because the assessment, recommendation, actor, and use-case contracts did not exist. Tests passed after the domain implementation.
- Wrote Room persistence tests before repository implementation. The initial run failed on missing repository APIs. Once implemented, the test exposed a nullable Room enum-converter `NullPointerException`; the converter was corrected and the persistence test passed.
- Wrote the ViewModel workflow test first; it initially failed because `AssessmentViewModel` did not exist, then passed after adding the workflow surface.
- Added a guard test for repositories that do not implement atomic persistence. It failed while the default contract silently returned, then passed after the default was changed to throw.
- Verified the v1→v2 Room migration with a populated legacy workspace/ledger database; the existing ledger survived upgrade.

## Verification

Environment: JDK `21.0.13.1+2` at `/home/tea/.local/android-toolchain/jdk-21.0.13.1+2`; Android SDK at `/home/tea/.local/android-sdk`.

```text
./gradlew --rerun-tasks :app:testDebugUnitTest :domain:test assembleDebug
BUILD SUCCESSFUL
32 unit tests passed, 0 failures/errors/skips; debug APK assembled.
```

The required post-commit command also completed successfully:

```text
./gradlew :app:testDebugUnitTest :domain:test assembleDebug
BUILD SUCCESSFUL
```

`git diff --check` passed. Build output contains the existing Kapt Kotlin 2.0→1.9 fallback and Android native-library strip warning; neither blocks the build.

## Review and Concerns

Direct self-review was performed because subagent dispatch was prohibited. No blocking correctness findings remain.

- **Identity limitation:** approval in this local single-device workflow is attributed to the configured local human actor, not an authenticated user. Until the Firebase authentication/role task replaces this provider, anyone with access to the local workspace can act as its approver.
- **UI testing:** no Compose UI test harness is configured. Approval rules, ViewModel workflow, Room persistence, migration, and document output are tested; the Compose screen is build-validated.

## Commit

`a56f07d1824ffb0dd10ac4db74332d2541aabb50` — `feat: add assessment recommendation approval lifecycle`

Includes trailer:

```text
Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
```

## Review-Fix Round 1

- Document generation now requires persisted approval history matching the recommendation workspace, target, decision, and `HUMAN` actor kind. The assessment workflow loads history with `ApprovalRepository.approvals(workspaceId)` in its background snapshot and supplies it to the generator.
- Recommendation persistence now validates each finding link in a Room transaction: every finding must exist in the recommendation workspace, and must belong to the recommendation assessment when one is set.
- Added regression coverage for unaudited versus audited approvals, for workspace/assessment finding-link rejection, and the approval-backed document workflow.

Verification environment: JDK `21.0.13.1+2` at `/home/tea/.local/android-toolchain/jdk-21.0.13.1+2`; Android SDK at `/home/tea/.local/android-sdk`.

Exact command:

```sh
export JAVA_HOME=/home/tea/.local/android-toolchain/jdk-21.0.13.1+2 ANDROID_HOME=/home/tea/.local/android-sdk ANDROID_SDK_ROOT=/home/tea/.local/android-sdk PATH=/home/tea/.local/android-toolchain/jdk-21.0.13.1+2/bin:$PATH
./gradlew :app:testDebugUnitTest :domain:test assembleDebug
```

Output:

```text
BUILD SUCCESSFUL in 38s
52 actionable tasks: 8 executed, 44 up-to-date
35 tests, 0 failures, 0 errors, 0 skipped
```

Covering regression tests:
- `AssessmentWorkflowTest.generatedDocumentRequiresMatchingHumanApprovalHistory`
- `AssessmentPersistenceTest.recommendationCannotLinkFindingFromAnotherWorkspace`
- `AssessmentPersistenceTest.recommendationCannotLinkFindingFromAnotherAssessment`
