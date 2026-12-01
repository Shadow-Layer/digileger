# IP-01 — Emergency Incident Intake Design

**Status:** Draft for product-owner approval  
**Scope:** First implementation package after the IP-00 baseline  
**Repository baseline inspected:** `3af7141`

## Intent

Let a new business user record a service disruption immediately, even when
Firebase is not configured, the user is signed out, or the device is offline.
The first supported demonstration is a provider-neutral report that the
business's primary email service is failing. Saved incident information must
be available to local assessment workflows and later packages without asking
the user to enter it again.

## Goals

- Keep workspace creation and incident intake available as local operations.
- Collect useful diagnostics progressively; incomplete answers do not block
  saving or continuing.
- Preserve the distinction between user-reported details and provisional
  system classification.
- Persist an incident locally with workspace, timestamps, and responsible
  local actor.
- Hand the saved incident into the existing assessment journey as the
  starting context for IP-02.
- Preserve current Room-first architecture, offline behavior, and workspace
  isolation.

## Non-goals

- Automated provider status checks, Microsoft Graph, or other external
  provider/device/network integrations.
- AI inference or Copilot SDK deployment in this package. IP-01 can use
  deterministic, explainable diagnostic rules; AI proposals belong in later
  assessment/recovery packages and must use the approved backend-hosted
  Copilot adapter.
- Recovery recommendations, alternative-provider catalogs, contingency
  approval, task orchestration, or readiness monitoring.
- Treating local-human approval as Firebase identity or performing external
  consequential actions.

## Anti-goals

- Requiring Firebase sign-in before creating a local workspace or incident.
- Requiring all diagnostic fields before the user can proceed.
- Saving a provisional cause as a confirmed business fact.
- Inventing provider status or compatibility information.
- Silently uploading every local workspace after a user signs in.

## Approaches considered

1. **Add the intake to the existing Android/domain/Room architecture
   (selected).** Keep incident capture local-first, use a workspace-scoped
   Room record and domain workflow, and keep cloud delivery gated by
   authentication plus independently verified membership. This reuses the
   existing source of truth and needs no new infrastructure.
2. **Create a backend-first incident service.** This would add a dependency
   and deployment surface before live Firebase credentials are available,
   make the emergency journey depend on connectivity, and conflict with the
   approved local-first decision. Not selected.

The selected approach follows the approved architecture decisions and the
existing application boundaries.

## User journey

1. Open DigiLedger. If Firebase is configured but there is no signed-in user,
   the user can still continue in local mode; sign-in remains optional for
   local capture.
2. Create or select a local workspace.
3. Choose a provider-neutral service category (initially Email or Other) and
   optionally name the provider.
4. Describe the failure. The app asks targeted follow-ups for approximate
   start time, affected users/scope, severity, affected activities, access to
   other internet services, and intermittent vs complete failure.
5. Show which information is missing. Each answer may be skipped.
6. Show a clearly labelled provisional cause assessment with its reason and
   source; allow proceeding when the cause remains unknown.
7. Save the incident and open/create an assessment associated with it. IP-02
   will add generated dependency and impact proposals to this handoff.

## Proposed implementation

### Application and navigation

- Add an incident-intake feature following the existing Compose screen,
  ViewModel, factory, and repository patterns.
- Adjust the current authentication gate so local workspace, ledger, incident,
  assessment, and continuity screens remain reachable while signed out.
- Keep cloud synchronization inaccessible unless Firebase authentication is
  valid and the existing workspace authorization check independently confirms
  membership or an approved write grant.
- Do not infer cloud ownership or upload eligibility from local-human or from
  Firebase sign-in alone.
- Add an explicit saved-incident-to-assessment handoff. Reuse the current
  assessment workflow and add an optional incident reference to an assessment
  if required to retain that relationship.

### Domain and persistence

- Add a typed incident domain concept and repository contract in `domain`.
- Persist the incident in a new workspace-scoped Room entity/table. Use stable
  record IDs; store created/updated timestamps and a local actor identifier.
- Store provider name as optional user-entered text, not as a catalog lookup.
- Store diagnostic answers as optional values so unknown and skipped answers
  remain distinguishable.
- Store reported facts independently from provisional cause classification.
  Cause options should cover provider-wide, account/authentication,
  configuration, network, device-specific, and unknown. The provisional
  result must include a concise explanation and system/rule provenance.
- Keep any deterministic classifier conservative: contradictory or
  insufficient answers result in Unknown, not a forced guess.
- Add an explicit migration from Room v3; enable Room schema export and check
  in the generated schema. Do not use destructive migration or fallback.
- Persist local incident edits first. If an operation is synchronized later,
  it must use a stable ID, an explicit payload schema version, idempotent
  handling, workspace validation, and conflict preservation. No new cloud
  operation is required to complete the local intake.

### Diagnostic question behavior

- Questions are conditional and can be skipped.
- If other internet services also fail, suggest a provisional network issue.
- If multiple users report the same service failure while other internet
  services work, suggest a provisional provider-wide issue.
- If only one user/device is affected while other users can use the service,
  retain account/authentication or device-specific as unresolved alternatives;
  ask whether the same account works on another device before preferring one.
- If answers conflict or do not distinguish causes, label cause Unknown and
  explain what information would help.
- These rules are suggestions for investigation, not provider verification.

### Privacy and security

- Never request passwords, tokens, mailbox contents, or service credentials.
- Keep diagnostic input limited to the incident and current workspace.
- Do not send information to an AI service in IP-01.
- Redact incident details from routine logs.
- Use workspace-scoped local queries and relationship checks.
- Keep local-human attribution explicitly local and non-Firebase-verified.

## Validation and acceptance

Add focused tests alongside implementation:

- Domain validation accepts incomplete reports and rejects malformed IDs or
  cross-workspace references.
- Deterministic provisional classification covers each category, unknown,
  skipped answers, and contradictory answers.
- Room persistence and migration preserve existing v3 workspace/ledger/
  assessment/approval/continuity/outbox/conflict data.
- Room incident records and any assessment link are isolated by workspace.
- Offline creation and reload work without Firebase initialization.
- UI/ViewModel tests cover relevant follow-up questions, skippable fields,
  error presentation, incident save, and assessment handoff.
- Authentication-gate tests demonstrate local access while signed out and
  cloud authorization still requiring authenticated, verified membership.
- Sync tests verify schema version, stable ID/idempotency, workspace binding,
  and explicit conflicts if incident operations are added in this package.

Acceptance is limited to automated local tests and any UI behavior those tests
actually exercise. Live Firebase, live provider status, Copilot runtime, and
physical-device offline behavior remain Not Verified unless separately tested.

## Open decisions

No material product decision remains for IP-01 under the approved architecture
decisions. Implementation may settle UI wording, field layout, and exact
conservative rule thresholds, recording those as implementation details. The
optional incident-to-assessment field should be added only if needed for a
durable handoff; avoid creating a parallel impact-assessment model in IP-01.
