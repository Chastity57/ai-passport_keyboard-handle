package cn.passport.control;
import android.content.Context;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class LayoutStore {
 final File dir;final Context context;
 LayoutStore(Context c){context=c;dir=new File(c.getFilesDir(),"layouts");dir.mkdirs();}
 synchronized List<Layout> all()throws Exception{
  List<Layout> out=new ArrayList<>();for(String id:new String[]{"three","keyboard60","playstation","xbox"})try(InputStream i=context.getAssets().open("builtin."+id+".json");ByteArrayOutputStream b=new ByteArrayOutputStream()){byte[] buffer=new byte[4096];int n;while((n=i.read(buffer))!=-1)b.write(buffer,0,n);out.add(new Layout(b.toByteArray()));}
  File[] fs=dir.listFiles((d,n)->n.endsWith(".json"));if(fs!=null)for(File f:fs)try{JSONObject e=new JSONObject(new String(new AtomicFile(f).readFully(),StandardCharsets.UTF_8));byte[] b=e.getString("body").getBytes(StandardCharsets.UTF_8);JSONObject d=e.getJSONObject("descriptor");Layout.descriptor(d);if(!Layout.sha(b).equalsIgnoreCase(d.getString("sha256")))continue;Layout l=new Layout(b);l.matches(d);out.add(l);}catch(Exception ignored){}
  return out;
 }
 File path(String app,String id)throws Exception{return new File(dir,Layout.sha((app+"\n"+id).getBytes(StandardCharsets.UTF_8))+".json");}
 synchronized void delete(Layout l)throws Exception{if(l.id.startsWith("builtin."))throw new Exception("内置布局无法删除");new AtomicFile(path(l.appId,l.id)).delete();}
 Layout install(JSONObject d)throws Exception{
  Layout.descriptor(d);File dest=path(d.getString("appId"),d.getString("layoutId"));
  synchronized(this){if(dest.exists())try{JSONObject old=new JSONObject(new String(new AtomicFile(dest).readFully(),StandardCharsets.UTF_8));JSONObject od=old.getJSONObject("descriptor");
   if(od.getInt("revision")>d.getInt("revision"))throw new IOException("拒绝旧版本覆盖，请先手动删除");
   if(od.getInt("revision")==d.getInt("revision")){
    if(!od.getString("sha256").equalsIgnoreCase(d.getString("sha256")))throw new IOException("相同修订号摘要冲突");
    byte[] cached=old.getString("body").getBytes(StandardCharsets.UTF_8);if(Layout.sha(cached).equalsIgnoreCase(d.getString("sha256"))){Layout l=new Layout(cached);l.matches(d);return l;}
   }
  }catch(JSONException ignored){}}
  byte[] b=download(d.getString("url"));if(!Layout.sha(b).equalsIgnoreCase(d.getString("sha256")))throw new Exception("SHA-256 校验失败，保留旧布局");
  Layout l=new Layout(b);l.matches(d);if(l.id.startsWith("builtin."))throw new Exception("不能覆盖内置布局");
  JSONObject e=new JSONObject().put("descriptor",d).put("body",new String(b,StandardCharsets.UTF_8));AtomicFile f=new AtomicFile(dest);FileOutputStream s=null;
  synchronized(this){try{s=f.startWrite();s.write(e.toString().getBytes(StandardCharsets.UTF_8));f.finishWrite(s);}catch(Exception ex){if(s!=null)f.failWrite(s);throw ex;}}return l;
 }
 static byte[] download(String url)throws Exception{
  Layout.checkUrl(url);URL current=new URL(url);
  for(int redirect=0;redirect<6;redirect++){
   HttpURLConnection c=(HttpURLConnection)current.openConnection();c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept","application/json");
   try{int code=c.getResponseCode();if(code>=300&&code<400){URL next=new URL(current,c.getHeaderField("Location"));String h=next.getHost();if(!next.getProtocol().equals("https")||next.getUserInfo()!=null||!(h.equals("github.com")||h.equals("raw.githubusercontent.com")||h.endsWith(".githubusercontent.com")))throw new Exception("不允许的重定向");current=next;continue;}
    if(code!=200)throw new Exception("下载失败 HTTP "+code);if(c.getContentLengthLong()>65536)throw new Exception("文件过大");
    try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>65536)throw new Exception("文件过大");out.write(buf,0,n);}return out.toByteArray();}
   }finally{c.disconnect();}
  }throw new Exception("重定向次数过多");
 }
}
