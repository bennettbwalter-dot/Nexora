#pragma once
#include <string_view>
namespace Brand {
inline constexpr std::string_view AppName = "MagicCam";
inline constexpr std::string_view WindowTitle = "MagicCam";
inline constexpr std::string_view CameraName = "MagicCam Camera";
inline constexpr std::string_view LogFile = "magiccam.log";
}

static_assert(Brand::AppName == std::string_view("MagicCam"));
static_assert(Brand::CameraName == std::string_view("MagicCam Camera"));
