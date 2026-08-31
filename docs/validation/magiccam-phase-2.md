# MagicCam Phase 2 validation

Date: 2026-08-31  
Host: Windows 11 x64  
Phone: HONOR VER-N49, serial ending `1555`

| Check | Result | Evidence |
|---|---|---|
| Android release build and unit tests | PASS | `testReleaseUnitTest assembleRelease`, 57 Gradle tasks successful |
| Windows Release x64 build | PASS | `Nexora.sln`, 0 errors; final diagnostics build had 0 warnings |
| Native focused tests | PASS | `MagicCam.Tests.exe`: `All MagicCam tests passed` |
| Persist preferred phone settings | PASS | `Documents/MagicCam/settings.cfg`: VER-N49, 1920×1080, 30 FPS, 4000 kbps |
| Initial bitrate protocol | PASS | Android reports `configuredBitrate=4096000`; independent 8-second RTSP packet sample measured 4.15 Mbps |
| USB app-stop recovery | PASS | Android PID changed `32171` to `408`; Windows logged disconnect, cleanup, reconnect, and decoding restart while remaining responsive |
| Recovered stream format | PASS | ffprobe: H.264, 1920×1080; Android reported 30–31 encoded FPS during the recovery run |
| Secure Wi-Fi rejection | PASS | Connection from host LAN address `192.168.1.191` with an invalid token was rejected and logged |
| Positive Wi-Fi QR scan | PASS | Physical scan from phone `192.168.1.175` used the one-time token; ADB showed no USB device; Windows established LAN control and RTSP sessions and decoded 1920×1080 at 24 FPS / 4.3 Mbps with zero decode errors |
| QR scanner recovery | PASS | Android exposes an enabled `Scan Wi-Fi QR` action; Windows QR rendering now includes the required four-module white quiet zone and nearest-neighbor scaling |
| Live correction filter | PASS | Brightness moved 50% to 60%; preview changed immediately; stream remained 1920×1080 with 0 decoder errors; reset to 50% afterward |
| Phone health diagnostics | PASS | Live log reported battery 94%, charging true, and battery temperature 37–40 C |
| Honest performance reporting | PASS | Later warm-device run reported actual 24–25 FPS at 1920×1080 rather than claiming configured 30 FPS |
| Windows setup compilation | PASS | Inno Setup 6.7.3 produced `dist/installer/MagicCam-Windows-Setup.exe` |
| Elevated setup installation | PASS | v0.2.0 registered under Windows Installed Apps; Program Files payload and Start Menu shortcuts verified; critical installed files matched release SHA-256 hashes |
| Isolated setup/uninstall cycle | PASS | Current-user smoke mode installed the complete payload, exited 0, uninstalled with exit 0, and removed the install directory; camera registration was intentionally skipped to preserve the active system camera |
| Elevated camera unregister | MANUAL CHECK | The isolated cycle does not alter the active system camera; elevated unregister remains intentionally untested so the working installation is not removed |
| Windows log location | PASS | Rebuilt app created and updated `%LOCALAPPDATA%\MagicCam\magiccam.log` when launched from the release payload |
| OBS selection and frames | PASS | `MagicCam Camera` was selected in OBS during Phase 1 and live frames were shown |
| Windows Camera | BLOCKED BY PERMISSION PROMPT | App launched, then requested precise-location permission; automation did not alter Windows privacy settings |
| Edge browser | NOT YET VERIFIED | Edge is installed, but browser camera permission and source selection still need a focused test |
| Teams/Discord/Zoom | NOT AVAILABLE FOR TEST | No targetable installed desktop windows were available on this host |
| 1080p60 | NEEDS MAGIC V2 HARDWARE TEST | Do not claim until a complete capture/encode/receive/virtual-camera run passes |
| 4K30 | NEEDS MAGIC V2 HARDWARE TEST | Do not claim until a complete capture/encode/receive/virtual-camera run passes |

No watermark, timeout, account, advertisement, analytics, telemetry, subscription, or cloud relay exists in the tested path.
