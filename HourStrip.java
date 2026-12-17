package winter.flurry;
import android.content.Context;
import android.view.*;
import android.widget.HorizontalScrollView;

final class HourStrip extends HorizontalScrollView {
 private final HourGesture drag;
 HourStrip(Context c){
  super(c);drag=new HourGesture(ViewConfiguration.get(c).getScaledTouchSlop());
 }
 // Between cards the strip itself may receive DOWN, bypassing interception.
 @Override public boolean onTouchEvent(MotionEvent e){
  if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&drag.move(e.getX(),e.getY())!=HourGesture.HORIZONTAL)
   return true;
  return super.onTouchEvent(e);
 }
 @Override public boolean onInterceptTouchEvent(MotionEvent e){
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    drag.begin(e.getX(),e.getY());break;
   case MotionEvent.ACTION_MOVE:
    if(drag.move(e.getX(),e.getY())!=HourGesture.HORIZONTAL)return false;
    break;
   case MotionEvent.ACTION_POINTER_DOWN:
    drag.cancel();break;
  }
  return super.onInterceptTouchEvent(e);
 }
}
