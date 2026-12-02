package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.DecisionResult
import com.example.data.model.PriorityScoreRecord
import com.example.domain.util.LocaleFormatter
import com.example.ui.theme.*

@Composable
fun ImpactPerRupeeChart(
    results: List<DecisionResult>,
    bestShortTermId: String,
    bestLongTermId: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val actionResults = results.filter { !it.isNoAction }
    if (actionResults.isEmpty()) return
    val context = LocalContext.current
    val maxRatio = (actionResults.maxOfOrNull { it.impactPerThousandRupees } ?: 1.0).coerceAtLeast(1.0)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        actionResults.forEach { item ->
            val fraction = (item.impactPerThousandRupees / maxRatio).toFloat().coerceIn(0.05f, 1f)
            val isShortBest = item.interventionId == bestShortTermId
            val isLongBest = item.interventionId == bestLongTermId
            val barColor = when {
                isLongBest -> CivicBluePrimary
                isShortBest -> CivicEmeraldSecondary
                else -> MaterialTheme.colorScheme.outline
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = LocaleFormatter.localizedInterventionName(context, item.interventionId, item.interventionName),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(
                            R.string.dl_pts_per_thousand,
                            LocaleFormatter.formatDecimal(item.impactPerThousandRupees, 2, language)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = barColor
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                    ) {
                        drawRoundRect(
                            color = Color(0xFFE2E8F0),
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset.Zero,
                            size = Size(width = size.width * fraction, height = size.height),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                    if (isShortBest) {
                        Surface(color = RiskLowBg, shape = MaterialTheme.shapes.extraSmall) {
                            Text(
                                text = stringResource(R.string.chart_short_term),
                                style = MaterialTheme.typography.labelSmall,
                                color = RiskLowColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isLongBest) {
                        Surface(color = CivicBlueContainer, shape = MaterialTheme.shapes.extraSmall) {
                            Text(
                                text = stringResource(R.string.chart_long_term),
                                style = MaterialTheme.typography.labelSmall,
                                color = CivicBluePrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RiskAndRainfallTrendChart(
    riskSeries: List<Int>,
    rainfallSeries: List<Int>,
    modifier: Modifier = Modifier
) {
    if (riskSeries.isEmpty()) return
    val months = listOf("M-5", "M-4", "M-3", "M-2", "M-1", stringResource(R.string.chart_next_30d))
    val primaryLine = MaterialTheme.colorScheme.error
    val rainBarColor = CivicBluePrimary.copy(alpha = 0.25f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val count = riskSeries.size
            val stepX = if (count > 1) size.width / (count - 1).toFloat() else size.width
            val maxRain = (rainfallSeries.maxOrNull() ?: 200).coerceAtLeast(100).toFloat()

            // Rainfall background bars
            rainfallSeries.forEachIndexed { idx, rain ->
                val barW = (size.width / count.toFloat()) * 0.42f
                val centerX = if (count > 1) idx * stepX else size.width / 2f
                val barH = (rain / maxRain) * size.height * 0.8f
                drawRoundRect(
                    color = rainBarColor,
                    topLeft = Offset((centerX - barW / 2f).coerceIn(0f, size.width - barW), size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }

            // Risk line path
            val path = Path()
            riskSeries.forEachIndexed { idx, value ->
                val x = if (count > 1) idx * stepX else size.width / 2f
                val y = size.height - ((value.coerceIn(0, 100) / 100f) * (size.height - 16f)) - 8f
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = primaryLine,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
            riskSeries.forEachIndexed { idx, value ->
                val x = if (count > 1) idx * stepX else size.width / 2f
                val y = size.height - ((value.coerceIn(0, 100) / 100f) * (size.height - 16f)) - 8f
                drawCircle(color = Color.White, radius = 9f, center = Offset(x, y))
                drawCircle(color = primaryLine, radius = 6f, center = Offset(x, y))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            months.take(riskSeries.size).forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PriorityBreakdownBars(
    record: PriorityScoreRecord,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        stringResource(R.string.priority_factor_severity) to record.severityPct,
        stringResource(R.string.priority_factor_people) to record.peopleAffectedPct,
        stringResource(R.string.priority_factor_vulnerability) to record.vulnerabilityPct,
        stringResource(R.string.priority_factor_safety) to record.safetyRiskPct,
        stringResource(R.string.priority_factor_recurrence) to record.recurrencePct,
        stringResource(R.string.priority_factor_pending) to record.pendingDurationPct,
        stringResource(R.string.priority_factor_frequency) to record.frequencyPct
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { (label, pct) ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "$pct%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    color = if (pct >= 80) RiskHighColor else CivicBluePrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}
