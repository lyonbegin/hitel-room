# 구운 조각을 마을 하나의 옷으로 묶는다: python3 pack.py 조각폴더 배경.png 마을번호(0~7) ../../../app/src/main/assets/village
# 나오는 것: skin번호.js(자리, 색, 배경), art번호.js(색 그림과 깊이 그림). 캐릭터는 원래 그림에서 같은 자리로 옮긴다
import sys,os,io,re,json,glob,base64,numpy as np,cv2
from PIL import Image,ImageFilter
src,bg,idx,out=sys.argv[1],sys.argv[2],int(sys.argv[3]),sys.argv[4];here=os.path.dirname(os.path.abspath(__file__));W,H=2560,3816;pad=5
def tone(x):x=np.maximum(x,0);y=np.where(x<.72,x,.72+.28*(1-np.exp(-(x-.72)/.28)));return np.where(y<=.0031308,y*12.92,1.055*y**(1/2.4)-.055)
js=lambda t:json.loads(t[t.index('{'):]) ;b64=lambda u:Image.open(io.BytesIO(base64.b64decode(u[u.index('base64,')+7:])))
CAST=os.path.exists(f'{out}/cast.js') # 캐릭터를 따로 묶었으면 마을 그림에는 넣지 않는다
base=None if CAST else js(open(f'{out}/art.js').read())
def grow(a,imgs,th=.35):
    # 가장자리 바깥을 가장 가까운 색과 깊이로 채워 테두리가 지저분해지지 않게 한다
    bad=(a<th).astype(np.uint8)
    if bad.all():return imgs
    _,lb=cv2.distanceTransformWithLabels(bad,cv2.DIST_L2,5,labelType=cv2.DIST_LABEL_PIXEL);ix=np.zeros(lb.max()+1,int);g=np.flatnonzero(bad.ravel()==0);ix[lb.ravel()[g]]=g;P=ix[lb.ravel()];return [i.reshape(-1,*i.shape[2:])[P].reshape(i.shape) for i in imgs]
L=[]
for f in glob.glob(src+'/*.npz'):
    k=os.path.basename(f)[:-4];d=np.load(f);c=d['c'].astype(float);a=np.clip(c[...,3],0,1);q=np.clip(tone(c[...,:3]/np.maximum(a[...,None],.02)),0,1);m=np.clip(d['m'].astype(float)/np.maximum(a[...,None],.02),0,1);z=d['z'];ok=(a>.5)&(np.abs(z)<1e4)
    lo,hi=float(z[ok].min())-.02,float(z[ok].max())+.02;q,m=grow(a,[q,m]);z,=grow(ok.astype(float),[z],.5);r=np.clip((z-lo)/(hi-lo),0,1);L.append((k,np.dstack([q,a]),np.dstack([r,m]),[*map(float,d['o']),lo,hi]))
C=np.zeros((H,W,4));D=np.zeros((H,W,3));M={};G=4;occ=np.zeros((H//G,W//G),np.uint8)
def place(k,c,d,x,y):
    h,w=c.shape[:2];p=pad-1;e=lambda a:np.pad(a,((p,p),(p,p),(0,0)),'edge');cc=e(c);cc[:p,:,3]=cc[-p:,:,3]=0;cc[:,:p,3]=cc[:,-p:,3]=0;C[y-p:y+h+p,x-p:x+w+p]=cc;D[y-p:y+h+p,x-p:x+w+p]=e(d)
# 캐릭터: 모든 마을에서 자리가 같아야 옮겨 다녀도 모습이 유지된다
if not CAST:old=b64(open(os.path.join(out,'art0.js')).read()).convert('RGBA');od=b64(base['d']).convert('RGB')
for k in[] if CAST else[k for k in base['m'] if re.fullmatch(r'f\d',k)]:
    v=base['m'][k];x,y=round(v[0]*W),round(v[1]*H);w,h=round(v[2]*W)-x,round(v[3]*H)-y;box=[v[0]*old.width,v[1]*old.height,v[2]*old.width,v[3]*old.height];c=np.asarray(old.resize((w,h),Image.LANCZOS,box=box)).astype(float)/255;d=np.asarray(od.resize((w,h),Image.BILINEAR,box=box)).astype(float)/255
    place(k,c,d,x,y);M[k]=v;occ[max(0,(y-pad)//G):(y+h+pad)//G+1,max(0,(x-pad)//G):(x+w+pad)//G+1]=1
L.sort(key=lambda v:(-v[1].shape[0],-v[1].shape[1],v[0]));top=0
for k,c,d,o in L:
    h,w=c.shape[:2];gh,gw=(h+2*pad+G-1)//G,(w+2*pad+G-1)//G;S=np.pad(occ.cumsum(0,dtype=np.int32).cumsum(1,dtype=np.int32),((1,0),(1,0)));T=S[gh:,gw:]-S[:-gh,gw:]-S[gh:,:-gw]+S[:-gh,:-gw];free=np.argwhere(T==0)
    if not len(free):raise SystemExit(f'그림이 꽉 찼다: {k}. PPU를 낮추거나 W,H를 키운다')
    gy,gx=free[0];occ[gy:gy+gh,gx:gx+gw]=1;x,y=gx*G+pad,gy*G+pad;place(k,c,d,x,y);M[k]=[x/W,y/H,(x+w)/W,(y+h)/H,*o];top=max(top,y+h)
# 쓰지 않은 아래쪽은 잘라 낸다
if CAST:
    H2=min(H,(top+pad+63)//64*64);C=C[:H2];D=D[:H2]
    for v in M.values():v[1]*=H/H2;v[3]*=H/H2
u8=lambda a:(np.clip(a,0,1)*255+.5).astype(np.uint8);D[...,1:]=np.round(D[...,1:]*15)/15
def enc(im,**k):b=io.BytesIO();im.save(b,'WEBP',method=6,**k);return 'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode()
ca=enc(Image.fromarray(u8(C)),quality=88,alpha_quality=90,exact=True);da=enc(Image.fromarray(u8(D)),lossless=True)
open(f'{out}/art{idx}.js','w').write(f'(window.ARTC||=[])[{idx}]="{ca}";(window.ARTD||=[])[{idx}]="{da}"')
skin=json.load(open(os.environ.get('SKIN_JSON') or os.path.join(here,'skin.json')));skin['m']={k:[round(x,5) for x in v] for k,v in M.items()};skin['b']=enc(Image.open(bg).convert('RGB').resize((540,1156),Image.LANCZOS).filter(ImageFilter.GaussianBlur(1.5)),quality=86) # 배경은 살짝 흐려 마을이 앞으로 나오게 한다
open(f'{out}/skin{idx}.js','w').write(f'(ART.SKIN||={{}})[{idx}]='+json.dumps(skin,separators=(',',':'),ensure_ascii=False));print('조각',len(M),'쓴 높이',top,'/',H,'색',len(ca)//1024,'KB 깊이',len(da)//1024,'KB')
