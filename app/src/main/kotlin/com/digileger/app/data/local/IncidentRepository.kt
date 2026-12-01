package com.digileger.app.data.local

import com.digileger.domain.Incident
import com.digileger.domain.IncidentCauseAssessment
import com.digileger.domain.IncidentRepository
import com.digileger.domain.LedgerRecord
import com.digileger.domain.RecordId
import com.digileger.domain.WorkspaceId

class RoomIncidentRepository(private val database: LocalDatabase) : IncidentRepository {
    override fun save(incident: Incident) {
        require(incident.record.id.value.isNotBlank()) { "Incident identifier is required" }
        require(incident.record.workspaceId.value.isNotBlank()) { "Incident workspace is required" }
        require(incident.report.reportedFailure.isNotBlank()) { "Reported failure is required" }
        require(incident.causeAssessment.explanation.isNotBlank()) { "Incident cause explanation is required" }
        require(incident.createdAtMillis >= 0L && incident.updatedAtMillis >= incident.createdAtMillis) {
            "Incident timestamps are invalid"
        }
        require(incident.reportedByActorId.value.isNotBlank()) { "Incident reporter is required" }

        database.runInTransaction {
            require(database.workspaceDao().find(incident.record.workspaceId.value) != null) {
                "Incident workspace does not exist"
            }
            database.incidentDao().insert(incident.toEntity())
        }
    }

    override fun find(workspaceId: WorkspaceId, incidentId: RecordId): Incident? =
        database.incidentDao().find(workspaceId.value, incidentId.value)?.toDomain()

    override fun incidents(workspaceId: WorkspaceId): List<Incident> =
        database.incidentDao().incidents(workspaceId.value).map(IncidentEntity::toDomain)
}

private fun Incident.toEntity() = IncidentEntity(
    id = record.id.value,
    workspaceId = record.workspaceId.value,
    provenance = record.provenance,
    verification = record.verification,
    freshness = record.freshness,
    state = record.state,
    cause = causeAssessment.cause,
    causeExplanation = causeAssessment.explanation,
    causeProvenance = causeAssessment.provenance,
    causeVerification = causeAssessment.verification,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    reportedByActorId = reportedByActorId.value,
    payload = IncidentPayload.encode(report),
)

private fun IncidentEntity.toDomain() = Incident(
    record = LedgerRecord(
        id = RecordId(id),
        workspaceId = WorkspaceId(workspaceId),
        provenance = provenance,
        verification = verification,
        freshness = freshness,
        state = state,
    ),
    report = IncidentPayload.decode(payload),
    causeAssessment = IncidentCauseAssessment(
        cause = cause,
        explanation = causeExplanation,
        provenance = causeProvenance,
        verification = causeVerification,
    ),
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    reportedByActorId = RecordId(reportedByActorId),
)
