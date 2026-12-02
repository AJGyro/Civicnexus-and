package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val status: String,
    val service: String? = null
)

@JsonClass(generateAdapter = true)
data class PanchayatDto(
    val id: String,
    val name: String,
    val block: String? = null,
    val district: String? = null,
    val state: String? = null,
    @Json(name = "lgd_code") val lgdCode: String? = null
)

@JsonClass(generateAdapter = true)
data class IssueDto(
    val id: String,
    @Json(name = "panchayat_id") val panchayatId: String,
    @Json(name = "ward_number") val wardNumber: Int,
    val title: String,
    val description: String = "",
    val category: String,
    val status: String = "Submitted",
    val lat: Double = 13.0215,
    val lng: Double = 80.1443,
    @Json(name = "priority_score") val priorityScore: Int = 50,
    @Json(name = "people_affected") val peopleAffected: Int = 100
)

@JsonClass(generateAdapter = true)
data class CreateIssueRequest(
    @Json(name = "panchayat_id") val panchayatId: String,
    @Json(name = "ward_number") val wardNumber: Int,
    val title: String,
    val description: String,
    val category: String,
    val lat: Double,
    val lng: Double,
    @Json(name = "people_affected") val peopleAffected: Int,
    @Json(name = "original_language") val originalLanguage: String = "en"
)

@JsonClass(generateAdapter = true)
data class DecisionLabSimulateRequest(
    @Json(name = "problem_id") val problemId: String,
    val budget: Int,
    val workforce: Int,
    @Json(name = "implementation_days") val implementationDays: Int,
    val interventions: List<String>
)

@JsonClass(generateAdapter = true)
data class DecisionLabResultItemDto(
    @Json(name = "intervention_id") val interventionId: String,
    val name: String,
    @Json(name = "estimated_cost") val estimatedCost: Int,
    @Json(name = "risk_reduction_pct") val riskReductionPct: Int,
    @Json(name = "recurrence_after") val recurrenceAfter: Int,
    @Json(name = "people_helped") val peopleHelped: Int,
    @Json(name = "impact_per_1000") val impactPer1000: Double,
    @Json(name = "decision_score") val decisionScore: Int
)

@JsonClass(generateAdapter = true)
data class DecisionLabSimulateResponse(
    val problem: String,
    @Json(name = "current_risk") val currentRisk: Int,
    val results: List<DecisionLabResultItemDto> = emptyList(),
    @Json(name = "recommended_intervention") val recommendedIntervention: String
)

@JsonClass(generateAdapter = true)
data class ResolverMatchRequest(
    @Json(name = "issue_id") val issueId: String,
    val category: String,
    @Json(name = "panchayat_id") val panchayatId: String
)

@JsonClass(generateAdapter = true)
data class EvidenceAnalyseRequest(
    @Json(name = "issue_id") val issueId: String,
    @Json(name = "before_uri") val beforeUri: String,
    @Json(name = "after_uri") val afterUri: String
)

@JsonClass(generateAdapter = true)
data class VerificationSubmitRequest(
    @Json(name = "issue_id") val issueId: String,
    @Json(name = "approved") val approved: Boolean,
    val notes: String
)

@JsonClass(generateAdapter = true)
data class VillagePriorityReportDto(
    @Json(name = "panchayat_id") val panchayatId: String,
    @Json(name = "open_issues") val openIssues: Int,
    @Json(name = "high_priority_count") val highPriorityCount: Int,
    @Json(name = "top_risk_ward") val topRiskWard: Int
)
