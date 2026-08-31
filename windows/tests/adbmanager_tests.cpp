#include "platform/adbmanager.h"
#include <stdexcept>
#include <string>
static void expect(bool v){if(!v)throw std::runtime_error("ADB parser test failed");}
void RunAdbManagerTests(){
 expect(ParseAdbDevices("").empty());expect(ParseAdbDevices("List of devices attached\r\n\r\n").empty());
 auto unauthorized=ParseAdbDevices("SERIAL\tunauthorized usb:1\r\n");expect(unauthorized.size()==1&&unauthorized[0].state==AdbState::Unauthorized);
 auto offline=ParseAdbDevices("SERIAL\toffline\n");expect(offline[0].state==AdbState::Offline);
 auto phone=ParseAdbDevices("* daemon started successfully *\nList of devices attached\nABC\tdevice product:magic model:HONOR_Magic_V2 transport_id:1\n");expect(phone.size()==1&&phone[0].model=="HONOR_Magic_V2");
 auto multiple=ParseAdbDevices("A\tdevice\nB\tdevice\n");expect(multiple.size()==2);
 expect(AdbStatusMessage(phone).find("ABC")==std::string::npos);
}
