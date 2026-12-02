package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DataProvenance
import com.example.data.model.Issue
import com.example.domain.engine.ResolverMatchResult
import com.example.domain.engine.ResolverMatcher
import com.example.domain.util.LocaleFormatter
import com.example.ui.components.*
import com.example.ui.theme.CivicBluePrimary
import com.example.ui.theme.CivicEmeraldContainer
import com.example.ui.theme.CivicEmeraldSecondary
import com.example.ui.viewmodel.CivicNexusUiState

@Composable
fun PredictionsScreen(
    uiState: CivicNexusUiState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("predictions_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.pred_title),
                subtitle = stringResource(R.string.pred_sub),
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        items(uiState.predictions, key = { it.id }) { pred ->
            val riskSeries = pred.trendSeriesCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
            val rainSeries = pred.rainfallSeriesCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
            val catLabel = LocaleFormatter.localizedIssueCategory(context, pred.category)

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "$catLabel • ${stringResource(R.string.prob_ward_n, pred.wardNumber)} (${pred.horizonDays}d)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                stringResource(R.string.home_est_confidence, pred.confidencePercent),
                                style = MaterialTheme.typography.labelMedium,
                                color = CivicBluePrimary
                            )
                        }
                        RiskBadge(pred.riskLevel)
                    }

                    RiskAndRainfallTrendChart(
                        riskSeries = riskSeries,
                        rainfallSeries = rainSeries
                    )

                    ExplainabilityCard(
                        resultText = "${LocaleFormatter.localizedRiskLevel(context, pred.riskLevel)} (${pred.confidencePercent}%)",
                        whyText = pred.reason,
                        dataUsedText = pred.dataUsed,
                        limitationsText = pred.limitations,
                        provenance = DataProvenance.CIVICNEXUS_AI
                    )
                }
            }
        }
    }
}

@Composable
fun ResolversScreen(
    uiState: CivicNexusUiState,
    onApproveResolver: (Issue, ResolverMatchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val targetIssue = uiState.issues.firstOrNull { it.id == "issue-001" } ?: uiState.issues.firstOrNull()
    val eligibilityResult = remember(targetIssue, uiState.resolvers) {
        if (targetIssue != null) ResolverMatcher.evaluateAndRank(targetIssue, uiState.resolvers) else null
    }
    val rankedMatches = eligibilityResult?.eligibleMatches.orEmpty()
    val ineligibleResolvers = eligibilityResult?.ineligibleResolvers.orEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("resolvers_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.res_match_title),
                subtitle = stringResource(R.string.res_match_sub),
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        if (targetIssue != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(targetIssue.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${targetIssue.priorityScore}/100 • ${eligibilityResult?.requiredTrack?.label ?: "Statutory"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        items(rankedMatches, key = { it.resolver.id }) { match ->
            val alreadyAssigned = uiState.assignments.any {
                it.issueId == targetIssue?.id && it.resolverId == match.resolver.id
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(match.resolver.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${match.resolver.type} • ${match.recommendedTrack.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CivicBluePrimary
                            )
                        }
                        Surface(color = CivicEmeraldContainer, shape = MaterialTheme.shapes.small) {
                            Text(
                                "${match.matchScorePercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CivicEmeraldSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProvenanceBadge(DataProvenance.CIVICNEXUS_AI)
                        if (match.resolver.isPrototypeOrg) {
                            ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                        }
                    }

                    match.reasons.forEach { reason ->
                        Text("✓ $reason", style = MaterialTheme.typography.bodySmall)
                    }

                    if (targetIssue != null) {
                        Button(
                            onClick = { onApproveResolver(targetIssue, match) },
                            enabled = !alreadyAssigned,
                            colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(
                                    if (alreadyAssigned) R.string.res_approved_btn else R.string.res_approve_assign_btn
                                )
                            )
                        }
                    }
                }
            }
        }

        if (ineligibleResolvers.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resolvers_ineligible_section"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(R.string.res_filtered_title, ineligibleResolvers.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            stringResource(R.string.res_filtered_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ineligibleResolvers.forEach { excluded ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    excluded.resolver.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    excluded.reasons.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EvidenceScreen(
    uiState: CivicNexusUiState,
    onVerifyEvidence: (issueId: String, beforeUri: String, workUri: String?, afterUri: String, approveResolution: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val targetIssue = uiState.issues.firstOrNull { it.id == "issue-001" } ?: uiState.issues.firstOrNull()
    var beforeUri by remember { mutableStateOf("drawable://img_evidence_before") }
    var afterUri by remember { mutableStateOf("drawable://img_evidence_after") }
    var pickedBefore by remember { mutableStateOf<Uri?>(null) }
    var pickedAfter by remember { mutableStateOf<Uri?>(null) }

    val beforePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedBefore = uri
            beforeUri = uri.toString()
        }
    }
    val afterPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedAfter = uri
            afterUri = uri.toString()
        }
    }

    val latestVerification = uiState.verifications.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("evidence_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.ev_title),
                subtitle = stringResource(R.string.ev_sub),
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.ev_boundary_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CivicBluePrimary
                    )
                    Text(
                        stringResource(R.string.ev_boundary_body),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        targetIssue?.title ?: stringResource(R.string.cat_drainage),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.ev_before), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            if (pickedBefore != null) {
                                AsyncImage(
                                    model = pickedBefore,
                                    contentDescription = stringResource(R.string.ev_before),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_evidence_before),
                                    contentDescription = stringResource(R.string.ev_before),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    beforePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.ev_pick_before), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.ev_after), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            if (pickedAfter != null) {
                                AsyncImage(
                                    model = pickedAfter,
                                    contentDescription = stringResource(R.string.ev_after),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_evidence_after),
                                    contentDescription = stringResource(R.string.ev_after),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    afterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.ev_pick_after), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (targetIssue != null) {
                                    onVerifyEvidence(targetIssue.id, beforeUri, null, afterUri, false)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.ev_run_check), style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = {
                                if (targetIssue != null) {
                                    onVerifyEvidence(targetIssue.id, beforeUri, null, afterUri, true)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("evidence_approve_button")
                        ) {
                            Text(stringResource(R.string.ev_official_approve), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (latestVerification != null) {
            item {
                Card(
                    modifier = Modifier.testTag("evidence_result_card"),
                    colors = CardDefaults.cardColors(containerColor = CivicEmeraldContainer.copy(alpha = 0.6f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${latestVerification.aiAssistedConfidencePercent}% (dHash ${latestVerification.similarityPercent}%)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CivicEmeraldSecondary
                        )
                        Text(
                            "Duplicate: ${latestVerification.duplicateDetected} • EXIF/Metadata Consistent: ${latestVerification.metadataConsistent}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            if (latestVerification.officialApproved) {
                                "${stringResource(R.string.approval_approved)} (${latestVerification.verifiedByRole})"
                            } else {
                                stringResource(R.string.verification_pending)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = CivicBluePrimary
                        )
                        Text(latestVerification.notes, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
