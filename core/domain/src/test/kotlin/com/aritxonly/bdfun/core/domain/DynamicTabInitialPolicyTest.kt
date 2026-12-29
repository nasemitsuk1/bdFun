package com.aritxonly.bdfun.core.domain

import org.junit.Test
import org.junit.Assert.assertEquals

class DynamicTabInitialPolicyTest {
    private val ordered = listOf("video", "pgc", "all")

    @Test fun defaultUsesExistingOrder() {
        assertEquals("video", DynamicTabPolicy.initialKey(setOf("all", "video", "pgc"), ordered, 0))
    }

    @Test fun explicitChoiceAndHiddenFallback() {
        assertEquals("pgc", DynamicTabPolicy.initialKey(setOf("all", "video", "pgc"), ordered, 3))
        assertEquals("video", DynamicTabPolicy.initialKey(setOf("all", "video"), ordered, 3))
        assertEquals("all", DynamicTabPolicy.initialKey(setOf("all", "video"), ordered, 1))
    }
}
