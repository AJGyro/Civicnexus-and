package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.Panchayat
import com.example.data.model.UserRole
import com.example.data.model.Village
import com.example.domain.auth.CitizenRegistrationRequest
import com.example.domain.auth.PartnerRegistrationRequest
import com.example.domain.util.LocaleFormatter.labelRes
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuthUiState

@Composable
fun AuthSplashScreen(modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize(), color = CivicBluePrimary) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.AccountBalance,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
            )
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
fun AuthEntryScreen(
    authState: AuthUiState,
    panchayats: List<Panchayat>,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onLogin: (String, String) -> Unit,
    onOpenCreateAccount: () -> Unit,
    onRequestResetOtp: (String) -> Unit,
    onResetPassword: (identifier: String, otp: String, newPass: String, onDone: () -> Unit) -> Unit,
    onContinueAsPublicViewer: (panchayatId: String) -> Unit,
    onDemoRoleLogin: (UserRole, String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var selectedDemoPanchayatId by remember(panchayats) {
        mutableStateOf(panchayats.firstOrNull()?.id ?: "moulivakkam")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("auth_entry_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Government-style Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CivicBluePrimary),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = stringResource(R.string.app_name),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = stringResource(R.string.app_subtitle),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val active = selectedLanguage == lang
                            FilterChip(
                                selected = active,
                                onClick = { onSelectLanguage(lang) },
                                modifier = Modifier.testTag("auth_lang_${lang.code}"),
                                label = {
                                    Text(
                                        lang.displayName,
                                        color = if (active) CivicBluePrimary else MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = CivicBluePrimary
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f)
                                )
                            )
                        }
                    }
                }
            }
        }

        // Login Form Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.auth_sign_in_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (!authState.errorMessage.isNullOrBlank()) {
                        Surface(
                            color = RiskHighBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_error_banner")
                        ) {
                            Text(
                                text = authState.errorMessage,
                                color = RiskHighColor,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (!authState.infoMessage.isNullOrBlank()) {
                        Surface(
                            color = CivicEmeraldContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authState.infoMessage,
                                color = CivicEmeraldSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            identifier = it
                            if (authState.errorMessage != null) onClearError()
                        },
                        label = { Text(stringResource(R.string.auth_email_or_mobile)) },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_identifier_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (authState.errorMessage != null) onClearError()
                        },
                        label = { Text(stringResource(R.string.auth_password)) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(
                                        if (showPassword) R.string.auth_hide_password else R.string.auth_show_password
                                    )
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                onClearError()
                                showForgotDialog = true
                            },
                            modifier = Modifier.testTag("forgot_password_button")
                        ) {
                            Text(stringResource(R.string.auth_forgot_password))
                        }
                    }

                    Button(
                        onClick = { onLogin(identifier, password) },
                        enabled = !authState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("login_submit_button")
                    ) {
                        if (authState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.auth_login), fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenCreateAccount,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("open_register_button")
                        ) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.auth_create_account), maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onContinueAsPublicViewer(selectedDemoPanchayatId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("public_viewer_button")
                        ) {
                            Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.auth_public_viewer), maxLines = 1)
                        }
                    }
                }
            }
        }

        // Clearly Labeled Prototype Demo Role Access
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.auth_demo_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(color = SyntheticDataBadgeBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = stringResource(R.string.auth_demo_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SyntheticDataBadgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.auth_demo_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        panchayats.filter { it.status == "ACTIVE" }.take(3).forEach { p ->
                            FilterChip(
                                selected = selectedDemoPanchayatId == p.id,
                                onClick = { selectedDemoPanchayatId = p.id },
                                label = { Text(p.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    val demoRoles = listOf(
                        UserRole.PANCHAYAT_ADMIN,
                        UserRole.PANCHAYAT_OFFICIAL,
                        UserRole.CITIZEN,
                        UserRole.RESOLVER_DEPT,
                        UserRole.NGO_CSR,
                        UserRole.SUPER_ADMIN
                    )
                    demoRoles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { role ->
                                OutlinedButton(
                                    onClick = { onDemoRoleLogin(role, selectedDemoPanchayatId) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("demo_login_${role.name.lowercase()}")
                                ) {
                                    Text(stringResource(role.labelRes()), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Legal & Honesty Footer
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showPrivacyDialog = true }) {
                    Text(stringResource(R.string.auth_privacy_policy))
                }
                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { showTermsDialog = true }) {
                    Text(stringResource(R.string.auth_terms_of_use))
                }
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            authState = authState,
            onRequestResetOtp = onRequestResetOtp,
            onDismiss = { showForgotDialog = false },
            onReset = { id, otp, pass ->
                onResetPassword(id, otp, pass) { showForgotDialog = false }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.auth_privacy_title)) },
            text = { Text(stringResource(R.string.auth_privacy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text(stringResource(R.string.auth_terms_title)) },
            text = { Text(stringResource(R.string.auth_terms_body)) },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text(stringResource(R.string.action_understood))
                }
            }
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    authState: AuthUiState,
    onRequestResetOtp: (String) -> Unit,
    onDismiss: () -> Unit,
    onReset: (String, String, String) -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.auth_reset_subtitle),
                    style = MaterialTheme.typography.bodySmall
                )
                if (!authState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = authState.errorMessage,
                        color = RiskHighColor,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!authState.infoMessage.isNullOrBlank()) {
                    Surface(color = CivicEmeraldContainer, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = authState.infoMessage,
                            color = CivicEmeraldSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                if (!authState.simulatedOtpCode.isNullOrBlank()) {
                    Surface(color = SyntheticDataBadgeBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = stringResource(R.string.reg_otp_preview, authState.simulatedOtpCode),
                            color = SyntheticDataBadgeFg,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text(stringResource(R.string.auth_email_or_mobile)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onRequestResetOtp(identifier) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_reset_otp_button")
                ) {
                    Text(stringResource(R.string.auth_send_reset_otp))
                }
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = { otpCode = it },
                    label = { Text(stringResource(R.string.auth_otp_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(stringResource(R.string.auth_new_password_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onReset(identifier, otpCode, newPassword) }) {
                Text(stringResource(R.string.auth_update_password))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationScreen(
    authState: AuthUiState,
    panchayats: List<Panchayat>,
    villages: List<Village>,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectPanchayat: (String) -> Unit,
    onRegisterCitizen: (CitizenRegistrationRequest) -> Unit,
    onRegisterPartner: (PartnerRegistrationRequest) -> Unit,
    onVerifyOtp: (String) -> Unit,
    onResendOtp: () -> Unit,
    onCancelOtp: () -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    var accountTypeTab by remember { mutableIntStateOf(0) } // 0 = Citizen, 1 = Official/Resolver/NGO
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var selectedPanchayatId by remember(panchayats) {
        mutableStateOf(panchayats.firstOrNull()?.id ?: "moulivakkam")
    }
    var selectedVillageId by remember(villages) { mutableStateOf<String?>(null) }
    var partnerRole by remember { mutableStateOf(UserRole.PANCHAYAT_OFFICIAL) }
    var organizationName by remember { mutableStateOf("") }
    var registrationNumber by remember { mutableStateOf("") }
    var serviceCategories by remember { mutableStateOf("Drainage, Water") }
    var consentChecked by remember { mutableStateOf(true) }
    var otpInput by remember { mutableStateOf("") }

    val activePanchayat = panchayats.firstOrNull { it.id == selectedPanchayatId } ?: panchayats.firstOrNull()
    val scopedVillages = remember(villages, selectedPanchayatId) {
        villages.filter { it.panchayatId == selectedPanchayatId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reg_title)) },
                navigationIcon = {
                    IconButton(onClick = {
                        onCancelOtp()
                        onBackToLogin()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("registration_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.language_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { onSelectLanguage(lang) },
                            modifier = Modifier.testTag("reg_lang_${lang.code}"),
                            label = { Text(lang.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            if (authState.pendingOtpUserId != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = CivicBlueContainer.copy(alpha = 0.55f))) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.reg_otp_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.reg_otp_destination, authState.pendingOtpHint ?: ""),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Surface(color = SyntheticDataBadgeBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = stringResource(R.string.reg_otp_preview, authState.simulatedOtpCode ?: ""),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SyntheticDataBadgeFg,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            if (!authState.infoMessage.isNullOrBlank()) {
                                Text(
                                    authState.infoMessage,
                                    color = CivicEmeraldSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (!authState.errorMessage.isNullOrBlank()) {
                                Text(authState.errorMessage, color = RiskHighColor, style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { otpInput = it },
                                label = { Text(stringResource(R.string.reg_otp_input_label)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_input_field")
                            )
                            Button(
                                onClick = { onVerifyOtp(otpInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("verify_otp_button")
                            ) {
                                Text(stringResource(R.string.reg_otp_verify_btn))
                            }
                            TextButton(
                                onClick = onResendOtp,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("resend_otp_button")
                            ) {
                                Text(stringResource(R.string.reg_otp_resend_btn))
                            }
                        }
                    }
                }
            } else {
                item {
                    TabRow(selectedTabIndex = accountTypeTab) {
                        Tab(
                            selected = accountTypeTab == 0,
                            onClick = { accountTypeTab = 0 },
                            text = { Text(stringResource(R.string.reg_tab_citizen)) }
                        )
                        Tab(
                            selected = accountTypeTab == 1,
                            onClick = { accountTypeTab = 1 },
                            text = { Text(stringResource(R.string.reg_tab_partner)) }
                        )
                    }
                }

                if (!authState.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(color = RiskHighBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = authState.errorMessage,
                                color = RiskHighColor,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                stringResource(R.string.reg_jurisdiction_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.reg_jurisdiction_hierarchy,
                                    activePanchayat?.stateName ?: "Tamil Nadu",
                                    activePanchayat?.districtName ?: "Kancheepuram",
                                    activePanchayat?.blockName ?: "Kundrathur"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(panchayats.filter { it.status == "ACTIVE" }) { p ->
                                    FilterChip(
                                        selected = selectedPanchayatId == p.id,
                                        onClick = {
                                            selectedPanchayatId = p.id
                                            selectedVillageId = null
                                            onSelectPanchayat(p.id)
                                        },
                                        label = { Text(p.name) }
                                    )
                                }
                            }
                            if (scopedVillages.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.reg_village_optional),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(scopedVillages) { village ->
                                        FilterChip(
                                            selected = selectedVillageId == village.id,
                                            onClick = {
                                                selectedVillageId = if (selectedVillageId == village.id) null else village.id
                                            },
                                            label = { Text(village.name, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(stringResource(R.string.reg_full_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.reg_email)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(stringResource(R.string.reg_mobile)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.reg_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text(stringResource(R.string.reg_confirm_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (accountTypeTab == 1) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    stringResource(R.string.reg_verification_notice_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    stringResource(R.string.reg_verification_notice_body),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(
                                        listOf(
                                            UserRole.PANCHAYAT_OFFICIAL,
                                            UserRole.RESOLVER_DEPT,
                                            UserRole.NGO_CSR
                                        )
                                    ) { r ->
                                        FilterChip(
                                            selected = partnerRole == r,
                                            onClick = { partnerRole = r },
                                            label = { Text(stringResource(r.labelRes()), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = organizationName,
                                    onValueChange = { organizationName = it },
                                    label = { Text(stringResource(R.string.reg_org_name)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = registrationNumber,
                                    onValueChange = { registrationNumber = it },
                                    label = { Text(stringResource(R.string.reg_org_reg_no)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = serviceCategories,
                                    onValueChange = { serviceCategories = it },
                                    label = { Text(stringResource(R.string.reg_service_categories)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = consentChecked, onCheckedChange = { consentChecked = it })
                        Text(
                            stringResource(R.string.reg_consent_text),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (accountTypeTab == 0) {
                                onRegisterCitizen(
                                    CitizenRegistrationRequest(
                                        fullName = fullName,
                                        email = email,
                                        phone = phone,
                                        password = password,
                                        confirmPassword = confirmPassword,
                                        panchayatId = selectedPanchayatId,
                                        consentAccepted = consentChecked
                                    )
                                )
                            } else {
                                onRegisterPartner(
                                    PartnerRegistrationRequest(
                                        fullName = fullName,
                                        email = email,
                                        phone = phone,
                                        password = password,
                                        confirmPassword = confirmPassword,
                                        role = partnerRole,
                                        panchayatId = selectedPanchayatId,
                                        organizationName = organizationName,
                                        registrationNumber = registrationNumber,
                                        serviceCategories = serviceCategories,
                                        consentAccepted = consentChecked
                                    )
                                )
                            }
                        },
                        enabled = !authState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("register_submit_button")
                    ) {
                        Text(
                            stringResource(
                                if (accountTypeTab == 0) R.string.reg_submit_citizen else R.string.reg_submit_partner
                            )
                        )
                    }
                }
            }
        }
    }
}
