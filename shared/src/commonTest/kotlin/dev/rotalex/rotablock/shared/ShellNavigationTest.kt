package dev.rotalex.rotablock.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShellNavigationTest {
    @Test
    fun selectingATabMakesItTheRootAndDropsPushedScreens() {
        val backStack = mutableListOf<RotaBlockScreen>(
            RotaBlockScreen.Documents,
            RotaBlockScreen.Editor("one"),
            RotaBlockScreen.Settings,
        )

        selectTab(backStack, RotaBlockScreen.Projects)

        assertEquals(listOf<RotaBlockScreen>(RotaBlockScreen.Projects), backStack)
    }

    @Test
    fun selectingTheCurrentTabOnlyDropsPushedScreens() {
        val backStack = mutableListOf<RotaBlockScreen>(
            RotaBlockScreen.Documents,
            RotaBlockScreen.Editor("one"),
        )

        selectTab(backStack, RotaBlockScreen.Documents)

        assertEquals(listOf<RotaBlockScreen>(RotaBlockScreen.Documents), backStack)
    }

    @Test
    fun selectingATabOnTheRootJustSwitchesIt() {
        val backStack = mutableListOf<RotaBlockScreen>(RotaBlockScreen.Documents)

        selectTab(backStack, RotaBlockScreen.Projects)
        selectTab(backStack, RotaBlockScreen.Documents)

        assertEquals(listOf<RotaBlockScreen>(RotaBlockScreen.Documents), backStack)
    }

    @Test
    fun theThemeModeResolvesAgainstTheDeviceSetting() {
        assertTrue(resolveDark(ThemeMode.System, systemDark = true))
        assertFalse(resolveDark(ThemeMode.System, systemDark = false))
        assertFalse(resolveDark(ThemeMode.Light, systemDark = true))
        assertTrue(resolveDark(ThemeMode.Dark, systemDark = false))
    }
}
