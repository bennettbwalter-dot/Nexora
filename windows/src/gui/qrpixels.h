#pragma once

#include <cstddef>
#include <vector>

struct QrPixels
{
	int side;
	std::vector<unsigned char> rgb;
};

template <typename ModuleAt>
QrPixels BuildQrPixels(int moduleCount, ModuleAt moduleAt)
{
	constexpr int quietZone = 4;
	const int side = moduleCount + (quietZone * 2);
	QrPixels result{ side, std::vector<unsigned char>(static_cast<std::size_t>(side * side * 3), 255) };

	for (int y = 0; y < moduleCount; ++y)
	{
		for (int x = 0; x < moduleCount; ++x)
		{
			const unsigned char value = moduleAt(x, y) ? 0 : 255;
			const auto offset = static_cast<std::size_t>(((y + quietZone) * side + (x + quietZone)) * 3);
			result.rgb[offset] = value;
			result.rgb[offset + 1] = value;
			result.rgb[offset + 2] = value;
		}
	}

	return result;
}
