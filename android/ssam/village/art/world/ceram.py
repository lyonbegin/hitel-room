# 도자기 마을: 모래 섞인 흙을 빚어 구운 집. 벽은 아래가 퍼지고, 유약 바른 지붕은 물결치듯 휜다. 작은 창마다 불이 켜져 있다
PAL=dict(maple='#e4cbab',maple2='#d4b795',beech='#9a6a48',walnut='#5c3c2a',cream='#efdcb8',white='#f6ead0',green='#5f7690',green2='#465a74',moss='#8f9a6c',yellow='#e6ac4c',yellow2='#cc8f3a',orange='#d07a4a',red='#b85a46',blue='#6f8aa6',dark='#4a382e',page='#f6ead0')
GLZ=('green','green2','moss','yellow','yellow2','orange','red','blue')
LIGHT=dict(sun=3.5,col='#ffe8cc',sky='#f2e2d0',amb=.55,ang=14)
def stone(n,c,c2=None):
    q=Nd(n);a=q.noise(2.6,5);f=q.noise(40,2);p=q.voro(9);pit=q.rng(p,.05,.11,1,0);pit=q.math('MULTIPLY',pit,q.rng(q.noise(4,2),.5,.56,0,1));cr=q.rng(q.noise(1.8,6,dist=1.4),.495,.507,0,1)
    r=q.mix(q.rng(a,.35,.7,0,.55),c,c2 or '#c49a6c');r=q.mix(q.rng(f,.62,.70,0,.35),r,'#7a5838');r=q.mix(q.math('MULTIPLY',pit,.6),r,'#7d5636');r=q.mix(q.math('MULTIPLY',q.edge(.03),.35),r,'#fff2d8');r=q.hsv(r,q.rng(q.rnd,0,1,.96,1.03));r=q.mix(q.rng(q.ao(.14),.3,.95,.55,0),r,'#5a3a24')
    q.set(Base_Color=r,Roughness=.82,Specular_IOR_Level=.2,Normal=q.bump(pit,.5,-.014,q.bump(f,.12,.006,q.bump(a,.30,.05))))
def glz(n,c):
    q=Nd(n);a=q.noise(4,4,dist=.6);f=q.noise(26,3);r=q.mix(q.rng(a,.3,.72,0,.65),c,lerp_(c,.62));r=q.mix(q.rng(f,.60,.72,0,.40),r,lerp_(c,1.35));r=q.mix(q.math('MULTIPLY',q.edge(.03),.55),r,lerp_(c,1.5));r=q.mix(q.rng(q.ao(.12),.3,.95,.6,0),r,'#24201f')
    q.set(Base_Color=r,Roughness=.46,Coat_Weight=.22,Coat_Roughness=.34,Normal=q.bump(f,.10,.01,q.bump(a,.35,.04)))
def lerp_(c,k):return '#'+''.join('%02x'%min(255,int(int(c[i:i+2],16)*k)) for i in(1,3,5))
def wood(n,c,*a):glz(n,c) if n in GLZ else stone(n,c,lerp_(c,.84))
def mats():stone('slab','#ead3b4','#d2b392');stone('wall','#e6ceaf','#c8a684');plain('water','#8fb6c4',.08);plain('glowater','#ffd58a',.1,emit=.7);glz('brass','#dba444');plain('crust','#d9964a',.5)
def box(x,y,z,w,d,h,m='maple',bev=.03,rot=None,ax=None):
    k=min(w,d,h)
    if k<.045:return box0(x,y,z,w,d,h,m,k*.4,rot,ax)
    return pillow(x,y,z,w,d,h,m,min(.055,k*.40),0,min(.014,k*.07),2.6,res=.18,rot=rot)
def lathe(P,m='maple',p=(0,0,0),n=40,ax=None):
    o=lathe0(P,m,p,n,ax);me=o.data;s=random.uniform(0,50)
    for v in me.vertices:
        r=math.hypot(v.co.x,v.co.y)
        if r>.04:k=1+min(.04,.012/r+.008)*nz3(v.co,2.6/max(.4,r*2),s);v.co.x*=k;v.co.y*=k
    me.set_sharp_from_angle(angle=R(48));return o
def rod(a,b,r,m='maple',r2=None,rd=None,n=None):return rod0(a,b,r*1.06,m,None if r2 is None else r2*1.06,max(rd or 0,r*.40),n)
def ext(P,t,m='maple',o=(0,0,0),f='l',holes=(),bev=.02,ax=0):return ext0(P,t,m,o,f,holes,max(bev,min(.022,t*.3)) if bev else 0,ax)
def hole(u,z,w,h,pl,f,cross=True,fr='wall'):
    """벽에 뚫린 불 켜진 창"""
    P=rrect(w,h,min(w,h)*.30,4);P=[(a,b+h/2) for a,b in P];ext0(P,.02,'lit',face(f,pl,u,z,.004),f,bev=0);tube0([face(f,pl,u+a*1.06,z+h/2+(b-h/2)*1.06,.016) for a,b in P],.020,fr,True)
    if cross and w>.12:tube0([face(f,pl,u,z,.022),face(f,pl,u,z+h,.022)],.011,'beech');tube0([face(f,pl,u-w/2,z+h*.5,.022),face(f,pl,u+w/2,z+h*.5,.022)],.011,'beech')
def win(u,z,w=.30,h=.42,pl=0,f='l',fr='cream',top=True,sill=True,lit='lit'):hole(u,z+.02,w*.80,h*.78,abs(pl),f)
def door(u,z,w=.36,h=.66,pl=0,f='l',m='green',fr='cream'):
    pl=abs(pl);ext0(arch(w*.88,h),.02,'lit',face(f,pl,u,z,.0),f,bev=0);Q=arch(w*.96,h+.03,12);tube0([face(f,pl,u+a,z+b,.022) for a,b in Q[1:]+Q[:1]],.036,'wall');q=[(w*.44,0),(w*.10,0)]+[(a,b) for a,b in arch(w*.88,h,16)[2:] if a>=w*.10][::-1][:0];ext0([(w*.14,0),(w*.43,0),(w*.43,h-w*.44),(w*.36,h-w*.20),(w*.14,h-w*.04)],.035,'beech',face(f,pl,u,z),f,bev=.01);ball0(*face(f,pl,u+w*.19,z+h*.42,.05),.018,'yellow')
def swoop(w,d,h,m='red',ov=.13,z=0,ridge='y',t=.085,sag=.085,lift=.10):
    """물결치듯 휘어 처마가 들린 유약 지붕"""
    with at(0,0,z,0 if ridge=='y' else 90):
        W,D=(w,d) if ridge=='y' else(d,w);a=W/2+ov;b=D/2+ov;s0=random.uniform(0,6);zf=lambda x,y:h*(1-min(1,abs(x)/a))**1.35*1.10+(lift*1.6)*max(0,abs(x)/a-.72)**1.2+sag*math.cos(y/b*2.5+.3)*(1-abs(x)/a*.4)+lift*.9*(abs(y)/b)**4+.012*math.sin(x*7+s0)*math.sin(y*6)
        rows=5
        def f(u,v):
            x=(2*u-1)*a*(1+.05*math.sin(v*5+s0));y=(2*v-1)*b*(1+.04*math.cos(u*6+s0));k=(abs(2*u-1)*rows)%1;g=.016*(1-k)*(1 if 0<u<1 else 0)+.008*math.sin(y*26+int(abs(2*u-1)*rows)*1.7);return V((x,y,zf(x,y)+t+g))
        o=grid(f,40,22,m,so=t,ang=60);bv=o.modifiers.new('b','BEVEL');bv.width=.022;bv.segments=3;bv.limit_method='ANGLE';bv.angle_limit=R(50)
        n=12;P=[(-W/2+.02,-.03)]+[(-W/2+.02+(W-.04)*i/n,zf(-W/2+.02+(W-.04)*i/n,-D/2)+.01) for i in range(n+1)]+[(W/2-.02,-.03)];ext0(P,D*.97,'wall',(0,D*.485,0),'l',bev=.012)
        return zf
def gable(w,d,h,m='green',ov=.13,t=.075,z=0,ridge='x',n=5,ball_=True):return swoop(w,d,h,m,ov*1.1,z,ridge,t*1.15)
def cone(R_,h,m='green',z=0,n=4,tip='yellow',ph=45,rows=1,p=(0,0)):
    """끝이 살짝 들린 고깔 지붕"""
    for i in range(rows):
        t=i/rows;r=R_*(1-t*.78);z0=z+h*t*.90;hh=h if rows==1 else h*.58*(1-t*.3);P=[(r*.86,z0-.01),(r*1.02,z0+.01),(r*1.06,z0+.045),(r*.98,z0+.07)]+[(r*(.98*(1-q)**1.5+.07*q),z0+.07+(hh-.07)*q) for q in(.12,.25,.4,.55,.7,.85,1)]+[(.002,z0+hh+.01)];lathe(P,m,(*p,0),40)
    if tip:bead(z+h+.03,z+h-.03,.075,m,p);ball(*p,z+h+.07,.055,m)
def pine(x,y,z,h=1.2,m='green',m2='green2',n=8,rows=3,trunk='beech'):
    # 소용돌이로 말아 올린 도자기 나무
    with at(x,y,z,random.uniform(0,360)):
        rod((0,0,0),(0,0,h*.25),h*.06,'beech');P=[];
        for i in range(90):t=i/89;a=t*5*2*math.pi;r=h*.25*(1-t)**.85+.004;P.append((r*math.cos(a),r*math.sin(a),h*(.22+.74*t)))
        lathe([(h*.27,h*.16),(h*.22,h*.36),(h*.13,h*.66),(.01,h*.95)],'moss',(0,0,0),28)
        for a,b in zip(P[::2],P[2::2]):t=(a[2]/h-.22)/.74;rod0(a,b,h*.062*(1-t*.65),'moss')
        ball(0,0,h*.98,h*.04,'yellow')
def tree(x,y,z,h=1.2,m='green',fruit=None,trunk='beech'):
    with at(x,y,z):
        Q=spl([(0,0,0),(.05*h,0,.2*h),(-.03*h,0,.42*h),(.02*h,0,.6*h)],4);[rod0(a,b,h*.055,'beech') for a,b in zip(Q,Q[1:])]
        for a,b,c,r in((0,0,.74,.24),(.20,-.08,.60,.17),(-.20,-.06,.64,.18),(.04,.16,.68,.19),(.02,-.18,.68,.15)):lathe([(.002,(c-r*.8)*h)]+[(r*h*math.sin(t/10*math.pi)**.8*(1+.05*(t%2)),(c-r*.8*math.cos(t/10*math.pi))*h) for t in range(1,10)]+[(.002,(c+r*.8)*h)],m if m!='green' else 'moss',(a*h,b*h,0),24)
        if fruit:[ball(a*h,b*h,c*h,h*.05,fruit) for a,b,c in((.10,-.31,.74),(.34,-.10,.62),(-.16,-.24,.60),(.16,-.18,.88),(.0,-.33,.60))]
def leafb(x,y,z,h,az=0,m='green',lean=22,w=.42):
    with at(x,y,z,az,0,lean):ball(0,0,h*.5,h*.5,'moss' if m in('green','green2') else m,(.28,w,1))
def tulip(x,y,z,h=.42,m='yellow',lean=0):
    with at(x,y,z,0,lean):rod0((0,0,0),(0,0,h*.72),.020,'moss');lathe([(.02,h*.62),(h*.17,h*.74),(h*.19,h*.90),(h*.13,h*1.02),(h*.10,h*.96)],m,(0,0,0),18)
def planter(x,y,z,s=.5,n=2,m='green2',fl='yellow'):
    with at(x,y,z):lathe([(s*.34,0),(s*.48,s*.10),(s*.54,s*.30),(s*.50,s*.38),(s*.58,s*.42),(s*.57,s*.48),(s*.46,s*.46)],m,(0,0,0),36);disc(s*.44,s*.2,s*.46,'walnut');[tulip((i-(n-1)/2)*s*.40,(i-(n-1)/2)*s*.16,s*.4,s*.95,fl,j(6)) for i in range(n)];[leafb(.14*s*math.cos(R(q)),.14*s*math.sin(R(q)),s*.4,s*.55,q,lean=36) for q in(20,110,205,300)]
def base(m='maple2',s=.82,h=.07):pillow(0,0,-.01,2*s,2*s,h+.01,{'green':'maple','moss':'maple','blue':'maple','yellow':'maple'}.get(m,m),.035,0,.012,2);return h
def chimney(x,y,z,h,r=.09):
    Q=[(x,y,z-.05),(x+.02,y,z+h*.4),(x-.01,y+.01,z+h*.75),(x+.015,y,z+h)];Q=spl(Q,4);[rod0(a,b,r*(1.12-.20*i/len(Q)),'wall') for i,(a,b) in enumerate(zip(Q,Q[1:]))];bead(z+h+.05,z+h-.05,r*1.25,'wall',(x+.015,y));rod0((x+.015,y,z+h+.03),(x+.015,y,z+h+.056),r*.72,'dark',rd=.003)
def house(w,d,h,wall='maple',z=0):pillow(0,0,z,w,d,h+.04,'wall',.07,.01,.022,1.8,lambda p:V((p.x*(1+.07*(.5-p.z/h)**2*1.2),p.y*(1+.07*(.5-p.z/h)**2*1.2),p.z)),.16)
def crate(x,y,z,w,d,h,m='yellow',inside='walnut'):
    with at(x,y,z):
        P=rrect(w+.04,d+.04,min(w,d)*.18,5);ext0(P,h,'maple2' if m in('yellow','maple') else m,(0,0,0),'t',[[(a*.86,b*.84) for a,b in P]],bev=.022);ext0([(a*.88,b*.86) for a,b in P],h*.6,inside,(0,0,.01),'t',bev=0)
def pegs(s=.80,z=0,r=.042,P=None):pass
def slab(z1=0,t=.34,m='maple',s=.985,r=.05,bev=.035):pillow(0,0,z1-t,2*s,2*s,t,'slab',.05,0,.016,1.8,res=.14)
def stallbody(cs,ms):
    for x in(-.50,.50):
        for y in(-.40,.38):rod((x,y,.06),(x,y,1.05 if y<0 else 1.15),.06,'wall')
    pillow(0,-.12,.06,1.14,.58,.44,'wall',.06,0,.016,2);box(0,-.12,.48,1.24,.70,.06,'maple2');[fruitbox(x,-.12,.54,.32,.44,ms,2) for x in(-.36,0,.36)];[hole(x,.16,.16,.18,.42,'l',False) for x in(-.3,0,.3)]
    swoop(1.16,1.02,.40,{'green':'blue','yellow':'red'}[cs[0]],.14,1.08,'x')
def awning(w,d,z,h=.16,ms=('green','cream'),y=0,n=7):
    with at(0,y,z-.10):swoop(w*.86,d*.86,h*1.6,ms[0],.08,0,'x')
def tower_(t,k):
    m=('wall','cream','maple2')[k]
    if t=='sq':pillow(0,0,0,1.36,1.36,1.40,m,.12,0,.03,1.6,lambda p:V((p.x*(1+.06*(p.z/.7)**2),p.y*(1+.06*(p.z/.7)**2),p.z)),.14);q=.685
    else:lathe([(.66,0),(.72,.03),(.70,.25),(.67,.70),(.69,1.15),(.74,1.36),(.70,1.40)],m,(0,0,0),48 if t=='cy' else 8 if 0 else 48);q=.675
    if t=='oc':[rod((.69*math.cos(R(a)),.69*math.sin(R(a)),0),(.69*math.cos(R(a)),.69*math.sin(R(a)),1.34),.085,'maple2') for a in range(-112,70,45)]
    random.seed(k*7+len(t))
    if k==0:door(-.02,.04,.38,.74,q);[hole(u,z,.12,.16,q-.01*(t!='sq'),'l',False) for u,z in((-.38,.84),(.36,1.0),(.38,.42))];[hole(u,z,w,h,q-.01*(t!='sq'),'r',w>.15) for u,z,w,h in((0,.50,.26,.32),(-.36,1.0,.11,.15),(.34,.20,.11,.15))]
    else:
        for f in 'lr':[hole(u,z,w,h,q-.012*(t!='sq'),f,w>.15) for u,z,w,h in(((-.24,.50,.22,.32),(.24,.50,.22,.32),(.0,1.02,.11,.14),(-.38,.18,.10,.14)) if k==1 else((0,.40,.26,.36),(-.34,.92,.13,.18),(.32,.96,.13,.18),(.36,.30,.11,.15)))]
def PIECES():
    def top(f):PIECE[f.__name__]=f
    @top
    def top0():slab()
    @top
    def top1():[pillow(a*.4935,b*.4935,-.34,.98,.98,.34,'slab',.045,0,.016,2.2,res=.16) for a in(-1,1) for b in(-1,1)]
    @top
    def top2():slab();planter(.42,.42,0,.62,2,'blue')
    @top
    def top3():
        # 유약 조각을 둥글게 박은 바닥
        slab(-.02,.32);random.seed(3)
        for r0,r1,n,ms in((.10,.28,5,('yellow','orange')),(.30,.48,9,('blue','cream','green')),(.50,.70,14,('red','cream','orange'))):
            for i in range(n):
                a0,a1=(i+.06)/n*2*math.pi,(i+.94)/n*2*math.pi;ext0([(r0*math.cos(a0),r0*math.sin(a0)),(r1*math.cos(a0),r1*math.sin(a0)),(r1*1.02*math.cos((a0+a1)/2),r1*1.02*math.sin((a0+a1)/2)),(r1*math.cos(a1),r1*math.sin(a1)),(r0*math.cos(a1),r0*math.sin(a1)),(r0*math.cos((a0+a1)/2),r0*math.sin((a0+a1)/2))],.05,ms[i%len(ms)],(0,0,-.035),'t',bev=.012)
        ball(0,0,-.01,.09,'yellow',(1,1,.4))
    @top
    def top4():
        slab(-.06,.28)
        for i in range(3):
            for k in range(3):pillow(-.655+i*.655,-.655+k*.655,-.12,.64,.64,.12,'slab' if (i+k)%2==0 else ('blue','red')[(i+k)//2%2],.035,0,.01,2,res=.2)
    @top
    def top5():
        slab(-.06,.28);random.seed(5)
        for r in range(4):
            x=-.985;y=-.74+r*.493
            while x<.96:w=min(random.uniform(.40,.70),.985-x);w=.985-x if .985-x-w<.25 else w;pillow(x+w/2,y,-.12,w-.012,.48,.12,'slab',.03,0,.012,2.4,res=.18);x+=w
    @top
    def top6():
        slab()
        for i in range(7):pillow(-.84+i*.28,.03*math.sin(i*2),-.02,.22,.62+.08*math.sin(i*3),.055,('maple2','cream')[i%2],.025,0,.01,3,res=.2,rot=(0,0,5*math.sin(i*5)))
    @top
    def top7():
        slab();P=rrect(1.2,1.2,.16);ext0(P,.045,'red',(0,0,-.01),'t',bev=.016)
        for i in range(3):
            for k in range(3):pillow(-.34+i*.34,-.34+k*.34,.02,.30,.30,.04,('blue','yellow','cream')[(i+k)%3],.018,0,.006,3,res=.2)
    def capital(ws,z0=-1.57,z1=-.33,p=1.9,r=.16,s1=.93,s0=.37,m='wall'):
        """위가 넓게 퍼지는 흙기둥 머리"""
        H=z1-z0
        def fn(q):t=min(1,max(0,(q.z+H/2)/H));w=s0+(s1-s0)*t**p;return V((q.x*w/s1,q.y*w/s1,q.z))
        pillow(0,0,z0,2*s1,2*s1,H,m,r,0,.03,1.5,fn,.12)
        wz=lambda z:s0+(s1-s0)*max(0,(z-z0)/H)**p
        for f,u,z,w,h in ws:hole(u,z,w,h,wz(z+h/2)-.005,f,False)
    @top
    def body0():capital([('l',-.45,-.58,.12,.17),('l',.0,-.62,.12,.17),('r',.4,-.58,.12,.17),('r',-.1,-.64,.12,.17),('l',-.06,-1.15,.13,.18),('r',.05,-1.3,.12,.17)],p=2.4)
    @top
    def body1():
        # 네 갈래 아치
        pillow(0,0,-.56,1.80,1.80,.24,'wall',.08,0,.02,1.8)
        for a in(-90,0,90,180):
            with at(0,0,0,a):ext0([(.20,-1.50),(.34,-1.50)]+[(.34+.48*(1-math.cos(t/10*math.pi/2)),-1.12+.56*math.sin(t/10*math.pi/2)) for t in range(11)]+[(.20,-.50)],.42,'wall',(0,.21,0),'l',bev=.05)
        pillow(0,0,-1.58,.74,.74,1.15,'wall',.14,0,.02,2);[hole(0,-1.36,.13,.20,.375,f,False) for f in 'lr']
    @top
    def body2():capital([('l',0,-.86,.14,.20),('r',0,-.86,.14,.20)],p=1.25,s1=.84);rope_=[pillow(x,y,-.46,.30,.30,.14,'maple2',.06) for x in(-.62,0,.62) for y in(-.62,0,.62) if max(abs(x),abs(y))>.5]
    @top
    def body3():
        pillow(0,0,-1.44,1.66,1.66,1.12,'wall',.14,0,.03,1.5,lambda p:V((p.x*(1+.07*p.z),p.y*(1+.07*p.z),p.z)),.13);door(-.30,-1.38,.34,.60,.80)
        [hole(u,z,w,h,.815,f) for f,u,z,w,h in(('l',.30,-1.12,.26,.30),('l',-.30,-.62,.14,.16),('l',.42,-.64,.12,.16),('r',-.32,-1.10,.26,.32),('r',.30,-1.10,.26,.32),('r',0,-.62,.14,.16))];bead(-1.38,-1.58,.45,'maple2')
    def col_(z,h,ws,sd=0,tw=.05):
        """창이 난 흙기둥"""
        H=h
        def fn(q):t=(q.z+H/2)/H;k=1-tw*2.4*math.sin(t*math.pi)**2;return V((q.x*k+.03*math.sin(t*2*math.pi+sd)*math.sin(t*math.pi),q.y*k,q.z))
        pillow(0,0,z-h-.01,.78,.78,h+.02,'wall',.15,0,.022,1.7,fn,.14)
        for f,u,dz,w,hh in ws:t=1-(dz-hh/2)/h;k=1-tw*2.4*math.sin(t*math.pi)**2;hole(u,z-dz,w,hh,.39*k-.002,f,False)
    @top
    def leg():col_(0,2.0,[('l',-.08,.50,.13,.19),('l',.10,1.28,.12,.17),('r',.06,.86,.13,.19),('r',-.08,1.72,.12,.17)])
    @top
    def leg1():col_(0,2.0,[('l',.07,.36,.12,.17),('l',-.09,1.0,.12,.17),('l',.08,1.66,.12,.17),('r',-.02,.62,.13,.19),('r',.08,1.36,.12,.17)],2,.07)
    @top
    def leg2():col_(0,2.0,[('l',0,.80,.13,.20),('r',0,1.3,.13,.20)],4,.03)
    @top
    def under0():col_(-1.55,2.15,[('l',-.08,.56,.13,.19),('l',.10,1.36,.12,.17),('r',.06,.96,.13,.19),('r',-.08,1.82,.12,.17)],1)
    @top
    def under1():
        lathe([(.39,-1.55),(.41,-1.66),(.36,-1.95),(.27,-2.28),(.17,-2.60),(.09,-2.86),(.06,-2.94)][::-1],'wall',(0,0,0),40);[hole(0,-1.96,.12,.17,.355,f,False) for f in 'lr'];Q=spl([(0,0,-2.90),(.02,0,-3.02),(.10,0,-3.06),(.13,0,-2.98),(.07,0,-2.94)],5);[rod0(a,b,.055-.0015*i,'wall') for i,(a,b) in enumerate(zip(Q,Q[1:]))]
    @top
    def under2():
        bead(-1.55,-1.72,.44,'maple2');lathe([(.24,-2.72),(.46,-2.60),(.50,-2.30),(.46,-1.95),(.30,-1.70)],'wall',(0,0,0),44)
        for f in 'lr':[hole(u,-2.42,.14,.24,.475,f,False) for u in(-.16,.16)]
        lathe([(.06,-3.10),(.16,-2.96),(.52,-2.70),(.54,-2.64),(.3,-2.6)],'red',(0,0,0),44);ball(0,0,-3.16,.08,'red')
    def stair_(dx,dy,k):
        N=8;L=1.6;s=.2465
        with at(0,0,0,{(1,0):0,(0,1):90,(-1,0):180,(0,-1):270}[(dx,dy)]):
            for i in range(N):z=(i+1)*.2;pillow(-.862+i*s+.02,0,z-.30,s+.06,1.24,.30,'slab' if k!=2 else ('slab','red','slab','blue')[i%4],.035,0,.012,2.6,res=.2)
            ext0([(-.97,-.33),(-.90,-.02),(.97,1.5),(.97,1.16),(-.72,-.33)],1.20,'wall',(0,.60,0),'l',bev=.03)
            for e in(-.58,.72):
                T=[]
                for i in range(N):x=-.985+i*s;z=(i+1)*.2+.06+(.10 if k==1 else 0);T+=[(x+.005,z-.10),(x+.05,z-.01),(x+.13,z+.02),(x+.20,z+.005)]
                ext0([(-.985,-.34)]+T+[(.985,1.68+(.10 if k==1 else 0)),(.985,1.20),(.86,1.14),(-.74,-.34)],.15,'wall',(0,e,0),'l',bev=.040)
                if k==1:[(rod((-.862+i*s,e-.075,(i+1)*.2+.1),(-.862+i*s,e-.075,(i+1)*.2+.46),.05,'wall'),ball(-.862+i*s,e-.075,(i+1)*.2+.52,.075,'bulb')) for i in(1,6)]
    def bridge_(ax,k):
        with at(0,0,0,0 if ax=='x' else 90):
            y=.66
            if k in(0,3):
                o=[(-.985,-.06),(-.985,-1.02),(-.76,-1.02)]+[(-.76*math.cos(i/18*math.pi),-1.02+.70*math.sin(i/18*math.pi)) for i in range(1,18)]+[(.76,-1.02),(.985,-1.02),(.985,-.06)];ext0(o,1.30,'wall',(0,y-.01,0),'l',bev=.016);[hole(u,-.52,.11,.16,.645,'l',False) for u in(-.84,.84)]
            else:ext0([(-.985,-.06),(-.985,-.30),(0,-.24),(.985,-.30),(.985,-.06)],1.24,'wall',(0,.62,0),'l',bev=.04)
            for i in range(5):pillow(-.788+i*.394,0,-.10,.385,1.10,.10,'slab',.03,0,.012,2.4,res=.18)
            for e in(-.60,.60):
                if k in(1,2):[rod((u,e,-.05),(u,e,.34),.055,'wall') for u in(-.86,-.43,0,.43,.86)];box(0,e,.32,1.97,.15,.09,'maple2' if k==1 else 'red')
                else:pillow(0,e,-.08,1.97,.16,.24,'wall',.06,0,.02,2.4)
    for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
        for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
    for a_ in 'xz':
        for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
    for t_ in('sq','cy','oc'):
        for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
    # ---- 대표 시설
    def cottage(x,y,w,d,h,rh,m,ridge='y',z=.05,dr=True,ch=True,s=1,small_=True):
        """키 큰 본채"""
        with at(x,y,z):
            house(w,d,h);swoop(w,d,rh,m,.14,h-.02,ridge)
            if dr:door(-w*.18,0,.26,.46,d/2)
            [hole(u*w,zz*h,a,b,d/2,'l',a>.13) for u,zz,a,b in((.22,.18,.16,.19),(-.20,.66,.15,.17),(.20,.68,.15,.17))];[hole(u*d,zz*h,a,b,w/2,'r',a>.13) for u,zz,a,b in((.0,.24,.18,.21),(.20,.68,.12,.16),(-.22,.66,.12,.16))]
            if ridge=='y':hole(0,h+rh*.36,.13,.16,d/2-.01,'l',False)
            if ch:chimney(w*.28,d*.20,h+rh*.30,.52,.085)
    def lean(x,y,w,d,h,m,z=.05):
        with at(x,y,z):house(w,d,h);swoop(w,d,.20,m,.09,h-.02,'x',.06,.02,.04);hole(0,h*.30,.15,.17,d/2,'l');hole(0,h*.32,.13,.16,w/2,'r',False)
    @top
    def i_house():base();cottage(-.14,.10,.84,.82,.92,.62,'red');lean(.56,-.06,.36,.50,.42,'green')
    @top
    def i_o_shelter():base('maple',.80);cottage(-.12,.12,.92,.84,.84,.72,'green');lean(.58,-.10,.36,.54,.40,'red');planter(-.56,-.62,.06,.24,1,'blue')
    @top
    def i_mhouse():base();cottage(.10,.08,.80,.84,.74,.74,'green2','x');lean(-.56,-.14,.34,.46,.36,'red')
    @top
    def i_smith():base();cottage(-.16,.14,.86,.80,.62,.54,'green2','x');chimney(-.34,.34,1.0,.40,.11);rod((.56,-.44,.05),(.56,-.44,.26),.13,'beech');box(.56,-.44,.25,.18,.36,.09,'dark');box(.56,-.46,.33,.13,.26,.06,'dark')
    @top
    def i_bake():
        # 아치 화덕에 빵이 가득한 빵집
        base()
        with at(.06,.10,.05):
            house(1.10,.90,.78);swoop(1.10,.90,.50,'red',.13,.76,'x');A=arch(.70,.52,14);ext0(A,.03,'lit',face('l',.45,-.06,.08,-.0),'l',bev=0);Q=arch(.76,.56,14);tube0([face('l',.45,-.06+a,.07+b,.03) for a,b in Q[1:]+Q[:1]],.050,'wall');box(-.06,-.50,.28,.66,.10,.04,'beech');[ball(-.06+u,-.50,z,.085,'crust',(1.25,.8,.72)) for u,z in((-.19,.16),(.15,.15),(-.16,.385),(.14,.39))];[box0(-.06+u+q*.05,-.56,z+.05,.016,.05,.012,'cream',0,(0,0,25)) for u,z in((-.19,.155),(.15,.145),(-.16,.38),(.14,.385)) for q in(-1,0,1)];hole(0,.30,.24,.26,.55,'r');hole(-.28,.62,.10,.13,.55,'r',False);hole(.42,.64,.13,.15,.45,'l',False);chimney(-.30,.16,.98,.50,.12)
        lean(-.62,-.18,.30,.44,.34,'red')
    def belf(z,s=1):
        with at(0,0,z,0,0,0,s):
            pillow(0,0,0,.84,.84,.50,'wall',.10,0,.02,1.8,lambda p:V((p.x*(1-.10*(p.z/.25)),p.y*(1-.10*(p.z/.25)),p.z)),.14);[hole(u,.16,.11,.16,.405,f,False) for f in 'lr' for u in(-.15,.15)];box(0,0,.47,.90,.90,.08,'maple2')
            [pillow(a*.29,b*.29,.52,.20,.20,.52,'wall',.06,0,.012,2) for a in(-1,1) for b in(-1,1)];box(0,0,.98,.80,.80,.10,'wall');lathe([(.20,.58),(.205,.61),(.15,.72),(.12,.86),(.05,.92),(.002,.93)],'brass',(0,0,0),32);ball(0,0,.57,.05,'beech');cone(.66,.52,'red',1.05)
    @top
    def i_belfry():base('maple',.66);belf(.04)
    @top
    def i_well():
        pillow(0,0,0,1.10,1.10,.42,'wall',.20,0,.025,1.8);rod0((0,0,.36),(0,0,.432),.40,'glowater',rd=.01,n=40);tube0([(x,y,.42) for x,y in circ(.44,36)],.060,'maple2',True);[hole(u,.13,.12,.14,.55,f,False) for f in 'lr' for u in(-.24,.06)]
        [rod((a*.40,b*.34,.38),(a*.40,b*.34,1.02),.055,'beech') for a in(-1,1) for b in(-1,1)];rod((-.46,0,.94),(.46,0,.94),.045,'beech');rod0((0,0,.94),(0,0,.66),.012,'string');lathe([(.07,.50),(.10,.64),(.08,.64),(.06,.52)],'beech',(0,0,0),20);swoop(1.0,.84,.40,'red',.14,1.0,'x');ball(0,0,1.56,.07,'red')
    @top
    def i_fount():lathe([(.60,0),(.70,.04),(.72,.20),(.66,.28),(.58,.26),(.56,.18)],'wall',(0,0,0),52);rod0((0,0,.10),(0,0,.20),.575,'glowater',rd=.004,n=48);[hole(u,.06,.10,.11,.70,f,False) for f in 'lr' for u in(0,)];vase(.64,.16,[.10,.09,.12,.18],'wall');lathe([(.10,.60),(.28,.66),(.37,.76),(.34,.80),(.28,.75)],'blue',(0,0,0),44);rod0((0,0,.70),(0,0,.755),.30,'water',rd=.003,n=40);ball(0,0,.78,.08,'red')
    def arch_(ax):
        with at(0,0,0,0 if ax=='x' else 90):
            for s in(-1,1):pillow(s*.79,0,0,.40,.62,1.66,'wall',.09,0,.022,1.8);[hole(s*.79+u,z,.12,.17,.31,'l',False) for u,z in((-.04,.50),(.05,1.08))]
            ext0([(-.62,1.0)]+[(-.60*math.cos(i/16*math.pi),1.02+.56*math.sin(i/16*math.pi)) for i in range(17)]+[(.62,1.0),(.62,1.84),(-.62,1.84)],.50,'wall',(0,.25,0),'l',bev=.04);[hole(u,1.66,.10,.14,.25,'l',False) for u in(-.0,)];swoop(1.94,.56,.44,'green' if ax=='x' else 'red',.12,1.68,'x')
    @top
    def arch_x():arch_('x')
    @top
    def arch_z():arch_('y')
    @top
    def rf_cone4():swoop(1.40,1.40,.80,'red',.16,0,'y');chimney(.40,.34,.44,.56)
    @top
    def rf_mill():cone(.98,1.0,'green',0);rod((0,-.45,.20),(0,-.86,.20),.055,'beech')
    @top
    def rf_bell():belf(0,1.12)
    @top
    def rf_dome():lathe([(.80,0),(.86,.03),(.86,.08)]+[(.80*math.cos(t/14*math.pi/2)**.8+.01,.08+.66*math.sin(t/14*math.pi/2)) for t in range(1,15)],'green',(0,0,0),56);bead(.84,.72,.14,'red');ball(0,0,.92,.09,'yellow')
    @top
    def rf_light():disc(.10,-.02,.82,'maple2');rod((0,0,.08),(0,0,.52),.34,'bulb',n=32);[pillow(.56*math.cos(a),.56*math.sin(a),.06,.15,.15,.52,'wall',.05) for a in(i*math.pi/3+.26 for i in range(6))];cone(.84,.66,'red',.54)
    @top
    def rf_clock():
        pillow(0,0,0,1.18,1.14,1.0,'wall',.10,0,.025,1.8)
        for f in 'lr':
            q=V(face(f,.58,0,.50));a=nrm[f];U=V((1,0,0)) if f=='l' else V((0,1,0));rod0(q-a*.02,q+a*.05,.36,'red',rd=.02,n=44);rod0(q+a*.03,q+a*.065,.29,'lit',rd=.01,n=40)
            for i in range(12):t=i*math.pi/6;p=q+U*.24*math.cos(t)+V((0,0,.24*math.sin(t)));rod0(p+a*.05,p+a*.08,.018 if i%3 else .030,'walnut')
            for t,l in((2.5,.14),(.9,.20)):rod0(q+a*.08,q+a*.08+U*l*math.cos(t)+V((0,0,l*math.sin(t))),.020,'walnut')
        swoop(1.18,1.14,.60,'green',.15,.97,'y')
    @top
    def i_lamp():
        with at(-.68,.68):lathe([(.15,0),(.13,.08),(.06,.20),(.05,.70),(.08,.90)],'wall',(0,0,0),24);pillow(0,0,.88,.26,.26,.28,'wall',.05);[hole(0,.92,.14,.19,.13,f,False) for f in 'lr'];cone(.22,.20,'red',1.14)
    @top
    def i_o_room():base('maple',.80);cottage(0,.04,1.02,.92,1.30,.66,'red');hole(.30,.95,.16,.2,.42,'l') if 0 else None
    @top
    def i_snack():base();cottage(-.05,.10,1.0,.84,.70,.50,'orange','x');box(.10,-.58,.05,.90,.24,.28,'maple2');[ball(-.20+i*.2,-.58,.38,.08,('crust','red','cream','crust')[i]) for i in range(4)]
    @top
    def i_stage():
        pillow(0,0,0,1.5,1.34,.20,'slab',.06,0,.014,2);ext0([(-.70,0),(-.50,0)]+[(-.50*math.cos(i/14*math.pi),.56+.42*math.sin(i/14*math.pi)) for i in range(15)]+[(.50,0),(.70,0),(.70,1.10),(-.70,1.10)],.26,'wall',(0,.40,.18),'l',bev=.04);box(0,.46,.18,1.2,.06,1.0,'red');[rod((s*(.46-i*.085),.20,.18),(s*(.46-i*.085),.20,1.0),.05,'red') for s in(-1,1) for i in range(2)];swoop(1.44,.34,.34,'green',.10,1.20,'x');[ball(-.5+i*.25,-.52,.24,.05,'bulb') for i in range(5)]
