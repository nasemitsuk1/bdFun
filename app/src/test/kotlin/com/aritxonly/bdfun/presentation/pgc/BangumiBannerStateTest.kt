package com.aritxonly.bdfun.presentation.pgc

import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.PgcDiscoverRepository
import com.aritxonly.bdfun.core.model.home.HomeBanner
import com.aritxonly.bdfun.core.model.pgc.BangumiCard
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class BangumiBannerStateTest {
    private class Fake : PgcDiscoverRepository {
        var bannerResult: Outcome<List<HomeBanner>> = Outcome.Success(emptyList())
        override suspend fun banners() = bannerResult
        override suspend fun following(page: Int): Outcome<List<BangumiCard>> = Outcome.Success(emptyList())
        override suspend fun recommend(page: Int): Outcome<List<BangumiCard>> = Outcome.Success(emptyList())
        override suspend fun timeline(): Outcome<List<BangumiCard>> = Outcome.Success(emptyList())
        override suspend fun seasonIntro(seasonId: Long): Outcome<String> = Outcome.Success("")
    }

    @Test fun successfulRefreshReplacesBannerAndFailureFallsBack() = runBlocking {
        val source = Fake()
        val state = BangumiPageStateHolder(source)
        val banner = HomeBanner("image", null, "title", null, "https://example.com")
        source.bannerResult = Outcome.Success(listOf(banner))
        state.ensureLoaded()
        assertEquals(listOf(banner), state.banners)
        source.bannerResult = Outcome.Failure(AppError.Network("offline"))
        state.refresh()
        assertTrue(state.banners.isEmpty())
        source.bannerResult = Outcome.Success(listOf(banner.copy(title = "new")))
        state.refresh()
        assertEquals("new", state.banners.single().title)
    }
}
