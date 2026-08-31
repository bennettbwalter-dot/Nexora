package com.godoy.nexora.capabilities

import com.godoy.nexora.networking.StartRequest

enum class StartStatus { OK, UNKNOWN_CAMERA, UNKNOWN_PHYSICAL_CAMERA, UNSUPPORTED_MODE }
data class ValidatedStart(val status: StartStatus, val appliedBitrate: Int? = null)

object StartRequestValidator {
    fun validate(report: CapabilityReport, request: StartRequest): ValidatedStart {
        val camera = report.cameras.firstOrNull { it.target.cameraId == request.cameraId }
            ?: return ValidatedStart(StartStatus.UNKNOWN_CAMERA)
        if (request.physicalId != null && request.physicalId !in camera.target.physicalCameraIds) {
            return ValidatedStart(StartStatus.UNKNOWN_PHYSICAL_CAMERA)
        }
        val mode = report.modesByCameraId[request.cameraId].orEmpty().firstOrNull {
            it.width == request.width && it.height == request.height && it.fps == request.fps && it.codec == CodecKind.H264
        } ?: return ValidatedStart(StartStatus.UNSUPPORTED_MODE)
        val encoder = report.encoders.firstOrNull { it.codec == CodecKind.H264 && it.supports(request.width, request.height, request.fps) }
            ?: return ValidatedStart(StartStatus.UNSUPPORTED_MODE)
        return ValidatedStart(StartStatus.OK, ModeCatalog.clampBitrate(request.bitrate, encoder.bitrateRange).coerceAtMost(mode.maxBitrate))
    }
}
