# Product Definition

**Status:** Approved reconciled MVP baseline
**Baseline approval:** 2026-11-25
**Rerun reconciliation:** 2026-12-01
**Controlling specification:** [Reconciled MVP Baseline](superpowers/specs/2026-11-25-reconciled-mvp-baseline.md)

## Overview

BuildHybridAI / DigiLedger is a native Android product that helps a small or
medium enterprise (SME) inventory and assess its digital environment, preserve
approved continuity information, and make preparedness decisions under explicit
human control. It combines a manual ledger, evidence-based assessment,
hybrid-AI findings, offline-first local data, and controlled Firebase
synchronization.

## Elevator pitch

DigiLedger turns a scattered understanding of digital services, providers,
assets, processes, dependencies, and readiness records into a workspace-scoped
ledger. It can assess gaps and produce proposed recommendations, but confirmed
records and consequential decisions remain human-controlled.

## Problem statement

SMEs frequently lack a complete, reviewable picture of which digital services
support operations, how providers and assets depend on one another, what
responsibilities exist, and which continuity arrangements are current. Existing
information is fragmented and may be inferred, stale, or unknown. During
disruption, operators need approved local procedures and records without
depending on a live cloud or AI service. The MVP addresses this bounded
problem; it does not claim to perform discovery or recovery autonomously.

## Target customer and primary user

- **Target customer:** An SME or fictional SME workspace responsible for
  digital operations and preparedness.
- **Primary user:** A person acting for that SME who creates and reviews the
  digital-services ledger and approved continuity information.
- **Additional approved role:** A provider with customer-authorized read or
  write access, when workspace provisioning and Firebase configuration exist.

No broad MSP, CRM, procurement, or enterprise administration platform is implied.

## Value proposition

- Preserves unknown and unverified information instead of silently converting
  uncertainty into fact.
- Keeps the ledger and approved reserve usable locally through Room/SQLite.
- Makes provenance, verification, freshness, approval, and synchronization
  states inspectable.
- Uses AI to propose structured findings, while retaining human review and
  consequential approval.
- Simulates and reviews synchronization conflicts rather than silently
  overwriting local or remote payloads.

## MVP scope

The approved P0 scope is:

1. One fictional or real local SME workspace.
2. Guided discovery and a ledger for services, providers, assets, processes,
   dependencies, responsibilities, evidence, and readiness.
3. Confirmed, proposed, unknown, unverified, and stale distinctions.
4. Assessment sessions, findings, evidence association, and prioritization.
5. Strict on-device or strict cloud AI-assisted analysis behind domain
   interfaces, subject to runtime and hardware feasibility gates.
6. Human review and approval for consequential recommendations.
7. Approved continuity records and procedures in Room/SQLite.
8. Offline activation and eligible operational-update persistence.
9. A transactional synchronization outbox with acknowledgements and stable
   operation IDs.
10. Conflict preservation and human-approved reconciliation.
11. Firebase Authentication, App Check, and workspace authorization where
    Firebase is configured.
12. Document generation containing only approved recommendations and preserved
    evidence/uncertainty labels.

## P1 and P2 boundary

P1 items include provider-led access, verified strict AI on supported hardware,
synthetic operational records, plan and readiness dates, and history. P1 work
must not displace P0 verification. P2 items such as advanced reporting,
monitoring, template libraries, real-time multi-device editing, and extensive
provider administration are deferred.

## Explicit exclusions

## IP-01 emergency incident intake

The first incident-response journey allows a local workspace to report an email
or other service disruption, preserve unknown and skipped answers, and hand the
saved incident into an impact assessment. Provider names are user-entered and
provider-neutral. The incident cause is a proposed, unverified rule-based
assessment, not a confirmed diagnosis or provider-status result.

## IP-02 through IP-07 continuity extensions

The implementation extends the local incident baseline with deterministic
dependency impacts, recovery options, task tracking, a permanent registry,
contingency plans, and evidence-derived readiness. These are local proposals
and records requiring applicable human review. They do not create live provider
integrations or external recovery actions.

The MVP excludes autonomous infrastructure modification or recovery;
DNS/certificate/server/cloud changes; live Microsoft Graph or payment-platform
integration; automatic network/device/service discovery; vulnerability
scanning; compliance certification; autonomous AI actions; model training;
multi-agent orchestration; full backup/DR systems; and full enterprise asset
management or provider administration.

The Outlook demonstration is fictional and does not imply live Outlook,
Microsoft Graph, infrastructure, or network integration.

## Core journeys

The approved operating cycle is **Know → Remember → Prepare → Respond →
Reconcile**:

1. **Know:** Create or select a workspace and guided ledger entries.
2. **Remember:** Inspect assets and approved local continuity records.
3. **Prepare:** Create an assessment, findings, evidence references, and
   proposed recommendations.
4. **Respond:** Activate continuity locally and record eligible updates.
5. **Reconcile:** Synchronize, inspect conflicts, and approve reconciliation.

## Assumptions and constraints

- Room/SQLite is the current local authority.
- The app runs on Android API 26+; target/compile SDK is 35.
- Firebase configuration is optional for local-only operation.
- Local Human approval is represented by the fixed `local-human` actor in the
  current implementation and is not yet cryptographically bound to a Firebase UID.
- Strict AI is a feasibility gate, not a guaranteed capability.
- Firestore is currently used primarily for idempotent operation delivery,
  not as a full local mirror.
- Android UI is Compose-based and domain operations are synchronous repository
  contracts; callers perform repository work off the main thread.

## Success criteria

Success requires observable evidence for the approved workflow: workspace
and ledger behavior, assessment and evidence review, approval, continuity
survival, restart/reconnect delivery, strict AI source behavior where supported,
authentication and isolation, build/test execution, and human reconciliation.
Live UI, physical connectivity, Firebase project, App Check, and device-AI
successes remain **Not Verified** unless separately demonstrated.
