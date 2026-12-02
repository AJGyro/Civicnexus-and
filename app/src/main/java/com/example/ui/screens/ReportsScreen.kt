package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DataProvenance
import com.example.data.model.DecisionScenario
import com.example.domain.engine.DecisionLabSimulator
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CivicBluePrimary
import com.example.ui.theme.CivicEmeraldContainer
import com.example.ui.theme.CivicEmeraldSecondary
import com.example.ui.viewmodel.CivicNexusUiState

@Composable
fun ReportsScreen(
    uiState: CivicNexusUiState,
    onOpenDecisionLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = uiState.activePanchayat
    val resolvedVerifications = uiState.verifications.count { it.officialApproved }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Village Priority Report",
                subtitle = "${active?.name ?: "Moulivakkam"} • ${active?.blockName ?: "Kundrathur"} Block, ${active?.districtName ?: "Kancheepuram"}",
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Open Prototype Issues", style = MaterialTheme.typography.bodyMedium)
                        Text("${uiState.openIssuesCount}", fontWeight = FontWeight.Bold, color = CivicBluePrimary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Resolved Issues", style = MaterialTheme.typography.bodyMedium)
                        Text("${uiState.resolvedIssuesCount}", fontWeight = FontWeight.Bold, color = CivicEmeraldSecondary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("High-Priority Queue (>=70)", style = MaterialTheme.typography.bodyMedium)
                        Text("${uiState.highPriorityCount}", fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Recurring Risk Hotspots", style = MaterialTheme.typography.bodyMedium)
                        Text("${uiState.clusters.size}", fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Officially Verified Resolutions", style = MaterialTheme.typography.bodyMedium)
                        Text("$resolvedVerifications", fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                        ProvenanceBadge(DataProvenance.CIVICNEXUS_AI)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Saved DecisionLab Reports (${uiState.savedScenarios.size})",
                    subtitle = "Generated from interactive what-if simulations",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (uiState.savedScenarios.isEmpty()) {
            val canRunDecisionLab = uiState.authSession == null ||
                com.example.data.model.Permission.RUN_DECISIONLAB in uiState.authSession.permissions
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No saved DecisionLab simulations yet.", style = MaterialTheme.typography.titleSmall)
                        if (canRunDecisionLab) {
                            Button(onClick = onOpenDecisionLab) {
                                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Run DecisionLab Simulation")
                            }
                        }
                    }
                }
            }
        } else {
            items(uiState.savedScenarios, key = { it.id }) { scenario ->
                val resultCount = uiState.savedResults.count { it.scenarioId == scenario.id }
                DecisionReportCard(scenario = scenario, comparedCount = resultCount.coerceAtLeast(3))
            }
        }

        item {
            SectionHeader(
                title = "Top Recurring Hotspots Summary",
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        items(uiState.clusters.take(5), key = { it.id }) { cluster ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Ward ${cluster.wardNumber} • ${cluster.category}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${cluster.reportCount} reports • Priority ${cluster.priorityScore}/100", style = MaterialTheme.typography.bodySmall)
                    }
                    RiskBadge(cluster.predictedRisk)
                }
            }
        }
    }
}

@Composable
private fun DecisionReportCard(
    scenario: DecisionScenario,
    comparedCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, tint = CivicEmeraldSecondary, modifier = Modifier.size(18.dp))
                    Text("CIVICNEXUS DECISION REPORT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CivicBluePrimary)
                }
                ProvenanceBadge(DataProvenance.SIMULATED_ESTIMATE)
            }
            Text("Problem: ${scenario.problemLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                "Current Risk: ${scenario.currentRisk}/100 • Selected Budget: ₹${DecisionLabSimulator.formatInr(scenario.budgetInr)} • Compared: $comparedCount options",
                style = MaterialTheme.typography.bodySmall
            )
            Surface(color = CivicEmeraldContainer, shape = MaterialTheme.shapes.small) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Recommended: ${scenario.recommendedInterventionName} (${scenario.recommendedScore}/100)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CivicEmeraldSecondary
                    )
                    Text(
                        "Reason: ${scenario.explanationWhy}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Text("Data: Prototype simulation (Requires official field approval)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
