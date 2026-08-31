#include "platform/process.h"
#include <windows.h>
#include <stdexcept>

namespace {
std::wstring Quote(const std::wstring& value) {
    if (value.find_first_of(L" \t\"") == std::wstring::npos) return value;
    std::wstring out=L"\""; unsigned slashes=0;
    for (wchar_t c:value) { if(c==L'\\'){++slashes;continue;} if(c==L'\"'){out.append(slashes*2+1,L'\\');out+=c;slashes=0;continue;} out.append(slashes,L'\\');slashes=0;out+=c; }
    out.append(slashes*2,L'\\');out+=L'\"';return out;
}
}
ProcessResult RunProcess(const std::wstring& executable,const std::vector<std::wstring>& arguments,std::chrono::milliseconds timeout){
    SECURITY_ATTRIBUTES sa{sizeof(sa),nullptr,TRUE}; HANDLE readPipe=nullptr,writePipe=nullptr;
    if(!CreatePipe(&readPipe,&writePipe,&sa,0)) throw std::runtime_error("CreatePipe failed");
    SetHandleInformation(readPipe,HANDLE_FLAG_INHERIT,0);
    std::wstring command=Quote(executable);for(const auto& arg:arguments){command+=L" "+Quote(arg);}
    STARTUPINFOW si{};si.cb=sizeof(si);si.dwFlags=STARTF_USESTDHANDLES;si.hStdOutput=writePipe;si.hStdError=writePipe;si.hStdInput=GetStdHandle(STD_INPUT_HANDLE);
    PROCESS_INFORMATION pi{};std::vector<wchar_t> mutableCommand(command.begin(),command.end());mutableCommand.push_back(0);
    BOOL started=CreateProcessW(executable.c_str(),mutableCommand.data(),nullptr,nullptr,TRUE,CREATE_NO_WINDOW,nullptr,nullptr,&si,&pi);CloseHandle(writePipe);
    if(!started){CloseHandle(readPipe);throw std::runtime_error("CreateProcessW failed");}
    DWORD wait=WaitForSingleObject(pi.hProcess,static_cast<DWORD>(timeout.count()));bool timedOut=wait==WAIT_TIMEOUT;if(timedOut)TerminateProcess(pi.hProcess,1);
    std::string output;char buffer[4096];DWORD read=0;while(ReadFile(readPipe,buffer,sizeof(buffer),&read,nullptr)&&read)output.append(buffer,read);
    DWORD exitCode=1;GetExitCodeProcess(pi.hProcess,&exitCode);CloseHandle(readPipe);CloseHandle(pi.hThread);CloseHandle(pi.hProcess);return{exitCode,output,timedOut};
}
