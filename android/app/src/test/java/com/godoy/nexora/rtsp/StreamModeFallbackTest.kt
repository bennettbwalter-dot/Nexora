package com.godoy.nexora.rtsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamModeFallbackTest {
    @Test fun `failed 1440p returns to last working 1080p mode`() {
        val requested = PreparedMode(2560, 1440, 30, 8_000_000)
        val working = PreparedMode(1920, 1080, 30, 4_096_000)

        assertEquals(working, StreamModeFallback.afterFailure(requested, working))
    }

    @Test fun `failed non-1440 mode does not recurse`() {
        val requested = PreparedMode(1920, 1080, 30, 4_096_000)

        assertNull(StreamModeFallback.afterFailure(requested, requested))
    }

    @Test fun `failed 1440p does not fall back to a non-1080 mode`() {
        val requested = PreparedMode(2560, 1440, 30, 8_000_000)
        val working = PreparedMode(1280, 720, 30, 3_000_000)

        assertNull(StreamModeFallback.afterFailure(requested, working))
    }
}
