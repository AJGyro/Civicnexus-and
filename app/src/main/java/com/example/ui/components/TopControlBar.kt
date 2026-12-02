package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppRoleMode
import com.example.data.model.Panchayat
import com.example.data.model.SyncStatus
import com.example.data.model.UserRole
import com.example.domain.auth.AccessPolicy
import com.example.domain.auth.AuthSession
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
    onSelectPanchayat: (String) -> Unit,
    onSelectRoleMode: (AppRoleMode) -> Unit,
    onOpenServerSettings: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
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
                            text = "CIVICNEXUS",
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
                                        "${authSession.role.badgeShort} • DEMO"
                                    } else {
                                        authSession.role.badgeShort
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CivicBlueOnContainer,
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
                                        contentDescription = "Select Panchayat"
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
                                                    "${p.blockName} Block • ${p.lgdCode}",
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
                                    contentDescription = "Assigned Panchayat",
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
                        syncStatus == SyncStatus.SYNCING -> "SYNCING"
                        isLive -> "ONLINE"
                        pendingSyncCount > 0 -> "OFFLINE ($pendingSyncCount)"
                        else -> "OFFLINE"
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (authSession != null && authSession.role != UserRole.PUBLIC_VIEWER) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier
                                .size(44.dp)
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
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (canAccessServerConfig) {
                        IconButton(
                            onClick = onOpenServerSettings,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("server_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Dns,
                                contentDescription = "Server Configuration",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = "Profile & Account",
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
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
