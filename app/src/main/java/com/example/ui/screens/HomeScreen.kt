package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.*
import com.example.domain.util.LocaleFormatter
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.Routes

@Composable
fun HomeScreen(
    uiState: CivicNexusUiState,
    onNavigate: (String) -> Unit,
    onStartDemo: () -> Unit,
    onOpenWard3InDecisionLab: () -> Unit,
    onUpdateCaseStatus: (Issue, IssueStatus, String) -> Unit = { _, _, _ -> },
    onSubmitCitizenFeedback: (Issue, Int, String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val session = uiState.authSession
    if (session != null) {
        when (session.role) {
            UserRole.CITIZEN -> CitizenHomeContent(
                uiState = uiState,
                onNavigate = onNavigate,
                onSubmitFeedback = onSubmitCitizenFeedback,
                modifier = modifier
            )
            UserRole.PUBLIC_VIEWER -> PublicTransparencyHomeContent(
                uiState = uiState,
                onNavigate = onNavigate,
                modifier = modifier
            )
            UserRole.RESOLVER_DEPT, UserRole.NGO_CSR -> ResolverAndNgoDashboard(
                uiState = uiState,
                onUpdateCaseStatus = onUpdateCaseStatus,
                onNavigate = onNavigate,
                modifier = modifier
            )
            UserRole.PANCHAYAT_ADMIN, UserRole.PANCHAYAT_OFFICIAL, UserRole.SUPER_ADMIN -> PanchayatHomeContent(
                uiState = uiState,
                onNavigate = onNavigate,
                onStartDemo = onStartDemo,
                onOpenWard3InDecisionLab = onOpenWard3InDecisionLab,
                modifier = modifier
            )
        }
    } else {
        when (uiState.roleMode) {
            AppRoleMode.CITIZEN -> CitizenHomeContent(
                uiState = uiState,
                onNavigate = onNavigate,
                onSubmitFeedback = onSubmitCitizenFeedback,
                modifier = modifier
            )
            AppRoleMode.PUBLIC_TRANSPARENCY -> PublicTransparencyHomeContent(uiState, onNavigate, modifier)
            AppRoleMode.PANCHAYAT -> PanchayatHomeContent(
                uiState = uiState,
                onNavigate = onNavigate,
                onStartDemo = onStartDemo,
                onOpenWard3InDecisionLab = onOpenWard3InDecisionLab,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun PanchayatHomeContent(
    uiState: CivicNexusUiState,
    onNavigate: (String) -> Unit,
    onStartDemo: () -> Unit,
    onOpenWard3InDecisionLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activePanchayat = uiState.activePanchayat
    val topCluster = uiState.clusters.firstOrNull()
    val topPrediction = uiState.predictions.firstOrNull()
    val topIssue = uiState.issues.firstOrNull()
    val session = uiState.authSession
    val canRunDecisionLab = session == null || Permission.RUN_DECISIONLAB in session.permissions
    val canManageUsers = session != null && (Permission.MANAGE_USERS in session.permissions || Permission.MANAGE_PANCHAYATS in session.permissions)
    val lang = uiState.language

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (session != null && session.verificationStatus != VerificationStatus.VERIFIED) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = RiskMediumBg)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.home_pending_verif_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = RiskMediumColor
                        )
                        Text(
                            text = stringResource(R.string.home_pending_verif_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = RiskMediumColor
                        )
                    }
                }
            }
        }

        // Hero Banner + Start Demo CTA
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_panchayat_banner),
                            contentDescription = stringResource(R.string.app_subtitle),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = CivicBluePrimary.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${activePanchayat?.name ?: "Moulivakkam"} • ${activePanchayat?.blockName ?: "Kundrathur"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.evaluation_story),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onStartDemo,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("start_demo_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary)
                            ) {
                                Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.start_demo), fontWeight = FontWeight.Bold)
                            }
                            if (canRunDecisionLab) {
                                FilledTonalButton(
                                    onClick = { onNavigate(Routes.DECISIONLAB) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("home_open_decisionlab_button")
                                ) {
                                    Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.nav_decisionlab))
                                }
                            }
                        }

                        // Quick Panchayat Governance Shortcuts
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onNavigate(Routes.PANCHAYAT_PROFILE) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.home_shortcut_panchayat_profile), style = MaterialTheme.typography.labelSmall)
                            }
                            if (canManageUsers) {
                                OutlinedButton(
                                    onClick = { onNavigate(Routes.USER_MANAGEMENT) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        stringResource(
                                            if (session?.role == UserRole.SUPER_ADMIN) {
                                                R.string.home_shortcut_panchayats_users
                                            } else {
                                                R.string.home_shortcut_verify_partners
                                            }
                                        ),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onNavigate(Routes.AUDIT_LOGS) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.home_shortcut_audit_trail), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Previous System vs CIVICNEXUS Differentiation Card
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
                        title = stringResource(R.string.home_diff_title),
                        subtitle = stringResource(R.string.home_diff_subtitle)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    stringResource(R.string.home_diff_prev_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    stringResource(R.string.home_diff_prev_flow),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    stringResource(R.string.home_diff_prev_desc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1.25f),
                            color = CivicBlueContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    stringResource(R.string.home_diff_next_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CivicBluePrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    stringResource(R.string.home_diff_next_flow),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CivicBlueOnContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Part 1: What is happening? (6 KPI Cards)
        item {
            SectionHeader(
                title = stringResource(R.string.home_part1_title),
                subtitle = stringResource(R.string.home_part1_subtitle, activePanchayat?.name ?: "Moulivakkam"),
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
            Spacer(Modifier.height(8.dp))
            val kpis = listOf(
                Triple(stringResource(R.string.kpi_open_issues), LocaleFormatter.formatNumber(uiState.openIssuesCount, lang), DataProvenance.SYNTHETIC_PROTOTYPE),
                Triple(stringResource(R.string.kpi_high_priority), LocaleFormatter.formatNumber(uiState.highPriorityCount, lang), DataProvenance.CIVICNEXUS_AI),
                Triple(stringResource(R.string.kpi_recurring_problems), LocaleFormatter.formatNumber(uiState.clusters.size, lang), DataProvenance.CIVICNEXUS_AI),
                Triple(stringResource(R.string.kpi_risk_hotspots), LocaleFormatter.formatNumber(uiState.clusters.count { it.predictedRisk == "HIGH" }, lang), DataProvenance.CIVICNEXUS_AI),
                Triple(stringResource(R.string.kpi_gov_works), LocaleFormatter.formatNumber(uiState.works.size, lang), DataProvenance.OFFICIAL_PUBLIC),
                Triple(
                    stringResource(R.string.kpi_population_affected),
                    LocaleFormatter.formatNumber(uiState.totalPopulationAffected, lang),
                    DataProvenance.SYNTHETIC_PROTOTYPE
                )
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                kpis.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (label, value, prov) ->
                            KpiCard(
                                label = label,
                                value = value,
                                provenance = prov,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            val popText = activePanchayat?.officialPopulation?.let { LocaleFormatter.formatNumber(it, lang) }
                ?: stringResource(R.string.official_pop_unavailable)
            Text(
                text = stringResource(R.string.home_official_pop, activePanchayat?.name ?: "", popText),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Part 2: What needs attention? (AI Village Insight + Top Priority)
        item {
            SectionHeader(
                title = stringResource(R.string.home_part2_title),
                subtitle = stringResource(R.string.home_part2_subtitle),
                provenance = DataProvenance.CIVICNEXUS_AI
            )
            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = CivicBluePrimary)
                            Text(
                                stringResource(R.string.home_ai_insight_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        RiskBadge(topPrediction?.riskLevel ?: "HIGH")
                    }
                    Text(
                        text = if (activePanchayat?.id == "moulivakkam") {
                            stringResource(R.string.home_ai_insight_moulivakkam, topCluster?.reportCount ?: 18)
                        } else {
                            stringResource(
                                R.string.home_ai_insight_generic,
                                topCluster?.label ?: "-",
                                topCluster?.reportCount ?: 6
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_est_confidence, topPrediction?.confidencePercent ?: 74),
                            style = MaterialTheme.typography.labelMedium,
                            color = CivicBluePrimary,
                            fontWeight = FontWeight.Bold
                        )
                        ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                    }
                    if (topIssue != null) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topIssue.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    stringResource(
                                        R.string.home_priority_line,
                                        topIssue.priorityScore,
                                        LocaleFormatter.localizedApprovalStatus(context, topIssue.priorityApprovalStatus),
                                        topIssue.peopleAffected
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onNavigate(Routes.PROBLEMS) }) {
                                Text(stringResource(R.string.home_btn_queue))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Part 3: What might happen next? (Predictive Risk)
        item {
            SectionHeader(
                title = stringResource(R.string.home_part3_title),
                subtitle = stringResource(R.string.home_part3_subtitle),
                provenance = DataProvenance.CIVICNEXUS_AI
            )
            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = RiskHighBg.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(
                                R.string.home_next_30_days,
                                LocaleFormatter.localizedIssueCategory(context, topPrediction?.category ?: "Drainage")
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = topPrediction?.reason ?: stringResource(R.string.home_part3_subtitle),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RiskBadge(topPrediction?.riskLevel ?: "HIGH")
                        TextButton(onClick = { onNavigate(Routes.PREDICTIONS) }) {
                            Text(stringResource(R.string.home_btn_forecasts))
                        }
                    }
                }
            }
        }

        // Part 4: What can we do? (DecisionLab Flagship Card — visible only to authorized DecisionLab roles)
        if (canRunDecisionLab) {
            item {
                SectionHeader(
                    title = stringResource(R.string.home_part4_title),
                    subtitle = stringResource(R.string.home_part4_subtitle),
                    provenance = DataProvenance.SIMULATED_ESTIMATE
                )
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CivicBluePrimary)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.decisionlab_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = stringResource(R.string.home_dl_banner_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                        Button(
                            onClick = onOpenWard3InDecisionLab,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary,
                                contentColor = CivicBluePrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("launch_decisionlab_ward3")
                        ) {
                            Icon(Icons.Default.Science, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.home_btn_simulate_ward3), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Data Honesty Footer
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SyntheticDataBadgeBg.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.data_honesty_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SyntheticDataBadgeFg
                    )
                    Text(
                        text = stringResource(R.string.data_honesty_statement),
                        style = MaterialTheme.typography.bodySmall,
                        color = SyntheticDataBadgeFg
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    provenance: DataProvenance,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            ProvenanceBadge(provenance = provenance)
        }
    }
}
