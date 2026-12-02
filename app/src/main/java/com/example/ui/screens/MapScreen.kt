package com.example.ui.screens

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DataProvenance
import com.example.data.model.GisLayer
import com.example.data.model.IssueCluster
import com.example.domain.util.LocaleFormatter
import com.example.domain.util.LocaleFormatter.labelRes
import com.example.ui.components.ProvenanceBadge
import com.example.ui.components.RiskBadge
import com.example.ui.theme.*
import com.example.ui.viewmodel.CivicNexusUiState
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlin.math.hypot

fun hasValidMapsApiKey(context: Context): Boolean {
    val key = runCatching {
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        appInfo.metaData?.getString("com.google.android.geo.API_KEY")
    }.getOrNull().orEmpty()
    return key.isNotBlank() &&
        key != "UNCONFIGURED" &&
        !key.startsWith("MY_") &&
        !key.contains("PLACEHOLDER", ignoreCase = true)
}

@Composable
fun MapScreen(
    uiState: CivicNexusUiState,
    onToggleLayer: (GisLayer) -> Unit,
    onSelectHotspot: (IssueCluster?) -> Unit,
    onOpenHotspotInDecisionLab: (IssueCluster) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapsKeyAvailable = remember(context) { hasValidMapsApiKey(context) }
    var forceVectorFallback by remember { mutableStateOf(!mapsKeyAvailable) }
    val activePanchayat = uiState.activePanchayat
    val centerLat = activePanchayat?.centerLat ?: 13.0215
    val centerLng = activePanchayat?.centerLng ?: 80.1443

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("gis_map_screen")
    ) {
        if (!forceVectorFallback && mapsKeyAvailable) {
            GoogleMapsLayerView(
                uiState = uiState,
                centerLat = centerLat,
                centerLng = centerLng,
                onSelectHotspot = onSelectHotspot
            )
        } else {
            OfflineVectorGisCanvas(
                uiState = uiState,
                centerLat = centerLat,
                centerLng = centerLng,
                onSelectHotspot = onSelectHotspot
            )
        }

        // Top GIS Layer Controls & Mode Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = null, tint = CivicBluePrimary, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = stringResource(
                                    if (!forceVectorFallback && mapsKeyAvailable) {
                                        R.string.gis_mode_google
                                    } else {
                                        R.string.gis_mode_offline
                                    }
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("gis_mode_label")
                            )
                            if (forceVectorFallback || !mapsKeyAvailable) {
                                Text(
                                    text = stringResource(R.string.gis_mode_fallback_sub),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (mapsKeyAvailable) {
                        TextButton(onClick = { forceVectorFallback = !forceVectorFallback }) {
                            Text(
                                stringResource(
                                    if (forceVectorFallback) R.string.gis_use_google else R.string.gis_mode_offline
                                )
                            )
                        }
                    } else {
                        Surface(
                            color = SyntheticDataBadgeBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.gis_mode_offline),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SyntheticDataBadgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GisLayer.entries) { layer ->
                    val enabled = layer in uiState.enabledGisLayers
                    FilterChip(
                        selected = enabled,
                        onClick = { onToggleLayer(layer) },
                        label = { Text(stringResource(layer.labelRes()), style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        )
                    )
                }
            }
        }

        // Hotspot Bottom Card
        val hotspot = uiState.selectedClusterHotspot
        if (hotspot != null) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp)
                    .testTag("gis_hotspot_sheet"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stringResource(R.string.prob_ward_n, hotspot.wardNumber)} • ${LocaleFormatter.localizedIssueCategory(context, hotspot.category)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${stringResource(R.string.dl_reports_count, hotspot.reportCount)} • ${stringResource(R.string.dl_affected)}: ${hotspot.affectedPopulation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onSelectHotspot(null) }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RiskBadge("${hotspot.priorityScore}/100")
                        RiskBadge(hotspot.recurrenceLevel)
                        RiskBadge(hotspot.predictedRisk)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProvenanceBadge(DataProvenance.SYNTHETIC_PROTOTYPE)
                        Button(
                            onClick = { onOpenHotspotInDecisionLab(hotspot) },
                            colors = ButtonDefaults.buttonColors(containerColor = CivicEmeraldSecondary),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.gis_simulate_intervention))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleMapsLayerView(
    uiState: CivicNexusUiState,
    centerLat: Double,
    centerLng: Double,
    onSelectHotspot: (IssueCluster?) -> Unit
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(centerLat, centerLng), 15.2f)
    }

    LaunchedEffect(centerLat, centerLng) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(centerLat, centerLng), 15.2f)
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState
    ) {
        if (GisLayer.PANCHAYAT_BOUNDARY in uiState.enabledGisLayers) {
            Polygon(
                points = listOf(
                    LatLng(centerLat + 0.0055, centerLng - 0.0055),
                    LatLng(centerLat + 0.0055, centerLng + 0.0055),
                    LatLng(centerLat - 0.0055, centerLng + 0.0055),
                    LatLng(centerLat - 0.0055, centerLng - 0.0055)
                ),
                strokeColor = CivicBluePrimary,
                fillColor = CivicBluePrimary.copy(alpha = 0.08f),
                strokeWidth = 4f
            )
        }

        if (GisLayer.WARD_BOUNDARY in uiState.enabledGisLayers) {
            uiState.wards.forEach { ward ->
                Circle(
                    center = LatLng(ward.centerLat, ward.centerLng),
                    radius = 160.0,
                    strokeColor = CivicEmeraldSecondary,
                    fillColor = CivicEmeraldSecondary.copy(alpha = 0.07f),
                    strokeWidth = 2f
                )
            }
        }

        if (GisLayer.GOVERNMENT_WORKS in uiState.enabledGisLayers) {
            uiState.works.forEach { work ->
                Marker(
                    state = MarkerState(position = LatLng(work.lat, work.lng)),
                    title = work.workTitle,
                    snippet = "${work.status} • ${work.sourceName}"
                )
            }
        }

        if (GisLayer.ISSUES in uiState.enabledGisLayers) {
            uiState.issues.take(25).forEach { issue ->
                Marker(
                    state = MarkerState(position = LatLng(issue.lat, issue.lng)),
                    title = issue.title,
                    snippet = "Priority ${issue.priorityScore}/100 • Ward ${issue.wardNumber}"
                )
            }
        }

        if (GisLayer.RISK_HOTSPOTS in uiState.enabledGisLayers || GisLayer.RECURRING_PROBLEMS in uiState.enabledGisLayers) {
            uiState.clusters.forEach { cluster ->
                Circle(
                    center = LatLng(cluster.centerLat, cluster.centerLng),
                    radius = cluster.radiusMeters.toDouble().coerceAtLeast(110.0),
                    strokeColor = RiskHighColor,
                    fillColor = RiskHighColor.copy(alpha = 0.28f),
                    strokeWidth = 3f,
                    clickable = true,
                    onClick = { onSelectHotspot(cluster) }
                )
            }
        }
    }
}

@Composable
private fun OfflineVectorGisCanvas(
    uiState: CivicNexusUiState,
    centerLat: Double,
    centerLng: Double,
    onSelectHotspot: (IssueCluster?) -> Unit
) {
    val clusters = uiState.clusters
    val wards = uiState.wards
    val issues = uiState.issues.take(40)
    val works = uiState.works

    val span = 0.012

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(clusters, centerLat, centerLng) {
                    detectTapGestures { tap ->
                        fun toScreen(lat: Double, lng: Double): Offset {
                            val x = ((lng - (centerLng - span / 2)) / span).toFloat() * size.width
                            val y = (1f - ((lat - (centerLat - span / 2)) / span).toFloat()) * size.height
                            return Offset(x, y)
                        }
                        val matched = clusters.minByOrNull { cluster ->
                            val pt = toScreen(cluster.centerLat, cluster.centerLng)
                            hypot(pt.x - tap.x, pt.y - tap.y)
                        }
                        if (matched != null) {
                            val pt = toScreen(matched.centerLat, matched.centerLng)
                            if (hypot(pt.x - tap.x, pt.y - tap.y) <= 90f) {
                                onSelectHotspot(matched)
                            }
                        }
                    }
                }
        ) {
            fun project(lat: Double, lng: Double): Offset {
                val x = ((lng - (centerLng - span / 2)) / span).toFloat() * size.width
                val y = (1f - ((lat - (centerLat - span / 2)) / span).toFloat()) * size.height
                return Offset(x, y)
            }

            // Base GIS topographic grid background
            drawRect(color = Color(0xFFEAF1F7))
            val gridLines = 10
            for (i in 1 until gridLines) {
                val gx = size.width * (i / gridLines.toFloat())
                val gy = size.height * (i / gridLines.toFloat())
                drawLine(Color(0xFFD5E1EC), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.5f)
                drawLine(Color(0xFFD5E1EC), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.5f)
            }

            // Road / watershed lines
            drawLine(Color(0xFFFFFFFF), Offset(0f, size.height * 0.45f), Offset(size.width, size.height * 0.52f), strokeWidth = 14f)
            drawLine(Color(0xFFFFFFFF), Offset(size.width * 0.48f, 0f), Offset(size.width * 0.54f, size.height), strokeWidth = 12f)

            // Panchayat Boundary
            if (GisLayer.PANCHAYAT_BOUNDARY in uiState.enabledGisLayers) {
                val p1 = project(centerLat + 0.0048, centerLng - 0.0048)
                val p2 = project(centerLat + 0.0048, centerLng + 0.0048)
                val p3 = project(centerLat - 0.0048, centerLng + 0.0048)
                val p4 = project(centerLat - 0.0048, centerLng - 0.0048)
                val boundary = Path().apply {
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    lineTo(p4.x, p4.y)
                    close()
                }
                drawPath(boundary, color = CivicBluePrimary.copy(alpha = 0.07f))
                drawPath(boundary, color = CivicBluePrimary, style = Stroke(width = 4f))
            }

            // Ward Boundaries
            if (GisLayer.WARD_BOUNDARY in uiState.enabledGisLayers) {
                wards.forEach { ward ->
                    val center = project(ward.centerLat, ward.centerLng)
                    drawCircle(
                        color = CivicEmeraldSecondary.copy(alpha = 0.10f),
                        radius = 52f,
                        center = center
                    )
                    drawCircle(
                        color = CivicEmeraldSecondary.copy(alpha = 0.7f),
                        radius = 52f,
                        center = center,
                        style = Stroke(width = 2f)
                    )
                }
            }

            // Government Works (Blue squares)
            if (GisLayer.GOVERNMENT_WORKS in uiState.enabledGisLayers) {
                works.forEach { work ->
                    val pt = project(work.lat, work.lng)
                    drawRect(
                        color = CivicBluePrimary,
                        topLeft = Offset(pt.x - 10f, pt.y - 10f),
                        size = androidx.compose.ui.geometry.Size(20f, 20f)
                    )
                }
            }

            // Individual Issues
            if (GisLayer.ISSUES in uiState.enabledGisLayers) {
                issues.forEach { issue ->
                    val pt = project(issue.lat, issue.lng)
                    drawCircle(
                        color = CivicAmberTertiary,
                        radius = 7f,
                        center = pt
                    )
                }
            }

            // Risk Hotspots / Recurring Clusters
            if (GisLayer.RISK_HOTSPOTS in uiState.enabledGisLayers || GisLayer.RECURRING_PROBLEMS in uiState.enabledGisLayers) {
                clusters.forEach { cluster ->
                    val pt = project(cluster.centerLat, cluster.centerLng)
                    val radiusPx = if (cluster.wardNumber == 3) 68f else 48f
                    drawCircle(
                        color = RiskHighColor.copy(alpha = 0.25f),
                        radius = radiusPx,
                        center = pt
                    )
                    drawCircle(
                        color = RiskHighColor,
                        radius = 13f,
                        center = pt
                    )
                }
            }
        }

        // Quick Hotspot Selector Chips for effortless tap accessibility
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = if (uiState.selectedClusterHotspot != null) 175.dp else 14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(10.dp),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.gis_hotspots_label), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                clusters.take(3).forEach { cluster ->
                    AssistChip(
                        onClick = { onSelectHotspot(cluster) },
                        label = { Text(stringResource(R.string.prob_ward_n, cluster.wardNumber), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}
