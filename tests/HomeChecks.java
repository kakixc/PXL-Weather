package winter.flurry;
import java.time.*;
public final class HomeChecks {
 public static void main(String[] args){
  assert Language.country("Новосибирск, RU").equals("RU");
  assert Language.country("Washington, D.C., US").equals("US");
  assert !Language.english(Language.CITY,"RU","en");
  assert Language.english(Language.CITY,"US","ru");
  assert !Language.english(Language.CITY,"CA","ru");
  assert Language.english(Language.CITY,"CA","en");
  assert Language.english(Language.DEVICE,"RU","en");
  assert !Language.english(Language.RU,"US","en");
  assert Language.english(Language.EN,"RU","ru");
  assert Greeting.line(true,"PXL",14,true).equals("Good afternoon, PXL!");
  assert Greeting.line(true,"PXL",14,false).equals("Добрый день, PXL!");
  assert RainWindow.when("2026-12-15","2026-12-16T05:00",16,true).equals("tomorrow at 05:00");
  int[] chance=new int[24];chance[1]=6;chance[23]=4;
  assert RainWindow.peak(chance)==1;
  chance[22]=-1;assert RainWindow.peak(chance)==-1;
  SunTimes nova=SunTimes.parse("2026-12-15T09:46","2026-12-15T16:59","Asia/Novosibirsk",0);
  assert nova.length(false).equals("7 ч 13 мин");
  assert nova.length(true).equals("7h 13m");
  assert nova.position(Instant.parse("2026-12-15T02:46:00Z"))==0;
  assert nova.position(Instant.parse("2026-12-15T09:59:00Z"))==1;
  assert nova.position(Instant.parse("2026-12-15T02:45:00Z"))<0;
  assert nova.position(Instant.parse("2026-12-15T10:00:00Z"))>1;
  assert SunTimes.parse("","", "Europe/London",0)==null;
  assert SunTimes.clock("").equals("—");
  for(int viewport:new int[]{240,320,500,700}){
   int total=24*70;
   assert HourRange.target(0,viewport,total)==0;
   assert HourRange.target(1,viewport,total)==total-viewport;
   for(int i=0;i<24;i++){
    int x=HourRange.target(i/23f,viewport,total);
    assert HourRange.strength(i,x,viewport,total)>.99f;
   }
  }
  System.out.println("PASS: language preferences, day and night, sunrise, sunset, precipitation and hour selection");
 }
}
