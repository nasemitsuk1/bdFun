package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.R
import com.aritxonly.teakui.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class MaterialPreviewTest {
    @Test fun previewUsesStoredTierEvenWhenAnotherOptionIsHidden() {
        val expected = mapOf(
            ThemeMode.Hyper to listOf(R.drawable.dock_hyper_smooth, R.drawable.dock_hyper_balanced, R.drawable.dock_hyper_premium),
            ThemeMode.Color to listOf(R.drawable.dock_color_smooth, R.drawable.dock_color_balanced, R.drawable.dock_color_premium),
            ThemeMode.Origin to listOf(R.drawable.dock_origin_smooth, R.drawable.dock_origin_balanced, R.drawable.dock_origin_premium),
        )
        for ((mode, images) in expected) {
            assertEquals(3, (0..2).map { materialDescription(mode, it) }.distinct().size)
            for (tier in listOf(2, 0, 1)) assertEquals(images[tier], materialPreview(mode, tier))
        }
        assertEquals(9, expected.values.flatten().distinct().size)
    }
}
