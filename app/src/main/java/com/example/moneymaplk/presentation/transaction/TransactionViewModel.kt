package com.example.moneymaplk.presentation.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymaplk.data.repository.FirebaseTransactionRepository
import com.example.moneymaplk.data.repository.TransactionRepository
import com.example.moneymaplk.domain.calculation.FinanceCalculator
import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.FinanceCategories
import com.example.moneymaplk.domain.model.Transaction
import com.example.moneymaplk.domain.model.TransactionType
import com.example.moneymaplk.domain.validation.FinanceValidation
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TransactionViewModel(
    private val transactionRepository: TransactionRepository = FirebaseTransactionRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionUiState())
    val uiState: StateFlow<TransactionUiState> = _uiState.asStateFlow()
    private val _listUiState = MutableStateFlow(TransactionListUiState())
    val listUiState: StateFlow<TransactionListUiState> = _listUiState.asStateFlow()
    private var transactionListenerJob: Job? = null

    fun loadTransactions() {
        val userId = transactionRepository.currentUserId
        if (userId == null) {
            _listUiState.update {
                it.copy(
                    isLoading = false,
                    shouldReturnToLogin = true,
                    errorMessage = null
                )
            }
            return
        }

        if (transactionListenerJob != null) return

        _listUiState.update {
            it.copy(isLoading = true, errorMessage = null, shouldReturnToLogin = false)
        }
        transactionListenerJob = transactionRepository.observeTransactions(userId)
            .onEach { result ->
                result
                    .onSuccess { transactions ->
                        _listUiState.update { state ->
                            val sortedTransactions = sortNewestFirst(transactions)
                            state.copy(
                                isLoading = false,
                                transactions = sortedTransactions,
                                visibleTransactions = filterTransactions(
                                    transactions = sortedTransactions,
                                    filter = state.selectedFilter
                                ),
                                errorMessage = null
                            )
                        }
                    }
                    .onFailure { throwable ->
                        _listUiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = throwable.message ?: "Could not load transactions."
                            )
                        }
                    }
            }
            .catch { throwable ->
                _listUiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Could not load transactions."
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun retryLoadTransactions() {
        transactionListenerJob?.cancel()
        transactionListenerJob = null
        loadTransactions()
    }

    fun resetSessionState() {
        transactionListenerJob?.cancel()
        transactionListenerJob = null
        _uiState.value = TransactionUiState()
        _listUiState.value = TransactionListUiState()
    }

    fun onTransactionFilterChange(filter: TransactionFilter) {
        _listUiState.update { state ->
            state.copy(
                selectedFilter = filter,
                visibleTransactions = filterTransactions(
                    transactions = state.transactions,
                    filter = filter
                )
            )
        }
    }

    fun onTypeChange(type: TransactionType) {
        _uiState.update {
            val category = it.category.takeIf { currentCategory ->
                isCategoryValidForType(
                    category = currentCategory,
                    type = type
                )
            }.orEmpty()
            it.copy(
                type = type,
                category = category,
                incomeSource = if (type == TransactionType.INCOME) {
                    FinanceCategories.incomeSourceForCategory(category)
                } else {
                    null
                },
                categoryError = null,
                incomeSourceError = null,
                spendingBehaviorError = null,
                errorMessage = null,
                isCommitted = if (type == TransactionType.INCOME) false else it.isCommitted,
                isDiscretionary = if (type == TransactionType.INCOME) false else it.isDiscretionary
            )
        }
    }

    fun onAmountChange(value: String) {
        _uiState.update { it.copy(amount = value, amountError = null, errorMessage = null) }
    }

    fun onCurrencyChange(currency: CurrencyCode) {
        _uiState.update { it.copy(currency = currency, exchangeRateError = null, errorMessage = null) }
    }

    fun onExchangeRateChange(value: String) {
        _uiState.update {
            it.copy(exchangeRateToLkr = value, exchangeRateError = null, errorMessage = null)
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = null, errorMessage = null) }
    }

    fun onCategoryChange(value: String) {
        _uiState.update {
            it.copy(
                category = value,
                incomeSource = if (it.type == TransactionType.INCOME) {
                    FinanceCategories.incomeSourceForCategory(value)
                } else {
                    null
                },
                categoryError = null,
                incomeSourceError = null,
                errorMessage = null
            )
        }
    }

    fun onSpendingBehaviorChange(committed: Boolean) {
        _uiState.update {
            it.copy(
                isCommitted = committed,
                isDiscretionary = !committed,
                spendingBehaviorError = null,
                errorMessage = null
            )
        }
    }

    fun onPaymentMethodChange(value: String) {
        _uiState.update {
            it.copy(paymentMethod = value, paymentMethodError = null, errorMessage = null)
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value, errorMessage = null) }
    }

    fun saveTransaction() {
        val transaction = buildValidatedTransaction() ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            transactionRepository.saveTransaction(transaction)
                .onSuccess {
                    resetFormAfterSave()
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = throwable.message ?: "Could not save transaction."
                        )
                    }
                }
        }
    }

    fun clearSaveSuccess() {
        _uiState.update { it.copy(saveSuccess = false) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearListErrorMessage() {
        _listUiState.update { it.copy(errorMessage = null) }
    }

    private fun buildValidatedTransaction(): Transaction? {
        val state = _uiState.value
        val userId = transactionRepository.currentUserId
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
        val categoryResult = FinanceValidation.validateTransactionCategory(
            type = state.type,
            category = state.category
        )
        val selectedIncomeSource = if (state.type == TransactionType.INCOME) {
            FinanceCategories.incomeSourceForCategory(categoryResult.value ?: state.category)
        } else {
            null
        }

        val amountError = amountResult.errorMessage
        val exchangeRateError = currencyResult.errorMessage ?: exchangeRateResult.errorMessage
        val titleError = if (state.title.isBlank()) "Title is required" else null
        val categoryError = categoryResult.errorMessage
        val incomeSourceError = if (
            state.type == TransactionType.INCOME &&
            categoryError == null &&
            selectedIncomeSource == null
        ) {
            "Select a category."
        } else {
            null
        }
        val spendingBehaviorError = if (state.type == TransactionType.EXPENSE) {
            FinanceValidation.validateExpenseType(
                isCommitted = state.isCommitted,
                isDiscretionary = state.isDiscretionary
            ).errorMessage
        } else {
            null
        }
        val paymentMethodError = if (state.paymentMethod.isBlank()) {
            "Payment method is required"
        } else {
            null
        }

        _uiState.update {
            it.copy(
                amountError = amountError,
                exchangeRateError = exchangeRateError,
                titleError = titleError,
                categoryError = categoryError,
                incomeSourceError = incomeSourceError,
                spendingBehaviorError = spendingBehaviorError,
                paymentMethodError = paymentMethodError,
                errorMessage = null
            )
        }

        return if (
            amountError == null &&
            exchangeRateError == null &&
            titleError == null &&
            categoryError == null &&
            incomeSourceError == null &&
            spendingBehaviorError == null &&
            paymentMethodError == null
        ) {
            val safeAmount = FinanceCalculator.roundMoney(amountResult.value ?: 0.0)
            val safeExchangeRate = exchangeRateResult.value ?: 1.0
            val convertedAmountLkr = FinanceCalculator.convertToLkr(
                originalAmount = safeAmount,
                originalCurrency = state.currency,
                exchangeRateToLkr = safeExchangeRate
            )
            val transactionDate = Timestamp.now()

            Transaction(
                userId = userId,
                type = state.type,
                title = state.title.trim(),
                category = categoryResult.value.orEmpty(),
                incomeSource = selectedIncomeSource,
                originalAmount = safeAmount,
                originalCurrency = state.currency,
                exchangeRateToLkr = safeExchangeRate,
                convertedAmountLkr = convertedAmountLkr,
                transactionDate = transactionDate,
                monthId = monthIdFor(transactionDate),
                paymentMethod = state.paymentMethod.trim(),
                note = state.note.trim(),
                isCommitted = state.type == TransactionType.EXPENSE && state.isCommitted,
                isDiscretionary = state.type == TransactionType.EXPENSE && state.isDiscretionary
            )
        } else {
            null
        }
    }

    private fun isCategoryValidForType(
        category: String,
        type: TransactionType
    ): Boolean {
        return when (type) {
            TransactionType.INCOME -> FinanceCategories.isValidIncomeCategory(category)
            TransactionType.EXPENSE -> FinanceCategories.isValidExpenseCategory(category)
        }
    }

    private fun resetFormAfterSave() {
        _uiState.update {
            TransactionUiState(
                saveSuccess = true,
                shouldReturnToLogin = it.shouldReturnToLogin
            )
        }
    }

    private fun monthIdFor(timestamp: Timestamp): String {
        return SimpleDateFormat("yyyy-MM", Locale.US).format(timestamp.toDate())
    }

    private fun sortNewestFirst(transactions: List<Transaction>): List<Transaction> {
        return transactions.sortedByDescending { transaction ->
            transaction.transactionDate.toDate().time
        }
    }

    private fun filterTransactions(
        transactions: List<Transaction>,
        filter: TransactionFilter
    ): List<Transaction> {
        return when (filter) {
            TransactionFilter.ALL -> transactions
            TransactionFilter.INCOME -> transactions.filter { it.type == TransactionType.INCOME }
            TransactionFilter.EXPENSE -> transactions.filter { it.type == TransactionType.EXPENSE }
        }
    }

}
