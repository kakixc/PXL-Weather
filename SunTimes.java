package winter.flurry;

import java.time.*;
import java.util.Locale;

final class SunTimes {
 final ZonedDateTime rise,set;
 final long minutes;
 private SunTimes(ZonedDateTime rise,ZonedDateTime set){
  this.rise=rise;this.set=set;minutes=Duration.between(rise,set).toMinutes();
 }
 static SunTimes parse(String a,String b,String zone,int offset){
  try{
   ZoneId z;
   try{z=ZoneId.of(zone);}catch(DateTimeException e){z=ZoneOffset.ofTotalSeconds(offset);}
   ZonedDateTime start=LocalDateTime.parse(a).atZone(z),end=LocalDateTime.parse(b).atZone(z);
   if(!start.isBefore(end)||Duration.between(start,end).toMinutes()<=0)return null;
   return new SunTimes(start,end);
  }catch(DateTimeException|NullPointerException e){return null;}
 }
 double position(Instant now){
  long elapsed=Duration.between(rise.toInstant(),now).getSeconds();
  return elapsed/(double)Duration.between(rise,set).getSeconds();
 }
 String length(boolean en){return String.format(Locale.ROOT,en?"%dh %02dm":"%d ч %02d мин",minutes/60,minutes%60);}
 static String clock(String value){
  try{return LocalDateTime.parse(value).toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT));}
  catch(DateTimeException|NullPointerException e){return "—";}
 }
}
