package winter.flurry;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;

public class Effects extends Screen {
 static final int[] names={R.string.pxl_snow,R.string.pxl_weather,R.string.pxl_new_year,R.string.pxl_falling_leaves,R.string.pxl_rain,R.string.pxl_hail,R.string.pxl_summer,R.string.pxl_image};
 TextView[] buttons=new TextView[8];
 TextView custom;
 ParticlePalette palette;
 LinearLayout row(){LinearLayout r=new LinearLayout(this);add(r,52,7);return r;}
 void tab(LinearLayout r,TextView t){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(3),0,dp(3),0);r.addView(t,lp);
 }
 void select(int i){
  if(i==7&&!getFileStreamPath("sprite.png").exists()){pick();return;}
  p.edit().putInt("mode",i).apply();
  for(int j=0;j<8;j++){
   buttons[j].setBackground(round(i==j?-1:gray,26));
   buttons[j].setTextColor(i==j?Color.BLACK:-1);
  }
  custom.setText(getFileStreamPath("sprite.png").exists()?tr(R.string.pxl_replace_image):tr(R.string.pxl_choose_image));
 }
 void pick(){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
  try{startActivityForResult(i,42);}catch(ActivityNotFoundException e){toast(tr(R.string.pxl_no_file_picker_is_available));}
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=42||result!=RESULT_OK||data==null||data.getData()==null)return;
  new Thread(()->{
   try{
    BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
    try(InputStream stream=getContentResolver().openInputStream(data.getData())){BitmapFactory.decodeStream(stream,null,o);}
    if(o.outWidth<=0||o.outHeight<=0||Math.max(o.outWidth,o.outHeight)>60000)throw new IOException();
    o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>192)o.inSampleSize*=2;
    o.inJustDecodeBounds=false;
    Bitmap image;
    try(InputStream stream=getContentResolver().openInputStream(data.getData())){image=BitmapFactory.decodeStream(stream,null,o);}
    if(image==null)throw new IOException();
    try(FileOutputStream file=openFileOutput("sprite.tmp",0)){if(!image.compress(Bitmap.CompressFormat.PNG,100,file))throw new IOException();}
    if(!getFileStreamPath("sprite.tmp").renameTo(getFileStreamPath("sprite.png")))throw new IOException();
    runOnUiThread(()->{
     p.edit().putLong("sprite",System.currentTimeMillis()).remove("tint").putInt("mode",7).apply();
     if(!isDestroyed()){select(7);palette.refresh();}
    });
   }catch(Exception e){runOnUiThread(()->toast(tr(R.string.pxl_could_not_open_this_image_try_a_png)));}
  }).start();
 }
 @Override protected void onStop(){
  if(palette!=null)palette.dismiss();
  super.onStop();
 }
 void choices(String key,String title,String... labels){
  section(title);LinearLayout r=row();
  TextView[] tabs=new TextView[labels.length];
  Runnable update=()->{for(int j=0;j<tabs.length;j++){
   boolean active=p.getInt(key,0)==j;
   tabs[j].setBackground(round(active?-1:gray,26));tabs[j].setTextColor(active?Color.BLACK:-1);
  }};
  for(int j=0;j<tabs.length;j++){
   int k=j;tabs[j]=action(labels[j],()->{p.edit().putInt(key,k).apply();update.run();});
   tabs[j].setTextSize(13);tab(r,tabs[j]);
  }update.run();
 }

 protected void onCreate(Bundle b){
  super.onCreate(b);
  add(action(tr(R.string.pxl_settings),this::finish),48,0);
  section(tr(R.string.pxl_particles_overlay));
  FrameLayout preview=new FrameLayout(this);preview.setBackground(round(0xff19191b,30));preview.setClipToOutline(true);
  preview.addView(new Flakes(this,true));add(preview,178,14);
  palette=new ParticlePalette(this);
  section(tr(R.string.pxl_effect));
  LinearLayout r=null;
  for(int i=0;i<8;i++){
   final int k=i;if(i%2==0)r=row();
   tab(r,buttons[i]=action(tr(names[i]),()->select(k)));
  }
  choices("snowType",tr(R.string.pxl_snowfall),tr(R.string.pxl_normal),tr(R.string.pxl_slow),tr(R.string.pxl_blizzard));
  section(tr(R.string.pxl_fall_speed));
  new SettingSlider(this,tr(R.string.pxl_fall_speed_alt),"speed",30,250,100,null);
  choices("shape",tr(R.string.pxl_snow_shape),tr(R.string.pxl_dots),tr(R.string.pxl_snowflakes),tr(R.string.pxl_ice));
  custom=action(tr(R.string.pxl_choose_image),this::pick);add(custom,50,12);
  add(label(tr(R.string.pxl_choose_a_transparent_png_or_webp_a_copy),14),-1,8);
  section(tr(R.string.pxl_size));
  new SettingSlider(this,tr(R.string.pxl_particle_size),"size",40,300,100,null);
  select(p.getInt("mode",0));
 }
}
