package com.xoiper.android.ui.history

import com.xoiper.android.core.database.CallRecordEntity
import com.xoiper.android.core.database.CallType
import org.junit.Test
import kotlin.test.assertEquals

class HistoryViewModelTest {

    @Test
    fun testHistoryFilterOptions() {
        val calls = listOf(
            CallRecordEntity(1, "101", "Alice", 1000L, 30, CallType.INCOMING),
            CallRecordEntity(2, "102", "Bob", 2000L, 0, CallType.MISSED),
            CallRecordEntity(3, "103", "Charlie", 3000L, 45, CallType.OUTGOING)
        )

        val all = HistoryFilter.ALL.filter(calls)
        val missed = HistoryFilter.MISSED.filter(calls)
        val incoming = HistoryFilter.INCOMING.filter(calls)
        val outgoing = HistoryFilter.OUTGOING.filter(calls)

        assertEquals(3, all.size)
        assertEquals(1, missed.size)
        assertEquals("Bob", missed.first().remoteName)
        assertEquals(1, incoming.size)
        assertEquals(1, outgoing.size)
    }
}
