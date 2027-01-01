# 구운 조각을 마을 하나의 옷으로 묶는다: python3 pack.py 조각폴더 배경.png 마을번호(0~7) ../../../app/src/main/assets/village
# 배경 자리에 - 를 쓰면 이미 있는 skin번호.js의 색과 배경은 두고 그림만 다시 묶는다
# 나오는 것: skin번호.js(자리, 윤곽, 색, 배경), art번호.js(마을 안에서 쓰는 그림), small번호.js(첫 화면에서 쓰는 가로세로 절반 그림)
# 조각은 네모가 아니라 윤곽(꼭짓점 여덟 이하)대로 오려 맞물리게 담는다
# 깊이 그림은 빨강에 깊이, 초록에 밤에 켜지는 창을 담고 게임도 그 두 칸만 올린다. 마을 안의 깊이를 줄이면 창살이 흐려지니 줄이지 않는다
import sys,os,io,json,glob,base64,numpy as np,cv2
from PIL import Image,ImageFilter
src,bg,idx,out=sys.argv[1],sys.argv[2],int(sys.argv[3]),sys.argv[4];here=os.path.dirname(os.path.abspath(__file__));W,HM=2048,4096;G=2;FILL=float(os.environ.get('FILL','6'))
def tone(x):x=np.maximum(x,0);y=np.where(x<.72,x,.72+.28*(1-np.exp(-(x-.72)/.28)));return np.where(y<=.0031308,y*12.92,1.055*y**(1/2.4)-.055)
def grow(a,imgs,th=.35):
    # 가장자리 바깥을 가장 가까운 색과 깊이로 채워 테두리가 지저분해지지 않게 한다
    bad=(a<th).astype(np.uint8)
    if bad.all():return imgs
    _,lb=cv2.distanceTransformWithLabels(bad,cv2.DIST_L2,5,labelType=cv2.DIST_LABEL_PIXEL);ix=np.zeros(lb.max()+1,int);g=np.flatnonzero(bad.ravel()==0);ix[lb.ravel()[g]]=g;P=ix[lb.ravel()];return [i.reshape(-1,*i.shape[2:])[P].reshape(i.shape) for i in imgs]
def outline(A,n=8,m=1.6):
    # 그림을 다 품는 볼록한 윤곽을 m점 부풀린 뒤, 넓이가 가장 적게 느는 변부터 없애 꼭짓점을 n개 이하로 줄인다
    c,_=cv2.findContours(A,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE);c=np.vstack(c)[:,0].astype(float)+.5;t=np.arange(16)*np.pi/8;r=(m+.5)/np.cos(np.pi/16)
    P=cv2.convexHull((c[:,None]+r*np.c_[np.cos(t),np.sin(t)][None]).reshape(-1,2).astype(np.float32))[:,0].astype(float)
    while len(P)>n:
        best=None
        for i in range(len(P)):
            a,b,c_,d=P[i-1],P[i],P[(i+1)%len(P)],P[(i+2)%len(P)];u,v=b-a,c_-d;q=u[0]*v[1]-u[1]*v[0]
            if abs(q)<1e-9:continue
            s=((d-a)[0]*v[1]-(d-a)[1]*v[0])/q;k=((d-a)[0]*u[1]-(d-a)[1]*u[0])/q
            if s<1 or k<1:continue
            x=a+u*s;e=abs((c_-b)[0]*(x-b)[1]-(c_-b)[1]*(x-b)[0])/2
            if best is None or e<best[0]:best=(e,i,x)
        if best is None:break
        _,i,x=best;j=(i+1)%len(P);P[i]=x;P=np.delete(P,j,0)
    return P
L=[]
for f in sorted(glob.glob(src+'/*.npz')):
    k=os.path.basename(f)[:-4];d=np.load(f);c=d['c'].astype(float);a=np.clip(c[...,3],0,1);q=np.clip(tone(c[...,:3]/np.maximum(a[...,None],.02)),0,1);m=np.clip(d['m'].astype(float)/np.maximum(a[...,None],.02),0,1);z=d['z'];ok=(a>.5)&(np.abs(z)<1e4)
    lo,hi=float(z[ok].min())-.02,float(z[ok].max())+.02;q,m=grow(a,[q,m]);z,=grow(ok.astype(float),[z],.5);r=np.clip((z-lo)/(hi-lo),0,1);L.append((k,np.dstack([q,a]),np.dstack([r,m]),[*map(float,d['o']),lo,hi],outline((a>.02).astype(np.uint8))))
area=lambda p:cv2.contourArea(p.astype(np.float32));L.sort(key=lambda v:(-area(v[4]),v[0]))
C=np.zeros((HM,W,4));D=np.zeros((HM,W,3));occ=np.zeros((HM//G,W//G),np.float32);M={};top=0;same={};used=0
for k,c,d,o,P in L:
    h,w=c.shape[:2];F=[round(float(v),4) for x,y in P for v in(x/w,y/h)]
    # 똑같이 생긴 조각은 그림 하나를 같이 쓴다
    tw=next((t for t in same.get((h,w),[]) if abs(t[2][4]-o[4])<.01 and abs(t[2][5]-o[5])<.01 and np.abs(t[0]-c).mean()<.006 and np.quantile(np.abs(t[0]-c),.999)<.12 and np.abs(t[1]-d).mean()<.006),None)
    if tw:M[k]=[*M[tw[3]][:4],*o,M[tw[3]][10]];continue
    b=6;K=np.zeros((h+2*b,w+2*b),np.uint8);cv2.fillConvexPoly(K,np.round((P+b)*16).astype(np.int32),1,shift=4);K=np.pad(K,((0,-K.shape[0]%G),(0,-K.shape[1]%G)));kh,kw=K.shape[0]//G,K.shape[1]//G;box=lambda a:a.reshape(kh,G,kw,G).max((1,3));E=box(K);K=box(cv2.dilate(K,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(5,5))))
    lim=min(HM//G,(top//G)+kh+2);hit=cv2.filter2D(occ[:lim],-1,K.astype(np.float32),anchor=(0,0),borderType=cv2.BORDER_CONSTANT)[:lim-kh+1,:W//G-kw+1];free=np.argwhere(hit<.5)
    if not len(free):raise SystemExit(f'그림이 꽉 찼다: {k}')
    gy,gx=free[0];occ[gy:gy+kh,gx:gx+kw]=np.maximum(occ[gy:gy+kh,gx:gx+kw],E);y,x=gy*G+b,gx*G+b;u=c[...,3]>0;C[y:y+h,x:x+w][u]=c[u];D[y:y+h,x:x+w][u]=d[u];used+=area(P)
    M[k]=[x/W,y,(x+w)/W,y+h,*o,F];top=max(top,(gy+kh)*G);same.setdefault((h,w),[]).append((c,d,o,k))
H=(top+31)//32*32;C=C[:H];D=D[:H];A=C[...,3].copy();rgb,D=grow(A,[C[...,:3],D]);far=cv2.distanceTransform((A<.35).astype(np.uint8),cv2.DIST_L2,5)>FILL;rgb[far]=rgb[~far].mean(0);D[far]=0;C=np.dstack([rgb,A])
for v in M.values():v[1]/=H;v[3]/=H
u8=lambda a:(np.clip(a,0,1)*255+.5).astype(np.uint8);half=lambda a,n:cv2.resize(a.astype(np.float32),(W//n,H//n),interpolation=cv2.INTER_AREA)
def enc(im,**k):b=io.BytesIO();im.save(b,'WEBP',method=6,**k);return 'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode()
def both(name,var,c,d,Q=88):
    d=d.copy();d[...,1]=np.round(d[...,1]*15)/15;d[...,2]=0;ca=enc(Image.fromarray(u8(c)),quality=Q,alpha_quality=90,exact=True);da=enc(Image.fromarray(u8(d)),lossless=True,quality=100)
    open(f'{out}/{name}{idx}.js','w').write(f'(window.{var}||=[])[{idx}]=["{ca}","{da}"]');return f'{c.shape[1]}x{c.shape[0]}+{d.shape[1]}x{d.shape[0]} {(len(ca)+len(da))*3//4096}KB 펼치면 {(c.shape[0]*c.shape[1]+d.shape[0]*d.shape[1])*4/1e6:.1f}MB'
big=both('art','ARTC',C,D);low=both('small','ARTS',half(C,2),half(D,4),80)
if bg=='-':t=open(f'{out}/skin{idx}.js',encoding='utf8').read();skin=json.loads(t[t.index(']=')+2:])
else:skin=json.load(open(os.environ.get('SKIN_JSON') or os.path.join(here,'skin.json')));skin['b']=enc(Image.open(bg).convert('RGB').resize((540,1156),Image.LANCZOS).filter(ImageFilter.GaussianBlur(1.5)),quality=86)
skin['m']={k:[*(round(x,6) for x in v[:4]),*(round(x,5) for x in v[4:10]),v[10]] for k,v in M.items()}
open(f'{out}/skin{idx}.js','w').write(f'(ART.SKIN||={{}})[{idx}]='+json.dumps(skin,separators=(',',':'),ensure_ascii=False));print('마을',idx,'조각',len(M),'윤곽이 채운 자리 %.0f%%'%(100*used/W/H),'| 안',big,'| 첫 화면',low)
