package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalCanvas
import com.example.ui.theme.JeeteshwarCafeTheme
import com.example.ui.website.EditableBusinessContact
import com.example.ui.website.JeeteshwarWebsiteCatalog
import com.example.ui.website.WebsiteAboutSection
import com.example.ui.website.WebsiteCartBottomBar
import com.example.ui.website.WebsiteDietaryFilter
import com.example.ui.website.WebsiteExperiencesSection
import com.example.ui.website.WebsiteFooterSection
import com.example.ui.website.WebsiteGalleryHeader
import com.example.ui.website.WebsiteGalleryPhotoRow
import com.example.ui.website.WebsiteHeroSection
import com.example.ui.website.WebsiteInteriorSection
import com.example.ui.website.WebsiteMenuCategory
import com.example.ui.website.WebsiteMenuDishRow
import com.example.ui.website.WebsiteMenuHeader
import com.example.ui.website.WebsiteMenuSortOrder
import com.example.ui.website.WebsiteScrollLayoutMap
import com.example.ui.website.WebsiteSection
import com.example.ui.website.WebsiteTopNavBar
import kotlinx.coroutines.launch
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebsiteScrollingRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun WebsiteScrollTestHost(
        listState: LazyListState,
        initialCartCount: Int = 0
    ) {
        val scope = rememberCoroutineScope()
        val menu = remember { JeeteshwarWebsiteCatalog.defaultSampleMenu }
        val menuRows = remember(menu) { menu.chunked(2) }
        val galleryRows = remember { JeeteshwarWebsiteCatalog.photoGallery.withIndex().toList().chunked(2) }
        val layoutMap = remember(menuRows.size, galleryRows.size) {
            WebsiteScrollLayoutMap(menuRowSlotCount = menuRows.size, galleryRowCount = galleryRows.size)
        }
        var cartQuantities by remember {
            mutableStateOf(
                if (initialCartCount > 0) mapOf(menu.first().id to initialCartCount) else emptyMap()
            )
        }

        fun jumpTo(section: WebsiteSection) {
            scope.launch {
                listState.scrollToItem(layoutMap.indexFor(section))
            }
        }

        JeeteshwarCafeTheme {
            Scaffold(
                containerColor = CharcoalCanvas,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    WebsiteTopNavBar(
                        isWideScreen = false,
                        listState = listState,
                        scrollLayoutMap = layoutMap,
                        onNavigateSection = ::jumpTo,
                        onOpenMobileDrawer = {},
                        onOpenStaffPos = {}
                    )
                },
                bottomBar = {
                    val count = cartQuantities.values.sum()
                    WebsiteCartBottomBar(
                        itemCount = count,
                        totalInr = count * 120,
                        onOpenCart = {}
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                LazyColumn(
                    state = listState,
                    userScrollEnabled = true,
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CharcoalCanvas)
                        .padding(innerPadding)
                        .testTag("website_main_scroll_list")
                ) {
                    item(key = "section_hero") {
                        WebsiteHeroSection(
                            isWide = false,
                            isSplashVisible = false,
                            onExploreMenu = { jumpTo(WebsiteSection.MENU) },
                            onReserveTable = { jumpTo(WebsiteSection.RESERVE) },
                            onScrollToAbout = { jumpTo(WebsiteSection.ABOUT) },
                            onWatchCafeTour = {}
                        )
                    }
                    item(key = "section_about") {
                        WebsiteAboutSection(isWide = false)
                    }
                    item(key = "section_menu_header") {
                        WebsiteMenuHeader(
                            totalCount = menu.size,
                            vegCount = 20,
                            nonVegCount = 20,
                            visibleCount = menu.size,
                            isCompactWidth = true,
                            selectedDietaryFilter = WebsiteDietaryFilter.ALL,
                            selectedCategory = WebsiteMenuCategory.ALL,
                            selectedSortOrder = WebsiteMenuSortOrder.DEFAULT,
                            searchQuery = "",
                            onSelectDietaryFilter = {},
                            onSelectCategory = {},
                            onSelectSortOrder = {},
                            onSearchQueryChange = {}
                        )
                    }
                    itemsIndexed(
                        items = menuRows,
                        key = { _, row -> "menu_row_${row.joinToString("_") { it.id }}" }
                    ) { idx, rowItems ->
                        WebsiteMenuDishRow(
                            rowItems = rowItems,
                            columns = 2,
                            isCompactGrid = true,
                            isLastRow = idx == menuRows.lastIndex,
                            cartQuantities = cartQuantities,
                            onAddToCart = { item ->
                                cartQuantities = cartQuantities + (item.id to ((cartQuantities[item.id] ?: 0) + 1))
                            },
                            onDecrementCart = {},
                            onEditItem = {}
                        )
                    }
                    item(key = "section_interior") {
                        WebsiteInteriorSection(
                            photos = JeeteshwarWebsiteCatalog.interiorShowcase,
                            isWide = false,
                            onOpenLightbox = {}
                        )
                    }
                    item(key = "section_experiences") {
                        WebsiteExperiencesSection(isWide = false)
                    }
                    item(key = "section_gallery_header") {
                        WebsiteGalleryHeader()
                    }
                    itemsIndexed(
                        items = galleryRows,
                        key = { _, row -> "gallery_row_${row.first().value.id}" }
                    ) { idx, rowEntries ->
                        WebsiteGalleryPhotoRow(
                            rowEntries = rowEntries,
                            columns = 2,
                            isLastRow = idx == galleryRows.lastIndex,
                            onSelectPhotoIndex = {}
                        )
                    }
                    item(key = "section_footer") {
                        WebsiteFooterSection(
                            contact = EditableBusinessContact(),
                            reducedMotionEnabled = true,
                            onToggleReducedMotion = {},
                            onNavigateSection = ::jumpTo,
                            onEditBusinessDetails = {},
                            onOpenStaffPos = {},
                            onShowMessage = {}
                        )
                    }
                }
            }
        }
    }

    @Test
    fun heroSection_touchSwipeUpScrollsWebsiteSmoothly() {
        lateinit var listState: LazyListState
        composeTestRule.setContent {
            listState = rememberLazyListState()
            WebsiteScrollTestHost(listState = listState)
        }
        composeTestRule.waitForIdle()

        // Confirm starting at Hero (index 0, offset 0)
        assertTrue(listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0)
        composeTestRule.onNodeWithTag("website_hero_section").assertIsDisplayed()

        // Swipe up directly on the Hero banner (previously blocked by embedded AndroidView)
        composeTestRule.onNodeWithTag("website_hero_section").performTouchInput {
            swipeUp()
        }
        composeTestRule.waitForIdle()

        assertTrue(
            "Swiping up on the Hero section must scroll the LazyColumn (index=${listState.firstVisibleItemIndex}, offset=${listState.firstVisibleItemScrollOffset})",
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        )
    }

    @Test
    fun heroExploreMenuAndScrollCue_jumpDirectlyToTargetSections() {
        lateinit var listState: LazyListState
        composeTestRule.setContent {
            listState = rememberLazyListState()
            WebsiteScrollTestHost(listState = listState)
        }
        composeTestRule.waitForIdle()

        // Tapping Explore Menu scrolls straight to the Menu section (index 2)
        composeTestRule.onNodeWithTag("hero_explore_menu_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            "Expected Explore Menu to scroll to Menu section (index >= 2), got ${listState.firstVisibleItemIndex}",
            listState.firstVisibleItemIndex >= 2
        )
        composeTestRule.onNodeWithTag("website_menu_section").assertIsDisplayed()
    }

    @Test
    fun menuSection_continuousSwipeUpScrollsThroughDishesWithCartBarOpen() {
        lateinit var listState: LazyListState
        composeTestRule.setContent {
            listState = rememberLazyListState()
            WebsiteScrollTestHost(listState = listState, initialCartCount = 2)
        }
        composeTestRule.waitForIdle()

        // Cart bar is docked in Scaffold.bottomBar while scrolling
        composeTestRule.onNodeWithTag("website_cart_summary_bar").assertIsDisplayed()

        // Repeated vertical swipes advance cleanly through Hero -> About -> Menu dish rows
        repeat(4) {
            composeTestRule.onNodeWithTag("website_main_scroll_list").performTouchInput {
                swipeUp()
            }
            composeTestRule.waitForIdle()
        }

        assertTrue(
            "Expected repeated swipes to advance well into the 40-item Menu (index >= 3), got ${listState.firstVisibleItemIndex}",
            listState.firstVisibleItemIndex >= 3
        )
    }
}
