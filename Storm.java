package winter.flurry;
import android.app.*;
import android.hardware.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.util.*;

public class Storm extends Service {
 static boolean running;
 static Flakes overlay;
 static boolean editing;
 static void pauseForInput(boolean pause){
  editing=pause;
  if(overlay==null)return;
  if(pause)overlay.detachStrip();
  overlay.setVisibility(pause?View.INVISIBLE:View.VISIBLE);
  if(!pause)overlay.invalidate();
 }
 static void edgeToEdge(WindowManager.LayoutParams lp){
  lp.flags|=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
  if(Build.VERSION.SDK_INT>=30){
   lp.setFitInsetsTypes(0);
   lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
  }
 }
 static void fitDisplay(WindowManager.LayoutParams lp){
  if(Build.VERSION.SDK_INT>=30){
   lp.setFitInsetsTypes(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|
                        WindowInsets.Type.mandatorySystemGestures());
   lp.setFitInsetsIgnoringVisibility(true);
  }
 }
 WindowManager wm; Flakes view;
 Handler h=new Handler(Looper.getMainLooper());
 Runnable update=new Runnable(){
  public void run(){
   SharedPreferences p=Tile.prefs(Storm.this);
   String city=p.getString("city","");
   if(p.getInt("mode",0)==1&&!city.isEmpty()&&System.currentTimeMillis()-p.getLong("time",0)>1500000)
    new Thread(()->{try{Tile.refreshSaved(Storm.this,city);}catch(Exception ignored){}}).start();
   h.postDelayed(this,300000);
  }
 };
 static void updateLanguage(){
  if(overlay!=null&&overlay.getContext() instanceof Storm){
   Storm service=(Storm)overlay.getContext();
   service.showNotification();
   overlay.detachStrip();overlay.invalidate();
  }
 }
 void showNotification(){
   getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("snow",Words.text(this,R.string.pxl_snow),2));
   startForeground(9,new Notification.Builder(this,"snow").setSmallIcon(R.drawable.ice).setContentTitle(Words.text(this,R.string.pxl_pxl_weather_effect_on))
   .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE))
   .addAction(R.drawable.ice,Words.text(this,R.string.pxl_turn_off),PendingIntent.getService(this,1,new Intent(this,Storm.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)).build());
 }
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
  if("stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  if(view==null){
   showNotification();
   wm=getSystemService(WindowManager.class);
   WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,2038,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
   edgeToEdge(lp);
   lp.alpha=.75f;
   lp.flags|=WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
   try{wm.addView(view=new Flakes(this,false),lp);overlay=view;pauseForInput(editing);running=true;h.post(update);}
   catch(RuntimeException e){view=null;stopSelf();}
  }
  return START_NOT_STICKY;
 }
 public void onDestroy(){
  h.removeCallbacks(update);running=false;overlay=null;
  if(view!=null)wm.removeView(view);
  super.onDestroy();
 }
}

class Flakes extends View implements SensorEventListener{
 int edge;
 float gx=0,gy=1,across,down=1;
 SensorManager sensors;
 Sensor sensor,linear;
 boolean eco,indoor;
 float kickX,kickY,ax,ay;
 int kind,shape,style,tint;
 float size,speed;
 Bitmap sprite;
 long stamp=-1;
 Paint imagePaint=new Paint(3);
 RectF dst=new RectF();
 Path crystal=new Path(),leaf=new Path(),ice=new Path();
 void shapes(){
  for(int i=0;i<6;i++){
   double a=Math.PI*i/3;
   float x=(float)Math.cos(a),y=(float)Math.sin(a);
   crystal.moveTo(0,0);crystal.lineTo(x,y);
   crystal.moveTo(x*.74f-y*.26f,y*.74f+x*.26f);crystal.lineTo(x*.47f,y*.47f);
   crystal.lineTo(x*.74f+y*.26f,y*.74f-x*.26f);
   if(i==0)ice.moveTo(x,y);else ice.lineTo(x,y);
  }
  ice.close();ice.moveTo(-1,0);ice.lineTo(.5f,-.866f);ice.lineTo(.5f,.866f);ice.close();
  leaf.moveTo(0,-1);leaf.cubicTo(.95f,-.38f,.76f,.58f,0,.79f);leaf.cubicTo(-.8f,.55f,-.62f,-.44f,0,-1);leaf.close();
 }
 boolean listening;
 int profile=SnowTuning.DEFAULT_RESPONSE;
 float buildup=.5f;
 long gravityAt,linearAt;
 void track(boolean want){
  if(want==listening)return;
  if(!want){
   sensors.unregisterListener(this);gravityAt=linearAt=0;listening=false;gx=0;gy=1;kickX=kickY=ax=ay=0;
  }else if(sensor!=null){
   int us=SnowTuning.period(profile,eco);
   listening=sensors.registerListener(this,sensor,us);
   if(listening&&!eco&&linear!=null)sensors.registerListener(this,linear,us);
  }
 }
 public void onAccuracyChanged(Sensor s,int value){}
 public void onSensorChanged(SensorEvent event){
  if(!listening||getDisplay()==null)return;
  float x=-event.values[0],y=event.values[1],u=x,v=y;
  switch(getDisplay().getRotation()){
   case Surface.ROTATION_90:u=y;v=-x;break;
   case Surface.ROTATION_180:u=-x;v=-y;break;
   case Surface.ROTATION_270:u=-y;v=x;break;
  }
  float mag=(float)Math.hypot(u,v);
  if(event.sensor==linear){
   if(eco)return;
   float boost=SnowTuning.impulse(event.timestamp-linearAt,SnowTuning.period(profile,false));
   linearAt=event.timestamp;
   if(mag>2.3f){
    kickX=Math.max(-950,Math.min(950,kickX+u*boost));
    kickY=Math.max(-950,Math.min(950,kickY+v*boost));
   }return;
  }
  if(mag<1.3f)return;
  long gap=event.timestamp-gravityAt;
  gravityAt=event.timestamp;
  if(!eco&&linear==null&&event.sensor.getType()==Sensor.TYPE_ACCELEROMETER&&Math.abs(mag-9.81f)>3){
   float boost=SnowTuning.impulse(gap,SnowTuning.period(profile,false));
   kickX=Math.max(-950,Math.min(950,kickX+(u-9.81f*gx)*boost));
   kickY=Math.max(-950,Math.min(950,kickY+(v-9.81f*gy)*boost));
  }
  float blend=SnowTuning.blend(profile,eco,gap);
  gx+=(u/mag-gx)*blend;gy+=(v/mag-gy)*blend;
 }
 int width(){return edge%2==0?getWidth():getHeight();}
 int height(){return edge%2==0?getHeight():getWidth();}
 float localX(float x,float y){return edge==1?y:edge==2?-x:edge==3?-y:x;}
 float localY(float x,float y){return edge==1?-x:edge==2?-y:edge==3?x:y;}
 float touchX(MotionEvent e){return localX(e.getX(),e.getY())+(edge>=2?width():0);}
 void align(Canvas c){
  float norm=(float)Math.hypot(gx,gy);
  if(norm>.25f){
   int next=Math.abs(gx)>Math.abs(gy)?(gx>0?3:1):(gy>0?0:2);
   if(!dragging&&next!=edge&&Math.max(Math.abs(gx),Math.abs(gy))>localY(gx,gy)+.10f){
    detachStrip();
    int prev=edge;
    spill(prev,next);
    for(Particle f:parts){
     float x=prev==1?getWidth()-f.y:prev==2?getWidth()-f.x:prev==3?f.y:f.x;
     float y=prev==1?f.x:prev==2?getHeight()-f.y:prev==3?getHeight()-f.x:f.y;
     edge=next;
     f.x=localX(x,y)+(next>=2?width():0);
     f.y=localY(x,y)+(next==1||next==2?height():0);
    }
    edge=next;used=0;if(!eco)bank=new float[Math.max(1,(int)Math.ceil(width()/(5*d)))];
   }
   across=localX(gx,gy)/norm;down=localY(gx,gy)/norm;
  }
  if(eco){across=0;down=1;}
  ax=localX(kickX,kickY);ay=localY(kickX,kickY);
  if(edge==1)c.translate(getWidth(),0);
  if(edge==2)c.translate(getWidth(),getHeight());
  if(edge==3)c.translate(0,getHeight());
  if(edge!=0)c.rotate(90*edge);
 }
 Path wire=new Path();
 Paint glow=new Paint(1);
 Shader[] halos;
 void garland(Canvas c){
  float w=getWidth(),base=(preview?5:34)*d,sag=15*d;
  int arcs=Math.max(2,Math.round(w/(155*d)));
  float span=w/arcs;
  wire.rewind();wire.moveTo(0,base);
  for(int n=0;n<arcs;n++)wire.quadTo((n+.5f)*span,base+2*sag,(n+1)*span,base);
  brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(1.5f*d);brush.setColor(0xff365049);c.drawPath(wire,brush);
  brush.setStyle(Paint.Style.FILL);
  for(int i=0;i<arcs*6;i++){
   float t=(i%6+.5f)/6,x=(i+.5f)*span/6,y=base+4*sag*t*(1-t);
   float pulse=.68f+.32f*(float)Math.cos(clock*2.7-i*.78);
   int k=i%lights.length;
   c.save();c.translate(x,y);c.rotate((float)(11*Math.sin(i*3.1+clock)));
   glow.setShader(halos[k]);glow.setAlpha((int)(210*pulse));if(!eco)c.drawCircle(0,7*d,17*d,glow);
   brush.setColor(0xff48645a);c.drawRoundRect(-2*d,-d,2*d,4*d,d,d,brush);
   brush.setColor(lights[k]);brush.setAlpha((int)(130+125*pulse));c.drawOval(-3.3f*d,3*d,3.3f*d,12*d,brush);
   brush.setColor(0xeaffffff);c.drawOval(-2*d,4*d,-.3f*d,8*d,brush);c.restore();
  }
 }

 static class Particle {float x,y,v,r,phase,bounce;}
 static class Grain {float x,y,m,vx,vy;}
 ArrayList<Grain> falling=new ArrayList<>();
 void spill(int prev,int next){
  if(bank==null)return;
  if(eco){
   float mass=0;for(float m:bank)mass+=m;
   edge=next;bank=new float[Math.max(1,(int)Math.ceil(width()/(5*d)))];edge=prev;
   Arrays.fill(bank,mass/bank.length);return;
  }
  for(int i=0;i<bank.length;i++){
   for(float h=0;h<bank[i];h+=5*d){
    Grain f=new Grain();f.x=(i+.5f)*5*d;f.y=height()-h-2*d;f.m=Math.min(5*d,bank[i]-h);
    falling.add(f);
   }
  }
  for(Grain f:falling){
   float x=prev==1?getWidth()-f.y:prev==2?getWidth()-f.x:prev==3?f.y:f.x;
   float y=prev==1?f.x:prev==2?getHeight()-f.y:prev==3?getHeight()-f.x:f.y;
   edge=next;
   f.x=localX(x,y)+(next>=2?width():0);
   f.y=localY(x,y)+(next==1||next==2?height():0);
   f.vx=d*(rand.nextFloat()-.5f)*130;f.vy=0;
  }
  edge=prev;
 }
 void settleGrains(Canvas c,float dt){
  for(int i=falling.size()-1;i>=0;i--){
   Grain f=falling.get(i);
   f.vx+=1500*d*across*dt;f.vy+=1500*d*down*dt;
   f.x=Math.max(0,Math.min(width()-1,f.x+(f.vx+ax*d)*dt));f.y+=(f.vy+ay*d)*dt;
   int j=Math.min(bank.length-1,(int)(f.x/(5*d)));
   if(f.y>=height()-bank[j]){
    SnowBed.deposit(bank,j,f.m,d);
    int last=falling.size()-1;falling.set(i,falling.get(last));falling.remove(last);
   }else c.drawCircle(f.x,f.y,2.6f*d,brush);
  }
 }
 Particle[] parts=new Particle[155];
 Random rand=new Random();
 Paint brush=new Paint(1);
 SharedPreferences prefs;
 float d=getResources().getDisplayMetrics().density,clock;
 boolean preview;
 View strip;
 WindowManager.LayoutParams stripParams;
 boolean dragging;
 float lastX,lastY;
 long lastTime;
 Chip[] spray=new Chip[420];
 int used;
 static class Chip {float x,y,vx,vy,r;}
 int clearId;
 void syncStrip(float depth){
  if(preview||indoor||Storm.editing||getWindowVisibility()!=VISIBLE)return;
  if(dragging)return;
  syncHandle(depth);
  int height=depth<=0?0:Math.round(Math.min(44*d,Math.max(34*d,depth+14*d)));
  WindowManager wm=getContext().getSystemService(WindowManager.class);
  if(height==0){
   if(strip!=null&&!dragging)detachStrip();
   return;
  }
  if(strip==null){
   strip=new View(getContext());
   strip.setOnTouchListener((v,e)->sweep(e));
   stripParams=new WindowManager.LayoutParams(-1,height,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
   stripParams.gravity=edge==1?Gravity.LEFT:edge==2?Gravity.TOP:edge==3?Gravity.RIGHT:Gravity.BOTTOM;
   if(edge%2==1){stripParams.width=height;stripParams.height=-1;}
   Storm.edgeToEdge(stripParams);
   stripParams.alpha=.1f;
   strip.setClickable(true);
   strip.setContentDescription(Words.text(getContext(),R.string.pxl_swipe_snow_away_alt));
   try{wm.addView(strip,stripParams);}catch(RuntimeException ex){strip=null;}
  }else if(Math.abs(height-(edge%2==1?stripParams.width:stripParams.height))>2*d){
   if(edge%2==1)stripParams.width=height;else stripParams.height=height;
   wm.updateViewLayout(strip,stripParams);
  }
 }
 View handle;
 boolean helper;
 float startX,startY;
 long startTime;
 void syncHandle(float depth){
  WindowManager wm=getContext().getSystemService(WindowManager.class);
  if(!helper||depth<=0){
   if(handle!=null){wm.removeView(handle);handle=null;}
   return;
  }
  if(handle!=null||depth<4*d)return;
  int size=Math.round(42*d);
  WindowManager.LayoutParams lp=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
  Storm.fitDisplay(lp);
  lp.gravity=(edge==1?Gravity.LEFT:Gravity.RIGHT)|(edge==2?Gravity.TOP:Gravity.BOTTOM);
  lp.x=Math.round(12*d);lp.y=Math.round(10*d);
  android.widget.ImageView button=new android.widget.ImageView(getContext());
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
  bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
  bg.setColor(0xe5242428);bg.setStroke(Math.max(1,Math.round(d)),0xb0ffffff);
  button.setBackground(bg);button.setImageResource(R.drawable.ice);
  int pad=Math.round(9*d);button.setPadding(pad,pad,pad,pad);
  button.setContentDescription(Words.text(getContext(),R.string.pxl_clear_snowdrift));
  button.setOnClickListener(v->throwBank(0,0));
  button.setOnTouchListener((v,e)->{
   float x=e.getRawX(),y=e.getRawY();
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     dragging=true;startX=x;startY=y;startTime=e.getEventTime();
     v.setScaleX(.84f);v.setScaleY(.84f);return true;
    case MotionEvent.ACTION_MOVE:
     v.setTranslationX(Math.max(-6*d,Math.min(6*d,(x-startX)*.12f)));
     v.setTranslationY(Math.max(-6*d,Math.min(6*d,(y-startY)*.12f)));
     return true;
    case MotionEvent.ACTION_CANCEL:
    case MotionEvent.ACTION_UP:
     dragging=false;
     v.setScaleX(1);v.setScaleY(1);v.setTranslationX(0);v.setTranslationY(0);
     if(e.getActionMasked()==MotionEvent.ACTION_UP){
      float dx=x-startX,dy=y-startY;
      if(Math.hypot(dx,dy)<6*d)v.performClick();
      else{
       float dt=Math.max(.04f,(e.getEventTime()-startTime)*.001f);
       throwBank(localX(dx,dy)/dt,localY(dx,dy)/dt);
      }
     }
     return true;
   }
   return true;
  });
  try{wm.addView(button,lp);handle=button;}catch(RuntimeException ex){android.util.Log.w("Pxl","Snow control unavailable",ex);}
 }
 void throwBank(float vx,float vy){
  if(bank==null||!collect||!swipe)return;
  used=0;
  scatter(0,width(),Math.max(-2200*d,Math.min(2200*d,vx)),Math.max(-1600*d,Math.min(-160*d,vy)));
  invalidate();
 }
 void detachStrip(){
  if(handle!=null){getContext().getSystemService(WindowManager.class).removeView(handle);handle=null;}
  dragging=false;
  if(strip!=null){
   getContext().getSystemService(WindowManager.class).removeView(strip);
   strip=null;
  }
 }
 protected void onAttachedToWindow(){
  super.onAttachedToWindow();
  prefs.registerOnSharedPreferenceChangeListener(listener);
  configure();
 }
 @Override protected void onWindowVisibilityChanged(int visibility){
  super.onWindowVisibilityChanged(visibility);
  if(!isAttachedToWindow()||prefs==null)return;
  if(visibility==VISIBLE)configure();
  else{track(false);detachStrip();last=0;}
 }
 protected void onDetachedFromWindow(){
  prefs.unregisterOnSharedPreferenceChangeListener(listener);
  track(false);detachStrip();super.onDetachedFromWindow();
 }
 public boolean onTouchEvent(MotionEvent e){
  if(indoor||!preview||!swipe||!collect)return false;
  if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
   float[] a=bank;
   if(a==null||(edge==0?getHeight()-e.getY():edge==1?e.getX():edge==2?e.getY():getWidth()-e.getX())>32*d||!collect)return false;
   getParent().requestDisallowInterceptTouchEvent(true);
  }
  return sweep(e);
 }
 boolean sweep(MotionEvent e){
  if(!collect||!swipe||bank==null)return false;
  int action=e.getActionMasked();
  float x=touchX(e),y=localY(e.getX(),e.getY());
  if(action==MotionEvent.ACTION_DOWN){
   dragging=true;lastX=x;lastY=y;lastTime=e.getEventTime();
   return true;
  }
  if(!dragging)return false;
  if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP)dragging=false;
  if(action!=MotionEvent.ACTION_MOVE&&action!=MotionEvent.ACTION_UP)return true;
  float dx=x-lastX,dy=y-lastY;
  if(Math.abs(dx)+Math.abs(dy)<d&&action!=MotionEvent.ACTION_UP)return true;
  float seconds=Math.max(.008f,(e.getEventTime()-lastTime)/1000f);
  float vx=Math.max(-2600*d,Math.min(2600*d,dx/seconds));
  float vy=Math.max(-2600*d,Math.min(2600*d,dy/seconds));
  scatter(Math.min(lastX,x)-28*d,Math.max(lastX,x)+28*d,vx,vy);
  lastX=x;lastY=y;lastTime=e.getEventTime();invalidate();return true;
 }
 void scatter(float left,float right,float vx,float vy){
  float step=5*d;
  float[] a=bank;
  if(a!=null&&collect){
   for(int j=0;j<a.length;j++){
    float center=(j+.5f)*step;
    if(center<left||center>right)continue;
    for(float z=0;z<a[j]&&used<spray.length;z+=3*d){
     Chip f=spray[used++];f.x=center;f.y=height()-a[j]+z;
     f.vx=vx*(.65f+.55f*rand.nextFloat())+(rand.nextFloat()-.5f)*160*d;
     f.vy=Math.min(0,vy)*.9f-(175+rand.nextFloat()*210)*d-Math.abs(vx)*.23f;
     f.r=d*(1+rand.nextFloat()*1.7f);
    }
    a[j]=0;
   }
  }
 }
 void drawSpray(Canvas c,float dt){
  brush.setColor(tint==0?0xeeffffff:tint);
  for(int i=used-1;i>=0;i--){
   Chip f=spray[i];
   f.vx+=1150*d*dt*across;f.vy+=1150*d*dt*down;f.x+=f.vx*dt;f.y+=f.vy*dt;
   if(f.x<0||f.x>width()||f.y<0||f.y>height()){spray[i]=spray[--used];spray[used]=f;}
   else c.drawCircle(f.x,f.y,f.r,brush);
  }
 }
 long last;
 float[] bank;
 int mode,count;
 float wind;
 boolean collect,swipe;
 final SharedPreferences.OnSharedPreferenceChangeListener listener=(p,key)->configure();
 void configure(){
  mode=indoor?1:prefs.getInt("mode",0);
  int code=prefs.getInt("skyCode",3);
  kind=mode;
  if(mode==1){
   if(code==96||code==99)kind=5;
   else if(code>=71&&code<=77||code==85||code==86)kind=0;
   else if(code>=51)kind=4;
   else if(code==0)kind=9;
   else kind=8;
  }
  int intensity=mode==1&&kind==0?Math.max(1,prefs.getInt("snow",1)):2;
  buildup=prefs.getInt("growthPct",SnowTuning.DEFAULT_BUILDUP)/100f;
  int pref=prefs.getInt("response",SnowTuning.DEFAULT_RESPONSE);
  if(pref!=profile){
   float oldX=gx,oldY=gy;
   track(false);gx=oldX;gy=oldY;profile=pref;
  }
  boolean low=prefs.getBoolean("eco",false);
  if(low!=eco){
   track(false);eco=low;
   if(eco&&bank!=null){
    for(Grain f:falling)SnowBed.deposit(bank,Math.max(0,Math.min(bank.length-1,(int)(f.x/(5*d)))),f.m,d);
    falling.clear();
   }
  }
  style=indoor||kind!=0&&kind!=2?0:prefs.getInt("snowType",0);
  shape=indoor?0:prefs.getInt("shape",0);
  size=indoor?1:prefs.getInt("size",100)/100f;
  speed=indoor?1:prefs.getInt("speed",100)/100f;
  tint=indoor?0:prefs.getInt("tint",0);
  if(kind==7&&stamp!=prefs.getLong("sprite",0)){
   stamp=prefs.getLong("sprite",0);sprite=BitmapFactory.decodeFile(getContext().getFileStreamPath("sprite.png").getPath());
  }
  if(kind==7)imagePaint.setColorFilter(tint==0?null:new PorterDuffColorFilter(tint,PorterDuff.Mode.SRC_IN));
  wind=mode==1?Math.max(-90,Math.min(90,prefs.getFloat("wind",0)*2)):12;
  float density=indoor?.52f:prefs.getInt("amount",65)/100f;
  count=Math.min(parts.length,Math.round((preview?46:145)*density*intensity/2.5f*(style==2?2:1)*(kind==3||kind==7||kind==6?.45f:1)));
  if(kind==8||kind==9)count=0;
  if(eco)count=Math.round(count*.58f);
  track(getWindowVisibility()==VISIBLE&&!indoor&&count>0&&prefs.getBoolean("tilt",true));
  collect=!indoor&&(kind==0||kind==2)&&!prefs.getBoolean("noPile",false);
  swipe=prefs.getBoolean("swipe",true);
  helper=prefs.getBoolean("helper",true);
  int serial=prefs.getInt("clear",0);
  if(!swipe||!collect||serial!=clearId||(!helper&&handle!=null))detachStrip();
  if(!collect||serial!=clearId){
   if(bank!=null)Arrays.fill(bank,0);
   falling.clear();used=0;clearId=serial;
  }
  invalidate();
 }
 int[] lights={0xffff4242,0xffffda80,0xff88ffe1,0xfffffaf0};
 Flakes(Context c,boolean preview){
  super(c);this.preview=preview;prefs=Tile.prefs(c);
  sensors=c.getSystemService(SensorManager.class);
  shapes();linear=sensors.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
  sensor=sensors.getDefaultSensor(Sensor.TYPE_GRAVITY);
  if(sensor==null)sensor=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
  halos=new Shader[lights.length];
  for(int i=0;i<lights.length;i++)halos[i]=new RadialGradient(0,7*d,17*d,lights[i],lights[i]&0xffffff,Shader.TileMode.CLAMP);
  for(int i=0;i<parts.length;i++)parts[i]=new Particle();
  for(int i=0;i<spray.length;i++)spray[i]=new Chip();
 }
 void reset(Particle f,boolean initial){
  f.x=rand.nextFloat()*width();f.y=initial?rand.nextFloat()*height():0;
  f.r=d*(.65f+rand.nextFloat()*1.7f);f.v=0;f.bounce=0;f.phase=rand.nextFloat()*6;
 }
 protected void onSizeChanged(int w,int h,int ow,int oh){
  detachStrip();float[] old=bank;
  bank=new float[Math.max(1,(int)Math.ceil(width()/(5*d)))];
  if(old!=null)for(int j=0;j<old.length;j++)bank[j*bank.length/old.length]+=old[j];
  used=0;for(Particle f:parts)reset(f,true);
 }
 void drawParticle(Canvas c,Particle f){
  float r=f.r*size;
  brush.setColor(tint!=0?tint:kind==4?0xffa4daff:kind==5?0xffd0eaff:kind==6?0xffffda63:kind==3?(f.phase<2?0xffed472e:f.phase<4?0xffffa12b:0xffffcf50):-1);
  brush.setAlpha(Math.min(255,(int)(80+70*f.r/d)));
  if(kind==4){
   brush.setStrokeWidth(Math.max(d*.55f,r*.67f));
   c.drawLine(f.x,f.y,f.x+across*r*9,f.y+down*r*9,brush);return;
  }
  if(kind==6){
   brush.setAlpha((int)(135+110*Math.sin(clock*3+f.phase)));c.drawCircle(f.x,f.y,r,brush);
   brush.setAlpha(25);c.drawCircle(f.x,f.y,r*3,brush);return;
  }
  if(kind==5){c.drawCircle(f.x,f.y,r*1.6f,brush);return;}
  if(kind==7&&sprite!=null){
   float w=r*7,h=w*sprite.getHeight()/sprite.getWidth();
   if(h>w){w*=w/h;h=r*7;}
   dst.set(f.x-w,f.y-h,f.x+w,f.y+h);c.drawBitmap(sprite,null,dst,imagePaint);return;
  }
  if(kind!=3&&shape==0){c.drawCircle(f.x,f.y,r,brush);return;}
  c.save();c.translate(f.x,f.y);c.rotate(57*f.phase+clock*48);
  float scale=r*(kind==3?5:shape==1?3.5f:2.6f);c.scale(scale,scale);
  if(kind==3)c.drawPath(leaf,brush);
  else{
   brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(.16f);brush.setStrokeCap(Paint.Cap.ROUND);
   c.drawPath(shape==1?crystal:ice,brush);brush.setStyle(Paint.Style.FILL);
  }
  c.restore();
 }
 Atmosphere clouds;
 void sky(Canvas c){
  boolean day=prefs.getBoolean("daylight",true);
  brush.setColor(tint!=0?tint:kind==8?0xffcbd3e1:day?0xffffce72:0xffadcfff);
  if(kind==8){
   if(!prefs.getBoolean("clouds",true)){last=0;return;}
   if(clouds==null)clouds=new Atmosphere(getResources());
   clouds.draw(c,getWidth(),getHeight(),d,clock,prefs.getInt("skyCode",3),day,eco,wind);
  }else{
   float x=getWidth()*.77f,y=155*d;
   for(int i=0;i<9;i++){
    brush.setAlpha(11);c.drawCircle(x,y,d*(19+8*i+5*(float)Math.sin(clock+i*.23)),brush);
   }
   brush.setAlpha(66);c.drawCircle(x,y,18*d,brush);
   if(day){
    brush.setStrokeWidth(1.5f*d);
    for(int j=0;j<12;j++){
     double a=j*Math.PI/6+clock*.19;
     float u=d*(float)Math.cos(a),v=d*(float)Math.sin(a);
     c.drawLine(x+24*u,y+24*v,x+33*u,y+33*v,brush);
    }
   }
   for(int i=0;i<25;i++){
    brush.setAlpha((int)(87+72*Math.cos(clock*1.7+i)));c.drawCircle(i*91*d%width(),(i*137+clock*5)*d%height(),d,brush);
   }
  }
  postInvalidateDelayed(eco?100:38);
 }
 protected void onDraw(Canvas c){
  long now=System.nanoTime();
  float dt=last==0?0:Math.min(.06f,(now-last)*1e-9f);last=now;clock+=dt;
  if(width()<=0||height()<=0||bank==null)return;
  if(kind==8||kind==9){sky(c);return;}
  if(mode==2)garland(c);
  float drag=(float)Math.exp(-5*dt);kickX*=drag;kickY*=drag;
  c.save();align(c);
  int w=width(),h=height();
  float step=5*d,depth=0;
  float[] a=bank;
  brush.setColor(tint==0?0xeaffffff:tint);
  if(collect){
   if(!eco){
    SnowBed.flow(bank,d,across+ax*.003f,down,dt);
    settleGrains(c,dt);
    if(Math.hypot(ax,ay)>285&&!dragging){
     for(int j=0;j<a.length;j++)if(a[j]>0){
      Grain f=new Grain();f.x=(j+.5f)*step;f.y=h-a[j];
      f.vx=ax*d*.7f;f.vy=-d*(130+Math.abs(ay)*.65f+rand.nextFloat()*105);
      f.m=Math.min(a[j],4*d);a[j]-=f.m;falling.add(f);
     }
    }
   }
   float melt=dt*d*.15f*Math.min(1f,buildup);
   for(int j=0;j<a.length;j++){
    if(a[j]<=0)continue;
    a[j]=Math.max(0,a[j]-melt);
    depth=Math.max(depth,a[j]);
    c.drawRoundRect(j*step,h-a[j],(j+1)*step+d,h,2*d,2*d,brush);
   }
  }
  float decay=(float)Math.exp(-2*dt);
  for(int i=0;i<count;i++){
   Particle f=parts[i];
   float terminal=f.r*speed*(kind==4?270:kind==5?170:kind==6?7:style==1?15:style==2?92:42);
   float delta=terminal-f.v;
   float travel=terminal*dt-delta*(1-decay)*.5f;
   f.y+=travel*down+ay*d*dt;
   if(kind==5){f.y+=f.bounce*dt;f.bounce=Math.min(0,f.bounce+1350*d*dt);}
   if(f.y<0)f.y+=h;
   f.v=terminal-delta*decay;
   f.x+=travel*across+d*dt*(ax+wind+(style==2?175+65*(float)Math.sin(clock*3):0)+(kind==3?55:18)*(float)Math.sin(clock+f.phase));
   if(f.x>=w||f.x<0)f.x=(f.x%w+w)%w;
   if(f.y>=h-44*d){
    int j=Math.min(a.length-1,(int)(f.x/step));
    if(f.y>=h-a[j]){
     if(collect){
      if(j>0&&a[j-1]+d<a[j])j--;
      else if(j+1<a.length&&a[j+1]+d<a[j])j++;
      a[j]=Math.max(a[j],Math.min(24*d,a[j]+f.r*2.2f*buildup));
     }
     if(kind==5&&f.phase>=0){f.bounce=-f.v-200*d;f.y=h-1;f.phase=-1;}else reset(f,false);
    }
   }
   drawParticle(c,f);
  }
  drawSpray(c,dt);
  c.restore();
  syncStrip(collect&&swipe?depth:0);
  if(count>0||used>0||mode==2||!falling.isEmpty()){if(eco)postInvalidateDelayed(34);else postInvalidateOnAnimation();}
  else if(depth>0)postInvalidateDelayed(50);
  else last=0;
 }
}
