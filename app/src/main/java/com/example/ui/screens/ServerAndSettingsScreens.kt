package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CivicBluePrimary
import com.example.ui.theme.CivicEmeraldSecondary
import com.example.ui.viewmodel.CivicNexusUiState

@Composable
fun ServerConfigScreen(
    uiState: CivicNexusUiState,
    onTestConnection: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var urlInput by remember(uiState.serverUrl) { mutableStateOf(uiState.serverUrl) }
    val conn = uiState.connectionStatus

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("server_config_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "FastAPI Backend Server",
                subtitle = "Configurable endpoint — never hardcoded to localhost"
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Dns, contentDescription = null, tint = CivicBluePrimary)
                            Text("Connection Status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        ConnectionStatusPill(isLive = conn.isLive, onClick = { onTestConnection(urlInput) })
                    }

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Server URL") },
                        placeholder = { Text("http://10.0.2.2:8000") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_url_input")
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { urlInput = "http://10.0.2.2:8000" },
                            label = { Text("Emulator (10.0.2.2)") }
                        )
                        AssistChip(
                            onClick = { urlInput = "http://192.168.1.100:8000" },
                            label = { Text("LAN Wi-Fi") }
                        )
                    }

                    Button(
                        onClick = { onTestConnection(urlInput) },
                        enabled = !conn.isChecking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("test_connection_button")
                    ) {
                        if (conn.isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Checking /health...")
                        } else {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Test Connection (GET /health)")
                        }
                    }

                    Text(
                        text = buildString {
                            append(conn.message)
                            if (conn.latencyMs != null) append(" (${conn.latencyMs} ms)")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (conn.isLive) CivicEmeraldSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Configured FastAPI Endpoints", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val endpoints = listOf(
                        "GET /health",
                        "GET /api/panchayats • GET /api/issues • POST /api/issues",
                        "GET /api/priority • GET /api/recurring-problems • GET /api/hotspots",
                        "GET /api/predictions • GET /api/works • POST /api/resolver-match",
                        "POST /api/evidence/analyse • POST /api/verification",
                        "POST /api/decisionlab/simulate • GET /api/reports/village-priority"
                    )
                    endpoints.forEach { ep ->
                        Text(ep, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: CivicNexusUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Language & Accessibility",
                subtitle = "Resource-backed translations (English, தமிழ், हिन्दी)"
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.language == lang,
                                onClick = { onSelectLanguage(lang) }
                            )
                            Text(lang.displayName, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CivicBluePrimary)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "CIVICNEXUS",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        "AICTE Rural Internship — PAI Theme 8: Panchayat with Good Governance",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Text(
                        "Target Panchayats: Moulivakkam & Salamangalam, Kundrathur Block, Kancheepuram District, Tamil Nadu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Innovation Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.evaluation_story), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
