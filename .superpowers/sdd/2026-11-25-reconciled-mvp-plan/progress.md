# SDD ledger — plan: docs/superpowers/plans/2026-11-25-reconciled-mvp-plan.md

## Base
- base: ca3cb14
- worktree: `/home/tea/Documents/apps/digileger/.worktrees/reconciled-mvp`
- branch: `feature/reconciled-mvp`

## Pre-flight conflict scan

| Task pair | Shared interface/file | Finding | Ruling |
|---|---|---|---|
| 1/2 | Android module and domain module | Task 1 creates app foundation; Task 2 defines domain contracts independently. | No conflict. |
| 2/3 | Domain repository contracts | Task 3 consumes contracts defined in Task 2. | Sequential interface dependency; Task 3 dispatches after Task 2. |
| 2/4 | Ledger domain contracts | Task 4 consumes canonical ledger contracts. | Sequential interface dependency; Task 4 dispatches after Task 2. |
| 2/5 | Assessment and approval contracts | Task 5 consumes domain contracts. | Sequential interface dependency; Task 5 dispatches after Task 2. |
| 3/7 | Room persistence | Task 7 consumes persisted approved records and outbox. | Sequential interface dependency; Task 7 dispatches after Task 3. |
| 3/8 | Pending outbox | Task 8 consumes stable operations and pending state. | Sequential interface dependency; Task 8 dispatches after Task 3. |
| 6/7 | Local AI adapter | Task 7 consumes local adapter behind domain interface. | Task 7 dispatches after Task 6 when on-device AI is available, or records the verification gate. |
| 2/9 | Workspace and role contracts | Task 9 consumes authorization contracts. | Sequential interface dependency; Task 9 dispatches after Task 2. |
| 1-9/10 | Integrated application | Task 10 verifies all prior deliverables independently. | Task 10 is final and never substitutes for task evidence. |

| Task | Own text agrees with tests and files | Ruling |
|---|---|---|
| 1 | Yes; foundation has build and setup deliverables. | Clean. |
| 2 | Yes; domain tests precede implementation. | Clean. |
| 3 | Yes; persistence tests precede implementation and include duplicate operation. | Clean. |
| 4 | Yes; UI-state tests and implementation use ledger contracts. | Clean. |
| 5 | Yes; approval tests protect human authority. | Clean. |
| 6 | Yes; schema/source/fallback tests bind AI behavior. | Clean. |
| 7 | Yes; airplane-mode and restart tests bind offline behavior. | Clean. |
| 8 | Yes; ack, retry, duplicate, and conflict tests bind synchronization behavior. | Clean. |
| 9 | Yes; emulator rules tests bind workspace authorization. | Clean. |
| 10 | Yes; independent QA validates the integrated build. | Clean. |

The pre-flight scan is clean. No task contradicts the reconciled spec or Global Constraints.

## Task 1
- status: complete
- commits: `d96400f..8fe085a`
- review: spec compliant; no code-quality blockers
- validation: `./gradlew clean assembleDebug testDebugUnitTest` passed under local JDK 21.0.13.1+2 and Android SDK Platform/Build-Tools 35

## Task 2
- status: complete
- commits: `8fe085a..7140dc4`
- review: approved after workspace isolation fixes
- validation: `./gradlew :domain:test` passed

## Task 3
- status: complete
- commits: `7140dc4..c627a39`
- review: approved after missing-record delete fix
- validation: Room/domain unit tests and app unit build passed

## Task 3
- status: complete
- commits: `7140dc4..fc953f6`
- review: direct self-review; no blocking issues found (delegation prohibited by task instruction)
- validation: `:app:testDebugUnitTest :domain:test assembleDebug` passed; Room tests 7/7 and domain tests 4/4
- report: `.superpowers/sdd/2026-11-25-reconciled-mvp-plan/task-3-report.md`
- concerns: synchronous repository calls must run off-main; future Room schema changes require migrations; Kapt falls back to Kotlin 1.9

## Task 4
- status: complete
- commits: `c627a39..b7fde40`
- review: both findings addressed; no new breakage
- validation: `./gradlew :app:testDebugUnitTest :domain:test assembleDebug` passed, 20 unit tests and APK assembly
- review note: report summarizes aggregate tests; review identified test case names in changed tests.

## Task 5
- status: complete
- commits: `b7fde40..993bd8ed735971860cb6a9cc6e4b291879b13254`
- review: both findings addressed; no new breakage
- validation: reviewer reran `./gradlew --rerun-tasks :app:testDebugUnitTest :domain:test`; 35 tests passed
- regression tests: `generatedDocumentRequiresMatchingHumanApprovalHistory`, `recommendationCannotLinkFindingFromAnotherWorkspace`, `recommendationCannotLinkFindingFromAnotherAssessment`

## Task 5
- status: complete
- base: `b7fde4005ad6c91a61116d4bc2daef1a552f11e4`
- TDD: domain workflow tests failed before contracts/use cases; Room tests failed before persistence and exposed a nullable decision-converter defect; ViewModel tests failed before the workflow surface. Each target passed after its implementation/fix.
- Ruling: use a local `local-human` actor for the single-device workflow, restricted by an injectable workspace approver policy — authentication/role infrastructure belongs to the later Firebase security task, and a local-only MVP should not pretend to have it — cost if wrong: anyone with access to the local workspace can approve until real identity/role enforcement is added.
- review: direct self-review (user prohibited subagents); no blocking findings. Known local-identity limitation is recorded above.
- final verification: post-commit `./gradlew --rerun-tasks :app:testDebugUnitTest :domain:test assembleDebug` passed, 32 tests with 0 failures/errors; task-done also recorded the requested command.
Task 5: complete (commits b7fde40..a56f07d, tests: env JAVA_HOME=/home/tea/.local/android-toolchain/jdk-21.0.13.1+2 ANDROID_HOME=/home/tea/.local/android-sdk PATH=/home/tea/.local/android-toolchain/jdk-21.0.13.1+2/bin:/home/tea/.traycer/cli/bin:/home/tea/.nvm/versions/node/v20.20.0/bin:/home/tea/.local/bin:/home/tea/bin:/usr/local/bin:/usr/bin:/home/tea/.cache/copilot/pkg/linux-x64/1.0.104/ripgrep/bin/linux-x64 ./gradlew :app:testDebugUnitTest :domain:test assembleDebug → 52 actionable tasks: 52 up-to-date)

## Task 6
- status: complete implementation; independent review/verification passed
- implementation: Firebase AI adapter, KSP-generated structured schemas, strict source selection and telemetry mapping
- validation: `./gradlew :app:testDebugUnitTest :domain:test assembleDebug` passed under JDK 21 and Android SDK 35
- limitation: on-device model availability not runtime-verified on physical hardware
- report: `.superpowers/sdd/2026-11-25-reconciled-mvp-plan/task-6-report.md`

## Task 7
- status: complete implementation; independent review/verification passed
- implementation: continuity reserve, offline approved-record retrieval, freshness, activation, eligible local observations, and restart recovery
- validation: `./gradlew :domain:test :app:testDebugUnitTest :app:assembleDebug` passed under JDK 21 and Android SDK 35
- limitation: physical airplane-mode radio behavior not runtime-verified

## Task 8
- status: implementation and automated verification complete; final independent review blocked by agent quota and Traycer unavailability
- implementation: connectivity monitoring, WorkManager outbox retries, idempotent Firestore operation delivery, durable conflicts, human-approved reconciliation, automatic ledger outbox persistence, supported remote ledger snapshot application
- TDD: synchronization, payload parsing, ledger outbox, and local reconciliation tests were run red before implementation; all passed after changes
- validation: `./gradlew :app:testDebugUnitTest :domain:test :app:assembleDebug` passed; 37 app tests and 30 domain tests passed; `git diff --check` passed
- limitation: Firestore runtime delivery was not tested against a configured project/emulator; Firebase configuration and workspace rules remain required
- report: `.superpowers/sdd/2026-11-25-reconciled-mvp-plan/task-8-report.md`
- report: `.superpowers/sdd/2026-11-25-reconciled-mvp-plan/task-7-report.md`

## Task 9
- status: complete
- TDD: emulator authorization tests failed for member/provider access against the deny-all rules; application policy tests failed to compile before their production contracts existed
- implementation: deny-by-default membership/provider-grant/sync-operation rules, immutable payload validation, Firebase Email/Password sign-in, worker-side workspace authorization, debug/release App Check providers, emulator tests, and setup documentation
- validation: Firestore emulator rules 7/7; app tests 42/42; domain tests 30/30; debug and release builds passed; `git diff --check` passed
- Ruling: owner/member workspace roles both allow sync, while providers require approved permission grants — minimal model for the single-workspace MVP — cost if wrong: tighten role rules and retest before broader collaboration
- Ruling: membership and provider grants are provisioned only through a trusted process — prevents client self-granting workspace access — cost if wrong: new accounts require an administrative provisioning workflow before cloud sync
- Ruling: retain Node 20-compatible Firebase tooling despite full-audit advisories in development-only dependencies — npm's suggested direct fixes require major downgrades and production npm dependencies are absent — cost if wrong: developers using Firebase tooling remain exposed to reported advisories
- limitations: no configured Firebase project to verify live Auth, deployed rules, Firestore delivery, or App Check enforcement; emulator does not enforce App Check. Full npm audit reports 21 dev-only advisories (5 high, 16 moderate, 0 critical); `npm audit --omit=dev` reports none
- report: `.superpowers/sdd/2026-11-25-reconciled-mvp-plan/task-9-report.md`
Task 9: complete (implementation `8187fe0`, ledger `07d6573`; Firestore rules 7/7, app 42/42, domain 30/30, debug and release builds passed)

## Task 10
- status: automated acceptance and verification complete; device/live-service acceptance remains unverified
- implementation: added Room/domain integrated fictional Outlook disruption scenario and user-facing evidence index/demo instructions
- validation: targeted Outlook acceptance passed; full Gradle validation passed with 43 app tests and 30 domain tests, debug/release lint, and debug/release builds; Firestore rules emulator passed 7/7; `git diff --check` passed
- lint: 69 debug and 47 release warning entries, all warnings; version/dependency catalog recommendations, manifest data-extraction rules, Kapt/KSP recommendation, and missing application icon
- architecture review: no new interface or dependency changes; local approval is still attributed to `local-human`, not bound to Firebase Auth UID
- limitations: no Android device/emulator, no Firebase project/configuration, no live Outlook integration; physical airplane mode, UI E2E, live Auth/Firestore/App Check, and strict on-device AI runtime remain unverified
- independent review: direct review performed; delegated Traycer review unavailable because Traycer provider was disabled
- evidence: `docs/acceptance/reconciled-mvp-evidence.md`
