package winter.flurry;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.widget.*;
import java.net.*;
import java.io.*;
import org.json.*;
import java.util.Map;

public class Tile extends AppWidgetProvider {
 static final String OPEN="winter.flurry.OPEN_FORECAST";
 @Override public void onReceive(Context c,Intent intent){
  if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction()))show(c);
  else super.onReceive(c,intent);
 }
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("pxl",0);}
 static JSONObject read(String url)throws Exception{
  URLConnection u=new URL(url).openConnection();
  u.setReadTimeout(4500);u.setConnectTimeout(3500);
  try(BufferedReader r=new BufferedReader(new InputStreamReader(u.getInputStream(),"UTF-8"))){
   StringBuilder b=new StringBuilder();String s;
   while((s=r.readLine())!=null)b.append(s);
   return new JSONObject(b.toString());
  }
 }
 static synchronized void refreshSaved(Context c,String name)throws Exception{
  if(name.equals(prefs(c).getString("city","")))fetch(c,name);
 }
 static String coordinates(JSONObject g)throws Exception{
  return "latitude="+g.getDouble("latitude")+"&longitude="+g.getDouble("longitude");
 }
 static boolean translate(Context c,String city,boolean english)throws Exception{
  SharedPreferences p=prefs(c);
  String coords=p.getString("coords","");
  String key=english?"cityEn":"cityRu";
  if(coords.isEmpty()||p.contains(key)||!city.equals(p.getString("city","")))return false;
  JSONArray hits=read("https://geocoding-api.open-meteo.com/v1/search?count=10&language="+(english?"en":"ru")+"&name="+URLEncoder.encode(city,"UTF-8")).optJSONArray("results");
  if(hits==null)return false;
  for(int j=0;j<hits.length();j++){
   JSONObject entry=hits.getJSONObject(j);
   if(!coords.equals(coordinates(entry)))continue;
   synchronized(CityIndex.class){
    if(!coords.equals(p.getString("coords",""))||!city.equals(p.getString("city","")))return false;
    p.edit().putString(key,entry.getString("name")+", "+entry.optString("country_code")).apply();
   }
   return true;
  }
  return false;
 }
 static void write(SharedPreferences.Editor editor,Map<String,Object> changes){
  for(Map.Entry<String,Object> e:changes.entrySet()){
   Object v=e.getValue();String k=e.getKey();
   if(v==null)editor.remove(k);
   else if(v instanceof Integer)editor.putInt(k,(Integer)v);
   else if(v instanceof Long)editor.putLong(k,(Long)v);
   else if(v instanceof Boolean)editor.putBoolean(k,(Boolean)v);
   else if(v instanceof Float)editor.putFloat(k,(Float)v);
   else editor.putString(k,(String)v);
  }
 }
 static boolean switchSaved(Context c,String id,boolean delete){
  boolean en=Words.english(c);
  synchronized(CityIndex.class){
   SharedPreferences p=prefs(c);Map<String,?> state=p.getAll();
   if(!CityIndex.all(state).contains(id))return false;
   SharedPreferences.Editor edit=p.edit();
   write(edit,delete?CityIndex.remove(state,id):CityIndex.select(state,id,false));
   edit.apply();
  }
  if(en!=Words.english(c))Storm.updateLanguage();
  show(c);return true;
 }
 static synchronized void fetch(Context c,String city)throws Exception{
  // A refresh is never an instruction to switch back to another place.
  SharedPreferences p=prefs(c);
  if(city.isEmpty()||!city.equals(p.getString("city","")))return;
  fetchAt(c,city,null,Words.english(c));
 }
 static void fetchAt(Context c,String city,JSONObject place,boolean en)throws Exception{
  SharedPreferences p=prefs(c);
  boolean different=place!=null;
  String coords=different?coordinates(place):p.getString("coords","");
  String name=different?place.getString("name"):p.getString("name",city);
  String country=different?place.optString("country_code"):p.getString("country",Language.country(name));
  if(different&&!country.isEmpty())name+=", "+country;
  if(coords.isEmpty())throw new IllegalArgumentException();
  JSONObject data=read("https://api.open-meteo.com/v1/forecast?"+coords+"&timezone=auto&forecast_days=7&current=temperature_2m,weather_code,wind_speed_10m,wind_direction_10m,relative_humidity_2m,apparent_temperature,is_day&hourly=relative_humidity_2m,wind_speed_10m,temperature_2m,weather_code,precipitation_probability&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset");
  JSONObject j=data.getJSONObject("current");
  int code=j.getInt("weather_code");
  boolean snow=code>=71&&code<=77||code==85||code==86;
  String label=snow?"Снег":code==0?"Ясно":code<=3?"Облачно":code<=48?"Туман":code>=95?"Гроза":"Дождь";
  boolean wasEnglish=Words.english(c);
  synchronized(CityIndex.class){
   if(!different&&!coords.equals(p.getString("coords","")))return;
   SharedPreferences.Editor save=p.edit();
   if(different){
    write(save,CityIndex.select(p.getAll(),coords,false));
    save.putString(en?"cityEn":"cityRu",name).putString("region",place.optString("admin1",""));
   }
  save.putString("country",country).putString("forecast",data.toString()).putString("name",name).putString("city",city).putString("coords",coords)
   .putString("temp",Math.round(j.getDouble("temperature_2m"))+"°").putString("label",label)
   .putFloat("wind",(float)(-j.getDouble("wind_speed_10m")*Math.sin(Math.toRadians(j.getDouble("wind_direction_10m")))))
   .putInt("skyCode",code).putBoolean("daylight",j.optInt("is_day")==1).putInt("snow",snow?(code==75||code==86?3:code==73?2:1):0).putLong("time",System.currentTimeMillis()).apply();
  }
  if(wasEnglish!=Words.english(c))new android.os.Handler(android.os.Looper.getMainLooper()).post(Storm::updateLanguage);
  show(c);
 }

 static void centered(Canvas canvas,Paint paint,String text,float x,float y){
  Rect ink=new Rect();
  paint.getTextBounds(text,0,text.length(),ink);
  canvas.drawText(text,x-ink.exactCenterX(),y-ink.exactCenterY(),paint);
 }
 static Bitmap styled(Context context,SharedPreferences p,boolean compact,boolean keyguard){
  int style=p.getInt("widgetStyle",0);
  if(style==0)return keyguard?lock(context,p,compact):glass(context,p,compact);
  boolean material=style==2, dynamic=android.os.Build.VERSION.SDK_INT>=31;
  int surface=0xff101012,badge=0xffff3830,ink=Color.WHITE;
  if(material){
   surface=dynamic?context.getColor(android.R.color.system_accent1_100):0xffddd7ff;
   badge=dynamic?context.getColor(android.R.color.system_accent1_200):0xffc4b8ff;
   ink=dynamic?context.getColor(android.R.color.system_accent1_900):0xff201b33;
  }
  int w=compact?300:keyguard?440:774;
  boolean stack=compact||keyguard;
  float corner=material&&!stack?150:stack?78:98;
  Bitmap b=Bitmap.createBitmap(w,300,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(b);Paint q=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
  q.setColor(surface);c.drawRoundRect(0,0,w,300,corner,corner,q);
  float x=stack?w/2f:615,y=stack?82:150;
  q.setColor(badge);c.drawCircle(x,y,stack?65:119,q);
  q.setColor(ink);q.setTypeface(context.getResources().getFont(R.font.sky));
  q.setTextSize(stack?88:151);
  centered(c,q,Sky.weather(p.getInt("skyCode",71),p.getBoolean("daylight",true)),x,y);
  String t=p.getString("temp","—°");
  q.setTypeface(material?Typeface.create("sans-serif-medium",Typeface.NORMAL):context.getResources().getFont(R.font.pxl));
  q.setTextSize(stack?(material?126:109):(material?170:144));
  float limit=stack?w-46:398;
  if(q.measureText(t)>limit)q.setTextSize(q.getTextSize()*limit/q.measureText(t));
  centered(c,q,t,stack?w/2f:229,stack?219:150);
  return b;
 }
 static Bitmap glass(Context context,SharedPreferences p,boolean compact){
  int w=compact?300:774;
  Bitmap b=Bitmap.createBitmap(w,300,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(b);Paint q=new Paint(3);
  RectF box=new RectF(2,2,w-2,298);
  q.setShader(new LinearGradient(0,0,w,300,new int[]{0x88ffffff,0x55424052,0x77ffd586,0x666d4c50},null,Shader.TileMode.CLAMP));
  c.drawRoundRect(box,98,98,q);
  q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(4);
  q.setShader(new LinearGradient(0,0,w,180,new int[]{0xeaffffff,0x35ffffff,0xfaffffff,0x55ffffff},null,Shader.TileMode.CLAMP));
  c.drawRoundRect(box,98,98,q);
  q.setShader(null);q.setColor(-1);q.setStyle(Paint.Style.FILL);
  q.setShadowLayer(7,0,3,0x50000000);
  String t=p.getString("temp","—°");
  q.setTypeface(context.getResources().getFont(R.font.pxl));
  q.setTextSize(compact?106:144);
  float limit=compact?254:398;
  if(q.measureText(t)>limit)q.setTextSize(q.getTextSize()*limit/q.measureText(t));
  centered(c,q,t,compact?150:229,compact?219:150);
  q.setTypeface(context.getResources().getFont(R.font.sky));q.setTextSize(compact?120:174);
  centered(c,q,Sky.weather(p.getInt("skyCode",71),p.getBoolean("daylight",true)),compact?150:615,compact?84:150);
  return b;
 }
 static Bitmap lock(Context c,SharedPreferences p,boolean compact){
  int w=compact?300:440;
  Bitmap b=Bitmap.createBitmap(w,300,Bitmap.Config.ARGB_8888);
  Canvas canvas=new Canvas(b);Paint q=new Paint(Paint.ANTI_ALIAS_FLAG);
  q.setColor(0xd9151517);canvas.drawRoundRect(3,3,w-3,297,63,63,q);
  q.setColor(android.os.Build.VERSION.SDK_INT>=31?c.getColor(android.R.color.system_accent1_100):0xffff7169);
  q.setTextAlign(Paint.Align.CENTER);q.setTextSize(34);q.setTypeface(Typeface.MONOSPACE);
  q.setTypeface(c.getResources().getFont(R.font.sky));q.setTextSize(74);
  canvas.drawText(Sky.weather(p.getInt("skyCode",71),p.getBoolean("daylight",true)),w/2f,92,q);
  String t=p.getString("temp","—°");
  q.setTypeface(c.getResources().getFont(R.font.pxl));q.setTextSize(151);
  if(q.measureText(t)>w-44)q.setTextSize(151*(w-44)/q.measureText(t));
  q.setColor(-1);canvas.drawText(t,w/2f,180-(q.ascent()+q.descent())/2,q);return b;
 }
 static void show(Context c){
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  for(int id:manager.getAppWidgetIds(new ComponentName(c,Tile.class)))render(c,manager,id,manager.getAppWidgetOptions(id));
 }
 public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle options){render(c,m,id,options);}
 static void render(Context c,AppWidgetManager m,int id,android.os.Bundle options){
  int width=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,180);

  boolean keyguard=options.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY)==android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD;
  boolean compact=width>0&&width<105;
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.tile);
  v.setImageViewBitmap(android.R.id.background,styled(c,prefs(c),compact,keyguard));
  if(prefs(c).getBoolean("expandWidget",false)&&!prefs(c).getBoolean("eco",false)){
  // RemoteViews fills in the clicked view's source bounds. Keep the destination explicit and private.
  Intent open=new Intent(c,WidgetForecast.class).setAction(OPEN)
   .putExtra("compact",compact).putExtra("lock",keyguard)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|
             Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  int mutable=android.os.Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0;
  v.setOnClickPendingIntent(android.R.id.background,PendingIntent.getActivity(c,id,open,mutable|PendingIntent.FLAG_UPDATE_CURRENT));
  }else v.setOnClickPendingIntent(android.R.id.background,PendingIntent.getActivity(c,id,new Intent(c,Main.class).setAction(OPEN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
  m.updateAppWidget(id,v);
 }
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  show(c);String city=prefs(c).getString("city","");
  if(city.isEmpty()||System.currentTimeMillis()-prefs(c).getLong("time",0)<600000)return;
  PendingResult result=goAsync();
  new Thread(()->{try{refreshSaved(c,city);}catch(Exception ignored){}finally{result.finish();}}).start();
 }
}
