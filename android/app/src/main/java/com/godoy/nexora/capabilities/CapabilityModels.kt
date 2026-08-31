package com.godoy.nexora.capabilities

enum class CodecKind { H264 }

data class VideoSize(val width: Int, val height: Int)

data class CameraTarget(
    val cameraId: String,
    val lensFacing: Int?,
    val physicalCameraIds: Set<String> = emptySet()
)

data class CameraCapability(
    val target: CameraTarget,
    val sensorOrientation: Int?,
    val outputSizes: Set<VideoSize>,
    val aeFpsRanges: List<IntRange>,
    val hardwareLevel: Int?,
    val autofocusModes: Set<Int> = emptySet(),
    val stabilizationModes: Set<Int> = emptySet(),
    val opticalStabilizationModes: Set<Int> = emptySet(),
    val capabilities: Set<Int> = emptySet(),
    val hasFlash: Boolean = false
)

data class EncoderMode(val width: Int, val height: Int, val fps: Int)

data class EncoderCapability(
    val name: String,
    val codec: CodecKind,
    val isHardwareAccelerated: Boolean,
    val bitrateRange: IntRange,
    val supportedModes: Set<EncoderMode>
) {
    fun supports(width: Int, height: Int, fps: Int): Boolean =
        EncoderMode(width, height, fps) in supportedModes
}

data class StreamMode(
    val width: Int,
    val height: Int,
    val fps: Int,
    val codec: CodecKind,
    val bitrate: Int,
    val maxBitrate: Int
)

data class CapabilityReport(
    val cameras: List<CameraCapability>,
    val encoders: List<EncoderCapability>,
    val modesByCameraId: Map<String, List<StreamMode>>
)
