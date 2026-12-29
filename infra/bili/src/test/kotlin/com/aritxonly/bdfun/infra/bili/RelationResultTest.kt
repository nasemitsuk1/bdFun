package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.common.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class RelationResultTest {
    @Test fun activeMembershipUsesStatusAndKeepsMissingUnknown() {
        fun status(json: String) = activeMembership(org.json.JSONObject(json))
        assertEquals(true, status("""{"vip":{"status":1}}"""))
        assertEquals(true, status("""{"vip":{"vipStatus":1}}"""))
        assertEquals(false, status("""{"vip":{"type":2,"status":0,"vipStatus":1}}"""))
        assertNull(status("""{"vip":{"type":2}}"""))
        assertNull(status("{}"))
    }

    @Test fun preservesResultAndOriginalErrorIncludingEmptyMessage() = runBlocking {
        assertEquals(Outcome.Success(6), relationResult("fallback") { 6 })
        for (raw in listOf(null, "", "server")) {
            assertEquals(Outcome.Failure(AppError.Unknown(raw ?: "fallback")),
                relationResult<Int>("fallback") { throw IOException(raw) })
        }
    }
    @Test fun cancellationIsNeverAnErrorMessage() = runBlocking {
        try { relationResult<Unit>("fallback") { throw CancellationException() }; fail("cancel") }
        catch (_: CancellationException) { }
    }
}
