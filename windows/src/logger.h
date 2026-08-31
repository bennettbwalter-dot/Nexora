#pragma once
#include "brand.h"

#include <ostream>
#include <iostream>
#include <fstream>
#include <cstdlib>
#include <filesystem>

/*
* Provides custom logging service.
* https://stackoverflow.com/a/17597747
*/
class Logger
{
public:
	static const int CONSOLE = 0;
	static const int FILE = 1;
	static const int DISABLED = 2;

	Logger(int mode) : mode(mode), filestream(ResolveLogPath(), std::ios::app)
	{
	}

	// Overload for using std::endl
	// https://stackoverflow.com/a/10059337
	Logger& operator<<(std::ostream& (*f)(std::ostream&))
	{
		if (mode != DISABLED)
		{
			stream() << std::endl;
		}
		return *this;
	}

	template<typename T>
	Logger& operator<<(const T& data)
	{
		if (mode != DISABLED)
		{
			stream() << data;
			stream().flush();
		}
		return *this;
	}

private:
	int mode;
	std::ofstream filestream;

	static std::filesystem::path ResolveLogPath()
	{
		std::filesystem::path localAppData;
#ifdef _WIN32
		char* value = nullptr;
		size_t valueLength = 0;
		if (_dupenv_s(&value, &valueLength, "LOCALAPPDATA") == 0 && value)
		{
			localAppData = value;
			std::free(value);
		}
#else
		if (const auto value = std::getenv("LOCALAPPDATA")) localAppData = value;
#endif
		if (!localAppData.empty())
		{
			const auto directory = localAppData / "MagicCam";
			std::error_code error;
			std::filesystem::create_directories(directory, error);
			if (!error) return directory / Brand::LogFile;
		}
		return std::filesystem::path(Brand::LogFile);
	}

	std::ostream& stream()
	{
		return mode == CONSOLE ? std::cout : filestream;
	}
};

extern Logger logger;
