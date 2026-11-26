package com.digileger.app.feature.ledger

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import com.digileger.domain.Freshness
import com.digileger.domain.LedgerCategory
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerRecord
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.Provenance
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.Verification
import com.digileger.domain.Workspace
import com.digileger.domain.WorkspaceId
import com.digileger.domain.WorkspaceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class LedgerUiState(
    val workspaces: List<Workspace> = emptyList(),
    val workspace: Workspace? = null,
    val entries: List<LedgerEntry> = emptyList(),
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val noticeMessage: String? = null,
)

class LedgerViewModel(
    private val workspaceRepository: WorkspaceRepository,
    private val ledgerRepository: LedgerWorkflowRepository,
    private val ioExecutor: Executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "ledger-room").apply { isDaemon = true }
    },
    private val uiExecutor: Executor = Executor { command ->
        Handler(Looper.getMainLooper()).post(command)
    },
) : ViewModel() {
    private val mutableState = MutableStateFlow(LedgerUiState())
    val state: StateFlow<LedgerUiState> = mutableState.asStateFlow()
    @Volatile private var selectedWorkspaceId: WorkspaceId? = null

    fun refresh() {
        mutableState.value = mutableState.value.copy(loading = true, errorMessage = null)
        submit { loadSnapshot(selectedWorkspaceId) }
    }

    fun createWorkspace(name: String): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            showError("Workspace name is required")
            return false
        }

        val workspace = Workspace(WorkspaceId(UUID.randomUUID().toString()), trimmedName)
        selectedWorkspaceId = workspace.id
        mutableState.value = mutableState.value.copy(loading = true, errorMessage = null)
        submit {
            workspaceRepository.save(workspace)
            loadSnapshot(workspace.id)
        }
        return true
    }

    fun selectWorkspace(workspaceId: WorkspaceId) {
        if (mutableState.value.workspaces.none { it.id == workspaceId }) {
            showError("Workspace not found")
            return
        }
        selectedWorkspaceId = workspaceId
        mutableState.value = mutableState.value.copy(
            workspace = mutableState.value.workspaces.first { it.id == workspaceId },
            entries = emptyList(),
            loading = true,
            errorMessage = null,
        )
        submit { loadSnapshot(workspaceId) }
    }

    fun createEntry(
        category: LedgerCategory,
        name: String,
        notes: String = "",
        relatedRecordIds: Set<RecordId> = emptySet(),
    ): Boolean = createEntry(category, name, notes, relatedRecordIds, unknown = false)

    fun createUnknownEntry(category: LedgerCategory): Boolean {
        val isUnknownDependency = category == LedgerCategory.DEPENDENCY
        return createEntry(
            category = if (isUnknownDependency) LedgerCategory.READINESS else category,
            name = if (isUnknownDependency) "Unknown dependency" else "Unknown ${category.label.lowercase()}",
            notes = if (isUnknownDependency) "The related dependency has not been identified." else "",
            relatedRecordIds = emptySet(),
            unknown = true,
        )
    }

    fun updateEntry(entry: LedgerEntry): Boolean {
        val workspace = mutableState.value.workspace ?: return showError("Choose a workspace first")
        if (entry.record.workspaceId != workspace.id ||
            mutableState.value.entries.none { it.record.id == entry.record.id }
        ) {
            return showError("Record does not belong to the selected workspace")
        }
        val name = entry.name.trim()
        if (name.isEmpty()) return showError("Name is required")
        if (entry.category == LedgerCategory.OTHER) return showError("This record type cannot be edited here")
        if (!validRelationships(entry.relatedRecordIds, entry.record.id)) return false
        if (entry.category == LedgerCategory.DEPENDENCY && entry.relatedRecordIds.isEmpty()) {
            return showError("Choose at least one related record")
        }

        val updated = entry.copy(
            record = entry.record.copy(
                provenance = Provenance.USER,
                verification = Verification.UNVERIFIED,
                freshness = Freshness.UNVERIFIED,
                state = RecordState.ACTIVE,
            ),
            name = name,
            notes = entry.notes.trim(),
        )
        persist(updated, "Ledger record updated; verify it again to confirm.")
        return true
    }

    fun confirm(recordId: RecordId): Boolean =
        updateRecord(recordId, "Record confirmed.") {
            it.copy(verification = Verification.CONFIRMED, freshness = Freshness.CURRENT)
        }

    fun markStale(recordId: RecordId): Boolean =
        updateRecord(recordId, "Record marked stale.") {
            it.copy(verification = Verification.STALE, freshness = Freshness.STALE)
        }

    private fun createEntry(
        category: LedgerCategory,
        name: String,
        notes: String,
        relatedRecordIds: Set<RecordId>,
        unknown: Boolean,
    ): Boolean {
        val workspace = mutableState.value.workspace ?: return showError("Create or choose a workspace first")
        if (!category.guided) return showError("Choose a guided discovery category")
        val cleanName = name.trim()
        if (!unknown && cleanName.isEmpty()) return showError("Name is required")
        if (!validRelationships(relatedRecordIds, null)) return false
        if (!unknown && category == LedgerCategory.DEPENDENCY && relatedRecordIds.isEmpty()) {
            return showError("Choose at least one related record")
        }

        val record = LedgerRecord(
            id = RecordId(UUID.randomUUID().toString()),
            workspaceId = workspace.id,
            provenance = Provenance.USER,
            verification = if (unknown) Verification.UNKNOWN else Verification.UNVERIFIED,
            freshness = if (unknown) Freshness.UNKNOWN else Freshness.UNVERIFIED,
            state = RecordState.ACTIVE,
        )
        persist(
            LedgerEntry(
                record = record,
                category = category,
                name = cleanName,
                notes = notes.trim(),
                relatedRecordIds = relatedRecordIds,
            ),
            if (unknown) "Unknown information recorded; it remains unresolved."
            else "Discovery saved as unverified. Confirm it only after review.",
        )
        return true
    }

    private fun updateRecord(
        recordId: RecordId,
        notice: String,
        transform: (LedgerRecord) -> LedgerRecord,
    ): Boolean {
        val entry = mutableState.value.entries.firstOrNull { it.record.id == recordId }
            ?: return showError("Record not found")
        persist(entry.copy(record = transform(entry.record)), notice)
        return true
    }

    private fun persist(entry: LedgerEntry, notice: String) {
        mutableState.value = mutableState.value.copy(loading = true, errorMessage = null)
        submit {
            ledgerRepository.save(entry)
            loadSnapshot(selectedWorkspaceId, notice)
        }
    }

    private fun validRelationships(relatedIds: Set<RecordId>, recordId: RecordId?): Boolean {
        val workspace = mutableState.value.workspace ?: return showError("Choose a workspace first")
        val availableIds = mutableState.value.entries.mapTo(mutableSetOf()) { it.record.id }
        if (recordId != null) availableIds.remove(recordId)
        if (relatedIds.any { it !in availableIds }) {
            return showError("Relationships must point to records in this workspace")
        }
        return workspace.id == mutableState.value.workspace?.id
    }

    private fun loadSnapshot(workspaceId: WorkspaceId?, notice: String? = null): LedgerUiState {
        val workspaces = workspaceRepository.workspaces()
        val workspace = workspaceId?.let { id ->
            workspaces.firstOrNull { it.id == id } ?: workspaceRepository.find(id)
        } ?: workspaces.firstOrNull()
        selectedWorkspaceId = workspace?.id
        val entries = workspace?.let { ledgerRepository.entries(it.id) }.orEmpty()
        return LedgerUiState(
            workspaces = workspaces,
            workspace = workspace,
            entries = entries,
            loading = false,
            noticeMessage = notice,
        )
    }

    private fun submit(operation: () -> LedgerUiState) {
        ioExecutor.execute {
            try {
                val nextState = operation()
                uiExecutor.execute { mutableState.value = nextState }
            } catch (failure: Exception) {
                val message = failure.message?.takeIf(String::isNotBlank) ?: "Could not save this change"
                uiExecutor.execute {
                    mutableState.value = mutableState.value.copy(
                        loading = false,
                        errorMessage = message,
                    )
                }
            }
        }
    }

    private fun showError(message: String): Boolean {
        mutableState.value = mutableState.value.copy(errorMessage = message, noticeMessage = null)
        return false
    }

    override fun onCleared() {
        (ioExecutor as? ExecutorService)?.shutdown()
        super.onCleared()
    }
}
