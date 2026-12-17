from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
rows=[
[14,17,17,17,17,17,14],[4,12,4,4,4,4,14],[14,17,1,2,4,8,31],
[30,1,1,14,1,1,30],[2,6,10,18,31,2,2],[31,16,16,30,1,17,14],
[14,16,16,30,17,17,14],[31,1,2,4,8,8,8],[14,17,17,14,17,17,14],[14,17,17,15,1,1,14],
[0,0,0,7],[2,5,2],[0,0,0,31],[0,0,2,0,0,2],[0]]
m={ord(k):'g'+str(i) for i,k in enumerate('0123456789-°—: ')}
f=FontBuilder(1000,isTTF=True)
f.setupGlyphOrder(['.notdef']+list(m.values()))
f.setupCharacterMap(m)
glyphs={'.notdef':TTGlyphPen(None).glyph()}
metrics={'.notdef':(600,0)}
for i,name in enumerate(m.values()):
 p=TTGlyphPen(None)
 w=3 if i in (10,11,13,14) else 5
 for y,bits in enumerate(rows[i]):
  for x in range(w):
   if bits & 1<<(w-1-x):
    a=70+x*120;b=90+(6-y)*120;r=50
    p.moveTo((a,b+r))
    for u,v in [(1,1),(1,0),(1,-1),(0,-1),(-1,-1),(-1,0),(-1,1),(0,1)]:
     if u*v:control=(a+u*r,b+v*r)
     else:p.qCurveTo(control,(a+u*r,b+v*r))
    p.closePath()
 g=p.glyph();g.recalcBounds(None);glyphs[name]=g;metrics[name]=(w*120+24,g.xMin)
f.setupGlyf(glyphs);f.setupHorizontalMetrics(metrics)
f.setupHorizontalHeader(ascent=940,descent=-60)
f.setupNameTable({'familyName':'Pxl Dots','styleName':'Regular','psName':'PxlDots-Regular','fullName':'Pxl Dots Regular'})
f.setupOS2(sTypoAscender=940,sTypoDescender=-60,usWinAscent=940,usWinDescent=60)
f.setupPost();f.setupMaxp();f.save('res/font/pxl.ttf')
