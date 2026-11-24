package com.xoiper.android.ui.onboarding

import com.xoiper.android.core.data.model.SipTransport
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OnboardingViewModelTest {

    @Test
    fun testOnboardingConfigValidation() {
        val validState = OnboardingUiState(
            username = "1212",
            password = "password",
            domain = "192.168.18,10", // Comma will be normalized
            portText = "5060",
            selectedTransport = SipTransport.UDP
        )

        val config = validState.toConfig()
        assertNotNull(config)
        assertEquals("192.168.18.10", config.domain)
        assertEquals("1212", config.username)
        assertEquals(5060, config.port)
        assertEquals(SipTransport.UDP, config.transport)
        assertTrue(config.isValid())
    }

    @Test
    fun testEmptyInputValidation() {
        val emptyState = OnboardingUiState(
            username = "",
            password = "",
            domain = ""
        )
        assertFalse(emptyState.toConfig()?.isValid() == true)
    }
}
