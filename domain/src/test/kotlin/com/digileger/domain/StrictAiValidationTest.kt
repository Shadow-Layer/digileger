package com.digileger.domain

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrictAiValidationTest {
    private val workspaceId = WorkspaceId("workspace-a")

    @Test
    fun malformedStructuredResponseIsRejected() {
        val context = authorizedContext()
        val response = StructuredAssessmentResponse(
            findings = listOf(
                StructuredAssessmentFinding(
                    title = " ",
                    description = "No owner was confirmed.",
                    severity = "EXTREME",
                    evidenceIds = emptyList(),
                    unknownInformation = emptyList(),
                ),
            ),
        )

        assertRejected {
            AssessmentResponseValidator.validate(InferenceSource.CLOUD, response, context)
        }
    }

    @Test
    fun missingEvidenceRemainsVisibleInsteadOfBecomingAConfirmedClaim() {
        val context = authorizedContext(
            records = listOf(contextRecord("confirmed-record", verification = Verification.CONFIRMED)),
        )
        val response = validResponse(
            evidenceIds = listOf("confirmed-record", "not-in-authorized-context"),
        )

        val result = AssessmentResponseValidator.validate(InferenceSource.CLOUD, response, context)
        val evidence = result.findings.single().evidence

        assertEquals(EvidenceStatus.CONFIRMED, evidence.first { it.id?.value == "confirmed-record" }.status)
        assertEquals(EvidenceStatus.MISSING, evidence.first { it.id?.value == "not-in-authorized-context" }.status)
        assertTrue(evidence.first { it.id?.value == "not-in-authorized-context" }.notice.isNotBlank())
    }

    @Test
    fun findingWithoutEvidenceHasAnExplicitMissingEvidenceNotice() {
        val result = AssessmentResponseValidator.validate(
            InferenceSource.ON_DEVICE,
            validResponse(evidenceIds = emptyList()),
            authorizedContext(),
        )

        val reference = result.findings.single().evidence.single()
        assertEquals(null, reference.id)
        assertEquals(EvidenceStatus.MISSING, reference.status)
        assertTrue(reference.notice.contains("No supporting evidence"))
    }

    @Test
    fun authorizedContextIsWorkspaceScopedAndBounded() {
        val entries = (1..15).map { index ->
            ledgerEntry(
                id = "record-$index",
                workspaceId = workspaceId,
                notes = "n".repeat(500),
            )
        } + ledgerEntry("foreign", WorkspaceId("workspace-b"))
        val repository = TestLedgerWorkflowRepository(entries)

        val context = BuildAuthorizedAiContextUseCase(
            repository = repository,
            authorizer = AiContextAuthorizer { it == workspaceId },
        ).execute(workspaceId)

        assertEquals(12, context.records.size)
        assertTrue(context.records.all { it.workspaceId == workspaceId })
        assertTrue(context.records.all { it.notes.length <= AiContextLimits.MAX_NOTES_CHARACTERS })
        assertEquals(3, context.omittedRecordCount)
        assertTrue(context.serializedCharacterCount <= AiContextLimits.MAX_CONTEXT_CHARACTERS)
    }

    @Test
    fun unauthorizedWorkspaceCannotBeIncludedInAiContext() {
        val useCase = BuildAuthorizedAiContextUseCase(
            repository = TestLedgerWorkflowRepository(emptyList()),
            authorizer = AiContextAuthorizer { false },
        )

        try {
            useCase.execute(workspaceId)
            throw AssertionError("Unauthorized context should be rejected")
        } catch (_: AiContextAuthorizationException) {
            Unit
        }
    }

    @Test
    fun localInferenceFailureDoesNotFallBackToCloudOrMislabelTheSource() {
        var cloudCalls = 0
        val useCase = GenerateAssessmentInferenceUseCase(
            onDeviceAdapter = AssessmentInferenceAdapter { _, _ ->
                throw IllegalStateException("On-device inference unavailable")
            },
            cloudAdapter = AssessmentInferenceAdapter { _, _ ->
                cloudCalls++
                inferenceResult(InferenceSource.CLOUD)
            },
        )

        try {
            runSuspend { useCase.execute(authorizedContext(), StrictInferenceMode.ONLY_ON_DEVICE) }
            throw AssertionError("A strict on-device failure should be reported")
        } catch (error: StrictInferenceException) {
            assertEquals(StrictInferenceMode.ONLY_ON_DEVICE, error.mode)
        }

        assertEquals(0, cloudCalls)
    }

    @Test
    fun requestedLocalModeRejectsACloudSourcedResponse() {
        val useCase = GenerateAssessmentInferenceUseCase(
            onDeviceAdapter = AssessmentInferenceAdapter { _, _ ->
                inferenceResult(InferenceSource.CLOUD)
            },
            cloudAdapter = AssessmentInferenceAdapter { _, _ ->
                throw AssertionError("Cloud adapter must not be used for a local request")
            },
        )

        try {
            runSuspend { useCase.execute(authorizedContext(), StrictInferenceMode.ONLY_ON_DEVICE) }
            throw AssertionError("The actual source must not be relabeled")
        } catch (error: InferenceSourceMismatchException) {
            assertEquals(InferenceSource.ON_DEVICE, error.expected)
            assertEquals(InferenceSource.CLOUD, error.actual)
        }
    }

    @Test
    fun unavailableSourceIsNotAcceptedAsACompletedInference() {
        val useCase = GenerateAssessmentInferenceUseCase(
            onDeviceAdapter = AssessmentInferenceAdapter { _, _ ->
                inferenceResult(InferenceSource.UNAVAILABLE)
            },
            cloudAdapter = AssessmentInferenceAdapter { _, _ ->
                throw AssertionError("Unavailable local inference must not fall back")
            },
        )

        try {
            runSuspend { useCase.execute(authorizedContext(), StrictInferenceMode.ONLY_ON_DEVICE) }
            throw AssertionError("Unavailable inference must not return a successful result")
        } catch (error: InferenceUnavailableException) {
            assertEquals(StrictInferenceMode.ONLY_ON_DEVICE, error.mode)
        }
    }

    private fun authorizedContext(
        records: List<AiContextRecord> = emptyList(),
    ) = AuthorizedAiContext(
        workspaceId = workspaceId,
        records = records,
        omittedRecordCount = 0,
    )

    private fun contextRecord(
        id: String,
        verification: Verification = Verification.CONFIRMED,
    ) = AiContextRecord(
        id = RecordId(id),
        workspaceId = workspaceId,
        category = LedgerCategory.SERVICE,
        name = "Mail service",
        notes = "Supports customer communication.",
        verification = verification,
        freshness = Freshness.CURRENT,
        state = RecordState.ACTIVE,
    )

    private fun ledgerEntry(
        id: String,
        workspaceId: WorkspaceId,
        notes: String = "",
    ) = LedgerEntry(
        record = LedgerRecord(
            id = RecordId(id),
            workspaceId = workspaceId,
            provenance = Provenance.HUMAN,
            verification = Verification.CONFIRMED,
            freshness = Freshness.CURRENT,
            state = RecordState.ACTIVE,
        ),
        category = LedgerCategory.SERVICE,
        name = "Service $id",
        notes = notes,
    )

    private fun validResponse(evidenceIds: List<String> = emptyList()) =
        StructuredAssessmentResponse(
            findings = listOf(
                StructuredAssessmentFinding(
                    title = "Recovery ownership is unknown",
                    description = "No owner is recorded for the service.",
                    severity = "UNKNOWN",
                    evidenceIds = evidenceIds,
                    unknownInformation = listOf("Recovery owner has not been identified."),
                ),
            ),
        )

    private fun inferenceResult(source: InferenceSource) = InferenceResult(
        source = source,
        structuredPayload = """{"findings":[]}""",
        structuredResponse = StructuredAssessmentResponse(emptyList()),
    )

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Malformed inference response should be rejected")
        } catch (_: InvalidAssessmentResponseException) {
            Unit
        }
    }

    private fun <T> runSuspend(block: suspend () -> T): T {
        var outcome: Result<T>? = null
        block.startCoroutine(
            object : Continuation<T> {
                override val context = EmptyCoroutineContext
                override fun resumeWith(result: Result<T>) {
                    outcome = result
                }
            },
        )
        return checkNotNull(outcome).getOrThrow()
    }
}

private class TestLedgerWorkflowRepository(
    private val entries: List<LedgerEntry>,
) : LedgerWorkflowRepository {
    override fun entries(workspaceId: WorkspaceId): List<LedgerEntry> = entries
    override fun save(entry: LedgerEntry) = Unit
}
