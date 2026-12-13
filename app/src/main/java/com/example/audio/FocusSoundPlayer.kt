package com.example.audio

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var alarmJob: Job? = null
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 85)
    } catch (e: Exception) {
        Log.w("FocusSoundPlayer", "ToneGenerator unavailable: ${e.message}")
        null
    }

    fun playCountdownTick() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
        } catch (e: Exception) {
            Log.w("FocusSoundPlayer", "Tick sound failed: ${e.message}")
        }
    }

    fun startAlarmLoop() {
        if (alarmJob?.isActive == true) return
        alarmJob = scope.launch {
            while (isActive) {
                try {
                    toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
                } catch (e: Exception) {
                    Log.w("FocusSoundPlayer", "Alarm tone failed: ${e.message}")
                }
                delay(1400L)
            }
        }
    }

    fun stopAlarmLoop() {
        alarmJob?.cancel()
        alarmJob = null
    }

    fun release() {
        stopAlarmLoop()
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
}
