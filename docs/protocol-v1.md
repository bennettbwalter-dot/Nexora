# MagicCam control protocol v1

Every message begins with a 12-byte big-endian header: ASCII `MCAM`, unsigned version `1`, unsigned message type, and unsigned payload length. Message types are Capabilities (1), StartRequest (2), ActivationResult (3), StateUpdate (4), and Metrics (5).

Implementations reject payloads over 1 MiB, strings over 1,024 UTF-8 bytes, more than 64 cameras, more than 128 modes per camera, and more than 32 physical IDs. Declared lengths and counts are validated before allocation. Unknown versions and types are rejected.
