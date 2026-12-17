package winter.flurry;

final class SliderScale {
 static float anchor(int min,int max,int value,float width){
  return width*(value-min)/(max-min);
 }
 // Compress a short interval on either side of the detent. A hard threshold
 // would make e.g. 99% and 101% impossible to select with a finger.
 static float snap(float x,float center,float width,float density){
  float range=Math.min(34*density,Math.min(center,width-center));
  float dead=Math.min(5*density,range/4);
  float distance=Math.abs(x-center);
  if(distance>=range)return x;
  if(distance<=dead)return center;
  return center+Math.copySign((distance-dead)*range/(range-dead),x-center);
 }
}
