package com.example.moneymaplk.data.repository

import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.RecurringFrequency
import com.example.moneymaplk.domain.model.RecurringPayment
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface RecurringPaymentRepository {
    val currentUserId: String?

    suspend fun saveRecurringPayment(payment: RecurringPayment): Result<Unit>
    suspend fun deactivateRecurringPayment(userId: String, paymentId: String): Result<Unit>
    fun observeRecurringPayments(userId: String): Flow<Result<List<RecurringPayment>>>
}

class FirebaseRecurringPaymentRepository(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : RecurringPaymentRepository {

    override val currentUserId: String?
        get() = firebaseAuth.currentUser?.uid

    override fun observeRecurringPayments(userId: String): Flow<Result<List<RecurringPayment>>> = callbackFlow {
        val listenerRegistration = firestore.collection("users")
            .document(userId)
            .collection("recurringPayments")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(
                        Result.failure(
                            IllegalStateException(
                                error.localizedMessage ?: "Unable to load recurring payments.",
                                error
                            )
                        )
                    )
                    return@addSnapshotListener
                }

                val payments = snapshot?.documents
                    .orEmpty()
                    .mapNotNull { document -> document.toRecurringPayment() }

                trySend(Result.success(payments))
            }

        awaitClose { listenerRegistration.remove() }
    }

    override suspend fun saveRecurringPayment(payment: RecurringPayment): Result<Unit> {
        return runCatching {
            val paymentRef = firestore.collection("users")
                .document(payment.userId)
                .collection("recurringPayments")
                .document()

            val paymentData = mapOf(
                "paymentId" to paymentRef.id,
                "userId" to payment.userId,
                "title" to payment.title,
                "category" to payment.category,
                "originalAmount" to payment.originalAmount,
                "originalCurrency" to payment.originalCurrency.name,
                "exchangeRateToLkr" to payment.exchangeRateToLkr,
                "convertedAmountLkr" to payment.convertedAmountLkr,
                "frequency" to payment.frequency.name,
                "nextDueDate" to payment.nextDueDate,
                "paymentMethod" to payment.paymentMethod,
                "isActive" to payment.isActive,
                "isCommitted" to payment.isCommitted,
                "isDiscretionary" to payment.isDiscretionary,
                "isRecurring" to payment.isRecurring,
                "autoCreateTransaction" to payment.autoCreateTransaction,
                "note" to payment.note,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            paymentRef.set(paymentData).await()
            Unit
        }.mapFirestoreError()
    }

    override suspend fun deactivateRecurringPayment(userId: String, paymentId: String): Result<Unit> {
        return runCatching {
            firestore.collection("users")
                .document(userId)
                .collection("recurringPayments")
                .document(paymentId)
                .update(
                    mapOf(
                        "isActive" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Unit
        }.mapFirestoreError()
    }

    private fun DocumentSnapshot.toRecurringPayment(): RecurringPayment? {
        val currency = enumValueOrNull<CurrencyCode>(getString("originalCurrency")) ?: CurrencyCode.LKR
        val frequency = enumValueOrNull<RecurringFrequency>(getString("frequency")) ?: return null
        val nextDueDate = getTimestamp("nextDueDate") ?: Timestamp.now()
        val originalAmount = getDouble("originalAmount") ?: 0.0

        return RecurringPayment(
            paymentId = getString("paymentId") ?: id,
            userId = getString("userId") ?: reference.parent.parent?.id.orEmpty(),
            title = getString("title").orEmpty(),
            category = getString("category").orEmpty(),
            originalAmount = originalAmount,
            originalCurrency = currency,
            exchangeRateToLkr = getDouble("exchangeRateToLkr") ?: if (currency == CurrencyCode.LKR) 1.0 else 0.0,
            convertedAmountLkr = getDouble("convertedAmountLkr") ?: originalAmount,
            frequency = frequency,
            nextDueDate = nextDueDate,
            lastPaidDate = getTimestamp("lastPaidDate"),
            paymentMethod = getString("paymentMethod").orEmpty(),
            isActive = getBoolean("isActive") ?: true,
            isCommitted = getBoolean("isCommitted") ?: false,
            isDiscretionary = getBoolean("isDiscretionary") ?: false,
            isRecurring = getBoolean("isRecurring") ?: true,
            autoCreateTransaction = getBoolean("autoCreateTransaction") ?: false,
            note = getString("note").orEmpty()
        )
    }
}

private inline fun <reified T : Enum<T>> enumValueOrNull(value: String?): T? {
    return value?.let { rawValue ->
        runCatching { enumValueOf<T>(rawValue) }.getOrNull()
    }
}
