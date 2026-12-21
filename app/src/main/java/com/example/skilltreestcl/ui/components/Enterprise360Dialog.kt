package com.example.skilltreestcl.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.skilltreestcl.data.BusinessRules
import com.example.skilltreestcl.data.Dashboard360Analytics

@Composable
fun Enterprise360Dialog(
    analytics: Dashboard360Analytics,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "360° Enterprise Snapshot",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Period: ${analytics.periodLabel} · ${analytics.riskPosture}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_360_dialog"),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close 360 Snapshot")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReadinessRing(score = analytics.compositeReadinessScore, label = "Readiness", size = 96.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Pipeline: ${BusinessRules.formatCompactINR(analytics.totalPipelineValue)}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("Awarded: ${BusinessRules.formatCompactINR(analytics.awardedValue)}", style = MaterialTheme.typography.bodySmall)
                        Text("Guarantees: ${BusinessRules.formatCompactINR(analytics.totalGuaranteeExposure)}", style = MaterialTheme.typography.bodySmall)
                        Text("Net Cashflow: ${BusinessRules.formatCompactINR(analytics.periodNet)}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider()
                Text("Assessment Dimensions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                analytics.assessmentDimensions.forEach { dim ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(dim.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                                StatusBadge("${dim.score}/100 · ${dim.status}")
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(dim.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                HorizontalDivider()
                Text("Critical Reminders (${analytics.reminders.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                analytics.reminders.take(5).forEach { rem ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rem.entityType}: ${rem.recordRef}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text(rem.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(rem.severity)
                    }
                }
            }
        }
    }
}
