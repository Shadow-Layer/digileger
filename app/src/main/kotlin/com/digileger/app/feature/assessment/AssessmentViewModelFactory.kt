package com.digileger.app.feature.assessment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.digileger.domain.ApprovalRepository
import com.digileger.domain.ApproverAuthorizer
import com.digileger.domain.AssessmentRepository
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.RecommendationRepository

class AssessmentViewModelFactory(
    private val assessmentRepository: AssessmentRepository,
    private val recommendationRepository: RecommendationRepository,
    private val approvalRepository: ApprovalRepository,
    private val ledgerRepository: LedgerWorkflowRepository,
    private val approverAuthorizer: ApproverAuthorizer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AssessmentViewModel::class.java)) {
            "Unsupported ViewModel: ${modelClass.name}"
        }
        return AssessmentViewModel(
            assessmentRepository = assessmentRepository,
            recommendationRepository = recommendationRepository,
            approvalRepository = approvalRepository,
            ledgerRepository = ledgerRepository,
            approverAuthorizer = approverAuthorizer,
        ) as T
    }
}
