package com.example.feature.business

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.models.BrandDeal
import com.example.data.models.BusinessOptions
import com.example.data.models.CreatorOptions
import com.example.data.models.CreatorProfile
import com.example.data.models.PlannerDateUtils

@Composable
fun BrandDealsTab(
    profile: CreatorProfile,
    currencyCode: String,
    dealsState: UiState<List<BrandDeal>>,
    onOpenAdd: () -> Unit,
    onEditDeal: (BrandDeal) -> Unit,
    onAdvanceStage: (BrandDeal) -> Unit,
    onRecordPayment: (BrandDeal, Double, Boolean, () -> Unit) -> Unit,
    onDeleteDeal: (String) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val context = LocalContext.current
    var stageFilter by remember { mutableStateOf("All") }
    var paymentTargetDeal by remember { mutableStateOf<BrandDeal?>(null) }

    when (dealsState) {
        is UiState.Loading -> InflumanageLoadingState("Loading brand deals...")
        is UiState.Error -> Column(Modifier.padding(16.dp)) { InflumanageErrorState(dealsState.message) }
        is UiState.Success -> {
            val allDeals = dealsState.data
            val filtered = remember(allDeals, stageFilter) {
                if (stageFilter == "All") allDeals else allDeals.filter { it.stage == stageFilter }
            }
            val scopedDeals = remember(allDeals, currencyCode) {
                allDeals.filter { it.currencyCode == currencyCode }
            }
            val totalValue = remember(scopedDeals) { scopedDeals.sumOf { it.dealAmount } }
            val totalReceived = remember(scopedDeals) { scopedDeals.sumOf { it.amountReceived } }
            val totalPending = remember(scopedDeals) { scopedDeals.sumOf { it.pendingAmount } }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InflumanageStatCard(
                            label = "Deal Value",
                            value = BusinessOptions.formatMoney(totalValue, currencyCode),
                            subtitle = "${scopedDeals.size} in $currencyCode",
                            modifier = Modifier.weight(1f)
                        )
                        InflumanageStatCard(
                            label = "Received",
                            value = BusinessOptions.formatMoney(totalReceived, currencyCode),
                            subtitle = "cash collected",
                            accentGold = true,
                            modifier = Modifier.weight(1f)
                        )
                        InflumanageStatCard(
                            label = "Pending",
                            value = BusinessOptions.formatMoney(totalPending, currencyCode),
                            subtitle = "balance due",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All").plus(BusinessOptions.dealStages).forEach { stage ->
                            InflumanageFilterChip(stage, stageFilter == stage, onClick = { stageFilter = stage })
                        }
                    }
                }

                item {
                    InflumanageSectionHeader(
                        title = "Sponsorship pipeline (${filtered.size})",
                        actionLabel = "+ Deal",
                        onActionClick = onOpenAdd
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        InflumanageCard {
                            InflumanageEmptyState(
                                icon = Icons.Outlined.Handshake,
                                title = "No brand deals in this view",
                                message = "Track negotiations, deliverables, confirmed value, and received payments across 9 pipeline stages.",
                                actionLabel = "Add brand deal",
                                onActionClick = onOpenAdd
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { deal ->
                        InflumanageCard(onClick = { onEditDeal(deal) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InflumanageStatusBadge(
                                        deal.stage,
                                        isGold = deal.stage in listOf("Signed", "Approved"),
                                        tintColor = if (deal.stage == "Paid") ext.success else null
                                    )
                                    InflumanageStatusBadge(deal.platform)
                                }
                                Text(
                                    BusinessOptions.formatMoney(deal.dealAmount, deal.currencyCode),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(deal.brandName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                deal.campaignTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "Received: ${BusinessOptions.formatMoney(deal.amountReceived, deal.currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.success
                                )
                                Text(
                                    "Pending: ${BusinessOptions.formatMoney(deal.pendingAmount, deal.currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (deal.pendingAmount > 0.0) ext.warning else ext.mutedText
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (deal.stage != "Paid") {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ext.secondarySurface,
                                        border = BorderStroke(1.dp, ext.border),
                                        onClick = { onAdvanceStage(deal) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ext.champagneGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("→ ${BusinessOptions.nextStage(deal.stage)}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                } else {
                                    InflumanageStatusBadge("Completed", tintColor = ext.success)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { paymentTargetDeal = deal }) {
                                        Icon(Icons.Outlined.Payments, contentDescription = "Record payment", tint = ext.champagneGold, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = {
                                        val invoiceText = BusinessOptions.buildPlainTextInvoice(
                                            creatorName = profile.fullName.ifBlank { "Creator" },
                                            creatorHandle = profile.username.ifBlank { "creator" },
                                            deal = deal
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Invoice — ${deal.brandName} (${deal.campaignTitle})")
                                            putExtra(Intent.EXTRA_TEXT, invoiceText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share invoice summary"))
                                    }) {
                                        Icon(Icons.Outlined.ReceiptLong, contentDescription = "Share invoice summary", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { onEditDeal(deal) }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit deal", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteDeal(deal.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete deal", tint = ext.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    paymentTargetDeal?.let { deal ->
        var amountInput by remember(deal.id) { mutableStateOf(if (deal.pendingAmount > 0.0) deal.pendingAmount.toInt().toString() else "") }
        var logIncome by remember(deal.id) { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { paymentTargetDeal = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Record payment", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(
                        "${deal.brandName} • Pending: ${BusinessOptions.formatMoney(deal.pendingAmount, deal.currencyCode)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    InflumanageTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { c -> c.isDigit() || c == '.' } },
                        label = "Payment received (${deal.currencyCode})",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = logIncome,
                            onCheckedChange = { logIncome = it },
                            colors = CheckboxDefaults.colors(checkedColor = ext.champagneGold)
                        )
                        Text("Also log as Income in Finance", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amountInput.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onRecordPayment(deal, amt, logIncome) { paymentTargetDeal = null }
                    }
                }) { Text("Record", color = ext.champagneGold) }
            },
            dismissButton = {
                TextButton(onClick = { paymentTargetDeal = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrandDealSheet(
    initialDeal: BrandDeal?,
    defaultCurrency: String,
    defaultPlatform: String,
    isSaving: Boolean,
    onSave: (BrandDeal) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var brandName by remember(initialDeal) { mutableStateOf(initialDeal?.brandName.orEmpty()) }
    var campaignTitle by remember(initialDeal) { mutableStateOf(initialDeal?.campaignTitle.orEmpty()) }
    var contactName by remember(initialDeal) { mutableStateOf(initialDeal?.contactName.orEmpty()) }
    var contactEmail by remember(initialDeal) { mutableStateOf(initialDeal?.contactEmail.orEmpty()) }
    var deliverables by remember(initialDeal) { mutableStateOf(initialDeal?.deliverables.orEmpty()) }
    var platform by remember(initialDeal) { mutableStateOf(initialDeal?.platform ?: defaultPlatform) }
    var stage by remember(initialDeal) { mutableStateOf(initialDeal?.stage ?: "Inquiry") }
    var currency by remember(initialDeal) { mutableStateOf(initialDeal?.currencyCode ?: defaultCurrency) }
    var dealAmount by remember(initialDeal) { mutableStateOf(initialDeal?.dealAmount?.takeIf { it > 0 }?.toString().orEmpty()) }
    var amountReceived by remember(initialDeal) { mutableStateOf(initialDeal?.amountReceived?.takeIf { it > 0 }?.toString().orEmpty()) }
    var dueDate by remember(initialDeal) { mutableStateOf(initialDeal?.dueDate.orEmpty()) }
    var notes by remember(initialDeal) { mutableStateOf(initialDeal?.notes.orEmpty()) }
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
            Text(if (initialDeal == null) "New brand deal" else "Edit brand deal", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))
            InflumanageTextField(brandName, { brandName = it; errorText = null }, "Brand name", testTag = "deal_brand_input")
            Spacer(modifier = Modifier.height(10.dp))
            InflumanageTextField(campaignTitle, { campaignTitle = it }, "Campaign title", placeholder = "e.g., Holiday Launch Reel")
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InflumanageTextField(
                    dealAmount,
                    { dealAmount = it.filter { c -> c.isDigit() || c == '.' } },
                    "Deal value",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    testTag = "deal_amount_input"
                )
                InflumanageTextField(
                    amountReceived,
                    { amountReceived = it.filter { c -> c.isDigit() || c == '.' } },
                    "Received",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Currency", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("INR", "USD", "EUR", "GBP").forEach { c ->
                    InflumanageFilterChip(c, currency == c, onClick = { currency = c })
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Pipeline stage", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BusinessOptions.dealStages.forEach { st ->
                    InflumanageFilterChip(st, stage == st, onClick = { stage = st })
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Platform", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CreatorOptions.platforms.take(6).forEach { p ->
                    InflumanageFilterChip(p, platform == p, onClick = { platform = p })
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            InflumanageSecondaryButton(
                text = if (dueDate.isBlank()) "Set due date" else "Due: ${PlannerDateUtils.formatShortDate(dueDate)}",
                leadingIcon = Icons.Outlined.CalendarToday,
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            InflumanageTextField(deliverables, { deliverables = it }, "Deliverables", singleLine = false, minLines = 2)
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InflumanageTextField(contactName, { contactName = it }, "Contact name", modifier = Modifier.weight(1f))
                InflumanageTextField(contactEmail, { contactEmail = it }, "Contact email", modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            InflumanageTextField(notes, { notes = it }, "Notes", singleLine = false, minLines = 2)
            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ext.error)
            }
            Spacer(modifier = Modifier.height(18.dp))
            InflumanagePrimaryButton(
                text = if (initialDeal == null) "Save brand deal" else "Update deal",
                isLoading = isSaving,
                testTag = "deal_save_button",
                onClick = {
                    if (brandName.trim().isEmpty()) {
                        errorText = "Brand name is required."
                    } else {
                        onSave(
                            BrandDeal(
                                id = initialDeal?.id.orEmpty(),
                                brandName = brandName.trim(),
                                contactName = contactName.trim(),
                                contactEmail = contactEmail.trim(),
                                campaignTitle = campaignTitle.trim().ifEmpty { "${brandName.trim()} campaign" },
                                platform = platform,
                                deliverables = deliverables.trim(),
                                stage = stage,
                                currencyCode = currency,
                                dealAmount = dealAmount.toDoubleOrNull() ?: 0.0,
                                amountReceived = amountReceived.toDoubleOrNull() ?: 0.0,
                                dueDate = dueDate,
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
        val state = rememberDatePickerState(initialSelectedDateMillis = PlannerDateUtils.toUtcDatePickerMillis(dueDate.ifBlank { PlannerDateUtils.todayIso() }))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDate = PlannerDateUtils.formatIsoFromUtcMillis(it) }
                    showDatePicker = false
                }) { Text("Set date", color = ext.champagneGold) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}
