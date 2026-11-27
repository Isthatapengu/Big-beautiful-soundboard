package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume

data class AudioClipResult(
    val fileName: String,
    val durationMs: Long
)

class AudioClipManager(private val context: Context) {

    private val clipsDir: File by lazy {
        File(context.filesDir, "audio_clips").apply {
            if (!exists()) mkdirs()
        }
    }

    private var mediaRecorder: MediaRecorder? = null
    private var activeRecordingFile: File? = null

    @Volatile
    private var activePlayer: MediaPlayer? = null
    private val playerLock = Any()

    fun getClipFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(clipsDir, fileName)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun startRecording(): Result<Unit> {
        stopPlayback()
        cancelRecording()

        return runCatching {
            val tempFile = File(clipsDir, "rec_${UUID.randomUUID()}.m4a")
            val recorder = createMediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(tempFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            activeRecordingFile = tempFile
        }.onFailure {
            cancelRecording()
        }
    }

    fun getNormalizedAmplitude(): Float {
        val recorder = mediaRecorder ?: return 0f
        return runCatching {
            val maxAmp = recorder.maxAmplitude.coerceAtLeast(0)
            (maxAmp / 22_000f).coerceIn(0f, 1f)
        }.getOrDefault(0f)
    }

    suspend fun stopRecording(): Result<AudioClipResult> = withContext(Dispatchers.IO) {
        val recorder = mediaRecorder
        val file = activeRecordingFile
        mediaRecorder = null
        activeRecordingFile = null

        if (recorder == null || file == null) {
            return@withContext Result.failure(IllegalStateException("No active recording"))
        }

        return@withContext runCatching {
            try {
                recorder.stop()
            } finally {
                runCatching { recorder.reset() }
                runCatching { recorder.release() }
            }

            if (!file.exists() || file.length() <= 0L) {
                file.delete()
                error("Recording was too short. Hold and speak a little longer.")
            }

            val durationMs = probeDurationMs(file)
            if (durationMs < 80L) {
                file.delete()
                error("Recording was too short. Try recording again.")
            }

            AudioClipResult(fileName = file.name, durationMs = durationMs)
        }.onFailure {
            runCatching { file.delete() }
        }
    }

    fun cancelRecording() {
        val recorder = mediaRecorder
        val file = activeRecordingFile
        mediaRecorder = null
        activeRecordingFile = null

        if (recorder != null) {
            runCatching { recorder.stop() }
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
        }
        if (file != null && file.exists()) {
            runCatching { file.delete() }
        }
    }

    suspend fun importAudioUri(uri: Uri): Result<AudioClipResult> = withContext(Dispatchers.IO) {
        return@withContext runCatching {
            val extension = resolveAudioExtension(uri)
            val destFile = File(clipsDir, "imp_${UUID.randomUUID()}.$extension")

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Could not read selected audio file.")

            inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            if (!destFile.exists() || destFile.length() <= 0L) {
                destFile.delete()
                error("Selected audio file appears to be empty.")
            }

            val durationMs = probeDurationMs(destFile)
            if (durationMs <= 0L) {
                destFile.delete()
                error("Unsupported audio format. Please choose an MP3, WAV, M4A, or OGG file.")
            }

            AudioClipResult(fileName = destFile.name, durationMs = durationMs)
        }
    }

    fun deleteClipFile(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        runCatching {
            val file = File(clipsDir, fileName)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    suspend fun playSingleClip(fileName: String): Result<Unit> {
        val file = getClipFile(fileName)
            ?: return Result.failure(IllegalStateException("Audio clip file is missing."))
        stopPlayback()
        return playFileSuspend(file)
    }

    suspend fun playSequence(
        items: List<Pair<Long, String>>,
        onSlotStart: (Long) -> Unit
    ): Result<Unit> {
        stopPlayback()
        return runCatching {
            for ((slotId, fileName) in items) {
                val file = getClipFile(fileName) ?: continue
                onSlotStart(slotId)
                val result = playFileSuspend(file)
                if (result.isFailure) {
                    throw result.exceptionOrNull() ?: IllegalStateException("Playback error")
                }
            }
        }
    }

    fun stopPlayback() {
        synchronized(playerLock) {
            val player = activePlayer
            activePlayer = null
            if (player != null) {
                runCatching {
                    if (player.isPlaying) {
                        player.stop()
                    }
                }
                runCatching { player.reset() }
                runCatching { player.release() }
            }
        }
    }

    fun releaseAll() {
        stopPlayback()
        cancelRecording()
    }

    private suspend fun playFileSuspend(file: File): Result<Unit> = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                player.setDataSource(file.absolutePath)
                player.setOnCompletionListener { mp ->
                    clearPlayerIfMatch(mp)
                    runCatching { mp.release() }
                    if (continuation.isActive) {
                        continuation.resume(Result.success(Unit))
                    }
                }
                player.setOnErrorListener { mp, what, extra ->
                    clearPlayerIfMatch(mp)
                    runCatching { mp.release() }
                    if (continuation.isActive) {
                        continuation.resume(
                            Result.failure(
                                IllegalStateException("Audio playback failed (code $what/$extra)")
                            )
                        )
                    }
                    true
                }
                player.prepare()
                synchronized(playerLock) {
                    activePlayer = player
                }
                continuation.invokeOnCancellation {
                    clearPlayerIfMatch(player)
                    runCatching {
                        if (player.isPlaying) player.stop()
                    }
                    runCatching { player.release() }
                }
                player.start()
            } catch (e: Exception) {
                clearPlayerIfMatch(player)
                runCatching { player.release() }
                if (continuation.isActive) {
                    continuation.resume(Result.failure(e))
                }
            }
        }
    }

    private fun clearPlayerIfMatch(player: MediaPlayer) {
        synchronized(playerLock) {
            if (activePlayer === player) {
                activePlayer = null
            }
        }
    }

    private fun probeDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun resolveAudioExtension(uri: Uri): String {
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()

        val nameExt = displayName
            ?.substringAfterLast('.', "")
            ?.lowercase()
            ?.takeIf { it in setOf("mp3", "m4a", "wav", "ogg", "aac", "flac", "opus") }

        if (nameExt != null) return nameExt

        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        return when {
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("wav") -> "wav"
            mime.contains("ogg") -> "ogg"
            mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "m4a"
            else -> "mp3"
        }
    }

    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }
    }
}
