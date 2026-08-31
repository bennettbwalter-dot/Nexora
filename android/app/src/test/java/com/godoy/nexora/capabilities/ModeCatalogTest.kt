package com.godoy.nexora.capabilities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.godoy.nexora.networking.StartRequest

class ModeCatalogTest {
    private fun camera(
        sizes: Set<VideoSize> = setOf(VideoSize(1920, 1080)),
        fps: List<IntRange> = listOf(15..60)
    ) = CameraCapability(CameraTarget("0", 1), 90, sizes, fps, 1)

    private fun encoder(vararg modes: EncoderMode) = EncoderCapability(
        "test-h264", CodecKind.H264, true, 1_000_000..16_000_000, modes.toSet()
    )

    @Test fun `1080p30 intersection succeeds`() {
        val result = ModeCatalog.buildModes(camera(), listOf(encoder(EncoderMode(1920, 1080, 30))))
        assertEquals(listOf(StreamMode(1920, 1080, 30, CodecKind.H264, 7_776_000, 16_000_000)), result)
    }

    @Test fun `native 1440p30 intersection uses 8 Mbps`() {
        val size = VideoSize(2560, 1440)
        val result = ModeCatalog.buildModes(
            camera(setOf(size), listOf(30..30)),
            listOf(encoder(EncoderMode(2560, 1440, 30)))
        )
        assertEquals(
            listOf(StreamMode(2560, 1440, 30, CodecKind.H264, 8_000_000, 16_000_000)),
            result
        )
    }

    @Test fun `missing camera size is rejected`() {
        val result = ModeCatalog.buildModes(camera(emptySet()), listOf(encoder(EncoderMode(1920, 1080, 30))))
        assertTrue(result.isEmpty())
    }

    @Test fun `AE range excluding 60 rejects 60`() {
        val result = ModeCatalog.buildModes(camera(fps = listOf(15..30)), listOf(encoder(EncoderMode(1920, 1080, 60))))
        assertTrue(result.isEmpty())
    }

    @Test fun `encoder rejection removes 4K`() {
        val result = ModeCatalog.buildModes(
            camera(setOf(VideoSize(3840, 2160))),
            listOf(encoder(EncoderMode(1920, 1080, 30)))
        )
        assertTrue(result.isEmpty())
    }

    @Test fun `manual bitrate clamps to encoder range`() {
        assertEquals(1_000_000, ModeCatalog.clampBitrate(100, 1_000_000..16_000_000))
        assertEquals(16_000_000, ModeCatalog.clampBitrate(50_000_000, 1_000_000..16_000_000))
    }

    @Test fun `catalog emits only requested sizes and fps`() {
        val allModes = ModeCatalog.requestedSizes.flatMap { size ->
            ModeCatalog.requestedFps.map { EncoderMode(size.width, size.height, it) }
        }
        val result = ModeCatalog.buildModes(
            camera(ModeCatalog.requestedSizes.toSet(), listOf(1..240)),
            listOf(encoder(*allModes.toTypedArray()))
        )
        assertFalse(result.isEmpty())
        assertTrue(result.all { it.fps in setOf(15, 24, 30, 60, 120) })
        assertTrue(result.all { VideoSize(it.width, it.height) in ModeCatalog.requestedSizes })
    }

    @Test fun `start validation distinguishes camera mode and bitrate failures`() {
        val camera = camera()
        val encoder = encoder(EncoderMode(1920, 1080, 30))
        val report = CapabilityReport(listOf(camera), listOf(encoder), mapOf("0" to ModeCatalog.buildModes(camera, listOf(encoder))))
        assertEquals(StartStatus.UNKNOWN_CAMERA, StartRequestValidator.validate(report, StartRequest("9", width=1920, height=1080, fps=30, bitrate=8_000_000)).status)
        assertEquals(StartStatus.UNSUPPORTED_MODE, StartRequestValidator.validate(report, StartRequest("0", width=3840, height=2160, fps=30, bitrate=8_000_000)).status)
        assertEquals(16_000_000, StartRequestValidator.validate(report, StartRequest("0", width=1920, height=1080, fps=30, bitrate=99_000_000)).appliedBitrate)
    }
}
