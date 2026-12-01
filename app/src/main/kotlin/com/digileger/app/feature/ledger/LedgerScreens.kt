package com.digileger.app.feature.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.digileger.domain.Freshness
import com.digileger.domain.LedgerCategory
import com.digileger.domain.LedgerEntry
import com.digileger.domain.RecordId
import com.digileger.domain.Verification

@Composable
fun LedgerOverviewScreen(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
    onDiscover: (LedgerCategory) -> Unit,
    onOpenEntry: (RecordId) -> Unit,
    onAssess: () -> Unit,
    onContinuity: () -> Unit,
    onReportIncident: () -> Unit,
    onContinuityProgram: () -> Unit,
) {
    LedgerScaffold(state, viewModel) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Your ledger", style = MaterialTheme.typography.headlineSmall)
                    Text("Record what you know. Review and verify it yourself.")
                    Text(
                        "Discovery is manual; DigiLedger does not connect to or scan external services.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(onClick = onAssess, enabled = state.workspace != null) {
                        Text("Assessment and recommendations")
                    }
                    OutlinedButton(onClick = onContinuity, enabled = state.workspace != null) {
                        Text("Continuity reserve")
                    }
                    OutlinedButton(onClick = onReportIncident, enabled = state.workspace != null) {
                        Text("Report a service disruption")
                    }
                    OutlinedButton(onClick = onContinuityProgram, enabled = state.workspace != null) {
                        Text("Continuity registry and readiness")
                    }
                }
            }
            item {
                Text(
                    "Guided discovery",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(LedgerCategory.entries.filter(LedgerCategory::guided), key = LedgerCategory::name) { category ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onDiscover(category) },
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(category.label, style = MaterialTheme.typography.titleMedium)
                        Text(category.discoveryPrompt)
                    }
                }
            }
            item {
                Text(
                    "Ledger records (${state.entries.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (state.entries.isEmpty()) {
                item {
                    Text(
                        if (state.workspace == null) {
                            "Create or choose a workspace to begin."
                        } else {
                            "No records yet. Choose a guided category above to add one."
                        },
                    )
                }
            } else {
                items(state.entries, key = { it.record.id.value }) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenEntry(entry.record.id) },
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(entry.name, style = MaterialTheme.typography.titleMedium)
                                Text(entry.category.label, style = MaterialTheme.typography.labelMedium)
                            }
                            StatusLabels(entry)
                            if (entry.notes.isNotBlank()) {
                                Text(entry.notes, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LedgerEntryFormScreen(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
    category: LedgerCategory,
    existingEntry: LedgerEntry? = null,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    var name by remember(existingEntry?.record?.id, category) {
        mutableStateOf(existingEntry?.name.orEmpty())
    }
    var notes by remember(existingEntry?.record?.id, category) {
        mutableStateOf(existingEntry?.notes.orEmpty())
    }
    var relatedIds by remember(existingEntry?.record?.id, category) {
        mutableStateOf(existingEntry?.relatedRecordIds.orEmpty())
    }

    LedgerScaffold(state, viewModel, onBack = onBack) {
        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        if (existingEntry == null) "Discover ${category.label.lowercase()}" else "Edit ${category.label.lowercase()}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(category.discoveryPrompt)
                    Text(
                        "Enter information manually. New or edited records stay unverified until you confirm them.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notes (optional)") },
                        minLines = 3,
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Related records", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Choose records in this workspace that are related.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                val choices = state.entries.filter { it.record.id != existingEntry?.record?.id }
                if (choices.isEmpty()) {
                    item { Text("Add another record first to create a relationship.") }
                } else {
                    items(choices, key = { it.record.id.value }) { choice ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                relatedIds = if (choice.record.id in relatedIds) {
                                    relatedIds - choice.record.id
                                } else {
                                    relatedIds + choice.record.id
                                }
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = choice.record.id in relatedIds,
                                onCheckedChange = { checked ->
                                    relatedIds = if (checked) relatedIds + choice.record.id
                                    else relatedIds - choice.record.id
                                },
                            )
                            Column {
                                Text(choice.name)
                                Text(
                                    "${choice.category.label} · ${statusPresentation(choice.record).verificationLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val saved = existingEntry?.let { entry ->
                            viewModel.updateEntry(entry.copy(name = name, notes = notes, relatedRecordIds = relatedIds))
                        } ?: viewModel.createEntry(category, name, notes, relatedIds)
                        if (saved) onSaved()
                    },
                    enabled = state.workspace != null && !state.loading && name.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (existingEntry == null) "Save unverified" else "Save changes")
                }
            }
            if (existingEntry == null) {
                TextButton(
                    onClick = {
                        if (viewModel.createUnknownEntry(category)) onSaved()
                    },
                    enabled = state.workspace != null && !state.loading,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("I don't know yet")
                }
            }
        }
    }
}

@Composable
fun LedgerEntryDetailScreen(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
    entry: LedgerEntry?,
    onEdit: () -> Unit,
    onRelatedEntry: (RecordId) -> Unit,
    onBack: () -> Unit,
) {
    LedgerScaffold(state, viewModel, onBack = onBack) {
        if (entry == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("This record is no longer available in the selected workspace.")
            }
            return@LedgerScaffold
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(entry.name, style = MaterialTheme.typography.headlineSmall)
                Text(entry.category.label, style = MaterialTheme.typography.titleMedium)
            }
            item {
                Text("Status", style = MaterialTheme.typography.titleMedium)
                StatusLabels(entry)
            }
            item {
                Text("Notes", style = MaterialTheme.typography.titleMedium)
                Text(entry.notes.ifBlank { "No notes recorded." })
            }
            item {
                Text("Related records", style = MaterialTheme.typography.titleMedium)
                val relatedEntries = state.entries.filter { it.record.id in entry.relatedRecordIds }
                if (relatedEntries.isEmpty()) {
                    Text("No related records.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        relatedEntries.forEach { related ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onRelatedEntry(related.record.id)
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(related.name)
                                    Text(related.category.label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text("Referenced by", style = MaterialTheme.typography.titleMedium)
                val referencingEntries = referencedByEntries(entry, state.entries)
                if (referencingEntries.isEmpty()) {
                    Text("No records reference this one.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        referencingEntries.forEach { referencing ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onRelatedEntry(referencing.record.id)
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(referencing.name)
                                    Text(
                                        referencing.category.label,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "Information was entered by a person. Review its source and accuracy before relying on it.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (entry.category.guided) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("Edit") }
            }
            OutlinedButton(
                onClick = { viewModel.markStale(entry.record.id) },
                enabled = !state.loading,
                modifier = Modifier.weight(1f),
            ) {
                Text("Mark stale")
            }
            if (entry.record.verification != Verification.CONFIRMED ||
                entry.record.freshness != Freshness.CURRENT
            ) {
                Button(
                    onClick = { viewModel.confirm(entry.record.id) },
                    enabled = !state.loading,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Confirm")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LedgerScaffold(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    var workspaceMenuExpanded by remember { mutableStateOf(false) }
    var showCreateWorkspace by remember { mutableStateOf(false) }
    var workspaceName by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("DigiLedger")
                        Box {
                            TextButton(onClick = { workspaceMenuExpanded = true }) {
                                Text(state.workspace?.name ?: "Choose workspace")
                            }
                            DropdownMenu(
                                expanded = workspaceMenuExpanded,
                                onDismissRequest = { workspaceMenuExpanded = false },
                            ) {
                                state.workspaces.forEach { workspace ->
                                    DropdownMenuItem(
                                        text = { Text(workspace.name) },
                                        onClick = {
                                            viewModel.selectWorkspace(workspace.id)
                                            workspaceMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        TextButton(onClick = onBack) { Text("Back") }
                    }
                },
                actions = {
                    TextButton(onClick = { showCreateWorkspace = true }) {
                        Text("+ Workspace")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.errorMessage?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            state.noticeMessage?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            content()
        }
    }

    if (showCreateWorkspace) {
        AlertDialog(
            onDismissRequest = {
                showCreateWorkspace = false
                workspaceName = ""
            },
            title = { Text("Create workspace") },
            text = {
                OutlinedTextField(
                    value = workspaceName,
                    onValueChange = { workspaceName = it },
                    label = { Text("Workspace name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (viewModel.createWorkspace(workspaceName)) {
                            showCreateWorkspace = false
                            workspaceName = ""
                        }
                    },
                    enabled = workspaceName.isNotBlank() && !state.loading,
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateWorkspace = false
                        workspaceName = ""
                    },
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun StatusLabels(entry: LedgerEntry) {
    val status = statusPresentation(entry.record)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusBadge(status.verificationLabel, status.verificationTone)
        StatusBadge(status.freshnessLabel, status.freshnessTone)
    }
}

@Composable
private fun StatusBadge(label: String, tone: StatusTone) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) = when (tone) {
        StatusTone.NEUTRAL -> colors.secondaryContainer to colors.onSecondaryContainer
        StatusTone.CAUTION -> colors.tertiaryContainer to colors.onTertiaryContainer
        StatusTone.WARNING -> colors.errorContainer to colors.onErrorContainer
        StatusTone.POSITIVE -> colors.primaryContainer to colors.onPrimaryContainer
    }
    Surface(
        color = background,
        contentColor = foreground,
        shape = RoundedCornerShape(50),
    ) {
        Text(label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

internal fun referencedByEntries(entry: LedgerEntry, entries: List<LedgerEntry>): List<LedgerEntry> =
    entries.filter { it.record.id != entry.record.id && entry.record.id in it.relatedRecordIds }
