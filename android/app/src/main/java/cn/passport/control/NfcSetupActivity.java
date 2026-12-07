package cn.passport.control;

import android.app.*;
import android.nfc.*;
import android.nfc.tech.Ndef;
import android.os.Bundle;
import android.widget.*;
import java.util.*;

/** Reads before writing; only rewrites an existing NDEF message on a writable tag. */
public final class NfcSetupActivity extends Activity implements NfcAdapter.ReaderCallback {
 NfcAdapter adapter; TextView info; Button write; volatile boolean armed; boolean working;
 byte[] inspectedId,inspectedMessage; int inspectedCapacity;
 @Override public void onCreate(Bundle state){super.onCreate(state);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(32,48,32,24);
  ScrollView scroll=new ScrollView(this);scroll.addView(root);setContentView(scroll);TextView title=new TextView(this);title.setText("NFC 连接入口");title.setTextSize(24);root.addView(title);
  info=new TextView(this);info.setTextSize(16);info.setText("请开启手机 NFC，将手机贴近卡片 NFC 区域。\n先读取原记录、容量及可写状态，再选择写入。\n写入后碰卡可打开 Passport Control 并开始蓝牙扫描；首次仍需授权和核对卡片。");root.addView(info);
  write=new Button(this);write.setText("写入连接入口");write.setEnabled(false);root.addView(write);
  write.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("写入此标签？").setMessage("将 passport://connect 放在第一条记录，并添加本 App 的启动记录。保留其他记录；已有 Passport 入口会更新。其他应用碰卡时的默认打开方式可能改变。\n请移开标签后，点击确认并再次碰同一张卡。").setNegativeButton("取消",null).setPositiveButton("确认写入",(d,w)->{armed=true;write.setEnabled(false);info.append("\n\n已准备，请再次碰同一张卡片。");}).show());
  Button back=new Button(this);back.setText("返回");back.setOnClickListener(v->finish());root.addView(back);
  adapter=NfcAdapter.getDefaultAdapter(this);
 }
 @Override protected void onResume(){super.onResume();if(adapter==null){info.setText("此手机没有 NFC 硬件。");return;}if(!adapter.isEnabled()){info.setText("请在系统设置开启 NFC，返回后再碰卡。");return;}adapter.enableReaderMode(this,this,NfcAdapter.FLAG_READER_NFC_A|NfcAdapter.FLAG_READER_NFC_B|NfcAdapter.FLAG_READER_NFC_F|NfcAdapter.FLAG_READER_NFC_V|NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,null);}
 @Override protected void onPause(){if(adapter!=null)adapter.disableReaderMode(this);armed=false;write.setEnabled(false);super.onPause();}
 NdefMessage updated(NdefMessage original){ArrayList<NdefRecord> records=new ArrayList<>();records.add(NdefRecord.createUri("passport://connect"));records.add(NdefRecord.createApplicationRecord(getPackageName()));if(original!=null)for(NdefRecord r:original.getRecords()){
   android.net.Uri uri=r.toUri();boolean ownUri=uri!=null&&"passport".equals(uri.getScheme())&&"connect".equals(uri.getHost());
   boolean ownApp=r.getTnf()==NdefRecord.TNF_EXTERNAL_TYPE&&Arrays.equals(r.getType(),"android.com:pkg".getBytes(java.nio.charset.StandardCharsets.US_ASCII))&&Arrays.equals(r.getPayload(),getPackageName().getBytes(java.nio.charset.StandardCharsets.UTF_8));
   if(!ownUri&&!ownApp)records.add(r);
  }return new NdefMessage(records.toArray(new NdefRecord[0]));}
 @Override public synchronized void onTagDiscovered(Tag tag){if(working)return;working=true;boolean doWrite=armed;armed=false;
  Ndef ndef=Ndef.get(tag);boolean writable=false;String result;
  try{if(ndef==null)throw new Exception("标签未提供 NDEF 接口；为保护原数据，不自动格式化。");ndef.connect();NdefMessage old=ndef.getNdefMessage();byte[] bytes=old==null?new byte[0]:old.toByteArray();NdefMessage next=updated(old);int size=next.toByteArray().length;
   if(doWrite){if(!Arrays.equals(inspectedId,tag.getId())||!Arrays.equals(inspectedMessage,bytes)||inspectedCapacity!=ndef.getMaxSize())throw new Exception("标签或原内容已改变，请重新读取后确认。");if(!ndef.isWritable())throw new Exception("标签只读，无法写入。");if(size>ndef.getMaxSize())throw new Exception("保留原记录后容量不足，未写入。");ndef.writeNdefMessage(next);NdefMessage actual=ndef.getNdefMessage();if(actual==null||!Arrays.equals(next.toByteArray(),actual.toByteArray()))throw new Exception("写入后读回不一致，请重新检查标签。");result="写入成功，已读回校验。\n入口：passport://connect\n已保留其他记录。\n\n点击返回、移开手机，再次碰卡验证打开 App 和蓝牙扫描。";inspectedId=null;
   }else{inspectedId=tag.getId().clone();inspectedMessage=bytes.clone();inspectedCapacity=ndef.getMaxSize();writable=ndef.isWritable()&&size<=inspectedCapacity;StringBuilder s=new StringBuilder("标签：");for(byte b:tag.getId())s.append(String.format(java.util.Locale.ROOT,"%02X",b&255));s.append("\n容量：").append(inspectedCapacity).append(" 字节\n当前 NDEF：").append(bytes.length).append(" 字节\n写入后：").append(size).append(" 字节\n可写：").append(ndef.isWritable()?"是":"否").append("\n现有记录：");if(old==null)s.append("空");else for(NdefRecord r:old.getRecords()){android.net.Uri u=r.toUri();s.append("\n• ").append(u==null?"TNF "+r.getTnf()+" / "+r.getPayload().length+" 字节":u.toString());}if(size>inspectedCapacity)s.append("\n容量不足，无法在保留原记录的同时写入。");result=s.toString();}
  }catch(Exception e){result="未完成："+e.getMessage()+"\n请移开后重新碰卡读取。";inspectedId=null;
  }finally{if(ndef!=null)try{ndef.close();}catch(Exception ignored){}working=false;}
  final String message=result;final boolean enabled=writable;runOnUiThread(()->{info.setText(message);write.setEnabled(enabled);});
 }
}
