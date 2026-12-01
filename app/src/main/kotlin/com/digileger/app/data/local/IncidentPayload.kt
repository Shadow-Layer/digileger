package com.digileger.app.data.local

import com.digileger.domain.AffectedUserScope
import com.digileger.domain.FindingSeverity
import com.digileger.domain.IncidentDiagnosticClue
import com.digileger.domain.IncidentIntermittency
import com.digileger.domain.IncidentReport
import com.digileger.domain.IncidentServiceCategory
import java.nio.charset.StandardCharsets
import java.util.Base64

internal object IncidentPayload {
    private const val VERSION = "digileger-incident-v1"
    private const val NULL = "~"

    fun encode(report: IncidentReport): String = buildString {
        appendLine(VERSION)
        appendLine(encodeValue(report.serviceCategory.name))
        appendLine(encodeNullableValue(report.providerName))
        appendLine(encodeValue(report.reportedFailure))
        appendLine(encodeNullableValue(report.approximateStartTimeMillis?.toString()))
        appendLine(encodeValue(report.affectedUserScope.name))
        appendLine(encodeNullableValue(report.affectedUserDetails))
        appendLine(encodeValue(report.severity.name))
        appendLine(encodeNullableList(report.affectedActivities))
        appendLine(encodeNullableValue(report.otherInternetServicesAvailable?.toString()))
        appendLine(encodeValue(report.intermittency.name))
        appendLine(encodeNullableValue(report.sameAccountWorksOnAnotherDevice?.toString()))
        appendLine(encodeNullableList(report.diagnosticClues?.map { it.name }))
    }

    fun decode(payload: String): IncidentReport {
        val fields = payload.split('\n').dropLastWhile(String::isEmpty)
        require(fields.size == 13 && fields.firstOrNull() == VERSION) {
            "Unsupported or malformed incident payload"
        }

        fun value(index: Int): String =
            decodeValue(fields[index]).also { require(it.isNotBlank()) { "Incident payload field is missing" } }

        return IncidentReport(
            serviceCategory = enumValueOf(value(1)),
            providerName = decodeNullableValue(fields[2]),
            reportedFailure = value(3),
            approximateStartTimeMillis = decodeNullableValue(fields[4])?.toLong(),
            affectedUserScope = enumValueOf(value(5)),
            affectedUserDetails = decodeNullableValue(fields[6]),
            severity = enumValueOf(value(7)),
            affectedActivities = decodeNullableList(fields[8]),
            otherInternetServicesAvailable = decodeNullableValue(fields[9])?.toBooleanStrict(),
            intermittency = enumValueOf(value(10)),
            sameAccountWorksOnAnotherDevice = decodeNullableValue(fields[11])?.toBooleanStrict(),
            diagnosticClues = decodeNullableList(fields[12])?.map { enumValueOf<IncidentDiagnosticClue>(it) },
        )
    }

    private fun encodeNullableList(values: List<String>?): String =
        values?.joinToString(",") { encodeValue(it) } ?: NULL

    private fun decodeNullableList(value: String): List<String>? =
        if (value == NULL) null else if (value.isEmpty()) emptyList() else value.split(',').map(::decodeValue)

    private fun encodeNullableValue(value: String?): String =
        value?.let(::encodeValue) ?: NULL

    private fun decodeNullableValue(value: String): String? =
        if (value == NULL) null else decodeValue(value)

    private fun encodeValue(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodeValue(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    private inline fun <reified T : Enum<T>> enumValueOf(value: String): T =
        enumValues<T>().firstOrNull { it.name == value }
            ?: throw IllegalArgumentException("Invalid incident payload enum value")
}
