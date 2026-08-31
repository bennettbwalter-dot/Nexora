package com.godoy.nexora.capabilities

object ModeCatalog {
    val requestedSizes = listOf(
        VideoSize(1280, 720),
        VideoSize(1920, 1080),
        VideoSize(2560, 1440),
        VideoSize(3840, 2160)
    )
    val requestedFps = listOf(15, 24, 30, 60, 120)

    fun buildModes(camera: CameraCapability, encoders: List<EncoderCapability>): List<StreamMode> {
        val h264 = encoders.filter { it.codec == CodecKind.H264 }
            .sortedByDescending { it.isHardwareAccelerated }
        return requestedSizes.flatMap { size ->
            requestedFps.mapNotNull { fps ->
                if (size !in camera.outputSizes || camera.aeFpsRanges.none { fps in it }) return@mapNotNull null
                val encoder = h264.firstOrNull { it.supports(size.width, size.height, fps) }
                    ?: return@mapNotNull null
                val desired = defaultBitrate(size.width, size.height, fps)
                StreamMode(
                    size.width,
                    size.height,
                    fps,
                    CodecKind.H264,
                    clampBitrate(desired, encoder.bitrateRange),
                    encoder.bitrateRange.last
                )
            }
        }
    }

    fun clampBitrate(requested: Int, supported: IntRange): Int =
        requested.coerceIn(supported.first, supported.last)

    private fun defaultBitrate(width: Int, height: Int, fps: Int): Int =
        if (width == 2560 && height == 1440 && fps == 30) 8_000_000
        else ((width.toLong() * height * fps) / 8L).coerceIn(2_000_000L, 32_000_000L).toInt()
}
