#pragma once
#include "passport_input.h"
#include "esp_err.h"
/* Start once at app boot. Metadata is immutable UTF-8 JSON, <=4096 bytes, owned
 * by the caller for the lifetime of the service. Callback runs in worker task.
 * Do not start the upstream demo BLE stack alongside this service. */
esp_err_t passport_ble_start(const char *metadata,const uint8_t kinds[PP_ACTIONS],bool double_click,pp_emit_fn,void*);
/* Queue only PRESS/RELEASE from BSP; gesture recognition is centralized here. */
bool passport_ble_physical(uint16_t action,bool pressed);
