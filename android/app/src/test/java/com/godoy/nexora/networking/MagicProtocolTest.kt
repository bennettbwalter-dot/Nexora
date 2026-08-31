package com.godoy.nexora.networking

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MagicProtocolTest {
    @Test fun `empty capabilities matches golden header`() {
        assertArrayEquals(byteArrayOf(0x4D,0x43,0x41,0x4D,0,1,0,1,0,0,0,0), MagicProtocol.encode(MagicMessageType.Capabilities))
    }
    @Test fun `round trip`() {
        val decoded = MagicProtocol.decode(MagicProtocol.encode(MagicMessageType.Metrics, byteArrayOf(1,2)))
        assertEquals(MagicMessageType.Metrics, decoded.type)
        assertArrayEquals(byteArrayOf(1,2), decoded.payload)
    }
    @Test fun `rejects malformed envelopes and bounded fields`() {
        rejects { MagicProtocol.decode(byteArrayOf(0,0,0,0,0,1,0,1,0,0,0,0)) }
        rejects { MagicProtocol.decode(byteArrayOf(0x4D,0x43,0x41,0x4D,0,2,0,1,0,0,0,0)) }
        rejects { MagicProtocol.decode(byteArrayOf(0x4D,0x43,0x41,0x4D,0,1,0,1,0,0x10,0,1)) }
        rejects { MagicProtocol.Reader(byteArrayOf(0,2,65)).string() }
        rejects { MagicProtocol.validateCapabilitiesPayload(ByteBuffer.allocate(2).order(ByteOrder.BIG_ENDIAN).putShort(65).array()) }
        val tooManyModes = ByteBuffer.allocate(7).order(ByteOrder.BIG_ENDIAN).putShort(1).putShort(1).put('0'.code.toByte()).putShort(129).array()
        rejects { MagicProtocol.validateCapabilitiesPayload(tooManyModes) }
    }
    private fun rejects(block: () -> Unit) { try { block(); throw AssertionError("Expected rejection") } catch (_: IllegalArgumentException) {} }
}
