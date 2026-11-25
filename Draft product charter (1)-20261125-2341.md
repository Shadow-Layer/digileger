# Draft product charter (1)

**User:** Anonymous  
**Created:** 11/20/2026 16:30:23  
**Updated:** 11/20/2026 22:22:03  
**Exported:** 11/25/2026 23:41:34  
**Link:** [https://chatgpt.com/g/g-p-6af69f1fdfa481918a272db43c4009b2-hachathon-1/c/6b00597d-a4fc-83e9-bcb6-21fac737f719](https://chatgpt.com/g/g-p-6af69f1fdfa481918a272db43c4009b2-hachathon-1/c/6b00597d-a4fc-83e9-bcb6-21fac737f719)  

## Response:
20/11/2026, 16:25:11 · gpt-6-mini

DP-06 is the architecture deliverable for the approved MVP. The architecture baseline below preserves the local-first design, explicit separation of on-device and cloud AI, and human-controlled reconciliation.

**Status and dependency position**

- **Live status\:** Not verified. `IssueDraft` does not establish the current GitHub Project status.
- **Recommended dependencies\:** Approved Project Charter, DP-03 (MVP scope and exclusions), DP-05 (MVP acceptance criteria), and the product concept decision.
- **Implementation gates\:** Android device compatibility, Gemini Nano/AICore availability, Firebase AI Logic SDK support, and verified execution modes.
- **No board changes or implementation status changes have been made.**

## DP-06 - Application Architecture Baseline

**document: **

# DP-06 - Application Architecture Baseline

**Workstream:** Architecture  
**Priority:** Critical  
**Status:** Proposed - pending technical review and approval  
**Scope:** Approved MVP only

## 1. Architecture objective

Design a local-first Android application that maintains a business-specific Digital Services Ledger and Continuity Reserve.

The application must remain useful during connectivity disruptions. It must support approved offline workflows, use on-device AI where verified and available, use cloud AI when connectivity is available, and reconcile local changes with cloud records after reconnection.

The architecture must support the product operating cycle:

**Know → Remember → Prepare → Respond → Reconcile**

The application is an operational preparedness and continuity tool. It is not a general-purpose cybersecurity platform, autonomous IT administrator, or complete disaster-recovery suite.

## 2. Architecture principles

1. **Local-first operation:** Core ledger and continuity data must remain accessible without internet connectivity.
2. **Local source of truth:** Room/SQLite is the source of truth for the active local workspace.
3. **Explicit AI execution:** Local and cloud inference must use distinct, identifiable execution paths.
4. **Human authority:** AI-generated recommendations do not automatically become approved business actions.
5. **Controlled synchronization:** Local changes must survive interruption and be synchronized safely.
6. **Data provenance:** The application must distinguish verified information from AI suggestions, assumptions, unknowns, and stale records.
7. **Minimum viable complexity:** No additional infrastructure or architectural components without a demonstrated MVP requirement.
8. **Observable behavior:** Offline operation, inference location, synchronization, and reconciliation must be demonstrable and testable.

## 3. High-level architecture

### Application layer

- Android application
- Kotlin
- Jetpack Compose
- ViewModel
- Kotlin Coroutines and Flow

Responsibilities:
- Present the ledger and continuity workspace.
- Display connectivity and synchronization states.
- Present AI analysis and recommendations.
- Collect user approval or rejection of proposed actions.
- Expose clear offline and degraded-mode behavior.

### Domain layer

Contains the application rules and use cases.

Proposed responsibilities:
- Manage ledger records.
- Build continuity snapshots.
- Evaluate readiness.
- Prepare incident context.
- Request AI analysis.
- Validate proposed actions.
- Record user decisions.
- Queue local changes for synchronization.
- Reconcile local and cloud records.

The domain layer must not depend directly on Compose UI components or Firebase SDK implementation details.

### Data layer

**Primary local database:** Room over SQLite.

Responsibilities:
- Persist ledger records.
- Persist continuity snapshots.
- Store offline operational updates.
- Store AI-generated suggestions and their provenance.
- Maintain the synchronization outbox.
- Preserve unresolved conflicts.

**Cloud services:**
- Firebase Authentication
- Cloud Firestore
- Firebase App Check
- Firebase AI Logic
- WorkManager for background synchronization

Room remains the local source of truth for the active workspace. Firestore is the cloud synchronization and shared-record layer, not a replacement for local persistence.

## 4. Proposed component structure

```text
Android Application
│
├── Presentation
│   ├── Dashboard
│   ├── Digital Services Ledger
│   ├── Continuity Reserve
│   ├── Readiness
│   ├── Incident Response
│   ├── AI Assistant
│   └── Synchronization Status
│
├── Domain
│   ├── Ledger Management
│   ├── Readiness Evaluation
│   ├── Continuity Snapshot
│   ├── Incident Analysis
│   ├── Action Approval
│   └── Reconciliation
│
├── Data
│   ├── Local Database (Room)
│   ├── Repositories
│   ├── Transactional Outbox
│   ├── Cloud Data Source (Firestore)
│   └── Synchronization Worker
│
├── AI
│   ├── AI Service Interface
│   ├── On-device AI Adapter
│   ├── Cloud AI Adapter
│   ├── Context Builder
│   └── Output Validation
│
└── Platform
    ├── Connectivity
    ├── Authentication
    └── App Check
```

This is a logical component structure, not a requirement to create separate Gradle modules for every component.

## 5. Digital Services Ledger data model

The MVP ledger contains six categories.

| Category | Purpose | Example |
|---|---|---|
| Services | Records digital services used by the business | Microsoft 365, payment platform |
| Dependencies | Records what services rely on | Internet, DNS, identity provider |
| Operations | Records essential business processes | Order processing, dispatch |
| Assets | Records essential operational information and resources | Order records, contact lists |
| Contingencies | Records alternative procedures and arrangements | Alternative communication channel |
| Readiness | Records preparedness and identified gaps | Backup availability, recovery procedure |

### Supporting entities

The following entities are proposed to support the MVP:

- Business
- Workspace
- LedgerRecord
- ContinuitySnapshot
- ReadinessCheck
- Incident
- IncidentImpact
- Action
- Evidence
- SyncOperation

These are logical entities. Their final database representation must be reviewed before implementation.

### Data provenance

Every material ledger record or AI-generated recommendation should carry an appropriate provenance state.

Proposed values:

- `VERIFIED`
- `BUSINESS_CONFIRMED`
- `AI_SUGGESTED`
- `INFERRED`
- `UNKNOWN`
- `STALE`

Each record should also support relevant metadata, such as:

- Creation and update timestamps
- Source or evidence reference
- Last verification timestamp
- Record revision
- Approval state where applicable

An AI-generated statement must not be presented as a verified business fact.

## 6. Continuity Reserve

The Continuity Reserve is the locally available collection of selected operational records and approved procedures required to support continuity during disruption.

It must not be treated as a complete backup of every business system.

### Required behavior

1. Select relevant records from the local ledger.
2. Build a continuity snapshot.
3. Persist the snapshot locally.
4. Display its creation and last-update timestamps.
5. Identify stale or unverified information.
6. Make approved procedures accessible without connectivity.
7. Allow supported offline operational updates.
8. Preserve those updates until synchronization succeeds.

The reserve should contain only information needed for the approved continuity workflows.

Passwords, private keys, authentication tokens, payment credentials, and other secrets must not be stored as ordinary ledger or reserve records.

## 7. Hybrid AI architecture

The application uses two distinct inference paths.

### A. On-device AI

**Technology target:** Gemini Nano through Android AICore, accessed through the supported Firebase AI Logic Android SDK path where available.

Responsibilities:
- Analyze locally available ledger information.
- Summarize selected continuity records.
- Help staff interpret approved procedures.
- Assist with supported offline operational tasks.
- Structure proposed updates for user review.

Constraints:
- Must work without internet connectivity after the required model and runtime are available.
- Must not silently fall back to cloud inference.
- Must use an explicit on-device execution mode.
- Must report when local inference is unavailable.
- Must not claim that an operation was performed locally unless execution evidence confirms it.

### B. Cloud AI

**Technology target:** Gemini through Firebase AI Logic.

Responsibilities:
- Analyze supplied incident context.
- Help interpret broader incident information.
- Compare incident information with the business ledger.
- Identify possible impacts and readiness gaps.
- Assist with reconciliation after connectivity returns.

Constraints:
- Requires connectivity.
- Must receive only the context required for the task.
- Must not automatically approve consequential changes.
- Must identify AI-generated conclusions as suggestions.
- Must not overwrite locally approved records without the defined reconciliation process.

### C. AI routing

The application must make the execution choice explicit.

Conceptual interface:

```kotlin
enum class AiExecutionMode {
    ON_DEVICE_ONLY,
    CLOUD_ONLY
}

data class AiResult(
    val content: String,
    val executionMode: AiExecutionMode,
    val modelIdentifier: String?,
    val success: Boolean,
    val error: String?
)

interface AiService {
    suspend fun analyze(
        request: AiRequest,
        mode: AiExecutionMode
    ): AiResult
}
```

This is an architectural abstraction, not a claim that these are exact Firebase SDK types or method signatures.

The implementation must map these concepts to the actual supported SDK API.

`PREFER_ON_DEVICE` must not be used as proof of offline execution because fallback behavior can make the execution location ambiguous.

### D. Context construction

The AI layer must not receive the entire database indiscriminately.

The application should:

1. Retrieve relevant records from Room.
2. Filter by the requested task or incident.
3. Include the required provenance and timestamps.
4. Exclude secrets and unrelated personal information.
5. Construct a bounded AI request.
6. Validate the returned structure.
7. Store the result as a suggestion until reviewed.

For the 500-order demonstration, the application should retrieve and summarize relevant order records before constructing the AI context. It should not indiscriminately send all records in a single prompt.

## 8. Offline operation

Offline functionality must not depend on Firestore cache availability alone.

The application must use Room for locally persisted data.

### Offline workflow

1. User opens the application.
2. Application loads the local workspace.
3. User accesses the Continuity Reserve.
4. User selects an approved procedure.
5. User performs a supported operational update.
6. Application validates the update.
7. Application persists the update locally.
8. Application creates a synchronization operation.
9. User can see that the update is pending synchronization.

The application must remain able to display saved records and previously approved procedures even when the cloud services cannot be reached.

### Offline limitations

The application cannot guarantee:
- Availability of cloud AI.
- Access to remote services.
- Delivery of messages through unavailable communication services.
- Real-time verification of external system status.
- Availability of on-device inference on unsupported devices.

These limitations must be visible to the user.

## 9. Synchronization architecture

**Technology:** WorkManager, Room, Firestore.

A transactional outbox will preserve local updates until they are acknowledged by the cloud service.

### Proposed synchronization sequence

1. A local operation is committed to Room.
2. A corresponding outbox entry is committed in the same database transaction.
3. WorkManager schedules synchronization when constraints permit.
4. The worker retrieves pending operations.
5. The worker sends operations to the cloud.
6. The cloud processes the operation using its stable identifier.
7. The client receives an acknowledgement.
8. The local operation is marked synchronized.
9. Failed operations remain pending for retry.

### Required safeguards

- Stable client-generated operation IDs.
- Record revisions or equivalent version information.
- Idempotent processing.
- Retry with backoff.
- Server acknowledgements.
- Conflict detection.
- Preservation of conflicting changes.
- Visible synchronization status.

The client must not assume that a request succeeded merely because it was sent.

### Conflict handling

The MVP should use a conservative conflict policy.

If a local record and cloud record have incompatible revisions:

1. Preserve both versions or the information required to reconstruct them.
2. Identify the conflict.
3. Present the conflicting information for review.
4. Allow an authorized user to decide the applicable result.
5. Record the decision.

Do not silently apply last-write-wins to consequential operational records.

## 10. Incident response and reconciliation

The incident response flow is:

1. Select or receive an incident context.
2. Identify affected services and dependencies.
3. Retrieve relevant business operations and assets.
4. Identify affected workflows.
5. Request AI-assisted analysis.
6. Present proposed actions and supporting evidence.
7. Obtain human approval.
8. Record supported offline changes.
9. Synchronize after reconnection.
10. Review conflicts and reconcile records.

The application must distinguish:

- An incident fact supplied by a user.
- An externally sourced incident fact.
- A locally verified business fact.
- An AI-generated inference.
- An unverified assumption.

AI analysis must not be represented as authoritative incident confirmation.

## 11. Security and access control

### Authentication

Firebase Authentication provides the cloud identity mechanism.

The MVP must define how a previously authenticated user can access the authorized local workspace during a connectivity interruption.

Offline access must not create unrestricted access to another user's or business's records.

### App Check

Firebase App Check should be configured for supported Firebase services.

### Firestore security

Cloud security rules must enforce the approved workspace access model.

The client application must not be treated as a trusted authorization boundary.

### Local data

The implementation must assess:
- Android application sandbox protections.
- Local database protection requirements.
- Backup behavior.
- Sensitive-data exposure.
- Device loss and local session behavior.

The exact encryption and key-management approach remains a technical decision requiring verification.

### AI data handling

- Do not send credentials or secrets to AI.
- Minimize the context sent to cloud inference.
- Do not expose one business's records to another.
- Keep AI suggestions distinguishable from approved records.
- Record consequential user decisions.

## 12. Error and degraded-mode behavior

The application must explicitly handle:

| Condition | Expected behavior |
|---|---|
| No internet | Load local workspace and reserve |
| Cloud AI unavailable | Explain that cloud analysis is unavailable |
| Local model unavailable | Explain that on-device AI is unavailable |
| Local model downloading | Do not claim offline AI is ready |
| Firestore unavailable | Preserve local changes and queue synchronization |
| Synchronization failure | Retain pending operations and retry |
| Conflicting revisions | Preserve changes and request review |
| Invalid AI output | Reject or request regeneration; do not commit it as an approved record |
| Expired or invalid session | Restrict protected access according to the approved offline access policy |

## 13. Proposed package structure

```text
com.example.continuityledger
│
├── app
├── core
│   ├── common
│   ├── database
│   ├── network
│   └── security
│
├── data
│   ├── local
│   ├── remote
│   ├── repository
│   └── sync
│
├── domain
│   ├── model
│   ├── repository
│   └── usecase
│
├── ai
│   ├── contract
│   ├── local
│   ├── cloud
│   └── context
│
└── feature
    ├── dashboard
    ├── ledger
    ├── reserve
    ├── readiness
    ├── incident
    ├── assistant
    └── syncstatus
```

This structure is a starting point. Package boundaries should remain practical and should not result in unnecessary abstraction.

## 14. Testing and validation strategy

### Unit tests

- Ledger record validation.
- Provenance handling.
- Readiness evaluation.
- Context construction.
- AI output validation.
- Action approval rules.
- Conflict detection.
- Outbox state transitions.

### Database tests

- Local persistence.
- Transactional outbox behavior.
- Revision tracking.
- Restart persistence.
- Conflict preservation.

### AI tests

- Explicit local execution.
- Explicit cloud execution.
- Unsupported local model behavior.
- Invalid response handling.
- Context minimization.
- AI suggestion versus approved record separation.

### Synchronization tests

- Successful synchronization.
- Interrupted synchronization.
- Retry behavior.
- Duplicate operation handling.
- Server acknowledgement handling.
- Conflicting revision handling.

### End-to-end demonstration

Use a fictional SME with 500 seeded outstanding customer orders.

Demonstrate:

1. A populated Digital Services Ledger.
2. A Continuity Reserve containing selected records and approved procedures.
3. A simulated Microsoft 365/Outlook disruption.
4. Loss of connectivity.
5. Continued access to local records.
6. On-device AI analysis, with execution mode verified.
7. Supported offline order updates.
8. Reconnection.
9. Cloud AI-assisted incident analysis or reconciliation.
10. Human review and approval of proposed changes.
11. Successful synchronization and visible final state.

The demonstration must not imply a live Microsoft 365 integration or a real Microsoft outage if neither is implemented.

## 15. Architecture decisions

| ID | Decision | Status |
|---|---|---|
| ADR-01 | Android native application using Kotlin | Proposed baseline |
| ADR-02 | Jetpack Compose for UI | Proposed baseline |
| ADR-03 | Room/SQLite as local source of truth | Proposed baseline |
| ADR-04 | Firebase for cloud services | Proposed baseline |
| ADR-05 | Firebase AI Logic for hybrid AI access | Proposed baseline |
| ADR-06 | Separate explicit local and cloud inference modes | Required design constraint |
| ADR-07 | WorkManager and transactional outbox for synchronization | Proposed baseline |
| ADR-08 | Human approval for consequential changes | Required design constraint |
| ADR-09 | Conservative conflict preservation and review | Required design constraint |
| ADR-10 | No Rust, microservices, or separate backend in the MVP | Scope constraint |

These decisions remain subject to review and technical feasibility verification. They are not evidence that the relevant components have been implemented.

## 16. Dependencies and unresolved questions

### Dependencies for architecture approval

- Approved Project Charter.
- DP-03: Final MVP scope and exclusions.
- DP-05: MVP acceptance criteria.
- Confirmed product concept and demonstration scenario.
- Review of official hackathon technical requirements.

### Technical gates before dependent implementation

1. Confirm Android minimum SDK and target device.
2. Confirm physical-device compatibility with Gemini Nano/AICore.
3. Confirm the Firebase AI Logic SDK version and supported inference modes.
4. Verify that on-device inference works without connectivity after model preparation.
5. Confirm cloud model availability and Firebase configuration.
6. Define the Firestore workspace and access-control structure.
7. Define local authentication and offline access behavior.
8. Confirm the Continuity Reserve data-selection rules.
9. Define local data protection and retention requirements.
10. Finalize conflict-resolution rules for each relevant record type.

### Explicitly unresolved

- Exact Android version and test-device specification.
- Whether the selected physical device supports the intended local model.
- Model availability and download behavior.
- Exact SDK APIs and configuration.
- Firestore schema and security rules.
- Local database encryption/key-management approach.
- Offline authentication and session policy.
- Final entity fields and relationships.
- Retention and deletion policy.

These items must not be silently treated as completed.

## 17. Acceptance criteria

DP-06 can be accepted when:

- [ ] The architecture document is reviewed against DP-03 and DP-05.
- [ ] The local-first architecture and Room source-of-truth responsibility are explicit.
- [ ] The six ledger categories and Continuity Reserve are represented.
- [ ] On-device and cloud AI responsibilities are separated.
- [ ] Inference execution mode can be verified.
- [ ] Offline persistence and synchronization behavior are defined.
- [ ] Conflict preservation and human review are defined.
- [ ] Security and provenance requirements are documented.
- [ ] The proposed architecture supports the approved demonstration.
- [ ] Technical assumptions and unresolved questions are documented.
- [ ] Review evidence is attached to the issue.

## 18. Evidence register

Evidence to attach to DP-06:

| Evidence ID | Required evidence | Status |
|---|---|---|
| DP06-E01 | Approved architecture document | Pending approval |
| DP06-E02 | Architecture diagram | Pending |
| DP06-E03 | DP-03 and DP-05 alignment review | Pending |
| DP06-E04 | Android device and SDK compatibility findings | Pending |
| DP06-E05 | Firebase AI Logic local/cloud execution verification | Pending |
| DP06-E06 | Local database and outbox design review | Pending |
| DP06-E07 | Security and data-flow review | Pending |
| DP06-E08 | Architecture decision register | Proposed in this document |

A proposed design or an untested code example is not proof of implementation.

## 19. Definition of Done

DP-06 is Done only when:

1. The architecture has been reviewed against the approved MVP scope.
2. The acceptance criteria have been evaluated.
3. Material technical assumptions have been verified or explicitly accepted as documented risks.
4. Unresolved questions have owners or a recorded disposition.
5. Required evidence is attached to the GitHub issue.
6. The project owner approves the architecture baseline.

**Approval of DP-06 does not authorize implementation changes, Firebase deployment, or modifications to the remote repository. Those remain subject to the project's normal authorization process.**

## Recommended issue handling

**Dependencies to record**

| Dependency | Relationship |
|--------|--------|
| Project Charter | Governing product and project baseline |
| DP-03 | Defines what the architecture is allowed to support |
| DP-05 | Defines the observable behavior the architecture must enable |
| Product concept decision | Establishes the operating model and demonstration scenario |
| Device and SDK verification | Technical gate before relying on on-device AI |

**Recommended status\:** Keep in Backlog until its dependencies and review path are confirmed. Move to Ready only when the required inputs are available and the work can be started. Do not mark Done based on the document alone.

**Next practical step\:** Review this architecture against DP-03 and DP-05, then verify the target Android device and Firebase AI Logic execution paths before implementation begins.

## Prompt:
20/11/2026, 16:30:21

update all docs for this, the app will come up with ledger, non redundant points, propose safety nets, etc....then as needed propose businesses get the relevant architecure setup, generate relevant docs for inhous or contract service providers to setup infrastucture...because businesses wont know what they need...and it people will need to kknow gaps...so businesses can use it to assess their own internal stuff....service providers can use it for customer assessments

## Response:
20/11/2026, 16:30:32 · gpt-6-mini

> ****
>
> 
>
> **Remembering**
>
>
> **Reframing product scope**
>
> I’m recasting the product from a ledger-first system into a guided business-assessment and remediation-planning platform. The MVP will assess gaps, deduplicate canonical records, propose safety measures, and generate implementation-ready architecture packs.
>
> **Reframed product scope**
>
> 
>
> **Reviewed project documents, ledger scope, architecture, and continuity plans**
>
> 
>
> Worked for 2m 47s

This changes the product's centre of gravity. The ledger is no longer the final product; it is the **business's structured understanding of its digital environment**, which the application uses to assess what is missing and recommend what should be put in place.

The product becomes a **guided digital infrastructure assessment and preparedness platform** with two complementary uses\:

1. **Business self-assessment\:** A business uses the application to understand its own systems, dependencies, operational gaps and infrastructure needs, even if it has no dedicated IT expertise.
2. **Service-provider assessment\:** An in-house IT team or external provider uses the same application to assess a business, identify gaps, and produce an actionable implementation package.

The important distinction is that the application must not assume the business already knows what it needs. It should help establish that through structured discovery, evidence and analysis.

It should also avoid producing duplicate recommendations. If several business processes depend on the same service, that should be represented as one service with multiple relationships-not repeated as separate ledger entries or recommendations.

## Revised controlling product definition

**document: **

# Product Direction Amendment - Digital Services Assessment & Preparedness Platform

**Project:** Firebase Hybrid AI Hackathon 2026  
**Previous working title:** AI-Managed Digital Services Ledger & Continuity Reserve  
**Document status:** Proposed controlling product direction; pending owner approval  
**Date:** 20 November 2026

## 1. Product definition

An AI-assisted platform that helps businesses understand, assess, organise and improve their digital infrastructure and operational resilience.

The application guides a business through discovery of its digital environment, creates a structured and non-redundant ledger, identifies gaps and weaknesses, and proposes appropriate safety nets, continuity measures and infrastructure improvements.

Where additional infrastructure or services are required, the application produces a context-specific architecture proposal and implementation documentation that can be used by the business's in-house team or an external service provider.

The product supports both direct business self-assessment and professional service-provider-led customer assessments.

## 2. The problem

Many businesses depend on digital systems they do not fully understand.

They may not know:
- Which digital services they rely on.
- Which services depend on one another.
- Which business processes would stop if a service failed.
- Where important information is stored.
- Whether backups exist or can be restored.
- Whether access and administrative control are appropriately managed.
- Which services are duplicated or unnecessarily overlapping.
- Which infrastructure components are missing.
- Which risks are acceptable and which need attention.
- What they should ask an IT provider to implement.

The problem is not simply that businesses lack a ledger. They often lack the technical knowledge required to know what belongs in one, what is missing, and what should happen next.

Service providers face a related problem: assessments are often inconsistent, dependent on individual expertise, difficult to standardise, and expensive to translate into clear implementation plans.

## 3. Product promise

The application helps a business move from:

**"We do not know exactly what we have or what we need."**

to:

**"We understand our current environment, know where the gaps are, have prioritised recommendations, and have implementation documents that our team or provider can act on."**

The product should not claim to guarantee security, prevent every incident, or automatically determine every infrastructure requirement. It should make its findings traceable, distinguish facts from assumptions, and explain why each recommendation exists.

## 4. Core product workflow

### Stage 1 - Discover

Guide the business through structured discovery.

The application should ask questions in language appropriate to the user's technical knowledge. It should not require the user to know the correct infrastructure terminology.

Discovery may cover:
- Business profile and operating model.
- Important business processes.
- Employees, roles and responsibilities.
- Digital services and software.
- Internet and connectivity arrangements.
- Devices and local infrastructure.
- Data storage and records.
- Identity and access arrangements.
- External service providers.
- Backups and recovery arrangements.
- Critical dependencies and single points of failure.
- Existing continuity procedures.

Information can be supplied by a business user, an authorised employee, an in-house IT team, or an authorised external provider.

The application must identify unanswered questions and request clarification where necessary.

### Stage 2 - Structure

Create a business-specific, non-redundant digital services ledger.

The ledger should represent:
- Services.
- Providers and ownership.
- Infrastructure components.
- Business processes.
- Dependencies and relationships.
- Operational assets and records.
- Existing safeguards.
- Contingencies.
- Readiness and evidence.

A service or infrastructure component should have one canonical record within its relevant business context. Other records should reference it through relationships rather than duplicate it.

The system should identify possible duplicates and request confirmation before merging records.

### Stage 3 - Assess

Compare the discovered environment with relevant assessment criteria and the business's stated operational needs.

Identify:
- Missing information.
- Unverified claims.
- Unsupported or undocumented dependencies.
- Single points of failure.
- Missing or untested backups.
- Weak recovery arrangements.
- Excessive service overlap or unnecessary duplication.
- Unclear ownership.
- Access-management gaps.
- Unsupported business processes.
- Inadequate continuity arrangements.
- Infrastructure that may be unsuitable for the business's requirements.

Findings must be evidence-based and classified by confidence and severity. A missing answer is not automatically proof of a technical failure.

### Stage 4 - Recommend

Propose appropriate safety nets and improvements.

Recommendations may include:
- Alternative connectivity.
- Backup and recovery arrangements.
- Alternative communication channels.
- Redundant or replacement services.
- Identity and access improvements.
- Device and infrastructure requirements.
- Data retention and export arrangements.
- Monitoring and alerting.
- Documented manual procedures.
- Recovery and continuity plans.
- Provider or vendor changes.
- Appropriate hosting or infrastructure architecture.

Recommendations must be relevant to the business's actual environment, scale, budget, skills and operational priorities.

Do not recommend infrastructure merely because it is technically possible. Explain the problem it addresses and why it is proportionate.

### Stage 5 - Design

When a recommendation requires new or changed infrastructure, generate a relevant architecture proposal.

The proposal should describe:
- Current state.
- Desired state.
- Business requirement.
- Proposed components.
- Component relationships.
- Data flows and trust boundaries where relevant.
- Availability and recovery considerations.
- Security responsibilities.
- Dependencies and prerequisites.
- Implementation sequence.
- Testing and acceptance requirements.
- Operational ownership.
- Cost and complexity considerations where reliable information is available.
- Known limitations and assumptions.

The application should offer a proportionate design rather than automatically defaulting to a complex enterprise architecture.

### Stage 6 - Produce implementation documentation

Generate implementation packages appropriate to the intended implementer.

Possible outputs include:

**For in-house teams**
- Architecture and infrastructure specification.
- Configuration requirements.
- Implementation checklist.
- Network and service dependency diagrams.
- Access and responsibility matrix.
- Backup and recovery procedure.
- Testing and acceptance checklist.
- Operational handover documentation.

**For external service providers**
- Customer assessment report.
- Current-state inventory.
- Confirmed gaps and supporting evidence.
- Proposed target architecture.
- Scope of work.
- Required equipment, services and licences.
- Implementation sequence and prerequisites.
- Responsibilities and exclusions.
- Testing and handover criteria.
- Outstanding questions requiring customer approval.

Documents must distinguish confirmed requirements from assumptions and proposed solutions. They are implementation aids, not proof that infrastructure has been installed or validated.

### Stage 7 - Maintain and prepare

Maintain the ledger as the business changes.

Track:
- Changes to services and providers.
- New dependencies.
- Changes in ownership.
- Safeguard status.
- Backup and recovery test evidence.
- Plan review dates.
- Outstanding recommendations.
- Accepted risks.
- Stale information.

Maintain selected approved information in the Continuity Reserve for offline access.

### Stage 8 - Respond and reconcile

When a disruption occurs:
- Identify affected services and processes.
- Retrieve relevant local records and approved procedures.
- Explain possible impacts based on recorded dependencies.
- Assist with supported offline operations.
- Preserve observations and operational changes.
- Assist with reconciliation after recovery.
- Update the ledger only through the appropriate approval process.

## 5. User groups

### Business users

Business owners, managers and operational staff who need to understand their digital environment without necessarily having technical expertise.

### In-house IT teams

Internal technical staff who use the application to conduct structured assessments, maintain the ledger, plan improvements and produce implementation documentation.

### External service providers

IT consultants, managed service providers, infrastructure specialists and other authorised providers who assess customer environments, identify requirements and prepare implementation work.

A service provider must only access a customer's workspace with explicit authorisation. Customer information must remain isolated between businesses.

## 6. The ledger model

The six existing categories remain useful, but must be expanded and related to the assessment process.

| Category | Role |
|---|---|
| Services | Software, platforms and external digital services |
| Dependencies | Relationships between services, infrastructure and operations |
| Operations | Business processes and their digital requirements |
| Assets | Devices, records, infrastructure and operational resources |
| Contingencies | Alternative arrangements and approved recovery procedures |
| Readiness | Assessment findings, safeguards, evidence, tests and gaps |

Supporting records should include:
- Business and workspace.
- People, roles and responsibilities.
- Providers and service ownership.
- Infrastructure components.
- Assessment sessions.
- Findings and evidence.
- Recommendations.
- Architecture proposals.
- Implementation documents.
- Approval and change history.

## 7. Non-redundancy and information integrity

The ledger must avoid duplicate records and duplicate recommendations.

Required design principles:
- Use canonical records for services, providers and infrastructure components.
- Represent relationships explicitly.
- Detect possible duplicates using identifiers, names, provider information and other available attributes.
- Never merge records solely because their names are similar.
- Preserve source evidence and record history.
- Allow a single recommendation to address multiple related findings.
- Explain when two apparently similar components are intentionally separate.
- Distinguish unknown, missing, unverified, stale and confirmed information.

The application must not confuse repeated dependencies with duplicated infrastructure.

## 8. Recommendation governance

Every material finding or recommendation should include:
- Finding or recommendation identifier.
- Related business requirement.
- Affected ledger records.
- Evidence and source.
- Confidence level.
- Severity or priority.
- Business impact.
- Proposed response.
- Dependencies and prerequisites.
- Estimated complexity.
- Cost information, if sufficiently reliable.
- Approval status.
- Responsible party.
- Review or completion evidence.

Recommendations are advisory until approved by an authorised person.

The application must not autonomously purchase services, change production infrastructure, modify security configurations or commission external work.

## 9. Assessment modes

The same assessment engine should support two modes.

**Self-assessment**
- Business user answers guided questions.
- Application identifies missing information.
- Application builds the ledger progressively.
- Application explains findings and proposed improvements.
- Business can generate implementation documents for its own team or provider.

**Provider-led assessment**
- Authorised provider creates or accesses a customer assessment.
- Provider records verified technical information and evidence.
- Application structures the customer's environment.
- Provider reviews findings and recommendations.
- Provider generates customer-facing assessment and implementation documents.
- Customer reviews and approves proposed work.

These are different access and workflow contexts over a shared assessment model, not separate products.

## 10. Product operating cycle

**Discover → Structure → Assess → Recommend → Design → Implement → Maintain → Respond**

The existing five-stage continuity cycle remains a sub-process within this larger operating model:

**Know → Remember → Prepare → Respond → Reconcile**

## 11. MVP boundary

The hackathon MVP must demonstrate the central product loop without attempting to build a full infrastructure consultancy platform.

The minimum credible demonstration should show:
1. A guided business discovery process.
2. Creation of a structured, non-redundant ledger.
3. Identification of missing and unverified information.
4. Assessment of business-specific gaps.
5. AI-assisted, evidence-grounded safety-net recommendations.
6. A proportionate proposed architecture for a selected gap.
7. Generation of an implementation document suitable for an in-house team or provider.
8. Human review and approval of the proposed findings and documents.
9. Local persistence and offline retrieval of approved assessment and continuity information.
10. A demonstration of how an authorised service provider can use the same assessment structure for a customer.

The MVP does not need to implement infrastructure automatically. It must demonstrate that its assessment and documentation outputs are useful, coherent and actionable.

The existing Microsoft 365 disruption scenario may remain as a continuity demonstration, but it must no longer define the entire product.

## 12. Explicit exclusions

Unless separately approved through scope control, exclude:
- Autonomous infrastructure deployment or modification.
- Automatic purchasing or service provisioning.
- A full managed service provider operations platform.
- Full network discovery and vulnerability scanning.
- Unauthorised access to customer systems.
- Live integrations with every business software provider.
- Full enterprise architecture modelling.
- Automated compliance certification.
- Guaranteed security or resilience claims.
- Automatic merging of ledger records.
- A full ticketing, billing or contract-management platform.
- A complete disaster-recovery orchestration suite.

## 13. Success criteria

The product succeeds when a business can use it to understand its digital environment, identify material gaps, see why those gaps matter, and obtain a practical plan for addressing them.

A service provider should be able to use the same product to perform a structured customer assessment and produce a consistent, reviewable implementation package.

The product must make uncertainty visible rather than hiding it behind confident AI-generated answers.

## Document update register

The existing project setup script defines ten control documents. The previous DP-03, DP-05 and DP-06 deliverables also need revision. The following changes are required across that set\:

| Document | Required change |
|--------|--------|
| DOC-01 - Project charter | Replace ledger-only framing with guided assessment, gap identification, recommendations and implementation documentation. |
| DOC-02 - Product requirements | Add self-assessment, provider-led assessment, discovery, deduplication, findings, recommendations and document generation requirements. |
| DOC-03 - MVP scope | Include the minimum assessment-to-implementation-document workflow; retain exclusions against automatic deployment and full MSP operations. |
| DOC-04 - Technical architecture | Add assessment engine, canonical ledger, evidence/provenance, recommendation engine, architecture/document generator and provider/customer access boundaries. |
| DOC-05 - Delivery plan | Reprioritise around discovery, ledger, assessment, recommendation and document generation before continuity demonstration. |
| DOC-06 - Scrumban workflow | Add review and approval states for assessments, findings, recommendations and generated implementation packages. |
| DOC-07 - Risk register | Add false findings, duplicate records, inappropriate recommendations, provider access, customer data isolation and misleading implementation documents. |
| DOC-08 - Decision register | Record the expanded product direction, two assessment modes, non-redundancy, human approval and implementation-document boundary. |
| DOC-09 - Daily report template | Track assessment workflow, finding quality, recommendation quality, document outputs and technical validation. |
| DOC-10 - Demo plan | Demonstrate discovery-to-assessment-to-implementation-document, then continuity and offline behavior. |
| DP-03 - MVP scope | Replace the ledger-only scope with the new minimum product loop and explicitly bounded provider functionality. |
| DP-05 - Acceptance criteria | Add measurable acceptance criteria for discovery, non-redundancy, evidence-grounded gaps, recommendations and implementation documents. |
| DP-06 - Application architecture | Add the assessment, recommendation, architecture proposal and document-generation subsystems, with access isolation. |

## Consequences for the architecture

The previous DP-06 architecture needs an additional functional layer. The revised architecture should look like this\:

```text
Business / Service Provider
          |
          v
Guided Assessment Interface
          |
          v
Discovery & Information Collection
          |
          v
Canonical Business Ledger
          |
          v
Assessment & Gap Analysis
          |
          v
Recommendation Engine
          |
          v
Architecture & Implementation Document Generator
          |
          v
Human Review and Approval
          |
          v
Implementation by In-house Team / External Provider
          |
          v
Verification, Ledger Updates and Continuity Reserve
```

The existing local-first storage, hybrid AI, Firebase and synchronization components remain relevant. They support this expanded workflow rather than define the entire product.

### Important architectural additions

| Component | Responsibility |
|--------|--------|
| Assessment engine | Evaluates the business environment against relevant requirements and criteria. |
| Canonical ledger | Maintains unique records and explicit relationships. |
| Evidence manager | Connects findings to their supporting sources and confidence. |
| Gap analysis | Identifies missing, weak, unverified or unsuitable arrangements. |
| Recommendation engine | Proposes proportionate safety nets and improvements. |
| Architecture generator | Produces proposed target-state designs based on approved findings. |
| Document generator | Produces implementation-ready specifications and checklists. |
| Workspace access control | Separates businesses and governs authorised provider access. |
| Approval and change history | Records who reviewed, accepted, rejected or changed recommendations. |

### One important MVP decision

Do not build two separate applications for businesses and service providers.

Build one assessment system with two usage contexts\:

- A business assesses its own environment.
- An authorised provider assesses a customer's environment.

The difference is access permissions, who supplies and verifies information, and who receives the resulting documents.

For the hackathon, document generation should produce structured, useful outputs from approved templates and assessment data. It should not attempt to generate and deploy arbitrary infrastructure configurations.

### Revised product demonstration

The primary demonstration should now be\:

1. A business starts with little knowledge of its infrastructure requirements.
2. The application guides it through discovery.
3. It creates a non-redundant ledger.
4. It identifies gaps and explains their business consequences.
5. It proposes relevant safety nets and improvements.
6. It generates an architecture proposal and an implementation package.
7. An in-house team or external provider can use those documents.
8. The application maintains the approved information in its ledger and Continuity Reserve.
9. A disruption demonstrates why that preparation matters.

This makes the continuity demonstration evidence of the larger product's value, rather than the whole product.

**Documentation status\:** The revised controlling product definition is drafted above. The earlier charter, scope, acceptance criteria and architecture were conversation drafts, not confirmed repository files. I have not modified the GitHub repository or project board. The ten-document register and DP-03, DP-05 and DP-06 now have a defined revision direction, but should not be marked updated or approved until their revised versions are produced and reviewed.

The next step is to regenerate the ten control documents and the three critical product/architecture deliverables against this new baseline, keeping one consistent product definition throughout.

## Prompt:
20/11/2026, 17:03:02

describe the ai, hybrid ai for me in relation

## DP-06 — Design application architecture

Item status

**IssueDraft**

**Shadow-Layer** opened 2 days ago

### Description

**Shadow-Layer**

yesterday (edited)

## Objective

Design application architecture

## Workstream

Architecture

## Priority

Critical

## Acceptance criteria

- Deliverable exists and remains within the approved MVP scope.
- Result can be reviewed against observable criteria.
- Relevant review and validation are complete.
- Evidence is attached before marking Done.
- Limitations and unresolved questions are documented.

## Dependencies

Identify dependencies before moving to In progress.

## Evidence

Attach a document, commit, pull request, test result or demonstration evidence.

## Initial status

Backlog candidate. Actual progress must be checked; do not infer that this work is unstarted.

## Response:
20/11/2026, 17:03:07 · gpt-6-mini

# DP-06 - AI and Hybrid AI Architecture

The AI is the intelligence layer of the Digital Services Assessment &amp; Preparedness Platform. Its purpose is not simply to answer questions or operate as a chatbot. It helps businesses understand their digital environments, identify what they do not know, assess gaps, propose appropriate safeguards, and translate recommendations into actionable architecture and implementation documents.

The hybrid AI approach combines **on-device AI and cloud AI**, giving each a defined responsibility.

The central design principle is\:

**Use local AI for immediate, context-aware assistance with locally available business information. Use cloud AI for broader analysis, deeper reasoning and more demanding document-generation tasks. Keep the business's structured records as the source of truth.**

## 1\. What the AI actually does

Think of the AI as a technical assessment consultant working alongside the business.

Most businesses cannot be expected to know whether they need\:

- Redundant internet connectivity.
- A local server or cloud hosting.
- Centralised identity management.
- Automated backups.
- Alternative communication systems.
- Network segmentation.
- Disaster recovery procedures.
- Better access controls.
- Alternative service providers.

The AI helps discover these requirements rather than expecting the business to specify them.

Its responsibilities are divided into six functions.

| AI function | What it does | Example |
|--------|--------|--------|
| Discovery assistance | Asks relevant questions and interprets business responses | Establishes how a pharmacy processes prescriptions and stores records. |
| Ledger intelligence | Organises information and identifies potential duplicates or missing relationships | Recognises that several departments depend on the same internet connection. |
| Gap analysis | Compares the discovered environment with relevant requirements | Identifies that the business has backups but has never tested restoration. |
| Recommendation | Proposes proportionate safety nets | Recommends a secondary connectivity option or tested backup procedure. |
| Architecture design | Translates approved recommendations into technical designs | Proposes a cloud-hosted application with appropriate backup and access arrangements. |
| Documentation | Produces implementation specifications and checklists | Generates a document an IT contractor can use to configure the proposed environment. |

These functions must be grounded in the ledger, assessment criteria, available evidence and business context.

## 2\. The hybrid AI model

```mermaid
flowchart TD
    A["Business / Service Provider"] --> B["Application Interface"]
    B --> C["Business Ledger and Assessment Data"]
    C --> D["Context Builder and Evidence Retrieval"]
    D --> E{"Task and execution requirements"}
    E -->|"Local assistance / offline"| F["On-device AI"]
    E -->|"Complex analysis / connected"| G["Cloud AI"]
    F --> H["Structured AI Output"]
    G --> H
    H --> I["Validation and Evidence Checks"]
    I --> J["Human Review and Approval"]
    J --> K["Approved Findings and Recommendations"]
    K --> L["Architecture and Document Generation"]
    L --> M["Implementation by Internal Team or Provider"]
    M --> N["Verification and Ledger Updates"]
```

### A. On-device AI - the local assistant

**Technology target\:** Gemini Nano through Android AICore, subject to device and SDK compatibility verification.

This AI runs on the Android device rather than requiring a request to a cloud model for every interaction.

Its main role is to make the application useful when connectivity is poor, unavailable or undesirable for a particular task.

It can assist with\:

- Explaining ledger entries.
- Answering questions about locally available business records.
- Summarising approved continuity procedures.
- Helping users complete assessments.
- Identifying unanswered assessment questions.
- Explaining previously identified gaps.
- Retrieving relevant local information.
- Helping staff follow approved procedures during an outage.
- Structuring observations and proposed updates for review.

**Example**

A logistics company has lost internet connectivity.

A staff member asks\:

"Which orders are affected, and what can we continue processing?"

The application retrieves relevant locally stored order information, operational dependencies and approved procedures. The on-device model helps explain the available information and identify supported next steps.

It should not invent order statuses, claim that an external service is working, or make changes without the appropriate authority.

The key benefit is that the business can still access useful AI assistance when the cloud is unavailable.

### B. Cloud AI - the technical analyst

**Technology target\:** Gemini through Firebase AI Logic.

Cloud AI handles tasks that benefit from greater reasoning capacity, broader context or more substantial generation.

Its responsibilities include\:

- Analysing complex business environments.
- Identifying relationships between services and infrastructure.
- Comparing business requirements with existing arrangements.
- Evaluating multiple related gaps.
- Proposing safety nets and alternative arrangements.
- Drafting target-state infrastructure architecture.
- Generating implementation specifications.
- Preparing service-provider assessment reports.
- Assisting with incident analysis.
- Helping reconcile information after connectivity returns.

**Example**

A small business completes its initial assessment.

Its ledger reveals\:

- One internet connection.
- Cloud-based accounting.
- Microsoft 365.
- No documented recovery procedure.
- No verified backup restoration process.
- Several business processes dependent on the same connectivity arrangement.

Cloud AI can analyse those relationships and propose a proportionate improvement plan.

It might recommend\:

1. A secondary connectivity arrangement.
2. A tested backup and restoration procedure.
3. A documented manual operating procedure.
4. A clear recovery sequence for critical services.

It can then generate an architecture proposal and implementation checklist for an internal IT team or external provider.

The recommendations must explain their reasoning and identify which facts are confirmed, inferred or still unknown.

## 3\. The most important part: AI does not work from prompts alone

The AI should not be treated as an isolated chatbot with a database attached.

It needs structured business context.

The application maintains the ledger, and the AI works against relevant parts of that ledger.

For example\:

```text
BUSINESS
  |
  +-- Operations
  |     +-- Order processing
  |     +-- Dispatch
  |     +-- Accounting
  |
  +-- Services
  |     +-- Microsoft 365
  |     +-- Accounting platform
  |     +-- Payment provider
  |
  +-- Infrastructure
  |     +-- Internet connection
  |     +-- Router
  |     +-- Staff devices
  |
  +-- Dependencies
  |     +-- Order processing -> Internet
  |     +-- Accounting -> Internet
  |     +-- Dispatch -> Order records
  |
  +-- Safeguards
  |     +-- Backup arrangements
  |     +-- Alternative connectivity
  |     +-- Recovery procedures
  |
  +-- Findings and Recommendations
```

This structured representation gives the AI something concrete to reason about.

It also allows the application to detect repeated dependencies without creating duplicate service records.

The AI can then explain\:

"Your order processing and accounting operations both depend on the same internet connection. A connectivity failure could affect both operations simultaneously."

That conclusion is supported by recorded relationships, rather than being an unsupported guess.

## 4\. How hybrid AI works throughout the product

| Product stage | On-device AI | Cloud AI |
|--------|--------|--------|
| Discovery | Helps users answer questions and understand terminology | Helps design or refine complex assessment questions |
| Ledger creation | Helps structure local information | Helps interpret and organise more complex business environments |
| Gap assessment | Explains known findings and identifies missing information | Performs broader dependency and preparedness analysis |
| Recommendations | Explains approved recommendations | Generates and compares proposed safety nets |
| Architecture | Retrieves and explains approved designs | Drafts and analyses proposed infrastructure architecture |
| Documentation | Retrieves locally available implementation information | Generates detailed technical specifications and provider documents |
| Incident response | Supports local information retrieval and approved offline procedures | Analyses wider incident context and possible business impacts |
| Reconciliation | Helps staff understand local changes | Assists with comparing and reconciling local and cloud information |

Not every operation requires both models. The application should choose the appropriate execution path based on task complexity, connectivity, data availability and device capability.

## 5\. AI governance: what it must not do

This is particularly important because the application will produce technical recommendations that businesses may act upon.

The AI must not\:

- Invent infrastructure that a business supposedly owns.
- Present assumptions as verified facts.
- Automatically merge potentially duplicated records.
- Recommend expensive infrastructure without explaining the need.
- Claim that a business is secure or compliant based on an incomplete assessment.
- Generate implementation instructions that silently assume missing technical details.
- Change production infrastructure.
- Purchase services or commission contractors.
- Approve its own recommendations.

Every significant recommendation should have\:

1. The finding it addresses.
2. Supporting ledger records or evidence.
3. The business impact.
4. The proposed improvement.
5. Dependencies and prerequisites.
6. Confidence and outstanding questions.
7. A human approval state.

A recommendation can be useful even when information is incomplete, but the uncertainty must be visible.

## 6\. Proposed technical implementation

| Component | Technology / responsibility |
|--------|--------|
| Android application | Kotlin and Jetpack Compose |
| Local persistence | Room / SQLite |
| On-device inference | Gemini Nano / AICore through supported Firebase AI Logic integration |
| Cloud inference | Gemini through Firebase AI Logic |
| Business ledger | Structured local domain models and repositories |
| Context retrieval | Local database queries and context construction |
| AI validation | Schema validation, evidence checks and business rules |
| Cloud records | Cloud Firestore |
| Authentication | Firebase Authentication |
| Application integrity | Firebase App Check |
| Background synchronization | Android WorkManager |
| Offline operations | Local database and transactional outbox |
| Document generation | Structured templates populated from approved assessment and architecture data |

One important implementation distinction: Firebase AI Logic provides access to model inference. It does not automatically provide the assessment methodology, evidence management, business rules, recommendation governance or architecture-generation system. Those are application responsibilities that must be designed and implemented.

## 7\. Example: one business, two AI environments

Consider a small Zimbabwean logistics company.

It uses\:

- Microsoft 365.
- An online accounting platform.
- A cloud-based order management system.
- A single internet provider.
- Staff smartphones and laptops.

It has no documented continuity plan.

**During assessment\:**

Cloud AI analyses the business's ledger and identifies a shared connectivity dependency, missing recovery documentation and unverified backup arrangements.

It proposes\:

- Alternative connectivity.
- Backup verification.
- Documented manual dispatch procedures.
- A recovery architecture.

The business approves the recommendations and generates an implementation package.

**During a later outage\:**

The internet goes down.

Cloud AI is unavailable, but the local ledger and approved continuity information remain accessible.

On-device AI helps staff retrieve the dispatch procedure and understand which locally available records can support continued operations.

When connectivity returns, cloud AI can assist with reviewing the incident and reconciling the recorded operational changes.

The two models serve different purposes, but the business experiences one continuous product.

---

## 8\. DP-06 architecture acceptance criteria for AI

The architecture should explicitly require the following\:

- [ ] On-device and cloud AI have separate execution paths.
- [ ] The application can identify which inference path produced a result.
- [ ] Local AI can access relevant locally persisted information without internet connectivity, once its runtime and model are available.
- [ ] Cloud AI can analyse structured business context and supporting evidence.
- [ ] AI outputs are distinguishable from verified ledger records.
- [ ] AI recommendations reference the findings they address.
- [ ] Missing information and uncertainty are explicitly represented.
- [ ] AI-generated architecture and implementation documents require human review.
- [ ] AI cannot autonomously modify production infrastructure.
- [ ] Offline changes remain locally persisted until synchronization is acknowledged.
- [ ] Unsupported devices and unavailable models produce clear limitations rather than false claims of local execution.

**The architectural distinction to preserve\:** The ledger is the business's structured memory; the assessment engine determines what is missing; AI helps interpret and reason about the information; the recommendation and document-generation systems turn that reasoning into actionable work. Hybrid AI makes that intelligence available both when connected and, within defined limits, when disconnected.

## Prompt:
20/11/2026, 17:15:13

5 use cases

## Response:
20/11/2026, 17:15:17 · gpt-6-mini

## Five core use cases

For the Digital Services Assessment &amp; Preparedness Platform, the five use cases should demonstrate the complete journey from understanding a business's digital environment to improving its preparedness.

### 1\. Business digital environment discovery

**Actor\:** Business owner or authorised IT representative.

A business has limited knowledge of its digital infrastructure and dependencies. The platform guides the user through a structured discovery process.

- Identify digital services, systems, devices, infrastructure and providers.
- Understand what each service is used for.
- Map business processes to the services they depend on.
- Identify owners, responsibilities and critical operations.
- Flag unknown, missing, unverified or outdated information.

**Outcome\:** A structured digital services inventory and dependency map.

### 2\. Digital infrastructure assessment

**Actor\:** Business owner, IT team or external service provider.

The platform evaluates the discovered environment against the business's operational needs and relevant assessment criteria.

- Identify single points of failure.
- Detect missing or unverified backups and recovery arrangements.
- Identify infrastructure and service dependencies.
- Highlight unclear ownership and access responsibilities.
- Identify weaknesses in connectivity, communications and operational continuity.
- Link findings to supporting evidence.

**Outcome\:** A prioritised assessment report showing confirmed gaps, potential risks and outstanding questions.

### 3\. AI-assisted preparedness recommendations

**Actor\:** Business owner or authorised IT representative.

The platform uses assessment findings and business context to propose practical improvements.

- Recommend appropriate safety nets and alternatives.
- Explain why each recommendation matters.
- Consider business size, budget, technical capacity and operational priorities.
- Identify prerequisites and dependencies.
- Distinguish verified problems from AI-generated suggestions.
- Allow users to review, reject or approve recommendations.

**Outcome\:** An approved, prioritised improvement plan.

### 4\. Architecture and implementation planning

**Actor\:** Internal IT team or external service provider.

The platform converts approved recommendations into actionable technical documentation.

- Generate proposed target architecture.
- Specify required services, infrastructure, equipment and configurations.
- Produce implementation sequences and checklists.
- Identify responsibilities, prerequisites and exclusions.
- Generate testing and acceptance criteria.
- Produce documentation suitable for internal teams or external contractors.

**Outcome\:** A practical implementation package. The platform does not automatically deploy the proposed infrastructure.

### 5\. Incident response and operational continuity

**Actor\:** Business staff, IT team or authorised service provider.

A disruption occurs, potentially when cloud services or internet connectivity are unavailable.

- Retrieve locally stored business information and approved procedures.
- Identify affected services and dependent business processes.
- Use on-device AI where supported to explain records and retrieve procedures.
- Record incident observations and operational impact.
- Follow approved alternative procedures.
- Synchronise updates when connectivity returns.
- Review the incident and update preparedness recommendations.

**Outcome\:** Better-informed incident response, preserved operational information and an updated preparedness record.

---

### How the five use cases connect

```text
1. DISCOVER
      ↓
2. ASSESS
      ↓
3. RECOMMEND
      ↓
4. DESIGN & PLAN
      ↓
5. RESPOND & IMPROVE
      ↺
```

**Important architectural distinction\:** These are five user-facing use cases, not five separate application modules. They should operate on the same business workspace, canonical service ledger, evidence records, assessment findings and approval history.

The first four establish and improve preparedness. The fifth demonstrates why maintaining that information locally and making it accessible during disruption matters.

## Prompt:
20/11/2026, 17:21:28

icloud is down, eveones iphone is unusable

## Response:
20/11/2026, 17:21:30 · gpt-6

## Use case: Critical cloud dependency failure — iCloud outage

**Scenario\:** iCloud experiences a major outage. Users discover that essential iPhone functions and services they rely on are unavailable or degraded. Businesses that depend on Apple services experience operational disruption.

This is a strong use case because it demonstrates a critical distinction: **owning a device does not mean controlling all the services required to use it.**

The platform should help a business understand and prepare for that dependency before an outage occurs.

### 1\. Discover

The platform identifies\:

- iPhones and iPads used by employees.
- Apple IDs and iCloud dependencies.
- iCloud-dependent services, such as synchronisation, backup and file access.
- Business applications relying on Apple authentication or cloud storage.
- Business processes dependent on those devices.
- Alternative devices and communication channels.

### 2\. Assess

The platform investigates\:

- Which operations require iCloud connectivity?
- Can employees access essential information without synchronisation?
- Are business files stored elsewhere?
- Can employees authenticate if Apple services are unavailable?
- Are backups independently accessible?
- Can critical operations continue using alternative devices?

It distinguishes confirmed dependencies from assumptions. An iCloud outage does not automatically make every iPhone unusable; the actual impact depends on which services and functions are affected.

### 3\. Recommend

Possible safety nets include\:

- Independent business email and communication channels.
- Alternative cloud storage or locally available critical documents.
- Non-Apple authentication options where appropriate.
- Android or desktop alternatives for critical operations.
- Independent backup and recovery arrangements.
- Documented procedures for operating without Apple services.

### 4\. Design and plan

Generate\:

- Apple ecosystem dependency map.
- Business continuity architecture.
- Alternative device and service requirements.
- Data access and recovery procedures.
- Employee instructions for an iCloud outage.
- Testing and acceptance checklist.

### 5\. Respond

When an outage occurs\:

- Identify affected employees and business processes.
- Retrieve locally stored dependencies and approved procedures.
- Use on-device AI for local information retrieval where available.
- Identify alternative services and workarounds.
- Record operational impact.
- Reconcile information after services recover.

### Why this matters to the product

This scenario exposes a broader problem: businesses often mistake a familiar technology ecosystem for an independent operational capability.

The platform must assess not just *what technology a business owns*, but also\:

**What happens to the business when a provider it depends on becomes unavailable?**

That is the kind of unexpected disruption the five use cases should be capable of addressing.

## Prompt:
20/11/2026, 18:40:17

feasibility report

## Response:
20/11/2026, 18:40:23 · gpt-6

> **Searched 7 websites**
>
> 
>
> Worked for 13s

# Feasibility Report: iCloud Outage and Business Digital Dependency Assessment

**Project\:** Digital Services Assessment &amp; Preparedness Platform
**Use case\:** Critical cloud dependency failure
**Scenario\:** A major iCloud outage disrupts access to Apple-dependent services and business operations.
**Assessment type\:** Product and technical feasibility
**Status\:** Preliminary assessment - proposed scenario, not a report of an actual outage.

## 1\. Executive summary

The proposed use case is feasible and relevant to the platform's purpose. It tests whether the application can help a business identify critical dependencies on a third-party digital ecosystem, assess the consequences of provider failure, establish alternatives and maintain access to essential operational information during disruption.

However, the scenario needs one technical correction: an iCloud outage does not necessarily make every iPhone unusable. Many functions operate locally, while others depend on Apple's cloud services, network connectivity or authentication infrastructure.

The product should assess the actual dependency chain rather than assume total device failure.

**Feasibility conclusion\:** Feasible as an MVP demonstration using a simulated iCloud outage, a fictional business environment, structured dependency records and AI-assisted assessment. Live detection of Apple's service status and automatic inspection of real iPhones are not required.

## 2\. Scenario validity and technical assumptions

The scenario is realistic. On 17 November 2026, Apple experienced an outage following an internal update. Reuters reported disruption affecting iCloud and Apple Pay, with thousands of user reports at the peak. Apple said the incident was not caused by a cyberattack. This provides a recent real-world case study for the product. \[[Apple works to restore services after outage caused by internal update](https://www.reuters.com/business/retail-consumer/apple-works-restore-services-after-outage-caused-by-internal-update-2026-11-17/?utm_source=chatgpt.com)\]

The scenario should nevertheless model a **severe iCloud service disruption**, not claim that every iPhone becomes unusable.

| Device or service | Potential outage impact |
|--------|--------|
| Locally stored photos and files | May remain accessible on the device |
| iCloud Photos | Synchronisation and cloud access may fail |
| iCloud Drive | Cloud-hosted documents may become inaccessible or stale |
| iCloud Backup | New backups and restores may be unavailable |
| iCloud Mail | Mail access may be disrupted |
| Contacts, calendars and notes | Synchronisation and cloud access may be disrupted |
| iCloud Keychain | Password synchronisation and some credential access may be affected |
| Apple Account authentication | Could affect services requiring account verification |
| Third-party apps | Impact depends on whether they depend on iCloud or other Apple services |

Apple documents iCloud's role in storing and synchronising photos, files, mail, contacts, calendars, notes, passwords and other information. It also distinguishes iCloud services such as Drive, Backup and account sign-in. \[[Use iCloud on iPhone](https://support.apple.com/guide/iphone/use-icloud-iphde0f868fd/ios?utm_source=chatgpt.com); [What does iCloud back up?](https://support.apple.com/en-us/108770?utm_source=chatgpt.com); [If you can't connect or sign in to iCloud](https://support.apple.com/en-za/118446?utm_source=chatgpt.com)\]

**Key assumption\:** The outage affects selected iCloud services, and the business has employees whose workflows depend on those services. The exact affected services and duration must be specified in the demonstration.

## 3\. Product feasibility

| Capability | Feasibility | MVP implementation |
|--------|--------|--------|
| Register Apple devices and services | High | Guided manual discovery |
| Map iCloud dependencies | High | Structured relationships |
| Identify affected business processes | High | Dependency-based assessment |
| Identify missing alternatives | High | Assessment rules and AI assistance |
| Prioritise operational risks | High | Impact, likelihood and criticality scoring |
| Recommend alternative arrangements | High | Evidence-grounded AI recommendations |
| Generate target architecture | High | Templates and AI-assisted documentation |
| Generate recovery procedures | High | Approved procedure templates |
| Detect a live iCloud outage | Medium | Manual incident trigger or simulated status |
| Automatically inspect iPhone configurations | Low for MVP | Exclude; use user-provided information |
| Guarantee iPhone functionality during outage | Not feasible | Outside product control |

The most important distinction is that the platform does not need to control Apple services or inspect iPhones to deliver value. It needs a sufficiently accurate model of the business's dependencies.

## 4\. Technical feasibility

The existing proposed Android architecture can support this use case.

**Local application layer**

- Stores the business's service inventory, dependencies, assessment findings and approved recovery procedures.
- Makes previously synchronised records available without internet access.
- Records incident observations locally.
- Queues changes for later synchronisation.

**On-device AI**

- Explains locally available records.
- Retrieves and summarises approved recovery procedures.
- Helps staff interpret known dependencies.
- Assists with recording incident observations.

**Cloud AI**

- Performs more complex dependency and impact analysis.
- Evaluates recommendations across the business environment.
- Generates architecture proposals and implementation documents.
- Helps reconcile and review incidents after connectivity returns.

There is an important implementation constraint: Firebase AI Logic's Android hybrid inference support is currently documented as experimental, with specific device and SDK requirements. On-device inference is not universally available, and the model must already be available on the device. The MVP must therefore demonstrate local data access independently of AI availability. \[[Build hybrid experiences in Android apps with on-device and cloud-hosted models  \|  Firebase AI Logic](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started?utm_source=chatgpt.com); [Build hybrid experiences in Android apps with on-device and cloud-hosted models  \|  Firebase AI Logic](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started?api=dev&utm_source=chatgpt.com); [Gemini Nano  \|  AI  \|  Android Developers](https://developer.android.com/ai/gemini-nano?utm_source=chatgpt.com)\]

## 5\. Critical architectural considerations

There are four issues that determine whether this use case will work in practice.

### A. The preparedness platform must not share the same dependency it is protecting against

If the business stores its only recovery instructions inside iCloud, those instructions may become inaccessible during an iCloud outage.

The platform must maintain\:

- A locally stored copy of approved critical records.
- An independently accessible copy of essential recovery documents.
- A way to retrieve those records without depending on the affected provider.
- A tested recovery process.

A local database alone is not sufficient if it exists only on one device that is unavailable, damaged or inaccessible.

### B. Offline access must be prepared before the incident

The platform cannot download missing documents after connectivity or cloud services have failed.

It must identify critical records and make approved copies available in advance. It should also track\:

- Last successful synchronisation.
- Last verified copy.
- Data freshness.
- Local availability.
- Recovery procedure test date.

### C. The platform must work across device ecosystems

The proposed application architecture is Android-based, but the scenario concerns iPhones.

This creates an important product requirement: the business must be able to access its preparedness information from a device that does not share the affected dependency.

For the MVP, this can be demonstrated using\:

- An Android device with locally stored records.
- A laptop with an independently accessible copy of critical documents.
- A simulated iCloud-dependent iPhone environment.

A later cross-platform application could extend local access to iOS. The MVP should not claim that Android-based on-device AI will run on an iPhone.

### D. Local AI is not the same as local data access

If the on-device model is unavailable, the user should still be able to retrieve records, read instructions and follow approved procedures.

AI should improve the experience, not become a new single point of failure.

## 6\. Proposed MVP demonstration

Use a fictional company called **Northstar Logistics**, with 15 employees.

**Initial environment**

| Component | Business use | Dependency |
|--------|--------|--------|
| iPhones | Staff communication and daily operations | Apple services, mobile network |
| iCloud Drive | Shared operational documents | iCloud |
| iCloud Photos | Delivery and condition photographs | iCloud Photos |
| iCloud Contacts | Customer and supplier contacts | iCloud |
| iCloud Mail | Business correspondence | iCloud Mail |
| Cloud accounting | Financial operations | Independent cloud provider |
| Internet provider | General connectivity | ISP |

**Simulated incident\:** iCloud services become unavailable for eight hours.

The demonstration should show\:

1. The business completes guided discovery before the incident.
2. The platform maps services to business processes.
3. The assessment identifies iCloud as a shared dependency.
4. The platform identifies missing independent document access and recovery arrangements.
5. AI recommends proportionate alternatives.
6. A manager approves selected recommendations.
7. The platform generates an implementation package.
8. The simulated outage begins.
9. Staff retrieve locally available procedures from an independent device.
10. Incident observations are recorded and later synchronised.
11. The business reviews what worked and updates its preparedness assessment.

**Demonstration success condition\:** The business can identify what is affected, understand which operations are at risk, retrieve approved recovery information and follow a documented alternative process without relying on the affected iCloud services.

## 7\. Risks and mitigations

| Risk | Consequence | Mitigation |
|--------|--------|--------|
| Incorrect dependency records | Inaccurate impact assessment | Guided discovery and evidence requirements |
| Business assumes all iPhones fail | Misleading recommendations | Assess individual services and functions |
| Recovery documents exist only in iCloud | Recovery information unavailable | Independent local and offline copies |
| Local records become outdated | Staff follow incorrect procedures | Freshness indicators and periodic reviews |
| Alternative services share the same provider | Common-mode failure | Assess provider and infrastructure independence |
| On-device AI is unsupported | AI assistance unavailable | Make core retrieval and procedures work without AI |
| Employees cannot access another device | Preparedness information remains inaccessible | Pre-position information on multiple independent devices |
| Recommendations exceed business capacity | Implementation becomes impractical | Budget, skills and operational priority constraints |

## 8\. Scope assessment

**Include in the hackathon MVP**

- Apple ecosystem service registration.
- Business process and dependency mapping.
- Identification of critical shared dependencies.
- Evidence-based gap assessment.
- AI-generated alternative arrangements.
- Human approval of recommendations.
- Architecture and implementation document generation.
- Local storage and offline retrieval.
- Simulated incident response.
- Incident review and assessment updates.

**Exclude from the MVP**

- Direct integration with Apple's internal systems.
- Automatic iPhone configuration inspection.
- Automatic Apple service monitoring.
- Remote control of employee devices.
- Automatic migration of iCloud data.
- Automatic deployment of alternative infrastructure.
- Guaranteed availability of third-party services.

## 9\. Commercial and practical relevance

This use case has relevance beyond Apple users.

The same assessment methodology can be applied to businesses dependent on\:

- Microsoft 365.
- Google Workspace.
- AWS.
- Cloud accounting platforms.
- Online payment providers.
- Internet service providers.
- Domain registrars and DNS providers.
- Cloud-hosted business applications.

The product is not an Apple outage recovery tool. It is a general-purpose business digital dependency assessment and preparedness platform.

Its commercial value is helping businesses understand their exposure before an incident, then giving them practical, implementable ways to reduce it.

## 10\. Feasibility verdict

| Dimension | Assessment |
|--------|--------|
| Problem relevance | High |
| Product alignment | High |
| MVP implementation feasibility | High |
| Technical complexity | Moderate |
| AI requirement | Moderate |
| External integration requirement | Low |
| Demonstration feasibility | High |
| Long-term commercial potential | Promising, requires customer validation |

**Overall verdict: FEASIBLE, subject to defined technical constraints.**

The strongest implementation is a simulated iCloud outage backed by a realistic business dependency model. It demonstrates the complete product workflow without requiring access to Apple's infrastructure.

### 11\. Decisions required before implementation

1. **Incident scope\:** Model an iCloud-only outage or a wider Apple Account and iCloud disruption?
2. **Device strategy\:** Demonstrate preparedness through an independent Android device, a laptop, or both?
3. **Data independence\:** Which critical business records must be available locally before an outage?
4. **Assessment methodology\:** Which criteria determine whether a dependency is critical?
5. **Recovery validation\:** How will the demonstration prove that an alternative procedure actually works?

### 12\. Reference material

- Reuters - Apple works to restore services after outage caused by internal update (17 November 2026)\.
- Apple Support - Use iCloud on iPhone\.
- Apple Support - What does iCloud back up?\.
- Firebase - Build hybrid experiences with on-device and cloud-hosted models\.
- Android Developers - Gemini Nano\.

---

**Recommendation for the project\:** Retain this as one of the five demonstration use cases. It tests an important product principle: a business should not depend exclusively on the same digital ecosystem for its operations and its ability to recover from that ecosystem's failure.

## Prompt:
20/11/2026, 18:42:10

now independent of the use cases we discussed&#x20;

## DP-06 — Design application architecture

Item status

**IssueDraft**

**Shadow-Layer** opened 2 days ago

### Description

**Shadow-Layer**

2 days ago (edited)

## Objective

Design application architecture

## Workstream

Architecture

## Priority

Critical

## Acceptance criteria

- Deliverable exists and remains within the approved MVP scope.
- Result can be reviewed against observable criteria.
- Relevant review and validation are complete.
- Evidence is attached before marking Done.
- Limitations and unresolved questions are documented.

## Dependencies

Identify dependencies before moving to In progress.

## Evidence

Attach a document, commit, pull request, test result or demonstration evidence.

## Initial status

Backlog candidate. Actual progress must be checked; do not infer that this work is unstarted.

## Response:
20/11/2026, 18:42:13 · gpt-6

DP-06 should define the architecture of the entire Digital Services Assessment &amp; Preparedness Platform, independently of any individual demonstration scenario or use case.

The architecture should support the platform's core capabilities without being designed around iCloud, Microsoft 365, a particular outage, or a specific industry. Individual use cases should be implemented on top of this foundation.

The document below establishes the proposed architecture. It distinguishes architectural decisions from technical assumptions that still require verification.

**document: **

# DP-06 - Application Architecture

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Architecture  
**Priority:** Critical  
**Document status:** Proposed - pending technical review and approval  
**Issue:** DP-06 - Design application architecture  
**Date:** 20 November 2026

---

## 1. Objective

Define a maintainable, secure, local-first application architecture that supports the platform's approved MVP.

The architecture must establish how the application:

- Collects and structures business digital infrastructure information.
- Maintains relationships between services, providers, assets, processes and dependencies.
- Assesses business digital environments.
- Identifies missing information, weaknesses and operational risks.
- Uses AI to assist with analysis, recommendations and technical documentation.
- Maintains access to essential information when connectivity is unavailable.
- Synchronises local changes with cloud infrastructure.
- Preserves data integrity, provenance, permissions and human oversight.

The architecture must remain independent of individual demonstration scenarios.

## 2. Architectural principles

### 2.1 Local-first operation

The application must retain an accessible local representation of the active business workspace.

Core data retrieval, record management and access to previously approved information must not require an active internet connection.

### 2.2 Structured information before AI

The platform must maintain structured, queryable business information.

AI must operate on relevant application data and supporting evidence rather than treating conversational prompts as the source of truth.

### 2.3 AI as an intelligence layer

AI assists with interpretation, assessment, reasoning, recommendations and documentation.

It does not independently establish verified facts, approve consequential recommendations or modify external infrastructure.

### 2.4 Human-controlled decisions

Users retain authority over:
- Confirming business information.
- Accepting or rejecting findings.
- Approving recommendations.
- Approving proposed architecture.
- Authorising implementation.
- Confirming completed work.

### 2.5 Evidence and provenance

Every material finding and recommendation must be traceable to its supporting information.

The application must distinguish confirmed facts, user statements, AI suggestions, inferences and unknown information.

### 2.6 Separation of concerns

User interface, business logic, persistence, synchronisation and AI orchestration must remain separate architectural responsibilities.

### 2.7 Proportionate complexity

The MVP should use a modular application architecture rather than microservices or unnecessary distributed infrastructure.

---

## 3. Proposed technology stack

| Layer | Proposed technology | Responsibility |
|---|---|---|
| Platform | Android | Primary MVP application |
| Language | Kotlin | Application implementation |
| UI | Jetpack Compose | User interface |
| State management | ViewModel, StateFlow | UI state and lifecycle |
| Asynchronous operations | Kotlin Coroutines and Flow | Background and reactive operations |
| Local database | Room / SQLite | Local source of truth |
| Cloud database | Cloud Firestore | Remote persistence and synchronisation |
| Authentication | Firebase Authentication | User identity |
| Application protection | Firebase App Check | Application attestation |
| AI integration | Firebase AI Logic | Cloud and supported on-device inference |
| On-device model | Gemini Nano through Android AICore | Local AI assistance, subject to compatibility |
| Cloud model | Gemini | Complex reasoning and generation |
| Background processing | WorkManager | Deferred synchronisation |
| Testing | JUnit and Android testing tools | Unit, integration and application testing |

**Technology selection status:** Proposed. Individual SDK versions, device compatibility and service capabilities must be verified before implementation.

---

## 4. High-level architecture

The application follows a layered, modular architecture.

### Presentation layer

Responsible for:
- Business workspace navigation.
- Guided information collection.
- Ledger management.
- Assessment interfaces.
- Findings and recommendation review.
- Architecture and document presentation.
- Incident and preparedness interfaces.
- Synchronisation and information freshness indicators.

Technology: Jetpack Compose, ViewModel and StateFlow.

### Application layer

Contains application workflows and use cases.

Responsibilities include:
- Creating and updating business records.
- Managing relationships.
- Conducting assessments.
- Processing findings.
- Requesting AI analysis.
- Managing recommendation approval.
- Generating documents.
- Managing incident records.
- Initiating synchronisation.

This layer coordinates operations without directly depending on UI implementation.

### Domain layer

Contains the core business rules and entities.

Responsibilities include:
- Business and workspace rules.
- Digital service relationships.
- Dependency evaluation.
- Assessment criteria.
- Finding classification.
- Recommendation governance.
- Approval lifecycles.
- Data provenance.
- Information freshness.

The domain layer must remain independent of Firebase and AI SDK implementations.

### Data layer

Provides repository implementations and data access.

Components:
- Room database.
- Firestore data source.
- Repository interfaces and implementations.
- Local transaction management.
- Synchronisation queue.
- Data mapping and validation.

Room provides the primary application data source for the active local workspace.

### Intelligence layer

Coordinates AI-assisted application capabilities.

Components:
- AI task router.
- Context builder.
- On-device inference adapter.
- Cloud inference adapter.
- Output validation.
- Provenance assignment.
- AI response handling.
- Human approval workflow.

AI services must not bypass application business rules or directly write unreviewed outputs into confirmed business records.

---

## 5. Core application domains

The application should be organised around the following functional domains.

### 5.1 Business workspace

Maintains:
- Business identity.
- Workspace configuration.
- Business profile.
- Users and memberships.
- Roles and permissions.
- Business preferences.

### 5.2 Digital services ledger

Maintains canonical records for:

- Services.
- Providers.
- Assets and infrastructure.
- Business processes.
- Dependencies.
- Ownership and responsibilities.
- Operational arrangements.
- Contingencies.
- Preparedness information.

Records must have stable identifiers and defined relationships.

### 5.3 Assessment engine

Responsible for:
- Assessment templates and criteria.
- Assessment sessions.
- Information collection.
- Evidence association.
- Assessment results.
- Findings.
- Severity and priority.
- Outstanding questions.
- Assessment history.

Assessment logic must be application-controlled and reviewable. AI can assist with interpretation but must not silently determine factual outcomes.

### 5.4 Recommendation engine

Responsible for:
- Recommendation records.
- Links to findings.
- Supporting evidence.
- Expected impact.
- Prerequisites.
- Estimated complexity.
- Cost considerations where available.
- Approval state.
- Rejection reasons.
- Implementation status.

A recommendation may address multiple findings. Findings and recommendations must not be forced into a one-to-one relationship.

### 5.5 Architecture and documentation

Responsible for:
- Current-state architecture.
- Proposed target-state architecture.
- Technical requirements.
- Infrastructure specifications.
- Implementation plans.
- Configuration requirements.
- Testing criteria.
- Operational handover documentation.
- Document version history.

Generated documents must distinguish confirmed requirements, assumptions, proposals and unresolved questions.

### 5.6 Preparedness and response

Responsible for:
- Preparedness records.
- Approved operational procedures.
- Recovery information.
- Review schedules.
- Incident records.
- Incident observations.
- Impact assessments.
- Recovery actions.
- Post-incident reviews.

This domain uses information from the ledger and assessment engine rather than maintaining competing copies of the same underlying records.

---

## 6. Proposed data architecture

The following entities establish the initial conceptual data model.

| Entity | Purpose |
|---|---|
| Business | Represents a business |
| Workspace | Represents an isolated working environment |
| User | Represents an authenticated user |
| Membership | Connects users to workspaces and roles |
| Provider | Represents a service provider |
| Service | Represents a digital service |
| Asset | Represents equipment or infrastructure |
| BusinessProcess | Represents an operational business process |
| Dependency | Connects dependent entities |
| Responsibility | Records ownership and operational responsibility |
| Evidence | Stores references to supporting information |
| Assessment | Represents an assessment exercise |
| AssessmentCriterion | Defines what is evaluated |
| Finding | Represents an identified gap or issue |
| Recommendation | Represents a proposed improvement |
| ArchitectureProposal | Represents a proposed technical arrangement |
| Document | Represents generated or uploaded documentation |
| Approval | Records human decisions |
| PreparednessRecord | Stores approved preparedness information |
| Incident | Represents a disruption or operational event |
| IncidentObservation | Records incident information |
| SyncOperation | Tracks pending synchronisation |

### Data integrity requirements

- Every record must have a stable identifier.
- Relationships must reference canonical records.
- Duplicate detection must not automatically merge records.
- Historical changes must remain traceable.
- Evidence must retain its source and relevant timestamps.
- Deletion must respect dependencies, retention and audit requirements.
- AI-generated information must not silently overwrite confirmed information.

### Information provenance

Use explicit provenance classifications:

- VERIFIED
- BUSINESS_CONFIRMED
- AI_SUGGESTED
- INFERRED
- UNKNOWN
- STALE

The application must also track information freshness and verification dates.

These classifications describe information quality, not approval status. Approval should be represented separately.

---

## 7. Hybrid AI architecture

The platform uses a hybrid AI approach combining on-device and cloud-hosted inference.

### 7.1 AI responsibilities

The intelligence layer supports:

1. Information interpretation.
2. Structured information extraction.
3. Relationship and dependency analysis.
4. Assessment assistance.
5. Gap identification assistance.
6. Recommendation generation.
7. Architecture proposal generation.
8. Technical documentation generation.
9. Incident interpretation.
10. Operational information retrieval and explanation.

### 7.2 On-device AI

Proposed implementation: Gemini Nano through Android AICore, accessed through a supported Firebase AI Logic integration.

Responsibilities:
- Explain locally available records.
- Summarise approved procedures.
- Assist with information retrieval.
- Interpret previously recorded findings.
- Help complete assessment forms.
- Identify unanswered questions.
- Assist with recording observations.

On-device AI must not be assumed available on every device.

The application must remain useful when the model is unavailable.

### 7.3 Cloud AI

Proposed implementation: Gemini through Firebase AI Logic.

Responsibilities:
- Complex assessment assistance.
- Multi-record dependency analysis.
- Evaluation of related findings.
- Recommendation generation.
- Architecture proposal generation.
- Technical document generation.
- Complex incident analysis.
- Post-incident review assistance.

### 7.4 AI execution control

The application must explicitly identify where an AI task executes.

Execution modes:

- ONLY_ON_DEVICE
- ONLY_IN_CLOUD

The selected execution mode must be verifiable.

A request configured for on-device execution must not silently fall back to cloud inference while being reported as an offline operation.

### 7.5 Context construction

AI requests must use bounded, relevant context.

The context builder should:
1. Identify the requested task.
2. Retrieve relevant records.
3. Retrieve related dependencies.
4. Retrieve supporting evidence.
5. Identify unknown and stale information.
6. Construct a limited task-specific context.
7. Submit the context to the selected inference provider.
8. Validate the response.
9. Present the output for review.

The entire business database must not be included in every AI request.

### 7.6 AI governance

- AI must not invent services, assets, dependencies or evidence.
- AI must not present assumptions as verified facts.
- AI must explain the basis of material recommendations.
- AI must identify missing information.
- AI must not approve its own recommendations.
- AI must not independently modify external infrastructure.
- AI outputs must be traceable to their task and input context.
- Material AI-generated outputs must remain reviewable.

Firebase AI Logic provides model access, not the platform's assessment methodology, recommendation governance or business rules. These remain application responsibilities.

---

## 8. Local-first storage and synchronisation

### 8.1 Local persistence

Room / SQLite stores:
- Active workspace records.
- Ledger entities and relationships.
- Assessment records.
- Findings.
- Recommendations.
- Approved documents and procedures.
- Incident records.
- Synchronisation metadata.

Previously synchronised and approved information must remain accessible without internet connectivity.

### 8.2 Cloud persistence

Firestore provides remote persistence and synchronisation for authorised workspace records.

It must not be treated as the only copy of operationally critical information.

### 8.3 Synchronisation design

Use a transactional outbox pattern.

When a user changes local data:
1. Validate the operation.
2. Commit the change locally.
3. Create a synchronisation operation in the same local transaction.
4. Mark the operation as pending.
5. WorkManager processes pending operations when connectivity permits.
6. The remote service validates permissions and data.
7. Successful operations receive acknowledgements.
8. Local synchronisation state is updated.

### 8.4 Synchronisation safeguards

- Stable client-generated identifiers.
- Idempotent operations.
- Revision tracking.
- Retry with backoff.
- Server acknowledgements.
- Conflict detection.
- Conflict preservation.
- Human review for consequential conflicts.
- Last successful synchronisation timestamps.

Do not rely on simple last-write-wins behaviour for important business records.

---

## 9. Security and access control

### Authentication

Firebase Authentication provides user identity.

### Authorisation

Workspace membership determines access.

Proposed roles:
- Owner.
- Administrator.
- Manager.
- Staff.
- External provider.

Permissions must be scoped to the relevant workspace and assigned responsibilities.

### Workspace isolation

External providers must only access explicitly authorised customer workspaces.

Provider access must:
- Be granted by an authorised customer representative.
- Be limited to defined permissions.
- Be revocable.
- Be traceable.
- Avoid exposing unrelated customer workspaces.

### Data protection

- Use platform-supported secure storage.
- Protect sensitive local data.
- Apply appropriate Firestore security rules.
- Avoid placing credentials, passwords, private keys or authentication tokens in ordinary ledger records.
- Minimise sensitive information sent to AI providers.
- Record important access and approval events.

Firebase App Check complements authentication but does not replace authorisation or database security rules.

---

## 10. Proposed application package structure

```text
app/
  presentation/
    navigation/
    workspace/
    discovery/
    ledger/
    assessments/
    findings/
    recommendations/
    architecture/
    documents/
    preparedness/
    incidents/
    settings/

  domain/
    model/
    repository/
    usecase/
    rules/
    validation/

  data/
    local/
      database/
      dao/
      entity/
    remote/
      firestore/
    repository/
    mapper/

  intelligence/
    orchestration/
    context/
    validation/
    execution/
    providers/
      local/
      cloud/

  sync/
    outbox/
    worker/
    conflict/
    state/

  security/
    authentication/
    authorisation/
    permissions/

  core/
    common/
    error/
    logging/
    result/
```

This is a proposed logical organisation. Package boundaries may be refined during implementation without changing the architectural responsibilities.

---

## 11. Deployment and infrastructure

### MVP

- One Android application.
- Firebase Authentication.
- Cloud Firestore.
- Firebase AI Logic.
- Android local database.
- WorkManager synchronisation.

No separate backend service, microservice infrastructure, message broker or container orchestration is required for the initial MVP.

Where sensitive operations require stronger server-side enforcement, trusted server-side components may be introduced after their need is demonstrated.

### Future expansion

Potential future capabilities include:
- Additional client platforms.
- More AI inference providers.
- Additional assessment templates.
- External business-system integrations.
- Advanced reporting.
- Provider management capabilities.
- More sophisticated infrastructure modelling.

These are extension points, not MVP commitments.

---

## 12. Technical constraints and unresolved questions

| ID | Question or constraint | Required validation |
|---|---|---|
| TQ-01 | Gemini Nano availability | Verify supported physical devices and Android versions |
| TQ-02 | Firebase AI Logic on-device integration | Verify current SDK, supported execution modes and limitations |
| TQ-03 | Local model preparation | Establish model download and availability behaviour |
| TQ-04 | Firestore security | Validate workspace isolation and provider permissions |
| TQ-05 | Offline persistence | Demonstrate local reads and writes without connectivity |
| TQ-06 | Synchronisation conflicts | Test concurrent modifications and recovery |
| TQ-07 | AI context limits | Establish practical context construction and token limits |
| TQ-08 | Local data protection | Define backup, encryption and device-loss handling |
| TQ-09 | Document generation | Select an appropriate format and rendering approach |
| TQ-10 | Assessment methodology | Define initial criteria and validation rules |

These are unresolved technical gates. They must not be reported as completed merely because the architecture describes a proposed solution.

---

## 13. Architecture decisions

| ID | Decision | Status |
|---|---|---|
| ADR-01 | Android-native Kotlin application for MVP | Proposed |
| ADR-02 | Jetpack Compose for UI | Proposed |
| ADR-03 | Room as local source of truth | Proposed |
| ADR-04 | Firestore for remote persistence | Proposed |
| ADR-05 | Firebase Authentication and App Check | Proposed |
| ADR-06 | Firebase AI Logic for AI integration | Proposed |
| ADR-07 | Hybrid local and cloud AI architecture | Proposed |
| ADR-08 | AI outputs require application validation and human oversight | Proposed |
| ADR-09 | Transactional outbox for synchronisation | Proposed |
| ADR-10 | Modular monolithic application architecture | Proposed |
| ADR-11 | No autonomous external infrastructure modification in MVP | Proposed |
| ADR-12 | Canonical records and explicit provenance | Proposed |

No decision should be considered approved until the designated project decision-maker accepts it.

---

## 14. Architecture validation plan

The architecture must be validated through observable implementation evidence.

Required validation activities:

1. Create a business workspace and persist it locally.
2. Create and retrieve related ledger records.
3. Demonstrate canonical relationships between records.
4. Create an assessment and associate findings with evidence.
5. Generate an AI-assisted recommendation from structured context.
6. Demonstrate that an AI suggestion does not overwrite a confirmed record.
7. Generate a proposed architecture or implementation document.
8. Demonstrate local retrieval without internet connectivity.
9. Record local changes while offline.
10. Synchronise queued changes after connectivity returns.
11. Demonstrate conflict detection.
12. Verify workspace access restrictions.
13. Verify AI execution mode and model availability reporting.

Each validation activity must have an associated result and evidence reference.

---

## 15. Definition of Done

DP-06 can be marked Done only when:

- The architecture document exists and is reviewed.
- Core architectural layers and responsibilities are defined.
- The data architecture supports the approved MVP.
- Hybrid AI responsibilities and execution boundaries are documented.
- Local-first persistence and synchronisation are specified.
- Authentication, authorisation and workspace isolation are addressed.
- Technical assumptions and unresolved questions are documented.
- Architecture decisions are recorded with approval states.
- Required technical validation is completed or explicitly tracked as a separate implementation gate.
- Evidence is attached to the issue.

## 16. Deliverables and evidence

| ID | Deliverable | Evidence |
|---|---|---|
| DP06-E01 | Application architecture document | Approved document |
| DP06-E02 | Architecture diagram | Diagram or source file |
| DP06-E03 | Conceptual data model | ER diagram or schema |
| DP06-E04 | Hybrid AI architecture | Component and execution flow |
| DP06-E05 | Local-first and sync design | Sequence diagram or technical specification |
| DP06-E06 | Security and access design | Permission model and security rules design |
| DP06-E07 | Architecture decision register | Approved ADR records |
| DP06-E08 | Technical validation results | Test results or demonstration evidence |

---

## 17. Scope boundary

This architecture supports the approved Digital Services Assessment & Preparedness Platform.

It does not commit the MVP to:
- Autonomous infrastructure management.
- Automatic purchasing or provisioning.
- Continuous vulnerability scanning.
- Full enterprise architecture modelling.
- Full managed service provider operations.
- Integration with every external business system.
- Automated compliance certification.
- Multi-agent orchestration.
- Microservices or distributed infrastructure.

New capabilities must be evaluated against the approved MVP scope before being added.

**Final architectural position:** A local-first, modular Android application with structured business data, governed AI assistance, cloud persistence and controlled synchronisation. The application owns its business rules and data integrity; AI provides intelligence within those boundaries.

## DP-06 dependency assessment

Before moving the issue to `In progress`, these are the dependencies I would record\:

| Dependency | Relationship | Status |
|--------|--------|--------|
| DP-01 - Product charter | Establishes product purpose and boundaries | Must confirm approved version |
| DP-02 - Target customer and primary user | Informs workspace, roles and access design | Must confirm approved version |
| DP-03 - MVP scope and exclusions | Controls architectural scope | Must confirm approved version |
| DP-04 - Core user journeys | Informs application workflows | Must confirm approved version |
| DP-05 - MVP acceptance criteria | Defines architecture validation requirements | Must confirm approved version |
| DP-07 - Firebase AI Logic verification | Validates proposed AI integration | Technical validation dependency |
| DP-08 - On-device AI verification | Validates local inference feasibility | Technical validation dependency |
| DP-09 - AI responsibility boundaries | Defines local/cloud task allocation | Design dependency |
| DP-10 - Local-first data and sync | Detailed design within this architecture | Closely related work; coordinate to avoid duplication |
| DP-11 - Authentication and data protection | Detailed security design | Closely related work; coordinate to avoid duplication |
| DP-13 - Digital service data model | Detailed domain schema | Implementation dependency |

**Important distinction\:** DP-01 to DP-05 are prerequisite product decisions. DP-07 to DP-11 and DP-13 are detailed technical work that can proceed alongside architecture review once the relevant boundaries are established. DP-06 should not be blocked until every downstream implementation detail is complete.

## Recommended issue status

- **Status\:** Do not change without checking the live board.
- **Deliverable\:** Proposed architecture document drafted above.
- **Review\:** Pending.
- **Evidence\:** Document draft exists in this conversation; it is not yet evidence of an approved architecture or implemented system.
- **Next action\:** Review DP-06 against DP-01 to DP-05, resolve architectural decisions, then attach the approved document and diagrams to the issue.

The architecture is deliberately use-case-independent. Specific scenarios should validate it, not dictate its structure.

## Prompt:
20/11/2026, 22:08:58

project charter

## Response:
20/11/2026, 22:09:00 · gpt-6

The project charter establishes the product's purpose, intended users, objectives, scope, boundaries, governance and success criteria. It is the controlling document against which the requirements, architecture and delivery plan should be evaluated.

**document: **

# DOC-01 - Project Charter

**Project:** Digital Services Assessment & Preparedness Platform  
**Hackathon:** Firebase Hybrid AI Hackathon 2026 - BuildHybridAI  
**Project owner:** Shadow-Layer  
**Document status:** Proposed - pending owner approval  
**Version:** 1.0  
**Date:** 20 November 2026  
**Target submission:** 30 November 2026

---

## 1. Project overview

The Digital Services Assessment & Preparedness Platform is a business-focused application designed to help organisations understand, assess, organise and improve their digital infrastructure and operational preparedness.

Many businesses depend on a growing collection of digital services, cloud platforms, devices, infrastructure and external providers. However, they often lack a complete understanding of what they use, how those components depend on one another, where critical weaknesses exist and what arrangements are needed to maintain operations when something fails.

The platform addresses this problem through guided discovery, structured information management, business-specific assessment, AI-assisted recommendations and practical technical documentation.

It combines local-first information access with hybrid AI capabilities to support both normal operations and situations where connectivity or external digital services become unavailable.

The product is intended to move a business from incomplete knowledge of its digital environment to a documented, assessed and actionable understanding of its infrastructure and preparedness.

## 2. Problem statement

Businesses increasingly depend on interconnected digital services to operate.

These dependencies are frequently:
- Poorly documented.
- Spread across different employees and departments.
- Managed by multiple service providers.
- Understood only by the individuals who originally configured them.
- Assumed to be reliable without independent alternatives.
- Rarely assessed against actual business requirements.
- Difficult to reconstruct during an incident.

The problem is not simply that businesses experience technical failures.

It is that many businesses do not know enough about their own digital environments to anticipate the consequences, identify appropriate safeguards or respond effectively when disruptions occur.

Traditional tools often address isolated areas such as asset management, monitoring, cybersecurity, backups or incident management. The project aims to provide a connected assessment process that helps businesses understand how these areas relate to their actual operations.

## 3. Project vision

Enable businesses to understand their digital environments, identify weaknesses before they become operational crises and make informed decisions about improving their digital infrastructure and preparedness.

The platform should make meaningful technical assessment more accessible to businesses that do not have large internal IT departments or dedicated enterprise architecture teams.

## 4. Product objectives

The project will deliver an application capable of:

1. Guiding businesses through discovery of their digital services, infrastructure, assets, providers and operational dependencies.
2. Organising discovered information into a structured, non-redundant business digital services ledger.
3. Assessing the business environment against operational needs and relevant assessment criteria.
4. Identifying missing information, weaknesses, dependencies and potential points of failure.
5. Using AI to interpret business information and assist with evidence-grounded recommendations.
6. Generating proportionate architecture proposals and practical implementation documentation.
7. Supporting review, approval and tracking of recommendations.
8. Preserving access to essential approved information when internet connectivity or cloud services are unavailable.
9. Supporting both business self-assessment and authorised provider-led assessment.
10. Demonstrating how hybrid AI can provide useful assistance through cloud and supported on-device inference.

## 5. Target users

### 5.1 Primary users

**Small and medium-sized businesses**

Organisations that rely on digital services but may not have dedicated technical teams capable of independently assessing their entire digital environment.

**Business owners and managers**

People responsible for operational continuity, technology decisions, service providers and business risk.

### 5.2 Secondary users

**Internal IT personnel**

Employees responsible for managing business systems, infrastructure and technical operations.

**External IT service providers and consultants**

Authorised professionals who assess customer environments, identify gaps and prepare implementation proposals.

**Technical implementation teams**

Personnel who use generated specifications, architecture proposals and implementation documents to carry out approved improvements.

## 6. Core product operating model

The application follows a connected operating cycle:

**Discover → Structure → Assess → Recommend → Design → Implement → Maintain → Respond**

### Discover

Guide users through identifying their digital environment, including services, providers, infrastructure, business processes and responsibilities.

### Structure

Organise discovered information into canonical records and explicit relationships.

### Assess

Evaluate the environment against relevant business needs and assessment criteria.

### Recommend

Identify proportionate improvements supported by findings and available evidence.

### Design

Translate approved recommendations into proposed architecture, requirements and implementation documents.

### Implement

Support human-led implementation through structured tasks, specifications and acceptance criteria.

### Maintain

Keep records, responsibilities, procedures and assessments current.

### Respond

Provide access to approved information and assist with incident interpretation, operational response and post-incident review.

The application supports this cycle; it does not autonomously execute infrastructure changes.

## 7. Core product capabilities

### 7.1 Business digital services ledger

The platform maintains structured records across six categories:

1. Services.
2. Dependencies.
3. Operations.
4. Assets.
5. Contingencies.
6. Readiness.

These categories form a connected information model rather than six independent inventories.

### 7.2 Business assessment

The application guides users through assessment activities, records supporting evidence and identifies:
- Missing information.
- Unverified arrangements.
- Unclear ownership.
- Unsupported dependencies.
- Single points of failure.
- Operational weaknesses.
- Inadequate recovery arrangements.
- Potential infrastructure and service gaps.

### 7.3 AI-assisted intelligence

AI supports:
- Information interpretation.
- Data structuring.
- Dependency analysis.
- Assessment assistance.
- Finding interpretation.
- Recommendation generation.
- Architecture proposals.
- Technical documentation.
- Operational information retrieval.

AI-generated outputs remain subject to application validation and appropriate human review.

### 7.4 Recommendation and implementation planning

The platform converts identified gaps into proposed improvements.

Recommendations must account for:
- Business requirements.
- Operational impact.
- Available budget.
- Technical capability.
- Implementation complexity.
- Dependencies and prerequisites.
- Expected benefits.

Approved recommendations can produce technical specifications, implementation checklists and acceptance criteria.

### 7.5 Local-first preparedness

Essential approved information must remain accessible locally.

The application should support offline retrieval, locally recorded observations and controlled synchronisation when connectivity returns.

### 7.6 Provider-led assessment

An authorised external provider should be able to use the same assessment framework to evaluate a customer's environment.

Customer workspace isolation, explicit authorisation and access controls are mandatory design requirements.

## 8. Project scope

### 8.1 In scope for the MVP

- Android application using Kotlin.
- Business workspace management.
- Guided digital environment discovery.
- Structured digital services ledger.
- Canonical records and dependency relationships.
- Information provenance and freshness indicators.
- Business assessment workflows.
- Evidence-linked findings.
- AI-assisted gap analysis.
- Evidence-grounded recommendations.
- Human review and approval.
- Proposed architecture generation.
- Implementation documentation generation.
- Local database and offline retrieval.
- Hybrid AI integration, subject to technical verification.
- Cloud persistence and controlled synchronisation.
- Authentication and workspace access controls.
- Provider-led assessment capability at a demonstrable MVP level.
- Testing and demonstration of the principal product workflow.

### 8.2 Explicitly out of scope

The MVP will not attempt to deliver:

- Autonomous infrastructure deployment or modification.
- Automatic purchasing or provisioning.
- Full managed service provider operations.
- Comprehensive network discovery.
- Continuous vulnerability scanning.
- Automated compliance certification.
- Guaranteed security or operational resilience.
- Full enterprise architecture modelling.
- Automatic integration with every business platform.
- Full disaster recovery orchestration.
- Automated migration between service providers.
- Unauthorised access to customer systems.
- Autonomous approval of consequential recommendations.
- Complex multi-agent orchestration.
- Unnecessary microservices or distributed infrastructure.

These exclusions protect the project from becoming an oversized enterprise management platform.

## 9. Hybrid AI strategy

The project will demonstrate a hybrid AI architecture using cloud-hosted and supported on-device inference.

### Cloud AI

Intended for computationally demanding tasks, including:
- Complex business environment analysis.
- Multi-record dependency reasoning.
- Assessment assistance.
- Recommendation generation.
- Architecture proposals.
- Technical document generation.

### On-device AI

Intended for local assistance, including:
- Explanation of stored records.
- Retrieval and summarisation of approved procedures.
- Assistance with assessment completion.
- Interpretation of existing findings.
- Recording and structuring incident observations.

### Architectural rule

The application, not the AI model, owns the authoritative business records and assessment rules.

Local data retrieval must remain functional even when on-device AI is unavailable.

The project must demonstrate actual execution boundaries and must not claim offline AI execution when a cloud fallback has occurred.

## 10. Technical direction

The proposed technology foundation is:

| Area | Proposed technology |
|---|---|
| Application | Android |
| Language | Kotlin |
| User interface | Jetpack Compose |
| Local persistence | Room / SQLite |
| Cloud persistence | Cloud Firestore |
| Authentication | Firebase Authentication |
| Application protection | Firebase App Check |
| AI integration | Firebase AI Logic |
| Cloud model | Gemini |
| On-device model | Gemini Nano / Android AICore, subject to compatibility |
| Background synchronisation | WorkManager |
| Testing | JUnit and Android testing tools |

Technology selections remain subject to compatibility checks and technical validation.

The project will favour a modular application architecture with minimal infrastructure complexity.

## 11. Product quality and governance requirements

The platform must follow these principles:

### Information integrity

- One canonical record for each relevant business entity.
- Explicit relationships between records.
- No automatic merging based solely on similarity.
- Traceable changes and source evidence.
- Clear distinction between confirmed, suggested, inferred, unknown and stale information.

### AI governance

- No fabricated business facts.
- No unsupported claims presented as verified.
- Recommendations must explain their rationale.
- Missing information must be identified.
- Consequential decisions require human approval.
- AI must not independently modify external infrastructure.

### Security

- Workspace-level data isolation.
- Role-based authorisation.
- Explicit external provider permissions.
- Protection of sensitive information.
- Appropriate local and cloud data safeguards.

### Reliability

- Core local retrieval must work without internet connectivity.
- Offline changes must be preserved.
- Synchronisation must handle retries and conflicts.
- Critical information must expose freshness and verification status.

## 12. Project success criteria

The project will be considered successful when the MVP can demonstrate the following:

| ID | Success criterion |
|---|---|
| SC-01 | A user can create and manage a business workspace. |
| SC-02 | A user can discover and register digital services and infrastructure. |
| SC-03 | The application can represent relationships and dependencies without unnecessary duplication. |
| SC-04 | The application can conduct a structured business assessment. |
| SC-05 | Findings can be linked to evidence and relevant records. |
| SC-06 | AI can assist with interpreting the business environment and identifying potential gaps. |
| SC-07 | AI can generate recommendations linked to identified findings. |
| SC-08 | Users can review and approve recommendations. |
| SC-09 | The application can generate a proposed architecture or implementation document. |
| SC-10 | Approved information can be retrieved without internet connectivity. |
| SC-11 | Local changes can be synchronised when connectivity returns. |
| SC-12 | The hybrid AI approach can be demonstrated within verified technical limitations. |
| SC-13 | Workspace access restrictions can be demonstrated. |
| SC-14 | The complete assessment-to-implementation-document workflow can be demonstrated. |

Success must be supported by observable evidence rather than presentation claims alone.

## 13. Key project constraints

### Time

The hackathon submission deadline is 30 November 2026.

The internal target is to freeze feature development by 29 November 2026 at 18:00 CAT.

### Resources

The project must prioritise achievable functionality over broad feature coverage.

### Technical uncertainty

On-device inference, SDK compatibility, local model availability and hybrid execution behaviour require validation.

### Scope

New features must be assessed against their contribution to the approved MVP and the remaining delivery time.

### External dependencies

The project depends on supported Firebase services, Android platform capabilities, model availability and suitable development hardware.

## 14. Key project risks

| ID | Risk | Mitigation |
|---|---|---|
| R01 | On-device AI does not work on the available hardware | Verify early; maintain non-AI offline functionality |
| R02 | Firebase AI Logic limitations affect the proposed design | Validate SDK and execution behaviour before committing |
| R03 | Scope grows beyond the hackathon timeline | Enforce explicit MVP boundaries |
| R04 | AI generates unsupported findings | Require evidence grounding and validation |
| R05 | Incorrect dependency records affect assessments | Use guided discovery and verification states |
| R06 | Sensitive business information is exposed | Implement workspace isolation and data protection |
| R07 | Synchronisation causes data conflicts | Use stable identifiers, revisions and conflict handling |
| R08 | Offline information becomes stale | Track freshness and review dates |
| R09 | Architecture documentation exceeds implementation reality | Label proposed, implemented and validated capabilities separately |
| R10 | Insufficient time remains for end-to-end testing | Reserve time for integration and demonstration |

## 15. Project governance

The project owner retains final authority over:

- Product direction.
- MVP scope.
- Architecture approval.
- Priority changes.
- Technical trade-offs.
- Acceptance of deliverables.
- Submission readiness.

### Change control

Any proposed change must identify:
1. What is changing.
2. Why the change is necessary.
3. Which requirements or deliverables are affected.
4. Its implementation cost.
5. Its effect on the deadline.
6. Its risks.
7. Whether it requires an explicit scope amendment.

Approved changes must be recorded in the decision register and reflected in affected project documents.

### Evidence-based completion

An issue cannot be marked Done solely because implementation appears complete.

Completion requires:
- Observable acceptance criteria.
- Relevant review.
- Validation results.
- Attached evidence.
- Documented limitations and unresolved issues.

## 16. Delivery milestones

The target delivery schedule is:

| Milestone | Target date | Intended outcome |
|---|---|---|
| M1 | 18 November | Product definition |
| M2 | 19 November | Technical foundation |
| M3 | 20 November | Core data and ledger design |
| M4 | 21 November | Assessment and recommendation foundation |
| M5 | 22 November | Hybrid AI and offline functionality |
| M6 | 25 November | Integration and testing |
| M7 | 28 November | Demonstration and presentation |
| M8 | 30 November | Final submission |

These are planned milestone dates, not declarations of completed work. Actual progress must be verified against repository evidence, issue status and deliverables.

## 17. Project deliverables

The project will maintain the following controlling documents:

| ID | Document | Purpose |
|---|---|---|
| DOC-01 | Project charter | Establishes purpose, scope and governance |
| DOC-02 | Product requirements | Defines functional and non-functional requirements |
| DOC-03 | MVP scope | Defines included and excluded capabilities |
| DOC-04 | Technical architecture | Defines application and infrastructure design |
| DOC-05 | Delivery plan | Defines implementation sequence and milestones |
| DOC-06 | Scrumban workflow | Defines work management rules |
| DOC-07 | Risk register | Tracks project and technical risks |
| DOC-08 | Decision register | Records approved and proposed decisions |
| DOC-09 | Daily report template | Tracks progress, blockers and evidence |
| DOC-10 | Demo plan | Defines the final demonstration and presentation |

## 18. Acceptance and approval

This charter establishes the proposed controlling direction for the project.

It becomes the approved project baseline only after explicit owner review and approval.

**Approval checklist:**

- [ ] Project problem and vision approved.
- [ ] Product objectives approved.
- [ ] Target users approved.
- [ ] MVP scope approved.
- [ ] Exclusions approved.
- [ ] Technical direction reviewed.
- [ ] Success criteria approved.
- [ ] Governance and change control approved.
- [ ] Delivery milestones reviewed.

**Project owner decision:** Pending.

**Approval date:** Pending.

---

**Charter statement**

The Digital Services Assessment & Preparedness Platform exists to help businesses understand what their digital operations depend on, identify what they do not know or have not adequately prepared for, and turn that understanding into practical, reviewable improvements.

The project will prioritise reliable information, useful assessment, proportionate recommendations and actionable technical documentation over autonomous functionality or unnecessary complexity.

### Relationship to DP-06

The charter should control DP-06, not the other way around.

| Document | Relationship |
|--------|--------|
| DOC-01 Project Charter | Establishes why the project exists and its boundaries |
| DOC-02 Product Requirements | Defines what the product must do |
| DOC-03 MVP Scope | Defines what will and will not be delivered |
| DOC-04 Technical Architecture / DP-06 | Defines how the approved product will be built |

**Current status\:** This is a proposed charter drafted in this conversation. It has not been approved or added to the GitHub repository. The next logical step is to review and approve DOC-01 before treating it as the controlling baseline for the remaining documents.

## Prompt:
20/11/2026, 22:10:56

Target customer and primary user

## Response:
20/11/2026, 22:10:59 · gpt-6

# DOC-02 - Target Customer and Primary User

This document establishes who the platform is being built for, who will use it, whose problems it solves first, and which customer segments should be prioritised during the MVP.

**document: **

# DOC-02 - Target Customer and Primary User

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Product Definition  
**Document status:** Proposed - pending owner approval  
**Version:** 1.0  
**Date:** 20 November 2026

---

## 1. Objective

Define the platform's initial target customer, primary user, secondary users and intended customer environment.

The objective is to establish a focused customer profile that informs product requirements, user experience, access control, assessment workflows and MVP prioritisation.

The platform must solve a clearly identifiable problem for a defined customer group before expanding into broader markets.

## 2. Target customer

### Primary target segment: Small and medium-sized businesses

The initial target customer is a small or medium-sized business that:

- Depends on multiple digital services to conduct daily operations.
- Uses a combination of cloud platforms, devices, software and external service providers.
- Has limited visibility into how its digital infrastructure is interconnected.
- Does not necessarily employ a dedicated IT architecture or risk management team.
- Has operational processes that could be disrupted by the failure of critical digital services.
- Needs practical guidance on improving its digital infrastructure and preparedness.
- May rely on external IT consultants or service providers for technical implementation.

### Customer problem

The customer does not necessarily know:

- Everything its business depends on digitally.
- Which services support critical business processes.
- What happens when a provider or service becomes unavailable.
- Whether existing backups and alternatives are adequate.
- Which technical weaknesses deserve attention first.
- What infrastructure improvements are necessary.
- How to communicate technical requirements to an implementation team.

The platform helps the customer discover, assess and organise this information, then translate the results into practical improvements.

## 3. Initial customer profile

| Attribute | Target profile |
|---|---|
| Organisation | Small or medium-sized business |
| Digital maturity | Basic to intermediate |
| IT structure | No dedicated IT team, a small internal team or outsourced IT |
| Technology environment | Multiple digital services and infrastructure components |
| Operational dependency | Meaningful reliance on digital systems |
| Assessment capability | Limited internal ability to conduct comprehensive assessments |
| Preparedness maturity | Incomplete, undocumented or inconsistently maintained |
| Decision-making | Owner, director or operations manager |
| Implementation | Internal staff, contractors or external IT providers |

This profile is an initial market hypothesis, not a claim that every business in this category has the same needs.

## 4. Primary user

### Business owner or operations manager

The primary user is the person responsible for understanding the business's operational needs and making decisions about its digital environment.

This person may not have advanced technical knowledge.

The platform must therefore make technical assessment accessible without requiring the user to understand every underlying infrastructure concept.

**Responsibilities:**
- Provide business context.
- Identify important business processes.
- Answer guided discovery questions.
- Confirm known services and providers.
- Identify operational priorities.
- Review assessment findings.
- Evaluate recommendations.
- Approve proposed improvements.
- Authorise internal or external implementation.

**Primary user need:**

"I need to understand what my business depends on digitally, where we are exposed, what we should improve and what it will take to implement those improvements."

### User experience implications

The primary user interface must:

- Use guided questions instead of requiring a complete technical inventory upfront.
- Explain technical terminology.
- Ask for clarification when information is incomplete.
- Distinguish confirmed information from assumptions.
- Present findings in business-relevant language.
- Explain the operational consequences of identified gaps.
- Prioritise recommendations rather than overwhelm the user.
- Allow technical details to be expanded when necessary.

## 5. Secondary users

### 5.1 Internal IT personnel

Employees responsible for managing the organisation's technology.

Their needs include:
- Maintaining accurate technical records.
- Mapping infrastructure and dependencies.
- Reviewing assessment findings.
- Evaluating proposed architecture.
- Producing implementation plans.
- Maintaining preparedness documentation.

### 5.2 External IT service providers and consultants

Independent professionals or companies authorised to assess and improve a customer's digital environment.

Their needs include:
- Conducting structured customer assessments.
- Recording discovered infrastructure.
- Identifying technical gaps.
- Presenting evidence-backed findings.
- Preparing proposed solutions.
- Generating scopes of work.
- Producing implementation specifications.
- Tracking customer approvals.

They must operate within explicitly authorised customer workspaces.

### 5.3 Business employees

Employees who interact with approved operational information.

Their needs include:
- Accessing relevant instructions.
- Understanding assigned responsibilities.
- Retrieving approved procedures.
- Recording observations.
- Following documented operational alternatives.

Their access should be limited to information necessary for their responsibilities.

## 6. Customer and user distinction

The customer and the primary application user are not always the same person.

| Role | Description |
|---|---|
| Customer | The business purchasing or adopting the platform |
| Primary user | The owner or manager responsible for business-level decisions |
| Technical user | Internal IT personnel managing technical information |
| Service provider | External professional conducting authorised assessments or implementation |
| Operational user | Employee accessing approved information and procedures |

The application must support these different responsibilities without creating separate, disconnected product experiences.

## 7. Two operating contexts

The platform supports two ways of conducting assessments.

### A. Business-led self-assessment

The business uses the platform directly.

The process is:

1. Create a business workspace.
2. Complete guided discovery.
3. Build the digital services ledger.
4. Conduct an assessment.
5. Review identified findings.
6. Evaluate recommendations.
7. Approve selected improvements.
8. Generate implementation documentation.

The business retains control of its information and decisions.

### B. Provider-led customer assessment

An authorised external provider conducts an assessment on behalf of a customer.

The process is:

1. Customer establishes or approves the workspace.
2. Customer grants provider access.
3. Provider conducts guided discovery.
4. Provider records evidence and technical findings.
5. Platform assists with assessment and recommendations.
6. Provider prepares proposed architecture and implementation documentation.
7. Customer reviews and approves the proposed work.

The provider must not gain unrestricted access to customer information or authority to approve work on the customer's behalf.

Both contexts must use the same underlying business data model and assessment methodology.

## 8. Initial market prioritisation

The following segments are suitable candidates for initial customer validation.

| Segment | Potential need | Initial priority |
|---|---|---|
| Logistics and distribution businesses | Dependence on connectivity, tracking, communications and operational systems | High |
| Small retailers and wholesalers | Dependence on POS, inventory, payments and accounting services | High |
| Professional service businesses | Dependence on email, documents, cloud storage and client information | High |
| Small healthcare and pharmacy businesses | Dependence on records, communications and operational systems | High |
| Small businesses with outsourced IT | Need for structured assessment and clearer technical deliverables | High |
| Larger enterprises | More complex governance, integration and compliance requirements | Later |
| Individual consumers | Different requirements and purchasing model | Out of initial scope |

These priorities are hypotheses for customer discovery. They must be validated through interviews, demonstrations and willingness-to-pay evidence.

## 9. Customer value proposition

The platform provides businesses with a structured way to understand and improve their digital environments.

It helps them:

- Discover what they currently depend on.
- Understand how services support business operations.
- Identify missing information and potential weaknesses.
- Assess preparedness against business requirements.
- Understand why improvements are necessary.
- Compare proposed alternatives.
- Generate technical implementation documents.
- Maintain access to approved operational information.

**Core value proposition:**

Understand your digital environment, identify what is missing, and turn the findings into practical improvements your team or service provider can implement.

## 10. Out-of-scope customer segments for the MVP

The MVP will not be optimised for:

- Large enterprises requiring extensive enterprise architecture governance.
- Government agencies requiring specialised regulatory and procurement workflows.
- Managed service providers requiring a complete multi-customer operations platform.
- Individual consumers seeking personal device support.
- Organisations requiring autonomous infrastructure monitoring and remediation.

These segments may be considered in future product development after the initial customer model has been validated.

## 11. Customer validation requirements

The following assumptions must be tested before treating the target customer definition as validated.

| ID | Assumption | Validation method |
|---|---|---|
| CV-01 | SMEs struggle to maintain an accurate picture of their digital environment | Customer interviews |
| CV-02 | Businesses recognise the operational risk of undocumented dependencies | Discovery interviews |
| CV-03 | Guided assessment is easier than independently preparing a technical inventory | Prototype testing |
| CV-04 | Businesses value prioritised, practical recommendations | Demonstrations and feedback |
| CV-05 | Generated implementation documents have practical value | Review by IT providers |
| CV-06 | External providers would use the platform to assess customers | Provider interviews |
| CV-07 | Customers are willing to pay for assessment and preparedness services | Pricing and purchase validation |

No market demand or willingness to pay should be assumed from technical feasibility alone.

## 12. Acceptance criteria

DOC-02 is acceptable when:

- The initial target customer is explicitly defined.
- The primary user and their responsibilities are documented.
- Secondary user groups are identified.
- Customer and user roles are distinguished.
- Self-assessment and provider-led contexts are defined.
- The initial customer segments are prioritised.
- Product value is expressed in terms of customer problems and outcomes.
- Unvalidated assumptions are explicitly recorded.
- The definition is consistent with DOC-01 and the approved MVP scope.

## 13. Open questions

1. Should the first commercial customer segment be businesses without internal IT personnel, or businesses with small internal IT teams?
2. Should external IT providers be treated primarily as users, distribution partners or paying customers?
3. Should the initial commercial focus be restricted to one or two industries?
4. Who controls ownership of assessment records when an external provider conducts the assessment?
5. What level of technical detail should the primary business user see by default?

These questions require owner decisions or customer validation before they become binding product requirements.

---

**Final positioning**

The initial customer is a digitally dependent small or medium-sized business that lacks a complete, structured understanding of its digital environment and needs practical assistance improving it.

The primary user is the business owner or operations manager.

Internal IT personnel and external service providers are important secondary users who help translate business needs into technical assessments and implementation.

The product must serve business decision-makers without oversimplifying the technical information required by the people responsible for implementation.

### Relationship to the project

This establishes a deliberate distinction\:

- **Customer\:** The business whose digital environment is being assessed.
- **Primary user\:** The owner or operations manager.
- **Technical user\:** Internal IT personnel or an authorised external provider.
- **Beneficiary\:** The wider business and its employees.

**Approval status\:** Proposed. The customer segments and willingness-to-pay assumptions still require validation. No repository or GitHub issue has been changed.

## Prompt:
20/11/2026, 22:11:30

MVP scope and exclusions

## Response:
20/11/2026, 22:11:33 · gpt-6-mini

# DOC-03 - MVP Scope and Exclusions

This document defines exactly what the hackathon product will deliver, what will be demonstrated, and what must remain outside the MVP. It is the primary scope-control document for implementation.

**document: **

# DOC-03 - MVP Scope and Exclusions

**Project:** Digital Services Assessment & Preparedness Platform  
**Hackathon:** Firebase Hybrid AI Hackathon 2026 - BuildHybridAI  
**Document status:** Proposed - pending owner approval  
**Version:** 1.0  
**Date:** 20 November 2026  
**Target submission:** 30 November 2026

---

## 1. Objective

Define the functional and technical boundaries of the Minimum Viable Product.

The MVP must demonstrate that a business can use the platform to discover its digital environment, organise relevant information, assess its current arrangements, identify gaps, receive AI-assisted recommendations and generate practical implementation documentation.

It must also demonstrate the value of local-first information access and hybrid AI within verified technical limitations.

The MVP is a working demonstration of the core product proposition, not a complete commercial platform.

## 2. MVP product definition

The MVP is an Android application that helps businesses understand and improve their digital infrastructure and operational preparedness through guided discovery, structured records, assessment workflows and AI-assisted technical guidance.

The application supports two operating contexts:

1. Business-led self-assessment.
2. Authorised provider-led customer assessment.

Both contexts use the same underlying information model, assessment methodology and recommendation framework.

## 3. Primary MVP outcome

A business must be able to move from an incomplete understanding of its digital environment to a structured assessment containing:

- Its known digital services and infrastructure.
- Relationships between services and business operations.
- Identified information gaps.
- Evidence-linked assessment findings.
- Prioritised improvement recommendations.
- Human-reviewed and approved recommendations.
- A proposed target architecture or implementation document.
- Essential approved information available locally.

The demonstration must prove this workflow using a realistic fictional business environment.

## 4. Functional scope

### 4.1 Business workspace management

**In scope**

- Create a business workspace.
- Store basic business information.
- Associate users with workspaces.
- Establish basic user roles.
- Maintain workspace-specific records.
- Enforce workspace access restrictions.

**Out of scope**

- Complex enterprise organisational hierarchies.
- Advanced multi-tenant billing.
- Full customer relationship management.
- Automated organisation discovery.

### 4.2 Guided digital environment discovery

**In scope**

- Guided business profile collection.
- Identification of business processes.
- Registration of digital services.
- Registration of service providers.
- Registration of assets and infrastructure.
- Identification of ownership and responsibilities.
- Recording of service purposes.
- Identification of known dependencies.
- Recording of unknown or unverified information.
- AI-assisted interpretation of user responses where appropriate.

The discovery process must not assume that users already understand their entire technical environment.

**Out of scope**

- Automatic network scanning.
- Automatic device discovery.
- Automatic service-account inspection.
- Direct integration with every business application.
- Automatic infrastructure inventory collection.

### 4.3 Digital services ledger

**In scope**

Maintain structured information across six connected categories:

1. Services.
2. Dependencies.
3. Operations.
4. Assets.
5. Contingencies.
6. Readiness.

The ledger must support:

- Canonical records.
- Stable identifiers.
- Relationships between entities.
- Provider and ownership information.
- Business process associations.
- Record provenance.
- Verification status.
- Information freshness.
- Record history.

Potential duplicates may be identified, but automatic merging is excluded.

**Out of scope**

- Full configuration management database functionality.
- Enterprise-scale asset lifecycle management.
- Automatic reconciliation with external inventories.
- Advanced financial asset depreciation.

### 4.4 Assessment engine

**In scope**

- Assessment sessions.
- Structured assessment criteria.
- Guided questions.
- Evidence association.
- Missing-information identification.
- Finding creation.
- Finding classification and prioritisation.
- Assessment history.
- Review of assessment results.

Assessment must distinguish:

- Confirmed gaps.
- Potential weaknesses.
- Unverified arrangements.
- Missing information.
- Stale information.

A missing answer must not automatically be interpreted as a technical failure.

**Out of scope**

- Automated penetration testing.
- Continuous vulnerability scanning.
- Automated compliance certification.
- Guaranteed security assessments.
- Full enterprise risk management functionality.

### 4.5 AI-assisted assessment and analysis

**In scope**

AI may assist with:

- Interpreting business responses.
- Structuring discovered information.
- Identifying missing relationships.
- Analysing recorded dependencies.
- Explaining assessment findings.
- Identifying potential weaknesses.
- Preparing assessment summaries.
- Suggesting further questions.

AI outputs must be traceable to available business information and must remain subject to application validation and human review.

**Out of scope**

- Autonomous decision-making.
- Unsupported factual claims.
- Unrestricted analysis of unrelated business information.
- AI-generated compliance certification.
- Autonomous modification of confirmed ledger records.

### 4.6 Recommendation engine

**In scope**

- Generate recommendations linked to assessment findings.
- Explain the reasoning behind recommendations.
- Identify prerequisites and dependencies.
- Consider business priorities.
- Consider budget and technical capability where information is available.
- Identify outstanding questions.
- Assign recommendation approval states.
- Allow human acceptance or rejection.
- Maintain recommendation history.

One recommendation may address several findings.

**Out of scope**

- Automatic procurement.
- Automatic service subscriptions.
- Automatic infrastructure provisioning.
- Autonomous remediation.
- Guaranteed elimination of identified risks.

### 4.7 Architecture and implementation documentation

**In scope**

Generate practical documentation from approved recommendations, including:

- Current-state assessment summary.
- Proposed target architecture.
- Infrastructure and service requirements.
- Implementation sequence.
- Configuration requirements.
- Responsibility assignments.
- Prerequisites and dependencies.
- Testing and acceptance criteria.
- Operational handover instructions.
- Outstanding questions and assumptions.

Documents must distinguish confirmed requirements from proposals and assumptions.

**Out of scope**

- Automatic infrastructure deployment.
- Automatic configuration of external services.
- Full CAD or enterprise architecture modelling.
- Complete project management and contractor payment systems.
- Automatic procurement and licensing.

### 4.8 Provider-led assessment

**In scope**

- Authorised provider access to a customer workspace.
- Basic customer and provider role separation.
- Customer-approved access.
- Structured assessment using the same core workflow.
- Generation of customer-facing assessment and implementation documents.
- Customer review and approval.

**Out of scope**

- Full managed service provider management console.
- Provider billing and subscription management.
- Automated customer onboarding at scale.
- Advanced provider workforce management.
- Unrestricted cross-customer access.

### 4.9 Local-first storage and offline access

**In scope**

- Local Room / SQLite database.
- Local persistence of active workspace records.
- Offline retrieval of previously synchronised information.
- Offline access to approved documents and procedures.
- Local recording of observations and changes.
- Information freshness indicators.
- Queued synchronisation.
- Synchronisation after connectivity returns.
- Basic conflict detection and preservation.

**Out of scope**

- Guaranteed access to information never downloaded to the device.
- Full distributed database replication.
- Complex multi-device collaborative editing.
- Unlimited offline storage.
- Automatic conflict resolution for consequential business changes.

### 4.10 Hybrid AI

**In scope**

Demonstrate two explicit inference paths.

**Cloud AI**
- Complex analysis.
- Recommendation generation.
- Architecture proposals.
- Technical documentation.

**On-device AI**
- Local information explanation.
- Retrieval assistance.
- Summarisation of approved records.
- Assistance with completing assessments.

On-device inference is conditional on verified device and SDK support.

Local record retrieval must remain available even when on-device AI is unavailable.

**Out of scope**

- Neural network splitting.
- Federated learning.
- Custom foundation model training.
- Multi-agent orchestration.
- Automatic cloud fallback presented as offline execution.
- Guaranteed on-device AI support across Android devices.

## 5. Non-functional requirements

### 5.1 Reliability

- Local records must survive application restarts.
- Offline changes must be preserved.
- Synchronisation must tolerate temporary connectivity loss.
- Errors must be visible and recoverable.

### 5.2 Security

- Authenticated workspace access.
- Workspace-level data isolation.
- Role-based permissions.
- Explicit provider authorisation.
- Protection of sensitive business information.
- Appropriate local and cloud security controls.

### 5.3 Usability

- Guided discovery.
- Clear technical explanations.
- Business-oriented assessment summaries.
- Actionable recommendations.
- Clear distinction between confirmed and proposed information.

### 5.4 Maintainability

- Modular application structure.
- Separation of presentation, domain, data and intelligence responsibilities.
- Testable business rules.
- Documented architecture decisions.
- Minimal unnecessary infrastructure complexity.

### 5.5 AI transparency

- Identify AI-generated content.
- Preserve source references.
- Display uncertainty.
- Expose missing information.
- Require appropriate human review.

## 6. MVP demonstration boundaries

The final demonstration must show the following product journey:

1. A business creates or opens its workspace.
2. The user completes guided discovery.
3. The application builds a structured digital services ledger.
4. Relationships between services and business processes are represented.
5. The user initiates an assessment.
6. The platform identifies and records findings.
7. AI assists with analysis and recommendations.
8. A human reviews and approves selected recommendations.
9. The platform generates an implementation document.
10. Approved information is stored locally.
11. The application demonstrates retrieval without internet connectivity.
12. Changes made offline are synchronised when connectivity returns.

A fictional business may be used to provide realistic demonstration data.

The demonstration must not imply that simulated integrations or infrastructure changes are live.

## 7. Explicit exclusions

The following capabilities are excluded from the MVP unless separately approved through change control.

| Category | Excluded capability |
|---|---|
| Infrastructure automation | Autonomous deployment and modification |
| Procurement | Automatic purchasing and provisioning |
| Discovery | Continuous network and device scanning |
| Security | Automated penetration testing |
| Compliance | Automated certification |
| Integrations | Full integration with external business platforms |
| MSP operations | Complete multi-customer service management |
| Architecture | Full enterprise architecture modelling |
| AI | Custom model training and multi-agent orchestration |
| Synchronisation | Complex distributed collaboration |
| Business operations | Full accounting, billing and CRM |
| Disaster recovery | Full automated recovery orchestration |

## 8. Technical foundation

The proposed MVP stack is:

| Component | Technology |
|---|---|
| Platform | Android |
| Language | Kotlin |
| UI | Jetpack Compose |
| Local database | Room / SQLite |
| Cloud database | Cloud Firestore |
| Authentication | Firebase Authentication |
| Application protection | Firebase App Check |
| AI integration | Firebase AI Logic |
| Cloud inference | Gemini |
| On-device inference | Gemini Nano / Android AICore, subject to verification |
| Background synchronisation | WorkManager |
| Testing | JUnit and Android testing tools |

Technology and SDK compatibility must be verified before implementation claims are made.

## 9. Scope prioritisation

### P0 - Essential

The MVP cannot demonstrate its core product proposition without these capabilities.

- Business workspace.
- Guided discovery.
- Structured digital services ledger.
- Dependency relationships.
- Assessment workflow.
- Evidence-linked findings.
- AI-assisted recommendations.
- Human review and approval.
- Implementation documentation.
- Local persistence.
- Basic offline retrieval.
- Core security and workspace isolation.

### P1 - Important

These strengthen the demonstration and validate the hybrid architecture.

- On-device AI.
- Cloud AI.
- Controlled synchronisation.
- Offline incident observations.
- Provider-led assessment.
- Information freshness indicators.
- Conflict detection.
- Assessment history.

### P2 - Deferred

These should not compete with core MVP delivery.

- Advanced reporting.
- Extensive assessment template libraries.
- External service integrations.
- Advanced provider administration.
- Complex collaboration.
- Automated monitoring.
- Advanced architecture visualisation.

Priorities do not override technical dependencies or acceptance requirements.

## 10. Scope change control

Any proposed addition or removal must document:

1. The proposed change.
2. The problem it addresses.
3. The affected functionality.
4. The implementation effort.
5. The technical dependencies.
6. The impact on testing.
7. The impact on the submission deadline.
8. The reason it should take priority over existing work.

Only the project owner may approve changes to the baseline.

Approved changes must be recorded in DOC-08 and reflected in affected documents and issues.

## 11. Acceptance criteria

DOC-03 is acceptable when:

- The MVP product boundary is explicit.
- All major functional areas are identified.
- Included and excluded capabilities are distinguishable.
- P0, P1 and P2 priorities are defined.
- The demonstration workflow is documented.
- Technical dependencies are acknowledged.
- The scope is consistent with DOC-01 and DOC-02.
- No individual demonstration scenario dictates the entire product architecture.
- The document has been reviewed and approved by the project owner.

## 12. Open questions

1. Which P1 capabilities are mandatory for the hackathon demonstration?
2. What minimum provider-led workflow can be implemented without compromising workspace isolation?
3. What document format will be generated by the MVP?
4. What minimum offline data set must be retained locally?
5. Which on-device AI functionality can be verified on the available physical hardware?

These questions must be resolved through architecture review and implementation evidence.

---

**Scope statement**

The MVP is a business digital environment assessment and preparedness application.

Its purpose is to help businesses discover what they have, understand what they depend on, assess what is missing, identify appropriate improvements and produce actionable technical documentation.

The MVP will demonstrate this through structured information, governed AI assistance, human approval and local-first access.

It will not attempt to become an autonomous IT department, infrastructure management platform or comprehensive enterprise risk system.

## Scope-control decisions requiring attention

Three points should be settled before treating this as the approved baseline\:

1. **Provider-led assessment\:** The MVP should demonstrate authorised access and assessment, but not attempt to build a complete provider management platform.
2. **On-device AI\:** It is a technical demonstration target, not a condition that should prevent the core product from functioning.
3. **Offline capability\:** Local retrieval and persistence are essential. Advanced multi-device conflict resolution is not.

**Dependency\:** DOC-03 should be approved against DOC-01 and DOC-02 before implementation priorities are finalised.

**Status\:** Proposed document, not yet approved or committed to the repository.

## Prompt:
20/11/2026, 22:12:23

Core user journeys

## Response:
20/11/2026, 22:12:25 · gpt-6-mini

# DOC-04 - Core User Journeys

This document defines how the different users interact with the platform to achieve its primary objectives. These journeys will guide application navigation, screen design, business workflows, permissions and acceptance testing.

The journeys are designed around the platform's overall capabilities, not any individual outage scenario.

**document: **

# DOC-04 - Core User Journeys

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Product Definition  
**Document status:** Proposed - pending owner approval  
**Version:** 1.0  
**Date:** 20 November 2026

---

## 1. Objective

Define the primary user journeys supported by the MVP.

Each journey identifies:
- The participating user.
- The user's objective.
- Preconditions.
- The sequence of interactions.
- Application responsibilities.
- AI involvement.
- Expected outcomes.
- Important failure and exception conditions.

These journeys establish the functional foundation for application design and implementation.

## 2. User roles

| Role | Primary responsibility |
|---|---|
| Business Owner | Owns the business workspace and approves consequential decisions |
| Business Manager | Coordinates assessments and operational requirements |
| Internal IT Personnel | Maintains technical information and implements approved improvements |
| External Provider | Conducts authorised customer assessments and prepares technical proposals |
| Staff Member | Accesses approved information and records operational observations |

Role permissions must be enforced independently of the user interface.

## 3. Journey overview

The MVP supports eight connected user journeys.

| ID | User journey | Primary actor |
|---|---|---|
| UJ-01 | Business onboarding and workspace creation | Business Owner |
| UJ-02 | Guided digital environment discovery | Business Owner / Manager |
| UJ-03 | Digital services ledger management | Internal IT / Manager |
| UJ-04 | Business environment assessment | Manager / Internal IT / Provider |
| UJ-05 | AI-assisted recommendations and approval | Business Owner / Manager |
| UJ-06 | Architecture and implementation documentation | Internal IT / Provider |
| UJ-07 | Provider-led customer assessment | External Provider |
| UJ-08 | Offline information access and incident response | Staff / Manager / IT |

The journeys share the same underlying business workspace, records, relationships, evidence and approval history.

---

# 4. Detailed user journeys

## UJ-01 - Business onboarding and workspace creation

**Primary actor:** Business Owner

**Objective:** Establish a business workspace that will contain the organisation's digital environment information.

### Preconditions
- The user has access to the application.
- The user can authenticate or create an account.

### Journey

1. User opens the application.
2. User signs in or creates an account.
3. User selects the option to create a business workspace.
4. Application requests basic business information.
5. User provides:
   - Business name.
   - Industry or business type.
   - Business size.
   - Primary location.
   - Main operational activities.
   - Available technical resources.
6. Application validates the information.
7. Workspace is created and stored locally.
8. Workspace information is synchronised with the cloud when connectivity is available.
9. User is assigned the Owner role.
10. Application presents the business discovery starting point.

### Application responsibilities
- Authenticate the user.
- Create a unique workspace.
- Associate the owner with the workspace.
- Validate business information.
- Establish workspace isolation.
- Persist the workspace locally.
- Manage cloud synchronisation.

### AI involvement
AI may help interpret business descriptions and structure relevant information.

AI must not invent business details.

### Expected outcome
A business workspace exists with an authenticated owner and is ready for discovery.

### Exception conditions
- Authentication failure.
- Invalid business information.
- Workspace creation failure.
- Network unavailable.
- Synchronisation failure.

Local workspace creation must remain possible where the application supports an authenticated offline session or an explicitly supported initial setup mode.

---

## UJ-02 - Guided digital environment discovery

**Primary actor:** Business Owner or Business Manager

**Objective:** Help the business identify its digital environment without requiring a complete technical inventory upfront.

### Preconditions
- A business workspace exists.
- The user has permission to manage discovery information.

### Journey

1. User opens the discovery section.
2. Application asks about the business's main activities.
3. User identifies important business processes.
4. Application asks which digital services support those processes.
5. User registers known services or describes their use.
6. Application asks about service providers and ownership.
7. User identifies relevant devices and infrastructure.
8. Application asks how the services depend on one another.
9. User records known dependencies.
10. Application identifies unanswered questions.
11. AI assists with interpreting responses and suggesting relevant follow-up questions.
12. User reviews extracted information.
13. User confirms or corrects the proposed records.
14. Application creates canonical ledger records.
15. Discovery progress and unresolved information are displayed.

### Application responsibilities
- Provide guided questions.
- Support incomplete discovery.
- Structure user responses.
- Create records and relationships.
- Identify possible duplicates.
- Preserve information provenance.
- Track unanswered questions.

### AI involvement
AI may:
- Interpret natural-language descriptions.
- Suggest relevant service categories.
- Identify possible relationships.
- Recommend follow-up questions.
- Explain unfamiliar technical concepts.

AI-generated information must remain distinguishable from user-confirmed information.

### Expected outcome
A preliminary business digital environment inventory with identified relationships and outstanding information gaps.

### Exception conditions
- User does not know a requested answer.
- Duplicate service is detected.
- Information conflicts with an existing record.
- AI produces an unsupported suggestion.
- Discovery is interrupted.

The application must allow users to save incomplete discovery and continue later.

---

## UJ-03 - Digital services ledger management

**Primary actor:** Internal IT Personnel or Business Manager

**Objective:** Maintain an accurate, connected and non-redundant representation of the business's digital environment.

### Preconditions
- A business workspace exists.
- Relevant discovery records have been created.

### Journey

1. User opens the digital services ledger.
2. Application displays existing records by category.
3. User selects a service, provider, asset or business process.
4. User views its details and relationships.
5. User adds or updates information.
6. Application validates the proposed change.
7. Application checks for potential duplicates.
8. User reviews any duplicate warning.
9. User confirms whether the record is new or relates to an existing entity.
10. Application updates the canonical record or creates a new one.
11. Related dependencies and responsibilities are updated.
12. The change is recorded in the history.
13. Synchronisation is scheduled.

### Application responsibilities
- Maintain canonical records.
- Validate relationships.
- Detect possible duplicates.
- Preserve record history.
- Track ownership.
- Display information freshness.
- Preserve source and verification status.

### AI involvement
AI may help interpret record descriptions and identify possible relationships.

It must not automatically merge records or overwrite confirmed information.

### Expected outcome
A maintained digital services ledger with traceable relationships and minimal unnecessary duplication.

### Exception conditions
- Duplicate records.
- Conflicting information.
- Invalid relationships.
- Deleted or unavailable referenced records.
- Offline modification.
- Synchronisation conflict.

---

## UJ-04 - Business environment assessment

**Primary actor:** Business Manager, Internal IT Personnel or authorised Provider

**Objective:** Evaluate the business's current digital environment against its operational requirements.

### Preconditions
- A business workspace exists.
- Relevant ledger information is available.
- The user has assessment permissions.

### Journey

1. User opens the assessment section.
2. User selects an assessment type or template.
3. Application identifies the relevant business records.
4. Application presents assessment criteria.
5. User answers guided questions.
6. User associates evidence with relevant answers.
7. Application evaluates available information against defined criteria.
8. AI assists with interpreting relationships and identifying potential gaps.
9. Application creates proposed findings.
10. Findings are classified by type and priority.
11. User reviews supporting evidence.
12. User confirms, rejects or requests further investigation.
13. Application saves the assessment.
14. Assessment results are presented in a prioritised report.

### Application responsibilities
- Manage assessment criteria.
- Retrieve relevant ledger information.
- Record assessment responses.
- Associate evidence.
- Apply assessment rules.
- Maintain finding status.
- Track assessment history.

### AI involvement
AI may assist with:
- Interpreting assessment responses.
- Analysing related dependencies.
- Identifying possible weaknesses.
- Explaining potential consequences.
- Identifying missing information.
- Suggesting additional questions.

AI must not automatically classify an unverified assumption as a confirmed technical failure.

### Expected outcome
An assessment containing evidence-linked findings, identified uncertainties and prioritised areas requiring attention.

### Exception conditions
- Insufficient assessment information.
- Missing evidence.
- Conflicting records.
- AI inference unsupported by evidence.
- Assessment interrupted before completion.

Incomplete assessments must remain identifiable as incomplete.

---

## UJ-05 - AI-assisted recommendations and human approval

**Primary actor:** Business Owner or Business Manager

**Objective:** Convert assessment findings into practical improvement recommendations.

### Preconditions
- An assessment exists.
- Relevant findings have been reviewed.
- The user has recommendation approval permissions.

### Journey

1. User opens the assessment results.
2. User selects a finding or group of related findings.
3. User requests improvement recommendations.
4. Application retrieves the relevant records, evidence and business context.
5. Context is passed to the selected AI execution path.
6. AI proposes possible improvements.
7. Application validates the response structure and references.
8. Recommendations are presented with:
   - Problem addressed.
   - Supporting findings.
   - Expected benefit.
   - Proposed improvement.
   - Prerequisites.
   - Dependencies.
   - Estimated complexity.
   - Outstanding questions.
9. User reviews the recommendations.
10. User accepts, rejects or requests revision.
11. Approved recommendations are stored.
12. Application records the decision and responsible user.

### Application responsibilities
- Build bounded AI context.
- Validate AI responses.
- Maintain recommendation records.
- Track approval states.
- Preserve supporting evidence.
- Record approval history.

### AI involvement
AI performs reasoning and proposal generation.

The application controls validation and approval.

### Expected outcome
A prioritised and human-reviewed improvement plan.

### Exception conditions
- AI unavailable.
- Insufficient context.
- Unsupported recommendation.
- Missing prerequisites.
- Recommendation conflicts with business constraints.
- User rejects the proposal.

The application must allow recommendations to be revised without losing their previous versions.

---

## UJ-06 - Architecture and implementation documentation

**Primary actor:** Internal IT Personnel or External Provider

**Objective:** Convert approved improvements into actionable technical documentation.

### Preconditions
- At least one recommendation has been approved.
- The user has documentation-generation permissions.

### Journey

1. User opens an approved recommendation.
2. User selects the option to generate implementation documentation.
3. Application retrieves relevant findings and supporting records.
4. Application identifies missing implementation information.
5. User supplies or confirms additional requirements.
6. AI generates a proposed technical solution.
7. Application validates document structure and linked references.
8. User reviews the proposed architecture.
9. User edits or requests revisions.
10. User approves the document.
11. Application generates a downloadable or exportable document.
12. Document is stored with its version and approval history.
13. The recommendation can be associated with an implementation status.

### Generated document content

Depending on the recommendation, documentation may include:

- Current-state summary.
- Proposed target architecture.
- Infrastructure requirements.
- Service and configuration requirements.
- Implementation sequence.
- Dependencies and prerequisites.
- Responsibilities.
- Scope and exclusions.
- Testing criteria.
- Acceptance conditions.
- Outstanding questions.

### Application responsibilities
- Retrieve approved context.
- Generate document structure.
- Preserve source references.
- Distinguish assumptions from confirmed requirements.
- Maintain document versions.
- Track approval.

### AI involvement
AI assists with architecture proposals and technical documentation.

It must not claim that proposed infrastructure has been installed or tested.

### Expected outcome
An approved implementation package suitable for internal technical teams or external contractors.

### Exception conditions
- Insufficient technical information.
- Conflicting requirements.
- AI-generated unsupported specifications.
- Document generation failure.
- User rejects the proposal.

---

## UJ-07 - Provider-led customer assessment

**Primary actor:** Authorised External Provider

**Secondary actor:** Customer Business Owner

**Objective:** Allow an external provider to conduct a structured assessment on behalf of a customer.

### Preconditions
- Customer workspace exists.
- Customer authorises the provider.
- Provider has authenticated access.
- Permissions are defined.

### Journey

1. Customer opens workspace access settings.
2. Customer selects an external provider or authorised user.
3. Customer defines the provider's permissions.
4. Application records the authorisation.
5. Provider opens the authorised customer workspace.
6. Provider conducts discovery or reviews existing information.
7. Provider records findings and supporting evidence.
8. Provider requests AI-assisted analysis.
9. Provider reviews proposed recommendations.
10. Provider generates an assessment report and implementation proposal.
11. Customer reviews the results.
12. Customer approves, rejects or requests changes.
13. Application records customer decisions.
14. Provider proceeds only within the granted authority.

### Application responsibilities
- Enforce workspace isolation.
- Manage provider membership.
- Restrict permissions.
- Record access and approval events.
- Preserve customer ownership of decisions.
- Maintain assessment and document history.

### AI involvement
AI assists the provider with analysis and documentation using authorised customer information.

### Expected outcome
A customer-reviewed assessment and proposed implementation package prepared by an authorised provider.

### Exception conditions
- Access revoked.
- Provider permission insufficient.
- Customer rejects recommendations.
- Provider attempts to access an unauthorised workspace.
- Customer information is incomplete.

Provider access must be revocable and must not confer ownership of the customer's workspace.

---

## UJ-08 - Offline information access and incident response

**Primary actor:** Staff Member, Business Manager or Internal IT Personnel

**Objective:** Preserve access to essential approved information and support operational response when connectivity or external services become unavailable.

### Preconditions
- Workspace information has previously been synchronised or stored locally.
- Approved procedures are available on the device.
- User has the required permissions.

### Journey

1. User opens the application.
2. Application detects unavailable connectivity or a service disruption is reported.
3. Application displays local information availability and freshness.
4. User accesses previously stored records.
5. User retrieves approved procedures and relevant dependencies.
6. User reviews affected business processes.
7. On-device AI may assist with retrieving and explaining local information if available.
8. User records incident observations.
9. Application saves observations locally.
10. User follows approved operational procedures.
11. Connectivity returns.
12. Application queues and synchronises local changes.
13. Conflicts are identified and preserved.
14. User reviews consequential conflicts.
15. Incident information is reconciled.
16. Assessment and preparedness records are updated where appropriate.

### Application responsibilities
- Detect connectivity state.
- Retrieve local records.
- Display freshness information.
- Preserve offline changes.
- Queue synchronisation.
- Identify conflicts.
- Maintain incident history.

### AI involvement
On-device AI may explain records and approved procedures.

Cloud AI may assist with complex analysis and post-incident review after connectivity returns.

AI availability must not be required for basic retrieval or incident recording.

### Expected outcome
Users retain access to previously stored operational information, record incident observations and reconcile changes when connectivity returns.

### Exception conditions
- Required information was never stored locally.
- Local information is stale.
- On-device AI is unavailable.
- Device storage is unavailable.
- Synchronisation fails.
- Conflicting updates require human review.

The application must clearly distinguish unavailable information from information that is available but outdated.

---

# 5. Cross-journey application requirements

The following requirements apply across all user journeys.

## 5.1 Workspace context

Users must always operate within an identifiable business workspace.

Records and AI context must be scoped to the authorised workspace.

## 5.2 Information provenance

The application must preserve whether information is:
- Verified.
- Business-confirmed.
- AI-suggested.
- Inferred.
- Unknown.
- Stale.

## 5.3 Human approval

Consequential findings, recommendations and architecture proposals must have appropriate review and approval states.

## 5.4 Audit history

Material changes and decisions must retain:
- Actor.
- Action.
- Timestamp.
- Previous state where applicable.
- New state.
- Associated evidence or reason.

## 5.5 Offline behaviour

Every relevant journey must define what happens when connectivity is unavailable.

The application must not imply that cloud-dependent functionality remains available offline.

## 5.6 AI failure handling

If AI is unavailable or returns invalid output:
- Preserve user input.
- Explain the failure.
- Allow manual continuation where possible.
- Avoid silently treating incomplete AI output as a completed assessment.

## 5.7 Information freshness

The application must communicate:
- Last successful synchronisation.
- Last verification date.
- Local availability.
- Stale or unverified information.

---

# 6. Navigation implications

The journeys imply the following primary application navigation structure:

1. **Overview** - Business workspace and assessment progress.
2. **Discover** - Guided business environment discovery.
3. **Ledger** - Services, providers, assets, operations and dependencies.
4. **Assessments** - Assessment sessions, findings and evidence.
5. **Recommendations** - Proposed improvements and approval.
6. **Architecture & Documents** - Technical proposals and generated documents.
7. **Preparedness** - Approved procedures and readiness information.
8. **Incidents** - Incident records and response activities.
9. **Workspace Settings** - Users, roles, provider permissions and configuration.

This is a logical navigation proposal, not a final screen-by-screen UI specification.

---

# 7. Journey dependencies

| Journey | Key dependencies |
|---|---|
| UJ-01 | Authentication, workspace model, local persistence |
| UJ-02 | Workspace, discovery questions, ledger data model |
| UJ-03 | Ledger schema, relationships, provenance and validation |
| UJ-04 | Ledger, assessment criteria, evidence management |
| UJ-05 | Assessment findings, AI orchestration, recommendation model |
| UJ-06 | Approved recommendations, architecture generation, document output |
| UJ-07 | Authentication, workspace isolation, membership and permissions |
| UJ-08 | Local persistence, approved documents, sync queue and offline state |

---

# 8. MVP journey prioritisation

| Journey | Priority | Reason |
|---|---|---|
| UJ-01 | P0 | Establishes the business workspace |
| UJ-02 | P0 | Enables discovery |
| UJ-03 | P0 | Establishes structured business information |
| UJ-04 | P0 | Delivers assessment |
| UJ-05 | P0 | Delivers recommendations and human review |
| UJ-06 | P0 | Converts recommendations into practical outputs |
| UJ-07 | P1 | Demonstrates provider-led operation and permissions |
| UJ-08 | P1 | Demonstrates local-first preparedness and hybrid operation |

P1 journeys remain important to the product proposition, but their implementation depth may be constrained by hackathon time.

---

# 9. Acceptance criteria

DOC-04 is acceptable when:

- The primary user roles are defined.
- The eight core journeys are documented.
- Each journey identifies its actor, objective and preconditions.
- Main interaction steps are clear.
- Application responsibilities are identified.
- AI responsibilities and limits are defined.
- Expected outcomes are observable.
- Exception conditions are documented.
- Cross-journey requirements are defined.
- Navigation implications are identified.
- Priorities are consistent with DOC-03.
- The journeys are consistent with the approved project charter and target customer definition.

---

# 10. Open questions

1. Should a business be able to create its initial workspace without an internet connection?
2. Can an external provider initiate a workspace, or must the customer establish it first?
3. Which user actions require explicit owner approval?
4. Should assessment criteria be fixed for the MVP or configurable?
5. Which document export formats are essential?
6. How much incident-response functionality is necessary to demonstrate local-first operation?

These questions should be resolved before finalising detailed screen designs and implementation tasks.

---

**Product journey principle**

The application should guide users from incomplete knowledge to structured understanding, from identified weaknesses to approved improvements, and from approved improvements to practical implementation.

The user should not need to understand the entire technical architecture before they can begin using the platform.

## Relationship to the other control documents

- **DOC-01\:** Establishes the project purpose and boundaries.
- **DOC-02\:** Defines who uses the product.
- **DOC-03\:** Defines which journey capabilities fit into the MVP.
- **DOC-04\:** Defines how users move through those capabilities.
- **DP-06\:** Defines the technical architecture required to support them.

**Status\:** Proposed, pending review. This document has been drafted in the conversation; no GitHub issue or repository file has been modified.



---
Powered by [ChatGPT Exporter](https://www.chatgptexporter.com)