package winter.flurry;

// Keep the grip aligned with the fraction of the full hourly strip in view.
final class HourRange {
 static float unit(float x){return Math.max(0,Math.min(1,x));}
 static int target(float position,int viewport,int total){
  return Math.round(Math.max(0,total-viewport)*unit(position));
 }
 static float strength(int hour,float offset,float viewport,float total){
  if(total<=0)return 0;
  float x=(hour+.5f)*total/24f,unit=total/24f;
  return unit(.5f+Math.min(x-offset,offset+viewport-x)/unit);
 }
}
