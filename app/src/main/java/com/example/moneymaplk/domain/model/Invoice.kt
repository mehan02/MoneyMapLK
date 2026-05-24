package com.example.moneymaplk.domain.model

import com.google.firebase.Timestamp

data class Invoice(
    val invoiceId: String = "",
    val userId: String,
    val clientName: String,
    val projectName: String,
    val invoiceNumber: String = "",
    val status: InvoiceStatus = InvoiceStatus.UNPAID,
    val originalAmount: Double,
    val originalCurrency: CurrencyCode,
    val exchangeRateToLkr: Double,
    val convertedAmountLkr: Double,
    val issuedDate: Timestamp,
    val dueDate: Timestamp,
    val paidDate: Timestamp? = null,
    val followUpDate: Timestamp? = null,
    val followUpNote: String = "",
    val linkedTransactionId: String? = null,
    val updatedAt: Timestamp? = null
)

enum class InvoiceStatus {
    PAID,
    UNPAID,
    OVERDUE
}
