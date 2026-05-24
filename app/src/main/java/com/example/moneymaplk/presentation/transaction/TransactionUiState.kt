package com.example.moneymaplk.presentation.transaction

import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.IncomeSource
import com.example.moneymaplk.domain.model.TransactionType

data class TransactionUiState(
    val type: TransactionType = TransactionType.EXPENSE,
    val amount: String = "",
    val currency: CurrencyCode = CurrencyCode.LKR,
    val exchangeRateToLkr: String = "310",
    val title: String = "",
    val category: String = "",
    val incomeSource: IncomeSource? = null,
    val isCommitted: Boolean = false,
    val isDiscretionary: Boolean = true,
    val paymentMethod: String = "Cash",
    val note: String = "",
    val amountError: String? = null,
    val exchangeRateError: String? = null,
    val titleError: String? = null,
    val categoryError: String? = null,
    val incomeSourceError: String? = null,
    val spendingBehaviorError: String? = null,
    val paymentMethodError: String? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val shouldReturnToLogin: Boolean = false
)
