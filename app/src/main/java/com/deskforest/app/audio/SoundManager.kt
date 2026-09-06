package com.deskforest.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

// 轻柔音效：结束铃声（柔和双音）+ 白噪音（模拟雨声/翻书声氛围）
object SoundManager {

    private var noiseThread: Thread? = null
    @Volatile private var noiseRunning = false

    fun playChime(volume: Float = 0.8f) {
        thread {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_MUSIC, (volume * 60).toInt().coerceIn(10, 100))
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
                Thread.sleep(350)
                tone.startTone(ToneGenerator.TONE_CDMA_PIP, 400)
                Thread.sleep(450)
                tone.release()
            } catch (_: Exception) { }
        }
    }

    fun startWhiteNoise(volume: Float = 0.35f) {
        if (noiseRunning) return
        noiseRunning = true
        noiseThread = thread {
            val sampleRate = 22050
            val bufSize = sampleRate * 2 // 2秒缓冲，循环播放
            val buf = ShortArray(bufSize)
            var last = 0.0
            for (i in 0 until bufSize) {
                // 布朗噪声模拟柔和雨声
                val white = Math.random() * 2 - 1
                last = (last + 0.02 * white) / 1.02
                val sway = sin(2 * PI * i / sampleRate * 0.15) * 0.3 + 0.7 // 缓慢起伏
                buf[i] = (last * 3.5 * sway * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(-Short.MAX_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            var track: AudioTrack? = null
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                )
                track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(maxOf(minBuf, bufSize * 2))
                    .build()
                track.play()
                // 流模式循环写入，持续输出柔和白噪音
                while (noiseRunning) {
                    track.write(buf, 0, bufSize)
                }
            } catch (_: Exception) {
            } finally {
                try { track?.stop(); track?.release() } catch (_: Exception) { }
            }
        }
    }

    fun stopWhiteNoise() {
        noiseRunning = false
    }
}
