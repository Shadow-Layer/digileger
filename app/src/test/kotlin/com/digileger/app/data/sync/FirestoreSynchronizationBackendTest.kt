package com.digileger.app.data.sync

import com.digileger.domain.RecordId
import java.nio.charset.StandardCharsets
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Test

class FirestoreSynchronizationBackendTest {
    @Test
    fun conflictRecordIdComesFromTheLedgerRecordInTheOperationPayload() {
        val operationPayload = """{"recordId":"ledger-record-1","action":"update"}"""

        assertEquals(RecordId("ledger-record-1"), operationRecordIdFromPayload(operationPayload))
    }

    @Test
    fun conflictRecordIdComesFromTheLedgerRecordInAContinuityPayload() {
        val operationPayload = continuityPayload(
            recordId = "ledger-record-2",
            recordedAtMillis = 123L,
            note = "review next month",
        )

        assertEquals(RecordId("ledger-record-2"), operationRecordIdFromPayload(operationPayload))
    }

    @Test
    fun conflictRecordIdComesFromTheLedgerRecordInAReconciliationPayload() {
        val operationPayload = reconciliationPayload(
            recordId = "ledger-record-3",
            conflictId = "conflict-3",
            decision = "ACCEPT_REMOTE",
            actorId = "human-3",
            resolvedAtMillis = 456L,
            chosenPayload = """{"recordId":"ledger-record-3","value":"remote"}""",
        )

        assertEquals(RecordId("ledger-record-3"), operationRecordIdFromPayload(operationPayload))
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedContinuityPayloadIsRejected() {
        val operationPayload = buildString {
            appendLine("digileger-continuity-update-v1")
            appendLine(encode("ledger-record-3"))
            appendLine("not-a-timestamp")
            append(encode("follow up"))
        }

        operationRecordIdFromPayload(operationPayload)
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedReconciliationPayloadIsRejected() {
        val operationPayload = buildString {
            appendLine("digileger-reconciliation-v2")
            appendLine(encode("ledger-record-4"))
            appendLine(encode("conflict-4"))
            appendLine("ACCEPT_REMOTE")
            appendLine(encode("human-4"))
            appendLine("not-a-timestamp")
            append(encode("chosen value"))
        }

        operationRecordIdFromPayload(operationPayload)
    }

    private fun continuityPayload(recordId: String, recordedAtMillis: Long, note: String): String =
        buildString {
            appendLine("digileger-continuity-update-v1")
            appendLine(encode(recordId))
            appendLine(recordedAtMillis)
            append(encode(note))
        }

    private fun reconciliationPayload(
        recordId: String,
        conflictId: String,
        decision: String,
        actorId: String,
        resolvedAtMillis: Long,
        chosenPayload: String,
    ): String = buildString {
        appendLine("digileger-reconciliation-v2")
        appendLine(encode(recordId))
        appendLine(encode(conflictId))
        appendLine(decision)
        appendLine(encode(actorId))
        appendLine(resolvedAtMillis)
        append(encode(chosenPayload))
    }

    private fun encode(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))
}
