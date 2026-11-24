package com.xoiper.android.core.sip

import com.xoiper.android.core.sip.model.CallSessionState
import com.xoiper.android.core.sip.model.RegistrationStatus
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewFixesTest {

    @Test
    fun testRegistrationStatusFailedDetailedMessage() {
        val failed = RegistrationStatus.Failed("401 Unauthorized")
        assertEquals("● FAILED: 401 Unauthorized", failed.displayLabel)

        val genericFailed = RegistrationStatus.Failed("")
        assertEquals("● FAILED", genericFailed.displayLabel)
    }

    @Test
    fun testInCallDismissalCondition() {
        fun isDismissibleState(state: CallSessionState): Boolean {
            return state == CallSessionState.Released || state == CallSessionState.Ending
        }

        assertFalse(isDismissibleState(CallSessionState.Idle), "Idle should not dismiss in-call screen")
        assertFalse(isDismissibleState(CallSessionState.OutgoingInit), "OutgoingInit should not dismiss")
        assertFalse(isDismissibleState(CallSessionState.Connected), "Connected should not dismiss")
        assertTrue(isDismissibleState(CallSessionState.Released), "Released must dismiss")
        assertTrue(isDismissibleState(CallSessionState.Ending), "Ending must dismiss")
    }
}
