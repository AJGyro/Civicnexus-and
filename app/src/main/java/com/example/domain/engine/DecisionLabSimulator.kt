package com.example.domain.engine

import com.example.data.model.DecisionResult
import com.example.data.model.DecisionScenario
import com.example.data.model.InterventionType
import com.example.data.model.Issue
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class BudgetSensitivityPoint(
    val budgetInr: Int,
    val bestShortTermId: String,
    val bestShortTermName: String,
    val bestLongTermId: String,
    val bestLongTermName: String,
    val feasibleInterventions: List<String>,
    val feasibleCount: Int
)

data class FeasibilityThreshold(
    val interventionId: String,
    val interventionName: String,
    val requiredBudgetInr: Int,
    val isFeasibleAtSelectedBudget: Boolean,
    val fundingGapInr: Int
)

data class SimulationBundle(
    val scenario: DecisionScenario,
    val results: List<DecisionResult>,
    val preventiveChecklist: List<String>,
    val sensitivityAnalysis: List<BudgetSensitivityPoint>,
    val feasibilityThresholds: List<FeasibilityThreshold>,
    val assumptions: List<String>
)

object DecisionLabSimulator {

    /**
     * Deterministic what-if intervention simulator with budget sensitivity analysis.
     * Identical inputs always yield identical outputs.
     * Always includes the mandatory NO ACTION modelled baseline.
     */
    fun simulate(
        problem: Issue,
        budgetInr: Int,
        workforce: Int,
        implementationDaysLimit: Int,
        selectedInterventions: List<InterventionType>,
        scenarioId: String = "sim_${problem.id}_${budgetInr}_${workforce}_${implementationDaysLimit}_${selectedInterventions.joinToString("_") { it.id }}"
    ): SimulationBundle {
        val safeBudget = budgetInr.coerceAtLeast(0)
        val safeWorkforce = workforce.coerceIn(1, 200)
        val safeDaysLimit = implementationDaysLimit.coerceIn(1, 180)
        val activeInterventions = if (selectedInterventions.isEmpty()) {
            listOf(InterventionType.DRAIN_CLEANING, InterventionType.DRAIN_RECONSTRUCTION)
        } else {
            selectedInterventions.distinct()
        }

        val results = evaluateInterventions(
            problem = problem,
            budgetInr = safeBudget,
            workforce = safeWorkforce,
            implementationDaysLimit = safeDaysLimit,
            activeInterventions = activeInterventions,
            scenarioId = scenarioId,
            includeNoAction = true
        )

        val actionResults = results.filter { !it.isNoAction }
        val bestLongTerm = actionResults.maxByOrNull { it.decisionScore } ?: results.first()
        val bestShortTerm = actionResults.maxByOrNull { it.impactPerThousandRupees } ?: bestLongTerm

        val currentRisk = problem.priorityScore.coerceIn(10, 99)
        val currentRecurrence = problem.recurrenceCount.coerceAtLeast(1)
        val currentAffected = problem.peopleAffected.coerceAtLeast(20)

        // Compute Feasibility Thresholds for each selected intervention
        val thresholds = actionResults.map { res ->
            val gap = (res.estimatedCostInr - safeBudget).coerceAtLeast(0)
            FeasibilityThreshold(
                interventionId = res.interventionId,
                interventionName = res.interventionName,
                requiredBudgetInr = res.estimatedCostInr,
                isFeasibleAtSelectedBudget = res.estimatedCostInr <= safeBudget,
                fundingGapInr = gap
            )
        }.sortedBy { it.requiredBudgetInr }

        // Compute Budget Sensitivity Curve across key budget tiers
        val tiers = (listOf(20_000, 35_000, 50_000, 100_000, 150_000, 200_000) + safeBudget)
            .distinct()
            .sorted()

        val sensitivityPoints = tiers.map { tierBudget ->
            val tierResults = evaluateInterventions(
                problem = problem,
                budgetInr = tierBudget,
                workforce = safeWorkforce,
                implementationDaysLimit = safeDaysLimit,
                activeInterventions = activeInterventions,
                scenarioId = "${scenarioId}_tier_$tierBudget",
                includeNoAction = false
            )
            val tierShort = tierResults.maxByOrNull { it.impactPerThousandRupees } ?: tierResults.first()
            val tierLong = tierResults.maxByOrNull { it.decisionScore } ?: tierResults.first()
            val feasible = tierResults.filter { it.estimatedCostInr <= tierBudget }.map { it.interventionName }
            BudgetSensitivityPoint(
                budgetInr = tierBudget,
                bestShortTermId = tierShort.interventionId,
                bestShortTermName = tierShort.interventionName,
                bestLongTermId = tierLong.interventionId,
                bestLongTermName = tierLong.interventionName,
                feasibleInterventions = feasible,
                feasibleCount = feasible.size
            )
        }

        val explanationWhy = buildString {
            append("${bestLongTerm.interventionName} achieves the highest Long-Term Decision Score (${bestLongTerm.decisionScore}/100) ")
            append("with an estimated ${bestLongTerm.riskReductionPercent}% risk reduction and ")
            append("${bestLongTerm.peopleBenefited} residents benefited. ")
            if (bestShortTerm.interventionId != bestLongTerm.interventionId) {
                append("Separately, ${bestShortTerm.interventionName} leads Short-Term Value at ${bestShortTerm.impactPerThousandRupees} impact pts/₹1,000.")
            }
        }

        val assumptions = listOf(
            "Population scale factor derived from affected residents ($currentAffected relative to 420-resident ward baseline).",
            "Workforce acceleration bounded between 0.65x and 1.50x of base implementation days using $safeWorkforce workers.",
            "Short-term value ranks Impact per ₹1,000; Long-term impact weights risk reduction (50%), durability (34%), and population reach (26%).",
            "No Action scenario models compounding risk (+11% minimum) and recurrence (+28% minimum) without intervention."
        )

        val scenario = DecisionScenario(
            id = scenarioId,
            panchayatId = problem.panchayatId,
            problemId = problem.id,
            problemLabel = "${problem.category} – Ward ${problem.wardNumber}",
            currentRisk = currentRisk,
            recurringReports = currentRecurrence,
            affectedPopulation = currentAffected,
            budgetInr = safeBudget,
            workforce = safeWorkforce,
            implementationDays = safeDaysLimit,
            recommendedInterventionId = bestLongTerm.interventionId,
            recommendedInterventionName = bestLongTerm.interventionName,
            recommendedScore = bestLongTerm.decisionScore,
            bestShortTermId = bestShortTerm.interventionId,
            bestLongTermId = bestLongTerm.interventionId,
            explanationWhy = explanationWhy,
            dataUsed = "Historical synthetic prototype patterns for Ward ${problem.wardNumber}, intervention cost/durability baselines, affected population ($currentAffected), budget (₹${formatInr(safeBudget)}), workforce ($safeWorkforce), and recurrence indicators ($currentRecurrence).",
            limitations = "This is a deterministic prototype decision-support simulation (SIMULATED ESTIMATE). Engineering unit rates, seasonal rainfall severity, and actual field outcomes require Panchayat technical verification.",
            createdAtMillis = System.currentTimeMillis()
        )

        val preventiveChecklist = listOf(
            "Pre-monsoon Ward ${problem.wardNumber} ${problem.category.lowercase()} inspection",
            "Scheduled desilting & culvert clearance before peak rainfall",
            "Targeted solid-waste removal near drainage inlets",
            "School & Anganwadi perimeter safety inspection",
            "Emergency responder & Panchayat contact readiness check"
        )

        return SimulationBundle(
            scenario = scenario,
            results = results,
            preventiveChecklist = preventiveChecklist,
            sensitivityAnalysis = sensitivityPoints,
            feasibilityThresholds = thresholds,
            assumptions = assumptions
        )
    }

    private fun evaluateInterventions(
        problem: Issue,
        budgetInr: Int,
        workforce: Int,
        implementationDaysLimit: Int,
        activeInterventions: List<InterventionType>,
        scenarioId: String,
        includeNoAction: Boolean
    ): List<DecisionResult> {
        val currentRisk = problem.priorityScore.coerceIn(10, 99)
        val currentRecurrence = problem.recurrenceCount.coerceAtLeast(1)
        val currentAffected = problem.peopleAffected.coerceAtLeast(20)
        val results = mutableListOf<DecisionResult>()

        for (intervention in activeInterventions) {
            val scaleFactor = (currentAffected / 420.0).coerceIn(0.75, 1.35)
            val estimatedCost = ((intervention.baseCostInr * (0.85 + 0.15 * scaleFactor)) / 1000.0)
                .roundToInt() * 1000

            val workforceFactor = (10.0 / workforce.toDouble()).coerceIn(0.65, 1.50)
            val estDays = max(1, (intervention.baseDays * workforceFactor).roundToInt())

            val budgetCoverage = if (estimatedCost == 0) 1.0 else min(1.0, budgetInr.toDouble() / estimatedCost.toDouble())

            val rawRiskReduction = intervention.baseRiskReductionPct * (0.70 + 0.30 * budgetCoverage)
            val riskReductionPct = rawRiskReduction.roundToInt().coerceIn(8, 88)
            val riskAfter = (currentRisk * (1.0 - riskReductionPct / 100.0)).roundToInt().coerceIn(5, currentRisk)

            val recurrenceAfter = max(
                1,
                (currentRecurrence * (1.0 - intervention.baseRecurrenceDropRatio)).roundToInt()
            )
            val peopleBenefited = (currentAffected * intervention.populationCoverageRatio)
                .roundToInt()
                .coerceAtMost(currentAffected)

            val rawImpactPoints = (riskReductionPct * 3.1) +
                ((currentRecurrence - recurrenceAfter) * 5.2) +
                (peopleBenefited * 0.28)
            val impactPerThousand = if (estimatedCost > 0) {
                ((rawImpactPoints / (estimatedCost / 1000.0)) * 10.0).roundToInt() / 10.0
            } else {
                0.0
            }

            val effectivenessScore = (riskReductionPct * 0.50) +
                (intervention.durabilityWeight * 34.0) +
                ((peopleBenefited.toDouble() / currentAffected) * 26.0)
            val feasibilityPenalty = if (budgetCoverage < 0.35) 6.0 else 0.0
            val decisionScore = (effectivenessScore - feasibilityPenalty).roundToInt().coerceIn(25, 97)

            val feasibilityLabel = when {
                estimatedCost <= budgetInr && estDays <= implementationDaysLimit -> "Feasible (Within Budget & Time)"
                estimatedCost > budgetInr && estDays <= implementationDaysLimit -> "Needs +₹${formatInr(estimatedCost - budgetInr)}"
                estimatedCost <= budgetInr && estDays > implementationDaysLimit -> "Exceeds Window (+${estDays - implementationDaysLimit}d)"
                else -> "Phased Funding & Window Needed"
            }

            val pros = buildString {
                append("${riskReductionPct}% est. risk drop")
                append(" • $peopleBenefited residents helped")
                if (estimatedCost > budgetInr) append(" • Above ₹${formatInr(budgetInr)} budget")
            }

            results += DecisionResult(
                id = "${scenarioId}_${intervention.id}",
                scenarioId = scenarioId,
                interventionId = intervention.id,
                interventionName = intervention.title,
                isNoAction = false,
                estimatedCostInr = estimatedCost,
                riskBefore = currentRisk,
                riskAfter = riskAfter,
                riskReductionPercent = riskReductionPct,
                recurrenceBefore = currentRecurrence,
                recurrenceAfter = recurrenceAfter,
                peopleBenefited = peopleBenefited,
                implementationDays = estDays,
                impactPerThousandRupees = impactPerThousand,
                decisionScore = decisionScore,
                feasibilityLabel = feasibilityLabel,
                prosSummary = pros
            )
        }

        if (includeNoAction) {
            val noActionRiskAfter = min(98, currentRisk + max(6, (currentRisk * 0.11).roundToInt()))
            val noActionRecurrenceAfter = currentRecurrence + max(3, (currentRecurrence * 0.28).roundToInt())
            val noActionRiskDeltaPct = -(((noActionRiskAfter - currentRisk).toDouble() / currentRisk) * 100.0)
                .roundToInt().coerceAtLeast(10)

            results += DecisionResult(
                id = "${scenarioId}_no_action",
                scenarioId = scenarioId,
                interventionId = "no_action",
                interventionName = "No Action (Baseline)",
                isNoAction = true,
                estimatedCostInr = 0,
                riskBefore = currentRisk,
                riskAfter = noActionRiskAfter,
                riskReductionPercent = noActionRiskDeltaPct,
                recurrenceBefore = currentRecurrence,
                recurrenceAfter = noActionRecurrenceAfter,
                peopleBenefited = 0,
                implementationDays = 0,
                impactPerThousandRupees = 0.0,
                decisionScore = 18,
                feasibilityLabel = "Risk Escalation Likely",
                prosSummary = "Risk rises $currentRisk → $noActionRiskAfter; recurrence $currentRecurrence → $noActionRecurrenceAfter"
            )
        }

        return results
    }

    fun formatInr(amount: Int): String {
        val str = amount.toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        val rest = str.dropLast(3)
        val formattedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$formattedRest,$lastThree"
    }
}
