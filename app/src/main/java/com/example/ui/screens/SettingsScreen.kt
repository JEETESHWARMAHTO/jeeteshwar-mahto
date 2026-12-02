package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.billing.BillingEngine
import com.example.billing.CafeSettings
import com.example.billing.CategoryItem
import com.example.billing.CouponItem
import com.example.billing.DishImageCatalog
import com.example.billing.FoodType
import com.example.billing.MenuItem
import com.example.billing.StaffActivityLog
import com.example.billing.ThermalPaperWidth
import com.example.security.InputSanitizer
import com.example.security.StaffPermissions
import com.example.security.UserRole
import com.example.ui.components.FoodTypeBadge
import com.example.ui.components.FoodTypeIndicator
import com.example.ui.theme.CafeTheme
import com.example.ui.theme.MonoPriceStyle

private val GstPresets = listOf(0.0, 5.0, 12.0, 18.0)

@Composable
fun SettingsScreen(
    userRole: UserRole,
    settings: CafeSettings,
    categories: List<CategoryItem>,
    categoryCounts: Map<String, Int>,
    menuItems: List<MenuItem>,
    coupons: List<CouponItem>,
    staffActivities: List<StaffActivityLog>,
    existingStaffUsername: String,
    onUpdateSettings: (CafeSettings) -> Unit,
    onAddCategory: (String) -> Boolean,
    onRenameCategory: (String, String) -> Boolean,
    onDeleteCategory: (String) -> Unit,
    onAddCustomMenuItem: (String, String, Double, String, FoodType, Boolean, String, Boolean, Boolean, Boolean) -> Boolean,
    onUpdateMenuItem: (String, String, String, Double, String, FoodType, Boolean, String, Boolean, Boolean, Boolean) -> Boolean,
    onToggleMenuItemAvailability: (String, Boolean) -> Unit,
    onDeleteMenuItem: (String) -> Unit,
    onSaveCoupon: (String, String, Boolean, Double, Double) -> Boolean,
    onToggleCouponActive: (String, Boolean) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onUpdateStaffPermissions: (StaffPermissions) -> Unit,
    onSaveStaffAccount: (String, String) -> Unit,
    onChangeAdminPassword: (String, String) -> Boolean,
    modifier: Modifier = Modifier
) {
    if (userRole != UserRole.ADMIN) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = stringResource(R.string.admin_restricted_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.admin_restricted_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var editingDish by remember { mutableStateOf<MenuItem?>(null) }
    val categoryNamesById = remember(categories) { categories.associate { it.id to it.name } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoColumn = maxWidth >= 840.dp

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .testTag("admin_settings_list")
        ) {
            item(key = "settings_header", contentType = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1120.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isTwoColumn) {
                item(key = "settings_top_forms", contentType = "two_col_forms") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1120.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CafeBillingConfigCard(settings = settings, onUpdateSettings = onUpdateSettings)
                            CategoryManagerCard(
                                categories = categories,
                                categoryCounts = categoryCounts,
                                onAddCategory = onAddCategory,
                                onRenameCategory = onRenameCategory,
                                onDeleteCategory = onDeleteCategory
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            MenuItemFormCard(
                                categories = categories,
                                editingItem = editingDish,
                                onCancelEdit = { editingDish = null },
                                onAddCustomMenuItem = onAddCustomMenuItem,
                                onUpdateMenuItem = { id, name, desc, price, catId, foodType, isAvailable, imageKey, isSig, isBest, isNew ->
                                    val ok = onUpdateMenuItem(id, name, desc, price, catId, foodType, isAvailable, imageKey, isSig, isBest, isNew)
                                    if (ok) editingDish = null
                                    ok
                                }
                            )
                            StaffAccessCard(
                                existingStaffUsername = existingStaffUsername,
                                onSaveStaffAccount = onSaveStaffAccount,
                                onChangeAdminPassword = onChangeAdminPassword
                            )
                        }
                    }
                }
                item(key = "settings_advanced_row", contentType = "two_col_advanced") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1120.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CouponManagerCard(
                                coupons = coupons,
                                onSaveCoupon = onSaveCoupon,
                                onToggleCouponActive = onToggleCouponActive,
                                onDeleteCoupon = onDeleteCoupon
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            StaffPermissionsCard(
                                permissions = settings.staffPermissions,
                                onUpdatePermissions = onUpdateStaffPermissions
                            )
                            StaffActivityLogCard(activities = staffActivities)
                        }
                    }
                }
            } else {
                item(key = "menu_item_form", contentType = "card") {
                    MenuItemFormCard(
                        categories = categories,
                        editingItem = editingDish,
                        onCancelEdit = { editingDish = null },
                        onAddCustomMenuItem = onAddCustomMenuItem,
                        onUpdateMenuItem = { id, name, desc, price, catId, foodType, isAvailable, imageKey, isSig, isBest, isNew ->
                            val ok = onUpdateMenuItem(id, name, desc, price, catId, foodType, isAvailable, imageKey, isSig, isBest, isNew)
                            if (ok) editingDish = null
                            ok
                        }
                    )
                }
                item(key = "coupon_manager", contentType = "card") {
                    CouponManagerCard(
                        coupons = coupons,
                        onSaveCoupon = onSaveCoupon,
                        onToggleCouponActive = onToggleCouponActive,
                        onDeleteCoupon = onDeleteCoupon
                    )
                }
                item(key = "category_manager", contentType = "card") {
                    CategoryManagerCard(
                        categories = categories,
                        categoryCounts = categoryCounts,
                        onAddCategory = onAddCategory,
                        onRenameCategory = onRenameCategory,
                        onDeleteCategory = onDeleteCategory
                    )
                }
                item(key = "billing_config", contentType = "card") {
                    CafeBillingConfigCard(settings = settings, onUpdateSettings = onUpdateSettings)
                }
                item(key = "staff_permissions", contentType = "card") {
                    StaffPermissionsCard(
                        permissions = settings.staffPermissions,
                        onUpdatePermissions = onUpdateStaffPermissions
                    )
                }
                item(key = "staff_access", contentType = "card") {
                    StaffAccessCard(
                        existingStaffUsername = existingStaffUsername,
                        onSaveStaffAccount = onSaveStaffAccount,
                        onChangeAdminPassword = onChangeAdminPassword
                    )
                }
                item(key = "staff_activity_log", contentType = "card") {
                    StaffActivityLogCard(activities = staffActivities)
                }
            }

            // Lazy-composed Menu Management List (zero stutter even with 200+ dishes)
            item(key = "manage_menu_header", contentType = "section_header") {
                Text(
                    text = "${stringResource(R.string.section_manage_menu_items)} (${menuItems.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1120.dp)
                        .padding(top = 6.dp)
                )
            }

            items(
                items = menuItems,
                key = { it.id },
                contentType = { "manage_menu_row" }
            ) { item ->
                ManageMenuItemRowCard(
                    item = item,
                    categoryName = categoryNamesById[item.categoryId] ?: "Menu",
                    onToggleAvailability = { available -> onToggleMenuItemAvailability(item.id, available) },
                    onEditClick = { editingDish = item },
                    onDeleteClick = {
                        if (editingDish?.id == item.id) editingDish = null
                        onDeleteMenuItem(item.id)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1120.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CafeBillingConfigCard(
    settings: CafeSettings,
    onUpdateSettings: (CafeSettings) -> Unit
) {
    var cafeName by remember { mutableStateOf(settings.cafeName) }
    var gstText by remember { mutableStateOf(settings.gstRatePercent.toString()) }
    var takeawayFeeText by remember { mutableStateOf(settings.takeawayFee.toInt().toString()) }
    var autoDiscountEnabled by remember { mutableStateOf(settings.autoDiscountEnabled) }
    var defaultThermalWidth by remember { mutableStateOf(settings.defaultThermalWidth) }

    LaunchedEffect(settings) {
        cafeName = settings.cafeName
        gstText = settings.gstRatePercent.toString()
        takeawayFeeText = settings.takeawayFee.toInt().toString()
        autoDiscountEnabled = settings.autoDiscountEnabled
        defaultThermalWidth = settings.defaultThermalWidth
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.section_cafe_billing_config),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = cafeName,
                onValueChange = { cafeName = it.take(30) },
                label = { Text(stringResource(R.string.label_cafe_name)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_cafe_name_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.label_gst_rate),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GstPresets.forEach { preset ->
                        FilterChip(
                            selected = gstText.toDoubleOrNull() == preset,
                            onClick = { gstText = preset.toString() },
                            label = { Text("${preset.toInt()}% GST") },
                            modifier = Modifier.testTag("gst_preset_${preset.toInt()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = takeawayFeeText,
                onValueChange = { takeawayFeeText = InputSanitizer.filterDecimalInput(it, 4) },
                label = { Text(stringResource(R.string.label_takeaway_fee)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_takeaway_fee_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_auto_discount),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.desc_auto_discount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = autoDiscountEnabled,
                    onCheckedChange = { autoDiscountEnabled = it },
                    modifier = Modifier.testTag("settings_auto_discount_switch")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Default Thermal Printer Width",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThermalPaperWidth.entries.forEach { width ->
                        FilterChip(
                            selected = defaultThermalWidth == width,
                            onClick = { defaultThermalWidth = width },
                            label = { Text("${width.label} Thermal (${width.columns} cols)") },
                            modifier = Modifier.testTag("printer_width_${width.label}")
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val gst = InputSanitizer.parseValidAmount(gstText, 0.0, 28.0) ?: settings.gstRatePercent
                    val fee = InputSanitizer.parseValidAmount(takeawayFeeText, 0.0, 500.0) ?: settings.takeawayFee
                    onUpdateSettings(
                        settings.copy(
                            cafeName = cafeName,
                            gstRatePercent = gst,
                            autoDiscountEnabled = autoDiscountEnabled,
                            takeawayFee = fee,
                            defaultThermalWidth = defaultThermalWidth
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_save_settings), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CategoryManagerCard(
    categories: List<CategoryItem>,
    categoryCounts: Map<String, Int>,
    onAddCategory: (String) -> Boolean,
    onRenameCategory: (String, String) -> Boolean,
    onDeleteCategory: (String) -> Unit
) {
    var categoryInput by remember { mutableStateOf("") }
    var editingCategoryId by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.section_category_manager),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = categoryInput,
                    onValueChange = { categoryInput = it.take(30) },
                    label = {
                        Text(
                            if (editingCategoryId != null) "Rename Category"
                            else stringResource(R.string.label_new_category)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_category_input")
                )
                Button(
                    onClick = {
                        val editId = editingCategoryId
                        val ok = if (editId != null) {
                            onRenameCategory(editId, categoryInput)
                        } else {
                            onAddCategory(categoryInput)
                        }
                        if (ok) {
                            categoryInput = ""
                            editingCategoryId = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_category_button")
                ) {
                    Text(if (editingCategoryId != null) "Save" else stringResource(R.string.btn_add_category))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    val count = categoryCounts[cat.id] ?: 0
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$count item(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingCategoryId = cat.id
                                        categoryInput = cat.name
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("edit_category_${cat.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Rename category",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (!cat.isBuiltIn) {
                                    IconButton(
                                        onClick = {
                                            if (editingCategoryId == cat.id) {
                                                editingCategoryId = null
                                                categoryInput = ""
                                            }
                                            onDeleteCategory(cat.id)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("delete_category_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete_category),
                                            tint = MaterialTheme.colorScheme.error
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MenuItemFormCard(
    categories: List<CategoryItem>,
    editingItem: MenuItem?,
    onCancelEdit: () -> Unit,
    onAddCustomMenuItem: (String, String, Double, String, FoodType, Boolean, String, Boolean, Boolean, Boolean) -> Boolean,
    onUpdateMenuItem: (String, String, String, Double, String, FoodType, Boolean, String, Boolean, Boolean, Boolean) -> Boolean
) {
    var dishName by remember(editingItem?.id) { mutableStateOf(editingItem?.name.orEmpty()) }
    var dishDescription by remember(editingItem?.id) { mutableStateOf(editingItem?.description.orEmpty()) }
    var priceText by remember(editingItem?.id) {
        mutableStateOf(editingItem?.price?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty())
    }
    var selectedCategoryId by remember(editingItem?.id, categories) {
        mutableStateOf(editingItem?.categoryId ?: categories.firstOrNull()?.id.orEmpty())
    }
    var selectedFoodType by remember(editingItem?.id) { mutableStateOf(editingItem?.foodType ?: FoodType.VEG) }
    var isAvailable by remember(editingItem?.id) { mutableStateOf(editingItem?.isAvailable ?: true) }
    var selectedImagePath by remember(editingItem?.id) {
        mutableStateOf(
            if (editingItem != null) {
                DishImageCatalog.normalizePath(editingItem.imagePath, editingItem.foodType)
            } else {
                DishImageCatalog.defaultPathFor(FoodType.VEG)
            }
        )
    }
    var userPickedImageManually by remember(editingItem?.id) { mutableStateOf(editingItem != null) }
    var isSignature by remember(editingItem?.id) { mutableStateOf(editingItem?.isSignature ?: false) }
    var isBestseller by remember(editingItem?.id) { mutableStateOf(editingItem?.isBestseller ?: false) }
    var isNewArrival by remember(editingItem?.id) { mutableStateOf(editingItem?.isNewArrival ?: false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val extended = CafeTheme.extended
    val availableImageOptions = remember(selectedFoodType) {
        DishImageCatalog.optionsFor(selectedFoodType)
    }
    val invalidNameError = stringResource(R.string.error_invalid_dish_name)
    val invalidPriceError = stringResource(R.string.error_invalid_dish_price)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.RestaurantMenu, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (editingItem != null) {
                        "Edit: ${editingItem.name}"
                    } else {
                        stringResource(R.string.section_add_custom_item)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Explicit VEG / NON-VEG Food Type Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.label_food_type),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = selectedFoodType == FoodType.VEG,
                        onClick = {
                            selectedFoodType = FoodType.VEG
                            if (!userPickedImageManually || !selectedImagePath.startsWith("images/veg/")) {
                                selectedImagePath = DishImageCatalog.defaultPathFor(FoodType.VEG)
                            }
                        },
                        leadingIcon = { FoodTypeIndicator(foodType = FoodType.VEG) },
                        label = {
                            Text(
                                text = stringResource(R.string.filter_food_veg),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedFoodType == FoodType.VEG,
                            selectedBorderColor = extended.vegIndicator,
                            selectedBorderWidth = 1.5.dp
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_food_type_veg")
                    )

                    FilterChip(
                        selected = selectedFoodType == FoodType.NON_VEG,
                        onClick = {
                            selectedFoodType = FoodType.NON_VEG
                            if (!userPickedImageManually || !selectedImagePath.startsWith("images/non-veg/")) {
                                selectedImagePath = DishImageCatalog.defaultPathFor(FoodType.NON_VEG)
                            }
                        },
                        leadingIcon = { FoodTypeIndicator(foodType = FoodType.NON_VEG) },
                        label = {
                            Text(
                                text = stringResource(R.string.filter_food_non_veg),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedFoodType == FoodType.NON_VEG,
                            selectedBorderColor = extended.nonVegIndicator,
                            selectedBorderWidth = 1.5.dp
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_food_type_non_veg")
                    )
                }
            }

            OutlinedTextField(
                value = dishName,
                onValueChange = {
                    dishName = it.take(48)
                    errorMessage = null
                },
                label = { Text(stringResource(R.string.label_dish_name)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_dish_name_input")
            )

            OutlinedTextField(
                value = dishDescription,
                onValueChange = { dishDescription = it.take(120) },
                label = { Text(stringResource(R.string.label_dish_description)) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_dish_desc_input")
            )

            OutlinedTextField(
                value = priceText,
                onValueChange = { value ->
                    priceText = InputSanitizer.filterDecimalInput(value, 5)
                    errorMessage = null
                },
                label = { Text(stringResource(R.string.label_dish_price)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_dish_price_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.label_dish_category),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategoryId == category.id,
                            onClick = { selectedCategoryId = category.id },
                            label = { Text(category.name) },
                            modifier = Modifier.testTag("custom_dish_cat_${category.id}")
                        )
                    }
                }
            }

            // Organized Veg / Non-Veg Food Photo Picker (WebP assets)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.label_dish_image),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = availableImageOptions,
                        key = { it.path }
                    ) { option ->
                        val isChosen = selectedImagePath == option.path
                        val thumbRequest = remember(option.path) {
                            ImageRequest.Builder(context)
                                .data("file:///android_asset/${option.path}")
                                .crossfade(120)
                                .build()
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChosen) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = BorderStroke(
                                width = if (isChosen) 2.dp else 1.dp,
                                color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .width(114.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedImagePath = option.path
                                    userPickedImageManually = true
                                }
                                .testTag("dish_image_option_${option.path}")
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AsyncImage(
                                    model = thumbRequest,
                                    contentDescription = option.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isChosen) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.label_is_available), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.desc_is_available),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = isAvailable,
                    onCheckedChange = { isAvailable = it },
                    modifier = Modifier.testTag("custom_dish_available_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.label_is_signature), style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = isSignature,
                    onCheckedChange = { isSignature = it },
                    modifier = Modifier.testTag("custom_dish_signature_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.label_is_bestseller), style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = isBestseller,
                    onCheckedChange = { isBestseller = it },
                    modifier = Modifier.testTag("custom_dish_bestseller_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.label_is_new_arrival), style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = isNewArrival,
                    onCheckedChange = { isNewArrival = it },
                    modifier = Modifier.testTag("custom_dish_new_arrival_switch")
                )
            }

            errorMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingItem != null) {
                    OutlinedButton(
                        onClick = onCancelEdit,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("cancel_edit_dish_button")
                    ) {
                        Text(stringResource(R.string.btn_cancel_edit))
                    }
                }

                Button(
                    onClick = {
                        val trimmedName = InputSanitizer.sanitizeSingleLine(dishName, 48)
                        val parsedPrice = InputSanitizer.parseValidAmount(priceText, 1.0, 50_000.0)
                        when {
                            trimmedName.isEmpty() -> errorMessage = invalidNameError
                            parsedPrice == null -> errorMessage = invalidPriceError
                            else -> {
                                val targetCatId = selectedCategoryId.ifBlank { categories.firstOrNull()?.id.orEmpty() }
                                val success = if (editingItem != null) {
                                    onUpdateMenuItem(
                                        editingItem.id,
                                        trimmedName,
                                        dishDescription,
                                        parsedPrice,
                                        targetCatId,
                                        selectedFoodType,
                                        isAvailable,
                                        selectedImagePath,
                                        isSignature,
                                        isBestseller,
                                        isNewArrival
                                    )
                                } else {
                                    onAddCustomMenuItem(
                                        trimmedName,
                                        dishDescription,
                                        parsedPrice,
                                        targetCatId,
                                        selectedFoodType,
                                        isAvailable,
                                        selectedImagePath,
                                        isSignature,
                                        isBestseller,
                                        isNewArrival
                                    )
                                }
                                if (success && editingItem == null) {
                                    dishName = ""
                                    dishDescription = ""
                                    priceText = ""
                                    isAvailable = true
                                    isSignature = false
                                    isBestseller = false
                                    isNewArrival = false
                                    userPickedImageManually = false
                                }
                                errorMessage = null
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("add_custom_dish_button")
                ) {
                    Icon(
                        imageVector = if (editingItem != null) Icons.Filled.Check else Icons.Filled.AddCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (editingItem != null) R.string.btn_update_menu_item else R.string.btn_add_to_menu
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ManageMenuItemRowCard(
    item: MenuItem,
    categoryName: String,
    onToggleAvailability: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val formattedPrice = remember(item.price) { BillingEngine.formatRupees(item.price) }
    val thumbRequest = remember(item.imagePath, item.imageKey, item.foodType) {
        val model = DishImageCatalog.toCoilModel(item.imagePath, item.imageKey, item.foodType)
        ImageRequest.Builder(context)
            .data(model)
            .crossfade(120)
            .build()
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AsyncImage(
                    model = thumbRequest,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .alpha(if (item.isAvailable) 1f else 0.45f)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (item.isAvailable) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FoodTypeBadge(foodType = item.foodType)
                        Text(
                            text = "$categoryName • $formattedPrice",
                            style = MonoPriceStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (item.isAvailable) {
                            stringResource(R.string.status_available)
                        } else {
                            stringResource(R.string.badge_unavailable)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isAvailable) {
                            CafeTheme.extended.vegIndicator
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = item.isAvailable,
                    onCheckedChange = onToggleAvailability,
                    modifier = Modifier.testTag("toggle_available_${item.id}")
                )
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_dish_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.cd_edit_dish),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_dish_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_dish),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun StaffAccessCard(
    existingStaffUsername: String,
    onSaveStaffAccount: (String, String) -> Unit,
    onChangeAdminPassword: (String, String) -> Boolean
) {
    var staffUsername by remember(existingStaffUsername) {
        mutableStateOf(existingStaffUsername.ifBlank { "staff" })
    }
    var staffPassword by remember { mutableStateOf("") }
    var currentAdminPassword by remember { mutableStateOf("") }
    var newAdminPassword by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.section_staff_access),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = staffUsername,
                onValueChange = { staffUsername = it.take(32) },
                label = { Text(stringResource(R.string.label_username)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_staff_username_input")
            )

            OutlinedTextField(
                value = staffPassword,
                onValueChange = { staffPassword = it },
                label = { Text(stringResource(R.string.label_password)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_staff_password_input")
            )

            Button(
                onClick = {
                    onSaveStaffAccount(staffUsername, staffPassword)
                    staffPassword = ""
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("save_staff_credentials_button")
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_save_staff_account), fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Rotate Admin Password",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = currentAdminPassword,
                onValueChange = { currentAdminPassword = it },
                label = { Text("Current Admin Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("current_admin_password_input")
            )

            OutlinedTextField(
                value = newAdminPassword,
                onValueChange = { newAdminPassword = it },
                label = { Text("New Admin Password (min 6 chars)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_admin_password_input")
            )

            OutlinedButton(
                onClick = {
                    if (onChangeAdminPassword(currentAdminPassword, newAdminPassword)) {
                        currentAdminPassword = ""
                        newAdminPassword = ""
                    }
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("update_admin_password_button")
            ) {
                Text("Update Admin Password", fontWeight = FontWeight.Bold)
            }
        }
    }
}
