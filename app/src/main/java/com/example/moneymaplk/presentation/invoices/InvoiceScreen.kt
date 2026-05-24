package com.example.moneymaplk.presentation.invoices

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
import com.example.moneymaplk.core.theme.MoneyMapAmber
import com.example.moneymaplk.core.theme.MoneyMapGreen
import com.example.moneymaplk.core.theme.MoneyMapRed
import com.example.moneymaplk.core.ui.EmptyState
import com.example.moneymaplk.core.ui.ErrorState
import com.example.moneymaplk.core.ui.LoadingState
import com.example.moneymaplk.core.ui.MoneyMapPrimaryButton
import com.example.moneymaplk.core.ui.MoneyMapSecondaryButton
import com.example.moneymaplk.core.ui.MoneyMapTextField
import com.example.moneymaplk.core.ui.MoneyMapTopBar
import com.example.moneymaplk.core.util.formatLkr
import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.Invoice
import com.example.moneymaplk.domain.model.InvoiceStatus
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreen(
    invoiceViewModel: InvoiceViewModel,
    onBackClick: () -> Unit,
    onRequireLogin: () -> Unit
) {
    val uiState by invoiceViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        invoiceViewModel.loadFollowUps()
    }

    LaunchedEffect(uiState.shouldReturnToLogin) {
        if (uiState.shouldReturnToLogin) {
            onRequireLogin()
        }
    }

    LaunchedEffect(uiState.successMessage) {
        if (uiState.successMessage != null) {
            delay(4000)
            invoiceViewModel.clearSuccessMessage()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            delay(5000)
            invoiceViewModel.clearErrorMessage()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            invoiceViewModel.clearSuccessMessage()
            invoiceViewModel.clearErrorMessage()
        }
    }

    if (uiState.isAddFollowUpVisible) {
        AddFollowUpSheet(
            uiState = uiState,
            onDismiss = invoiceViewModel::hideAddFollowUpForm,
            onPersonClientChange = invoiceViewModel::onPersonClientChange,
            onReasonProjectChange = invoiceViewModel::onReasonProjectChange,
            onReferenceNumberChange = invoiceViewModel::onReferenceNumberChange,
            onExpectedAmountChange = invoiceViewModel::onExpectedAmountChange,
            onCurrencyChange = invoiceViewModel::onCurrencyChange,
            onExchangeRateChange = invoiceViewModel::onExchangeRateChange,
            onDueDateChange = invoiceViewModel::onDueDateChange,
            onFollowUpDateChange = invoiceViewModel::onFollowUpDateChange,
            onFollowUpNoteChange = invoiceViewModel::onFollowUpNoteChange,
            onSaveClick = invoiceViewModel::saveFollowUp
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MoneyMapTopBar(
            title = "Payment Follow-ups",
            showBackButton = true,
            onBackClick = onBackClick
        )
        FollowUpsContent(
            uiState = uiState,
            onAddFollowUpClick = invoiceViewModel::showAddFollowUpForm,
            onFilterSelected = invoiceViewModel::onFilterChange,
            onMarkPaid = invoiceViewModel::markPaid,
            onMarkOverdue = invoiceViewModel::markOverdue,
            onRetryClick = invoiceViewModel::retryFollowUps,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FollowUpsContent(
    uiState: InvoiceUiState,
    onAddFollowUpClick: () -> Unit,
    onFilterSelected: (FollowUpFilter) -> Unit,
    onMarkPaid: (String) -> Unit,
    onMarkOverdue: (String) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        FollowUpHeader(onAddFollowUpClick = onAddFollowUpClick)
        Spacer(modifier = Modifier.height(16.dp))

        when {
            uiState.isLoading && uiState.followUps.isEmpty() -> {
                LoadingState(
                    message = "Loading payment follow-ups...",
                    modifier = Modifier.weight(1f)
                )
            }

            uiState.followUps.isEmpty() && uiState.errorMessage != null -> {
                uiState.errorMessage?.let { message ->
                    ErrorState(
                        title = "Could not load follow-ups",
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
                        FollowUpSummaryRow(uiState = uiState)
                    }

                    item {
                        FollowUpFilterRow(
                            selectedFilter = uiState.selectedFilter,
                            onFilterSelected = onFilterSelected
                        )
                    }

                    if (uiState.visibleFollowUps.isEmpty()) {
                        item {
                            EmptyState(
                                title = emptyTitle(uiState.selectedFilter),
                                message = emptyMessage(uiState.selectedFilter),
                                actionText = "Add Follow-up",
                                onActionClick = onAddFollowUpClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        items(
                            items = uiState.visibleFollowUps,
                            key = { item -> item.followUp.invoiceId }
                        ) { item ->
                            FollowUpCard(
                                followUp = item.followUp,
                                effectiveStatus = item.effectiveStatus,
                                onMarkPaid = { onMarkPaid(item.followUp.invoiceId) },
                                onMarkOverdue = { onMarkOverdue(item.followUp.invoiceId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowUpHeader(onAddFollowUpClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Payment Follow-ups",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Track money you are expecting to receive.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Button(onClick = onAddFollowUpClick) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Add Follow-up")
        }
    }
}

@Composable
private fun FollowUpSummaryRow(uiState: InvoiceUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SummaryCard(
            title = "Waiting amount",
            value = formatLkr(uiState.waitingAmountLkr),
            accent = MoneyMapAmber
        )
        SummaryCard(
            title = "Overdue amount",
            value = formatLkr(uiState.overdueAmountLkr),
            accent = MoneyMapRed
        )
        SummaryCard(
            title = "Follow-ups due soon",
            value = uiState.dueSoonCount.toString(),
            accent = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color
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
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FollowUpFilterRow(
    selectedFilter: FollowUpFilter,
    onFilterSelected: (FollowUpFilter) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FollowUpFilter.entries.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = { Text(text = filter.label()) }
            )
        }
    }
}

@Composable
private fun FollowUpCard(
    followUp: Invoice,
    effectiveStatus: InvoiceStatus,
    onMarkPaid: () -> Unit,
    onMarkOverdue: () -> Unit
) {
    val statusColor = when (effectiveStatus) {
        InvoiceStatus.PAID -> MoneyMapGreen
        InvoiceStatus.UNPAID -> MoneyMapAmber
        InvoiceStatus.OVERDUE -> MoneyMapRed
    }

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
                        text = followUp.clientName.ifBlank { "Person / Client" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = followUp.projectName.ifBlank { "Reason / Project" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatLkr(followUp.convertedAmountLkr),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            InfoRow(label = "Status", value = effectiveStatus.displayLabel(), valueColor = statusColor)
            Spacer(modifier = Modifier.height(6.dp))
            InfoRow(label = "Expected payment date", value = formatDate(followUp.dueDate.toDate()))
            if (followUp.invoiceNumber.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                InfoRow(label = "Reference number", value = followUp.invoiceNumber)
            }
            if (followUp.followUpDate != null) {
                Spacer(modifier = Modifier.height(6.dp))
                InfoRow(label = "Reminder date", value = formatDate(followUp.followUpDate.toDate()))
            }
            if (followUp.followUpNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = followUp.followUpNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when (effectiveStatus) {
                InvoiceStatus.UNPAID -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onMarkPaid) {
                            Text(text = "Mark as Paid")
                        }
                        TextButton(onClick = onMarkOverdue) {
                            Text(text = "Mark as Overdue")
                        }
                    }
                }

                InvoiceStatus.OVERDUE -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = onMarkPaid) {
                        Text(text = "Mark as Paid")
                    }
                }

                InvoiceStatus.PAID -> Unit
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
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
            color = valueColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddFollowUpSheet(
    uiState: InvoiceUiState,
    onDismiss: () -> Unit,
    onPersonClientChange: (String) -> Unit,
    onReasonProjectChange: (String) -> Unit,
    onReferenceNumberChange: (String) -> Unit,
    onExpectedAmountChange: (String) -> Unit,
    onCurrencyChange: (CurrencyCode) -> Unit,
    onExchangeRateChange: (String) -> Unit,
    onDueDateChange: (String) -> Unit,
    onFollowUpDateChange: (String) -> Unit,
    onFollowUpNoteChange: (String) -> Unit,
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
                    text = "Add Follow-up",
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
                    value = uiState.personClient,
                    onValueChange = onPersonClientChange,
                    label = "Person / Client",
                    placeholder = "ABC Digital",
                    errorText = uiState.personClientError
                )
            }
            item {
                MoneyMapTextField(
                    value = uiState.reasonProject,
                    onValueChange = onReasonProjectChange,
                    label = "Reason / Project",
                    placeholder = "Portfolio website",
                    errorText = uiState.reasonProjectError
                )
            }
            item {
                MoneyMapTextField(
                    value = uiState.referenceNumber,
                    onValueChange = onReferenceNumberChange,
                    label = "Reference number",
                    placeholder = "Optional"
                )
            }
            item {
                MoneyMapTextField(
                    value = uiState.expectedAmount,
                    onValueChange = onExpectedAmountChange,
                    label = "Expected amount",
                    placeholder = "75000",
                    errorText = uiState.expectedAmountError,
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
                MoneyMapTextField(
                    value = uiState.dueDate,
                    onValueChange = onDueDateChange,
                    label = "Expected payment date",
                    placeholder = "2026-05-25",
                    errorText = uiState.dueDateError
                )
            }
            item {
                MoneyMapTextField(
                    value = uiState.followUpDate,
                    onValueChange = onFollowUpDateChange,
                    label = "Reminder date (optional)",
                    placeholder = "Optional",
                    errorText = uiState.followUpDateError
                )
            }
            item {
                MoneyMapTextField(
                    value = uiState.followUpNote,
                    onValueChange = onFollowUpNoteChange,
                    label = "Follow-up note",
                    placeholder = "Optional",
                    singleLine = false
                )
            }
            item {
                MoneyMapPrimaryButton(
                    text = if (uiState.isSaving) "Saving..." else "Save Follow-up",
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

private fun FollowUpFilter.label(): String {
    return when (this) {
        FollowUpFilter.ALL -> "All"
        FollowUpFilter.WAITING -> "Waiting"
        FollowUpFilter.PAID -> "Paid"
        FollowUpFilter.OVERDUE -> "Overdue"
    }
}

private fun InvoiceStatus.displayLabel(): String {
    return when (this) {
        InvoiceStatus.PAID -> "Paid"
        InvoiceStatus.UNPAID -> "Waiting"
        InvoiceStatus.OVERDUE -> "Overdue"
    }
}

private fun emptyTitle(filter: FollowUpFilter): String {
    return when (filter) {
        FollowUpFilter.ALL -> "No follow-ups yet"
        FollowUpFilter.WAITING -> "No waiting payments"
        FollowUpFilter.PAID -> "No paid follow-ups"
        FollowUpFilter.OVERDUE -> "No overdue follow-ups"
    }
}

private fun emptyMessage(filter: FollowUpFilter): String {
    return when (filter) {
        FollowUpFilter.ALL -> "Add money you are expecting to receive so it stays visible."
        FollowUpFilter.WAITING -> "Payments you are waiting for will appear here."
        FollowUpFilter.PAID -> "Paid follow-ups will appear here."
        FollowUpFilter.OVERDUE -> "Overdue follow-ups will appear here."
    }
}

private fun formatDate(date: java.util.Date): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(date)
}
