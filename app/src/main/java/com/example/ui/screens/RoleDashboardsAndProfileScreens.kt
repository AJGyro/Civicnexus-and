package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.*
import com.example.domain.auth.AccessPolicy
import com.example.domain.util.LocaleFormatter
import com.example.domain.util.LocaleFormatter.labelRes
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.Routes

@Composable
fun ResolverAndNgoDashboard(
    uiState: CivicNexusUiState,
    onUpdateCaseStatus: (Issue, IssueStatus, String) -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = uiState.language
    val session = uiState.authSession
    val cases = uiState.assignedCases
    val canUpdate = session != null && Permission.UPDATE_CASE_STATUS in session.permissions

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("resolver_dashboard_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CivicBluePrimary)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${session?.organizationName ?: session?.role?.let { stringResource(it.labelRes()) } ?: ""} • ${uiState.activePanchayat?.name ?: ""}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = stringResource(R.string.res_portal_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    if (session?.verificationStatus != VerificationStatus.VERIFIED) {
                        Surface(color = RiskMediumBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = stringResource(R.string.res_pending_banner),
                                style = MaterialTheme.typography.labelSmall,
                                color = RiskMediumColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChipCard(
                    stringResource(R.string.res_stat_assigned),
                    LocaleFormatter.formatNumber(cases.size, lang),
                    Modifier.weight(1f)
                )
                StatChipCard(
                    stringResource(R.string.issue_status_in_progress),
                    LocaleFormatter.formatNumber(cases.count { it.status == IssueStatus.IN_PROGRESS.displayName }, lang),
                    Modifier.weight(1f)
                )
                StatChipCard(
                    stringResource(R.string.issue_status_verification),
                    LocaleFormatter.formatNumber(cases.count { it.status == IssueStatus.VERIFICATION.displayName }, lang),
                    Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.res_assigned_section),
                subtitle = stringResource(R.string.res_assigned_sub),
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }

        if (cases.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.res_empty_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.res_empty_sub),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            items(cases.take(25), key = { it.id }) { issue ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(issue.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            RiskBadge(issue.recurrenceLevel)
                        }
                        Text(
                            "${issue.complaintCode.ifBlank { issue.id }} • ${stringResource(R.string.prob_ward_n, issue.wardNumber)} • ${LocaleFormatter.localizedIssueCategory(context, issue.category)} • ${LocaleFormatter.localizedIssueStatus(context, issue.status)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (issue.status == IssueStatus.ASSIGNED.displayName) {
                                Button(
                                    onClick = { onUpdateCaseStatus(issue, IssueStatus.IN_PROGRESS, "Accepted by resolver") },
                                    enabled = canUpdate,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.res_btn_accept_start))
                                }
                            } else if (issue.status == IssueStatus.IN_PROGRESS.displayName) {
                                Button(
                                    onClick = { onUpdateCaseStatus(issue, IssueStatus.VERIFICATION, "Ready for inspection") },
                                    enabled = canUpdate,
                                    colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.res_btn_mark_completed))
                                }
                            }
                            OutlinedButton(
                                onClick = { onNavigate(Routes.EVIDENCE) },
                                enabled = canUpdate,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.res_btn_upload_evidence))
                            }
                        }
                    }
                }
            }
        }

        if (session?.role == UserRole.NGO_CSR && uiState.communityInitiatives.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(R.string.ngo_opportunities_title),
                    subtitle = stringResource(R.string.ngo_opportunities_sub),
                    provenance = DataProvenance.SYNTHETIC_PROTOTYPE
                )
            }
            items(uiState.communityInitiatives, key = { "ngo_opp_${it.id}" }) { initiative ->
                Card(
                    modifier = Modifier.testTag("ngo_opportunity_card_${initiative.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                initiative.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            RiskBadge(initiative.status)
                        }
                        Text(initiative.needSummary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${initiative.supportPartnerType} • ${LocaleFormatter.formatCurrencyInr(initiative.estimatedNeedInr, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicEmeraldSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChipCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = CivicBluePrimary)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun PanchayatProfileScreen(
    uiState: CivicNexusUiState,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = uiState.activePanchayat
    val lang = uiState.language
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("panchayat_profile_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CivicBluePrimary)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.panchayat_gp_title, active?.name ?: "Moulivakkam"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = stringResource(
                            R.string.panchayat_hierarchy,
                            active?.blockName ?: "Kundrathur",
                            active?.districtName ?: "Kancheepuram",
                            active?.stateName ?: "Tamil Nadu"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "LGD: ${active?.lgdCode ?: "-"} • Pincode: ${active?.pincode ?: "-"} • ${active?.status ?: "ACTIVE"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.panchayat_admin_profile), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ProfileKeyValue(stringResource(R.string.panchayat_office), active?.contactOffice ?: "-")
                    ProfileKeyValue(stringResource(R.string.panchayat_wards), LocaleFormatter.formatNumber(active?.wardCount ?: uiState.wards.size, lang))
                    ProfileKeyValue(stringResource(R.string.panchayat_villages), LocaleFormatter.formatNumber(uiState.villages.size, lang))
                    ProfileKeyValue(
                        stringResource(R.string.panchayat_census_pop),
                        active?.officialPopulation?.let { LocaleFormatter.formatNumber(it, lang) }
                            ?: stringResource(R.string.official_pop_unavailable)
                    )
                    ProfileKeyValue(stringResource(R.string.panchayat_last_updated), active?.lastUpdatedDate ?: "2025-11-15")
                    ProfileKeyValue(stringResource(R.string.panchayat_works_listed), LocaleFormatter.formatNumber(uiState.works.size, lang))
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.panchayat_provenance_title),
                subtitle = stringResource(R.string.panchayat_provenance_sub),
                provenance = DataProvenance.OFFICIAL_PUBLIC
            )
        }
        items(uiState.dataSources, key = { it.id }) { src ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(src.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(src.classification, style = MaterialTheme.typography.labelSmall, color = CivicBluePrimary)
                    }
                    Text(src.description, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "${src.referenceDate} • ${src.collectionDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onNavigate(Routes.DATA_SOURCES) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.panchayat_open_ledger))
            }
        }
    }
}

@Composable
fun SuperAdminUsersAndPanchayatsScreen(
    uiState: CivicNexusUiState,
    onCreatePanchayat: (
        name: String,
        blockName: String,
        districtName: String,
        stateName: String,
        lgdCode: String,
        pincode: String,
        wardCount: Int,
        centerLat: Double,
        centerLng: Double,
        contactOffice: String
    ) -> Unit,
    onTogglePanchayatStatus: (Panchayat) -> Unit,
    onVerifyUser: (UserProfile, VerificationStatus, AccountStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isSuperAdmin = uiState.authSession?.role == UserRole.SUPER_ADMIN
    var showAddPanchayatDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("user_management_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isSuperAdmin) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = stringResource(R.string.admin_panchayat_dir, uiState.panchayats.size),
                        subtitle = stringResource(R.string.admin_panchayat_dir_sub),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { showAddPanchayatDialog = true },
                        modifier = Modifier.testTag("add_panchayat_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.admin_add_panchayat))
                    }
                }
            }

            items(uiState.panchayats, key = { it.id }) { p ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${p.name} (${p.status})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${p.blockName} • LGD ${p.lgdCode} • ${p.wardCount} ${stringResource(R.string.panchayat_wards)}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(onClick = { onTogglePanchayatStatus(p) }) {
                            Text(
                                stringResource(
                                    if (p.status == "ACTIVE") R.string.admin_disable else R.string.admin_enable
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.admin_user_verif_title, uiState.managedUsers.size),
                subtitle = stringResource(R.string.admin_user_verif_sub)
            )
        }

        items(uiState.managedUsers, key = { it.id }) { user ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${LocaleFormatter.localizedUserRole(context, user.roleMode)} • ${user.panchayatName.ifBlank { user.panchayatId }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CivicBluePrimary
                            )
                        }
                        RiskBadge(user.verificationStatus)
                    }
                    if (!user.organizationName.isNullOrBlank()) {
                        Text("${user.organizationName} (${user.registrationNumber ?: "-"})", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "${user.accountStatus} • ${if (user.isDemoAccount) stringResource(R.string.auth_demo_badge) else user.email}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (user.id != uiState.authSession?.userId) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (user.verificationStatus != VerificationStatus.VERIFIED.name) {
                                Button(
                                    onClick = { onVerifyUser(user, VerificationStatus.VERIFIED, AccountStatus.ACTIVE) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary)
                                ) {
                                    Text(stringResource(R.string.admin_btn_approve))
                                }
                            }
                            if (user.accountStatus != AccountStatus.DEACTIVATED.name) {
                                OutlinedButton(
                                    onClick = { onVerifyUser(user, VerificationStatus.SUSPENDED, AccountStatus.DEACTIVATED) }
                                ) {
                                    Text(stringResource(R.string.admin_btn_deactivate))
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onVerifyUser(user, VerificationStatus.VERIFIED, AccountStatus.ACTIVE) }
                                ) {
                                    Text(stringResource(R.string.admin_btn_reactivate))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPanchayatDialog) {
        AddPanchayatDialog(
            onDismiss = { showAddPanchayatDialog = false },
            onCreate = { name, block, district, state, lgd, pin, wards, office ->
                onCreatePanchayat(name, block, district, state, lgd, pin, wards, 12.95, 80.10, office)
                showAddPanchayatDialog = false
            }
        )
    }
}

@Composable
private fun AddPanchayatDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var block by remember { mutableStateOf("Kundrathur") }
    var district by remember { mutableStateOf("Kancheepuram") }
    var state by remember { mutableStateOf("Tamil Nadu") }
    var lgd by remember { mutableStateOf("225499") }
    var pincode by remember { mutableStateOf("600116") }
    var wardsText by remember { mutableStateOf("6") }
    var office by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.admin_field_panchayat_name)) }, singleLine = true)
                OutlinedTextField(value = block, onValueChange = { block = it }, label = { Text(stringResource(R.string.admin_field_block)) }, singleLine = true)
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text(stringResource(R.string.admin_field_district)) }, singleLine = true)
                OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text(stringResource(R.string.admin_field_state)) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = lgd, onValueChange = { lgd = it }, label = { Text(stringResource(R.string.admin_field_lgd)) }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text(stringResource(R.string.admin_field_pincode)) }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = wardsText, onValueChange = { wardsText = it.filter { c -> c.isDigit() } }, label = { Text(stringResource(R.string.admin_field_wards)) }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = office, onValueChange = { office = it }, label = { Text(stringResource(R.string.admin_field_office)) }, modifier = Modifier.weight(1.6f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onCreate(name, block, district, state, lgd, pincode, wardsText.toIntOrNull() ?: 6, office)
            }) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
fun AuditLogsScreen(
    uiState: CivicNexusUiState,
    modifier: Modifier = Modifier
) {
    val lang = uiState.language
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("audit_logs_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.audit_title, uiState.auditLogs.size),
                subtitle = stringResource(R.string.audit_sub)
            )
        }
        items(uiState.auditLogs, key = { it.id }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CivicBluePrimary)
                        Text(LocaleFormatter.formatShortDateTime(log.timestampMillis, lang), style = MaterialTheme.typography.labelSmall)
                    }
                    Text("${log.actorName} (${log.actorRole}) • ${log.panchayatId}", style = MaterialTheme.typography.bodySmall)
                    Text("${log.recordType} [${log.recordId}]: ${log.previousStatus} → ${log.newStatus}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    if (log.notes.isNotBlank()) {
                        Text(log.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    uiState: CivicNexusUiState,
    onMarkRead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = uiState.language
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("notifications_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.notif_title),
                subtitle = stringResource(R.string.notif_unread_count, uiState.unreadNotificationsCount)
            )
        }
        if (uiState.notifications.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Text(
                        stringResource(R.string.notif_empty),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(uiState.notifications, key = { it.id }) { notif ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface else CivicBlueContainer.copy(alpha = 0.45f)
                    )
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                LocaleFormatter.resolveNotificationTitle(context, notif),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (!notif.isRead) {
                                TextButton(onClick = { onMarkRead(notif.id) }) {
                                    Text(stringResource(R.string.notif_mark_read))
                                }
                            }
                        }
                        Text(LocaleFormatter.resolveNotificationMessage(context, notif), style = MaterialTheme.typography.bodySmall)
                        Text(
                            LocaleFormatter.formatShortDateTime(notif.createdAtMillis, lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    uiState: CivicNexusUiState,
    onUpdateProfile: (String, String) -> Unit,
    onChangePassword: (String, String, () -> Unit) -> Unit,
    onDeactivateAccount: () -> Unit,
    onSwitchLanguage: (AppLanguage) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val session = uiState.authSession
    var nameInput by remember(session?.displayName) { mutableStateOf(session?.displayName ?: "") }
    var phoneInput by remember(session?.phone) { mutableStateOf(session?.phone ?: "") }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDeactivateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CivicBluePrimary)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = session?.displayName ?: stringResource(R.string.role_public_viewer),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Surface(color = MaterialTheme.colorScheme.onPrimary, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = session?.role?.let { stringResource(it.labelRes()) } ?: "",
                                color = CivicBluePrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = "${session?.role?.let { stringResource(it.labelRes()) } ?: ""} • ${session?.panchayatName ?: uiState.activePanchayat?.name ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "${session?.verificationStatus?.let { stringResource(it.labelRes()) } ?: ""}${if (session?.isDemoAccount == true) " • ${stringResource(R.string.auth_demo_badge)}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
            }
        }

        if (session != null && session.role != UserRole.PUBLIC_VIEWER) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.profile_account_details), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        ProfileKeyValue(stringResource(R.string.profile_email), session.email.ifBlank { "-" })
                        ProfileKeyValue(
                            stringResource(R.string.profile_panchayat_lock),
                            if (AccessPolicy.canSwitchPanchayat(session)) {
                                stringResource(R.string.profile_multi_enabled)
                            } else {
                                stringResource(R.string.profile_locked_to, session.panchayatName)
                            }
                        )
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text(stringResource(R.string.profile_display_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text(stringResource(R.string.profile_mobile)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onUpdateProfile(nameInput, phoneInput) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.profile_save_changes))
                        }
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.profile_change_password))
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.preferred_language), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = uiState.language == lang,
                                onClick = { onSwitchLanguage(lang) },
                                modifier = Modifier.testTag("profile_lang_${lang.code}"),
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(containerColor = CivicAmberTertiary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.profile_sign_out), fontWeight = FontWeight.Bold)
            }
        }

        if (session != null && session.role != UserRole.PUBLIC_VIEWER && !session.isDemoAccount) {
            item {
                OutlinedButton(
                    onClick = { showDeactivateDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RiskHighColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.profile_deactivate_btn))
                }
            }
        }
    }

    if (showChangePasswordDialog) {
        var currentPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text(stringResource(R.string.profile_change_password)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = { currentPass = it },
                        label = { Text(stringResource(R.string.profile_current_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text(stringResource(R.string.auth_new_password_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onChangePassword(currentPass, newPass) { showChangePasswordDialog = false }
                }) {
                    Text(stringResource(R.string.action_update))
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            title = { Text(stringResource(R.string.profile_deactivate_title)) },
            text = { Text(stringResource(R.string.profile_deactivate_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeactivateDialog = false
                        onDeactivateAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RiskHighColor)
                ) {
                    Text(stringResource(R.string.admin_btn_deactivate))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun ProfileKeyValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
