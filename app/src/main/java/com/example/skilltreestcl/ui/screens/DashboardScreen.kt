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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.skilltreestcl.data.BusinessRules
import com.example.skilltreestcl.data.DashboardPeriod
import com.example.skilltreestcl.model.NavSection
import com.example.skilltreestcl.ui.components.CashflowAreaChart
import com.example.skilltreestcl.ui.components.CategoryDonutChart
import com.example.skilltreestcl.ui.components.ExposureBarChart
import com.example.skilltreestcl.ui.components.KpiCard
import com.example.skilltreestcl.ui.components.PipelineBarChart
import com.example.skilltreestcl.ui.components.ReadinessRing
import com.example.skilltreestcl.ui.components.RuleAlertBanner
import com.example.skilltreestcl.ui.components.SectionHeader
import com.example.skilltreestcl.ui.components.StatusBadge
import com.example.skilltreestcl.ui.theme.AmberWarn
import com.example.skilltreestcl.ui.theme.EmeraldPrimary
import com.example.skilltreestcl.ui.theme.IndigoInfo
import com.example.skilltreestcl.ui.theme.RoseDanger
import com.example.skilltreestcl.util.ReportExporter
import com.example.skilltreestcl.viewmodel.StclUiState
import com.example.skilltreestcl.viewmodel.StclViewModel

@Composable
fun DashboardScreen(
    uiState: StclUiState,
    viewModel: StclViewModel,
) {
    val context = LocalContext.current
    val analytics = uiState.analytics
    val sectors = listOf("All") + uiState.appState.tenders.filter { !it.isDeleted }.map { it.sector }.distinct()
    val fmt = { v: Double ->
        if (uiState.appState.settings.currency == "INR") BusinessRules.formatCompactINR(v)
        else BusinessRules.formatCurrency(v, uiState.appState.settings.currency, uiState.appState.settings.exchangeRate)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Executive Hero Readiness Strip
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ReadinessRing(score = analytics.compositeReadinessScore, label = "Score", size = 78.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "STCL Executive Pulse",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "${analytics.periodLabel} · ${analytics.referenceMonth} · ${analytics.riskPosture}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.setShowEnterprise360(true) },
                                modifier = Modifier.height(48.dp).testTag("open_360_btn"),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                            ) {
                                Text("360° View", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    val file = ReportExporter.exportExecutivePdf(context, uiState.appState, analytics, viewModel.actorName)
                                    ReportExporter.shareFile(context, file, "application/pdf", "STCL Executive Report PDF")
                                },
                                modifier = Modifier.height(48.dp).testTag("export_pdf_btn"),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Period & Sector Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DashboardPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = uiState.dashboardPeriod == period,
                            onClick = { viewModel.setDashboardPeriod(period) },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("period_chip_${period.name.lowercase()}"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sectors.forEach { sector ->
                        FilterChip(
                            selected = uiState.dashboardSector == sector,
                            onClick = { viewModel.setDashboardSector(sector) },
                            label = { Text(sector) },
                        )
                    }
                }
            }
        }

        // KPI Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Tender Pipeline",
                        value = fmt(analytics.totalPipelineValue),
                        subtitle = "${analytics.filteredTenders.size} active · ${analytics.winRatePct}% win",
                        icon = Icons.Outlined.Gavel,
                        accentColor = EmeraldPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(NavSection.TENDERS) },
                    )
                    KpiCard(
                        title = "Net Cashflow",
                        value = fmt(analytics.periodNet),
                        subtitle = "${analytics.savingsRatePct}% savings rate",
                        icon = Icons.Outlined.TrendingUp,
                        accentColor = IndigoInfo,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(NavSection.FINANCE) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Guarantees Locked",
                        value = fmt(analytics.totalGuaranteeExposure),
                        subtitle = "EMD ${fmt(analytics.activeEmdExposure)}",
                        icon = Icons.Outlined.AccountBalance,
                        accentColor = AmberWarn,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(NavSection.EMD) },
                    )
                    KpiCard(
                        title = "Projects & Health",
                        value = "${analytics.avgProjectHealth}/100",
                        subtitle = "${analytics.delayedActivitiesCount} delayed · ${analytics.pendingApprovalsCount} approvals",
                        icon = Icons.Outlined.AssignmentTurnedIn,
                        accentColor = if (analytics.avgProjectHealth >= 75) EmeraldPrimary else RoseDanger,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(NavSection.PROJECTS) },
                    )
                }
            }
        }

        // Budget Alert Banners
        val urgentBudgets = analytics.budgetAlerts.filter { it.level != "ok" }
        if (urgentBudgets.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Monthly Budget Alerts", subtitle = "${urgentBudgets.size} category cap(s) need attention")
                    urgentBudgets.take(3).forEach { alert ->
                        RuleAlertBanner(text = alert.tip, isCritical = alert.level == "exceeded")
                    }
                }
            }
        }

        // Cashflow Area Chart
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Cashflow Trend",
                        subtitle = "Income ${fmt(analytics.periodIncome)} · Expense ${fmt(analytics.periodExpense)}",
                        trailing = {
                            TextButton(onClick = { viewModel.navigateTo(NavSection.FINANCE) }) {
                                Text("Details")
                            }
                        }
                    )
                    CashflowAreaChart(points = analytics.cashflowSeries)
                }
            }
        }

        // Pipeline Funnel Chart
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Tender Pipeline by Stage",
                        subtitle = "Weighted: ${fmt(analytics.weightedPipelineValue)}",
                    )
                    PipelineBarChart(stages = analytics.tenderPipelineData)
                }
            }
        }

        // Expense Breakdown & Guarantee Exposure
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Expense Distribution", subtitle = "Top operational categories")
                    CategoryDonutChart(slices = analytics.categoryBreakdown)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "EMD & PBG Exposure",
                        subtitle = "Recoverable: ${fmt(analytics.recoverableExposure)}",
                    )
                    ExposureBarChart(buckets = analytics.exposureData)
                }
            }
        }

        // Executive Insights
        item {
            SectionHeader(
                title = "Executive Insights",
                subtitle = "Live analytical signals across modules",
                trailing = {
                    TextButton(
                        onClick = { viewModel.runAiExecutiveSynthesis(); viewModel.navigateTo(NavSection.REPORTS) },
                        modifier = Modifier.testTag("dashboard_ai_synth_btn"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI Brief")
                    }
                }
            )
        }
        items(analytics.executiveInsights.take(4).size) { idx ->
            val ins = analytics.executiveInsights[idx]
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(ins.category, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        StatusBadge(ins.metric)
                    }
                    Text(ins.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(ins.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Critical Deadlines
        item {
            SectionHeader(
                title = "Upcoming Deadlines",
                subtitle = "${analytics.reminders.size} active EMD/PBG/Tender reminders",
            )
        }
        items(analytics.reminders.take(4).size) { idx ->
            val rem = analytics.reminders[idx]
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${rem.entityType} · ${rem.recordRef}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        Text(rem.title, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        Text(rem.message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(rem.severity)
                }
            }
        }

        // Quarterly Goals Snapshot
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Quarterly Goals",
                        subtitle = "FY Attainment: ${analytics.fyAttainmentPct}%",
                        trailing = {
                            TextButton(onClick = { viewModel.navigateTo(NavSection.GOALS) }) {
                                Text("View All")
                            }
                        }
                    )
                    uiState.appState.goals.take(4).forEach { goal ->
                        val ratio = if (goal.targetValue > 0) (goal.actualValue / goal.targetValue).toFloat().coerceIn(0f, 1f) else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(goal.name, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                Text("${goal.actualValue}/${goal.targetValue} ${goal.unit}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = if (ratio >= 0.8f) EmeraldPrimary else AmberWarn,
                            )
                        }
                    }
                }
            }
        }

        // Recommendations
        item {
            SectionHeader(title = "Strategic Recommendations", subtitle = "Actionable next steps")
        }
        items(analytics.strategicRecommendations.take(3).size) { idx ->
            val rec = analytics.strategicRecommendations[idx]
            Card(
                onClick = { viewModel.navigateTo(rec.targetSection) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusBadge(rec.priority)
                        Text(rec.owner, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(rec.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(rec.action, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
