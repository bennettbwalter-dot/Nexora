package com.godoy.nexora.capabilities

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build

object EncoderCatalog {
    private const val H264 = "video/avc"

    fun inspect(): List<EncoderCapability> = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
        .asSequence()
        .filter(MediaCodecInfo::isEncoder)
        .filter { info -> info.supportedTypes.any { it.equals(H264, ignoreCase = true) } }
        .mapNotNull { info ->
            runCatching {
                val capabilities = info.getCapabilitiesForType(H264)
                val video = capabilities.videoCapabilities
                val supported = ModeCatalog.requestedSizes.flatMap { size ->
                    ModeCatalog.requestedFps.mapNotNull { fps ->
                        if (video.areSizeAndRateSupported(size.width, size.height, fps.toDouble())) {
                            EncoderMode(size.width, size.height, fps)
                        } else null
                    }
                }.toSet()
                val range = video.bitrateRange
                EncoderCapability(
                    name = info.name,
                    codec = CodecKind.H264,
                    isHardwareAccelerated = Build.VERSION.SDK_INT >= 29 && info.isHardwareAccelerated,
                    bitrateRange = range.lower..range.upper,
                    supportedModes = supported
                )
            }.getOrNull()
        }
        .toList()
}
