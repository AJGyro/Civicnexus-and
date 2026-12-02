package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DataProvenance
import com.example.data.model.Issue
import com.example.data.model.IssueCategory
import com.example.data.model.IssueCluster
import com.example.data.model.Permission
import com.example.domain.engine.PriorityEngine
import com.example.domain.util.LocaleFormatter
import com.example.domain.util.LocaleFormatter.labelRes
import com.example.domain.util.MultilingualCivicHelper
import com.example.ui.components.PriorityBreakdownBars
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CivicBlueContainer
import com.example.ui.theme.CivicBluePrimary
import com.example.ui.theme.CivicEmeraldSecondary
import com.example.ui.theme.RiskHighColor
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.ProblemsFilterState

@Composable
fun ProblemsScreen(
    uiState: CivicNexusUiState,
    onUpdateFilter: ((ProblemsFilterState) -> ProblemsFilterState) -> Unit,
    onSelectIssueDetail: (Issue?) -> Unit,
    onSimulateInDecisionLab: (Issue) -> Unit,
    onApproveOrModifyPriority: (Issue, Int, String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val session = uiState.authSession
    val canRunDecisionLab = session == null || Permission.RUN_DECISIONLAB in session.permissions
    val canApprovePriority = session != null && Permission.APPROVE_PRIORITY in session.permissions

    val filter = uiState.filterState
    val filteredIssues = remember(uiState.issues, filter) {
        uiState.issues.filter { issue ->
            (filter.wardFilter == null || issue.wardNumber == filter.wardFilter) &&
                (filter.categoryFilter == null || issue.category == filter.categoryFilter) &&
                (filter.statusFilter == null || issue.status == filter.statusFilter) &&
                issue.priorityScore >= filter.minPriority
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = filter.subTab) {
            Tab(
                selected = filter.subTab == 0,
                onClick = { onUpdateFilter { it.copy(subTab = 0) } },
                text = { Text(stringResource(R.string.prob_tab_all, filteredIssues.size)) }
            )
            Tab(
                selected = filter.subTab == 1,
                onClick = { onUpdateFilter { it.copy(subTab = 1) } },
                text = { Text(stringResource(R.string.prob_tab_priority)) }
            )
            Tab(
                selected = filter.subTab == 2,
                onClick = { onUpdateFilter { it.copy(subTab = 2) } },
                text = { Text(stringResource(R.string.prob_tab_recurring, uiState.clusters.size)) }
            )
        }

        when (filter.subTab) {
            0, 1 -> {
                // Filter strip (Ward & Category)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = filter.wardFilter == null && filter.categoryFilter == null,
                            onClick = { onUpdateFilter { ProblemsFilterState(subTab = it.subTab) } },
                            leadingIcon = { Icon(Icons.Outlined.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.prob_filter_all)) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = filter.wardFilter == 3,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(wardFilter = if (it.wardFilter == 3) null else 3)
                                }
                            },
                            label = { Text(stringResource(R.string.prob_ward_n, 3)) }
                        )
                    }
                    items(IssueCategory.entries.take(6)) { cat ->
                        FilterChip(
                            selected = filter.categoryFilter == cat.displayName,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(categoryFilter = if (it.categoryFilter == cat.displayName) null else cat.displayName)
                                }
                            },
                            label = { Text(stringResource(cat.labelRes())) }
                        )
                    }
                }

                val listToShow = if (filter.subTab == 1) {
                    filteredIssues.sortedByDescending { it.priorityScore }.take(40)
                } else {
                    filteredIssues.take(50)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (filter.subTab == 1) {
                                    stringResource(R.string.prob_feed_priority)
                                } else {
                                    stringResource(R.string.prob_feed_synthetic, uiState.activePanchayat?.name ?: "")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                        }
                    }

                    items(listToShow, key = { it.id }) { issue ->
                        IssueCard(
                            issue = issue,
                            canSimulate = canRunDecisionLab,
                            onInspect = { onSelectIssueDetail(issue) },
                            onSimulate = { onSimulateInDecisionLab(issue) }
                        )
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        SectionHeader(
                            title = stringResource(R.string.prob_recurring_title),
                            subtitle = stringResource(R.string.prob_recurring_sub),
                            provenance = DataProvenance.CIVICNEXUS_AI
                        )
                    }
                    items(uiState.clusters, key = { it.id }) { cluster ->
                        RecurringClusterCard(
                            cluster = cluster,
                            canSimulate = canRunDecisionLab,
                            onSimulate = {
                                val matchingIssue = uiState.issues.firstOrNull {
                                    it.wardNumber == cluster.wardNumber && it.category == cluster.category
                                } ?: uiState.issues.firstOrNull()
                                if (matchingIssue != null) onSimulateInDecisionLab(matchingIssue)
                            }
                        )
                    }
                }
            }
        }
    }

    // Issue AI Priority Breakdown + Multilingual Original Text + Human-in-the-Loop Approval Dialog
    val detailIssue = uiState.selectedIssueForDetail
    if (detailIssue != null) {
        val breakdown = uiState.priorityScores[detailIssue.id] ?: PriorityEngine.calculatePriority(detailIssue)
        var adjustedScore by remember(detailIssue.id) { mutableIntStateOf(detailIssue.priorityScore) }
        var showTranslation by remember(detailIssue.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { onSelectIssueDetail(null) },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(detailIssue.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                        ProvenanceBadge(DataProvenance.CIVICNEXUS_AI)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (detailIssue.complaintCode.isNotBlank()) {
                        Text(
                            "${detailIssue.complaintCode} • ${LocaleFormatter.localizedApprovalStatus(context, detailIssue.priorityApprovalStatus)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicBluePrimary
                        )
                    }

                    // Preserve exact citizen-entered original description + language label
                    Text(
                        text = stringResource(
                            R.string.prob_original_desc_label,
                            MultilingualCivicHelper.languageDisplayName(detailIssue.originalLanguage)
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = detailIssue.description,
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (!detailIssue.translatedDescriptionEn.isNullOrBlank()) {
                        TextButton(
                            onClick = { showTranslation = !showTranslation },
                            modifier = Modifier.testTag("toggle_translation_button")
                        ) {
                            Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(
                                    if (showTranslation) R.string.prob_hide_translation else R.string.prob_view_translation
                                )
                            )
                        }
                        if (showTranslation) {
                            Surface(
                                color = CivicBlueContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("prototype_translation_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.prob_auto_translation_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CivicBluePrimary
                                    )
                                    if (!detailIssue.translatedTitleEn.isNullOrBlank()) {
                                        Text(
                                            text = detailIssue.translatedTitleEn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = detailIssue.translatedDescriptionEn,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    Text(
                        stringResource(R.string.prob_ai_score_title, breakdown.totalScore),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = CivicBluePrimary
                    )
                    PriorityBreakdownBars(record = breakdown)
                    Text(
                        text = breakdown.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (canApprovePriority) {
                        HorizontalDivider()
                        Text(
                            stringResource(R.string.prob_hil_title, adjustedScore),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = adjustedScore.toFloat(),
                            onValueChange = { adjustedScore = it.toInt() },
                            valueRange = 10f..100f
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    val decision = if (adjustedScore == detailIssue.priorityScore) "APPROVED" else "MODIFIED"
                                    onApproveOrModifyPriority(detailIssue, adjustedScore, decision)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("approve_priority_button")
                            ) {
                                Text(
                                    stringResource(
                                        if (adjustedScore == detailIssue.priorityScore) {
                                            R.string.prob_btn_approve
                                        } else {
                                            R.string.prob_btn_modify
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            OutlinedButton(
                                onClick = { onApproveOrModifyPriority(detailIssue, detailIssue.priorityScore, "REJECTED") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RiskHighColor),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.prob_btn_reject), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (canRunDecisionLab) {
                    Button(onClick = {
                        onSelectIssueDetail(null)
                        onSimulateInDecisionLab(detailIssue)
                    }) {
                        Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.prob_btn_open_dl))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { onSelectIssueDetail(null) }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun IssueCard(
    issue: Issue,
    canSimulate: Boolean,
    onInspect: () -> Unit,
    onSimulate: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
            .testTag("issue_card_${issue.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                    text = issue.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                RiskBadge(issue.recurrenceLevel)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val wardStr = stringResource(R.string.prob_ward_n, issue.wardNumber)
                val catStr = LocaleFormatter.localizedIssueCategory(context, issue.category)
                Text(
                    text = "${if (issue.complaintCode.isNotBlank()) "${issue.complaintCode} • " else ""}$wardStr • $catStr",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (issue.syncStatus == "QUEUED_OFFLINE") {
                        stringResource(R.string.status_queued_offline)
                    } else {
                        stringResource(R.string.prob_status_line, LocaleFormatter.localizedIssueStatus(context, issue.status))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = CivicBluePrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${issue.priorityScore}/100 (${LocaleFormatter.localizedApprovalStatus(context, issue.priorityApprovalStatus)})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CivicBluePrimary
                    )
                    Text(
                        stringResource(R.string.prob_affected_recurrence, issue.peopleAffected, issue.recurrenceCount),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (canSimulate) {
                    FilledTonalButton(
                        onClick = onSimulate,
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.prob_btn_simulate))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringClusterCard(
    cluster: IssueCluster,
    canSimulate: Boolean,
    onSimulate: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LocaleFormatter.localizedIssueCategory(context, cluster.category),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = CivicBluePrimary
                )
                RiskBadge(cluster.recurrenceLevel)
            }
            Text(
                text = stringResource(
                    R.string.prob_cluster_meta,
                    cluster.wardNumber,
                    cluster.reportCount,
                    cluster.radiusMeters,
                    cluster.windowMonths
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(
                    R.string.prob_cluster_stats,
                    cluster.priorityScore,
                    cluster.affectedPopulation,
                    LocaleFormatter.localizedRiskLevel(context, cluster.predictedRisk)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                if (canSimulate) {
                    Button(
                        onClick = onSimulate,
                        colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Text(stringResource(R.string.prob_btn_simulate_dl))
                    }
                }
            }
        }
    }
}
