package com.digileger.app.feature.ledger

import com.digileger.domain.Freshness
import com.digileger.domain.LedgerCategory
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.Provenance
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.Verification
import com.digileger.domain.Workspace
import com.digileger.domain.WorkspaceRepository
import com.digileger.domain.WorkspaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executor

class LedgerViewModelTest {
    private val directExecutor = Executor { command -> command.run() }

    @Test
    fun verificationStatesHaveDistinctLabelsAndVisualTones() {
        val statuses = listOf(
            statusFor(Verification.UNKNOWN, Freshness.UNKNOWN),
            statusFor(Verification.STALE, Freshness.STALE),
            statusFor(Verification.UNVERIFIED, Freshness.UNVERIFIED),
            statusFor(Verification.CONFIRMED, Freshness.CURRENT),
        )

        assertEquals(
            listOf("Unknown", "Stale", "Unverified", "Confirmed"),
            statuses.map { it.verificationLabel },
        )
        assertEquals(4, statuses.map { it.verificationTone }.distinct().size)
        assertEquals(
            listOf("Unknown", "Stale", "Unverified", "Current"),
            statuses.map { it.freshnessLabel },
        )
    }

    @Test
    fun manualDiscoveryRemainsUnverifiedUntilExplicitConfirmation() {
        val workspace = Workspace(WorkspaceId("workspace-a"), "Acme")
        val workspaces = FakeWorkspaceRepository(mutableListOf(workspace))
        val records = FakeLedgerWorkflowRepository()
        val viewModel = LedgerViewModel(workspaces, records, directExecutor, directExecutor)

        viewModel.refresh()
        assertTrue(viewModel.createEntry(LedgerCategory.SERVICE, "Email service"))

        val discovered = viewModel.state.value.entries.single()
        assertEquals(Verification.UNVERIFIED, discovered.record.verification)
        assertEquals(Freshness.UNVERIFIED, discovered.record.freshness)

        assertTrue(viewModel.confirm(discovered.record.id))

        val confirmed = viewModel.state.value.entries.single()
        assertEquals(Verification.CONFIRMED, confirmed.record.verification)
        assertEquals(Freshness.CURRENT, confirmed.record.freshness)
    }

    @Test
    fun explicitUnknownAndStaleActionsNeverAppearAsConfirmed() {
        val workspace = Workspace(WorkspaceId("workspace-a"), "Acme")
        val viewModel = LedgerViewModel(
            FakeWorkspaceRepository(mutableListOf(workspace)),
            FakeLedgerWorkflowRepository(),
            directExecutor,
            directExecutor,
        )

        viewModel.refresh()
        assertTrue(viewModel.createUnknownEntry(LedgerCategory.ASSET))
        val unknown = viewModel.state.value.entries.single()
        assertEquals(Verification.UNKNOWN, unknown.record.verification)
        assertNotEquals("Confirmed", statusPresentation(unknown.record).verificationLabel)

        assertTrue(viewModel.markStale(unknown.record.id))
        val stale = viewModel.state.value.entries.single()
        assertEquals(Verification.STALE, stale.record.verification)
        assertEquals(Freshness.STALE, stale.record.freshness)
        assertNotEquals("Confirmed", statusPresentation(stale.record).verificationLabel)
    }

    @Test
    fun unknownDependencyIsRecordedAsReadinessNoteRatherThanRelationship() {
        val workspace = Workspace(WorkspaceId("workspace-a"), "Acme")
        val viewModel = LedgerViewModel(
            FakeWorkspaceRepository(mutableListOf(workspace)),
            FakeLedgerWorkflowRepository(),
            directExecutor,
            directExecutor,
        )

        viewModel.refresh()
        assertTrue(viewModel.createUnknownEntry(LedgerCategory.DEPENDENCY))

        val unknownDependency = viewModel.state.value.entries.single()
        assertEquals(LedgerCategory.READINESS, unknownDependency.category)
        assertTrue(unknownDependency.notes.isNotBlank())
        assertTrue(unknownDependency.relatedRecordIds.isEmpty())
        assertEquals(Verification.UNKNOWN, unknownDependency.record.verification)
    }

    @Test
    fun dependencyDiscoveryRequiresAnExistingRelatedRecord() {
        val workspace = Workspace(WorkspaceId("workspace-a"), "Acme")
        val viewModel = LedgerViewModel(
            FakeWorkspaceRepository(mutableListOf(workspace)),
            FakeLedgerWorkflowRepository(),
            directExecutor,
            directExecutor,
        )

        viewModel.refresh()
        assertFalse(viewModel.createEntry(LedgerCategory.DEPENDENCY, "Email depends on mail host"))
        assertEquals("Choose at least one related record", viewModel.state.value.errorMessage)
        assertTrue(viewModel.state.value.entries.isEmpty())

        assertTrue(viewModel.createEntry(LedgerCategory.SERVICE, "Mail host"))
        val target = viewModel.state.value.entries.single().record.id
        assertTrue(
            viewModel.createEntry(
                LedgerCategory.DEPENDENCY,
                "Email depends on mail host",
                relatedRecordIds = setOf(target),
            ),
        )
        assertEquals(2, viewModel.state.value.entries.size)
        assertEquals(
            setOf(target),
            viewModel.state.value.entries.last().relatedRecordIds,
        )
    }

    @Test
    fun recordDetailListsEntriesThatReferenceTheSelectedRecord() {
        val workspace = Workspace(WorkspaceId("workspace-a"), "Acme")
        val viewModel = LedgerViewModel(
            FakeWorkspaceRepository(mutableListOf(workspace)),
            FakeLedgerWorkflowRepository(),
            directExecutor,
            directExecutor,
        )

        viewModel.refresh()
        assertTrue(viewModel.createEntry(LedgerCategory.SERVICE, "Mail host"))
        val target = viewModel.state.value.entries.single()
        assertTrue(
            viewModel.createEntry(
                LedgerCategory.DEPENDENCY,
                "Email service depends on mail host",
                relatedRecordIds = setOf(target.record.id),
            ),
        )

        val detailReferences = referencedByEntries(target, viewModel.state.value.entries)

        assertEquals(listOf("Email service depends on mail host"), detailReferences.map { it.name })
    }

    @Test
    fun editingAConfirmedRecordReturnsItToUnverified() {
        val workspace = Workspace(WorkspaceId("workspace-a"), "Acme")
        val viewModel = LedgerViewModel(
            FakeWorkspaceRepository(mutableListOf(workspace)),
            FakeLedgerWorkflowRepository(),
            directExecutor,
            directExecutor,
        )

        viewModel.refresh()
        assertTrue(viewModel.createEntry(LedgerCategory.SERVICE, "Mail"))
        val original = viewModel.state.value.entries.single()
        assertTrue(viewModel.confirm(original.record.id))
        val confirmed = viewModel.state.value.entries.single()

        assertTrue(viewModel.updateEntry(confirmed.copy(name = "Updated mail service")))

        val edited = viewModel.state.value.entries.single()
        assertEquals("Updated mail service", edited.name)
        assertEquals(Verification.UNVERIFIED, edited.record.verification)
        assertEquals(Freshness.UNVERIFIED, edited.record.freshness)
    }

    private fun statusFor(verification: Verification, freshness: Freshness) =
        statusPresentation(
            com.digileger.domain.LedgerRecord(
                id = RecordId("record-${verification.name.lowercase()}"),
                workspaceId = WorkspaceId("workspace-a"),
                provenance = Provenance.USER,
                verification = verification,
                freshness = freshness,
                state = RecordState.ACTIVE,
            ),
        )
}

private class FakeWorkspaceRepository(
    private val saved: MutableList<Workspace> = mutableListOf(),
) : WorkspaceRepository {
    override fun workspaces(): List<Workspace> = saved.toList()

    override fun find(workspaceId: WorkspaceId): Workspace? =
        saved.firstOrNull { it.id == workspaceId }

    override fun save(workspace: Workspace) {
        saved.removeAll { it.id == workspace.id }
        saved += workspace
    }
}

private class FakeLedgerWorkflowRepository : LedgerWorkflowRepository {
    private val saved = mutableListOf<LedgerEntry>()

    override fun entries(workspaceId: WorkspaceId): List<LedgerEntry> =
        saved.filter { it.record.workspaceId == workspaceId }.toList()

    override fun save(entry: LedgerEntry) {
        saved.removeAll {
            it.record.workspaceId == entry.record.workspaceId &&
                it.record.id == entry.record.id
        }
        saved += entry
    }
}
