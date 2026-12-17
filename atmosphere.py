# Procedural alpha maps for Android. The two edge pixels on x wrap seamlessly.
from PIL import Image
import numpy as np
from scipy.ndimage import map_coordinates
rng=np.random.default_rng(9987)
y,x=np.mgrid[0:192,0:640];x=x/640;y=y/192
def cloud(X,Y,k,h):
 return map_coordinates(rng.normal(size=(h,k)),[Y*h,X*k],order=3,mode="grid-wrap")
def bake(name,a,color):
 data=np.zeros(x.shape+(4,),np.uint8)
 data[:,:,:3]=color
 data[:,:,3]=np.clip(a*255,0,255).astype('uint8')
 Image.fromarray(data).save('res/drawable-nodpi/'+name+'.png',optimize=True)
t=cloud(x,y,5,2)
u=x+.026*t;v=y+.08*cloud(x,y,7,3)
density=sum(cloud(u,v,8*2**i,3*2**i)*.56**i for i in range(6))
mask=np.maximum(0,1-y**1.5)**2
bake('overcast',mask*np.clip(.7+density*.41,0,1),[187,206,233])
b=cloud(x,y,4,2)
v=y+.06*b
mist=sum(cloud(x,v,4*2**i,6*2**i)*.56**i for i in range(5))
bake('mist',np.sin(np.pi*y)**2*np.clip(.42+.35*mist,0,1),[195,208,218])
