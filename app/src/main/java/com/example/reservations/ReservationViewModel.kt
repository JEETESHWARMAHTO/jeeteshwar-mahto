package com.example.reservations

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReservationSubmissionState(
    val isSubmitting: Boolean = false,
    val confirmedReservation: TableReservation? = null,
    val errorMessage: String? = null
)

data class InquirySubmissionState(
    val isSubmitting: Boolean = false,
    val submittedInquiry: ContactInquiry? = null,
    val errorMessage: String? = null
)

class ReservationViewModel(
    private val repository: ReservationRepository,
    private val currentUserId: String
) : ViewModel() {

    val reservationsState: StateFlow<ReservationListUiState> = repository
        .observeReservations(currentUserId)
        .map<List<TableReservation>, ReservationListUiState> { ReservationListUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing reservations", rootError)
            emit(ReservationListUiState.Error(rootError.message ?: "Unable to load your reservations."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ReservationListUiState.Loading
        )

    private val _submissionState = MutableStateFlow(ReservationSubmissionState())
    val submissionState: StateFlow<ReservationSubmissionState> = _submissionState.asStateFlow()

    private val _inquiryState = MutableStateFlow(InquirySubmissionState())
    val inquiryState: StateFlow<InquirySubmissionState> = _inquiryState.asStateFlow()

    fun submitReservation(
        customerName: String,
        phoneNumber: String,
        guestCount: Int,
        preferredDate: String,
        preferredTime: String,
        specialRequests: String
    ) {
        if (_submissionState.value.isSubmitting) return
        val existingList = (reservationsState.value as? ReservationListUiState.Success)?.reservations.orEmpty()
        val validation = WebsiteFormValidator.validateReservationForm(
            customerName = customerName,
            phoneNumber = phoneNumber,
            guestCount = guestCount,
            preferredDate = preferredDate,
            preferredTime = preferredTime,
            specialRequests = specialRequests,
            existingReservations = existingList
        )
        if (!validation.isValid) {
            _submissionState.value = ReservationSubmissionState(
                isSubmitting = false,
                confirmedReservation = null,
                errorMessage = validation.errorMessage
            )
            return
        }

        viewModelScope.launch {
            _submissionState.value = ReservationSubmissionState(isSubmitting = true)
            val result = repository.createReservation(
                customerName = customerName,
                phoneNumber = phoneNumber,
                guestCount = guestCount,
                preferredDate = preferredDate,
                preferredTime = preferredTime,
                specialRequests = specialRequests
            )
            result.fold(
                onSuccess = { reservation ->
                    _submissionState.value = ReservationSubmissionState(
                        isSubmitting = false,
                        confirmedReservation = reservation,
                        errorMessage = null
                    )
                },
                onFailure = { err ->
                    _submissionState.value = ReservationSubmissionState(
                        isSubmitting = false,
                        confirmedReservation = null,
                        errorMessage = err.message ?: "Could not confirm your reservation. Please try again."
                    )
                }
            )
        }
    }

    fun cancelReservation(reservationId: String) {
        viewModelScope.launch {
            val result = repository.cancelReservation(currentUserId, reservationId)
            result.onFailure { err ->
                _submissionState.value = _submissionState.value.copy(
                    errorMessage = err.message ?: "Could not cancel this reservation."
                )
            }
        }
    }

    fun submitContactInquiry(
        senderName: String,
        senderEmail: String,
        senderPhone: String,
        message: String
    ) {
        if (_inquiryState.value.isSubmitting) return
        val validation = WebsiteFormValidator.validateContactInquiryForm(
            senderName = senderName,
            senderEmail = senderEmail,
            senderPhone = senderPhone,
            message = message
        )
        if (!validation.isValid) {
            _inquiryState.value = InquirySubmissionState(
                isSubmitting = false,
                submittedInquiry = null,
                errorMessage = validation.errorMessage
            )
            return
        }

        viewModelScope.launch {
            _inquiryState.value = InquirySubmissionState(isSubmitting = true)
            val result = repository.submitContactInquiry(
                senderName = senderName,
                senderEmail = senderEmail,
                senderPhone = senderPhone,
                message = message
            )
            result.fold(
                onSuccess = { inquiry ->
                    _inquiryState.value = InquirySubmissionState(
                        isSubmitting = false,
                        submittedInquiry = inquiry,
                        errorMessage = null
                    )
                },
                onFailure = { err ->
                    _inquiryState.value = InquirySubmissionState(
                        isSubmitting = false,
                        submittedInquiry = null,
                        errorMessage = err.message ?: "Could not send your message. Please try again."
                    )
                }
            )
        }
    }

    fun clearConfirmation() {
        _submissionState.value = ReservationSubmissionState()
    }

    fun clearError() {
        _submissionState.value = _submissionState.value.copy(errorMessage = null)
    }

    fun clearInquiryConfirmation() {
        _inquiryState.value = InquirySubmissionState()
    }

    fun clearInquiryError() {
        _inquiryState.value = _inquiryState.value.copy(errorMessage = null)
    }

    companion object {
        private const val TAG = "ReservationVM"

        fun factory(currentUserId: String): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                return ReservationViewModel(
                    repository = ReservationRepository(db),
                    currentUserId = currentUserId
                ) as T
            }
        }
    }
}
