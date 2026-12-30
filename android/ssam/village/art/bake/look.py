import numpy as np,sys
from PIL import Image
OUT='/tmp/w/bake/o/'
def tone(x):x=np.maximum(x,0);y=np.where(x<.72,x,.72+.28*(1-np.exp(-(x-.72)/.28*1.0)));return np.where(y<=.0031308,y*12.92,1.055*y**(1/2.4)-.055)
if __name__=='__main__':
    A,E=[np.array([int(s[i:i+2],16)/255 for i in(1,3,5)]) for s in(sys.argv[2],sys.argv[3])];ks=sys.argv[1].split(',');W=Image.new('RGB',(1500,1500),(150,190,200));x=y=h=0
    for k in ks:
        d=np.load(OUT+k+'.npz');c=d['c'].astype(float);a=c[...,3:];q=tone(c[...,:3]/np.maximum(a,.001));m=d['m'].astype(float);e=np.clip(m[...,0]+m[...,1]-1,0,1)[...,None];ma=np.clip(m[...,:1]-e,0,1);me=np.clip(m[...,1:2]-e,0,1);q=q*(1-ma-me)+q*A*ma+q*E*me
        i=Image.fromarray((np.dstack([np.clip(q,0,1),np.clip(a,0,1)])*255).astype('uint8'))
        if x+i.width>1500:x=0;y+=h+6;h=0
        W.paste(i,(x,y),i);x+=i.width+6;h=max(h,i.height)
    W.crop((0,0,1500,min(1500,y+h+6))).save('/tmp/w/bake/v.png')
