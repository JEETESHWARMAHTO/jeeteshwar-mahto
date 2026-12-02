package com.example.ui.website

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reservations.attemptAutoGoogleSignIn
import com.example.reservations.authStateFlow
import com.example.reservations.signOutGoogleGuest
import com.example.ui.theme.CharcoalCanvas
import com.example.ui.theme.CreamWhiteInk
import com.example.ui.theme.GoldenOrangeAccent
import com.example.ui.theme.WarmStoneSubtext
import com.example.ui.theme.WarmWoodBorder
import com.example.ui.theme.WarmWoodSurface
import com.example.ui.theme.rememberReducedMotion
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantWebsiteScreen(
    isSplashVisible: Boolean = false,
    reducedMotionEnabled: Boolean = false,
    onToggleReducedMotion: () -> Unit = {},
    onOpenStaffPos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val websiteStore = remember(context) { CafeWebsiteStore(context.applicationContext) }
    val snackbarHostState = remember { SnackbarHostState() }
    val effectiveReducedMotion = rememberReducedMotion()

    // Unified Firebase Auth + Credential Manager state shared cleanly across Reservation & Contact sections
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        attemptAutoGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope
        )
    }

    val contactInfo by websiteStore.contactInfoFlow.collectAsStateWithLifecycle(
        initialValue = EditableBusinessContact()
    )
    val menuOverrides by websiteStore.menuOverridesFlow.collectAsStateWithLifecycle(
        initialValue = emptyMap()
    )

    val resolvedMenu = remember(menuOverrides) {
        JeeteshwarWebsiteCatalog.defaultSampleMenu.map { item ->
            val custom = menuOverrides[item.id]
            if (custom != null) {
                val parsedPrice = JeeteshwarWebsiteCatalog.parsePriceInrOrDefault(
                    priceLabel = custom.priceLabel,
                    fallback = item.priceInr
                )
                item.copy(
                    name = custom.name.ifBlank { item.name },
                    description = custom.description.ifBlank { item.description },
                    priceInr = parsedPrice,
                    samplePriceLabel = custom.priceLabel.ifBlank { "₹$parsedPrice" }
                )
            } else {
                item
            }
        }
    }

    val vegCount = remember(resolvedMenu) { resolvedMenu.count { it.isVeg } }
    val nonVegCount = remember(resolvedMenu) { resolvedMenu.count { !it.isVeg } }

    var selectedDietaryFilter by rememberSaveable { mutableStateOf(WebsiteDietaryFilter.ALL) }
    var selectedCategory by rememberSaveable { mutableStateOf(WebsiteMenuCategory.ALL) }
    var selectedSortOrder by rememberSaveable { mutableStateOf(WebsiteMenuSortOrder.DEFAULT) }
    var menuSearchQuery by rememberSaveable { mutableStateOf("") }
    var cartQuantities by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showHeroVideoDialog by remember { mutableStateOf(false) }
    var pendingReservationNote by remember { mutableStateOf<String?>(null) }
    var showMobileDrawer by remember { mutableStateOf(false) }
    var lightboxPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var editingMenuItem by remember { mutableStateOf<WebsiteMenuItem?>(null) }
    var showEditContactDialog by remember { mutableStateOf(false) }
    var activeScrollJob by remember { mutableStateOf<Job?>(null) }

    val visibleMenuItems = remember(
        resolvedMenu,
        selectedDietaryFilter,
        selectedCategory,
        menuSearchQuery,
        selectedSortOrder
    ) {
        JeeteshwarWebsiteCatalog.filterMenuItems(
            items = resolvedMenu,
            dietaryFilter = selectedDietaryFilter,
            category = selectedCategory,
            searchQuery = menuSearchQuery,
            sortOrder = selectedSortOrder
        )
    }

    val cartEntries = remember(cartQuantities, resolvedMenu) {
        if (cartQuantities.isEmpty()) {
            emptyList()
        } else {
            resolvedMenu.mapNotNull { item ->
                val qty = cartQuantities[item.id] ?: 0
                if (qty > 0) WebsiteCartEntry(item = item, quantity = qty) else null
            }
        }
    }
    val cartTotalItems = remember(cartEntries) { cartEntries.sumOf { it.quantity } }
    val cartTotalInr = remember(cartEntries) { cartEntries.sumOf { it.lineTotalInr } }

    val indexedGalleryPhotos = remember { JeeteshwarWebsiteCatalog.photoGallery.withIndex().toList() }

    // Scroll state is NEVER read directly in RestaurantWebsiteScreen composition so finger
    // scrolling causes ZERO root recompositions or layout passes per scroll pixel!
    val listState = rememberLazyListState()

    fun showFeedback(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    fun addItemToCart(item: WebsiteMenuItem) {
        val current = cartQuantities[item.id] ?: 0
        if (current < 20) {
            cartQuantities = cartQuantities + (item.id to (current + 1))
        }
    }

    fun decrementItemFromCart(item: WebsiteMenuItem) {
        val current = cartQuantities[item.id] ?: 0
        cartQuantities = if (current <= 1) {
            cartQuantities - item.id
        } else {
            cartQuantities + (item.id to (current - 1))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalCanvas)
            .testTag("jeeteshwar_restaurant_website")
    ) {
        val availableWidth = maxWidth
        val isWideNav = availableWidth >= 840.dp
        val isWideHero = availableWidth >= 720.dp
        val isWideTwoCol = availableWidth >= 760.dp
        val isWideReservation = availableWidth >= 820.dp
        val isWideContact = availableWidth >= 780.dp
        val isCompactContactHeader = availableWidth < 540.dp
        val isCompactMenuBar = availableWidth < 460.dp

        val menuColumns = when {
            availableWidth >= 1024.dp -> 4
            availableWidth >= 680.dp -> 3
            else -> 2
        }
        val isCompactMenuGrid = availableWidth < 680.dp
        val galleryColumns = when {
            availableWidth >= 960.dp -> 4
            availableWidth >= 600.dp -> 3
            else -> 2
        }

        val menuRows = remember(visibleMenuItems, menuColumns) {
            visibleMenuItems.chunked(menuColumns)
        }
        val galleryRows = remember(indexedGalleryPhotos, galleryColumns) {
            indexedGalleryPhotos.chunked(galleryColumns)
        }
        val scrollLayoutMap = remember(menuRows.size, galleryRows.size) {
            WebsiteScrollLayoutMap(
                menuRowSlotCount = menuRows.size.coerceAtLeast(1),
                galleryRowCount = galleryRows.size
            )
        }

        fun scrollToSection(section: WebsiteSection) {
            showMobileDrawer = false
            activeScrollJob?.cancel()
            val targetIndex = scrollLayoutMap.indexFor(section)
            activeScrollJob = scope.launch {
                if (effectiveReducedMotion) {
                    listState.scrollToItem(targetIndex)
                } else {
                    listState.animateScrollToItem(targetIndex)
                }
            }
        }

        Scaffold(
            containerColor = CharcoalCanvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                // Sticky Editorial Navigation Bar in standard Material 3 Scaffold topBar slot
                WebsiteTopNavBar(
                    isWideScreen = isWideNav,
                    listState = listState,
                    scrollLayoutMap = scrollLayoutMap,
                    onNavigateSection = ::scrollToSection,
                    onOpenMobileDrawer = { showMobileDrawer = true },
                    onOpenStaffPos = onOpenStaffPos
                )
            },
            bottomBar = {
                WebsiteCartBottomBar(
                    itemCount = cartTotalItems,
                    totalInr = cartTotalInr,
                    onOpenCart = { showCartSheet = true }
                )
            },
            floatingActionButton = {
                WebsiteBackToTopFab(
                    listState = listState,
                    onClick = { scrollToSection(WebsiteSection.HOME) }
                )
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            // Fully Virtualized Editorial Hospitality Scroll Experience
            // Bounded directly by Scaffold content insets + imePadding for unobstructed 60/120fps scrolling.
            LazyColumn(
                state = listState,
                userScrollEnabled = true,
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(CharcoalCanvas)
                    .padding(innerPadding)
                    .imePadding()
                    .testTag("website_main_scroll_list")
            ) {
                    // 0: Pure-Compose Hero Section (Zero AndroidView blocking scroll gestures)
                    item(key = "section_hero", contentType = "hero") {
                        WebsiteHeroSection(
                            isWide = isWideHero,
                            isSplashVisible = isSplashVisible,
                            onExploreMenu = { scrollToSection(WebsiteSection.MENU) },
                            onReserveTable = { scrollToSection(WebsiteSection.RESERVE) },
                            onScrollToAbout = { scrollToSection(WebsiteSection.ABOUT) },
                            onWatchCafeTour = { showHeroVideoDialog = true }
                        )
                    }

                    // 1: About Us
                    item(key = "section_about", contentType = "about") {
                        WebsiteAboutSection(isWide = isWideTwoCol)
                    }

                    // 2: Menu Header (ALL MENU / VEG / NON-VEG + Search + Price Sort + Categories)
                    item(key = "section_menu_header", contentType = "menu_header") {
                        WebsiteMenuHeader(
                            totalCount = resolvedMenu.size,
                            vegCount = vegCount,
                            nonVegCount = nonVegCount,
                            visibleCount = visibleMenuItems.size,
                            isCompactWidth = isCompactMenuBar,
                            selectedDietaryFilter = selectedDietaryFilter,
                            selectedCategory = selectedCategory,
                            selectedSortOrder = selectedSortOrder,
                            searchQuery = menuSearchQuery,
                            onSelectDietaryFilter = { selectedDietaryFilter = it },
                            onSelectCategory = { selectedCategory = it },
                            onSelectSortOrder = { selectedSortOrder = it },
                            onSearchQueryChange = { menuSearchQuery = it }
                        )
                    }

                    // 3..N: Virtualized Menu Dish Rows (or Empty State Row)
                    if (menuRows.isEmpty()) {
                        item(key = "section_menu_empty", contentType = "menu_empty") {
                            WebsiteMenuEmptyRow(
                                dietaryFilter = selectedDietaryFilter,
                                category = selectedCategory,
                                searchQuery = menuSearchQuery,
                                onResetFilters = {
                                    selectedDietaryFilter = WebsiteDietaryFilter.ALL
                                    selectedCategory = WebsiteMenuCategory.ALL
                                    selectedSortOrder = WebsiteMenuSortOrder.DEFAULT
                                    menuSearchQuery = ""
                                }
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = menuRows,
                            key = { _, row -> "menu_row_${row.joinToString("_") { it.id }}" },
                            contentType = { _, _ -> "menu_row" }
                        ) { rowIndex, rowItems ->
                            WebsiteMenuDishRow(
                                rowItems = rowItems,
                                columns = menuColumns,
                                isCompactGrid = isCompactMenuGrid,
                                isLastRow = rowIndex == menuRows.lastIndex,
                                cartQuantities = cartQuantities,
                                onAddToCart = ::addItemToCart,
                                onDecrementCart = ::decrementItemFromCart,
                                onEditItem = { editingMenuItem = it }
                            )
                        }
                    }

                    // Interior Showcase
                    item(key = "section_interior", contentType = "interior") {
                        WebsiteInteriorSection(
                            photos = JeeteshwarWebsiteCatalog.interiorShowcase,
                            isWide = isWideTwoCol,
                            onOpenLightbox = { photo ->
                                val idx = JeeteshwarWebsiteCatalog.photoGallery.indexOfFirst { it.id == photo.id }
                                lightboxPhotoIndex = if (idx >= 0) idx else 0
                            }
                        )
                    }

                    // Special Experiences
                    item(key = "section_experiences", contentType = "experiences") {
                        WebsiteExperiencesSection(isWide = isWideTwoCol)
                    }

                    // Table Reservation (Firebase Firestore + Credential Manager)
                    item(key = "section_reservation", contentType = "reservation") {
                        WebsiteReservationSection(
                            isWide = isWideReservation,
                            currentUser = currentUser,
                            credentialManager = credentialManager,
                            prefilledRequestNote = pendingReservationNote,
                            onConsumePrefilledRequest = { pendingReservationNote = null },
                            onSignOut = {
                                signOutGoogleGuest(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                                showFeedback("Signed out of your guest account.")
                            }
                        )
                    }

                    // Photo Gallery Header
                    item(key = "section_gallery_header", contentType = "gallery_header") {
                        WebsiteGalleryHeader()
                    }

                    // Virtualized Photo Gallery Rows
                    itemsIndexed(
                        items = galleryRows,
                        key = { _, row -> "gallery_row_${row.first().value.id}" },
                        contentType = { _, _ -> "gallery_row" }
                    ) { rowIndex, rowEntries ->
                        WebsiteGalleryPhotoRow(
                            rowEntries = rowEntries,
                            columns = galleryColumns,
                            isLastRow = rowIndex == galleryRows.lastIndex,
                            onSelectPhotoIndex = { index -> lightboxPhotoIndex = index }
                        )
                    }

                    // Location, Contact & Guest Inquiry Form
                    item(key = "section_contact", contentType = "contact") {
                        WebsiteContactSection(
                            isWide = isWideContact,
                            isCompactHeader = isCompactContactHeader,
                            contact = contactInfo,
                            currentUser = currentUser,
                            credentialManager = credentialManager,
                            onEditBusinessDetails = { showEditContactDialog = true },
                            onShowMessage = ::showFeedback
                        )
                    }

                    // Editorial Footer
                    item(key = "section_footer", contentType = "footer") {
                        WebsiteFooterSection(
                            contact = contactInfo,
                            reducedMotionEnabled = reducedMotionEnabled,
                            onToggleReducedMotion = {
                                onToggleReducedMotion()
                                showFeedback(
                                    if (!reducedMotionEnabled) {
                                        "Reduced Motion enabled for minimal animations."
                                    } else {
                                        "Smooth animations restored."
                                    }
                                )
                            },
                            onNavigateSection = ::scrollToSection,
                            onEditBusinessDetails = { showEditContactDialog = true },
                            onOpenStaffPos = onOpenStaffPos,
                            onShowMessage = ::showFeedback
                        )
                    }
            }
        }

        // Smooth Mobile Navigation Drawer Sheet
        if (showMobileDrawer) {
            val activeSection = scrollLayoutMap.sectionForIndex(listState.firstVisibleItemIndex)
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showMobileDrawer = false },
                sheetState = sheetState,
                containerColor = WarmWoodSurface,
                contentColor = CreamWhiteInk
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JeeteshwarMascotLogo(size = 44.dp)
                        Column {
                            Text(
                                text = "JEETESHWAR CAFE",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CreamWhiteInk
                            )
                            Text(
                                text = "Where Every Moment Tastes Special.",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldenOrangeAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = WarmWoodBorder)
                    Spacer(modifier = Modifier.height(6.dp))

                    listOf(
                        WebsiteSection.HOME,
                        WebsiteSection.ABOUT,
                        WebsiteSection.MENU,
                        WebsiteSection.INTERIOR,
                        WebsiteSection.GALLERY,
                        WebsiteSection.CONTACT
                    ).forEach { section ->
                        val isActive = section == activeSection
                        TextButton(
                            onClick = { scrollToSection(section) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("drawer_link_${section.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Text(
                                    text = section.navLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isActive) GoldenOrangeAccent else CreamWhiteInk
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { scrollToSection(WebsiteSection.RESERVE) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldenOrangeAccent,
                            contentColor = CharcoalCanvas
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("drawer_reserve_button")
                    ) {
                        Text("Reserve a Table", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = {
                            showMobileDrawer = false
                            onOpenStaffPos()
                        },
                        border = BorderStroke(1.dp, WarmWoodBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("drawer_staff_pos_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PointOfSale,
                            contentDescription = null,
                            tint = WarmStoneSubtext,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Staff POS & Billing", color = CreamWhiteInk)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = {
                            onToggleReducedMotion()
                            showFeedback(
                                if (!reducedMotionEnabled) {
                                    "Reduced Motion enabled."
                                } else {
                                    "Smooth animations restored."
                                }
                            )
                        },
                        border = BorderStroke(
                            1.dp,
                            if (reducedMotionEnabled) GoldenOrangeAccent else WarmWoodBorder
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("drawer_reduced_motion_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessibilityNew,
                            contentDescription = null,
                            tint = if (reducedMotionEnabled) GoldenOrangeAccent else WarmStoneSubtext,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (reducedMotionEnabled) "Accessibility: Reduced Motion On" else "Accessibility: Smooth Motion",
                            color = if (reducedMotionEnabled) GoldenOrangeAccent else CreamWhiteInk
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Interactive Menu Selection Cart Sheet (real totals, copy summary, or attach to table reservation)
        if (showCartSheet) {
            WebsiteCartSheet(
                entries = cartEntries,
                onIncrement = ::addItemToCart,
                onDecrement = ::decrementItemFromCart,
                onClearCart = {
                    cartQuantities = emptyMap()
                    showCartSheet = false
                    showFeedback("Menu selection cleared.")
                },
                onCopySummary = {
                    val summary = JeeteshwarWebsiteCatalog.formatCartSummaryText(cartEntries)
                    if (summary.isNotBlank()) {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("JEETESHWAR CAFE Menu Selection", summary))
                        showCartSheet = false
                        showFeedback("Order summary copied to clipboard.")
                    }
                },
                onReserveWithSelection = {
                    val summary = JeeteshwarWebsiteCatalog.formatCartSummaryText(cartEntries)
                    if (summary.isNotBlank()) {
                        pendingReservationNote = summary
                    }
                    showCartSheet = false
                    scrollToSection(WebsiteSection.RESERVE)
                    showFeedback("Menu selection attached to your table reservation.")
                },
                onDismiss = { showCartSheet = false }
            )
        }
    }

    // Full-Screen Photo Gallery Lightbox
    lightboxPhotoIndex?.let { idx ->
        GalleryLightboxDialog(
            photos = JeeteshwarWebsiteCatalog.photoGallery,
            selectedIndex = idx,
            onSelectIndex = { lightboxPhotoIndex = it },
            onDismiss = { lightboxPhotoIndex = null }
        )
    }

    // Isolated On-Demand Cafe Tour Video Dialog (never sits inside LazyColumn)
    if (showHeroVideoDialog) {
        HeroCafeTourVideoDialog(
            onDismiss = { showHeroVideoDialog = false }
        )
    }

    // Editable Sample Menu Item Dialog
    editingMenuItem?.let { item ->
        EditWebsiteMenuItemDialog(
            item = item,
            onDismiss = { editingMenuItem = null },
            onSave = { override ->
                scope.launch {
                    websiteStore.saveMenuOverride(item.id, override)
                    snackbarHostState.showSnackbar("Updated \"${override.name}\" on your menu.")
                }
                editingMenuItem = null
            }
        )
    }

    // Editable Business Contact Details Dialog
    if (showEditContactDialog) {
        EditBusinessContactDialog(
            initial = contactInfo,
            onDismiss = { showEditContactDialog = false },
            onSave = { updated ->
                scope.launch {
                    websiteStore.saveContactInfo(updated)
                    snackbarHostState.showSnackbar("Business contact details saved.")
                }
                showEditContactDialog = false
            }
        )
    }
}

/**
 * Isolated composable for the Back-to-Top button so scroll-state reads only ever recompose
 * this tiny FAB instead of the entire Scaffold or LazyColumn.
 */
@Composable
private fun WebsiteBackToTopFab(
    listState: LazyListState,
    onClick: () -> Unit
) {
    val showBackToTop by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 }
    }
    AnimatedVisibility(
        visible = showBackToTop,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
    ) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = GoldenOrangeAccent,
            contentColor = CharcoalCanvas,
            shape = CircleShape,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("website_back_to_top_button")
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = "Back to top"
            )
        }
    }
}
