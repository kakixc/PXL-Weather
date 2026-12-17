package winter.flurry;

final class Greeting {
 static String line(boolean enabled,String nick,int hour){
  return line(enabled,nick,hour,false);
 }
 static String line(boolean enabled,String nick,int hour,boolean en){
  nick=nick.trim();
  if(!enabled||nick.isEmpty())return "";
  String hello=hour<5||hour>=23?"Доброй ночи":hour<12?"Доброе утро":hour<18?"Добрый день":"Добрый вечер";
  if(en)hello=hour<5||hour>=23?"Good night":hour<12?"Good morning":hour<18?"Good afternoon":"Good evening";
  return hello+", "+nick+"!";
 }
}
