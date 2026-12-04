package com.ansk98.bottled.ui.bottle

import androidx.lifecycle.ViewModelStore
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenBottleViewModelTest {
    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun setupAndCapacityEditing_validateInputsAndUseLocalMonth() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModelStore = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val clock = Clock.fixed(
                Instant.parse("2027-01-01T00:30:00Z"),
                ZoneId.of("America/Los_Angeles"),
            )
            val viewModel = OpenBottleViewModel(repository, clock)
            viewModelStore.put("open-bottle", viewModel)

            assertEquals(OpenBottleUiState.Setup(), viewModel.uiState.value)

            viewModel.createFirstBottle("-1.00", Locale.US)
            assertEquals(
                EuroAmountInputError.NEGATIVE,
                (viewModel.uiState.value as OpenBottleUiState.Setup).validationError,
            )

            viewModel.createFirstBottle("250.00", Locale.US)
            runCurrent()
            val createdState = viewModel.uiState.value as OpenBottleUiState.Open
            assertEquals(YearMonth.of(2026, 12), createdState.bottle.yearMonth)
            assertEquals(EuroCents(25_000), createdState.bottle.totalCapacityCents)

            viewModel.updateTotalSpending(EuroCents(26_000))
            val overflowingState = viewModel.uiState.value as OpenBottleUiState.Open
            assertEquals(EuroCents(1_000), overflowingState.balance.overflowCents)

            viewModel.updateCapacity("270.00", Locale.US)
            runCurrent()
            val updatedState = viewModel.uiState.value as OpenBottleUiState.Open
            assertEquals(EuroCents(27_000), updatedState.bottle.totalCapacityCents)
            assertEquals(EuroCents(1_000), updatedState.balance.remainingCents)
            assertEquals(EuroCents(0), updatedState.balance.overflowCents)
        } finally {
            viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class FakeMonthlyBottleRepository : MonthlyBottleRepository {
        val bottleFlow = MutableStateFlow<MonthlyBottle?>(null)

        override fun observeOpenBottle() = bottleFlow

        override suspend fun createOpenBottle(
            yearMonth: YearMonth,
            totalCapacityCents: EuroCents,
        ): MonthlyBottle {
            val bottle = MonthlyBottle(
                id = 1,
                yearMonth = yearMonth,
                totalCapacityCents = totalCapacityCents,
                isSealed = false,
            )
            bottleFlow.value = bottle
            return bottle
        }

        override suspend fun updateOpenBottleCapacity(totalCapacityCents: EuroCents): Boolean {
            val bottle = bottleFlow.value ?: return false
            bottleFlow.value = bottle.copy(totalCapacityCents = totalCapacityCents)
            return true
        }
    }
}
