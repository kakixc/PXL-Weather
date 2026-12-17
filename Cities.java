package winter.flurry;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.net.URLEncoder;

public class Cities extends Screen {
 EditText search;
 LinearLayout results,places;
 TextView feedback,go;
 int request;
 boolean adding;
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  add(action(tr(R.string.pxl_weather_alt),this::finish),48,0);
  TextView title=label(tr(R.string.cities_title),26);
  title.setGravity(Gravity.START);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  add(title,-1,22);
  LinearLayout bar=new LinearLayout(this);
  search=new EditText(this);search.setSingleLine();search.setTextSize(16);search.setTextColor(-1);
  search.setHint(tr(R.string.pxl_city_name));search.setHintTextColor(0xff9b9ba0);
  search.setPadding(dp(16),0,dp(10),0);search.setBackground(round(0xff1a1a1c,25));
  search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
  search.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100)});
  search.setOnEditorActionListener((v,id,e)->{
   if(id==EditorInfo.IME_ACTION_SEARCH||id==EditorInfo.IME_ACTION_DONE){find();return true;}return false;
  });
  bar.addView(search,new LinearLayout.LayoutParams(0,-1,1));
  bar.addView(new Space(this),dp(8),1);
  go=action(tr(R.string.cities_search),this::find);go.setBackground(round(red,26));bar.addView(go,dp(89),-1);
  add(bar,54,18);
  feedback=label("",14);feedback.setTextColor(0xffc7c7cf);add(feedback,-1,10);
  results=new LinearLayout(this);results.setOrientation(1);add(results,-1,0);
  places=new LinearLayout(this);places.setOrientation(1);add(places,-1,2);
  refresh();
  if(p.getString("city","").isEmpty()){
   search.requestFocus();
   getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  }else getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 LinearLayout row(LinearLayout list,String name,String detail,boolean selected,Runnable run){
  LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);
  line.setPadding(dp(14),dp(8),dp(6),dp(8));
  GradientDrawable bg=round(0xff1b1b1e,24);
  if(selected)bg.setStroke(dp(1),0xffeb534a);
  line.setBackground(bg);
  LinearLayout text=new LinearLayout(this);text.setOrientation(1);text.setGravity(Gravity.CENTER_VERTICAL);
  TextView n=label(name,17);n.setGravity(Gravity.START);text.addView(n);
  if(!detail.isEmpty()){
   TextView desc=label(detail,12);desc.setPadding(0,dp(4),0,0);desc.setGravity(Gravity.START);
   desc.setTextColor(selected?0xffff8c84:0xffb5b5bc);text.addView(desc);
  }
  text.setMinimumHeight(dp(52));text.setOnClickListener(v->{if(!adding)run.run();});
  line.addView(text,new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);
  list.addView(line,lp);return line;
 }
 void refresh(){
  places.removeAllViews();
  Map<String,?> data=p.getAll();List<String> ids=CityIndex.all(data);
  if(ids.isEmpty()){places.addView(label(tr(R.string.cities_empty),15));return;}
  TextView heading=label(tr(R.string.cities_saved),12);heading.setTypeface(Typeface.MONOSPACE);
  heading.setGravity(Gravity.START);heading.setTextColor(0xffababaf);heading.setPadding(dp(3),dp(16),0,dp(4));
  places.addView(heading);
  for(String id:ids){
   String slot=CityIndex.slot(data,id);boolean current=slot.isEmpty();
   String name=p.getString(slot+(english?"cityEn":"cityRu"),p.getString(slot+"name",""));
   String region=p.getString(slot+"region","");
   String time=android.text.format.DateFormat.format("dd.MM HH:mm",CityIndex.timestamp(data,id)).toString();
   String detail=(current?tr(R.string.cities_active)+"  ·  ":"")+p.getString(slot+"temp","—")+"  ·  "+time;
   LinearLayout line=row(places,name,region.isEmpty()?detail:region+"\n"+detail,current,()->{
    if(current||Tile.switchSaved(this,id,false))finish();else refresh();
   });
   TextView remove=action("×",()->{
    if(activeSheet!=null||adding)return;
    Sheet.show(this,tr(R.string.cities_remove),name+"\n"+tr(R.string.cities_confirm),null,"",
     tr(R.string.pxl_cancel),tr(R.string.pxl_delete),unused->{
      Tile.switchSaved(this,id,true);
      if(syncLanguage())recreate();else refresh();
     },()->{if(hasWindowFocus()&&!isFinishing())Storm.pauseForInput(true);});
   });
   remove.setTextSize(23);remove.setBackground(null);remove.setTextColor(0xffb5b5bb);
   remove.setContentDescription(tr(R.string.pxl_delete)+" "+name);
   line.addView(remove,dp(48),dp(48));
  }
 }
 @Override protected void onResume(){
  super.onResume();Storm.pauseForInput(true);
 }
 @Override protected void onPause(){
  Storm.pauseForInput(false);super.onPause();
 }
 void find(){
  if(adding)return;
  String query=search.getText().toString().trim();
  int serial=++request;
  results.removeAllViews();
  if(query.length()<2){feedback.setText(tr(R.string.pxl_enter_at_least_two_letters));return;}
  getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(),0);
  feedback.setText(tr(R.string.cities_searching));
  new Thread(()->{
   try{
    JSONArray list=Tile.read("https://geocoding-api.open-meteo.com/v1/search?count=8&language="+(english?"en":"ru")+"&name="+URLEncoder.encode(query,"UTF-8")).optJSONArray("results");
    runOnUiThread(()->{
     if(isDestroyed()||isFinishing()||request!=serial)return;
     Set<String> seen=new HashSet<>();
     for(int i=0;list!=null&&i<list.length();i++){
      JSONObject g=list.optJSONObject(i);if(g==null)continue;
      try{
       String id=Tile.coordinates(g);if(!seen.add(id))continue;
       String district=g.optString("admin1",""),country=g.optString("country",g.optString("country_code",""));
       LinearLayout line=row(results,g.getString("name"),district.isEmpty()?country:district+" · "+country,false,()->choose(query,g,id));
       TextView plus=label(CityIndex.all(p.getAll()).contains(id)?"›":"+",25);plus.setTextColor(0xffff6d65);
       plus.setOnClickListener(v->choose(query,g,id));line.addView(plus,dp(48),dp(48));
      }catch(Exception ignored){}
     }
     feedback.setText(tr(results.getChildCount()==0?R.string.pxl_city_not_found_try_a_different_name:R.string.cities_choose));
    });
   }catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&serial==request)feedback.setText(tr(R.string.pxl_could_not_update_the_forecast_check_you));});}
  }).start();
 }
 void choose(String query,JSONObject g,String id){
  if(adding)return;
  if(Tile.switchSaved(this,id,false)){finish();return;}
  adding=true;request++;go.setEnabled(false);search.setEnabled(false);feedback.setText(tr(R.string.pxl_updating_forecast));
  new Thread(()->{
   try{
    Tile.fetchAt(getApplicationContext(),query,g,english);
    runOnUiThread(()->{if(!isDestroyed())finish();});
   }catch(Exception e){runOnUiThread(()->{
    if(isDestroyed())return;
    adding=false;go.setEnabled(true);search.setEnabled(true);
    feedback.setText(tr(R.string.pxl_could_not_update_the_forecast_check_you));
   });}
  }).start();
 }
}
