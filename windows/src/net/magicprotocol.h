#pragma once
#include <cstdint>
#include <span>
#include <string>
#include <vector>

namespace MagicProtocol {
constexpr std::size_t MaxMessage = 1024 * 1024;
constexpr std::size_t MaxString = 1024;
constexpr std::size_t MaxCameras = 64;
constexpr std::size_t MaxModesPerCamera = 128;
constexpr std::size_t MaxPhysicalIds = 32;
enum class Type : std::uint16_t { Capabilities=1, StartRequest=2, ActivationResult=3, StateUpdate=4, Metrics=5 };
struct Envelope { Type type; std::vector<std::uint8_t> payload; };
std::vector<std::uint8_t> Encode(Type type, std::span<const std::uint8_t> payload = {});
Envelope Decode(std::span<const std::uint8_t> bytes);
void ValidateCapabilities(std::span<const std::uint8_t> payload);
}
