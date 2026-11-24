package com.xoiper.android.ui.incall

import org.junit.Test
import kotlin.test.assertEquals

class InCallViewModelTest {

    @Test
    fun testDurationFormatting() {
        assertEquals("00:00", InCallUiState.formatDuration(0))
        assertEquals("00:45", InCallUiState.formatDuration(45))
        assertEquals("02:05", InCallUiState.formatDuration(125))
        assertEquals("15:30", InCallUiState.formatDuration(930))
    }

    @Test
    fun testInCallUiStateDefaults() {
        val state = InCallUiState(
            remoteNumber = "1002",
            remoteName = "Alice",
            durationSeconds = 60,
            isMuted = true,
            isSpeakerOn = false,
            isHeld = false
        )

        assertEquals("1002", state.remoteNumber)
        assertEquals("Alice", state.remoteName)
        assertEquals("01:00", state.formattedDuration)
        assertEquals(true, state.isMuted)
    }
}
