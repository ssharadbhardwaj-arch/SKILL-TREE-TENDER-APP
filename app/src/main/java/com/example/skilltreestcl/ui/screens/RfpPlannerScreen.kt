package com.example.skilltreestcl.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.skilltreestcl.data.BusinessRules
import com.example.skilltreestcl.ui.components.AiBusyBanner
import com.example.skilltreestcl.ui.components.ReadinessRing
import com.example.skilltreestcl.ui.components.SectionHeader
import com.example.skilltreestcl.ui.components.StatusBadge
import com.example.skilltreestcl.util.ReportExporter
import com.example.skilltreestcl.viewmodel.StclUiState
import com.example.skilltreestcl.viewmodel.StclViewModel

@Composable
fun RfpPlannerScreen(
    uiState: StclUiState,
    viewModel: StclViewModel,
) {
    val context = LocalContext.current
    val plans = uiState.appState.rfpPlans
    var selectedPlanId by remember(plans.size) { mutableStateOf(plans.firstOrNull()?.id ?: "") }
    val selectedPlan = plans.find { it.id == selectedPlanId } ?: plans.firstOrNull()
    var rfpBrief by remember { mutableStateOf("") }
    var subTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("rfp_planner_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "AI Pre-Bid RFP & Filing SOP Generator",
                        subtitle = "Paste an RFP brief to build credentials checklist, filing SOP & pre-bid plan",
                    )
                    OutlinedTextField(
                        value = rfpBrief,
                        onValueChange = { rfpBrief = it },
                        label = { Text("Paste RFP scope, eligibility, EMD & deadline notes") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("rfp_brief_input"),
                    )
                    if (uiState.aiBusy) {
                        AiBusyBanner(label = uiState.aiStatusLabel)
                    }
                    Button(
                        onClick = {
                            viewModel.runAiRfpPrepSop(rfpBrief) { created ->
                                selectedPlanId = created.id
                                rfpBrief = ""
                            }
                        },
                        enabled = !uiState.aiBusy && rfpBrief.trim().length >= 20,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("rfp_generate_sop_btn"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Checklist, SOP & Plan")
                    }
                }
            }
        }

        if (plans.size > 1) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    plans.take(4).forEach { p ->
                        FilterChip(
                            selected = selectedPlan?.id == p.id,
                            onClick = { selectedPlanId = p.id },
                            label = { Text(p.referenceNo.take(16)) },
                        )
                    }
                }
            }
        }

        if (selectedPlan != null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ReadinessRing(score = selectedPlan.readinessScore, label = "Ready", size = 72.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(selectedPlan.tenderTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("${selectedPlan.client} · ${selectedPlan.referenceNo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Est: ${BusinessRules.formatCompactINR(selectedPlan.estimatedValue)} · EMD: ${BusinessRules.formatCompactINR(selectedPlan.emdAmount)}", style = MaterialTheme.typography.labelSmall)
                            OutlinedButton(
                                onClick = {
                                    val file = ReportExporter.exportRfpSopText(context, selectedPlan)
                                    ReportExporter.shareFile(context, file, "text/plain", "STCL Pre-Bid SOP: ${selectedPlan.referenceNo}")
                                },
                                modifier = Modifier.height(48.dp).testTag("rfp_share_btn"),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export & Share SOP")
                            }
                        }
                    }
                }
            }

            item {
                TabRow(selectedTabIndex = subTab) {
                    Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Credentials (${selectedPlan.credentialsChecklist.size})") })
                    Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Filing SOP (${selectedPlan.filingSop.size})") })
                    Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Plan (${selectedPlan.projectPlan.size})") })
                }
            }

            when (subTab) {
                0 -> items(selectedPlan.credentialsChecklist, key = { it.id }) { item ->
                    Card(
                        onClick = { viewModel.toggleRfpCredentialStatus(selectedPlan.id, item.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "Toggle status",
                                tint = if (item.status == "Ready") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.documentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("${item.category} · ${item.sourceClause}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Owner: ${item.responsibleOwner} · Tap to cycle status", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(item.status)
                        }
                    }
                }
                1 -> items(selectedPlan.filingSop, key = { it.stepNo }) { step ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${step.stepNo}. ${step.stage}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                StatusBadge(step.slaTarget)
                            }
                            Text(step.actionTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(step.detailedInstruction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Owner: ${step.owner} · Artifact: ${step.verificationArtifact}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                2 -> items(selectedPlan.projectPlan, key = { it.phase }) { phase ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(phase.phase, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                StatusBadge("${phase.durationWeeks} weeks")
                            }
                            Text(phase.keyActivities, style = MaterialTheme.typography.bodySmall)
                            Text("Deliverable: ${phase.deliverable} · Lead: ${phase.leadRole}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (phase.riskAndMitigation.isNotBlank()) {
                                Text("Risk: ${phase.riskAndMitigation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
