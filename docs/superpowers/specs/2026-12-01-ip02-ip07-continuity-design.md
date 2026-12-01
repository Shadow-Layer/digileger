# IP-02 through IP-07 Continuity Implementation Design

**Status:** Approved by the continuous implementation authorization in the current task.

## Intent

Extend the local-first incident baseline into dependency impact assessment,
provider-neutral recovery proposals, human-reviewed contingency tasks,
permanent registry records, proactive preparation, and evidence-based readiness.

## Goals

- Separate business functions, processes, services, providers, dependencies,
  incidents, recovery plans, tasks, registry entries and readiness evidence.
- Use deterministic proposals and deterministic validation before persistence.
- Preserve IP-01 incident records and signed-out local operation.
- Keep all records workspace-scoped and locally authoritative.
- Require human review for relationships, plans and consequential actions.
- Preserve existing data through explicit Room migrations.

## Non-goals

- Live provider catalogs or compatibility claims.
- Live Copilot runtime deployment.
- External consequential operations.
- Cloud incident synchronization in this implementation.
- Enterprise-scale workflow, permissions or monitoring infrastructure.

## Architecture

Reuse the existing pure Kotlin domain plus Room repository pattern. Add typed
domain models and use cases, versioned Room payload entities, and one migration
per package. A generic `CapabilityProposal` transport is not sufficient: records
have explicit domain types and status enums, while JSON payloads only encode
optional lists and evidence details.

For IP-02, deterministic email failure rules create inferred impacts for the
eight named business activities and allow user confirmation/rejection/editing.

IP-03 stores existing-service recovery and alternative/workaround proposals
separately. Provider names remain user-entered.

IP-04 adds task statuses and atomic approval/task state transitions. Completion
does not change readiness.

IP-05 promotes confirmed relationships into permanent service registry rows.
Incremental registration remains possible.

IP-06 generates proposed contingency plans and preparation tasks for registered
critical services.

IP-07 derives readiness from explicit prerequisites and current verification
evidence. Generated instructions or completed tasks do not set readiness.

## Persistence

Room advances from v4 to v10 with migrations 4→5 through 9→10. Each migration
only adds tables or indexes. Existing Room data is preserved. All new primary
keys are composite `(workspaceId, id)` where applicable.

## AI boundary

The existing domain AI interfaces remain the integration boundary. IP-02–IP-07
run deterministic proposals locally. AI is optional and must return structured
proposals that pass deterministic validation. No proposal is approved
implicitly. Live Copilot configuration remains unverified.

