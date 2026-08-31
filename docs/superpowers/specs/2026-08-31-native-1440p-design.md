# Native 1440p Design

## Goal

Add a selectable 2560 x 1440 at 30 FPS mode to MagicCam while retaining 1920 x 1080 as the default. The mode must use a native phone camera and encoder output; MagicCam must not label an upscaled 1080p stream as 1440p.

## Resolution discovery

Android will include 2560 x 1440 in its requested mode catalogue. It will advertise the mode to Windows only when both the selected camera and the streaming encoder can initialize that exact size. Phones that cannot provide it will continue to advertise their existing modes without an error.

Windows will display only resolutions advertised by the selected phone camera. The Windows virtual-camera resolution menu will gain a 2560 x 1440 option. Existing saved 1080p settings remain unchanged, and 1080p remains the first-run default.

## Streaming behavior

Selecting 1440p restarts the phone stream at exactly 2560 x 1440 and 30 FPS. The initial static bitrate is 8 Mbps. Adaptive bitrate remains available through the existing controls.

If exact 1440p initialization fails after selection, Android reports a clear error and returns to the last working 1080p mode. It must not silently fall back while continuing to display 1440p in Windows.

The behavior applies to both USB and paired local Wi-Fi. Wi-Fi keeps the existing one-use token and private-network restrictions.

## Compatibility

The virtual camera will expose 2560 x 1440 to consumers that support it. Applications that request another format continue to use the existing scaler. Existing 720p, 1080p, and 4K choices remain available when supported.

## Verification

- Unit-test the Android mode catalogue and exact-resolution selection.
- Unit-test the Windows virtual-camera resolution mapping.
- Build Android release and Windows release with zero errors.
- On the connected phone, verify the advertised camera capabilities include 2560 x 1440 before claiming native support.
- Run a sustained USB stream at 2560 x 1440 and confirm decoded dimensions, measured FPS, bitrate, and zero decode errors.
- Run a sustained paired Wi-Fi stream with the same checks.
- Confirm OBS can select the 2560 x 1440 virtual-camera format.
- Rebuild the APK and Windows installer and verify installed artifact hashes.

## Non-goals

- Making 1440p the default.
- Upscaling a lower-resolution phone stream and presenting it as native 1440p.
- Increasing the frame rate beyond 30 FPS.
- Reworking filters, pairing security, or unrelated UI.
