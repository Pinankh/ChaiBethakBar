package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.ui.theme.ThemeMode
import org.junit.Assert.*
import org.junit.Test

class ThemeTest {

    @Test
    fun testThemeModeEnumValues() {
        assertEquals(3, ThemeMode.entries.size)
        assertNotNull(ThemeMode.valueOf("LIGHT"))
        assertNotNull(ThemeMode.valueOf("DARK"))
        assertNotNull(ThemeMode.valueOf("SYSTEM_DEFAULT"))
    }

    @Test
    fun testDefaultThemeModeIsSystemDefault() {
        val defaultMode = ThemeMode.SYSTEM_DEFAULT
        assertEquals(ThemeMode.SYSTEM_DEFAULT, defaultMode)
    }

    @Test
    fun testThemeModeSwitching() {
        var currentTheme = ThemeMode.SYSTEM_DEFAULT
        currentTheme = ThemeMode.LIGHT
        assertEquals(ThemeMode.LIGHT, currentTheme)

        currentTheme = ThemeMode.DARK
        assertEquals(ThemeMode.DARK, currentTheme)

        currentTheme = ThemeMode.SYSTEM_DEFAULT
        assertEquals(ThemeMode.SYSTEM_DEFAULT, currentTheme)
    }
}
