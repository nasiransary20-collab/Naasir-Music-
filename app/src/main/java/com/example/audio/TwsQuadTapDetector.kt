package com.example.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock

data class QuadTapResult(
    val triggered: Boolean,
    val restorePlayingState: Boolean
)

/**
 * Detects 4 consecutive TWS / headset Play-Pause / HeadsetHook taps within a short window
 * so users can enable Repeat One (Repeat 1) directly from connected earbuds/headset.
 */
class TwsQuadTapDetector(
    private val windowMs: Long = 7000L,
    private val minIntervalMs: Long = 60L,
    private val cooldownMs: Long = 700L,
    private val requiredTaps: Int = 4,
    private val timeProvider: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private val tapTimestamps = ArrayDeque<Long>()
    private var initialWasPlayingBeforeBurst: Boolean = false
    private var lastTriggerTimeMs: Long = -10_000L

    @Synchronized
    fun registerTap(
        isExternalAudioConnected: Boolean,
        currentlyPlaying: Boolean
    ): QuadTapResult {
        if (!isExternalAudioConnected) {
            tapTimestamps.clear()
            return QuadTapResult(triggered = false, restorePlayingState = false)
        }

        val now = timeProvider()

        // Ignore trailing bounce events right after a 4-tap trigger
        if (lastTriggerTimeMs >= 0L && (now - lastTriggerTimeMs) in 0L until cooldownMs) {
            return QuadTapResult(triggered = false, restorePlayingState = false)
        }

        // Handle clock resets or stale events cleanly
        if (tapTimestamps.isNotEmpty() && now < tapTimestamps.last()) {
            tapTimestamps.clear()
        }

        while (tapTimestamps.isNotEmpty() && (now - tapTimestamps.first()) > windowMs) {
            tapTimestamps.removeFirst()
        }

        // Hardware bounce guard within 60ms
        if (tapTimestamps.isNotEmpty() && (now - tapTimestamps.last()) < minIntervalMs) {
            return QuadTapResult(triggered = false, restorePlayingState = false)
        }

        if (tapTimestamps.isEmpty()) {
            initialWasPlayingBeforeBurst = currentlyPlaying
        }

        tapTimestamps.addLast(now)

        if (tapTimestamps.size >= requiredTaps) {
            val restorePlaying = initialWasPlayingBeforeBurst
            tapTimestamps.clear()
            lastTriggerTimeMs = now
            return QuadTapResult(triggered = true, restorePlayingState = restorePlaying)
        }

        return QuadTapResult(triggered = false, restorePlayingState = false)
    }

    @Synchronized
    fun reset() {
        tapTimestamps.clear()
    }
}

object TwsAudioDeviceHelper {
    fun isExternalHeadsetOrTwsConnected(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            outputs.any { device ->
                when (device.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> true
                    else -> {
                        val isUsb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                            device.type == AudioDeviceInfo.TYPE_USB_HEADSET
                        val isBle = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                                device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                        val isHearingAid = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                            device.type == AudioDeviceInfo.TYPE_HEARING_AID
                        isUsb || isBle || isHearingAid
                    }
                }
            }
        } catch (_: Throwable) {
            false
        }
    }
}
