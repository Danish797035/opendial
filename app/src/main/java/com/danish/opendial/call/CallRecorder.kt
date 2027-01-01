package com.danish.opendial.call

import android.Manifest
import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.danish.opendial.data.RecordingsRepository
import com.danish.opendial.util.RecordingNaming
import com.danish.opendial.util.SystemState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Best-effort on-device call recorder.
 *
 * Android 9+ blocks third-party apps from the cellular call audio stream
 * (VOICE_CALL / VOICE_DOWNLINK require a privileged permission), so this records
 * from the microphone with MediaRecorder. Keeping the speaker on gives the best
 * chance of capturing both sides; some devices/OEMs may record only one side or
 * reject microphone capture while a cellular call is active.
 */
object CallRecorder {

    data class RecordingState(
        val isRecording: Boolean = false,
        val startedAtMillis: Long = 0L,
        val path: String? = null
    )

    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var ownerCallKey: String? = null

    @Synchronized
    fun start(context: Context, label: String, callKey: String? = null): Boolean {
        if (_state.value.isRecording) return true
        val app = context.applicationContext
        if (!SystemState.isGranted(app, Manifest.permission.RECORD_AUDIO)) return false
        val effectiveCallKey = callKey ?: InCallManager.activeCallKey() ?: return false
        val dir = RecordingsRepository.recordingsDir(app)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val file = File(dir, RecordingNaming.fileName(label, stamp))
        val mediaRecorder = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(app)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
        } catch (_: Exception) {
            return false
        }
        try {
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Marks this microphone capture as private so other apps' concurrent
                // captures cannot silence it; the voice call itself still receives audio.
                mediaRecorder.setPrivacySensitive(true)
            }
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioEncodingBitRate(128_000)
            mediaRecorder.setAudioSamplingRate(44_100)
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.setOnErrorListener { mr, _, _ ->
                handleRecorderError(mr)
            }
            mediaRecorder.setOnInfoListener { mr, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED ||
                    what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED
                ) {
                    stopIfInstance(mr)
                }
            }
            mediaRecorder.prepare()
            mediaRecorder.start()
        } catch (_: Exception) {
            try {
                mediaRecorder.release()
            } catch (_: Exception) {
            }
            try {
                file.delete()
            } catch (_: Exception) {
            }
            return false
        }
        recorder = mediaRecorder
        outputFile = file
        ownerCallKey = effectiveCallKey
        _state.value = RecordingState(
            isRecording = true,
            startedAtMillis = System.currentTimeMillis(),
            path = file.absolutePath
        )
        return true
    }

    @Synchronized
    fun stop(): String? {
        if (!_state.value.isRecording) return null
        val mediaRecorder = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        ownerCallKey = null
        var stoppedCleanly = true
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {
            // MediaRecorder.stop() throws when no valid audio was captured.
            stoppedCleanly = false
        }
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        val savedPath = if (stoppedCleanly && file != null && file.exists() && file.length() > 0L) {
            file.absolutePath
        } else {
            try {
                file?.delete()
            } catch (_: Exception) {
            }
            null
        }
        _state.value = RecordingState()
        return savedPath
    }

    @Synchronized
    fun stopIfRecording(): String? = if (_state.value.isRecording) stop() else null

    @Synchronized
    fun stopIfRecordingForCall(callKey: String): String? {
        if (!_state.value.isRecording) return null
        return if (ownerCallKey == callKey) stop() else null
    }

    @Synchronized
    private fun handleRecorderError(mr: MediaRecorder) {
        if (recorder !== mr) return
        val file = outputFile
        recorder = null
        outputFile = null
        ownerCallKey = null
        try {
            mr.reset()
        } catch (_: Exception) {
        }
        try {
            mr.release()
        } catch (_: Exception) {
        }
        try {
            file?.delete()
        } catch (_: Exception) {
        }
        _state.value = RecordingState()
    }

    @Synchronized
    private fun stopIfInstance(mr: MediaRecorder) {
        if (recorder === mr) stop()
    }
}
