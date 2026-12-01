package com.digileger.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.digileger.domain.*

@Dao
interface WorkspaceDao {
    @Upsert
    fun upsert(workspace: WorkspaceEntity)

    @Query("SELECT * FROM workspaces ORDER BY name, id")
    fun all(): List<WorkspaceEntity>

    @Query("SELECT * FROM workspaces WHERE id = :id")
    fun find(id: String): WorkspaceEntity?
}

@Dao
interface LedgerRecordDao {
    @Upsert
    fun upsert(record: LedgerRecordEntity)

    @Query("SELECT * FROM ledger_records WHERE workspaceId = :workspaceId ORDER BY id")
    fun records(workspaceId: String): List<LedgerRecordEntity>

    @Query("SELECT * FROM ledger_records WHERE workspaceId = :workspaceId ORDER BY id")
    fun storedRecords(workspaceId: String): List<LedgerRecordEntity>

    @Query(
        """
        SELECT * FROM ledger_records
        WHERE workspaceId = :workspaceId
            AND state = 'APPROVED'
            AND verification = 'CONFIRMED'
            AND NOT EXISTS (
                SELECT 1 FROM continuity_records
                WHERE continuity_records.workspaceId = ledger_records.workspaceId
                    AND continuity_records.recordId = ledger_records.id
            )
        ORDER BY id
        """,
    )
    fun approvedOperationalRecords(workspaceId: String): List<LedgerRecordEntity>

    @Query("SELECT * FROM ledger_records WHERE workspaceId = :workspaceId AND id = :recordId")
    fun find(workspaceId: String, recordId: String): LedgerRecordEntity?

    @Query("DELETE FROM ledger_records WHERE workspaceId = :workspaceId AND id = :recordId")
    fun delete(workspaceId: String, recordId: String): Int
}

@Dao
interface ContinuityRecordDao {
    @Upsert
    fun upsert(record: ContinuityRecordEntity)

    @Query(
        """
        SELECT ledger_records.*,
            continuity_records.last_synchronized_at_millis,
            continuity_records.payload AS continuity_payload
        FROM continuity_records
        INNER JOIN ledger_records
            ON ledger_records.workspaceId = continuity_records.workspaceId
            AND ledger_records.id = continuity_records.recordId
        WHERE continuity_records.workspaceId = :workspaceId
            AND ledger_records.state = 'APPROVED'
            AND ledger_records.verification = 'CONFIRMED'
        ORDER BY continuity_records.recordId
        """,
    )
    fun reserve(workspaceId: String): List<StoredContinuityRow>
}

@Dao
interface OutboxOperationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIfNew(operation: OutboxOperationEntity): Long

    @Query(
        "SELECT * FROM outbox_operations WHERE workspaceId = :workspaceId " +
            "AND sync_state = 'PENDING' ORDER BY operationId",
    )
    fun pending(workspaceId: String): List<OutboxOperationEntity>

    @Query(
        "UPDATE outbox_operations SET sync_state = 'ACKNOWLEDGED' " +
            "WHERE workspaceId = :workspaceId AND operationId = :operationId " +
            "AND sync_state = 'PENDING'",
    )
    fun acknowledge(workspaceId: String, operationId: String): Int

    @Query(
        "UPDATE outbox_operations SET sync_state = 'CONFLICT' " +
            "WHERE workspaceId = :workspaceId AND operationId = :operationId " +
            "AND sync_state = 'PENDING'",
    )
    fun markConflicted(workspaceId: String, operationId: String): Int

    @Query("SELECT * FROM outbox_operations WHERE workspaceId = :workspaceId AND operationId = :operationId")
    fun find(workspaceId: String, operationId: String): OutboxOperationEntity?

    @Query("SELECT payload FROM outbox_operations WHERE operationId = :operationId")
    fun payload(operationId: String): String?
}

@Dao
interface ConflictDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIfNew(conflict: ConflictEntity): Long

    @Query("SELECT * FROM sync_conflicts WHERE workspaceId = :workspaceId ORDER BY occurred_at_millis, conflictId")
    fun conflicts(workspaceId: String): List<ConflictEntity>

    @Query(
        "SELECT * FROM sync_conflicts WHERE workspaceId = :workspaceId AND conflictId = :conflictId",
    )
    fun find(workspaceId: String, conflictId: String): ConflictEntity?

    @Query(
        "UPDATE sync_conflicts SET resolution = :resolution, resolved_by = :actorId, " +
            "resolved_at_millis = :resolvedAtMillis " +
            "WHERE workspaceId = :workspaceId AND conflictId = :conflictId AND resolution IS NULL",
    )
    fun resolve(
        workspaceId: String,
        conflictId: String,
        resolution: com.digileger.domain.ReconciliationDecision,
        actorId: String,
        resolvedAtMillis: Long,
    ): Int
}

@Dao
interface IncidentDao {
    @Insert
    fun insert(incident: IncidentEntity)

    @Query("SELECT * FROM incident_records WHERE workspaceId = :workspaceId AND id = :incidentId")
    fun find(workspaceId: String, incidentId: String): IncidentEntity?

    @Query("SELECT * FROM incident_records WHERE workspaceId = :workspaceId ORDER BY createdAtMillis, id")
    fun incidents(workspaceId: String): List<IncidentEntity>
}

@Dao
interface AssessmentDao {
    @Upsert
    fun upsert(assessment: AssessmentEntity)

    @Query("SELECT * FROM assessments WHERE workspaceId = :workspaceId ORDER BY createdAtMillis, id")
    fun assessments(workspaceId: String): List<AssessmentEntity>

    @Insert
    fun insertIncidentLink(link: IncidentAssessmentLinkEntity)

    @Query(
        "SELECT * FROM incident_assessment_links " +
            "WHERE workspaceId = :workspaceId AND assessmentId = :assessmentId",
    )
    fun incidentLink(workspaceId: String, assessmentId: String): IncidentAssessmentLinkEntity?

    @Query("SELECT * FROM incident_assessment_links WHERE workspaceId = :workspaceId")
    fun incidentLinks(workspaceId: String): List<IncidentAssessmentLinkEntity>

    @Upsert
    fun upsert(finding: AssessmentFindingEntity)

    @Query("SELECT * FROM assessment_findings WHERE workspaceId = :workspaceId ORDER BY id")
    fun findings(workspaceId: String): List<AssessmentFindingEntity>

    @Query("SELECT * FROM assessment_findings WHERE workspaceId = :workspaceId AND id = :id")
    fun findFinding(workspaceId: String, id: String): AssessmentFindingEntity?
}

@Dao
interface ContinuityExtensionDao {
    @Upsert fun upsertImpact(proposal: ImpactProposalEntity)
    @Query("SELECT * FROM impact_proposals WHERE workspaceId=:workspaceId AND id=:id")
    fun findImpact(workspaceId: String, id: String): ImpactProposalEntity?
    @Query("SELECT * FROM impact_proposals WHERE workspaceId=:workspaceId")
    fun impacts(workspaceId: String): List<ImpactProposalEntity>

    @Upsert fun upsertRecovery(option: RecoveryOptionEntity)
    @Query("SELECT * FROM recovery_options WHERE workspaceId=:workspaceId AND id=:id")
    fun findRecovery(workspaceId: String, id: String): RecoveryOptionEntity?
    @Query("SELECT * FROM recovery_options WHERE workspaceId=:workspaceId")
    fun recoveries(workspaceId: String): List<RecoveryOptionEntity>

    @Upsert fun upsertTask(task: ContingencyTaskEntity)
    @Query("SELECT * FROM contingency_tasks WHERE workspaceId=:workspaceId AND id=:id")
    fun findTask(workspaceId: String, id: String): ContingencyTaskEntity?
    @Query("SELECT * FROM contingency_tasks WHERE workspaceId=:workspaceId")
    fun tasks(workspaceId: String): List<ContingencyTaskEntity>
    @Insert fun insertTaskApproval(approval: ContingencyTaskApprovalEntity): Long
    @Query("SELECT * FROM contingency_task_approvals WHERE workspaceId=:workspaceId")
    fun taskApprovals(workspaceId: String): List<ContingencyTaskApprovalEntity>

    @Upsert fun upsertFunction(function: BusinessFunctionEntity)
    @Upsert fun upsertProcess(process: RegisteredProcessEntity)
    @Upsert fun upsertService(service: RegistryServiceEntity)
    @Upsert fun upsertRelationship(relationship: ServiceRelationshipEntity)
    @Query("SELECT * FROM business_functions WHERE workspaceId=:workspaceId")
    fun functions(workspaceId: String): List<BusinessFunctionEntity>
    @Query("SELECT * FROM registered_processes WHERE workspaceId=:workspaceId")
    fun processes(workspaceId: String): List<RegisteredProcessEntity>
    @Query("SELECT * FROM registry_services WHERE workspaceId=:workspaceId")
    fun services(workspaceId: String): List<RegistryServiceEntity>
    @Query("SELECT * FROM service_relationships WHERE workspaceId=:workspaceId")
    fun relationships(workspaceId: String): List<ServiceRelationshipEntity>

    @Upsert fun upsertPlan(plan: ContingencyPlanEntity)
    @Query("SELECT * FROM contingency_plans WHERE workspaceId=:workspaceId AND id=:id")
    fun findPlan(workspaceId: String, id: String): ContingencyPlanEntity?
    @Query("SELECT * FROM contingency_plans WHERE workspaceId=:workspaceId")
    fun plans(workspaceId: String): List<ContingencyPlanEntity>

    @Upsert fun upsertReadiness(readiness: ContingencyReadinessEntity)
    @Query("SELECT * FROM contingency_readiness WHERE workspaceId=:workspaceId AND id=:id")
    fun findReadiness(workspaceId: String, id: String): ContingencyReadinessEntity?
    @Query("SELECT * FROM contingency_readiness WHERE workspaceId=:workspaceId")
    fun readiness(workspaceId: String): List<ContingencyReadinessEntity>
}

@Dao
interface RecommendationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIfNew(recommendation: RecommendationEntity): Long

    @Query("SELECT * FROM recommendations WHERE workspaceId = :workspaceId ORDER BY id")
    fun recommendations(workspaceId: String): List<RecommendationEntity>

    @Query("SELECT * FROM recommendations WHERE workspaceId = :workspaceId AND id = :id")
    fun find(workspaceId: String, id: String): RecommendationEntity?

    @Query(
        "UPDATE recommendations SET decision = :decision, status = :status, recordState = :recordState " +
            "WHERE workspaceId = :workspaceId AND id = :id AND status IN ('PROPOSED', 'DEFERRED')",
    )
    fun updateDecision(
        workspaceId: String,
        id: String,
        decision: com.digileger.domain.ApprovalDecision,
        status: com.digileger.domain.RecommendationStatus,
        recordState: com.digileger.domain.RecordState,
    ): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertApprovalIfNew(approval: ApprovalEntity): Long

    @Query("SELECT * FROM approval_records WHERE workspaceId = :workspaceId ORDER BY createdAtMillis, id")
    fun approvals(workspaceId: String): List<ApprovalEntity>
}
