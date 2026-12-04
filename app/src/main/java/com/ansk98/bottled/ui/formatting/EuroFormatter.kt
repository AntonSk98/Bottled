package com.ansk98.bottled.ui.formatting

import com.ansk98.bottled.domain.model.EuroCents
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Formats cents as euros using the supplied UI locale without floating-point conversion. */
fun EuroCents.formatForUi(locale: Locale): String =
    NumberFormat.getCurrencyInstance(locale).apply {
        currency = Currency.getInstance("EUR")
    }.format(BigDecimal.valueOf(cents, 2))
