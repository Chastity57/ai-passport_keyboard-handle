#include "passport_ble.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "freertos/queue.h"
#include "esp_timer.h"
#include "nvs_flash.h"
#include "nimble/nimble_port.h"
#include "nimble/nimble_port_freertos.h"
#include "host/ble_hs.h"
#include "host/ble_uuid.h"
#include "host/util/util.h"
#include "services/gap/ble_svc_gap.h"
#include "services/gatt/ble_svc_gatt.h"
#include <string.h>
/* UUIDs: e7a1000{1..4}-7e7d-4a7d-8c5d-14d2ca830001 */
#define UUID(n) BLE_UUID128_INIT(0x01,0x00,0x83,0xca,0xd2,0x14,0x5d,0x8c,0x7d,0x4a,0x7d,0x7e,n,0x00,0xa1,0xe7)
static const ble_uuid128_t service_uuid=UUID(1),meta_uuid=UUID(2),input_uuid=UUID(3),status_uuid=UUID(4);
typedef struct {uint8_t type,data[12];uint16_t action;bool down;} item;
static QueueHandle_t queue;static pp_input state;static const char*meta;static size_t meta_len;static uint16_t cursor,status_handle,conn=BLE_HS_CONN_HANDLE_NONE;
static uint8_t addr_type,status[6]={1};static volatile bool reset_pending;static volatile uint32_t generation;
static volatile bool physical_desired[PP_ACTIONS];
static TaskHandle_t worker_handle,host_handle;
static portMUX_TYPE status_lock=portMUX_INITIALIZER_UNLOCKED;
static uint32_t now_ms(void){return (uint32_t)(esp_timer_get_time()/1000);}
static int access_cb(uint16_t ch,uint16_t ah,struct ble_gatt_access_ctxt*ct,void*arg){
 (void)ch;(void)ah;int kind=(int)(intptr_t)arg;
 if(kind==2){
  if(ct->op==BLE_GATT_ACCESS_OP_WRITE_CHR){uint8_t b[2];if(OS_MBUF_PKTLEN(ct->om)!=2||os_mbuf_copydata(ct->om,0,2,b))return BLE_ATT_ERR_INVALID_ATTR_VALUE_LEN;uint16_t p=b[0]|(b[1]<<8);if(p>=meta_len)return BLE_ATT_ERR_INVALID_OFFSET;cursor=p;return 0;}
  uint8_t hdr[2]={(uint8_t)meta_len,(uint8_t)(meta_len>>8)};size_t n=meta_len-cursor;if(n>480)n=480;
  if(os_mbuf_append(ct->om,hdr,2)||os_mbuf_append(ct->om,meta+cursor,n)){return BLE_ATT_ERR_INSUFFICIENT_RES;}
  return 0;
 }
 if(kind==4){uint8_t snapshot[6];portENTER_CRITICAL(&status_lock);memcpy(snapshot,status,6);portEXIT_CRITICAL(&status_lock);return os_mbuf_append(ct->om,snapshot,6)?BLE_ATT_ERR_INSUFFICIENT_RES:0;}
 item v={0};if(OS_MBUF_PKTLEN(ct->om)!=12||os_mbuf_copydata(ct->om,0,12,v.data))return BLE_ATT_ERR_INVALID_ATTR_VALUE_LEN;
 if(v.data[0]!=1)return BLE_ATT_ERR_VALUE_NOT_ALLOWED;
 if(xQueueSend(queue,&v,0)!=pdTRUE){reset_pending=true;return BLE_ATT_ERR_INSUFFICIENT_RES;}return 0;
}
static const struct ble_gatt_svc_def services[]={
 {.type=BLE_GATT_SVC_TYPE_PRIMARY,.uuid=&service_uuid.u,.characteristics=(struct ble_gatt_chr_def[]){
  {.uuid=&meta_uuid.u,.access_cb=access_cb,.arg=(void*)2,.flags=BLE_GATT_CHR_F_READ|BLE_GATT_CHR_F_WRITE},
  {.uuid=&input_uuid.u,.access_cb=access_cb,.arg=(void*)3,.flags=BLE_GATT_CHR_F_WRITE},
  {.uuid=&status_uuid.u,.access_cb=access_cb,.arg=(void*)4,.flags=BLE_GATT_CHR_F_READ|BLE_GATT_CHR_F_NOTIFY,.val_handle=&status_handle}, {0}}}, {0}};
static void advertise(void);
static int gap(struct ble_gap_event*e,void*arg){(void)arg;
 if(e->type==BLE_GAP_EVENT_CONNECT){if(e->connect.status){advertise();}else{conn=e->connect.conn_handle;cursor=0;generation++;reset_pending=true;}}
 if(e->type==BLE_GAP_EVENT_DISCONNECT){conn=BLE_HS_CONN_HANDLE_NONE;generation++;reset_pending=true;advertise();}
 if(e->type==BLE_GAP_EVENT_ADV_COMPLETE){advertise();}
 return 0;
}
static void advertise(void){struct ble_hs_adv_fields f={0};f.flags=BLE_HS_ADV_F_DISC_GEN|BLE_HS_ADV_F_BREDR_UNSUP;f.uuids128=(ble_uuid128_t*)&service_uuid;f.num_uuids128=1;f.uuids128_is_complete=1;
 if(ble_gap_adv_set_fields(&f))return;
 struct ble_hs_adv_fields scan={0};scan.name=(uint8_t*)"Passport Input";scan.name_len=14;scan.name_is_complete=1;ble_gap_adv_rsp_set_fields(&scan);
 struct ble_gap_adv_params p={0};p.conn_mode=BLE_GAP_CONN_MODE_UND;p.disc_mode=BLE_GAP_DISC_MODE_GEN;ble_gap_adv_start(addr_type,NULL,BLE_HS_FOREVER,&p,gap,NULL);
}
static void sync_cb(void){if(!ble_hs_util_ensure_addr(0)&&!ble_hs_id_infer_auto(0,&addr_type))advertise();}
static void reset_cb(int reason){(void)reason;generation++;reset_pending=true;}
static void host(void*arg){(void)arg;nimble_port_run();reset_pending=true;host_handle=NULL;vTaskDelete(NULL);}
static void worker(void*arg){(void)arg;item v;uint32_t seen=generation;
 for(;;){
  if(reset_pending||seen!=generation){reset_pending=false;seen=generation;pp_disconnect(&state,now_ms());xQueueReset(queue);for(unsigned a=0;a<PP_ACTIONS;a++)pp_physical(&state,a,physical_desired[a],now_ms());portENTER_CRITICAL(&status_lock);memset(status,0,6);status[0]=1;portEXIT_CRITICAL(&status_lock);}
  if(xQueueReceive(queue,&v,pdMS_TO_TICKS(10))==pdTRUE){
   if(reset_pending||seen!=generation)continue;
   if(v.type==1)pp_physical(&state,v.action,v.down,now_ms());
   else{int err=pp_receive(&state,v.data,12,now_ms());uint8_t snapshot[6]={1,(uint8_t)err,v.data[2],v.data[3],(uint8_t)state.session,(uint8_t)(state.session>>8)};portENTER_CRITICAL(&status_lock);memcpy(status,snapshot,6);portEXIT_CRITICAL(&status_lock);
    if(conn!=BLE_HS_CONN_HANDLE_NONE){struct os_mbuf*om=ble_hs_mbuf_from_flat(snapshot,6);if(om)ble_gatts_notify_custom(conn,status_handle,om);}
   }
  }pp_tick(&state,now_ms());
 }
}
esp_err_t passport_ble_start(const char*m,const uint8_t k[PP_ACTIONS],bool dbl,pp_emit_fn cb,void*ctx){
 if(queue||!m||!k||strlen(m)>4096)return ESP_ERR_INVALID_ARG;
 meta=m;meta_len=strlen(m);pp_init(&state,k,dbl,cb,ctx);queue=xQueueCreate(32,sizeof(item));if(!queue)return ESP_ERR_NO_MEM;
 esp_err_t err=nvs_flash_init();if(err!=ESP_OK)goto fail;
 err=nimble_port_init();if(err!=ESP_OK)goto fail;
 ble_svc_gap_init();ble_svc_gatt_init();ble_svc_gap_device_name_set("Passport Input");
 if(ble_gatts_count_cfg(services)||ble_gatts_add_svcs(services)){err=ESP_FAIL;nimble_port_deinit();goto fail;}
 ble_hs_cfg.sync_cb=sync_cb;ble_hs_cfg.reset_cb=reset_cb;
 if(xTaskCreate(worker,"passport_input",4096,NULL,5,&worker_handle)!=pdPASS){err=ESP_ERR_NO_MEM;nimble_port_deinit();goto fail;}
 if(xTaskCreatePinnedToCore(host,"passport_host",NIMBLE_HS_STACK_SIZE,NULL,configMAX_PRIORITIES-4,&host_handle,NIMBLE_CORE)!=pdPASS){vTaskDelete(worker_handle);worker_handle=NULL;err=ESP_ERR_NO_MEM;nimble_port_deinit();goto fail;}
 return ESP_OK;
 fail:vQueueDelete(queue);queue=NULL;return err;
}
bool passport_ble_physical(uint16_t action,bool pressed){if(!queue||action>=PP_ACTIONS)return false;physical_desired[action]=pressed;item v={.type=1,.action=action,.down=pressed};if(xQueueSend(queue,&v,0)==pdTRUE)return true;reset_pending=true;return false;}
