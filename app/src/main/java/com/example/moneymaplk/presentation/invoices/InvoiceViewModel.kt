package com.example.moneymaplk.presentation.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymaplk.data.repository.FirebaseInvoiceRepository
import com.example.moneymaplk.data.repository.InvoiceRepository
import com.example.moneymaplk.domain.calculation.FinanceCalculator
import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.Invoice
import com.example.moneymaplk.domain.model.InvoiceStatus
import com.example.moneymaplk.domain.validation.FinanceValidation
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class InvoiceViewModel(
    private val invoiceRepository: InvoiceRepository = FirebaseInvoiceRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(InvoiceUiState())
    val uiState: StateFlow<InvoiceUiState> = _uiState.asStateFlow()
    private var invoiceJob: Job? = null

    fun loadFollowUps() {
        val userId = invoiceRepository.currentUserId
        if (userId == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    shouldReturnToLogin = true,
                    errorMessage = null
                )
            }
            return
        }

        if (invoiceJob != null) return

        _uiState.update { state ->
            state.copy(
                isLoading = state.followUps.isEmpty(),
                errorMessage = null,
                shouldReturnToLogin = false
            )
        }

        invoiceJob = invoiceRepository.observeInvoices(userId)
            .onEach { result ->
                result
                    .onSuccess { invoices ->
                        _uiState.update { state ->
                            val followUpItems = invoices.map { invoice ->
                                FollowUpListItem(
                                    followUp = invoice,
                                    effectiveStatus = FinanceCalculator.calculateEffectiveFollowUpStatus(invoice)
                                )
                            }
                            state.copy(
                                isLoading = false,
                                followUps = followUpItems,
                                visibleFollowUps = filterFollowUps(followUpItems, state.selectedFilter),
                                waitingAmountLkr = followUpItems
                                    .filter { item -> item.effectiveStatus == InvoiceStatus.UNPAID }
                                    .sumOf { item -> item.followUp.convertedAmountLkr },
                                overdueAmountLkr = followUpItems
                                    .filter { item -> item.effectiveStatus == InvoiceStatus.OVERDUE }
                                    .sumOf { item -> item.followUp.convertedAmountLkr },
                                dueSoonCount = followUpItems.count { item -> item.isDueSoon() },
                                errorMessage = null
                            )
                        }
                    }
                    .onFailure {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                errorMessage = "Could not load payment follow-ups. Please try again."
                            )
                        }
                    }
            }
            .catch {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = "Could not load payment follow-ups. Please try again."
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun retryFollowUps() {
        invoiceJob?.cancel()
        invoiceJob = null
        loadFollowUps()
    }

    fun resetSessionState() {
        invoiceJob?.cancel()
        invoiceJob = null
        _uiState.value = InvoiceUiState()
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onFilterChange(filter: FollowUpFilter) {
        _uiState.update { state ->
            state.copy(
                selectedFilter = filter,
                visibleFollowUps = filterFollowUps(state.followUps, filter)
            )
        }
    }

    fun showAddFollowUpForm() {
        _uiState.update {
            it.copy(
                isAddFollowUpVisible = true,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun hideAddFollowUpForm() {
        _uiState.update {
            it.copy(
                isAddFollowUpVisible = false,
                personClientError = null,
                reasonProjectError = null,
                expectedAmountError = null,
                exchangeRateError = null,
                dueDateError = null,
                followUpDateError = null,
                errorMessage = null
            )
        }
    }

    fun onPersonClientChange(value: String) {
        _uiState.update { it.copy(personClient = value, personClientError = null, errorMessage = null) }
    }

    fun onReasonProjectChange(value: String) {
        _uiState.update { it.copy(reasonProject = value, reasonProjectError = null, errorMessage = null) }
    }

    fun onReferenceNumberChange(value: String) {
        _uiState.update { it.copy(referenceNumber = value, errorMessage = null) }
    }

    fun onExpectedAmountChange(value: String) {
        _uiState.update { it.copy(expectedAmount = value, expectedAmountError = null, errorMessage = null) }
    }

    fun onCurrencyChange(currency: CurrencyCode) {
        _uiState.update { it.copy(currency = currency, exchangeRateError = null, errorMessage = null) }
    }

    fun onExchangeRateChange(value: String) {
        _uiState.update { it.copy(exchangeRateToLkr = value, exchangeRateError = null, errorMessage = null) }
    }

    fun onDueDateChange(value: String) {
        _uiState.update { it.copy(dueDate = value, dueDateError = null, errorMessage = null) }
    }

    fun onFollowUpDateChange(value: String) {
        _uiState.update { it.copy(followUpDate = value, followUpDateError = null, errorMessage = null) }
    }

    fun onFollowUpNoteChange(value: String) {
        _uiState.update { it.copy(followUpNote = value, errorMessage = null) }
    }

    fun saveFollowUp() {
        val invoice = buildValidatedInvoice() ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            invoiceRepository.saveInvoice(invoice)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isAddFollowUpVisible = false,
                            personClient = "",
                            reasonProject = "",
                            referenceNumber = "",
                            expectedAmount = "",
                            currency = CurrencyCode.LKR,
                            exchangeRateToLkr = "310",
                            dueDate = "",
                            followUpDate = "",
                            followUpNote = "",
                            personClientError = null,
                            reasonProjectError = null,
                            expectedAmountError = null,
                            exchangeRateError = null,
                            dueDateError = null,
                            followUpDateError = null,
                            errorMessage = null,
                            successMessage = "Follow-up added."
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = "Could not save this follow-up. Please try again."
                        )
                    }
                }
        }
    }

    fun markPaid(invoiceId: String) {
        val userId = invoiceRepository.currentUserId
        if (userId == null) {
            _uiState.update { it.copy(shouldReturnToLogin = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, successMessage = null) }
            invoiceRepository.markInvoicePaid(userId, invoiceId)
                .onSuccess {
                    _uiState.update { it.copy(successMessage = "Marked as paid.") }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(errorMessage = "Could not update this follow-up. Please try again.")
                    }
                }
        }
    }

    fun markOverdue(invoiceId: String) {
        val userId = invoiceRepository.currentUserId
        if (userId == null) {
            _uiState.update { it.copy(shouldReturnToLogin = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, successMessage = null) }
            invoiceRepository.markInvoiceOverdue(userId, invoiceId)
                .onSuccess {
                    _uiState.update { it.copy(successMessage = "Marked as overdue.") }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(errorMessage = "Could not update this follow-up. Please try again.")
                    }
                }
        }
    }

    private fun buildValidatedInvoice(): Invoice? {
        val state = _uiState.value
        val userId = invoiceRepository.currentUserId
        if (userId == null) {
            _uiState.update { it.copy(shouldReturnToLogin = true) }
            return null
        }

        val amountResult = FinanceValidation.validatePositiveAmount(state.expectedAmount)
        val currencyResult = FinanceValidation.validateCurrency(state.currency)
        val exchangeRateResult = FinanceValidation.validateExchangeRate(
            currency = currencyResult.value ?: CurrencyCode.LKR,
            value = state.exchangeRateToLkr
        )
        val dueDate = parseDate(state.dueDate.trim())
        val followUpDate = state.followUpDate.trim().takeIf { it.isNotBlank() }?.let { parseDate(it) }

        val personClientError = if (state.personClient.isBlank()) "Person / Client is required" else null
        val reasonProjectError = if (state.reasonProject.isBlank()) "Reason / Project is required" else null
        val expectedAmountError = amountResult.errorMessage
        val exchangeRateError = currencyResult.errorMessage ?: exchangeRateResult.errorMessage
        val dueDateError = when {
            state.dueDate.isBlank() -> "Expected payment date is required"
            dueDate == null -> "Use YYYY-MM-DD, for example 2026-05-25"
            else -> null
        }
        val followUpDateError = if (state.followUpDate.isNotBlank() && followUpDate == null) {
            "Use YYYY-MM-DD, for example 2026-05-24"
        } else {
            null
        }

        _uiState.update {
            it.copy(
                personClientError = personClientError,
                reasonProjectError = reasonProjectError,
                expectedAmountError = expectedAmountError,
                exchangeRateError = exchangeRateError,
                dueDateError = dueDateError,
                followUpDateError = followUpDateError,
                errorMessage = null,
                successMessage = null
            )
        }

        return if (
            personClientError == null &&
            reasonProjectError == null &&
            expectedAmountError == null &&
            exchangeRateError == null &&
            dueDateError == null &&
            followUpDateError == null &&
            dueDate != null
        ) {
            val safeAmount = FinanceCalculator.roundMoney(amountResult.value ?: 0.0)
            val safeExchangeRate = exchangeRateResult.value ?: 1.0
            val convertedAmountLkr = FinanceCalculator.convertToLkr(
                originalAmount = safeAmount,
                originalCurrency = state.currency,
                exchangeRateToLkr = safeExchangeRate
            )

            Invoice(
                userId = userId,
                clientName = state.personClient.trim(),
                projectName = state.reasonProject.trim(),
                invoiceNumber = state.referenceNumber.trim(),
                status = InvoiceStatus.UNPAID,
                originalAmount = safeAmount,
                originalCurrency = state.currency,
                exchangeRateToLkr = safeExchangeRate,
                convertedAmountLkr = convertedAmountLkr,
                issuedDate = Timestamp.now(),
                dueDate = Timestamp(dueDate),
                followUpDate = followUpDate?.let { Timestamp(it) },
                followUpNote = state.followUpNote.trim()
            )
        } else {
            null
        }
    }

    private fun filterFollowUps(
        followUps: List<FollowUpListItem>,
        filter: FollowUpFilter
    ): List<FollowUpListItem> {
        return when (filter) {
            FollowUpFilter.ALL -> sortAllFollowUps(followUps)
            FollowUpFilter.WAITING -> followUps
                .filter { item -> item.effectiveStatus == InvoiceStatus.UNPAID }
                .sortedBy { item -> item.dueDateMillis() }
            FollowUpFilter.PAID -> followUps
                .filter { item -> item.effectiveStatus == InvoiceStatus.PAID }
                .sortedByDescending { item -> item.paidSortMillis() }
            FollowUpFilter.OVERDUE -> followUps
                .filter { item -> item.effectiveStatus == InvoiceStatus.OVERDUE }
                .sortedBy { item -> item.dueDateMillis() }
        }
    }

    private fun sortAllFollowUps(
        followUps: List<FollowUpListItem>
    ): List<FollowUpListItem> {
        return followUps.sortedWith { first, second ->
            val firstPriority = first.statusSortPriority()
            val secondPriority = second.statusSortPriority()

            if (firstPriority != secondPriority) {
                firstPriority.compareTo(secondPriority)
            } else {
                when (first.effectiveStatus) {
                    InvoiceStatus.OVERDUE,
                    InvoiceStatus.UNPAID -> first.dueDateMillis().compareTo(second.dueDateMillis())
                    InvoiceStatus.PAID -> second.paidSortMillis().compareTo(first.paidSortMillis())
                }
            }
        }
    }

    private fun FollowUpListItem.statusSortPriority(): Int {
        return when (effectiveStatus) {
            InvoiceStatus.OVERDUE -> 0
            InvoiceStatus.UNPAID -> 1
            InvoiceStatus.PAID -> 2
        }
    }

    private fun FollowUpListItem.dueDateMillis(): Long {
        return followUp.dueDate.toDate().time
    }

    private fun FollowUpListItem.paidSortMillis(): Long {
        return followUp.paidDate?.toDate()?.time
            ?: followUp.updatedAt?.toDate()?.time
            ?: followUp.dueDate.toDate().time
    }

    private fun FollowUpListItem.isDueSoon(): Boolean {
        if (effectiveStatus != InvoiceStatus.UNPAID) return false

        val today = startOfToday()
        val soon = Calendar.getInstance().apply {
            time = today
            add(Calendar.DAY_OF_YEAR, 7)
        }
        val reminderDate = followUp.followUpDate?.toDate() ?: followUp.dueDate.toDate()
        return !reminderDate.before(today) && !reminderDate.after(soon.time)
    }

    private fun startOfToday(): Date {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    private fun parseDate(value: String): java.util.Date? {
        if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(value)) return null
        return runCatching {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            formatter.isLenient = false
            formatter.parse(value)
        }.getOrNull()
    }

}
