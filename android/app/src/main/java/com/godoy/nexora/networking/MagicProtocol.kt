package com.godoy.nexora.networking

import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class MagicMessageType(val id: Int) {
    Capabilities(1), StartRequest(2), ActivationResult(3), StateUpdate(4), Metrics(5);
    companion object { fun fromId(id: Int) = entries.firstOrNull { it.id == id } ?: error("Unknown message type") }
}

data class MagicEnvelope(val type: MagicMessageType, val payload: ByteArray)
data class StartRequest(
    val cameraId: String,
    val physicalId: String? = null,
    val width: Int,
    val height: Int,
    val fps: Int,
    val bitrate: Int,
    val orientation: Int = 0,
    val mirrorOutput: Boolean = false
)
data class ActivationResult(val accepted: Boolean, val detail: String)
data class StateUpdate(val cameraId: String, val width: Int, val height: Int, val fps: Int)
data class Metrics(val decodedFps: Int, val droppedFrames: Long, val decodeLatencyMs: Int)

object MagicProtocol {
    const val VERSION = 1
    const val MAX_MESSAGE = 1_048_576
    const val MAX_STRING = 1_024
    const val MAX_CAMERAS = 64
    const val MAX_MODES_PER_CAMERA = 128
    const val MAX_PHYSICAL_IDS = 32
    private val magic = byteArrayOf(0x4D, 0x43, 0x41, 0x4D)

    fun encode(type: MagicMessageType, payload: ByteArray = byteArrayOf()): ByteArray {
        require(payload.size <= MAX_MESSAGE)
        return ByteBuffer.allocate(12 + payload.size).order(ByteOrder.BIG_ENDIAN)
            .put(magic).putShort(VERSION.toShort()).putShort(type.id.toShort()).putInt(payload.size).put(payload).array()
    }

    fun decode(bytes: ByteArray): MagicEnvelope {
        require(bytes.size >= 12) { "Truncated header" }
        val reader = Reader(bytes)
        require(reader.bytes(4).contentEquals(magic)) { "Bad magic" }
        require(reader.u16() == VERSION) { "Unsupported version" }
        val type = MagicMessageType.fromId(reader.u16())
        val size = reader.u32()
        require(size <= MAX_MESSAGE) { "Message too large" }
        require(size == reader.remaining()) { "Payload length mismatch" }
        return MagicEnvelope(type, reader.bytes(size))
    }

    fun validateCapabilitiesPayload(payload: ByteArray) {
        val reader = Reader(payload)
        val cameras = reader.count(MAX_CAMERAS)
        repeat(cameras) {
            reader.string()
            repeat(reader.count(MAX_PHYSICAL_IDS)) { reader.string() }
            val modes = reader.count(MAX_MODES_PER_CAMERA)
            repeat(modes) { reader.u32(); reader.u32(); reader.u32() }
        }
        require(reader.remaining() == 0) { "Trailing capabilities data" }
    }

    class Reader(private val data: ByteArray) {
        private val buffer = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN)
        fun remaining() = buffer.remaining()
        fun bytes(size: Int): ByteArray { require(size >= 0 && size <= remaining()) { "Truncated field" }; return ByteArray(size).also(buffer::get) }
        fun u16(): Int { require(remaining() >= 2) { "Truncated integer" }; return buffer.short.toInt() and 0xffff }
        fun u32(): Int { require(remaining() >= 4) { "Truncated integer" }; val value = buffer.int; require(value >= 0) { "Integer out of range" }; return value }
        fun count(max: Int): Int = u16().also { require(it <= max) { "Count exceeds limit" } }
        fun string(): String { val size = u16(); require(size <= MAX_STRING) { "String exceeds limit" }; return bytes(size).toString(Charsets.UTF_8) }
    }
}
