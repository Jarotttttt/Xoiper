package com.xoiper.android.core.designsystem

import androidx.compose.ui.graphics.toArgb
import org.junit.Test
import kotlin.test.assertEquals

class NeoColorTest {

    @Test
    fun testNeoColorPaletteConstants() {
        assertEquals(0xFFF5F2EB.toInt(), NeoColor.Background.toArgb())
        assertEquals(0xFFFFFFFF.toInt(), NeoColor.Surface.toArgb())
        assertEquals(0xFF121212.toInt(), NeoColor.Border.toArgb())
        assertEquals(0xFF48E588.toInt(), NeoColor.Primary.toArgb())
        assertEquals(0xFFFF4D6D.toInt(), NeoColor.Danger.toArgb())
        assertEquals(0xFFFFD13B.toInt(), NeoColor.Warning.toArgb())
        assertEquals(0xFF40D3F5.toInt(), NeoColor.Cyan.toArgb())
        assertEquals(0xFFC77DFF.toInt(), NeoColor.Lilac.toArgb())
    }
}
