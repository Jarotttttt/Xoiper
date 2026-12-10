package com.xoiper.android.core.sip.audio

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

class DtmfTonePlayer(
    private val streamType: Int = AudioManager.STREAM_DTMF,
    private val volume: Int = 85
) {

    private var toneGenerator: ToneGenerator? = null
    private val lock = Any()

    init {
        initGenerator()
    }

    private fun initGenerator() {
        synchronized(lock) {
            try {
                toneGenerator = ToneGenerator(streamType, volume)
            } catch (e: Exception) {
                try {
                    toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, volume)
                } catch (e2: Exception) {
                    Log.e("DtmfTonePlayer", "Failed to initialize ToneGenerator", e2)
                }
            }
        }
    }

    fun playTone(char: Char, durationMs: Int = 140) {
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

        synchronized(lock) {
            if (toneGenerator == null) {
                initGenerator()
            }
            try {
                toneGenerator?.stopTone()
                toneGenerator?.startTone(toneType, durationMs)
            } catch (e: Exception) {
                Log.e("DtmfTonePlayer", "Error playing DTMF tone, re-initializing", e)
                initGenerator()
                try {
                    toneGenerator?.startTone(toneType, durationMs)
                } catch (_: Exception) {}
            }
        }
    }

    fun release() {
        synchronized(lock) {
            try {
                toneGenerator?.release()
            } catch (_: Exception) {}
            toneGenerator = null
        }
    }

    companion object {
        val shared by lazy { DtmfTonePlayer() }
    }
}
