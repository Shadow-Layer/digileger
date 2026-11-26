package com.digileger.app.data.sync

import com.digileger.app.data.local.LedgerEntryPayload
import com.digileger.domain.PendingOperation
import com.digileger.domain.RecordId
import com.digileger.domain.SyncDeliveryResult
import com.digileger.domain.SynchronizationBackend
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.charset.StandardCharsets
import java.util.Base64

class FirestoreSynchronizationBackend(
    private val firestore: FirebaseFirestore,
) : SynchronizationBackend {
    override fun deliver(operation: PendingOperation, payload: String): SyncDeliveryResult {
        val operationReference = firestore.collection("workspaces")
            .document(operation.workspaceId.value)
            .collection("sync_operations")
            .document(operation.operationId.value)

        return Tasks.await(
            firestore.runTransaction { transaction ->
                val existing = transaction.get(operationReference)
                if (existing.exists()) {
                    val storedPayload = existing.getString(PAYLOAD_FIELD).orEmpty()
                    if (storedPayload == payload) {
                        SyncDeliveryResult.Acknowledged
                    } else {
                        SyncDeliveryResult.Conflict(
                            recordId = operationRecordIdFromPayload(payload),
                            remotePayload = storedPayload,
                        )
                    }
                } else {
                    transaction.set(
                        operationReference,
                        mapOf(
                            "operationId" to operation.operationId.value,
                            "workspaceId" to operation.workspaceId.value,
                            PAYLOAD_FIELD to payload,
                        ),
                    )
                    SyncDeliveryResult.Acknowledged
                }
            },
        )
    }

    private companion object {
        const val PAYLOAD_FIELD = "payload"
    }
}

internal fun operationRecordIdFromPayload(payload: String): RecordId {
    when (payload.lineSequence().firstOrNull()) {
        CONTINUITY_UPDATE_VERSION -> return continuityRecordIdFromPayload(payload)
        RECONCILIATION_VERSION -> return reconciliationRecordIdFromPayload(payload)
    }
    LedgerEntryPayload.recordIdFromPayload(payload)?.let { return it }

    val recordId = Json.parseToJsonElement(payload).jsonObject["recordId"]
        ?.jsonPrimitive
        ?.takeIf { it.isString }
        ?.content
        ?.takeIf(String::isNotBlank)
        ?: throw IllegalArgumentException("Operation payload must contain a ledger recordId")

    return RecordId(recordId)
}

private const val CONTINUITY_UPDATE_VERSION = "digileger-continuity-update-v1"
private const val RECONCILIATION_VERSION = "digileger-reconciliation-v2"

private fun continuityRecordIdFromPayload(payload: String): RecordId {
    val lines = payload.lines()
    require(lines.size >= 4 && lines[0] == CONTINUITY_UPDATE_VERSION) {
        "Continuity operation payload is malformed"
    }

    val recordId = decodeContinuityValue(lines[1])
        .takeIf(String::isNotBlank)
        ?: throw IllegalArgumentException("Continuity operation payload must contain a ledger recordId")
    require(lines[2].toLongOrNull()?.let { it >= 0L } == true) {
        "Continuity operation payload must contain a valid timestamp"
    }
    require(decodeContinuityValue(lines.drop(3).joinToString("\n")).isNotBlank()) {
        "Continuity operation payload must contain a note"
    }

    return RecordId(recordId)
}

private fun reconciliationRecordIdFromPayload(payload: String): RecordId {
    val lines = payload.lines()
    require(lines.size == 7 && lines[0] == RECONCILIATION_VERSION) {
        "Reconciliation operation payload is malformed"
    }

    val recordId = decodePayloadValue(lines[1], "Reconciliation")
        .takeIf(String::isNotBlank)
        ?: throw IllegalArgumentException("Reconciliation operation payload must contain a ledger recordId")
    require(decodePayloadValue(lines[2], "Reconciliation").isNotBlank()) {
        "Reconciliation operation payload must contain a conflictId"
    }
    require(lines[3] == "KEEP_LOCAL" || lines[3] == "ACCEPT_REMOTE") {
        "Reconciliation operation payload must contain a valid decision"
    }
    require(decodePayloadValue(lines[4], "Reconciliation").isNotBlank()) {
        "Reconciliation operation payload must contain an actor"
    }
    require(lines[5].toLongOrNull()?.let { it >= 0L } == true) {
        "Reconciliation operation payload must contain a valid timestamp"
    }
    decodePayloadValue(lines[6], "Reconciliation")

    return RecordId(recordId)
}

private fun decodeContinuityValue(value: String): String =
    decodePayloadValue(value, "Continuity")

private fun decodePayloadValue(value: String, payloadType: String): String =
    runCatching {
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)
    }.getOrElse {
        throw IllegalArgumentException("$payloadType operation payload contains invalid URL-base64 data", it)
    }
