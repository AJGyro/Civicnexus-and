package com.example.domain.engine

import com.example.data.model.Issue
import com.example.data.model.PriorityScoreRecord
import kotlin.math.roundToInt

object PriorityEngine {

    fun calculatePriority(issue: Issue): PriorityScoreRecord {
        val severityNorm = issue.severity.coerceIn(0.0, 1.0)
        val peopleNorm = (issue.peopleAffected / 500.0).coerceIn(0.0, 1.0)
        val vulnerabilityNorm = issue.vulnerability.coerceIn(0.0, 1.0)
        val safetyNorm = issue.safetyRisk.coerceIn(0.0, 1.0)
        val recurrenceNorm = (issue.recurrenceCount / 18.0).coerceIn(0.0, 1.0)
        val daysPendingNorm = (issue.daysPending / 30.0).coerceIn(0.0, 1.0)
        val frequencyNorm = issue.frequencyFactor.coerceIn(0.0, 1.0)

        val weighted = (0.25 * severityNorm) +
            (0.20 * peopleNorm) +
            (0.15 * vulnerabilityNorm) +
            (0.15 * safetyNorm) +
            (0.10 * recurrenceNorm) +
            (0.10 * daysPendingNorm) +
            (0.05 * frequencyNorm)

        val totalScore = (weighted * 100.0).roundToInt().coerceIn(0, 100)

        return PriorityScoreRecord(
            issueId = issue.id,
            totalScore = totalScore,
            severityPct = (severityNorm * 100).roundToInt(),
            peopleAffectedPct = (peopleNorm * 100).roundToInt(),
            vulnerabilityPct = (vulnerabilityNorm * 100).roundToInt(),
            safetyRiskPct = (safetyNorm * 100).roundToInt(),
            recurrencePct = (recurrenceNorm * 100).roundToInt(),
            pendingDurationPct = (daysPendingNorm * 100).roundToInt(),
            frequencyPct = (frequencyNorm * 100).roundToInt(),
            explanation = "CIVICNEXUS prototype decision-support score. Calculated deterministically from severity (25%), people affected (20%), vulnerability (15%), safety risk (15%), recurrence (10%), pending duration (10%), and report frequency (5%)."
        )
    }
}
