package com.example.feature.business

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.UiState
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageEmptyState
import com.example.core.design.InflumanageErrorState
import com.example.core.design.InflumanageFilterChip
import com.example.core.design.InflumanageLoadingState
import com.example.core.design.InflumanagePrimaryButton
import com.example.core.design.InflumanageSecondaryButton
import com.example.core.design.InflumanageSectionHeader
import com.example.core.design.InflumanageStatCard
import com.example.core.design.InflumanageStatusBadge
import com.example.core.design.InflumanageTextField
import com.example.core.design.InflumanageThemeTokens
import com.example.data.models.BusinessOptions
import com.example.data.models.FinanceEntry
import com.example.data.models.MonthlyCashflow
import com.example.data.models.PlannerDateUtils

@Composable
fun CreatorFinanceTab(
    currencyCode: String,
    financeState: UiState<List<FinanceEntry>>,
    onOpenAdd: (defaultType: String) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    var typeFilter by remember { mutableStateOf("All") }

    when (financeState) {
        is UiState.Loading -> InflumanageLoadingState("Loading creator finance...")
        is UiState.Error -> Column(Modifier.padding(16.dp)) { InflumanageErrorState(financeState.message) }
        is UiState.Success -> {
            val allEntries = financeState.data
            val scoped = remember(allEntries, currencyCode) {
                allEntries.filter { it.currencyCode == currencyCode }
            }
            val totalIncome = remember(scoped) {
                scoped.filter { it.entryType == "Income" && it.paymentStatus == "Received" }.sumOf { it.amount }
            }
            val pendingIncome = remember(scoped) {
                scoped.filter { it.entryType == "Income" && it.paymentStatus == "Pending" }.sumOf { it.amount }
            }
            val totalExpense = remember(scoped) {
                scoped.filter { it.entryType == "Expense" && it.paymentStatus != "Pending" }.sumOf { it.amount }
            }
            val netProfit = totalIncome - totalExpense

            val monthlySeries = remember(scoped) {
                scoped
                    .filter { it.entryDate.length >= 7 }
                    .groupBy { it.entryDate.take(7) }
                    .entries
                    .sortedBy { it.key }
                    .takeLast(6)
                    .map { (monthKey, entries) ->
                        MonthlyCashflow(
                            monthKey = monthKey,
                            label = BusinessOptions.formatMonthLabel(monthKey),
                            income = entries.filter { it.entryType == "Income" && it.paymentStatus == "Received" }.sumOf { it.amount },
                            expense = entries.filter { it.entryType == "Expense" && it.paymentStatus != "Pending" }.sumOf { it.amount }
                        )
                    }
            }

            val filtered = remember(allEntries, typeFilter) {
                when (typeFilter) {
                    "Income", "Expense" -> allEntries.filter { it.entryType == typeFilter }
                    else -> allEntries
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InflumanageStatCard(
                                label = "Net Profit",
                                value = BusinessOptions.formatMoney(netProfit, currencyCode),
                                subtitle = "in $currencyCode",
                                accentGold = true,
                                modifier = Modifier.weight(1f)
                            )
                            InflumanageStatCard(
                                label = "Pending",
                                value = BusinessOptions.formatMoney(pendingIncome, currencyCode),
                                subtitle = "receivables",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InflumanageStatCard(
                                label = "Income",
                                value = BusinessOptions.formatMoney(totalIncome, currencyCode),
                                subtitle = "received",
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenAdd("Income") }
                            )
                            InflumanageStatCard(
                                label = "Expenses",
                                value = BusinessOptions.formatMoney(totalExpense, currencyCode),
                                subtitle = "paid",
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenAdd("Expense") }
                            )
                        }
                    }
                }

                if (monthlySeries.isNotEmpty()) {
                    item {
                        InflumanageCard {
                            Text(
                                "Monthly breakdown ($currencyCode)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            MonthlyCashflowBarChart(months = monthlySeries)
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Income", "Expense").forEach { t ->
                            InflumanageFilterChip(t, typeFilter == t, onClick = { typeFilter = t })
                        }
                    }
                }

                item {
                    InflumanageSectionHeader(
                        title = "Ledger (${filtered.size})",
                        actionLabel = "+ Add",
                        onActionClick = { onOpenAdd(if (typeFilter == "Expense") "Expense" else "Income") }
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        InflumanageCard {
                            InflumanageEmptyState(
                                icon = Icons.Outlined.AccountBalanceWallet,
                                title = "No finance entries yet",
                                message = "Log real income and creator expenses to track net profit and monthly trends accurately.",
                                actionLabel = "Add income entry",
                                onActionClick = { onOpenAdd("Income") }
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { entry ->
                        val isIncome = entry.entryType == "Income"
                        InflumanageCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        InflumanageStatusBadge(
                                            entry.category,
                                            isGold = isIncome && entry.paymentStatus == "Received",
                                            tintColor = if (entry.paymentStatus == "Pending") ext.warning else null
                                        )
                                        InflumanageStatusBadge(entry.paymentStatus)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        buildString {
                                            append(PlannerDateUtils.formatShortDate(entry.entryDate))
                                            if (entry.counterparty.isNotBlank()) append(" • ${entry.counterparty}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${if (isIncome) "+" else "-"}${BusinessOptions.formatMoney(entry.amount, entry.currencyCode)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isIncome) ext.success else MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddFinanceEntrySheet(
    defaultType: String,
    defaultCurrency: String,
    isSaving: Boolean,
    onSave: (FinanceEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var entryType by remember { mutableStateOf(defaultType) }
    var title by remember { mutableStateOf("") }
    var category by remember(entryType) {
        mutableStateOf(
            if (entryType == "Income") BusinessOptions.incomeCategories.first()
            else BusinessOptions.expenseCategories.first()
        )
    }
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var dateIso by remember { mutableStateOf(PlannerDateUtils.todayIso()) }
    var paymentStatus by remember(entryType) {
        mutableStateOf(if (entryType == "Income") "Received" else "Paid")
    }
    var counterparty by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text("Log finance entry", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InflumanageFilterChip("Income", entryType == "Income", onClick = { entryType = "Income" })
                InflumanageFilterChip("Expense", entryType == "Expense", onClick = { entryType = "Expense" })
            }
            Spacer(modifier = Modifier.height(12.dp))
            InflumanageTextField(title, { title = it; errorText = null }, "Title", placeholder = if (entryType == "Income") "e.g., Brand sponsorship payout" else "e.g., Key light stand", testTag = "finance_title_input")
            Spacer(modifier = Modifier.height(10.dp))
            InflumanageTextField(
                amount,
                { amount = it.filter { c -> c.isDigit() || c == '.' }; errorText = null },
                "Amount ($currency)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                testTag = "finance_amount_input"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Currency", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("INR", "USD", "EUR", "GBP").forEach { c ->
                    InflumanageFilterChip(c, currency == c, onClick = { currency = c })
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val cats = if (entryType == "Income") BusinessOptions.incomeCategories else BusinessOptions.expenseCategories
                cats.forEach { cat ->
                    InflumanageFilterChip(cat, category == cat, onClick = { category = cat })
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val statuses = if (entryType == "Income") listOf("Received", "Pending") else listOf("Paid", "Pending")
                statuses.forEach { st ->
                    InflumanageFilterChip(st, paymentStatus == st, onClick = { paymentStatus = st })
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            InflumanageSecondaryButton(
                text = "Date: ${PlannerDateUtils.formatShortDate(dateIso)}",
                leadingIcon = Icons.Outlined.CalendarToday,
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            InflumanageTextField(counterparty, { counterparty = it }, if (entryType == "Income") "Client / Brand" else "Vendor")
            Spacer(modifier = Modifier.height(10.dp))
            InflumanageTextField(notes, { notes = it }, "Notes (optional)", singleLine = false, minLines = 2)
            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ext.error)
            }
            Spacer(modifier = Modifier.height(18.dp))
            InflumanagePrimaryButton(
                text = "Save $entryType",
                isLoading = isSaving,
                testTag = "finance_save_button",
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (title.trim().isEmpty()) {
                        errorText = "Title is required."
                    } else if (amt == null || amt <= 0.0) {
                        errorText = "Enter a valid positive amount."
                    } else {
                        onSave(
                            FinanceEntry(
                                entryType = entryType,
                                title = title.trim(),
                                category = category,
                                amount = amt,
                                currencyCode = currency,
                                entryDate = dateIso,
                                paymentStatus = paymentStatus,
                                counterparty = counterparty.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = PlannerDateUtils.toUtcDatePickerMillis(dateIso))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateIso = PlannerDateUtils.formatIsoFromUtcMillis(it) }
                    showDatePicker = false
                }) { Text("Set date", color = ext.champagneGold) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}
