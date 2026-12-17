package winter.flurry;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.Locale;

final class ParticlePalette {
 private static final int[] colors={0xffffffff,0xffafe3ff,0xff65e6d5,0xffc7ef93,0xffddd7ff,0xffffb6ce,
  0xffffd253,0xffff9148,0xffff423a,0xffeb4598,0xff9a70fc,0xff408bff};
 private static final int[] names={R.string.pxl_snow_white,R.string.pxl_ice_blue,R.string.pxl_mint,R.string.pxl_lime,R.string.pxl_lavender,R.string.pxl_pink,
  R.string.pxl_gold,R.string.pxl_orange,R.string.pxl_red,R.string.pxl_raspberry,R.string.pxl_violet,R.string.pxl_blue};
 private final Screen host;
 private final Swatch[] dots=new Swatch[colors.length];
 private final TextView reset,custom;
 private Dialog picker;

 private final class Swatch extends View {
  final int value;
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  Swatch(int i){
   super(host);value=colors[i];
   setContentDescription(host.tr(names[i]));setFocusable(true);
   setOnClickListener(v->{
    apply(value);animate().cancel();setScaleX(.77f);setScaleY(.77f);
    animate().scaleX(1).scaleY(1).setDuration(245)
     .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
   });
  }
  @Override protected void onDraw(Canvas c){
   float x=getWidth()*.5f,y=getHeight()*.5f,r=Math.min(host.dp(18),Math.min(x,y)-host.dp(6));
   paint.setStyle(Paint.Style.FILL);paint.setColor(value);c.drawCircle(x,y,r,paint);
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(host.dp(2));
   paint.setStrokeCap(Paint.Cap.ROUND);
   if(isSelected()||isFocused()){
    paint.setColor(-1);c.drawCircle(x,y,r+host.dp(4),paint);
   }
   if(isSelected()){
    paint.setColor(contrast(value));
    c.drawLine(x-r*.4f,y,x-r*.08f,y+r*.29f,paint);
    c.drawLine(x-r*.08f,y+r*.29f,x+r*.42f,y-r*.31f,paint);
   }
  }
 }
 ParticlePalette(Screen screen){
  host=screen;
  host.section(host.tr(R.string.pxl_particle_color));
  for(int row=0;row<2;row++){
   LinearLayout strip=new LinearLayout(host);
   for(int i=row*6;i<row*6+6;i++){
    dots[i]=new Swatch(i);strip.addView(dots[i],weight());
   }
   host.add(strip,50,row==0?10:1);
  }
  LinearLayout actions=new LinearLayout(host);
  reset=host.action(host.tr(R.string.pxl_original),()->apply(0));
  custom=host.action(host.tr(R.string.pxl_custom),this::open);
  actions.addView(reset,weight());actions.addView(new Space(host),host.dp(8),1);
  actions.addView(custom,weight());host.add(actions,52,10);
  refresh();
 }
 private LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,-1,1);}
 private static int contrast(int c){return Color.luminance(c)>.18?0xff0a0a0c:-1;}
 private static String hex(int c){return String.format(Locale.ROOT,"#%06X",c&0xffffff);}
 private void apply(int c){
  if(c==0)host.p.edit().remove("tint").apply();
  else host.p.edit().putInt("tint",c).apply();
  refresh();
 }
 void refresh(){
  int c=host.p.getInt("tint",0);
  boolean own=c!=0;
  for(Swatch dot:dots){
   dot.setSelected(dot.value==c);dot.invalidate();
   if(dot.value==c)own=false;
  }
  reset.setSelected(c==0);reset.setTextColor(c==0?Color.BLACK:-1);
  reset.setBackground(host.round(c==0?-1:host.gray,26));
  custom.setText(own?hex(c):host.tr(R.string.pxl_custom));
  custom.setContentDescription(own?host.tr(R.string.pxl_edit_color)+hex(c):host.tr(R.string.pxl_custom));
  custom.setBackground(host.round(own?c:host.gray,26));
  custom.setTextColor(own?contrast(c):-1);
  custom.setSelected(own);
  if(own&&Color.luminance(c)<.06)((android.graphics.drawable.GradientDrawable)custom.getBackground()).setStroke(host.dp(1),0xff85858c);
 }
 void dismiss(){if(picker!=null)picker.dismiss();}
 private void open(){
  if(picker!=null)return;
  Dialog dialog=new Dialog(host,android.R.style.Theme_Material_Dialog_NoActionBar);
  picker=dialog;
  Window window=dialog.getWindow();
  window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.setGravity(Gravity.BOTTOM);
  window.setWindowAnimations(R.style.PanelMotion);window.setDimAmount(.65f);
  window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  ScrollView scroll=new ScrollView(host);
  int pad=host.dp(12);scroll.setPadding(pad,0,pad,pad);
  LinearLayout sheet=new LinearLayout(host);sheet.setOrientation(LinearLayout.VERTICAL);
  sheet.setPadding(host.dp(18),host.dp(16),host.dp(18),host.dp(18));
  sheet.setBackground(host.round(0xff19191b,32));scroll.addView(sheet);
  sheet.addView(host.label(host.tr(R.string.pxl_custom),23),-1,host.dp(40));
  TextView info=host.label(host.tr(R.string.pxl_choose_hue_on_the_ring_brightness_and_s),13);
  info.setTextColor(0xffbdbdc2);sheet.addView(info,-1,host.dp(46));
  LinearLayout sample=new LinearLayout(host);
  ImageView icon=new ImageView(host);icon.setImageResource(R.drawable.ice);
  icon.setPadding(pad,pad,pad,pad);
  EditText field=new EditText(host);field.setSingleLine();field.setTextSize(17);
  field.setTypeface(Typeface.MONOSPACE);field.setTextColor(-1);
  field.setSelectAllOnFocus(true);field.setGravity(Gravity.CENTER);
  field.setContentDescription(host.tr(R.string.pxl_hex_color));
  field.setImeOptions(EditorInfo.IME_ACTION_DONE);
  field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
  field.setBackground(host.round(0xff0a0a0c,24));
  sample.addView(icon,host.dp(74),-1);sample.addView(new Space(host),pad,1);sample.addView(field,weight());
  Runnable update=()->{
   String value=field.getText().toString().trim();
   if(value.matches("#?[0-9a-fA-F]{6}")){
    int c=Color.parseColor(value.startsWith("#")?value:"#"+value);
    icon.setColorFilter(c);icon.setBackground(host.round(contrast(c),23));
   }
  };
  int initial=host.p.getInt("tint",0xff8fcfff);
  boolean[] writing={false};
  HueWheel wheel=new HueWheel(host,initial,c->{
   writing[0]=true;
   field.setText(hex(c));field.setSelection(field.length());field.setError(null);
   writing[0]=false;
  });
  field.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(Editable s){
    String value=s.toString().trim();
    if(!value.matches("#?[0-9a-fA-F]{6}"))return;
    if(!writing[0])wheel.setColor(Color.parseColor(value.startsWith("#")?value:"#"+value));
    update.run();
   }
  });
  field.setText(hex(initial));
  sheet.addView(wheel,-1,host.dp(282));sheet.addView(sample,-1,host.dp(56));
  Runnable confirm=()->{
   String value=field.getText().toString().trim();
   if(!value.matches("#?[0-9a-fA-F]{6}")){field.setError(host.tr(R.string.pxl_enter_six_characters_e_g_ff5347));return;}
   apply(Color.parseColor(value.startsWith("#")?value:"#"+value));dialog.dismiss();
  };
  field.setOnEditorActionListener((v,id,e)->{if(id!=EditorInfo.IME_ACTION_DONE)return false;confirm.run();return true;});
  LinearLayout buttons=new LinearLayout(host);
  buttons.addView(host.action(host.tr(R.string.pxl_cancel),dialog::dismiss),weight());
  buttons.addView(new Space(host),host.dp(10),1);
  TextView ok=host.action(host.tr(R.string.pxl_done),confirm);ok.setBackground(host.round(host.red,27));
  buttons.addView(ok,weight());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,host.dp(54));lp.topMargin=host.dp(16);
  sheet.addView(buttons,lp);dialog.setContentView(scroll);
  dialog.setCanceledOnTouchOutside(true);
  dialog.setOnDismissListener(d->{picker=null;Storm.pauseForInput(false);});
  dialog.show();window.setLayout(Math.min(host.getResources().getDisplayMetrics().widthPixels,host.dp(460)),-2);
  Storm.pauseForInput(true);
 }
}
