# 구운 조각을 한 장으로 모으고 art.js 로 묶는다
import glob,os,io,sys,json,base64,numpy as np,cv2
from PIL import Image
sys.path.insert(0,'/tmp/w/bake')
from look import tone
O='/tmp/w/bake/o/';W=2048;pad=6;L=[]
for f in glob.glob(O+'*.npz'):
    k=os.path.basename(f)[:-4];d=np.load(f);c=d['c'].astype(float);a=np.clip(c[...,3],0,1);q=np.clip(tone(c[...,:3]/np.maximum(a[...,None],.02)),0,1);m=np.clip(d['m'].astype(float)/np.maximum(a[...,None],.02),0,1);z=d['z'];ok=a>.5
    lo,hi=float(z[ok].min())-.02,float(z[ok].max())+.02;r=np.clip((z-lo)/(hi-lo),0,1);cx,cy,w,h=[float(v) for v in d['o']]
    if k=='pool1':pass
    # 가장자리 바깥을 가까운 색으로 채운다
    bad=(a<.35).astype(np.uint8);_,lb=cv2.distanceTransformWithLabels(bad,cv2.DIST_L2,5,labelType=cv2.DIST_LABEL_PIXEL);idx=np.zeros(lb.max()+1,int);g=np.flatnonzero(bad.ravel()==0);idx[lb.ravel()[g]]=g;P=idx[lb.ravel()];q=q.reshape(-1,3)[P].reshape(q.shape);r=r.ravel()[P].reshape(r.shape);m=m.reshape(-1,2)[P].reshape(m.shape)
    L.append((k,np.dstack([q,a]),np.dstack([r,m]),[cx,cy,w,h,lo,hi]))
# 캐릭터 다섯
H=dict(ru=1.62,pio=1.75,seria=2.15,momo=1.5,pop=1.3);ports=[]
for i,(n,hh) in enumerate(H.items()):
    im=Image.open(f'/tmp/w/bl/t/{n}.png').convert('RGBA');h=int(hh*132);w=int(h*im.width/im.height);p=np.asarray(im.convert('RGBa').resize((w,h),Image.LANCZOS).convert('RGBA')).astype(float)/255
    if n=='pio':
        # 받침대: 황동 막대가 닿는 곳에 작은 받침
        cv=p.copy();x=int(w*.245);cv2.ellipse(cv,(x,h-3),(int(w*.075),3),0,0,360,(.78,.58,.24,1),-1,cv2.LINE_AA);p=cv
    a=p[...,3];bad=(a<.35).astype(np.uint8);_,lb=cv2.distanceTransformWithLabels(bad,cv2.DIST_L2,5,labelType=cv2.DIST_LABEL_PIXEL);idx=np.zeros(lb.max()+1,int);g=np.flatnonzero(bad.ravel()==0);idx[lb.ravel()[g]]=g;q=p[...,:3].reshape(-1,3)[idx[lb.ravel()]].reshape(h,w,3)
    r=np.repeat(np.linspace(1,0,h)[:,None],w,1);L.append((f'f{i}',np.dstack([q,a]),np.dstack([r,0*r,0*r]),[0,hh/2,hh*w/h,hh,.05,.05+.55*hh]))
    t=im.copy();t.thumbnail((176,176));c=Image.new('RGBA',(184,184));c.paste(t,((184-t.width)//2,(184-t.height)//2));b=io.BytesIO();c.save(b,'WEBP',quality=86,method=6);ports.append(b.getvalue())
L.sort(key=lambda v:-v[1].shape[0]);x=y=pad;rh=0;pos={}
for k,c,*_ in L:
    h,w=c.shape[:2]
    if x+w+pad>W:x=pad;y+=rh+pad*2;rh=0
    pos[k]=(x,y);x+=w+pad*2;rh=max(rh,h)
Hh=(y+rh+pad+3)//4*4;C=np.zeros((Hh,W,4));D=np.zeros((Hh,W,3));M={}
for k,c,d,o in L:
    h,w=c.shape[:2];x,y=pos[k];cc=np.pad(c,((pad-1,)*2,(pad-1,)*2,(0,0)),'edge');cc[:pad-1,:,3]=cc[-pad+1:,:,3]=0;cc[:,:pad-1,3]=cc[:,-pad+1:,3]=0;C[y-pad+1:y+h+pad-1,x-pad+1:x+w+pad-1]=cc;D[y-pad+1:y+h+pad-1,x-pad+1:x+w+pad-1]=np.pad(d,((pad-1,)*2,(pad-1,)*2,(0,0)),'edge')
    M[k]=[round(v,5) for v in(x/W,y/Hh,(x+w)/W,(y+h)/Hh,*o)]
def enc(im,**k):b=io.BytesIO();im.save(b,'WEBP',method=6,**k);return b.getvalue()
u8=lambda a:(np.clip(a,0,1)*255+.5).astype(np.uint8)
D[...,1:]=np.round(D[...,1:]*15)/15
c=enc(Image.fromarray(u8(C)),quality=88,alpha_quality=90,exact=True);d=enc(Image.fromarray(u8(D)),lossless=True)
fb=cv2.resize(cv2.imread('/tmp/w/bl/t/fiber.png',0),(512,512),interpolation=cv2.INTER_AREA);f=enc(Image.fromarray(fb).convert('RGB'),quality=80)
B=[enc(Image.open(p).convert('RGB').resize((540,1156),Image.LANCZOS),quality=78) for p in sorted(glob.glob('/tmp/w/bake/back?.png'))]
U=lambda b:'data:image/webp;base64,'+base64.b64encode(b).decode()
out=sys.argv[1];open(out,'w').write('window.ART='+json.dumps(dict(m=M,c=U(c),d=U(d),f=U(f),b=[U(b) for b in B],p=[U(b) for b in ports]),separators=(',',':')))
print('조각',len(M),'한 장',W,Hh,'색',len(c)//1024,'깊이',len(d)//1024,'배경',[len(b)//1024 for b in B],'모두',os.path.getsize(out)//1024,'KB')
