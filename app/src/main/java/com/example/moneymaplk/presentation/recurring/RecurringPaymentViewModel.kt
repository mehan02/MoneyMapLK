package com.example.moneymaplk.presentation.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymaplk.data.repository.FirebaseRecurringPaymentRepository
import com.example.moneymaplk.data.repository.RecurringPaymentRepository
import com.example.moneymaplk.domain.calculation.FinanceCalculator
import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.RecurringFrequency
import com.example.moneymaplk.domain.model.RecurringPayment
import com.example.moneymaplk.domain.validation.FinanceValidation
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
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

class RecurringPaymentViewModel(
    private val recurringPaymentRepository: RecurringPaymentRepository = FirebaseRecurringPaymentRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecurringPaymentUiState())
    val uiState: StateFlow<RecurringPaymentUiState> = _uiState.asStateFlow()
    private var recurringPaymentsJob: Job? = null

    fun loadRecurringPayments() {
        val userId = recurringPaymentRepository.currentUserId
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

        if (recurringPaymentsJob != null) return

        _uiState.update { state ->
            state.copy(
                isLoading = state.activePayments.isEmpty(),
                errorMessage = null,
                shouldReturnToLogin = false
            )
        }

        recurringPaymentsJob = recurringPaymentRepository.observeRecurringPayments(userId)
            .onEach { result ->
                result
                    .onSuccess { payments ->
                        val activePayments = payments
                            .filter { payment -> payment.isActive }
                            .sortedBy { payment -> payment.nextDueDate.toDate().time }

                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                activePayments = activePayments,
                                totalMonthlyCommitmentsLkr = activePayments.sumOf { payment ->
                                    FinanceCalculator.calculateMonthlyRecurringEstimate(
                                        convertedAmountLkr = payment.convertedAmountLkr,
                                        frequency = payment.frequency
                                    )
                                },
                                errorMessage = null
                            )
                        }
                    }
                    .onFailure {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                errorMessage = "Could not load recurring payments. Please try again."
                            )
                        }
                    }
            }
            .catch {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = "Could not load recurring payments. Please try again."
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun retryRecurringPayments() {
        recurringPaymentsJob?.cancel()
        recurringPaymentsJob = null
        loadRecurringPayments()
    }

    fun resetSessionState() {
        recurringPaymentsJob?.cancel()
        recurringPaymentsJob = null
        _uiState.value = RecurringPaymentUiState()
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun showAddPaymentForm() {
        _uiState.update {
            it.copy(
                isAddPaymentVisible = true,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun hideAddPaymentForm() {
        _uiState.update {
            it.copy(
                isAddPaymentVisible = false,
                titleError = null,
                categoryError = null,
                amountError = null,
                exchangeRateError = null,
                frequencyError = null,
                nextDueDateError = null,
                paymentMethodError = null,
                expenseTypeError = null,
                errorMessage = null
            )
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = null, errorMessage = null) }
    }

    fun onCategoryChange(value: String) {
        _uiState.update { it.copy(category = value, categoryError = null, errorMessage = null) }
    }

    fun onAmountChange(value: String) {
        _uiState.update { it.copy(amount = value, amountError = null, errorMessage = null) }
    }

    fun onCurrencyChange(currency: CurrencyCode) {
        _uiState.update {
            it.copy(currency = currency, exchangeRateError = null, errorMessage = null)
        }
    }

    fun onExchangeRateChange(value: String) {
        _uiState.update {
            it.copy(exchangeRateToLkr = value, exchangeRateError = null, errorMessage = null)
        }
    }

    fun onFrequencyChange(frequency: RecurringFrequency) {
        _uiState.update {
            it.copy(frequency = frequency, frequencyError = null, errorMessage = null)
        }
    }

    fun onNextDueDateChange(value: String) {
        _uiState.update {
            it.copy(nextDueDate = value, nextDueDateError = null, errorMessage = null)
        }
    }

    fun onPaymentMethodChange(value: String) {
        _uiState.update {
            it.copy(paymentMethod = value, paymentMethodError = null, errorMessage = null)
        }
    }

    fun onExpenseTypeChange(committed: Boolean) {
        _uiState.update {
            it.copy(
                isCommitted = committed,
                isDiscretionary = !committed,
                expenseTypeError = null,
                errorMessage = null
            )
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value, errorMessage = null) }
    }

    fun saveRecurringPayment() {
        val payment = buildValidatedRecurringPayment() ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            recurringPaymentRepository.saveRecurringPayment(payment)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isAddPaymentVisible = false,
                            title = "",
                            category = "",
                            amount = "",
                            currency = CurrencyCode.LKR,
                            exchangeRateToLkr = "310",
                            frequency = RecurringFrequency.MONTHLY,
                            nextDueDate = "",
                            paymentMethod = "",
                            isCommitted = true,
                            isDiscretionary = false,
                            note = "",
                            titleError = null,
                            categoryError = null,
                            amountError = null,
                            exchangeRateError = null,
                            frequencyError = null,
                            nextDueDateError = null,
                            paymentMethodError = null,
                            expenseTypeError = null,
                            errorMessage = null,
                            successMessage = "Recurring payment added."
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = "Could not save recurring payment. Please try again."
                        )
                    }
                }
        }
    }

    fun deactivatePayment(paymentId: String) {
        val userId = recurringPaymentRepository.currentUserId
        if (userId == null) {
            _uiState.update { it.copy(shouldReturnToLogin = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, successMessage = null) }
            recurringPaymentRepository.deactivateRecurringPayment(userId, paymentId)
                .onSuccess {
                    _uiState.update { it.copy(successMessage = "Recurring payment paused.") }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(errorMessage = "Could not pause this payment. Please try again.")
                    }
                }
        }
    }

    private fun buildValidatedRecurringPayment(): RecurringPayment? {
        val state = _uiState.value
        val userId = recurringPaymentRepository.currentUserId
        if (userId == null) {
            _uiState.update { it.copy(shouldReturnToLogin = true) }
            return null
        }

        val amountResult = FinanceValidation.validatePositiveAmount(state.amount)
        val currencyResult = FinanceValidation.validateCurrency(state.currency)
        val exchangeRateResult = FinanceValidation.validateExchangeRate(
            currency = currencyResult.value ?: CurrencyCode.LKR,
            value = state.exchangeRateToLkr
        )
        val dueDate = parseDate(state.nextDueDate.trim())

        val titleError = if (state.title.isBlank()) "Title is required" else null
        val categoryResult = FinanceValidation.validateExpenseCategory(state.category)
        val categoryError = categoryResult.errorMessage
        val amountError = amountResult.errorMessage
        val exchangeRateError = currencyResult.errorMessage ?: exchangeRateResult.errorMessage
        val nextDueDateError = when {
            state.nextDueDate.isBlank() -> "Next due date is required"
            dueDate == null -> "Use YYYY-MM-DD, for example 2026-05-25"
            else -> null
        }
        val paymentMethodError = if (state.paymentMethod.isBlank()) "Payment method is required" else null
        val expenseTypeError = FinanceValidation.validateExpenseType(
            isCommitted = state.isCommitted,
            isDiscretionary = state.isDiscretionary
        ).errorMessage

        _uiState.update {
            it.copy(
                titleError = titleError,
                categoryError = categoryError,
                amountError = amountError,
                exchangeRateError = exchangeRateError,
                frequencyError = null,
                nextDueDateError = nextDueDateError,
                paymentMethodError = paymentMethodError,
                expenseTypeError = expenseTypeError,
                errorMessage = null,
                successMessage = null
            )
        }

        return if (
            titleError == null &&
            categoryError == null &&
            amountError == null &&
            exchangeRateError == null &&
            nextDueDateError == null &&
            paymentMethodError == null &&
            expenseTypeError == null &&
            dueDate != null
        ) {
            val safeAmount = FinanceCalculator.roundMoney(amountResult.value ?: 0.0)
            val safeExchangeRate = exchangeRateResult.value ?: 1.0
            val convertedAmountLkr = FinanceCalculator.convertToLkr(
                originalAmount = safeAmount,
                originalCurrency = state.currency,
                exchangeRateToLkr = safeExchangeRate
            )

            RecurringPayment(
                userId = userId,
                title = state.title.trim(),
                category = categoryResult.value.orEmpty(),
                originalAmount = safeAmount,
                originalCurrency = state.currency,
                exchangeRateToLkr = safeExchangeRate,
                convertedAmountLkr = convertedAmountLkr,
                frequency = state.frequency,
                nextDueDate = Timestamp(dueDate),
                paymentMethod = state.paymentMethod.trim(),
                isActive = true,
                isCommitted = state.isCommitted,
                isDiscretionary = state.isDiscretionary,
                isRecurring = true,
                autoCreateTransaction = false,
                note = state.note.trim()
            )
        } else {
            null
        }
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
