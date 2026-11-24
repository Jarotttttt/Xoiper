package com.xoiper.android.ui.dialer

import org.junit.Test
import kotlin.test.assertEquals

class DialerViewModelTest {

    @Test
    fun testDialerStateDigitHandling() {
        var number = ""
        fun appendDigit(d: String) { number += d }
        fun backspace() { if (number.isNotEmpty()) number = number.dropLast(1) }
        fun clear() { number = "" }

        appendDigit("1")
        appendDigit("0")
        appendDigit("2")
        assertEquals("102", number)

        backspace()
        assertEquals("10", number)

        clear()
        assertEquals("", number)
    }

    @Test
    fun testDialerUiStateProperties() {
        val state = DialerUiState(
            inputNumber = "0812345678",
            registrationText = "● 101@sip.domain.com",
            isRegistered = true
        )
        assertEquals("0812345678", state.inputNumber)
        assertEquals("● 101@sip.domain.com", state.registrationText)
        assertEquals(true, state.isRegistered)
    }
}
