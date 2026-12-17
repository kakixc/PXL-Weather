package winter.flurry;

public final class SliderChecks {
 public static void main(String[] args){
  int checks=0;
  for(int[] params:new int[][]{{5,100,65},{5,150,50},{30,250,100},{40,300,100}}){
   int lo=params[0],hi=params[1],original=params[2];
   for(int width:new int[]{210,248,316,450,700})for(float d:new float[]{1,2.625f,3.5f}){
    float px=width*d,center=SliderScale.anchor(lo,hi,original,px);
    boolean[] found=new boolean[hi+1];float prev=-1;
    for(int i=0;i<=width*50;i++){
     float x=i*d/50;
     float at=SliderScale.snap(x,center,px,d);
     assert at>=prev&&at<=px+.001f;
     if(Math.abs(x-center)<4.99f*d)assert at==center;
     if(Math.abs(x-center)>34*d)assert at==x;
     int n=lo+Math.round(at*(hi-lo)/px);found[n]=true;
     prev=at;
    }
    for(int n=lo;n<=hi;n++)assert found[n]:"unreachable "+n;
    checks++;
   }
  }
  System.out.println("PASS: "+checks+" range/width/density combinations, all percentages reachable");
 }
}
