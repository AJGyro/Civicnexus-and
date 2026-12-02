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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DataProvenance
import com.example.data.model.Issue
import com.example.domain.engine.ResolverMatchResult
import com.example.domain.engine.ResolverMatcher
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
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("predictions_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Predictive Risk Engine",
                subtitle = "Moving averages, seasonal rainfall correlation & historical recurrence",
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        items(uiState.predictions, key = { it.id }) { pred ->
            val riskSeries = pred.trendSeriesCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
            val rainSeries = pred.rainfallSeriesCsv.split(",").mapNotNull { it.trim().toIntOrNull() }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${pred.category} • Ward ${pred.wardNumber} (Next ${pred.horizonDays} days)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Estimated Confidence: ${pred.confidencePercent}%",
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
                        resultText = "Next ${pred.horizonDays} days Risk: ${pred.riskLevel} (Est. ${pred.confidencePercent}% confidence)",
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
                title = "Who Can Help? • Resolver Matching",
                subtitle = "Eligibility filter applied BEFORE ranking • Emergency, Statutory & Support tracks",
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        if (targetIssue != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Target Issue: ${targetIssue.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Priority ${targetIssue.priorityScore}/100 • Required Track: ${eligibilityResult?.requiredTrack?.label ?: "Statutory"} • Only verified, consenting, in-coverage organisations are ranked.",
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
                            Text(if (alreadyAssigned) "Approved by Official" else "Official Approve & Assign")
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
                            "Filtered Out Before Ranking (${ineligibleResolvers.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Ineligible organisations (unverified status, out-of-coverage, missing consent, or disallowed Emergency track) are excluded before scoring.",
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
                                    "Excluded: ${excluded.reasons.joinToString(" • ")}",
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
                title = "Evidence Verification",
                subtitle = "Perceptual dHash + SHA-256 + EXIF Timestamp/GPS • Authorised Official Sign-off Required",
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Authenticity Boundary Notice",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CivicBluePrimary
                    )
                    Text(
                        "CIVICNEXUS inspects actual image bytes (perceptual dHash, SHA-256 duplicate check, EXIF timestamps, and GPS tags) to assist screening. AI confidence NEVER proves an image is genuine—final approval remains exclusively with authorised Panchayat officials.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Target: ${targetIssue?.title ?: "Ward 3 Drainage"}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("BEFORE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            if (pickedBefore != null) {
                                AsyncImage(
                                    model = pickedBefore,
                                    contentDescription = "Before work photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_evidence_before),
                                    contentDescription = "Prototype before-work drain photo",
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
                                Text("Pick Before", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("AFTER", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            if (pickedAfter != null) {
                                AsyncImage(
                                    model = pickedAfter,
                                    contentDescription = "After work photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_evidence_after),
                                    contentDescription = "Prototype after-work clean drain photo",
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
                                Text("Pick After", style = MaterialTheme.typography.labelSmall)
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
                            Text("Run Content Check")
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
                            Text("Official Approve")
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
                            "AI-Assisted Screening Score: ${latestVerification.aiAssistedConfidencePercent}% (Not Authenticity Proof)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CivicEmeraldSecondary
                        )
                        Text(
                            "Content Similarity (dHash): ${latestVerification.similarityPercent}% • Duplicate Flag: ${if (latestVerification.duplicateDetected) "YES" else "No"} • Metadata Consistent: ${if (latestVerification.metadataConsistent) "Yes" else "Needs Review"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Authorised Official Status: ${if (latestVerification.officialApproved) "Approved & Resolved (${latestVerification.verifiedByRole})" else "Pending Official Sign-off"}",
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
