#include "virtualcameraformats.h"
#include <stdexcept>
#include <utility>

static void expectFormat(bool value, const char* message)
{
	if (!value) throw std::runtime_error(message);
}

void RunVirtualCameraFormatTests()
{
	expectFormat(VirtualCameraResolution(2) == std::pair{ 1920, 1080 }, "FHD mapping changed");
	expectFormat(VirtualCameraResolution(3) == std::pair{ 3840, 2160 }, "existing UHD mapping changed");
	expectFormat(VirtualCameraResolution(4) == std::pair{ 2560, 1440 }, "1440p mapping missing");
	expectFormat(VirtualCameraResolution(99) == std::pair{ 1280, 720 }, "fallback mapping changed");
}
