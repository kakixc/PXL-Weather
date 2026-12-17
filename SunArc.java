package winter.flurry;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.time.Instant;

final class SunArc extends View {
 final SunTimes times;
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final float d;
 private final Runnable tick=()->{invalidate();schedule();};
 SunArc(Context context,SunTimes t){
  super(context);times=t;d=getResources().getDisplayMetrics().density;
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  pen.setStrokeCap(Paint.Cap.ROUND);
 }
 void schedule(){
  removeCallbacks(tick);
  if(isAttachedToWindow()&&getWindowVisibility()==VISIBLE)
   postDelayed(tick,60000-System.currentTimeMillis()%60000);
 }
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();schedule();}
 @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);schedule();}
 @Override protected void onDetachedFromWindow(){removeCallbacks(tick);super.onDetachedFromWindow();}
 float heightAt(double f){return getHeight()-8*d-(getHeight()-24*d)*(float)Math.sin(Math.PI*f);}
 @Override protected void onDraw(Canvas c){
  float left=getWidth()/6f,span=getWidth()-2*left,base=getHeight()-8*d;
  double progress=times.position(Instant.now());
  boolean day=progress>=0&&progress<=1;
  pen.setStrokeWidth(d);pen.setColor(0xff3e3e42);
  c.drawLine(left*.45f,base,getWidth()-left*.45f,base,pen);
  int steps=Math.max(2,Math.round(span/(5.5f*d)));
  for(int j=0;j<=steps;j++){
   double f=(double)j/steps;
   pen.setColor(f<=progress?(day?0xffffa27c:0xff9f786c):0xff64646b);
   c.drawCircle(left+span*(float)f,heightAt(f),j==0||j==steps?3.1f*d:1.32f*d,pen);
  }
  if(day){
   float x=left+span*(float)progress,y=heightAt(progress);
   pen.setColor(0x20ff9955);c.drawCircle(x,y,13*d,pen);
   pen.setColor(0xffffb274);c.drawCircle(x,y,5.4f*d,pen);
   pen.setStrokeWidth(1.5f*d);
   for(int i=0;i<8;i++){
    float u=d*(float)Math.cos(i*Math.PI/4),v=d*(float)Math.sin(i*Math.PI/4);
    c.drawLine(x+u*8,y+v*8,x+u*10,y+v*10,pen);
   }
  }
 }
}
