package com.example.reservations

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ReservationStatus(val raw: String, val displayLabel: String) {
    CONFIRMED("CONFIRMED", "Confirmed"),
    CANCELLED("CANCELLED", "Cancelled");

    companion object {
        fun fromRaw(raw: String?): ReservationStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: CONFIRMED
    }
}

@Keep
@IgnoreExtraProperties
data class TableReservation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val confirmationCode: String = "",
    val customerName: String = "",
    val phoneNumber: String = "",
    val guestCount: Long = 2L,
    val preferredDate: String = "",
    val preferredTime: String = "",
    val specialRequests: String = "",
    val status: String = ReservationStatus.CONFIRMED.raw,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ReservationStatus
        get() = ReservationStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ContactInquiry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceCode: String = "",
    val senderName: String = "",
    val senderEmail: String = "",
    val senderPhone: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface ReservationListUiState {
    data object Loading : ReservationListUiState
    data class Success(val reservations: List<TableReservation>) : ReservationListUiState
    data class Error(val message: String) : ReservationListUiState
}
