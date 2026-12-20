package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundHapticEngine {
    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    @Volatile
    private var lastClickAtMs: Long = 0L

    @Volatile
    private var lastPopAtMs: Long = 0L

    @Volatile
    private var lastAlertAtMs: Long = 0L

    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    enum class SfxType { CLICK, POP, SUCCESS, NEW_ORDER }

    fun triggerClick(view: View? = null, context: Context? = null) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastClickAtMs < 65L) return
        lastClickAtMs = now
        performHaptic(view, context, strong = false)
        playTone(SfxType.CLICK)
    }

    fun triggerPop(view: View? = null, context: Context? = null) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastPopAtMs < 55L) return
        lastPopAtMs = now
        performHaptic(view, context, strong = false)
        playTone(SfxType.POP)
    }

    fun triggerSuccess(view: View? = null, context: Context? = null) {
        performHaptic(view, context, strong = true)
        playTone(SfxType.SUCCESS)
    }

    fun triggerNewOrderAlert(context: Context? = null) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAlertAtMs < 400L) return
        lastAlertAtMs = now
        performHaptic(null, context, strong = true)
        playTone(SfxType.NEW_ORDER)
    }

    private fun performHaptic(view: View?, context: Context?, strong: Boolean) {
        if (!hapticsEnabled) return
        if (view != null) {
            try {
                val flag = if (strong) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CLOCK_TICK
                view.performHapticFeedback(flag)
            } catch (_: Exception) {
            }
            return
        }
        val ctx = context ?: return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val ms = if (strong) 45L else 16L
                    val amp = if (strong) 180 else 90
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (strong) 45L else 16L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun playTone(type: SfxType) {
        if (!soundEnabled) return
        audioScope.launch {
            try {
                when (type) {
                    SfxType.CLICK -> playPcmChime(freqHz = 760.0, durationMs = 45, gain = 0.14)
                    SfxType.POP -> playPcmChime(freqHz = 980.0, durationMs = 60, gain = 0.16)
                    SfxType.SUCCESS -> {
                        playPcmChime(freqHz = 660.0, durationMs = 80, gain = 0.16)
                        playPcmChime(freqHz = 990.0, durationMs = 140, gain = 0.18)
                    }
                    SfxType.NEW_ORDER -> {
                        playPcmChime(freqHz = 784.0, durationMs = 110, gain = 0.24)
                        playPcmChime(freqHz = 1046.5, durationMs = 130, gain = 0.24)
                        playPcmChime(freqHz = 1318.5, durationMs = 180, gain = 0.24)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun playPcmChime(freqHz: Double, durationMs: Int, gain: Double) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val envelope = exp(-t * 18.0) * (1.0 - exp(-t * 180.0))
            val wave = sin(2.0 * PI * freqHz * t) + 0.25 * sin(4.0 * PI * freqHz * t)
            val value = (wave * envelope * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = value.toShort()
        }
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            if (track.state != AudioTrack.STATE_INITIALIZED) return
            track.write(samples, 0, samples.size)
            track.play()
            delay(durationMs.toLong() + 20L)
            try {
                track.stop()
            } catch (_: Exception) {
            }
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}
