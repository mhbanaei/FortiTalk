package ts.fortitalk.engine.real

import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaFormat
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean

/** Decodes and plays Opus voice frames for one client. Called from ts3j voice handler. */
class AndroidOpusPlayer(private val onLevel: (clientId: Int, talking: Boolean) -> Unit) {
    @Volatile var muted: Boolean = false
    @Volatile var talking: Boolean = false
        private set

    private val running = AtomicBoolean(false)
    private var decoder: MediaCodec? = null
    private var track: AudioTrack? = null
    private var decodeThread: Thread? = null
    private val frames = ArrayBlockingQueue<ByteArray>(128)

    fun start() {
        if (!running.compareAndSet(false, true)) return
        try {
            val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, 48000, 1)
            decoder = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS).apply {
                configure(fmt, null, null, 0)
                start()
            }
            track = AudioTrack.Builder()
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(48000)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track?.play()
            decodeThread = Thread({ loop() }, "fortitalk-opus-decode").apply { isDaemon = true; start() }
        } catch (_: Exception) {
            running.set(false)
        }
    }

    fun offer(data: ByteArray) {
        if (!running.get() || muted) return
        if (data.isEmpty()) {
            talking = false
            onLevel(currentClient, false)
            return
        }
        talking = true
        onLevel(currentClient, true)
        if (!frames.offer(data)) {
            frames.poll()
            frames.offer(data)
        }
    }

    @Volatile private var currentClient: Int = 0
    fun setClient(id: Int) { currentClient = id }

    fun stop() {
        running.set(false)
        talking = false
        try { decodeThread?.interrupt() } catch (_: Exception) {}
        try { decoder?.stop() } catch (_: Exception) {}
        try { decoder?.release() } catch (_: Exception) {}
        try { track?.stop() } catch (_: Exception) {}
        try { track?.release() } catch (_: Exception) {}
        decoder = null
        track = null
        frames.clear()
    }

    private fun loop() {
        val dec = decoder ?: return
        val tr = track ?: return
        val info = MediaCodec.BufferInfo()
        val floats = FloatArray(960)
        var lastOfferAt = System.currentTimeMillis()
        while (running.get()) {
            val frame = frames.poll()
            if (frame == null) {
                if (talking && System.currentTimeMillis() - lastOfferAt > 350) {
                    talking = false
                    onLevel(currentClient, false)
                }
                try { Thread.sleep(5) } catch (_: InterruptedException) {}
                continue
            }
            lastOfferAt = System.currentTimeMillis()
            talking = true
            onLevel(currentClient, true)
            val inIdx = try { dec.dequeueInputBuffer(10_000) } catch (_: Exception) { -1 }
            if (inIdx < 0) continue
            val inBuf = dec.getInputBuffer(inIdx) ?: continue
            inBuf.clear()
            val n = minOf(frame.size, inBuf.capacity())
            inBuf.put(frame, 0, n)
            try { dec.queueInputBuffer(inIdx, 0, n, 0, 0) } catch (_: Exception) { continue }
            while (true) {
                val outIdx = try { dec.dequeueOutputBuffer(info, 0) } catch (_: Exception) { -1 }
                if (outIdx < 0) break
                val outBuf = dec.getOutputBuffer(outIdx) ?: break
                outBuf.position(info.offset)
                outBuf.limit(info.offset + info.size)
                val shortBuf = outBuf.asShortBuffer()
                val count = shortBuf.remaining()
                val m = minOf(count, floats.size)
                var i = 0
                while (i < m) {
                    floats[i] = shortBuf.get(i).toFloat() / 32768f
                    i++
                }
                if (m > 0 && !muted) {
                    try { tr.write(floats, 0, m, AudioTrack.WRITE_BLOCKING) } catch (_: Exception) {}
                }
                try { dec.releaseOutputBuffer(outIdx, false) } catch (_: Exception) {}
            }
        }
    }
}
