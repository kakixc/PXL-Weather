package winter.flurry;

import java.io.*;
import java.util.*;
import java.nio.file.*;

// Only effect controls belong in a preset. Never include a city, weather cache,
// user nickname, service state or the widget launch preference.
final class EffectPreset {
 static final String[] NUMBERS={"mode","amount","size","speed","snowType","shape","response","growthPct"};
 private static final int[] DEFAULTS={0,65,100,100,0,0,SnowTuning.DEFAULT_RESPONSE,SnowTuning.DEFAULT_BUILDUP};
 private static final int[] MIN={0,5,40,30,0,0,0,5},MAX={7,100,300,250,2,2,3,150};
 static final String[] FLAGS={"clouds","eco","tilt","noPile","swipe","helper"};
 private static final boolean[] INITIAL={true,false,true,false,true,true};
 private static final int MAGIC=0x50584c01;
 final File path;
 final String name;
 final Map<String,Object> settings=new LinkedHashMap<>();
 private EffectPreset(File file,String title){path=file;name=title;}
 int number(String key){return (Integer)settings.get(key);}
 boolean flag(String key){return (Boolean)settings.get(key);}
 static EffectPreset capture(File folder,String label,Map<String,?> prefs,EffectPreset replace){
  File file=replace==null?new File(folder,UUID.randomUUID()+".pxl"):replace.path;
  EffectPreset saved=new EffectPreset(file,label.trim());
  for(int j=0;j<NUMBERS.length;j++){
   String key=NUMBERS[j];Object value=prefs.get(key);
   saved.settings.put(key,value==null?DEFAULTS[j]:value);
  }
  for(int j=0;j<FLAGS.length;j++){
   String key=FLAGS[j];Object value=prefs.get(key);
   saved.settings.put(key,value==null?INITIAL[j]:value);
  }
  saved.settings.put("tint",prefs.containsKey("tint")?prefs.get("tint"):0);
  return saved;
 }
 private void validate()throws IOException{
  if(name.isEmpty()||name.length()>32)throw new IOException("name");
  for(int j=0;j<NUMBERS.length;j++){
   int n=number(NUMBERS[j]);
   if(n<MIN[j]||n>MAX[j])throw new IOException(NUMBERS[j]);
  }
 }
 void save(File sprite)throws IOException{
  validate();
  if(number("mode")==7&&(!sprite.isFile()||sprite.length()==0))throw new IOException("image");
  Files.createDirectories(path.getParentFile().toPath());
  File temp=File.createTempFile("pxl",".tmp",path.getParentFile());
  try{
   try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(temp)))){
    out.writeInt(MAGIC);out.writeUTF(name);
    for(String k:NUMBERS)out.writeInt(number(k));
    for(String k:FLAGS)out.writeBoolean(flag(k));
    out.writeInt(number("tint"));
    if(number("mode")==7)Files.copy(sprite.toPath(),out);
   }
   Files.move(temp.toPath(),path.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{temp.delete();}
 }
 private static EffectPreset header(DataInputStream in,File file)throws IOException{
  if(in.readInt()!=MAGIC)throw new IOException("format");
  EffectPreset entry=new EffectPreset(file,in.readUTF());
  for(String k:NUMBERS)entry.settings.put(k,in.readInt());
  for(String k:FLAGS)entry.settings.put(k,in.readBoolean());
  entry.settings.put("tint",in.readInt());entry.validate();
  return entry;
 }
 static EffectPreset read(File file)throws IOException{
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(file)))){
   return header(in,file);
  }
 }
 void restoreSprite(File sprite)throws IOException{
  if(number("mode")!=7)return;
  File temp=File.createTempFile("image",".tmp",sprite.getParentFile());
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(path)))){
   header(in,path);
   if(Files.copy(in,temp.toPath(),StandardCopyOption.REPLACE_EXISTING)==0)throw new IOException("image");
   Files.move(temp.toPath(),sprite.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{temp.delete();}
 }
}
