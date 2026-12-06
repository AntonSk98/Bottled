package com.ansk98.bottled.ui.bottle

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModelStore
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.repository.BottleMonthAlreadyExistsException
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class FirstBottleSetupTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC)

    @Test
    fun duplicateMonth_selectsExistingBottle() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val existing = MonthlyBottle(7, YearMonth.of(2026, 12), EuroCents(12_000), true)
            val repository = SetupRepository().apply {
                createError = BottleMonthAlreadyExistsException()
                existingBottle = existing
            }
            val viewModel = OpenBottleViewModel(repository, clock)
            store.put("bottle", viewModel)

            viewModel.createFirstBottle("150.00", Locale.US)
            runCurrent()

            assertEquals(existing, (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle)
            assertEquals(existing.id, viewModel.selectedBottleId.value)
            assertEquals(1, repository.createCalls)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun storageFailure_showsErrorAndAllowsRetry() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = SetupRepository().apply {
                createError = SQLiteConstraintException("constraint failure")
            }
            val viewModel = OpenBottleViewModel(repository, clock)
            store.put("bottle", viewModel)

            viewModel.createFirstBottle("150.00", Locale.US)
            runCurrent()
            val failedState = viewModel.uiState.value as OpenBottleUiState.Setup
            assertTrue(failedState.storageError)
            assertFalse(failedState.isSaving)
            assertEquals(null, failedState.validationError)

            repository.createError = null
            viewModel.createFirstBottle("150.00", Locale.US)
            runCurrent()
            assertEquals(EuroCents(15_000), (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle.totalCapacityCents)
            assertEquals(2, repository.createCalls)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun duplicateMonth_missingBottleOrFailedLookup_showsStorageError() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = SetupRepository().apply {
                createError = BottleMonthAlreadyExistsException()
            }
            val viewModel = OpenBottleViewModel(repository, clock)
            store.put("bottle", viewModel)

            viewModel.createFirstBottle("150.00", Locale.US)
            runCurrent()
            assertTrue((viewModel.uiState.value as OpenBottleUiState.Setup).storageError)

            repository.lookupError = SQLiteException("lookup failure")
            viewModel.createFirstBottle("150.00", Locale.US)
            runCurrent()
            assertTrue((viewModel.uiState.value as OpenBottleUiState.Setup).storageError)
            assertFalse((viewModel.uiState.value as OpenBottleUiState.Setup).isSaving)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun repeatedSubmit_doesNotStartAnotherSave() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val gate = CompletableDeferred<Unit>()
            val repository = SetupRepository().apply { createGate = gate }
            val viewModel = OpenBottleViewModel(repository, clock)
            store.put("bottle", viewModel)

            viewModel.createFirstBottle("150.00", Locale.US)
            viewModel.createFirstBottle("150.00", Locale.US)
            assertEquals(1, repository.createCalls)
            assertTrue((viewModel.uiState.value as OpenBottleUiState.Setup).isSaving)
            gate.complete(Unit)
            runCurrent()
            assertTrue(viewModel.uiState.value is OpenBottleUiState.Bottle)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun breakingBottle_storageFailureIsReported() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = SetupRepository()
            val viewModel = OpenBottleViewModel(repository, clock)
            store.put("bottle", viewModel)
            viewModel.createFirstBottle("150.00", Locale.US)
            runCurrent()
            val bottle = (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle
            repository.deleteError = SQLiteException("delete failure")

            assertTrue(viewModel.breakBottle(bottle.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()

            assertTrue(viewModel.breakError.value)
            assertEquals(bottle.id, viewModel.selectedBottleId.value)
            assertEquals(null, viewModel.breakingBottleId.value)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class SetupRepository : MonthlyBottleRepository {
        var existingBottle: MonthlyBottle? = null
        var createError: Exception? = null
        var lookupError: SQLiteException? = null
        var deleteError: SQLiteException? = null
        var createGate: CompletableDeferred<Unit>? = null
        var createCalls = 0
        private val bottles = MutableStateFlow<List<MonthlyBottle>>(emptyList())

        override fun observeBottles() = bottles
        override fun observeBottle(bottleId: Long) = flowOf(existingBottle?.takeIf { it.id == bottleId })
        override suspend fun findBottleForMonth(yearMonth: YearMonth): MonthlyBottle? {
            lookupError?.let { throw it }
            return existingBottle?.takeIf { it.yearMonth == yearMonth }
        }
        override suspend fun createOpenBottle(yearMonth: YearMonth, totalCapacityCents: EuroCents): MonthlyBottle {
            createCalls++
            createGate?.await()
            createError?.let { throw it }
            return MonthlyBottle(1, yearMonth, totalCapacityCents, false).also {
                bottles.value = listOf(it)
            }
        }
        override suspend fun updateBottleYearMonth(bottleId: Long, yearMonth: YearMonth): Boolean =
            error("Unexpected month update")
        override suspend fun sealBottleAndEnsureCurrentMonth(bottleId: Long, currentMonth: YearMonth): MonthlyBottle? =
            error("Unexpected seal")
        override suspend fun unsealBottle(bottleId: Long): Boolean = error("Unexpected unseal")
        override suspend fun deleteOpenBottle(bottleId: Long): Boolean {
            deleteError?.let { throw it }
            error("Unexpected delete")
        }
        override suspend fun updateBottleCapacity(bottleId: Long, totalCapacityCents: EuroCents): Boolean =
            error("Unexpected capacity update")
    }
}
