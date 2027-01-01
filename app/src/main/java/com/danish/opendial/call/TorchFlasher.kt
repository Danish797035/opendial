package com.danish.opendial.call

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Blinks the rear camera LED torch during incoming ringing calls.
 * Uses CameraManager.setTorchMode (no CAMERA runtime permission required on Android 6+).
 */
object TorchFlasher {

    private const val MAX_BLINK_DURATION_MS = 60_000L
    private const val MAX_CAMERA_IN_USE_RETRIES = 3

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var blinkJob: Job? = null
    private var activeCameraId: String? = null
    private var appContext: Context? = null
    private var generation = 0L

    fun start(context: Context) {
        val app = context.applicationContext
        synchronized(lock) {
            if (blinkJob?.isActive == true) return
            appContext = app
            val myGen = ++generation
            blinkJob = scope.launch {
                runBlinkLoop(app, myGen)
            }
        }
    }

    private suspend fun runBlinkLoop(app: Context, myGen: Long) {
        val manager = try {
            app.getSystemService(CameraManager::class.java)
        } catch (_: Exception) {
            null
        }
        if (manager == null) {
            synchronized(lock) {
                if (generation == myGen) blinkJob = null
            }
            return
        }

        val cameraId = findFlashCameraId(manager)
        if (cameraId == null) {
            synchronized(lock) {
                if (generation == myGen) blinkJob = null
            }
            return
        }

        synchronized(lock) {
            if (generation != myGen) return
            activeCameraId = cameraId
        }

        var on = false
        var inUseFailures = 0
        val deadline = SystemClock.elapsedRealtime() + MAX_BLINK_DURATION_MS
        try {
            while (currentCoroutineContext().isActive && SystemClock.elapsedRealtime() < deadline) {
                if (synchronized(lock) { generation != myGen }) return
                on = !on
                val err = setTorch(manager, cameraId, on)
                if (err == CameraAccessException.CAMERA_IN_USE || err == CameraAccessException.MAX_CAMERAS_IN_USE) {
                    on = false
                    inUseFailures += 1
                    if (inUseFailures >= MAX_CAMERA_IN_USE_RETRIES) return
                    delay(500L * inUseFailures)
                    continue
                } else if (err != null) {
                    return
                }
                inUseFailures = 0
                delay(if (on) 240L else 380L)
            }
        } finally {
            val shouldTurnOff = synchronized(lock) {
                val turnOff = generation == myGen || blinkJob == null
                if (generation == myGen) {
                    blinkJob = null
                    activeCameraId = null
                }
                turnOff
            }
            if (shouldTurnOff) {
                withContext(NonCancellable) {
                    turnOffWithRetry(manager, cameraId)
                }
            }
        }
    }

    fun stop() {
        val job: Job?
        val camId: String?
        val app: Context?
        val stopGen: Long
        synchronized(lock) {
            stopGen = ++generation
            job = blinkJob
            blinkJob = null
            camId = activeCameraId
            activeCameraId = null
            app = appContext
        }
        job?.cancel()
        if (camId != null && app != null) {
            scope.launch {
                if (synchronized(lock) { generation != stopGen }) return@launch
                try {
                    val manager = app.getSystemService(CameraManager::class.java)
                    if (manager != null) turnOffWithRetry(manager, camId)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun findFlashCameraId(manager: CameraManager): String? = try {
        manager.cameraIdList.firstOrNull { id ->
            val chars = manager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
            hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
        } ?: manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (_: Exception) {
        null
    }

    private suspend fun turnOffWithRetry(manager: CameraManager, cameraId: String) {
        val firstErr = setTorch(manager, cameraId, false)
        if (firstErr != null) {
            delay(80L)
            setTorch(manager, cameraId, false)
        }
    }

    private fun setTorch(manager: CameraManager, cameraId: String, enabled: Boolean): Int? = try {
        manager.setTorchMode(cameraId, enabled)
        null
    } catch (e: CameraAccessException) {
        e.reason
    } catch (_: Exception) {
        -1
    }
}
