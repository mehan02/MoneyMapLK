package com.example.moneymaplk.presentation.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymaplk.data.repository.FirebaseGoalRepository
import com.example.moneymaplk.data.repository.FirebaseInvoiceRepository
import com.example.moneymaplk.data.repository.FirebaseRecurringPaymentRepository
import com.example.moneymaplk.data.repository.FirebaseTransactionRepository
import com.example.moneymaplk.data.repository.FirebaseUserRepository
import com.example.moneymaplk.data.repository.GoalRepository
import com.example.moneymaplk.data.repository.InvoiceRepository
import com.example.moneymaplk.data.repository.RecurringPaymentRepository
import com.example.moneymaplk.data.repository.TransactionRepository
import com.example.moneymaplk.data.repository.UserRepository
import com.example.moneymaplk.domain.calculation.FinanceCalculator
import com.example.moneymaplk.domain.model.IncomeSource
import com.example.moneymaplk.domain.model.Invoice
import com.example.moneymaplk.domain.model.InvoiceStatus
import com.example.moneymaplk.domain.model.RecurringPayment
import com.example.moneymaplk.domain.model.Transaction
import com.example.moneymaplk.domain.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

class ReportsViewModel(
    private val userRepository: UserRepository = FirebaseUserRepository(),
    private val transactionRepository: TransactionRepository = FirebaseTransactionRepository(),
    private val goalRepository: GoalRepository = FirebaseGoalRepository(),
    private val recurringPaymentRepository: RecurringPaymentRepository = FirebaseRecurringPaymentRepository(),
    private val invoiceRepository: InvoiceRepository = FirebaseInvoiceRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()
    private var reportsJob: Job? = null

    fun loadReports() {
        val userId = userRepository.currentUserId
        if (userId == null) {
            clearReportsJob()
            _uiState.value = ReportsUiState(shouldReturnToLogin = true)
            return
        }

        val state = _uiState.value
        if (reportsJob?.isActive == true && state.activeUserId == userId) return

        val selectedFilter = state.selectedFilter
        clearReportsJob()
        _uiState.value = ReportsUiState(
            isLoading = true,
            activeUserId = userId,
            selectedFilter = selectedFilter
        )

        reportsJob = combine(
            userRepository.observeUserProfile(userId),
            transactionRepository.observeTransactions(userId),
            goalRepository.observeGoals(userId),
            recurringPaymentRepository.observeRecurringPayments(userId),
            invoiceRepository.observeInvoices(userId)
        ) { profileResult, transactionResult, goalResult, recurringResult, invoiceResult ->
            profileResult.getOrThrow()
            goalResult.getOrThrow()
            ReportsSourceData(
                transactions = transactionResult.getOrThrow(),
                recurringPayments = recurringResult.getOrThrow(),
                invoices = invoiceResult.getOrThrow()
            )
        }
            .onEach { sourceData ->
                if (userRepository.currentUserId != userId) return@onEach

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        activeUserId = userId,
                        loadedUserId = userId,
                        report = buildReportSummary(
                            sourceData = sourceData,
                            filter = state.selectedFilter
                        ),
                        errorMessage = null
                    )
                }
            }
            .catch { throwable ->
                if (userRepository.currentUserId == userId) {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            activeUserId = userId,
                            errorMessage = throwable.message ?: "Could not load reports. Please try again."
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun retryReports() {
        clearReportsJob()
        loadReports()
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun resetSessionState() {
        clearReportsJob()
        _uiState.value = ReportsUiState(selectedFilter = _uiState.value.selectedFilter)
    }

    private fun clearReportsJob() {
        reportsJob?.cancel()
        reportsJob = null
    }

    fun onFilterSelected(filter: ReportsTimeFilter) {
        _uiState.update { state ->
            state.copy(selectedFilter = filter)
        }
        retryReports()
    }

    private fun buildReportSummary(
        sourceData: ReportsSourceData,
        filter: ReportsTimeFilter
    ): ReportsSummary {
        val transactions = sourceData.transactions
            .filter { transaction -> transaction.isInPeriod(filter) }
        val incomeTransactions = transactions.filter { transaction -> transaction.type == TransactionType.INCOME }
        val expenseTransactions = transactions.filter { transaction -> transaction.type == TransactionType.EXPENSE }
        val totalIncomeLkr = FinanceCalculator.roundMoney(
            incomeTransactions.sumOf { transaction -> transaction.convertedAmountLkr }
        )
        val totalExpensesLkr = FinanceCalculator.roundMoney(
            expenseTransactions.sumOf { transaction -> transaction.convertedAmountLkr }
        )
        val requiredSpendingLkr = expenseTransactions
            .filter { transaction -> transaction.isCommitted && !transaction.isDiscretionary }
            .sumOf { transaction -> transaction.convertedAmountLkr }
            .let(FinanceCalculator::roundMoney)
        val flexibleSpendingLkr = expenseTransactions
            .filter { transaction -> transaction.isDiscretionary && !transaction.isCommitted }
            .sumOf { transaction -> transaction.convertedAmountLkr }
            .let(FinanceCalculator::roundMoney)
        val incomeLeftRate = FinanceCalculator.calculateIncomeLeftRate(
            totalIncomeLkr = totalIncomeLkr,
            totalExpensesLkr = totalExpensesLkr
        )

        val incomeBySource = IncomeSource.entries.map { source ->
            val sourceAmountLkr = FinanceCalculator.roundMoney(
                incomeTransactions
                    .filter { transaction -> transaction.incomeSource == source }
                    .sumOf { transaction -> transaction.convertedAmountLkr }
            )
            ReportBreakdownItem(
                label = source.displayLabel(),
                amountLkr = sourceAmountLkr,
                sharePercentage = FinanceCalculator.calculateSharePercentage(
                    amountLkr = sourceAmountLkr,
                    totalLkr = totalIncomeLkr
                ),
                shareFraction = FinanceCalculator.calculateShareFraction(
                    amountLkr = sourceAmountLkr,
                    totalLkr = totalIncomeLkr
                )
            )
        }

        val expensesByCategory = expenseTransactions
            .groupBy { transaction -> transaction.category.ifBlank { "Uncategorized" } }
            .map { (category, categoryTransactions) ->
                val categoryAmountLkr = FinanceCalculator.roundMoney(
                    categoryTransactions.sumOf { transaction -> transaction.convertedAmountLkr }
                )
                ReportBreakdownItem(
                    label = category,
                    amountLkr = categoryAmountLkr,
                    sharePercentage = FinanceCalculator.calculateSharePercentage(
                        amountLkr = categoryAmountLkr,
                        totalLkr = totalExpensesLkr
                    ),
                    shareFraction = FinanceCalculator.calculateShareFraction(
                        amountLkr = categoryAmountLkr,
                        totalLkr = totalExpensesLkr
                    )
                )
            }
            .sortedByDescending { item -> item.amountLkr }

        val activeRecurringPayments = sourceData.recurringPayments.filter { payment -> payment.isActive }
        val estimatedMonthlyRecurringLkr = activeRecurringPayments
            .sumOf { payment ->
                FinanceCalculator.calculateMonthlyRecurringEstimate(
                    convertedAmountLkr = payment.convertedAmountLkr,
                    frequency = payment.frequency
                )
            }
            .let(FinanceCalculator::roundMoney)

        val unpaidFollowUps = sourceData.invoices.filter { invoice ->
            FinanceCalculator.calculateEffectiveFollowUpStatus(invoice) == InvoiceStatus.UNPAID
        }
        val overdueFollowUps = sourceData.invoices.filter { invoice ->
            FinanceCalculator.calculateEffectiveFollowUpStatus(invoice) == InvoiceStatus.OVERDUE
        }

        return ReportsSummary(
            totalIncomeLkr = totalIncomeLkr,
            totalExpensesLkr = totalExpensesLkr,
            netBalanceLkr = FinanceCalculator.roundMoney(totalIncomeLkr - totalExpensesLkr),
            incomeLeftRate = incomeLeftRate,
            incomeBySource = incomeBySource,
            expensesByCategory = expensesByCategory,
            requiredSpendingLkr = requiredSpendingLkr,
            flexibleSpendingLkr = flexibleSpendingLkr,
            requiredSpendingSharePercentage = FinanceCalculator.calculateSharePercentage(
                amountLkr = requiredSpendingLkr,
                totalLkr = totalExpensesLkr
            ),
            requiredSpendingShareFraction = FinanceCalculator.calculateShareFraction(
                amountLkr = requiredSpendingLkr,
                totalLkr = totalExpensesLkr
            ),
            flexibleSpendingSharePercentage = FinanceCalculator.calculateSharePercentage(
                amountLkr = flexibleSpendingLkr,
                totalLkr = totalExpensesLkr
            ),
            flexibleSpendingShareFraction = FinanceCalculator.calculateShareFraction(
                amountLkr = flexibleSpendingLkr,
                totalLkr = totalExpensesLkr
            ),
            activeRecurringCount = activeRecurringPayments.size,
            estimatedMonthlyRecurringLkr = estimatedMonthlyRecurringLkr,
            waitingFollowUpAmountLkr = FinanceCalculator.roundMoney(
                unpaidFollowUps.sumOf { invoice -> invoice.convertedAmountLkr }
            ),
            overdueFollowUpAmountLkr = FinanceCalculator.roundMoney(
                overdueFollowUps.sumOf { invoice -> invoice.convertedAmountLkr }
            ),
            insights = buildInsights(
                hasTransactions = transactions.isNotEmpty(),
                totalIncomeLkr = totalIncomeLkr,
                totalExpensesLkr = totalExpensesLkr,
                requiredSpendingLkr = requiredSpendingLkr,
                flexibleSpendingLkr = flexibleSpendingLkr,
                incomeLeftRate = incomeLeftRate
            ),
            hasTransactions = transactions.isNotEmpty()
        )
    }

    private fun buildInsights(
        hasTransactions: Boolean,
        totalIncomeLkr: Double,
        totalExpensesLkr: Double,
        requiredSpendingLkr: Double,
        flexibleSpendingLkr: Double,
        incomeLeftRate: Double
    ): List<String> {
        if (!hasTransactions) {
            return listOf("Add income and expenses to unlock reports.")
        }

        val insights = mutableListOf<String>()

        if (totalExpensesLkr > totalIncomeLkr) {
            insights.add("Your expenses are higher than your income for this period.")
        }

        val flexibleSpendingIncomeShare = FinanceCalculator.calculateSharePercentage(
            amountLkr = flexibleSpendingLkr,
            totalLkr = totalIncomeLkr
        )
        val flexibleSpendingUsesMoreThanHalfIncome = flexibleSpendingIncomeShare > 50.0
        val flexibleSpendingHigherThanRequired = flexibleSpendingLkr > requiredSpendingLkr &&
            flexibleSpendingLkr > 0.0

        if (flexibleSpendingUsesMoreThanHalfIncome) {
            insights.add("Flexible spending uses more than half of your income.")
        }

        if (flexibleSpendingHigherThanRequired) {
            insights.add("Flexible spending is higher than required spending.")
        }

        val hasMajorWarning = totalExpensesLkr > totalIncomeLkr ||
            flexibleSpendingUsesMoreThanHalfIncome ||
            (flexibleSpendingHigherThanRequired && flexibleSpendingIncomeShare >= 30.0)

        if (incomeLeftRate >= 20.0 && !hasMajorWarning) {
            insights.add("You kept a healthy share of your income after expenses.")
        }

        return insights.ifEmpty {
            listOf("Your income and spending are balanced for this period.")
        }
    }

    private fun Transaction.isInPeriod(filter: ReportsTimeFilter): Boolean {
        return when (filter) {
            ReportsTimeFilter.ALL_TIME -> true
            ReportsTimeFilter.THIS_MONTH -> monthId == currentMonthId()
            ReportsTimeFilter.LAST_MONTH -> monthId == lastMonthId()
        }
    }

    private fun currentMonthId(): String {
        return monthIdFor(0)
    }

    private fun lastMonthId(): String {
        return monthIdFor(-1)
    }

    private fun monthIdFor(offsetMonths: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MONTH, offsetMonths)
        return SimpleDateFormat("yyyy-MM", Locale.US).format(calendar.time)
    }

    private fun IncomeSource.displayLabel(): String {
        return when (this) {
            IncomeSource.SALARY -> "Salary"
            IncomeSource.FREELANCE -> "Freelance"
            IncomeSource.ADSENSE -> "AdSense"
            IncomeSource.CRYPTO -> "Crypto"
            IncomeSource.INVESTMENT -> "Investment"
            IncomeSource.REFUND -> "Refund"
            IncomeSource.OTHER -> "Other"
        }
    }

}

private data class ReportsSourceData(
    val transactions: List<Transaction>,
    val recurringPayments: List<RecurringPayment>,
    val invoices: List<Invoice>
)
