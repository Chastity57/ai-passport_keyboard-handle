[简体中文](phone-input.zh_CN.md)

# Shinuyakata phone input

This local 0.1.4-phone build adapts Shinku-Chen/ai-passport feature/port-shinuyakata, commit e4aac27c3b0f79a41b2b64efe9f2121c98fe19ca. Story text, choices, artwork files and NVS data formats are retained. Use Passport Control 1.1.0 on Android 8 or later.

Phone keyboard/gamepad mapping: supported for the built-in three-button layout only. Application ID: cn.shinku.shinuyakata. No layout download or SHA is needed for this built-in layout. UP/DOWN/OK are actions 1/2/3. Short presses advance text or select/confirm according to the existing page. Hold UP to skip, release to stop; hold DOWN to toggle auto reading; hold OK to open the reading menu or return. Both sources share the SDK's 600 ms long-press recognizer, with immediate single clicks and no double-click delay. Physical buttons remain usable. Remote disconnect or 1200 ms without a heartbeat cancels remote holds without inventing a click; a physical hold still owns the key.

## NFC and connection

Use the Android app's NFC setup page to inspect the writable tag and its capacity. Confirm and tap again to write passport://connect plus this app's Android Application Record before retained records. This tag read as 142 bytes capacity, 61 bytes original message, and 121 bytes proposed message. Other records remain, but Passport Control becomes the primary tap destination. The owner reported write completion; end-to-end tap dispatch and BLE acceptance must be recorded separately.

Return from setup, remove the phone, then tap again. Unlock the phone, allow Bluetooth permissions, and select/confirm the intended Passport device. The handshake must show Shinuyakata / Three Keys and 0.1.4-phone before the controls enable. NFC launches the connection flow; it cannot wake a deeply sleeping card, enable Bluetooth without system permission, or rewrite firmware. Wake a sleeping card using its physical button first.

## Memory and build

To allow BLE on ESP32-C3 without PSRAM, LVGL uses the system allocator and the scene cache is 192x144 RGB565 (55,296 bytes), expanded to the same 320x240 display. Gallery thumbnails retain their native size. Scenes are softer than the original 256x192 cache. The original image files are unchanged. Size optimization and silent-but-active assertions reduce Flash usage; SMP pairing is disabled because this protocol uses unencrypted application handshakes. Use this controller only within the protocol's documented trust model.

Run tools/validate.sh and tools/test_phone_game.py. Tests execute the real protocol and game state machines with a fake display/NVS; they do not validate actual RF, rendering or device memory. Never flash the earlier Input Observatory example as this game adaptation.

## Flash and stored data

The partition table remains NVS 0x9000/0x6000, PHY 0xF000/0x1000, factory 0x10000/0x7F0000. Prefer a verified application-only write at 0x10000 after confirming the physical card has the same layout, preserving the NVS range. Do not write the merged image over stored games by default, and do not erase the chip. A matching partition table is required for this preservation plan. Obtain approval for the exact build and range before writing; validate startup and on-device saves afterward.

Build and device results are recorded separately in the delivery evidence. No GitHub publication is implied.
