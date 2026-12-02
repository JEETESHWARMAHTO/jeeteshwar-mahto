package com.example.ui.website

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R

enum class WebsiteSection(val navLabel: String, val itemIndex: Int) {
    HOME("Home", 0),
    ABOUT("About", 1),
    MENU("Menu", 2),
    INTERIOR("Interior", 3),
    EXPERIENCES("Experiences", 4),
    RESERVE("Reserve", 5),
    GALLERY("Gallery", 6),
    CONTACT("Contact", 7)
}

/**
 * Computes exact LazyColumn item indices when Menu rows and Photo Gallery rows are
 * virtualized as individual LazyColumn items for smooth 60/120fps touch scrolling.
 */
@Immutable
data class WebsiteScrollLayoutMap(
    val menuRowSlotCount: Int,
    val galleryRowCount: Int
) {
    private val safeMenuSlots: Int = menuRowSlotCount.coerceAtLeast(1)
    private val safeGalleryRows: Int = galleryRowCount.coerceAtLeast(0)

    val heroIndex: Int = 0
    val aboutIndex: Int = 1
    val menuHeaderIndex: Int = 2
    val interiorIndex: Int = menuHeaderIndex + 1 + safeMenuSlots
    val experiencesIndex: Int = interiorIndex + 1
    val reserveIndex: Int = experiencesIndex + 1
    val galleryHeaderIndex: Int = reserveIndex + 1
    val contactIndex: Int = galleryHeaderIndex + 1 + safeGalleryRows
    val footerIndex: Int = contactIndex + 1
    val totalItemCount: Int = footerIndex + 1

    fun indexFor(section: WebsiteSection): Int = when (section) {
        WebsiteSection.HOME -> heroIndex
        WebsiteSection.ABOUT -> aboutIndex
        WebsiteSection.MENU -> menuHeaderIndex
        WebsiteSection.INTERIOR -> interiorIndex
        WebsiteSection.EXPERIENCES -> experiencesIndex
        WebsiteSection.RESERVE -> reserveIndex
        WebsiteSection.GALLERY -> galleryHeaderIndex
        WebsiteSection.CONTACT -> contactIndex
    }

    fun sectionForIndex(firstVisibleIndex: Int): WebsiteSection = when {
        firstVisibleIndex <= heroIndex -> WebsiteSection.HOME
        firstVisibleIndex < menuHeaderIndex -> WebsiteSection.ABOUT
        firstVisibleIndex < interiorIndex -> WebsiteSection.MENU
        firstVisibleIndex < experiencesIndex -> WebsiteSection.INTERIOR
        firstVisibleIndex < reserveIndex -> WebsiteSection.EXPERIENCES
        firstVisibleIndex < galleryHeaderIndex -> WebsiteSection.RESERVE
        firstVisibleIndex < contactIndex -> WebsiteSection.GALLERY
        else -> WebsiteSection.CONTACT
    }
}

enum class WebsiteMenuCategory(val label: String) {
    ALL("All"),
    INDO_CHINESE("Indo-Chinese"),
    STARTERS("Starters & Grill"),
    MAIN_COURSE("Indian Mains"),
    RICE_BREADS("Rice & Breads"),
    FAST_FOOD("Snacks & Café")
}

enum class WebsiteDietaryFilter(val label: String) {
    ALL("ALL MENU"),
    VEG("VEG"),
    NON_VEG("NON-VEG")
}

enum class WebsiteMenuSortOrder(val label: String) {
    DEFAULT("Featured"),
    PRICE_LOW_TO_HIGH("Price: Low–High"),
    PRICE_HIGH_TO_LOW("Price: High–Low")
}

@Immutable
sealed interface DishPhotoSource {
    @Immutable
    data class Drawable(@DrawableRes val resId: Int) : DishPhotoSource

    @Immutable
    data class Asset(val assetPath: String) : DishPhotoSource
}

@Immutable
data class WebsiteMenuItem(
    val id: String,
    val name: String,
    val category: WebsiteMenuCategory,
    val description: String,
    val priceInr: Int,
    val samplePriceLabel: String = "₹$priceInr",
    val isVeg: Boolean,
    val photo: DishPhotoSource
)

@Immutable
data class WebsiteCartEntry(
    val item: WebsiteMenuItem,
    val quantity: Int
) {
    val lineTotalInr: Int get() = item.priceInr * quantity
}

@Immutable
data class RestaurantPhotoItem(
    val id: String,
    val title: String,
    val caption: String,
    val categoryTag: String,
    val photo: DishPhotoSource
)

@Immutable
data class EditableBusinessContact(
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val openingHours: String = "",
    val instagramHandle: String = "",
    val facebookHandle: String = ""
) {
    val hasRealAddress: Boolean get() = address.isNotBlank()
    val hasRealPhone: Boolean get() = phone.isNotBlank()
    val hasRealEmail: Boolean get() = email.isNotBlank()
    val hasRealHours: Boolean get() = openingHours.isNotBlank()
}

@Immutable
data class MenuItemOverride(
    val name: String,
    val description: String,
    val priceLabel: String
)

object JeeteshwarWebsiteCatalog {

    /**
     * Complete 40-item JEETESHWAR CAFE menu: exactly 20 Vegetarian & 20 Non-Vegetarian dishes,
     * each with its own unique optimized WebP restaurant photograph and INR pricing (₹80–₹400).
     */
    val defaultSampleMenu: List<WebsiteMenuItem> = listOf(
        // ==================== 20 VEG ITEMS ====================
        WebsiteMenuItem(
            id = "veg_fried_rice",
            name = "Veg Fried Rice",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "Fluffy wok-tossed basmati rice with crisp seasonal vegetables, garlic aromatics, and spring onions.",
            priceInr = 120,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/veg_fried_rice.webp")
        ),
        WebsiteMenuItem(
            id = "veg_hakka_noodles",
            name = "Veg Hakka Noodles",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "High-flame stir-fried noodles tossed with julienned bell peppers, cabbage, carrots, and light soy.",
            priceInr = 130,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/veg_hakka_noodles.webp")
        ),
        WebsiteMenuItem(
            id = "veg_manchurian",
            name = "Veg Manchurian",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "Crispy golden vegetable dumplings folded into a savory soy-garlic ginger glaze with scallions.",
            priceInr = 140,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/veg_manchurian.webp")
        ),
        WebsiteMenuItem(
            id = "paneer_chilli",
            name = "Paneer Chilli",
            category = WebsiteMenuCategory.STARTERS,
            description = "Pan-seared cottage cheese cubes tossed with crunchy capsicum, onions, green chilies, and spicy soy glaze.",
            priceInr = 180,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/paneer_chilli.webp")
        ),
        WebsiteMenuItem(
            id = "chilli_potato",
            name = "Chilli Potato",
            category = WebsiteMenuCategory.STARTERS,
            description = "Crisp golden potato fingers glazed in tangy red chili-garlic sauce and finished with toasted sesame.",
            priceInr = 120,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/chilli_potato.webp")
        ),
        WebsiteMenuItem(
            id = "veg_momos",
            name = "Veg Momos",
            category = WebsiteMenuCategory.STARTERS,
            description = "Delicate hand-pleated steamed dumplings stuffed with seasoned garden veggies, served with fiery chutney.",
            priceInr = 100,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/veg_momos.webp")
        ),
        WebsiteMenuItem(
            id = "paneer_butter_masala",
            name = "Paneer Butter Masala",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Soft cottage cheese cubes simmered in velvety tomato-cashew makhani gravy with butter and kasuri methi.",
            priceInr = 220,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/paneer_butter_masala.webp")
        ),
        WebsiteMenuItem(
            id = "kadai_paneer",
            name = "Kadai Paneer",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Cottage cheese and crisp bell peppers tossed in freshly roasted coriander-chili kadai masala.",
            priceInr = 220,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/kadai_paneer.webp")
        ),
        WebsiteMenuItem(
            id = "shahi_paneer",
            name = "Shahi Paneer",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Royal Mughlai-style paneer slow-cooked in a fragrant saffron, cashew, and fresh cream gravy.",
            priceInr = 240,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/shahi_paneer.webp")
        ),
        WebsiteMenuItem(
            id = "dal_tadka",
            name = "Dal Tadka",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Comforting yellow lentils finished with a sizzling desi ghee tempering of roasted cumin, garlic, and red chili.",
            priceInr = 150,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/dal_tadka.webp")
        ),
        WebsiteMenuItem(
            id = "dal_makhani",
            name = "Dal Makhani",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Whole black urad lentils slow-simmered overnight with aromatic spices, butter, and velvety cream.",
            priceInr = 180,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/dal_makhani.webp")
        ),
        WebsiteMenuItem(
            id = "jeera_rice",
            name = "Jeera Rice",
            category = WebsiteMenuCategory.RICE_BREADS,
            description = "Fragrant long-grain steamed basmati rice lightly tempered with roasted cumin seeds and fresh coriander.",
            priceInr = 100,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/jeera_rice.webp")
        ),
        WebsiteMenuItem(
            id = "butter_naan",
            name = "Butter Naan",
            category = WebsiteMenuCategory.RICE_BREADS,
            description = "Soft, blistered clay-oven leavened flatbread brushed generously with melted butter and herbs.",
            priceInr = 80,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/butter_naan.webp")
        ),
        WebsiteMenuItem(
            id = "tandoori_roti",
            name = "Tandoori Roti",
            category = WebsiteMenuCategory.RICE_BREADS,
            description = "Crisp whole-wheat flatbread freshly baked on clay tandoor walls with light smoky char.",
            priceInr = 80,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/tandoori_roti.webp")
        ),
        WebsiteMenuItem(
            id = "veg_biryani",
            name = "Veg Biryani",
            category = WebsiteMenuCategory.RICE_BREADS,
            description = "Aromatic saffron basmati rice dum-cooked with spiced seasonal vegetables, mint, and caramelized onions.",
            priceInr = 180,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/veg_biryani.webp")
        ),
        WebsiteMenuItem(
            id = "masala_dosa",
            name = "Masala Dosa",
            category = WebsiteMenuCategory.FAST_FOOD,
            description = "Crisp golden fermented rice crepe filled with spiced potato masala, served with sambar and chutney.",
            priceInr = 120,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/masala_dosa.webp")
        ),
        WebsiteMenuItem(
            id = "aloo_paratha",
            name = "Aloo Paratha",
            category = WebsiteMenuCategory.RICE_BREADS,
            description = "Flaky whole-wheat griddle flatbread stuffed with herb-spiced mashed potatoes and served with butter.",
            priceInr = 100,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/aloo_paratha.webp")
        ),
        WebsiteMenuItem(
            id = "veg_sandwich",
            name = "Veg Sandwich",
            category = WebsiteMenuCategory.FAST_FOOD,
            description = "Golden-grilled club sandwich layered with spiced potato, crisp cucumber, tomatoes, cheese, and mint chutney.",
            priceInr = 100,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/veg_sandwich.webp")
        ),
        WebsiteMenuItem(
            id = "margherita_pizza",
            name = "Margherita Pizza",
            category = WebsiteMenuCategory.FAST_FOOD,
            description = "Blistered hand-stretched crust topped with rich San Marzano tomato sauce, melted mozzarella, and basil.",
            priceInr = 220,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/margherita_pizza.webp")
        ),
        WebsiteMenuItem(
            id = "french_fries",
            name = "French Fries",
            category = WebsiteMenuCategory.FAST_FOOD,
            description = "Crispy golden hand-cut potato fries lightly dusted with herbs and sea salt, served with tangy ketchup.",
            priceInr = 100,
            isVeg = true,
            photo = DishPhotoSource.Asset("images/veg/french_fries.webp")
        ),

        // ==================== 20 NON-VEG ITEMS ====================
        WebsiteMenuItem(
            id = "chicken_fried_rice",
            name = "Chicken Fried Rice",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "Smoky wok-fried basmati rice tossed with tender spiced chicken strips, crunchy veggies, and scallions.",
            priceInr = 180,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_fried_rice.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_hakka_noodles",
            name = "Chicken Hakka Noodles",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "Wok-seared noodles stir-fried with juicy chicken strips, crisp bell peppers, soy, and toasted garlic.",
            priceInr = 180,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_hakka_noodles.webp")
        ),
        WebsiteMenuItem(
            id = "chilli_chicken",
            name = "Chilli Chicken",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "Crisp boneless chicken pieces tossed in a glossy chili-garlic soy glaze with diced capsicum and onions.",
            priceInr = 220,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chilli_chicken.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_manchurian",
            name = "Chicken Manchurian",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "Tender golden chicken meatballs simmered in rich dark ginger-garlic Manchurian sauce with spring onions.",
            priceInr = 220,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_manchurian.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_momos",
            name = "Chicken Momos",
            category = WebsiteMenuCategory.STARTERS,
            description = "Juicy minced-chicken steamed dumplings crafted fresh daily, paired with fiery red momo chutney.",
            priceInr = 140,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_momos.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_biryani",
            name = "Chicken Biryani",
            category = WebsiteMenuCategory.RICE_BREADS,
            description = "Fragrant long-grain basmati rice layered with marinated chicken, saffron, whole spices, and browned onions.",
            priceInr = 220,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_biryani.webp")
        ),
        WebsiteMenuItem(
            id = "egg_fried_rice",
            name = "Egg Fried Rice",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "Fluffy wok-tossed rice combined with golden ribbons of scrambled egg, crisp veggies, and spring onions.",
            priceInr = 140,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/egg_fried_rice.webp")
        ),
        WebsiteMenuItem(
            id = "egg_chowmein",
            name = "Egg Chowmein",
            category = WebsiteMenuCategory.INDO_CHINESE,
            description = "Street-cafe style stir-fried noodles loaded with fluffy scrambled egg, crisp cabbage, and dark soy.",
            priceInr = 130,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/egg_chowmein.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_butter_masala",
            name = "Chicken Butter Masala",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Tandoor-roasted chicken folded into a rich, velvety tomato-butter makhani gravy finished with cream.",
            priceInr = 280,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/butter_chicken.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_curry",
            name = "Chicken Curry",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Classic homestyle bone-in chicken slow-simmered in aromatic onion, tomato, ginger, and garam masala gravy.",
            priceInr = 220,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_curry.webp")
        ),
        WebsiteMenuItem(
            id = "kadai_chicken",
            name = "Kadai Chicken",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Succulent chicken cooked in thick spiced tomato-onion masala with roasted bell peppers and crushed coriander.",
            priceInr = 260,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/kadai_chicken.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_tikka",
            name = "Chicken Tikka",
            category = WebsiteMenuCategory.STARTERS,
            description = "Boneless chicken marinated in hung curd and Kashmiri spices, roasted smoky in the clay tandoor.",
            priceInr = 250,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_tikka.webp")
        ),
        WebsiteMenuItem(
            id = "tandoori_chicken",
            name = "Tandoori Chicken",
            category = WebsiteMenuCategory.STARTERS,
            description = "Signature clay-oven roasted chicken marinated in spiced yogurt, served sizzling with mint chutney and lime.",
            priceInr = 350,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/tandoori_chicken.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_lollipop",
            name = "Chicken Lollipop",
            category = WebsiteMenuCategory.STARTERS,
            description = "Crisp golden frenched chicken wings glazed in zesty garlic-chili sauce and served piping hot.",
            priceInr = 220,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_lollipop.webp")
        ),
        WebsiteMenuItem(
            id = "fish_curry",
            name = "Fish Curry",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Fresh tender fish steaks simmered in a rich, tangy spiced onion-tomato curry with aromatic herbs.",
            priceInr = 250,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/fish_curry.webp")
        ),
        WebsiteMenuItem(
            id = "fish_fry",
            name = "Fish Fry",
            category = WebsiteMenuCategory.STARTERS,
            description = "Crispy pan-seared fish fillets coated in turmeric, Kashmiri chili, and curry-leaf coastal spice rub.",
            priceInr = 200,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/fish_fry.webp")
        ),
        WebsiteMenuItem(
            id = "egg_curry",
            name = "Egg Curry",
            category = WebsiteMenuCategory.MAIN_COURSE,
            description = "Golden pan-tossed boiled eggs simmered in a spiced onion-tomato dhaba-style masala gravy.",
            priceInr = 150,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/egg_curry.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_roll",
            name = "Chicken Roll",
            category = WebsiteMenuCategory.FAST_FOOD,
            description = "Flaky golden paratha wrapped around juicy tandoori chicken tikka, crisp onions, and green mint chutney.",
            priceInr = 120,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_roll.webp")
        ),
        WebsiteMenuItem(
            id = "egg_roll",
            name = "Egg Roll",
            category = WebsiteMenuCategory.FAST_FOOD,
            description = "Crisp Kolkata-style tawa paratha layered with spiced golden omelet, crunchy onions, and tangy chutney.",
            priceInr = 80,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/egg_roll.webp")
        ),
        WebsiteMenuItem(
            id = "chicken_sandwich",
            name = "Chicken Sandwich",
            category = WebsiteMenuCategory.FAST_FOOD,
            description = "Toasted club sandwich packed with seasoned grilled chicken, melted cheddar, crisp lettuce, and herb mayo.",
            priceInr = 150,
            isVeg = false,
            photo = DishPhotoSource.Asset("images/non-veg/chicken_sandwich.webp")
        )
    )

    val interiorShowcase: List<RestaurantPhotoItem> = listOf(
        RestaurantPhotoItem(
            id = "int_main_hall",
            title = "Main Dining Hall",
            caption = "Warm timber paneling, dark charcoal steel beams, polished wooden flooring, and clustered Edison pendant lights above intimate dining tables.",
            categoryTag = "Indoor Dining",
            photo = DishPhotoSource.Drawable(R.drawable.img_interior_dining)
        ),
        RestaurantPhotoItem(
            id = "int_patio",
            title = "Evening Garden Terrace",
            caption = "Lantern-lit outdoor timber seating shaded by cream patio umbrellas and framed by lush greenery under warm string lighting.",
            categoryTag = "Outdoor Patio",
            photo = DishPhotoSource.Drawable(R.drawable.img_interior_patio)
        ),
        RestaurantPhotoItem(
            id = "int_exterior",
            title = "Cafe Entrance & Facade",
            caption = "Floor-to-ceiling glass walls opening from the warmly lit timber entrance directly into the coffee bar and dining room.",
            categoryTag = "Architecture",
            photo = DishPhotoSource.Drawable(R.drawable.img_cafe_hero_poster)
        )
    )

    val photoGallery: List<RestaurantPhotoItem> = listOf(
        interiorShowcase[0],
        interiorShowcase[1],
        interiorShowcase[2],
        RestaurantPhotoItem(
            id = "gal_pizza",
            title = "Classic Margherita Pizza",
            caption = "Blistered artisan crust with melted mozzarella and fresh basil.",
            categoryTag = "Kitchen",
            photo = DishPhotoSource.Asset("images/veg/margherita_pizza.webp")
        ),
        RestaurantPhotoItem(
            id = "gal_coffee",
            title = "Handcrafted Espresso",
            caption = "Velvety microfoam latte poured fresh at the coffee bar.",
            categoryTag = "Coffee Bar",
            photo = DishPhotoSource.Drawable(R.drawable.img_food_coffee)
        ),
        RestaurantPhotoItem(
            id = "gal_tandoori",
            title = "Signature Tandoori Chicken",
            caption = "Clay-oven roasted chicken served sizzling on cast iron.",
            categoryTag = "Tandoor",
            photo = DishPhotoSource.Asset("images/non-veg/tandoori_chicken.webp")
        ),
        RestaurantPhotoItem(
            id = "gal_iced_latte",
            title = "Iced Hazelnut Latte",
            caption = "Swirled chilled espresso served on warm timber tables.",
            categoryTag = "Coffee Bar",
            photo = DishPhotoSource.Drawable(R.drawable.img_food_iced_coffee)
        ),
        RestaurantPhotoItem(
            id = "gal_brownie",
            title = "Warm Walnut Brownie",
            caption = "Dark chocolate brownie paired with salted caramel and vanilla bean.",
            categoryTag = "Desserts",
            photo = DishPhotoSource.Drawable(R.drawable.img_food_dessert)
        ),
        RestaurantPhotoItem(
            id = "gal_paneer",
            title = "Paneer Butter Masala",
            caption = "Rich north-Indian main plated with warm herbs.",
            categoryTag = "Main Course",
            photo = DishPhotoSource.Asset("images/veg/paneer_butter_masala.webp")
        ),
        RestaurantPhotoItem(
            id = "gal_biryani",
            title = "Dum Chicken Biryani",
            caption = "Saffron basmati rice layered with aromatic spices.",
            categoryTag = "Main Course",
            photo = DishPhotoSource.Asset("images/non-veg/chicken_biryani.webp")
        )
    )

    fun filterMenuItems(
        items: List<WebsiteMenuItem>,
        dietaryFilter: WebsiteDietaryFilter,
        category: WebsiteMenuCategory,
        searchQuery: String,
        sortOrder: WebsiteMenuSortOrder = WebsiteMenuSortOrder.DEFAULT
    ): List<WebsiteMenuItem> {
        val cleanQuery = searchQuery.trim()
        val filtered = items.filter { item ->
            val matchesDiet = when (dietaryFilter) {
                WebsiteDietaryFilter.ALL -> true
                WebsiteDietaryFilter.VEG -> item.isVeg
                WebsiteDietaryFilter.NON_VEG -> !item.isVeg
            }
            val matchesCategory = category == WebsiteMenuCategory.ALL || item.category == category
            val matchesQuery = cleanQuery.isEmpty() ||
                item.name.contains(cleanQuery, ignoreCase = true) ||
                item.description.contains(cleanQuery, ignoreCase = true) ||
                item.category.label.contains(cleanQuery, ignoreCase = true)
            matchesDiet && matchesCategory && matchesQuery
        }
        return when (sortOrder) {
            WebsiteMenuSortOrder.DEFAULT -> filtered
            WebsiteMenuSortOrder.PRICE_LOW_TO_HIGH -> filtered.sortedWith(
                compareBy<WebsiteMenuItem> { it.priceInr }.thenBy { it.name }
            )
            WebsiteMenuSortOrder.PRICE_HIGH_TO_LOW -> filtered.sortedWith(
                compareByDescending<WebsiteMenuItem> { it.priceInr }.thenBy { it.name }
            )
        }
    }

    /**
     * Parses a custom ₹ price label back into an integer INR amount so edited items stay
     * accurately sortable and accurately summed in the cart.
     */
    fun parsePriceInrOrDefault(priceLabel: String, fallback: Int): Int {
        val digits = priceLabel.filter { it.isDigit() }
        return digits.toIntOrNull()?.takeIf { it > 0 } ?: fallback
    }

    /**
     * Formats cart items and total price cleanly for clipboard sharing or reservation notes.
     */
    fun formatCartSummaryText(entries: List<WebsiteCartEntry>): String {
        if (entries.isEmpty()) return ""
        val lines = entries.joinToString(separator = "\n") { entry ->
            "${entry.quantity}× ${entry.item.name} — ₹${entry.lineTotalInr}"
        }
        val total = entries.sumOf { it.lineTotalInr }
        return "JEETESHWAR CAFE Menu Selection:\n$lines\nTotal: ₹$total"
    }
}
