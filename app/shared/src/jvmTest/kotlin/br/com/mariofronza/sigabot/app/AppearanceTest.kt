package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class AppearanceTest : FunSpec({

    test("follows the system until the student picks a theme") {
        Appearance(MemoryPreferences()).mode shouldBe ThemeMode.System
    }

    test("keeps the picked theme on the device") {
        val preferences = MemoryPreferences()

        Appearance(preferences).choose(ThemeMode.Dark)

        Appearance(preferences).mode shouldBe ThemeMode.Dark
    }

    test("forgets the stored theme when the student goes back to the system one") {
        val preferences = MemoryPreferences()
        val appearance = Appearance(preferences)
        appearance.choose(ThemeMode.Light)

        appearance.choose(ThemeMode.System)

        preferences[THEME].shouldBeNull()
        appearance.mode shouldBe ThemeMode.System
    }

    test("follows the system when the stored theme is unknown") {
        val preferences = MemoryPreferences().apply { set(THEME, "Sepia") }

        Appearance(preferences).mode shouldBe ThemeMode.System
    }
})
