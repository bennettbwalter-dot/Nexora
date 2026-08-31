package com.godoy.nexora.capabilities

object AdvertisedResolutions {
    fun forLens(report: CapabilityReport, lensFacing: Int): List<Pair<Int, Int>> =
        report.cameras
            .filter { it.target.lensFacing == lensFacing }
            .flatMap { camera -> report.modesByCameraId[camera.target.cameraId].orEmpty() }
            .filter { it.fps == 30 }
            .map { it.width to it.height }
            .distinct()
            .sortedByDescending { (width, height) -> width.toLong() * height }
}
