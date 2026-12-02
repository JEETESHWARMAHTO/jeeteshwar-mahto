package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.billing.BillingUiState
import com.example.billing.BillingViewModel
import com.example.billing.KitchenOrderStatus
import com.example.billing.TableStatus
import com.example.security.ActiveSession
import com.example.security.PermissionGuard
import com.example.security.StaffPermission
import com.example.security.UserRole
import com.example.ui.components.ThermalReceiptDialog
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.KitchenDisplayScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OperationsScreen
import com.example.ui.screens.OrderDeskScreen
import com.example.ui.screens.PosDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TableManagementScreen
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.LocalUserReducedMotion
import com.example.ui.theme.rememberReducedMotion
import com.example.ui.website.CafeWebsiteStore
import com.example.ui.website.RestaurantWebsiteScreen
import kotlinx.coroutines.launch

enum class CafeDestination(
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val adminOnly: Boolean = false,
    val showInMobileBottomBar: Boolean = true
) {
    DASHBOARD(
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_dashboard",
        showInMobileBottomBar = true
    ),
    ORDER_DESK(
        labelRes = R.string.nav_order_desk,
        selectedIcon = Icons.Filled.PointOfSale,
        unselectedIcon = Icons.Outlined.PointOfSale,
        testTag = "nav_tab_order_desk",
        showInMobileBottomBar = true
    ),
    TABLES(
        labelRes = R.string.nav_tables,
        selectedIcon = Icons.Filled.TableRestaurant,
        unselectedIcon = Icons.Outlined.TableRestaurant,
        testTag = "nav_tab_tables",
        showInMobileBottomBar = true
    ),
    KITCHEN(
        labelRes = R.string.nav_kitchen,
        selectedIcon = Icons.Filled.SoupKitchen,
        unselectedIcon = Icons.Outlined.SoupKitchen,
        testTag = "nav_tab_kitchen",
        showInMobileBottomBar = true
    ),
    BILL_HISTORY(
        labelRes = R.string.nav_bill_history,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        testTag = "nav_tab_bill_history",
        showInMobileBottomBar = true
    ),
    OPERATIONS(
        labelRes = R.string.nav_operations,
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_tab_operations",
        showInMobileBottomBar = false
    ),
    MENU_SETTINGS(
        labelRes = R.string.nav_menu_settings,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_menu_settings",
        adminOnly = true,
        showInMobileBottomBar = false
    )
}

@Composable
fun JeeteshwarCafeApp(
    viewModel: BillingViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showOpeningSplash by rememberSaveable { mutableStateOf(true) }
    var showStaffPosPortal by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val websiteStore = remember(context) { CafeWebsiteStore(context.applicationContext) }
    val userReducedMotion by websiteStore.reducedMotionFlow.collectAsStateWithLifecycle(initialValue = false)

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.onConsumeSnackbar()
    }

    val activeSession = uiState.auth.activeSession

    if (showStaffPosPortal) {
        BackHandler {
            showStaffPosPortal = false
        }
    }

    CompositionLocalProvider(LocalUserReducedMotion provides userReducedMotion) {
        val reducedMotion = rememberReducedMotion()

        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = showStaffPosPortal,
                animationSpec = if (reducedMotion) snap() else tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "website_pos_crossfade",
                modifier = Modifier.fillMaxSize()
            ) { inStaffPortal ->
                if (!inStaffPortal) {
                    RestaurantWebsiteScreen(
                        isSplashVisible = showOpeningSplash,
                        reducedMotionEnabled = userReducedMotion,
                        onToggleReducedMotion = {
                            scope.launch { websiteStore.setReducedMotion(!userReducedMotion) }
                        },
                        onOpenStaffPos = { showStaffPosPortal = true }
                    )
                } else if (activeSession == null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Prevent any unauthorized access to billing desk, dashboard, or admin controls
                        LoginScreen(
                            cafeName = uiState.settings.cafeName,
                            authState = uiState.auth,
                            onCompleteFirstRunSetup = viewModel::onCompleteFirstRunSetup,
                            onLogin = viewModel::onLogin,
                            onClearError = viewModel::onClearAuthError
                        )
                        Surface(
                            onClick = { showStaffPosPortal = false },
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 44.dp, start = 16.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("pos_login_back_to_website")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.web_nav_back_to_website),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                } else {
                    AuthenticatedCafeScaffold(
                        activeSession = activeSession,
                        uiState = uiState,
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel,
                        onReturnToWebsite = { showStaffPosPortal = false }
                    )
                }
            }

            // Opening splash crossfade into live homepage
            AnimatedVisibility(
                visible = showOpeningSplash,
                enter = EnterTransition.None,
                exit = if (reducedMotion) {
                    fadeOut(animationSpec = snap())
                } else {
                    fadeOut(animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            targetScale = 1.02f,
                            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                        )
                }
            ) {
                SplashScreen(
                    onFinished = { showOpeningSplash = false }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedCafeScaffold(
    activeSession: ActiveSession,
    uiState: BillingUiState,
    snackbarHostState: SnackbarHostState,
    viewModel: BillingViewModel,
    onReturnToWebsite: () -> Unit
) {
    val allowedDestinations = remember(activeSession.role) {
        CafeDestination.entries.filter { !it.adminOnly || activeSession.role == UserRole.ADMIN }
    }
    val mobileBottomDestinations = remember(allowedDestinations) {
        allowedDestinations.filter { it.showInMobileBottomBar }
    }
    var currentDestination by rememberSaveable { mutableStateOf(CafeDestination.DASHBOARD) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    val tableStates = remember(uiState.billHistory, uiState.kitchenOrders, uiState.reservedTables) {
        uiState.computeTableStates()
    }
    val occupiedTablesCount = remember(tableStates) {
        tableStates.count { it.status == TableStatus.OCCUPIED }
    }
    val activeKitchenCount = remember(uiState.kitchenOrders) {
        uiState.kitchenOrders.count { it.status != KitchenOrderStatus.COMPLETED }
    }
    val lowStockBadgeCount = remember(uiState.ingredients) {
        uiState.ingredients.count { it.isLowStock }
    }

    // Immediately bounce back to Dashboard if role changes to Staff while on Admin tab
    LaunchedEffect(activeSession.role, currentDestination) {
        if (currentDestination.adminOnly && activeSession.role != UserRole.ADMIN) {
            currentDestination = CafeDestination.DASHBOARD
        }
    }

    if (currentDestination != CafeDestination.DASHBOARD) {
        BackHandler {
            currentDestination = CafeDestination.DASHBOARD
        }
    }

    fun badgeFor(destination: CafeDestination): Int = when (destination) {
        CafeDestination.DASHBOARD -> 0
        CafeDestination.ORDER_DESK -> uiState.billSummary.totalItemCount
        CafeDestination.TABLES -> occupiedTablesCount
        CafeDestination.KITCHEN -> activeKitchenCount
        CafeDestination.OPERATIONS -> lowStockBadgeCount
        CafeDestination.BILL_HISTORY -> uiState.shiftStats.unpaidBillCount
        CafeDestination.MENU_SETTINGS -> 0
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Spacer(modifier = Modifier.height(8.dp))
                            Image(
                                painter = painterResource(id = R.drawable.img_jeeteshwar_logo),
                                contentDescription = stringResource(R.string.cd_cafe_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = 1.dp,
                                        color = CafeTheme.extended.heroGoldAccent.copy(alpha = 0.8f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .testTag("nav_rail_brand_logo")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = activeSession.role.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        allowedDestinations.forEach { destination ->
                            val selected = currentDestination == destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = destination },
                                icon = {
                                    DestinationIconWithBadge(
                                        destination = destination,
                                        selected = selected,
                                        badgeCount = badgeFor(destination)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(destination.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        NavigationRailItem(
                            selected = false,
                            onClick = onReturnToWebsite,
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Storefront,
                                    contentDescription = stringResource(R.string.web_nav_back_to_website)
                                )
                            },
                            label = { Text("Website") },
                            modifier = Modifier.testTag("nav_rail_return_website")
                        )

                        NavigationRailItem(
                            selected = false,
                            onClick = { showLogoutConfirmDialog = true },
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.cd_logout)
                                )
                            },
                            label = { Text(stringResource(R.string.btn_logout)) },
                            modifier = Modifier.testTag("nav_logout_button")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        CafeDestinationContent(
                            destination = currentDestination,
                            session = activeSession,
                            uiState = uiState,
                            tableStates = tableStates,
                            viewModel = viewModel,
                            onNavigateDestination = { currentDestination = it }
                        )
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    CompactSessionTopBar(
                        session = activeSession,
                        currentDestination = currentDestination,
                        lowStockCount = lowStockBadgeCount,
                        onOpenInventory = { currentDestination = CafeDestination.OPERATIONS },
                        onOpenSettings = { currentDestination = CafeDestination.MENU_SETTINGS },
                        onReturnToWebsite = onReturnToWebsite,
                        onRequestLogout = { showLogoutConfirmDialog = true }
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mobileBottomDestinations.forEach { destination ->
                            val selected = currentDestination == destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = destination },
                                icon = {
                                    DestinationIconWithBadge(
                                        destination = destination,
                                        selected = selected,
                                        badgeCount = badgeFor(destination)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(destination.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    CafeDestinationContent(
                        destination = currentDestination,
                        session = activeSession,
                        uiState = uiState,
                        tableStates = tableStates,
                        viewModel = viewModel,
                        onNavigateDestination = { currentDestination = it }
                    )
                }
            }
        }
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.dialog_logout_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_logout_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        viewModel.onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text(stringResource(R.string.btn_logout))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    // Thermal Customer Bill Receipt Dialog (58mm/80mm + PrintManager + Item Split + Cancel/Refund)
    uiState.activeReceipt?.let { receipt ->
        val canRefundOrCancel = PermissionGuard.hasPermission(
            role = activeSession.role,
            permission = StaffPermission.REFUND_OR_CANCEL,
            staffPermissions = uiState.settings.staffPermissions
        )
        ThermalReceiptDialog(
            bill = receipt,
            defaultThermalWidth = uiState.settings.defaultThermalWidth,
            canRefundOrCancel = canRefundOrCancel,
            onRecordPayment = { billNum, method, ref ->
                viewModel.onRecordPayment(billNum, method, ref)
            },
            onCancelOrRefund = { billNum, reason ->
                viewModel.onCancelOrRefundBill(billNum, reason)
            },
            onSplitByItems = { billNum, indices ->
                viewModel.onSplitUnpaidBillByItems(billNum, indices)
            },
            onDismiss = viewModel::onDismissReceipt,
            onStartNewBill = viewModel::onStartNewBill
        )
    }
}

@Composable
private fun CompactSessionTopBar(
    session: ActiveSession,
    currentDestination: CafeDestination,
    lowStockCount: Int,
    onOpenInventory: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnToWebsite: () -> Unit,
    onRequestLogout: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (session.role == UserRole.ADMIN) {
                                    Icons.Filled.AdminPanelSettings
                                } else {
                                    Icons.Filled.Badge
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = session.username,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = stringResource(currentDestination.labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenInventory,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("nav_tab_operations")
                    ) {
                        BadgedBox(
                            badge = {
                                if (lowStockCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text(lowStockCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (currentDestination == CafeDestination.OPERATIONS) {
                                    Icons.Filled.Inventory2
                                } else {
                                    Icons.Outlined.Inventory2
                                },
                                contentDescription = stringResource(R.string.nav_operations),
                                tint = if (currentDestination == CafeDestination.OPERATIONS) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    if (session.role == UserRole.ADMIN) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("nav_tab_menu_settings")
                        ) {
                            Icon(
                                imageVector = if (currentDestination == CafeDestination.MENU_SETTINGS) {
                                    Icons.Filled.Tune
                                } else {
                                    Icons.Outlined.Tune
                                },
                                contentDescription = stringResource(R.string.nav_menu_settings),
                                tint = if (currentDestination == CafeDestination.MENU_SETTINGS) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = onReturnToWebsite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_return_website_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = stringResource(R.string.web_nav_back_to_website),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onRequestLogout,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.cd_logout),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun DestinationIconWithBadge(
    destination: CafeDestination,
    selected: Boolean,
    badgeCount: Int
) {
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            }
        }
    ) {
        Icon(
            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
            contentDescription = stringResource(destination.labelRes)
        )
    }
}

@Composable
private fun CafeDestinationContent(
    destination: CafeDestination,
    session: ActiveSession,
    uiState: BillingUiState,
    tableStates: List<com.example.billing.CafeTableState>,
    viewModel: BillingViewModel,
    onNavigateDestination: (CafeDestination) -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    Crossfade(
        targetState = destination,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 130),
        label = "destination_crossfade"
    ) { target ->
        when (target) {
            CafeDestination.DASHBOARD -> {
                PosDashboardScreen(
                    session = session,
                    uiState = uiState,
                    onOpenNewOrder = { onNavigateDestination(CafeDestination.ORDER_DESK) },
                    onOpenTables = { onNavigateDestination(CafeDestination.TABLES) },
                    onOpenKitchen = { onNavigateDestination(CafeDestination.KITCHEN) },
                    onOpenReports = { onNavigateDestination(CafeDestination.BILL_HISTORY) },
                    onOpenInventory = { onNavigateDestination(CafeDestination.OPERATIONS) },
                    onOpenSettings = { onNavigateDestination(CafeDestination.MENU_SETTINGS) },
                    onInspectBill = viewModel::onInspectHistoryBill
                )
            }

            CafeDestination.ORDER_DESK -> {
                OrderDeskScreen(
                    uiState = uiState,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onCategorySelect = viewModel::onCategorySelect,
                    onFoodTypeFilterSelect = viewModel::onFoodTypeFilterSelect,
                    onResetFilters = viewModel::onResetFilters,
                    onIncrementItem = viewModel::onIncrementItem,
                    onDecrementItem = viewModel::onDecrementItem,
                    onAddCustomizedItem = viewModel::onAddCustomizedItem,
                    onIncrementCartLine = viewModel::onIncrementCartLine,
                    onDecrementCartLine = viewModel::onDecrementCartLine,
                    onRemoveCartLine = viewModel::onRemoveCartLine,
                    onClearCart = viewModel::onClearCart,
                    onOrderTypeChange = viewModel::onOrderTypeChange,
                    onTableSelect = viewModel::onTableSelect,
                    onOpenTables = { onNavigateDestination(CafeDestination.TABLES) },
                    onCustomerNameChange = viewModel::onCustomerNameChange,
                    onCustomerMobileChange = viewModel::onCustomerMobileChange,
                    onLoyaltyPointsChange = viewModel::onLoyaltyPointsToRedeemChange,
                    onPromoInputChange = viewModel::onPromoInputChange,
                    onApplyPromo = viewModel::onApplyPromo,
                    onClearPromo = viewModel::onClearPromo,
                    onCollectPaymentNowChange = viewModel::onCollectPaymentNowChange,
                    onPaymentMethodChange = viewModel::onPaymentMethodChange,
                    onPaymentReferenceChange = viewModel::onPaymentReferenceChange,
                    onGenerateBill = { viewModel.onGenerateBill() },
                    onSplitEqual = { parts -> viewModel.onSplitActiveCartEqually(parts) },
                    onOpenMobileBillSheet = viewModel::onOpenMobileBillSheet,
                    onCloseMobileBillSheet = viewModel::onCloseMobileBillSheet
                )
            }

            CafeDestination.TABLES -> {
                TableManagementScreen(
                    tableStates = tableStates,
                    selectedTableCode = uiState.selectedTable,
                    bills = uiState.billHistory,
                    onStartOrderForTable = { tableCode, guestHint ->
                        viewModel.onStartOrderForTable(tableCode, guestHint)
                        onNavigateDestination(CafeDestination.ORDER_DESK)
                    },
                    onInspectBill = viewModel::onInspectHistoryBill,
                    onReserveTable = viewModel::onReserveTable,
                    onReleaseReservedTable = viewModel::onReleaseReservedTable
                )
            }

            CafeDestination.KITCHEN -> {
                KitchenDisplayScreen(
                    tickets = uiState.kitchenOrders,
                    onAdvanceStatus = { kotId, nextStatus ->
                        viewModel.onAdvanceKitchenOrderStatus(kotId, nextStatus)
                    }
                )
            }

            CafeDestination.OPERATIONS -> {
                val canManageInventory = PermissionGuard.hasPermission(
                    role = session.role,
                    permission = StaffPermission.MANAGE_INVENTORY,
                    staffPermissions = uiState.settings.staffPermissions
                )
                OperationsScreen(
                    ingredients = uiState.ingredients,
                    stockHistory = uiState.stockHistory,
                    customers = uiState.customers,
                    bills = uiState.billHistory,
                    canManageInventory = canManageInventory,
                    onAddIngredient = { name, unit, stock, threshold, unitCost ->
                        viewModel.onAddIngredient(name, unit, stock, threshold, unitCost)
                    },
                    onRecordStockPurchase = { ingredientId, qtyAdded, totalCost, note ->
                        viewModel.onRecordStockPurchase(ingredientId, qtyAdded, totalCost, note)
                    },
                    onAdjustStock = { ingredientId, delta, note ->
                        viewModel.onAdjustIngredientStock(ingredientId, delta, note)
                    },
                    onInspectBill = viewModel::onInspectHistoryBill
                )
            }

            CafeDestination.BILL_HISTORY -> {
                val canViewAnalytics = PermissionGuard.hasPermission(
                    role = session.role,
                    permission = StaffPermission.VIEW_ANALYTICS,
                    staffPermissions = uiState.settings.staffPermissions
                )
                HistoryScreen(
                    bills = uiState.billHistory,
                    shiftStats = uiState.shiftStats,
                    analyticsReport = uiState.analyticsReport,
                    selectedAnalyticsPeriod = uiState.selectedAnalyticsPeriod,
                    expenses = uiState.expenses,
                    canViewAnalytics = canViewAnalytics,
                    isAdmin = session.role == UserRole.ADMIN,
                    selectedDateFilter = uiState.selectedDateFilter,
                    selectedPaymentFilter = uiState.selectedPaymentFilter,
                    onSelectAnalyticsPeriod = { period -> viewModel.onSelectAnalyticsPeriod(period) },
                    onAddExpense = { cat, desc, amt -> viewModel.onAddExpense(cat, desc, amt) },
                    onDeleteExpense = viewModel::onDeleteExpense,
                    onMergeUnpaidBills = { billNumbers, table -> viewModel.onMergeUnpaidBills(billNumbers, table) },
                    onSelectDateFilter = viewModel::onSelectDateFilter,
                    onSelectPaymentFilter = viewModel::onSelectPaymentFilter,
                    onInspectBill = viewModel::onInspectHistoryBill
                )
            }

            CafeDestination.MENU_SETTINGS -> {
                SettingsScreen(
                    userRole = session.role,
                    settings = uiState.settings,
                    categories = uiState.categories,
                    categoryCounts = uiState.categoryCounts,
                    menuItems = uiState.menuItems,
                    coupons = uiState.coupons,
                    staffActivities = uiState.staffActivities,
                    existingStaffUsername = uiState.auth.credentials.staffUsername,
                    onUpdateSettings = viewModel::onUpdateSettings,
                    onAddCategory = viewModel::onAddCategory,
                    onRenameCategory = viewModel::onRenameCategory,
                    onDeleteCategory = viewModel::onDeleteCategory,
                    onAddCustomMenuItem = viewModel::onAddCustomMenuItem,
                    onUpdateMenuItem = viewModel::onUpdateMenuItem,
                    onToggleMenuItemAvailability = viewModel::onToggleMenuItemAvailability,
                    onDeleteMenuItem = viewModel::onDeleteMenuItem,
                    onSaveCoupon = { code, desc, isPct, value, minSub ->
                        viewModel.onSaveCoupon(code, desc, isPct, value, minSub)
                    },
                    onToggleCouponActive = viewModel::onToggleCouponActive,
                    onDeleteCoupon = viewModel::onDeleteCoupon,
                    onUpdateStaffPermissions = viewModel::onUpdateStaffPermissions,
                    onSaveStaffAccount = viewModel::onSaveStaffAccount,
                    onChangeAdminPassword = viewModel::onChangeAdminPassword
                )
            }
        }
    }
}
