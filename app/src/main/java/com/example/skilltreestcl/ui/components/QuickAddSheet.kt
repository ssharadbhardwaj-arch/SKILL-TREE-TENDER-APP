package com.example.skilltreestcl.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.skilltreestcl.model.Tender
import com.example.skilltreestcl.model.Transaction
import com.example.skilltreestcl.viewmodel.StclViewModel
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    viewModel: StclViewModel,
    aiBusy: Boolean,
    aiStatusLabel: String,
    existingTenderCount: Int,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("quick_add_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Quick Add",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Transaction") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("New Tender") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("AI Extract") })
            }

            if (aiBusy) {
                AiBusyBanner(label = aiStatusLabel)
            }

            when (selectedTab) {
                0 -> QuickTransactionTab(viewModel, onDone = onDismiss)
                1 -> QuickTenderTab(viewModel, existingTenderCount, onDone = onDismiss)
                2 -> QuickAiExtractTab(viewModel, aiBusy, onDone = onDismiss)
            }
        }
    }
}

@Composable
private fun QuickTransactionTab(viewModel: StclViewModel, onDone: () -> Unit) {
    var description by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("expense") }
    var category by remember { mutableStateOf("Bid Operations") }
    var tip by remember { mutableStateOf("") }

    OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Description") },
        modifier = Modifier.fillMaxWidth().testTag("quick_tx_desc"),
        singleLine = true,
    )
    OutlinedTextField(
        value = amountStr,
        onValueChange = { amountStr = it },
        label = { Text("Amount (INR)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag("quick_tx_amount"),
        singleLine = true,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = type == "expense",
            onClick = { type = "expense" },
            label = { Text("Expense") },
        )
        FilterChip(
            selected = type == "income",
            onClick = { type = "income" },
            label = { Text("Income") },
        )
    }
    OutlinedTextField(
        value = category,
        onValueChange = { category = it },
        label = { Text("Category") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    if (tip.isNotBlank()) {
        RuleAlertBanner(text = "AI Tip: $tip")
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = {
                viewModel.runAiCategorizeExpense(
                    description = description,
                    amount = amountStr.toDoubleOrNull() ?: 0.0,
                ) { res ->
                    category = res.category
                    type = res.type
                    tip = res.savingsTip
                }
            },
            modifier = Modifier.weight(1f).testTag("quick_tx_ai_categorize"),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("AI Categorize")
        }
        Button(
            onClick = {
                val amt = amountStr.toDoubleOrNull() ?: 0.0
                if (description.isBlank() || amt <= 0.0) {
                    viewModel.showToast("Enter valid description and amount.", isError = true)
                    return@Button
                }
                viewModel.addTransaction(
                    Transaction(
                        id = "tx-${UUID.randomUUID().toString().take(8)}",
                        date = LocalDate.now().toString(),
                        description = description.trim(),
                        category = category.trim().ifBlank { "Office & Overheads" },
                        type = type,
                        amount = amt,
                        paymentMethod = "RTGS",
                        aiCategorized = tip.isNotBlank(),
                        notes = tip,
                    )
                )
                onDone()
            },
            modifier = Modifier.weight(1f).testTag("quick_tx_save"),
        ) {
            Text("Save Entry")
        }
    }
}

@Composable
private fun QuickTenderTab(viewModel: StclViewModel, existingCount: Int, onDone: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var refNo by remember { mutableStateOf("") }
    var valueStr by remember { mutableStateOf("") }
    var emdStr by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf(LocalDate.now().plusDays(21).toString()) }

    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tender Title") }, modifier = Modifier.fillMaxWidth().testTag("quick_tnd_title"))
    OutlinedTextField(value = client, onValueChange = { client = it }, label = { Text("Client Authority") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("Reference / NIT No.") }, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = valueStr,
            onValueChange = { valueStr = it },
            label = { Text("Est. Value (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = emdStr,
            onValueChange = { emdStr = it },
            label = { Text("EMD (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
    }
    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Submission Deadline (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
    Button(
        onClick = {
            if (title.isBlank() || client.isBlank()) {
                viewModel.showToast("Title and client are required.", isError = true)
                return@Button
            }
            val est = valueStr.toDoubleOrNull() ?: 10_000_000.0
            viewModel.addTender(
                Tender(
                    id = "tnd-${UUID.randomUUID().toString().take(8)}",
                    tenderCode = "STCL-TND-2026-${String.format("%03d", existingCount + 1)}",
                    referenceNo = refNo.ifBlank { "NIT-NEW-${existingCount + 1}" },
                    title = title.trim(),
                    client = client.trim(),
                    department = client.trim(),
                    estimatedValue = est,
                    quotedAmount = est * 0.96,
                    emdAmount = emdStr.toDoubleOrNull() ?: (est * 0.02),
                    submissionDeadline = deadline,
                    publicationDate = LocalDate.now().toString(),
                    status = "Under Review",
                )
            )
            onDone()
        },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quick_tnd_save"),
    ) {
        Text("Add Tender to Pipeline")
    }
}

@Composable
private fun QuickAiExtractTab(viewModel: StclViewModel, aiBusy: Boolean, onDone: () -> Unit) {
    var brief by remember { mutableStateOf("") }
    Text(
        text = "Paste an NIT notice, GeM brief, or RFP summary. Gemini AI will extract structured metadata, EMD, dates, and source clauses.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedTextField(
        value = brief,
        onValueChange = { brief = it },
        label = { Text("RFP / NIT Text Brief") },
        minLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("quick_ai_text"),
    )
    Button(
        onClick = {
            viewModel.runAiGenerateTender(brief) {
                onDone()
            }
        },
        enabled = !aiBusy && brief.trim().length >= 15,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quick_ai_extract_button"),
    ) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Extract Tender with Gemini AI")
    }
}
