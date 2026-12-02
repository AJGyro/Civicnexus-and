package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DataProvenance
import com.example.data.model.DecisionResult
import com.example.data.model.InterventionType
import com.example.domain.engine.DecisionLabSimulator
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.CivicNexusUiState

@Composable
fun DecisionLabScreen(
    uiState: CivicNexusUiState,
    onSelectProblem: (String) -> Unit,
    onBudgetChange: (Int) -> Unit,
    onWorkforceChange: (Int) -> Unit,
    onDaysChange: (Int) -> Unit,
    onToggleIntervention: (InterventionType) -> Unit,
    onRunSimulation: () -> Unit,
    onSaveSimulation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dl = uiState.decisionLab
    val bundle = dl.simulationBundle
    val problems = uiState.issues.take(15)
    val selectedProblem = uiState.issues.firstOrNull { it.id == dl.selectedProblemId } ?: problems.firstOrNull()
    var problemDropdownExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("decisionlab_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CivicBluePrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CIVICNEXUS DECISIONLAB",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        ProvenanceBadge(DataProvenance.SIMULATED_ESTIMATE)
                    }
                    Text(
                        text = stringResource(R.string.decisionlab_subtitle),
                        style = MaterialTheme.typography.titleSmall,
                        color = CivicEmeraldContainer
                    )
                    Text(
                        text = stringResource(R.string.decisionlab_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Step 1: Select Problem
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Step 1 • Select Village Problem",
                        provenance = DataProvenance.SYNTHETIC_PROTOTYPE
                    )
                    Box {
                        OutlinedButton(
                            onClick = { problemDropdownExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("decisionlab_problem_selector")
                        ) {
                            Text(
                                text = selectedProblem?.let { "${it.category} – Ward ${it.wardNumber} (${it.title.take(28)}...)" }
                                    ?: "Select Problem",
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose problem")
                        }
                        DropdownMenu(
                            expanded = problemDropdownExpanded,
                            onDismissRequest = { problemDropdownExpanded = false }
                        ) {
                            problems.forEach { issue ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${issue.category} – Ward ${issue.wardNumber} (Risk ${issue.priorityScore}/100)")
                                    },
                                    onClick = {
                                        problemDropdownExpanded = false
                                        onSelectProblem(issue.id)
                                    }
                                )
                            }
                        }
                    }

                    if (selectedProblem != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProblemMetricChip("Current Risk", "${selectedProblem.priorityScore}/100", Modifier.weight(1f))
                            ProblemMetricChip("Recurring", "${selectedProblem.recurrenceCount} reports", Modifier.weight(1f))
                            ProblemMetricChip("Affected", "${selectedProblem.peopleAffected} ppl", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                            ProvenanceBadge(DataProvenance.CIVICNEXUS_AI)
                        }
                    }
                }
            }
        }

        // Step 2: Available Resources
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Step 2 • Available Panchayat Resources",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Available Budget", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "₹${DecisionLabSimulator.formatInr(dl.budgetInr)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CivicBluePrimary
                        )
                    }
                    Slider(
                        value = dl.budgetInr.toFloat(),
                        onValueChange = { onBudgetChange((it / 5000f).toInt() * 5000) },
                        valueRange = 15_000f..250_000f,
                        modifier = Modifier.testTag("decisionlab_budget_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(35_000, 50_000, 100_000, 180_000).forEach { preset ->
                            FilterChip(
                                selected = dl.budgetInr == preset,
                                onClick = { onBudgetChange(preset) },
                                label = { Text("₹${preset / 1000}k") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Implementation Window: ${dl.implementationDays} days", style = MaterialTheme.typography.bodySmall)
                        Text("Workforce: ${dl.workforce} workers", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Slider(
                            value = dl.implementationDays.toFloat(),
                            onValueChange = { onDaysChange(it.toInt()) },
                            valueRange = 3f..60f,
                            modifier = Modifier.weight(1f)
                        )
                        Slider(
                            value = dl.workforce.toFloat(),
                            onValueChange = { onWorkforceChange(it.toInt()) },
                            valueRange = 4f..30f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Step 3: Select Interventions + Simulate CTA
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Step 3 • Select Candidate Interventions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "\"No Action\" baseline is always simulated automatically for comparison.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    InterventionType.entries.forEach { option ->
                        val checked = option in dl.selectedInterventions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleIntervention(option) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(option.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Est. Base Cost: ₹${DecisionLabSimulator.formatInr(option.baseCostInr)} • ~${option.baseDays}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onRunSimulation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("decisionlab_simulate_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary)
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.btn_simulate), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Simulation Results
        if (bundle != null) {
            val scenario = bundle.scenario
            val actionResults = bundle.results.filter { !it.isNoAction }
            val noAction = bundle.results.firstOrNull { it.isNoAction }
            val shortTermWinner = actionResults.firstOrNull { it.interventionId == scenario.bestShortTermId }
            val longTermWinner = actionResults.firstOrNull { it.interventionId == scenario.bestLongTermId }

            // Recommended Intervention Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decisionlab_recommendation_card"),
                    colors = CardDefaults.cardColors(containerColor = CivicEmeraldContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECOMMENDED INTERVENTION",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CivicEmeraldOnContainer
                            )
                            ProvenanceBadge(DataProvenance.SIMULATED_ESTIMATE)
                        }
                        Text(
                            text = scenario.recommendedInterventionName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = CivicEmeraldOnContainer
                        )
                        Text(
                            text = "Decision Score: ${scenario.recommendedScore} / 100",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CivicEmeraldSecondary
                        )
                        Text(
                            text = scenario.explanationWhy,
                            style = MaterialTheme.typography.bodySmall,
                            color = CivicEmeraldOnContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Why selected:", style = MaterialTheme.typography.labelLarge, color = CivicEmeraldOnContainer)
                            Text("✓ Highest long-term risk reduction", style = MaterialTheme.typography.bodySmall, color = CivicEmeraldOnContainer)
                            Text("✓ Strong recurrence reduction", style = MaterialTheme.typography.bodySmall, color = CivicEmeraldOnContainer)
                            Text("✓ High population benefit", style = MaterialTheme.typography.bodySmall, color = CivicEmeraldOnContainer)
                            if (longTermWinner != null && longTermWinner.estimatedCostInr > dl.budgetInr) {
                                Text("△ Higher estimated resource requirement (₹${DecisionLabSimulator.formatInr(longTermWinner.estimatedCostInr)})", style = MaterialTheme.typography.bodySmall, color = CivicAmberTertiary)
                            }
                        }
                    }
                }
            }

            // Impact-per-₹1,000 + Short-Term vs Long-Term Comparison
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Impact per ₹1,000 Analysis",
                            subtitle = "Cheapest option is not automatically best long-term",
                            provenance = DataProvenance.SIMULATED_ESTIMATE
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = RiskLowBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("Best Short-Term Value", style = MaterialTheme.typography.labelSmall, color = RiskLowColor, fontWeight = FontWeight.Bold)
                                    Text(shortTermWinner?.interventionName ?: "-", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${shortTermWinner?.impactPerThousandRupees ?: 0.0} pts / ₹1,000", style = MaterialTheme.typography.labelMedium, color = RiskLowColor)
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = CivicBlueContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("Best Long-Term Impact", style = MaterialTheme.typography.labelSmall, color = CivicBluePrimary, fontWeight = FontWeight.Bold)
                                    Text(longTermWinner?.interventionName ?: "-", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Score ${longTermWinner?.decisionScore ?: 0}/100 • ${longTermWinner?.riskReductionPercent ?: 0}% drop", style = MaterialTheme.typography.labelMedium, color = CivicBluePrimary)
                                }
                            }
                        }

                        ImpactPerRupeeChart(
                            results = bundle.results,
                            bestShortTermId = scenario.bestShortTermId,
                            bestLongTermId = scenario.bestLongTermId
                        )
                    }
                }
            }

            // Side-by-Side Scenario Comparison Cards
            item {
                SectionHeader(
                    title = "Scenario Comparison Matrix",
                    subtitle = "Horizontal scroll to compare all interventions + No Action",
                    provenance = DataProvenance.SIMULATED_ESTIMATE
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(bundle.results) { item ->
                        ScenarioCompareCard(
                            result = item,
                            isRecommended = item.interventionId == scenario.recommendedInterventionId
                        )
                    }
                }
            }

            // Mandatory NO ACTION (MODELLED SCENARIO) Card
            if (noAction != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("decisionlab_no_action_card"),
                        colors = CardDefaults.cardColors(containerColor = RiskHighBg.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "NO ACTION — What if nothing is done?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RiskHighColor
                                )
                                ProvenanceBadge(DataProvenance.MODELLED_SCENARIO)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProblemMetricChip("Est. Risk", "${noAction.riskBefore} → ${noAction.riskAfter}", Modifier.weight(1f))
                                ProblemMetricChip("Recurrence", "${noAction.recurrenceBefore} → ${noAction.recurrenceAfter}", Modifier.weight(1f))
                                ProblemMetricChip("Potentially Affected", "${scenario.affectedPopulation} → ${(scenario.affectedPopulation * 1.26).toInt()}", Modifier.weight(1f))
                            }
                            Text(
                                text = "Modelled scenario only (not a guaranteed prediction). Unresolved drainage bottlenecks tend to compound across adjacent streets during peak rain.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RiskHighColor
                            )
                        }
                    }
                }
            }

            // Financial Feasibility Thresholds & Budget Sensitivity Analysis
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decisionlab_sensitivity_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Budget Sensitivity & Feasibility Analysis",
                            subtitle = "How recommendations and financial feasibility change across Panchayat budget levels",
                            provenance = DataProvenance.SIMULATED_ESTIMATE
                        )

                        Text(
                            "Financial Feasibility Thresholds (at current budget ₹${DecisionLabSimulator.formatInr(dl.budgetInr)})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CivicBluePrimary
                        )
                        bundle.feasibilityThresholds.forEach { threshold ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = threshold.interventionName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (threshold.isFeasibleAtSelectedBudget) {
                                        "Feasible at ₹${DecisionLabSimulator.formatInr(threshold.requiredBudgetInr)}"
                                    } else {
                                        "Needs ₹${DecisionLabSimulator.formatInr(threshold.requiredBudgetInr)} (+₹${DecisionLabSimulator.formatInr(threshold.fundingGapInr)})"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (threshold.isFeasibleAtSelectedBudget) RiskLowColor else CivicAmberTertiary
                                )
                            }
                        }

                        HorizontalDivider()

                        Text(
                            "Sensitivity Across Budget Levels (Short-Term vs Long-Term)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CivicBluePrimary
                        )
                        bundle.sensitivityAnalysis.forEach { point ->
                            val isCurrentBudget = point.budgetInr == dl.budgetInr
                            Surface(
                                color = if (isCurrentBudget) {
                                    CivicBlueContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isCurrentBudget) {
                                                "₹${DecisionLabSimulator.formatInr(point.budgetInr)} (Selected)"
                                            } else {
                                                "₹${DecisionLabSimulator.formatInr(point.budgetInr)}"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrentBudget) CivicBluePrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${point.feasibleCount} feasible",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (point.feasibleCount > 0) CivicEmeraldSecondary else RiskHighColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Short-Term Value: ${point.bestShortTermName}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Long-Term Impact: ${point.bestLongTermName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CivicBluePrimary
                                    )
                                    if (point.feasibleInterventions.isNotEmpty()) {
                                        Text(
                                            text = "Within budget: ${point.feasibleInterventions.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = "No selected intervention fits within this budget alone; phased funding required.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RiskHighColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Preventive Plan + Assumptions + Explainability + Save Report
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Preventive Action Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        bundle.preventiveChecklist.forEach { step ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CheckCircleOutline, contentDescription = null, tint = CivicEmeraldSecondary, modifier = Modifier.size(16.dp))
                                Text(step, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decisionlab_assumptions_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SectionHeader(
                            title = "Model Assumptions & Scope",
                            subtitle = "Explicit assumptions behind this what-if simulation",
                            provenance = DataProvenance.SIMULATED_ESTIMATE
                        )
                        bundle.assumptions.forEach { assumption ->
                            Text("• $assumption", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                ExplainabilityCard(
                    resultText = "Recommended: ${scenario.recommendedInterventionName} (Score ${scenario.recommendedScore}/100)",
                    whyText = scenario.explanationWhy,
                    dataUsedText = scenario.dataUsed,
                    limitationsText = scenario.limitations,
                    provenance = DataProvenance.SIMULATED_ESTIMATE
                )
            }

            item {
                Button(
                    onClick = onSaveSimulation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("decisionlab_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_save_simulation), fontWeight = FontWeight.Bold)
                }
                if (!dl.savedConfirmationMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = dl.savedConfirmationMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CivicEmeraldSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ProblemMetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ScenarioCompareCard(
    result: DecisionResult,
    isRecommended: Boolean
) {
    val container = when {
        result.isNoAction -> RiskHighBg.copy(alpha = 0.45f)
        isRecommended -> CivicEmeraldContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surface
    }
    Card(
        modifier = Modifier.width(196.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = result.interventionName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                minLines = 2,
                maxLines = 2
            )
            ProvenanceBadge(
                if (result.isNoAction) DataProvenance.MODELLED_SCENARIO else DataProvenance.SIMULATED_ESTIMATE
            )
            HorizontalDivider()
            CompareRow("Cost", "₹${DecisionLabSimulator.formatInr(result.estimatedCostInr)}")
            CompareRow("Risk Delta", if (result.isNoAction) "${result.riskBefore} → ${result.riskAfter}" else "-${result.riskReductionPercent}%")
            CompareRow("Recurrence", "${result.recurrenceBefore} → ${result.recurrenceAfter}")
            CompareRow("People Helped", "${result.peopleBenefited}")
            CompareRow("Est. Time", if (result.implementationDays == 0) "-" else "${result.implementationDays} days")
            CompareRow("Impact / ₹1k", if (result.isNoAction) "0.0" else "${result.impactPerThousandRupees}")
            CompareRow("AI Score", "${result.decisionScore} / 100")
            Text(
                text = result.feasibilityLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompareRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}
