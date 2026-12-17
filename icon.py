import math
from pathlib import Path
lines=[]
for k in range(6):
 t=k*math.pi/3
 def pt(x,y):return '%.3f,%.3f'%(54+x*math.cos(t)-y*math.sin(t),54+x*math.sin(t)+y*math.cos(t))
 lines+=['M'+pt(0,-8)+' L'+pt(0,-27),'M'+pt(-8,-20)+' L'+pt(0,-14)+' L'+pt(8,-20),'M'+pt(0,-8)+' L'+pt(6.928,-4)]
path=' '.join(lines)
Path('Pxl-weather.svg').write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="1080" height="1080"><circle cx="54" cy="54" r="54" fill="#DDD7FF"/><path d="{path}" fill="none" stroke="#201B33" stroke-width="5.6" stroke-linecap="round" stroke-linejoin="round"/></svg>')
Path('res/drawable/crystal.xml').write_text(f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108"><path android:pathData="{path}" android:strokeColor="@color/ink" android:strokeWidth="5.6" android:strokeLineCap="round" android:strokeLineJoin="round"/></vector>')
