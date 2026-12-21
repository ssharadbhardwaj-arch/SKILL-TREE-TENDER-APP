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
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.skilltreestcl.model.ApprovalItem
import com.example.skilltreestcl.model.DocumentRecord
import com.example.skilltreestcl.model.UserRoles
import com.example.skilltreestcl.ui.components.AiBusyBanner
import com.example.skilltreestcl.ui.components.InfoRow
import com.example.skilltreestcl.ui.components.SectionHeader
import com.example.skilltreestcl.ui.components.StatusBadge
import com.example.skilltreestcl.ui.theme.AmberWarn
import com.example.skilltreestcl.ui.theme.EmeraldPrimary
import com.example.skilltreestcl.util.ReportExporter
import com.example.skilltreestcl.viewmodel.StclUiState
import com.example.skilltreestcl.viewmodel.StclViewModel
import java.time.LocalDate
import java.util.UUID

@Composable
fun DocumentsScreen(uiState: StclUiState, viewModel: StclViewModel) {
    var showAdd by remember { mutableStateOf(false) }
    var docName by remember { mutableStateOf("") }
    var docCat by remember { mutableStateOf("Notice Inviting Tender") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("documents_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Document Vault",
                subtitle = "${uiState.appState.documents.size} indexed records",
                trailing = {
                    Button(onClick = { showAdd = true }, modifier = Modifier.height(48.dp)) { Text("+ Add") }
                }
            )
        }
        items(uiState.appState.documents, key = { it.id }) { doc ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text("${doc.category} · ${doc.relatedCode} · v${doc.version}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Uploaded: ${BusinessRules.formatISTDate(doc.uploadDate)} by ${doc.uploadedBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusBadge(doc.approvalStatus)
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Register Document") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = docName, onValueChange = { docName = it }, label = { Text("Document Name") })
                    OutlinedTextField(value = docCat, onValueChange = { docCat = it }, label = { Text("Category") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (docName.isNotBlank()) {
                        viewModel.addDocument(
                            DocumentRecord(
                                id = "doc-${UUID.randomUUID().toString().take(8)}",
                                name = docName.trim(),
                                category = docCat.trim(),
                                uploadDate = LocalDate.now().toString(),
                                uploadedBy = viewModel.actorName,
                                approvalStatus = "Pending Review",
                                relatedCode = "GENERAL",
                            )
                        )
                        docName = ""; showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ReportsScreen(uiState: StclUiState, viewModel: StclViewModel) {
    val context = LocalContext.current
    val analytics = uiState.analytics
    val synth = uiState.executiveSynthesis

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("reports_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(title = "Executive Reports & Exports", subtitle = "PDF briefings, CSV ledgers & AI synthesis")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val file = ReportExporter.exportExecutivePdf(context, uiState.appState, analytics, viewModel.actorName)
                        ReportExporter.shareFile(context, file, "application/pdf", "STCL Executive Report PDF")
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("reports_pdf_btn"),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export PDF")
                }
                OutlinedButton(
                    onClick = {
                        val file = ReportExporter.exportTendersAndFinanceCsv(context, uiState.appState)
                        ReportExporter.shareFile(context, file, "text/csv", "STCL Portfolio Export CSV")
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("reports_csv_btn"),
                ) { Text("Export CSV") }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gemini AI Board Executive Synthesis", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    if (uiState.aiBusy) AiBusyBanner(label = uiState.aiStatusLabel)
                    Button(
                        onClick = { viewModel.runAiExecutiveSynthesis() },
                        enabled = !uiState.aiBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reports_ai_synth_btn"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Executive Briefing")
                    }
                    if (synth != null) {
                        Text(synth.headline, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                        Text(synth.summary, style = MaterialTheme.typography.bodySmall)
                        if (synth.highlights.isNotEmpty()) {
                            Text("Highlights", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            synth.highlights.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                        if (synth.topRisks.isNotEmpty()) {
                            Text("Top Risks", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            synth.topRisks.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                        }
                        if (synth.priorityActions.isNotEmpty()) {
                            Text("Priority Actions", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            synth.priorityActions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }
        items(uiState.appState.weeklyReports, key = { it.id }) { wr ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(wr.weekLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        StatusBadge("${wr.deliveryLog.size} recipients")
                    }
                    Text("Scheduled: ${wr.scheduledTime} (${wr.timezone})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    wr.summaryHighlights.forEach { h ->
                        InfoRow(h.section, "${h.metric} — ${h.detail}")
                    }
                }
            }
        }
    }
}

@Composable
fun GoalsScreen(uiState: StclUiState, viewModel: StclViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("goals_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(title = "Quarterly Goals & OKRs", subtitle = "FY Attainment: ${uiState.analytics.fyAttainmentPct}%")
        }
        items(uiState.appState.goals, key = { it.id }) { g ->
            val ratio = if (g.targetValue > 0) (g.actualValue / g.targetValue).toFloat().coerceIn(0f, 1f) else 0f
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${g.quarter} · ${g.category}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        StatusBadge(g.status)
                    }
                    Text(g.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text("${g.actualValue} / ${g.targetValue} ${g.unit} · Owner: ${g.owner}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (ratio >= 0.8f) EmeraldPrimary else AmberWarn,
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(uiState: StclUiState, viewModel: StclViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("notifications_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Notifications & Escalation Rules",
                subtitle = "${uiState.appState.notifications.count { !it.read }} unread alert(s)",
                trailing = { TextButton(onClick = { viewModel.markAllNotificationsRead() }) { Text("Mark All Read") } },
            )
        }
        items(uiState.appState.notifications, key = { it.id }) { n ->
            Card(
                onClick = { viewModel.markNotificationRead(n.id) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                ),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(n.event, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        StatusBadge(n.priority)
                    }
                    Text("${n.recordRef} — ${n.recordName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(n.requiredAction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { SectionHeader(title = "Automated Alert Rules", subtitle = "Toggle active monitoring") }
        items(uiState.appState.notificationRules, key = { it.id }) { rule ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.event, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                        Text("${rule.recipientRole} · ${rule.frequency}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = rule.active, onCheckedChange = { viewModel.toggleNotificationRule(rule.id) })
                }
            }
        }
    }
}

@Composable
fun ApprovalsScreen(uiState: StclUiState, viewModel: StclViewModel) {
    var decisionTarget by remember { mutableStateOf<Pair<ApprovalItem, Boolean>?>(null) }
    var comment by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("approvals_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(title = "Approvals Queue", subtitle = "${uiState.appState.approvals.count { it.status == "Pending" }} pending decision(s)")
        }
        items(uiState.appState.approvals, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.workflowType, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                        StatusBadge(item.status)
                    }
                    Text(item.recordTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    InfoRow("Ref / Level", "${item.recordRef} · L${item.level}")
                    InfoRow("Requester", item.requester)
                    if (item.status == "Pending") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { comment = ""; decisionTarget = item to false },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text("Reject") }
                            Button(
                                onClick = { comment = ""; decisionTarget = item to true },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("approve_btn_${item.id}"),
                            ) { Text("Approve") }
                        }
                    }
                }
            }
        }
    }

    decisionTarget?.let { (item, approve) ->
        AlertDialog(
            onDismissRequest = { decisionTarget = null },
            title = { Text("${if (approve) "Approve" else "Reject"} ${item.recordRef}") },
            text = {
                OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Decision remarks") })
            },
            confirmButton = {
                Button(onClick = { viewModel.decideApproval(item.id, approve, comment); decisionTarget = null }) {
                    Text(if (approve) "Confirm Approve" else "Confirm Reject")
                }
            },
            dismissButton = { TextButton(onClick = { decisionTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun UsersRolesScreen(uiState: StclUiState, viewModel: StclViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("users_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(title = "Users & RBAC Governance", subtitle = "Switch active perspective to preview role permissions")
        }
        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Simulate Role Perspective", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    UserRoles.ALL.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { role ->
                                FilterChip(
                                    selected = uiState.activeRole == role,
                                    onClick = { viewModel.setActiveRole(role) },
                                    label = { Text(role, maxLines = 1) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
        items(uiState.appState.users, key = { it.id }) { u ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text("${u.designation} · ${u.department}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(u.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusBadge(u.role)
                }
            }
        }
    }
}

@Composable
fun IntegrationsScreen(uiState: StclUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("integrations_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionHeader(title = "Enterprise Integrations", subtitle = "${uiState.appState.integrations.size} configured connectors") }
        items(uiState.appState.integrations, key = { it.id }) { cfg ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(cfg.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        StatusBadge(cfg.status)
                    }
                    InfoRow("Category / Auth", "${cfg.category} · ${cfg.authMethod}")
                    InfoRow("Retry Policy", cfg.retryPolicy)
                }
            }
        }
    }
}

@Composable
fun AuditLogsScreen(uiState: StclUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("audit_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { SectionHeader(title = "Immutable Audit Trail", subtitle = "${uiState.appState.auditLogs.size} tracked event(s)") }
        items(uiState.appState.auditLogs, key = { it.id }) { log ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${log.recordType} · ${log.recordId}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                        Text(BusinessRules.formatISTDateTime(log.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(log.action, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text("${log.user} (${log.role}) · ${log.device}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (log.updatedValue.isNotBlank()) {
                        Text("${log.previousValue.ifBlank { "—" }} → ${log.updatedValue}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(uiState: StclUiState, viewModel: StclViewModel) {
    val settings = uiState.appState.settings
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionHeader(title = "Workspace Settings", subtitle = "Signed in as ${viewModel.actorEmail}") }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Theme", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Switch between light and slate dark mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.darkMode, onCheckedChange = { viewModel.toggleDarkMode() })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric App Lock", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Require fingerprint/PIN when locking workspace", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.biometricLockEnabled,
                            onCheckedChange = { viewModel.updateSettings { s -> s.copy(biometricLockEnabled = it) } },
                        )
                    }
                    Text("Display Currency", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("INR" to 1.0, "USD" to 84.0, "EUR" to 91.0).forEach { (code, rate) ->
                            FilterChip(
                                selected = settings.currency == code,
                                onClick = { viewModel.updateSettings { s -> s.copy(currency = code, exchangeRate = rate) } },
                                label = { Text(code) },
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { viewModel.forceCloudSync() },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("settings_sync_btn"),
                ) {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Now")
                }
                OutlinedButton(
                    onClick = { viewModel.setBiometricLocked(true) },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock App")
                }
            }
        }
        item {
            OutlinedButton(
                onClick = { viewModel.resetDemoData() },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_btn"),
            ) {
                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Restore Default STCL Seed Dataset")
            }
        }
    }
}
