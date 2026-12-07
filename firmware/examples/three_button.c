/* Integration fragment, not a second app_main. Add component passport_input,
 * initialize the BLE service at boot and route BOTH physical and remote raw
 * edges through it. Existing BSP click/long/double must not be dispatched twice.
 * Existing app_handle_key() remains the one application entry point. */
#include "passport_ble.h"
#include "bsp_button.h"
extern void app_handle_key(bsp_btn_t key,bsp_btn_ev_t ev);
static void unified(uint16_t a,int e,int16_t x,int16_t y,void*ctx){
 (void)x;(void)y;(void)ctx;if(a<1||a>3)return;
 static const bsp_btn_ev_t map[]={BSP_BTN_PRESS,BSP_BTN_RELEASE,BSP_BTN_CLICK,BSP_BTN_LONG,BSP_BTN_DOUBLE};
 if(e>=0&&e<=PP_DOUBLE)app_handle_key((bsp_btn_t)(a-1),map[e]);
}
static void raw_physical(bsp_btn_t key,bsp_btn_ev_t ev,void*ctx){(void)ctx;if(ev==BSP_BTN_PRESS||ev==BSP_BTN_RELEASE)passport_ble_physical((uint16_t)key+1,ev==BSP_BTN_PRESS);}
esp_err_t app_phone_input_init(void){
 static const char metadata[]="{\"protocol\":1,\"appId\":\"org.example.three\",\"appName\":\"Three Keys\",\"firmware\":\"1.0.0\",\"threeButton\":true,\"actions\":[{\"id\":1,\"name\":\"UP\",\"kind\":\"button\"},{\"id\":2,\"name\":\"DOWN\",\"kind\":\"button\"},{\"id\":3,\"name\":\"OK\",\"kind\":\"button\"}],\"layout\":null}";
 uint8_t kinds[128]={0};kinds[1]=kinds[2]=kinds[3]=1;
 esp_err_t err=passport_ble_start(metadata,kinds,true,unified,NULL);if(err!=ESP_OK)return err;
 return bsp_button_init(raw_physical,NULL);
}
