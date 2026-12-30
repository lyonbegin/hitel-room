# 한지 섬유 결: 휘어진 가는 실을 수만 가닥 겹친다 (이음매 없이)
import numpy as np,cv2
r=np.random.default_rng(5);S=2048
def fib(n,L,w,cur):
    a=np.zeros((S,S),np.float32)
    x=r.uniform(0,S,n);y=r.uniform(0,S,n);t=r.uniform(0,6.28,n);k=r.normal(0,cur,n);l=r.uniform(.4,1.2,n)*L;v=r.uniform(-1,1,n)
    for i in range(n):
        m=10;p=[];X,Y,A=x[i],y[i],t[i]
        for _ in range(m):p.append((X,Y));X+=np.cos(A)*l[i]/m;Y+=np.sin(A)*l[i]/m;A+=k[i]/m
        P=np.array(p)
        for dx in((0,) if 90<x[i]<S-90 else(-S,0,S)):
            for dy in((0,) if 90<y[i]<S-90 else(-S,0,S)):
                q=((P+[dx,dy])*16).astype(np.int32);b=(int(q[:,0].min()//16)-3,int(q[:,1].min()//16)-3,int(q[:,0].max()//16)+4,int(q[:,1].max()//16)+4)
                b=(max(b[0],0),max(b[1],0),min(b[2],S),min(b[3],S))
                if b[2]<=b[0] or b[3]<=b[1]:continue
                M=np.zeros((b[3]-b[1],b[2]-b[0]),np.uint8);cv2.polylines(M,[q-[b[0]*16,b[1]*16]],False,255,w,cv2.LINE_AA,4);a[b[1]:b[3],b[0]:b[2]]+=M/255*v[i]
    return a
a=fib(30000,95,3,1.6)*.5+fib(15000,150,5,2.0)*.45+fib(16000,55,2,1.2)*.5
n=cv2.resize(r.normal(0,1,(64,64)).astype(np.float32),(S,S),interpolation=cv2.INTER_CUBIC)*.5
a=cv2.GaussianBlur(a,(0,0),.8);a=(a-a.mean())/a.std()+n*.55+r.normal(0,.16,(S,S));a=np.clip(.5+a*.155,0,1);cv2.imwrite('t/fiber.png',(a*255).astype(np.uint8))
# 나무 판자
W,H=1024,2048;g=np.zeros((H,W),np.float32);X=np.arange(W)[None]+0*np.arange(H)[:,None]
wob=cv2.resize(r.normal(0,1,(9,5)).astype(np.float32),(W,H),interpolation=cv2.INTER_CUBIC)*26
ln=cv2.GaussianBlur(r.normal(0,1,(1,W*2)).astype(np.float32),(0,0),2.2);ln/=ln.std();ix=np.clip(X+wob+W//2,0,2*W-1).astype(int);g=ln[0][ix];f=cv2.GaussianBlur(r.normal(0,1,(H,W)).astype(np.float32),(0,0),sigmaX=.8,sigmaY=22);f/=f.std();g=g*.55+f*.6+cv2.resize(r.normal(0,1,(12,6)).astype(np.float32),(W,H),interpolation=cv2.INTER_CUBIC)*.5
cv2.imwrite('t/grain.png',(np.clip(.5+g*.15,0,1)*255).astype(np.uint8))
