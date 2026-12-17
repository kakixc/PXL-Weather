package winter.flurry;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;

final class SettingSlider extends LinearLayout {
 private final Track track;
 private final TextView reset,value;
 private final int original;

 SettingSlider(Screen screen,String title,String key,int min,int max,int initial,IntConsumer change){
  super(screen);
  original=initial;
  setOrientation(VERTICAL);
  LinearLayout header=new LinearLayout(screen);
  header.setGravity(Gravity.CENTER_VERTICAL);
  value=screen.label("",20);
  value.setTypeface(Typeface.MONOSPACE);
  value.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  value.setPadding(screen.dp(12),0,0,0);
  header.addView(value,new LayoutParams(0,-2,1));
  track=new Track(screen,initial);
  track.setMin(min);track.setMax(max);
  track.setKeyProgressIncrement(1);
  track.setContentDescription(title+screen.tr(R.string.pxl_percent));
  track.setProgress(screen.p.getInt(key,initial));
  reset=screen.action(screen.tr(R.string.pxl_reset)+initial+"%",()->{
   track.setProgress(initial);
   track.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
  });
  reset.setTextSize(15);
  reset.setPadding(screen.dp(16),0,screen.dp(16),0);
  reset.setContentDescription(screen.tr(R.string.pxl_reset_alt)+title+screen.tr(R.string.pxl_to)+initial+screen.tr(R.string.pxl_percent_alt));
  header.addView(reset,new LayoutParams(-2,screen.dp(48)));
  addView(header,new LayoutParams(-1,-2));
  addView(track,new LayoutParams(-1,screen.dp(48)));
  track.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean user){
    if(n==original&&user)s.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    screen.p.edit().putInt(key,n).apply();
    update();
    if(change!=null)change.accept(n);
   }
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });
  update();
  screen.add(this,-1,10);
 }

 private void update(){
  int n=track.getProgress();
  value.setText(n+"%");
  reset.setEnabled(isEnabled()&&n!=original);
  reset.setAlpha(n==original?.45f:1f);
  track.invalidate();
 }
 void select(int n){track.setProgress(n);}
 void available(boolean active){
  setEnabled(active);track.setEnabled(active);setAlpha(active?1f:.4f);update();
 }

 static final class Track extends SeekBar {
  final Paint marker=new Paint(Paint.ANTI_ALIAS_FLAG);
  final float d;
  final int anchor;
  Track(Screen host,int initial){
   super(host);anchor=initial;d=getResources().getDisplayMetrics().density;
   setThumbTintList(ColorStateList.valueOf(Color.WHITE));
   setProgressTintList(ColorStateList.valueOf(host.red));
  }
  float span(){return getWidth()-getPaddingLeft()-getPaddingRight();}
  float point(){
   float pos=SliderScale.anchor(getMin(),getMax(),anchor,span());
   return getLayoutDirection()==LAYOUT_DIRECTION_RTL?span()-pos:pos;
  }
  @Override protected synchronized void onDraw(Canvas c){
   super.onDraw(c);
   float center=getPaddingLeft()+point();
   float y=getPaddingTop()+(getHeight()-getPaddingTop()-getPaddingBottom())*.5f;
   // Keep the marker visible on both the filled and empty parts of the track.
   if(getProgress()!=anchor){
    float gap=Math.abs(getProgress()-anchor)*span()/(getMax()-getMin());
    if(gap<16*d)y-=16*d;
    marker.setColor(0xff121215);c.drawCircle(center,y,5*d,marker);
    marker.setColor(0xffddd7ff);c.drawCircle(center,y,3.3f*d,marker);
   }else{
    marker.setColor(0xffe63731);c.drawCircle(center,y,3.3f*d,marker);
   }
  }
  @Override public boolean onTouchEvent(MotionEvent event){
   if(!isEnabled()||span()<=0)return super.onTouchEvent(event);
   float x=event.getX()-getPaddingLeft();
   float mapped=SliderScale.snap(x,point(),span(),d);
   if(x==mapped)return super.onTouchEvent(event);
   MotionEvent copy=MotionEvent.obtain(event);
   try{
    copy.offsetLocation(mapped-x,0);
    return super.onTouchEvent(copy);
   }finally{copy.recycle();}
  }
 }
}
