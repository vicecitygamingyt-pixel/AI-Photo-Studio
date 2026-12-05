package com.example.utils

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import android.util.Log
import java.io.File
import java.util.Locale

private const val TAG = "AudioStudioHelper"

class StudioAudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun startRecording(): Boolean {
        return try {
            stopAndDiscard()
            val dir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64_000)
                setAudioSamplingRate(16_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            outputFile = file
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaRecorder", e)
            stopAndDiscard()
            false
        }
    }

    fun stopAndReadBytes(): Pair<ByteArray, String>? {
        val file = outputFile
        return try {
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            outputFile = null
            if (file != null && file.exists() && file.length() > 0L) {
                val bytes = file.readBytes()
                file.delete()
                bytes to "audio/mp4"
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop MediaRecorder", e)
            stopAndDiscard()
            null
        }
    }

    fun stopAndDiscard() {
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile?.delete()
        outputFile = null
    }

    companion object {
        fun readAudioUri(context: Context, uri: Uri): Pair<ByteArray, String>? {
            return try {
                val mime = context.contentResolver.getType(uri) ?: "audio/mpeg"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty() && bytes.size <= 18 * 1024 * 1024) {
                    bytes to mime
                } else {
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read audio URI", e)
                null
            }
        }
    }
}

class StudioVoiceSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
        }
    }

    fun speak(text: String, localeTag: String = "en-US") {
        val engine = tts ?: return
        if (!isReady || text.isBlank()) return
        val locale = Locale.forLanguageTag(localeTag)
        engine.language = locale
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "studio_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
