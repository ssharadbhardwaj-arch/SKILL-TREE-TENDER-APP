package com.example.skilltreestcl.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.skilltreestcl.data.BusinessRules
import com.example.skilltreestcl.ui.components.AiBusyBanner
import com.example.skilltreestcl.ui.components.InfoRow
import com.example.skilltreestcl.ui.components.RuleAlertBanner
import com.example.skilltreestcl.ui.components.SectionHeader
import com.example.skilltreestcl.ui.components.StatusBadge
import com.example.skilltreestcl.ui.theme.AmberWarn
import com.example.skilltreestcl.ui.theme.EmeraldPrimary
import com.example.skilltreestcl.viewmodel.StclUiState
import com.example.skilltreestcl.viewmodel.StclViewModel

@Composable
fun ProjectsScreen(
    uiState: StclUiState,
    viewModel: StclViewModel,
) {
    val projects = uiState.appState.projects
    var selectedProjId by remember(projects.size) { mutableStateOf(projects.firstOrNull()?.id ?: "") }
    val selected = projects.find { it.id == selectedProjId } ?: projects.firstOrNull()
    var subTab by remember { mutableIntStateOf(0) }
    var scopeNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("projects_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Projects & WBS Delivery",
                subtitle = "${projects.size} project(s) · Rule #14 PBG closure guard",
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                projects.forEach { proj ->
                    FilterChip(
                        selected = selected?.id == proj.id,
                        onClick = { selectedProjId = proj.id },
                        label = { Text(proj.projectCode) },
                    )
                }
            }
        }

        if (selected != null) {
            val blockingPbgs = BusinessRules.getActivePbgsBlockingClosure(selected.id, uiState.appState.pbgs)
            val activities = uiState.appState.activities.filter { it.projectId == selected.id }
            val risks = uiState.appState.risks.filter { it.projectId == selected.id }
            val issues = uiState.appState.issues.filter { it.projectId == selected.id }
            val actions = uiState.appState.actions.filter { it.projectId == selected.id }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(selected.projectCode, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                            StatusBadge(selected.status)
                        }
                        Text(selected.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        InfoRow("Client / PM", "${selected.client} · ${selected.projectManager}")
                        InfoRow("Contract Value", BusinessRules.formatCompactINR(selected.contractValue))
                        InfoRow("Budget / Actual", "${BusinessRules.formatCompactINR(selected.budgetedCost)} / ${BusinessRules.formatCompactINR(selected.actualCost)}")
                        InfoRow("Timeline", "${BusinessRules.formatISTDate(selected.startDate)} → ${BusinessRules.formatISTDate(selected.contractCompletionDate)}")
                        Spacer(modifier = Modifier.height(4.dp))
                        val burn = if (selected.budgetedCost > 0) (selected.actualCost / selected.budgetedCost).toFloat().coerceIn(0f, 1f) else 0f
                        LinearProgressIndicator(
                            progress = { burn },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = if (burn <= 0.85f) EmeraldPrimary else AmberWarn,
                        )
                        if (blockingPbgs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            RuleAlertBanner("Rule #14: ${blockingPbgs.size} active PBG (${blockingPbgs.joinToString { it.pbgNo }}) blocks full financial closure.")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { viewModel.attemptProjectClosure(selected.id) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("close_project_btn"),
                        ) { Text("Attempt Financial Closure") }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI WBS Project Plan Generator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = scopeNotes,
                            onValueChange = { scopeNotes = it },
                            label = { Text("Optional scope / milestone notes") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (uiState.aiBusy) AiBusyBanner(label = uiState.aiStatusLabel)
                        Button(
                            onClick = { viewModel.runAiGenerateProjectPlan(selected, scopeNotes) },
                            enabled = !uiState.aiBusy,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_wbs_ai_btn"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate WBS, Risks & Actions")
                        }
                    }
                }
            }

            item {
                TabRow(selectedTabIndex = subTab) {
                    Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("WBS (${activities.size})") })
                    Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Risks (${risks.size})") })
                    Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Issues (${issues.size})") })
                    Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("Actions (${actions.size})") })
                }
            }

            when (subTab) {
                0 -> items(activities, key = { it.id }) { act ->
                    val metrics = BusinessRules.calculateActivityMetrics(act, "2026-11-24")
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${act.wbsId} · ${act.phase}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                StatusBadge(act.status)
                            }
                            Text(act.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Owner: ${act.owner} · Due: ${BusinessRules.formatISTDate(act.plannedEnd)} · Delay: ${metrics.delayDays}d", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${act.actualPct}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(38.dp))
                                Slider(
                                    value = act.actualPct.toFloat(),
                                    onValueChange = { viewModel.updateActivityProgress(act.id, it.toInt()) },
                                    valueRange = 0f..100f,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                1 -> items(risks, key = { it.id }) { r ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(r.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                StatusBadge("${r.probability}/${r.impact}")
                            }
                            Text("Mitigation: ${r.mitigation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Owner: ${r.owner} · ${r.status}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                2 -> items(issues, key = { it.id }) { iss ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(iss.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                StatusBadge(iss.severity)
                            }
                            Text(iss.resolution, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Due: ${BusinessRules.formatISTDate(iss.dueDate)} · ${iss.owner}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                3 -> items(actions, key = { it.id }) { ac ->
                    Card(
                        onClick = { viewModel.toggleActionStatus(ac.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "Toggle action",
                                tint = if (ac.status == "Closed") EmeraldPrimary else MaterialTheme.colorScheme.outline,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ac.title, style = MaterialTheme.typography.labelLarge)
                                Text("${ac.owner} · Due ${BusinessRules.formatISTDate(ac.dueDate)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(ac.status)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
