package com.example

import com.example.security.InputSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun inputSanitizer_stripsControlCharsAndValidatesAmounts() {
        assertEquals(
            "Jeeteshwar Guest",
            InputSanitizer.sanitizeSingleLine("  Jeeteshwar\n\r\tGuest  ", 40)
        )
        assertEquals("WELCOME10", InputSanitizer.sanitizePromoCode("  welcome-10! "))
        assertEquals("125.50", InputSanitizer.filterDecimalInput("125.50.99abc"))
        assertEquals(250.0, InputSanitizer.parseValidAmount("250", 1.0, 50_000.0) ?: 0.0, 0.001)
        assertNull(InputSanitizer.parseValidAmount("-10", 1.0, 50_000.0))
        assertNull(InputSanitizer.parseValidAmount("999999", 1.0, 50_000.0))
    }
}
