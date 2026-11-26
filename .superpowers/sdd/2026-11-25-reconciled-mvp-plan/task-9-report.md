# Task 9 — Security and Firebase Rules

## Execution status

Implementation, local automated verification, commit, and plan completion are
complete. Implementation commit: `8187fe0`; execution ledger commit: `07d6573`.

## Implementation

- Added deny-by-default Firestore rules for workspace membership, provider
  grants, and immutable synchronization operations.
- Membership roles `owner` and `member` can synchronize. Provider access is
  separate and requires an `approved` grant with explicit permissions; write
  permission also permits reads for idempotent transaction delivery.
- Membership and provider-grant records are not client-writable. Sync payload
  shape, workspace/operation identity, and size are validated against the
  document path.
- Added Firebase emulator configuration and seven isolated rules tests for
  unauthenticated, cross-workspace, unknown-role, provider-grant, immutable
  operation, and client-provisioning cases.
- Added Firebase Email/Password sign-in and registration, sign-out, a
  fail-closed cloud sync identity/authorization gate, and local-only mode when
  Firebase is not configured.
- Added App Check initialization with the debug provider for debug builds and
  Play Integrity for release builds.
- Updated setup documentation for Firebase configuration, trusted workspace
  provisioning, rule deployment, and App Check setup.

## TDD and validation

- The initial emulator run against deny-all rules showed the authorized member
  and provider cases failing as expected.
- `npm ci --no-audit --no-fund && npm run test:rules`: **7/7 rules tests
  passed** with the Firestore emulator.
- The new Android authorization-policy tests first failed to compile because
  their production contracts did not exist; all five passed after
  implementation.
- `:app:testDebugUnitTest :domain:test :app:assembleDebug :app:assembleRelease`:
  **42 app tests and 30 domain tests passed; debug and release builds
  succeeded.**
- `git diff --check` passed.
- `npm audit --omit=dev`: **0 vulnerabilities**. Full `npm audit` reports
  21 advisories in the development-only emulator/test toolchain (5 high, 16
  moderate, 0 critical). The automated fix proposal requires major dependency
  downgrades; no npm dependencies ship in the Android app.

## Limitations

- No Firebase project or `google-services.json` is configured in this
  workspace. Live email/password authentication, rule deployment, App Check
  token validation/enforcement, and Firestore delivery against a real project
  were not exercised.
- Firestore emulator tests do not enforce App Check.
- A new account receives no workspace permission by itself. A trusted
  administrative process must provision the membership or customer-approved
  provider grant; the Android client cannot create or change those records.
- Debug App Check requires registering the generated debug token in the
  Firebase console. Release Play Integrity also requires project-side setup.

## Rulings

- Membership roles `owner` and `member` both permit synchronization; provider
  reads and writes remain separate customer-approved grant permissions.
  Rationale: this is the smallest role model consistent with the single-workspace
  MVP and distinct provider authorization. Cost if wrong: the membership role
  contract and its tests/rules must be tightened before broader collaboration.
- Membership and provider-grant records are trusted-process provisioned, never
  client-created. Rationale: self-service writes would let an authenticated
  user grant themselves access. Cost if wrong: account registration alone
  cannot bootstrap cloud access; an owner-provisioning service or workflow is
  still needed.
- Retained the Node 20-compatible Firebase emulator/test versions despite
  full-audit advisories in development-only dependencies. Rationale: npm's
  proposed direct fixes downgrade Firebase SDK/rules tooling to older major
  versions, while production npm dependencies are absent. Cost if wrong:
  developers running Firebase test/deploy commands remain exposed to the
  reported dependency advisories; reevaluate before production deployment.
