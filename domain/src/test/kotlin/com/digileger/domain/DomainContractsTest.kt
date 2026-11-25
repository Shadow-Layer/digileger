package com.digileger.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainContractsTest {
    @Test
    fun workspaceScopedRecordCarriesIsolationAndProvenance() {
        val record = LedgerRecord(
            RecordId("service-1"), WorkspaceId("workspace-a"),
            Provenance.HUMAN, Verification.CONFIRMED, Freshness.CURRENT, RecordState.ACTIVE,
        )
        assertEquals(WorkspaceId("workspace-a"), record.workspaceId)
        assertEquals(Provenance.HUMAN, record.provenance)
        assertEquals(Verification.CONFIRMED, record.verification)
        assertEquals(Freshness.CURRENT, record.freshness)
    }

    @Test
    fun unknownAndAiSuggestedRecordsRemainDistinctFromConfirmedRecords() {
        val unknown = LedgerRecord(
            RecordId("asset-1"), WorkspaceId("workspace-a"),
            Provenance.USER, Verification.UNKNOWN, Freshness.UNVERIFIED, RecordState.ACTIVE,
        )
        val suggested = LedgerRecord(
            RecordId("finding-1"), WorkspaceId("workspace-a"),
            Provenance.AI, Verification.PROPOSED, Freshness.CURRENT, RecordState.PENDING_APPROVAL,
        )
        assertNotEquals(unknown.verification, Verification.CONFIRMED)
        assertEquals(Verification.UNKNOWN, unknown.verification)
        assertEquals(Verification.PROPOSED, suggested.verification)
        assertEquals(RecordState.PENDING_APPROVAL, suggested.state)
        assertTrue(suggested.provenance == Provenance.AI)
    }
}
