# 구운 캐릭터를 cast.js로 묶는다: python3 pack.py 구운폴더 ../../../app/src/main/assets/village
import sys,os,io,json,base64,numpy as np,cv2
from PIL import Image
src,out=sys.argv[1],sys.argv[2];KS='ru pio seria momo pop kettle crate dough boiler shroom hippo hedge'.split();PPU=140;S_=.88;W=4096;pad=4
def tone(x):x=np.maximum(x,0);y=np.where(x<.72,x,.72+.28*(1-np.exp(-(x-.72)/.28)));return np.where(y<=.0031308,y*12.92,1.055*y**(1/2.4)-.055)
def grow(a,imgs,th):
    bad=(a<th).astype(np.uint8);_,lb=cv2.distanceTransformWithLabels(bad,cv2.DIST_L2,5,labelType=cv2.DIST_LABEL_PIXEL);ix=np.zeros(lb.max()+1,int);g=np.flatnonzero(bad.ravel()==0);ix[lb.ravel()[g]]=g;P=ix[lb.ravel()];return [i.reshape(-1,*i.shape[2:])[P].reshape(i.shape) for i in imgs]
def enc(im,**k):b=io.BytesIO();im.save(b,'WEBP',method=6,**k);return 'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode()
B=[];pics=[]
for k in KS:
    F=[[np.load(f'{src}/{k}_{d}_{i}.npz') for i in range(9)] for d in(0,1)];A=[[np.clip(f['c'][...,3].astype(float),0,1) for f in r] for r in F];U=np.max([a for r in A for a in r],0)>.02;ys,xs=np.where(U);y0,y1,x0,x1=max(0,ys.min()-2),ys.max()+3,max(0,xs.min()-2),xs.max()+3;n=U.shape[0]
    lo=min(float(f['z'][(a>.5)&(f['z']>-50)].min()) for r,q in zip(F,A) for f,a in zip(r,q))-.02;hi=max(float(f['z'][(a>.5)&(f['z']>-50)].max()) for r,q in zip(F,A) for f,a in zip(r,q))+.02;w,h=round((x1-x0)*S_),round((y1-y0)*S_);cw,ch=(w+2*pad+1)//2*2,(h+2*pad+1)//2*2;img=np.zeros((2*ch,9*cw,4),np.uint8);dep=np.zeros((ch,9*cw//2+1,3),np.uint8)
    for d in(0,1):
        for i in range(9):
            a=A[d][i];c=np.clip(tone(F[d][i]['c'][...,:3].astype(float)/np.maximum(a[...,None],.02)),0,1);z=F[d][i]['z'];c,=grow(a,[c],.35);z,=grow(((a>.5)&(z>-50)).astype(float),[z],.5);r=np.clip((z-lo)/(hi-lo),0,1)
            im=cv2.resize(np.dstack([c,a])[y0:y1,x0:x1],(w,h),interpolation=cv2.INTER_AREA);p=np.pad(im,((pad,ch-h-pad),(pad,cw-w-pad),(0,0)),'edge');p[:pad,:,3]=p[pad+h:,:,3]=0;p[:,:pad,3]=p[:,pad+w:,3]=0;img[d*ch:(d+1)*ch,i*cw:(i+1)*cw]=(np.clip(p,0,1)*255+.5).astype(np.uint8)
            q=np.pad(cv2.resize(r[y0:y1,x0:x1].astype(np.float32),(w,h),interpolation=cv2.INTER_AREA),((pad,ch-h-pad),(pad,cw-w-pad)),'edge');dep[d*ch//2:(d+1)*ch//2,i*cw//2:(i+1)*cw//2,0]=(cv2.resize(q,(cw//2,ch//2),interpolation=cv2.INTER_AREA)*255+.5).astype(np.uint8)
            if d==0 and i==8:
                m=Image.fromarray((np.dstack([c,a])[ys.min():ys.max()+1,xs.min():xs.max()+1]*255).astype(np.uint8));s=max(m.size);t=Image.new('RGBA',(s,s));t.paste(m,((s-m.width)//2,s-m.height));pics.append(enc(t.resize((200,200),Image.LANCZOS),quality=84))
    # 칸 전체(여백 포함)가 놓일 자리. 그림 가운데는 위로 .62
    u=1/PPU/S_;cx=((x0+x1)/2-n/2)/PPU+(cw/2-pad-w/2)*u;cy=.62-((y0+y1)/2-n/2)/PPU-(ch/2-pad-h/2)*u;B.append((img,dep,cw,ch,[cx,cy,cw*u,ch*u,lo,hi]))
x=y=rh=0;P=[]
for j in sorted(range(len(B)),key=lambda j:-B[j][3]):
    w,h=B[j][0].shape[1],B[j][0].shape[0]
    if x+w>W:x=0;y+=rh;rh=0
    P.append((j,x,y));x+=w;rh=max(rh,h)
H=(y+rh+3)//4*4;C=np.zeros((H,W,4),np.uint8);D=np.zeros((H//2,W//2,3),np.uint8);f=[None]*len(B)
for j,x,y in P:
    img,dep,cw,ch,o=B[j];C[y:y+2*ch,x:x+9*cw]=img;D[y//2:y//2+ch,x//2:x//2+9*cw//2]=dep[:,:9*cw//2];f[j]=[round(v,6) for v in(x/W,y/H,cw/W,ch/H,*o)]
# 눌러 담으면 빨강만 쓰는 깊이에 다른 색이 섞여 얼룩이 진다
c=enc(Image.fromarray(C),quality=90,alpha_quality=92,exact=True);d=enc(Image.fromarray(D),lossless=True);open(out+'/cast.js','w').write('window.CAST='+json.dumps(dict(f=f,p=pics,c=c,d=d),separators=(',',':')));print('캐릭터',len(B),W,'x',H,len(c)//1024,len(d)//1024,'KB')
