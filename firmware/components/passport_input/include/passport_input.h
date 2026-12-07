#pragma once
#include <stdint.h>
#include <stddef.h>
#include <stdbool.h>
#define PP_ACTIONS 128
#define PP_PACKET 12
enum { PP_OK, PP_FORMAT, PP_SESSION, PP_SEQUENCE, PP_ACTION, PP_VALUE, PP_BUSY };
enum { PP_HELLO=1, PP_BUTTON, PP_AXIS, PP_RELEASE_ALL, PP_PING };
enum { PP_PRESS, PP_RELEASE, PP_CLICK, PP_LONG, PP_DOUBLE, PP_MOVE };
typedef void (*pp_emit_fn)(uint16_t action, int event, int16_t x, int16_t y, void *ctx);
typedef struct {
 uint8_t kinds[PP_ACTIONS]; /* 0 unsupported; 1 button; 2 stick; 3 trigger */
 uint8_t physical[PP_ACTIONS],remote[PP_ACTIONS],held[PP_ACTIONS],long_sent[PP_ACTIONS],pending_click[PP_ACTIONS];
 uint8_t gesture_physical[PP_ACTIONS],pending_physical[PP_ACTIONS];
 uint32_t pressed_at[PP_ACTIONS],click_at[PP_ACTIONS];
 int16_t axes[PP_ACTIONS][2];
 uint16_t session,seq; uint32_t last_rx; bool active,double_click;
 pp_emit_fn emit;void *ctx;
} pp_input;
void pp_init(pp_input *,const uint8_t kinds[PP_ACTIONS],bool double_click,pp_emit_fn,void *);
int pp_receive(pp_input *,const uint8_t *,size_t,uint32_t now);
void pp_physical(pp_input *,uint16_t,bool,uint32_t now);
void pp_tick(pp_input *,uint32_t now);
void pp_disconnect(pp_input *,uint32_t now);
