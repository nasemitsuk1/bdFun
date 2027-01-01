package com.aritxonly.bdfun.feature.settings.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test

class MaterialQualityMigrationTest {
    @Test fun migrationPreservesLegacyValuesAndIsIdempotent() {
        val cases = listOf(
            emptyMap<String, Any>() to 1,
            mapOf("blur" to false, "refraction" to true) to 0,
            mapOf("blur" to true, "refraction" to false) to 1,
            mapOf("blur" to true, "refraction" to true) to 2,
            mapOf("blur" to true) to 2,
        )
        for ((legacy, expected) in cases) {
            val prefs = MemorySettingsPreferences(legacy.toMutableMap())
            migrateMaterialQuality(prefs)
            migrateSettings1(prefs)
            migrateMaterialQuality(prefs)
            assertEquals(expected, prefs.getInt("material_quality", -1))
            legacy.forEach { (key, value) -> assertEquals(value, prefs.values[key]) }
        }
    }

    @Test fun selectionSurvivesRecreationAndKeepsRollbackKeys() {
        val prefs = MemorySettingsPreferences()
        fun settings() = SettingsStateHolder.create(prefs, TestHistoryCodec, CoroutineScope(Dispatchers.Unconfined))
        val settings = settings()
        assertEquals(1, settings.materialQuality)
        assertEquals(true, prefs.values["blur"])
        assertEquals(false, prefs.values["refraction"])
        for (quality in 0..2) {
            settings.materialQuality = quality
            assertEquals(quality, settings().materialQuality)
            assertEquals(quality != 0, prefs.getBoolean("blur", false))
            assertEquals(quality == 2, prefs.getBoolean("refraction", false))
        }
    }
}
