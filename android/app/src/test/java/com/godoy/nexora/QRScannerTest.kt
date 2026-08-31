package com.godoy.nexora

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QRScannerTest {
    @Test fun `accepts scoped MagicCam pairing QR`() {
        val result = QRScanner.parseResult("magiccam://192.168.1.24:6969?token=0123456789abcdef0123456789ABCDEF")
        assertEquals("192.168.1.24", result?.address)
        assertEquals(6969, result?.port)
        assertEquals("0123456789abcdef0123456789abcdef", result?.pairingToken)
    }

    @Test fun `rejects legacy unauthenticated and malformed QR values`() {
        assertNull(QRScanner.parseResult("192.168.1.24:6969"))
        assertNull(QRScanner.parseResult("magiccam://8.8.8.8:70000?token=0123456789abcdef0123456789abcdef"))
        assertNull(QRScanner.parseResult("magiccam://192.168.1.24:6969?token=short"))
    }
}
