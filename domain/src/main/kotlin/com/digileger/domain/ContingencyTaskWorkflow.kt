package com.digileger.domain

enum class ContingencyTaskStatus {
    PROPOSED, AWAITING_APPROVAL, APPROVED, IN_PROGRESS, BLOCKED,
    AWAITING_VERIFICATION, VERIFIED, REJECTED, CANCELLED,
}

data class ContingencyTask(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val planId: RecordId,
    val description: String,
    val owner: String?,
    val prerequisites: List<String>,
    val status: ContingencyTaskStatus,
    val supportingEvidence: List<String>,
    val completionNotes: String?,
    val verificationRequirements: List<String>,
)

data class ContingencyTaskApproval(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val taskId: RecordId,
    val actorId: RecordId,
    val decision: ApprovalDecision,
    val createdAtMillis: Long,
)

interface ContingencyTaskRepository {
    fun saveTask(task: ContingencyTask)
    fun findTask(workspaceId: WorkspaceId, taskId: RecordId): ContingencyTask?
    fun tasks(workspaceId: WorkspaceId, planId: RecordId?): List<ContingencyTask>
    fun recordApproval(approval: ContingencyTaskApproval)
}

class ContingencyTaskUseCase(private val repository: ContingencyTaskRepository) {
    fun transition(
        workspaceId: WorkspaceId,
        taskId: RecordId,
        status: ContingencyTaskStatus,
        notes: String? = null,
        evidence: List<String> = emptyList(),
    ): ContingencyTask? {
        val task = repository.findTask(workspaceId, taskId) ?: return null
        require(task.description.isNotBlank()) { "Task description is required" }
        if (status == ContingencyTaskStatus.AWAITING_VERIFICATION) {
            require(task.verificationRequirements.isNotEmpty()) { "Verification requirements are required" }
        }
        if (status == ContingencyTaskStatus.VERIFIED) {
            require(task.supportingEvidence.isNotEmpty() || evidence.isNotEmpty()) {
                "Verified tasks require supporting evidence"
            }
        }
        val updated = task.copy(
            status = status,
            supportingEvidence = (task.supportingEvidence + evidence).distinct(),
            completionNotes = notes?.trim()?.takeIf(String::isNotBlank) ?: task.completionNotes,
        )
        repository.saveTask(updated)
        return updated
    }

    fun approve(
        workspaceId: WorkspaceId,
        taskId: RecordId,
        actorId: RecordId,
        decision: ApprovalDecision,
        nowMillis: Long,
    ): ContingencyTaskApproval? {
        val task = repository.findTask(workspaceId, taskId) ?: return null
        require(task.status == ContingencyTaskStatus.AWAITING_APPROVAL) {
            "Only tasks awaiting approval can be approved"
        }
        val approval = ContingencyTaskApproval(
            id = RecordId("approval-${taskId.value}-${actorId.value}"),
            workspaceId = workspaceId,
            taskId = taskId,
            actorId = actorId,
            decision = decision,
            createdAtMillis = nowMillis,
        )
        repository.recordApproval(approval)
        val nextStatus = when (decision) {
            ApprovalDecision.APPROVE -> ContingencyTaskStatus.APPROVED
            ApprovalDecision.REJECT -> ContingencyTaskStatus.REJECTED
            ApprovalDecision.DEFER -> ContingencyTaskStatus.AWAITING_APPROVAL
        }
        repository.saveTask(task.copy(status = nextStatus))
        return approval
    }
}
