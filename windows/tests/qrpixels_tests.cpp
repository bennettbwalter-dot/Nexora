#include "gui/qrpixels.h"
#include <stdexcept>

static void expectQr(bool value, const char* message)
{
	if (!value) throw std::runtime_error(message);
}

void RunQrPixelTests()
{
	const auto pixels = BuildQrPixels(1, [](int, int) { return true; });
	expectQr(pixels.side == 9, "QR image must include a four-module quiet zone");
	expectQr(pixels.rgb.size() == 9 * 9 * 3, "QR RGB buffer size is incorrect");
	expectQr(pixels.rgb[0] == 255, "QR quiet zone must be white");
	const auto center = ((4 * pixels.side) + 4) * 3;
	expectQr(pixels.rgb[center] == 0, "QR module must remain black");
}
