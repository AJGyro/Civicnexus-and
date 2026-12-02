package com.example.domain.engine

import com.example.data.model.DecisionResult
import com.example.data.model.DecisionScenario
import com.example.data.model.InterventionType
import com.example.data.model.Issue
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class SimulationBundle(
    val scenario: DecisionScenario,
    val results: List<DecisionResult>,
    val preventiveChecklist: List<String>
)

object DecisionLabSimulator {

    /**
     * Deterministic what-if intervention simulator.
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

        val currentRisk = problem.priorityScore.coerceIn(10, 99)
        val currentRecurrence = problem.recurrenceCount.coerceAtLeast(1)
        val currentAffected = problem.peopleAffected.coerceAtLeast(20)

        val results = mutableListOf<DecisionResult>()

        for (intervention in activeInterventions) {
            val scaleFactor = (currentAffected / 420.0).coerceIn(0.75, 1.35)
            val estimatedCost = ((intervention.baseCostInr * (0.85 + 0.15 * scaleFactor)) / 1000.0)
                .roundToInt() * 1000

            // Workforce accelerates delivery deterministically within reasonable bounds
            val workforceFactor = (10.0 / safeWorkforce.toDouble()).coerceIn(0.65, 1.50)
            val estDays = max(1, (intervention.baseDays * workforceFactor).roundToInt())

            val budgetCoverage = if (estimatedCost == 0) 1.0 else min(1.0, safeBudget.toDouble() / estimatedCost.toDouble())
            val timeCoverage = min(1.0, safeDaysLimit.toDouble() / estDays.toDouble())

            val rawRiskReduction = intervention.baseRiskReductionPct *
                (0.70 + 0.30 * budgetCoverage)
            val riskReductionPct = rawRiskReduction.roundToInt().coerceIn(8, 88)
            val riskAfter = (currentRisk * (1.0 - riskReductionPct / 100.0)).roundToInt().coerceIn(5, currentRisk)

            val recurrenceAfter = max(
                1,
                (currentRecurrence * (1.0 - intervention.baseRecurrenceDropRatio)).roundToInt()
            )
            val peopleBenefited = (currentAffected * intervention.populationCoverageRatio)
                .roundToInt()
                .coerceAtMost(currentAffected)

            // Impact per ₹1,000 combines risk reduction points, recurrence drop, and people helped normalized per ₹1,000
            val rawImpactPoints = (riskReductionPct * 3.1) +
                ((currentRecurrence - recurrenceAfter) * 5.2) +
                (peopleBenefited * 0.28)
            val impactPerThousand = if (estimatedCost > 0) {
                ((rawImpactPoints / (estimatedCost / 1000.0)) * 10.0).roundToInt() / 10.0
            } else {
                0.0
            }

            // Decision Score (0-100): balances long-term impact, population benefit, risk reduction, and feasibility
            // Intentionally avoids picking the cheapest option automatically.
            val effectivenessScore = (riskReductionPct * 0.50) +
                (intervention.durabilityWeight * 34.0) +
                ((peopleBenefited.toDouble() / currentAffected) * 26.0)
            val feasibilityPenalty = if (budgetCoverage < 0.35) 6.0 else 0.0
            val decisionScore = (effectivenessScore - feasibilityPenalty).roundToInt().coerceIn(25, 97)

            val feasibilityLabel = when {
                estimatedCost <= safeBudget && estDays <= safeDaysLimit -> "Within Budget & Timeline"
                estimatedCost > safeBudget && estDays <= safeDaysLimit -> "Requires Additional ₹${formatInr(estimatedCost - safeBudget)}"
                estimatedCost <= safeBudget && estDays > safeDaysLimit -> "Exceeds Target Window (+${estDays - safeDaysLimit}d)"
                else -> "Phased Funding & Window Needed"
            }

            val pros = buildString {
                append("${riskReductionPct}% est. risk drop")
                append(" • $peopleBenefited residents helped")
                if (estimatedCost > safeBudget) append(" • Higher capital outlay")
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

        // Mandatory NO ACTION (MODELLED SCENARIO)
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

        val actionResults = results.filter { !it.isNoAction }
        val bestLongTerm = actionResults.maxByOrNull { it.decisionScore } ?: results.first()
        val bestShortTerm = actionResults.maxByOrNull { it.impactPerThousandRupees } ?: bestLongTerm

        val explanationWhy = buildString {
            append("${bestLongTerm.interventionName} achieves the highest Decision Score (${bestLongTerm.decisionScore}/100) ")
            append("with an estimated ${bestLongTerm.riskReductionPercent}% risk reduction and ")
            append("${bestLongTerm.peopleBenefited} residents benefited. ")
            if (bestShortTerm.interventionId != bestLongTerm.interventionId) {
                append("For immediate constrained-budget relief, ${bestShortTerm.interventionName} delivers the highest short-term value (${bestShortTerm.impactPerThousandRupees} impact pts/₹1,000).")
            }
        }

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
            limitations = "This is a deterministic prototype decision-support simulation (SIMULATED ESTIMATE). Actual engineering costs, tender approvals, and field outcomes require Panchayat technical verification.",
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
            preventiveChecklist = preventiveChecklist
        )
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
