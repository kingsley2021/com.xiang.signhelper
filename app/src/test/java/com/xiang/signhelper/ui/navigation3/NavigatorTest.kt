package com.xiang.signhelper.ui.navigation3

import org.junit.Assert.assertEquals
import org.junit.Test
import top.yukonga.miuix.kmp.nav.core.navBackStackOf

class NavigatorTest {
    private val nav = Navigator(navBackStackOf(Route.Main, Route.InstalledPicker))
    private val detail = Route.EntryDetail("example", fromPicker = true)

    @Test fun homeRetainsPickerUntilEntranceFinishes() {
        nav.openFromPicker(detail, returnHome = true)
        assertEquals(listOf(Route.Main, Route.InstalledPicker, detail), nav.backStack.toList())
        nav.finishEntrance(detail)
        assertEquals(listOf(Route.Main, detail), nav.backStack.toList())
        nav.pop()
        assertEquals(Route.Main, nav.current())
    }

    @Test fun listRetainsPickerAfterEntrance() {
        nav.openFromPicker(detail, returnHome = false)
        nav.finishEntrance(detail)
        nav.pop()
        assertEquals(Route.InstalledPicker, nav.current())
    }

    @Test fun earlyBackIgnoresLateCompletion() {
        nav.openFromPicker(detail, returnHome = true)
        nav.pop()
        nav.finishEntrance(detail)
        assertEquals(listOf(Route.Main), nav.backStack.toList())
    }

    @Test fun multiSignerIgnoresDuplicatePushAndStaleCallback() {
        val multi = Route.MultiSignerDetail("example", fromPicker = true)
        nav.openFromPicker(multi, returnHome = true)
        nav.openFromPicker(detail, returnHome = false)
        nav.finishEntrance(detail)
        assertEquals(3, nav.size)
        nav.finishEntrance(multi)
        nav.finishEntrance(multi)
        assertEquals(listOf(Route.Main, multi), nav.backStack.toList())
        assertEquals(1, nav.displayGeneration)
    }
}
