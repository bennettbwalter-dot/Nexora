package com.godoy.nexora.diagnostics

import com.godoy.nexora.capabilities.CapabilityReport

data class BuildInfo(val manufacturer: String, val model: String, val androidVersion: String)

object DiagnosticsFormatter {
    fun format(report: CapabilityReport, build: BuildInfo): String = buildString {
        appendLine("MagicCam camera diagnostics")
        appendLine("Manufacturer: ${build.manufacturer.ifBlank { "Unavailable" }}")
        appendLine("Model: ${build.model.ifBlank { "Unavailable" }}")
        appendLine("Android: ${build.androidVersion.ifBlank { "Unavailable" }}")
        appendLine()
        report.cameras.sortedBy { it.target.cameraId }.forEach { camera ->
            appendLine("Camera ${camera.target.cameraId}")
            appendLine("  Lens facing: ${camera.target.lensFacing ?: "Unavailable"}")
            appendLine("  Physical IDs: ${camera.target.physicalCameraIds.sorted().joinToString().ifBlank { "None" }}")
            camera.target.physicalCameraIds.sorted().forEach { appendLine("    Diagnostic only: $it") }
            appendLine("  Sensor orientation: ${camera.sensorOrientation ?: "Unavailable"}")
            appendLine("  Support level: ${camera.hardwareLevel ?: "Unavailable"}")
            appendLine("  Sizes: ${camera.outputSizes.sortedWith(compareByDescending<com.godoy.nexora.capabilities.VideoSize> { it.width.toLong() * it.height }.thenByDescending { it.width }).joinToString { "${it.width}x${it.height}" }}")
            appendLine("  AE/FPS ranges: ${camera.aeFpsRanges.joinToString { "${it.first}-${it.last}" }.ifBlank { "Unavailable" }}")
            appendLine("  AF modes: ${camera.autofocusModes.sorted().joinToString().ifBlank { "Unavailable" }}")
            appendLine("  EIS modes: ${camera.stabilizationModes.sorted().joinToString().ifBlank { "Unavailable" }}")
            appendLine("  OIS modes: ${camera.opticalStabilizationModes.sorted().joinToString().ifBlank { "Unavailable" }}")
            appendLine("  Manual capabilities: ${camera.capabilities.sorted().joinToString().ifBlank { "Unavailable" }}")
            appendLine("  Flash: ${camera.hasFlash}")
            appendLine("  Candidate modes:")
            report.modesByCameraId[camera.target.cameraId].orEmpty()
                .sortedWith(compareByDescending<com.godoy.nexora.capabilities.StreamMode> { it.width.toLong() * it.height }.thenByDescending { it.fps })
                .forEach { appendLine("    ${it.width}x${it.height}@${it.fps} H.264 ${it.bitrate}-${it.maxBitrate} bps") }
            appendLine()
        }
        appendLine("H.264 encoders")
        report.encoders.sortedBy { it.name }.forEach {
            appendLine("  ${it.name}; hardware=${it.isHardwareAccelerated}; bitrate=${it.bitrateRange.first}-${it.bitrateRange.last}")
        }
    }
}
