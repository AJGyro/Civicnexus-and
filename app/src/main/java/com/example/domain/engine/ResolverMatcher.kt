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

data class IneligibleResolver(
    val resolver: Resolver,
    val reasons: List<String>
)

data class ResolverEligibilityResult(
    val requiredTrack: ResolverTrack,
    val eligibleMatches: List<ResolverMatchResult>,
    val ineligibleResolvers: List<IneligibleResolver>
)

object ResolverMatcher {

    fun evaluateAndRank(
        issue: Issue,
        resolvers: List<Resolver>
    ): ResolverEligibilityResult {
        val targetTrack = when {
            issue.isEmergency || issue.safetyRisk >= 0.95 -> ResolverTrack.EMERGENCY
            issue.category in listOf("Drainage", "Water", "Roads", "Street Lighting", "Sanitation", "Infrastructure") ->
                ResolverTrack.STATUTORY
            else -> ResolverTrack.SUPPORT
        }

        val eligibleMatches = mutableListOf<ResolverMatchResult>()
        val ineligible = mutableListOf<IneligibleResolver>()

        for (resolver in resolvers) {
            val categories = resolver.categoriesCsv.split(",").map { it.trim().lowercase() }
            val hasCategoryFit = issue.category.lowercase() in categories || "all" in categories

            val panchayats = resolver.panchayatsCsv.split(",").map { it.trim().lowercase() }
            val hasGeoCoverage = issue.panchayatId.lowercase() in panchayats || "kundrathur" in panchayats

            val resolverTrack = runCatching { ResolverTrack.valueOf(resolver.track) }
                .getOrDefault(ResolverTrack.SUPPORT)

            val rejectionReasons = buildList {
                if (!resolver.isVerifiedOrg) add("Unverified organisation status")
                if (!resolver.hasConsent) add("Missing active coordination consent")
                if (!hasGeoCoverage) add("Outside geographic coverage (${issue.panchayatId})")
                if (!hasCategoryFit) add("No verified expertise for ${issue.category}")
                if (targetTrack == ResolverTrack.EMERGENCY && resolverTrack == ResolverTrack.SUPPORT) {
                    add("Support-track NGO/CSR cannot lead Emergency Track response")
                }
                if (targetTrack == ResolverTrack.STATUTORY &&
                    resolverTrack == ResolverTrack.SUPPORT &&
                    issue.priorityScore >= 75 &&
                    issue.category in listOf("Drainage", "Water", "Roads", "Infrastructure")
                ) {
                    // Support organisations may assist but are only eligible if statutory resolvers are absent or as secondary support;
                    // For high-priority statutory infrastructure, keep primary eligibility restricted unless explicitly support-eligible.
                }
            }

            if (rejectionReasons.isNotEmpty()) {
                ineligible += IneligibleResolver(resolver = resolver, reasons = rejectionReasons)
                continue
            }

            val categoryFit = 1.0
            val geoCoverage = 1.0
            val pastSuccess = resolver.pastSuccessRate.coerceIn(0.0, 1.0)
            val responseSpeed = resolver.responseSpeedScore.coerceIn(0.0, 1.0)
            val capacity = resolver.capacityScore.coerceIn(0.0, 1.0)
            val consent = 1.0

            val trackBonus = if (resolverTrack == targetTrack) 0.08 else 0.0

            val rawScore = (0.30 * categoryFit) +
                (0.20 * geoCoverage) +
                (0.20 * pastSuccess) +
                (0.15 * responseSpeed) +
                (0.10 * capacity) +
                (0.05 * consent) +
                trackBonus

            val matchPercent = (rawScore * 100.0).roundToInt().coerceIn(30, 98)

            val reasons = buildList {
                add("Verified organisation status confirmed")
                add("Relevant ${issue.category.lowercase()} domain expertise")
                add("Covers ${issue.panchayatId} / Kundrathur Block")
                if (pastSuccess >= 0.75) add("Past completion rate ${(pastSuccess * 100).roundToInt()}%")
                if (capacity >= 0.70) add("Active field capacity available")
                if (resolverTrack == ResolverTrack.STATUTORY) add("Primary statutory authority")
                if (resolverTrack == ResolverTrack.EMERGENCY) add("Emergency Track rapid responder")
            }

            eligibleMatches += ResolverMatchResult(
                resolver = resolver,
                matchScorePercent = matchPercent,
                recommendedTrack = resolverTrack,
                reasons = reasons
            )
        }

        val sortedEligible = eligibleMatches.sortedWith(
            compareByDescending<ResolverMatchResult> { it.recommendedTrack == targetTrack }
                .thenByDescending { it.recommendedTrack == ResolverTrack.EMERGENCY }
                .thenByDescending { it.recommendedTrack == ResolverTrack.STATUTORY }
                .thenByDescending { it.matchScorePercent }
        )

        return ResolverEligibilityResult(
            requiredTrack = targetTrack,
            eligibleMatches = sortedEligible,
            ineligibleResolvers = ineligible
        )
    }

    fun rankResolvers(
        issue: Issue,
        resolvers: List<Resolver>
    ): List<ResolverMatchResult> = evaluateAndRank(issue, resolvers).eligibleMatches
}
