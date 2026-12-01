package com.digileger.app.feature.assessment

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import com.digileger.domain.Approval
import com.digileger.domain.ApprovalActor
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.ApprovalDecision
import com.digileger.domain.ApprovalRepository
import com.digileger.domain.ApproverAuthorizer
import com.digileger.domain.Assessment
import com.digileger.domain.AssessmentRepository
import com.digileger.domain.EvidenceStatus
import com.digileger.domain.Finding
import com.digileger.domain.FindingSeverity
import com.digileger.domain.Freshness
import com.digileger.domain.ImplementationDocumentGenerator
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.Provenance
import com.digileger.domain.Recommendation
import com.digileger.domain.RecommendationRepository
import com.digileger.domain.RecommendationStatus
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.ReviewRecommendationUseCase
import com.digileger.domain.Verification
import com.digileger.domain.WorkspaceId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class AssessmentUiState(
    val workspaceId: WorkspaceId? = null,
    val assessments: List<Assessment> = emptyList(),
    val activeAssessment: Assessment? = null,
    val findings: List<Finding> = emptyList(),
    val recommendations: List<Recommendation> = emptyList(),
    val approvals: List<Approval> = emptyList(),
    val document: String? = null,
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val noticeMessage: String? = null,
)

class AssessmentViewModel(
    private val assessmentRepository: AssessmentRepository,
    private val recommendationRepository: RecommendationRepository,
    private val approvalRepository: ApprovalRepository,
    private val ledgerRepository: LedgerWorkflowRepository,
    approverAuthorizer: ApproverAuthorizer,
    private val actorProvider: (WorkspaceId) -> ApprovalActor = { workspaceId ->
        ApprovalActor(RecordId("local-human"), workspaceId, ApprovalActorKind.HUMAN)
    },
    private val ioExecutor: Executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "assessment-room").apply { isDaemon = true }
    },
    private val uiExecutor: Executor = Executor { command ->
        Handler(Looper.getMainLooper()).post(command)
    },
    private val idGenerator: () -> RecordId = { RecordId(UUID.randomUUID().toString()) },
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AssessmentUiState())
    val state: StateFlow<AssessmentUiState> = mutableState.asStateFlow()
    private val reviewRecommendation = ReviewRecommendationUseCase(
        recommendationRepository = recommendationRepository,
        approvalRepository = approvalRepository,
        approverAuthorizer = approverAuthorizer,
        idGenerator = idGenerator,
        clock = clock,
    )
    @Volatile private var selectedAssessmentId: RecordId? = null
    @Volatile private var currentLedgerEntries: List<LedgerEntry> = emptyList()

    fun refresh(workspaceId: WorkspaceId?) {
        mutableState.value = mutableState.value.copy(loading = true, errorMessage = null)
        submit { loadSnapshot(workspaceId, selectedAssessmentId) }
    }

    fun createAssessment(title: String, incidentId: RecordId? = null): Boolean {
        val workspaceId = mutableState.value.workspaceId
            ?: return showError("Choose a workspace first")
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return showError("Assessment title is required")
        val assessment = Assessment(
            id = idGenerator(),
            workspaceId = workspaceId,
            title = cleanTitle,
            createdAtMillis = clock(),
            incidentId = incidentId,
        )
        submit {
            assessmentRepository.saveAssessment(assessment)
            loadSnapshot(workspaceId, assessment.id, "Assessment created.")
        }
        return true
    }

    fun selectAssessment(assessmentId: RecordId): Boolean {
        val workspaceId = mutableState.value.workspaceId
            ?: return showError("Choose a workspace first")
        if (mutableState.value.assessments.none { it.id == assessmentId }) {
            return showError("Assessment not found")
        }
        selectedAssessmentId = assessmentId
        submit { loadSnapshot(workspaceId, assessmentId) }
        return true
    }

    fun createFinding(
        title: String,
        description: String,
        severity: FindingSeverity = FindingSeverity.MEDIUM,
        evidenceIds: List<RecordId>,
        unknownData: List<String>,
    ): Boolean {
        val assessment = mutableState.value.activeAssessment
            ?: return showError("Create or choose an assessment first")
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return showError("Finding title is required")
        val workspaceId = assessment.workspaceId
        val evidence = evidenceIds.distinct()
        val entries = currentLedgerEntries.associateBy { it.record.id }
        val evidenceStatuses = evidence.associateWith { id ->
            val entry = entries[id]
            when {
                entry == null -> EvidenceStatus.MISSING
                entry.record.verification == Verification.STALE ||
                    entry.record.freshness == Freshness.STALE -> EvidenceStatus.STALE
                entry.record.verification == Verification.UNKNOWN ||
                    entry.record.freshness == Freshness.UNKNOWN -> EvidenceStatus.UNKNOWN
                entry.record.verification == Verification.CONFIRMED &&
                    entry.record.freshness == Freshness.CURRENT -> EvidenceStatus.CONFIRMED
                else -> EvidenceStatus.UNVERIFIED
            }
        }
        val finding = Finding(
            record = com.digileger.domain.LedgerRecord(
                id = idGenerator(),
                workspaceId = workspaceId,
                provenance = Provenance.USER,
                verification = Verification.UNVERIFIED,
                freshness = Freshness.UNVERIFIED,
                state = RecordState.ACTIVE,
            ),
            evidenceIds = evidence,
            title = cleanTitle,
            description = description.trim(),
            severity = severity,
            unknownData = unknownData.map(String::trim).filter(String::isNotEmpty),
            linkedLedgerRecordIds = evidence,
            evidenceStatuses = evidenceStatuses,
            assessmentId = assessment.id,
        )
        submit {
            assessmentRepository.saveFinding(finding)
            loadSnapshot(workspaceId, assessment.id, "Finding saved with evidence status preserved.")
        }
        return true
    }

    fun createRecommendation(
        title: String,
        description: String,
        findingIds: List<RecordId>,
    ): Boolean {
        val assessment = mutableState.value.activeAssessment
            ?: return showError("Create or choose an assessment first")
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return showError("Recommendation title is required")
        val selectedFindings = findingIds.distinct()
        if (selectedFindings.isEmpty()) return showError("Link at least one finding")
        val knownFindingIds = mutableState.value.findings
            .filter { it.assessmentId == assessment.id }
            .mapTo(mutableSetOf()) { it.record.id }
        if (selectedFindings.any { it !in knownFindingIds }) {
            return showError("Recommendations must link to findings in this assessment")
        }
        val recommendation = Recommendation(
            record = com.digileger.domain.LedgerRecord(
                id = idGenerator(),
                workspaceId = assessment.workspaceId,
                provenance = Provenance.USER,
                verification = Verification.PROPOSED,
                freshness = Freshness.UNKNOWN,
                state = RecordState.PENDING_APPROVAL,
            ),
            findingIds = selectedFindings,
            decision = null,
            title = cleanTitle,
            description = description.trim(),
            status = RecommendationStatus.PROPOSED,
            assessmentId = assessment.id,
        )
        submit {
            recommendationRepository.save(recommendation)
            loadSnapshot(assessment.workspaceId, assessment.id, "Recommendation saved for human review.")
        }
        return true
    }

    fun reviewRecommendation(recommendationId: RecordId, decision: ApprovalDecision): Boolean {
        val workspaceId = mutableState.value.workspaceId
            ?: return showError("Choose a workspace first")
        val recommendation = mutableState.value.recommendations.firstOrNull {
            it.record.id == recommendationId
        } ?: return showError("Recommendation not found")
        if (recommendation.status != RecommendationStatus.PROPOSED &&
            recommendation.status != RecommendationStatus.DEFERRED
        ) {
            return showError("This recommendation has already been decided")
        }
        submit {
            reviewRecommendation.execute(
                workspaceId = workspaceId,
                recommendationId = recommendationId,
                actor = actorProvider(workspaceId),
                decision = decision,
            )
            loadSnapshot(workspaceId, selectedAssessmentId, "Human decision saved.")
        }
        return true
    }

    fun generateDocument(): String {
        val assessment = mutableState.value.activeAssessment
            ?: return "Create or choose an assessment first."
        val document = ImplementationDocumentGenerator.generate(
            title = "${assessment.title} · Implementation plan",
            recommendations = mutableState.value.recommendations,
            findings = mutableState.value.findings,
            approvals = mutableState.value.approvals,
        )
        mutableState.value = mutableState.value.copy(document = document)
        return document
    }

    private fun loadSnapshot(
        workspaceId: WorkspaceId?,
        preferredAssessmentId: RecordId?,
        notice: String? = null,
    ): AssessmentUiState {
        if (workspaceId == null) {
            selectedAssessmentId = null
            currentLedgerEntries = emptyList()
            return AssessmentUiState(loading = false)
        }
        currentLedgerEntries = ledgerRepository.entries(workspaceId)
        val assessments = assessmentRepository.assessments(workspaceId)
        val assessment = assessments.firstOrNull { it.id == preferredAssessmentId }
            ?: assessments.maxWithOrNull(compareBy(Assessment::createdAtMillis, { it.id.value }))
        selectedAssessmentId = assessment?.id
        val findings = assessmentRepository.findings(workspaceId)
            .filter { it.assessmentId == assessment?.id }
        val recommendations = recommendationRepository.recommendations(workspaceId)
            .filter { it.assessmentId == assessment?.id }
        val approvals = approvalRepository.approvals(workspaceId)
            .filter { approval -> recommendations.any { it.record.id == approval.targetId } }
        return AssessmentUiState(
            workspaceId = workspaceId,
            assessments = assessments,
            activeAssessment = assessment,
            findings = findings,
            recommendations = recommendations,
            approvals = approvals,
            loading = false,
            noticeMessage = notice,
        )
    }

    private fun submit(operation: () -> AssessmentUiState) {
        ioExecutor.execute {
            try {
                val nextState = operation()
                uiExecutor.execute { mutableState.value = nextState }
            } catch (failure: Exception) {
                val message = failure.message?.takeIf(String::isNotBlank) ?: "Could not save this assessment"
                uiExecutor.execute {
                    mutableState.value = mutableState.value.copy(
                        loading = false,
                        errorMessage = message,
                    )
                }
            }
        }
    }

    private fun showError(message: String): Boolean {
        mutableState.value = mutableState.value.copy(errorMessage = message, noticeMessage = null)
        return false
    }

    override fun onCleared() {
        (ioExecutor as? ExecutorService)?.shutdown()
        super.onCleared()
    }
}
