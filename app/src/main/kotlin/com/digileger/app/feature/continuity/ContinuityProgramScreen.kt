package com.digileger.app.feature.continuity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.digileger.domain.RecordId
import com.digileger.domain.RegistryCriticality

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContinuityProgramScreen(
    state: ContinuityProgramUiState,
    viewModel: ContinuityProgramViewModel,
    onBack: () -> Unit,
) {
    var serviceName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Email") }
    var providerName by remember { mutableStateOf("") }
    var taskDescription by remember { mutableStateOf("") }
    var taskOwner by remember { mutableStateOf("") }
    var verification by remember { mutableStateOf("") }
    var prerequisite by remember { mutableStateOf("") }
    var alternativeProvider by remember { mutableStateOf("") }
    var alternativeProblem by remember { mutableStateOf("") }
    var alternativeSolution by remember { mutableStateOf("") }
    var alternativeVerification by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Continuity program") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.errorMessage?.let { Text(it) }
            Text("Potential impacts")
            state.impacts.forEach { impact ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(impact.functionName)
                        Text(impact.explanation)
                        Text("${impact.status} · ${impact.verification}")
                        if (impact.status == com.digileger.domain.ImpactProposalStatus.PROPOSED) {
                            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.reviewImpact(impact.id, true) }) { Text("Confirm") }
                                TextButton(onClick = { viewModel.reviewImpact(impact.id, false) }) { Text("Reject") }
                            }
                        }
                    }
                }
            }
            Text("Recovery alternatives")
            OutlinedTextField(alternativeProvider, { alternativeProvider = it }, modifier = Modifier.fillMaxWidth(), label = { Text("User-entered alternative provider") })
            OutlinedTextField(alternativeProblem, { alternativeProblem = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Problem addressed") })
            OutlinedTextField(alternativeSolution, { alternativeSolution = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Proposed workaround or solution") })
            OutlinedTextField(alternativeVerification, { alternativeVerification = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Verification step") })
            Button(onClick = {
                if (viewModel.addAlternative(
                        alternativeProvider,
                        alternativeProblem,
                        alternativeSolution,
                        alternativeVerification,
                    )
                ) {
                    alternativeProvider = ""
                    alternativeProblem = ""
                    alternativeSolution = ""
                    alternativeVerification = ""
                }
            }) { Text("Add alternative proposal") }
            state.recoveries.forEach { recovery ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(recovery.providerName ?: "Operational workaround")
                        Text(recovery.problemAddressed)
                        Text(recovery.proposedSolution)
                        Text("Status: ${recovery.status}")
                    }
                }
            }
            Text("Permanent services")
            OutlinedTextField(serviceName, { serviceName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Service name") })
            OutlinedTextField(category, { category = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Category") })
            OutlinedTextField(providerName, { providerName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("User-entered provider (optional)") })
            Button(onClick = {
                if (viewModel.registerService(serviceName, category, providerName, RegistryCriticality.HIGH)) serviceName = ""
            }) { Text("Register service") }
            state.services.forEach { service ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(service.name)
                        Text("${service.category} · ${service.criticality}")
                        service.providerName?.let { Text("Provider: $it") }
                    }
                }
            }

            Text("Preparation tasks")
            OutlinedTextField(taskDescription, { taskDescription = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Task description") })
            OutlinedTextField(taskOwner, { taskOwner = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Owner") })
            OutlinedTextField(verification, { verification = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Verification requirement") })
            Button(onClick = {
                if (viewModel.createTask(taskDescription, taskOwner, verification)) taskDescription = ""
            }) { Text("Create proposed task") }
            state.tasks.forEach { task ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(task.description)
                        Text(task.status.name)
                        task.owner?.let { Text("Owner: $it") }
                    }
                }
            }

            Text("Readiness review")
            OutlinedTextField(prerequisite, { prerequisite = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Prerequisite") })
            Button(onClick = {
                if (viewModel.addReadiness(
                        RecordId("plan-local"),
                        taskOwner,
                        prerequisite.split(",").map(String::trim).filter(String::isNotBlank),
                    )
                ) prerequisite = ""
            }) { Text("Add local readiness review") }
            state.readiness.forEach { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Plan ${item.planId.value}")
                        Text(item.status.name)
                        item.responsiblePerson?.let { Text("Responsible: $it") }
                    }
                }
            }
        }
    }
}
