package com.example.feature.business

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.unit.dp
import com.example.core.common.AppPreferencesRepository
import com.example.core.common.UiState
import com.example.core.design.InflumanageConfirmDialog
import com.example.core.design.InflumanageThemeTokens
import com.example.core.design.InflumanageTopBar
import com.example.data.models.BrandDeal
import com.example.data.models.CreatorProfile
import com.example.data.models.FinanceEntry
import com.example.data.models.GrowthSnapshot

@Composable
fun BusinessHubScreen(
    profile: CreatorProfile,
    currencyCode: String,
    initialTabIndex: Int,
    snapshotsState: UiState<List<GrowthSnapshot>>,
    dealsState: UiState<List<BrandDeal>>,
    financeState: UiState<List<FinanceEntry>>,
    isSaving: Boolean,
    onSaveSnapshot: (GrowthSnapshot, () -> Unit) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onCreateDeal: (BrandDeal, () -> Unit) -> Unit,
    onUpdateDeal: (String, BrandDeal, () -> Unit) -> Unit,
    onAdvanceDealStage: (BrandDeal) -> Unit,
    onRecordDealPayment: (BrandDeal, Double, Boolean, () -> Unit) -> Unit,
    onDeleteDeal: (String) -> Unit,
    onCreateFinanceEntry: (FinanceEntry, () -> Unit) -> Unit,
    onDeleteFinanceEntry: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    var activeTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, 2)) }
    val tabLabels = remember { listOf("Growth", "Deals", "Finance") }

    var showSnapshotSheet by remember { mutableStateOf(false) }
    var showDealSheet by remember { mutableStateOf(false) }
    var editingDeal by remember { mutableStateOf<BrandDeal?>(null) }
    var deletingDealId by remember { mutableStateOf<String?>(null) }
    var showFinanceSheet by remember { mutableStateOf(false) }
    var financeDefaultType by remember { mutableStateOf("Income") }

    val symbol = AppPreferencesRepository.currencySymbol(currencyCode)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            InflumanageTopBar(
                title = "Growth & Business",
                subtitle = "Default currency: $currencyCode ($symbol) • Manual tracking",
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Currency settings", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            )

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        color = ext.champagneGold
                    )
                }
            ) {
                tabLabels.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (activeTab == idx) MaterialTheme.colorScheme.onSurface else ext.mutedText
                            )
                        },
                        modifier = Modifier.testTag("business_tab_${label.lowercase()}")
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                when (activeTab) {
                    0 -> GrowthTrackerTab(
                        defaultPlatform = profile.mainPlatform,
                        snapshotsState = snapshotsState,
                        onOpenAdd = { showSnapshotSheet = true },
                        onDelete = onDeleteSnapshot
                    )
                    1 -> BrandDealsTab(
                        profile = profile,
                        currencyCode = currencyCode,
                        dealsState = dealsState,
                        onOpenAdd = {
                            editingDeal = null
                            showDealSheet = true
                        },
                        onEditDeal = { deal ->
                            editingDeal = deal
                            showDealSheet = true
                        },
                        onAdvanceStage = onAdvanceDealStage,
                        onRecordPayment = onRecordDealPayment,
                        onDeleteDeal = { deletingDealId = it }
                    )
                    else -> CreatorFinanceTab(
                        currencyCode = currencyCode,
                        financeState = financeState,
                        onOpenAdd = { defaultType ->
                            financeDefaultType = defaultType
                            showFinanceSheet = true
                        },
                        onDeleteEntry = onDeleteFinanceEntry
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                when (activeTab) {
                    0 -> showSnapshotSheet = true
                    1 -> {
                        editingDeal = null
                        showDealSheet = true
                    }
                    else -> {
                        financeDefaultType = "Income"
                        showFinanceSheet = true
                    }
                }
            },
            containerColor = ext.charcoal,
            contentColor = ext.onCharcoal,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("business_add_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add business record")
        }
    }

    if (showSnapshotSheet) {
        AddGrowthSnapshotSheet(
            defaultPlatform = profile.mainPlatform,
            isSaving = isSaving,
            onSave = { snap -> onSaveSnapshot(snap) { showSnapshotSheet = false } },
            onDismiss = { showSnapshotSheet = false }
        )
    }

    if (showDealSheet) {
        BrandDealSheet(
            initialDeal = editingDeal,
            defaultCurrency = currencyCode,
            defaultPlatform = profile.mainPlatform,
            isSaving = isSaving,
            onSave = { deal ->
                val target = editingDeal
                if (target == null) {
                    onCreateDeal(deal) { showDealSheet = false }
                } else {
                    onUpdateDeal(target.id, deal) { showDealSheet = false }
                }
            },
            onDismiss = { showDealSheet = false }
        )
    }

    if (showFinanceSheet) {
        AddFinanceEntrySheet(
            defaultType = financeDefaultType,
            defaultCurrency = currencyCode,
            isSaving = isSaving,
            onSave = { entry -> onCreateFinanceEntry(entry) { showFinanceSheet = false } },
            onDismiss = { showFinanceSheet = false }
        )
    }

    deletingDealId?.let { dealId ->
        InflumanageConfirmDialog(
            title = "Delete brand deal?",
            message = "This removes the collaboration record from your pipeline. Previously logged finance entries stay intact.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteDeal(dealId)
                deletingDealId = null
            },
            onDismiss = { deletingDealId = null }
        )
    }
}
