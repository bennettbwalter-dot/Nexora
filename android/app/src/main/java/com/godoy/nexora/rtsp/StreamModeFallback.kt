package com.godoy.nexora.rtsp

data class PreparedMode(val width: Int, val height: Int, val fps: Int, val bitrate: Int)

object StreamModeFallback {
    fun afterFailure(requested: PreparedMode, lastWorking: PreparedMode?): PreparedMode? =
        lastWorking?.takeIf {
            requested.width == 2560 && requested.height == 1440 &&
                    it.width == 1920 && it.height == 1080 && it != requested
        }
}
