package com.godoy.nexora.rtsp

import com.pedro.encoder.input.video.CameraHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class StreamOptionsTest {
    @Test
    fun `desktop activation packet preserves controls and converts kbps to bps`() {
        val packet = ByteBuffer.allocate(53).order(ByteOrder.BIG_ENDIAN).apply {
            put(0) // packet type
            putInt(30)
            putInt(1920)
            putInt(1080)
            putInt(1) // back camera
            putInt(0) // adaptive bitrate
            putInt(4000)
            putInt(500)
            putInt(25000)
            putInt(1) // stabilization
            putInt(1) // flash
            putInt(0) // H.264
            putInt(1) // manual focus
            putShort(0) // filter sliders
            putShort(0) // active effect filter
        }.array()

        val options = StreamOptions.deserialize(packet)

        assertEquals(CameraHelper.Facing.BACK, options.camera)
        assertEquals(1920, options.width)
        assertEquals(1080, options.height)
        assertEquals(30, options.fps)
        assertEquals(4000 * 1024, options.bitrate)
        assertEquals(500 * 1024, options.adaptiveBitrateMin)
        assertEquals(25000 * 1024, options.adaptiveBitrateMax)
        assertFalse(options.adaptiveBitrateEnabled)
        assertTrue(options.stabilization)
        assertTrue(options.flashEnabled)
        assertEquals(1, options.focusMode)
        assertFalse(options.h265Enabled)
    }
}
