package com.warehouse.mobile.util

import android.content.Context
import android.media.AudioAttributes
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FeedbackManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService<VibratorManager>()
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    suspend fun playSuccessBeep() {
        withContext(Dispatchers.IO) {
            try {
                val toneGenerator = ToneGenerator(
                    android.media.AudioManager.STREAM_NOTIFICATION,
                    ToneGenerator.MAX_VOLUME
                )
                toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
                kotlinx.coroutines.delay(200)
                toneGenerator.release()
            } catch (e: Exception) {
                Timber.e(e, "Error playing success beep")
            }
        }
    }

    suspend fun playErrorBeep() {
        withContext(Dispatchers.IO) {
            try {
                val toneGenerator = ToneGenerator(
                    android.media.AudioManager.STREAM_NOTIFICATION,
                    ToneGenerator.MAX_VOLUME
                )
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 300)
                kotlinx.coroutines.delay(300)
                toneGenerator.release()
            } catch (e: Exception) {
                Timber.e(e, "Error playing error beep")
            }
        }
    }

    fun vibrateSuccess() {
        try {
            vibrator?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE)
                    it.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(100)
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error vibrating")
        }
    }

    fun vibrateError() {
        try {
            vibrator?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0, 100, 100, 100)
                    val amplitudes = intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
                    val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                    it.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    val pattern = longArrayOf(0, 100, 100, 100)
                    it.vibrate(pattern, -1)
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error vibrating")
        }
    }

    suspend fun success() {
        vibrateSuccess()
        playSuccessBeep()
    }

    suspend fun error() {
        vibrateError()
        playErrorBeep()
    }
}
