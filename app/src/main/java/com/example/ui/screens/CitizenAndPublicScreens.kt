package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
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
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
    onSubmitFeedback: (Issue, Int, String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val myOwnReports = uiState.myCitizenIssues
    val communityReports = uiState.issues.take(6)
    var feedbackTarget by remember { mutableStateOf<Issue?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CivicBluePrimary)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Welcome, ${uiState.authSession?.displayName ?: "Citizen"} • ${uiState.activePanchayat?.name ?: "Moulivakkam"}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        "Report a village problem, track your complaint ID through 7 resolution stages, inspect Panchayat works, and rate resolved works.",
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
                            onClick = { onNavigate(Routes.PANCHAYAT_PROFILE) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.AccountBalance, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Panchayat Info")
                        }
                    }
                }
            }
        }

        // Citizen status breakdown
        item {
            val activeList = myOwnReports.ifEmpty { communityReports }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransparencyStat("My Reports", "${myOwnReports.size}", Modifier.weight(1f))
                TransparencyStat(
                    "In Progress",
                    "${activeList.count { it.status != IssueStatus.RESOLVED.displayName }}",
                    Modifier.weight(1f)
                )
                TransparencyStat(
                    "Resolved",
                    "${activeList.count { it.status == IssueStatus.RESOLVED.displayName }}",
                    Modifier.weight(1f)
                )
            }
        }

        if (myOwnReports.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "My Submitted Complaints (${myOwnReports.size})",
                    subtitle = "Private to your citizen account & Panchayat officials",
                    provenance = DataProvenance.SYNTHETIC_PROTOTYPE
                )
            }
            items(myOwnReports, key = { "own_${it.id}" }) { issue ->
                CitizenReportTrackerCard(
                    issue = issue,
                    showFeedbackOption = issue.status == IssueStatus.RESOLVED.displayName && issue.citizenRating == null,
                    onRateClick = { feedbackTarget = issue }
                )
            }
        }

        item {
            SectionHeader(
                title = "Community Progress & 7-Stage Tracker",
                subtitle = "Submitted → AI Analysed → Prioritised → Assigned → In Progress → Verification → Resolved",
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }

        items(communityReports, key = { it.id }) { issue ->
            CitizenReportTrackerCard(
                issue = issue,
                showFeedbackOption = false,
                onRateClick = {}
            )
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

    val targetForRating = feedbackTarget
    if (targetForRating != null) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { feedbackTarget = null },
            title = { Text("Rate Resolution (${targetForRating.complaintCode})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Rating: $rating / 5", fontWeight = FontWeight.Bold)
                    Slider(
                        value = rating.toFloat(),
                        onValueChange = { rating = it.toInt() },
                        valueRange = 1f..5f,
                        steps = 3
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Feedback on field work") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitFeedback(targetForRating, rating, comment)
                    feedbackTarget = null
                }) {
                    Text("Submit Rating")
                }
            },
            dismissButton = {
                TextButton(onClick = { feedbackTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CitizenReportTrackerCard(
    issue: Issue,
    showFeedbackOption: Boolean,
    onRateClick: () -> Unit
) {
    val currentStage = IssueStatus.entries.firstOrNull { it.displayName == issue.status } ?: IssueStatus.AI_ANALYSED
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(issue.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (issue.syncStatus == "QUEUED_OFFLINE") {
                    RiskBadge("QUEUED")
                } else {
                    ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                }
            }
            Text(
                "${if (issue.complaintCode.isNotBlank()) "${issue.complaintCode} • " else ""}Ward ${issue.wardNumber} • ${issue.category} • AI Priority ${issue.priorityScore}/100",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(
                progress = { (currentStage.stepIndex + 1) / 7f },
                modifier = Modifier.fillMaxWidth(),
                color = CivicEmeraldSecondary
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Stage ${currentStage.stepIndex + 1}/7: ${currentStage.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CivicEmeraldSecondary,
                    fontWeight = FontWeight.Bold
                )
                if (showFeedbackOption) {
                    TextButton(onClick = onRateClick) {
                        Text("Rate Resolution")
                    }
                } else if (issue.citizenRating != null) {
                    Text("Rated ${issue.citizenRating}/5", style = MaterialTheme.typography.labelSmall, color = CivicBluePrimary)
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
                        "Read-only aggregate dashboard for ${uiState.activePanchayat?.name ?: "Moulivakkam"}. Personal citizen contacts, private complaints, and sensitive records are never displayed.",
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onNavigate(Routes.PANCHAYAT_PROFILE) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Panchayat Profile")
                }
                OutlinedButton(
                    onClick = { onNavigate(Routes.DATA_SOURCES) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Data Sources")
                }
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
        isEmergency: Boolean,
        customLat: Double?,
        customLng: Double?,
        villageId: String?,
        isSensitive: Boolean
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedWard by remember { mutableIntStateOf(3) }
    var selectedVillageId by remember(uiState.villages) { mutableStateOf(uiState.villages.firstOrNull()?.id) }
    var selectedCategory by remember { mutableStateOf(IssueCategory.DRAINAGE) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var affectedText by remember { mutableStateOf("80") }
    var contact by remember { mutableStateOf(uiState.authSession?.phone ?: "") }
    var consentChecked by remember { mutableStateOf(true) }
    var isEmergency by remember { mutableStateOf(false) }
    var isSensitive by remember { mutableStateOf(false) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var capturedLat by remember { mutableStateOf<Double?>(null) }
    var capturedLng by remember { mutableStateOf<Double?>(null) }
    var locationStatus by remember { mutableStateOf("Using ward center coordinates") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedPhotoUri = uri
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val loc = readLastKnownLocation(context)
            if (loc != null) {
                capturedLat = loc.first
                capturedLng = loc.second
                locationStatus = "GPS captured (${"%.4f".format(loc.first)}, ${"%.4f".format(loc.second)})"
            } else {
                locationStatus = "GPS unavailable on device — using Panchayat ward center"
            }
        } else {
            locationStatus = "Location permission denied — using Panchayat ward center"
        }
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
                subtitle = "${uiState.activePanchayat?.name ?: "Moulivakkam"} • Auto-generates CNX Complaint ID & works offline",
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }

        if (uiState.villages.isNotEmpty()) {
            item {
                Text("1. Village / Habitation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.villages.take(4).forEach { v ->
                        FilterChip(
                            selected = selectedVillageId == v.id,
                            onClick = { selectedVillageId = v.id },
                            label = { Text(v.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        item {
            Text("2. Problem Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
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
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description & Exact Landmark") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }

        item {
            Text("3. Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
            Text("4. Ward ($selectedWard of $maxWards) & GPS", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Slider(
                value = selectedWard.toFloat(),
                onValueChange = { selectedWard = it.toInt() },
                valueRange = 1f..maxWards.toFloat(),
                steps = (maxWards - 2).coerceAtLeast(0)
            )
            OutlinedButton(
                onClick = {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        val loc = readLastKnownLocation(context)
                        if (loc != null) {
                            capturedLat = loc.first
                            capturedLng = loc.second
                            locationStatus = "GPS captured (${"%.4f".format(loc.first)}, ${"%.4f".format(loc.second)})"
                        } else {
                            locationStatus = "GPS unavailable on device — using Panchayat ward center"
                        }
                    } else {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Use Current GPS Location")
            }
            Text(
                text = locationStatus,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
            Text("5. Photo Evidence (Zero-Permission Photo Picker)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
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
                Checkbox(checked = isSensitive, onCheckedChange = { isSensitive = it })
                Text("Mark complaint sensitive (restricted from Public Viewer & other citizens)", style = MaterialTheme.typography.bodySmall)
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
                            isEmergency,
                            capturedLat,
                            capturedLng,
                            selectedVillageId,
                            isSensitive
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

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Pair<Double, Double>? {
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        val net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        val best = gps ?: net ?: return null
        best.latitude to best.longitude
    }.getOrNull()
}
