# MagicCam Phase 1 Design

Date: 2026-08-30
Status: Approved

## Objective

Build the smallest professional, local-only Android-to-Windows webcam bridge for the HONOR Magic V2. Phase 1 succeeds when an authorized Magic V2 can send a hardware-encoded H.264 1920x1080 30 fps stream over an automatically configured ADB USB tunnel, the Windows application shows moving video, and the registered DirectShow device named **MagicCam Camera** supplies those frames to OBS.

The application remains free, open source, watermark-free, account-free, advertisement-free, telemetry-free, and cloud-free.

## Foundation and licensing

MagicCam is a thin, capability-aware fork of Nexora rather than a replacement pipeline. Preserve the upstream Git history, the MIT `LICENSE`, `ATTRIBUTION.md`, the Nexora and VCamdroid credits, and the softcam submodule's MIT license and notices. Retain third-party dependency notices. MagicCam documentation must describe the upstream lineage and must not present upstream code as original MagicCam work.

Brand-specific values must be centralized so the product can be renamed later. The Android application name is **MagicCam**, the Windows application name is **MagicCam**, and the DirectShow device name is **MagicCam Camera**.

## Scope

Phase 1 includes:

- Android Camera2 capability and encoder inspection.
- Explicit logical and physical camera selection where Camera2 exposes a selectable target.
- Candidate-mode filtering for 1280x720, 1920x1080, and 3840x2160 at 24, 25, 30, 50, and 60 fps.
- H.264 hardware encoding by default and H.265 only when reported usable.
- Encoder-aware automatic and bounded manual bitrate selection.
- Automatic, selected-device ADB tunnelling.
- Native Windows preview and DirectShow virtual-camera output.
- Human-readable connection and streaming states.
- Local diagnostics and logs.
- Focused build, protocol, capability-filtering, USB, preview, virtual-camera, OBS, and reconnect validation.
- Existing Nexora Wi-Fi and filter features left available but otherwise unchanged.

Phase 1 does not add or improve direct recording, audio, Wi-Fi, filters, backgrounds, beauty processing, AI features, presets, advanced camera controls, a Media Foundation virtual camera, an updater, analytics, accounts, or cloud services. It does not claim 1080p60 or 4K30 support merely because a camera characteristic lists those values.

## Architecture

The retained data path is:

`Camera2 -> MediaCodec -> RTSP server -> ADB TCP tunnel -> FFmpeg -> frame distributor -> Windows preview + DirectShow softcam`

The Android client remains Kotlin and uses Nexora's existing RootEncoder and RTSP Server libraries. RootEncoder 2.6.1 supports starting and switching Camera2 preview by explicit camera ID and exposes an encoded-stream FPS listener, so Phase 1 does not replace the capture library. The Windows client remains native C++17 with wxWidgets, FFmpeg, Asio, bundled ADB platform tools, and the existing softcam DirectShow implementation.

H.264 is the compatibility default. The Windows decoder attempts FFmpeg D3D11VA hardware acceleration first, then DXVA2 where available, and finally reports and uses software decoding when neither hardware path initializes. Hardware acceleration is never claimed unless FFmpeg actually opens the selected hardware device and decoder.

## Android components

### CameraCatalog

`CameraCatalog` enumerates `CameraManager.cameraIdList` and reads `CameraCharacteristics` for every ID. Each entry records:

- Camera ID, lens facing, sensor orientation, hardware support level, and flash availability.
- Whether the camera is logical and its reported physical camera IDs.
- MediaCodec-compatible output sizes.
- AE target FPS ranges and minimum output frame duration when available.
- Autofocus, AE, AWB, video stabilization, optical stabilization, manual sensor, and manual post-processing capabilities.

A camera target is represented by a logical camera ID plus an optional physical camera ID. A physical target is offered for streaming only when Camera2 and the retained capture library can open it. Physical IDs that are diagnostic-only remain visible in the diagnostic report but are not shown as startable cameras.

User-facing labels are derived from lens facing and physical-camera metadata. Labels such as Rear Main, Rear Ultra-Wide, Rear Telephoto, and Front are best-effort descriptions and always include the underlying Camera2 ID in diagnostics. No Magic V2 camera ID is hard-coded.

### EncoderCatalog and ModeCatalog

`EncoderCatalog` uses `MediaCodecList` and `MediaCodecInfo.CodecCapabilities` to inspect H.264 and H.265 encoders. It records hardware/software classification where Android exposes it, supported dimensions, size/rate support, alignment, and bitrate range.

`ModeCatalog` considers only the requested Phase 1 dimensions and frame rates. A candidate mode is included when:

1. The selected camera exposes the requested MediaCodec output size.
2. The camera's frame-duration and AE range data do not rule out the requested FPS.
3. A matching encoder reports the size and rate as supported.
4. The requested bitrate can be clamped inside the encoder's advertised bitrate range.

These checks produce candidates, not hardware-test claims. Android performs a final `prepareVideo` and camera-open check for every start request. A failed combination is rejected with a structured error and is not silently substituted with another size or frame rate.

Automatic bitrate begins with 8-16 Mbps for 1080p30, 12-24 Mbps for 1080p60, and 25-50 Mbps for 4K30, then clamps the chosen value to the selected encoder's range. Manual bitrate input is also clamped and the applied value is shown to the user.

### DiagnosticsExporter

The diagnostic screen displays the device manufacturer, model, Android version, complete camera catalog, encoder catalog, candidate mode matrix, and capability flags. **Copy diagnostics** places a plain-text representation on the clipboard. **Save diagnostics** writes a UTF-8 text file through Android's document picker. Neither output includes device serial numbers, network addresses, user files, account data, or analytics identifiers.

### StreamController

`StreamController` owns the retained `RtspServerCamera2` instance. It selects the explicit camera target, applies the validated size, FPS, codec, orientation, and bitrate, calls `prepareVideo`, and starts the local RTSP server only after preparation succeeds. H.264 is selected by default.

RootEncoder's FPS listener supplies Android encoded FPS. Current bitrate and encoder identity are reported when the library or platform exposes them. Metrics that cannot be measured defensibly display **Unavailable** rather than an estimate presented as fact.

## Protocol

MagicCam introduces a bounded protocol envelope while retaining the existing control connection and RTSP media transport.

Every MagicCam control message begins with:

- Four-byte ASCII magic `MCAM`.
- Unsigned 16-bit protocol version.
- Unsigned 16-bit message type.
- Unsigned 32-bit big-endian payload length.

The initial protocol version is 1. Payloads remain compact, big-endian binary values to avoid adding a new Windows serialization dependency. String fields are UTF-8, length-prefixed, and individually capped at 1,024 bytes. A complete message is capped at 1 MiB. Counts, dimensions, frame rates, bitrates, enum values, and nested lengths are validated before allocation or use.

The capability descriptor contains device display information, camera entries, optional physical-camera relationships, codec entries, candidate modes, and supported controls. The start request identifies an explicit camera target and one exact advertised mode. Android rejects any start request that is absent from its current catalog.

Structured responses cover activation success, activation failure, current state, and periodic metrics. Both applications reject incompatible versions, incomplete messages, invalid counts, and oversized data with a readable error while logging technical detail locally.

## Windows components

### AdbDeviceManager

`AdbDeviceManager` runs the bundled ADB executable without asking users to type commands. It parses `adb devices -l`, distinguishes missing, unauthorized, offline, and authorized devices, and shows only authorized devices as connectable. All tunnel commands use `-s <selected-serial>` so multiple attached phones cannot be confused.

For the selected device it configures the existing control reverse tunnel on TCP 6969 and the RTSP forward tunnel on TCP 8554. It verifies command exit status and captured output. On disconnect it stops the stream, removes only that device's MagicCam tunnels, retains the UI, and polls for reconnection. Once the same authorized device returns, the user can restart without manual ADB commands.

### DeviceModel and control client

`DeviceModel` parses the versioned capability descriptor into cameras, modes, codecs, and control availability. The UI is populated only from that model. Requests always identify an advertised exact camera/mode combination. Existing Nexora Wi-Fi and filter messages remain available through their current paths but receive no Phase 1 enhancement.

### Receiver, decoder, and frame distribution

FFmpeg receives RTSP over TCP for USB mode with bounded low-latency settings. The decoder reports its actual implementation name and whether hardware acceleration initialized. Decoded frames are distributed to the native preview and the DirectShow sink. Conversions are shared where the two sinks require the same format; no duplicate conversion is added deliberately.

Receiver metrics include received bitrate, received packets, decoded FPS, presented FPS, malformed packets, decode failures, and dropped frames. Approximate latency is displayed only if a timestamp from the same clock domain or a measured clock offset makes the value defensible. Otherwise latency reads **Unavailable**.

### Virtual camera

Phase 1 retains the proven softcam DirectShow implementation. Its registration metadata and installer-facing display name become **MagicCam Camera**. Registration failure is detected and reported in plain language. Media Foundation `MFCreateVirtualCamera` work is deferred until the DirectShow milestone passes.

## User interface

The native Windows window uses the existing lightweight wxWidgets application and a restrained dark utility layout. It contains:

- Authorized phone selector and connection state.
- Live preview.
- Camera, resolution, FPS, codec, and bitrate controls.
- Orientation plus independent preview and output mirroring.
- Start/Stop control.
- Output device name and compact metrics.

Connection states are: Phone not detected, ADB authorization required, Device offline, Connecting, Camera active, Streaming, Disconnected, and USB error. Controls that the current camera does not support are absent or disabled with an explanation; they never appear to work while doing nothing.

The Android application retains its preview, Wi-Fi, and filter paths, adds the diagnostics entry point, and keeps the device awake during an active stream. Advanced controls and visual polish are deferred.

## Error handling and logging

Expected failures have explicit user messages: missing phone, unauthorized ADB, offline ADB device, tunnel command failure, camera busy or unavailable, physical camera not openable, unsupported mode, encoder preparation failure, decoder initialization failure, corrupt media, DirectShow registration failure, phone application closure, and USB removal.

Each application writes a local normal log and an opt-in debug log. Exported logs omit ADB serials, IP addresses where possible, account information, and user content. There is no remote logging, telemetry, crash upload, or analytics endpoint.

## Validation

Validation is incremental:

1. Record the unchanged upstream Android and Windows build result. Missing prerequisites are reported rather than disguised as source failures.
2. Add focused tests for protocol bounds, malformed messages, capability intersection, bitrate clamping, and unsupported-mode rejection.
3. Build the MagicCam Android APK and Windows x64 executable.
4. Confirm the Magic V2 is visible as an authorized ADB device.
5. Install the APK, export diagnostics, and inspect the actual camera and encoder catalog.
6. Select the reported rear-main target and a reported H.264 1920x1080 30 fps candidate.
7. Confirm final Android preparation succeeds and moving frames reach the Windows preview.
8. Register **MagicCam Camera** and confirm Windows enumerates it.
9. In OBS, add a Video Capture Device, select **MagicCam Camera**, request 1920x1080 at 30 fps, and confirm moving frames.
10. Disconnect and reconnect USB, then confirm device-state recovery and stream restart.

A manual stability run records duration, decoder, measured FPS, bitrate, dropped frames, and any errors. The report states the actual duration rather than defining an unperformed run as successful.

1080p60 and 4K30 remain **NEEDS MAGIC V2 HARDWARE TEST** until the diagnostics report support and an end-to-end stream succeeds. No latency target is claimed without a measurement.

## Phase 1 stopping condition

Stop feature development when all locally achievable items below pass or are reported with a concrete external blocker:

- Android and Windows sources build.
- The APK and Windows executable/package paths are known.
- An authorized Magic V2 connects through automatic ADB tunnels.
- A reported rear-main 1920x1080 30 fps H.264 mode starts without substitution.
- The Windows preview receives moving frames.
- **MagicCam Camera** is registered and selectable in OBS.
- No watermark, timeout, subscription, login, cloud call, advertisement, analytics, or telemetry exists.
- USB removal and reconnection are handled without an application crash.

The handoff reports what works, what does not work, every remaining blocker, all items requiring physical hardware testing, artifact paths, measured metrics, and the precise validation performed.
