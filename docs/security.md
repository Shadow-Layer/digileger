# Security and Privacy

**Status:** Implemented controls and validation boundaries
**Last reconciled:** 2026-12-01

## Authentication

When `google-services.json` creates a Firebase App, the app presents email/password
authentication. Account creation or sign-in does not grant workspace access.
Without Firebase, the app is local-only.

Live Firebase Authentication is Not Verified.

When Firebase is configured but no account is signed in, IP-01 explicitly
allows Continue Locally. Local workspace creation and incident/continuity
workflows remain available. Sign-in is optional for local operation, and
cloud synchronization is never implied to be authorized by local-human identity.

IP-01 permits local navigation and Room incident capture while Firebase is
configured but signed out. This is local-device access, not cloud access.
Sign-in availability does not grant workspace membership; synchronization still
requires separately verified workspace membership or provider authorization.

## Authorization

Firestore allows workspace members (`owner` or `member`) and approved provider
grants. Read/write providers follow grant permissions. Membership and grant
documents are client deny-write and require trusted administration.

The Android authorization client separately checks membership and provider
grants before processing workspace synchronization.

## Workspace isolation

- Room uses workspace foreign keys and composite identities.
- Domain use cases validate actor and record workspace matches.
- Firestore operations are rooted under `workspaces/{workspaceId}`.
- Rules reject cross-workspace and mismatched operation fields.
- AI context is workspace-authorized and capped.

## Human approval

Only a human may approve/reject/defer recommendations or reconcile conflicts.
The current implementation uses the fixed `local-human` actor and authorizes it
only if workspace, kind, and existing workspace satisfy the local policy.

This is local-device trust, not binding to a Firebase UID.

## App Check

Debug builds install the debug provider. Release builds install Play Integrity.
Provider code exists; live token acquisition, enforcement, and suitable device
verification are Not Verified. Emulator rules do not enforce App Check.

## Sensitive data

- Do not commit `google-services.json`, service-account files, private keys,
  credentials, or privileged API configuration.
- AI context is bounded and workspace-authorized.
- Continuity reserve should contain only approved, confirmed relevant records.
- Room data is not encrypted by code in this repository; Android device and OS
  protections are environmental controls.

## Threat assumptions

- Device compromise may expose local Room data.
- Firebase account possession does not grant workspace role; role/grant
  documents remain separate.
- AI output is untrusted and cannot execute actions or approvals automatically.
- Remote payload collisions are preserved for review.
- Trusted provisioning is required for roles and provider grants.

## Required security validation

1. Deploy and test rules against a configured project.
2. Enforce App Check for used Firebase products.
3. Provision and verify member/grant documents by trusted administration.
4. Bind human approval actors to verified identities.
5. Perform device encryption/backup/recovery threat review.
6. Verify live Auth, Firestore, App Check, AI, and log redaction.
