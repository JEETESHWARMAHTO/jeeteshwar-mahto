package com.example.reservations

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class ReservationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    fun observeReservations(userId: String): Flow<List<TableReservation>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/reservations"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("reservations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TableReservation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createReservation(
        customerName: String,
        phoneNumber: String,
        guestCount: Int,
        preferredDate: String,
        preferredTime: String,
        specialRequests: String
    ): Result<TableReservation> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reservations"
        return try {
            val uid = requireSignedInUid()
            val validation = WebsiteFormValidator.validateReservationForm(
                customerName = customerName,
                phoneNumber = phoneNumber,
                guestCount = guestCount,
                preferredDate = preferredDate,
                preferredTime = preferredTime,
                specialRequests = specialRequests
            )
            require(validation.isValid) { validation.errorMessage ?: "Invalid reservation details." }

            val trimmedName = customerName.trim()
            val trimmedPhone = phoneNumber.trim()
            val trimmedDate = preferredDate.trim()
            val trimmedTime = preferredTime.trim()
            val trimmedNotes = specialRequests.trim()

            val confirmationCode = "JC-${Random.nextInt(1000, 9999)}"
            val docRef = db.collection("users")
                .document(uid)
                .collection("reservations")
                .document()
            docPath = docRef.path

            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "confirmationCode" to confirmationCode,
                "customerName" to trimmedName,
                "phoneNumber" to trimmedPhone,
                "guestCount" to guestCount.toLong(),
                "preferredDate" to trimmedDate,
                "preferredTime" to trimmedTime,
                "specialRequests" to trimmedNotes.takeIf { it.isNotEmpty() },
                "status" to ReservationStatus.CONFIRMED.raw,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            Result.success(
                TableReservation(
                    id = docRef.id,
                    userId = uid,
                    confirmationCode = confirmationCode,
                    customerName = trimmedName,
                    phoneNumber = trimmedPhone,
                    guestCount = guestCount.toLong(),
                    preferredDate = trimmedDate,
                    preferredTime = trimmedTime,
                    specialRequests = trimmedNotes,
                    status = ReservationStatus.CONFIRMED.raw
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelReservation(userId: String, reservationId: String): Result<Unit> {
        var docPath = "users/$userId/reservations/$reservationId"
        return try {
            val uid = requireSignedInUid()
            check(uid == userId) { "Signed-in account changed; cannot modify reservation." }
            require(reservationId.isNotBlank()) { "Reservation ID must not be blank." }
            val docRef = db.collection("users")
                .document(userId)
                .collection("reservations")
                .document(reservationId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to ReservationStatus.CANCELLED.raw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitContactInquiry(
        senderName: String,
        senderEmail: String,
        senderPhone: String,
        message: String
    ): Result<ContactInquiry> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inquiries"
        return try {
            val uid = requireSignedInUid()
            val validation = WebsiteFormValidator.validateContactInquiryForm(
                senderName = senderName,
                senderEmail = senderEmail,
                senderPhone = senderPhone,
                message = message
            )
            require(validation.isValid) { validation.errorMessage ?: "Please check your inquiry details." }

            val cleanName = senderName.trim()
            val cleanEmail = senderEmail.trim()
            val cleanPhone = senderPhone.trim()
            val cleanMessage = message.trim()
            val referenceCode = "INQ-${Random.nextInt(1000, 9999)}"

            val docRef = db.collection("users")
                .document(uid)
                .collection("inquiries")
                .document()
            docPath = docRef.path

            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "referenceCode" to referenceCode,
                "senderName" to cleanName,
                "senderEmail" to cleanEmail,
                "senderPhone" to cleanPhone.takeIf { it.isNotEmpty() },
                "message" to cleanMessage,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            Result.success(
                ContactInquiry(
                    id = docRef.id,
                    userId = uid,
                    referenceCode = referenceCode,
                    senderName = cleanName,
                    senderEmail = cleanEmail,
                    senderPhone = cleanPhone,
                    message = cleanMessage
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
