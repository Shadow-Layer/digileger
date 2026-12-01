package com.digileger.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.digileger.domain.ContingencyTaskStatus
import com.digileger.domain.ImpactProposalStatus
import com.digileger.domain.ImpactRelationshipKind
import com.digileger.domain.PreparationPlanStatus
import com.digileger.domain.ProposalApprovalStatus
import com.digileger.domain.ReadinessStatus
import com.digileger.domain.RecoveryOptionType
import com.digileger.domain.RegistryCriticality
import com.digileger.domain.Verification

@Entity(
    tableName = "impact_proposals",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(
        entity = WorkspaceEntity::class,
        parentColumns = ["id"],
        childColumns = ["workspaceId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("workspaceId"), Index("incidentId")],
)
data class ImpactProposalEntity(
    val id: String,
    val workspaceId: String,
    val incidentId: String?,
    val functionName: String,
    val processName: String?,
    val relationshipKind: ImpactRelationshipKind,
    val explanation: String,
    val verification: Verification,
    val status: ImpactProposalStatus,
    val editedName: String?,
)

@Entity(
    tableName = "recovery_options",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(
        entity = WorkspaceEntity::class,
        parentColumns = ["id"],
        childColumns = ["workspaceId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("workspaceId"), Index("incidentId")],
)
data class RecoveryOptionEntity(
    val id: String,
    val workspaceId: String,
    val incidentId: String?,
    val type: RecoveryOptionType,
    val providerName: String?,
    val problemAddressed: String,
    val proposedSolution: String,
    val payload: String,
    val status: ProposalApprovalStatus,
)

@Entity(
    tableName = "contingency_tasks",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(
        entity = WorkspaceEntity::class,
        parentColumns = ["id"],
        childColumns = ["workspaceId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("workspaceId"), Index("planId")],
)
data class ContingencyTaskEntity(
    val id: String,
    val workspaceId: String,
    val planId: String,
    val description: String,
    val owner: String?,
    val payload: String,
    val status: ContingencyTaskStatus,
)

@Entity(
    tableName = "contingency_task_approvals",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(
        entity = WorkspaceEntity::class,
        parentColumns = ["id"],
        childColumns = ["workspaceId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("workspaceId"), Index("taskId")],
)
data class ContingencyTaskApprovalEntity(
    val id: String,
    val workspaceId: String,
    val taskId: String,
    val actorId: String,
    val decision: com.digileger.domain.ApprovalDecision,
    val createdAtMillis: Long,
)

@Entity(tableName = "business_functions",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(entity = WorkspaceEntity::class, parentColumns = ["id"], childColumns = ["workspaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("workspaceId")])
data class BusinessFunctionEntity(val id: String, val workspaceId: String, val name: String)

@Entity(tableName = "registered_processes",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(entity = WorkspaceEntity::class, parentColumns = ["id"], childColumns = ["workspaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("workspaceId")])
data class RegisteredProcessEntity(val id: String, val workspaceId: String, val name: String)

@Entity(tableName = "registry_services",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(entity = WorkspaceEntity::class, parentColumns = ["id"], childColumns = ["workspaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("workspaceId")])
data class RegistryServiceEntity(
    val id: String,
    val workspaceId: String,
    val name: String,
    val category: String,
    val criticality: RegistryCriticality,
    val providerName: String?,
)

@Entity(tableName = "service_relationships",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(entity = WorkspaceEntity::class, parentColumns = ["id"], childColumns = ["workspaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("workspaceId"), Index("sourceId"), Index("targetId")])
data class ServiceRelationshipEntity(
    val id: String,
    val workspaceId: String,
    val sourceId: String,
    val targetId: String,
    val relationshipKind: ImpactRelationshipKind,
    val verification: Verification,
)

@Entity(tableName = "contingency_plans",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(entity = WorkspaceEntity::class, parentColumns = ["id"], childColumns = ["workspaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("workspaceId"), Index("serviceId")])
data class ContingencyPlanEntity(
    val id: String,
    val workspaceId: String,
    val serviceId: String,
    val failureScenario: String,
    val payload: String,
    val priorityScore: Int,
    val status: PreparationPlanStatus,
)

@Entity(tableName = "contingency_readiness",
    primaryKeys = ["workspaceId", "id"],
    foreignKeys = [ForeignKey(entity = WorkspaceEntity::class, parentColumns = ["id"], childColumns = ["workspaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("workspaceId"), Index("planId")])
data class ContingencyReadinessEntity(
    val id: String,
    val workspaceId: String,
    val planId: String,
    val status: ReadinessStatus,
    val preparationStatus: ContingencyTaskStatus,
    val verificationStatus: String,
    val verificationDateMillis: Long?,
    val reviewDueAtMillis: Long?,
    val responsiblePerson: String?,
    val payload: String,
)
