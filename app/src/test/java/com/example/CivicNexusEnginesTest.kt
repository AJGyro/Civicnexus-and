package com.example

import com.example.data.model.*
import com.example.domain.engine.*
import org.junit.Assert.*
import org.junit.Test

class CivicNexusEnginesTest {

    private fun sampleWard3Issue() = Issue(
        id = "issue-001",
        panchayatId = "moulivakkam",
        wardNumber = 3,
        title = "Blocked Stormwater Drainage – Ward 3 Main Road",
        description = "Recurring drain blockage",
        category = IssueCategory.DRAINAGE.displayName,
        status = IssueStatus.PRIORITISED.displayName,
        lat = 13.0247,
        lng = 80.1443,
        severity = 0.90,
        peopleAffected = 420,
        vulnerability = 0.72,
        safetyRisk = 0.90,
        daysPending = 18,
        frequencyFactor = 0.48,
        recurrenceCount = 18,
        priorityScore = 82,
        recurrenceLevel = RiskLevel.HIGH.label,
        clusterId = "cluster_moulivakkam_w3_drainage",
        reportedAtMillis = 1_700_000_000_000L,
        reporterContactOptional = null
    )

    @Test
    fun `priority engine calculates exact 82 score for ward 3 anchor issue`() {
        val score = PriorityEngine.calculatePriority(sampleWard3Issue())
        assertEquals(82, score.totalScore)
        assertEquals(90, score.severityPct)
        assertEquals(90, score.safetyRiskPct)
        assertEquals(100, score.recurrencePct)
        assertEquals(60, score.pendingDurationPct)
    }

    @Test
    fun `decisionlab simulation is deterministic includes no action and separates short vs long term`() {
        val issue = sampleWard3Issue()
        val interventions = listOf(
            InterventionType.DRAIN_CLEANING,
            InterventionType.DRAIN_RECONSTRUCTION,
            InterventionType.WASTE_REMOVAL_CAMPAIGN
        )
        val sim1 = DecisionLabSimulator.simulate(issue, 50_000, 10, 15, interventions, "fixed_id")
        val sim2 = DecisionLabSimulator.simulate(issue, 50_000, 10, 15, interventions, "fixed_id")

        assertEquals(sim1.scenario.recommendedInterventionId, sim2.scenario.recommendedInterventionId)
        assertEquals(sim1.results, sim2.results)

        val noAction = sim1.results.firstOrNull { it.isNoAction }
        assertNotNull(noAction)
        assertTrue(noAction!!.riskAfter > noAction.riskBefore)
        assertTrue(noAction.recurrenceAfter > noAction.recurrenceBefore)

        // Best long-term impact should be Reconstruction while cheapest/short-term value differs
        assertEquals(InterventionType.DRAIN_RECONSTRUCTION.id, sim1.scenario.bestLongTermId)
        assertNotEquals(sim1.scenario.bestShortTermId, sim1.scenario.bestLongTermId)
        assertTrue(sim1.scenario.limitations.contains("prototype", ignoreCase = true))
    }

    @Test
    fun `clustering and predictive engines identify high risk ward 3 drainage cluster`() {
        val base = sampleWard3Issue()
        val clusterIssues = (1..5).map { idx ->
            base.copy(id = "c-$idx", lat = base.lat + idx * 0.0001, lng = base.lng + idx * 0.0001)
        }
        val clusters = ClusteringEngine.detectRecurringClusters(clusterIssues, "moulivakkam")
        assertTrue(clusters.isNotEmpty())
        assertEquals(3, clusters.first().wardNumber)

        val predictions = PredictiveRiskEngine.generatePredictions("moulivakkam", clusterIssues, clusters)
        assertTrue(predictions.isNotEmpty())
        assertEquals("HIGH", predictions.first().riskLevel)
    }

    @Test
    fun `resolver matcher prioritizes statutory authority over support ngo for drainage`() {
        val issue = sampleWard3Issue()
        val statutory = Resolver(
            id = "r1",
            name = "Moulivakkam Panchayat Wing",
            type = ResolverType.PANCHAYAT.label,
            track = ResolverTrack.STATUTORY.name,
            categoriesCsv = "Drainage,Water",
            panchayatsCsv = "moulivakkam",
            pastSuccessRate = 0.88,
            responseSpeedScore = 0.84,
            capacityScore = 0.82,
            hasConsent = true,
            isPrototypeOrg = false
        )
        val support = Resolver(
            id = "r2",
            name = "Watershed NGO",
            type = ResolverType.NGO.label,
            track = ResolverTrack.SUPPORT.name,
            categoriesCsv = "Drainage",
            panchayatsCsv = "moulivakkam",
            pastSuccessRate = 0.90,
            responseSpeedScore = 0.85,
            capacityScore = 0.85,
            hasConsent = true,
            isPrototypeOrg = true
        )

        val ranked = ResolverMatcher.rankResolvers(issue, listOf(support, statutory))
        assertEquals("r1", ranked.first().resolver.id)
    }

    @Test
    fun `evidence analyzer flags identical before and after uris as duplicates`() {
        val duplicateCheck = EvidenceAnalyzer.analyzeEvidence(
            issueId = "issue-001",
            beforeUri = "same_photo",
            workUri = null,
            afterUri = "same_photo",
            officialApproved = false
        )
        assertTrue(duplicateCheck.duplicateDetected)
        assertTrue(duplicateCheck.aiAssistedConfidencePercent < 30)

        val validCheck = EvidenceAnalyzer.analyzeEvidence(
            issueId = "issue-001",
            beforeUri = "drawable://img_evidence_before",
            workUri = null,
            afterUri = "drawable://img_evidence_after",
            officialApproved = true
        )
        assertFalse(validCheck.duplicateDetected)
        assertTrue(validCheck.aiAssistedConfidencePercent >= 80)
    }
}
