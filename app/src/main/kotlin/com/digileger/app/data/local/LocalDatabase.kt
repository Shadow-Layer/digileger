package com.digileger.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        WorkspaceEntity::class,
        LedgerRecordEntity::class,
        ContinuityRecordEntity::class,
        OutboxOperationEntity::class,
        ConflictEntity::class,
        IncidentEntity::class,
        AssessmentEntity::class,
        IncidentAssessmentLinkEntity::class,
        AssessmentFindingEntity::class,
        RecommendationEntity::class,
        ApprovalEntity::class,
        ImpactProposalEntity::class,
        RecoveryOptionEntity::class,
        ContingencyTaskEntity::class,
        ContingencyTaskApprovalEntity::class,
        BusinessFunctionEntity::class,
        RegisteredProcessEntity::class,
        RegistryServiceEntity::class,
        ServiceRelationshipEntity::class,
        ContingencyPlanEntity::class,
        ContingencyReadinessEntity::class,
    ],
    version = 10,
    exportSchema = true,
)
@TypeConverters(LocalConverters::class)
abstract class LocalDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun ledgerRecordDao(): LedgerRecordDao
    abstract fun continuityRecordDao(): ContinuityRecordDao
    abstract fun outboxOperationDao(): OutboxOperationDao
    abstract fun conflictDao(): ConflictDao
    abstract fun incidentDao(): IncidentDao
    abstract fun assessmentDao(): AssessmentDao
    abstract fun recommendationDao(): RecommendationDao
    abstract fun continuityExtensionDao(): ContinuityExtensionDao
}
