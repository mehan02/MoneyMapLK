package com.example.moneymaplk.data.repository

import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.Invoice
import com.example.moneymaplk.domain.model.InvoiceStatus
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface InvoiceRepository {
    val currentUserId: String?

    suspend fun saveInvoice(invoice: Invoice): Result<Unit>
    suspend fun markInvoicePaid(userId: String, invoiceId: String): Result<Unit>
    suspend fun markInvoiceOverdue(userId: String, invoiceId: String): Result<Unit>
    fun observeInvoices(userId: String): Flow<Result<List<Invoice>>>
}

class FirebaseInvoiceRepository(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : InvoiceRepository {

    override val currentUserId: String?
        get() = firebaseAuth.currentUser?.uid

    override fun observeInvoices(userId: String): Flow<Result<List<Invoice>>> = callbackFlow {
        val listenerRegistration = firestore.collection("users")
            .document(userId)
            .collection("invoices")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(
                        Result.failure(
                            IllegalStateException(
                                error.localizedMessage ?: "Unable to load payment follow-ups.",
                                error
                            )
                        )
                    )
                    return@addSnapshotListener
                }

                val invoices = snapshot?.documents
                    .orEmpty()
                    .mapNotNull { document -> document.toInvoice() }

                trySend(Result.success(invoices))
            }

        awaitClose { listenerRegistration.remove() }
    }

    override suspend fun saveInvoice(invoice: Invoice): Result<Unit> {
        return runCatching {
            val invoiceRef = firestore.collection("users")
                .document(invoice.userId)
                .collection("invoices")
                .document()

            val invoiceData = mutableMapOf<String, Any?>(
                "invoiceId" to invoiceRef.id,
                "userId" to invoice.userId,
                "clientName" to invoice.clientName,
                "projectName" to invoice.projectName,
                "status" to invoice.status.name,
                "originalAmount" to invoice.originalAmount,
                "originalCurrency" to invoice.originalCurrency.name,
                "exchangeRateToLkr" to invoice.exchangeRateToLkr,
                "convertedAmountLkr" to invoice.convertedAmountLkr,
                "issuedDate" to invoice.issuedDate,
                "dueDate" to invoice.dueDate,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (invoice.invoiceNumber.isNotBlank()) {
                invoiceData["invoiceNumber"] = invoice.invoiceNumber
            }
            invoice.followUpDate?.let { invoiceData["followUpDate"] = it }
            if (invoice.followUpNote.isNotBlank()) {
                invoiceData["followUpNote"] = invoice.followUpNote
            }
            invoice.linkedTransactionId?.let { invoiceData["linkedTransactionId"] = it }

            invoiceRef.set(invoiceData).await()
            Unit
        }.mapFirestoreError()
    }

    override suspend fun markInvoicePaid(userId: String, invoiceId: String): Result<Unit> {
        return runCatching {
            firestore.collection("users")
                .document(userId)
                .collection("invoices")
                .document(invoiceId)
                .update(
                    mapOf(
                        "status" to InvoiceStatus.PAID.name,
                        "paidDate" to Timestamp.now(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Unit
        }.mapFirestoreError()
    }

    override suspend fun markInvoiceOverdue(userId: String, invoiceId: String): Result<Unit> {
        return runCatching {
            firestore.collection("users")
                .document(userId)
                .collection("invoices")
                .document(invoiceId)
                .update(
                    mapOf(
                        "status" to InvoiceStatus.OVERDUE.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Unit
        }.mapFirestoreError()
    }

    private fun DocumentSnapshot.toInvoice(): Invoice? {
        val currency = enumValueOrNull<CurrencyCode>(getString("originalCurrency")) ?: CurrencyCode.LKR
        val status = enumValueOrNull<InvoiceStatus>(getString("status")) ?: InvoiceStatus.UNPAID
        val issuedDate = getTimestamp("issuedDate") ?: Timestamp.now()
        val dueDate = getTimestamp("dueDate") ?: Timestamp.now()
        val originalAmount = getDouble("originalAmount") ?: 0.0

        return Invoice(
            invoiceId = getString("invoiceId") ?: id,
            userId = getString("userId") ?: reference.parent.parent?.id.orEmpty(),
            clientName = getString("clientName").orEmpty(),
            projectName = getString("projectName").orEmpty(),
            invoiceNumber = getString("invoiceNumber").orEmpty(),
            status = status,
            originalAmount = originalAmount,
            originalCurrency = currency,
            exchangeRateToLkr = getDouble("exchangeRateToLkr") ?: if (currency == CurrencyCode.LKR) 1.0 else 0.0,
            convertedAmountLkr = getDouble("convertedAmountLkr") ?: originalAmount,
            issuedDate = issuedDate,
            dueDate = dueDate,
            paidDate = getTimestamp("paidDate"),
            followUpDate = getTimestamp("followUpDate"),
            followUpNote = getString("followUpNote").orEmpty(),
            linkedTransactionId = getString("linkedTransactionId"),
            updatedAt = getTimestamp("updatedAt")
        )
    }
}

private inline fun <reified T : Enum<T>> enumValueOrNull(value: String?): T? {
    return value?.let { rawValue ->
        runCatching { enumValueOf<T>(rawValue) }.getOrNull()
    }
}
