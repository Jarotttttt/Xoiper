package com.xoiper.android.core.contacts

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContactsRepositoryTest {

    @Test
    fun testNormalizePhoneNumber() {
        assertEquals("0812345678", ContactModel.normalizePhoneNumber("+62 812-345-678"))
        assertEquals("101", ContactModel.normalizePhoneNumber("  101 "))
    }

    @Test
    fun testContactMatching() {
        val contact = ContactModel(
            id = "1",
            displayName = "Budi Santoso",
            phoneNumber = "+62 812-345-678"
        )

        assertTrue(contact.matchesQuery("budi"))
        assertTrue(contact.matchesQuery("345"))
        assertFalse(contact.matchesQuery("alice"))
    }
}
