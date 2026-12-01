package com.digileger.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidentWorkflowTest {
    private val workspaceId = WorkspaceId("workspace-a")

    @Test
    fun createIncidentAcceptsIncompleteReportAndPreservesUnknownAnswers() {
        val report = emailReport()

        assertNull(report.providerName)
        assertNull(report.approximateStartTimeMillis)
        assertEquals(AffectedUserScope.UNKNOWN, report.affectedUserScope)
        assertEquals(FindingSeverity.UNKNOWN, report.severity)
        assertNull(report.affectedActivities)
        assertNull(report.otherInternetServicesAvailable)
        assertEquals(IncidentIntermittency.UNKNOWN, report.intermittency)
        assertNull(report.sameAccountWorksOnAnotherDevice)
        assertNull(report.diagnosticClues)
    }

    @Test
    fun causeClassifierIdentifiesNetworkProviderAccountConfigurationAndDeviceSignals() {
        val examples = listOf(
            emailReport(
                affectedUserScope = AffectedUserScope.SINGLE_USER,
                otherInternetServicesAvailable = false,
            ) to IncidentCause.NETWORK,
            emailReport(
                affectedUserScope = AffectedUserScope.MULTIPLE_USERS,
                otherInternetServicesAvailable = true,
            ) to IncidentCause.PROVIDER_WIDE,
            emailReport(
                diagnosticClues = listOf(IncidentDiagnosticClue.AUTHENTICATION_ERROR),
            ) to IncidentCause.ACCOUNT_AUTHENTICATION,
            emailReport(
                diagnosticClues = listOf(IncidentDiagnosticClue.RECENT_CONFIGURATION_CHANGE),
            ) to IncidentCause.CONFIGURATION,
            emailReport(
                affectedUserScope = AffectedUserScope.SINGLE_USER,
                otherInternetServicesAvailable = true,
                sameAccountWorksOnAnotherDevice = true,
            ) to IncidentCause.DEVICE_SPECIFIC,
        )

        examples.forEach { (report, expectedCause) ->
            val result = ClassifyIncidentCauseUseCase().execute(report)

            assertEquals(expectedCause, result.cause)
            assertTrue(result.explanation.isNotBlank())
            assertEquals(Provenance.SYSTEM, result.provenance)
            assertEquals(Verification.PROPOSED, result.verification)
        }
    }

    @Test
    fun causeClassifierReturnsUnknownForSkippedOrContradictorySignals() {
        val examples = listOf(
            emailReport(),
            emailReport(
                affectedUserScope = AffectedUserScope.MULTIPLE_USERS,
                otherInternetServicesAvailable = false,
            ),
            emailReport(
                otherInternetServicesAvailable = false,
                diagnosticClues = listOf(IncidentDiagnosticClue.AUTHENTICATION_ERROR),
            ),
            emailReport(
                diagnosticClues = listOf(
                    IncidentDiagnosticClue.AUTHENTICATION_ERROR,
                    IncidentDiagnosticClue.RECENT_CONFIGURATION_CHANGE,
                ),
            ),
        )

        examples.forEach { report ->
            val result = ClassifyIncidentCauseUseCase().execute(report)

            assertEquals(IncidentCause.UNKNOWN, result.cause)
            assertTrue(result.explanation.isNotBlank())
            assertEquals(Verification.PROPOSED, result.verification)
        }
    }

    @Test
    fun followUpQuestionsIncludeOnlyRelevantMissingAnswers() {
        val initialQuestions = IncidentFollowUpSelector.questions(emailReport())

        assertTrue(IncidentFollowUpQuestion.APPROXIMATE_START_TIME in initialQuestions)
        assertTrue(IncidentFollowUpQuestion.AFFECTED_USER_SCOPE in initialQuestions)
        assertTrue(IncidentFollowUpQuestion.SEVERITY in initialQuestions)
        assertTrue(IncidentFollowUpQuestion.AFFECTED_ACTIVITIES in initialQuestions)
        assertTrue(IncidentFollowUpQuestion.OTHER_INTERNET_SERVICES in initialQuestions)
        assertTrue(IncidentFollowUpQuestion.INTERMITTENCY in initialQuestions)
        assertTrue(IncidentFollowUpQuestion.SAME_ACCOUNT_OTHER_DEVICE !in initialQuestions)

        val targetedQuestions = IncidentFollowUpSelector.questions(
            emailReport(
                affectedUserScope = AffectedUserScope.SINGLE_USER,
                otherInternetServicesAvailable = true,
                severity = FindingSeverity.HIGH,
                affectedActivities = listOf("Customer enquiries"),
                intermittency = IncidentIntermittency.INTERMITTENT,
            ),
        )

        assertTrue(IncidentFollowUpQuestion.SAME_ACCOUNT_OTHER_DEVICE in targetedQuestions)
        assertTrue(IncidentFollowUpQuestion.AFFECTED_USER_SCOPE !in targetedQuestions)
        assertTrue(IncidentFollowUpQuestion.SEVERITY !in targetedQuestions)
    }

    @Test
    fun createIncidentRejectsBlankWorkspaceAndFailureDescription() {
        val repository = InMemoryIncidentRepository()
        val useCase = createUseCase(repository)

        assertRejected { useCase.execute(WorkspaceId(" "), emailReport()) }
        assertRejected { useCase.execute(workspaceId, emailReport(reportedFailure = "  ")) }
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun createIncidentSetsProposedSystemCauseAndTimestamps() {
        val repository = InMemoryIncidentRepository()
        val report = emailReport(
            providerName = "Mail provider A",
            reportedFailure = "Primary mail is unavailable",
        )

        val incident = createUseCase(repository).execute(workspaceId, report)

        assertEquals(report, incident.report)
        assertEquals(RecordId("incident-1"), incident.record.id)
        assertEquals(workspaceId, incident.record.workspaceId)
        assertEquals(Provenance.USER, incident.record.provenance)
        assertEquals(Verification.UNVERIFIED, incident.record.verification)
        assertEquals(Freshness.UNKNOWN, incident.record.freshness)
        assertEquals(RecordState.ACTIVE, incident.record.state)
        assertEquals(RecordId("local-device-user"), incident.reportedByActorId)
        assertEquals(1234L, incident.createdAtMillis)
        assertEquals(1234L, incident.updatedAtMillis)
        assertEquals(IncidentCause.UNKNOWN, incident.causeAssessment.cause)
        assertEquals(Provenance.SYSTEM, incident.causeAssessment.provenance)
        assertEquals(Verification.PROPOSED, incident.causeAssessment.verification)
        assertEquals(incident, repository.saved.single())
    }

    private fun createUseCase(repository: InMemoryIncidentRepository) = CreateIncidentUseCase(
        repository = repository,
        idGenerator = { RecordId("incident-1") },
        clock = { 1234L },
    )

    private fun emailReport(
        serviceCategory: IncidentServiceCategory = IncidentServiceCategory.EMAIL,
        providerName: String? = null,
        reportedFailure: String = "Primary email is failing",
        approximateStartTimeMillis: Long? = null,
        affectedUserScope: AffectedUserScope = AffectedUserScope.UNKNOWN,
        affectedUserDetails: String? = null,
        severity: FindingSeverity = FindingSeverity.UNKNOWN,
        affectedActivities: List<String>? = null,
        otherInternetServicesAvailable: Boolean? = null,
        intermittency: IncidentIntermittency = IncidentIntermittency.UNKNOWN,
        sameAccountWorksOnAnotherDevice: Boolean? = null,
        diagnosticClues: List<IncidentDiagnosticClue>? = null,
    ) = IncidentReport(
        serviceCategory = serviceCategory,
        providerName = providerName,
        reportedFailure = reportedFailure,
        approximateStartTimeMillis = approximateStartTimeMillis,
        affectedUserScope = affectedUserScope,
        affectedUserDetails = affectedUserDetails,
        severity = severity,
        affectedActivities = affectedActivities,
        otherInternetServicesAvailable = otherInternetServicesAvailable,
        intermittency = intermittency,
        sameAccountWorksOnAnotherDevice = sameAccountWorksOnAnotherDevice,
        diagnosticClues = diagnosticClues,
    )

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Invalid incident report should be rejected")
        } catch (_: IllegalArgumentException) {
            Unit
        }
    }
}

private class InMemoryIncidentRepository : IncidentRepository {
    val saved = mutableListOf<Incident>()

    override fun save(incident: Incident) {
        saved += incident
    }

    override fun find(workspaceId: WorkspaceId, incidentId: RecordId): Incident? =
        saved.firstOrNull { it.record.workspaceId == workspaceId && it.record.id == incidentId }

    override fun incidents(workspaceId: WorkspaceId): List<Incident> =
        saved.filter { it.record.workspaceId == workspaceId }
}
