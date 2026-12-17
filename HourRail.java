package winter.flurry;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.view.accessibility.*;

final class HourRail extends View {
 final HorizontalScrollView strip;
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final float d;
 final HourGesture gesture;
 boolean tracking;
 int step=-1;
 HourRail(Context context,HorizontalScrollView view){
  super(context);strip=view;d=getResources().getDisplayMetrics().density;
  gesture=new HourGesture(ViewConfiguration.get(context).getScaledTouchSlop());
  strip.setHorizontalScrollBarEnabled(false);
  strip.setOverScrollMode(OVER_SCROLL_NEVER);
  strip.setOnScrollChangeListener((v,x,y,oldX,oldY)->invalidate());
  setClickable(true);setFocusable(true);
  setContentDescription(Words.text(context,R.string.pxl_scroll_through_the_hourly_forecast));
 }
 int full(){return strip.getChildAt(0).getWidth();}
 float extent(){return Math.min(getWidth()-20*d,218*d);}
 @Override protected void onDraw(Canvas c){
  float w=extent(),left=(getWidth()-w)*.5f,y=getHeight()*.5f;
  for(int i=0;i<24;i++){
   float lit=HourRange.strength(i,strip.getScrollX(),strip.getWidth(),full());
   pen.setColor(Color.rgb(78+(int)(177*lit),78+(int)(7*lit),84-(int)(11*lit)));
   c.drawCircle(left+w*i/23f,y,(1.6f+.85f*lit)*d,pen);
  }
 }
 void seek(float x){
  float pos=HourRange.unit(.5f+(x-getWidth()*.5f)/Math.max(extent(),1));
  strip.scrollTo(HourRange.target(pos,strip.getWidth(),full()),0);
  int tick=Math.round(pos*4);
  if(step>=0&&step!=tick)performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
  step=tick;
 }
 @Override public boolean onTouchEvent(MotionEvent event){
  float x=event.getX(),y=event.getY();
  switch(event.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    gesture.begin(x,y);step=-1;tracking=false;
    // Do not move the forecast or block the parent ScrollView on first contact.
    return true;
   case MotionEvent.ACTION_MOVE:
    if(gesture.move(x,y)==HourGesture.HORIZONTAL){
     if(!tracking){
      tracking=true;getParent().requestDisallowInterceptTouchEvent(true);
      strip.fling(0);
     }
     seek(x);
    }
    return true;
   case MotionEvent.ACTION_UP:
    int axis=gesture.move(x,y);
    if(tracking)seek(x);
    else if(axis==HourGesture.WAIT&&event.getEventTime()-event.getDownTime()<ViewConfiguration.getLongPressTimeout()
      &&Math.abs(x-getWidth()*.5f)<=extent()/2+8*d&&Math.abs(y-getHeight()*.5f)<=16*d){
     strip.fling(0);seek(x);performClick();
    }
    break;
   case MotionEvent.ACTION_POINTER_DOWN:
   case MotionEvent.ACTION_CANCEL:break;
   default:return true;
  }
  gesture.cancel();
  if(tracking)getParent().requestDisallowInterceptTouchEvent(false);
  tracking=false;return true;
 }
 @Override public boolean performClick(){super.performClick();return true;}
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
  super.onInitializeAccessibilityNodeInfo(info);
  info.setClassName(SeekBar.class.getName());info.setScrollable(true);
  info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
  info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
 }
 @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){
  if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD||action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){
   strip.smoothScrollBy((action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD?1:-1)*strip.getWidth(),0);
   return true;
  }
  return super.performAccessibilityAction(action,args);
 }
}
