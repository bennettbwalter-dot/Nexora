#include "platform/adbmanager.h"
#include <sstream>
#include <algorithm>

std::vector<AdbDevice> ParseAdbDevices(const std::string& text){
 std::vector<AdbDevice> result;std::istringstream lines(text);std::string line;
 while(std::getline(lines,line)){if(!line.empty()&&line.back()=='\r')line.pop_back();if(line.empty()||line.starts_with("List of devices")||line.starts_with("* daemon"))continue;std::istringstream fields(line);std::string serial,state;if(!(fields>>serial>>state))continue;AdbState parsed=state=="device"?AdbState::Authorized:state=="unauthorized"?AdbState::Unauthorized:state=="offline"?AdbState::Offline:AdbState::Error;std::string token,model;while(fields>>token)if(token.starts_with("model:"))model=token.substr(6);result.push_back({serial,parsed,model});
 }return result;
}
std::string AdbStatusMessage(const std::vector<AdbDevice>& devices){if(devices.empty())return "No Android device detected";if(devices.size()>1)return "Multiple Android devices detected; choose one";switch(devices[0].state){case AdbState::Authorized:return devices[0].model.empty()?"Android device ready":devices[0].model+" ready";case AdbState::Unauthorized:return "Unlock the phone and approve USB debugging";case AdbState::Offline:return "Android device is offline; reconnect USB";default:return "ADB device error";}}
ProcessResult AdbDeviceManager::Run(const std::vector<std::wstring>& args)const{return RunProcess(executable,args,std::chrono::seconds(10));}
std::vector<AdbDevice> AdbDeviceManager::List()const{auto r=Run({L"devices",L"-l"});if(r.timedOut||r.exitCode!=0)return{};return ParseAdbDevices(r.output);}
bool AdbDeviceManager::Configure(const std::string& serial)const{if(serial.empty())return false;std::wstring s(serial.begin(),serial.end());auto reverse=Run({L"-s",s,L"reverse",L"tcp:6969",L"tcp:6969"});if(reverse.timedOut||reverse.exitCode!=0)return false;auto forward=Run({L"-s",s,L"forward",L"tcp:8554",L"tcp:8554"});return !forward.timedOut&&forward.exitCode==0;}
bool AdbDeviceManager::Launch(const std::string& serial)const{if(serial.empty())return false;std::wstring s(serial.begin(),serial.end());auto stop=Run({L"-s",s,L"shell",L"am",L"force-stop",L"com.magiccam.app"});if(stop.timedOut||stop.exitCode!=0)return false;auto start=Run({L"-s",s,L"shell",L"am",L"start",L"-n",L"com.magiccam.app/com.godoy.nexora.MainActivity"});return !start.timedOut&&start.exitCode==0;}
bool AdbDeviceManager::Remove(const std::string& serial)const{if(serial.empty())return false;std::wstring s(serial.begin(),serial.end());auto reverse=Run({L"-s",s,L"reverse",L"--remove",L"tcp:6969"});auto forward=Run({L"-s",s,L"forward",L"--remove",L"tcp:8554"});return !reverse.timedOut&&!forward.timedOut&&reverse.exitCode==0&&forward.exitCode==0;}
