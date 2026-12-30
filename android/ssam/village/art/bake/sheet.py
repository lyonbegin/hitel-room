import glob,os,sys
from look import *
from PIL import ImageDraw
A,E=[np.array([int(s[i:i+2],16)/255 for i in(1,3,5)]) for s in('#efb49a','#cf5a48')]
ks=sorted(os.path.basename(f)[:-4] for f in glob.glob(OUT+'*.npz') if os.path.basename(f).startswith(sys.argv[1]));W=Image.new('RGB',(1900,1900),(150,190,200));D=ImageDraw.Draw(W);x=y=h=0
for k in ks:
    d=np.load(OUT+k+'.npz');c=d['c'].astype(float);a=c[...,3:];q=tone(c[...,:3]/np.maximum(a,.001));m=d['m'].astype(float);e=np.clip(m[...,0]+m[...,1]-1,0,1)[...,None];ma=np.clip(m[...,:1]-e,0,1);me=np.clip(m[...,1:2]-e,0,1);q=q*(1-ma-me)+q*A*ma+q*E*me
    i=Image.fromarray((np.dstack([np.clip(q,0,1),np.clip(a,0,1)])*255).astype('uint8'))
    if i.height>420:i=i.crop((0,0,i.width,420))
    if x+i.width>1900:x=0;y+=h+16;h=0
    W.paste(i,(x,y),i);D.text((x+4,y+i.height),k.replace('i_',''),fill=(20,20,20));x+=i.width+8;h=max(h,i.height)
W.crop((0,0,1900,min(1900,y+h+16))).save('/tmp/w/bake/v.png');print(len(ks))
