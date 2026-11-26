package com.digileger.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.digileger.domain.Freshness
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.ApprovalDecision
import com.digileger.domain.FindingSeverity
import com.digileger.domain.Provenance
import com.digileger.domain.ReconciliationDecision
import com.digileger.domain.RecommendationStatus
import com.digileger.domain.RecordState
import com.digileger.domain.SyncState
import com.digileger.domain.Verification

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
)

@Entity(
    tableName = "ledger_records",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workspaceId")],
)
data class LedgerRecordEntity(
    val id: String,
    val workspaceId: String,
    val provenance: Provenance,
    val verification: Verification,
    val freshness: Freshness,
    val state: RecordState,
    val kind: String,
    val payload: String,
)

@Entity(
    tableName = "continuity_records",
    primaryKeys = ["workspaceId", "recordId"],
    foreignKeys = [
        ForeignKey(
            entity = LedgerRecordEntity::class,
            parentColumns = ["workspaceId", "id"],
            childColumns = ["workspaceId", "recordId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workspaceId")],
)
data class ContinuityRecordEntity(
    val workspaceId: String,
    val recordId: String,
    @ColumnInfo(name = "last_synchronized_at_millis") val lastSynchronizedAtMillis: Long?,
    val payload: String,
)

data class StoredContinuityRow(
    @androidx.room.Embedded val record: LedgerRecordEntity,
    @ColumnInfo(name = "last_synchronized_at_millis") val lastSynchronizedAtMillis: Long?,
    @ColumnInfo(name = "continuity_payload") val continuityPayload: String,
)

@Entity(
    tableName = "outbox_operations",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workspaceId")],
)
data class OutboxOperationEntity(
    @PrimaryKey val operationId: String,
    val workspaceId: String,
    @ColumnInfo(name = "sync_state") val syncState: SyncState,
    val payload: String,
)

@Entity(
    tableName = "sync_conflicts",
    primaryKeys = ["workspaceId", "conflictId"],
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workspaceId")],
)
data class ConflictEntity(
    val conflictId: String,
    val workspaceId: String,
    val recordId: String,
    @ColumnInfo(name = "local_payload") val localPayload: String,
    @ColumnInfo(name = "remote_payload") val remotePayload: String,
    @ColumnInfo(name = "occurred_at_millis") val occurredAtMillis: Long,
    val resolution: ReconciliationDecision? = null,
    @ColumnInfo(name = "resolved_by") val resolvedBy: String? = null,
    @ColumnInfo(name = "resolved_at_millis") val resolvedAtMillis: Long? = null,
)

class LocalConverters {
    @TypeConverter
    fun approvalDecisionFromStorage(value: String?): ApprovalDecision? = value?.let(ApprovalDecision::valueOf)

    @TypeConverter
    fun approvalDecisionToStorage(value: ApprovalDecision?): String? = value?.name

    @TypeConverter
    fun approvalActorKindFromStorage(value: String): ApprovalActorKind = ApprovalActorKind.valueOf(value)

    @TypeConverter
    fun approvalActorKindToStorage(value: ApprovalActorKind): String = value.name

    @TypeConverter
    fun recommendationStatusFromStorage(value: String): RecommendationStatus =
        RecommendationStatus.valueOf(value)

    @TypeConverter
    fun recommendationStatusToStorage(value: RecommendationStatus): String = value.name

    @TypeConverter
    fun findingSeverityFromStorage(value: String): FindingSeverity = FindingSeverity.valueOf(value)

    @TypeConverter
    fun findingSeverityToStorage(value: FindingSeverity): String = value.name

    @TypeConverter
    fun provenanceFromStorage(value: String): Provenance = Provenance.valueOf(value)

    @TypeConverter
    fun provenanceToStorage(value: Provenance): String = value.name

    @TypeConverter
    fun verificationFromStorage(value: String): Verification = Verification.valueOf(value)

    @TypeConverter
    fun verificationToStorage(value: Verification): String = value.name

    @TypeConverter
    fun freshnessFromStorage(value: String): Freshness = Freshness.valueOf(value)

    @TypeConverter
    fun freshnessToStorage(value: Freshness): String = value.name

    @TypeConverter
    fun recordStateFromStorage(value: String): RecordState = RecordState.valueOf(value)

    @TypeConverter
    fun recordStateToStorage(value: RecordState): String = value.name

    @TypeConverter
    fun syncStateFromStorage(value: String): SyncState = SyncState.valueOf(value)

    @TypeConverter
    fun syncStateToStorage(value: SyncState): String = value.name

    @TypeConverter
    fun reconciliationDecisionFromStorage(value: String?): ReconciliationDecision? =
        value?.let(ReconciliationDecision::valueOf)

    @TypeConverter
    fun reconciliationDecisionToStorage(value: ReconciliationDecision?): String? = value?.name
}
