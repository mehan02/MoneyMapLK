package com.example.moneymaplk.domain.model

import com.google.firebase.Timestamp

data class RecurringPayment(
    val paymentId: String = "",
    val userId: String,
    val title: String,
    val category: String,
    val originalAmount: Double,
    val originalCurrency: CurrencyCode,
    val exchangeRateToLkr: Double,
    val convertedAmountLkr: Double,
    val frequency: RecurringFrequency,
    val nextDueDate: Timestamp,
    val lastPaidDate: Timestamp? = null,
    val paymentMethod: String,
    val isActive: Boolean = true,
    val isCommitted: Boolean,
    val isDiscretionary: Boolean,
    val isRecurring: Boolean = true,
    val autoCreateTransaction: Boolean = false,
    val note: String = ""
)

enum class RecurringFrequency {
    WEEKLY,
    MONTHLY,
    YEARLY
}
