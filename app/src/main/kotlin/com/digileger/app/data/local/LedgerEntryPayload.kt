package com.digileger.app.data.local

import com.digileger.domain.LedgerCategory
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerRecord
import com.digileger.domain.RecordId
import com.digileger.domain.Provenance
import com.digileger.domain.Verification
import com.digileger.domain.Freshness
import com.digileger.domain.RecordState
import com.digileger.domain.WorkspaceId
import java.nio.charset.StandardCharsets
import java.util.Base64

internal object LedgerEntryPayload {
    private const val VERSION_V1 = "digileger-entry-v1"
    private const val VERSION_V2 = "digileger-entry-v2"

    fun encode(entry: LedgerEntry): String = buildString {
        appendLine(VERSION_V2)
        appendLine(encodeValue(entry.record.id.value))
        appendLine(entry.category.storageKey)
        appendLine(entry.record.provenance.name)
        appendLine(entry.record.verification.name)
        appendLine(entry.record.freshness.name)
        appendLine(entry.record.state.name)
        appendLine(encodeValue(entry.name))
        appendLine(encodeValue(entry.notes))
        append(entry.relatedRecordIds.sortedBy(RecordId::value).joinToString(",") { encodeValue(it.value) })
    }

    fun decode(record: LedgerRecord, kind: String, payload: String): LedgerEntry {
        if (payload.lineSequence().firstOrNull() == VERSION_V2) {
            val entry = decodeSnapshot(record.workspaceId, payload)
                ?: throw IllegalArgumentException("Ledger entry payload is malformed")
            require(entry.record.id == record.id) { "Ledger payload record identifier does not match stored record" }
            require(entry.category.storageKey == kind) { "Ledger payload category does not match stored record" }
            return entry
        }

        val category = LedgerCategory.fromStorageKey(kind) ?: LedgerCategory.OTHER
        val parts = payload.split('\n')
        if (parts.firstOrNull() != VERSION_V1 || parts.size < 4) {
            return LedgerEntry(
                record = record,
                category = category,
                name = payload.ifBlank { record.id.value },
            )
        }

        return LedgerEntry(
            record = record,
            category = category,
            name = decodeValue(parts[1]),
            notes = decodeValue(parts[2]),
            relatedRecordIds = parts[3]
                .split(',')
                .filter(String::isNotEmpty)
                .mapTo(linkedSetOf()) { RecordId(decodeValue(it)) },
        )
    }

    fun decodeSnapshot(workspaceId: WorkspaceId, payload: String): LedgerEntry? {
        val parts = payload.lines()
        if (parts.size != 10 || parts[0] != VERSION_V2 || workspaceId.value.isBlank()) return null

        val recordId = decodeValueOrNull(parts[1])?.takeIf(String::isNotBlank) ?: return null
        val category = LedgerCategory.fromStorageKey(parts[2]) ?: return null
        val provenance = Provenance.entries.firstOrNull { it.name == parts[3] } ?: return null
        val verification = Verification.entries.firstOrNull { it.name == parts[4] } ?: return null
        val freshness = Freshness.entries.firstOrNull { it.name == parts[5] } ?: return null
        val state = RecordState.entries.firstOrNull { it.name == parts[6] } ?: return null
        val name = decodeValueOrNull(parts[7])?.takeIf(String::isNotBlank) ?: return null
        val notes = decodeValueOrNull(parts[8]) ?: return null
        val relatedIds = if (parts[9].isEmpty()) {
            emptySet()
        } else {
            parts[9].split(',').mapTo(linkedSetOf()) { decodeValueOrNull(it) ?: return null }
                .mapTo(linkedSetOf(), ::RecordId)
        }

        return LedgerEntry(
            record = LedgerRecord(
                id = RecordId(recordId),
                workspaceId = workspaceId,
                provenance = provenance,
                verification = verification,
                freshness = freshness,
                state = state,
            ),
            category = category,
            name = name,
            notes = notes,
            relatedRecordIds = relatedIds,
        )
    }

    fun recordIdFromPayload(payload: String): RecordId? {
        if (payload.lineSequence().firstOrNull() != VERSION_V2) return null
        return decodeValueOrNull(payload.lines().getOrNull(1).orEmpty())
            ?.takeIf(String::isNotBlank)
            ?.let(::RecordId)
    }

    private fun encodeValue(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodeValue(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    private fun decodeValueOrNull(value: String): String? =
        try {
            decodeValue(value)
        } catch (_: IllegalArgumentException) {
            null
        }
}
