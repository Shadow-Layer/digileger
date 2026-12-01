package com.digileger.app.feature.incident

import com.digileger.domain.Incident
import com.digileger.domain.IncidentReport
import com.digileger.domain.IncidentRepository
import com.digileger.domain.IncidentServiceCategory
import com.digileger.domain.RecordId
import com.digileger.domain.WorkspaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executor

class IncidentViewModelTest {
    @Test
    fun saveAcceptsIncompleteReportAndPublishesHandoff() {
        val viewModel = IncidentViewModel(
            repository = InMemoryIncidentRepository(),
            idGenerator = { RecordId("incident-1") },
            clock = { 100L },
            ioExecutor = Executor(Runnable::run),
            uiExecutor = Executor(Runnable::run),
        )
        viewModel.switchWorkspace(WorkspaceId("workspace-a"))
        val accepted = viewModel.save(
            IncidentReport(
                serviceCategory = IncidentServiceCategory.EMAIL,
                reportedFailure = "Email is unavailable",
            ),
        )
        assertTrue(accepted)
        assertEquals(RecordId("incident-1"), viewModel.state.value.savedIncident?.record?.id)
        assertEquals(WorkspaceId("workspace-a"), viewModel.state.value.savedIncident?.record?.workspaceId)
    }

    @Test
    fun saveSurfacesRepositoryFailureWithoutSuccessState() {
        val viewModel = IncidentViewModel(
            repository = InMemoryIncidentRepository().apply { failure = "Local save failed" },
            idGenerator = { RecordId("incident-2") },
            clock = { 100L },
            ioExecutor = Executor(Runnable::run),
            uiExecutor = Executor(Runnable::run),
        )
        viewModel.switchWorkspace(WorkspaceId("workspace-a"))
        assertTrue(
            viewModel.save(
                IncidentReport(
                    serviceCategory = IncidentServiceCategory.EMAIL,
                    reportedFailure = "Email is unavailable",
                ),
            ),
        )
        assertEquals("Local save failed", viewModel.state.value.errorMessage)
        assertEquals(null, viewModel.state.value.savedIncident)
    }

    private class InMemoryIncidentRepository : IncidentRepository {
        var failure: String? = null
        private val incidents = mutableMapOf<Pair<String, String>, Incident>()

        override fun save(incident: Incident) {
            failure?.let { throw IllegalStateException(it) }
            incidents[incident.record.workspaceId.value to incident.record.id.value] = incident
        }

        override fun find(workspaceId: WorkspaceId, incidentId: RecordId): Incident? =
            incidents[workspaceId.value to incidentId.value]

        override fun incidents(workspaceId: WorkspaceId): List<Incident> =
            incidents.filterKeys { it.first == workspaceId.value }.values.toList()
    }
}
