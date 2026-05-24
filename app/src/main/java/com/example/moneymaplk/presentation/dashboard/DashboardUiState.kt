package com.example.moneymaplk.presentation.dashboard

import com.example.moneymaplk.domain.model.Transaction

data class DashboardUiState(
    val isLoading: Boolean = false,
    val activeUserId: String? = null,
    val loadedUserId: String? = null,
    val summary: DashboardSummary? = null,
    val errorMessage: String? = null,
    val isProfileMissing: Boolean = false,
    val shouldReturnToLogin: Boolean = false
)

data class DashboardSummary(
    val displayName: String,
    val currentSavingsLkr: Double,
    val monthlyIncomeLkr: Double,
    val monthlyExpensesLkr: Double,
    val safeToSpendLkr: Double,
    val rawSafeToSpendLkr: Double,
    val safeToSpendHelperText: String,
    val upcomingRequiredRecurringPaymentsLkr: Double,
    val featuredGoal: DashboardGoal?,
    val recentTransactions: List<Transaction>,
    val requiredSpendingLkr: Double,
    val flexibleSpendingLkr: Double,
    val smartInsight: String
)

data class DashboardGoal(
    val name: String,
    val targetAmountLkr: Double,
    val savedAmountLkr: Double,
    val remainingAmountLkr: Double,
    val progressPercentage: Double
)
