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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.MyLocation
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
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.*
import com.example.domain.util.LocaleFormatter
import com.example.domain.util.LocaleFormatter.labelRes
import com.example.domain.util.MultilingualCivicHelper
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CivicBlueContainer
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
    val lang = uiState.language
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
                        stringResource(
                            R.string.cit_welcome,
                            uiState.authSession?.displayName ?: stringResource(R.string.role_citizen),
                            uiState.activePanchayat?.name ?: "Moulivakkam"
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        stringResource(R.string.cit_hero_sub),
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
                            Text(stringResource(R.string.cit_btn_report), fontWeight = FontWeight.Bold, maxLines = 1)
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
                            Text(stringResource(R.string.cit_btn_panchayat_info), maxLines = 1)
                        }
                    }
                }
            }
        }

        // Citizen status breakdown
        item {
            val activeList = myOwnReports.ifEmpty { communityReports }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransparencyStat(
                    stringResource(R.string.cit_stat_my_reports),
                    LocaleFormatter.formatNumber(myOwnReports.size, lang),
                    Modifier.weight(1f)
                )
                TransparencyStat(
                    stringResource(R.string.cit_stat_in_progress),
                    LocaleFormatter.formatNumber(activeList.count { it.status != IssueStatus.RESOLVED.displayName }, lang),
                    Modifier.weight(1f)
                )
                TransparencyStat(
                    stringResource(R.string.cit_stat_resolved),
                    LocaleFormatter.formatNumber(activeList.count { it.status == IssueStatus.RESOLVED.displayName }, lang),
                    Modifier.weight(1f)
                )
            }
        }

        if (myOwnReports.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(R.string.cit_my_complaints_title, myOwnReports.size),
                    subtitle = stringResource(R.string.cit_my_complaints_sub),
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
                title = stringResource(R.string.cit_community_progress_title),
                subtitle = stringResource(R.string.cit_community_progress_sub),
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
                title = stringResource(R.string.cit_initiatives_title),
                subtitle = stringResource(R.string.cit_initiatives_sub),
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }
        items(uiState.communityInitiatives, key = { it.id }) { init ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(init.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(init.needSummary, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "${init.status} • ${init.supportPartnerType}",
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
            title = { Text(stringResource(R.string.cit_rate_dialog_title, targetForRating.complaintCode)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.cit_rating_value, rating), fontWeight = FontWeight.Bold)
                    Slider(
                        value = rating.toFloat(),
                        onValueChange = { rating = it.toInt() },
                        valueRange = 1f..5f,
                        steps = 3
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(stringResource(R.string.cit_feedback_label)) },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitFeedback(targetForRating, rating, comment)
                    feedbackTarget = null
                }) {
                    Text(stringResource(R.string.cit_submit_rating))
                }
            },
            dismissButton = {
                TextButton(onClick = { feedbackTarget = null }) { Text(stringResource(R.string.action_cancel)) }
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
    val context = LocalContext.current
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
                    RiskBadge(stringResource(R.string.status_queued_offline))
                } else {
                    ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                }
            }
            Text(
                "${if (issue.complaintCode.isNotBlank()) "${issue.complaintCode} • " else ""}${stringResource(R.string.prob_ward_n, issue.wardNumber)} • ${LocaleFormatter.localizedIssueCategory(context, issue.category)} • ${issue.priorityScore}/100",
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
                    stringResource(
                        R.string.cit_stage_label,
                        currentStage.stepIndex + 1,
                        stringResource(currentStage.labelRes())
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = CivicEmeraldSecondary,
                    fontWeight = FontWeight.Bold
                )
                if (showFeedbackOption) {
                    TextButton(onClick = onRateClick) {
                        Text(stringResource(R.string.cit_rate_resolution))
                    }
                } else if (issue.citizenRating != null) {
                    Text(
                        stringResource(R.string.cit_rated_badge, issue.citizenRating),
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
    val context = LocalContext.current
    val lang = uiState.language
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.pub_portal_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        ProvenanceBadge(DataProvenance.OFFICIAL_PUBLIC)
                    }
                    Text(
                        stringResource(R.string.pub_portal_sub, uiState.activePanchayat?.name ?: "Moulivakkam"),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransparencyStat(stringResource(R.string.kpi_open_issues), LocaleFormatter.formatNumber(uiState.openIssuesCount, lang), Modifier.weight(1f))
                TransparencyStat(stringResource(R.string.cit_stat_resolved), LocaleFormatter.formatNumber(uiState.resolvedIssuesCount, lang), Modifier.weight(1f))
                TransparencyStat(stringResource(R.string.kpi_gov_works), LocaleFormatter.formatNumber(uiState.works.size, lang), Modifier.weight(1f))
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.pub_works_title),
                subtitle = stringResource(R.string.pub_works_sub),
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
                    Text(work.sourceName, style = MaterialTheme.typography.labelSmall, color = CivicBluePrimary)
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.pub_hotspots_title),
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
                        Text(
                            "${stringResource(R.string.prob_ward_n, cluster.wardNumber)} • ${LocaleFormatter.localizedIssueCategory(context, cluster.category)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${stringResource(R.string.dl_reports_count, cluster.reportCount)} • ${stringResource(R.string.dl_people_count, cluster.affectedPopulation)}",
                            style = MaterialTheme.typography.bodySmall
                        )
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
                    Text(stringResource(R.string.home_shortcut_panchayat_profile))
                }
                OutlinedButton(
                    onClick = { onNavigate(Routes.DATA_SOURCES) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.pub_btn_data_sources))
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
    val defaultLocStatus = stringResource(R.string.report_gps_default)
    var locationStatus by remember(defaultLocStatus) { mutableStateOf(defaultLocStatus) }

    val detectedLangCode = remember(title, description, uiState.language) {
        MultilingualCivicHelper.detectInputLanguage(title, description, uiState.language)
    }
    val suggestedCategory = remember(title, description) {
        MultilingualCivicHelper.suggestCategory(title, description)
    }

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
                locationStatus = context.getString(
                    R.string.report_gps_captured,
                    "%.4f".format(loc.first),
                    "%.4f".format(loc.second)
                )
            } else {
                locationStatus = context.getString(R.string.report_gps_unavailable)
            }
        } else {
            locationStatus = context.getString(R.string.report_gps_denied)
        }
    }

    val maxWards = uiState.activePanchayat?.wardCount ?: 8

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("citizen_report_form_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.report_form_title),
                subtitle = stringResource(R.string.report_form_sub, uiState.activePanchayat?.name ?: "Moulivakkam"),
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }

        if (uiState.villages.isNotEmpty()) {
            item {
                Text(stringResource(R.string.report_step_village), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
            Text(stringResource(R.string.report_step_details), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.report_title_label)) },
                placeholder = { Text(stringResource(R.string.report_title_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("citizen_title_input"),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.report_desc_label)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("citizen_description_input"),
                minLines = 3
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.Translate, contentDescription = null, tint = CivicBluePrimary, modifier = Modifier.size(16.dp))
                Text(
                    text = stringResource(
                        R.string.report_detected_lang_hint,
                        MultilingualCivicHelper.languageDisplayName(detectedLangCode)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = CivicBluePrimary,
                    modifier = Modifier.testTag("detected_input_language_label")
                )
            }
            if (suggestedCategory != null && suggestedCategory != selectedCategory) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = CivicBlueContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.report_suggested_cat,
                                stringResource(suggestedCategory.labelRes())
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { selectedCategory = suggestedCategory }) {
                            Text(stringResource(R.string.report_apply_suggestion))
                        }
                    }
                }
            }
        }

        item {
            Text(stringResource(R.string.report_step_category), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(IssueCategory.DRAINAGE, IssueCategory.WATER, IssueCategory.ROADS, IssueCategory.WASTE).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(stringResource(cat.labelRes()), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        item {
            Text(stringResource(R.string.report_step_ward_gps, selectedWard, maxWards), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                            locationStatus = context.getString(
                                R.string.report_gps_captured,
                                "%.4f".format(loc.first),
                                "%.4f".format(loc.second)
                            )
                        } else {
                            locationStatus = context.getString(R.string.report_gps_unavailable)
                        }
                    } else {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.report_use_gps))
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
                    label = { Text(stringResource(R.string.report_people_affected)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text(stringResource(R.string.report_optional_contact)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
        }

        item {
            Text(stringResource(R.string.report_step_photo), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                Text(
                    stringResource(
                        if (pickedPhotoUri == null) R.string.report_pick_photo else R.string.report_photo_attached
                    )
                )
            }
            if (pickedPhotoUri != null) {
                Spacer(Modifier.height(8.dp))
                AsyncImage(
                    model = pickedPhotoUri,
                    contentDescription = stringResource(R.string.report_photo_attached),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = isEmergency, onCheckedChange = { isEmergency = it })
                Text(stringResource(R.string.report_emergency_flag), style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = isSensitive, onCheckedChange = { isSensitive = it })
                Text(stringResource(R.string.report_sensitive_flag), style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = consentChecked, onCheckedChange = { consentChecked = it })
                Text(stringResource(R.string.report_consent_flag), style = MaterialTheme.typography.bodySmall)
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
                    Text(stringResource(R.string.action_cancel))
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
                    Text(stringResource(R.string.report_submit_btn))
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
