package com.example.ui.website

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.reservations.ReservationListUiState
import com.example.reservations.ReservationStatus
import com.example.reservations.ReservationViewModel
import com.example.reservations.TableReservation
import com.example.reservations.WebsiteFormValidator
import com.example.reservations.launchInteractiveGoogleSignIn
import com.example.ui.theme.CharcoalCanvas
import com.example.ui.theme.CreamWhiteInk
import com.example.ui.theme.EmeraldVegSecondary
import com.example.ui.theme.GoldenOrangeAccent
import com.example.ui.theme.LuxuryRubyError
import com.example.ui.theme.NaturalRedAccent
import com.example.ui.theme.WalnutPanelSurface
import com.example.ui.theme.WarmStoneSubtext
import com.example.ui.theme.WarmWoodBorder
import com.example.ui.theme.WarmWoodSurface
import com.example.ui.theme.rememberReducedMotion
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val DiningTimeSlots = listOf(
    "12:30 PM",
    "01:30 PM",
    "05:30 PM",
    "06:30 PM",
    "07:30 PM",
    "08:30 PM",
    "09:30 PM"
)

@Composable
fun WebsiteReservationSection(
    isWide: Boolean,
    currentUser: FirebaseUser?,
    credentialManager: CredentialManager,
    onSignOut: () -> Unit,
    prefilledRequestNote: String? = null,
    onConsumePrefilledRequest: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CharcoalCanvas)
            .padding(vertical = 52.dp, horizontal = 20.dp)
            .testTag("website_reservation_section"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = stringResource(R.string.web_reservation_eyebrow),
                heading = stringResource(R.string.web_reservation_heading),
                subtitle = stringResource(R.string.web_reservation_subtitle)
            )

            Spacer(modifier = Modifier.height(26.dp))

            if (currentUser == null) {
                GuestSignInReservationGate(
                    credentialManager = credentialManager,
                    hasPendingMenuSelection = !prefilledRequestNote.isNullOrBlank(),
                    onSignedIn = { /* AuthStateListener in RestaurantWebsiteScreen updates currentUser */ }
                )
            } else {
                // Auth-gated composition keyed by uid so ViewModel & Firestore listeners tear down cleanly on sign-out
                key(currentUser.uid) {
                    AuthenticatedReservationWorkspace(
                        user = currentUser,
                        isWide = isWide,
                        prefilledRequestNote = prefilledRequestNote,
                        onConsumePrefilledRequest = onConsumePrefilledRequest,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestSignInReservationGate(
    credentialManager: CredentialManager,
    hasPendingMenuSelection: Boolean,
    onSignedIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Surface(
        color = WarmWoodSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reservation_google_auth_gate")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = WalnutPanelSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WarmWoodBorder)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = GoldenOrangeAccent,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Sign in to Reserve a Table",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CreamWhiteInk
                    )
                    Text(
                        text = if (hasPendingMenuSelection) {
                            "Sign in with Google to attach your selected menu dishes and save your table reservation."
                        } else {
                            "Verified Google Sign-In protects your contact details and saves your confirmed booking in real time."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmStoneSubtext
                    )
                }
            }

            if (!authError.isNullOrBlank()) {
                Text(
                    text = authError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = LuxuryRubyError
                )
            }

            Button(
                onClick = {
                    if (isLoading) return@Button
                    isLoading = true
                    authError = null
                    launchInteractiveGoogleSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            isLoading = false
                            onSignedIn()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            authError = msg
                        },
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldenOrangeAccent,
                    contentColor = CharcoalCanvas
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reservation_google_signin_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = CharcoalCanvas,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Signing in...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedReservationWorkspace(
    user: FirebaseUser,
    isWide: Boolean,
    prefilledRequestNote: String?,
    onConsumePrefilledRequest: () -> Unit,
    onSignOut: () -> Unit
) {
    val reservationViewModel: ReservationViewModel = viewModel(
        key = user.uid,
        factory = ReservationViewModel.factory(currentUserId = user.uid)
    )
    val reservationsState by reservationViewModel.reservationsState.collectAsStateWithLifecycle()
    val submissionState by reservationViewModel.submissionState.collectAsStateWithLifecycle()

    val upcomingDates = remember {
        val formatter = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
        val cal = Calendar.getInstance()
        List(7) { offset ->
            val day = cal.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, offset)
            formatter.format(day.time)
        }
    }

    var customerName by rememberSaveable(user.uid) { mutableStateOf(user.displayName.orEmpty()) }
    var phoneNumber by rememberSaveable(user.uid) { mutableStateOf("") }
    var guestCount by rememberSaveable(user.uid) { mutableIntStateOf(2) }
    var preferredDate by rememberSaveable(user.uid) { mutableStateOf(upcomingDates.first()) }
    var preferredTime by rememberSaveable(user.uid) { mutableStateOf("07:30 PM") }
    var specialRequests by rememberSaveable(user.uid) { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(prefilledRequestNote) {
        if (!prefilledRequestNote.isNullOrBlank()) {
            specialRequests = prefilledRequestNote.take(300)
            reservationViewModel.clearConfirmation()
            onConsumePrefilledRequest()
        }
    }

    fun validateAndSubmit() {
        val existing = (reservationsState as? ReservationListUiState.Success)?.reservations.orEmpty()
        val result = WebsiteFormValidator.validateReservationForm(
            customerName = customerName,
            phoneNumber = phoneNumber,
            guestCount = guestCount,
            preferredDate = preferredDate,
            preferredTime = preferredTime,
            specialRequests = specialRequests,
            existingReservations = existing
        )
        if (!result.isValid) {
            validationError = result.errorMessage
            return
        }
        validationError = null
        reservationViewModel.clearError()
        reservationViewModel.submitReservation(
            customerName = customerName.trim(),
            phoneNumber = phoneNumber.trim(),
            guestCount = guestCount,
            preferredDate = preferredDate.trim(),
            preferredTime = preferredTime.trim(),
            specialRequests = specialRequests.trim()
        )
    }

    if (showDatePicker) {
        val todayUtcStart = remember {
            val localToday = Calendar.getInstance()
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localToday.get(Calendar.YEAR),
                    localToday.get(Calendar.MONTH),
                    localToday.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis
        }
        val maxFutureUtc = todayUtcStart + 90L * 24L * 60L * 60L * 1000L
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayUtcStart,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis in todayUtcStart..maxFutureUtc
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val utcFormatter = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            preferredDate = utcFormatter.format(millis)
                            validationError = null
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Select Date", color = GoldenOrangeAccent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel", color = WarmStoneSubtext)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // Signed-in Guest Account Strip
        Surface(
            color = WarmWoodSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, WarmWoodBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = GoldenOrangeAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = user.displayName?.takeIf { it.isNotBlank() } ?: "Signed-In Guest",
                            style = MaterialTheme.typography.labelLarge,
                            color = CreamWhiteInk
                        )
                        if (!user.email.isNullOrBlank()) {
                            Text(
                                text = user.email.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmStoneSubtext
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reservation_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = WarmStoneSubtext,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out", color = WarmStoneSubtext)
                }
            }
        }

        val reducedMotion = rememberReducedMotion()
        val confirmed = submissionState.confirmedReservation
        val formBlock: @Composable (Modifier) -> Unit = { blockModifier ->
            Surface(
                color = WarmWoodSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, WarmWoodBorder),
                modifier = blockModifier
            ) {
                AnimatedContent(
                    targetState = confirmed,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(180, easing = FastOutSlowInEasing))
                        }
                    },
                    label = "reservation_form_confirmation_transition"
                ) { activeConfirmation ->
                    if (activeConfirmation != null) {
                        ReservationConfirmedCard(
                            reservation = activeConfirmation,
                            onBookAnother = {
                                specialRequests = ""
                                reservationViewModel.clearConfirmation()
                            }
                        )
                    } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Reserve Your Table",
                            style = MaterialTheme.typography.titleLarge,
                            color = CreamWhiteInk
                        )

                        OutlinedTextField(
                            value = customerName,
                            onValueChange = {
                                if (it.length <= 80) {
                                    customerName = it
                                    validationError = null
                                    reservationViewModel.clearError()
                                }
                            },
                            label = { Text("Customer Name") },
                            placeholder = { Text("Enter your full name") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reservation_name_input")
                        )

                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = {
                                if (it.length <= 20) {
                                    phoneNumber = it
                                    validationError = null
                                    reservationViewModel.clearError()
                                }
                            },
                            label = { Text("Phone Number") },
                            placeholder = { Text("+91 98765 43210") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reservation_phone_input")
                        )

                        // Number of Guests Stepper
                        Surface(
                            color = WalnutPanelSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, WarmWoodBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Groups,
                                        contentDescription = null,
                                        tint = GoldenOrangeAccent
                                    )
                                    Column {
                                        Text(
                                            text = "Number of Guests",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CreamWhiteInk
                                        )
                                        Text(
                                            text = "$guestCount ${if (guestCount == 1) "Guest" else "Guests"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GoldenOrangeAccent
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { if (guestCount > 1) guestCount -= 1 },
                                        enabled = guestCount > 1,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("reservation_guests_minus")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Decrease guests",
                                            tint = CreamWhiteInk
                                        )
                                    }
                                    Text(
                                        text = guestCount.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CreamWhiteInk,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    IconButton(
                                        onClick = { if (guestCount < 20) guestCount += 1 },
                                        enabled = guestCount < 20,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("reservation_guests_plus")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Increase guests",
                                            tint = CreamWhiteInk
                                        )
                                    }
                                }
                            }
                        }

                        // Preferred Date quick chips + Calendar DatePicker + validated input
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = null,
                                        tint = GoldenOrangeAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Preferred Date",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CreamWhiteInk
                                    )
                                }
                                TextButton(
                                    onClick = { showDatePicker = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("reservation_open_date_picker")
                                ) {
                                    Text(
                                        text = "Calendar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldenOrangeAccent
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                upcomingDates.forEach { dateLabel ->
                                    val selected = preferredDate == dateLabel
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            preferredDate = dateLabel
                                            validationError = null
                                            reservationViewModel.clearError()
                                        },
                                        label = { Text(dateLabel, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = CharcoalCanvas,
                                            labelColor = WarmStoneSubtext,
                                            selectedContainerColor = GoldenOrangeAccent,
                                            selectedLabelColor = CharcoalCanvas
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = WarmWoodBorder,
                                            selectedBorderColor = GoldenOrangeAccent
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = preferredDate,
                                onValueChange = {
                                    if (it.length <= 30) {
                                        preferredDate = it
                                        validationError = null
                                        reservationViewModel.clearError()
                                    }
                                },
                                label = { Text("Selected Date (Today to +90 Days)") },
                                placeholder = { Text("e.g. Sat, 28 Nov 2026 or 2026-11-28") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reservation_date_input")
                            )
                        }

                        // Preferred Time slots
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = GoldenOrangeAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Preferred Time",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CreamWhiteInk
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DiningTimeSlots.forEach { slot ->
                                    val selected = preferredTime == slot
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            preferredTime = slot
                                            validationError = null
                                            reservationViewModel.clearError()
                                        },
                                        label = { Text(slot, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = CharcoalCanvas,
                                            labelColor = WarmStoneSubtext,
                                            selectedContainerColor = GoldenOrangeAccent,
                                            selectedLabelColor = CharcoalCanvas
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = WarmWoodBorder,
                                            selectedBorderColor = GoldenOrangeAccent
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = specialRequests,
                            onValueChange = { if (it.length <= 300) specialRequests = it },
                            label = { Text("Special Requests (Optional)") },
                            placeholder = { Text("Patio seating, high chair, anniversary table, dietary note...") },
                            supportingText = {
                                Text(
                                    text = "${specialRequests.length} / 300",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmStoneSubtext
                                )
                            },
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reservation_notes_input")
                        )

                        val errorText = validationError ?: submissionState.errorMessage
                        if (!errorText.isNullOrBlank()) {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.bodySmall,
                                color = LuxuryRubyError,
                                modifier = Modifier.testTag("reservation_error_text")
                            )
                        }

                        Button(
                            onClick = ::validateAndSubmit,
                            enabled = !submissionState.isSubmitting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldenOrangeAccent,
                                contentColor = CharcoalCanvas
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 15.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("reservation_submit_button")
                        ) {
                            if (submissionState.isSubmitting) {
                                CircularProgressIndicator(
                                    color = CharcoalCanvas,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Confirming Reservation...", fontWeight = FontWeight.SemiBold)
                            } else {
                                Text(
                                    text = "Confirm Table Reservation",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                }
            }
        }

        val historyBlock: @Composable (Modifier) -> Unit = { blockModifier ->
            MyCloudReservationsPanel(
                state = reservationsState,
                onCancelReservation = reservationViewModel::cancelReservation,
                modifier = blockModifier
            )
        }

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                formBlock(Modifier.weight(1.25f))
                historyBlock(Modifier.weight(0.95f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                formBlock(Modifier.fillMaxWidth())
                historyBlock(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ReservationConfirmedCard(
    reservation: TableReservation,
    onBookAnother: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .testTag("reservation_confirmation_card"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = EmeraldVegSecondary,
                modifier = Modifier.size(28.dp)
            )
            Column {
                Text(
                    text = "Reservation Confirmed",
                    style = MaterialTheme.typography.titleLarge,
                    color = CreamWhiteInk
                )
                Text(
                    text = "Reference Code: ${reservation.confirmationCode}",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldenOrangeAccent
                )
            }
        }

        HorizontalDivider(color = WarmWoodBorder)

        Surface(
            color = WalnutPanelSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, WarmWoodBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ConfirmationDetailRow("Guest", reservation.customerName)
                ConfirmationDetailRow("Phone", reservation.phoneNumber)
                ConfirmationDetailRow("Party Size", "${reservation.guestCount} Guests")
                ConfirmationDetailRow("Date", reservation.preferredDate)
                ConfirmationDetailRow("Time", reservation.preferredTime)
                if (reservation.specialRequests.isNotBlank()) {
                    ConfirmationDetailRow("Requests", reservation.specialRequests)
                }
            }
        }

        Text(
            text = "Your table booking has been saved to your account. We look forward to welcoming you at Jeeteshwar Cafe.",
            style = MaterialTheme.typography.bodySmall,
            color = WarmStoneSubtext
        )

        OutlinedButton(
            onClick = onBookAnother,
            border = BorderStroke(1.dp, GoldenOrangeAccent),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("reservation_book_another_button")
        ) {
            Text("Make Another Reservation", color = GoldenOrangeAccent)
        }
    }
}

@Composable
private fun ConfirmationDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = WarmStoneSubtext)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = CreamWhiteInk
        )
    }
}

@Composable
private fun MyCloudReservationsPanel(
    state: ReservationListUiState,
    onCancelReservation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = WarmWoodSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EventAvailable,
                    contentDescription = null,
                    tint = GoldenOrangeAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Your Reservations",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = CreamWhiteInk
                )
            }

            when (state) {
                is ReservationListUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = GoldenOrangeAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                is ReservationListUiState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = LuxuryRubyError
                    )
                }
                is ReservationListUiState.Success -> {
                    if (state.reservations.isEmpty()) {
                        Text(
                            text = "You have no reservations yet. Complete the form to book your table at Jeeteshwar Cafe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmStoneSubtext
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.reservations.forEach { booking ->
                                val isConfirmed = booking.parsedStatus == ReservationStatus.CONFIRMED
                                Surface(
                                    color = WalnutPanelSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, WarmWoodBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = booking.confirmationCode,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldenOrangeAccent
                                            )
                                            Surface(
                                                color = if (isConfirmed) {
                                                    EmeraldVegSecondary.copy(alpha = 0.16f)
                                                } else {
                                                    NaturalRedAccent.copy(alpha = 0.18f)
                                                },
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = booking.parsedStatus.displayLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isConfirmed) EmeraldVegSecondary else LuxuryRubyError,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${booking.preferredDate} at ${booking.preferredTime}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = CreamWhiteInk
                                        )
                                        Text(
                                            text = "${booking.customerName} • ${booking.guestCount} Guests • ${booking.phoneNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WarmStoneSubtext
                                        )
                                        if (booking.specialRequests.isNotBlank()) {
                                            Text(
                                                text = "Note: ${booking.specialRequests}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = WarmStoneSubtext
                                            )
                                        }
                                        if (isConfirmed && booking.id.isNotBlank()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(
                                                    onClick = { onCancelReservation(booking.id) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Text(
                                                        text = "Cancel Booking",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = LuxuryRubyError
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
