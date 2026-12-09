package com.ansk98.bottled.ui.bottle

import androidx.lifecycle.ViewModelStore
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.repository.BottleMonthAlreadyExistsException
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
            val createdState = viewModel.uiState.value as OpenBottleUiState.Bottle
            assertEquals(YearMonth.of(2026, 12), createdState.bottle.yearMonth)
            assertEquals(EuroCents(25_000), createdState.bottle.totalCapacityCents)

            viewModel.updateTotalSpending(EuroCents(26_000))
            val overflowingState = viewModel.uiState.value as OpenBottleUiState.Bottle
            assertEquals(EuroCents(1_000), overflowingState.balance.overflowCents)

            viewModel.updateCapacity("270.00", Locale.US)
            runCurrent()
            val updatedState = viewModel.uiState.value as OpenBottleUiState.Bottle
            assertEquals(EuroCents(27_000), updatedState.bottle.totalCapacityCents)
            assertEquals(EuroCents(1_000), updatedState.balance.remainingCents)
            assertEquals(EuroCents(0), updatedState.balance.overflowCents)

            val selectedMonth = YearMonth.of(2026, 11)
            assertEquals(
                BottleMonthSelectionResult.CONFIRMATION_REQUIRED,
                viewModel.selectBottleForMonth(selectedMonth),
            )
            assertEquals(1, repository.bottlesFlow.value.size)
            assertEquals(
                BottleMonthSelectionResult.CREATED,
                viewModel.createBottleForMonth(selectedMonth),
            )
            assertEquals(
                selectedMonth,
                (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle.yearMonth,
            )
            assertEquals(2, repository.bottlesFlow.value.size)
            assertEquals(YearMonth.of(2026, 12), repository.bottlesFlow.value.first().yearMonth)

            assertTrue(viewModel.sealBottle())
            runCurrent()
            val sealedState = viewModel.uiState.value as OpenBottleUiState.Bottle
            assertEquals(selectedMonth, sealedState.bottle.yearMonth)
            assertEquals(EuroCents(27_000), sealedState.bottle.totalCapacityCents)
            assertTrue(sealedState.bottle.isSealed)
            assertEquals(sealedState.bottle.id, viewModel.selectedBottleId.value)
            assertEquals(2, repository.bottlesFlow.value.size)
        } finally {
            viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun monthSelectionPrefersExistingBottleAndUnsealsWithoutClosingOthers() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            repository.seed(
                MonthlyBottle(1, YearMonth.of(2026, 12), EuroCents(10_000), false),
                MonthlyBottle(2, YearMonth.of(2027, 2), EuroCents(12_000), true),
            )
            val viewModel = OpenBottleViewModel(
                repository,
                Clock.fixed(Instant.parse("2027-01-15T12:00:00Z"), ZoneId.of("UTC")),
            )
            store.put("open-bottle", viewModel)
            runCurrent()

            assertEquals(
                BottleMonthSelectionResult.EXISTING,
                viewModel.selectBottleForMonth(YearMonth.of(2027, 2)),
            )
            assertEquals(2L, (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle.id)
            assertTrue((viewModel.uiState.value as OpenBottleUiState.Bottle).bottle.isSealed)

            assertTrue(viewModel.unsealBottle())
            runCurrent()
            assertFalse((viewModel.uiState.value as OpenBottleUiState.Bottle).bottle.isSealed)
            assertEquals(2, repository.bottlesFlow.value.count { !it.isSealed })
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun shelfSelectionSelectsOpenOrSealedBottle() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val openBottle = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(10_000), false)
            val sealedBottle = MonthlyBottle(2, YearMonth.of(2026, 12), EuroCents(12_000), true)
            val repository = FakeMonthlyBottleRepository().apply { seed(openBottle, sealedBottle) }
            val viewModel = OpenBottleViewModel(repository)
            store.put("open-bottle", viewModel)
            runCurrent()

            viewModel.selectBottleFromShelf(sealedBottle)
            assertEquals(sealedBottle, (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle)
            assertEquals(sealedBottle.id, viewModel.selectedBottleId.value)
            assertTrue((viewModel.uiState.value as OpenBottleUiState.Bottle).bottle.isSealed)

            viewModel.selectBottleFromShelf(openBottle)
            assertEquals(openBottle, (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle)
            assertFalse((viewModel.uiState.value as OpenBottleUiState.Bottle).bottle.isSealed)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun monthSelectionCreatesNewBottleWithoutChangingBottleWithTransactions() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val bottle = MonthlyBottle(1, YearMonth.of(2026, 12), EuroCents(10_000), false)
            repository.seed(bottle)
            repository.transactionBottleIds += bottle.id
            val viewModel = OpenBottleViewModel(
                repository,
                Clock.fixed(Instant.parse("2027-03-01T12:00:00Z"), ZoneId.of("UTC")),
            )
            store.put("open-bottle", viewModel)
            runCurrent()

            assertEquals(
                BottleMonthSelectionResult.CONFIRMATION_REQUIRED,
                viewModel.selectBottleForMonth(YearMonth.of(2027, 2)),
            )
            assertEquals(1, repository.bottlesFlow.value.size)
            assertEquals(
                BottleMonthSelectionResult.CREATED,
                viewModel.createBottleForMonth(YearMonth.of(2027, 2)),
            )
            val selected = (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle
            assertEquals(YearMonth.of(2027, 2), selected.yearMonth)
            assertEquals(bottle.totalCapacityCents, selected.totalCapacityCents)
            assertFalse(selected.isSealed)
            assertEquals(bottle, repository.bottlesFlow.value.first())
            assertTrue(bottle.id in repository.transactionBottleIds)
            assertEquals(2, repository.bottlesFlow.value.size)

            assertEquals(
                BottleMonthSelectionResult.EXISTING,
                viewModel.selectBottleForMonth(bottle.yearMonth),
            )
            assertEquals(bottle, (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle)
            assertEquals(2, repository.bottlesFlow.value.size)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun monthSelectionCreatesNewBottleFromSealedBottle() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val bottle = MonthlyBottle(1, YearMonth.of(2026, 12), EuroCents(12_345), true)
            repository.seed(bottle)
            repository.transactionBottleIds += bottle.id
            val viewModel = OpenBottleViewModel(repository)
            store.put("open-bottle", viewModel)
            runCurrent()

            assertEquals(
                BottleMonthSelectionResult.CONFIRMATION_REQUIRED,
                viewModel.selectBottleForMonth(YearMonth.of(2026, 11)),
            )
            assertEquals(1, repository.bottlesFlow.value.size)
            assertEquals(
                BottleMonthSelectionResult.CREATED,
                viewModel.createBottleForMonth(YearMonth.of(2026, 11)),
            )
            val selected = (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle
            assertEquals(YearMonth.of(2026, 11), selected.yearMonth)
            assertEquals(bottle.totalCapacityCents, selected.totalCapacityCents)
            assertFalse(selected.isSealed)
            assertEquals(bottle, repository.bottlesFlow.value.first())
            assertTrue(bottle.id in repository.transactionBottleIds)
            assertEquals(2, repository.bottlesFlow.value.size)

            assertNotNull(viewModel.selectBottleForMonth(bottle.yearMonth))
            assertEquals(bottle, (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle)
            assertEquals(2, repository.bottlesFlow.value.size)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun futureMonthsCannotBeCreatedButExistingFutureBottlesRemainSelectable() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val past = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(10_000), false)
            val existingFuture = MonthlyBottle(2, YearMonth.of(2027, 2), EuroCents(12_000), true)
            repository.seed(past, existingFuture)
            val viewModel = OpenBottleViewModel(
                repository,
                Clock.fixed(Instant.parse("2027-01-01T00:30:00Z"), ZoneId.of("America/Los_Angeles")),
            )
            store.put("bottle", viewModel)
            runCurrent()

            val future = YearMonth.of(2027, 1)
            assertEquals(BottleMonthSelectionResult.FUTURE_MONTH, viewModel.selectBottleForMonth(future))
            assertEquals(BottleMonthSelectionResult.FUTURE_MONTH, viewModel.createBottleForMonth(future))
            assertEquals(listOf(past, existingFuture), repository.bottlesFlow.value)
            assertEquals(past.id, viewModel.selectedBottleId.value)

            val current = YearMonth.of(2026, 12)
            assertEquals(BottleMonthSelectionResult.CONFIRMATION_REQUIRED, viewModel.selectBottleForMonth(current))
            assertEquals(BottleMonthSelectionResult.CREATED, viewModel.createBottleForMonth(current))
            assertEquals(BottleMonthSelectionResult.EXISTING, viewModel.selectBottleForMonth(existingFuture.yearMonth))
            assertEquals(existingFuture.id, viewModel.selectedBottleId.value)
            assertEquals(3, repository.bottlesFlow.value.size)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun confirmedCreationRechecksCurrentLocalMonth() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val original = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(10_000), false)
            repository.seed(original)
            val clock = object : Clock() {
                var now: Instant = Instant.parse("2027-01-01T00:30:00Z")
                override fun getZone(): ZoneId = ZoneId.of("UTC")
                override fun withZone(zone: ZoneId): Clock = Clock.fixed(now, zone)
                override fun instant(): Instant = now
            }
            val viewModel = OpenBottleViewModel(repository, clock)
            store.put("bottle", viewModel)
            runCurrent()

            val january = YearMonth.of(2027, 1)
            assertEquals(BottleMonthSelectionResult.CONFIRMATION_REQUIRED, viewModel.selectBottleForMonth(january))
            clock.now = Instant.parse("2026-12-31T23:30:00Z")
            assertEquals(BottleMonthSelectionResult.FUTURE_MONTH, viewModel.createBottleForMonth(january))
            assertEquals(listOf(original), repository.bottlesFlow.value)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun sealNovemberKeepsItSelectedWhenDecemberAlreadyExists() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val november = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(12_345), false)
            val december = MonthlyBottle(2, YearMonth.of(2026, 12), EuroCents(20_000), false)
            repository.seed(november, december)
            val viewModel = OpenBottleViewModel(
                repository,
                Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneId.of("UTC")),
            )
            store.put("open-bottle", viewModel)
            runCurrent()

            assertNotNull(viewModel.selectBottleForMonth(november.yearMonth))
            assertTrue(viewModel.sealBottle())
            runCurrent()

            assertEquals(november.copy(isSealed = true), (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle)
            assertEquals(november.id, viewModel.selectedBottleId.value)
            assertEquals(december, repository.findBottleForMonth(december.yearMonth))
            assertEquals(2, repository.bottlesFlow.value.size)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun sealKeepsPastBottleSelectedWithoutCreatingCurrentMonth() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val november = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(12_345), false)
            repository.seed(november)
            val viewModel = OpenBottleViewModel(
                repository,
                Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneId.of("UTC")),
            )
            store.put("open-bottle", viewModel)
            runCurrent()

            assertTrue(viewModel.sealBottle())
            runCurrent()
            val selected = (viewModel.uiState.value as OpenBottleUiState.Bottle).bottle
            assertEquals(november.id, selected.id)
            assertTrue(selected.isSealed)
            assertEquals(november.id, viewModel.selectedBottleId.value)
            assertEquals(listOf(november.copy(isSealed = true)), repository.bottlesFlow.value)
            assertEquals(null, repository.findBottleForMonth(YearMonth.of(2026, 12)))
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun deletingBottleSelectsCurrentMonthThenAnotherAndFinallySetup() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val november = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(10_000), false)
            val december = MonthlyBottle(2, YearMonth.of(2026, 12), EuroCents(20_000), false)
            val january = MonthlyBottle(3, YearMonth.of(2027, 1), EuroCents(30_000), false)
            repository.seed(november, december, january)
            val viewModel = OpenBottleViewModel(
                repository,
                Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneId.of("UTC")),
            )
            store.put("bottle", viewModel)
            runCurrent()

            assertNotNull(viewModel.selectBottleForMonth(november.yearMonth))
            assertTrue(viewModel.breakBottle(november.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()
            assertEquals(december.id, viewModel.selectedBottleId.value)
            assertTrue(viewModel.breakBottle(december.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()
            assertEquals(january.id, viewModel.selectedBottleId.value)
            assertTrue(viewModel.breakBottle(january.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()
            assertEquals(OpenBottleUiState.Setup(), viewModel.uiState.value)
            assertEquals(null, viewModel.selectedBottleId.value)
            assertTrue(repository.bottlesFlow.value.isEmpty())
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun deletingBottleRejectsStaleAndDuplicateRequests() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val open = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(10_000), false)
            val sealed = MonthlyBottle(2, YearMonth.of(2026, 12), EuroCents(20_000), true)
            repository.seed(open, sealed)
            val viewModel = OpenBottleViewModel(repository)
            store.put("bottle", viewModel)
            runCurrent()
            assertNotNull(viewModel.selectBottleForMonth(sealed.yearMonth))
            assertFalse(viewModel.breakBottle(open.id))
            assertNotNull(viewModel.selectBottleForMonth(open.yearMonth))
            val gate = CompletableDeferred<Unit>()
            repository.deleteGate = gate
            assertTrue(viewModel.breakBottle(open.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()
            assertFalse(viewModel.breakBottle(open.id))
            assertEquals(1, repository.deleteCalls)
            gate.complete(Unit)
            runCurrent()
            assertEquals(sealed.id, viewModel.selectedBottleId.value)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun breakingSealedBottleDoesNotRequireUnsealing() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val sealed = MonthlyBottle(1, YearMonth.of(2026, 12), EuroCents(20_000), true)
            repository.seed(sealed)
            val viewModel = OpenBottleViewModel(repository)
            store.put("bottle", viewModel)
            runCurrent()

            assertNotNull(viewModel.selectBottleForMonth(sealed.yearMonth))
            assertTrue(viewModel.breakBottle(sealed.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()

            assertEquals(OpenBottleUiState.Setup(), viewModel.uiState.value)
            assertTrue(repository.bottlesFlow.value.isEmpty())
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun breakingBottleKeepsASelectionMadeWhileDeletionIsPending() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val first = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(10_000), false)
            val second = MonthlyBottle(2, YearMonth.of(2026, 12), EuroCents(20_000), false)
            repository.seed(first, second)
            val viewModel = OpenBottleViewModel(repository)
            store.put("bottle", viewModel)
            runCurrent()
            assertNotNull(viewModel.selectBottleForMonth(first.yearMonth))
            assertTrue(viewModel.breakBottle(first.id))
            assertNotNull(viewModel.selectBottleForMonth(second.yearMonth))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()
            assertEquals(second.id, viewModel.selectedBottleId.value)
            assertEquals(listOf(second), repository.bottlesFlow.value)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun breakingBottleReportsDeletionFailureAndAllowsRetry() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository()
            val bottle = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(10_000), false)
            repository.seed(bottle)
            repository.rejectDelete = true
            val viewModel = OpenBottleViewModel(repository)
            store.put("bottle", viewModel)
            runCurrent()
            assertTrue(viewModel.breakBottle(bottle.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()
            assertTrue(viewModel.breakError.value)
            assertEquals(null, viewModel.breakingBottleId.value)
            assertEquals(bottle.id, viewModel.selectedBottleId.value)
            assertFalse((viewModel.uiState.value as OpenBottleUiState.Bottle).isBreaking)
            viewModel.clearBreakError()
            repository.rejectDelete = false
            assertTrue(viewModel.breakBottle(bottle.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()
            assertFalse(viewModel.breakError.value)
            assertEquals(OpenBottleUiState.Setup(), viewModel.uiState.value)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun breakingLastBottleKeepsShatteredStateUntilDeletionIsObserved() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository().apply { delayDeleteObservation = true }
            val bottle = MonthlyBottle(1, YearMonth.of(2026, 12), EuroCents(10_000), false)
            repository.seed(bottle)
            val viewModel = OpenBottleViewModel(repository)
            store.put("bottle", viewModel)
            runCurrent()

            assertTrue(viewModel.breakBottle(bottle.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()

            assertTrue((viewModel.uiState.value as OpenBottleUiState.Bottle).isBreaking)
            assertEquals(bottle.id, viewModel.breakingBottleId.value)
            assertFalse(viewModel.breakBottle(bottle.id))
            repository.bottlesFlow.value = listOf(bottle.copy(totalCapacityCents = EuroCents(12_000)))
            runCurrent()
            assertTrue((viewModel.uiState.value as OpenBottleUiState.Bottle).isBreaking)

            repository.emitDeletion()
            runCurrent()
            assertEquals(OpenBottleUiState.Setup(), viewModel.uiState.value)
            assertEquals(null, viewModel.breakingBottleId.value)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun breakingBottleKeepsShatteredStateUntilRemainingBottleIsObserved() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeMonthlyBottleRepository().apply { delayDeleteObservation = true }
            val removed = MonthlyBottle(1, YearMonth.of(2026, 11), EuroCents(10_000), false)
            val remaining = MonthlyBottle(2, YearMonth.of(2026, 12), EuroCents(20_000), false)
            repository.seed(removed, remaining)
            val viewModel = OpenBottleViewModel(repository)
            store.put("bottle", viewModel)
            runCurrent()
            assertNotNull(viewModel.selectBottleForMonth(removed.yearMonth))
            assertTrue(viewModel.breakBottle(removed.id))
            advanceTimeBy(BOTTLE_SMASH_DURATION_MILLIS.toLong())
            runCurrent()
            assertTrue((viewModel.uiState.value as OpenBottleUiState.Bottle).isBreaking)

            repository.emitDeletion()
            runCurrent()
            val selected = viewModel.uiState.value as OpenBottleUiState.Bottle
            assertEquals(remaining.id, selected.bottle.id)
            assertFalse(selected.isBreaking)
            assertEquals(null, viewModel.breakingBottleId.value)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class FakeMonthlyBottleRepository : MonthlyBottleRepository {
        val bottlesFlow = MutableStateFlow<List<MonthlyBottle>>(emptyList())
        val transactionBottleIds = mutableSetOf<Long>()
        var deleteGate: CompletableDeferred<Unit>? = null
        var deleteCalls = 0
        var rejectDelete = false
        var delayDeleteObservation = false
        private var pendingDeletionId: Long? = null
        private var nextId = 1L

        fun seed(vararg bottles: MonthlyBottle) {
            bottlesFlow.value = bottles.toList()
            nextId = (bottles.maxOfOrNull(MonthlyBottle::id) ?: 0) + 1
        }

        fun emitDeletion() {
            val bottleId = requireNotNull(pendingDeletionId)
            bottlesFlow.value = bottlesFlow.value.filterNot { it.id == bottleId }
            pendingDeletionId = null
        }

        override fun observeBottles() = bottlesFlow

        override fun observeBottle(bottleId: Long) =
            bottlesFlow.map { bottles -> bottles.firstOrNull { it.id == bottleId } }

        override suspend fun findBottleForMonth(yearMonth: YearMonth) =
            bottlesFlow.value.firstOrNull { it.yearMonth == yearMonth }

        override suspend fun createOpenBottle(
            yearMonth: YearMonth,
            totalCapacityCents: EuroCents,
        ): MonthlyBottle {
            if (findBottleForMonth(yearMonth) != null) throw BottleMonthAlreadyExistsException()
            val bottle = MonthlyBottle(nextId++, yearMonth, totalCapacityCents, false)
            bottlesFlow.value = bottlesFlow.value + bottle
            return bottle
        }

        override suspend fun updateBottleYearMonth(bottleId: Long, yearMonth: YearMonth): Boolean {
            val bottle = bottlesFlow.value.firstOrNull { it.id == bottleId } ?: return false
            if (bottle.isSealed || bottleId in transactionBottleIds || findBottleForMonth(yearMonth) != null) {
                return false
            }
            bottlesFlow.value = bottlesFlow.value.map {
                if (it.id == bottleId) it.copy(yearMonth = yearMonth) else it
            }
            return true
        }

        override suspend fun sealBottle(bottleId: Long): Boolean {
            if (bottlesFlow.value.none { it.id == bottleId && !it.isSealed }) return false
            bottlesFlow.value = bottlesFlow.value.map {
                if (it.id == bottleId) it.copy(isSealed = true) else it
            }
            return true
        }

        override suspend fun unsealBottle(bottleId: Long): Boolean {
            val bottle = bottlesFlow.value.firstOrNull { it.id == bottleId && it.isSealed } ?: return false
            bottlesFlow.value = bottlesFlow.value.map {
                if (it.id == bottleId) it.copy(isSealed = false) else it
            }
            return true
        }

        override suspend fun deleteBottle(bottleId: Long): Boolean {
            deleteCalls++
            deleteGate?.await()
            if (rejectDelete) return false
            if (bottlesFlow.value.none { it.id == bottleId }) return false
            if (delayDeleteObservation) {
                pendingDeletionId = bottleId
            } else {
                bottlesFlow.value = bottlesFlow.value.filterNot { it.id == bottleId }
            }
            transactionBottleIds.remove(bottleId)
            return true
        }

        override suspend fun updateBottleCapacity(
            bottleId: Long,
            totalCapacityCents: EuroCents,
        ): Boolean {
            val bottle = bottlesFlow.value.firstOrNull { it.id == bottleId && !it.isSealed } ?: return false
            bottlesFlow.value = bottlesFlow.value.map {
                if (it.id == bottleId) it.copy(totalCapacityCents = totalCapacityCents) else it
            }
            return true
        }
    }
}
