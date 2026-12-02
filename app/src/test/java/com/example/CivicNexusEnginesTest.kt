package com.example

import com.example.data.model.*
import com.example.domain.engine.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToInt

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
        assertEquals(sim1.sensitivityAnalysis, sim2.sensitivityAnalysis)
        assertEquals(sim1.feasibilityThresholds, sim2.feasibilityThresholds)

        val noAction = sim1.results.firstOrNull { it.isNoAction }
        assertNotNull(noAction)
        assertEquals(0, noAction!!.estimatedCostInr)
        assertEquals(0, noAction.peopleBenefited)
        assertTrue(noAction.riskAfter > noAction.riskBefore)
        assertTrue(noAction.recurrenceAfter > noAction.recurrenceBefore)

        assertEquals(InterventionType.DRAIN_RECONSTRUCTION.id, sim1.scenario.bestLongTermId)
        assertNotEquals(sim1.scenario.bestShortTermId, sim1.scenario.bestLongTermId)
        assertTrue(sim1.assumptions.isNotEmpty())
        assertTrue(sim1.scenario.limitations.contains("prototype", ignoreCase = true))
    }

    @Test
    fun `decisionlab budget sensitivity shows feasibility thresholds and budget levels`() {
        val issue = sampleWard3Issue()
        val interventions = listOf(
            InterventionType.DRAIN_CLEANING,
            InterventionType.DRAIN_RECONSTRUCTION,
            InterventionType.WASTE_REMOVAL_CAMPAIGN
        )

        val lowBudgetSim = DecisionLabSimulator.simulate(issue, 15_000, 10, 15, interventions, "low_budget")
        assertTrue(lowBudgetSim.feasibilityThresholds.all { !it.isFeasibleAtSelectedBudget })
        assertTrue(lowBudgetSim.feasibilityThresholds.all { it.fundingGapInr > 0 })

        val midBudgetSim = DecisionLabSimulator.simulate(issue, 50_000, 10, 15, interventions, "mid_budget")
        val cleaningThreshold = midBudgetSim.feasibilityThresholds.first { it.interventionId == InterventionType.DRAIN_CLEANING.id }
        val reconThreshold = midBudgetSim.feasibilityThresholds.first { it.interventionId == InterventionType.DRAIN_RECONSTRUCTION.id }
        assertTrue(cleaningThreshold.isFeasibleAtSelectedBudget)
        assertEquals(0, cleaningThreshold.fundingGapInr)
        assertFalse(reconThreshold.isFeasibleAtSelectedBudget)
        assertTrue(reconThreshold.fundingGapInr > 0)

        val point15k = lowBudgetSim.sensitivityAnalysis.first { it.budgetInr == 15_000 }
        val point20k = midBudgetSim.sensitivityAnalysis.first { it.budgetInr == 20_000 }
        val point50k = midBudgetSim.sensitivityAnalysis.first { it.budgetInr == 50_000 }
        val point200k = midBudgetSim.sensitivityAnalysis.first { it.budgetInr == 200_000 }
        assertEquals(0, point15k.feasibleCount)
        assertEquals(1, point20k.feasibleCount)
        assertEquals(2, point50k.feasibleCount)
        assertEquals(3, point200k.feasibleCount)
    }

    @Test
    fun `decisionlab workforce and time window constraints affect days and feasibility labels`() {
        val issue = sampleWard3Issue()
        val smallCrew = DecisionLabSimulator.simulate(
            problem = issue,
            budgetInr = 200_000,
            workforce = 4,
            implementationDaysLimit = 5,
            selectedInterventions = listOf(InterventionType.DRAIN_RECONSTRUCTION)
        )
        val largeCrew = DecisionLabSimulator.simulate(
            problem = issue,
            budgetInr = 200_000,
            workforce = 25,
            implementationDaysLimit = 5,
            selectedInterventions = listOf(InterventionType.DRAIN_RECONSTRUCTION)
        )

        val smallResult = smallCrew.results.first { !it.isNoAction }
        val largeResult = largeCrew.results.first { !it.isNoAction }
        assertTrue(largeResult.implementationDays < smallResult.implementationDays)
        assertTrue(smallResult.feasibilityLabel.contains("Exceeds Window"))
    }

    @Test
    fun `decisionlab impact per 1000 matches mathematical formula`() {
        val issue = sampleWard3Issue()
        val bundle = DecisionLabSimulator.simulate(
            problem = issue,
            budgetInr = 50_000,
            workforce = 10,
            implementationDaysLimit = 15,
            selectedInterventions = listOf(InterventionType.DRAIN_CLEANING)
        )
        val cleaning = bundle.results.first { it.interventionId == InterventionType.DRAIN_CLEANING.id }
        val expectedRawImpact = (cleaning.riskReductionPercent * 3.1) +
            ((cleaning.recurrenceBefore - cleaning.recurrenceAfter) * 5.2) +
            (cleaning.peopleBenefited * 0.28)
        val expectedPerThousand = ((expectedRawImpact / (cleaning.estimatedCostInr / 1000.0)) * 10.0).roundToInt() / 10.0
        assertEquals(expectedPerThousand, cleaning.impactPerThousandRupees, 0.001)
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
    fun `resolver matcher filters unverified out-of-coverage and emergency-ineligible orgs before ranking`() {
        val issue = sampleWard3Issue()
        val unverifiedHighScore = Resolver(
            id = "r_unverified",
            name = "Unverified High-Score Org",
            type = ResolverType.NGO.label,
            track = ResolverTrack.STATUTORY.name,
            categoriesCsv = "Drainage,All",
            panchayatsCsv = "moulivakkam",
            pastSuccessRate = 0.99,
            responseSpeedScore = 0.99,
            capacityScore = 0.99,
            hasConsent = true,
            isVerifiedOrg = false,
            isPrototypeOrg = true
        )
        val outOfAreaOrg = Resolver(
            id = "r_outside",
            name = "Other District Dept",
            type = ResolverType.GOVERNMENT_DEPT.label,
            track = ResolverTrack.STATUTORY.name,
            categoriesCsv = "Drainage",
            panchayatsCsv = "chengalpattu",
            pastSuccessRate = 0.95,
            responseSpeedScore = 0.90,
            capacityScore = 0.90,
            hasConsent = true,
            isVerifiedOrg = true,
            isPrototypeOrg = false
        )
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
            isVerifiedOrg = true,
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
            isVerifiedOrg = true,
            isPrototypeOrg = true
        )

        val evaluation = ResolverMatcher.evaluateAndRank(
            issue,
            listOf(unverifiedHighScore, outOfAreaOrg, support, statutory)
        )
        assertEquals(listOf("r1", "r2"), evaluation.eligibleMatches.map { it.resolver.id })
        assertEquals(setOf("r_unverified", "r_outside"), evaluation.ineligibleResolvers.map { it.resolver.id }.toSet())

        // Emergency issue blocks support-track orgs completely
        val emergencyIssue = issue.copy(isEmergency = true, safetyRisk = 0.98)
        val emergencyEval = ResolverMatcher.evaluateAndRank(emergencyIssue, listOf(support, statutory))
        assertEquals(ResolverTrack.EMERGENCY, emergencyEval.requiredTrack)
        assertFalse(emergencyEval.eligibleMatches.any { it.resolver.id == "r2" })
        assertTrue(emergencyEval.ineligibleResolvers.any { it.resolver.id == "r2" })
    }

    @Test
    fun `evidence analyzer perceptual dHash detects duplicate grids and never claims image is genuine`() {
        val gradientGrid = IntArray(9 * 8) { idx -> (idx % 9) * 28 }
        val nearIdenticalGrid = IntArray(9 * 8) { idx -> ((idx % 9) * 28) + 1 }
        val invertedGrid = IntArray(9 * 8) { idx -> 250 - ((idx % 9) * 28) }

        val hashA = EvidenceAnalyzer.computeDHashFromLuminanceGrid(gradientGrid)
        val hashNearA = EvidenceAnalyzer.computeDHashFromLuminanceGrid(nearIdenticalGrid)
        val hashB = EvidenceAnalyzer.computeDHashFromLuminanceGrid(invertedGrid)

        assertEquals(0, EvidenceAnalyzer.hammingDistance(hashA, hashNearA))
        assertTrue(EvidenceAnalyzer.hammingDistance(hashA, hashB) > 20)

        val duplicateCheck = EvidenceAnalyzer.analyzeEvidence(
            issueId = "issue-001",
            beforeUri = "same_photo",
            workUri = null,
            afterUri = "same_photo",
            officialApproved = true
        )
        assertTrue(duplicateCheck.duplicateDetected)
        assertFalse(duplicateCheck.officialApproved) // Duplicate blocks automatic approval
        assertTrue(duplicateCheck.aiAssistedConfidencePercent < 30)

        val validCheck = EvidenceAnalyzer.analyzeEvidence(
            issueId = "issue-001",
            beforeUri = "drawable://img_evidence_before",
            workUri = null,
            afterUri = "drawable://img_evidence_after",
            officialApproved = false
        )
        assertFalse(validCheck.duplicateDetected)
        assertTrue(validCheck.notes.contains("NEVER proves", ignoreCase = true))
    }
}
