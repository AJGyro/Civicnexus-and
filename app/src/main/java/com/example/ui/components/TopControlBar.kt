package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppRoleMode
import com.example.data.model.Panchayat
import com.example.data.model.SyncStatus
import com.example.data.model.UserRole
import com.example.domain.auth.AccessPolicy
import com.example.domain.auth.AuthSession
import com.example.domain.util.LocaleFormatter.labelRes
import com.example.ui.theme.*

@Composable
fun TopControlBar(
    panchayats: List<Panchayat>,
    activePanchayatId: String,
    activeRoleMode: AppRoleMode,
    isLive: Boolean,
    authSession: AuthSession? = null,
    syncStatus: SyncStatus = SyncStatus.OFFLINE,
    pendingSyncCount: Int = 0,
    unreadNotificationsCount: Int = 0,
    selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectPanchayat: (String) -> Unit,
    onSelectRoleMode: (AppRoleMode) -> Unit,
    onOpenServerSettings: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var langExpanded by remember { mutableStateOf(false) }
    val activePanchayat = panchayats.firstOrNull { it.id == activePanchayatId }
    val activeName = activePanchayat?.name ?: authSession?.panchayatName ?: "Moulivakkam"
    val canSwitchPanchayat = authSession == null || AccessPolicy.canSwitchPanchayat(authSession)
    val canAccessServerConfig = authSession == null ||
        authSession.role in setOf(UserRole.SUPER_ADMIN, UserRole.PANCHAYAT_ADMIN)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (authSession != null) {
                            Surface(
                                color = CivicBlueContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("active_role_badge")
                            ) {
                                Text(
                                    text = if (authSession.isDemoAccount) {
                                        "${stringResource(authSession.role.labelRes())} • DEMO"
                                    } else {
                                        stringResource(authSession.role.labelRes())
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CivicBlueOnContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Box {
                        if (canSwitchPanchayat) {
                            Row(
                                modifier = Modifier
                                    .testTag("panchayat_selector")
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { expanded = true },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Text(
                                        text = "$activeName • ${activePanchayat?.blockName ?: "Kundrathur"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = stringResource(R.string.top_select_panchayat)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                panchayats.filter { it.status == "ACTIVE" }.forEach { p ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(p.name, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    "${p.blockName} • ${p.lgdCode}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        },
                                        onClick = {
                                            expanded = false
                                            onSelectPanchayat(p.id)
                                        }
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .testTag("panchayat_locked_label")
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = stringResource(R.string.top_assigned_panchayat),
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$activeName • ${activePanchayat?.blockName ?: "Kundrathur"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val syncLabel = when {
                        syncStatus == SyncStatus.SYNCING -> stringResource(R.string.sync_syncing)
                        isLive -> stringResource(R.string.sync_online)
                        pendingSyncCount > 0 -> stringResource(R.string.sync_offline_count, pendingSyncCount)
                        else -> stringResource(R.string.sync_offline)
                    }
                    Surface(
                        color = if (isLive) CivicEmeraldContainer else SyntheticDataBadgeBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("sync_status_badge")
                    ) {
                        Text(
                            text = syncLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLive) CivicEmeraldSecondary else SyntheticDataBadgeFg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { langExpanded = true },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("topbar_language_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = stringResource(R.string.top_select_language),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        DropdownMenu(
                            expanded = langExpanded,
                            onDismissRequest = { langExpanded = false }
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (lang == selectedLanguage) "✓ ${lang.displayName}" else lang.displayName,
                                            fontWeight = if (lang == selectedLanguage) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        langExpanded = false
                                        onSelectLanguage(lang)
                                    },
                                    modifier = Modifier.testTag("topbar_lang_${lang.code}")
                                )
                            }
                        }
                    }

                    if (authSession != null && authSession.role != UserRole.PUBLIC_VIEWER) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge { Text("$unreadNotificationsCount") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = stringResource(R.string.top_notifications),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (canAccessServerConfig) {
                        IconButton(
                            onClick = onOpenServerSettings,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("server_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Dns,
                                contentDescription = stringResource(R.string.top_server_config),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = stringResource(R.string.top_profile),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Show quick mode switcher ONLY for unauthenticated tests or Super Admin / Demo sessions
            if (authSession == null || authSession.role == UserRole.SUPER_ADMIN || authSession.isDemoAccount) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("role_mode_switcher")
                ) {
                    AppRoleMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = activeRoleMode == mode,
                            onClick = { onSelectRoleMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AppRoleMode.entries.size
                            ),
                            modifier = Modifier.testTag("mode_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = stringResource(mode.labelRes()),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

