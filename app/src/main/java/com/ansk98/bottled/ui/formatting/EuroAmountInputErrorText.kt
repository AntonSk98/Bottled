package com.ansk98.bottled.ui.formatting

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ansk98.bottled.R

/** Returns the localized message for a parsed euro-amount input error. */
@Composable
fun EuroAmountInputErrorText(error: EuroAmountInputError): String = stringResource(
    when (error) {
        EuroAmountInputError.EMPTY -> R.string.amount_error_empty
        EuroAmountInputError.INVALID_FORMAT -> R.string.amount_error_format
        EuroAmountInputError.NEGATIVE -> R.string.amount_error_negative
        EuroAmountInputError.TOO_PRECISE -> R.string.amount_error_precision
        EuroAmountInputError.TOO_LARGE -> R.string.amount_error_large
        EuroAmountInputError.OPEN_BOTTLE_EXISTS -> R.string.amount_error_open_bottle_exists
    },
)
