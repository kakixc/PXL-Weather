package winter.flurry;

// Keep responsiveness independent of the actual sensor rate delivered by Android.
final class SnowTuning {
 static final int DEFAULT_RESPONSE=2,DEFAULT_BUILDUP=50;
 private static final int[] PERIOD_US={50000,20000,10000,6667};
 private static final float[] SMOOTH_MS={150,72,30,12};
 static final int[] GROWTH={10,25,50,100,150};
 static int period(int profile,boolean eco){return eco?66667:PERIOD_US[profile];}
 static float blend(int profile,boolean eco,long gapNs){
  if(gapNs<=0||gapNs>300000000L)return 1f;
  return (float)-Math.expm1(-gapNs/(1e6*(eco?160:SMOOTH_MS[profile])));
 }
 static float impulse(long gapNs,int intervalUs){
  // The previous gain was 5 per sample at 50 Hz.
  float seconds=gapNs<=0||gapNs>100000000L?intervalUs*.000001f:gapNs*1e-9f;
  return 250f*seconds;
 }
}
