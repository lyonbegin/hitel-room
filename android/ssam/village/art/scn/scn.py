# 앱 화면 장면 공통: 루미노 시티 같은 헌 골판지, 나무, 함석, 진짜 불빛
import sys,os;sys.path.insert(0,'/tmp/w/bl')
from kit4 import *
import kit4,zlib
exec(open('/tmp/w/bake/lumi.py').read())
PIECE={}
def piece(f):PIECE[f.__name__]=f;return f
exec(open('/tmp/w/bake/pieces.py').read().split('# ---- 바닥 윗면 다섯')[0])
def lcraft(c,win=2.2,blb=8):
    d=dict(steel='#8d97a3',tin='#8f9a98',rust='#a5623c',stone='#b8aa92',soil='#74492f',ink='#2f3448',brown='#855638',A='#e8c4b4',E='#b8493a');d.update(c);craft(d,win,blb)
    for k,m in list(MT.items()):
        if k in('brass','lit0','lit1','lit2','lit_p','blb','fz','glass','wire') or m.node_tree is None:continue
        if k in('tin','rust','steel'):wear(m,.8,.55,.35,(.28,.6),'#9a5a35',.55,.5);flute(m,14,1 if k!='steel' else 0,.7)
        elif k in('wood','dwood','pale'):wear(m,.8,.35,.22,(.6,.9),'#e0b985')
        elif k in('pages','pg0','pg1','pg2','line','grid','ruler'):wear(m,.6,.12,.12,(.8,.95),'#d8c09a')
        elif k in('cloud','h1','h2','h3','leaf','leaf2'):wear(m,.5,.2,.2)
        else:wear(m,.75,.6,.3)
    n=MT['lit_p'].node_tree.nodes;b=next(x for x in n if x.type=='BSDF_PRINCIPLED');b.inputs['Emission Strength'].default_value=2.0;b.inputs['Emission Color'].default_value=lin('#ff9f38')
kit4.FZL=.6
def wallhouse(x,y,z,w,d,h,l,r,rf=None,rh=.9,rz=0,dr=None,k=0,aw=None,lamp=True,tile=True,rw=.34):
    # 널빤지·배관·등이 달린 집. rf 지붕색
    group(x,y,z,rz);box(-w/2,-d/2,0,w,d,h,[l,r,'kraft_c'],mi=[0,1,1,1,2,1],bev=.015)
    for a,b in((-w/2,-d/2),(w/2,-d/2),(w/2,d/2)):box(a-.045,b-.045,.004,.09,.09,h-.008,'dwood',rot=(0,0,j(.03)),bev=.012)
    box(-w/2-.05,-d/2-.05,-.02,w+.1,d+.1,.1,'dwood',bev=.015);box(-w/2-.06,-d/2-.06,h-.06,w+.12,d+.12,.08,'wood',bev=.015)
    n=int(w/.22)
    if k%2:
        for i in range(n):box(-w/2+i*w/n+.006,-d/2-.025,.1,w/n-.012,.028,h-.2,l,rot=(0,j(.01),0),bev=.006)
    if dr:door('l',-w*.22,.05,-d/2-(.03 if k%2 else 0),min(.62,w*.3),min(1.25,h*.68),dr);lampx(-w*.22+min(.62,w*.3)*.5+.16,-d/2-.02,min(1.3,h*.72),1.5);us=[w*.24]
    else:us=[-w*.24,w*.24] if w>1.3 else [0]
    for i,u in enumerate(us):win2('l',u,h*.36,-d/2-(.03 if k%2 else 0),min(rw,w*.26),h*.36,(i+k)%3,aw if i==len(us)-1 else None)
    for i,u in enumerate([-d*.24,d*.24] if d>1.3 else [0]):win2('r',u,h*.36,w/2,min(rw,d*.26),h*.36,(i+k+1)%3,aw if i==0 else None)
    pipe_([(w/2-.16,-d/2-.07,.08),(w/2-.16,-d/2-.07,h*.8),(w/2-.16,-d/2-.07,h-.02)],.035,'rust' if k%2 else 'brass')
    if lamp:lampr2(w/2,d*.0,h*.86,1.4)
    if rf:
        group(0,0,h);shingles(w,d,rh,[rf,rf,rf],.2) if tile else bookroof(-w/2,-d/2,0,w,d,rh,rf,.2,5);end()
        if w>1.2:box(w*.18,d*.1,h+rh*.35,.24,.24,rh*.75,'E' if 0 else 'brown',bev=.02);cyl((w*.18+.12,d*.1+.12,h+rh*1.1),(w*.18+.12,d*.1+.12,h+rh*1.1+.2),.09,'tin',16)
    end()
def lampr2(x,y,z,s=1):
    cyl((x,y,z),(x+.13*s,y,z+.03*s),.012*s,'brass',8);cyl((x+.13*s,y,z-.03*s),(x+.13*s,y,z+.05*s),.05*s,'tin',14,.018*s);ball((x+.13*s,y,z-.055*s),.035*s,'blb',2);glow((x+.22*s,y,z-.1*s),1.6*s)
def plat_(x,y,z,w,d,m='grid',legs=True,h=9,edge='kraft_c'):
    box(x,y,z-.3,w,d,.28,edge,bev=.02);planks(x+.03,y+.03,z-.03,w-.06,d-.06,.05,max(4,int(w/.24)),'wood');box(x-.03,y-.05,z-.32,w+.06,.07,.33,'dwood',bev=.015);box(x+w-.02,y-.02,z-.32,.07,d+.04,.331,'dwood',bev=.015)
    for q in(.15,.5,.85):ball((x+w*q,y-.06,z-.16),.035,'brass',2);ball((x+w+.06,y+d*q,z-.16),.035,'brass',2)
    if legs:
        for a in(x+.12,x+w-.12):
            for b in(y+.12,y+d-.12):stick((a,b,z-h),(a,b,z-.3),.085)
        for i in range(int(h/2.2)):
            t=z-.4-i*2.2;stick((x+.1,y+.08,t-2.1),(x+w-.1,y+.08,t),.05,'wood');stick((x+w-.1,y+.06,t-2.1),(x+.1,y+.06,t),.05,'wood');stick((x+w-.08,y+.1,t-2.1),(x+w-.08,y+d-.1,t),.05,'wood');stick((x+w-.06,y+d-.1,t-2.1),(x+w-.06,y+.1,t),.05,'wood');stick((x+.1,y+.1,t-2.15),(x+w-.1,y+.1,t-2.15),.05,'wood')
def steps(a,b,w,n,m='wood',m2='A'):
    a,b=Ve(a),Ve(b);d=b-a;ax=abs(d.x)>abs(d.y)
    for i in range(n):
        p=a+d*(i/n);q=a+d*((i+1)/n);z=a.z+d.z*(i+1)/n if d.z>0 else a.z+d.z*i/n;x0,x1=sorted((p.x,q.x));y0,y1=sorted((p.y,q.y))
        if ax:y0,y1=a.y-w/2,a.y+w/2
        else:x0,x1=a.x-w/2,a.x+w/2
        zl=z-abs(d.z)/n-.5;box(x0+(0 if ax else .06),y0+(.06 if ax else 0),zl,x1-x0-(0 if ax else .12),y1-y0-(.12 if ax else 0),z-.06-zl,m2,bev=.008);box(x0-.02,y0-.02,z-.06,x1-x0+.04,y1-y0+.04,.06,m,rot=(j(.01),j(.01),0),bev=.012)
def flag(x,y,z,l,m):
    def f(u,v):return Ve((x+u*l*.8,y-u*l*.4,z+.6-v*.3-.06*math.sin(u*6)-u*.05))
    sheet(f,14,2,m,.015)
def flagp(x,y,z,h=.6,m='E'):stick((x,y,z),(x,y,z+h),.022,'dwood');flag(x,y,z+h-.62,.55,m)
def backtown(sky3,rf=('coral','red'),wl=('cream','pink'),n=9,seed=4,hillm=('h1','h2','h3'),y0=18):
    random.seed(seed);hill(-7.5,y0+4,-9.5,9.5,hillm[0],(1,.7,1.15),.1);hill(8.5,y0+8,-9.0,10,hillm[1],(1,.7,1.0),.1);hill(-1,y0+26,-13,15,hillm[2],(1.6,.5,.9),.08)
    for i in range(n):
        s=-1 if i%2 else 1;x=s*random.uniform(4.2,9.5);y=random.uniform(y0,y0+8);hut(x,y,-1.5+abs(x)*.28+(y-y0)*.12,1.7,1.7,random.uniform(1.7,2.8),random.choice(wl),random.choice(rf),random.uniform(-46,-32),random.choice(('gable','hip','gable')),1.2)
    for x,y,z,s in((-4.8,y0-6,8.8,1.1),(5.8,y0-2,10.4,1.3)):puff(x,y,z,s);line([(x,y,z+.4),(x,y,40)],.012,'white')
    for x in(-5,5.2):bush(x,y0-1,-.4,1.5,'leaf')
def front(ms,s=1,y=-13,z=-7.3):
    for x,az,el,L,k in((-3.7,80,76,3.2,0),(-4.2,50,58,2.6,1),(-3.2,125,60,2.1,2),(3.9,100,75,3.3,0),(4.4,135,57,2.6,1),(3.4,62,62,2.0,2)):leaf((x,y,z),az,el,L*s,1.1*s,ms[k%len(ms)],.65)
def shoot(name,cams,sky3,expo=.12,rz=45,amb='#c9d8ea',ambs=.42,sunc='#ffd69a',sune=5.4,sund=(-.95,-1,.72)):
    pct=int(os.environ.get('PCT','100'));spp=int(os.environ.get('SPP','32'));fuzz(near=0,far=0,dens=4,keep=3000,dep=lambda c:0,low=-1);world(amb,ambs);sun(sund,sune,sunc,2.2);e=expo+.38;group(0,0,0,rz);sky(*sky3,e);end()
    only=os.environ.get('ONLY');only=only.split(',') if only else None
    for i,(tgt,el,H,D,A,az,foc) in enumerate(cams):
        if only and str(i) not in only:continue
        cam2(tgt,el,H,D,A,az,foc);render(f'/tmp/w/scn/{name}{i}.png',pct,spp,e,'AgX - Punchy');print('SHOT',name,i,flush=True)
