package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val menuItems = listOf(
        MoreMenuItem(
            Routes.PREDICTIONS,
            "Predictive Risk Engine",
            "${uiState.predictions.size} 30-day seasonal & moving-average forecasts",
            Icons.Outlined.TrendingUp,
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
            Icons.Outlined.AccountBalance,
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(menuItems) { item ->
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
