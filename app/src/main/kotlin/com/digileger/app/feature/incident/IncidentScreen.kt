package com.digileger.app.feature.incident

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.digileger.domain.IncidentReport
import com.digileger.domain.IncidentServiceCategory
import com.digileger.domain.WorkspaceId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentScreen(
    workspaceId: WorkspaceId?,
    viewModel: IncidentViewModel,
    onContinueToAssessment: (com.digileger.domain.RecordId) -> Unit,
    onBack: () -> Unit,
) {
    var reportedFailure by remember { mutableStateOf("") }
    var providerName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(IncidentServiceCategory.EMAIL) }
    val state by viewModel.state.collectAsState()

    LaunchedEffect(workspaceId) { viewModel.switchWorkspace(workspaceId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Report a disruption") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Start with only the information needed to assess the disruption.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = {
                category = if (category == IncidentServiceCategory.EMAIL) {
                    IncidentServiceCategory.OTHER
                } else {
                    IncidentServiceCategory.EMAIL
                }
            }) {
                Text(if (category == IncidentServiceCategory.EMAIL) "Email service" else "Other service")
            }
            OutlinedTextField(
                value = providerName,
                onValueChange = { providerName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Provider name (optional)") },
                singleLine = true,
            )
            OutlinedTextField(
                value = reportedFailure,
                onValueChange = { reportedFailure = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("What is failing?") },
                minLines = 3,
            )
            state.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            state.savedIncident?.let { incident ->
                Text(
                    "Provisional assessment: ${incident.causeAssessment.cause}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(incident.causeAssessment.explanation)
                Text("This is proposed information, not a verified cause.")
                Button(onClick = { onContinueToAssessment(incident.record.id) }) {
                    Text("Continue to impact assessment")
                }
            } ?: Button(
                onClick = {
                    val report = IncidentReport(
                        serviceCategory = category,
                        providerName = providerName.takeIf(String::isNotBlank),
                        reportedFailure = reportedFailure,
                    )
                    viewModel.updateReport(report)
                    viewModel.save(report)
                },
                enabled = !state.isSaving && workspaceId != null,
            ) {
                Text(if (state.isSaving) "Saving..." else "Save incident")
            }
            if (state.followUpQuestions.isNotEmpty()) {
                Text(
                    "Missing information will be asked during follow-up assessment.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
