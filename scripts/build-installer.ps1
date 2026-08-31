param(
    [string]$InnoCompiler = "${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe"
)

$ErrorActionPreference = 'Stop'
$repositoryRoot = Split-Path -Parent $PSScriptRoot
$scriptPath = Join-Path $repositoryRoot 'installer\MagicCam.iss'
$apkSource = Join-Path $repositoryRoot 'android\app\build\outputs\apk\release\app-release.apk'
$apkTarget = Join-Path $repositoryRoot 'dist\apk\MagicCam-Android-v0.2.0.apk'
$application = Join-Path $repositoryRoot 'dist\MagicCam.exe'

foreach ($required in @($InnoCompiler, $scriptPath, $apkSource, $application)) {
    if (-not (Test-Path -LiteralPath $required -PathType Leaf)) {
        throw "Required installer input is missing: $required"
    }
}

New-Item -ItemType Directory -Path (Split-Path -Parent $apkTarget) -Force | Out-Null
Copy-Item -LiteralPath $apkSource -Destination $apkTarget -Force

& $InnoCompiler $scriptPath
if ($LASTEXITCODE -ne 0) {
    throw "Inno Setup failed with exit code $LASTEXITCODE"
}

$setup = Join-Path $repositoryRoot 'dist\installer\MagicCam-Windows-Setup.exe'
if (-not (Test-Path -LiteralPath $setup -PathType Leaf)) {
    throw "Installer compiler did not create $setup"
}

Get-FileHash -Algorithm SHA256 -LiteralPath $setup, $apkTarget |
    Select-Object Path, Hash
