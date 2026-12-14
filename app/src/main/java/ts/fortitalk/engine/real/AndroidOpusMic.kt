package ts.fortitalk.engine.real

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaRecorder
import com.github.manevolent.ts3j.audio.Microphone
import com.github.manevolent.ts3j.enums.CodecType
import java.nio.ByteBuffer
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Real microphone for ts3j on Android.
 * Records 48 kHz mono PCM, encodes to Opus with Android MediaCodec.
 * [provide] is called by ts3j every 20 ms; returns one Opus frame or empty.
 */
class AndroidOpusMic(defaultThresholdDb: Int = -40) : Microphone {
    @Volatile var muted: Boolean = false
    @Volatile var thresholdDb: Int = defaultThresholdDb
    @Volatile var gain: Float = 1f
    @Volatile var talking: Boolean = false
        private set

    private val running = AtomicBoolean(false)
    private var recorder: AudioRecord? = null
    private var encoder: MediaCodec? = null
    private var encodeThread: Thread? = null
    private val frames = ArrayBlockingQueue<ByteArray>(64)
    private val frameSamples = 960 // 20 ms at 48 kHz, mono

    override fun isMuted(): Boolean = muted

    override fun isReady(): Boolean = !muted && running.get() && frames.isNotEmpty()

    override fun getCodec(): CodecType = CodecType.OPUS_VOICE

    override fun provide(): ByteArray {
        if (muted || !running.get()) return ByteArray(0)
        val f = frames.poll() ?: return ByteArray(0)
        return f
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (!running.compareAndSet(false, true)) return
        try {
            val minBuf = AudioRecord.getMinBufferSize(48000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                48000,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuf, frameSamples * 2 * 4)
            )
            val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, 48000, 1).apply {
                setInteger(MediaFormat.KEY_BIT_RATE, 32_000)
                setInteger(MediaFormat.KEY_COMPLEXITY, 5)
                setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS).apply {
                configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            recorder?.startRecording()
            encodeThread = Thread({ encodeLoop() }, "fortitalk-opus-encode").apply { isDaemon = true; start() }
        } catch (_: Exception) {
            running.set(false)
        }
    }

    private fun encodeLoop() {
        val rec = recorder ?: return
        val enc = encoder ?: return
        val pcm = ShortArray(frameSamples)
        val info = MediaCodec.BufferInfo()
        var silenceHoldoff = 0
        while (running.get()) {
            val read = rec.read(pcm, 0, frameSamples)
            if (read <= 0) continue
            // RMS level in dBFS
            var sum = 0.0
            for (i in 0 until read) {
                val v = pcm[i].toDouble() / 32768.0
                sum += v * v
            }
            val rms = sqrt(sum / read)
            val db = if (rms > 1e-6) 20 * Math.log10(rms) else -120.0
            val loud = db >= thresholdDb && rms > 0.004
            if (loud) {
                silenceHoldoff = 6 // ~120 ms hangover
            }
            val shouldSend = loud || silenceHoldoff > 0
            if (silenceHoldoff > 0) silenceHoldoff--
            talking = shouldSend && !muted
            if (!shouldSend) continue

            val inIdx = try { enc.dequeueInputBuffer(10_000) } catch (_: Exception) { -1 }
            if (inIdx < 0) continue
            val inBuf: ByteBuffer? = enc.getInputBuffer(inIdx)
            if (inBuf == null) continue
            inBuf.clear()
            for (i in 0 until read) {
                val s = (pcm[i] * gain).toInt().coerceIn(-32768, 32767)
                inBuf.putShort(s.toShort())
            }
            val presentationTimeUs = System.nanoTime() / 1000L
            try {
                enc.queueInputBuffer(inIdx, 0, read * 2, presentationTimeUs, 0)
            } catch (_: Exception) {
                continue
            }
            while (true) {
                val outIdx = try { enc.dequeueOutputBuffer(info, 0) } catch (_: Exception) { -1 }
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                if (outIdx < 0) break
                val outBuf = enc.getOutputBuffer(outIdx)
                if (outBuf != null && info.size > 0) {
                    outBuf.position(info.offset)
                    outBuf.limit(info.offset + info.size)
                    val data = ByteArray(info.size)
                    outBuf.get(data)
                    frames.offer(data)
                }
                try { enc.releaseOutputBuffer(outIdx, false) } catch (_: Exception) {}
            }
        }
    }

    fun stop() {
        running.set(false)
        talking = false
        try { encodeThread?.interrupt() } catch (_: Exception) {}
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        try { encoder?.stop() } catch (_: Exception) {}
        try { encoder?.release() } catch (_: Exception) {}
        recorder = null
        encoder = null
    }
}
