package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CivicBluePrimary
import com.example.ui.theme.CivicEmeraldSecondary
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.Routes

@Composable
fun CitizenHomeContent(
    uiState: CivicNexusUiState,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val myReports = uiState.issues.take(8)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CivicBluePrimary)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Citizen Mode • ${uiState.activePanchayat?.name ?: "Moulivakkam"}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        "Report a village problem, track 7-stage resolution progress, inspect the village GIS map, and view community initiatives.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onNavigate(Routes.CITIZEN_REPORT) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary,
                                contentColor = CivicBluePrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("citizen_report_problem_button")
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Report Problem", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onNavigate(Routes.MAP) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Village Map")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "My Reports & 7-Stage Status Tracker",
                subtitle = "Submitted → AI Analysed → Prioritised → Assigned → In Progress → Verification → Resolved",
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }

        items(myReports, key = { it.id }) { issue ->
            val currentStage = IssueStatus.entries.firstOrNull { it.displayName == issue.status } ?: IssueStatus.AI_ANALYSED
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(issue.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                    }
                    Text(
                        "Ward ${issue.wardNumber} • ${issue.category} • AI Priority ${issue.priorityScore}/100",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { (currentStage.stepIndex + 1) / 7f },
                        modifier = Modifier.fillMaxWidth(),
                        color = CivicEmeraldSecondary
                    )
                    Text(
                        "Stage ${currentStage.stepIndex + 1}/7: ${currentStage.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CivicEmeraldSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Community Initiatives",
                subtitle = "Verified support & local participation",
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }
        items(uiState.communityInitiatives, key = { it.id }) { init ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(init.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(init.needSummary, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Status: ${init.status} • Partner: ${init.supportPartnerType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CivicBluePrimary
                    )
                }
            }
        }
    }
}

@Composable
fun PublicTransparencyHomeContent(
    uiState: CivicNexusUiState,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Public Transparency Portal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        ProvenanceBadge(DataProvenance.OFFICIAL_PUBLIC)
                    }
                    Text(
                        "Read-only aggregate dashboard for ${uiState.activePanchayat?.name ?: "Moulivakkam"}. Personal citizen contacts and private identifiers are never displayed.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransparencyStat("Open Issues", "${uiState.openIssuesCount}", Modifier.weight(1f))
                TransparencyStat("Resolved", "${uiState.resolvedIssuesCount}", Modifier.weight(1f))
                TransparencyStat("Govt Works", "${uiState.works.size}", Modifier.weight(1f))
            }
        }

        item {
            SectionHeader(
                title = "Public Government Works",
                subtitle = "Tender status does not imply completion",
                provenance = DataProvenance.OFFICIAL_PUBLIC
            )
        }
        items(uiState.works, key = { it.id }) { work ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(work.workTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        RiskBadge(work.status)
                    }
                    Text("${work.locationLabel} • FY ${work.financialYear}", style = MaterialTheme.typography.bodySmall)
                    Text("Source: ${work.sourceName}", style = MaterialTheme.typography.labelSmall, color = CivicBluePrimary)
                }
            }
        }

        item {
            SectionHeader(
                title = "Aggregate Hotspot Statistics",
                provenance = DataProvenance.CIVICNEXUS_AI
            )
        }
        items(uiState.clusters.take(4), key = { it.id }) { cluster ->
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
                        Text("${cluster.reportCount} prototype reports • ${cluster.affectedPopulation} est. affected", style = MaterialTheme.typography.bodySmall)
                    }
                    RiskBadge(cluster.predictedRisk)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onNavigate(Routes.DATA_SOURCES) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Inspect Official & Prototype Data Sources")
            }
        }
    }
}

@Composable
private fun TransparencyStat(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = CivicBluePrimary)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun CitizenReportFormScreen(
    uiState: CivicNexusUiState,
    onSubmitReport: (
        wardNumber: Int,
        category: IssueCategory,
        title: String,
        description: String,
        peopleAffected: Int,
        contactOptional: String?,
        isEmergency: Boolean
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedWard by remember { mutableIntStateOf(3) }
    var selectedCategory by remember { mutableStateOf(IssueCategory.DRAINAGE) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var affectedText by remember { mutableStateOf("80") }
    var contact by remember { mutableStateOf("") }
    var consentChecked by remember { mutableStateOf(true) }
    var isEmergency by remember { mutableStateOf(false) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedPhotoUri = uri
    }

    val maxWards = uiState.activePanchayat?.wardCount ?: 8

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Report a Village Problem",
                subtitle = "${uiState.activePanchayat?.name ?: "Moulivakkam"} • Uses zero-permission Photo Picker",
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }

        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Problem Title") },
                placeholder = { Text("e.g., Drain blockage near Ward 3 School") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("citizen_title_input"),
                singleLine = true
            )
        }

        item {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description & Exact Landmark") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }

        item {
            Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(IssueCategory.DRAINAGE, IssueCategory.WATER, IssueCategory.ROADS, IssueCategory.WASTE).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.displayName, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        item {
            Text("Ward ($selectedWard of $maxWards)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Slider(
                value = selectedWard.toFloat(),
                onValueChange = { selectedWard = it.toInt() },
                valueRange = 1f..maxWards.toFloat(),
                steps = (maxWards - 2).coerceAtLeast(0)
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = affectedText,
                    onValueChange = { affectedText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Est. People Affected") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Optional Contact") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
        }

        item {
            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (pickedPhotoUri == null) "Attach Photo (Android Photo Picker)" else "Photo Attached • Change")
            }
            if (pickedPhotoUri != null) {
                Spacer(Modifier.height(8.dp))
                AsyncImage(
                    model = pickedPhotoUri,
                    contentDescription = "Selected report photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = isEmergency, onCheckedChange = { isEmergency = it })
                Text("Safety / Emergency priority bypass", style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = consentChecked, onCheckedChange = { consentChecked = it })
                Text("I consent to storing this prototype report for AI priority scoring", style = MaterialTheme.typography.bodySmall)
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSubmitReport(
                            selectedWard,
                            selectedCategory,
                            title.ifBlank { "${selectedCategory.displayName} issue in Ward $selectedWard" },
                            description.ifBlank { "Citizen-submitted report with geo-ward context." },
                            affectedText.toIntOrNull() ?: 80,
                            contact,
                            isEmergency
                        )
                        onBack()
                    },
                    enabled = consentChecked,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("citizen_submit_report_button")
                ) {
                    Text("Submit Report")
                }
            }
        }
    }
}
