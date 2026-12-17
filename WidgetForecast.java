package winter.flurry;

import android.animation.*;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;

public class WidgetForecast extends Main {
 Reveal frame;
 boolean opening,closing;
 ValueAnimator motion;
 @Override void install(ScrollView scroll){
  frame=new Reveal();
  frame.addView(scroll,-1,-1);
  addSky(frame);
  setContentView(frame);
 }
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  opening=state==null;
  overridePendingTransition(0,0);
 }
 @Override protected void onNewIntent(Intent intent){
  super.onNewIntent(intent);
  setIntent(intent);
  opening=true;
 }
 @Override protected void onResume(){
  fromTile=false;super.onResume();
  if(opening){
   opening=false;
   ((ScrollView)body.getParent()).scrollTo(0,0);
   frame.source=getIntent().getSourceBounds();
   frame.tile=null;
   animateTo(false);
  }
 }
 @Override public void onBackPressed(){
  if(!closing)animateTo(true);
 }
 void cancelMotion(){
  if(motion!=null){
   motion.removeAllListeners();
   motion.cancel();
   motion=null;
  }
 }
 void animateTo(boolean exit){
  cancelMotion();
  closing=exit;
  float start=exit?frame.progress:0;
  if(!ValueAnimator.areAnimatorsEnabled()||(exit&&start==0)){
   complete();return;
  }
  if(frame.tile==null){
   boolean small=getIntent().getBooleanExtra("compact",false);
   frame.tile=Tile.styled(this,p,small,getIntent().getBooleanExtra("lock",false));
  }
  frame.setProgress(start);
  motion=ValueAnimator.ofFloat(start,exit?0:1);
  motion.setDuration(exit?Math.max(100,Math.round(320*start)):440);
  motion.setInterpolator(exit?new PathInterpolator(.32f,0,.24f,1):new PathInterpolator(.21f,.76f,.19f,1));
  motion.addUpdateListener(a->frame.setProgress((float)a.getAnimatedValue()));
  motion.addListener(new AnimatorListenerAdapter(){
   public void onAnimationEnd(Animator a){motion=null;complete();}
  });
  motion.start();
 }
 void complete(){
  if(closing){
   finish();
   overridePendingTransition(0,0);
  }else{
   frame.setProgress(1);
   frame.tile=null;
  }
 }
 @Override protected void onStop(){
  if(motion!=null){cancelMotion();complete();}
  super.onStop();
 }
 class Reveal extends FrameLayout {
  float progress=1;
  Rect source;
  Bitmap tile;
  final int[] location=new int[2];
  final RectF rect=new RectF(),image=new RectF();
  final Path clip=new Path();
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  Reveal(){super(WidgetForecast.this);}
  void setProgress(float value){
   progress=value;
   getChildAt(0).setAlpha(Math.min(1,value*1.65f));
   getChildAt(1).setAlpha(.51f*value);
   invalidate();
  }
  @Override protected void dispatchDraw(Canvas canvas){
   if(progress>=1||tile==null){super.dispatchDraw(canvas);return;}
   int w=getWidth(),h=getHeight();
   if(w==0||h==0)return;
   float t=progress,u=1-t,ratio=(float)tile.getWidth()/tile.getHeight();
   float cx=w*.5f,cy=h*.5f,sw=Math.min(w*.62f,dp(160));
   if(source!=null&&!source.isEmpty()){
    getLocationOnScreen(location);
    float x=source.exactCenterX()-location[0],y=source.exactCenterY()-location[1];
    if(x>=0&&x<=w&&y>=0&&y<=h){
     cx=x;cy=y;
     sw=Math.min(w,Math.max(1,Math.min(source.width()-2*dp(3),(source.height()-2*dp(3))*ratio)));
    }
   }
   float rw=sw*u+w*t,rh=sw/ratio*u+h*t;
   float x=cx*u+w*.5f*t,y=cy*u+h*.5f*t;
   rect.set(x-rw/2,y-rh/2,x+rw/2,y+rh/2);
   float radius=Math.min(rw,rh)*.32f*u;
   clip.rewind();clip.addRoundRect(rect,radius,radius,Path.Direction.CW);
   int save=canvas.save();
   canvas.clipPath(clip);
   int inner=canvas.save();
   canvas.translate(x,y);
   // Reveal the upper forecast first and preserve proportions even in landscape.
   float zoom=Math.max(rw/w,rh/h);
   canvas.scale(zoom,zoom);
   canvas.translate(-w*.5f,-h*.5f+.28f*(h-rh/zoom));
   super.dispatchDraw(canvas);
   canvas.restoreToCount(inner);
   if(t<.52f){
    float iw=Math.min(rw,rh*ratio);
    image.set(x-iw/2,y-iw/(2*ratio),x+iw/2,y+iw/(2*ratio));
    paint.setAlpha(Math.round(255*(1-t/.52f)));
    canvas.drawBitmap(tile,null,image,paint);
   }
   canvas.restoreToCount(save);
  }
 }
}
