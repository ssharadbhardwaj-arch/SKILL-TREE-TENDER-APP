package com.example.skilltreestcl.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.skilltreestcl.data.BusinessRules
import com.example.skilltreestcl.model.Tender
import com.example.skilltreestcl.ui.components.AiBusyBanner
import com.example.skilltreestcl.ui.components.InfoRow
import com.example.skilltreestcl.ui.components.RuleAlertBanner
import com.example.skilltreestcl.ui.components.SectionHeader
import com.example.skilltreestcl.ui.components.StatusBadge
import com.example.skilltreestcl.viewmodel.StclUiState
import com.example.skilltreestcl.viewmodel.StclViewModel

@Composable
fun TendersScreen(
    uiState: StclUiState,
    viewModel: StclViewModel,
) {
    var selectedTenderId by remember { mutableStateOf<String?>(null) }
    var statusFilter by remember { mutableStateOf("Active") }
    var showArchived by remember { mutableStateOf(false) }

    val selectedTender = uiState.appState.tenders.find { it.id == selectedTenderId }
    if (selectedTender != null) {
        BackHandler { selectedTenderId = null }
        TenderDetailView(
            tender = selectedTender,
            uiState = uiState,
            viewModel = viewModel,
            onBack = { selectedTenderId = null },
        )
        return
    }

    val q = uiState.globalSearch.trim().lowercase()
    val filtered = uiState.appState.tenders.filter { t ->
        val archiveMatch = if (showArchived) t.isDeleted else !t.isDeleted
        val statusMatch = when (statusFilter) {
            "Active" -> true
            "Awarded" -> t.status == "Awarded" || t.status == "Converted to Project"
            "Review" -> "Review" in t.status || "Bid" in t.status || "Submitted" in t.status
            else -> true
        }
        val queryMatch = q.isEmpty() || listOf(t.tenderCode, t.referenceNo, t.title, t.client, t.sector).any { q in it.lowercase() }
        archiveMatch && statusMatch && queryMatch
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("tenders_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Tender Lifecycle Pipeline",
                subtitle = "${filtered.size} tenders · Rules #1 & #2 enforced",
                trailing = {
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = !showArchived },
                        label = { Text(if (showArchived) "Archived" else "Archive") },
                    )
                }
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Active", "Review", "Awarded").forEach { f ->
                    FilterChip(
                        selected = statusFilter == f,
                        onClick = { statusFilter = f },
                        label = { Text(f) },
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { tender ->
            Card(
                onClick = { selectedTenderId = tender.id },
                modifier = Modifier.fillMaxWidth().testTag("tender_card_${tender.tenderCode}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(tender.tenderCode, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                        StatusBadge(tender.status)
                    }
                    Text(tender.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text("${tender.client} · ${tender.sector}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Est: ${BusinessRules.formatCompactINR(tender.estimatedValue)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("EMD: ${BusinessRules.formatCompactINR(tender.emdAmount)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Due: ${BusinessRules.formatISTDate(tender.submissionDeadline)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun TenderDetailView(
    tender: Tender,
    uiState: StclUiState,
    viewModel: StclViewModel,
    onBack: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    var docText by remember { mutableStateOf("") }
    var deadlineInput by remember(tender.submissionDeadline) { mutableStateOf(tender.submissionDeadline) }
    var deadlineReason by remember { mutableStateOf("") }

    val financials = remember(tender) {
        BusinessRules.calculateTenderFinancials(
            budgetLines = tender.budgetLines,
            quotedAmount = tender.quotedAmount,
            emdAmount = tender.emdAmount,
            pbgPercentage = tender.pbgPercentage,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("tender_detail_view"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tender_back_btn")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to tenders")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(tender.tenderCode, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(tender.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                IconButton(
                    onClick = { viewModel.softDeleteTender(tender.id, restore = tender.isDeleted); onBack() },
                ) {
                    Icon(
                        if (tender.isDeleted) Icons.Outlined.RestoreFromTrash else Icons.Outlined.DeleteOutline,
                        contentDescription = if (tender.isDeleted) "Restore Tender" else "Archive Tender",
                    )
                }
            }
        }
        item {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Overview") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("AI Lab") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("SOW (${tender.scopeOfWork.size})") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Budget") })
            }
        }
        if (uiState.aiBusy) {
            item { AiBusyBanner(label = uiState.aiStatusLabel) }
        }

        when (tab) {
            0 -> {
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Metadata & Control", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                StatusBadge(tender.status)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            InfoRow("Reference No", tender.referenceNo)
                            InfoRow("Client", tender.client)
                            InfoRow("Portal", tender.portal)
                            InfoRow("Sector / State", "${tender.sector} · ${tender.state}")
                            InfoRow("Type / Validity", "${tender.tenderType} · ${tender.bidValidityDays} days")
                            InfoRow("Estimated Value", BusinessRules.formatCurrency(tender.estimatedValue))
                            InfoRow("Quoted Amount", BusinessRules.formatCurrency(tender.quotedAmount))
                            InfoRow("EMD / PBG %", "${BusinessRules.formatCompactINR(tender.emdAmount)} / ${tender.pbgPercentage}%")
                            InfoRow("Submission Deadline", BusinessRules.formatISTDate(tender.submissionDeadline))
                            InfoRow("Go / No-Go", "${tender.goNoGoDecision} (${tender.winProbability}% win)")
                        }
                    }
                }
                item {
                    val submitCheck = BusinessRules.canSubmitTender(tender, uiState.appState.documents)
                    if (!submitCheck.allowed && tender.status != "Submitted" && tender.status != "Awarded") {
                        RuleAlertBanner(text = submitCheck.reason)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.updateTenderStatus(tender.id, "Submitted", "Portal upload check") },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("submit_tender_btn"),
                        ) { Text("Mark Submitted") }
                        Button(
                            onClick = { viewModel.convertTenderToProject(tender.id) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("convert_project_btn"),
                        ) { Text("Convert to Project") }
                    }
                }
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Under Review", "Bid Preparation in Progress", "Technical Evaluation", "Awarded", "Lost").forEach { st ->
                            FilterChip(
                                selected = tender.status == st,
                                onClick = { viewModel.updateTenderStatus(tender.id, st) },
                                label = { Text(st) },
                            )
                        }
                    }
                }
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Audit-Logged Deadline Revision", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(value = deadlineInput, onValueChange = { deadlineInput = it }, label = { Text("New Deadline (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = deadlineReason, onValueChange = { deadlineReason = it }, label = { Text("Corrigendum / Reason") }, modifier = Modifier.fillMaxWidth())
                            OutlinedButton(
                                onClick = { viewModel.updateTenderDeadline(tender.id, deadlineInput, deadlineReason.ifBlank { "Client corrigendum" }) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) { Text("Revise Deadline") }
                        }
                    }
                }
            }
            1 -> {
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Gemini Tender Document Analysis", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = docText,
                                onValueChange = { docText = it },
                                label = { Text("Paste RFP/NIT/BOQ clauses to extract SOW & budget") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("tender_ai_input"),
                            )
                            Button(
                                onClick = { viewModel.runAiAnalyzeTender(tender, docText) },
                                enabled = !uiState.aiBusy && docText.trim().length >= 20,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tender_ai_run_btn"),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyze Clauses, SOW & Budget")
                            }
                        }
                    }
                }
                items(tender.aiExtractedFields) { f ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(f.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                StatusBadge(f.sourceClause)
                            }
                            Text(f.value, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            2 -> items(tender.scopeOfWork, key = { it.id }) { sow ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${sow.index}. ${sow.title}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                            StatusBadge(sow.sourceClause)
                        }
                        Text(sow.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            3 -> {
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Margin & Risk Summary", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            InfoRow("Estimated Cost", BusinessRules.formatCompactINR(financials.estimatedCost))
                            InfoRow("Gross Margin", "${BusinessRules.formatCompactINR(financials.grossMargin)} (${String.format("%.1f", financials.grossMarginPct)}%)")
                            InfoRow("PBG Exposure", BusinessRules.formatCompactINR(financials.pbgExposure))
                            InfoRow("Working Capital Req.", BusinessRules.formatCompactINR(financials.workingCapitalReq))
                            InfoRow("Financial Risk Score", "${financials.financialRiskScore}/100")
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { viewModel.approveTenderFinance(tender.id) },
                                enabled = !tender.financeApproved,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(if (tender.financeApproved) "Finance Approved" else "Approve Tender Financials")
                            }
                        }
                    }
                }
                items(tender.budgetLines, key = { it.id }) { line ->
                    Card(
                        onClick = { viewModel.toggleBudgetLineValidated(tender.id, line.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "Toggle validated",
                                tint = if (line.validated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.component, style = MaterialTheme.typography.labelLarge)
                                Text("${line.category} · ${line.sourceRef}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(BusinessRules.formatCompactINR(line.estimatedCost), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}
