package com.digileger.app.feature.ledger

import com.digileger.domain.Freshness
import com.digileger.domain.LedgerRecord
import com.digileger.domain.Verification

enum class StatusTone { NEUTRAL, CAUTION, WARNING, POSITIVE }

data class LedgerStatusPresentation(
    val verificationLabel: String,
    val verificationTone: StatusTone,
    val freshnessLabel: String,
    val freshnessTone: StatusTone,
)

fun statusPresentation(record: LedgerRecord): LedgerStatusPresentation =
    LedgerStatusPresentation(
        verificationLabel = record.verification.label(),
        verificationTone = record.verification.tone(),
        freshnessLabel = record.freshness.label(),
        freshnessTone = record.freshness.tone(),
    )

private fun Verification.label(): String = when (this) {
    Verification.CONFIRMED -> "Confirmed"
    Verification.PROPOSED -> "Proposed"
    Verification.UNKNOWN -> "Unknown"
    Verification.UNVERIFIED -> "Unverified"
    Verification.STALE -> "Stale"
}

private fun Verification.tone(): StatusTone = when (this) {
    Verification.CONFIRMED -> StatusTone.POSITIVE
    Verification.PROPOSED, Verification.UNVERIFIED -> StatusTone.CAUTION
    Verification.UNKNOWN -> StatusTone.NEUTRAL
    Verification.STALE -> StatusTone.WARNING
}

private fun Freshness.label(): String = when (this) {
    Freshness.CURRENT -> "Current"
    Freshness.STALE -> "Stale"
    Freshness.UNKNOWN -> "Unknown"
    Freshness.UNVERIFIED -> "Unverified"
}

private fun Freshness.tone(): StatusTone = when (this) {
    Freshness.CURRENT -> StatusTone.POSITIVE
    Freshness.STALE -> StatusTone.WARNING
    Freshness.UNKNOWN -> StatusTone.NEUTRAL
    Freshness.UNVERIFIED -> StatusTone.CAUTION
}
