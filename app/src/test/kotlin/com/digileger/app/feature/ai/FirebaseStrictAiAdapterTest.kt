package com.digileger.app.feature.ai

import com.digileger.domain.AiContextAuthorizer
import com.digileger.domain.BuildAuthorizedAiContextUseCase
import com.digileger.domain.InferenceResult
import com.digileger.domain.InferenceSource
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.FindingSeverity
import com.digileger.domain.StrictInferenceMode
import com.digileger.domain.StructuredAssessmentResponse
import com.digileger.domain.WorkspaceId
import com.google.firebase.ai.InferenceSource as FirebaseInferenceSource
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(PublicPreviewAPI::class)
class FirebaseStrictAiAdapterTest {
    @Test
    fun strictAdaptersUseOnlyTheirRequestedMode() {
        val executor = RecordingExecutor()
        val context = BuildAuthorizedAiContextUseCase(
            repository = EmptyLedgerRepository,
            authorizer = AiContextAuthorizer { true },
        ).execute(WorkspaceId("workspace-a"))

        runSuspend { FirebaseAssessmentAdapters.onlyOnDevice(executor).infer(context, "local") }
        runSuspend { FirebaseAssessmentAdapters.onlyInCloud(executor).infer(context, "cloud") }

        assertEquals(
            listOf(StrictInferenceMode.ONLY_ON_DEVICE, StrictInferenceMode.ONLY_IN_CLOUD),
            executor.modes,
        )
        assertEquals(listOf("local", "cloud"), executor.prompts)
    }

    @Test
    fun sdkInferenceSourceTelemetryMapsWithoutGuessing() {
        assertEquals(
            InferenceSource.ON_DEVICE,
            FirebaseInferenceSourceMapper.toDomain(FirebaseInferenceSource.ON_DEVICE),
        )
        assertEquals(
            InferenceSource.CLOUD,
            FirebaseInferenceSourceMapper.toDomain(FirebaseInferenceSource.IN_CLOUD),
        )
    }

    @Test
    fun generatedStructuredPayloadMapsEveryFindingField() {
        val result = FirebaseAssessmentPayload(
            findings = listOf(
                FirebaseAssessmentFinding(
                    title = "Recovery ownership is unknown",
                    description = "No owner is recorded.",
                    severity = "UNKNOWN",
                    evidenceIds = listOf("record-1"),
                    unknownInformation = listOf("Recovery owner"),
                ),
            ),
        ).toDomainAssessmentResponse()

        assertEquals(
            StructuredAssessmentResponse(
                findings = listOf(
                    com.digileger.domain.StructuredAssessmentFinding(
                        title = "Recovery ownership is unknown",
                        description = "No owner is recorded.",
                        severity = FindingSeverity.UNKNOWN.name,
                        evidenceIds = listOf("record-1"),
                        unknownInformation = listOf("Recovery owner"),
                    ),
                ),
            ),
            result,
        )
    }

    private class RecordingExecutor : FirebaseAssessmentModelExecutor {
        val modes = mutableListOf<StrictInferenceMode>()
        val prompts = mutableListOf<String>()

        override suspend fun infer(mode: StrictInferenceMode, prompt: String): InferenceResult {
            modes += mode
            prompts += prompt
            return InferenceResult(
                source = when (mode) {
                    StrictInferenceMode.ONLY_ON_DEVICE -> InferenceSource.ON_DEVICE
                    StrictInferenceMode.ONLY_IN_CLOUD -> InferenceSource.CLOUD
                },
                structuredPayload = """{"findings":[]}""",
                structuredResponse = StructuredAssessmentResponse(emptyList()),
            )
        }
    }

    private object EmptyLedgerRepository : LedgerWorkflowRepository {
        override fun entries(workspaceId: WorkspaceId): List<LedgerEntry> = emptyList()
        override fun save(entry: LedgerEntry) = Unit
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
