package dev.rotalex.rotablock.shared

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ShellNavigationSpec : StringSpec({
    "selectingATabMakesItTheRootAndDropsPushedScreens" {
        val backStack = mutableListOf<RotaBlockScreen>(
            RotaBlockScreen.Documents,
            RotaBlockScreen.Editor("one"),
            RotaBlockScreen.Settings,
        )

        selectTab(backStack, RotaBlockScreen.Projects)

        backStack shouldBe listOf<RotaBlockScreen>(RotaBlockScreen.Projects)
    }
    "selectingTheCurrentTabOnlyDropsPushedScreens" {
        val backStack = mutableListOf<RotaBlockScreen>(
            RotaBlockScreen.Documents,
            RotaBlockScreen.Editor("one"),
        )

        selectTab(backStack, RotaBlockScreen.Documents)

        backStack shouldBe listOf<RotaBlockScreen>(RotaBlockScreen.Documents)
    }
    "selectingATabOnTheRootJustSwitchesIt" {
        val backStack = mutableListOf<RotaBlockScreen>(RotaBlockScreen.Documents)

        selectTab(backStack, RotaBlockScreen.Projects)
        selectTab(backStack, RotaBlockScreen.Documents)

        backStack shouldBe listOf<RotaBlockScreen>(RotaBlockScreen.Documents)
    }
    "theThemeModeResolvesAgainstTheDeviceSetting" {
        (resolveDark(ThemeMode.System, systemDark = true)) shouldBe true
        (resolveDark(ThemeMode.System, systemDark = false)) shouldBe false
        (resolveDark(ThemeMode.Light, systemDark = true)) shouldBe false
        (resolveDark(ThemeMode.Dark, systemDark = false)) shouldBe true
    }
})
