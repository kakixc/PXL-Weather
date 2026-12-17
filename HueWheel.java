package winter.flurry;

import android.content.Context;
import android.graphics.*;
import android.view.*;

// A gesture stays in its original zone, even when dragged past its boundary.
final class HueWheel extends View {
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float[] hsv={0,1,1};
 private final RectF field=new RectF();
 private final float d;
 private final java.util.function.IntConsumer changed;
 private float cx,cy,radius,ringWidth;
 private Shader spectrum,light,shade;
 private int zone;

 HueWheel(Context context,int value,java.util.function.IntConsumer callback){
  super(context);
  d=getResources().getDisplayMetrics().density;
  changed=callback;
  setColor(value);
  setClickable(true);
  setContentDescription(Words.text(context,R.string.pxl_color_wheel_choose_hue_on_the_ring_satu));
 }
 int color(){return Color.HSVToColor(hsv);}
 void setColor(int value){
  float oldHue=hsv[0];
  Color.colorToHSV(value,hsv);
  if(hsv[1]==0)hsv[0]=oldHue;
  invalidate();
 }
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){
  cx=w*.5f;cy=h*.5f;
  float outer=Math.min(cx,cy)-8*d;
  ringWidth=Math.min(26*d,outer*.21f);
  radius=outer-ringWidth/2;
  float half=(outer-ringWidth-10*d)*.7071f;
  field.set(cx-half,cy-half,cx+half,cy+half);
  spectrum=new SweepGradient(cx,cy,new int[]{Color.RED,Color.YELLOW,Color.GREEN,Color.CYAN,Color.BLUE,Color.MAGENTA,Color.RED},null);
  light=new LinearGradient(field.left,0,field.right,0,Color.WHITE,0x00ffffff,Shader.TileMode.CLAMP);
  shade=new LinearGradient(0,field.top,0,field.bottom,Color.TRANSPARENT,Color.BLACK,Shader.TileMode.CLAMP);
 }
 private void marker(Canvas c,float x,float y,int fill){
  paint.setColor(0x95000000);c.drawCircle(x,y,12*d,paint);
  paint.setColor(-1);c.drawCircle(x,y,10.5f*d,paint);
  paint.setColor(fill);c.drawCircle(x,y,7.5f*d,paint);
 }
 @Override protected void onDraw(Canvas c){
  if(spectrum==null)return;
  paint.setShader(spectrum);paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(ringWidth);c.drawCircle(cx,cy,radius,paint);
  paint.setStyle(Paint.Style.FILL);paint.setShader(null);
  float sat=hsv[1],val=hsv[2];
  hsv[1]=hsv[2]=1;int hue=color();hsv[1]=sat;hsv[2]=val;
  paint.setColor(hue);c.drawRoundRect(field,d*10,d*10,paint);
  paint.setShader(light);c.drawRoundRect(field,d*10,d*10,paint);
  paint.setShader(shade);c.drawRoundRect(field,d*10,d*10,paint);
  paint.setShader(null);
  double a=Math.toRadians(hsv[0]);
  marker(c,cx+radius*(float)Math.cos(a),cy+radius*(float)Math.sin(a),hue);
  marker(c,field.left+sat*field.width(),field.bottom-val*field.height(),color());
 }
 private float unit(float x){return Math.max(0,Math.min(1,x));}
 @Override public boolean onTouchEvent(MotionEvent e){
  int action=e.getActionMasked();
  float x=e.getX(),y=e.getY();
  if(action==MotionEvent.ACTION_DOWN){
   float dist=(float)Math.hypot(x-cx,y-cy);
   if(Math.abs(dist-radius)<=ringWidth*.5f+5*d)zone=1;
   else if(x>=field.left-8*d&&x<=field.right+8*d&&y>=field.top-8*d&&y<=field.bottom+8*d)zone=2;
   else return false;
   getParent().requestDisallowInterceptTouchEvent(true);
  }
  if(zone==0)return false;
  if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
   if(zone==1){
    hsv[0]=(float)((Math.toDegrees(Math.atan2(y-cy,x-cx))+360)%360);
    if(hsv[1]==0||hsv[2]==0){hsv[1]=.8f;hsv[2]=1;}
   }else{
    hsv[1]=unit((x-field.left)/field.width());
    hsv[2]=unit((field.bottom-y)/field.height());
   }
   invalidate();changed.accept(color());
  }
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
   zone=0;getParent().requestDisallowInterceptTouchEvent(false);
   if(action==MotionEvent.ACTION_UP)performClick();
  }
  return true;
 }
 @Override public boolean performClick(){super.performClick();return true;}
}
