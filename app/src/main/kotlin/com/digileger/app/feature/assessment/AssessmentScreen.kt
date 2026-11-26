package com.digileger.app.feature.assessment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.digileger.domain.ApprovalDecision
import com.digileger.domain.FindingSeverity
import com.digileger.domain.RecordId
import com.digileger.domain.RecommendationStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentScreen(
    state: AssessmentUiState,
    viewModel: AssessmentViewModel,
    onBack: () -> Unit,
) {
    var assessmentTitle by remember { mutableStateOf("") }
    var findingTitle by remember { mutableStateOf("") }
    var findingDescription by remember { mutableStateOf("") }
    var evidenceIds by remember { mutableStateOf("") }
    var unknownData by remember { mutableStateOf("") }
    var recommendationTitle by remember { mutableStateOf("") }
    var recommendationDescription by remember { mutableStateOf("") }
    var selectedFindingIds by remember(state.activeAssessment?.id) { mutableStateOf(emptySet<RecordId>()) }
    var severity by remember { mutableStateOf(FindingSeverity.MEDIUM) }
    var severityMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Assessment") },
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
                "Record findings, link evidence, and review recommendations before generating a plan.",
                style = MaterialTheme.typography.bodyMedium,
            )
            state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.noticeMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            if (state.activeAssessment == null) {
                OutlinedTextField(
                    value = assessmentTitle,
                    onValueChange = { assessmentTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Assessment title") },
                    singleLine = true,
                )
                Button(onClick = {
                    if (viewModel.createAssessment(assessmentTitle)) assessmentTitle = ""
                }) { Text("Start assessment") }
                if (state.assessments.isNotEmpty()) {
                    Text("Previous assessments", style = MaterialTheme.typography.titleMedium)
                    state.assessments.forEach { assessment ->
                        OutlinedButton(onClick = { viewModel.selectAssessment(assessment.id) }) {
                            Text(assessment.title)
                        }
                    }
                }
            } else {
                Text(state.activeAssessment.title, style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = assessmentTitle,
                    onValueChange = { assessmentTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("New assessment title") },
                    singleLine = true,
                )
                OutlinedButton(onClick = {
                    if (viewModel.createAssessment(assessmentTitle)) assessmentTitle = ""
                }) { Text("Start another assessment") }
                if (state.assessments.size > 1) {
                    Text("Assessment history", style = MaterialTheme.typography.titleMedium)
                    state.assessments.filter { it.id != state.activeAssessment.id }.forEach { assessment ->
                        TextButton(onClick = { viewModel.selectAssessment(assessment.id) }) {
                            Text("Open ${assessment.title}")
                        }
                    }
                }

                Text("Findings", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = findingTitle,
                    onValueChange = { findingTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Finding") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = findingDescription,
                    onValueChange = { findingDescription = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Description") },
                    minLines = 2,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Severity: ${severity.name}")
                    TextButton(onClick = { severityMenuExpanded = true }) { Text("Change") }
                    DropdownMenu(
                        expanded = severityMenuExpanded,
                        onDismissRequest = { severityMenuExpanded = false },
                    ) {
                        FindingSeverity.entries.forEach { value ->
                            DropdownMenuItem(
                                text = { Text(value.name) },
                                onClick = {
                                    severity = value
                                    severityMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = evidenceIds,
                    onValueChange = { evidenceIds = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Evidence / ledger IDs (comma-separated)") },
                    supportingText = { Text("Unknown IDs are retained and shown as missing evidence.") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = unknownData,
                    onValueChange = { unknownData = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Unknown or unverified information") },
                    minLines = 2,
                )
                Button(onClick = {
                    val ids = evidenceIds.split(',').map(String::trim).filter(String::isNotEmpty).map(::RecordId)
                    if (viewModel.createFinding(
                            title = findingTitle,
                            description = findingDescription,
                            severity = severity,
                            evidenceIds = ids,
                            unknownData = unknownData.lines(),
                        )
                    ) {
                        findingTitle = ""
                        findingDescription = ""
                        evidenceIds = ""
                        unknownData = ""
                    }
                }) { Text("Save finding") }

                state.findings.forEach { finding ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(finding.title, style = MaterialTheme.typography.titleMedium)
                            Text("${finding.severity} · ${finding.record.verification}")
                            if (finding.description.isNotBlank()) Text(finding.description)
                            finding.evidenceIds.forEach { id ->
                                Text("Evidence ${id.value} · ${finding.evidenceStatuses[id] ?: "UNKNOWN"}")
                            }
                            finding.unknownData.forEach { Text("Unknown: $it") }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = finding.record.id in selectedFindingIds,
                                    onCheckedChange = { checked ->
                                        selectedFindingIds = if (checked) {
                                            selectedFindingIds + finding.record.id
                                        } else {
                                            selectedFindingIds - finding.record.id
                                        }
                                    },
                                )
                                Text("Link to recommendation")
                            }
                        }
                    }
                }

                Text("Recommendations", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = recommendationTitle,
                    onValueChange = { recommendationTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Recommendation") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = recommendationDescription,
                    onValueChange = { recommendationDescription = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Proposed action") },
                    minLines = 2,
                )
                Button(
                    onClick = {
                        if (viewModel.createRecommendation(
                                recommendationTitle,
                                recommendationDescription,
                                selectedFindingIds.toList(),
                            )
                        ) {
                            recommendationTitle = ""
                            recommendationDescription = ""
                            selectedFindingIds = emptySet()
                        }
                    },
                    enabled = selectedFindingIds.isNotEmpty(),
                ) { Text("Submit for human review") }
                Text(
                    "AI and system-generated content can propose actions but cannot approve them.",
                    style = MaterialTheme.typography.bodySmall,
                )

                state.recommendations.forEach { recommendation ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(recommendation.title, style = MaterialTheme.typography.titleMedium)
                            Text("${recommendation.status} · ${recommendation.record.provenance}")
                            if (recommendation.description.isNotBlank()) Text(recommendation.description)
                            Text(
                                "Findings: " +
                                    recommendation.findingIds.joinToString { id ->
                                        state.findings.firstOrNull { it.record.id == id }?.title ?: id.value
                                    },
                            )
                            if (recommendation.status == RecommendationStatus.PROPOSED ||
                                recommendation.status == RecommendationStatus.DEFERRED
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = {
                                        viewModel.reviewRecommendation(recommendation.record.id, ApprovalDecision.APPROVE)
                                    }) { Text("Approve") }
                                    TextButton(onClick = {
                                        viewModel.reviewRecommendation(recommendation.record.id, ApprovalDecision.REJECT)
                                    }) { Text("Reject") }
                                    TextButton(onClick = {
                                        viewModel.reviewRecommendation(recommendation.record.id, ApprovalDecision.DEFER)
                                    }) { Text("Defer") }
                                }
                            } else {
                                Text("Decision recorded: ${recommendation.decision}")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Button(onClick = { viewModel.generateDocument() }) {
                    Text("Generate implementation document")
                }
                state.document?.let { document ->
                    Text("Implementation document", style = MaterialTheme.typography.titleLarge)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(document, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}
