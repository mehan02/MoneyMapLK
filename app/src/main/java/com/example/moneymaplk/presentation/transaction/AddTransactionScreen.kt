package com.example.moneymaplk.presentation.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.moneymaplk.core.ui.ErrorState
import com.example.moneymaplk.core.ui.MoneyMapDropdownField
import com.example.moneymaplk.core.ui.MoneyMapPrimaryButton
import com.example.moneymaplk.core.ui.MoneyMapSecondaryButton
import com.example.moneymaplk.core.ui.MoneyMapTextField
import com.example.moneymaplk.core.ui.MoneyMapTopBar
import com.example.moneymaplk.core.ui.SectionHeader
import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.FinanceCategories
import com.example.moneymaplk.domain.model.TransactionType
import kotlinx.coroutines.delay

@Composable
fun AddTransactionScreen(
    transactionViewModel: TransactionViewModel,
    onSaved: () -> Unit,
    onBackClick: () -> Unit,
    onRequireLogin: () -> Unit
) {
    val uiState by transactionViewModel.uiState.collectAsState()

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            transactionViewModel.clearSaveSuccess()
            onSaved()
        }
    }

    LaunchedEffect(uiState.shouldReturnToLogin) {
        if (uiState.shouldReturnToLogin) {
            onRequireLogin()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            delay(5000)
            transactionViewModel.clearErrorMessage()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            transactionViewModel.clearSaveSuccess()
            transactionViewModel.clearErrorMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        MoneyMapTopBar(
            title = "Add Transaction",
            showBackButton = true,
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Record income or spending for your MoneyMap LK timeline.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(title = "Transaction Type")
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceChip(
                    label = "Income",
                    selected = uiState.type == TransactionType.INCOME,
                    enabled = !uiState.isSaving,
                    onClick = { transactionViewModel.onTypeChange(TransactionType.INCOME) }
                )
                ChoiceChip(
                    label = "Expense",
                    selected = uiState.type == TransactionType.EXPENSE,
                    enabled = !uiState.isSaving,
                    onClick = { transactionViewModel.onTypeChange(TransactionType.EXPENSE) }
                )
            }

        Spacer(modifier = Modifier.height(24.dp))
        SectionHeader(title = "Amount")
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceChip(
                label = "LKR",
                selected = uiState.currency == CurrencyCode.LKR,
                enabled = !uiState.isSaving,
                onClick = { transactionViewModel.onCurrencyChange(CurrencyCode.LKR) }
            )
            ChoiceChip(
                label = "USD",
                selected = uiState.currency == CurrencyCode.USD,
                enabled = !uiState.isSaving,
                onClick = { transactionViewModel.onCurrencyChange(CurrencyCode.USD) }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (uiState.currency == CurrencyCode.USD) {
            MoneyMapTextField(
                value = uiState.exchangeRateToLkr,
                onValueChange = transactionViewModel::onExchangeRateChange,
                label = "Exchange rate to LKR",
                errorText = uiState.exchangeRateError,
                keyboardType = KeyboardType.Decimal
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        MoneyMapTextField(
            value = uiState.amount,
            onValueChange = transactionViewModel::onAmountChange,
            label = "Amount in ${uiState.currency.name}",
            errorText = uiState.amountError,
            keyboardType = KeyboardType.Decimal
        )

        Spacer(modifier = Modifier.height(24.dp))
        SectionHeader(title = "Details")
        Spacer(modifier = Modifier.height(12.dp))
        MoneyMapTextField(
            value = uiState.title,
            onValueChange = transactionViewModel::onTitleChange,
            label = "Title",
            errorText = uiState.titleError
        )
        Spacer(modifier = Modifier.height(12.dp))
        MoneyMapDropdownField(
            label = if (uiState.type == TransactionType.INCOME) {
                "Income category"
            } else {
                "Expense category"
            },
            selectedValue = uiState.category,
            options = if (uiState.type == TransactionType.INCOME) {
                FinanceCategories.incomeCategories
            } else {
                FinanceCategories.expenseCategories
            },
            onOptionSelected = transactionViewModel::onCategoryChange,
            placeholder = "Select category",
            errorText = uiState.categoryError,
            enabled = !uiState.isSaving
        )

        if (uiState.type == TransactionType.INCOME) {
            uiState.incomeSourceError?.let { error ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(title = "Spending Behavior")
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoiceChip(
                    label = "Committed",
                    selected = uiState.isCommitted,
                    enabled = !uiState.isSaving,
                    onClick = { transactionViewModel.onSpendingBehaviorChange(committed = true) }
                )
                ChoiceChip(
                    label = "Discretionary",
                    selected = uiState.isDiscretionary,
                    enabled = !uiState.isSaving,
                    onClick = { transactionViewModel.onSpendingBehaviorChange(committed = false) }
                )
            }
            uiState.spendingBehaviorError?.let { error ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        SectionHeader(title = "Payment Method")
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            paymentMethods.forEach { paymentMethod ->
                FilterChip(
                    selected = uiState.paymentMethod == paymentMethod,
                    onClick = { transactionViewModel.onPaymentMethodChange(paymentMethod) },
                    enabled = !uiState.isSaving,
                    label = { Text(text = paymentMethod) }
                )
            }
        }
        uiState.paymentMethodError?.let { error ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        MoneyMapTextField(
            value = uiState.note,
            onValueChange = transactionViewModel::onNoteChange,
            label = "Note",
            placeholder = "Optional",
            singleLine = false
        )

        uiState.errorMessage?.let { message ->
            Spacer(modifier = Modifier.height(16.dp))
            ErrorState(
                title = "Transaction failed",
                message = message
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        MoneyMapPrimaryButton(
            text = if (uiState.isSaving) "Saving transaction..." else "Save Transaction",
            onClick = transactionViewModel::saveTransaction,
            enabled = !uiState.isSaving
        )
        Spacer(modifier = Modifier.height(12.dp))
        MoneyMapSecondaryButton(
            text = "Cancel",
            onClick = onBackClick,
            enabled = !uiState.isSaving
        )
        Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(text = label) }
    )
}

private val paymentMethods = listOf(
    "Cash",
    "Bank Transfer",
    "Card",
    "Wallet",
    "Crypto Wallet",
    "Other"
)
