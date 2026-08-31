package com.godoy.nexora

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

class QRScanner() {

    data class Result(
        var address: String,
        var port: Int,
        var pairingToken: String
    )

    companion object {
        private val addressRegex = Regex("""\b((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\b""")

        internal fun parseResult(value: String): Result? {
            val match = Regex("""^magiccam://([^:]+):(\d{1,5})\?token=([0-9a-fA-F]{32})$""").matchEntire(value)
                ?: return null
            val address = match.groupValues[1]
            val port = match.groupValues[2].toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            if (!address.matches(addressRegex) || !isPrivateAddress(address)) return null
            return Result(address, port, match.groupValues[3].lowercase())
        }

        private fun isPrivateAddress(address: String): Boolean {
            val octets = address.split('.').mapNotNull { it.toIntOrNull() }
            if (octets.size != 4) return false
            return octets[0] == 10 ||
                    (octets[0] == 172 && octets[1] in 16..31) ||
                    (octets[0] == 192 && octets[1] == 168) ||
                    (octets[0] == 169 && octets[1] == 254)
        }
    }

    private var options: BarcodeScannerOptions
    private var scanner: BarcodeScanner

    private var enabled = false

    init {
        options = BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        scanner = BarcodeScanning.getClient(options)
    }

    fun start() {
        enabled = true
    }

    fun stop() {
        enabled = false
    }

    @OptIn(ExperimentalGetImage::class)
    fun launchScanTask(imageProxy: ImageProxy, callback: (QRScanner.Result?) -> Unit) {
        if(!enabled) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if(mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            val result = scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        // Stop the scanner. Further attempts at connecting should be
                        // manually triggered otherwise multiple connection might be established
                        // (for each frame of the camera)
                        stop()
                        callback(parseResult(barcode.rawValue ?: ""))
                    }
                    imageProxy.close()
                }
                .addOnFailureListener {
                    imageProxy.close()
                }
        }
    }

}
