package com.example

import com.example.reservations.ReservationStatus
import com.example.reservations.TableReservation
import com.example.reservations.WebsiteFormValidator
import com.example.ui.website.DishPhotoSource
import com.example.ui.website.EditableBusinessContact
import com.example.ui.website.JeeteshwarWebsiteCatalog
import com.example.ui.website.WebsiteCartEntry
import com.example.ui.website.WebsiteDietaryFilter
import com.example.ui.website.WebsiteMenuCategory
import com.example.ui.website.WebsiteMenuSortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar

class WebsiteAuditAndValidationTest {

    private fun fixedNowMillis(): Long {
        return Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 28, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun phoneValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(WebsiteFormValidator.validatePhoneNumber("+91 98765 43210").isValid)
        assertTrue(WebsiteFormValidator.validatePhoneNumber("(555) 234-5678").isValid)
        assertTrue(WebsiteFormValidator.validatePhoneNumber("9876543").isValid)

        assertFalse(WebsiteFormValidator.validatePhoneNumber("").isValid)
        assertFalse(WebsiteFormValidator.validatePhoneNumber("12345").isValid)
        assertFalse(WebsiteFormValidator.validatePhoneNumber("+91 98765 abcde").isValid)
        assertFalse(WebsiteFormValidator.validatePhoneNumber("123456789012345678901").isValid)
    }

    @Test
    fun emailValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(WebsiteFormValidator.validateEmail("guest@jeeteshwarcafe.com").isValid)
        assertTrue(WebsiteFormValidator.validateEmail("ananya.sharma+vip@domain.co.in").isValid)

        assertFalse(WebsiteFormValidator.validateEmail("").isValid)
        assertFalse(WebsiteFormValidator.validateEmail("not-an-email").isValid)
        assertFalse(WebsiteFormValidator.validateEmail("guest@localhost").isValid)
        assertFalse(WebsiteFormValidator.validateEmail("bad email@example.com").isValid)
    }

    @Test
    fun reservationDateValidation_blocksPastMalformedAndFarFutureDates() {
        val now = fixedNowMillis()

        // Valid today, future formatted chip, and ISO date
        assertTrue(WebsiteFormValidator.validateReservationDate("Sat, 28 Nov 2026", now).isValid)
        assertTrue(WebsiteFormValidator.validateReservationDate("2026-12-05", now).isValid)
        assertTrue(WebsiteFormValidator.validateReservationDate("10 Dec 2026", now).isValid)

        // Past date rejected
        val pastResult = WebsiteFormValidator.validateReservationDate("Fri, 27 Nov 2026", now)
        assertFalse(pastResult.isValid)
        assertTrue(pastResult.errorMessage.orEmpty().contains("past", ignoreCase = true))

        // Arbitrary non-date string rejected
        assertFalse(WebsiteFormValidator.validateReservationDate("next friday please", now).isValid)

        // Date > 90 days ahead rejected
        assertFalse(WebsiteFormValidator.validateReservationDate("2027-06-01", now).isValid)
    }

    @Test
    fun reservationFormValidation_blocksDuplicateConfirmedSlotButAllowsCancelledSlot() {
        val now = fixedNowMillis()
        val existingConfirmed = TableReservation(
            id = "res-1",
            userId = "uid-1",
            customerName = "Aarav",
            phoneNumber = "+91 98765 43210",
            guestCount = 4,
            preferredDate = "Sun, 29 Nov 2026",
            preferredTime = "07:30 PM",
            status = ReservationStatus.CONFIRMED.name
        )
        val existingCancelled = existingConfirmed.copy(
            id = "res-2",
            preferredTime = "08:30 PM",
            status = ReservationStatus.CANCELLED.name
        )

        // Duplicate confirmed slot rejected
        val duplicate = WebsiteFormValidator.validateReservationForm(
            customerName = "Aarav Sharma",
            phoneNumber = "+91 98765 43210",
            guestCount = 2,
            preferredDate = "Sun, 29 Nov 2026",
            preferredTime = "07:30 PM",
            specialRequests = "Window table",
            existingReservations = listOf(existingConfirmed, existingCancelled),
            nowMillis = now
        )
        assertFalse(duplicate.isValid)
        assertTrue(duplicate.errorMessage.orEmpty().contains("already have a confirmed reservation", ignoreCase = true))

        // Rebooking a previously cancelled slot succeeds
        val rebookCancelled = WebsiteFormValidator.validateReservationForm(
            customerName = "Aarav Sharma",
            phoneNumber = "+91 98765 43210",
            guestCount = 2,
            preferredDate = "Sun, 29 Nov 2026",
            preferredTime = "08:30 PM",
            specialRequests = "",
            existingReservations = listOf(existingConfirmed, existingCancelled),
            nowMillis = now
        )
        assertTrue(rebookCancelled.isValid)

        // Out-of-range guest count rejected
        assertFalse(
            WebsiteFormValidator.validateReservationForm(
                customerName = "Aarav",
                phoneNumber = "+91 98765 43210",
                guestCount = 0,
                preferredDate = "Sun, 29 Nov 2026",
                preferredTime = "06:30 PM",
                specialRequests = "",
                nowMillis = now
            ).isValid
        )
    }

    @Test
    fun contactInquiryValidation_enforcesRequiredFieldsAndOptionalPhone() {
        // Valid without phone
        assertTrue(
            WebsiteFormValidator.validateContactInquiryForm(
                senderName = "Priya Verma",
                senderEmail = "priya@example.com",
                senderPhone = "",
                message = "Do you offer private patio seating for 12 guests next weekend?"
            ).isValid
        )

        // Valid with phone
        assertTrue(
            WebsiteFormValidator.validateContactInquiryForm(
                senderName = "Priya Verma",
                senderEmail = "priya@example.com",
                senderPhone = "+91 98111 22334",
                message = "Interested in evening coffee catering for a family celebration."
            ).isValid
        )

        // Invalid short message rejected
        assertFalse(
            WebsiteFormValidator.validateContactInquiryForm(
                senderName = "Priya Verma",
                senderEmail = "priya@example.com",
                senderPhone = "",
                message = "Hello"
            ).isValid
        )

        // Invalid optional phone rejected
        assertFalse(
            WebsiteFormValidator.validateContactInquiryForm(
                senderName = "Priya Verma",
                senderEmail = "priya@example.com",
                senderPhone = "call-me",
                message = "Valid inquiry message with enough detail."
            ).isValid
        )
    }

    @Test
    fun businessContactEditsValidation_blocksMalformedHandlesAndContacts() {
        assertTrue(
            WebsiteFormValidator.validateBusinessContactEdits(
                address = "42 Heritage Lane, Main Market",
                phone = "+91 98765 43210",
                email = "hello@jeeteshwarcafe.com",
                openingHours = "Mon-Sun, 10:00 AM - 11:00 PM",
                instagramHandle = "@jeeteshwar_cafe",
                facebookHandle = "jeeteshwar.cafe"
            ).isValid
        )

        assertFalse(
            WebsiteFormValidator.validateBusinessContactEdits(
                address = "",
                phone = "bad phone",
                email = "",
                openingHours = "",
                instagramHandle = "",
                facebookHandle = ""
            ).isValid
        )

        assertFalse(
            WebsiteFormValidator.validateBusinessContactEdits(
                address = "",
                phone = "",
                email = "not-valid",
                openingHours = "",
                instagramHandle = "",
                facebookHandle = ""
            ).isValid
        )

        assertFalse(
            WebsiteFormValidator.validateBusinessContactEdits(
                address = "",
                phone = "",
                email = "",
                openingHours = "",
                instagramHandle = "https://instagram.com/bad handle",
                facebookHandle = ""
            ).isValid
        )
    }

    @Test
    fun websiteCatalog_has40Dishes20Veg20NonVegUniqueWebpImagesAndValidInrPricing() {
        val menu = JeeteshwarWebsiteCatalog.defaultSampleMenu
        assertEquals(40, menu.size)
        assertEquals(20, menu.count { it.isVeg })
        assertEquals(20, menu.count { !it.isVeg })
        assertEquals(40, menu.map { it.id }.distinct().size)

        val requiredCategories = WebsiteMenuCategory.entries.filter { it != WebsiteMenuCategory.ALL }
        requiredCategories.forEach { category ->
            assertTrue(
                "Missing menu items for category $category",
                menu.any { it.category == category }
            )
        }

        // Every one of the 40 dishes must have its own distinct WebP asset
        val assetPaths = menu.map { item ->
            assertTrue("Expected Asset photo for ${item.name}", item.photo is DishPhotoSource.Asset)
            (item.photo as DishPhotoSource.Asset).assetPath
        }
        assertEquals(40, assetPaths.distinct().size)

        // Verify pricing bounds (₹80–₹400) and explicit Butter Naan / Tandoori Roti floor
        menu.forEach { item ->
            assertTrue(item.name.isNotBlank())
            assertTrue(item.description.isNotBlank())
            assertTrue(
                "Price for ${item.name} (${item.priceInr}) must be between ₹80 and ₹400",
                item.priceInr in 80..400
            )
            assertEquals("₹${item.priceInr}", item.samplePriceLabel)
            val path = (item.photo as DishPhotoSource.Asset).assetPath
            assertTrue("Expected .webp image for ${item.name}", path.endsWith(".webp"))
        }

        assertEquals(80, menu.first { it.id == "butter_naan" }.priceInr)
        assertEquals(80, menu.first { it.id == "tandoori_roti" }.priceInr)
        assertEquals(80, menu.first { it.id == "egg_roll" }.priceInr)
        assertEquals(350, menu.first { it.id == "tandoori_chicken" }.priceInr)

        // Verify all 40 WebP files exist on disk in src/main/assets
        val assetsRoot = listOf(File("src/main/assets"), File("app/src/main/assets")).firstOrNull { it.isDirectory }
        if (assetsRoot != null) {
            assetPaths.forEach { relativePath ->
                val assetFile = File(assetsRoot, relativePath)
                assertTrue("Missing asset file on disk: ${assetFile.path}", assetFile.isFile && assetFile.length() > 0L)
            }
        }

        val gallery = JeeteshwarWebsiteCatalog.photoGallery
        assertEquals(gallery.size, gallery.map { it.id }.distinct().size)
        assertTrue(gallery.size >= 8)

        val defaultContact = EditableBusinessContact()
        assertFalse(defaultContact.hasRealAddress)
        assertFalse(defaultContact.hasRealPhone)
        assertFalse(defaultContact.hasRealEmail)
        assertFalse(defaultContact.hasRealHours)
        assertNotNull(JeeteshwarWebsiteCatalog.interiorShowcase.firstOrNull())
    }

    @Test
    fun menuDietaryFilteringSortingAndCartSummary_workAccurately() {
        val allMenu = JeeteshwarWebsiteCatalog.defaultSampleMenu

        val vegOnly = JeeteshwarWebsiteCatalog.filterMenuItems(
            items = allMenu,
            dietaryFilter = WebsiteDietaryFilter.VEG,
            category = WebsiteMenuCategory.ALL,
            searchQuery = ""
        )
        val nonVegOnly = JeeteshwarWebsiteCatalog.filterMenuItems(
            items = allMenu,
            dietaryFilter = WebsiteDietaryFilter.NON_VEG,
            category = WebsiteMenuCategory.ALL,
            searchQuery = ""
        )
        val allItems = JeeteshwarWebsiteCatalog.filterMenuItems(
            items = allMenu,
            dietaryFilter = WebsiteDietaryFilter.ALL,
            category = WebsiteMenuCategory.ALL,
            searchQuery = ""
        )

        assertEquals(20, vegOnly.size)
        assertEquals(20, nonVegOnly.size)
        assertTrue("VEG menu must never contain non-veg items", vegOnly.all { it.isVeg })
        assertTrue("NON-VEG menu must never contain veg items", nonVegOnly.all { !it.isVeg })
        assertEquals(40, allItems.size)

        // Price sorting Low-to-High & High-to-Low
        val lowToHigh = JeeteshwarWebsiteCatalog.filterMenuItems(
            items = allMenu,
            dietaryFilter = WebsiteDietaryFilter.ALL,
            category = WebsiteMenuCategory.ALL,
            searchQuery = "",
            sortOrder = WebsiteMenuSortOrder.PRICE_LOW_TO_HIGH
        )
        assertEquals(80, lowToHigh.first().priceInr)
        assertEquals(350, lowToHigh.last().priceInr)
        assertTrue(lowToHigh.zipWithNext().all { (a, b) -> a.priceInr <= b.priceInr })

        val highToLow = JeeteshwarWebsiteCatalog.filterMenuItems(
            items = allMenu,
            dietaryFilter = WebsiteDietaryFilter.ALL,
            category = WebsiteMenuCategory.ALL,
            searchQuery = "",
            sortOrder = WebsiteMenuSortOrder.PRICE_HIGH_TO_LOW
        )
        assertEquals(350, highToLow.first().priceInr)
        assertEquals(80, highToLow.last().priceInr)
        assertTrue(highToLow.zipWithNext().all { (a, b) -> a.priceInr >= b.priceInr })

        // Combined dietary + category + search query
        val vegPaneerStarter = JeeteshwarWebsiteCatalog.filterMenuItems(
            items = allMenu,
            dietaryFilter = WebsiteDietaryFilter.VEG,
            category = WebsiteMenuCategory.STARTERS,
            searchQuery = "paneer"
        )
        assertEquals(1, vegPaneerStarter.size)
        assertEquals("paneer_chilli", vegPaneerStarter.first().id)

        // Non-Veg + "pizza" returns empty cleanly (Margherita Pizza is Veg only)
        val nonVegPizza = JeeteshwarWebsiteCatalog.filterMenuItems(
            items = allMenu,
            dietaryFilter = WebsiteDietaryFilter.NON_VEG,
            category = WebsiteMenuCategory.ALL,
            searchQuery = "pizza"
        )
        assertTrue(nonVegPizza.isEmpty())

        // Cart entry subtotal, price parser, and formatted summary math
        val naan = allMenu.first { it.id == "butter_naan" }
        val biryani = allMenu.first { it.id == "chicken_biryani" }
        val entries = listOf(
            WebsiteCartEntry(item = naan, quantity = 2),
            WebsiteCartEntry(item = biryani, quantity = 1)
        )
        assertEquals(160, entries[0].lineTotalInr)
        assertEquals(220, entries[1].lineTotalInr)
        val summary = JeeteshwarWebsiteCatalog.formatCartSummaryText(entries)
        assertTrue(summary.contains("2× Butter Naan — ₹160"))
        assertTrue(summary.contains("1× Chicken Biryani — ₹220"))
        assertTrue(summary.contains("Total: ₹380"))
        assertEquals(245, JeeteshwarWebsiteCatalog.parsePriceInrOrDefault("₹245", 100))
        assertEquals(100, JeeteshwarWebsiteCatalog.parsePriceInrOrDefault("", 100))
    }

    @Test
    fun scrollLayoutMap_computesExactSectionIndicesForVirtualizedRows() {
        // Mobile layout: 18 dishes in 1 column (18 rows) + 10 photos in 2 columns (5 rows)
        val mobileMap = com.example.ui.website.WebsiteScrollLayoutMap(
            menuRowSlotCount = 18,
            galleryRowCount = 5
        )
        assertEquals(0, mobileMap.indexFor(com.example.ui.website.WebsiteSection.HOME))
        assertEquals(1, mobileMap.indexFor(com.example.ui.website.WebsiteSection.ABOUT))
        assertEquals(2, mobileMap.indexFor(com.example.ui.website.WebsiteSection.MENU))
        assertEquals(21, mobileMap.indexFor(com.example.ui.website.WebsiteSection.INTERIOR))
        assertEquals(22, mobileMap.indexFor(com.example.ui.website.WebsiteSection.EXPERIENCES))
        assertEquals(23, mobileMap.indexFor(com.example.ui.website.WebsiteSection.RESERVE))
        assertEquals(24, mobileMap.indexFor(com.example.ui.website.WebsiteSection.GALLERY))
        assertEquals(30, mobileMap.indexFor(com.example.ui.website.WebsiteSection.CONTACT))
        assertEquals(32, mobileMap.totalItemCount)

        // Active section detection across menu rows and gallery rows
        assertEquals(com.example.ui.website.WebsiteSection.MENU, mobileMap.sectionForIndex(2))
        assertEquals(com.example.ui.website.WebsiteSection.MENU, mobileMap.sectionForIndex(20))
        assertEquals(com.example.ui.website.WebsiteSection.INTERIOR, mobileMap.sectionForIndex(21))
        assertEquals(com.example.ui.website.WebsiteSection.GALLERY, mobileMap.sectionForIndex(24))
        assertEquals(com.example.ui.website.WebsiteSection.GALLERY, mobileMap.sectionForIndex(29))
        assertEquals(com.example.ui.website.WebsiteSection.CONTACT, mobileMap.sectionForIndex(30))

        // Empty filter state keeps 1 empty-state slot so indices never collapse
        val emptyFilterMap = com.example.ui.website.WebsiteScrollLayoutMap(
            menuRowSlotCount = 0,
            galleryRowCount = 3
        )
        assertEquals(4, emptyFilterMap.indexFor(com.example.ui.website.WebsiteSection.INTERIOR))
        assertEquals(11, emptyFilterMap.indexFor(com.example.ui.website.WebsiteSection.CONTACT))
    }
}
