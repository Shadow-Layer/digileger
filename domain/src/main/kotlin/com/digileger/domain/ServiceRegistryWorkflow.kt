package com.digileger.domain

enum class RegistryCriticality { LOW, MEDIUM, HIGH, CRITICAL, UNKNOWN }

data class BusinessFunction(val id: RecordId, val workspaceId: WorkspaceId, val name: String)
data class RegisteredProcess(val id: RecordId, val workspaceId: WorkspaceId, val name: String)
data class RegistryService(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val name: String,
    val category: String,
    val criticality: RegistryCriticality,
    val providerName: String?,
)

data class ServiceRelationship(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val sourceId: RecordId,
    val targetId: RecordId,
    val relationshipKind: ImpactRelationshipKind,
    val verification: Verification,
)

interface ServiceRegistryRepository {
    fun saveFunction(function: BusinessFunction)
    fun saveProcess(process: RegisteredProcess)
    fun saveService(service: RegistryService)
    fun saveRelationship(relationship: ServiceRelationship)
    fun functions(workspaceId: WorkspaceId): List<BusinessFunction>
    fun processes(workspaceId: WorkspaceId): List<RegisteredProcess>
    fun services(workspaceId: WorkspaceId): List<RegistryService>
    fun relationships(workspaceId: WorkspaceId): List<ServiceRelationship>
}

class RegisterIncidentInRegistryUseCase(private val repository: ServiceRegistryRepository) {
    fun registerIncidentService(
        workspaceId: WorkspaceId,
        incident: Incident,
        criticality: RegistryCriticality,
    ): RegistryService {
        require(incident.record.workspaceId == workspaceId) { "Incident belongs to another workspace" }
        require(incident.report.reportedFailure.isNotBlank()) { "Incident report is required" }
        val name = incident.report.providerName?.takeIf(String::isNotBlank)
            ?: if (incident.report.serviceCategory == IncidentServiceCategory.EMAIL) "Email" else "Other service"
        val service = RegistryService(
            id = RecordId("service-${incident.record.id.value}"),
            workspaceId = workspaceId,
            name = name,
            category = if (incident.report.serviceCategory == IncidentServiceCategory.EMAIL) "Email" else "Other",
            criticality = criticality,
            providerName = incident.report.providerName,
        )
        repository.saveService(service)
        return service
    }
}
