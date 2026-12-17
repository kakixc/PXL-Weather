package winter.flurry;

// Heights in pixels. Move equal amounts out of one column and into its neighbour.
final class SnowBed {
 static void flow(float[] a,float d,float across,float down,float dt){
  float g=5*d*across/Math.max(.45f,down);
  float speed=Math.min(.44f,dt*17);
  for(int k=1;k<a.length;k++){
   int i=g>=0?a.length-1-k:k-1;
   float slope=a[i]-a[i+1]+g;
   float excess=Math.abs(slope)-.9f*d;
   if(excess<=0)continue;
   int from=slope>0?i:i+1,to=slope>0?i+1:i;
   float move=Math.min(Math.min(a[from],excess*speed),Math.max(0,44*d-a[to]));
   a[from]-=move;a[to]+=move;
  }
 }
 static void deposit(float[] a,int j,float amount,float d){
  for(int r=0;r<a.length&&amount>0;r++){
   for(int sign=-1;sign<=1;sign+=2){
    int k=j+r*sign;
    if(k<0||k>=a.length)continue;
    float m=Math.min(amount,Math.max(0,44*d-a[k]));
    a[k]+=m;amount-=m;
   }
  }
 }
}
