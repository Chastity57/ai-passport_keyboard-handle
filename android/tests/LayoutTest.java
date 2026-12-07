package cn.passport.control;
import org.json.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public final class LayoutTest {
 static int checks=0;
 interface Check{void run()throws Exception;}
 static void reject(Check f)throws Exception{try{f.run();}catch(Exception e){checks++;return;}throw new AssertionError("Expected rejection");}
 static byte[] bytes(JSONObject o){return o.toString().getBytes(StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  Path assets=Path.of(args[0]);Layout keyboard=new Layout(Files.readAllBytes(assets.resolve("builtin.keyboard60.json")));assert keyboard.controls.size()==60;checks++;
  for(String name:new String[]{"three","keyboard60","playstation","xbox"}){new Layout(Files.readAllBytes(assets.resolve("builtin."+name+".json")));checks++;}
  JSONObject base=keyboard.json;
  reject(()->new Layout(bytes(new JSONObject(base.toString()).put("formatVersion",2))));
  reject(()->new Layout(bytes(new JSONObject(base.toString()).put("revision",0))));
  JSONObject dup=new JSONObject(base.toString());dup.getJSONArray("controls").getJSONObject(1).put("id",dup.getJSONArray("controls").getJSONObject(0).getString("id"));reject(()->new Layout(bytes(dup)));
  JSONObject off=new JSONObject(base.toString());off.getJSONArray("controls").getJSONObject(0).put("x",1);reject(()->new Layout(bytes(off)));
  JSONObject unknown=new JSONObject(base.toString());unknown.getJSONArray("controls").getJSONObject(0).put("type","script");reject(()->new Layout(bytes(unknown)));
  reject(()->new Layout(new byte[65537]));reject(()->new Layout(new byte[]{(byte)0xc3,0x28}));
  JSONObject pad=new JSONObject(Files.readString(assets.resolve("builtin.xbox.json")));pad.getJSONArray("controls").getJSONObject(14).put("neutral",1);reject(()->new Layout(bytes(pad)));
  reject(()->Layout.checkUrl("http://raw.githubusercontent.com/a/b/c/d.json"));reject(()->Layout.checkUrl("https://github.com/a/b/blob/main/a.json"));reject(()->Layout.checkUrl("https://raw.githubusercontent.com.evil.example/a/b/c/d"));reject(()->Layout.checkUrl("https://user@raw.githubusercontent.com/a/b/c/d"));
  Layout.checkUrl("https://raw.githubusercontent.com/owner/repo/012345/layout.json");Layout.checkUrl("https://github.com/owner/repo/releases/download/v1/layout.json");checks+=2;
  assert Layout.sha("abc".getBytes(StandardCharsets.UTF_8)).equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");checks++;
  JSONObject descriptor=new JSONObject().put("appId",keyboard.appId).put("layoutId",keyboard.id).put("revision",1).put("url","https://raw.githubusercontent.com/a/b/123/layout.json").put("sha256",Layout.sha(Files.readAllBytes(assets.resolve("builtin.keyboard60.json"))));Layout.descriptor(descriptor);keyboard.matches(descriptor);checks++;
  reject(()->keyboard.matches(new JSONObject(descriptor.toString()).put("appId","wrong")));reject(()->Layout.descriptor(new JSONObject(descriptor.toString()).put("sha256","bad")));
  System.out.println("PASS: "+checks+" layout/URL/digest/identity checks");
 }
}
