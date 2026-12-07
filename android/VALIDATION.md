[简体中文](VALIDATION.zh_CN.md)


## Android 1.1.0 follow-up

Build/signature: PASS (APK v2/v3). Upgraded and launched on Android model 25113PN0EC.
NFC: reader page read a writable 142-byte tag; original message 61 bytes, proposed message 121 bytes preserving original records. Writer prioritizes Passport URI/application record; other records remain. Physical write/readback and tap dispatch remain PENDING. Existing tag currently opens TRAE.
BLE game mapping: NOT RUN. Supplied game repository xuanyide01/shinuyakata-rw5 targets REDMI Watch 5 Vela/RPK, not ESP32-C3. Awaiting correct card source. COM9 identified as ESP32 USB; no firmware written.
The original 1.0.0 record below is historical; its no-device statement does not describe this follow-up.

# Validation record

Recorded 2026-12-07T14:59:59+08:00. App and SDK 1.0.0. Windows x64. Android SDK 35 / Build Tools 35.0.0 / JDK 17.0.17. Firmware baseline ESP32-C3, ESP-IDF 5.5.3 (tag object b31fcc7a314a44ad992b58f589f7d1d8a4fadff6, commit 2c211b236707889e8400c4dc5644dd5c4ee071e0), upstream board baseline 1c9e8b12c9c11a48419ea6c322c8a5d386d8ff22.

```text
Build: Android PASS; firmware PASS
Host tests: PASS
Device tests: NOT RUN
Unverified: Android rendering/multitouch, NFC tag dispatch, real public GitHub download, adapted legacy app control, two-app fixed NFC flow, BLE latency/range, disconnect/reconnect on a physical card, memory/stack margins.
```

Android build executed using tools/build_apk.py (aapt2 compile/link, javac 17, D8, zipalign, apksigner). APK v2 and v3 signatures verified. Package cn.passport.control, minSdk 26, targetSdk 35, version 1.0.0. APK SHA-256: `0f8a8b9d7d1a4edfb7664c9e6d43708d9bd7c27751b9d4b833ec4d50b26cbb4e`.

Firmware archive: `dist/firmware/3ddc2e2ad76429464840014474a8a8fc762362fb48555263d9097d8405d84119/manifest.json`

Host checks executed:

- C state tests with MSVC 19.44 / CMake / CTest: modifiers and partial release, physical/remote ownership in both release orders, simultaneous stick/button input, remote timeout, single/long/double semantics, no synthetic click on cancellation, preservation of pending physical click, reconnect from idle, malformed packet/value/action/session rejection, sequence wrap; 20,000 deterministic randomized transitions checking invariants.
- Java LayoutTest against org.json:json:20240303: 23 checks of four built-ins, exact keyboard count, duplicate IDs, out-of-bounds coordinates, oversized files, invalid UTF-8, unsupported format/type/axis neutral, GitHub URL restrictions, known SHA-256 and app identity mismatch.
- Python test_layouts.py: 4 tests covering all six bundled files, metadata/action consistency, exact 60-key inventory, gamepad positional mapping, descriptor/hash/header generation and rejection of blob URLs. Publication tooling tested with local fixtures only; OWNER/REPO URLs are placeholders and were not claimed as live.

Read-only device discovery found no ESP32 USB serial target and no attached adb Android device. Existing Bluetooth serial ports are not card detection. No port opened for flashing, no firmware written, no NFC record written, no GitHub publication.

## Device acceptance still required

| Scenario | Observable pass condition | Result |
| --- | --- | --- |
| Four built-ins | Select all; Shift+A partial release; independent stick/button/trigger release | NOT RUN |
| Legacy three-button app | Adapt and flash; physical and remote keys work; old unadapted firmware reports unsupported | NOT RUN |
| Gestures | Card alone recognizes single, 600ms long and optional 250ms double, with overlapping sources | NOT RUN |
| NFC | Read/preserve tag records and capacity, write fixed URI with owner approval, touch phone, select correct card | NOT RUN |
| GitHub | Publish real files without login, compare digest, download; reject wrong digest/schema/app | NOT RUN |
| App A then B | Same fixed entry reads each firmware's registered descriptor; pinned old link blocks mismatch | NOT RUN |
| Cache | Same revision no download; failed upgrade preserves cache; offline open; delete and restart remains deleted | NOT RUN |
| Failure | Hold input then disconnect/background; card releases remote state within watchdog target; reconnect idle | NOT RUN |
| Card UI | New observatory screen, battery unavailable handling, event display, memory/stack margins | NOT RUN |

For each row record phone model/Android build, board/firmware hash, layout revision/SHA, exact steps and observed result. Build/host success does not establish hardware acceptance. Request explicit approval of the exact validated firmware and data impact before flashing; merged firmware may reset stored data. No original firmware backup is required by this workflow.
