package com.aritxonly.bdfun.feature.library.application

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LibrarySelectAllTest {
    @Test fun favoritesLoadsEveryPageBeforeCommitting() = runBlocking {
        var state = LibraryUiState(favorites = FavoriteUiState(page = 1, hasMore = true))
        var calls = 0
        val result = completeLibrarySelection(0, { state }, { true }, {}, {
            calls++
            state = state.copy(favorites = state.favorites.copy(page = calls + 1, hasMore = calls < 2))
        })
        assertEquals(LibrarySelectAllResult.Complete, result)
        assertEquals(2, calls)
    }

    @Test fun historyPaginationUsesCursorUntilEnd() = runBlocking {
        var state = LibraryUiState(history = HistoryUiState(max = 1, hasMore = true))
        val result = completeLibrarySelection(1, { state }, { true }, {}, {
            val next = state.history.max + 1
            state = state.copy(history = state.history.copy(max = next, hasMore = next < 3))
        })
        assertEquals(LibrarySelectAllResult.Complete, result)
        assertEquals(3L, state.history.max)
    }

    @Test fun failureOrStalledCursorNeverCommitsPartialSelection() = runBlocking {
        var state = LibraryUiState(favorites = FavoriteUiState(page = 1, hasMore = true))
        val selection = mutableSetOf("existing")
        val failed = completeLibrarySelection(0, { state }, { true }, {}, {
            state = state.copy(errors = mapOf(0 to "failure"))
        })
        if (failed == LibrarySelectAllResult.Complete) selection.clear()
        assertEquals(LibrarySelectAllResult.Failed, failed)
        assertEquals(setOf("existing"), selection)
        state = state.copy(errors = emptyMap())
        assertEquals(LibrarySelectAllResult.Stalled, completeLibrarySelection(0, { state }, { true }, {}, {}))
    }

    @Test fun accountSwitchBeforePageReturnsInvalidatesSelection() = runBlocking {
        var valid = true
        var state = LibraryUiState(favorites = FavoriteUiState(page = 1, hasMore = true))
        val result = completeLibrarySelection(0, { state }, { valid }, {}, {
            valid = false
            state = state.copy(favorites = state.favorites.copy(page = 2, hasMore = false))
        })
        assertEquals(LibrarySelectAllResult.Invalidated, result)
    }

    @Test fun cancellationWhileFetchingNeverCompletesSelection() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        var committed = false
        val state = LibraryUiState(favorites = FavoriteUiState(page = 1, hasMore = true))
        val job = launch {
            val result = completeLibrarySelection(0, { state }, { true }, {}, {
                entered.complete(Unit)
                gate.await()
            })
            committed = result == LibrarySelectAllResult.Complete
        }
        entered.await()
        job.cancelAndJoin()
        assertFalse(committed)
    }

    @Test fun watchLaterWaitsForFullResponseAndRejectsFailure() = runBlocking {
        var state = LibraryUiState(loading = mapOf(2 to true))
        var waited = false
        val result = completeLibrarySelection(2, { state }, { true }, {
            waited = true
            state = state.copy(loading = mapOf(2 to false))
        }, { fail("watch later has no page request") })
        assertTrue(waited)
        assertEquals(LibrarySelectAllResult.Complete, result)
        state = state.copy(errors = mapOf(2 to "failed"))
        assertEquals(LibrarySelectAllResult.Failed, completeLibrarySelection(2, { state }, { true }, {}, {}))
    }
}
