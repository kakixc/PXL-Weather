package winter.flurry;
import android.content.*;
import android.content.res.*;
import android.os.LocaleList;
import java.util.Locale;
final class Words {
 static boolean english(Context c,String country){
  int mode=c.getSharedPreferences("personal",0).getInt("language",Language.RU);
  return Language.english(mode,country,Locale.getDefault().getLanguage());
 }
 static boolean english(Context c){
  SharedPreferences p=Tile.prefs(c);
  return english(c,p.getString("country",Language.country(p.getString("name",""))));
 }
 static Resources localized(Context c,boolean en){
  Configuration config=new Configuration(c.getResources().getConfiguration());
  config.setLocales(new LocaleList(en?Locale.ENGLISH:new Locale("ru")));
  return c.createConfigurationContext(config).getResources();
 }
 static String text(Context c,int id){return localized(c,english(c)).getString(id);}
}
