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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.skilltreestcl.data.BusinessRules
import com.example.skilltreestcl.model.EmdRecord
import com.example.skilltreestcl.model.PbgRecord
import com.example.skilltreestcl.ui.components.InfoRow
import com.example.skilltreestcl.ui.components.RuleAlertBanner
import com.example.skilltreestcl.ui.components.SectionHeader
import com.example.skilltreestcl.ui.components.StatusBadge
import com.example.skilltreestcl.util.ReportExporter
import com.example.skilltreestcl.viewmodel.StclUiState
import com.example.skilltreestcl.viewmodel.StclViewModel

@Composable
fun EmdPbgScreen(
    initialTab: Int,
    uiState: StclUiState,
    viewModel: StclViewModel,
) {
    val context = LocalContext.current
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var closeEmdTarget by remember { mutableStateOf<EmdRecord?>(null) }
    var closePbgTarget by remember { mutableStateOf<PbgRecord?>(null) }
    var letterPreview by remember { mutableStateOf<Pair<PbgRecord, String>?>(null) }
    var inputNote by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("emd_pbg_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "EMD & PBG Guarantee Control",
                subtitle = "Active exposure: ${BusinessRules.formatCompactINR(uiState.analytics.totalGuaranteeExposure)}",
            )
        }
        item {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("EMD (${uiState.appState.emds.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("PBG (${uiState.appState.pbgs.size})") })
            }
        }
        if (tab == 0) {
            item { RuleAlertBanner("Business Rule #6: EMD closure requires refund proof, MSME exemption proof, or an authorized note (min 8 chars).") }
            items(uiState.appState.emds, key = { it.id }) { emd ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(emd.tenderCode, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                            StatusBadge(emd.status)
                        }
                        Text(emd.tenderTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        InfoRow("Amount / Type", "${BusinessRules.formatCompactINR(emd.amount)} · ${emd.emdType}")
                        InfoRow("Bank / Instrument", "${emd.bankName} · ${emd.instrumentNo}")
                        InfoRow("Expiry / Refund", "${BusinessRules.formatISTDate(emd.expiryDate)} · ${BusinessRules.formatCompactINR(emd.refundAmount)}")
                        if (emd.status !in listOf("Closed", "Refunded")) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.markEmdRefundRequested(emd.id) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) { Text("Request Refund") }
                                Button(
                                    onClick = { inputNote = emd.remarks; closeEmdTarget = emd },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("close_emd_btn_${emd.id}"),
                                ) { Text("Close EMD") }
                            }
                        }
                    }
                }
            }
        } else {
            item { RuleAlertBanner("Business Rule #5: PBG closure requires a release proof reference (bank cancellation or client advice).") }
            items(uiState.appState.pbgs, key = { it.id }) { pbg ->
                val calcDate = BusinessRules.calculatePbgReleaseEligibilityDate(pbg.contractCompletionDate, pbg.defectLiabilityMonths)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pbg.pbgNo, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                            StatusBadge(pbg.status)
                        }
                        Text("${pbg.client} · ${pbg.projectCode}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        InfoRow("Amount / %", "${BusinessRules.formatCompactINR(pbg.amount)} (${pbg.percentage}%)")
                        InfoRow("Issuing Bank", "${pbg.issuingBank}, ${pbg.bankBranch}")
                        InfoRow("Expiry Date", BusinessRules.formatISTDate(pbg.extendedExpiryDate.ifBlank { pbg.originalExpiryDate }))
                        InfoRow("Release Eligibility", BusinessRules.formatISTDate(pbg.releaseEligibilityDate.ifBlank { calcDate }))
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val tender = uiState.appState.tenders.find { it.id == pbg.tenderId }
                                    val project = uiState.appState.projects.find { it.id == pbg.projectId }
                                    val letter = pbg.releaseLetterDraft.ifBlank {
                                        BusinessRules.generatePbgReleaseLetterDraft(pbg, tender, project)
                                    }
                                    viewModel.savePbgReleaseLetter(pbg.id, letter)
                                    letterPreview = pbg to letter
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("pbg_letter_btn_${pbg.id}"),
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Release Letter")
                            }
                            if (pbg.status !in listOf("Released", "Closed")) {
                                Button(
                                    onClick = { inputNote = pbg.releaseProofRef; closePbgTarget = pbg },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("close_pbg_btn_${pbg.id}"),
                                ) { Text("Close PBG") }
                            }
                        }
                    }
                }
            }
        }
    }

    closeEmdTarget?.let { emd ->
        AlertDialog(
            onDismissRequest = { closeEmdTarget = null },
            title = { Text("Close EMD ${emd.tenderCode}") },
            text = {
                OutlinedTextField(
                    value = inputNote,
                    onValueChange = { inputNote = it },
                    label = { Text("Closure reason / proof note (min 8 chars)") },
                    minLines = 2,
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (viewModel.closeEmd(emd.id, inputNote).allowed) closeEmdTarget = null
                }) { Text("Confirm Close") }
            },
            dismissButton = { TextButton(onClick = { closeEmdTarget = null }) { Text("Cancel") } },
        )
    }

    closePbgTarget?.let { pbg ->
        AlertDialog(
            onDismissRequest = { closePbgTarget = null },
            title = { Text("Release & Close ${pbg.pbgNo}") },
            text = {
                OutlinedTextField(
                    value = inputNote,
                    onValueChange = { inputNote = it },
                    label = { Text("Bank cancellation / release proof reference") },
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (viewModel.closePbg(pbg.id, inputNote).allowed) closePbgTarget = null
                }) { Text("Confirm Release") }
            },
            dismissButton = { TextButton(onClick = { closePbgTarget = null }) { Text("Cancel") } },
        )
    }

    letterPreview?.let { (pbg, letter) ->
        AlertDialog(
            onDismissRequest = { letterPreview = null },
            title = { Text("PBG Release Request Letter") },
            text = {
                Text(letter, style = MaterialTheme.typography.bodySmall)
            },
            confirmButton = {
                Button(onClick = {
                    ReportExporter.sharePlainText(context, "PBG Release Request — ${pbg.pbgNo}", letter)
                }) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Letter")
                }
            },
            dismissButton = { TextButton(onClick = { letterPreview = null }) { Text("Close") } },
        )
    }
}
