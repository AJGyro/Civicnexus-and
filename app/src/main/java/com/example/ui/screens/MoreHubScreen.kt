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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserRole
import com.example.domain.auth.AccessPolicy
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
            "Panchayat Profile & Sources",
            "${uiState.activePanchayat?.name ?: "Moulivakkam"} • LGD ${uiState.activePanchayat?.lgdCode ?: "-"}",
            Icons.Outlined.AccountBalance,
            "more_panchayat_profile"
        ),
        MoreMenuItem(
            Routes.PREDICTIONS,
            "Predictive Risk Engine",
            "${uiState.predictions.size} 30-day seasonal & moving-average forecasts",
            Icons.AutoMirrored.Outlined.TrendingUp,
            "more_predictions"
        ),
        MoreMenuItem(
            Routes.RESOLVERS,
            "Resolver Matching",
            "Emergency, Statutory & Support tracks with official approval",
            Icons.Outlined.Groups,
            "more_resolvers"
        ),
        MoreMenuItem(
            Routes.EVIDENCE,
            "Evidence Verification",
            "Before / Work / After AI-assisted confidence & verification",
            Icons.Outlined.Verified,
            "more_evidence"
        ),
        MoreMenuItem(
            Routes.GOV_WORKS,
            "Government Works",
            "${uiState.works.size} public baseline works (Tender vs Completed)",
            Icons.Outlined.Construction,
            "more_gov_works"
        ),
        MoreMenuItem(
            Routes.DATA_SOURCES,
            "Data Sources & Transparency",
            "Official baseline vs synthetic prototype provenance",
            Icons.Outlined.Policy,
            "more_data_sources"
        ),
        MoreMenuItem(
            Routes.USER_MANAGEMENT,
            if (session?.role == UserRole.SUPER_ADMIN) "Panchayat & User Admin" else "Staff & Partner Verification",
            "Create Panchayats & approve Official / Resolver / NGO accounts",
            Icons.Outlined.AdminPanelSettings,
            "more_user_management"
        ),
        MoreMenuItem(
            Routes.AUDIT_LOGS,
            "Governance Audit Trail",
            "${uiState.auditLogs.size} chronological accountability records",
            Icons.Outlined.History,
            "more_audit_logs"
        ),
        MoreMenuItem(
            Routes.NOTIFICATIONS,
            "Notifications",
            "${uiState.unreadNotificationsCount} unread alerts",
            Icons.Outlined.Notifications,
            "more_notifications"
        ),
        MoreMenuItem(
            Routes.EMERGENCY,
            "Emergency & Official Contacts",
            "Ambulance 108, Police 112, Fire 101 & Block offices",
            Icons.Outlined.LocalHospital,
            "more_emergency"
        ),
        MoreMenuItem(
            Routes.SERVER,
            "Server Configuration",
            "${uiState.serverUrl} • ${if (uiState.connectionStatus.isLive) "LIVE" else "DEMO / OFFLINE"}",
            Icons.Outlined.Dns,
            "more_server"
        ),
        MoreMenuItem(
            Routes.PROFILE,
            "My Account & Role",
            "${session?.displayName ?: "Profile"} • ${session?.role?.label ?: "Switch / Sign Out"}",
            Icons.Outlined.AccountCircle,
            "more_profile"
        ),
        MoreMenuItem(
            Routes.SETTINGS,
            "Settings & Languages",
            "English • தமிழ் • हिन्दी (${uiState.language.displayName})",
            Icons.Outlined.Settings,
            "more_settings"
        ),
        MoreMenuItem(
            Routes.COMMUNITY_BOUNTY,
            "Community Support (Secondary)",
            "Optional CSR/NGO initiatives & verified participation ledger",
            Icons.Outlined.VolunteerActivism,
            "more_bounty"
        ),
        MoreMenuItem(
            Routes.ABOUT,
            "About CIVICNEXUS",
            "AICTE Rural Internship • PAI Theme 8 architecture",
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
