# MagicCam

MagicCam turns an Android phone into a local Windows webcam. It is free, open source, watermark-free, account-free, and USB-first. The current hardware target is the HONOR Magic V2 on Windows 11 x64.

MagicCam is based on the MIT-licensed [Nexora](https://github.com/akashlenvo/Nexora) and VCamdroid projects. Their history and third-party notices remain credited in [ATTRIBUTION.md](ATTRIBUTION.md).

## What works

- Camera2 and hardware H.264 encoding on Android
- Automatic, device-scoped ADB tunnels over USB
- Automatic phone-app launch and stream recovery after an app stop or reconnect
- Native Windows preview and a DirectShow device named **MagicCam Camera**
- Persisted per-phone resolution, FPS, bitrate, codec, focus, stabilization, filter, and camera preferences
- 1080p30 target mode, measured receiver bitrate, actual encoded/decoded FPS, dimensions, and decoder errors
- Zoom, torch, camera swap, orientation, mirroring, snapshots, colour corrections, and OpenGL filters
- Local Wi-Fi QR pairing with a one-use 128-bit token; public IP targets and unauthenticated connections are rejected
- Phone battery, charging, and battery-temperature diagnostics
- Optional dim-screen mode while streaming, with the camera session kept awake

MagicCam contains no cloud relay, analytics, advertisements, login, subscription, watermark, or forced timeout.

## Install

### Windows

1. Run `MagicCam-Windows-Setup.exe` and approve its Windows administrator prompt.
2. Keep **Create a desktop shortcut** unchecked unless you want one.
3. The setup program installs the bundled runtime and ADB files, registers **MagicCam Camera**, and creates a Start Menu shortcut.
4. Uninstall from Windows Installed Apps; the virtual camera is unregistered automatically.

### Android

Install `MagicCam-Android-v0.2.0.apk`. For USB mode, enable Developer options and USB debugging, connect the phone, and approve this PC once.

## Connect over USB (recommended)

1. Connect the phone with a data-capable USB-C cable.
2. Open MagicCam on Windows. It configures only this phone's ADB reverse/forward rules.
3. MagicCam launches the Android app and restores the preferred stream automatically.
4. Select **MagicCam Camera** in OBS, a browser, Teams, Discord, Zoom, or another DirectShow camera consumer.

If Android shows `unauthorized`, unlock the phone and approve the USB debugging prompt. If it shows `offline`, reconnect the cable and wait for Android to finish reconnecting.

## Connect over local Wi-Fi

USB remains the recommended mode. To pair on Wi-Fi, put both devices on the same private network, select **QR code** in the Windows app, tap **Scan Wi-Fi QR** on Android, and aim the phone at the code. Each QR code is accepted once. Legacy `IP:port` codes, public IP targets, and clients without the token are rejected. There is no cloud relay or Internet discovery.

## OBS validation

1. Open OBS and add **Video Capture Device**.
2. Select **MagicCam Camera**.
3. Choose 1920×1080 and 30 FPS where available.
4. Confirm motion in both MagicCam and OBS, then watch the MagicCam stats line for actual FPS, bitrate, and decoder errors.

The target and measured rate are different facts: low light, Camera2 auto-exposure, or phone thermal state can reduce actual FPS. MagicCam reports the measured result rather than duplicating frames or claiming the configured target.

## Privacy and logs

All video stays between the phone and PC over USB or the explicitly paired local-network connection. Logs contain device/stream diagnostics, not analytics or account data. Android logs can be viewed and exported from the app; Windows writes `%LOCALAPPDATA%\MagicCam\magiccam.log`.

## Build

See [docs/BUILDING.md](docs/BUILDING.md). Release artifacts are:

- `android/app/build/outputs/apk/release/app-release.apk`
- `windows/x64/Release/MagicCam.exe`
- `dist/apk/MagicCam-Android-v0.2.0.apk`
- `dist/installer/MagicCam-Windows-Setup.exe`

## Current limits

- Windows uses the proven DirectShow backend; a Media Foundation backend is future work.
- Phone audio and direct recording are not included.
- 1080p60 and 4K30 require separate end-to-end Magic V2 validation before they can be claimed.
- Elevated camera unregister remains a manual acceptance check because running it removes the active system camera.

## License

MagicCam and its upstream foundations are distributed under the MIT License. See [LICENSE](LICENSE) and [ATTRIBUTION.md](ATTRIBUTION.md).
