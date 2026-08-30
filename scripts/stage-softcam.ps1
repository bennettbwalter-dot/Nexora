[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$source = Join-Path $repoRoot 'windows\3rdparty\softcam'
$target = Join-Path $repoRoot 'build\softcam'
$expected = [System.IO.Path]::GetFullPath((Join-Path $repoRoot 'build\softcam'))

if ([System.IO.Path]::GetFullPath($target) -ne $expected) {
    throw "Refusing unexpected staging target: $target"
}
if (-not (Test-Path -LiteralPath (Join-Path $source 'softcam.sln'))) {
    throw 'The softcam submodule is not initialized.'
}
if (Test-Path -LiteralPath $target) {
    Remove-Item -LiteralPath $target -Recurse -Force
}
New-Item -ItemType Directory -Path $target | Out-Null
Get-ChildItem -LiteralPath $source -Force | Where-Object Name -ne '.git' |
    Copy-Item -Destination $target -Recurse -Force

$files = @(
    'src\softcamcore\DShowSoftcam.cpp',
    'src\softcam\softcam.cpp',
    'src\softcamcore\FrameBuffer.cpp'
)
foreach ($relativePath in $files) {
    $path = Join-Path $target $relativePath
    $content = Get-Content -LiteralPath $path -Raw
    if (-not $content.Contains('DirectShow Softcam')) {
        throw "Expected upstream camera name was not found in $relativePath"
    }
    $content.Replace('DirectShow Softcam', 'MagicCam Camera') |
        Set-Content -LiteralPath $path -NoNewline
}

Write-Host "Staged branded softcam source at $target"
