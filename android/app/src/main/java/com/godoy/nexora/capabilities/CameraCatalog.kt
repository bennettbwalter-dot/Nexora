package com.godoy.nexora.capabilities

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaCodec

class CameraCatalog(context: Context) {
    private val manager = context.getSystemService(CameraManager::class.java)

    fun inspect(): List<CameraCapability> = manager.cameraIdList.mapNotNull { cameraId ->
        runCatching {
            val c = manager.getCameraCharacteristics(cameraId)
            val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val sizes = map?.getOutputSizes(MediaCodec::class.java).orEmpty()
                .map { VideoSize(it.width, it.height) }
                .toSet()
            val fpsRanges = c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                .orEmpty()
                .map { it.lower..it.upper }
            CameraCapability(
                target = CameraTarget(
                    cameraId,
                    c.get(CameraCharacteristics.LENS_FACING),
                    c.physicalCameraIds
                ),
                sensorOrientation = c.get(CameraCharacteristics.SENSOR_ORIENTATION),
                outputSizes = sizes,
                aeFpsRanges = fpsRanges,
                hardwareLevel = c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL),
                autofocusModes = (c.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: intArrayOf()).toSet(),
                stabilizationModes = (c.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES) ?: intArrayOf()).toSet(),
                opticalStabilizationModes = (c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION) ?: intArrayOf()).toSet(),
                capabilities = (c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES) ?: intArrayOf()).toSet(),
                hasFlash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            )
        }.getOrNull()
    }
}
