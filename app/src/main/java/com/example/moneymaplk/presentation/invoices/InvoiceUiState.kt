package com.example.moneymaplk.presentation.invoices

import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.Invoice
import com.example.moneymaplk.domain.model.InvoiceStatus

data class InvoiceUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isAddFollowUpVisible: Boolean = false,
    val followUps: List<FollowUpListItem> = emptyList(),
    val visibleFollowUps: List<FollowUpListItem> = emptyList(),
    val selectedFilter: FollowUpFilter = FollowUpFilter.ALL,
    val waitingAmountLkr: Double = 0.0,
    val overdueAmountLkr: Double = 0.0,
    val dueSoonCount: Int = 0,
    val personClient: String = "",
    val reasonProject: String = "",
    val referenceNumber: String = "",
    val expectedAmount: String = "",
    val currency: CurrencyCode = CurrencyCode.LKR,
    val exchangeRateToLkr: String = "310",
    val dueDate: String = "",
    val followUpDate: String = "",
    val followUpNote: String = "",
    val personClientError: String? = null,
    val reasonProjectError: String? = null,
    val expectedAmountError: String? = null,
    val exchangeRateError: String? = null,
    val dueDateError: String? = null,
    val followUpDateError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val shouldReturnToLogin: Boolean = false
)

enum class FollowUpFilter {
    ALL,
    WAITING,
    PAID,
    OVERDUE
}

data class FollowUpListItem(
    val followUp: Invoice,
    val effectiveStatus: InvoiceStatus
)
