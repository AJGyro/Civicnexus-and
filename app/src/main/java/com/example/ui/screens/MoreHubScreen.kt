package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UserRole
import com.example.domain.auth.AccessPolicy
import com.example.domain.util.LocaleFormatter.labelRes
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.Routes

private data class MoreMenuItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun MoreHubScreen(
    uiState: CivicNexusUiState,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val session = uiState.authSession
    val allItems = listOf(
        MoreMenuItem(
            Routes.PANCHAYAT_PROFILE,
            stringResource(R.string.route_panchayat_profile),
            stringResource(
                R.string.more_panchayat_sub,
                uiState.activePanchayat?.name ?: "Moulivakkam",
                uiState.activePanchayat?.lgdCode ?: "-"
            ),
            Icons.Outlined.AccountBalance,
            "more_panchayat_profile"
        ),
        MoreMenuItem(
            Routes.PREDICTIONS,
            stringResource(R.string.route_predictions),
            stringResource(R.string.more_predictions_sub, uiState.predictions.size),
            Icons.AutoMirrored.Outlined.TrendingUp,
            "more_predictions"
        ),
        MoreMenuItem(
            Routes.RESOLVERS,
            stringResource(R.string.route_resolvers),
            stringResource(R.string.more_resolvers_sub),
            Icons.Outlined.Groups,
            "more_resolvers"
        ),
        MoreMenuItem(
            Routes.EVIDENCE,
            stringResource(R.string.route_evidence),
            stringResource(R.string.more_evidence_sub),
            Icons.Outlined.Verified,
            "more_evidence"
        ),
        MoreMenuItem(
            Routes.GOV_WORKS,
            stringResource(R.string.route_gov_works),
            stringResource(R.string.more_works_sub, uiState.works.size),
            Icons.Outlined.Construction,
            "more_gov_works"
        ),
        MoreMenuItem(
            Routes.DATA_SOURCES,
            stringResource(R.string.route_data_sources),
            stringResource(R.string.more_data_sub),
            Icons.Outlined.Policy,
            "more_data_sources"
        ),
        MoreMenuItem(
            Routes.USER_MANAGEMENT,
            stringResource(
                if (session?.role == UserRole.SUPER_ADMIN) {
                    R.string.home_shortcut_panchayats_users
                } else {
                    R.string.home_shortcut_verify_partners
                }
            ),
            stringResource(R.string.more_admin_sub),
            Icons.Outlined.AdminPanelSettings,
            "more_user_management"
        ),
        MoreMenuItem(
            Routes.AUDIT_LOGS,
            stringResource(R.string.route_audit_logs),
            stringResource(R.string.more_audit_sub, uiState.auditLogs.size),
            Icons.Outlined.History,
            "more_audit_logs"
        ),
        MoreMenuItem(
            Routes.NOTIFICATIONS,
            stringResource(R.string.route_notifications),
            stringResource(R.string.notif_unread_count, uiState.unreadNotificationsCount),
            Icons.Outlined.Notifications,
            "more_notifications"
        ),
        MoreMenuItem(
            Routes.EMERGENCY,
            stringResource(R.string.route_emergency),
            stringResource(R.string.emerg_sub),
            Icons.Outlined.LocalHospital,
            "more_emergency"
        ),
        MoreMenuItem(
            Routes.SERVER,
            stringResource(R.string.route_server),
            "${uiState.serverUrl} • ${stringResource(if (uiState.connectionStatus.isLive) R.string.status_live else R.string.status_offline)}",
            Icons.Outlined.Dns,
            "more_server"
        ),
        MoreMenuItem(
            Routes.PROFILE,
            stringResource(R.string.route_profile),
            "${session?.displayName ?: stringResource(R.string.route_profile)} • ${session?.role?.let { stringResource(it.labelRes()) } ?: ""}",
            Icons.Outlined.AccountCircle,
            "more_profile"
        ),
        MoreMenuItem(
            Routes.SETTINGS,
            stringResource(R.string.route_settings),
            stringResource(R.string.more_settings_sub, uiState.language.displayName),
            Icons.Outlined.Settings,
            "more_settings"
        ),
        MoreMenuItem(
            Routes.COMMUNITY_BOUNTY,
            stringResource(R.string.route_community_bounty),
            stringResource(R.string.more_bounty_sub),
            Icons.Outlined.VolunteerActivism,
            "more_bounty"
        ),
        MoreMenuItem(
            Routes.ABOUT,
            stringResource(R.string.route_about),
            stringResource(R.string.more_about_sub),
            Icons.Outlined.Info,
            "more_about"
        )
    )

    val visibleItems = allItems.filter { item ->
        if (item.route == Routes.NOTIFICATIONS && session?.role == UserRole.PUBLIC_VIEWER) {
            false
        } else if (session == null) {
            true
        } else {
            AccessPolicy.canAccessRoute(session, item.route)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(visibleItems) { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(item.route) }
                    .testTag(item.testTag),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }
    }
}
