# Task 4 Report: Ledger and Guided Discovery

## Status: DONE

Implemented the workspace-scoped manual ledger and guided discovery workflow.

## Delivered

- Added Compose screens for workspace selection/creation, guided categories (service, provider, asset, process, dependency, and readiness), entry creation/editing, relationship selection, and record detail inspection.
- Added ledger list and detail status labels that keep unknown, stale, unverified, and confirmed/current states visually distinct.
- Added explicit unknown, confirm, and mark-stale actions. New and edited records remain unverified until a person confirms them.
- Connected the screens through `MainActivity` navigation and introduced app-startup composition of the local Room database, repositories, and `LedgerViewModel`.
- Preserved the existing domain category/contracts, Room payload storage/repositories, state presentation, and ViewModel tests.
- Documented that discovery is user-entered and has no external scanning or integrations.
- Added a Room round-trip test covering category, notes, and related record IDs. Existing focused ViewModel tests cover the distinct statuses, manual confirmation, unknown/stale actions, dependency relationships, and edits.

## Verification

Ran the requested command with JDK 21.0.13.1+2 and Android SDK from the provided local paths:

```text
./gradlew :app:testDebugUnitTest :domain:test assembleDebug
BUILD SUCCESSFUL
```

All 18 unit tests passed (9 Room persistence, 5 ledger ViewModel, and 4 domain tests); debug APK assembly passed. `git diff --check` also passed. Validation used the provided external toolchain, and the verified temporary `.validation-tools` JDK copy/archive were removed afterward.

## Concerns

- Tests exercise state and persistence through ViewModel and Room tests; no Compose UI test harness is configured.
- Kapt reports its existing Kotlin 2.0 fallback to language 1.9. Android packaging also reports that `libandroidx.graphics.path.so` could not be stripped and is packaged unchanged; neither warning blocked validation.
- External integrations and automatic discovery remain intentionally out of scope.

## Commit

This report is included with the Task 4 changes; the commit identifier is provided in the task completion summary.

## Review-Fix Round

### Changes

- Unknown dependency actions now create an explicit unknown `READINESS` note stating that the related dependency has not been identified. They do not create a `DEPENDENCY` entry or relationship edge.
- Record detail now includes a clickable “Referenced by” section listing entries whose `relatedRecordIds` contain the selected record.
- Added focused ViewModel/detail relationship tests covering the readiness note, absence of dependency edges, and incoming references.

### Tests and Result

Ran with JDK 21.0.13.1+2 (`/home/tea/.local/android-toolchain/jdk-21.0.13.1+2`) and Android SDK (`/home/tea/.local/android-sdk`):

```text
./gradlew :app:testDebugUnitTest :domain:test assembleDebug
BUILD SUCCESSFUL
```

All 20 unit tests passed: 9 Room persistence, 7 ledger ViewModel, and 4 domain tests. Debug APK assembly passed. `git diff --check` passed.

### Concern

There is no Compose UI test harness configured, so the incoming-reference presentation is covered through its pure entry-selection helper and the UI remains exercised only by compilation/build.
