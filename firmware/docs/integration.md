[简体中文](integration.zh_CN.md)

# Integrating a card application

Baseline: ESP-IDF 5.5.3, ESP32-C3, 8 MiB Flash, no PSRAM; upstream FoloToy/ai-passport 1c9e8b12c9c11a48419ea6c322c8a5d386d8ff22. BSP pin definitions remain authoritative. The SDK changes no wiring, ADC unit, shared I2C bus, partition policy, or upstream UI.

1. Copy `components/passport_input` into an application derived from that baseline. Enable BT/NimBLE Peripheral, Broadcaster, one connection; Central/Observer are not needed. See `examples/observatory/sdkconfig.defaults`. Do not start `demo_ble` or another NimBLE stack simultaneously.
2. Define immutable metadata JSON and the matching `kinds[128]` action table (0 unsupported, 1 button, 2 stick, 3 trigger). See `examples/metadata.json`, `metadata.h` and `actions.json`. Expose only actions the target application actually handles. Phone disables unsupported or type-mismatched controls.
3. Call `passport_ble_start(metadata,kinds,double_click,handler,context)` once after necessary app initialization. It creates one bounded queue, an input worker and NimBLE host. NVS errors are reported, never repaired by erasing user data. A failed stack startup must be handled; do not advertise support after failure. The service is app-lifetime and has no dynamic-stop API; use the worker callback to route into a stable app event queue, never into a page that can be destroyed.
4. Replace the physical button callback with raw PRESS/RELEASE forwarding to `passport_ble_physical(action,pressed)`. Ignore BSP CLICK/LONG/DOUBLE because the shared core now generates gestures for both sources. Do not keep an independent old recognizer on the remote path. The minimal full bridge to the existing `app_handle_key` entry point is `examples/three_button.c`; existing actions are UP=1, DOWN=2, OK=3. Preserve application semantics when adopting the documented 600ms long / 250ms double timing. Disable double recognition if not used.
5. Handle both PRESS and RELEASE; use MOVE for axes and trigger neutral. `examples/observatory` routes all 81 supported actions to a bounded UI queue and log. The worker callback may enqueue; LVGL access from other tasks requires `bsp_lvgl_lock()`. A page must unregister/disable its dispatch target and drain its owned events before destroying UI. The BLE service itself remains active across page changes.
6. Create custom layout JSON and publish it following publishing.md. Regenerate `metadata.h` after registering the descriptor; do not edit only metadata.json and expect compiled firmware to change. Changing action declaration requires reconnect/new handshake. Old unadapted firmware has no service and cannot be controlled by installing the phone App.

## Reference application

Open `examples/observatory`, activate IDF 5.5.3, run `idf.py set-target esp32c3`, then `idf.py build`. It uses the included upstream BSP with original license and locked dependencies. It has a new dark telemetry screen, top-right battery (unavailable shown as --), last action/event/axis values, and event count. No upstream demo menu or visual shell is used. All UI is lifetime-owned; there is no page deletion path. UI events are drained from the app queue while holding the LVGL lock. Battery I2C reads occur outside the LVGL lock. Startup failure uses ESP error handling, not fake connected status.

For a project maintained inside upstream, also run its full `tools/validate.sh` gate, merged image verifier and archive tool. This standalone SDK has `tests/` and the reference IDF build rather than copying the upstream release pipeline; its source-only delivery must not be represented as a verified flash image. A final hardware release should retain matching merged image, ELF, MAP, flash arguments, partition checks and SHA-256 in one content-addressed bundle. `idf.py merge-bin -o Passport-Input-Observatory-full.bin` produces the development merged image; validate before flashing at 0x0. Never write the app-only bin there.

## Built-in action map and keyboard inventory

`examples/actions.json` is the exact stable numeric map. Keyboard IDs 10–69 follow the following rows left to right, then top to bottom. This is exactly 60 controls; it does not use a percentage as a key count:

```text
Esc 1 2 3 4 5 6 7 8 9 0 - = Backspace
Tab Q W E R T Y U I O P [ ] Backslash
Caps A S D F G H J K L ; Quote Enter
LShift Z X C V B N M , . / RShift
LCtrl LMeta LAlt Space RAlt Fn Menu
```

It is the agreed 61-key base minus right Ctrl, with Fn and Menu retained. There are no dedicated arrow keys. Fn is an ordinary application-declared action, not an implicit phone remapping layer. Keys send physical action IDs (no automatic OS text injection or HID emulation); the application decides case/repeat/modifier semantics. A held Shift remains active when a letter is released. Continuous repeat belongs in the application using held state.

Gamepad IDs 100–113 are dpad up/down/left/right; face south/east/west/north; left/right shoulder; select/start; left/right stick click. 120/121 are left/right stick; 122/123 are left/right trigger. PlayStation south is ×, Xbox south is A. These layouts share positional actions, not label-dependent bindings. To make Space and face south both jump, map IDs 66 and 104 to your game's jump action (verify IDs in actions.json before adapting a changed layout); handle each source ownership if both bindings can be held at once. Current demo exposes raw actions for observation rather than a game.
