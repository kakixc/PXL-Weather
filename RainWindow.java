package winter.flurry;

// Index zero is the current hour. Prefer the earliest forecast precipitation
// or a probability of at least 50%. Otherwise report the maximum for context.
final class RainWindow {
 static int peak(int[] values){
  int best=-1;
  for(int i=0;i<values.length;i++){
   if(values[i]<0||values[i]>100)return -1;
   if(best<0||values[i]>values[best])best=i;
  }
  return best;
 }
 static int select(int[] code,int[] chance){
  int peak=-1;
  for(int i=0;i<code.length;i++){
   if(code[i]>=51||chance[i]>=50)return i;
   if(chance[i]>=0&&(peak<0||chance[i]>chance[peak]))peak=i;
  }
  return peak;
 }
 static String when(String date,String slot,int offset){
  return when(date,slot,offset,false);
 }
 static String when(String date,String slot,int offset,boolean en){
  if(en)return offset==0?"now":(slot.startsWith(date)?"at ":"tomorrow at ")+slot.substring(11,16);
  if(offset==0)return "сейчас";
  return (slot.startsWith(date)?"в ":"завтра в ")+slot.substring(11,16);
 }
}
