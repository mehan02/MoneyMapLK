package com.example.moneymaplk.presentation.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.moneymaplk.core.theme.MoneyMapAmber
import com.example.moneymaplk.core.theme.MoneyMapGreen
import com.example.moneymaplk.core.theme.MoneyMapRed
import com.example.moneymaplk.core.ui.AmountCard
import com.example.moneymaplk.core.ui.EmptyState
import com.example.moneymaplk.core.ui.ErrorState
import com.example.moneymaplk.core.ui.FeatureActionCard
import com.example.moneymaplk.core.ui.LoadingState
import com.example.moneymaplk.core.ui.SectionHeader
import com.example.moneymaplk.core.util.formatLkr
import com.example.moneymaplk.core.util.formatWholeNumber
import com.example.moneymaplk.core.util.formatWholePercent
import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.Transaction
import com.example.moneymaplk.domain.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    onAddTransactionClick: () -> Unit,
    onViewAllTransactionsClick: () -> Unit,
    onCreateGoalClick: () -> Unit,
    onRecurringPaymentsClick: () -> Unit,
    onInvoicesClick: () -> Unit,
    onRequireLogin: () -> Unit
) {
    val uiState by dashboardViewModel.uiState.collectAsState()
    val summary = uiState.summary.takeIf {
        uiState.activeUserId != null && uiState.loadedUserId == uiState.activeUserId
    }
    val errorMessage = uiState.errorMessage

    LaunchedEffect(Unit) {
        dashboardViewModel.loadDashboard()
    }

    LaunchedEffect(uiState.shouldReturnToLogin) {
        if (uiState.shouldReturnToLogin) {
            onRequireLogin()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            delay(5000)
            dashboardViewModel.clearErrorMessage()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            dashboardViewModel.clearErrorMessage()
        }
    }

    when {
        uiState.isLoading && summary == null -> {
            LoadingState(message = "Loading your money overview...")
        }

        summary != null -> {
            DashboardContent(
                summary = summary,
                errorMessage = uiState.errorMessage,
                onRetryClick = dashboardViewModel::retryDashboard,
                onAddTransactionClick = onAddTransactionClick,
                onViewAllTransactionsClick = onViewAllTransactionsClick,
                onCreateGoalClick = onCreateGoalClick,
                onRecurringPaymentsClick = onRecurringPaymentsClick,
                onInvoicesClick = onInvoicesClick
            )
        }

        errorMessage != null -> {
            ErrorState(
                title = "Could not load dashboard",
                message = errorMessage,
                actionText = "Try Again",
                onActionClick = dashboardViewModel::retryDashboard
            )
        }

        uiState.isProfileMissing -> {
            EmptyState(
                title = "Your dashboard is almost ready",
                message = "Complete your financial setup to see your money overview."
            )
        }

        else -> {
            EmptyState(
                title = "No dashboard data yet",
                message = "Add your first income or expense to start seeing your overview.",
                actionText = "Add Transaction",
                onActionClick = onAddTransactionClick
            )
        }
    }
}

@Composable
private fun DashboardContent(
    summary: DashboardSummary,
    errorMessage: String?,
    onRetryClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onViewAllTransactionsClick: () -> Unit,
    onCreateGoalClick: () -> Unit,
    onRecurringPaymentsClick: () -> Unit,
    onInvoicesClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DashboardHeader(
                displayName = summary.displayName,
                onAddTransactionClick = onAddTransactionClick
            )
        }

        if (errorMessage != null) {
            item {
                ErrorState(
                    title = "Dashboard needs a refresh",
                    message = errorMessage,
                    actionText = "Try Again",
                    onActionClick = onRetryClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SafeToSpendCard(summary = summary)
        }

        item {
            DashboardAmountCards(summary = summary)
        }

        item {
            FeaturedGoalCard(
                goal = summary.featuredGoal,
                onCreateGoalClick = onCreateGoalClick
            )
        }

        item {
            SpendingAwarenessCard(summary = summary)
        }

        item {
            SmartInsightCard(message = summary.smartInsight)
        }

        item {
            SectionHeader(
                title = "Recent Transactions",
                actionText = "View all",
                onActionClick = onViewAllTransactionsClick
            )
        }

        if (summary.recentTransactions.isEmpty()) {
            item {
                Text(
                    text = "Your latest income and expenses will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(summary.recentTransactions) { transaction ->
                RecentTransactionCard(transaction = transaction)
            }
        }

        item {
            SectionHeader(title = "More Actions")
        }

        item {
            FeatureActionCard(
                title = "Recurring Payments",
                description = "Review repeated bills and subscriptions.",
                label = "Open",
                onClick = onRecurringPaymentsClick
            )
        }

        item {
            FeatureActionCard(
                title = "Payment Follow-ups",
                description = "Track money you are expecting to receive.",
                label = "Open",
                onClick = onInvoicesClick
            )
        }
    }
}

@Composable
private fun DashboardHeader(
    displayName: String,
    onAddTransactionClick: () -> Unit
) {
    Column {
        Text(
            text = "Hello, $displayName",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Here’s your money overview",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onAddTransactionClick,
            modifier = Modifier.widthIn(min = 156.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Add Transaction")
        }
    }
}

@Composable
private fun DashboardAmountCards(summary: DashboardSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AmountCard(
            title = "Current available balance",
            amount = formatLkr(summary.currentSavingsLkr)
        )
        AmountCard(
            title = "This Month Income",
            amount = formatLkr(summary.monthlyIncomeLkr),
            accentColor = MoneyMapGreen
        )
        AmountCard(
            title = "This Month Expenses",
            amount = formatLkr(summary.monthlyExpensesLkr),
            accentColor = MoneyMapRed
        )
    }
}

@Composable
private fun SafeToSpendCard(summary: DashboardSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Safe-to-Spend",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = formatLkr(summary.safeToSpendLkr),
                style = MaterialTheme.typography.displaySmall,
                color = if (summary.rawSafeToSpendLkr <= 0.0) MoneyMapAmber else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = summary.safeToSpendHelperText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FeaturedGoalCard(
    goal: DashboardGoal?,
    onCreateGoalClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Featured Goal",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (goal == null) {
                Text(
                    text = "No active goal yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Create a goal to track the money you are setting aside.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onCreateGoalClick) {
                    Text(text = "Create a Goal")
                }
            } else {
                val progress = (goal.progressPercentage / 100.0).coerceIn(0.0, 1.0).toFloat()
                Text(
                    text = goal.name.ifBlank { "Savings Goal" },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${formatWholePercent(goal.progressPercentage)} complete",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MoneyMapGreen,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                GoalAmountRow(
                    label = "Saved",
                    amount = goal.savedAmountLkr
                )
                Spacer(modifier = Modifier.height(8.dp))
                GoalAmountRow(
                    label = "Target",
                    amount = goal.targetAmountLkr
                )
                Spacer(modifier = Modifier.height(8.dp))
                GoalAmountRow(
                    label = "Remaining",
                    amount = goal.remainingAmountLkr
                )
            }
        }
    }
}

@Composable
private fun GoalAmountRow(
    label: String,
    amount: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = formatLkr(amount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SpendingAwarenessCard(summary: DashboardSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Spending Awareness",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "A quick split of this month’s expenses.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SpendingValue(
                    label = "Required spending",
                    amount = summary.requiredSpendingLkr,
                    color = MoneyMapAmber
                )
                SpendingValue(
                    label = "Flexible spending",
                    amount = summary.flexibleSpendingLkr,
                    color = MoneyMapRed
                )
            }
        }
    }
}

@Composable
private fun SpendingValue(
    label: String,
    amount: Double,
    color: Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatLkr(amount),
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SmartInsightCard(message: String) {
    FeatureActionCard(
        title = "Smart Insight",
        description = message
    )
}

@Composable
private fun RecentTransactionCard(transaction: Transaction) {
    val isIncome = transaction.type == TransactionType.INCOME
    val amountPrefix = if (isIncome) "+" else "-"
    val amountColor = if (isIncome) MoneyMapGreen else MoneyMapRed
    val transactionIcon = if (isIncome) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown
    val originalAmountText = if (transaction.originalCurrency == CurrencyCode.USD) {
        "USD ${formatWholeNumber(transaction.originalAmount)}"
    } else {
        null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = transactionIcon,
                    contentDescription = if (isIncome) "Income" else "Expense",
                    tint = amountColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.title.ifBlank { "Untitled transaction" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${transaction.category.ifBlank { "Uncategorized" }} - ${formatDate(transaction)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$amountPrefix ${formatLkr(transaction.convertedAmountLkr)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = amountColor,
                    fontWeight = FontWeight.Bold
                )
            }
            originalAmountText?.let {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatDate(transaction: Transaction): String {
    return SimpleDateFormat("MMM dd", Locale.US).format(transaction.transactionDate.toDate())
}
