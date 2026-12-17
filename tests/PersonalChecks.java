package winter.flurry;
import java.io.*;
import java.util.*;
import java.nio.file.*;

public final class PersonalChecks {
 public static void main(String[] args)throws Exception{
  for(int h=0;h<24;h++){
   assert Greeting.line(false,"Ник",h).isEmpty();
   assert Greeting.line(true,"   ",h).isEmpty();
   String sample=h<=4||h==23?"Доброй ночи":h<=11?"Доброе утро":h<=17?"Добрый день":"Добрый вечер";
   assert Greeting.line(true,"  Саша ",h).equals(sample+", Саша!");
  }
  File dir=Files.createTempDirectory("pxl-preset-tests").toFile();
  File img=new File(dir,"source");
  byte[] first={1,2,3,7},second={2,3,4,8};
  Files.write(img.toPath(),first);
  Map<String,Object> input=new HashMap<>();
  input.put("nick","Ник");input.put("city","Новосибирск");input.put("enabled",true);
  input.put("clear",3);input.put("expandWidget",true);
  input.put("amount",44);input.put("mode",7);input.put("tint",0xffa4bcfc);
  input.put("speed",115);input.put("growthPct",17);input.put("tilt",false);
  EffectPreset saved=EffectPreset.capture(dir,"  Вьюга / 1  ",input,null);
  saved.save(img);
  assert saved.path.getParentFile().equals(dir);
  Files.write(img.toPath(),second);
  EffectPreset old=EffectPreset.read(saved.path);
  assert old.name.equals("Вьюга / 1");
  assert old.settings.equals(saved.settings);
  for(String key:new String[]{"city","nick","enabled","clear","expandWidget"})
   assert !old.settings.containsKey(key);
  assert old.number("growthPct")==17&&old.number("tint")==0xffa4bcfc&&!old.flag("tilt");
  assert old.number("size")==100&&old.flag("swipe");
  EffectPreset copy=EffectPreset.capture(dir,"Другой",input,null);copy.save(img);
  old.restoreSprite(img);assert Arrays.equals(first,Files.readAllBytes(img.toPath()));
  copy.restoreSprite(img);assert Arrays.equals(second,Files.readAllBytes(img.toPath()));
  EffectPreset fresh=EffectPreset.capture(dir,"Вьюга / 1",Collections.emptyMap(),old);
  fresh.save(img);
  assert fresh.path.equals(saved.path);
  assert EffectPreset.read(saved.path).number("tint")==0;
  assert EffectPreset.read(saved.path).number("mode")==0;
  assert EffectPreset.read(saved.path).number("growthPct")==50;
  boolean rejected=false;
  try{EffectPreset.capture(dir,"X",input,fresh).save(new File(dir,"missing.png"));}catch(IOException ex){rejected=true;}
  assert rejected&&EffectPreset.read(saved.path).name.equals("Вьюга / 1");
  assert copy.path.delete()&&old.path.exists();
  assert old.path.delete()&&img.delete()&&dir.delete();
  System.out.println("PASS: greetings across 24 hours, disabled/empty, presets, local image copies, privacy, replacement, failure recovery, deletion");
 }
}
