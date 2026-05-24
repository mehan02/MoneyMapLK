package com.example.moneymaplk.presentation.recurring

import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.RecurringFrequency
import com.example.moneymaplk.domain.model.RecurringPayment

data class RecurringPaymentUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isAddPaymentVisible: Boolean = false,
    val activePayments: List<RecurringPayment> = emptyList(),
    val totalMonthlyCommitmentsLkr: Double = 0.0,
    val title: String = "",
    val category: String = "",
    val amount: String = "",
    val currency: CurrencyCode = CurrencyCode.LKR,
    val exchangeRateToLkr: String = "310",
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val nextDueDate: String = "",
    val paymentMethod: String = "",
    val isCommitted: Boolean = true,
    val isDiscretionary: Boolean = false,
    val note: String = "",
    val titleError: String? = null,
    val categoryError: String? = null,
    val amountError: String? = null,
    val exchangeRateError: String? = null,
    val frequencyError: String? = null,
    val nextDueDateError: String? = null,
    val paymentMethodError: String? = null,
    val expenseTypeError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val shouldReturnToLogin: Boolean = false
)
