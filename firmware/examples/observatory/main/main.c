#include "passport_ble.h"
#include "metadata.h"
#include "bsp_display.h"
#include "bsp_button.h"
#include "bsp_battery.h"
#include "lvgl.h"
#include "esp_log.h"
#include "freertos/FreeRTOS.h"
#include "freertos/queue.h"
#include "freertos/task.h"
typedef struct{uint16_t a;int e;int16_t x,y;} ui_event;
static QueueHandle_t ui_queue;
static lv_obj_t *last,*battery,*counter;static unsigned received;
static void input(uint16_t a,int e,int16_t x,int16_t y,void*ctx){(void)ctx;ui_event v={a,e,x,y};xQueueSend(ui_queue,&v,0);ESP_LOGI("input","action=%u event=%d x=%d y=%d",a,e,x,y);}
static void physical(bsp_btn_t b,bsp_btn_ev_t e,void*ctx){(void)ctx;if(e==BSP_BTN_PRESS||e==BSP_BTN_RELEASE)passport_ble_physical((uint16_t)b+1,e==BSP_BTN_PRESS);}
static void build_ui(void){lv_obj_t*s=lv_obj_create(NULL);lv_obj_set_style_bg_color(s,lv_color_hex(0x102330),0);
 lv_obj_t*title=lv_label_create(s);lv_label_set_text(title,"INPUT\nOBSERVATORY");lv_obj_set_style_text_color(title,lv_color_hex(0x7EE4C3),0);lv_obj_align(title,LV_ALIGN_TOP_LEFT,16,42);
 battery=lv_label_create(s);lv_obj_set_style_text_color(battery,lv_color_hex(0xffffff),0);lv_obj_align(battery,LV_ALIGN_TOP_RIGHT,-18,14);
 last=lv_label_create(s);lv_obj_set_style_text_color(last,lv_color_hex(0xffffff),0);lv_label_set_text(last,"Waiting for input\n\nPhone or physical keys");lv_obj_align(last,LV_ALIGN_CENTER,0,10);
 counter=lv_label_create(s);lv_obj_set_style_text_color(counter,lv_color_hex(0x9fb5c3),0);lv_label_set_text(counter,"Connect: Passport Input");lv_obj_align(counter,LV_ALIGN_BOTTOM_MID,0,-35);lv_screen_load(s);}
void app_main(void){ui_queue=xQueueCreate(24,sizeof(ui_event));configASSERT(ui_queue);
 ESP_ERROR_CHECK(bsp_display_init());configASSERT(bsp_lvgl_init());
 if(bsp_lvgl_lock(500)){build_ui();bsp_lvgl_unlock();}else abort();
 bsp_display_backlight(70);(void)bsp_battery_init();
 uint8_t kinds[128]={0};kinds[1]=kinds[2]=kinds[3]=1;for(int a=10;a<=69;a++)kinds[a]=1;for(int a=100;a<=113;a++)kinds[a]=1;kinds[120]=kinds[121]=2;kinds[122]=kinds[123]=3;
 ESP_ERROR_CHECK(passport_ble_start(passport_demo_metadata,kinds,true,input,NULL));ESP_ERROR_CHECK(bsp_button_init(physical,NULL));
 unsigned ticks=0;for(;;){ui_event v;bool has=xQueueReceive(ui_queue,&v,pdMS_TO_TICKS(50))==pdTRUE;int soc=-2;if(++ticks%20==0)soc=bsp_battery_soc();
  if(bsp_lvgl_lock(100)){if(has){lv_label_set_text_fmt(last,"ACTION  %u\n\nEvent  %d\nX  %d   Y  %d",v.a,v.e,v.x,v.y);lv_label_set_text_fmt(counter,"%u input events",++received);}if(soc!=-2){if(soc<0)lv_label_set_text(battery,"BAT --");else lv_label_set_text_fmt(battery,"%d%%",soc);}bsp_lvgl_unlock();}
 }
}
