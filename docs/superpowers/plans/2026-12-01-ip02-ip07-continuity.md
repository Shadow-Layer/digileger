# IP-02 through IP-07 Continuity Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (``) syntax for tracking.

**Goal:** Implement dependency impact, recovery alternatives, task orchestration, permanent registry, proactive preparation and evidence readiness locally through IP-07.

**Architecture:** Add pure Kotlin domain workflows and Room persistence. Advance Room v4→v10 with one preserving migration per package. Expose complete local Compose/ViewModel flows and keep AI/provider integrations behind optional boundaries.

**Tech Stack:** Kotlin/JVM, Room 2.6.1, Jetpack Compose, JUnit/Robolectric.

**Spec:** `docs/superpowers/specs/2026-12-01-ip02-ip07-continuity-design.md`

## Global Constraints
- Preserve IP-01 local-first incident and signed-out behavior.
- Do not require Firebase for local workflows.
- Never treat authentication as workspace membership.
- Keep stable IDs, workspace composite identities, and no destructive migrations.
- Keep AI suggestions separate from approved business records.
- Never invent provider compatibility, catalog, pricing or availability.
- External consequential actions remain manual.
- Completion of tasks never automatically implies readiness.

## Review Focus
- Email outage must propose all eight impact functions as inferred, with explanations.
- Confirmation/rejection/editing must preserve each proposal's approval state.
- Cross-workspace service, task or readiness identifiers must be rejected.
- A task marked verified or instructions generated must not make readiness ready.
- Readiness stale/blocked states must derive from evidence and prerequisites.
- Migration from v4 must preserve incidents and assessments.

---

### Task 1: IP-02 dependency and impact domain
- Create: `domain/src/main/kotlin/com/digileger/domain/DependencyImpactWorkflow.kt`
- Test: `domain/src/test/kotlin/com/digileger/domain/DependencyImpactWorkflowTest.kt`
- Add deterministic email impacts, relationship review states, and repository contract.
- Add Room persistence and migration 4→5, with migration-preservation tests.

### Task 2: IP-03 recovery alternatives domain
- Create: `domain/src/main/kotlin/com/digileger/domain/RecoveryWorkflow.kt`
- Test: `domain/src/test/kotlin/com/digileger/domain/RecoveryWorkflowTest.kt`
- Add existing-service recovery and alternative/workaround proposals with complete specifications.
- Add Room persistence and migration 5→6.

### Task 3: IP-04 contingency orchestration
- Create: `domain/src/main/kotlin/com/digileger/domain/ContingencyTaskWorkflow.kt`
- Test: `domain/src/test/kotlin/com/digileger/domain/ContingencyTaskWorkflowTest.kt`
- Add task lifecycle, approval, owners, evidence, completion notes and audit records.
- Add Room persistence and migration 6→7.

### Task 4: IP-05 permanent registry
- Create: `domain/src/main/kotlin/com/digileger/domain/ServiceRegistryWorkflow.kt`
- Test: `domain/src/test/kotlin/com/digileger/domain/ServiceRegistryWorkflowTest.kt`
- Add functions, processes, registry services, providers, relationships and incident reuse.
- Add Room persistence and migration 7→8.

### Task 5: IP-06 contingency preparation
- Create: `domain/src/main/kotlin/com/digileger/domain/ContingencyPreparationWorkflow.kt`
- Test: `domain/src/test/kotlin/com/digileger/domain/ContingencyPreparationWorkflowTest.kt`
- Add failure scenarios, consequences, alternatives, prerequisites, tasks and prioritization.
- Require human approval before approved plans.
- Add Room persistence and migration 8→9.

### Task 6: IP-07 readiness
- Create: `domain/src/main/kotlin/com/digileger/domain/ReadinessWorkflow.kt`
- Test: `domain/src/test/kotlin/com/digileger/domain/ReadinessWorkflowTest.kt`
- Add readiness states, evidence, prerequisites, due dates, responsibility and derived readiness.
- Add Room persistence and migration 9→10.

### Task 7: Integrate local UI and verification
- Add incident/impact/recovery/registry/readiness entry points in Compose navigation.
- Register repositories, migrations and ViewModels.
- Run domain tests, app tests, migration tests, assemble and final diff/TODO review.
