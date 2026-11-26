package com.digileger.app.feature.ai

import com.digileger.domain.AssessmentInferenceAdapter
import com.digileger.domain.AuthorizedAiContext
import com.digileger.domain.InferenceResult
import com.digileger.domain.InferenceSource
import com.digileger.domain.InvalidAssessmentResponseException
import com.digileger.domain.StrictInferenceMode
import com.digileger.domain.StructuredAssessmentFinding
import com.digileger.domain.StructuredAssessmentResponse
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.InferenceSource as FirebaseInferenceSource
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.type.PublicPreviewAPI

interface FirebaseAssessmentModelExecutor {
    suspend fun infer(mode: StrictInferenceMode, prompt: String): InferenceResult
}

object FirebaseAssessmentAdapters {
    fun onlyOnDevice(executor: FirebaseAssessmentModelExecutor): AssessmentInferenceAdapter =
        StrictFirebaseAssessmentAdapter(executor, StrictInferenceMode.ONLY_ON_DEVICE)

    fun onlyInCloud(executor: FirebaseAssessmentModelExecutor): AssessmentInferenceAdapter =
        StrictFirebaseAssessmentAdapter(executor, StrictInferenceMode.ONLY_IN_CLOUD)
}

private class StrictFirebaseAssessmentAdapter(
    private val executor: FirebaseAssessmentModelExecutor,
    private val mode: StrictInferenceMode,
) : AssessmentInferenceAdapter {
    override suspend fun infer(context: AuthorizedAiContext, prompt: String): InferenceResult =
        executor.infer(mode, prompt)
}

class FirebaseAiLogicAssessmentExecutor(
    private val firebaseAI: FirebaseAI,
    private val modelName: String,
) : FirebaseAssessmentModelExecutor {
    init {
        require(modelName.isNotBlank()) { "Firebase AI model name is required" }
    }

    @OptIn(PublicPreviewAPI::class)
    override suspend fun infer(mode: StrictInferenceMode, prompt: String): InferenceResult {
        val inferenceMode = when (mode) {
            StrictInferenceMode.ONLY_ON_DEVICE -> InferenceMode.ONLY_ON_DEVICE
            StrictInferenceMode.ONLY_IN_CLOUD -> InferenceMode.ONLY_IN_CLOUD
        }
        val model = firebaseAI.generativeModel(
            modelName = modelName,
            onDeviceConfig = OnDeviceConfig(inferenceMode),
        )
        val response = model.generateObject(FirebaseAssessmentPayload.firebaseAISchema(), prompt)
        val source = FirebaseInferenceSourceMapper.toDomain(response.response.inferenceSource)
        val structured = response.getObject()?.toDomainAssessmentResponse()
            ?: throw InvalidAssessmentResponseException("Firebase AI returned no structured assessment object")
        return InferenceResult(
            source = source,
            structuredPayload = response.response.text.orEmpty(),
            structuredResponse = structured,
        )
    }

}

@OptIn(PublicPreviewAPI::class)
internal object FirebaseInferenceSourceMapper {
    fun toDomain(source: FirebaseInferenceSource): InferenceSource = when (source) {
        FirebaseInferenceSource.ON_DEVICE -> InferenceSource.ON_DEVICE
        FirebaseInferenceSource.IN_CLOUD -> InferenceSource.CLOUD
        else -> throw IllegalStateException("Firebase AI reported an unknown inference source")
    }
}

@kotlinx.serialization.Serializable
@com.google.firebase.ai.annotations.Generable(
    description = "Structured assessment findings based only on the supplied ledger context",
)
@OptIn(PublicPreviewAPI::class)
data class FirebaseAssessmentPayload(
    @com.google.firebase.ai.annotations.Guide(
        description = "Proposed assessment findings",
        minItems = 0,
        maxItems = 8,
    )
    val findings: List<FirebaseAssessmentFinding>,
) {
    companion object
}

@kotlinx.serialization.Serializable
@com.google.firebase.ai.annotations.Generable(description = "A proposed assessment finding")
@OptIn(PublicPreviewAPI::class)
data class FirebaseAssessmentFinding(
    @com.google.firebase.ai.annotations.Guide(description = "Short finding title")
    val title: String,
    @com.google.firebase.ai.annotations.Guide(description = "Evidence-based finding description")
    val description: String,
    @com.google.firebase.ai.annotations.Guide(
        description = "Finding severity",
        enumValues = ["LOW", "MEDIUM", "HIGH", "CRITICAL", "UNKNOWN"],
    )
    val severity: String,
    @com.google.firebase.ai.annotations.Guide(
        description = "Identifiers of supporting ledger records",
        minItems = 0,
        maxItems = 8,
    )
    val evidenceIds: List<String>,
    @com.google.firebase.ai.annotations.Guide(
        description = "Information that is missing or has not been verified",
        minItems = 0,
        maxItems = 12,
    )
    val unknownInformation: List<String>,
) {
    companion object
}

internal fun FirebaseAssessmentPayload.toDomainAssessmentResponse() =
    StructuredAssessmentResponse(
        findings = findings.map { finding ->
            StructuredAssessmentFinding(
                title = finding.title,
                description = finding.description,
                severity = finding.severity,
                evidenceIds = finding.evidenceIds,
                unknownInformation = finding.unknownInformation,
            )
        },
    )
