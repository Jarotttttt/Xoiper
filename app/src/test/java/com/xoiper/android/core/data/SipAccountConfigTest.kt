package com.xoiper.android.core.data

import com.xoiper.android.core.data.model.SipAccountConfig
import com.xoiper.android.core.data.model.SipTransport
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SipAccountConfigTest {

    @Test
    fun testSipUriGeneration() {
        val config = SipAccountConfig(
            domain = "sip.pbx.com",
            port = 5060,
            username = "101",
            password = "secretPassword",
            transport = SipTransport.UDP
        )
        assertEquals("sip:101@sip.pbx.com:5060", config.sipUri)
        assertTrue(config.isValid())
    }

    @Test
    fun testInvalidConfigValidation() {
        val emptyUsername = SipAccountConfig(
            domain = "sip.pbx.com",
            port = 5060,
            username = "",
            password = "pwd"
        )
        assertFalse(emptyUsername.isValid())

        val invalidPort = SipAccountConfig(
            domain = "sip.pbx.com",
            port = 70000,
            username = "101",
            password = "pwd"
        )
        assertFalse(invalidPort.isValid())
    }
}
