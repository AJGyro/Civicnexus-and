package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DataProvenance
import com.example.domain.util.LocaleFormatter
import com.example.domain.util.LocaleFormatter.badgeRes
import com.example.ui.theme.*

@Composable
fun ProvenanceBadge(
    provenance: DataProvenance,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (provenance) {
        DataProvenance.OFFICIAL_PUBLIC -> OfficialDataBadgeBg to OfficialDataBadgeFg
        DataProvenance.CIVICNEXUS_AI -> AiAnalysisBadgeBg to AiAnalysisBadgeFg
        DataProvenance.SYNTHETIC_PROTOTYPE -> SyntheticDataBadgeBg to SyntheticDataBadgeFg
        DataProvenance.SIMULATED_ESTIMATE -> Color(0xFFEDE9FE) to Color(0xFF5B21B6)
        DataProvenance.MODELLED_SCENARIO -> RiskHighBg to RiskHighColor
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = stringResource(provenance.badgeRes()),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun RiskBadge(
    risk: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val normalized = risk.uppercase()
    val (bg, fg) = when {
        normalized.contains("HIGH") -> RiskHighBg to RiskHighColor
        normalized.contains("MED") -> RiskMediumBg to RiskMediumColor
        else -> RiskLowBg to RiskLowColor
    }
    val localized = LocaleFormatter.localizedRiskLevel(context, normalized)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = localized,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ConnectionStatusPill(
    isLive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isLive) RiskLowBg else SyntheticDataBadgeBg
    val dot = if (isLive) RiskLowColor else RiskMediumColor
    val label = stringResource(if (isLive) R.string.status_live else R.string.status_offline)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("connection_status_pill"),
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = dot,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    provenance: DataProvenance? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            if (provenance != null) {
                Spacer(Modifier.width(8.dp))
                ProvenanceBadge(provenance = provenance)
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
