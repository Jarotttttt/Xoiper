package com.xoiper.android.core.sip.audio

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

class DtmfTonePlayer(private val streamType: Int = AudioManager.STREAM_MUSIC, private val volume: Int = 80) {

    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            toneGenerator = ToneGenerator(streamType, volume)
        } catch (e: Exception) {
            Log.e("DtmfTonePlayer", "Failed to initialize ToneGenerator", e)
        }
    }

    fun playTone(char: Char, durationMs: Int = 120) {
        val toneType = when (char) {
            '0' -> ToneGenerator.TONE_DTMF_0
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }

        try {
            toneGenerator?.startTone(toneType, durationMs)
        } catch (e: Exception) {
            Log.e("DtmfTonePlayer", "Error playing DTMF tone for $char", e)
        }
    }

    fun release() {
        toneGenerator?.release()
        toneGenerator = null
    }
}
