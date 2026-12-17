package winter.flurry;
import android.content.res.Resources;
import android.graphics.*;

final class Atmosphere {
 private static Bitmap cloud,fog;
 private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
 private final RectF rect=new RectF();
 private final Resources res;
 Atmosphere(Resources r){res=r;}
 void draw(Canvas c,int w,int h,float d,float time,int code,boolean day,boolean eco,float wind){
  boolean mist=code==45||code==48;
  if(mist&&fog==null)fog=BitmapFactory.decodeResource(res,R.drawable.mist);
  if(!mist&&cloud==null)cloud=BitmapFactory.decodeResource(res,R.drawable.overcast);
  Bitmap texture=mist?fog:cloud;
  float drift=(wind<0?-1:1)*time*d*Math.min(22,5+Math.abs(wind)*.3f);
  float height=Math.min(d*(mist?136:222),h*.64f);
  int opacity=mist?49:code==1?32:code==2?49:67;
  if(!day)opacity=opacity*3/4;
  layer(c,texture,w,height,drift,opacity);
  if(!eco){
   if(mist){
    c.save();c.translate(0,h);c.scale(1,-1);
    layer(c,texture,w,height*.88f,drift*.48f+w*.26f,opacity*2/3);
    c.restore();
   }else layer(c,texture,w,height*.73f,drift*1.7f+w*.5f,opacity/2);
  }
 }
 void layer(Canvas c,Bitmap map,float w,float h,float shift,int alpha){
  paint.setAlpha(alpha);
  float width=Math.max(w,3.33f*h);
  float x=shift%width;if(x>0)x-=width;
  rect.set(x,0,x+width,h);c.drawBitmap(map,null,rect,paint);
  if(rect.right<w){rect.offset(width,0);c.drawBitmap(map,null,rect,paint);}
 }
}
