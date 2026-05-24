package com.example.moneymaplk.presentation.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.moneymaplk.core.theme.MoneyMapAmber
import com.example.moneymaplk.core.theme.MoneyMapGreen
import com.example.moneymaplk.core.theme.MoneyMapRed
import com.example.moneymaplk.core.ui.EmptyState
import com.example.moneymaplk.core.ui.ErrorState
import com.example.moneymaplk.core.ui.LoadingState
import com.example.moneymaplk.core.ui.SectionHeader
import com.example.moneymaplk.core.util.formatLkr
import com.example.moneymaplk.core.util.formatPercent
import kotlinx.coroutines.delay

@Composable
fun ReportsAnalyticsScreen(
    reportsViewModel: ReportsViewModel,
    onRequireLogin: () -> Unit
) {
    val uiState by reportsViewModel.uiState.collectAsState()
    val report = uiState.report.takeIf {
        uiState.activeUserId != null && uiState.loadedUserId == uiState.activeUserId
    }

    LaunchedEffect(Unit) {
        reportsViewModel.loadReports()
    }

    LaunchedEffect(uiState.shouldReturnToLogin) {
        if (uiState.shouldReturnToLogin) {
            onRequireLogin()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            delay(5000)
            reportsViewModel.clearErrorMessage()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            reportsViewModel.clearErrorMessage()
        }
    }

    when {
        uiState.isLoading && report == null -> {
            LoadingState(message = "Loading reports...")
        }

        uiState.errorMessage != null && report == null -> {
            uiState.errorMessage?.let { message ->
                ErrorState(
                    title = "Could not load reports",
                    message = message,
                    actionText = "Try Again",
                    onActionClick = reportsViewModel::retryReports
                )
            }
        }

        report != null -> {
            ReportsContent(
                uiState = uiState.copy(report = report),
                onFilterSelected = reportsViewModel::onFilterSelected,
                onRetryClick = reportsViewModel::retryReports
            )
        }

        else -> {
            EmptyState(
                title = "No reports yet",
                message = "Add income and expenses to start seeing reports."
            )
        }
    }
}

@Composable
private fun ReportsContent(
    uiState: ReportsUiState,
    onFilterSelected: (ReportsTimeFilter) -> Unit,
    onRetryClick: () -> Unit
) {
    val report = uiState.report ?: return

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ReportsHeader()
        }

        item {
            TimeFilterRow(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = onFilterSelected
            )
        }

        uiState.errorMessage?.let { message ->
            item {
                ErrorState(
                    title = "Reports need a refresh",
                    message = message,
                    actionText = "Try Again",
                    onActionClick = onRetryClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SummaryCards(report = report)
        }

        item {
            SectionHeader(title = "Income by Source")
        }

        item {
            BreakdownCard(
                items = report.incomeBySource,
                emptyMessage = "No income for this period.",
                barColor = MoneyMapGreen,
                shareContextLabel = "of income"
            )
        }

        item {
            SectionHeader(title = "Expenses by Category")
        }

        item {
            BreakdownCard(
                items = report.expensesByCategory,
                emptyMessage = "No expenses for this period.",
                barColor = MoneyMapRed,
                shareContextLabel = "of expenses"
            )
        }

        item {
            SpendingTypeCard(report = report)
        }

        if (report.activeRecurringCount > 0) {
            item {
                RecurringSummaryCard(report = report)
            }
        }

        if (report.waitingFollowUpAmountLkr > 0.0 || report.overdueFollowUpAmountLkr > 0.0) {
            item {
                FollowUpSummaryCard(report = report)
            }
        }

        item {
            SectionHeader(title = "Smart Insights")
        }

        items(report.insights) { insight ->
            InsightCard(message = insight)
        }
    }
}

@Composable
private fun ReportsHeader() {
    Column {
        Text(
            text = "Reports",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Understand where your money comes from and where it goes.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimeFilterRow(
    selectedFilter: ReportsTimeFilter,
    onFilterSelected: (ReportsTimeFilter) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportsTimeFilter.entries.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = { Text(text = filter.label()) }
            )
        }
    }
}

@Composable
private fun SummaryCards(report: ReportsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ReportAmountCard(
            title = "Total income",
            value = formatLkr(report.totalIncomeLkr),
            color = MoneyMapGreen
        )
        ReportAmountCard(
            title = "Total expenses",
            value = formatLkr(report.totalExpensesLkr),
            color = MoneyMapRed
        )
        ReportAmountCard(
            title = "Net balance",
            value = formatLkr(report.netBalanceLkr),
            color = if (report.netBalanceLkr >= 0.0) MoneyMapGreen else MoneyMapRed
        )
        ReportAmountCard(
            title = "Income left after expenses",
            value = formatPercent(report.incomeLeftRate),
            color = incomeLeftRateColor(report.incomeLeftRate),
            helperText = "This shows how much income remains after recorded expenses."
        )
    }
}

@Composable
private fun ReportAmountCard(
    title: String,
    value: String,
    color: Color,
    helperText: String? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
            helperText?.let { text ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BreakdownCard(
    items: List<ReportBreakdownItem>,
    emptyMessage: String,
    barColor: Color,
    shareContextLabel: String
) {
    val visibleItems = items.filter { item -> item.amountLkr > 0.0 }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (visibleItems.isEmpty()) {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                visibleItems.forEach { item ->
                    BreakdownRow(
                        item = item,
                        barColor = barColor,
                        shareContextLabel = shareContextLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    item: ReportBreakdownItem,
    barColor: Color,
    shareContextLabel: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${formatLkr(item.amountLkr)} - ${formatPercent(item.sharePercentage)} $shareContextLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { item.shareFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun SpendingTypeCard(report: ReportsSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Spending Type",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (report.totalExpensesLkr <= 0.0) {
                Text(
                    text = "No expenses for this period.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                SpendingShareRow(
                    label = "Required spending",
                    amountLkr = report.requiredSpendingLkr,
                    sharePercentage = report.requiredSpendingSharePercentage,
                    shareFraction = report.requiredSpendingShareFraction,
                    barColor = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(14.dp))
                SpendingShareRow(
                    label = "Flexible spending",
                    amountLkr = report.flexibleSpendingLkr,
                    sharePercentage = report.flexibleSpendingSharePercentage,
                    shareFraction = report.flexibleSpendingShareFraction,
                    barColor = MoneyMapAmber
                )
            }
        }
    }
}

@Composable
private fun SpendingShareRow(
    label: String,
    amountLkr: Double,
    sharePercentage: Double,
    shareFraction: Float,
    barColor: Color
) {
    Column {
        ReportValueRow(
            label = label,
            value = "${formatLkr(amountLkr)} - ${formatPercent(sharePercentage)} of expenses"
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { shareFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun RecurringSummaryCard(report: ReportsSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Recurring Payments",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            ReportValueRow(label = "Active monthly commitments", value = report.activeRecurringCount.toString())
            Spacer(modifier = Modifier.height(8.dp))
            ReportValueRow(label = "Estimated monthly amount", value = formatLkr(report.estimatedMonthlyRecurringLkr))
        }
    }
}

@Composable
private fun FollowUpSummaryCard(report: ReportsSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Payment Follow-ups",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            ReportValueRow(label = "Waiting amount", value = formatLkr(report.waitingFollowUpAmountLkr))
            Spacer(modifier = Modifier.height(8.dp))
            ReportValueRow(label = "Overdue amount", value = formatLkr(report.overdueFollowUpAmountLkr))
        }
    }
}

@Composable
private fun ReportValueRow(
    label: String,
    value: String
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
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun InsightCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun ReportsTimeFilter.label(): String {
    return when (this) {
        ReportsTimeFilter.THIS_MONTH -> "This Month"
        ReportsTimeFilter.LAST_MONTH -> "Last Month"
        ReportsTimeFilter.ALL_TIME -> "All Time"
    }
}

private fun incomeLeftRateColor(value: Double): Color {
    return when {
        value < 0.0 -> MoneyMapRed
        value >= 20.0 -> MoneyMapGreen
        else -> MoneyMapAmber
    }
}
