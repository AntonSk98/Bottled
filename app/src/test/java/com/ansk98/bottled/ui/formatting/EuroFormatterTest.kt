package com.ansk98.bottled.ui.formatting

import com.ansk98.bottled.domain.model.EuroCents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class EuroFormatterTest {
    @Test
    fun formatsEurosUsingTheRequestedLocale() {
        assertEquals("€1,234.56", EuroCents(123456).formatForUi(Locale.US))
        assertTrue(EuroCents(123456).formatForUi(Locale.GERMANY).contains("1.234,56"))
    }

    @Test
    fun formatsSmallAmountsWithoutRounding() {
        assertTrue(EuroCents(1).formatForUi(Locale.GERMANY).contains("0,01"))
        assertTrue(EuroCents(-1).formatForUi(Locale.US).contains("0.01"))
    }
}
