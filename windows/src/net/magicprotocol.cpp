#include "net/magicprotocol.h"
#include <array>
#include <stdexcept>

namespace MagicProtocol {
namespace {
constexpr std::array<std::uint8_t,4> Magic{0x4d,0x43,0x41,0x4d};
class Reader {
public:
    explicit Reader(std::span<const std::uint8_t> data): data(data) {}
    std::size_t remaining() const { return data.size()-offset; }
    std::uint16_t u16(){ require(2); auto v=static_cast<std::uint16_t>((data[offset]<<8)|data[offset+1]); offset+=2; return v; }
    std::uint32_t u32(){ require(4); std::uint32_t v=(std::uint32_t(data[offset])<<24)|(std::uint32_t(data[offset+1])<<16)|(std::uint32_t(data[offset+2])<<8)|data[offset+3]; offset+=4; return v; }
    std::span<const std::uint8_t> bytes(std::size_t n){ require(n); auto out=data.subspan(offset,n); offset+=n; return out; }
    std::size_t count(std::size_t max){ auto value=u16(); if(value>max) throw std::invalid_argument("Count exceeds limit"); return value; }
    std::string string(){ auto n=u16(); if(n>MaxString) throw std::invalid_argument("String exceeds limit"); auto value=bytes(n); return {reinterpret_cast<const char*>(value.data()),value.size()}; }
private:
    std::span<const std::uint8_t> data; std::size_t offset=0;
    void require(std::size_t n) const { if(n>remaining()) throw std::invalid_argument("Truncated field"); }
};
void put16(std::vector<std::uint8_t>& out,std::uint16_t v){out.push_back(v>>8);out.push_back(v&0xff);}
void put32(std::vector<std::uint8_t>& out,std::uint32_t v){out.push_back(v>>24);out.push_back(v>>16);out.push_back(v>>8);out.push_back(v);}
}
std::vector<std::uint8_t> Encode(Type type,std::span<const std::uint8_t> payload){
    if(payload.size()>MaxMessage) throw std::invalid_argument("Message too large");
    std::vector<std::uint8_t> out(Magic.begin(),Magic.end()); out.reserve(12+payload.size()); put16(out,1);put16(out,static_cast<std::uint16_t>(type));put32(out,static_cast<std::uint32_t>(payload.size()));out.insert(out.end(),payload.begin(),payload.end());return out;
}
Envelope Decode(std::span<const std::uint8_t> bytes){
    Reader r(bytes); auto magic=r.bytes(4); if(!std::equal(magic.begin(),magic.end(),Magic.begin())) throw std::invalid_argument("Bad magic"); if(r.u16()!=1) throw std::invalid_argument("Unsupported version"); auto type=r.u16(); if(type<1||type>5) throw std::invalid_argument("Unknown type"); auto size=r.u32(); if(size>MaxMessage) throw std::invalid_argument("Message too large"); if(size!=r.remaining()) throw std::invalid_argument("Payload length mismatch"); auto payload=r.bytes(size); return {static_cast<Type>(type),{payload.begin(),payload.end()}};
}
void ValidateCapabilities(std::span<const std::uint8_t> payload){ Reader r(payload); auto cameras=r.count(MaxCameras); for(std::size_t i=0;i<cameras;++i){r.string();auto physical=r.count(MaxPhysicalIds);for(std::size_t p=0;p<physical;++p)r.string();auto modes=r.count(MaxModesPerCamera);for(std::size_t m=0;m<modes;++m){r.u32();r.u32();r.u32();}}if(r.remaining()!=0)throw std::invalid_argument("Trailing data"); }
}
