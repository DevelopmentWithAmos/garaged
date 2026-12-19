package com.example.features.rbac

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GlassCard
import com.example.core.widgets.StatusBadge
import com.example.data.models.UserRole
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceMuted
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun roleBadgeTone(role: UserRole): BadgeTone = when (role) {
    UserRole.ADMIN -> BadgeTone.INFO
    UserRole.OWNER -> BadgeTone.INFO
    UserRole.STAFF -> BadgeTone.NEUTRAL
    UserRole.MECHANIC -> BadgeTone.SUCCESS
    UserRole.HELPER -> BadgeTone.WARNING
}

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    return fmt.format(ts.toDate())
}

@Composable
fun RbacMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = ElectricBlue,
    footnote: String? = null,
    highlight: Boolean = false
) {
    GlassCard(
        modifier = modifier,
        contentPadding = 14.dp,
        highlightBlueGlow = highlight
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (!footnote.isNullOrBlank()) {
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = PrimaryNavy,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun OperationalModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    statusLabel: String,
    badgeTone: BadgeTone = BadgeTone.NEUTRAL,
    accent: Color = ElectricBlue,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentPadding = 16.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MainText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusBadge(label = statusLabel, tone = badgeTone, showDot = false)
        }
    }
}

@Composable
fun RestrictedNoticeRow(
    title: String,
    reason: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GarageFlowRadius.sm))
            .background(SurfaceMuted.copy(alpha = 0.8f))
            .border(1.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.sm))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = "Restricted",
            tint = SubtleText,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = SecondaryText
            )
            Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = SubtleText
            )
        }
    }
}

@Composable
fun SelectablePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(GarageFlowRadius.pill))
            .background(
                when {
                    selected -> ElectricBlueSoft
                    else -> SurfaceMuted
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) ElectricBlue else HairlineBorder,
                shape = RoundedCornerShape(GarageFlowRadius.pill)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = when {
                !enabled -> SubtleText
                selected -> ElectricBlue
                else -> MainText
            },
            maxLines = 1
        )
    }
}
