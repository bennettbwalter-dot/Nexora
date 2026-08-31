#pragma once
#include <chrono>
#include <string>
#include <vector>
struct ProcessResult { unsigned long exitCode; std::string output; bool timedOut; };
ProcessResult RunProcess(const std::wstring& executable, const std::vector<std::wstring>& arguments, std::chrono::milliseconds timeout);
