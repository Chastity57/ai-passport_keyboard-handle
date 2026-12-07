#include "passport_input.h"
#include <string.h>
static uint16_t u16(const uint8_t *b){return (uint16_t)(b[0]|((uint16_t)b[1]<<8));}
static void emit(pp_input *s,unsigned a,int e,int16_t x,int16_t y){if(s->emit)s->emit((uint16_t)a,e,x,y,s->ctx);}
static void button(pp_input*s,unsigned a,uint32_t now){
 bool down=s->physical[a]||s->remote[a];if(down==!!s->held[a])return;
 s->held[a]=down;
 if(down){s->pressed_at[a]=now;s->long_sent[a]=0;s->gesture_physical[a]=s->physical[a];emit(s,a,PP_PRESS,1,0);}
 else {emit(s,a,PP_RELEASE,0,0);if(!s->long_sent[a] && now-s->pressed_at[a]<600){
  if(!s->double_click)emit(s,a,PP_CLICK,0,0);
  else if(s->pending_click[a] && now-s->click_at[a]<=250){s->pending_click[a]=0;emit(s,a,PP_DOUBLE,0,0);}
  else{s->pending_click[a]=1;s->pending_physical[a]=s->gesture_physical[a];s->click_at[a]=now;}
 }}
}
void pp_init(pp_input*s,const uint8_t kinds[PP_ACTIONS],bool dbl,pp_emit_fn cb,void*ctx){memset(s,0,sizeof(*s));memcpy(s->kinds,kinds,PP_ACTIONS);s->double_click=dbl;s->emit=cb;s->ctx=ctx;}
static void clear(pp_input*s,uint32_t now){
 for(unsigned a=0;a<PP_ACTIONS;a++){
  /* Cancellation never synthesizes click/double/long; physical ownership survives. */
  if(s->remote[a]){s->remote[a]=0;if(!s->physical[a]&&s->held[a]){s->held[a]=0;emit(s,a,PP_RELEASE,0,0);} }
  if(!s->pending_physical[a])s->pending_click[a]=0;
  if(s->axes[a][0]||s->axes[a][1]){s->axes[a][0]=s->axes[a][1]=0;emit(s,a,PP_MOVE,0,0);}
 }(void)now;
}
void pp_disconnect(pp_input*s,uint32_t now){clear(s,now);s->active=false;s->session=0;}
int pp_receive(pp_input*s,const uint8_t*b,size_t n,uint32_t now){
 if(n!=PP_PACKET||b[0]!=1)return PP_FORMAT;
 uint16_t seq=u16(b+2),a=u16(b+4),session=u16(b+10);int16_t x=(int16_t)u16(b+6),y=(int16_t)u16(b+8);
 if(b[1]==PP_HELLO){if(!session||a||x||y)return PP_FORMAT;clear(s,now);s->session=session;s->seq=seq;s->last_rx=now;s->active=true;return PP_OK;}
 if(!s->active||s->session!=session)return PP_SESSION;
 uint16_t delta=(uint16_t)(seq-s->seq);if(!delta||delta>32767)return PP_SEQUENCE;
 if(b[1]==PP_BUTTON){if(a>=PP_ACTIONS||s->kinds[a]!=1)return PP_ACTION;if((x!=0&&x!=1)||y)return PP_VALUE;}
 else if(b[1]==PP_AXIS){if(a>=PP_ACTIONS||(s->kinds[a]!=2&&s->kinds[a]!=3))return PP_ACTION;
  if(x==-32768||y==-32768||(s->kinds[a]==3&&(x<0||y)))return PP_VALUE;
 }else if(b[1]!=PP_RELEASE_ALL&&b[1]!=PP_PING)return PP_FORMAT;
 else if(a||x||y)return PP_FORMAT;
 s->seq=seq;s->last_rx=now;
 if(b[1]==PP_BUTTON){s->remote[a]=(uint8_t)x;button(s,a,now);}
 if(b[1]==PP_AXIS&&(s->axes[a][0]!=x||s->axes[a][1]!=y)){s->axes[a][0]=x;s->axes[a][1]=y;emit(s,a,PP_MOVE,x,y);}
 if(b[1]==PP_RELEASE_ALL)clear(s,now);
 return PP_OK;
}
void pp_physical(pp_input*s,uint16_t a,bool down,uint32_t now){if(a>=PP_ACTIONS||s->kinds[a]!=1)return;s->physical[a]=down;if(down&&s->held[a])s->gesture_physical[a]=1;button(s,a,now);}
void pp_tick(pp_input*s,uint32_t now){
 if(s->active&&now-s->last_rx>=1200)pp_disconnect(s,now);
 for(unsigned a=0;a<PP_ACTIONS;a++){
  if(s->held[a]&&!s->long_sent[a]&&now-s->pressed_at[a]>=600){s->long_sent[a]=1;s->pending_click[a]=0;emit(s,a,PP_LONG,1,0);}
  if(s->pending_click[a]&&now-s->click_at[a]>250){s->pending_click[a]=0;emit(s,a,PP_CLICK,0,0);}
 }
}
