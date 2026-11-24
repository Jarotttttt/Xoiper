package com.xoiper.android.core.sip.service

import org.junit.Test
import kotlin.test.assertEquals

class CallNotificationHelperTest {

    @Test
    fun testNotificationChannelIds() {
        assertEquals("xoiper_service_channel", CallNotificationHelper.SERVICE_CHANNEL_ID)
        assertEquals("xoiper_incoming_calls_channel", CallNotificationHelper.INCOMING_CALL_CHANNEL_ID)
    }

    @Test
    fun testNotificationIds() {
        assertEquals(1001, CallNotificationHelper.SERVICE_NOTIFICATION_ID)
        assertEquals(1002, CallNotificationHelper.INCOMING_CALL_NOTIFICATION_ID)
    }
}
