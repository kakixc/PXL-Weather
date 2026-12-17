from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
import math
def line(*pts):
 out=set()
 for (x,y),(a,b) in zip(pts,pts[1:]):
  n=max(abs(a-x),abs(b-y),1)
  for i in range(n+1):out.add((round(x+(a-x)*i/n),round(y+(b-y)*i/n)))
 return out
def move(s,x,y):return {(a+x,b+y) for a,b in s}
def ring(x,y,r):
 return {(i,j) for i in range(17) for j in range(17) if abs(math.hypot(i-x,j-y)-r)<.53}
sun=ring(8,8,4)
for i in range(8):
 t=i*math.pi/4
 sun|=line(*[(8+round(k*math.cos(t)),8+round(k*math.sin(t))) for k in (6,8)])
moon=line((8,1),(5,2),(2,5),(1,8),(2,11),(5,14),(8,15),(11,14),(14,11),(15,8),(13,9),(10,9),(7,6),(7,3),(8,1))
moon|=line((12,1),(12,5))|line((10,3),(14,3))
cloud=line((4,5),(5,3),(7,2),(9,2),(11,3),(12,5),(14,5),(16,7),(16,9),(14,11),(2,11),(0,9),(0,7),(2,5),(4,5))
rain=move(cloud,0,-1)
for x in [4,8,12]:rain|=line((x,12),(x-1,15))
fog=set()
for y in [3,6,9,12]:
 x=y%2*3;fog|=line((x,y),(x+13,y))
snow=set()
for k in range(6):
 t=k*math.pi/3
 def pt(x,y):return (8+round(x*math.cos(t)+y*math.sin(t)),8+round(x*math.sin(t)-y*math.cos(t)))
 for pts in [[(0,0),(0,8)],[(-2,6),(0,4),(2,6)]]:snow|=line(*(pt(*z) for z in pts))
bolt=move(cloud,0,-2)-line((6,9),(10,9))
bolt|=line((10,6),(6,11),(10,11),(6,16))
part=move(cloud,0,4)|{(x,y) for x,y in ring(5,6,4) if x<=4 or y<=4}|{(5,0),(0,1),(0,6),(10,1),(11,5)}
night=move(cloud,0,4)|line((7,0),(4,1),(2,3),(2,6),(3,7))|line((7,0),(6,3),(7,4),(10,4))
wind=line((1,5),(9,5),(11,3),(10,1),(8,1),(7,2))|line((0,8),(14,8),(16,6),(15,4),(14,4))|line((2,11),(10,11),(12,13),(11,15),(9,15),(8,14))
drop=line((8,0),(3,8),(3,12),(6,15),(10,15),(13,12),(13,8),(8,0))|line((6,10),(6,11),(8,13))
refresh={(x,y) for x,y in ring(8,8,6) if not(x>11 and 5<y<9)}|line((10,5),(14,5),(14,1))
icons=[sun,moon,part,night,move(cloud,0,1),fog,rain,snow,bolt,wind,drop,refresh]
f=FontBuilder(1000,isTTF=True)
m={0xe000+i:'symbol'+str(i) for i in range(len(icons))}
f.setupGlyphOrder(['.notdef']+list(m.values()));f.setupCharacterMap(m)
glyphs={'.notdef':TTGlyphPen(None).glyph()};metrics={'.notdef':(1000,0)}
for dots,name in zip(icons,m.values()):
 p=TTGlyphPen(None)
 for x,y in sorted(dots):
  a=500+(x-8)*56;b=500-(y-8)*56;r=24
  p.moveTo((a,b+r))
  for u,v in [(1,1),(1,0),(1,-1),(0,-1),(-1,-1),(-1,0),(-1,1),(0,1)]:
   if u*v:control=(a+u*r,b+v*r)
   else:p.qCurveTo(control,(a+u*r,b+v*r))
  p.closePath()
 g=p.glyph();g.recalcBounds(None);glyphs[name]=g;metrics[name]=(1000,g.xMin)
f.setupGlyf(glyphs);f.setupHorizontalMetrics(metrics);f.setupHorizontalHeader(ascent=1000,descent=0)
f.setupNameTable({'familyName':'Pxl Sky','styleName':'Regular','psName':'PxlSky-Regular','fullName':'Pxl Sky Regular'})
f.setupOS2(sTypoAscender=1000,sTypoDescender=0,usWinAscent=1000,usWinDescent=0)
f.setupPost();f.setupMaxp();f.save('res/font/sky.ttf')
