package com.xoiper.android.ui.navigation

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ScreenTest {

    @Test
    fun testBottomNavItemsNotNull() {
        val items = Screen.getBottomNavItems()
        assertEquals(4, items.size)
        items.forEach { screen ->
            assertNotNull(screen, "Screen in bottomNavItems must not be null")
            assertNotNull(screen.route, "Screen route must not be null")
        }
    }
}
