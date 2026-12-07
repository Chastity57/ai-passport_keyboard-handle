[简体中文](protocol.zh_CN.md)

# Wire protocol v1

Phone: BLE Central / GATT client. Card: single-connection connectable Peripheral / GATT server. Bluetooth Classic is unsupported. Complete layouts are fetched over phone HTTPS, never BLE.

| UUID | Direction | Semantics |
| --- | --- | --- |
| e7a10001-7e7d-4a7d-8c5d-14d2ca830001 | Service | Advertised primary service |
| e7a10002-7e7d-4a7d-8c5d-14d2ca830001 | Read + Write with response | Application metadata pages |
| e7a10003-7e7d-4a7d-8c5d-14d2ca830001 | Write with response | Fixed 12-byte input packet |
| e7a10004-7e7d-4a7d-8c5d-14d2ca830001 | Read + Notify | Fixed 6-byte application ACK; standard CCCD 0x2902 |

Metadata: immutable UTF-8 JSON, 1–4096 bytes. On connection cursor=0. Read returns total UTF-8 byte length (u16 LE), then at most 480 bytes starting at cursor. Write a 2-byte u16 LE cursor to metadata, then read next page. Cursor must be less than total. Standard ATT long reads transport each <=482-byte page; protocol works with default MTU 23. A single Central owns the cursor. Read all pages before parsing. Fields: protocol=1, appId, appName, firmware, threeButton, actions=[{id,name,kind}], layout=null or descriptor={appId,layoutId,revision,url,sha256}. Actions have unique IDs 1–127; kind is button/stick/trigger. Numeric IDs are the wire contract; action names document app semantics.

After verifying protocol/application identity and action kinds, subscribe to ACK, then send HELLO with nonzero random session token. Enable control only after matching successful ACK. Metadata is frozen at service startup; switching application requires device reboot or disconnect/restart with new metadata, followed by fresh discovery/HELLO. NFC fixed entry does not freeze the application ID.

| Input offset | Size | Field |
| --- | --- | --- |
| 0 | 1 | version=1 |
| 1 | 1 | opcode: 1 HELLO, 2 BUTTON, 3 AXIS, 4 RELEASE_ALL, 5 PING |
| 2 | 2 | sequence u16 LE |
| 4 | 2 | action ID u16 LE |
| 6 | 2 | x i16 LE |
| 8 | 2 | y i16 LE |
| 10 | 2 | session token u16 LE |

HELLO, RELEASE_ALL and PING require action=x=y=0. HELLO clears remote state, accepts the initial sequence and token. Other messages must match the active token; sequence delta modulo 65536 must be 1–32767. Gaps are permitted for coalesced axes; duplicates/stale packets are rejected. BUTTON uses x=0/1,y=0. Stick range is -32767..32767 for both axes; +x right, +y up. Trigger x=0..32767,y=0. Neutral is zero. Phone applies layout deadzone, default 0.12, and radial normalization. Each touch owns one control; a touch stays attached until release/cancel.

ACK bytes: version u8, error u8, echoed sequence u16 LE, current token u16 LE. Error codes 0 OK, 1 FORMAT, 2 SESSION, 3 SEQUENCE, 4 ACTION, 5 VALUE, 6 BUSY (reserved). GATT malformed length/version or queue-full additionally produces an ATT error. The callback only bounds/copies/queues packets; worker validates state and notifies ACK. ACK indicates state dispatch, not that a game rendered a frame. Only one phone packet waits for ACK at a time, timeout 1400ms; queued axes may coalesce, queue >96 disconnects. PING every 300ms; phone closes if ACK age exceeds 1600ms. A missed notification causes safe disconnect, no automatic replay.

Card worker checks every <=10ms and clears remote buttons/axes if last valid packet age >=1200ms, on disconnect, host reset, queue overflow, HELLO, or RELEASE_ALL. Physical ownership remains. Reconnect starts idle remotely; no automatic input replay. These are scheduling targets requiring device measurement. Remote cancellation emits RELEASE/MOVE-zero only, never synthetic CLICK/LONG/DOUBLE. State ORs physical and remote button ownership; effective up occurs only when both owners release. One card-side recognizer emits PRESS, RELEASE, CLICK, LONG (600ms) and optional DOUBLE (250ms between releases; single click deferred). Adopt this timing explicitly when migrating a legacy app; applications needing other timing must adjust the shared core and tests rather than double-recognizing on the phone.

RAM budget: pp_input is approximately 3 KiB on a 32-bit target, plus 32 bounded queue items, 4 KiB worker stack, NimBLE stack and normal IDF allocations. Metadata stays in flash. No PSRAM required. Measure total internal heap/stack margins on device before release.

Security: session tokens prevent accidental stale events, not malicious control. Current sample has no authenticated pairing/encryption or cryptographic device identity. Device selection requires user address confirmation; NFC content alone cannot authorize input. Use a trusted environment; products needing access control must add bonding/authorization and test it separately.
