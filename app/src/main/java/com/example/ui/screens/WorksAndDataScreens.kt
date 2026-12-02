package com.example.ui.screens

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DataProvenance
import com.example.domain.engine.DecisionLabSimulator
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CivicBluePrimary
import com.example.ui.theme.CivicEmeraldSecondary
import com.example.ui.theme.SyntheticDataBadgeBg
import com.example.ui.theme.SyntheticDataBadgeFg
import com.example.ui.viewmodel.CivicNexusUiState

@Composable
fun GovernmentWorksScreen(
    uiState: CivicNexusUiState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("government_works_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Government Works (${uiState.activePanchayat?.name ?: ""})",
                subtitle = "Tender or Approved status does NOT imply work was completed",
                provenance = DataProvenance.OFFICIAL_PUBLIC
            )
        }
        items(uiState.works, key = { it.id }) { work ->
            val workProv = runCatching { DataProvenance.valueOf(work.dataType) }
                .getOrDefault(DataProvenance.OFFICIAL_PUBLIC)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(work.workTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        RiskBadge(work.status)
                    }
                    ProvenanceBadge(workProv)
                    Text("${work.category} • ${work.locationLabel} • FY ${work.financialYear}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Est./Tender Value: ₹${DecisionLabSimulator.formatInr(work.estimatedValueInr.toInt())}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CivicBluePrimary
                    )
                    Text("Source: ${work.sourceName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "URL: ${work.sourceUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CivicBluePrimary
                    )
                    Text(
                        "Source Date: ${work.sourceDate} • Collected: ${work.collectionDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DataSourcesScreen(
    uiState: CivicNexusUiState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("data_sources_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "DATA TRANSPARENCY",
                subtitle = "Strict separation of Official Public Baselines vs Synthetic Prototype Records"
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SyntheticDataBadgeBg)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = SyntheticDataBadgeFg)
                        Text("Source Honesty & Anti-Scraping Guarantee", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SyntheticDataBadgeFg)
                    }
                    Text(stringResource(R.string.data_honesty_statement), style = MaterialTheme.typography.bodySmall, color = SyntheticDataBadgeFg)
                    Text(
                        "CIVICNEXUS does NOT scrape, reverse-engineer, or claim live access to private/internal Meri Panchayat APIs.",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SyntheticDataBadgeFg
                    )
                }
            }
        }

        items(uiState.dataSources, key = { it.id }) { source ->
            val prov = runCatching { DataProvenance.valueOf(source.provenanceType) }
                .getOrDefault(DataProvenance.OFFICIAL_PUBLIC)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(source.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        ProvenanceBadge(prov)
                    }
                    Text(source.classification, style = MaterialTheme.typography.labelMedium, color = CivicBluePrimary)
                    Text(source.description, style = MaterialTheme.typography.bodySmall)
                    Text("Source URL: ${source.sourceUrl}", style = MaterialTheme.typography.labelSmall, color = CivicBluePrimary)
                    Text(
                        "Source Date: ${source.referenceDate} • Collected: ${source.collectionDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun EmergencyContactsScreen(
    uiState: CivicNexusUiState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("emergency_contacts_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Emergency & Official Contacts",
                subtitle = "Emergency issues bypass normal resolver queues",
                provenance = DataProvenance.OFFICIAL_PUBLIC
            )
        }
        items(uiState.emergencyContacts, key = { it.id }) { contact ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(contact.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = CivicBluePrimary, fontWeight = FontWeight.Bold)
                        Text(contact.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${contact.jurisdiction} • ${contact.verifiedNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, "tel:${contact.phoneNumber}".toUri())
                            context.startActivity(intent)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "Dial ${contact.phoneNumber}", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(contact.phoneNumber)
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityBountyScreen(
    uiState: CivicNexusUiState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Community Initiatives (Secondary)",
                subtitle = "Optional support board separate from statutory Panchayat funds & primary DecisionLab governance",
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE
            )
        }
        items(uiState.communityInitiatives, key = { it.id }) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        RiskBadge(item.status)
                    }
                    Text(item.needSummary, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Support: ${item.supportPartnerType} • Need: ₹${DecisionLabSimulator.formatInr(item.estimatedNeedInr)} • Verified Ledger Points: ${item.verifiedRewardPoints}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CivicEmeraldSecondary
                    )
                }
            }
        }
    }
}
