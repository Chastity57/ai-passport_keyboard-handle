[简体中文](publishing.zh_CN.md)

# Layout publication and NFC

Custom layouts are UTF-8 JSON data only: formatVersion=1, appId, layoutId, positive revision, name, type (keyboard/gamepad/three), controls. Controls require unique stable id and numeric action, label, normalized x/y/w/h wholly inside [0,1], and type button/stick/trigger. No executable scripts, images, expressions or downloaded code. Bounds: 64 KiB per file, 1–96 controls, action 1–127. Duplicate control/action IDs are rejected. Axes declare min/max, neutral=0, deadzone in [0,1); stick range -32767..32767, trigger 0..32767. Examples include compatibleFirmware=["1.0.0"] as publication information; current phone verifies protocol, app identity, revision, digest and actions, not semantic firmware version ranges. Ensure the documented firmware version handles the declared actions.

## Keyboard and gamepad walkthroughs

1. Use `examples/layouts/example.keyboard60.json` or `example.gamepad.json`. They use appId org.passport.input-demo and registered actions in examples/actions.json. Change appId for your application in BOTH layout and metadata. Map key.Space (66) or face.south (104) to jump in your game if desired, retaining independent source ownership. The sample Input Observatory reports raw input events.
2. Upload the unchanged file into your publicly readable GitHub repository at a fixed commit, or attach it to a versioned GitHub Release. No login may be required. A repository homepage or `/blob/` page is invalid. Hosting and publication require the owner's account; these sample files have NOT been uploaded by this delivery.
3. Run the following separately for keyboard and gamepad, replacing OWNER/REPO/COMMIT and file path with the real public direct URL:

```text
python tools/release_layout.py examples/layouts/example.keyboard60.json --url https://raw.githubusercontent.com/OWNER/REPO/COMMIT/keyboard.json --output release/keyboard --metadata examples/metadata.json --header examples/metadata.h
python tools/release_layout.py examples/layouts/example.gamepad.json --url https://raw.githubusercontent.com/OWNER/REPO/COMMIT/gamepad.json --output release/gamepad --metadata examples/metadata.json --header examples/metadata.h
```

Each invocation generates descriptor.json (exact SHA-256 and revision) and nfc-link.txt; optional metadata/header updates register the preferred layout. Only one preferred descriptor is advertised at a time: running the gamepad command last makes it preferred, while the keyboard remains importable by its descriptor. No script uploads to GitHub or writes NFC. Commands with placeholder URLs are templates, not verified live resources. For app B, change the appId/action declarations, layout and compiled metadata together, then rebuild/reconnect. With a fixed NFC entry, the phone reads the new B descriptor; an old pinned A link produces an identity mismatch instead of silently controlling B.
4. Rebuild the firmware after header update, then disclose support in the product README/release notes using the template below. Install the APK, scan/confirm the card, paste descriptor JSON or the full pinned link into Import. The App downloads over HTTPS, validates SHA-256 and identity, and atomically caches it. Same revision+hash reuses cache. A changed hash at the same revision is refused; bump revision. Download failure retains old cache; select old cached layout for offline use. Delete persists across restarts. Deleting the current layout releases inputs first.
5. On real hardware verify phone download, NFC opening, matching appId, actual input action, combined input, partial release, disconnect/timeout reset and idle reconnect. Repeat with app B using the same fixed NFC entry. Record exact firmware/App revisions, Android model/version and outcomes in validation.md. These steps remain pending in this delivery.

## NFC tag ownership and capacity

Use `passport://connect` as the short NDEF URI on NTAG213. The passive tag cannot be rewritten by card firmware. Before writing with a phone NFC utility or external writer, read/export all original records, inspect writable/locked state and exact encoded capacity, preserve records used for other purposes, calculate the total NDEF encoded bytes (including record headers), and abort if it cannot fit. NTAG213 has 144 bytes user memory and less available after TLV/record overhead; do not assume long SHA-256/download links fit. Do not format/erase a tag as a shortcut. Verify by reading back and touching the phone.

The App handles both custom-scheme VIEW and NDEF_DISCOVERED intents. It does not include a tag writer, website, app-store landing page or verified HTTPS App Links domain. Devices without the App may require manual installation first. OS prompts, permissions, NFC settings, location services on older Android and card selection remain subject to the phone OS. Bluetooth uses explicit address confirmation; an NFC URL is not authentication. Fixed entry picks the descriptor after BLE discovery; a pinned link must be updated manually when moving to another application. No official server is used.

## Required product disclosure

```text
Phone keyboard/gamepad mapping: Supported / Not supported
Layouts: Three-button / US keyboard / PlayStation / Xbox / Custom
Phone App and version: <name, installation URL, version>
Adapted firmware and appId: <version, appId>
Layout version: <layoutId, revision, compatible firmware>
Layout download: <public GitHub HTTPS file URL; built-ins need no download>
Layout SHA-256: <digest; N/A for built-ins only>
Usage: <install, NFC/manual connect, import, supported applications>
```

List only verified support. If only three-button works, say so; if firmware is unadapted, disclose not supported. Publishing these materials to external services is a separate owner action.
