package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.data.models.BrandDeal
import com.example.data.models.BusinessOptions
import com.example.data.models.FinanceEntry
import com.example.data.models.GrowthSnapshot
import com.example.data.models.PlannerDateUtils
import com.example.data.repositories.BrandDealDataSource
import com.example.data.repositories.FinanceDataSource
import com.example.data.repositories.GrowthDataSource
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class BusinessViewModel(
    private val userId: String,
    private val growthRepository: GrowthDataSource,
    private val dealRepository: BrandDealDataSource,
    private val financeRepository: FinanceDataSource
) : ViewModel() {

    private val _snapshotsState = MutableStateFlow<UiState<List<GrowthSnapshot>>>(UiState.Loading)
    val snapshotsState: StateFlow<UiState<List<GrowthSnapshot>>> = _snapshotsState.asStateFlow()

    private val _dealsState = MutableStateFlow<UiState<List<BrandDeal>>>(UiState.Loading)
    val dealsState: StateFlow<UiState<List<BrandDeal>>> = _dealsState.asStateFlow()

    private val _financeState = MutableStateFlow<UiState<List<FinanceEntry>>>(UiState.Loading)
    val financeState: StateFlow<UiState<List<FinanceEntry>>> = _financeState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            growthRepository.observeSnapshots(userId)
                .catch { _snapshotsState.value = UiState.Error(friendlyMessage(it)) }
                .collect { _snapshotsState.value = UiState.Success(it) }
        }
        viewModelScope.launch {
            dealRepository.observeDeals(userId)
                .catch { _dealsState.value = UiState.Error(friendlyMessage(it)) }
                .collect { _dealsState.value = UiState.Success(it) }
        }
        viewModelScope.launch {
            financeRepository.observeEntries(userId)
                .catch { _financeState.value = UiState.Error(friendlyMessage(it)) }
                .collect { _financeState.value = UiState.Success(it) }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    // Growth Tracker actions
    fun saveSnapshot(snapshot: GrowthSnapshot, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            growthRepository.saveSnapshot(snapshot)
                .onSuccess {
                    _toastMessage.value = "Growth snapshot saved"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
            _isSaving.value = false
        }
    }

    fun updateSnapshot(snapshotId: String, snapshot: GrowthSnapshot, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            growthRepository.updateSnapshot(snapshotId, snapshot)
                .onSuccess {
                    _toastMessage.value = "Snapshot updated"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
            _isSaving.value = false
        }
    }

    fun deleteSnapshot(snapshotId: String) {
        viewModelScope.launch {
            growthRepository.deleteSnapshot(snapshotId)
                .onSuccess { _toastMessage.value = "Snapshot deleted" }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
        }
    }

    // Brand Deals actions
    fun createDeal(deal: BrandDeal, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            dealRepository.createDeal(deal)
                .onSuccess {
                    _toastMessage.value = "Brand deal added"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
            _isSaving.value = false
        }
    }

    fun updateDeal(dealId: String, deal: BrandDeal, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            dealRepository.updateDeal(dealId, deal)
                .onSuccess {
                    _toastMessage.value = "Brand deal updated"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
            _isSaving.value = false
        }
    }

    fun advanceDealStage(deal: BrandDeal) {
        val next = BusinessOptions.nextStage(deal.stage)
        if (next == deal.stage) return
        viewModelScope.launch {
            dealRepository.updateStage(deal.id, next)
                .onSuccess { _toastMessage.value = "Moved to $next" }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
        }
    }

    fun recordDealPayment(
        deal: BrandDeal,
        paymentAmount: Double,
        alsoLogIncome: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val newReceived = (deal.amountReceived + paymentAmount).coerceAtLeast(0.0)
            val markPaid = newReceived >= deal.dealAmount && deal.dealAmount > 0.0
            dealRepository.recordPayment(deal.id, newReceived, markPaid)
                .onSuccess {
                    if (alsoLogIncome && paymentAmount > 0.0) {
                        financeRepository.createEntry(
                            FinanceEntry(
                                entryType = "Income",
                                title = "${deal.brandName} — ${deal.campaignTitle}".take(160),
                                category = "Brand Deal",
                                amount = paymentAmount,
                                currencyCode = deal.currencyCode,
                                entryDate = PlannerDateUtils.todayIso(),
                                paymentStatus = "Received",
                                counterparty = deal.brandName,
                                notes = "Logged from Brand Deal payment",
                                linkedDealId = deal.id
                            )
                        )
                    }
                    _toastMessage.value = if (markPaid) "Payment logged — deal marked Paid" else "Payment recorded"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
            _isSaving.value = false
        }
    }

    fun deleteDeal(dealId: String) {
        viewModelScope.launch {
            dealRepository.deleteDeal(dealId)
                .onSuccess { _toastMessage.value = "Brand deal deleted" }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
        }
    }

    // Creator Finance actions
    fun createFinanceEntry(entry: FinanceEntry, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            financeRepository.createEntry(entry)
                .onSuccess {
                    _toastMessage.value = "${entry.entryType} recorded"
                    onSuccess()
                }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
            _isSaving.value = false
        }
    }

    fun deleteFinanceEntry(entryId: String) {
        viewModelScope.launch {
            financeRepository.deleteEntry(entryId)
                .onSuccess { _toastMessage.value = "Entry deleted" }
                .onFailure { _toastMessage.value = friendlyMessage(it) }
        }
    }

    private fun friendlyMessage(error: Throwable): String {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied. Please sign in again with Google."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Connection unavailable. Changes will sync when online."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your session expired. Please sign in again."
            else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Something went wrong. Please try again."
        }
    }
}
