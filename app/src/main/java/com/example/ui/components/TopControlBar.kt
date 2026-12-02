package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Dns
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

@Composable
fun TopControlBar(
    panchayats: List<Panchayat>,
    activePanchayatId: String,
    activeRoleMode: AppRoleMode,
    isLive: Boolean,
    onSelectPanchayat: (String) -> Unit,
    onSelectRoleMode: (AppRoleMode) -> Unit,
    onOpenServerSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val activeName = panchayats.firstOrNull { it.id == activePanchayatId }?.name ?: "Moulivakkam"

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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CIVICNEXUS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Box {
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
                                    text = "$activeName • Kundrathur",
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
                            panchayats.forEach { p ->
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
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ConnectionStatusPill(
                        isLive = isLive,
                        onClick = onOpenServerSettings
                    )
                    IconButton(
                        onClick = onOpenServerSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("server_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dns,
                            contentDescription = "Server Configuration",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Persistent Quick Mode Switcher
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
