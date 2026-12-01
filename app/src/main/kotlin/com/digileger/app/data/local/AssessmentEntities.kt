package com.digileger.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.ApprovalDecision
import com.digileger.domain.EvidenceStatus
import com.digileger.domain.FindingSeverity
import com.digileger.domain.Freshness
import com.digileger.domain.Provenance
import com.digileger.domain.RecommendationStatus
import com.digileger.domain.RecordState
import com.digileger.domain.Verification

@Entity(
    tableName = "assessments",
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
data class AssessmentEntity(
    val id: String,
    val workspaceId: String,
    val title: String,
    val createdAtMillis: Long,
)

@Entity(
    tableName = "incident_assessment_links",
    primaryKeys = ["workspaceId", "assessmentId"],
    foreignKeys = [
        ForeignKey(
            entity = AssessmentEntity::class,
            parentColumns = ["workspaceId", "id"],
            childColumns = ["workspaceId", "assessmentId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = IncidentEntity::class,
            parentColumns = ["workspaceId", "id"],
            childColumns = ["workspaceId", "incidentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["workspaceId", "incidentId"])],
)
data class IncidentAssessmentLinkEntity(
    val workspaceId: String,
    val assessmentId: String,
    val incidentId: String,
)

@Entity(
    tableName = "assessment_findings",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AssessmentEntity::class,
            parentColumns = ["workspaceId", "id"],
            childColumns = ["workspaceId", "assessmentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workspaceId"), Index(value = ["workspaceId", "assessmentId"])],
)
data class AssessmentFindingEntity(
    val id: String,
    val workspaceId: String,
    val assessmentId: String?,
    val provenance: Provenance,
    val verification: Verification,
    val freshness: Freshness,
    val state: RecordState,
    val title: String,
    val description: String,
    val severity: FindingSeverity,
    val evidenceIds: String,
    val evidenceStatuses: String,
    val unknownData: String,
    val linkedLedgerRecordIds: String,
)

@Entity(
    tableName = "recommendations",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AssessmentEntity::class,
            parentColumns = ["workspaceId", "id"],
            childColumns = ["workspaceId", "assessmentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workspaceId"), Index(value = ["workspaceId", "assessmentId"])],
)
data class RecommendationEntity(
    val id: String,
    val workspaceId: String,
    val assessmentId: String?,
    val provenance: Provenance,
    val verification: Verification,
    val freshness: Freshness,
    val recordState: RecordState,
    val title: String,
    val description: String,
    val findingIds: String,
    val decision: ApprovalDecision?,
    val status: RecommendationStatus,
)

@Entity(
    tableName = "approval_records",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = RecommendationEntity::class,
            parentColumns = ["workspaceId", "id"],
            childColumns = ["workspaceId", "targetId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workspaceId"), Index(value = ["workspaceId", "targetId"])],
)
data class ApprovalEntity(
    val id: String,
    val workspaceId: String,
    val targetId: String,
    val decision: ApprovalDecision,
    val actorId: String,
    val actorKind: ApprovalActorKind,
    val createdAtMillis: Long,
)
