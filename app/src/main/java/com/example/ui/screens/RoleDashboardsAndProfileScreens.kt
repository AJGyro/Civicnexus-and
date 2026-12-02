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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.domain.auth.AccessPolicy
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.Routes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResolverAndNgoDashboard(
    uiState: CivicNexusUiState,
    onUpdateCaseStatus: (Issue, IssueStatus, String) -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                        text = "${session?.organizationName ?: session?.role?.label ?: "Partner Portal"} • ${uiState.activePanchayat?.name ?: ""}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "Assigned civic work execution & completion evidence portal. Citizen contact numbers remain protected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    if (session?.verificationStatus != VerificationStatus.VERIFIED) {
                        Surface(color = RiskMediumBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "Verification Pending — Status mutations disabled until approved by Panchayat Admin.",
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
                StatChipCard("Assigned Cases", "${cases.size}", Modifier.weight(1f))
                StatChipCard(
                    "In Progress",
                    "${cases.count { it.status == IssueStatus.IN_PROGRESS.displayName }}",
                    Modifier.weight(1f)
                )
                StatChipCard(
                    "Verification",
                    "${cases.count { it.status == IssueStatus.VERIFICATION.displayName }}",
                    Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                title = "Assigned Panchayat Cases",
                subtitle = "Strictly scoped to authorised organisation & Panchayat",
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }

        if (cases.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No cases currently assigned to your organisation.", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Panchayat Officials assign cases from the Resolver Matching workflow.",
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
                            "${issue.complaintCode.ifBlank { issue.id }} • Ward ${issue.wardNumber} • ${issue.category} • Status: ${issue.status}",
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
                                    Text("Accept & Start")
                                }
                            } else if (issue.status == IssueStatus.IN_PROGRESS.displayName) {
                                Button(
                                    onClick = { onUpdateCaseStatus(issue, IssueStatus.VERIFICATION, "Ready for inspection") },
                                    enabled = canUpdate,
                                    colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Mark Completed")
                                }
                            }
                            OutlinedButton(
                                onClick = { onNavigate(Routes.EVIDENCE) },
                                enabled = canUpdate,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Upload Evidence")
                            }
                        }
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
                        text = "${active?.name ?: "Moulivakkam"} Gram Panchayat",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "${active?.blockName ?: "Kundrathur"} Block • ${active?.districtName ?: "Kancheepuram"} District • ${active?.stateName ?: "Tamil Nadu"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "LGD Code: ${active?.lgdCode ?: "-"} • Pincode: ${active?.pincode ?: "-"} • Status: ${active?.status ?: "ACTIVE"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Administrative Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ProfileKeyValue("Panchayat Office", active?.contactOffice ?: "-")
                    ProfileKeyValue("Wards", "${active?.wardCount ?: uiState.wards.size}")
                    ProfileKeyValue("Mapped Villages", "${uiState.villages.size}")
                    ProfileKeyValue(
                        "Official Census Population",
                        active?.officialPopulation?.toString() ?: "Data unavailable (no unverified figure invented)"
                    )
                    ProfileKeyValue("Last Updated", active?.lastUpdatedDate ?: "2025-11-15")
                    ProfileKeyValue("Government Works Listed", "${uiState.works.size}")
                }
            }
        }

        item {
            SectionHeader(
                title = "Dataset Provenance & Sources",
                subtitle = "Every dataset in this Panchayat discloses its origin",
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
                        "Source Date: ${src.referenceDate} • Collected: ${src.collectionDate}",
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
                Text("Open Full Data Transparency Ledger")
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
                        title = "Multi-Panchayat Directory (${uiState.panchayats.size})",
                        subtitle = "Add or activate Panchayats dynamically",
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { showAddPanchayatDialog = true },
                        modifier = Modifier.testTag("add_panchayat_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Panchayat")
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
                            Text("${p.blockName} Block • LGD ${p.lgdCode} • ${p.wardCount} Wards", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(onClick = { onTogglePanchayatStatus(p) }) {
                            Text(if (p.status == "ACTIVE") "Disable" else "Enable")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "User & Partner Verification (${uiState.managedUsers.size})",
                subtitle = "Approve or suspend Panchayat Officials, Resolvers & NGOs"
            )
        }

        items(uiState.managedUsers, key = { it.id }) { user ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${user.roleMode} • ${user.panchayatName.ifBlank { user.panchayatId }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CivicBluePrimary
                            )
                        }
                        RiskBadge(user.verificationStatus)
                    }
                    if (!user.organizationName.isNullOrBlank()) {
                        Text("Org: ${user.organizationName} (Reg: ${user.registrationNumber ?: "-"})", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "Account: ${user.accountStatus} • ${if (user.isDemoAccount) "DEMO ACCOUNT" else user.email}",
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
                                    Text("Approve")
                                }
                            }
                            if (user.accountStatus != AccountStatus.DEACTIVATED.name) {
                                OutlinedButton(
                                    onClick = { onVerifyUser(user, VerificationStatus.SUSPENDED, AccountStatus.DEACTIVATED) }
                                ) {
                                    Text("Deactivate")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onVerifyUser(user, VerificationStatus.VERIFIED, AccountStatus.ACTIVE) }
                                ) {
                                    Text("Reactivate")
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
        title = { Text("Add New Panchayat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Panchayat Name") }, singleLine = true)
                OutlinedTextField(value = block, onValueChange = { block = it }, label = { Text("Block") }, singleLine = true)
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, singleLine = true)
                OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = lgd, onValueChange = { lgd = it }, label = { Text("LGD Code") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text("Pincode") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = wardsText, onValueChange = { wardsText = it.filter { c -> c.isDigit() } }, label = { Text("Wards") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = office, onValueChange = { office = it }, label = { Text("Office Name") }, modifier = Modifier.weight(1.6f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onCreate(name, block, district, state, lgd, pincode, wardsText.toIntOrNull() ?: 6, office)
            }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AuditLogsScreen(
    uiState: CivicNexusUiState,
    modifier: Modifier = Modifier
) {
    val formatter = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("audit_logs_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Governance Audit Trail (${uiState.auditLogs.size})",
                subtitle = "Immutable chronological log of approvals, assignments & account events"
            )
        }
        items(uiState.auditLogs, key = { it.id }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CivicBluePrimary)
                        Text(formatter.format(Date(log.timestampMillis)), style = MaterialTheme.typography.labelSmall)
                    }
                    Text("${log.actorName} (${log.actorRole}) • Panchayat: ${log.panchayatId}", style = MaterialTheme.typography.bodySmall)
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
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("notifications_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Governance Notifications",
                subtitle = "${uiState.unreadNotificationsCount} unread alerts"
            )
        }
        if (uiState.notifications.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Text(
                        "No notifications yet for this Panchayat session.",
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
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (!notif.isRead) {
                                TextButton(onClick = { onMarkRead(notif.id) }) {
                                    Text("Mark Read")
                                }
                            }
                        }
                        Text(notif.message, style = MaterialTheme.typography.bodySmall)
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
                            text = session?.displayName ?: "Guest",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Surface(color = MaterialTheme.colorScheme.onPrimary, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = session?.role?.badgeShort ?: "USER",
                                color = CivicBluePrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = "${session?.role?.label ?: ""} • ${session?.panchayatName ?: uiState.activePanchayat?.name ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "Verification: ${session?.verificationStatus?.label ?: "Verified"}${if (session?.isDemoAccount == true) " • DEMO ACCOUNT" else ""}",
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
                        Text("Account Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        ProfileKeyValue("Email", session.email.ifBlank { "-" })
                        ProfileKeyValue(
                            "Panchayat Lock",
                            if (AccessPolicy.canSwitchPanchayat(session)) "Multi-Panchayat Enabled" else "Locked to ${session.panchayatName}"
                        )
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("Mobile Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onUpdateProfile(nameInput, phoneInput) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Profile Changes")
                        }
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Change Password")
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Preferred Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = uiState.language == lang,
                                onClick = { onSwitchLanguage(lang) },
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
                Text("Sign Out / Switch Account", fontWeight = FontWeight.Bold)
            }
        }

        if (session != null && session.role != UserRole.PUBLIC_VIEWER && !session.isDemoAccount) {
            item {
                OutlinedButton(
                    onClick = { showDeactivateDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RiskHighColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Deactivate My Account")
                }
            }
        }
    }

    if (showChangePasswordDialog) {
        var currentPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = { currentPass = it },
                        label = { Text("Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("New Password (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onChangePassword(currentPass, newPass) { showChangePasswordDialog = false }
                }) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            title = { Text("Deactivate Account?") },
            text = { Text("Your account will be marked INACTIVE and signed out immediately.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeactivateDialog = false
                        onDeactivateAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RiskHighColor)
                ) {
                    Text("Deactivate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) { Text("Cancel") }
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
