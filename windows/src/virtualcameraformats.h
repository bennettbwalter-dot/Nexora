#pragma once

#include <utility>

inline std::pair<int, int> VirtualCameraResolution(int persistedIndex)
{
	switch (persistedIndex)
	{
		case 0: return { 640, 480 };
		case 1: return { 1280, 720 };
		case 2: return { 1920, 1080 };
		case 3: return { 3840, 2160 };
		case 4: return { 2560, 1440 };
		default: return { 1280, 720 };
	}
}
