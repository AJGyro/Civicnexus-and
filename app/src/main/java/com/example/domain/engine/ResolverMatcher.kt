package com.example.domain.engine

import com.example.data.model.Issue
import com.example.data.model.Resolver
import com.example.data.model.ResolverTrack
import kotlin.math.roundToInt

data class ResolverMatchResult(
    val resolver: Resolver,
    val matchScorePercent: Int,
    val recommendedTrack: ResolverTrack,
    val reasons: List<String>
)

object ResolverMatcher {

    fun rankResolvers(
        issue: Issue,
        resolvers: List<Resolver>
    ): List<ResolverMatchResult> {
        val targetTrack = when {
            issue.isEmergency || issue.safetyRisk >= 0.95 -> ResolverTrack.EMERGENCY
            issue.category in listOf("Drainage", "Water", "Roads", "Street Lighting", "Sanitation", "Infrastructure") ->
                ResolverTrack.STATUTORY
            else -> ResolverTrack.SUPPORT
        }

        return resolvers.map { resolver ->
            val categories = resolver.categoriesCsv.split(",").map { it.trim().lowercase() }
            val categoryFit = if (issue.category.lowercase() in categories || "all" in categories) 1.0 else 0.35

            val panchayats = resolver.panchayatsCsv.split(",").map { it.trim().lowercase() }
            val geoCoverage = if (issue.panchayatId.lowercase() in panchayats || "kundrathur" in panchayats) 1.0 else 0.40

            val pastSuccess = resolver.pastSuccessRate.coerceIn(0.0, 1.0)
            val responseSpeed = resolver.responseSpeedScore.coerceIn(0.0, 1.0)
            val capacity = resolver.capacityScore.coerceIn(0.0, 1.0)
            val consent = if (resolver.hasConsent) 1.0 else 0.0

            val trackBonus = if (resolver.track == targetTrack.name) 0.06 else 0.0

            val rawScore = (0.30 * categoryFit) +
                (0.20 * geoCoverage) +
                (0.20 * pastSuccess) +
                (0.15 * responseSpeed) +
                (0.10 * capacity) +
                (0.05 * consent) +
                trackBonus

            val matchPercent = (rawScore * 100.0).roundToInt().coerceIn(30, 98)

            val reasons = buildList {
                if (categoryFit >= 0.9) add("Relevant ${issue.category.lowercase()} domain expertise")
                if (geoCoverage >= 0.9) add("Covers Kundrathur Block / target Panchayat")
                if (pastSuccess >= 0.75) add("Strong past completion track record (${(pastSuccess * 100).roundToInt()}%)")
                if (capacity >= 0.70) add("Active field team capacity available")
                if (resolver.track == ResolverTrack.STATUTORY.name) add("Primary statutory authority")
            }

            ResolverMatchResult(
                resolver = resolver,
                matchScorePercent = matchPercent,
                recommendedTrack = ResolverTrack.valueOf(resolver.track),
                reasons = reasons
            )
        }.sortedWith(
            compareByDescending<ResolverMatchResult> { it.recommendedTrack == targetTrack }
                .thenByDescending { it.matchScorePercent }
        )
    }
}
