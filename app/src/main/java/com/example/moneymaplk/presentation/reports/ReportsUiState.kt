package com.example.moneymaplk.presentation.reports

data class ReportsUiState(
    val isLoading: Boolean = false,
    val activeUserId: String? = null,
    val loadedUserId: String? = null,
    val selectedFilter: ReportsTimeFilter = ReportsTimeFilter.THIS_MONTH,
    val report: ReportsSummary? = null,
    val errorMessage: String? = null,
    val shouldReturnToLogin: Boolean = false
)

enum class ReportsTimeFilter {
    THIS_MONTH,
    LAST_MONTH,
    ALL_TIME
}

data class ReportsSummary(
    val totalIncomeLkr: Double,
    val totalExpensesLkr: Double,
    val netBalanceLkr: Double,
    val incomeLeftRate: Double,
    val incomeBySource: List<ReportBreakdownItem>,
    val expensesByCategory: List<ReportBreakdownItem>,
    val requiredSpendingLkr: Double,
    val flexibleSpendingLkr: Double,
    val requiredSpendingSharePercentage: Double,
    val requiredSpendingShareFraction: Float,
    val flexibleSpendingSharePercentage: Double,
    val flexibleSpendingShareFraction: Float,
    val activeRecurringCount: Int,
    val estimatedMonthlyRecurringLkr: Double,
    val waitingFollowUpAmountLkr: Double,
    val overdueFollowUpAmountLkr: Double,
    val insights: List<String>,
    val hasTransactions: Boolean
)

data class ReportBreakdownItem(
    val label: String,
    val amountLkr: Double,
    val sharePercentage: Double,
    val shareFraction: Float
)
