package com.xoiper.android.core.database

import org.junit.Test
import kotlin.test.assertEquals

class CallRecordEntityTest {

    @Test
    fun testFormattedDuration() {
        val call = CallRecordEntity(
            id = 1,
            remoteNumber = "1002",
            remoteName = "Alice",
            timestamp = 1700000000000L,
            durationSeconds = 125,
            type = CallType.OUTGOING
        )
        assertEquals("02:05", call.formattedDuration)
    }

    @Test
    fun testZeroDuration() {
        val missed = CallRecordEntity(
            id = 2,
            remoteNumber = "1003",
            remoteName = null,
            timestamp = 1700000000000L,
            durationSeconds = 0,
            type = CallType.MISSED
        )
        assertEquals("00:00", missed.formattedDuration)
    }
}
