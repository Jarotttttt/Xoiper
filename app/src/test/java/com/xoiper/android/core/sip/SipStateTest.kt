package com.xoiper.android.core.sip

import com.xoiper.android.core.sip.model.ActiveCallInfo
import com.xoiper.android.core.sip.model.CallSessionState
import com.xoiper.android.core.sip.model.RegistrationStatus
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SipStateTest {

    @Test
    fun testRegistrationStatusText() {
        val ok = RegistrationStatus.Ok("101@sip.pbx.com")
        assertEquals("● 101@sip.pbx.com", ok.displayLabel)

        val failed = RegistrationStatus.Failed("Bad credentials")
        assertEquals("● FAILED: Bad credentials", failed.displayLabel)
    }

    @Test
    fun testActiveCallState() {
        val call = ActiveCallInfo(
            remoteNumber = "1002",
            remoteDisplayName = "Bob",
            state = CallSessionState.Connected,
            isMuted = false,
            isSpeakerOn = true,
            isHeld = false
        )
        assertEquals("1002", call.remoteNumber)
        assertEquals(CallSessionState.Connected, call.state)
        assertTrue(call.isSpeakerOn)
    }
}
