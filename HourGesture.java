package winter.flurry;

// Lock the axis once per gesture. Ambiguous diagonal swipes favor page scrolling.
final class HourGesture {
 static final int WAIT=0,HORIZONTAL=1,VERTICAL=2;
 private final float slop;
 private float x,y;
 private int axis;
 HourGesture(float slop){this.slop=slop;}
 void begin(float x,float y){this.x=x;this.y=y;axis=WAIT;}
 int move(float x,float y){
  if(axis!=WAIT)return axis;
  float dx=Math.abs(x-this.x),dy=Math.abs(y-this.y);
  if(Math.max(dx,dy)>slop)axis=dx>1.45f*dy?HORIZONTAL:VERTICAL;
  return axis;
 }
 void cancel(){axis=VERTICAL;}
}
