package com.digileger.domain

import java.util.UUID

enum class IncidentServiceCategory { EMAIL, OTHER }
enum class AffectedUserScope { SINGLE_USER, MULTIPLE_USERS, UNKNOWN }
enum class IncidentIntermittency { INTERMITTENT, COMPLETE, UNKNOWN }
enum class IncidentDiagnosticClue { AUTHENTICATION_ERROR, RECENT_CONFIGURATION_CHANGE }
enum class IncidentCause {
    PROVIDER_WIDE,
    ACCOUNT_AUTHENTICATION,
    CONFIGURATION,
    NETWORK,
    DEVICE_SPECIFIC,
    UNKNOWN,
}

enum class IncidentFollowUpQuestion {
    APPROXIMATE_START_TIME,
    AFFECTED_USER_SCOPE,
    AFFECTED_USER_DETAILS,
    SEVERITY,
    AFFECTED_ACTIVITIES,
    OTHER_INTERNET_SERVICES,
    INTERMITTENCY,
    DIAGNOSTIC_CLUES,
    SAME_ACCOUNT_OTHER_DEVICE,
}

data class IncidentReport(
    val serviceCategory: IncidentServiceCategory,
    val providerName: String? = null,
    val reportedFailure: String,
    val approximateStartTimeMillis: Long? = null,
    val affectedUserScope: AffectedUserScope = AffectedUserScope.UNKNOWN,
    val affectedUserDetails: String? = null,
    val severity: FindingSeverity = FindingSeverity.UNKNOWN,
    val affectedActivities: List<String>? = null,
    val otherInternetServicesAvailable: Boolean? = null,
    val intermittency: IncidentIntermittency = IncidentIntermittency.UNKNOWN,
    val sameAccountWorksOnAnotherDevice: Boolean? = null,
    val diagnosticClues: List<IncidentDiagnosticClue>? = null,
)

data class IncidentCauseAssessment(
    val cause: IncidentCause,
    val explanation: String,
    val provenance: Provenance = Provenance.SYSTEM,
    val verification: Verification = Verification.PROPOSED,
)

data class Incident(
    val record: LedgerRecord,
    val report: IncidentReport,
    val causeAssessment: IncidentCauseAssessment,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val reportedByActorId: RecordId,
)

interface IncidentRepository {
    fun save(incident: Incident)
    fun find(workspaceId: WorkspaceId, incidentId: RecordId): Incident?
    fun incidents(workspaceId: WorkspaceId): List<Incident>
}

object IncidentFollowUpSelector {
    fun questions(report: IncidentReport): List<IncidentFollowUpQuestion> =
        buildList {
            if (report.approximateStartTimeMillis == null) {
                add(IncidentFollowUpQuestion.APPROXIMATE_START_TIME)
            }
            if (report.affectedUserScope == AffectedUserScope.UNKNOWN) {
                add(IncidentFollowUpQuestion.AFFECTED_USER_SCOPE)
            } else if (report.affectedUserDetails.isNullOrBlank()) {
                add(IncidentFollowUpQuestion.AFFECTED_USER_DETAILS)
            }
            if (report.severity == FindingSeverity.UNKNOWN) add(IncidentFollowUpQuestion.SEVERITY)
            if (report.affectedActivities == null) add(IncidentFollowUpQuestion.AFFECTED_ACTIVITIES)
            if (report.otherInternetServicesAvailable == null) {
                add(IncidentFollowUpQuestion.OTHER_INTERNET_SERVICES)
            }
            if (report.intermittency == IncidentIntermittency.UNKNOWN) {
                add(IncidentFollowUpQuestion.INTERMITTENCY)
            }
            if (report.otherInternetServicesAvailable != false && report.diagnosticClues == null) {
                add(IncidentFollowUpQuestion.DIAGNOSTIC_CLUES)
            }
            if (
                report.affectedUserScope == AffectedUserScope.SINGLE_USER &&
                report.otherInternetServicesAvailable == true &&
                report.sameAccountWorksOnAnotherDevice == null &&
                report.diagnosticClues.orEmpty().isEmpty()
            ) {
                add(IncidentFollowUpQuestion.SAME_ACCOUNT_OTHER_DEVICE)
            }
        }
}

class ClassifyIncidentCauseUseCase {
    fun execute(report: IncidentReport): IncidentCauseAssessment {
        val clues = report.diagnosticClues.orEmpty().toSet()
        val cause = when {
            report.otherInternetServicesAvailable == false &&
                (report.affectedUserScope == AffectedUserScope.MULTIPLE_USERS || clues.isNotEmpty()) ->
                IncidentCause.UNKNOWN
            report.otherInternetServicesAvailable == false -> IncidentCause.NETWORK
            clues.size > 1 -> IncidentCause.UNKNOWN
            IncidentDiagnosticClue.AUTHENTICATION_ERROR in clues ->
                IncidentCause.ACCOUNT_AUTHENTICATION
            IncidentDiagnosticClue.RECENT_CONFIGURATION_CHANGE in clues ->
                IncidentCause.CONFIGURATION
            report.affectedUserScope == AffectedUserScope.MULTIPLE_USERS &&
                report.otherInternetServicesAvailable == true ->
                IncidentCause.PROVIDER_WIDE
            report.affectedUserScope == AffectedUserScope.SINGLE_USER &&
                report.otherInternetServicesAvailable == true &&
                report.sameAccountWorksOnAnotherDevice == true ->
                IncidentCause.DEVICE_SPECIFIC
            else -> IncidentCause.UNKNOWN
        }

        return IncidentCauseAssessment(cause, cause.explanation())
    }

    private fun IncidentCause.explanation(): String = when (this) {
        IncidentCause.PROVIDER_WIDE ->
            "Multiple users report the service failure while other internet services work; provider-wide impact is possible."
        IncidentCause.ACCOUNT_AUTHENTICATION ->
            "An authentication error was reported; account or sign-in failure is possible."
        IncidentCause.CONFIGURATION ->
            "A recent configuration change was reported; a configuration issue is possible."
        IncidentCause.NETWORK ->
            "Other internet services are also unavailable; network connectivity may be involved."
        IncidentCause.DEVICE_SPECIFIC ->
            "The same account works on another device; a device-specific issue is possible."
        IncidentCause.UNKNOWN ->
            "The available information does not distinguish a likely cause; further checks are needed."
    }
}

class CreateIncidentUseCase(
    private val repository: IncidentRepository,
    private val idGenerator: () -> RecordId = { RecordId(UUID.randomUUID().toString()) },
    private val clock: () -> Long = System::currentTimeMillis,
    private val actorId: RecordId = RecordId("local-device-user"),
) {
    fun execute(workspaceId: WorkspaceId, report: IncidentReport): Incident {
        require(workspaceId.value.isNotBlank()) { "Incident workspace is required" }
        require(report.reportedFailure.isNotBlank()) { "Reported failure is required" }

        val now = clock()
        require(now >= 0L) { "Incident timestamp must not be negative" }
        report.approximateStartTimeMillis?.let {
            require(it >= 0L) { "Approximate start time must not be negative" }
        }
        require(actorId.value.isNotBlank()) { "Incident reporter is required" }

        val normalizedReport = report.copy(
            providerName = report.providerName?.trim()?.takeIf(String::isNotEmpty),
            reportedFailure = report.reportedFailure.trim(),
            affectedUserDetails = report.affectedUserDetails?.trim()?.takeIf(String::isNotEmpty),
            affectedActivities = report.affectedActivities?.map(String::trim)?.filter(String::isNotEmpty),
            diagnosticClues = report.diagnosticClues?.distinct(),
        )
        val incidentId = idGenerator().also {
            require(it.value.isNotBlank()) { "Incident identifier is required" }
        }
        val incident = Incident(
            record = LedgerRecord(
                id = incidentId,
                workspaceId = workspaceId,
                provenance = Provenance.USER,
                verification = Verification.UNVERIFIED,
                freshness = Freshness.UNKNOWN,
                state = RecordState.ACTIVE,
            ),
            report = normalizedReport,
            causeAssessment = ClassifyIncidentCauseUseCase().execute(normalizedReport),
            createdAtMillis = now,
            updatedAtMillis = now,
            reportedByActorId = actorId,
        )
        repository.save(incident)
        return incident
    }
}
