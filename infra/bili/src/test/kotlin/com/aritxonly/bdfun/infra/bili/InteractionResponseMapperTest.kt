package com.aritxonly.bdfun.infra.bili

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class InteractionResponseMapperTest {
    @Test fun tripleUsesServerFlagsAndMultiply() {
        val result = parseTripleResult(JSONObject("""{"like":true,"coin":true,"fav":false,"multiply":2}"""))
        assertTrue(result.like)
        assertTrue(result.coin)
        assertFalse(result.favorite)
        assertEquals(2, result.multiply)
    }

    @Test fun relationReadsAllFlags() {
        val result = parseVideoActionRelation(JSONObject("""{"like":true,"coin":2,"favorite":true,"dislike":false}"""))
        assertTrue(result.liked)
        assertTrue(result.coined)
        assertTrue(result.favorited)
        assertFalse(result.disliked)
    }

    @Test fun incompleteRelationIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { parseVideoActionRelation(JSONObject("""{"like":true}""")) }
    }

}
