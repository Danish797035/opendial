package com.danish.opendial.call

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Blinks the rear camera LED torch during incoming ringing calls.
 * Uses CameraManager.setTorchMode (no CAMERA runtime permission required on Android 6+).
 */
object TorchFlasher {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var blinkJob: Job? = null
    private var activeCameraId: String? = null
    private var appContext: Context? = null

    fun start(context: Context) {
        if (blinkJob?.isActive == true) return
        val app = context.applicationContext
        appContext = app
        val manager = try {
            app.getSystemService(CameraManager::class.java)
        } catch (_: Exception) {
            null
        } ?: return

        val cameraId = findFlashCameraId(manager) ?: return
        activeCameraId = cameraId

        blinkJob = scope.launch {
            var on = false
            try {
                while (isActive) {
                    on = !on
                    setTorch(manager, cameraId, on)
                    delay(if (on) 240L else 380L)
                }
            } finally {
                setTorch(manager, cameraId, false)
            }
        }
    }

    fun stop() {
        val job = blinkJob
        blinkJob = null
        job?.cancel()
        val camId = activeCameraId
        val app = appContext
        activeCameraId = null
        if (camId != null && app != null) {
            try {
                val manager = app.getSystemService(CameraManager::class.java)
                if (manager != null) setTorch(manager, camId, false)
            } catch (_: Exception) {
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

    private fun setTorch(manager: CameraManager, cameraId: String, enabled: Boolean) {
        try {
            manager.setTorchMode(cameraId, enabled)
        } catch (_: Exception) {
        }
    }
}
