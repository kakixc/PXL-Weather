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

public class Options extends Screen {
 TextView power,status,effects;TextView[] modes=new TextView[3];
 ImageView widget; boolean pending;
 final class Presets {
  final LinearLayout group=new LinearLayout(Options.this);
  final TextView[] items;
  final String key;
  int selected;
  final boolean growth;
  SettingSlider linked;
  Presets(String name,int initial,String... labels){
   key=name;growth=key.equals("growthPct");selected=p.getInt(key,initial);items=new TextView[labels.length];
   group.setBackground(round(0xff19191b,28));group.setPadding(dp(4),dp(4),dp(4),dp(4));add(group,56,10);
   for(int i=0;i<items.length;i++){
    final int index=i;
    TextView t=action(labels[i],()->{
     selected=growth?SnowTuning.GROWTH[index]:index;
     if(linked!=null)linked.select(selected);
     else p.edit().putInt(key,selected).apply();
     paint();
     if("widgetStyle".equals(key)){refresh();Tile.show(Options.this);}
    });
    t.setTextSize(13);t.setSingleLine();
    t.setAutoSizeTextTypeUniformWithConfiguration(9,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
    group.addView(t,new LinearLayout.LayoutParams(0,-1,1));items[i]=t;
   }
   paint();
  }
  void paint(){
   for(int j=0;j<items.length;j++){
    boolean active=selected==(growth?SnowTuning.GROWTH[j]:j);items[j].setSelected(active);
    items[j].setBackground(round(active?-1:0,24));items[j].setTextColor(active?Color.BLACK:0xffc7c7cf);
   }
  }
  void enabled(boolean on){
   if(linked!=null)linked.available(on);
   group.setAlpha(on?1:.4f);for(TextView t:items)t.setEnabled(on);
  }
 }
 void choose(int i){
  p.edit().putInt("mode",i).apply();
  for(int j=0;j<3;j++){
   modes[j].setBackground(round(i==j?-1:gray,26));modes[j].setTextColor(i==j?Color.BLACK:-1);
  }
  refresh();
 }
 void refresh(){
  effects.setText(tr(R.string.pxl_particles)+tr(Effects.names[p.getInt("mode",0)])+"   →");
  for(int j=0;j<3;j++){boolean active=p.getInt("mode",0)==j;modes[j].setBackground(round(active?-1:gray,26));modes[j].setTextColor(active?Color.BLACK:-1);}
  widget.setImageBitmap(Tile.styled(this,p,false,false));
  String s=p.contains("temp")?displayName()+"  ·  "+android.text.format.DateFormat.format("dd.MM HH:mm",p.getLong("time",0)):tr(R.string.pxl_choose_a_city_for_your_forecast);

  status.setText(s);
  power.setText(Storm.running?tr(R.string.pxl_turn_off_effect):tr(R.string.pxl_show_over_apps));
  power.setBackground(round(Storm.running?gray:red,32));
 }
 void toggle(){
  Intent i=new Intent(this,Storm.class);
  if(Storm.running)stopService(i);
  else if(!Settings.canDrawOverlays(this)){
   pending=true;startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;
  }else{
   startForegroundService(i);
   if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
  }
  power.postDelayed(this::refresh,400);
 }
 private static final int PICK_PRESET=73;
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==PICK_PRESET&&result==RESULT_OK)recreate();
 }
 private boolean updatingGreeting;
 void languagePicker(){
  section(english?"LANGUAGE":"ЯЗЫК");
  int active=personal.getInt("language",Language.RU);
  String[] labels={"Русский","English",english?"Device":"Как на телефоне",english?"By city":"По городу"};
  for(int j=0;j<2;j++){
   LinearLayout line=new LinearLayout(this);
   for(int i=0;i<2;i++){
    final int index=j*2+i;
    TextView button=action(labels[index],()->{
     if(index==active)return;
     personal.edit().putInt("language",index).apply();
     Storm.updateLanguage();recreate();
    });
    button.setTextSize(14);button.setSelected(index==active);
    if(index==active){button.setBackground(round(-1,25));button.setTextColor(Color.BLACK);}
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
    lp.setMargins(dp(2),0,dp(2),0);line.addView(button,lp);
   }
   add(line,50,8);
  }
  if(active==Language.CITY){
   TextView help=label(english?"Uses the forecast city’s country. For some multilingual countries, follows the phone.":"Язык зависит от страны выбранного города. Для некоторых многоязычных стран используется язык телефона.",14);
   help.setTextColor(0xffadadb4);add(help,-1,8);
  }
 }
 void greetingSettings(){
  section(tr(R.string.pxl_home_screen));
  Toggle compact=new Toggle(this);compact.setText(tr(R.string.pxl_compact_view));compact.setTextColor(-1);compact.setTextSize(16);
  compact.setChecked(personal.getBoolean("compact",true));add(compact,62,10);
  compact.setOnCheckedChangeListener((v,on)->personal.edit().putBoolean("compact",on).apply());
  Toggle toggle=new Toggle(this);toggle.setText(tr(R.string.pxl_greeting));toggle.setTextColor(-1);toggle.setTextSize(16);
  add(toggle,62,10);
  TextView edit=label("",16);edit.setBackground(round(gray,27));edit.setSingleLine();
  edit.setEllipsize(android.text.TextUtils.TruncateAt.END);edit.setPadding(dp(16),0,dp(16),0);
  add(edit,54,10);
  TextView clear=label(tr(R.string.pxl_delete_nickname),15);clear.setTextColor(0xffff796f);add(clear,48,4);
  Runnable update=()->{
   String name=personal.getString("nick","");
   boolean enabled=personal.getBoolean("enabled",false)&&!name.isEmpty();
   updatingGreeting=true;toggle.setChecked(enabled);updatingGreeting=false;
   edit.setText(tr(R.string.pxl_name)+name+"   →");
   edit.setVisibility(enabled?View.VISIBLE:View.GONE);
   clear.setVisibility(name.isEmpty()?View.GONE:View.VISIBLE);
  };
  toggle.setOnCheckedChangeListener((v,on)->{
   if(updatingGreeting)return;
   if(on&&personal.getString("nick","").isEmpty()){
    askNick(false,update);return;
   }
   personal.edit().putBoolean("enabled",on).putBoolean("asked",true).apply();
   update.run();
  });
  edit.setOnClickListener(v->askNick(false,update));
  clear.setOnClickListener(v->Sheet.show(this,tr(R.string.pxl_delete_nickname_alt),tr(R.string.pxl_this_turns_off_the_greeting_your_preset),
    null,"",tr(R.string.pxl_cancel),tr(R.string.pxl_delete),unused->{
     personal.edit().remove("nick").putBoolean("enabled",false).putBoolean("asked",true).apply();
     update.run();
    },null));
  update.run();
 }
 protected void onResume(){
  super.onResume();refresh();
  if(pending){pending=false;if(Settings.canDrawOverlays(this))toggle();}
 }
 protected void onCreate(Bundle state){
  super.onCreate(state);
  add(action(tr(R.string.pxl_weather_alt),this::finish),48,0);
  TextView title=label(tr(R.string.pxl_settings_alt),26);title.setGravity(3);title.setTypeface(Typeface.MONOSPACE,1);
  add(title,-1,6);
  FrameLayout scene=new FrameLayout(this);scene.setBackground(round(0xff19191b,34));scene.setClipToOutline(true);
  scene.addView(new View(this){
   protected void onDraw(Canvas c){
    Paint q=new Paint(1);q.setColor(-1);
    int[][] glyph={{30,17,17,30,16,16,16},{17,17,10,4,10,17,17},{16,16,16,16,16,16,31}};
    float u=Math.min(getWidth()/24f,getHeight()/13f);
    for(int k=0;k<3;k++)for(int y=0;y<7;y++)for(int x=0;x<5;x++)
     if((glyph[k][y]&(16>>x))!=0)c.drawCircle(getWidth()/2f+(k*6+x-8)*u,getHeight()/2f+(y-3)*u,u*.38f,q);
    q.setColor(red);c.drawCircle(getWidth()/2f+10*u,getHeight()/2f+3*u,u*.65f,q);
   }
  });
  scene.addView(new Flakes(this,true));add(scene,176,18);
  LinearLayout row=new LinearLayout(this);add(row,50,14);
  String[] names={tr(R.string.pxl_snow),tr(R.string.pxl_weather_alt_alt),tr(R.string.pxl_new_year)};
  for(int j=0;j<3;j++){
   final int index=j;
   modes[j]=action(names[j],()->choose(index));modes[j].setTextSize(14);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(2),0,dp(2),0);row.addView(modes[j],lp);
  }
  effects=action("",()->startActivity(new Intent(this,Effects.class)));add(effects,54,10);
  add(action(tr(R.string.pxl_my_presets_alt),()->startActivityForResult(new Intent(this,Library.class),PICK_PRESET)),54,10);
  section(tr(R.string.pxl_particle_density));
  new SettingSlider(this,tr(R.string.pxl_particle_density_alt),"amount",5,100,65,null);
  power=action("",this::toggle);add(power,60,6);
  Toggle clouds=new Toggle(this);clouds.setText(tr(R.string.pxl_clouds_and_fog));clouds.setTextColor(-1);clouds.setTextSize(16);
  clouds.setChecked(p.getBoolean("clouds",true));add(clouds,62,12);
  clouds.setOnCheckedChangeListener((v,b)->p.edit().putBoolean("clouds",b).apply());
  section(tr(R.string.pxl_motion));
  Toggle eco=new Toggle(this);eco.setText(tr(R.string.pxl_power_saving));eco.setTextColor(-1);eco.setTextSize(16);
  eco.setChecked(p.getBoolean("eco",false));add(eco,62,10);
  Toggle expand=new Toggle(this);
  expand.setText(tr(R.string.pxl_expand_from_widget));expand.setTextColor(-1);expand.setTextSize(16);
  expand.setChecked(p.getBoolean("expandWidget",false));
  expand.setEnabled(!eco.isChecked());expand.setAlpha(eco.isChecked()?.45f:1);
  expand.setOnCheckedChangeListener((v,b)->{p.edit().putBoolean("expandWidget",b).apply();Tile.show(this);});
  add(label(tr(R.string.pxl_fewer_particles_up_to_30_fps_four_direc),14),-1,8);
  Toggle tilt=new Toggle(this);tilt.setText(tr(R.string.pxl_tilt_and_shake));tilt.setTextColor(-1);tilt.setTextSize(16);
  tilt.setChecked(p.getBoolean("tilt",true));add(tilt,62,10);
  section(tr(R.string.pxl_tilt_response));
  Presets response=new Presets("response",SnowTuning.DEFAULT_RESPONSE,tr(R.string.pxl_smooth),tr(R.string.pxl_balanced),tr(R.string.pxl_fast),tr(R.string.pxl_max));
  TextView info=label("",14);info.setTextColor(0xffbbbbbb);add(info,-1,10);
  Runnable updateMotion=()->{
   response.enabled(tilt.isChecked()&&!eco.isChecked());
   info.setText(!tilt.isChecked()?tr(R.string.pxl_turn_on_tilt_to_adjust_responsiveness):eco.isChecked()?
    tr(R.string.pxl_power_saving_slows_down_sensor_updates):
    tr(R.string.pxl_faster_response_uses_more_frequent_sens));
  };
  tilt.setOnCheckedChangeListener((v,b)->{p.edit().putBoolean("tilt",b).apply();updateMotion.run();});
  eco.setOnCheckedChangeListener((v,b)->{
   p.edit().putBoolean("eco",b).apply();expand.setEnabled(!b);expand.setAlpha(b?.45f:1);
   updateMotion.run();Tile.show(this);
  });
  updateMotion.run();
  section(tr(R.string.pxl_snowdrifts));
  Toggle noPile=new Toggle(this);
  noPile.setText(tr(R.string.pxl_prevent_snow_buildup));noPile.setTextColor(-1);noPile.setTextSize(16);
  noPile.setChecked(p.getBoolean("noPile",false));add(noPile,62,10);
  section(tr(R.string.pxl_buildup_rate));
  Presets growth=new Presets("growthPct",SnowTuning.DEFAULT_BUILDUP,"10%","25%","50%","100%","150%");
  growth.linked=new SettingSlider(this,tr(R.string.pxl_buildup_rate_alt),"growthPct",5,150,SnowTuning.DEFAULT_BUILDUP,n->{
   growth.selected=n;growth.paint();
  });
  growth.enabled(!noPile.isChecked());
  Toggle swipe=new Toggle(this);
  swipe.setText(tr(R.string.pxl_swipe_snow_away));swipe.setTextColor(-1);swipe.setTextSize(16);
  swipe.setChecked(p.getBoolean("swipe",true));add(swipe,62,8);
  swipe.setEnabled(!noPile.isChecked());swipe.setAlpha(noPile.isChecked()?.45f:1);
  Toggle helper=new Toggle(this);
  helper.setText(tr(R.string.pxl_snowflake_button));helper.setTextColor(-1);helper.setTextSize(16);
  helper.setChecked(p.getBoolean("helper",true));add(helper,62,8);
  helper.setOnCheckedChangeListener((v,b)->p.edit().putBoolean("helper",b).apply());
  Runnable updateHelper=()->{
   boolean enabled=swipe.isChecked()&&!noPile.isChecked();
   helper.setEnabled(enabled);helper.setAlpha(enabled?1:.45f);
  };
  updateHelper.run();
  swipe.setOnCheckedChangeListener((v,b)->{p.edit().putBoolean("swipe",b).apply();updateHelper.run();});
  TextView hint=label(tr(R.string.pxl_swipe_along_the_snow_the_edge_strip_rec),14);
  String normalHint=hint.getText().toString();
  Runnable explain=()->hint.setText(noPile.isChecked()?tr(R.string.pxl_turn_off_prevent_snow_buildup_to_swipe):normalHint);
  explain.run();
  noPile.setOnCheckedChangeListener((v,b)->{
   p.edit().putBoolean("noPile",b).putInt("clear",p.getInt("clear",0)+1).apply();
   growth.enabled(!b);explain.run();updateHelper.run();swipe.setEnabled(!b);swipe.setAlpha(b?.45f:1);
  });
  hint.setTextColor(0xffaaaaaa);add(hint,-1,6);
  add(action(tr(R.string.pxl_clear_snow),()->{
   p.edit().putInt("clear",p.getInt("clear",0)+1).apply();
   toast(tr(R.string.pxl_snow_cleared));
  }),54,14);
  status=label("",14);add(status,-1,16);
  languagePicker();
  greetingSettings();
  section(tr(R.string.pxl_widget_from_1_1));
  new Presets("widgetStyle",0,tr(R.string.widget_glass),"Nothing","Material You");
  TextView shared=label(tr(R.string.widget_all),13);shared.setTextColor(0xffbdbdc2);add(shared,-1,9);
  widget=new ImageView(this);add(widget,112,16);
  add(expand,62,10);
  add(action(tr(R.string.pxl_add_to_home_screen),()->{
   AppWidgetManager m=AppWidgetManager.getInstance(this);
   if(!m.isRequestPinAppWidgetSupported()||!m.requestPinAppWidget(new ComponentName(this,Tile.class),null,null))
    toast(tr(R.string.pxl_open_your_home_screen_widget_picker_and));
  }),54,14);
  TextView lockInfo=label(tr(R.string.pxl_lock_screen_if_your_lock_screen_editor),14);lockInfo.setTextColor(0xffbbbbbb);add(lockInfo,-1,14);
  add(action(tr(R.string.pxl_weather_by_open_meteo),()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/")))),50,20);
  choose(p.getInt("mode",0));
  body.setAlpha(0);body.setTranslationY(dp(24));body.animate().alpha(1).translationY(0).setDuration(480);
 }
}
