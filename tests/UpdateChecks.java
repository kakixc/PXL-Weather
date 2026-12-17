package winter.flurry;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;

public final class UpdateChecks {
 static void apply(Map<String,Object> p,Map<String,Object> edits){
  for(Map.Entry<String,Object> e:edits.entrySet()){
   if(e.getValue()==null)p.remove(e.getKey());else p.put(e.getKey(),e.getValue());
  }
 }
 static void cities(){
  Map<String,Object> p=new HashMap<>();
  p.put("mode",3);p.put("widgetStyle",2);
  assert CityIndex.all(p).isEmpty();
  String a="latitude=1&longitude=2",b="latitude=3&longitude=4",c="latitude=5&longitude=6";
  p.put("coords",a);p.put("city","same");p.put("cityRu","А");p.put("time",500L);
  p.put("temp","-15°");p.put("forecast","snow");p.put("wind",-2.5f);p.put("daylight",true);
  assert CityIndex.all(p).equals(Arrays.asList(a));
  apply(p,CityIndex.select(p,b,false));
  assert !p.containsKey("cityRu")&&!p.containsKey("wind");
  p.put("coords",b);p.put("city","same");p.put("time",700L);p.put("forecast","sun");p.put("temp","20°");
  apply(p,CityIndex.select(p,c,false));
  p.put("coords",c);p.put("city","other");p.put("time",600L);
  assert CityIndex.all(p).equals(Arrays.asList(c,b,a));
  apply(p,CityIndex.select(p,a,false));assert CityIndex.select(p,a,false).isEmpty();
  assert p.get("cityRu").equals("А")&&p.get("forecast").equals("snow")&&p.get("wind").equals(-2.5f);
  assert CityIndex.all(p).equals(Arrays.asList(a,b,c));
  apply(p,CityIndex.remove(p,c));assert CityIndex.all(p).equals(Arrays.asList(a,b));
  apply(p,CityIndex.remove(p,a));assert CityIndex.all(p).equals(Arrays.asList(b));
  assert p.get("forecast").equals("sun")&&!p.containsKey("daylight")&&p.get("temp").equals("20°");
  apply(p,CityIndex.remove(p,b));assert p.size()==2&&p.get("widgetStyle").equals(2)&&p.get("mode").equals(3);
 }
 static void gestures(){
  HourGesture gesture=new HourGesture(8);
  for(int x:new int[]{-1,1})for(int y:new int[]{-1,1}){
   gesture.begin(60,40);
   assert gesture.move(60+3*x,40+6*y)==HourGesture.WAIT;
   assert gesture.move(60+10*x,40+10*y)==HourGesture.VERTICAL;
   assert gesture.move(60+100*x,40)==HourGesture.VERTICAL;
   gesture.begin(60,40);assert gesture.move(60+3*x,40+9*y)==HourGesture.VERTICAL;
   gesture.begin(60,40);assert gesture.move(60+14*x,40+7*y)==HourGesture.HORIZONTAL;
   assert gesture.move(60,40+100*y)==HourGesture.HORIZONTAL;
   gesture.cancel();assert gesture.move(60+100*x,40)==HourGesture.VERTICAL;
  }
 }
 static void reject(File dir,byte[] bytes)throws Exception{
  int before=dir.list().length;
  try{PresetPack.read(new ByteArrayInputStream(bytes),dir,f->{throw new IOException();});throw new AssertionError();}
  catch(IOException expected){}
  assert before==dir.list().length;
 }
 static void packs()throws Exception{
  File dir=Files.createTempDirectory("pxl-pack").toFile();
  File png=new File(dir,"input.png");
  byte[] image=Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
  Files.write(png.toPath(),image);
  Map<String,Object> settings=new HashMap<>();
  settings.put("nick","private");settings.put("city","private");settings.put("widgetStyle",2);
  settings.put("tint",0xffffa430);
  EffectPreset first=EffectPreset.capture(dir,"Дождь",settings,null);first.save(null);
  settings.put("mode",7);
  EffectPreset second=EffectPreset.capture(dir,"Звёзды",settings,null);second.save(png);
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  PresetPack.write(Arrays.asList(first,second),buf);
  byte[] pack=buf.toByteArray();
  reject(dir,pack);reject(dir,Arrays.copyOf(pack,pack.length-10));reject(dir,new byte[0]);
  for(String name:new String[]{"../image","preset-2.pxl","preset-3.pxl"}){
   ByteArrayOutputStream bad=new ByteArrayOutputStream();
   try(ZipOutputStream zip=new ZipOutputStream(bad)){
    zip.putNextEntry(new ZipEntry("preset-1.pxl"));Files.copy(first.path.toPath(),zip);zip.closeEntry();
    zip.putNextEntry(new ZipEntry(name));zip.write(name.equals("preset-3.pxl")?new byte[400000]:new byte[10]);zip.closeEntry();
   }
   reject(dir,bad.toByteArray());
  }
  assert PresetPack.read(new ByteArrayInputStream(pack),dir,f->{assert Arrays.equals(image,Files.readAllBytes(f.toPath()));})==2;
  ByteArrayOutputStream single=new ByteArrayOutputStream();
  PresetPack.write(Collections.singletonList(first),single);
  assert PresetPack.read(new ByteArrayInputStream(single.toByteArray()),dir,f->{throw new AssertionError();})==1;
  Set<String> names=new HashSet<>();
  for(File f:dir.listFiles((d,n)->n.endsWith(".pxl"))){
   EffectPreset saved=EffectPreset.read(f);assert names.add(saved.name);
   assert !saved.settings.containsKey("city")&&!saved.settings.containsKey("nick")&&!saved.settings.containsKey("widgetStyle");
   assert saved.number("tint")==0xffffa430;
   if(saved.name.equals("Звёзды (2)")){
    saved.restoreSprite(png);assert Arrays.equals(image,Files.readAllBytes(png.toPath()));
   }
  }
  assert names.containsAll(Arrays.asList("Звёзды","Звёзды (2)","Дождь","Дождь (2)","Дождь (3)"));
  for(File f:dir.listFiles())assert f.delete();
  assert dir.delete();
 }
 public static void main(String[] args)throws Exception{
  gestures();cities();packs();
  System.out.println("PASS: swipe direction, city cache switching and removal, single and multi-pack, image, duplicate names, rollback");
 }
}
