#include "passport_input.h"
#include <assert.h>
#include <stdio.h>
#include <string.h>
typedef struct{unsigned a;int e,x,y;}event;
static event events[1000];static int count;
static void emit(uint16_t a,int e,int16_t x,int16_t y,void*c){(void)c;events[count++]=(event){a,e,x,y};}
static uint16_t seq;
static int send(pp_input*s,int op,int a,int x,int y,unsigned now){uint16_t q=++seq;uint8_t p[12]={1,(uint8_t)op,(uint8_t)q,(uint8_t)(q>>8),(uint8_t)a,(uint8_t)(a>>8),(uint8_t)x,(uint8_t)(x>>8),(uint8_t)y,(uint8_t)(y>>8),42,0};return pp_receive(s,p,12,now);}
static void setup(pp_input*s,bool dbl){uint8_t k[128]={0};k[1]=k[2]=k[3]=k[10]=k[11]=1;k[120]=2;k[122]=3;pp_init(s,k,dbl,emit,NULL);seq=0;count=0;assert(send(s,1,0,0,0,0)==0);}
int main(void){pp_input s;
 setup(&s,false);assert(send(&s,2,10,1,0,1)==0);assert(send(&s,2,11,1,0,2)==0);assert(send(&s,2,11,0,0,3)==0);assert(s.held[10]&&!s.held[11]);assert(send(&s,2,10,0,0,4)==0);assert(!s.held[10]);
 setup(&s,false);pp_physical(&s,1,true,1);send(&s,2,1,1,0,2);send(&s,2,1,0,0,3);assert(s.held[1]);pp_physical(&s,1,false,4);assert(!s.held[1]);assert(count==3);
 setup(&s,false);send(&s,2,1,1,0,1);pp_physical(&s,1,true,2);pp_disconnect(&s,3);assert(s.held[1]&&s.physical[1]);pp_physical(&s,1,false,4);assert(!s.held[1]);
 setup(&s,false);send(&s,3,120,10000,-20000,1);send(&s,2,1,1,0,2);send(&s,2,1,0,0,3);assert(s.axes[120][0]==10000);pp_tick(&s,1300);assert(!s.active&&s.axes[120][0]==0&&s.axes[120][1]==0);
 setup(&s,false);send(&s,2,1,1,0,10);pp_tick(&s,610);assert(events[count-1].e==PP_LONG);send(&s,2,1,0,0,700);assert(events[count-1].e==PP_RELEASE);
 setup(&s,true);send(&s,2,1,1,0,1);send(&s,2,1,0,0,50);pp_tick(&s,301);assert(events[count-1].e==PP_CLICK);
 setup(&s,true);send(&s,2,1,1,0,1);send(&s,2,1,0,0,50);send(&s,2,1,1,0,100);send(&s,2,1,0,0,140);assert(events[count-1].e==PP_DOUBLE);int n=count;pp_tick(&s,500);assert(n==count);
 setup(&s,true);send(&s,2,1,1,0,10);pp_disconnect(&s,20);assert(count==2&&events[1].e==PP_RELEASE);pp_tick(&s,500);assert(count==2);
 setup(&s,true);pp_physical(&s,1,true,10);pp_physical(&s,1,false,30);pp_disconnect(&s,40);pp_tick(&s,300);assert(events[count-1].e==PP_CLICK);
 setup(&s,false);assert(send(&s,2,127,1,0,1)==PP_ACTION);assert(send(&s,3,122,-1,0,2)==PP_VALUE);assert(send(&s,3,120,-32768,0,3)==PP_VALUE);assert(send(&s,2,1,2,0,4)==PP_VALUE);assert(send(&s,1,1,0,0,5)==PP_FORMAT);
 uint8_t bad[12]={1,2,1,0,1,0,1,0,0,0,42,0};assert(pp_receive(&s,bad,11,1)==PP_FORMAT);assert(pp_receive(&s,bad,12,1)==PP_SEQUENCE);bad[10]=43;assert(pp_receive(&s,bad,12,1)==PP_SESSION);
 setup(&s,false);s.seq=65535;seq=65535;assert(send(&s,5,0,0,0,1)==0);assert(s.seq==0);pp_disconnect(&s,2);assert(send(&s,2,1,1,0,3)==PP_SESSION);assert(send(&s,1,0,0,0,4)==0);assert(!s.held[1]);
 setup(&s,false);unsigned rng=12345,time=0;
 for(int i=0;i<20000;i++){
  rng=rng*1664525u+1013904223u;unsigned a=1+(rng%3);time+=rng%17;
  if(!s.active)assert(send(&s,1,0,0,0,time)==PP_OK);
  count=0;
  switch((rng>>8)%5){case 0:pp_physical(&s,(uint16_t)a,(rng>>16)&1,time);break;case 1:assert(send(&s,2,a,(rng>>16)&1,0,time)==PP_OK);break;case 2:pp_disconnect(&s,time);break;case 3:pp_tick(&s,time+1201);time+=1201;break;default:assert(send(&s,3,120,(int)(rng%65535)-32767,0,time)==PP_OK);break;}
  for(unsigned k=1;k<=3;k++)assert(!!s.held[k]==!!(s.physical[k]||s.remote[k]));
  if(!s.active){for(unsigned k=0;k<128;k++)assert(!s.remote[k]);assert(s.axes[120][0]==0&&s.axes[120][1]==0);}
 }
 puts("PASS: modifiers, source ownership, simultaneous axes, gestures, cancellation, validation, sequence wrap, reconnect; 20000 randomized state transitions");return 0;}
