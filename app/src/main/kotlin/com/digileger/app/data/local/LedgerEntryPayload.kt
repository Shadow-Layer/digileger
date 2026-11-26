package com.digileger.app.data.local

import com.digileger.domain.LedgerCategory
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerRecord
import com.digileger.domain.RecordId
import java.nio.charset.StandardCharsets
import java.util.Base64

internal object LedgerEntryPayload {
    private const val VERSION = "digileger-entry-v1"

    fun encode(entry: LedgerEntry): String = buildString {
        appendLine(VERSION)
        appendLine(encodeValue(entry.name))
        appendLine(encodeValue(entry.notes))
        append(entry.relatedRecordIds.sortedBy(RecordId::value).joinToString(",") { encodeValue(it.value) })
    }

    fun decode(record: LedgerRecord, kind: String, payload: String): LedgerEntry {
        val category = LedgerCategory.fromStorageKey(kind) ?: LedgerCategory.OTHER
        val parts = payload.split('\n')
        if (parts.firstOrNull() != VERSION || parts.size < 4) {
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

    private fun encodeValue(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodeValue(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)
}
