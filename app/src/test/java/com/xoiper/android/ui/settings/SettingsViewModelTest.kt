package com.xoiper.android.ui.settings

import com.xoiper.android.core.data.model.SipAccountConfig
import com.xoiper.android.core.data.model.SipTransport
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsViewModelTest {

    @Test
    fun testSettingsFormValidation() {
        val validState = SettingsUiState(
            domain = "sip.mycompany.com",
            portText = "5060",
            username = "101",
            password = "pwd"
        )
        assertTrue(validState.toConfig()?.isValid() == true)

        val invalidPortState = SettingsUiState(
            domain = "sip.mycompany.com",
            portText = "999999",
            username = "101",
            password = "pwd"
        )
        assertFalse(invalidPortState.toConfig()?.isValid() == true)
    }

    @Test
    fun testTransportSelection() {
        val state = SettingsUiState(transport = SipTransport.TLS)
        assertEquals(SipTransport.TLS, state.transport)
    }
}
