package com.godoy.nexora.diagnostics

import com.godoy.nexora.capabilities.*
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsFormatterTest {
    @Test fun `report is complete and excludes private identifiers`() {
        val camera = CameraCapability(
            CameraTarget("0", 1, setOf("2")), 90, setOf(VideoSize(1920, 1080)), listOf(15..60), 1,
            setOf(1), setOf(1), setOf(1), setOf(1), true
        )
        val encoder = EncoderCapability("codec", CodecKind.H264, true, 1_000_000..16_000_000, setOf(EncoderMode(1920, 1080, 30)))
        val text = DiagnosticsFormatter.format(
            CapabilityReport(listOf(camera), listOf(encoder), mapOf("0" to ModeCatalog.buildModes(camera, listOf(encoder)))),
            BuildInfo("HONOR", "Magic V2", "15 SECRET-SERIAL 192.0.2.4 person@example.com".substringBefore(' '))
        )
        listOf("HONOR", "Magic V2", "Android: 15", "Camera 0", "Diagnostic only: 2", "1920x1080", "15-60", "AF modes", "EIS modes", "OIS modes", "Manual capabilities", "Flash: true", "codec", "1920x1080@30").forEach { assertTrue(it, text.contains(it)) }
        listOf("SECRET-SERIAL", "192.0.2.4", "person@example.com").forEach { assertFalse(it, text.contains(it)) }
    }
}
