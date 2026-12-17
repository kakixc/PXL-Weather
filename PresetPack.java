package winter.flurry;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;

final class PresetPack {
 static final int LIMIT=100;
 private static final int ENTRY=384*1024;
 interface ImageCheck { void normalize(File png)throws IOException; }

 static void write(List<EffectPreset> chosen,OutputStream target)throws IOException{
  if(target==null||chosen.isEmpty()||chosen.size()>LIMIT)throw new IOException("selection");
  try(ZipOutputStream zip=new ZipOutputStream(new BufferedOutputStream(target))){
   int id=0;
   for(EffectPreset item:chosen){
    if(item.path.length()>ENTRY)throw new IOException("size");
    zip.putNextEntry(new ZipEntry("preset-"+(++id)+".pxl"));
    Files.copy(item.path.toPath(),zip);
    zip.closeEntry();
   }
  }
 }
 static String unique(Set<String> names,String base){
  String name=base;
  for(int n=2;!names.add(name);n++){
   String tail=" ("+n+")";
   int cut=Math.min(base.length(),32-tail.length());
   if(Character.isHighSurrogate(base.charAt(cut-1)))cut--;
   name=base.substring(0,cut).trim()+tail;
  }
  return name;
 }
 private static long copy(InputStream input,File to,int limit)throws IOException{
  CRC32 crc=new CRC32();
  try(OutputStream out=new BufferedOutputStream(new FileOutputStream(to))){
   byte[] buffer=new byte[16384];int n;
   while((n=input.read(buffer))!=-1){
    if((limit-=n)<0)throw new IOException("size");
    crc.update(buffer,0,n);out.write(buffer,0,n);
   }
  }
  return crc.getValue();
 }
 // Staging is private. No path supplied by a ZIP file ever becomes a filesystem path.
 static synchronized int read(InputStream input,File directory,ImageCheck check)throws IOException{
  if(input==null)throw new IOException("input");
  Files.createDirectories(directory.toPath());
  Set<String> names=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
  File[] previous=directory.listFiles((dir,n)->n.endsWith(".pxl"));
  if(previous==null)throw new IOException("directory");
  for(File f:previous)try{names.add(EffectPreset.read(f).name);}catch(IOException ignored){}
  File stage=Files.createTempDirectory(directory.toPath(),"incoming").toFile();
  File archive=new File(stage,"pack.zip"),raw=new File(stage,"entry"),png=new File(stage,"sprite.png");
  List<File> ready=new ArrayList<>(),added=new ArrayList<>();
  boolean success=false;
  try{
   copy(input,archive,(ENTRY+1024)*LIMIT);
   try(ZipFile zip=new ZipFile(archive)){
    if(zip.size()<1||zip.size()>LIMIT)throw new IOException("count");
    Enumeration<? extends ZipEntry> files=zip.entries();
    Set<String> entries=new HashSet<>();
    while(files.hasMoreElements()){
     ZipEntry z=files.nextElement();
     if(!z.getName().matches("preset-[1-9][0-9]{0,2}\\.pxl")||!entries.add(z.getName())||
        z.getSize()<1||z.getSize()>ENTRY)throw new IOException("entry");
     try(InputStream in=zip.getInputStream(z)){
      if(copy(in,raw,ENTRY)!=z.getCrc()||raw.length()!=z.getSize())throw new IOException("checksum");
     }
     EffectPreset preset=EffectPreset.read(raw);
     String name=preset.name.trim();
     if(name.isEmpty()||name.matches("(?s).*\\p{Cc}.*"))throw new IOException("name");
     if(preset.number("mode")==7){
      preset.restoreSprite(png);check.normalize(png);
     }
     EffectPreset safe=EffectPreset.capture(stage,unique(names,name),preset.settings,null);
     safe.save(png);
     ready.add(safe.path);
    }
   }
   for(File file:ready){
    File dest=new File(directory,file.getName());
    Files.move(file.toPath(),dest.toPath());
    added.add(dest);
   }
   success=true;
   return added.size();
  }finally{
   if(!success)for(File f:added)f.delete();
   File[] leftovers=stage.listFiles();
   if(leftovers!=null)for(File f:leftovers)f.delete();
   stage.delete();
  }
 }
}
