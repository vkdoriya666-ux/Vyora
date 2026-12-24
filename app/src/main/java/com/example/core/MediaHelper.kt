package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

data class EncodedMediaPayload(
    val mimeType: String,
    val base64: String,
    val chunks: List<String> = emptyList(),
    val byteSize: Long
)

/**
 * Zero-permission media compression, chunked encoding, decoding, and playback helper.
 * Small payloads fit in a single `media_assets` doc; larger HD photos (<= ~1.1 MB) and
 * longer voice notes (<= ~900 KB / 120s) split deterministically into `media_chunks`.
 */
object MediaHelper {
    const val CHUNK_SIZE_CHARS = 180_000
    private const val SINGLE_DOC_MAX_CHARS = 240_000
    private const val MAX_CHUNKED_IMAGE_BYTES = 1_050_000
    private const val MAX_CHUNKED_AUDIO_BYTES = 950_000
    private const val MAX_CHUNKS = 8

    fun splitBase64IntoChunks(base64: String, chunkSize: Int = CHUNK_SIZE_CHARS): List<String> {
        if (base64.isEmpty() || chunkSize <= 0) return emptyList()
        if (base64.length <= SINGLE_DOC_MAX_CHARS) return emptyList()
        val result = ArrayList<String>((base64.length + chunkSize - 1) / chunkSize)
        var start = 0
        while (start < base64.length) {
            val end = minOf(start + chunkSize, base64.length)
            result.add(base64.substring(start, end))
            start = end
        }
        return result
    }

    fun reassembleBase64Chunks(orderedChunks: List<Pair<Int, String>>): String {
        return orderedChunks
            .sortedBy { it.first }
            .joinToString(separator = "") { it.second }
    }

    suspend fun compressImageUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1080
    ): Result<EncodedMediaPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val original = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: error("Unable to read selected image.")

            val ratio = minOf(
                maxDimension.toFloat() / original.width.coerceAtLeast(1),
                maxDimension.toFloat() / original.height.coerceAtLeast(1),
                1f
            )
            val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else original

            var quality = 86
            var bytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                bytes = out.toByteArray()
                quality -= 10
            } while (bytes.size > MAX_CHUNKED_IMAGE_BYTES && quality >= 36)

            if (scaled !== original) scaled.recycle()
            original.recycle()

            check(bytes.size <= MAX_CHUNKED_IMAGE_BYTES) {
                "Selected image is too large. Please pick a smaller photo."
            }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val chunks = splitBase64IntoChunks(b64)
            check(chunks.size <= MAX_CHUNKS) { "Encoded image exceeded chunk limit." }
            EncodedMediaPayload(
                mimeType = "image/jpeg",
                base64 = if (chunks.isEmpty()) b64 else "",
                chunks = chunks,
                byteSize = bytes.size.toLong()
            )
        }
    }

    suspend fun encodeVoiceFile(filePath: String): Result<EncodedMediaPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            check(file.exists() && file.length() > 0L) { "Recorded audio file is missing." }
            check(file.length() <= MAX_CHUNKED_AUDIO_BYTES) {
                "Voice note is too long to send. Keep voice notes under 2 minutes."
            }
            val bytes = file.readBytes()
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val chunks = splitBase64IntoChunks(b64)
            check(chunks.size <= MAX_CHUNKS) { "Voice note exceeded chunk limit." }
            EncodedMediaPayload(
                mimeType = "audio/mp4",
                base64 = if (chunks.isEmpty()) b64 else "",
                chunks = chunks,
                byteSize = bytes.size.toLong()
            )
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? = runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()

    fun playBase64Audio(
        context: Context,
        base64: String,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ): MediaPlayer? = runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val tempFile = File.createTempFile("vyora_voice_", ".m4a", context.cacheDir)
        tempFile.writeBytes(bytes)
        MediaPlayer().apply {
            setDataSource(tempFile.absolutePath)
            setOnCompletionListener { mp ->
                mp.release()
                tempFile.delete()
                onComplete()
            }
            setOnErrorListener { mp, _, _ ->
                mp.release()
                tempFile.delete()
                onError("Unable to play voice note.")
                true
            }
            prepare()
            start()
        }
    }.onFailure { err ->
        onError(err.localizedMessage ?: "Audio playback failed.")
    }.getOrNull()
}
