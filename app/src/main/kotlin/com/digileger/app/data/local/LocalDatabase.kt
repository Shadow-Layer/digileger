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
        AssessmentEntity::class,
        AssessmentFindingEntity::class,
        RecommendationEntity::class,
        ApprovalEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
@TypeConverters(LocalConverters::class)
abstract class LocalDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun ledgerRecordDao(): LedgerRecordDao
    abstract fun continuityRecordDao(): ContinuityRecordDao
    abstract fun outboxOperationDao(): OutboxOperationDao
    abstract fun conflictDao(): ConflictDao
    abstract fun assessmentDao(): AssessmentDao
    abstract fun recommendationDao(): RecommendationDao
}
