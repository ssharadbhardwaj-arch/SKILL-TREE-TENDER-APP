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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.skilltreestcl.data.DashboardInsights
import com.example.skilltreestcl.model.BudgetCategory
import com.example.skilltreestcl.ui.components.KpiCard
import com.example.skilltreestcl.ui.components.RuleAlertBanner
import com.example.skilltreestcl.ui.components.SectionHeader
import com.example.skilltreestcl.ui.components.StatusBadge
import com.example.skilltreestcl.ui.theme.AmberWarn
import com.example.skilltreestcl.ui.theme.EmeraldPrimary
import com.example.skilltreestcl.ui.theme.RoseDanger
import com.example.skilltreestcl.viewmodel.StclUiState
import com.example.skilltreestcl.viewmodel.StclViewModel

@Composable
fun FinanceScreen(
    uiState: StclUiState,
    viewModel: StclViewModel,
) {
    var tab by remember { mutableIntStateOf(0) }
    var editingBudget by remember { mutableStateOf<BudgetCategory?>(null) }
    var limitInput by remember { mutableStateOf("") }

    val refMonth = DashboardInsights.resolveReferenceMonth(uiState.appState.transactions)
    val alerts = remember(uiState.appState.transactions, uiState.appState.budgets, refMonth) {
        BusinessRules.evaluateMonthlyBudgetAlerts(uiState.appState.transactions, uiState.appState.budgets, refMonth)
    }
    val totalIncome = uiState.appState.transactions.filter { it.type == "income" }.sumOf { it.amount }
    val totalExpense = uiState.appState.transactions.filter { it.type == "expense" }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("finance_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Financial Analysis & Budgets",
                subtitle = "Reference month: $refMonth · Use Quick Add (+) for AI categorization",
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Income", BusinessRules.formatCompactINR(totalIncome), "All time", Icons.Outlined.TrendingUp, Modifier.weight(1f), EmeraldPrimary)
                KpiCard("Expense", BusinessRules.formatCompactINR(totalExpense), "All time", Icons.Outlined.TrendingDown, Modifier.weight(1f), RoseDanger)
            }
        }
        item {
            KpiCard(
                "Net Operating Cashflow",
                BusinessRules.formatCompactINR(totalIncome - totalExpense),
                if (uiState.lastAiTip.isNotBlank()) "AI: ${uiState.lastAiTip}" else "${uiState.appState.transactions.size} ledger entries",
                Icons.Outlined.AccountBalanceWallet,
                Modifier.fillMaxWidth(),
                EmeraldPrimary,
            )
        }
        item {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Ledger (${uiState.appState.transactions.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Budgets (${uiState.appState.budgets.size})") })
            }
        }

        if (tab == 0) {
            items(uiState.appState.transactions, key = { it.id }) { tx ->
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
                            Text(tx.description, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("${tx.category} · ${BusinessRules.formatISTDate(tx.date)} · ${tx.paymentMethod}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${if (tx.type == "income") "+" else "-"}${BusinessRules.formatCompactINR(tx.amount)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (tx.type == "income") EmeraldPrimary else RoseDanger,
                        )
                    }
                }
            }
        } else {
            val flagged = alerts.filter { it.level != "ok" }
            if (flagged.isNotEmpty()) {
                item {
                    RuleAlertBanner(
                        text = "${flagged.size} budget category cap(s) reached warning or exceeded threshold in $refMonth.",
                        isCritical = flagged.any { it.level == "exceeded" },
                    )
                }
            }
            items(uiState.appState.budgets, key = { it.id }) { b ->
                val alert = alerts.find { it.category == b.category }
                val pct = ((alert?.utilizationPct ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
                Card(
                    onClick = { editingBudget = b; limitInput = b.monthlyLimit.toLong().toString() },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(b.category, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                            StatusBadge(alert?.level ?: "ok")
                        }
                        Text(
                            "${BusinessRules.formatCompactINR(alert?.spent ?: 0.0)} / ${BusinessRules.formatCompactINR(b.monthlyLimit)} (${String.format("%.1f", alert?.utilizationPct ?: 0.0)}%)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = when (alert?.level) {
                                "exceeded" -> RoseDanger
                                "warning" -> AmberWarn
                                else -> EmeraldPrimary
                            },
                        )
                        if (!alert?.tip.isNullOrBlank()) {
                            Text(alert!!.tip, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    editingBudget?.let { b ->
        AlertDialog(
            onDismissRequest = { editingBudget = null },
            title = { Text("Edit Monthly Cap: ${b.category}") },
            text = {
                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { limitInput = it },
                    label = { Text("Monthly Limit (INR)") },
                )
            },
            confirmButton = {
                Button(onClick = {
                    limitInput.toDoubleOrNull()?.let { viewModel.updateBudgetLimit(b.id, it) }
                    editingBudget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingBudget = null }) { Text("Cancel") } },
        )
    }
}
