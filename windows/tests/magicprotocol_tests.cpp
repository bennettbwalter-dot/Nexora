#include "net/magicprotocol.h"
#include <iostream>
#include <stdexcept>
#include <vector>
using namespace MagicProtocol;
void RunAdbManagerTests();
void RunQrPixelTests();
void RunVirtualCameraFormatTests();
static void expect(bool value,const char* message){if(!value)throw std::runtime_error(message);}
template<class F> static void rejects(F f){try{f();throw std::runtime_error("Expected rejection");}catch(const std::invalid_argument&) {}}
int main(){
 try{
  const std::vector<std::uint8_t> golden{0x4d,0x43,0x41,0x4d,0,1,0,1,0,0,0,0}; expect(Encode(Type::Capabilities)==golden,"golden vector");
  auto bad=golden;bad[0]=0;rejects([&]{Decode(bad);});bad=golden;bad[5]=2;rejects([&]{Decode(bad);});
  bad=golden;bad[8]=0;bad[9]=0x10;bad[10]=0;bad[11]=1;rejects([&]{Decode(bad);});
  rejects([]{ValidateCapabilities(std::vector<std::uint8_t>{0,65});});
  rejects([]{ValidateCapabilities(std::vector<std::uint8_t>{0,1,0,1,'0',0,129});});
  RunAdbManagerTests();RunQrPixelTests();RunVirtualCameraFormatTests();std::cout<<"All MagicCam tests passed\n";return 0;
 }catch(const std::exception& e){std::cerr<<e.what()<<'\n';return 1;}
}
