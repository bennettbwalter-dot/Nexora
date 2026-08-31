package com.godoy.nexora.capabilities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvertisedResolutionsTest {
    private fun camera(sizes: Set<VideoSize>) = CameraCapability(
        CameraTarget("0", 1), 90, sizes, listOf(15..60), 1
    )

    private fun encoder(vararg modes: EncoderMode) = EncoderCapability(
        "test-h264", CodecKind.H264, true, 1_000_000..16_000_000, modes.toSet()
    )

    @Test fun `1440p is hidden when encoder rejects it`() {
        val camera = camera(setOf(VideoSize(2560, 1440)))
        val encoder = encoder(EncoderMode(1920, 1080, 30))
        val report = CapabilityReport(
            listOf(camera),
            listOf(encoder),
            mapOf("0" to ModeCatalog.buildModes(camera, listOf(encoder)))
        )

        assertTrue(AdvertisedResolutions.forLens(report, 1).isEmpty())
    }

    @Test fun `advertises distinct 30 fps modes in descending pixel order`() {
        val sizes = setOf(VideoSize(1920, 1080), VideoSize(2560, 1440))
        val camera = camera(sizes)
        val encoder = encoder(
            EncoderMode(1920, 1080, 30),
            EncoderMode(2560, 1440, 30)
        )
        val report = CapabilityReport(
            listOf(camera),
            listOf(encoder),
            mapOf("0" to ModeCatalog.buildModes(camera, listOf(encoder)))
        )

        assertEquals(
            listOf(2560 to 1440, 1920 to 1080),
            AdvertisedResolutions.forLens(report, 1)
        )
    }
}
