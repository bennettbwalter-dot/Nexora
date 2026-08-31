#pragma once
#include "platform/process.h"
#include <string>
#include <vector>
enum class AdbState { Missing, Unauthorized, Offline, Authorized, Error };
struct AdbDevice { std::string serial; AdbState state; std::string model; };
std::vector<AdbDevice> ParseAdbDevices(const std::string& text);
std::string AdbStatusMessage(const std::vector<AdbDevice>& devices);
class AdbDeviceManager {
public:
 explicit AdbDeviceManager(std::wstring executable): executable(std::move(executable)) {}
 std::vector<AdbDevice> List() const;
 bool Configure(const std::string& serial) const;
 bool Launch(const std::string& serial) const;
 bool Remove(const std::string& serial) const;
private: std::wstring executable;
 ProcessResult Run(const std::vector<std::wstring>& args) const;
};
