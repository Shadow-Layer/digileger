package com.digileger.app.feature.continuity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.digileger.domain.Freshness
import com.digileger.domain.RecordId
import com.digileger.domain.WorkspaceId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContinuityScreen(
    workspaceId: WorkspaceId?,
    state: ContinuityUiState,
    viewModel: ContinuityViewModel,
    onBack: () -> Unit,
) {
    var selectedRecordId by remember(workspaceId) { mutableStateOf("") }
    var updateNote by remember(workspaceId) { mutableStateOf("") }
    LaunchedEffect(workspaceId) { viewModel.refresh(workspaceId) }
    LaunchedEffect(state.activation?.records) {
        if (selectedRecordId.isBlank()) {
            selectedRecordId = state.activation?.records?.firstOrNull()?.record?.id?.value.orEmpty()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Continuity reserve") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Approved local information remains available without network access.")
            if (workspaceId == null) {
                Text("Create or choose a workspace before opening continuity mode.")
            } else {
                Button(
                    onClick = { viewModel.activate(workspaceId) },
                    enabled = !state.loading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.isActive) "Refresh local reserve" else "Activate continuity mode")
                }
            }
            if (state.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (state.isActive) {
                Text(
                    if (state.isOffline == true) {
                        "Continuity mode active · offline"
                    } else {
                        "Continuity mode active · network available"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Reserve freshness · ${state.reserveFreshness?.label() ?: "unknown"}")
                state.activation?.procedures.orEmpty().forEach { procedure ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Approved procedure · ${procedure.record.record.id.value}", fontWeight = FontWeight.SemiBold)
                            Text(procedure.instructions)
                            Text(
                                "Last synchronized · ${procedure.record.lastSynchronizedAtMillis ?: "unknown"}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                if (state.activation?.procedures.isNullOrEmpty()) {
                    Text("No approved procedures are in the local reserve.")
                }
                state.activation?.records.orEmpty().forEach { record ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("${record.kind} · ${record.record.id.value}", fontWeight = FontWeight.SemiBold)
                            Text(record.payload)
                            Text(
                                "Record freshness · ${record.record.freshness.label()}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                if (state.activation?.records.isNullOrEmpty()) {
                    Text("No approved operational records are available.")
                } else {
                    Text("Record a local observation", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = selectedRecordId,
                        onValueChange = { selectedRecordId = it },
                        label = { Text("Approved record ID") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = updateNote,
                        onValueChange = { updateNote = it },
                        label = { Text("Observation") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            if (viewModel.recordUpdate(RecordId(selectedRecordId), updateNote)) {
                                updateNote = ""
                            }
                        },
                        enabled = !state.loading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save locally for synchronization")
                    }
                }
                if (state.pendingUpdates.isNotEmpty()) {
                    Text("Pending local updates", style = MaterialTheme.typography.titleMedium)
                    state.pendingUpdates.forEach { update ->
                        Text("${update.recordId.value} · ${update.note}")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private fun Freshness.label(): String = when (this) {
    Freshness.CURRENT -> "current"
    Freshness.STALE -> "stale"
    Freshness.UNKNOWN -> "unknown"
    Freshness.UNVERIFIED -> "unverified"
}
