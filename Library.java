package winter.flurry;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class Library extends Screen {
 static final int IMPORT=53,EXPORT=54;
 ArrayList<String> selection;
 boolean transferring;
 @Override protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  if(selection!=null)state.putStringArrayList("selection",selection);
 }
 void pick(EffectPreset one,boolean importing){
  if(transferring)return;
  Intent doc=new Intent(importing?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_CREATE_DOCUMENT)
    .addCategory(Intent.CATEGORY_OPENABLE).setType(importing?"*/*":"application/zip");
  if(!importing){
   selection=new ArrayList<>();
   if(one!=null)selection.add(one.path.getName());
   else for(EffectPreset e:saved)selection.add(e.path.getName());
   if(selection.size()>PresetPack.LIMIT){toast(tr(R.string.pack_limit));return;}
   doc.putExtra(Intent.EXTRA_TITLE,one==null?"PXL-Weather-pack.zip":"PXL-Weather-preset.zip");
  }
  try{startActivityForResult(doc,importing?IMPORT:EXPORT);}
  catch(ActivityNotFoundException e){toast(tr(R.string.pxl_no_file_picker_is_available));}
 }
 static void normalize(File file)throws IOException{
  BitmapFactory.Options info=new BitmapFactory.Options();info.inJustDecodeBounds=true;
  BitmapFactory.decodeFile(file.getPath(),info);
  if(!"image/png".equals(info.outMimeType)||info.outWidth<1||info.outHeight<1||
     info.outWidth>256||info.outHeight>256)throw new IOException("PNG");
  Bitmap b=BitmapFactory.decodeFile(file.getPath());
  if(b==null)throw new IOException("image");
  try(FileOutputStream out=new FileOutputStream(file)){
   if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG");
  }finally{b.recycle();}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if((request!=IMPORT&&request!=EXPORT)||result!=RESULT_OK||data==null||data.getData()==null)return;
  android.net.Uri uri=data.getData();
  ArrayList<String> ids=selection;selection=null;
  transferring=true;showList();
  new Thread(()->{
   try{
    int count;
    if(request==IMPORT){
     try(InputStream stream=getContentResolver().openInputStream(uri)){
      count=PresetPack.read(stream,directory,Library::normalize);
     }
    }else{
     if(ids==null)throw new IOException("selection");
     List<EffectPreset> chosen=new ArrayList<>();
     for(String id:ids)chosen.add(EffectPreset.read(new File(directory,id)));
     try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
      PresetPack.write(chosen,out);
     }
     count=0;
    }
    runOnUiThread(()->done(request==IMPORT?tr(R.string.pack_added)+" · "+count:tr(R.string.pack_done)));
   }catch(Exception e){
    runOnUiThread(()->done(tr(request==IMPORT?R.string.pack_invalid:R.string.pack_failed)));
   }
  }).start();
 }
 void done(String message){
  transferring=false;
  if(isDestroyed()||isFinishing())return;
  showList();toast(message);
 }
 File directory,sprite;
 final List<EffectPreset> saved=new ArrayList<>();
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  if(state!=null)selection=state.getStringArrayList("selection");
  directory=new File(getFilesDir(),"presets");
  sprite=getFileStreamPath("sprite.png");
  showList();
 }
 void save(String name,EffectPreset replace){
  try{
   EffectPreset entry=EffectPreset.capture(directory,name,p.getAll(),replace);
   entry.save(sprite);showList();toast(tr(R.string.pxl_saved)+name);
  }catch(IOException e){toast(tr(R.string.pxl_could_not_save_this_preset_check_the_im));}
 }
 void newPreset(){
  if(activeSheet!=null)return;
  Sheet.show(this,tr(R.string.pxl_new_preset),tr(R.string.pxl_save_your_current_effects_on_this_phone),
    tr(R.string.pxl_preset_name),"",tr(R.string.pxl_cancel),tr(R.string.pxl_save),name->{
     for(EffectPreset entry:saved)if(entry.name.equalsIgnoreCase(name)){
      confirmChange(entry);return;
     }
     save(name,null);
    },null);
 }
 void confirmChange(EffectPreset entry){
  Sheet.show(this,tr(R.string.pxl_replace_preset),tr(R.string.pxl_replace)+entry.name+tr(R.string.pxl_with_your_current_effects),
    null,"",tr(R.string.pxl_cancel),tr(R.string.pxl_replace_alt),unused->save(entry.name,entry),null);
 }
 void remove(EffectPreset entry){
  Sheet.show(this,tr(R.string.pxl_delete_preset),"«"+entry.name+tr(R.string.pxl_will_be_removed_your_current_settings_w),
    null,"",tr(R.string.pxl_cancel),tr(R.string.pxl_delete),unused->{
     if(entry.path.delete())showList();else toast(tr(R.string.pxl_could_not_delete_preset));
    },null);
 }
 void activate(EffectPreset entry){
  try{entry.restoreSprite(sprite);}catch(IOException e){toast(tr(R.string.pxl_could_not_restore_the_image));return;}
  SharedPreferences.Editor edit=p.edit();
  for(String k:EffectPreset.NUMBERS)edit.putInt(k,entry.number(k));
  for(String k:EffectPreset.FLAGS)edit.putBoolean(k,entry.flag(k));
  if(entry.number("tint")==0)edit.remove("tint");else edit.putInt("tint",entry.number("tint"));
  if(entry.number("mode")==7)edit.putLong("sprite",Math.max(System.currentTimeMillis(),p.getLong("sprite",0)+1));
  edit.apply();
  Tile.show(this);
  setResult(RESULT_OK);
  toast(tr(R.string.pxl_applied)+entry.name+"»");
  finish();
 }
 void showList(){
  body.removeAllViews();saved.clear();
  add(action(tr(R.string.pxl_settings),this::finish),48,0);
  section(tr(R.string.pxl_my_presets));
  if(transferring){add(label(tr(R.string.pack_working),16),-1,24);return;}
  TextView save=action(tr(R.string.pxl_save_current_settings),this::newPreset);
  save.setBackground(round(red,28));add(save,56,16);
  LinearLayout transfer=new LinearLayout(this);
  TextView loadPack=action(tr(R.string.pack_import),()->pick(null,true));
  TextView sendPack=action(tr(R.string.pack_all),()->pick(null,false));
  transfer.addView(loadPack,new LinearLayout.LayoutParams(0,-1,1));
  transfer.addView(new Space(this),dp(8),1);
  transfer.addView(sendPack,new LinearLayout.LayoutParams(0,-1,1));add(transfer,50,12);
  TextView note=label(tr(R.string.pxl_presets_include_particles_motion_snow_c),14);
  note.setTextColor(0xffbdbdc2);add(note,-1,14);
  File[] files=directory.listFiles((dir,n)->n.endsWith(".pxl"));
  int bad=0;
  if(files!=null){
   Arrays.sort(files,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
   for(File file:files){
    try{saved.add(EffectPreset.read(file));}catch(IOException ex){bad++;}
   }
  }
  if(bad>0)add(label(tr(R.string.pxl_some_presets_could_not_be_opened),14),-1,12);
  for(EffectPreset entry:saved)card(entry);
  if(saved.isEmpty()){
   sendPack.setVisibility(View.GONE);transfer.getChildAt(1).setVisibility(View.GONE);
   TextView icon=label(Sky.glyph(7),68);
   icon.setTypeface(getResources().getFont(R.font.sky));icon.setTextColor(0xffddd7ff);add(icon,96,44);
   add(label(tr(R.string.pxl_no_presets_yet),21),-1,8);
   add(label(tr(R.string.pxl_customize_your_effects_and_save_them_he),15),-1,10);
  }
 }
 void card(EffectPreset e){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setBackground(round(0xff1a1a1c,26));
  int pad=dp(16);box.setPadding(pad,pad,pad,pad);
  LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);
  int mode=e.number("mode"),color=e.number("tint");
  int glyph=mode==4||mode==5?6:mode==3?9:mode==6?0:mode==1?2:7;
  TextView icon=label(Sky.glyph(glyph),30);icon.setTypeface(getResources().getFont(R.font.sky));
  icon.setTextColor(color==0?0xffddd7ff:color);
  if(color!=0&&Color.luminance(color)<.08)icon.setBackground(round(0xffece9f8,22));
  heading.addView(icon,dp(46),dp(46));
  TextView title=label(e.name,20);title.setGravity(Gravity.START);title.setPadding(dp(12),0,0,0);
  heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));box.addView(heading);
  TextView detail=label(tr(Effects.names[mode])+tr(R.string.pxl_density)+e.number("amount")+tr(R.string.pxl_speed)+e.number("speed")+"%",14);
  detail.setTextColor(0xffc7c7cf);detail.setPadding(0,dp(10),0,dp(16));box.addView(detail,-1,-2);
  LinearLayout row=new LinearLayout(this);
  TextView load=action(tr(R.string.pxl_apply),()->activate(e));load.setBackground(round(-1,26));load.setTextColor(Color.BLACK);
  row.addView(load,new LinearLayout.LayoutParams(0,dp(50),1));
  row.addView(new Space(this),dp(8),1);
  LinearLayout menu=new LinearLayout(this);
  TextView more=action("•••",()->{
   menu.setVisibility(menu.getVisibility()==View.GONE?View.VISIBLE:View.GONE);
  });
  more.setContentDescription(tr(R.string.pxl_manage_preset)+e.name);row.addView(more,dp(64),dp(50));box.addView(row);
  menu.setPadding(0,dp(10),0,0);
  TextView update=action(tr(R.string.pxl_replace_alt),()->confirmChange(e)),delete=action(tr(R.string.pxl_delete),()->remove(e));
  delete.setTextColor(0xffff796f);
  TextView export=action(tr(R.string.pack_export),()->pick(e,false));
  for(TextView t:new TextView[]{export,update,delete}){
   t.setSingleLine();t.setAutoSizeTextTypeUniformWithConfiguration(9,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  }
  menu.addView(export,new LinearLayout.LayoutParams(0,dp(48),1));
  menu.addView(new Space(this),dp(8),1);
  menu.addView(update,new LinearLayout.LayoutParams(0,dp(48),1));
  menu.addView(new Space(this),dp(8),1);menu.addView(delete,new LinearLayout.LayoutParams(0,dp(48),1));
  menu.setVisibility(View.GONE);box.addView(menu);
  add(box,-1,16);
 }
}
