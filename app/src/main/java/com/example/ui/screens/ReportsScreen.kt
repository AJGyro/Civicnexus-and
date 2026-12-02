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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.DataProvenance
import com.example.data.model.DecisionScenario
import com.example.data.model.Permission
import com.example.domain.util.LocaleFormatter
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
    val context = LocalContext.current
    val lang = uiState.language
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
                title = stringResource(R.string.rep_title),
                subtitle = "${active?.name ?: "Moulivakkam"} • ${active?.blockName ?: "Kundrathur"}, ${active?.districtName ?: "Kancheepuram"}",
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.rep_open_issues), style = MaterialTheme.typography.bodyMedium)
                        Text(LocaleFormatter.formatNumber(uiState.openIssuesCount, lang), fontWeight = FontWeight.Bold, color = CivicBluePrimary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.rep_resolved_issues), style = MaterialTheme.typography.bodyMedium)
                        Text(LocaleFormatter.formatNumber(uiState.resolvedIssuesCount, lang), fontWeight = FontWeight.Bold, color = CivicEmeraldSecondary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.rep_high_priority), style = MaterialTheme.typography.bodyMedium)
                        Text(LocaleFormatter.formatNumber(uiState.highPriorityCount, lang), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.rep_recurring_hotspots), style = MaterialTheme.typography.bodyMedium)
                        Text(LocaleFormatter.formatNumber(uiState.clusters.size, lang), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.rep_verified_resolutions), style = MaterialTheme.typography.bodyMedium)
                        Text(LocaleFormatter.formatNumber(resolvedVerifications, lang), fontWeight = FontWeight.Bold)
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
                    title = stringResource(R.string.rep_saved_dl_title, uiState.savedScenarios.size),
                    subtitle = stringResource(R.string.rep_saved_dl_sub),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (uiState.savedScenarios.isEmpty()) {
            val canRunDecisionLab = uiState.authSession == null ||
                Permission.RUN_DECISIONLAB in uiState.authSession.permissions
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.rep_empty_dl), style = MaterialTheme.typography.titleSmall)
                        if (canRunDecisionLab) {
                            Button(onClick = onOpenDecisionLab) {
                                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.rep_run_dl_btn))
                            }
                        }
                    }
                }
            }
        } else {
            items(uiState.savedScenarios, key = { it.id }) { scenario ->
                val resultCount = uiState.savedResults.count { it.scenarioId == scenario.id }
                DecisionReportCard(
                    scenario = scenario,
                    comparedCount = resultCount.coerceAtLeast(3),
                    language = lang
                )
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.rep_top_hotspots),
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
                        Text(
                            "${stringResource(R.string.prob_ward_n, cluster.wardNumber)} • ${LocaleFormatter.localizedIssueCategory(context, cluster.category)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${stringResource(R.string.dl_reports_count, cluster.reportCount)} • ${cluster.priorityScore}/100",
                            style = MaterialTheme.typography.bodySmall
                        )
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
    comparedCount: Int,
    language: AppLanguage
) {
    val context = LocalContext.current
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
                    Text(stringResource(R.string.rep_card_header), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CivicBluePrimary)
                }
                ProvenanceBadge(DataProvenance.SIMULATED_ESTIMATE)
            }
            Text(scenario.problemLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                "${stringResource(R.string.dl_current_risk)}: ${scenario.currentRisk}/100 • ${stringResource(R.string.dl_available_budget)}: ${LocaleFormatter.formatCurrencyInr(scenario.budgetInr, language)} ($comparedCount)",
                style = MaterialTheme.typography.bodySmall
            )
            Surface(color = CivicEmeraldContainer, shape = MaterialTheme.shapes.small) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "${LocaleFormatter.localizedInterventionName(context, scenario.recommendedInterventionId, scenario.recommendedInterventionName)} (${scenario.recommendedScore}/100)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CivicEmeraldSecondary
                    )
                    Text(
                        scenario.explanationWhy,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Text(
                stringResource(R.string.rep_card_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
