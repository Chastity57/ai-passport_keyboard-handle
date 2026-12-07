package cn.passport.control;
import org.json.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
public final class Layout {
 public final JSONObject json;public final String appId,id,name,type;public final int revision;
 public final List<Control> controls=new ArrayList<>();
 public static final class Control {
  public String id,label,type;public int action;public float x,y,w,h,deadzone;
 }
 public Layout(byte[] bytes)throws Exception{
  if(bytes.length>65536)throw new Exception("布局超过 64 KiB");
  String decoded=StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(bytes)).toString();
  json=new JSONObject(decoded);
  if(json.getInt("formatVersion")!=1)throw new Exception("不兼容的布局格式");
  appId=text(json,"appId",100);id=text(json,"layoutId",100);name=text(json,"name",100);type=text(json,"type",20);revision=json.getInt("revision");
  if(revision<1||!Arrays.asList("keyboard","gamepad","three").contains(type))throw new Exception("布局版本或类型无效");
  JSONArray a=json.getJSONArray("controls");if(a.length()==0||a.length()>96)throw new Exception("控件数量必须为 1–96");
  Set<String> ids=new HashSet<>();Set<Integer> actions=new HashSet<>();
  for(int i=0;i<a.length();i++){
   JSONObject o=a.getJSONObject(i);Control c=new Control();c.id=text(o,"id",64);c.label=text(o,"label",24);c.type=text(o,"type",16);c.action=o.getInt("action");
   c.x=number(o,"x");c.y=number(o,"y");c.w=number(o,"w");c.h=number(o,"h");
   if(!ids.add(c.id)||!actions.add(c.action)||c.action<1||c.action>=128||c.x<0||c.y<0||c.w<=0||c.h<=0||c.x+c.w>1.00001||c.y+c.h>1.00001)throw new Exception("重复 ID/动作或控件越界");
   if(!Arrays.asList("button","stick","trigger").contains(c.type))throw new Exception("未知控件类型");
   if(!c.type.equals("button")){
    c.deadzone=number(o,"deadzone");if(c.deadzone<0||c.deadzone>=1||o.getInt("neutral")!=0||o.getInt("max")!=32767||o.getInt("min")!=(c.type.equals("stick")?-32767:0))throw new Exception("轴值域/死区不兼容");
   }controls.add(c);
  }
 }
 static float number(JSONObject o,String key)throws Exception{double n=o.getDouble(key);if(!Double.isFinite(n))throw new Exception("非有限坐标");return (float)n;}
 static String text(JSONObject o,String k,int max)throws Exception{String s=o.getString(k);if(s.trim().isEmpty()||s.length()>max)throw new Exception("字段无效："+k);return s;}
 public static String sha(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}
 public static void checkUrl(String url)throws Exception{
  URI u=new URI(url);String h=u.getHost(),p=u.getPath();
  if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||u.getPort()!=-1||h==null||p==null)throw new Exception("必须使用 GitHub HTTPS 文件直链");
  boolean raw=h.equals("raw.githubusercontent.com")&&p.split("/").length>=5;
  boolean release=h.equals("github.com")&&p.matches("/[^/]+/[^/]+/releases/download/[^/]+/.+");
  if(!raw&&!release)throw new Exception("仅接受 Raw 文件或 Release 附件，不能使用仓库/blob 页面");
 }
 public static void descriptor(JSONObject d)throws Exception{ text(d,"appId",100);text(d,"layoutId",100);if(d.getInt("revision")<1||!d.getString("sha256").matches("[a-fA-F0-9]{64}"))throw new Exception("版本或 SHA-256 无效");checkUrl(d.getString("url"));}
 public void matches(JSONObject d)throws Exception{if(!appId.equals(d.getString("appId"))||!id.equals(d.getString("layoutId"))||revision!=d.getInt("revision"))throw new Exception("布局身份/修订号与声明不符");}
}
