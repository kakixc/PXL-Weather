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

abstract class Screen extends Activity {
 LinearLayout body; SharedPreferences p;
 int red=0xffe63731,gray=0xff222224;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable round(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;}
 void add(View v,int height,int gap){
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,height<0?-2:dp(height));l.topMargin=dp(gap);body.addView(v,l);
 }
 TextView label(String s,int size){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(-1);t.setGravity(17);return t;
 }
 TextView action(String s,Runnable run){
  TextView t=label(s,16);t.setBackground(round(gray,30));
  t.setOnClickListener(v->{v.setScaleX(.94f);v.animate().scaleX(1).setDuration(260);run.run();});return t;
 }
 void section(String s){
  TextView t=label(s,12);t.setGravity(3);t.setTypeface(Typeface.MONOSPACE);t.setTextColor(0xffaaaaac);t.setLetterSpacing(.12f);add(t,-1,24);
 }
 void toast(String s){Toast.makeText(this,s,1).show();}
 Dialog activeSheet;
 SharedPreferences personal;
 boolean english;
 android.content.res.Resources words;
 boolean syncLanguage(){
  boolean en=Words.english(this);
  if(words!=null&&en==english)return false;
  english=en;words=Words.localized(this,en);return true;
 }
 String tr(int id){return words.getString(id);}
 String displayName(){
  return p.getString(english?"cityEn":"cityRu",p.getString("name",p.getString("city","")));
 }
 void askNick(boolean first,Runnable updated){
  if(activeSheet!=null)return;
  Sheet.show(this,tr(R.string.pxl_what_should_we_call_you),
    tr(R.string.pxl_your_greeting_follows_your_phone_s_cloc),
    tr(R.string.pxl_enter_nickname),personal.getString("nick",""),first?tr(R.string.pxl_skip):tr(R.string.pxl_cancel),
    first?tr(R.string.pxl_enable):tr(R.string.pxl_save),name->{
     personal.edit().putString("nick",name).putBoolean("enabled",true).putBoolean("asked",true).apply();
     updated.run();
    },()->{
     if(first&&!isChangingConfigurations())personal.edit().putBoolean("asked",true).apply();
     if(!isDestroyed())updated.run();
    });
 }
 @Override protected void onStop(){
  if(activeSheet!=null){activeSheet.dismiss();activeSheet=null;Storm.pauseForInput(false);}
  super.onStop();
 }
 void install(ScrollView scroll){setContentView(scroll);}
 protected void onCreate(Bundle state){
  super.onCreate(state);p=Tile.prefs(this);personal=getSharedPreferences("personal",MODE_PRIVATE);syncLanguage();
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff090909);
  body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(20),dp(15),dp(20),dp(42));
  scroll.addView(body);install(scroll);
  if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(0,in.getSystemWindowInsetTop(),0,in.getSystemWindowInsetBottom());return in;});
 }
}
