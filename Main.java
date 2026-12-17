package winter.flurry;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Main extends Screen {
 TextView dots(String value,int size){
  TextView t=label(value,size);
  t.setTypeface(getResources().getFont(R.font.pxl));
  t.setIncludeFontPadding(false);
  return t;
 }
 boolean busy;
 TextView message;
 long rendered=-1;
 String city(){return p.getString("city","");}
 LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setGravity(17);return r;}
 void cell(LinearLayout r,View v,float weight){r.addView(v,new LinearLayout.LayoutParams(0,-2,weight));}
 String condition(int code){
  if(code==0)return tr(R.string.pxl_clear);
  if(code==1)return tr(R.string.pxl_mostly_clear);
  if(code==2)return tr(R.string.pxl_partly_cloudy);
  if(code==3)return tr(R.string.pxl_overcast);
  if(code<=48)return tr(R.string.pxl_fog);
  if(code<=57)return tr(R.string.pxl_drizzle);
  if(code<=67)return tr(R.string.pxl_rain);
  if(code<=77||code==85||code==86)return tr(R.string.pxl_snow);
  if(code==96||code==99)return tr(R.string.pxl_thunderstorm_with_hail);
  return code>=95?tr(R.string.pxl_thunderstorm):tr(R.string.pxl_showers);
 }
 TextView glyph(String s,int size,String name){
  TextView v=label(s,size);v.setTypeface(getResources().getFont(R.font.sky));
  v.setIncludeFontPadding(false);v.setContentDescription(name);v.setSingleLine();
  v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,size);return v;
 }
 TextView weather(int code,boolean lit,int size){
  return glyph(Sky.weather(code,lit),size,condition(code));
 }
 void bounce(View v){
  v.animate().cancel();v.setScaleX(.9f);v.setScaleY(.9f);
  v.animate().scaleX(1).scaleY(1).setDuration(290).setInterpolator(new android.view.animation.OvershootInterpolator(1.7f)).start();
 }
 void metric(LinearLayout stats,String title,String value,int id){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setGravity(17);box.setBackground(round(0xff19191b,22));
  TextView icon=glyph(Sky.glyph(id),24,title);box.addView(icon,-1,dp(32));
  TextView name=label(title,12);name.setTypeface(Typeface.MONOSPACE);name.setTextColor(0xffbababe);
  box.addView(name);box.addView(label(value,16));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(2),0,dp(2),0);stats.addView(box,lp);
 }
 void expand(TextView view,String text){
  boolean close=view.getVisibility()==View.VISIBLE&&text.contentEquals(view.getText());
  android.transition.AutoTransition transition=new android.transition.AutoTransition();
  transition.setDuration(125);android.transition.TransitionManager.beginDelayedTransition(body,transition);
  view.setText(text);view.setVisibility(close?View.GONE:View.VISIBLE);
 }
 TextView panel(){
  TextView v=label("",15);v.setBackground(round(0xff242426,22));v.setPadding(dp(10),dp(15),dp(10),dp(15));
  v.setLineSpacing(dp(4),1);v.setVisibility(View.GONE);add(v,-1,6);return v;
 }
 String wind(JSONObject hour,int i){
  JSONArray speeds=hour.optJSONArray("wind_speed_10m");
  if(speeds==null||Double.isNaN(speeds.optDouble(i)))return "";
  return tr(R.string.pxl_nwind)+Math.round(speeds.optDouble(i)/3.6)+tr(R.string.pxl_m_s_humidity)+val(hour,"relative_humidity_2m",i,"%");
 }
 String val(JSONObject data,String key,int i,String unit){
  double n=data.optJSONArray(key).optDouble(i);
  return Double.isNaN(n)?"—":Math.round(n)+unit;
 }
 String displayedCoords="";
 void select(){startActivity(new Intent(this,Cities.class));}
 void load(String name){
  if(busy){toast(tr(R.string.pxl_please_wait_for_the_update));return;}
  if(name.isEmpty()){select();return;}
  busy=true;
  String coords=displayedCoords;
  CharSequence previous=message.getText();
  message.setText(tr(R.string.pxl_updating_forecast));
  new Thread(()->{
   boolean failed=false;
   try{Tile.fetch(getApplicationContext(),name);}
   catch(Exception e){failed=true;}
   boolean error=failed;
   runOnUiThread(()->{
    busy=false;
    if(isDestroyed()||isFinishing())return;
    if(!coords.equals(p.getString("coords",""))){
     if(started){
      render();requestLocalizedName();
      if(!city().isEmpty()&&System.currentTimeMillis()-rendered>900000)load(city());
     }
     return;
    }
    if(!error){render();requestLocalizedName();return;}
    if(p.contains("forecast")&&previous.length()>0){
     message.setText(previous);
     if(started)toast(tr(R.string.pxl_could_not_update_the_forecast_check_you));
    }else message.setText(tr(R.string.pxl_could_not_update_the_forecast_check_you));
   });
  }).start();
 }
 @Override void install(ScrollView scroll){
  FrameLayout layers=new FrameLayout(this);
  layers.addView(scroll,-1,-1);
  addSky(layers);
  setContentView(layers);
 }
 void addSky(FrameLayout layers){
  Flakes sky=new Flakes(this,false);
  sky.indoor=true;sky.setAlpha(.51f);
  sky.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  layers.addView(sky,-1,-1);
 }
 boolean fromTile;
 View overview,metrics,hours;
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  fromTile=state==null&&Tile.OPEN.equals(getIntent().getAction());
 }
 @Override protected void onNewIntent(Intent intent){
  super.onNewIntent(intent);
  setIntent(intent);
  fromTile=Tile.OPEN.equals(intent.getAction());
 }
 void settle(View target,int delay,int distance,float scale){
  if(target==null)return;
  target.animate().cancel();
  target.setAlpha(.64f);
  target.setTranslationY(dp(distance));
  target.setScaleX(scale);target.setScaleY(scale);
  target.animate().alpha(1).translationY(0).scaleX(1).scaleY(1)
   .setStartDelay(delay).setDuration(310)
   .setInterpolator(new android.view.animation.PathInterpolator(.18f,.76f,.24f,1f)).start();
 }
 void openForecast(){
  ((ScrollView)body.getParent()).scrollTo(0,0);
  if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
  settle(overview,0,9,.955f);
  settle(metrics,35,14,.98f);
  settle(hours,65,20,1f);
 }
 boolean compact;
 LinearLayout headerText;
 void compactHeader(){
  LinearLayout header=row();
  headerText=new LinearLayout(this);
  headerText.setOrientation(LinearLayout.VERTICAL);headerText.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  headerText.setMinimumHeight(dp(52));
  String full=displayName();
  TextView location=label(full.replaceFirst(", [A-Z]{2}$",""),22);
  location.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  location.setSingleLine();location.setEllipsize(android.text.TextUtils.TruncateAt.END);
  location.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  location.setCompoundDrawablesRelativeWithIntrinsicBounds(0,0,R.drawable.dropdown,0);
  location.setCompoundDrawablePadding(dp(6));
  headerText.addView(location,-2,-2);
  headerText.setOnClickListener(v->select());location.setContentDescription(tr(R.string.pxl_select_city)+full);
  message.setGravity(Gravity.START);message.setTextSize(12);message.setTextColor(0xffa4a4ab);
  message.setPadding(0,dp(3),0,0);headerText.addView(message,-1,-2);
  cell(header,headerText,1);
  TextView reload=glyph(Sky.glyph(11),23,tr(R.string.pxl_refresh_forecast));
  reload.setTooltipText(tr(R.string.pxl_refresh_forecast));
  reload.setOnClickListener(v->{
   if(!busy){v.setRotation(0);v.animate().rotation(360).setDuration(530).start();load(city());}
  });
  header.addView(reload,dp(48),dp(48));
  ImageButton config=new ImageButton(this);
  config.setImageResource(R.drawable.tune);config.setBackground(round(0xff202023,24));
  config.setContentDescription(tr(R.string.pxl_settings_alt));config.setTooltipText(tr(R.string.pxl_settings_alt));
  config.setOnClickListener(v->startActivity(new Intent(this,Options.class)));
  header.addView(config,dp(48),dp(48));
  add(header,-1,0);
 }
 void compactMetric(LinearLayout stats,String title,String value){
  if(stats.getChildCount()>0){
   View divider=new View(this);divider.setBackgroundColor(0xff37373a);
   stats.addView(divider,dp(1),dp(28));
  }
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setGravity(Gravity.CENTER);
  TextView caption=label(title,12);caption.setTextColor(0xffb5b5bc);
  caption.setSingleLine();caption.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,2);
  TextView number=label(value,17);number.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  box.addView(caption,-1,dp(21));box.addView(number,-1,-2);cell(stats,box,1);
 }
 void sunlight(JSONObject data,JSONObject day,String stamp){
  String a=day.optJSONArray("sunrise").optString(0,"");
  String b=day.optJSONArray("sunset").optString(0,"");
  SunTimes times=SunTimes.parse(a,b,data.optString("timezone",""),data.optInt("utc_offset_seconds",0));
  section(tr(R.string.pxl_sun)+stamp.substring(8,10)+"."+stamp.substring(5,7));
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);
  card.setPadding(dp(6),dp(12),dp(6),dp(16));card.setBackground(round(0xff19191b,26));
  if(times!=null)card.addView(new SunArc(this,times),-1,dp(76));
  LinearLayout labels=row();
  String[] names={tr(R.string.pxl_sunrise),tr(R.string.pxl_day_length),tr(R.string.pxl_sunset)};
  String[] values={SunTimes.clock(a),times==null?"—":times.length(english),SunTimes.clock(b)};
  for(int j=0;j<3;j++){
   LinearLayout item=new LinearLayout(this);item.setOrientation(1);
   TextView caption=label(names[j],12);caption.setTextColor(0xffacacb3);
   caption.setSingleLine();caption.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,2);
   item.addView(caption,-1,dp(23));
   TextView time=label(values[j],j==1?15:18);time.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
   time.setSingleLine();time.setAutoSizeTextTypeUniformWithConfiguration(10,j==1?15:18,1,2);
   item.addView(time,-1,dp(26));cell(labels,item,1);
  }
  card.addView(labels,-1,-2);add(card,-1,12);
 }
 TextView welcome;
 private final Runnable clockTick=this::syncWelcome;
 private void syncWelcome(){
  body.removeCallbacks(clockTick);
  String line=Greeting.line(personal.getBoolean("enabled",false),personal.getString("nick",""),LocalTime.now().getHour(),english);
  if(line.isEmpty()){
   if(welcome!=null){((ViewGroup)welcome.getParent()).removeView(welcome);welcome=null;}
   return;
  }
  if(welcome==null){
   welcome=label("",22);welcome.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
   welcome.setGravity(Gravity.START);welcome.setMaxLines(2);
   welcome.setEllipsize(android.text.TextUtils.TruncateAt.END);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);
   if(headerText!=null){
    welcome.setTextSize(14);welcome.setTextColor(0xffc7c7cf);
    lp.topMargin=0;lp.bottomMargin=dp(3);headerText.addView(welcome,0,lp);
   }else body.addView(welcome,1,lp);
  }
  if(!line.contentEquals(welcome.getText()))welcome.setText(line);
  if(started)body.postDelayed(clockTick,60000-System.currentTimeMillis()%60000);
 }
 boolean started;
 @Override protected void onPause(){
  started=false;body.removeCallbacks(clockTick);super.onPause();
 }
 @Override protected void onPostResume(){
  super.onPostResume();
  if(!personal.getBoolean("asked",false)&&activeSheet==null)askNick(true,this::syncWelcome);
 }
 protected void onResume(){
  super.onResume();
  started=true;
  if(syncLanguage()||!displayedCoords.equals(p.getString("coords",""))||compact!=personal.getBoolean("compact",true)||rendered!=p.getLong("time",0)||rendered>0&&System.currentTimeMillis()-rendered>=3600000L)render();
  syncWelcome();
  if(fromTile){fromTile=false;openForecast();}
  requestLocalizedName();
  if(!busy&&!city().isEmpty()&&(!p.contains("forecast")||!p.contains("skyCode")||System.currentTimeMillis()-rendered>900000))load(city());
 }
 private String attempted="";
 void requestLocalizedName(){
  String key=english?"cityEn":"cityRu";
  String selected=city();
  if(!p.contains("cityRu")&&!p.contains("cityEn")&&!selected.isEmpty()){
   // Older versions only cached Russian place names.
   p.edit().putString("cityRu",p.getString("name",selected)).apply();
  }
  String identity=p.getString("coords","")+":"+key;
  if(selected.isEmpty()||p.contains(key)||attempted.equals(identity))return;
  attempted=identity;
  boolean en=english;
  new Thread(()->{
   try{
    if(Tile.translate(getApplicationContext(),selected,en))
     runOnUiThread(()->{if(!isDestroyed()&&english==en&&selected.equals(city()))render();});
   }catch(Exception ignored){}
  }).start();
 }
 void render(){
  syncLanguage();
  displayedCoords=p.getString("coords","");
  rendered=p.getLong("time",0);
  overview=metrics=hours=null;
  body.removeAllViews();welcome=null;headerText=null;
  compact=personal.getBoolean("compact",true);
  message=label("",13);message.setTextColor(0xffc2c2c6);
  if(compact&&!city().isEmpty())compactHeader();
  else{
  LinearLayout header=row();
  TextView brand=label("PXL Weather",19);brand.setTypeface(Typeface.MONOSPACE,1);brand.setGravity(3);
  cell(header,brand,1);header.addView(action(tr(R.string.pxl_settings_alt),()->startActivity(new Intent(this,Options.class))),dp(116),dp(45));add(header,50,0);
  }
  syncWelcome();
  if(city().isEmpty()){
   section(tr(R.string.pxl_weather_now));
   add(weather(2,true,104),120,30);add(label(tr(R.string.pxl_where_are_you),27),-1,12);
   add(label(tr(R.string.pxl_select_a_city_to_see_today_s_weather_an),16),-1,15);
   TextView button=action(tr(R.string.pxl_choose_city),this::select);button.setBackground(round(red,30));add(button,56,28);
   add(message,-1,12);
  }else{
   if(!compact){
   LinearLayout controls=row();TextView location=action(displayName()+"  ▾",this::select);
   location.setSingleLine();location.setEllipsize(android.text.TextUtils.TruncateAt.END);
   controls.addView(location,new LinearLayout.LayoutParams(0,dp(48),1));
   TextView reload=action(Sky.glyph(11),()->load(city()));reload.setTypeface(getResources().getFont(R.font.sky));reload.setIncludeFontPadding(false);reload.setTextSize(24);reload.setContentDescription(tr(R.string.pxl_refresh_forecast));
   reload.setBackground(round(red,28));controls.addView(reload,dp(48),dp(48));add(controls,52,15);
   add(message,-1,8);
   }
   try{forecast(new JSONObject(p.getString("forecast","{}")));}
   catch(Exception e){message.setText(tr(R.string.pxl_tap_the_arrow_to_refresh));}
  }
  TextView source=action(tr(R.string.pxl_data_from_open_meteo),()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/"))));
  if(compact){source.setBackground(null);source.setTextSize(13);source.setTextColor(0xffa4a4ab);}
  add(source,48,compact?12:24);
 }
 void rainHint(JSONObject hour,String stamp,int current,int first,LinearLayout cards){
  JSONArray times=hour.optJSONArray("time"),codes=hour.optJSONArray("weather_code");
  JSONArray chances=hour.optJSONArray("precipitation_probability");
  if(times==null||codes==null||chances==null||times.length()<first+24)return;
  int[] weatherCode=new int[24],probability=new int[24];
  boolean complete=true;
  for(int i=0;i<24;i++){
   weatherCode[i]=i==0?current:codes.optInt(first+i,-1);
   int n=chances.optInt(first+i,-1);
   probability[i]=n>=0&&n<=100?n:-1;
   if(probability[i]<0)complete=false;
  }
  int target=RainWindow.select(weatherCode,probability);
  if(target<0)return;
  String slot=times.optString(first+target,"");
  if(slot.length()<16)return;
  int c=weatherCode[target],chance=probability[target];
  String when=RainWindow.when(stamp.substring(0,10),slot,target,english);
  String title;
  if(c>=51||chance>=50){
   String what=c==96||c==99?tr(R.string.pxl_thunderstorm_with_hail):c>=51?condition(c):tr(R.string.pxl_precipitation_possible);
   title=what+" "+when+(chance<0?"":"  ·  "+chance+"%");
  }else if(complete){
   title=chance==0?tr(R.string.pxl_no_precipitation_expected_in_the_next_2):tr(R.string.pxl_next_24_hours_up_to)+chance+"%";
  }else return;
  if(compact){
   if(c<51&&chance<50)return;
   TextView tip=action(title+"   ›",()->cards.getChildAt(target).performClick());
   tip.setBackground(null);tip.setTextColor(0xffddd7ff);tip.setTextSize(14);
   add(tip,46,2);return;
  }
  LinearLayout hint=row();
  hint.setBackground(round(0xff1b1b1e,24));
  hint.setPadding(dp(14),dp(10),dp(12),dp(10));
  TextView icon=c>=51?weather(c,true,23):glyph(Sky.glyph(6),23,tr(R.string.pxl_precipitation));
  icon.setTextColor(0xffddd7ff);hint.addView(icon,dp(30),dp(30));
  TextView summary=label(title,14);
  summary.setPadding(dp(8),0,dp(6),0);cell(hint,summary,1);
  TextView arrow=label("›",24);arrow.setTextColor(0xffa4a4ab);hint.addView(arrow,dp(20),dp(30));
  hint.setOnClickListener(v->cards.getChildAt(target).performClick());
  add(hint,-1,10);
 }
 void forecast(JSONObject data)throws Exception{
  JSONObject now=data.getJSONObject("current"),hour=data.getJSONObject("hourly"),day=data.getJSONObject("daily");
  String stamp=now.getString("time");int code=now.getInt("weather_code");
  message.setText(tr(R.string.pxl_as_of)+stamp.substring(8,10)+"."+stamp.substring(5,7)+"  "+stamp.substring(11)+tr(R.string.pxl_city_time));
  if(compact)message.setText(stamp.substring(8,10)+"."+stamp.substring(5,7)+"  ·  "+stamp.substring(11)+tr(R.string.pxl_local_time));
  LinearLayout hero=new LinearLayout(this);hero.setOrientation(1);hero.setPadding(dp(12),dp(14),dp(12),dp(20));hero.setBackground(round(0xff1b1b1e,32));
  if(compact){hero.setBackground(null);hero.setPadding(0,dp(8),0,dp(6));}
  LinearLayout lead=row();TextView degrees=dots(p.getString("temp","—"),94);
  degrees.setSingleLine();degrees.setAutoSizeTextTypeUniformWithConfiguration(28,94,2,2);
  lead.addView(degrees,new LinearLayout.LayoutParams(0,dp(110),2.2f));
  TextView symbol=weather(code,now.optInt("is_day")==1,94);
  symbol.setAutoSizeTextTypeUniformWithConfiguration(24,92,1,1);
  lead.addView(symbol,new LinearLayout.LayoutParams(0,dp(104),1.25f));
  TextView live=label(tr(R.string.pxl_now),12);
  live.setTypeface(Typeface.MONOSPACE);live.setLetterSpacing(.15f);live.setTextColor(0xffff6158);live.setGravity(3);
  live.setPadding(dp(9),0,0,0);if(!compact)hero.addView(live);
  hero.addView(lead);hero.addView(label(condition(code),22));
  TextView detail=label(tr(R.string.pxl_feels_like)+Math.round(now.getDouble("apparent_temperature"))+"°    ↑ "+val(day,"temperature_2m_max",0,"°")+"    ↓ "+val(day,"temperature_2m_min",0,"°"),15);
  detail.setTextColor(0xffc5c5ca);detail.setPadding(0,dp(10),0,0);hero.addView(detail);
  overview=hero;add(hero,-1,14);
  LinearLayout stats=row();
  int first=LocalDateTime.parse(stamp).getHour();
  HorizontalScrollView strip=new HourStrip(this);LinearLayout cards=row();strip.addView(cards);
  if(compact){
   stats.setBackground(round(0xff19191b,24));stats.setPadding(dp(4),dp(13),dp(4),dp(13));
   compactMetric(stats,tr(R.string.pxl_wind),Math.round(now.getDouble("wind_speed_10m")/3.6)+tr(R.string.pxl_m_s));
   compactMetric(stats,tr(R.string.pxl_humidity),now.getInt("relative_humidity_2m")+"%");
   int[] chances=new int[24];
   for(int i=0;i<24;i++)chances[i]=hour.getJSONArray("precipitation_probability").optInt(first+i,-1);
   int peak=RainWindow.peak(chances);
   compactMetric(stats,tr(R.string.pxl_precip_24h),peak<0?"—":chances[peak]==0?"0%":tr(R.string.pxl_up_to)+chances[peak]+"%");
   if(peak>=0)stats.getChildAt(stats.getChildCount()-1).setOnClickListener(v->{if(cards.getChildCount()>peak)cards.getChildAt(peak).performClick();});
   metrics=stats;add(stats,-1,14);
  }else{
  metric(stats,tr(R.string.pxl_wind),Math.round(now.getDouble("wind_speed_10m")/3.6)+tr(R.string.pxl_m_s),9);
  metric(stats,tr(R.string.pxl_humidity),now.getInt("relative_humidity_2m")+"%",10);
  metric(stats,english?"Today":"За день",val(day,"precipitation_probability_max",0,"%"),6);
  metrics=stats;add(stats,96,10);
  }
  if(System.currentTimeMillis()-rendered<3600000L)rainHint(hour,stamp,code,first,cards);
  section(compact?tr(R.string.pxl_hourly_24_h):tr(R.string.pxl_next_24_hours));
  int height=Math.max(compact?119:132,Math.round(85+38*getResources().getConfiguration().fontScale));
  if(compact){strip.setBackground(round(0xff19191b,24));strip.setClipToOutline(true);}
  hours=strip;add(strip,height,12);
  add(new HourRail(this,strip),48,0);
  TextView hourInfo=panel();
  final int[] selection={first};
  for(int i=first;i<first+24;i++){
   String time=hour.getJSONArray("time").getString(i);int k=i/24;
   String dawn=day.getJSONArray("sunrise").optString(k,""),dusk=day.getJSONArray("sunset").optString(k,"");
   boolean lit=dawn.length()<16||dusk.length()<16?now.optInt("is_day")==1:time.compareTo(dawn)>=0&&time.compareTo(dusk)<0;
   int c=i==first?code:hour.getJSONArray("weather_code").getInt(i);
   LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setGravity(17);card.setBackground(round(i==first?red:compact?0xff19191b:gray,compact?22:24));
   TextView tick=label(i==first?tr(R.string.pxl_now_alt):time.substring(11),13);tick.setTypeface(Typeface.MONOSPACE);card.addView(tick);card.addView(weather(c,lit,compact?27:31),-1,dp(compact?36:43));
   card.addView(dots(i==first?p.getString("temp","—"):val(hour,"temperature_2m",i,"°"),22),-1,dp(30));if(!compact)card.addView(label(val(hour,"precipitation_probability",i,"%"),12));
   final int index=i;
   String description=(i==first?stamp.substring(11):time.substring(11))+"   ·   "+condition(c)+"   "+(i==first?p.getString("temp","—"):val(hour,"temperature_2m",i,"°"))+tr(R.string.pxl_nchance_of_precipitation)+val(hour,"precipitation_probability",i,"%")+wind(hour,i);
   card.setOnClickListener(v->{
    bounce(v);
    expand(hourInfo,description);
    int target=hourInfo.getVisibility()==View.VISIBLE?index:first;
    for(int pos:new int[]{selection[0],target}){
     View item=cards.getChildAt(pos-first);
     GradientDrawable bg=(GradientDrawable)item.getBackground();
     android.animation.ValueAnimator old=(android.animation.ValueAnimator)item.getTag();
     if(old!=null)old.cancel();
     android.animation.ValueAnimator fade=android.animation.ValueAnimator.ofArgb(bg.getColor().getDefaultColor(),pos==target?red:compact?0xff19191b:gray);
     item.setTag(fade);fade.setDuration(200);fade.addUpdateListener(a->bg.setColor((int)a.getAnimatedValue()));fade.start();
    }
    selection[0]=target;
    strip.smoothScrollTo(v.getLeft()-(strip.getWidth()-v.getWidth())/2,0);
   });
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(compact?70:75),dp(height));lp.rightMargin=compact?0:dp(8);cards.addView(card,lp);
  }
  TextView week=label(tr(R.string.pxl_7_days_low_high),12);
  week.setGravity(Gravity.START);week.setTypeface(Typeface.MONOSPACE);week.setTextColor(0xffaaaaac);
  week.setLetterSpacing(.10f);add(week,-1,6);
  DateTimeFormatter fmt=DateTimeFormatter.ofPattern("EEE, d",english?Locale.ENGLISH:new Locale("ru"));
  for(int i=0;i<7;i++){
   int c=day.getJSONArray("weather_code").getInt(i);
   LinearLayout line=row();
   if(compact){
    if(i>0){View separator=new View(this);separator.setBackgroundColor(0xff222225);add(separator,1,0);}
    line.setPadding(dp(5),0,dp(5),0);
   }else line.setBackground(round(0xff19191b,20));
   TextView date=label(i==0?tr(R.string.pxl_today):LocalDate.parse(day.getJSONArray("time").getString(i)).format(fmt),15);
   if(compact)date.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   cell(line,date,1.6f);
   cell(line,weather(c,true,26),.85f);
   if(!compact)cell(line,label(val(day,"precipitation_probability_max",i,"%"),13),1);
   else cell(line,new Space(this),.6f);
   TextView low=dots(val(day,"temperature_2m_min",i,"°"),16);low.setTextColor(0xffababaf);cell(line,low,1);
   cell(line,dots(val(day,"temperature_2m_max",i,"°"),16),1);
   add(line,compact?53:56,compact?(i==0?6:0):6);TextView info=panel();
   String summary=condition(c)+tr(R.string.pxl_precipitation_alt)+val(day,"precipitation_probability_max",i,"%")+tr(R.string.pxl_nsunrise)+SunTimes.clock(day.getJSONArray("sunrise").optString(i))+tr(R.string.pxl_sunset_alt)+SunTimes.clock(day.getJSONArray("sunset").optString(i));
   line.setOnClickListener(v->{bounce(v);expand(info,summary);});
  }
  sunlight(data,day,stamp);
 }
}
