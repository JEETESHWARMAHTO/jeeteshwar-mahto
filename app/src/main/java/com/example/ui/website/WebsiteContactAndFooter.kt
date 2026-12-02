package com.example.ui.website

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.reservations.ContactInquiry
import com.example.reservations.ReservationViewModel
import com.example.reservations.WebsiteFormValidator
import com.example.reservations.launchInteractiveGoogleSignIn
import com.example.ui.theme.CharcoalCanvas
import com.example.ui.theme.CreamWhiteInk
import com.example.ui.theme.EmeraldVegSecondary
import com.example.ui.theme.GoldenOrangeAccent
import com.example.ui.theme.LuxuryRubyError
import com.example.ui.theme.WalnutPanelSurface
import com.example.ui.theme.WarmStoneSubtext
import com.example.ui.theme.WarmWoodBorder
import com.example.ui.theme.WarmWoodSurface
import com.example.ui.theme.rememberReducedMotion
import com.google.firebase.auth.FirebaseUser

@Composable
fun WebsiteContactSection(
    isWide: Boolean,
    isCompactHeader: Boolean,
    contact: EditableBusinessContact,
    currentUser: FirebaseUser?,
    credentialManager: CredentialManager,
    onEditBusinessDetails: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CharcoalCanvas)
            .padding(vertical = 52.dp, horizontal = 20.dp)
            .testTag("website_contact_section"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
        ) {
            if (isCompactHeader) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    EditorialSectionHeader(
                        eyebrow = stringResource(R.string.web_contact_eyebrow),
                        heading = stringResource(R.string.web_contact_heading),
                        subtitle = "Update with your official restaurant address, phone number, email, and daily service hours."
                    )
                    EditBusinessDetailsButton(onClick = onEditBusinessDetails)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    EditorialSectionHeader(
                        eyebrow = stringResource(R.string.web_contact_eyebrow),
                        heading = stringResource(R.string.web_contact_heading),
                        subtitle = "Update with your official restaurant address, phone number, email, and daily service hours.",
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    EditBusinessDetailsButton(onClick = onEditBusinessDetails)
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            val detailsBlock: @Composable (Modifier) -> Unit = { blockModifier ->
                Column(
                    modifier = blockModifier,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ContactInfoRowCard(
                        icon = Icons.Outlined.LocationOn,
                        label = "Address",
                        value = if (contact.hasRealAddress) contact.address else "Add your restaurant street address & city",
                        isPlaceholder = !contact.hasRealAddress,
                        onClick = {
                            if (contact.hasRealAddress) {
                                openExternalIntent(
                                    context = context,
                                    intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(contact.address)}")),
                                    fallbackMessage = "No maps app found to open directions.",
                                    onShowMessage = onShowMessage
                                )
                            } else {
                                onEditBusinessDetails()
                            }
                        }
                    )
                    ContactInfoRowCard(
                        icon = Icons.Outlined.Call,
                        label = "Phone",
                        value = if (contact.hasRealPhone) contact.phone else "Add your official restaurant phone number",
                        isPlaceholder = !contact.hasRealPhone,
                        onClick = {
                            if (contact.hasRealPhone) {
                                openExternalIntent(
                                    context = context,
                                    intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(contact.phone)}")),
                                    fallbackMessage = "No phone dialer app available on this device.",
                                    onShowMessage = onShowMessage
                                )
                            } else {
                                onEditBusinessDetails()
                            }
                        }
                    )
                    ContactInfoRowCard(
                        icon = Icons.Outlined.Email,
                        label = "Email",
                        value = if (contact.hasRealEmail) contact.email else "Add your official cafe email address",
                        isPlaceholder = !contact.hasRealEmail,
                        onClick = {
                            if (contact.hasRealEmail) {
                                openExternalIntent(
                                    context = context,
                                    intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(contact.email)}")),
                                    fallbackMessage = "No email app found on this device.",
                                    onShowMessage = onShowMessage
                                )
                            } else {
                                onEditBusinessDetails()
                            }
                        }
                    )
                    ContactInfoRowCard(
                        icon = Icons.Outlined.Schedule,
                        label = "Opening Hours",
                        value = if (contact.hasRealHours) contact.openingHours else "Add your daily dining & coffee hours",
                        isPlaceholder = !contact.hasRealHours,
                        onClick = onEditBusinessDetails
                    )
                }
            }

            val mapBlock: @Composable (Modifier) -> Unit = { blockModifier ->
                Surface(
                    color = WarmWoodSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, WarmWoodBorder),
                    modifier = blockModifier
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                        ) {
                            RestaurantPhotoView(
                                source = DishPhotoSource.Drawable(R.drawable.img_interior_patio),
                                contentDescription = "Jeeteshwar Cafe outdoor terrace and entrance",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.35f to CharcoalCanvas.copy(alpha = 0.25f),
                                            1.0f to CharcoalCanvas.copy(alpha = 0.90f)
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp)
                            ) {
                                Text(
                                    text = "JEETESHWAR CAFE",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamWhiteInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (contact.hasRealAddress) {
                                        contact.address
                                    } else {
                                        "Add your street location to enable one-tap interactive map directions."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmStoneSubtext
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (contact.hasRealAddress) "Directions Ready" else "Interactive Map Setup",
                                style = MaterialTheme.typography.labelLarge,
                                color = CreamWhiteInk,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (contact.hasRealAddress) {
                                        openExternalIntent(
                                            context = context,
                                            intent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("geo:0,0?q=${Uri.encode(contact.address)}")
                                            ),
                                            fallbackMessage = "No maps app found to open directions.",
                                            onShowMessage = onShowMessage
                                        )
                                    } else {
                                        onEditBusinessDetails()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldenOrangeAccent,
                                    contentColor = CharcoalCanvas
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("contact_open_map_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Map,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (contact.hasRealAddress) "Open in Maps" else "Set Location",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    detailsBlock(Modifier.weight(1f))
                    mapBlock(Modifier.weight(1.1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    detailsBlock(Modifier.fillMaxWidth())
                    mapBlock(Modifier.fillMaxWidth())
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Real Firestore-backed Guest Contact Inquiry Form
            if (currentUser == null) {
                ContactInquirySignInCard(credentialManager = credentialManager)
            } else {
                key(currentUser.uid) {
                    AuthenticatedContactInquiryCard(user = currentUser)
                }
            }
        }
    }
}

@Composable
private fun EditBusinessDetailsButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, GoldenOrangeAccent),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("contact_edit_details_button")
    ) {
        Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            tint = GoldenOrangeAccent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.web_contact_edit_btn),
            style = MaterialTheme.typography.labelMedium,
            color = GoldenOrangeAccent
        )
    }
}

@Composable
private fun ContactInquirySignInCard(
    credentialManager: CredentialManager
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
            .testTag("contact_inquiry_auth_gate")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MailOutline,
                    contentDescription = null,
                    tint = GoldenOrangeAccent,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Send Us a Message",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CreamWhiteInk
                    )
                    Text(
                        text = "Questions about private dining, group menus, or coffee catering? Sign in with Google to send a verified inquiry.",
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

            OutlinedButton(
                onClick = {
                    if (isLoading) return@OutlinedButton
                    isLoading = true
                    authError = null
                    launchInteractiveGoogleSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = { isLoading = false },
                        onAuthError = { msg ->
                            isLoading = false
                            authError = msg
                        },
                        onAuthCancelled = { isLoading = false }
                    )
                },
                enabled = !isLoading,
                border = BorderStroke(1.dp, GoldenOrangeAccent),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("contact_inquiry_signin_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = GoldenOrangeAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Signing in...", color = GoldenOrangeAccent)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = GoldenOrangeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign in with Google to Message Us", color = GoldenOrangeAccent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedContactInquiryCard(
    user: FirebaseUser
) {
    val reservationViewModel: ReservationViewModel = viewModel(
        key = user.uid,
        factory = ReservationViewModel.factory(currentUserId = user.uid)
    )
    val inquiryState by reservationViewModel.inquiryState.collectAsStateWithLifecycle()

    var senderName by rememberSaveable(user.uid) { mutableStateOf(user.displayName.orEmpty()) }
    var senderEmail by rememberSaveable(user.uid) { mutableStateOf(user.email.orEmpty()) }
    var senderPhone by rememberSaveable(user.uid) { mutableStateOf("") }
    var message by rememberSaveable(user.uid) { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun submitInquiry() {
        val check = WebsiteFormValidator.validateContactInquiryForm(
            senderName = senderName,
            senderEmail = senderEmail,
            senderPhone = senderPhone,
            message = message
        )
        if (!check.isValid) {
            validationError = check.errorMessage
            return
        }
        validationError = null
        reservationViewModel.clearInquiryError()
        reservationViewModel.submitContactInquiry(
            senderName = senderName.trim(),
            senderEmail = senderEmail.trim(),
            senderPhone = senderPhone.trim(),
            message = message.trim()
        )
    }

    val reducedMotion = rememberReducedMotion()

    Surface(
        color = WarmWoodSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("contact_inquiry_form_card")
    ) {
        val submitted: ContactInquiry? = inquiryState.submittedInquiry
        AnimatedContent(
            targetState = submitted,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(180, easing = FastOutSlowInEasing))
                }
            },
            label = "contact_inquiry_confirmation_transition"
        ) { activeSubmitted ->
        if (activeSubmitted != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
                    .testTag("contact_inquiry_confirmed_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldVegSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = "Inquiry Received",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CreamWhiteInk
                        )
                        Text(
                            text = "Reference: ${activeSubmitted.referenceCode}",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldenOrangeAccent
                        )
                    }
                }
                Text(
                    text = "Thank you, ${activeSubmitted.senderName}. Your message has been securely saved and our team will respond to ${activeSubmitted.senderEmail}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmStoneSubtext
                )
                OutlinedButton(
                    onClick = {
                        message = ""
                        reservationViewModel.clearInquiryConfirmation()
                    },
                    border = BorderStroke(1.dp, GoldenOrangeAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("contact_send_another_button")
                ) {
                    Text("Send Another Message", color = GoldenOrangeAccent)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MailOutline,
                        contentDescription = null,
                        tint = GoldenOrangeAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Send Us a Message",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CreamWhiteInk
                        )
                        Text(
                            text = "Ask about group dining, events, dietary options, or general hospitality inquiries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmStoneSubtext
                        )
                    }
                }

                OutlinedTextField(
                    value = senderName,
                    onValueChange = {
                        if (it.length <= 80) {
                            senderName = it
                            validationError = null
                            reservationViewModel.clearInquiryError()
                        }
                    },
                    label = { Text("Your Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_inquiry_name_input")
                )

                OutlinedTextField(
                    value = senderEmail,
                    onValueChange = {
                        if (it.length <= 120) {
                            senderEmail = it
                            validationError = null
                            reservationViewModel.clearInquiryError()
                        }
                    },
                    label = { Text("Email Address") },
                    placeholder = { Text("name@example.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_inquiry_email_input")
                )

                OutlinedTextField(
                    value = senderPhone,
                    onValueChange = {
                        if (it.length <= 20) {
                            senderPhone = it
                            validationError = null
                            reservationViewModel.clearInquiryError()
                        }
                    },
                    label = { Text("Phone Number (Optional)") },
                    placeholder = { Text("+91 98765 43210") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_inquiry_phone_input")
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = {
                        if (it.length <= 600) {
                            message = it
                            validationError = null
                            reservationViewModel.clearInquiryError()
                        }
                    },
                    label = { Text("Message") },
                    placeholder = { Text("Tell us how we can help (minimum 10 characters)...") },
                    supportingText = {
                        Text(
                            text = "${message.length} / 600",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmStoneSubtext
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_inquiry_message_input")
                )

                val errorText = validationError ?: inquiryState.errorMessage
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = LuxuryRubyError,
                        modifier = Modifier.testTag("contact_inquiry_error_text")
                    )
                }

                Button(
                    onClick = ::submitInquiry,
                    enabled = !inquiryState.isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldenOrangeAccent,
                        contentColor = CharcoalCanvas
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("contact_inquiry_submit_button")
                ) {
                    if (inquiryState.isSubmitting) {
                        CircularProgressIndicator(
                            color = CharcoalCanvas,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Sending Message...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Send Message", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ContactInfoRowCard(
    icon: ImageVector,
    label: String,
    value: String,
    isPlaceholder: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = WarmWoodSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, WarmWoodBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = WalnutPanelSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, WarmWoodBorder)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GoldenOrangeAccent,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldenOrangeAccent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isPlaceholder) WarmStoneSubtext else CreamWhiteInk
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebsiteFooterSection(
    contact: EditableBusinessContact,
    reducedMotionEnabled: Boolean,
    onToggleReducedMotion: () -> Unit,
    onNavigateSection: (WebsiteSection) -> Unit,
    onEditBusinessDetails: () -> Unit,
    onOpenStaffPos: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Surface(
        color = WarmWoodSurface,
        modifier = modifier
            .fillMaxWidth()
            .testTag("website_footer_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            HorizontalDivider(color = WarmWoodBorder, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1120.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp, vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Brand Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.clickable { onNavigateSection(WebsiteSection.HOME) }
                ) {
                    JeeteshwarMascotLogo(size = 56.dp)
                    Column {
                        Text(
                            text = stringResource(R.string.web_brand_title),
                            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.4.sp),
                            color = CreamWhiteInk
                        )
                        Text(
                            text = stringResource(R.string.web_hero_quote),
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldenOrangeAccent
                        )
                    }
                }

                // Navigation Links
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        WebsiteSection.HOME,
                        WebsiteSection.ABOUT,
                        WebsiteSection.MENU,
                        WebsiteSection.INTERIOR,
                        WebsiteSection.RESERVE,
                        WebsiteSection.GALLERY,
                        WebsiteSection.CONTACT
                    ).forEach { section ->
                        TextButton(
                            onClick = { onNavigateSection(section) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("footer_link_${section.name.lowercase()}")
                        ) {
                            Text(
                                text = section.navLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = CreamWhiteInk
                            )
                        }
                    }
                }

                // Social Links & Staff Billing Portal
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val handle = contact.instagramHandle.trim().removePrefix("@")
                            if (handle.isNotBlank()) {
                                openExternalIntent(
                                    context = context,
                                    intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/${Uri.encode(handle)}")),
                                    fallbackMessage = "No browser app found to open Instagram.",
                                    onShowMessage = onShowMessage
                                )
                            } else {
                                onEditBusinessDetails()
                            }
                        },
                        border = BorderStroke(1.dp, WarmWoodBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("footer_instagram_button")
                    ) {
                        Text(
                            text = if (contact.instagramHandle.isNotBlank()) {
                                "Instagram • ${contact.instagramHandle}"
                            } else {
                                "Add Instagram"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = CreamWhiteInk
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val handle = contact.facebookHandle.trim().removePrefix("@")
                            if (handle.isNotBlank()) {
                                openExternalIntent(
                                    context = context,
                                    intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://facebook.com/${Uri.encode(handle)}")),
                                    fallbackMessage = "No browser app found to open Facebook.",
                                    onShowMessage = onShowMessage
                                )
                            } else {
                                onEditBusinessDetails()
                            }
                        },
                        border = BorderStroke(1.dp, WarmWoodBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("footer_facebook_button")
                    ) {
                        Text(
                            text = if (contact.facebookHandle.isNotBlank()) {
                                "Facebook • ${contact.facebookHandle}"
                            } else {
                                "Add Facebook"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = CreamWhiteInk
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenStaffPos,
                        border = BorderStroke(1.dp, GoldenOrangeAccent.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("footer_staff_pos_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PointOfSale,
                            contentDescription = null,
                            tint = GoldenOrangeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Staff Billing & POS Portal",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldenOrangeAccent
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleReducedMotion,
                        border = BorderStroke(
                            1.dp,
                            if (reducedMotionEnabled) GoldenOrangeAccent else WarmWoodBorder
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("website_reduced_motion_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessibilityNew,
                            contentDescription = null,
                            tint = if (reducedMotionEnabled) GoldenOrangeAccent else WarmStoneSubtext,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (reducedMotionEnabled) "Motion: Reduced" else "Motion: Smooth",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (reducedMotionEnabled) GoldenOrangeAccent else CreamWhiteInk
                        )
                    }
                }

                HorizontalDivider(color = WarmWoodBorder.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.web_footer_copyright),
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmStoneSubtext
                    )
                }
            }
        }
    }
}

@Composable
fun EditBusinessContactDialog(
    initial: EditableBusinessContact,
    onDismiss: () -> Unit,
    onSave: (EditableBusinessContact) -> Unit
) {
    var address by remember(initial) { mutableStateOf(initial.address) }
    var phone by remember(initial) { mutableStateOf(initial.phone) }
    var email by remember(initial) { mutableStateOf(initial.email) }
    var hours by remember(initial) { mutableStateOf(initial.openingHours) }
    var instagram by remember(initial) { mutableStateOf(initial.instagramHandle) }
    var facebook by remember(initial) { mutableStateOf(initial.facebookHandle) }
    var errorMessage by remember(initial) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWoodSurface,
        titleContentColor = CreamWhiteInk,
        textContentColor = WarmStoneSubtext,
        title = {
            Text(
                text = "Edit Business Details",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Enter your real restaurant contact details to activate map directions, call/email shortcuts, and social links.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmStoneSubtext
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        if (it.length <= 200) {
                            address = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Street Address & City") },
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        if (it.length <= 20) {
                            phone = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        if (it.length <= 120) {
                            email = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Email Address") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hours,
                    onValueChange = {
                        if (it.length <= 120) {
                            hours = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Opening Hours (e.g. Mon–Sun, 10 AM – 11 PM)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instagram,
                    onValueChange = {
                        if (it.length <= 60) {
                            instagram = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Instagram Handle (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = facebook,
                    onValueChange = {
                        if (it.length <= 60) {
                            facebook = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Facebook Page Handle (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = LuxuryRubyError
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val check = WebsiteFormValidator.validateBusinessContactEdits(
                        address = address,
                        phone = phone,
                        email = email,
                        openingHours = hours,
                        instagramHandle = instagram,
                        facebookHandle = facebook
                    )
                    if (!check.isValid) {
                        errorMessage = check.errorMessage
                        return@Button
                    }
                    onSave(
                        EditableBusinessContact(
                            address = address.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            openingHours = hours.trim(),
                            instagramHandle = instagram.trim(),
                            facebookHandle = facebook.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldenOrangeAccent,
                    contentColor = CharcoalCanvas
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_business_contact_button")
            ) {
                Text("Save Details", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel", color = WarmStoneSubtext)
            }
        }
    )
}

private fun openExternalIntent(
    context: Context,
    intent: Intent,
    fallbackMessage: String,
    onShowMessage: (String) -> Unit
) {
    val launched = runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
    if (!launched) {
        onShowMessage(fallbackMessage)
    }
}
