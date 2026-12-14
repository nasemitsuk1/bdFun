package com.aritxonly.bdfun.feature.library.application

internal enum class LibrarySelectAllResult { Complete, Invalidated, Busy, Failed, Stalled, Limit }

/** 只有所有分页都完成且上下文仍有效时，调用方才可提交选择。 */
internal suspend fun completeLibrarySelection(
    mode: Int,
    state: () -> LibraryUiState,
    isValid: () -> Boolean,
    awaitIdle: suspend () -> Unit,
    loadMore: suspend () -> Unit,
): LibrarySelectAllResult {
    var pages = 0
    while (isValid()) {
        val before = state()
        if (before.busy) return LibrarySelectAllResult.Busy
        val loading = before.loading[mode] == true ||
            when (mode) { 0 -> before.favorites.loadingMore; 1 -> before.history.loadingMore; else -> false }
        if (loading) {
            awaitIdle()
            if (!isValid()) return LibrarySelectAllResult.Invalidated
            if (state().errors[mode] != null) return LibrarySelectAllResult.Failed
            continue
        }
        if (mode == 2) return if (before.errors[mode] == null) LibrarySelectAllResult.Complete else LibrarySelectAllResult.Failed
        val more = if (mode == 0) before.favorites.hasMore else before.history.hasMore
        if (!more) {
            if (before.errors[mode] != null) return LibrarySelectAllResult.Failed
            break
        }
        if (++pages > 1000) return LibrarySelectAllResult.Limit
        loadMore()
        if (!isValid()) return LibrarySelectAllResult.Invalidated
        val after = state()
        if (after.errors[mode] != null) return LibrarySelectAllResult.Failed
        val advanced = if (mode == 0) after.favorites.page != before.favorites.page || !after.favorites.hasMore
            else after.history.max != before.history.max || after.history.viewAt != before.history.viewAt ||
                after.history.business != before.history.business || !after.history.hasMore
        if (!advanced) return LibrarySelectAllResult.Stalled
    }
    return if (isValid()) LibrarySelectAllResult.Complete else LibrarySelectAllResult.Invalidated
}
