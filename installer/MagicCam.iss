#define AppName "MagicCam"
#define AppVersion "0.2.0"
#define AppPublisher "MagicCam open-source contributors"
#define AppExeName "MagicCam.exe"

[Setup]
AppId={{DB131D6B-31DF-4A0D-941D-E44A0E3B7F63}
AppName={#AppName}
AppVersion={#AppVersion}
AppPublisher={#AppPublisher}
DefaultDirName={autopf}\MagicCam
DefaultGroupName=MagicCam
DisableProgramGroupPage=yes
OutputDir=..\dist\installer
OutputBaseFilename=MagicCam-Windows-Setup
SetupIconFile=..\windows\res\nexora.ico
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
PrivilegesRequired=admin
UninstallDisplayIcon={app}\MagicCam.exe
LicenseFile=..\LICENSE
CloseApplications=yes
RestartApplications=no

[Tasks]
Name: "desktopicon"; Description: "Create a &desktop shortcut"; GroupDescription: "Additional shortcuts:"; Flags: unchecked

[Files]
Source: "..\dist\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs; Excludes: "Nexora.exe,magiccam.log,installer\*,apk\MagicCam-Android-v0.1.0.apk"
Source: "..\LICENSE"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\ATTRIBUTION.md"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\README.md"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\MagicCam"; Filename: "{app}\{#AppExeName}"; WorkingDir: "{app}"
Name: "{group}\MagicCam README"; Filename: "{app}\README.md"
Name: "{autodesktop}\MagicCam"; Filename: "{app}\{#AppExeName}"; WorkingDir: "{app}"; Tasks: desktopicon

[Run]
Filename: "{app}\softcam_installer.exe"; Parameters: "register ""{app}\softcam.dll"""; StatusMsg: "Registering MagicCam Camera..."; Flags: runhidden waituntilterminated
Filename: "{app}\{#AppExeName}"; Description: "Launch MagicCam"; WorkingDir: "{app}"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "{app}\softcam_installer.exe"; Parameters: "unregister ""{app}\softcam.dll"""; RunOnceId: "UnregisterMagicCamCamera"; Flags: runhidden waituntilterminated
