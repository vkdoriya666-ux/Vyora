package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Genuine Android MediaRecorder/MediaPlayer wrapper for local voice message recording & playback.
 * Never fabricates audio files or remote Storage upload URLs.
 */
class VoiceNoteHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var startedAtMs: Long = 0L
    var currentFile: File? = null
        private set

    fun startRecording(): Result<File> = try {
        stopRecording()
        val outFile = File(context.cacheDir, "vyora_voice_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        r.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(96000)
            setOutputFile(outFile.absolutePath)
            prepare()
            start()
        }
        recorder = r
        currentFile = outFile
        startedAtMs = System.currentTimeMillis()
        Result.success(outFile)
    } catch (e: Exception) {
        releaseRecorder()
        Result.failure(Exception(e.localizedMessage ?: "Unable to start microphone recording.", e))
    }

    fun stopRecording(): Pair<File?, Long> {
        val durationMs = if (startedAtMs > 0L) (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L) else 0L
        startedAtMs = 0L
        try {
            recorder?.stop()
        } catch (_: Exception) {
            // Very short recording or already stopped
        }
        releaseRecorder()
        return currentFile to durationMs
    }

    fun play(file: File, onComplete: () -> Unit): Result<Unit> = try {
        stopPlayback()
        val mp = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
            setOnCompletionListener {
                stopPlayback()
                onComplete()
            }
            start()
        }
        player = mp
        Result.success(Unit)
    } catch (e: Exception) {
        stopPlayback()
        Result.failure(Exception(e.localizedMessage ?: "Unable to play voice recording.", e))
    }

    fun stopPlayback() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }

    fun releaseAll() {
        releaseRecorder()
        stopPlayback()
    }

    private fun releaseRecorder() {
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }

    companion object {
        fun formatDuration(durationMs: Long): String {
            val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
            val mins = totalSeconds / 60L
            val secs = totalSeconds % 60L
            return "%d:%02d".format(mins, secs)
        }
    }
}
