# Reconciled MVP Baseline

**Status:** Approved by project owner
**Approval date:** 2026-11-25
**Controlling project:** Digital Services Assessment and Preparedness Platform
**Competition:** Firebase Hybrid AI Hackathon 2026

## Intent

Deliver one native Android MVP that helps an SME discover and assess its digital environment, maintain a structured digital services ledger, prepare approved continuity information, use hybrid AI with explicit execution boundaries, and preserve human authority over consequential recommendations and changes.

The November 19 charter supplies the controlling continuity demonstration and five-stage operating cycle. The November 20 scope documents supply the broader discovery, assessment, recommendation, documentation, workspace, and provider capabilities. The reconciliation combines these rather than allowing one document to silently replace the other.

## Approved Product

An authenticated SME can:

1. Create or open a workspace.
2. Complete guided discovery of digital services, providers, assets, operations, responsibilities, dependencies, and unknown information.
3. Build and inspect a structured ledger.
4. Run an assessment that distinguishes confirmed gaps, potential weaknesses, missing information, unverified arrangements, and stale information.
5. Link findings to evidence and recorded dependencies.
6. Request AI-assisted findings or recommendations.
7. Review and approve proposed recommendations or preparedness changes.
8. Generate practical implementation documentation from approved assessment and recommendation data.
9. Keep approved continuity records and procedures available locally.
10. Continue a bounded offline workflow.
11. Queue eligible updates for synchronization.
12. Review cloud reconnection, conflicts, acknowledgements, and reconciliation proposals.

The primary demonstration is allowed to use a fictional SME and a bounded fictional Microsoft 365/Outlook disruption. It must not imply that simulated integrations or infrastructure changes are live.

## Five-Stage Operating Cycle

The approved application experience follows:

**Know → Remember → Prepare → Respond → Reconcile**

- **Know:** Guided discovery and ledger.
- **Remember:** Assets and approved local continuity information.
- **Prepare:** Assessment findings, readiness gaps, and approved plans.
- **Respond:** Offline retrieval, procedures, and eligible operational updates.
- **Reconcile:** Review and approve synchronized changes and conflicts.

## P0 - Essential

These capabilities are required for a complete MVP:

- Single fictional SME workspace.
- Workspace authentication and data isolation.
- Guided discovery.
- Canonical services, providers, assets, business processes, dependencies, responsibilities, evidence, and preparedness records.
- Ledger relationship inspection.
- Missing, unknown, unverified, stale, and confirmed state distinctions.
- Assessment session, findings, evidence association, and prioritisation.
- AI-assisted analysis or recommendation with structured validation.
- Human review and approval before consequential changes.
- Approved continuity reserve available through Room/SQLite.
- Offline approved-record retrieval.
- Offline eligible-update persistence and restart recovery.
- Transactional synchronization outbox.
- Synchronization acknowledgement and duplicate protection.
- Conflict preservation and human-approved reconciliation.
- Firebase Authentication and App Check.
- Observable inference source for local and cloud AI.
- Documentation generation from approved assessment data.

## P1 - Important

These capabilities are included if they fit the implementation and verification gates:

- Authorised provider-led access to one customer workspace.
- Genuine strict on-device inference using Firebase AI Logic when verified hardware and SDK support it.
- Genuine strict cloud inference through Firebase AI Logic.
- Connectivity-aware continuity activation.
- Synthetic order or operational-record workflow.
- Plan review and testing dates.
- Readiness and freshness indicators.
- Assessment history.
- Plan and recommendation version history.

P1 work must not replace P0 delivery or introduce unsupported guarantees.

## P2 - Deferred

The MVP does not need:

- Advanced reporting.
- Extensive assessment template libraries.
- External production integrations.
- Advanced provider administration.
- Complex collaboration.
- Advanced architecture visualisation.
- Automated monitoring.
- Real-time multi-device editing.

## Exclusions

The following remain outside the MVP unless separately authorized:

- Autonomous infrastructure modification or recovery orchestration.
- Automatic DNS, certificate, server, application, or cloud configuration changes.
- Live Microsoft Graph, payment gateway, or other business-platform integration.
- Automatic network, device, service-account, or infrastructure discovery.
- Continuous vulnerability scanning or penetration testing.
- Compliance certification.
- Autonomous AI agents executing business actions.
- Custom model training or federated learning.
- Multi-agent orchestration.
- Full mailbox or data-platform backup.
- Full backup/disaster-recovery systems.
- Full enterprise asset management or enterprise architecture modeling.
- Complete MSP, billing, procurement, CRM, accounting, or multi-tenant administration systems.

## Architecture and Data Authority

- Native Android with Kotlin and Jetpack Compose.
- Room/SQLite is the local operational source of truth.
- Firestore is the cloud synchronization and shared-record layer.
- WorkManager is used for controlled background synchronization.
- Firebase Authentication provides identity.
- Firebase App Check protects configured application access.
- Firebase AI Logic provides strict on-device and strict cloud execution paths.
- AI outputs are proposals or assessments until reviewed.
- Verified ledger records, AI suggestions, assumptions, unknowns, and stale records remain distinguishable.
- The domain layer does not depend on Compose or Firebase SDK implementation types.
- Stable identifiers, provenance, verification state, freshness, and workspace ownership are mandatory.

## AI Boundaries

- `ONLY_ON_DEVICE` is used when a verified request is explicitly intended for local inference.
- `ONLY_IN_CLOUD` is used when a request requires the cloud inference path.
- The application never silently presents a cloud fallback as local inference.
- Local ledger retrieval remains usable when on-device AI is unavailable.
- AI output must conform to an application-defined structured schema and business validation.
- AI output cannot silently modify confirmed records or approve itself.
- Missing information and uncertainty must remain visible.

## Synchronization and Offline Rules

- Local changes are committed before synchronization is attempted.
- A transactional outbox preserves eligible pending operations.
- A submitted operation remains pending until server acknowledgement.
- Stable operation identifiers prevent duplicate application.
- Conflicts are preserved and presented for human review.
- Consequential conflicts are never auto-resolved.
- Synchronization failures retain pending work and show retry state.
- The reserve identifies selected content and last synchronization time.

## Security and Governance

- Workspace records are isolated by workspace authorization.
- User roles and provider authorization are distinct.
- Data minimization applies to the local continuity reserve.
- Sensitive configuration and credentials are never committed.
- All consequential AI recommendations require explicit user approval.
- Provider access requires customer authorization.

## Acceptance Baseline

The reconciled MVP is complete only when evidence demonstrates:

- The documented workspace and ledger workflow work end to end.
- Guidance discovers and represents services, processes, providers, assets, dependencies, and unknown information.
- Assessment findings, evidence, gaps, and recommendations are reviewable.
- Approved continuity records survive app restart and airplane-mode use.
- Offline updates survive restart and resynchronize safely.
- Strict on-device and strict cloud requests execute independently when hardware support is available.
- Inference source telemetry is visible or verifiable.
- Conflicts are preserved and require human reconciliation.
- Authentication and workspace isolation are enforced.
- Clean build, unit tests, integration tests, and relevant end-to-end evidence pass.

## Verification Gates

The following remain feasibility gates, not assumed capabilities:

- Android Studio/SDK/JDK compatibility.
- Gemini Nano/AICore availability on the target device.
- Firebase AI Logic support for the selected SDK and execution modes.
- Firebase Authentication and App Check configuration.
- Firestore rules and synchronization behavior.
- Network-disabled on-device inference behavior.
- Submission requirement interpretation.

A failed verification gate must be recorded as a limitation or blocker, not silently replaced with a false implementation claim.

## Authority and Change Control

This document is the approved reconciled baseline. Product scope, architecture, technology, priorities, feature additions, and acceptance decisions remain subject to project-owner authority.

The Development Plan governs delivery sequencing. DP-13 through DP-30 remain implementation issue specifications subject to dependency verification and scope ownership.
