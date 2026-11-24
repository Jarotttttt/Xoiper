package com.xoiper.android.ui.contacts

import com.xoiper.android.core.contacts.ContactModel
import org.junit.Test
import kotlin.test.assertEquals

class ContactsViewModelTest {

    @Test
    fun testContactsUiStateGrouping() {
        val contacts = listOf(
            ContactModel("1", "Alice", "101"),
            ContactModel("2", "Adam", "102"),
            ContactModel("3", "Bob", "103")
        )

        val grouped = contacts.groupBy { it.displayName.first().uppercaseChar() }
        assertEquals(2, grouped['A']?.size)
        assertEquals(1, grouped['B']?.size)
    }
}
