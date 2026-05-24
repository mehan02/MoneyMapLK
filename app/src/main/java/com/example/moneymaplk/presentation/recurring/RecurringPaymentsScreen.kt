package com.example.moneymaplk.presentation.recurring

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.moneymaplk.core.theme.MoneyMapGreen
import com.example.moneymaplk.core.theme.MoneyMapRed
import com.example.moneymaplk.core.ui.EmptyState
import com.example.moneymaplk.core.ui.ErrorState
import com.example.moneymaplk.core.ui.LoadingState
import com.example.moneymaplk.core.ui.MoneyMapDropdownField
import com.example.moneymaplk.core.ui.MoneyMapPrimaryButton
import com.example.moneymaplk.core.ui.MoneyMapSecondaryButton
import com.example.moneymaplk.core.ui.MoneyMapTextField
import com.example.moneymaplk.core.ui.MoneyMapTopBar
import com.example.moneymaplk.core.util.formatLkr
import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.FinanceCategories
import com.example.moneymaplk.domain.model.RecurringFrequency
import com.example.moneymaplk.domain.model.RecurringPayment
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringPaymentsScreen(
    recurringPaymentViewModel: RecurringPaymentViewModel,
    onBackClick: () -> Unit,
    onRequireLogin: () -> Unit
) {
    val uiState by recurringPaymentViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        recurringPaymentViewModel.loadRecurringPayments()
    }

    LaunchedEffect(uiState.shouldReturnToLogin) {
        if (uiState.shouldReturnToLogin) {
            onRequireLogin()
        }
    }

    LaunchedEffect(uiState.successMessage) {
        if (uiState.successMessage != null) {
            delay(4000)
            recurringPaymentViewModel.clearSuccessMessage()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            delay(5000)
            recurringPaymentViewModel.clearErrorMessage()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recurringPaymentViewModel.clearSuccessMessage()
            recurringPaymentViewModel.clearErrorMessage()
        }
    }

    if (uiState.isAddPaymentVisible) {
        AddPaymentSheet(
            uiState = uiState,
            onDismiss = recurringPaymentViewModel::hideAddPaymentForm,
            onTitleChange = recurringPaymentViewModel::onTitleChange,
            onCategoryChange = recurringPaymentViewModel::onCategoryChange,
            onAmountChange = recurringPaymentViewModel::onAmountChange,
            onCurrencyChange = recurringPaymentViewModel::onCurrencyChange,
            onExchangeRateChange = recurringPaymentViewModel::onExchangeRateChange,
            onFrequencyChange = recurringPaymentViewModel::onFrequencyChange,
            onNextDueDateChange = recurringPaymentViewModel::onNextDueDateChange,
            onPaymentMethodChange = recurringPaymentViewModel::onPaymentMethodChange,
            onExpenseTypeChange = recurringPaymentViewModel::onExpenseTypeChange,
            onNoteChange = recurringPaymentViewModel::onNoteChange,
            onSaveClick = recurringPaymentViewModel::saveRecurringPayment
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MoneyMapTopBar(
            title = "Recurring Payments",
            showBackButton = true,
            onBackClick = onBackClick
        )
        RecurringPaymentContent(
            uiState = uiState,
            onAddPaymentClick = recurringPaymentViewModel::showAddPaymentForm,
            onPauseClick = recurringPaymentViewModel::deactivatePayment,
            onRetryClick = recurringPaymentViewModel::retryRecurringPayments,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RecurringPaymentContent(
    uiState: RecurringPaymentUiState,
    onAddPaymentClick: () -> Unit,
    onPauseClick: (String) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        HeaderRow(onAddPaymentClick = onAddPaymentClick)
        Spacer(modifier = Modifier.height(16.dp))

        when {
            uiState.isLoading && uiState.activePayments.isEmpty() -> {
                LoadingState(
                    message = "Loading recurring payments...",
                    modifier = Modifier.weight(1f)
                )
            }

            uiState.activePayments.isEmpty() && uiState.errorMessage != null -> {
                uiState.errorMessage?.let { message ->
                    ErrorState(
                        title = "Could not load recurring payments",
                        message = message,
                        actionText = "Try Again",
                        onActionClick = onRetryClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    uiState.errorMessage?.let { message ->
                        item {
                            ErrorState(
                                title = "Something went wrong",
                                message = message,
                                actionText = "Try Again",
                                onActionClick = onRetryClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    uiState.successMessage?.let { message ->
                        item {
                            StatusCard(message = message)
                        }
                    }

                    item {
                        RecurringSummaryCard(uiState = uiState)
                    }

                    if (uiState.activePayments.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No recurring payments yet",
                                message = "Add subscriptions, bills, or planned monthly costs to see them here.",
                                actionText = "Add Payment",
                                onActionClick = onAddPaymentClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        items(
                            items = uiState.activePayments,
                            key = { payment -> payment.paymentId }
                        ) { payment ->
                            RecurringPaymentCard(
                                payment = payment,
                                onPauseClick = { onPauseClick(payment.paymentId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderRow(onAddPaymentClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Recurring Payments",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Keep track of repeated bills and subscriptions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Button(onClick = onAddPaymentClick) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Add Payment")
        }
    }
}

@Composable
private fun RecurringSummaryCard(uiState: RecurringPaymentUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Total monthly commitments",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatLkr(uiState.totalMonthlyCommitmentsLkr),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${uiState.activePayments.size} active payment${if (uiState.activePayments.size == 1) "" else "s"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecurringPaymentCard(
    payment: RecurringPayment,
    onPauseClick: () -> Unit
) {
    val typeLabel = if (payment.isCommitted) "Required" else "Flexible"
    val typeColor = if (payment.isCommitted) MoneyMapRed else MoneyMapGreen

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payment.title.ifBlank { "Recurring payment" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = payment.category.ifBlank { "Uncategorized" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatLkr(payment.convertedAmountLkr),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            PaymentInfoRow(label = "Frequency", value = payment.frequency.name.lowercase().replaceFirstChar { it.titlecase() })
            Spacer(modifier = Modifier.height(6.dp))
            PaymentInfoRow(label = "Next due date", value = formatDate(payment.nextDueDate.toDate()))
            Spacer(modifier = Modifier.height(6.dp))
            PaymentInfoRow(label = "Payment method", value = payment.paymentMethod.ifBlank { "Not set" })
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = typeColor,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onPauseClick) {
                    Text(text = "Pause")
                }
            }
            if (payment.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = payment.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PaymentInfoRow(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPaymentSheet(
    uiState: RecurringPaymentUiState,
    onDismiss: () -> Unit,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCurrencyChange: (CurrencyCode) -> Unit,
    onExchangeRateChange: (String) -> Unit,
    onFrequencyChange: (RecurringFrequency) -> Unit,
    onNextDueDateChange: (String) -> Unit,
    onPaymentMethodChange: (String) -> Unit,
    onExpenseTypeChange: (Boolean) -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveClick: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Text(
                    text = "Add Payment",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            uiState.errorMessage?.let { message ->
                item {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            item {
                MoneyMapTextField(
                    value = uiState.title,
                    onValueChange = onTitleChange,
                    label = "Title",
                    placeholder = "Netflix",
                    errorText = uiState.titleError
                )
            }
            item {
                MoneyMapDropdownField(
                    label = "Payment category",
                    selectedValue = uiState.category,
                    options = FinanceCategories.expenseCategories,
                    onOptionSelected = onCategoryChange,
                    placeholder = "Select category",
                    errorText = uiState.categoryError,
                    enabled = !uiState.isSaving
                )
            }
            item {
                MoneyMapTextField(
                    value = uiState.amount,
                    onValueChange = onAmountChange,
                    label = "Amount",
                    placeholder = "5000",
                    errorText = uiState.amountError,
                    keyboardType = KeyboardType.Decimal
                )
            }
            item {
                OptionSection(title = "Currency") {
                    CurrencyCode.entries.forEach { currency ->
                        FilterChip(
                            selected = uiState.currency == currency,
                            onClick = { onCurrencyChange(currency) },
                            label = { Text(text = currency.name) }
                        )
                    }
                }
            }
            if (uiState.currency == CurrencyCode.USD) {
                item {
                    MoneyMapTextField(
                        value = uiState.exchangeRateToLkr,
                        onValueChange = onExchangeRateChange,
                        label = "Exchange rate to LKR",
                        placeholder = "310",
                        errorText = uiState.exchangeRateError,
                        keyboardType = KeyboardType.Decimal
                    )
                }
            }
            item {
                OptionSection(title = "Frequency") {
                    RecurringFrequency.entries.forEach { frequency ->
                        FilterChip(
                            selected = uiState.frequency == frequency,
                            onClick = { onFrequencyChange(frequency) },
                            label = { Text(text = frequency.name) }
                        )
                    }
                }
                uiState.frequencyError?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            item {
                MoneyMapTextField(
                    value = uiState.nextDueDate,
                    onValueChange = onNextDueDateChange,
                    label = "Next due date",
                    placeholder = "2026-05-25",
                    errorText = uiState.nextDueDateError
                )
            }
            item {
                MoneyMapTextField(
                    value = uiState.paymentMethod,
                    onValueChange = onPaymentMethodChange,
                    label = "Payment method",
                    placeholder = "Card",
                    errorText = uiState.paymentMethodError
                )
            }
            item {
                OptionSection(title = "Expense type") {
                    FilterChip(
                        selected = uiState.isCommitted,
                        onClick = { onExpenseTypeChange(true) },
                        label = { Text(text = "Required") }
                    )
                    FilterChip(
                        selected = uiState.isDiscretionary,
                        onClick = { onExpenseTypeChange(false) },
                        label = { Text(text = "Flexible") }
                    )
                }
                uiState.expenseTypeError?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            item {
                MoneyMapTextField(
                    value = uiState.note,
                    onValueChange = onNoteChange,
                    label = "Note",
                    placeholder = "Optional",
                    singleLine = false
                )
            }
            item {
                MoneyMapPrimaryButton(
                    text = if (uiState.isSaving) "Saving..." else "Save Payment",
                    onClick = onSaveClick,
                    enabled = !uiState.isSaving
                )
            }
            item {
                MoneyMapSecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    enabled = !uiState.isSaving
                )
            }
        }
    }
}

@Composable
private fun OptionSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
private fun StatusCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MoneyMapGreen,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatDate(date: java.util.Date): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(date)
}
