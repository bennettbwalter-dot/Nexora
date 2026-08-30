# MagicCam Phase 1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Produce and verify a free, local-only MagicCam Android APK and Windows x64 application that bridge an authorized HONOR Magic V2 to the DirectShow device **MagicCam Camera** over automatic ADB USB tunnels at a genuinely supported H.264 1920x1080 30 fps mode.

**Architecture:** Retain Nexora's Camera2/MediaCodec/RTSP/FFmpeg/softcam pipeline. Add a tested Camera2 and encoder capability model, a bounded versioned control protocol, selected-device ADB management, explicit camera IDs, capability-driven native controls, and measured receiver diagnostics. Keep Wi-Fi and filters available without Phase 1 enhancements.

**Tech Stack:** Kotlin 2.2, Android SDK 35, Camera2, MediaCodec, RootEncoder 2.6.1, RTSP Server 1.3.6, C++17, Visual Studio 2022, wxWidgets, Asio, FFmpeg, DirectShow softcam, PowerShell, Gradle, JUnit 4.

## Global Constraints

- Preserve Git history, `LICENSE`, `ATTRIBUTION.md`, Nexora/VCamdroid credit, and every softcam notice.
- Do not hard-code HONOR Magic V2 camera IDs or advertise unreported camera/mode combinations.
- Candidate dimensions are exactly 1280x720, 1920x1080, and 3840x2160; candidate FPS values are exactly 24, 25, 30, 50, and 60.
- H.264 is the default. H.265 appears only when a hardware encoder reports the requested size/rate.
- No watermark, timeout, subscription, account, advertisement, cloud service, analytics, telemetry, updater, audio, recording, Media Foundation backend, or new Wi-Fi/filter work.
- Never claim 1080p60, 4K30, latency, hardware decoding, stability duration, or OBS success without direct evidence.
- Use focused tests and one review per task. Do not rewrite unrelated working code.
- Keep generated dependencies and build trees out of Git.

---

## File map

### Android files to create

- `android/app/src/main/java/com/godoy/nexora/capabilities/CapabilityModels.kt` — pure capability domain types.
- `android/app/src/main/java/com/godoy/nexora/capabilities/ModeCatalog.kt` — pure camera/encoder intersection and bitrate clamping.
- `android/app/src/main/java/com/godoy/nexora/capabilities/CameraCatalog.kt` — Camera2 enumeration and labels.
- `android/app/src/main/java/com/godoy/nexora/capabilities/EncoderCatalog.kt` — MediaCodec enumeration.
- `android/app/src/main/java/com/godoy/nexora/diagnostics/DiagnosticsFormatter.kt` — privacy-safe plain-text output.
- `android/app/src/main/java/com/godoy/nexora/DiagnosticsActivity.kt` — display, copy, and document-picker save actions.
- `android/app/src/main/java/com/godoy/nexora/networking/MagicProtocol.kt` — `MCAM` envelope and payload codec.
- `android/app/src/test/java/com/godoy/nexora/capabilities/ModeCatalogTest.kt` — pure JVM capability tests.
- `android/app/src/test/java/com/godoy/nexora/diagnostics/DiagnosticsFormatterTest.kt` — privacy and formatting tests.
- `android/app/src/test/java/com/godoy/nexora/networking/MagicProtocolTest.kt` — bounds and golden-vector tests.

### Windows files to create

- `windows/src/brand.h` — centralized desktop product strings.
- `windows/src/net/magicprotocol.h` and `magicprotocol.cpp` — matching bounded protocol types and codec.
- `windows/src/platform/process.h` and `process.cpp` — no-shell child-process execution with captured output.
- `windows/src/platform/adbdevicemanager.h` and `adbdevicemanager.cpp` — device parsing, selected-serial tunnels, and states.
- `windows/tests/test_main.cpp` — dependency-free native test runner.
- `windows/tests/magicprotocol_tests.cpp` — malformed and golden-vector protocol tests.
- `windows/tests/adbdevicemanager_tests.cpp` — ADB output parser tests.
- `windows/MagicCam.Tests.vcxproj` — x64 native tests.
- `scripts/stage-softcam.ps1` — reproducible branded softcam build-source staging without modifying the submodule.

### Existing files to modify

- Android: `build.gradle.kts`, `settings.gradle.kts`, `AndroidManifest.xml`, strings/layouts, `MainActivity.kt`, `StreamActivity.kt`, `Streamer.kt`, `StreamOptions.kt`, `ConnectionManager.kt`, and descriptor/control classes.
- Windows: `Nexora.sln`, `Nexora.vcxproj`, application/window/config/device views, server/connection/serializer/RTSP manager/receiver, DirectShow source, resources, install/uninstall/package scripts.
- Repository: `README.md`, `ATTRIBUTION.md`, `docs/BUILDING.md`, `.gitignore`, and Windows/Android GitHub workflows.

---

### Task 1: Reproduce the untouched upstream builds

**Files:**
- No source changes.
- Generated only: `android/app/build/`, `vcpkg_installed/`, `windows/3rdparty/softcam/dist/`, `dist/`.

**Interfaces:**
- Consumes: pristine Nexora commit `3aba624` plus approved design commit `d5fd573`.
- Produces: verified local JDK/SDK/vcpkg/MSBuild commands and an honest baseline result for both platforms.

- [ ] **Step 1: Install JDK 17 and Android command-line tools**

Run from PowerShell. Keep the SDK outside the repository:

```powershell
winget install --id Microsoft.OpenJDK.17 --exact --silent --accept-package-agreements --accept-source-agreements
$sdkRoot = 'C:\Users\Nick\AppData\Local\MagicCam\AndroidSdk'
$archive = 'C:\Users\Nick\AppData\Local\MagicCam\commandlinetools-win-15859902_latest.zip'
New-Item -ItemType Directory -Force -Path (Split-Path $archive), $sdkRoot | Out-Null
Invoke-WebRequest 'https://dl.google.com/android/repository/commandlinetools-win-15859902_latest.zip' -OutFile $archive
if ((Get-FileHash -Algorithm SHA256 $archive).Hash -ne '90AE805D20434428BFFCB699C290860F19BB5F66A67E6B330067E3DE801FB04A') { throw 'Android command-line tools hash mismatch' }
Expand-Archive -LiteralPath $archive -DestinationPath "$sdkRoot\unpacked" -Force
New-Item -ItemType Directory -Force -Path "$sdkRoot\cmdline-tools\latest" | Out-Null
Copy-Item -Recurse -Force "$sdkRoot\unpacked\cmdline-tools\*" "$sdkRoot\cmdline-tools\latest\"
```

Expected: the hash matches Google's published checksum and `sdkmanager.bat` exists below `cmdline-tools\latest\bin`.

- [ ] **Step 2: Install SDK 35 and accept its licenses**

```powershell
$jdk = Get-ChildItem 'C:\Program Files\Microsoft\jdk-17*' -Directory | Sort-Object Name -Descending | Select-Object -First 1
$env:JAVA_HOME = $jdk.FullName
$env:ANDROID_HOME = 'C:\Users\Nick\AppData\Local\MagicCam\AndroidSdk'
$sdkmanager = "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat"
1..20 | ForEach-Object { 'y' } | & $sdkmanager --sdk_root=$env:ANDROID_HOME --licenses
& $sdkmanager --sdk_root=$env:ANDROID_HOME 'platform-tools' 'platforms;android-35' 'build-tools;35.0.0'
```

Expected: all requested packages finish with exit code 0.

- [ ] **Step 3: Build untouched Android**

```powershell
$env:JAVA_HOME = (Get-ChildItem 'C:\Program Files\Microsoft\jdk-17*' -Directory | Sort-Object Name -Descending | Select-Object -First 1).FullName
$env:ANDROID_HOME = 'C:\Users\Nick\AppData\Local\MagicCam\AndroidSdk'
& '.\android\gradlew.bat' -p '.\android' --no-daemon test assembleRelease
```

Expected: `BUILD SUCCESSFUL` and `android/app/build/outputs/apk/release/app-release.apk` exists. If source fails, preserve the first actionable compiler/test failure before editing.

- [ ] **Step 4: Restore Windows dependencies and build untouched softcam**

```powershell
$vcpkg = 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\VC\vcpkg\vcpkg.exe'
& $vcpkg install --x-manifest-root="$PWD" --x-install-root="$PWD\vcpkg_installed" --triplet x64-windows
$msbuild = 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe'
& $msbuild '.\windows\3rdparty\softcam\softcam.sln' /m /t:softcam /p:Configuration=Release /p:Platform=x64
& $msbuild '.\windows\3rdparty\softcam\examples\softcam_installer\softcam_installer.sln' /m /p:Configuration=Release /p:Platform=x64
```

Expected: both MSBuild commands report `0 Error(s)`.

- [ ] **Step 5: Build untouched Windows**

```powershell
& 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe' '.\windows\Nexora.sln' /m /p:Configuration=Release /p:Platform=x64
```

Expected: `0 Error(s)` and `dist/Nexora.exe` exists. Record missing workloads or source failures verbatim before Task 2.

---

### Task 2: Isolate MagicCam branding and stage a branded virtual camera

**Files:**
- Create: `windows/src/brand.h`, `scripts/stage-softcam.ps1`.
- Modify: `.gitignore`, Android strings/build settings, `windows/Nexora.vcxproj`, UI title/resources, logger/settings names, install/uninstall/package scripts, `ATTRIBUTION.md`.
- Test: existing Android test plus native build smoke checks.

**Interfaces:**
- Consumes: untouched build commands from Task 1.
- Produces: `Brand::AppName`, `Brand::WindowTitle`, `Brand::CameraName`; `MagicCam.exe`; `MagicCam-Android-v0.1.0.apk`; staged softcam binary whose DirectShow friendly name is `MagicCam Camera`.

- [ ] **Step 1: Add a branding smoke test**

Update the Android instrumented assertion and add native compile-time checks:

```cpp
#include "brand.h"
static_assert(Brand::AppName == std::string_view("MagicCam"));
static_assert(Brand::CameraName == std::string_view("MagicCam Camera"));
```

Run Android tests and the new Windows test project; expect failure because `brand.h` and the MagicCam application ID do not exist.

- [ ] **Step 2: Add centralized desktop branding**

Create `windows/src/brand.h`:

```cpp
#pragma once
#include <string_view>
namespace Brand {
inline constexpr std::string_view AppName = "MagicCam";
inline constexpr std::string_view WindowTitle = "MagicCam";
inline constexpr std::string_view CameraName = "MagicCam Camera";
inline constexpr std::string_view LogFile = "magiccam.log";
}
```

Use these constants from application, window, logger, and status text. Set `<TargetName>MagicCam</TargetName>` for x64 configurations without renaming the upstream solution yet.

- [ ] **Step 3: Stage branded softcam source reproducibly**

Create `scripts/stage-softcam.ps1` so it resolves the repository root, verifies the generated target is exactly `<repo>\build\softcam`, removes only that generated target, copies the checked-out submodule without its `.git` file, and replaces `DirectShow Softcam` with `MagicCam Camera` in `DShowSoftcam.cpp`, `softcam.cpp`, and `FrameBuffer.cpp`. Point the main project include/library/post-build paths at `build\softcam\dist` and its staged installer output.

Run:

```powershell
& '.\scripts\stage-softcam.ps1'
git status --short
```

Expected: only planned main-repository files are modified; `windows/3rdparty/softcam` remains clean.

- [ ] **Step 4: Apply Android product strings**

Set `applicationId = "com.magiccam.app"`, `versionName = "0.1.0"`, `rootProject.name = "MagicCam"`, app/connection strings to MagicCam, and copy output name to `MagicCam-Android-v0.1.0.apk`. Keep the Kotlin namespace unchanged to avoid an unrelated package migration.

- [ ] **Step 5: Preserve attribution and verify branding**

Append a MagicCam lineage paragraph to `ATTRIBUTION.md`; retain every existing notice. Run:

```powershell
rg -n "Nexora|VCamdroid|softcam" LICENSE ATTRIBUTION.md README.md
& '.\android\gradlew.bat' -p '.\android' --no-daemon test assembleRelease
& 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe' '.\windows\Nexora.sln' /m /p:Configuration=Release /p:Platform=x64
```

Expected: both builds pass, required attribution remains, and `dist/MagicCam.exe` exists.

- [ ] **Step 6: Commit**

```powershell
git add .gitignore android windows scripts install.bat uninstall.bat package.bat ATTRIBUTION.md
git commit -m "feat: establish MagicCam product branding"
```

---

### Task 3: Build the Android capability and mode catalog

**Files:**
- Create: Android capability files and `ModeCatalogTest.kt` from the file map.
- Modify: `android/app/src/main/java/com/godoy/nexora/video/Resolutions.kt` to delegate to the new catalog during transition.

**Interfaces:**
- Produces: `CameraCapability`, `CameraTarget`, `EncoderCapability`, `StreamMode`, `CapabilityReport`, `ModeCatalog.buildModes(...)`, `ModeCatalog.clampBitrate(...)`, `CameraCatalog.inspect()`, `EncoderCatalog.inspect()`.

- [ ] **Step 1: Write failing pure-JVM mode tests**

Cover: 1080p30 intersection succeeds; missing camera size fails; AE range excluding 60 rejects 60; encoder rate rejecting 4K rejects 4K; manual bitrate clamps; only the five requested FPS values and three dimensions appear.

Example assertion:

```kotlin
assertEquals(
    listOf(StreamMode(1920, 1080, 30, CodecKind.H264, 8_000_000, 16_000_000)),
    ModeCatalog.buildModes(camera, listOf(h264Encoder))
)
```

Run `android\gradlew.bat -p android testDebugUnitTest`; expect unresolved capability symbols.

- [ ] **Step 2: Implement pure domain types and intersection**

Use platform-neutral values (`IntRange`, `Long`, enums, data classes) in `CapabilityModels.kt`. `ModeCatalog` must call `EncoderCapability.supports(width, height, fps)` and must not infer unsupported values by frame duplication.

- [ ] **Step 3: Implement Camera2 and MediaCodec adapters**

`CameraCatalog.inspect()` reads all required characteristics and emits physical IDs even when diagnostic-only. `EncoderCatalog.inspect()` ignores decoders, records `isHardwareAccelerated` on API 29+, and reads `VideoCapabilities.areSizeAndRateSupported` plus bitrate ranges.

- [ ] **Step 4: Run tests and build**

```powershell
& '.\android\gradlew.bat' -p '.\android' --no-daemon testDebugUnitTest assembleDebug
```

Expected: tests pass and the debug APK builds.

- [ ] **Step 5: Commit**

```powershell
git add android/app/src/main/java/com/godoy/nexora/capabilities android/app/src/test/java/com/godoy/nexora/capabilities android/app/src/main/java/com/godoy/nexora/video/Resolutions.kt
git commit -m "feat(android): inspect camera and encoder capabilities"
```

---

### Task 4: Add privacy-safe Android diagnostics

**Files:**
- Create: `DiagnosticsFormatter.kt`, `DiagnosticsActivity.kt`, `activity_diagnostics.xml`, `DiagnosticsFormatterTest.kt`.
- Modify: `AndroidManifest.xml`, `activity_main.xml`, `MainActivity.kt`, strings, `file_paths.xml` only if share URIs require it.

**Interfaces:**
- Consumes: `CapabilityReport` from Task 3.
- Produces: `DiagnosticsFormatter.format(report, buildInfo): String` and a diagnostics activity with copy/save actions.

- [ ] **Step 1: Write failing formatter tests**

Assert the output contains manufacturer, model, Android version, IDs, physical IDs, sensor orientation, sizes, FPS/AE ranges, support level, AF, stabilization, OIS/EIS, manual capabilities, flash, encoder and candidate modes. Assert fixture serial `SECRET-SERIAL`, IP `192.0.2.4`, and account `person@example.com` never appear.

- [ ] **Step 2: Implement deterministic formatting**

Sort cameras by ID and modes by descending pixels then FPS. Prefix non-startable physical IDs with `Diagnostic only`. Mark unmeasurable values `Unavailable`.

- [ ] **Step 3: Add display, copy, and save actions**

Use `ClipboardManager` for copy and `ActivityResultContracts.CreateDocument("text/plain")` for save. Write UTF-8 via the returned content URI; do not request broad storage permission.

- [ ] **Step 4: Run tests and build**

```powershell
& '.\android\gradlew.bat' -p '.\android' --no-daemon testDebugUnitTest assembleDebug
```

Expected: all formatter tests pass and the diagnostics activity is packaged.

- [ ] **Step 5: Commit**

```powershell
git add android/app/src/main android/app/src/test
git commit -m "feat(android): add camera diagnostics export"
```

---

### Task 5: Introduce the bounded MagicCam protocol on both platforms

**Files:**
- Create: Android and Windows protocol files/tests from the file map; `docs/protocol-v1.md`; `windows/MagicCam.Tests.vcxproj`.
- Modify: `windows/Nexora.sln`, `windows/Nexora.vcxproj`.

**Interfaces:**
- Produces on both platforms: header `MCAM`, version `1`, message type, payload length; messages `Capabilities`, `StartRequest`, `ActivationResult`, `StateUpdate`, and `Metrics`.
- Bounds: message 1 MiB, string 1,024 bytes, cameras 64, modes per camera 128, physical IDs 32.

- [ ] **Step 1: Write matching failing golden-vector tests**

Use this header vector for an empty payload:

```text
4D 43 41 4D 00 01 00 01 00 00 00 00
```

Both suites must reject bad magic, version 2, payload length 1,048,577, truncated strings, camera count 65, and mode count 129.

- [ ] **Step 2: Implement the Kotlin codec**

Use `ByteBuffer.order(ByteOrder.BIG_ENDIAN)` and checked reader methods. No allocation occurs until the declared size/count passes its bound.

- [ ] **Step 3: Implement the C++ codec and dependency-free test runner**

Use `std::span<const uint8_t>`, `std::vector<uint8_t>`, `std::string`, `std::optional`, and exceptions only at the parser boundary. The test executable returns nonzero on any failed expectation.

- [ ] **Step 4: Run both suites**

```powershell
& '.\android\gradlew.bat' -p '.\android' --no-daemon testDebugUnitTest
& 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe' '.\windows\MagicCam.Tests.vcxproj' /m /p:Configuration=Release /p:Platform=x64
& '.\windows\x64\Release\MagicCam.Tests.exe'
```

Expected: Android tests pass and native runner prints `All MagicCam tests passed`.

- [ ] **Step 5: Commit**

```powershell
git add android/app/src/main/java/com/godoy/nexora/networking android/app/src/test/java/com/godoy/nexora/networking windows/src/net windows/tests windows/MagicCam.Tests.vcxproj windows/Nexora.sln windows/Nexora.vcxproj docs/protocol-v1.md
git commit -m "feat: add bounded MagicCam control protocol"
```

---

### Task 6: Integrate explicit camera selection and Android stream validation

**Files:**
- Modify: `DeviceDescriptor.kt`, `ConnectionManager.kt`, `StreamOptions.kt`, `Streamer.kt`, `StreamActivity.kt`, `PacketType.kt`.
- Test: extend `MagicProtocolTest.kt` and `ModeCatalogTest.kt`.

**Interfaces:**
- Consumes: `CapabilityReport`, `StartRequest(cameraId, physicalId, mode, bitrate, orientation, mirrorOutput)`.
- Produces: `ActivationResult`, `StateUpdate`, and one-second `Metrics(encodedFps, bitrate, encoderName)`.

- [ ] **Step 1: Add failing unsupported-request tests**

Assert a start request absent from the current `CapabilityReport` returns `UNSUPPORTED_MODE`; assert an unknown camera returns `UNKNOWN_CAMERA`; assert bitrate outside the encoder range returns the clamped applied value.

- [ ] **Step 2: Send the versioned capability descriptor**

Replace the old front/back descriptor send with one framed `Capabilities` message after the control connection opens. Keep the Wi-Fi connection path using the same protocol.

- [ ] **Step 3: Select explicit Camera2 targets**

For logical IDs call `startPreview(cameraId, width, height, fps, rotation)` or `switchCamera(cameraId)`. For a physical ID call the API-28 `openPhysicalCamera(physicalId)` only after the parent logical target is active; catch `CameraOpenException` and return `CAMERA_UNAVAILABLE`.

- [ ] **Step 4: Validate and start H.264**

Check the request against the current catalog, set H.264 unless the exact H.265 mode is advertised, call `prepareVideo`, and start RTSP only when it returns true. Wire RootEncoder's `setFpsListener`; report actual bitrate from `getBitrate()` and codec/encoder identity when Android exposes it.

- [ ] **Step 5: Run tests/build and commit**

```powershell
& '.\android\gradlew.bat' -p '.\android' --no-daemon test assembleRelease
git add android/app/src
git commit -m "feat(android): validate and start explicit camera modes"
```

---

### Task 7: Add selected-device ADB management on Windows

**Files:**
- Create: process and ADB manager files/tests from the file map.
- Modify: `application.h/.cpp`, `server.h/.cpp`; retire direct use of `windows/src/adb.h`.

**Interfaces:**
- Produces: `ProcessResult RunProcess(executable, arguments, timeout)`, `ParseAdbDevices(text)`, `AdbDeviceManager::List()`, `Configure(serial)`, `Remove(serial)`, and `AdbState { Missing, Unauthorized, Offline, Authorized, Error }`.

- [ ] **Step 1: Write failing parser tests**

Fixtures cover empty output, `unauthorized`, `offline`, one authorized Magic V2 line, CRLF, multiple devices, and daemon startup chatter. Assert serials are retained internally but status messages do not include them.

- [ ] **Step 2: Implement no-shell process execution**

Use `CreateProcessW`, quoted argument construction, inherited redirected stdout/stderr pipes, exit-code capture, and a bounded timeout. Do not call `std::system`.

- [ ] **Step 3: Implement selected-serial tunnel commands**

Configure only:

```text
adb.exe -s <serial> reverse tcp:6969 tcp:6969
adb.exe -s <serial> forward tcp:8554 tcp:8554
```

Remove only those two mappings for the same serial. Never call `adb kill-server` during normal shutdown.

- [ ] **Step 4: Poll state without blocking the UI**

Use a worker plus `wxTimer`/`CallAfter`; map output to the eight approved user states. Server construction no longer runs tunnel commands before a device is selected.

- [ ] **Step 5: Run native tests/build and commit**

```powershell
& 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe' '.\windows\MagicCam.Tests.vcxproj' /m /p:Configuration=Release /p:Platform=x64
& '.\windows\x64\Release\MagicCam.Tests.exe'
git add windows/src/platform windows/tests windows/src/application.* windows/src/net/server.* windows/Nexora.vcxproj
git commit -m "feat(windows): manage authorized ADB devices"
```

---

### Task 8: Integrate capability-driven Windows controls and streaming

**Files:**
- Modify: Windows device descriptor, serializer, server/connection, RTSP stream options/manager, application, window, stream config dialog, and device view.
- Test: extend native protocol tests with a complete multi-camera descriptor and exact start request.

**Interfaces:**
- Consumes: framed Android messages from Task 6 and selected ADB device from Task 7.
- Produces: camera/mode/codec/bitrate choices populated solely from `DeviceCapabilities`; explicit framed `StartRequest`.

- [ ] **Step 1: Add failing UI-model tests**

Given Rear Main with 720p30 and 1080p30 plus Rear Telephoto with 1080p30, assert the model exposes exactly those cameras/modes; assert 1080p60 and 4K30 do not appear.

- [ ] **Step 2: Read complete framed messages**

Replace parse-on-partial-buffer behavior with: read 12-byte header, validate it, read the exact bounded payload, then dispatch by type. Preserve the existing malformed-client rejection and segmented-handshake safety.

- [ ] **Step 3: Replace front/back toggling with explicit camera choice**

The stream dialog receives one selected `CameraCapability`; resolution, FPS, codec and bitrate controls derive from its `StreamMode` entries. Start sends one exact request. Hide or disable unsupported torch/stabilization controls with an explanation.

- [ ] **Step 4: Preserve secondary features without extending them**

Retain QR/Wi-Fi and filter entry points. They share the new descriptor/control protocol but receive no discovery, security, filter, or layout additions in this task.

- [ ] **Step 5: Run native tests/full build and commit**

```powershell
& '.\windows\x64\Release\MagicCam.Tests.exe'
& 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe' '.\windows\Nexora.sln' /m /p:Configuration=Release /p:Platform=x64
git add windows/src windows/Nexora.vcxproj
git commit -m "feat(windows): drive streaming from phone capabilities"
```

---

### Task 9: Add decoder selection, measured metrics, and MagicCam Camera registration

**Files:**
- Modify: `receiver.h/.cpp`, FFmpeg helpers, application stats display, frame scaler/distributor, DirectShow source, staged softcam script, install/uninstall scripts.
- Test: native helper tests plus build and DirectShow enumeration smoke test.

**Interfaces:**
- Produces: `DecoderInfo(name, hardwareBackend)`, expanded `Receiver::Stats`, one decoded-frame fan-out, registered DirectShow device `MagicCam Camera`.

- [ ] **Step 1: Add failing decoder-preference and counter tests**

Assert preference order `D3D11VA`, `DXVA2`, `Software`; assert packet, decode, present, malformed, failure, and dropped counters advance independently; assert unavailable latency remains text `Unavailable`.

- [ ] **Step 2: Attempt FFmpeg hardware decoding with truthful fallback**

Enumerate `AV_HWDEVICE_TYPE_D3D11VA`, then `AV_HWDEVICE_TYPE_DXVA2`. Only set the hardware label after `av_hwdevice_ctx_create` and `avcodec_open2` both succeed. Transfer a hardware frame once for CPU sinks; fall back to the software decoder with a warning, not a fatal error.

- [ ] **Step 3: Expand and display receiver metrics**

Measure received bitrate/packets, decoded FPS, presented FPS, malformed packets, decode failures, and drops. Keep latency `Unavailable` because Phase 1 has no cross-device clock measurement.

- [ ] **Step 4: Build staged branded softcam and register it**

```powershell
& '.\scripts\stage-softcam.ps1'
& 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe' '.\build\softcam\softcam.sln' /m /t:softcam /p:Configuration=Release /p:Platform=x64
& 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe' '.\build\softcam\examples\softcam_installer\softcam_installer.sln' /m /p:Configuration=Release /p:Platform=x64
& 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\MSBuild\Current\Bin\MSBuild.exe' '.\windows\Nexora.sln' /m /p:Configuration=Release /p:Platform=x64
```

Run the repository installer as administrator through its normal UAC prompt. Enumerate DirectShow video-input devices and require the exact friendly name `MagicCam Camera` before claiming success.

- [ ] **Step 5: Commit**

```powershell
git add windows scripts install.bat uninstall.bat
git commit -m "feat(windows): add measured decode and MagicCam camera output"
```

---

### Task 10: Package, document, and run the Magic V2 acceptance path

**Files:**
- Modify: `README.md`, `docs/BUILDING.md`, `windows/README.md`, `android/README.md`, `package.bat`, `install_apk.bat`, workflows.
- Create from actual evidence: `docs/validation/magic-v2-phase-1.md`.

**Interfaces:**
- Produces: final release APK, Windows package, setup/install path, build guide, USB/OBS troubleshooting, and evidence-backed hardware report.

- [ ] **Step 1: Build all release artifacts from a clean generated-output state**

Use the verified Task 1 environments, run Android tests/release, native tests, staged softcam builds, Windows release, and packaging once. Expected artifacts:

```text
android/app/build/outputs/apk/release/app-release.apk
dist/MagicCam.exe
dist/softcam.dll
dist/softcam_installer.exe
dist/apk/MagicCam-Android-v0.1.0.apk
MagicCam-v0.1.0.zip
```

- [ ] **Step 2: Author user and build documentation**

Document what MagicCam does, Windows 11 x64/Android requirements, USB debugging and authorization, installation, build commands, selecting MagicCam Camera in OBS, local-only privacy, troubleshooting states, credits, and clean uninstall. State that the initial package uses scripts rather than claiming a setup EXE if no setup EXE was actually built.

- [ ] **Step 3: Authorize and identify the attached phone**

```powershell
& '.\windows\adb\adb.exe' devices -l
```

Require one `device` entry. Query manufacturer/model/Android version, install the release APK with `adb -s <serial> install -r`, open MagicCam, and export diagnostics. Do not write the serial into committed logs.

- [ ] **Step 4: Verify the basic USB webcam path**

Select an advertised Rear Main candidate for H.264 1920x1080 30 fps. Confirm Android activation success, moving Windows preview frames, actual decoder label, measured receive/decode/present FPS and bitrate, zero or recorded drops, and the DirectShow device receiving moving frames.

- [ ] **Step 5: Perform the OBS and reconnect checks manually**

In OBS add Video Capture Device, select **MagicCam Camera**, request 1920x1080 at 30 fps, and observe moving frames. Record the exact run duration and counters. Disconnect USB, confirm Disconnected, reconnect and authorize if prompted, and restart the stream without restarting ADB manually.

- [ ] **Step 6: Record evidence without overclaiming**

`docs/validation/magic-v2-phase-1.md` must list each acceptance item as `PASS`, `FAIL`, or `NEEDS MAGIC V2 HARDWARE TEST`, include exact artifact paths and measured values, and name every blocker. Keep 1080p60 and 4K30 unverified unless separate end-to-end runs actually pass.

- [ ] **Step 7: Final focused review and commit**

```powershell
git diff --check
git status --short
git log --oneline --decorate -12
git add README.md docs windows/README.md android/README.md package.bat install_apk.bat .github
git commit -m "docs: package and validate MagicCam phase 1"
```

Expected: no unrelated working-tree changes, tests/builds pass, and the validation report matches observed evidence.
