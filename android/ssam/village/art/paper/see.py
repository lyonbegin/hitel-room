import sys,numpy as np
sys.path.insert(0,'/tmp/w/bake')
from look import tone
from PIL import Image
K=int(sys.argv[2]) if len(sys.argv)>2 else 2
W=Image.new('RGB',(1800,2600),(46,110,112));x=y=h=0
for k in sys.argv[1].split(','):
    d=np.load(f'/tmp/w/diy/o3/{k}.npz');c=d['c'].astype(float);a=c[...,3:];q=tone(c[...,:3]/np.maximum(a,.001));i=Image.fromarray((np.dstack([np.clip(q,0,1),np.clip(a,0,1)])*255).astype('uint8'));i=i.resize((i.width*K,i.height*K),Image.LANCZOS)
    if x+i.width>1800:x=0;y+=h+8;h=0
    W.paste(i,(x,y),i);x+=i.width+8;h=max(h,i.height)
W.crop((0,0,1800,min(2600,y+h+8))).save('/tmp/w/pw/v.png')
