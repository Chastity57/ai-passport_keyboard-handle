package cn.passport.control;
import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.Context;
import android.os.*;
import org.json.*;
import java.io.ByteArrayOutputStream;
import java.util.*;
import java.nio.*;
@SuppressLint("MissingPermission")
final class BleLink {
 static UUID uuid(int n){return UUID.fromString(String.format(Locale.ROOT,"e7a1000%d-7e7d-4a7d-8c5d-14d2ca830001",n));}
 interface Listener {void status(String s);void device(BluetoothDevice d,String name);void metadata(JSONObject m);void ready(boolean b);}
 final Context ctx;final Listener listener;final Handler h=new Handler(Looper.getMainLooper());final BluetoothAdapter adapter;
 BluetoothGatt g;BluetoothGattCharacteristic meta,input,status;BluetoothGattDescriptor cccd;
 boolean ready=false,busy=false,scanning=false;int seq,token;long lastAck;int pendingSeq=-1;boolean handshaking;
 final ArrayDeque<byte[]> queue=new ArrayDeque<>();ByteArrayOutputStream metadata=new ByteArrayOutputStream();final Map<Integer,String> actions=new HashMap<>();
 BleLink(Context c,Listener l){ctx=c;listener=l;BluetoothManager m=c.getSystemService(BluetoothManager.class);adapter=m==null?null:m.getAdapter();}
 boolean available(){return adapter!=null&&adapter.isEnabled();}
 final ScanCallback scanCb=new ScanCallback(){@Override public void onScanResult(int t,ScanResult r){h.post(()->listener.device(r.getDevice(),r.getScanRecord()==null?"Passport":r.getScanRecord().getDeviceName()));}@Override public void onScanFailed(int e){h.post(()->listener.status("扫描失败："+e));}};
 void scan(){if(!available()){listener.status("请先开启蓝牙");return;}stopScan();listener.status("扫描中 · 请选择并核对卡片地址");adapter.getBluetoothLeScanner().startScan(Collections.singletonList(new ScanFilter.Builder().setServiceUuid(new ParcelUuid(uuid(1))).build()),new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scanCb);scanning=true;h.postDelayed(this::stopScan,12000);}
 void stopScan(){if(scanning&&adapter!=null){try{adapter.getBluetoothLeScanner().stopScan(scanCb);}catch(Exception ignored){}scanning=false;}}
 void connect(BluetoothDevice d){close();listener.status("连接 "+d.getAddress()+"…");g=d.connectGatt(ctx,false,cb,BluetoothDevice.TRANSPORT_LE);final BluetoothGatt attempt=g;h.postDelayed(()->{if(g==attempt&&g!=null&&!ready)fail("握手超时：需使用已适配固件");},15000);}
 void close(){stopScan();h.removeCallbacks(pulse);queue.clear();ready=false;busy=false;pendingSeq=-1;handshaking=false;actions.clear();if(g!=null){BluetoothGatt old=g;g=null;old.disconnect();old.close();}listener.ready(false);}
 void fail(String s){close();listener.status(s);}
 final Runnable pulse=new Runnable(){public void run(){if(!ready)return;if(android.os.SystemClock.elapsedRealtime()-lastAck>1600){fail("输入确认超时，已断开并等待卡片清零");return;}send(5,0,0,0);h.postDelayed(this,300);}};
 final BluetoothGattCallback cb=new BluetoothGattCallback(){
  @Override public void onConnectionStateChange(BluetoothGatt x,int st,int ns){h.post(()->{if(x!=g)return;if(st!=0||ns==BluetoothProfile.STATE_DISCONNECTED){fail("蓝牙已断开，远程输入将自动清零");return;}if(ns==BluetoothProfile.STATE_CONNECTED)x.discoverServices();});}
  @Override public void onServicesDiscovered(BluetoothGatt x,int st){h.post(()->{if(x!=g)return;BluetoothGattService svc=x.getService(uuid(1));if(st!=0||svc==null){fail("此固件不支持手机输入，请接入适配层并烧录");return;}meta=svc.getCharacteristic(uuid(2));input=svc.getCharacteristic(uuid(3));status=svc.getCharacteristic(uuid(4));if(meta==null||input==null||status==null){fail("GATT 服务不完整");return;}metadata.reset();if(!x.readCharacteristic(meta))fail("读取应用信息失败");});}
  @Override public void onCharacteristicRead(BluetoothGatt x,BluetoothGattCharacteristic ch,int st){byte[] b=ch.getValue()==null?new byte[0]:ch.getValue().clone();h.post(()->{if(x!=g)return;if(st!=0){fail("读取失败："+st);return;}if(ch.getUuid().equals(uuid(2)))readMetadata(b);else if(ch.getUuid().equals(uuid(4)))ack(b);});}
  @Override public void onCharacteristicWrite(BluetoothGatt x,BluetoothGattCharacteristic ch,int st){h.post(()->{if(x!=g)return;if(st!=0){fail("写入失败："+st);return;}if(ch.getUuid().equals(uuid(2))){if(!g.readCharacteristic(meta))fail("布局元数据分页读取失败");}/* Input remains busy until application ACK notification. */});}
  @Override public void onDescriptorWrite(BluetoothGatt x,BluetoothGattDescriptor d,int st){h.post(()->{if(x!=g)return;if(st!=0){fail("无法订阅输入确认");return;}handshaking=true;token=1+new java.security.SecureRandom().nextInt(65535);seq=0;queue.add(packet(1,0,0,0));pump();});}
  @Override public void onCharacteristicChanged(BluetoothGatt x,BluetoothGattCharacteristic ch){byte[] b=ch.getValue().clone();h.post(()->{if(x==g&&ch.getUuid().equals(uuid(4)))ack(b);});}
 };
 void readMetadata(byte[] b){try{
  if(b.length<3)throw new Exception("元数据分页无效");int total=(b[0]&255)|((b[1]&255)<<8);if(total<2||total>4096||metadata.size()+b.length-2>total)throw new Exception("元数据长度无效");metadata.write(b,2,b.length-2);
  if(metadata.size()<total){int offset=metadata.size();meta.setValue(new byte[]{(byte)offset,(byte)(offset>>8)});if(!g.writeCharacteristic(meta))throw new Exception("无法请求下一页");return;}
  JSONObject m=new JSONObject(metadata.toString("UTF-8"));if(m.getInt("protocol")!=1)throw new Exception("协议版本不兼容");Layout.text(m,"appId",100);JSONArray a=m.getJSONArray("actions");if(a.length()>127)throw new Exception("动作数量超限");
  for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);int id=o.getInt("id");String kind=o.getString("kind");if(id<=0||id>=128||actions.containsKey(id)||!Arrays.asList("button","stick","trigger").contains(kind))throw new Exception("动作声明无效");actions.put(id,kind);}
  listener.metadata(m);if(g==null)return;cccd=status.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"));if(cccd==null||!g.setCharacteristicNotification(status,true))throw new Exception("固件不支持状态反馈");cccd.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);if(!g.writeDescriptor(cccd))throw new Exception("无法订阅确认");
 }catch(Exception e){fail("应用握手失败："+e.getMessage());}}
 byte[] packet(int op,int action,int x,int y){return ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).put((byte)1).put((byte)op).putShort((short)++seq).putShort((short)action).putShort((short)x).putShort((short)y).putShort((short)token).array();}
 void ack(byte[] b){if(b.length!=6||b[0]!=1)return;int s=(b[2]&255)|((b[3]&255)<<8),t=(b[4]&255)|((b[5]&255)<<8);if(!busy||s!=pendingSeq)return;if(b[1]!=0||t!=token){fail("卡片拒绝输入，错误码 "+b[1]);return;}lastAck=SystemClock.elapsedRealtime();busy=false;pendingSeq=-1;if(handshaking){handshaking=false;ready=true;listener.ready(true);listener.status("已连接 · 协议握手通过");h.post(pulse);}pump();}
 void send(int op,int action,int x,int y){if(!ready)return;if(op==2&&!"button".equals(actions.get(action)))return;if(op==3&&!Arrays.asList("stick","trigger").contains(actions.get(action)))return;
  if(op==3&&!queue.isEmpty()){byte[] tail=queue.peekLast();if(tail[1]==3&&((tail[4]&255)|((tail[5]&255)<<8))==action)queue.removeLast();}
  if(queue.size()>96){fail("输入队列拥塞，已安全断开");return;}queue.add(packet(op,action,x,y));pump();}
 void release(){if(ready){queue.clear();queue.add(packet(4,0,0,0));pump();}}
 void pump(){if(g==null||busy||queue.isEmpty())return;byte[] b=queue.remove();busy=true;pendingSeq=(b[2]&255)|((b[3]&255)<<8);input.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);input.setValue(b);if(!g.writeCharacteristic(input)){fail("发送输入失败");return;}final int waiting=pendingSeq;final BluetoothGatt current=g;h.postDelayed(()->{if(g==current&&busy&&pendingSeq==waiting)fail("卡片确认超时，已断开");},1400);}
}
