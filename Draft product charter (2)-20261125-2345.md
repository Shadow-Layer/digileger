# Draft product charter (2)

**User:** Anonymous  
**Created:** 11/20/2026 22:22:15  
**Updated:** 11/25/2026 22:57:19  
**Exported:** 11/25/2026 23:45:05  
**Link:** [https://chatgpt.com/g/g-p-6af69f1fdfa481918a272db43c4009b2-hachathon-1/c/6b00abf6-4128-83ea-828d-24b9ca3293b8](https://chatgpt.com/g/g-p-6af69f1fdfa481918a272db43c4009b2-hachathon-1/c/6b00abf6-4128-83ea-828d-24b9ca3293b8)  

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

## Prompt:
20/11/2026, 22:22:15

Firebase AI Logic verification

## Response:
20/11/2026, 22:22:19 · gpt-6

> **Searched 1 website**
>
> 
>
> Worked for 8s

Firebase AI Logic verification should establish what the platform can actually support on Android, what requires cloud connectivity, and what the application must implement itself.

The key distinction is that **Firebase AI Logic provides access to AI models; it does not provide the business assessment engine, evidence management, recommendation governance, offline data layer or approval workflow.** Those remain application responsibilities.

The verification should test the exact Android SDK, model availability, execution modes, connectivity behaviour, supported inputs and failure handling before those capabilities are treated as architecture commitments.

The official documentation confirms that Android hybrid inference is available, but it is **Experimental**, and its on-device component uses the ML Kit Prompt API, which is in Beta. It is not safe to assume that every Android device supports Gemini Nano or that the local model can perform the same tasks as the cloud model.

Three findings materially affect the architecture\:

- On-device inference currently supports single-turn text generation, text-plus-one-image input, and structured output-not multi-turn chat.
- `ONLY_ON_DEVICE` fails when local inference is unavailable or unsupported. `PREFER_ON_DEVICE` can fall back to cloud, so it cannot prove an operation ran offline.
- Hybrid mode has additional limitations, including no Gemini Live API and no managed server prompt templates. \[[Build hybrid experiences in Android apps with on-device and cloud-hosted models  \|  Firebase AI Logic](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started?utm_source=chatgpt.com); [Build hybrid experiences in Android apps with on-device and cloud-hosted models  \|  Firebase AI Logic](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started?utm_source=chatgpt.com); [Configuration options for hybrid experiences in Android apps  \|  Firebase AI Logic](https://firebase.google.com/docs/ai-logic/hybrid/android/configuration-options?hl=en&utm_source=chatgpt.com)\]

# DP-07 - Verify Firebase AI Logic Capabilities and Limitations

**document: **

# DP-07 - Firebase AI Logic Verification

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Technical Verification  
**Priority:** Critical  
**Status:** Proposed - documentation reviewed; implementation verification pending  
**Date:** 20 November 2026

## 1. Objective

Verify whether Firebase AI Logic provides the capabilities required to implement the application's hybrid AI architecture.

The verification must establish:

- Whether cloud-based Gemini inference works through Firebase AI Logic.
- Whether on-device inference works through the Android SDK.
- Which devices support on-device inference.
- Which model capabilities are available locally and in the cloud.
- How inference modes behave under different connectivity conditions.
- What security, configuration and billing requirements apply.
- Which limitations require alternative application-level implementations.

The outcome will determine which AI capabilities can be included in the MVP architecture without relying on unverified assumptions.

## 2. Verification scope

### Included

1. Firebase AI Logic Android SDK.
2. Cloud-hosted Gemini inference.
3. On-device inference through the ML Kit Prompt API.
4. Hybrid inference modes.
5. Model and device compatibility.
6. Structured output.
7. Streaming responses.
8. Error handling and offline behaviour.
9. Firebase App Check and API security.
10. Usage limits, quotas and billing considerations.

### Excluded

- Training custom foundation models.
- Building a custom inference runtime.
- Federated learning.
- Splitting model inference across devices and cloud infrastructure.
- Autonomous infrastructure modification.
- Building an independent AI orchestration backend.

## 3. Preliminary findings from official documentation

### 3.1 Cloud inference

**Finding: Supported.**

Firebase AI Logic provides Android client SDKs that allow applications to access supported Gemini models through Firebase.

Supported functionality includes:
- Text generation.
- Structured output, including JSON.
- Multimodal input, depending on the selected model.
- Multi-turn conversations.
- Streaming responses.
- Function calling, where supported by the selected model.

The cloud model must be explicitly selected when configuring hybrid inference.

**Architecture implication:** Cloud Gemini can support complex assessment, recommendation, architecture proposal and documentation-generation tasks.

### 3.2 On-device inference

**Finding: Supported, with significant restrictions.**

Firebase AI Logic's Android hybrid implementation uses the ML Kit Prompt API.

Current documented requirements:
- Firebase AI Logic Android SDK version 17.10.0 or later.
- Firebase BoM version 34.10.0 or later.
- `firebase-ai-ondevice` dependency for on-device functionality.
- Android minimum API level 26 for the on-device library.
- A compatible physical device and supported on-device model.

The standard `firebase-ai` library has a lower minimum Android API requirement of 24.

On-device inference currently supports:
- Single-turn text generation.
- Text input.
- Text combined with one Bitmap image.
- Structured output, including JSON and enums.
- Streaming or non-streaming text output.

It does not currently provide the same capabilities as cloud inference. In particular, on-device inference does not support multi-turn chat.

**Architecture implication:** Local AI should initially be treated as a constrained assistance capability rather than a full replacement for cloud Gemini.

Suitable initial tasks include:
- Explaining locally stored ledger records.
- Summarising approved procedures.
- Answering bounded questions using retrieved local context.
- Explaining assessment findings.
- Helping staff understand previously approved information.

These tasks must be implemented as individual requests with the relevant context supplied to the model.

### 3.3 Hybrid inference modes

Firebase AI Logic documents four inference modes.

| Mode | Behaviour | Intended use |
|---|---|---|
| `ONLY_ON_DEVICE` | Uses local inference only; fails if unavailable or unsupported | Proving local execution |
| `ONLY_IN_CLOUD` | Uses cloud inference only; fails if unavailable | Cloud-dependent analysis |
| `PREFER_ON_DEVICE` | Attempts local inference, then falls back to cloud | General hybrid experience |
| `PREFER_IN_CLOUD` | Attempts cloud inference and falls back to local when offline | Cloud-first experience with local fallback |

The application must not treat a preferred mode as proof of where inference occurred.

The SDK exposes `inferenceSource` for responses using preferred modes. This can identify whether a request used `ON_DEVICE` or `IN_CLOUD`.

**Architecture decision proposed:**

- Use `ONLY_ON_DEVICE` when testing or explicitly requiring local inference.
- Use `ONLY_IN_CLOUD` for cloud-dependent tasks.
- Use preferred modes only where fallback is an intentional product behaviour.
- Record the actual inference source for hybrid requests.

### 3.4 Experimental status and stability

**Finding: Material risk.**

Firebase's documentation identifies Android hybrid inference as Experimental. The underlying ML Kit Prompt API is Beta.

The documentation states that the feature is not covered by an SLA or deprecation policy and may change in backwards-incompatible ways.

**Architecture implication:**

- Do not make the entire application dependent on on-device inference.
- Isolate AI execution behind an application-level interface.
- Keep local data retrieval and operational workflows functional without AI.
- Treat model and SDK compatibility as a continuing verification requirement.

### 3.5 Unsupported hybrid and on-device features

The current documentation identifies the following limitations:

**Hybrid implementations:**
- Gemini Live API bidirectional real-time streaming is unsupported.
- Managed server prompt templates are unsupported.
- Token counting should not be relied upon because counts differ between local and cloud models.

**On-device inference:**
- Multi-turn chat is unsupported.
- Some cloud capabilities are unavailable locally.
- Unsupported requests may fall back to cloud in preferred modes.

**Architecture implication:** The application must explicitly assign tasks to execution paths based on their required capabilities. It must not assume that a cloud feature is automatically available on-device.

### 3.6 Security

Firebase AI Logic is designed to support direct model requests from mobile and web clients.

However, direct client access still requires security controls.

Current documented requirements and recommendations include:

- Firebase App Check enforcement.
- Appropriate Android App Check attestation.
- Firebase Authentication where user identity is required.
- API key restrictions.
- Request and usage monitoring.
- Quota and billing controls.
- Protection against unauthorised access and abuse.

Firebase automatically enforced App Check for Firebase AI Logic on 2 November 2026.

**Architecture implication:** App Check must be configured and tested before AI requests can be considered operational. Authentication and workspace authorisation remain separate application responsibilities.

App Check does not replace business workspace access controls or Firestore security rules.

## 4. Verification matrix

The following tests must be completed in an Android test application.

| ID | Verification | Test method | Expected result |
|---|---|---|---|
| FV-01 | Cloud text generation | Send a basic text prompt | Valid cloud response |
| FV-02 | Cloud structured output | Request JSON using a defined schema | Valid structured response |
| FV-03 | Cloud streaming | Request streamed text output | Incremental response received |
| FV-04 | Local model availability | Run on a compatible physical device | Local model availability established |
| FV-05 | Local text generation | Use `ONLY_ON_DEVICE` | Successful local response |
| FV-06 | Local structured output | Request schema-constrained JSON | Valid local structured response |
| FV-07 | Local image input | Submit text and one Bitmap image | Local response generated |
| FV-08 | Unsupported local capability | Attempt a multi-turn chat using `ONLY_ON_DEVICE` | Unsupported operation handled explicitly |
| FV-09 | Strict local execution | Disable connectivity and use `ONLY_ON_DEVICE` | Local response succeeds without cloud fallback, or explicit failure |
| FV-10 | Strict cloud execution | Disable connectivity and use `ONLY_IN_CLOUD` | Request fails without local fallback |
| FV-11 | Preferred local execution | Test with a supported device and connectivity | Actual inference source recorded |
| FV-12 | Local fallback | Test `PREFER_IN_CLOUD` without connectivity | Local inference attempted where available |
| FV-13 | Unsupported device | Test on a device without local model support | Capability unavailable is reported clearly |
| FV-14 | App Check | Test debug and registered production attestation | Valid requests accepted; invalid attestation rejected |
| FV-15 | Authentication | Test authenticated and unauthenticated application states | Access follows application security policy |
| FV-16 | Error handling | Simulate unavailable model, quota and network failures | Errors surfaced without losing user input |
| FV-17 | Model compatibility | Test the selected cloud model and supported local category | Required operations work |
| FV-18 | Device performance | Record response time, memory and device behaviour | Performance documented for tested devices |

Each test must have:
- Test environment.
- Device and Android version, where applicable.
- SDK and dependency versions.
- Model identifier or local model category.
- Connectivity state.
- Execution mode.
- Expected result.
- Actual result.
- Evidence.
- Pass, fail or blocked status.

## 5. Proposed application architecture

Firebase AI Logic should be accessed through an application-level AI service abstraction.

Conceptually:

`Application Feature → AI Service → Execution Policy → Firebase AI Logic → Selected Model`

The application should define separate execution requirements for each operation.

| Application operation | Proposed execution path |
|---|---|
| Complex business assessment | Cloud |
| Cross-service dependency analysis | Cloud |
| Complex recommendations | Cloud |
| Architecture proposal generation | Cloud |
| Implementation document generation | Cloud |
| Explanation of local ledger records | On-device, subject to verification |
| Summary of approved local procedures | On-device, subject to verification |
| Offline question answering over retrieved local records | On-device, subject to verification |
| Basic ledger retrieval | Local database, no AI required |

The AI service must return or record:
- Response content.
- Execution source.
- Model identifier where available.
- Execution status.
- Relevant error information.
- Request context reference.
- Validation result.

The application must retain control over:
- Context retrieval.
- Workspace authorisation.
- Evidence association.
- Response validation.
- Recommendation approval.
- Data persistence.
- Audit history.

Firebase AI Logic is not the application's assessment engine or source of truth.

## 6. Device compatibility verification

On-device AI must not be treated as universally available across Android devices.

A physical-device compatibility test is mandatory.

The test should establish:

1. Whether the device supports the required ML Kit Prompt API.
2. Whether the required on-device model is available.
3. Whether model preparation or download is required.
4. Whether local inference works without internet connectivity after preparation.
5. Whether structured output works reliably.
6. Whether the device can perform the intended tasks within acceptable latency and memory limits.

A successful test on one device does not establish compatibility across all Android devices.

The MVP must identify its tested device configuration and document unsupported devices.

## 7. Technical risks

| Risk ID | Description | Mitigation |
|---|---|---|
| FV-R01 | Hybrid inference is Experimental | Isolate the integration behind an AI service interface |
| FV-R02 | On-device support is device-dependent | Test on physical devices and provide a non-AI fallback |
| FV-R03 | Local inference has fewer capabilities | Restrict local tasks to supported operations |
| FV-R04 | Preferred execution modes can silently change execution location | Record and inspect inference source |
| FV-R05 | Model or SDK changes break compatibility | Pin tested dependency versions and revalidate upgrades |
| FV-R06 | App Check configuration prevents requests | Test debug and production attestation |
| FV-R07 | Cloud requests fail due to connectivity, quota or availability | Preserve local data and provide explicit failure handling |
| FV-R08 | AI output contains unsupported claims | Validate outputs against retrieved records and evidence |

## 8. Verification deliverables

The task is expected to produce:

1. Firebase AI Logic capability report.
2. Android SDK and dependency compatibility record.
3. Cloud inference test results.
4. On-device inference test results.
5. Physical-device compatibility record.
6. Inference-mode behaviour report.
7. Security and App Check verification.
8. Known limitations register.
9. Updated AI execution responsibility matrix.
10. Technical recommendation for the MVP architecture.

## 9. Acceptance criteria

DP-07 can be marked Done only when:

- Cloud inference has been tested successfully.
- Structured output has been tested.
- On-device inference has been tested on at least one compatible physical Android device.
- The tested device and Android version are recorded.
- Strict local and strict cloud execution modes have been verified.
- Actual inference source can be established.
- Unsupported local capabilities are documented.
- App Check requirements are understood and tested.
- Error handling is demonstrated.
- SDK and model versions are recorded.
- Evidence is attached.
- Architecture implications and unresolved limitations are documented.

Documentation review alone does not satisfy implementation verification.

## 10. Preliminary technical conclusion

Firebase AI Logic is a viable candidate for the application's cloud AI layer.

Its Android hybrid inference capability is also a viable candidate for constrained on-device assistance, but its Experimental status, Beta dependency and device restrictions make it unsuitable as a guaranteed universal capability.

The proposed architecture should therefore:

- Use Firebase AI Logic for cloud Gemini access.
- Use the on-device integration only on verified compatible devices.
- Keep local data retrieval independent of AI availability.
- Use strict execution modes for demonstrable local and cloud operations.
- Validate and record all AI outputs.
- Avoid making the product's essential workflows dependent on hybrid inference.

**Final architecture approval remains conditional on implementation testing and evidence.**

---

## Official documentation

1. [Firebase AI Logic - Android hybrid inference](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started)
2. [Firebase AI Logic - Hybrid configuration options](https://firebase.google.com/docs/ai-logic/hybrid/android/configuration-options)
3. [Firebase AI Logic - Supported models](https://firebase.google.com/docs/ai-logic/models)
4. [Firebase AI Logic - Security checklist](https://firebase.google.com/docs/ai-logic/security-checklist)
5. [ML Kit - Prompt API](https://developers.google.com/ml-kit/genai/prompt)

**Document owner:** Project Owner  
**Approval status:** Pending  
**Implementation verification:** Pending

## What is established versus what remains unverified

| Area | Current status |
|--------|--------|
| Firebase AI Logic cloud capability | Confirmed in official documentation |
| Android hybrid inference API | Confirmed; Experimental |
| On-device capability restrictions | Confirmed in official documentation |
| Inference modes | Confirmed in official documentation |
| Physical-device compatibility | Not yet tested |
| Local inference on the project's target device | Not yet tested |
| Actual app integration | Not yet tested |
| Production App Check configuration | Not yet tested |

**Important architecture consequence\:** Do not make Gemini Nano a mandatory product dependency. The platform must remain useful when local AI is unavailable, including on devices that cannot run the on-device model.

The next concrete step is to build a small Android verification application and execute FV-01 through FV-18 before committing to the AI integration design.

## Prompt:
25/11/2026, 22:41:05

## DP-08 — Verify on-device AI availability and constraints

Item status

**IssueDraft**

**Shadow-Layer** opened last week

### Description

**Shadow-Layer**

last week (edited)

## Objective

Verify on-device AI availability and constraints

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
25/11/2026, 22:41:09 · gpt-6

> **Searched 3 websites**
>
> 
>
> Worked for 4s

DP-08 should be kept distinct from DP-07.

- **DP-07** verifies Firebase AI Logic as the application’s AI integration: cloud inference, hybrid API behaviour, security and SDK constraints.
- **DP-08** verifies whether the intended Android devices can actually run on-device AI, under what conditions, and what the product must do when they cannot.

The critical question is not simply whether Gemini Nano exists. It is whether the MVP can reliably provide its intended local assistance on a defined, testable device configuration-without making unsupported claims about offline capability.

**document: **

# DP-08 - Verify On-Device AI Availability and Constraints

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Architecture  
**Priority:** Critical  
**Status:** Proposed - verification required  
**Initial status:** Backlog candidate; actual progress must be checked  
**Date:** 25 November 2026

---

## 1. Objective

Verify the availability, compatibility, operational constraints and practical suitability of on-device AI for the Android MVP.

The purpose is to establish whether the intended application can reliably use Gemini Nano on supported Android devices, and to define how it behaves when local inference is unavailable.

This task focuses on the device and runtime capability-not the broader Firebase AI Logic integration covered by DP-07.

## 2. Scope

### Included

- Gemini Nano availability on Android.
- Android device and OS compatibility.
- AICore availability and readiness.
- ML Kit Prompt API compatibility.
- Model availability, download and preparation.
- Local inference without network connectivity after model preparation.
- Supported input and output types.
- Context and output limits.
- Runtime quotas and performance constraints.
- Foreground-only execution.
- Local inference failure handling.
- Privacy and data-handling implications.
- MVP suitability.

### Excluded

- Cloud Gemini integration testing.
- Full Firebase AI Logic security verification.
- Custom model training.
- Custom inference runtimes.
- Autonomous infrastructure actions.
- Broad device certification beyond the defined test matrix.

## 3. Preliminary documentation findings

The following findings are based on current official Android, ML Kit and Firebase documentation. They are not evidence that the project's implementation has been tested.

### 3.1 Runtime and device dependency

Gemini Nano is accessed through Android's AICore system service.

The ML Kit Prompt API does not make Gemini Nano available on every Android device. Availability depends on supported hardware, software configuration, model version and AICore readiness.

The application must check runtime availability rather than infer it from:
- Android version alone.
- Device brand alone.
- A successful build.
- A model name in documentation.

Official references:

- [Gemini Nano on Android](https://developer.android.com/ai/gemini-nano)
- [ML Kit Prompt API - device support](https://developers.google.com/ml-kit/genai/)

### 3.2 Availability states

The application must distinguish at least the following conditions:

| State | Meaning | Required application behaviour |
|---|---|---|
| Available | Model is ready for inference | Permit local AI operation |
| Downloadable | Model can be downloaded but is not ready | Offer or schedule preparation |
| Downloading | Model preparation is underway | Show progress and prevent premature use |
| Unavailable | Device or configuration does not support the feature | Disable local AI and explain limitation |
| Error | Runtime or service operation failed | Preserve user input and provide recovery guidance |

The application must not present a model as available merely because the device is technically compatible.

### 3.3 Model preparation

A supported device may still require model download or runtime preparation.

Preparation can depend on network access and AICore configuration. Newly configured or reset devices may not be immediately ready.

**Requirement:** The application must provide a preparation and readiness flow before relying on local inference.

Model preparation must not block access to the local ledger or approved documents.

### 3.4 Offline execution

Gemini Nano can perform inference locally after the model is available.

However, the application must distinguish:

- Initial model preparation.
- Runtime availability checks.
- Actual local inference.
- Cloud fallback.

For DP-08, the central test is:

**After the model is prepared, can the application complete a defined task with network connectivity disabled, while proving that no cloud inference occurred?**

A successful response alone is insufficient evidence. The execution path must be verified.

### 3.5 Supported tasks and constraints

The current ML Kit Prompt API documentation describes direct model access for text and multimodal input, including structured output.

The underlying direct model API supports client-managed conversation context. However, Firebase AI Logic's hybrid abstraction documents additional restrictions. DP-08 must test the exact integration selected for the MVP rather than assume capabilities transfer between APIs.

Relevant constraints include:

- Device-specific model availability.
- Context-window limits.
- Output-length limitations.
- Language and model-version variation.
- AICore inference quotas.
- Foreground application restrictions.
- Runtime errors and model preparation failures.

The current Firebase hybrid documentation recommends avoiding on-device tasks requiring long outputs and documents a 4,000-token request limit for its on-device path.

Official references:

- [ML Kit Prompt API](https://developers.google.com/ml-kit/genai/prompt/android)
- [Firebase AI Logic hybrid inference](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started)

## 4. MVP use-case suitability

On-device AI should be evaluated against specific product tasks rather than a general claim that the application is AI-powered offline.

| Candidate task | Suitability to verify |
|---|---|
| Explain a locally stored service record | High |
| Summarise an approved procedure | High |
| Explain a previously reviewed assessment finding | High |
| Extract structured observations from short text | High |
| Answer a bounded question using retrieved local records | Medium; context and quality testing required |
| Analyse many interdependent business services | Low for initial local scope |
| Generate a complete target architecture | Not an MVP local requirement |
| Produce lengthy implementation documentation | Not an MVP local requirement |
| Perform complex incident analysis across a large workspace | Cloud task or manual fallback |

The local model should not be expected to independently inspect the entire business environment.

The application must retrieve relevant records, construct bounded context and validate the response.

## 5. Verification plan

### Test environment

Record the following before testing:

- Physical device manufacturer and model.
- RAM configuration, if available.
- Android version and build.
- AICore version and readiness.
- ML Kit Prompt API version.
- Firebase AI Logic SDK version, if using the hybrid integration.
- Model name or version, where exposed.
- Network state.
- Application build identifier.

Emulators may be used for general application development, but they do not establish real Gemini Nano device availability.

### Verification matrix

| ID | Test | Expected result |
|---|---|---|
| DV-01 | Check local model status on target device | Availability state is correctly identified |
| DV-02 | Test a supported physical device | Local inference is available or a documented blocker is identified |
| DV-03 | Test an unsupported or non-compatible device | Local AI is disabled gracefully |
| DV-04 | Test model preparation | Download/readiness process is observable |
| DV-05 | Complete first local inference | Valid response is returned |
| DV-06 | Disable network after model preparation | Local inference succeeds without cloud access |
| DV-07 | Verify execution source | Request is confirmed as on-device |
| DV-08 | Submit a short ledger explanation task | Response is relevant and grounded in supplied records |
| DV-09 | Submit structured output | Output conforms to the requested schema or failure is handled |
| DV-10 | Test context near the supported limit | Application handles limit or truncation safely |
| DV-11 | Test long requested output | Application prevents or handles unsuitable output length |
| DV-12 | Test repeated requests | Quota or busy errors are handled without data loss |
| DV-13 | Background the application during inference | Foreground restriction is handled correctly |
| DV-14 | Test AICore unavailable or uninitialised | Clear recovery path is provided |
| DV-15 | Test model download failure | User can retry; local records remain accessible |
| DV-16 | Test local AI unavailable | Core ledger and document retrieval remain functional |
| DV-17 | Compare repeated outputs across model versions | Quality differences are recorded |
| DV-18 | Measure response time and resource use | Results are recorded against MVP usability expectations |

## 6. Required fallback behaviour

When on-device AI is unavailable, the application must:

1. Continue to provide local database access.
2. Continue to display approved preparedness documents.
3. Continue to allow incident observations to be recorded locally.
4. Explain that local AI is unavailable.
5. Offer cloud inference only when connectivity, permissions and execution policy allow it.
6. Never silently claim that a cloud response was generated locally.
7. Preserve user input when inference fails.

Offline operational usefulness must not depend on Gemini Nano being available.

## 7. Data and privacy considerations

Local inference can reduce the need to transmit sensitive business information to a cloud model.

However, the application must still:
- Retrieve only the records needed for the task.
- Respect workspace and role permissions.
- Avoid passing credentials or secrets into model context.
- Keep AI-generated content distinguishable from verified records.
- Avoid treating model output as an authoritative data update.
- Require review before consequential changes.

Local inference does not eliminate the need for application-level access control.

## 8. Deliverables

DP-08 must produce:

1. On-device AI capability report.
2. Target-device compatibility record.
3. Model readiness and preparation results.
4. Offline inference test evidence.
5. Execution-source verification.
6. Supported task and limitation matrix.
7. Performance observations.
8. Failure and fallback behaviour record.
9. Updated local AI responsibility boundaries.
10. Recommendation on whether on-device AI remains in the MVP.

## 9. Acceptance criteria

DP-08 may be marked Done only when:

- The target physical device has been identified.
- Local model availability has been checked.
- At least one supported physical device has been tested, or a documented blocker has been recorded.
- Model preparation behaviour has been verified.
- A defined local task has completed successfully.
- Offline execution has been demonstrated after model preparation.
- The execution source has been verified.
- Device, OS, SDK and model details have been recorded.
- Relevant constraints and failure states are documented.
- Fallback behaviour has been tested.
- Evidence is attached.
- The result has been reviewed against the approved MVP scope.

A documentation-only review does not satisfy implementation verification.

## 10. Preliminary conclusion

On-device AI is a conditional capability, not a universal Android feature.

The MVP should support local AI only when the device and runtime report that it is available. The product must remain operational without it.

The recommended architecture is therefore:

- Local database and approved documents as the offline foundation.
- On-device AI as optional local assistance.
- Cloud AI for tasks exceeding local capability.
- Explicit execution policies and source verification.
- No dependency on local model availability for essential business workflows.

**Final decision:** Pending physical-device testing and evidence.

## 11. Dependencies

- DP-06 - Application Architecture.
- DP-07 - Firebase AI Logic Verification.
- Android development environment.
- Compatible physical Android device.
- AICore and ML Kit Prompt API availability.
- Defined MVP local AI use cases.

## 12. Evidence register

Evidence to attach:

- Test application or implementation commit.
- Device and runtime details.
- Availability-state screenshots or logs.
- Offline inference result.
- Execution-source evidence.
- Test results.
- Known limitations and unresolved questions.

No test result should be recorded as Passed until it has been observed and supported by evidence.

## Current official-source references

- [developer.android.com](https://developer.android.com/ai/gemini-nano?utm_source=chatgpt.com) \[[Gemini Nano  \|  AI  \|  Android Developers](https://developer.android.com/ai/gemini-nano?utm_source=chatgpt.com)\]
- [developers.google.com](https://developers.google.com/ml-kit/genai/prompt/android/get-started?utm_source=chatgpt.com) \[[Get started with direct model access  \|  ML Kit  \|  Google for Developers](https://developers.google.com/ml-kit/genai/prompt/android/get-started?utm_source=chatgpt.com)\]
- [developers.google.com](https://developers.google.com/ml-kit/genai/?utm_source=chatgpt.com) \[[Overview of the ML Kit GenAI APIs  \|  Google for Developers](https://developers.google.com/ml-kit/genai/?utm_source=chatgpt.com)\]
- [firebase.google.com](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started?utm_source=chatgpt.com) \[[Build hybrid experiences in Android apps with on-device and cloud-hosted models  \|  Firebase AI Logic](https://firebase.google.com/docs/ai-logic/hybrid/android/get-started?utm_source=chatgpt.com)\]

**Document status\:** Drafted for DP-08. Actual issue status, implementation progress and evidence remain to be checked; no repository or GitHub board changes have been made.

## Prompt:
25/11/2026, 22:43:56

# DP-09

## Response:
25/11/2026, 22:44:03 · gpt-6

# DP-09 - Define Cloud and On-Device AI Responsibility Boundaries

**document: **

# DP-09 - Define Cloud and On-Device AI Responsibility Boundaries

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Architecture  
**Priority:** Critical  
**Status:** Proposed - pending verification and approval  
**Initial status:** Backlog candidate; actual progress must be checked

## Objective

Define which application operations must execute on-device, which require cloud AI, and which must remain independent of AI.

Establish clear execution rules based on task complexity, connectivity, device capability, data availability, privacy requirements and the consequences of failure.

The result must prevent the application from assuming that local AI is universally available or that cloud inference is always accessible.

## Workstream

Architecture

## Dependencies

- DP-06 - Design Application Architecture
- DP-07 - Verify Firebase AI Logic Capabilities and Limitations
- DP-08 - Verify On-Device AI Availability and Constraints

Dependencies must be confirmed before moving this issue to In progress.

## Scope

### Included

- Define the responsibilities of cloud AI.
- Define the responsibilities of on-device AI.
- Identify operations that require no AI.
- Define execution-selection criteria.
- Define strict and preferred inference policies.
- Define behaviour when an execution path is unavailable.
- Define data-context and privacy boundaries.
- Define AI output validation requirements.
- Define execution-source recording.
- Establish rules for cloud fallback.

### Excluded

- Implementing the complete AI orchestration layer.
- Training or fine-tuning models.
- Building a custom inference runtime.
- Autonomous infrastructure modification.
- Expanding the MVP into a multi-agent system.

## Responsibility matrix

| Operation | Execution responsibility | Reason |
|---|---|---|
| Ledger retrieval | Local application/database | Must remain available without AI |
| Approved document retrieval | Local application/database | Essential offline capability |
| Incident observation recording | Local application/database | Must not depend on inference |
| Basic record validation | Application rules | Deterministic and auditable |
| Explain a local ledger record | On-device AI, when available | Bounded task using local context |
| Summarise an approved procedure | On-device AI, when available | Local assistance |
| Explain a reviewed assessment finding | On-device AI, when available | Bounded interpretation |
| Complex business assessment | Cloud AI | Requires broader reasoning and context |
| Cross-service dependency analysis | Cloud AI | More complex relationship analysis |
| Complex recommendations | Cloud AI | Requires broader business context |
| Architecture proposal generation | Cloud AI | Complex technical reasoning |
| Implementation documentation | Cloud AI | Longer, structured outputs |
| Post-incident analysis | Cloud AI when available | Broader reconciliation and analysis |

This matrix is a proposed MVP allocation. It must be reviewed against the verified capabilities of the selected SDK and model.

## Execution policy

The application must distinguish three execution policies:

### 1. Strict local execution

Use when an operation explicitly requires on-device inference.

- Execute only on-device.
- Do not silently fall back to cloud.
- Return a clear unavailable or failure state when local inference cannot run.
- Record the execution source.

### 2. Strict cloud execution

Use when an operation requires cloud inference.

- Execute only in the cloud.
- Do not silently fall back to local inference.
- Preserve user input when connectivity or service availability prevents execution.
- Record the execution source.

### 3. Preferred execution

Use only when fallback is an intentional product decision.

- Attempt the preferred execution path.
- Permit fallback only within the operation's defined policy.
- Record the actual execution source.
- Inform the application layer when the execution path changes.

A preferred execution mode must never be treated as proof that a request ran locally.

## Context and data boundaries

Before any AI request:

1. Identify the authorised business workspace.
2. Retrieve only records relevant to the task.
3. Apply user permissions.
4. Exclude credentials and unnecessary sensitive information.
5. Preserve record provenance.
6. Construct bounded context.
7. Identify whether the task is suitable for the selected model.
8. Validate the response before presenting or storing it.

The ledger remains the source of truth. AI output is advisory unless explicitly reviewed and approved.

## Failure and fallback rules

If local AI is unavailable:

- Local data retrieval must continue.
- Approved procedures must remain accessible.
- Incident observations must remain recordable.
- The application must explain that local inference is unavailable.
- Cloud inference may be offered only when permitted by the operation's policy.

If cloud AI is unavailable:

- Preserve user input.
- Explain the failure.
- Allow manual continuation where possible.
- Do not claim that cloud analysis was completed.

If both execution paths are unavailable:

- Essential non-AI workflows must remain usable.
- The application must not block access to stored business information.

## AI governance requirements

- AI must not invent services, assets or dependencies.
- AI must not convert unknown information into confirmed facts.
- AI must not automatically merge canonical records.
- AI must not modify approved records without the required review.
- AI must not claim that infrastructure has been implemented or tested.
- AI recommendations must identify supporting findings and evidence.
- Consequential recommendations require human approval.
- Execution source and relevant model information must be recorded where available.

## Deliverable

A reviewed Cloud and On-Device AI Responsibility Specification containing:

- Operation-to-execution mapping.
- Strict and preferred execution policies.
- Fallback rules.
- Context and privacy boundaries.
- AI output validation requirements.
- Execution-source recording requirements.
- Known limitations.
- Unresolved technical questions.

## Acceptance criteria

- Deliverable exists and remains within the approved MVP scope.
- Cloud, on-device and non-AI responsibilities are explicitly defined.
- Every core MVP AI operation has an assigned execution policy.
- Execution selection criteria are documented.
- Strict and preferred inference behaviour is distinguished.
- Cloud fallback rules are explicit.
- Essential offline operations do not depend on AI.
- Context retrieval and workspace authorisation boundaries are defined.
- AI output validation and human approval requirements are documented.
- Limitations and unresolved questions are recorded.
- Relevant review and validation are complete.
- Evidence is attached before marking Done.

## Evidence

Attach one or more of:

- Responsibility specification.
- Architecture decision record.
- Execution-policy matrix.
- Test results demonstrating strict and preferred execution.
- Evidence of actual inference-source recording.
- Review or approval record.

## Initial status

Backlog candidate. Actual progress must be checked; do not infer that this work is unstarted.

## Definition of Done

DP-09 is complete when the responsibility specification has been reviewed against DP-07 and DP-08, the execution policies are unambiguous, the MVP operations are mapped, and evidence supports the final decisions.

**Dependency note\:** DP-09 should not be finalised solely from documentation. DP-07 and DP-08 provide the verified capability constraints that determine which responsibilities can realistically be assigned to each execution path.

## Prompt:
25/11/2026, 22:54:45

# DP-10,DP-11,DP-12

####

## Response:
25/11/2026, 22:54:48 · gpt-6

The three architecture and foundation issues are drafted below. They follow the established DP issue format and remain separate deliverables so each can be reviewed and tracked independently.

## DP-10 - Design Local-First Data and Synchronisation

**document: **

# DP-10 - Design Local-First Data and Synchronisation

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Architecture  
**Priority:** Critical  
**Status:** Proposed - pending review  
**Initial status:** Backlog candidate; actual progress must be checked

## Objective

Design the local-first data architecture and synchronisation mechanism that allows users to access and maintain business digital-environment information despite intermittent or unavailable connectivity.

The design must establish local persistence as the operational foundation while supporting controlled synchronisation with the cloud.

## Dependencies

- DP-06 - Design Application Architecture
- DP-11 - Define Authentication, Authorisation and Data Protection

Confirm dependencies before moving to In progress.

## Scope

### Included
- Local database and persistence strategy.
- Local source-of-truth definition.
- Cloud synchronisation model.
- Offline read and write behaviour.
- Transactional outbox.
- Stable record identifiers.
- Synchronisation retries and acknowledgements.
- Conflict detection and resolution.
- Information freshness and last-sync indicators.
- Data integrity and recovery.
- Local and cloud data boundaries.

### Excluded
- Distributed database infrastructure.
- Real-time collaborative editing.
- Complex multi-region replication.
- Autonomous conflict resolution for consequential records.
- Full backup and disaster-recovery orchestration.

## Proposed architecture

- Room/SQLite provides the local operational data store.
- Firestore provides the cloud synchronisation and remote persistence layer.
- The application reads from local storage for normal workspace operations.
- Local changes are committed before synchronisation is attempted.
- WorkManager coordinates background synchronisation when conditions permit.
- A transactional outbox records changes awaiting synchronisation.

The exact implementation must be validated against the selected Firebase and Android SDK versions.

## Data ownership and consistency

The local database is the source of truth for the active device's operational state.

The cloud copy supports synchronisation and access across authorised devices; it must not be treated as a substitute for explicit local persistence.

The design must define:
- Record ownership.
- Workspace boundaries.
- Stable identifiers.
- Revision or version metadata.
- Creation and modification timestamps.
- Deletion representation.
- Synchronisation status.
- Conflict state.

## Synchronisation workflow

1. User creates or modifies a record.
2. Application validates the change.
3. Change is committed to the local database.
4. A synchronisation operation is recorded in the outbox.
5. Synchronisation worker checks connectivity and authentication.
6. Pending changes are submitted.
7. Server acknowledgement is received.
8. Local synchronisation state is updated.
9. Failed operations remain queued for retry.
10. Conflicts are preserved for review.

## Conflict handling

The system must not silently overwrite consequential business information.

When conflicting updates are detected:
- Preserve both versions or the information necessary to reconstruct them.
- Identify the affected record.
- Record the conflicting revisions.
- Present the conflict for resolution where necessary.
- Record the resolution and responsible user.

Automatic resolution may be used only for explicitly defined, low-risk cases.

## Offline requirements

Users must be able to:
- View locally available ledger records.
- Access approved preparedness documents.
- Record incident observations.
- Make permitted local updates.
- View pending synchronisation state.

The application must communicate when information is stale or unavailable locally.

## Acceptance criteria

- Local persistence architecture is documented.
- Local source-of-truth responsibilities are defined.
- Cloud synchronisation boundaries are documented.
- Stable identifiers and revision handling are specified.
- Transactional outbox behaviour is defined.
- Retry and acknowledgement behaviour is documented.
- Conflict handling preserves information.
- Offline read and write requirements are defined.
- Freshness and synchronisation indicators are specified.
- Data integrity and recovery requirements are documented.
- Relevant review and validation are complete.
- Evidence is attached before marking Done.

## Deliverable

A Local-First Data and Synchronisation Specification containing the data flow, persistence model, synchronisation lifecycle, conflict policy, offline requirements and unresolved technical questions.

## Evidence

Attach:
- Architecture document or diagram.
- Data-flow specification.
- Synchronisation state model.
- Test results, if implemented.
- Review or approval record.

## Initial status

Backlog candidate. Actual progress must be checked; do not infer that this work is unstarted.

## Definition of Done

DP-10 is complete when the local-first architecture and synchronisation behaviour have been reviewed, the failure and conflict cases are defined, and the design remains within the approved MVP scope.

## DP-11 - Define Authentication, Authorisation and Data Protection

**document: **

# DP-11 - Define Authentication, Authorisation and Data Protection

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Architecture  
**Priority:** Critical  
**Status:** Proposed - pending review  
**Initial status:** Backlog candidate; actual progress must be checked

## Objective

Define how users authenticate, how access to business workspaces and records is authorised, and how sensitive business information is protected.

The design must support business owners, internal personnel and authorised external providers without compromising workspace isolation or customer ownership.

## Dependencies

- DP-06 - Design Application Architecture
- DP-10 - Design Local-First Data and Synchronisation

Confirm dependencies before moving to In progress.

## Scope

### Included
- Authentication strategy.
- User identity and account lifecycle.
- Workspace membership.
- Role and permission model.
- External provider authorisation.
- Workspace isolation.
- Firestore security rules.
- Firebase App Check.
- Local data protection.
- Sensitive information handling.
- Session and access revocation.
- Audit requirements.

### Excluded
- Enterprise identity federation.
- Complex organisation-wide identity governance.
- Custom authentication infrastructure.
- Storing credentials or secrets in the digital services ledger.
- Autonomous permission escalation.

## Authentication

The proposed MVP uses Firebase Authentication.

The design must specify:
- Supported sign-in methods.
- Account creation and recovery.
- Authentication state handling.
- Session persistence.
- Sign-out behaviour.
- Access behaviour when authentication expires.
- Whether previously authenticated users may access locally stored information offline, and under what conditions.

Authentication establishes user identity. It does not automatically grant access to every business workspace.

## Authorisation model

Proposed roles:

| Role | Intended authority |
|---|---|
| Owner | Manage workspace, memberships and consequential approvals |
| Manager | Manage business information and assessments within granted permissions |
| Internal IT | Maintain technical records and prepare implementation documents |
| Provider | Access explicitly authorised customer workspaces and perform permitted assessment tasks |
| Staff | Access approved operational information and record observations |

Permissions must be enforced by application logic and backend security rules, not merely by hiding interface elements.

## Workspace isolation

The system must:
- Associate records with a business workspace.
- Validate workspace membership before access.
- Prevent users from accessing unauthorised customer data.
- Restrict provider access to explicitly authorised workspaces.
- Support access revocation.
- Preserve customer ownership of workspace data.

Provider access must not automatically grant permission to approve recommendations, change ownership or access unrelated workspaces.

## Data protection

The design must define:
- Which data is stored locally.
- Which data is synchronised to the cloud.
- Which information may be sent to AI services.
- How sensitive information is excluded or minimised.
- How local and cloud data are protected.
- How access and material changes are audited.
- How data export and deletion are handled.

Credentials, passwords, private keys, authentication tokens and payment credentials must not be stored as ordinary ledger records.

## Firebase security controls

The design must evaluate and configure:
- Firebase Authentication.
- Firestore Security Rules.
- Firebase App Check.
- API key restrictions.
- Access controls for cloud AI requests.
- Appropriate logging and monitoring.

App Check is not a replacement for authentication or workspace authorisation.

## Offline authorisation

Offline access must be explicitly designed.

The application must determine:
- Which locally stored records remain accessible.
- Whether access depends on a previously authenticated session.
- How revoked permissions are handled when connectivity returns.
- Whether sensitive records require additional protection.
- How local changes are treated if the user's access is revoked before synchronisation.

Offline access must not create an uncontrolled bypass of workspace permissions.

## Acceptance criteria

- Authentication approach is documented.
- User roles and permissions are defined.
- Workspace isolation requirements are specified.
- Provider access and revocation are defined.
- Firestore security responsibilities are documented.
- App Check requirements are identified.
- Local and cloud data protection boundaries are documented.
- AI data-sharing rules are specified.
- Sensitive information exclusions are defined.
- Offline authorisation behaviour is documented.
- Audit requirements are defined.
- Relevant review and validation are complete.
- Evidence is attached before marking Done.

## Deliverable

An Authentication, Authorisation and Data Protection Specification containing the identity model, permission matrix, workspace isolation rules, security controls, offline access policy and unresolved questions.

## Evidence

Attach:
- Security architecture document.
- Role and permission matrix.
- Firestore rules or proposed rules.
- App Check configuration evidence.
- Security test results.
- Review or approval record.

## Initial status

Backlog candidate. Actual progress must be checked; do not infer that this work is unstarted.

## Definition of Done

DP-11 is complete when the authentication and authorisation model has been reviewed, workspace isolation and offline access rules are explicit, and the proposed controls remain appropriate for the MVP.

## DP-12 - Establish Development Environment and Repository

**document: **

# DP-12 - Establish Development Environment and Repository

**Project:** Digital Services Assessment & Preparedness Platform  
**Workstream:** Engineering Foundation  
**Priority:** Critical  
**Status:** Proposed - pending review  
**Initial status:** Backlog candidate; actual progress must be checked

## Objective

Establish a reproducible Android development environment and repository structure that supports reliable implementation, testing, collaboration and evidence-based delivery.

The repository must provide a clean foundation for the approved MVP without introducing unnecessary infrastructure or framework complexity.

## Dependencies

- DP-06 - Design Application Architecture
- DP-07 - Verify Firebase AI Logic Capabilities and Limitations
- DP-08 - Verify On-Device AI Availability and Constraints
- DP-11 - Define Authentication, Authorisation and Data Protection

Some repository setup may proceed before all architecture verification is complete, but unresolved decisions must be recorded rather than silently embedded in the implementation.

## Scope

### Included
- Android project creation.
- Kotlin and Jetpack Compose configuration.
- Gradle and dependency management.
- Firebase project integration.
- Local development configuration.
- Repository structure.
- Version control conventions.
- Build and test commands.
- Automated validation.
- Environment documentation.
- Secret and configuration handling.
- Development and test device requirements.

### Excluded
- Production deployment automation.
- Complex CI/CD infrastructure.
- Microservices.
- Docker-based Android development.
- Unnecessary backend services.
- Premature framework abstraction.
- Features outside the approved MVP.

## Proposed technology baseline

Subject to verification and approval:

- Kotlin.
- Android native application.
- Jetpack Compose.
- Android ViewModel and StateFlow.
- Coroutines and Flow.
- Room/SQLite.
- Firebase Authentication.
- Cloud Firestore.
- Firebase App Check.
- Firebase AI Logic.
- WorkManager.

Dependency versions must be pinned or managed through a consistent version catalogue or equivalent mechanism.

## Repository structure

The repository should organise code by responsibility and domain.

Proposed structure:

- `app/` - Android application entry point and composition.
- `core/` - shared infrastructure and common utilities.
- `data/` - local persistence, remote data access and repositories.
- `domain/` - business entities and application rules.
- `feature/` - user-facing application capabilities.
- `ai/` - AI execution policies, adapters and response validation.
- `docs/` - architecture, decisions, setup and technical documentation.
- `tests/` - applicable test support and integration assets.

The exact package structure may be refined during implementation, provided the separation of responsibilities remains clear.

## Development environment

The setup documentation must specify:
- Required JDK version.
- Android Studio or supported IDE version.
- Android SDK and build tools.
- Gradle wrapper.
- Required Android API levels.
- Firebase project configuration.
- Emulator and physical-device requirements.
- Build and test commands.
- Known environment limitations.

The project must build from a clean checkout using documented instructions.

## Repository controls

The repository must include:
- README with project purpose and setup instructions.
- `.gitignore` appropriate for Android and local configuration.
- Dependency configuration.
- Architecture documentation.
- Decision and change records.
- Test instructions.
- Secret-handling guidance.

Sensitive configuration and credentials must not be committed.

## Quality and validation

The development workflow must define:
- Build validation.
- Unit testing.
- Relevant integration testing.
- Static analysis or linting.
- Formatting conventions, where adopted.
- Pull request or review expectations.
- Evidence required before work is marked Done.

A passing build does not establish that a feature is functionally complete.

## Acceptance criteria

- Repository exists and is accessible to authorised contributors.
- Android project builds successfully.
- Kotlin and Compose configuration is documented.
- Dependency versions are controlled.
- Firebase configuration approach is documented.
- Local development setup is reproducible.
- Repository structure is established.
- README and setup instructions exist.
- Secret and environment handling are defined.
- Build and test commands are documented.
- Initial validation checks are available.
- Relevant review and validation are complete.
- Evidence is attached before marking Done.

## Deliverable

A Development Environment and Repository Baseline containing the project structure, setup instructions, dependency configuration, Firebase integration approach, validation workflow and unresolved technical decisions.

## Evidence

Attach:
- Repository link.
- Initial project commit.
- Successful clean build output.
- Test or validation output.
- README and setup documentation.
- Review or approval record.

## Initial status

Backlog candidate. Actual progress must be checked; do not infer that this work is unstarted.

## Definition of Done

DP-12 is complete when an authorised developer can obtain the repository, follow the documented setup, build the application and execute the defined validation checks without relying on undocumented local configuration.

**Tracking note\:** These are proposed issue descriptions only. No issue statuses, dependencies, repository contents or implementation progress have been verified or changed.

## Prompt:
25/11/2026, 22:56:45

# DP-13 up tp DP-30

## Response:
25/11/2026, 22:56:49 · gpt-6

DP-13 through DP-30 cover the core product build: the digital services data model, ledger workflows, dependency mapping, preparedness records, assessment and AI-assisted planning.

I’m keeping each issue independently trackable, with explicit scope, dependencies, deliverables and observable acceptance criteria. These are draft issue descriptions-not claims that the work is complete or that the GitHub board has been updated.

**document: **

# DP-13 to DP-30 - Core Product Implementation Issues

**Project:** Digital Services Assessment & Preparedness Platform  
**Status:** Draft issue descriptions  
**Initial status:** Backlog candidate unless actual progress is verified  
**Priority:** Proposed; confirm against the current board  
**Evidence policy:** Attach observable evidence before marking any issue Done.

---

# DP-13 - Define Digital Services Data Model

**Workstream:** Architecture  
**Priority:** Critical

## Objective
Define the canonical data model for the business digital environment ledger.

## Dependencies
- DP-06 - Application Architecture
- DP-10 - Local-First Data and Synchronisation
- DP-11 - Authentication, Authorisation and Data Protection

## Scope
Define entities, attributes, relationships, identifiers, provenance, validation rules and lifecycle states for:

- Business workspaces.
- Services.
- Providers.
- Assets.
- Business processes.
- Dependencies.
- Responsibilities.
- Evidence.
- Preparedness records.

Prevent unnecessary duplication and preserve traceability.

## Deliverable
A reviewed data model specification, including entity definitions and relationship diagrams.

## Acceptance criteria
- Core entities and relationships are defined.
- Canonical record rules are documented.
- Stable identifiers are specified.
- Provenance and verification states are defined.
- Workspace ownership is represented.
- Validation and deletion behaviour are documented.
- The model supports the approved MVP.
- Evidence and review are attached.

---

# DP-14 - Implement Service Registration and Editing

**Workstream:** Core Ledger  
**Priority:** Critical

## Objective
Allow authorised users to register, view and update digital services within a business workspace.

## Dependencies
- DP-13 - Digital Services Data Model
- DP-12 - Development Environment and Repository

## Scope
- Service creation.
- Service details and categorisation.
- Service editing.
- Service status.
- Local persistence.
- Validation.
- Duplicate warnings.
- Change history.

## Deliverable
A functional service registration and editing workflow.

## Acceptance criteria
- Users can create a service record.
- Required fields are validated.
- Records persist locally.
- Existing records can be viewed and edited.
- Potential duplicates are flagged.
- Changes preserve provenance.
- Workspace permissions are enforced.
- Tests and evidence are attached.

---

# DP-15 - Implement Provider and Ownership Records

**Workstream:** Core Ledger  
**Priority:** Critical

## Objective
Represent service providers, ownership, responsibility and support arrangements.

## Dependencies
- DP-13 - Digital Services Data Model
- DP-14 - Service Registration and Editing

## Scope
- Provider records.
- Provider contact and service information.
- Service-to-provider relationships.
- Internal and external ownership.
- Responsibility assignments.
- Support and escalation information.
- Information verification status.

## Deliverable
A provider and ownership management workflow.

## Acceptance criteria
- Providers can be registered and edited.
- Services can reference canonical provider records.
- Ownership and responsibility are distinguishable.
- Missing responsibility is identifiable.
- Duplicate providers are flagged.
- Changes are persisted and traceable.
- Evidence and tests are attached.

---

# DP-16 - Implement Dependency Relationships

**Workstream:** Core Ledger  
**Priority:** Critical

## Objective
Allow users to represent dependencies between digital services, assets and business processes.

## Dependencies
- DP-13 - Digital Services Data Model
- DP-14 - Service Registration and Editing
- DP-15 - Provider and Ownership Records

## Scope
- Dependency creation and editing.
- Relationship types.
- Direction and dependency significance.
- Source and verification status.
- Dependency validation.
- Relationship display.

## Deliverable
A dependency management workflow.

## Acceptance criteria
- Users can link existing canonical records.
- Dependency relationships are validated.
- Duplicate relationships are prevented or flagged.
- Unverified relationships are distinguishable.
- Dependency changes are traceable.
- The interface communicates relationship meaning.
- Tests and evidence are attached.

---

# DP-17 - Implement Business Process Mapping

**Workstream:** Core Ledger  
**Priority:** Critical

## Objective
Represent important business processes and connect them to the digital services and infrastructure that support them.

## Dependencies
- DP-13 - Digital Services Data Model
- DP-14 - Service Registration and Editing
- DP-16 - Dependency Relationships

## Scope
- Business process registration.
- Process descriptions.
- Operational importance.
- Supporting service relationships.
- Process ownership.
- Process status and verification.

## Deliverable
A business process mapping workflow.

## Acceptance criteria
- Users can register and edit processes.
- Processes can reference existing services.
- Process ownership can be recorded.
- Unmapped processes can be identified.
- Relationships remain consistent.
- Records persist locally.
- Tests and evidence are attached.

---

# DP-18 - Implement Missing-Information Indicators

**Workstream:** Core Ledger  
**Priority:** Critical

## Objective
Identify incomplete, unknown, unverified or stale information in the digital services ledger.

## Dependencies
- DP-13 - Digital Services Data Model
- DP-14 - Service Registration and Editing
- DP-15 - Provider and Ownership Records
- DP-16 - Dependency Relationships
- DP-17 - Business Process Mapping

## Scope
- Required and recommended information fields.
- Unknown and unanswered states.
- Unverified information.
- Stale information.
- Missing ownership and dependency indicators.
- Discovery completion indicators.

## Deliverable
A missing-information and data-quality indicator system.

## Acceptance criteria
- Unknown information is not treated as confirmed failure.
- Missing, unverified and stale states are distinguishable.
- Indicators identify the affected record.
- Users can resolve or acknowledge missing information.
- Assessment workflows can consume these indicators.
- Tests and evidence are attached.

---

# DP-19 - Define Preparedness Plan Data Model

**Workstream:** Preparedness  
**Priority:** Critical

## Objective
Define the data model for preparedness plans and approved operational safety nets.

## Dependencies
- DP-13 - Digital Services Data Model
- DP-16 - Dependency Relationships
- DP-18 - Missing-Information Indicators

## Scope
Define:
- Preparedness plan.
- Plan objectives.
- Relevant services and processes.
- Identified risks or gaps.
- Proposed safeguards.
- Required resources.
- Responsibilities.
- Prerequisites.
- Approval state.
- Review and testing information.

## Deliverable
A preparedness plan data model specification.

## Acceptance criteria
- Plan entities and relationships are defined.
- Plans can reference canonical ledger records.
- Proposed and approved states are distinguishable.
- Responsibilities and prerequisites are represented.
- Plan history and review requirements are supported.
- The model remains within MVP scope.
- Evidence and review are attached.

---

# DP-20 - Implement Preparedness Plan Creation

**Workstream:** Preparedness  
**Priority:** Critical

## Objective
Allow authorised users to create and maintain preparedness plans based on business requirements and identified gaps.

## Dependencies
- DP-19 - Preparedness Plan Data Model
- DP-18 - Missing-Information Indicators

## Scope
- Plan creation.
- Plan description and objectives.
- Linked services and processes.
- Safeguards and procedures.
- Responsibilities.
- Prerequisites.
- Manual plan editing.
- Local persistence.

## Deliverable
A preparedness plan creation and editing workflow.

## Acceptance criteria
- Users can create and edit plans.
- Plans can reference existing ledger records.
- Required information is validated.
- Unknown requirements remain explicit.
- Plans persist locally.
- Plan status is visible.
- Tests and evidence are attached.

---

# DP-21 - Implement Preparedness Plan Approval Lifecycle

**Workstream:** Preparedness  
**Priority:** Critical

## Objective
Establish a controlled lifecycle for reviewing and approving preparedness plans.

## Dependencies
- DP-19 - Preparedness Plan Data Model
- DP-20 - Preparedness Plan Creation
- DP-11 - Authentication, Authorisation and Data Protection

## Scope
Define and implement plan states such as:

- Draft.
- In review.
- Approved.
- Rejected.
- Superseded.

Define permitted transitions and responsible roles.

## Deliverable
A plan approval and lifecycle workflow.

## Acceptance criteria
- Plan states are defined.
- Valid transitions are enforced.
- Approval permissions are checked.
- Approval decisions are recorded.
- Rejected plans can be revised.
- Approved plans are clearly identified.
- Tests and evidence are attached.

---

# DP-22 - Implement Preparedness Plan Version History

**Workstream:** Preparedness  
**Priority:** Critical

## Objective
Preserve the history of material preparedness plan changes.

## Dependencies
- DP-19 - Preparedness Plan Data Model
- DP-20 - Preparedness Plan Creation
- DP-21 - Plan Approval Lifecycle

## Scope
- Plan version identifiers.
- Version creation.
- Change summaries.
- Previous-version retrieval.
- Approval association.
- Superseded plan handling.

## Deliverable
A preparedness plan version-history mechanism.

## Acceptance criteria
- Material changes create traceable versions.
- Previous versions remain retrievable.
- Approved versions cannot be silently overwritten.
- Version changes identify the actor and timestamp.
- Current and superseded versions are distinguishable.
- Tests and evidence are attached.

---

# DP-23 - Implement Plan Testing and Review Dates

**Workstream:** Preparedness  
**Priority:** High

## Objective
Track whether preparedness plans require review or operational testing.

## Dependencies
- DP-19 - Preparedness Plan Data Model
- DP-20 - Preparedness Plan Creation
- DP-21 - Plan Approval Lifecycle

## Scope
- Review dates.
- Test dates.
- Last reviewed status.
- Last tested status.
- Review outcomes.
- Overdue indicators.
- Manual scheduling and updates.

## Deliverable
A plan review and testing-status workflow.

## Acceptance criteria
- Review and test dates can be recorded.
- Plans can be marked reviewed or tested.
- Outcomes and observations are retained.
- Overdue or unreviewed plans are identifiable.
- The application does not claim a plan was tested without recorded evidence.
- Tests and evidence are attached.

---

# DP-24 - Implement Preparedness Gap Identification

**Workstream:** Assessment  
**Priority:** Critical

## Objective
Identify gaps between the business's current digital environment and its operational preparedness requirements.

## Dependencies
- DP-16 - Dependency Relationships
- DP-17 - Business Process Mapping
- DP-18 - Missing-Information Indicators
- DP-19 - Preparedness Plan Data Model

## Scope
- Assessment criteria.
- Current-state comparison.
- Missing safeguards.
- Unverified arrangements.
- Dependency-related weaknesses.
- Gap classification.
- Finding prioritisation.
- Evidence association.

## Deliverable
A preparedness gap identification workflow.

## Acceptance criteria
- Assessment criteria are defined.
- Gaps reference relevant business records.
- Missing information is distinguished from confirmed weakness.
- Findings have a clear status and rationale.
- Evidence can be associated with findings.
- Priorities are explainable.
- Tests and evidence are attached.

---

# DP-25 - Implement Cloud AI Incident Interpretation

**Workstream:** AI Intelligence  
**Priority:** Critical

## Objective
Use cloud AI to interpret incident descriptions in the context of the authorised business digital environment.

## Dependencies
- DP-07 - Firebase AI Logic Verification
- DP-09 - Cloud and On-Device AI Responsibility Boundaries
- DP-13 - Digital Services Data Model
- DP-16 - Dependency Relationships
- DP-24 - Preparedness Gap Identification

## Scope
- Incident description input.
- Relevant ledger context retrieval.
- Incident classification assistance.
- Potentially affected services and processes.
- Possible operational consequences.
- Uncertainty and missing information.
- Structured AI response validation.

## Deliverable
A cloud AI incident interpretation workflow.

## Acceptance criteria
- Incident input is preserved.
- Context is limited to authorised relevant records.
- AI output references supplied information.
- Confirmed and possible impacts are distinguished.
- Unsupported claims are rejected or flagged.
- Cloud execution is explicit.
- Failure handling is implemented.
- Tests and evidence are attached.

---

# DP-26 - Implement AI-Assisted Preparedness Plan Drafting

**Workstream:** AI Intelligence  
**Priority:** Critical

## Objective
Generate proposed preparedness plans using assessment findings, business context and approved requirements.

## Dependencies
- DP-07 - Firebase AI Logic Verification
- DP-09 - AI Responsibility Boundaries
- DP-19 - Preparedness Plan Data Model
- DP-24 - Preparedness Gap Identification
- DP-25 - Cloud AI Incident Interpretation

## Scope
- Relevant context retrieval.
- Plan drafting.
- Proposed safeguards.
- Responsibilities and prerequisites.
- Missing-information identification.
- Structured response validation.
- Human review and editing.

## Deliverable
An AI-assisted preparedness plan drafting workflow.

## Acceptance criteria
- AI drafts are clearly marked as proposals.
- Drafts reference relevant findings and records.
- Unsupported requirements are flagged.
- Responsibilities and prerequisites are included where known.
- Unknown information remains explicit.
- Users can edit, reject or approve drafts.
- AI cannot automatically approve plans.
- Tests and evidence are attached.

---

# DP-27 - Implement Evidence-Grounded Dependency Impact Analysis

**Workstream:** AI Intelligence  
**Priority:** Critical

## Objective
Analyse how an incident or service disruption may affect connected business processes and services using recorded dependency relationships.

## Dependencies
- DP-16 - Dependency Relationships
- DP-17 - Business Process Mapping
- DP-24 - Preparedness Gap Identification
- DP-25 - Cloud AI Incident Interpretation

## Scope
- Dependency graph retrieval.
- Direct and indirect relationship analysis.
- Potential impact paths.
- Shared-service identification.
- Evidence and provenance references.
- Confidence and uncertainty.
- Human review.

## Deliverable
An evidence-grounded dependency impact analysis workflow.

## Acceptance criteria
- Analysis uses recorded relationships.
- Impact paths can be inspected.
- Direct and indirect impacts are distinguishable.
- Possible impact is not presented as confirmed.
- Missing or unverified relationships are flagged.
- Findings reference relevant records.
- Tests and evidence are attached.

---

# DP-28 - Implement AI Identification of Missing Information

**Workstream:** AI Intelligence  
**Priority:** High

## Objective
Use AI to identify questions and information gaps that prevent a reliable assessment or preparedness recommendation.

## Dependencies
- DP-18 - Missing-Information Indicators
- DP-24 - Preparedness Gap Identification
- DP-25 - Cloud AI Incident Interpretation
- DP-26 - AI-Assisted Preparedness Plan Drafting

## Scope
- Assessment context review.
- Missing evidence identification.
- Unanswered operational questions.
- Unverified dependencies.
- Unclear ownership.
- Recommendation prerequisites.
- Follow-up question generation.

## Deliverable
An AI-assisted missing-information analysis workflow.

## Acceptance criteria
- AI identifies specific missing information.
- Questions are linked to relevant records or findings.
- Unknown information is not treated as a failure.
- Suggestions are distinguishable from confirmed gaps.
- Users can answer, dismiss or defer questions.
- Results are persisted with provenance.
- Tests and evidence are attached.

---

# DP-29 - Implement On-Device Retrieval and Explanation

**Workstream:** Hybrid AI  
**Priority:** High

## Objective
Provide local AI assistance for retrieving and explaining previously stored business information and approved preparedness procedures.

## Dependencies
- DP-08 - On-Device AI Availability and Constraints
- DP-09 - Cloud and On-Device AI Responsibility Boundaries
- DP-10 - Local-First Data and Synchronisation
- DP-13 - Digital Services Data Model

## Scope
- Local record retrieval.
- Bounded context construction.
- Explanation of ledger records.
- Summarisation of approved procedures.
- Explanation of reviewed findings.
- Explicit local execution.
- Response validation.
- Local AI failure handling.

## Deliverable
An on-device retrieval and explanation workflow.

## Acceptance criteria
- Relevant information is retrieved locally.
- User permissions are respected.
- Context is bounded to the task.
- Local execution is explicitly requested.
- Cloud fallback does not occur silently.
- Actual execution source is verifiable.
- Unsupported devices are handled gracefully.
- Core retrieval remains available without AI.
- Tests and evidence are attached.

---

# DP-30 - Implement Local Storage of Approved Preparedness Plans

**Workstream:** Offline Preparedness  
**Priority:** Critical

## Objective
Ensure approved preparedness plans and essential operational procedures are stored locally and remain accessible when connectivity is unavailable.

## Dependencies
- DP-10 - Local-First Data and Synchronisation
- DP-19 - Preparedness Plan Data Model
- DP-21 - Plan Approval Lifecycle
- DP-22 - Plan Version History
- DP-11 - Authentication, Authorisation and Data Protection

## Scope
- Local persistence of approved plans.
- Local retrieval.
- Relevant plan metadata.
- Version and approval state.
- Information freshness.
- Access control.
- Synchronisation of approved changes.
- Local availability indicators.

## Deliverable
A local approved-plan storage and retrieval workflow.

## Acceptance criteria
- Approved plans are stored locally.
- Plans remain accessible without network connectivity.
- Approval and version information are preserved.
- Local copies identify their freshness.
- Unapproved drafts are not presented as approved.
- Access restrictions are respected.
- Local updates and synchronisation are handled safely.
- Tests and evidence are attached.

---

# Common issue requirements

All DP-13 through DP-30 issues must satisfy the following:

- Deliverable exists and remains within approved MVP scope.
- Dependencies are identified before work begins.
- Acceptance criteria are observable.
- Implementation and validation are reviewed.
- Limitations and unresolved questions are documented.
- Evidence is attached before marking Done.
- Actual progress is checked rather than inferred.

No issue should be marked complete solely because its documentation has been drafted.

**Planning note\:** DP-13 to DP-18 establish the ledger foundation; DP-19 to DP-23 establish preparedness plan management; DP-24 to DP-28 establish assessment and cloud intelligence; DP-29 and DP-30 establish the essential local assistance and offline preparedness path.



---
Powered by [ChatGPT Exporter](https://www.chatgptexporter.com)