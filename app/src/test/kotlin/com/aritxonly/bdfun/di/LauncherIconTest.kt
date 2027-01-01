package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.core.domain.LauncherIconModes
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherIconTest {
    @Test fun systemUsesDefaultEntryAndManualModesUseStableAlias() {
        assertEquals("com.aritxonly.bdfun.TermsActivity", launcherAliasName("pink"))
        assertEquals("com.aritxonly.bdfun.LauncherBlue", launcherAliasName("blue"))
        assertEquals("com.aritxonly.bdfun.LauncherOrange", launcherAliasName("orange"))
        assertEquals("com.aritxonly.bdfun.LauncherGreen", launcherAliasName("green"))
        assertEquals("com.aritxonly.bdfun.LauncherSystem", launcherAliasName("dynamic"))
        assertEquals("com.aritxonly.bdfun.LauncherLegacy", launcherAliasName("legacy"))
    }

    @Test fun unknownOrMissingModeFallsBackToPink() {
        assertEquals(LauncherIconModes.PINK, LauncherIconModes.normalize(null))
        assertEquals(LauncherIconModes.PINK, LauncherIconModes.normalize(""))
        assertEquals(LauncherIconModes.PINK, LauncherIconModes.normalize("unknown"))
        assertEquals(LauncherIconModes.PINK, LauncherIconModes.normalize("system"))
        assertEquals(LauncherIconModes.LEGACY, LauncherIconModes.normalize("legacy"))
    }
}
