# 깡통 마을: 접고 말고 못 박은 양철. 기둥은 골이 진 통조림 깡통이다
PAL=dict(maple='#b9ada0',maple2='#a89a8a',beech='#8a6a4e',walnut='#4a3324',cream='#e4d6b4',white='#efe6cf',green='#6fa99a',green2='#4f8a7c',moss='#8cbc9c',yellow='#d9ae4a',yellow2='#c48f38',orange='#cc7a3c',red='#c4453a',blue='#4f8c98',dark='#3c332c',page='#efe4c8')
LIGHT=dict(sun=3.5,col='#ffeacc',amb=.78,ang=12,grad=('#8a6a50','#e0c6a6','#fffaf0'))
BARE=('maple','maple2','beech','dark','walnut')
def paint(n,c,bare='#b3a594',k=1):
    q=Nd(n);a=q.noise(5,5,dist=.5);b=q.noise(19,4);st=q.noise(2.4,4);e=q.math('MULTIPLY',q.edge(.022),q.rng(b,.30,.55,.35,1));chip=q.math('MINIMUM',q.math('ADD',q.rng(a,.63,.66,0,1),e),1);rust=q.rng(b,.44,.62,0,1)
    p=q.mix(q.rng(st,.35,.7,0,.30),c,'#7a5234');p=q.mix(q.rng(q.noise(30,3),.66,.74,0,.22),p,'#f2e6cc');met=q.mix(rust,bare,'#8a5030');r=q.mix(q.math('MULTIPLY',chip,k),p,met);r=q.hsv(r,q.rng(q.rnd,0,1,.94,1.05));r=q.mix(q.rng(q.ao(.10),.3,.95,.60,0),r,'#3a2012')
    q.set(Base_Color=r,Metallic=q.math('MULTIPLY',chip,.55),Roughness=q.rng(chip,0,1,.42,.5),Specular_IOR_Level=.4,Normal=q.bump(chip,.4,-.010,q.bump(st,.18,.03)))
def bare(n,c,c2='#8d7a68'):
    q=Nd(n);a=q.noise(3,4,dist=.4);b=q.noise(22,4);s_=q.noise(8,3,(1,1,9));r=q.mix(q.rng(a,.35,.7,0,1),c,c2);r=q.mix(q.rng(b,.60,.70,0,.65),r,'#80492a');r=q.mix(q.math('MULTIPLY',q.edge(.02),.55),r,'#f4ead8');r=q.hsv(r,q.math('MULTIPLY',q.rng(s_,.3,.7,.90,1.08),q.rng(q.rnd,0,1,.92,1.06)));r=q.mix(q.rng(q.ao(.10),.3,.95,.70,0),r,'#3c2415')
    q.set(Base_Color=r,Metallic=.50,Roughness=q.rng(a,.3,.7,.30,.50),Normal=q.bump(b,.10,.008,q.bump(a,.30,.03)))
def wood(n,c,*a):
    if n in BARE[:3]:bare(n,c,lerp_(c))
    elif n in('walnut','dark','page'):plain0(n,c,.85)
    else:paint(n,c)
def lerp_(c):return '#'+''.join('%02x'%int(int(c[i:i+2],16)*.74) for i in(1,3,5))
def mats():
    bare('tin','#cdc2b4','#9c8d7d');bare('rim','#b8a48a','#7c6048');bare('silver','#ddd6cc','#b0a497');paint('teal','#6fa99a');paint('enam','#efe4cc','#8a5030');plain('tomato','#c8362a',.5);plain('calyx','#5f8a3a',.6);plain('soil','#3a2618',.95);plain('sprig','#86b84a',.55);plain('water','#a9c8cc',.10);plain('cap','#c4453a',.4);bare('brass','#d9a94e','#9a6c2c')
def rivet(p,f='t',r=.026,m='tin'):
    p=V(p);a=nrm[f];o=lathe0([(r,0),(r*.92,r*.35),(r*.55,r*.62),(.001,r*.7)],m,p,12,a if f!='t' else None)
def screw(x,y,z,r=.052,a=0):lathe0([(r*1.25,z),(r*1.25,z+.007),(r,z+.010),(r*.85,z+.026),(.001,z+.032)],'silver',(x,y,0),20);box0(x,y,z+.026,r*1.3,.014,.010,'walnut',0,(0,0,a))
def can(x,y,z1,z0,r,m='tin',dent=0,label=0,ribs=None):
    """통조림: 말아 올린 테 둘, 가운데 골"""
    h=z1-z0;n=ribs or max(3,int(h/.052));P=[(r*.90,z0+.004),(r*1.0,z0),(r*1.035,z0+.014),(r*1.035,z0+.030),(r*.985,z0+.044)];a,b=z0+.07,z1-.07;K=n*6
    if label:P+=[(r*.985,z0+.05),(r*.985,z1-.05)]
    else:P+=[(r*(.975+(.022 if not dent else .008)*math.sin(i/6*2*math.pi)),a+(b-a)*i/K) for i in range(K+1)]
    P+=[(r*.985,z1-.044),(r*1.035,z1-.030),(r*1.035,z1-.014),(r*1.0,z1),(r*.92,z1-.002),(r*.90,z1-.02)];o=lathe0(P,m,(x,y,0),56)
    if dent:
        s=random.uniform(0,90);me=o.data
        for v in me.vertices:
            t=(v.co.z-z0)/h;k=math.sin(math.pi*min(1,max(0,t)))**.6;q=NZ.voronoi(V((v.co.x*2.6+s,v.co.y*2.6,v.co.z*3.2)))[0];d=(q[1]-q[0])*.20*k*dent;rr=math.hypot(v.co.x,v.co.y)
            if rr>.1:f=1-d/rr*.55;v.co.x*=f;v.co.y*=f
        me.set_sharp_from_angle(angle=R(24))
    if label:
        # 토마토 그림을 오려 붙인 상표
        rr=r*1.0
        for az in(-88,-2) if label==1 else(-45,):
            W=lambda u,v,d=.0:V((x+(rr+d)*math.cos(R(az)+u/rr),y+(rr+d)*math.sin(R(az)+u/rr),(z0+z1)/2-.02+v));R1=min(h*.33,r*.52);grid(lambda u,v:W(R1*v*math.cos(u*2*math.pi)*1.08,R1*v*math.sin(u*2*math.pi)*(.90+.05*math.cos(u*4*math.pi)),.006),28,4,'tomato',True);L=[];
            for i in range(5):a=math.pi/2+(i-2)*.80;L.append([W(.035*math.cos(a+1.5),R1*.80+.035*math.sin(a+1.5),.012),W(R1*.72*math.cos(a),R1*.80+R1*.50*math.sin(a),.012),W(.035*math.cos(a-1.5),R1*.80+.035*math.sin(a-1.5),.012)])
            raw([p for q in L for p in q],[(i*3+2,i*3+1,i*3) for i in range(5)],'calyx')
    return o
def box(x,y,z,w,d,h,m='maple',bev=.03,rot=None,ax=None):
    k=min(w,d,h);o=box0(x,y,z,w,d,h,m,min(.014,k*.25),rot,ax)
    if k>.18 and not rot:
        # 접어 만 윗테와 못
        tube0([(x+a,y+b,z+h) for a,b in rrect(w,d,.03,2)],.016,'rim',True);tube0([(x+a,y+b,z+.016) for a,b in rrect(w,d,.03,2)],.012,'rim',True)
        for u in(-1,1):
            for zz in(z+h*.14,z+h*.86):
                if h>.28:rivet((x+u*(w/2-.07),y-d/2,zz),'l',.020);rivet((x+w/2,y+u*(d/2-.07),zz),'r',.020)
    return o
def rod(a,b,r,m='maple',r2=None,rd=None,n=None):
    a,b=V(a),V(b);L=(b-a).length
    if r>.115 and L>r*.55 and r2 is None:
        G_=at(0,0,0);e=G_.__enter__();can(0,0,L,0,r,m,ribs=max(2,int(L/.07)));G_.__exit__();e.location=a;e.rotation_euler=(b-a).to_track_quat('Z','Y').to_euler();lathe0([(r*.9,L-.02),(.001,L-.018)],'rim',(0,0,0),30).parent=e;return e
    return rod0(a,b,r,m,r2,min(r*.14,.012),n)
def disc(z1,z0,r,m,p=(0,0)):
    """병뚜껑: 옆이 톱니로 눌려 있다"""
    h=z1-z0;n=max(20,int(r*70));v=[];f=[];N=n*4
    Z=[(r*.96,z0),(r,z0+h*.06),(r,z0+h*.80),(r*.965,z1),(r*.84,z1),(r*.82,z1-min(.02,h*.2)),(.001,z1-min(.02,h*.2))]
    for q,(rr,z) in enumerate(Z):
        for i in range(N):a=i/N*2*math.pi;k=1-(.022 if q in(1,2) else .008 if q<4 else 0)*(1+math.cos(a*n))/2*(.6/max(.3,r));v.append((rr*k*math.cos(a),rr*k*math.sin(a),z))
    f=[(k*N+i,k*N+(i+1)%N,(k+1)*N+(i+1)%N,(k+1)*N+i) for k in range(len(Z)-1) for i in range(N)];o=raw(v,f,m,40);o.location=(*p,0);return o
def bead(z1,z0,r,m,p=(0,0),fat=.5):h=z1-z0;return lathe0([(r-h*.5,z0)]+[(r-h*.5+h*.5*math.sin(i/10*math.pi),z0+h*(1-math.cos(i/10*math.pi))/2) for i in range(1,10)]+[(r-h*.5,z1)],m,(*p,0),48)
def ball(x,y,z,r,m='maple',s=(1,1,1),seg=28):
    o=ball0(x,y,z,r,m,s,seg)
    if r>.09 and s==(1,1,1):bead(z+r*.10,z-r*.10,r*1.06,'rim',(x,y))
    return o
def ext(P,t,m='maple',o=(0,0,0),f='l',holes=(),bev=.02,ax=0):return ext0(P,t,m,o,f,holes,min(bev,.010),ax)
def win(u,z,w=.30,h=.42,pl=0,f='l',fr='beech',top=True,sill=True,lit='lit'):
    pl=abs(pl);h*=.94;ext0(rect(w,h),.02,lit,face(f,pl,u,z,-.006),f,bev=0);ext0(rect(w+.11,h+.11,-.055),.055,'beech',face(f,pl,u,z),f,[rect(w,h)],bev=.008)
    ext0(rect(.026,h),.034,'beech',face(f,pl,u,z),f,bev=0);ext0(rect(w,.026,h*.5),.034,'beech',face(f,pl,u,z),f,bev=0);[rivet(face(f,pl,u+a*(w/2+.028),z+b,.055),f,.016) for a in(-1,1) for b in(-.028,h+.028)]
def tab(u,z,pl,f,s=1):
    """음료수 따개로 단 덧창"""
    c=lambda d:face(f,pl,u,z,d);P=rrect(.15*s,.34*s,.07*s,6);ext0([(a,b+.17*s) for a,b in P],.03,'silver',c(0),f,[[(a,b+.08*s) for a,b in circ(.042*s,16)],[(a,b+.235*s) for a,b in rrect(.085*s,.11*s,.04*s,4)]],bev=.008)
def door(u,z,w=.36,h=.66,pl=0,f='l',m='green',fr='cream'):
    pl=abs(pl);ext0(rect(w+.11,h+.06),.045,'beech',face(f,pl,u,z),f,[rect(w,h)],bev=.008);ext0(rect(w,h),.022,m,face(f,pl,u,z),f,bev=0);[ext0(rect(w*.72,h*.34,h*q),.034,m,face(f,pl,u,z),f,bev=.010) for q in(.08,.54)];knob(face(f,pl,u+w*.34,z+h*.48,.02),.024,'yellow',f)
def knob(p,r,m='yellow',f='l'):p=V(p);a=nrm[f];rod0(p,p+a*r*1.4,r*1.1,m,rd=r*.3)
def wave_(w,l,m,n,amp=.022,th=.014):
    """골판 양철 한 장. w는 골이 늘어선 쪽, l은 골이 흐르는 쪽"""
    return grid(lambda u,v:V(((u-.5)*w,(v-.5)*l,amp*math.cos(u*n*2*math.pi))),n*8,2,m,so=th,ang=60)
def gable(w,d,h,m='green',ov=.13,t=.075,z=0,ridge='x',n=5,ball_=True):
    """골함석 지붕. 마루에 반으로 쪼갠 관을 덮는다"""
    with at(0,0,z,0 if ridge=='y' else 90):
        W,D_=(w,d) if ridge=='y' else(d,w);q=W/2;L=math.hypot(q,h);an=math.degrees(math.atan2(h,q));L2=L*(q+ov)/q;D2=D_+2*ov
        for s in(-1,1):
            with at(0,0,h+.03,0,0,s*an):
                with at(s*L2/2,0,0,90):wave_(D2,L2,m,max(5,int(D2/.135)))
                for k in(-.8,0,.8):rivet((s*L2*.90,k*D2/2,.03),'t',.022,'silver')
        rod0((0,-D2/2-.02,h+.035),(0,D2/2+.02,h+.035),.062,'tin',rd=.01);ext0([(-q,0),(q,0),(0,h)],D_*.97,'cream',(0,D_*.485,0),'l',bev=.006)
def cone(R_,h,m='green',z=0,n=4,tip='yellow',ph=45,rows=1,p=(0,0)):
    """접어 붙인 깔때기. 여러 층이면 주름진 과자 틀을 엎어 쌓는다"""
    with at(*p,0):
        if rows==1:
            lathe0([(R_*.97,z),(R_*1.02,z+.015),(R_*1.0,z+.035),(R_*.90,z+.05),(.07,z+h*.94),(.07,z+h)],m,(0,0,0),44);[tube0([(R_*.95*math.cos(a),R_*.95*math.sin(a),z+.05),(.07*math.cos(a),.07*math.sin(a),z+h*.95)],.011,'rim') for a in(R(-70),R(50),R(170))]
            if tip:bead(z+h+.05,z+h-.02,.09,'rim');tube0([(.0+.07*math.cos(t/14*2*math.pi),0,z+h+.10+.07*math.sin(t/14*2*math.pi)) for t in range(14)],.016,'silver',True)
        else:
            for i in range(rows):
                t=i/rows;r0=R_*(1-t*.78);z0=z+h*t*.90;hh=h/rows*1.25;k=18
                def f(u,v):a=u*2*math.pi;g=1+.07*math.cos(a*k)*(1-v*.6);r=r0*(1-.72*v**1.15)*g;return V((r*math.cos(a),r*math.sin(a),z0+hh*v))
                grid(f,k*6,5,m,True,.014,50)
            rod0((0,0,z+h*.9),(0,0,z+h*1.06),.03,'silver')
def pine(x,y,z,h=1.2,m='green',m2='green2',n=8,rows=3,trunk='beech'):
    with at(x,y,z,random.uniform(0,45)):rod0((0,0,0),(0,0,h*.95),h*.030,'tin');cone(h*.30,h*.80,m if m!='moss' else 'green',h*.20,n,None,0,3);can(0,0,h*.13,0,h*.13,'yellow',ribs=2)
def sleaf(p,d,L,m='green',w=.42):
    """양철 잎 한 장: 가운데를 접었다"""
    M=frm(p,d,(0,0,1))
    def f(u,v):s=2*u-1;ww=L*w*.5*math.sin(math.pi*min(1,v**.8))**.85;return M@V((-abs(s)*ww*.35+.14*L*v*v,s*ww,L*v))
    grid(f,4,8,m,so=.014,ang=30)
def fork(x,y,z,h,az=45):
    """포크 줄기"""
    with at(x,y,z,az):
        rod0((0,0,0),(0,0,h*.58),.032*h+.008,'silver',.026*h+.008);ext0([(-.03,0),(.03,0),(.115*h,.13*h),(.115*h,.20*h),(-.115*h,.20*h),(-.115*h,.13*h)],.045,'silver',(0,.022,h*.50),'l',bev=.010)
        for i in range(4):x=(-.096+i*.064)*h;rod0((x,0,h*.68),(x,-.012,h),.019*h+.006,'silver',.012*h+.005)
def cup(x,y,z,r,h,m='yellow',k=16):
    """주름진 과자 틀"""
    def f(u,v):a=u*2*math.pi;g=1+.085*math.cos(a*k);q=r*(.74+.26*v)*g;return V((x+q*math.cos(a),y+q*math.sin(a),z+h*v))
    grid(f,k*6,3,m,True,.014,50);rod0((x,y,z+.01),(x,y,z+h*.86),r*.80,'soil',rd=.02,n=24)
def tree(x,y,z,h=1.2,m='green',fruit=None,trunk='beech'):
    cup(x,y,z,h*.19,h*.16);fork(x,y,z+h*.10,h*.88);L=[(-.5,.30,.22),(.62,.36,.25),(-.72,.55,.26),(.50,.58,.27),(-.35,.74,.22),(.72,.20,.20)]
    for i,(s,t,l) in enumerate(L):
        a=R(45+(0 if s>0 else 180)+(-28 if i%2 else 28));p=V((x,y,z+h*(t+.02)));d=V((math.cos(a)*abs(s),math.sin(a)*abs(s),.75));q=p+d.normalized()*h*.14;tube0([p,q],.014,'beech');sleaf(q,d+V((0,0,.1)),h*l*1.15,m if m!='yellow' else 'yellow')
        if fruit and i%2:capf(q+V((.05,-.06,-.03)),h*.06,fruit)
def capf(p,r,m,n=12):
    """병뚜껑 한 개, 카메라 쪽을 본다"""
    M=frm(p,(1,-1,.9));N=n*4;v=[];Z=[(r*.9,.0),(r,.006),(r*.97,r*.32),(r*.70,r*.42),(.001,r*.42)]
    for q,(rr,zz) in enumerate(Z):
        for i in range(N):a=i/N*2*math.pi;k=1-(.10 if q<2 else 0)*(1+math.cos(a*n))/2;v.append(M@V((rr*k*math.cos(a),rr*k*math.sin(a),zz)))
    raw(v,[(k*N+i,k*N+(i+1)%N,(k+1)*N+(i+1)%N,(k+1)*N+i) for k in range(len(Z)-1) for i in range(N)],m,50)
def leafb(x,y,z,h,az=0,m='green',lean=22,w=.42):a=R(az);l=R(lean);sleaf((x,y,z),(math.sin(l)*math.cos(a),math.sin(l)*math.sin(a),math.cos(l)),h,m if m!='moss' else 'green',w*1.2)
def tulip(x,y,z,h=.42,m='yellow',lean=0):tube0([(x,y,z),(x+.01,y,z+h*.80)],.016,'tin');capf((x,y,z+h*.84),h*.20,m)
def clover(x,y,z,r,n=14):
    for i in range(n):
        a=i*2.4;q=r*math.sqrt((i+.5)/n);p=V((x+q*math.cos(a),y+q*math.sin(a),z+.10+.10*(1-i/n)+j(.02)));tube0([(x+q*.5*math.cos(a),y+q*.5*math.sin(a),z),p],.008,'sprig')
        for k in range(3):b=R(k*120+i*40);o=ball0(*(p+V((math.cos(b)*.035,math.sin(b)*.035,.005))),.040,'sprig',(1,1,.28),12)
def planter(x,y,z,s=.5,n=2,m='green2',fl='yellow'):cup(x,y,z,s*.52,s*.44,'tin' if m=='green2' else m);clover(x,y,z+s*.38,s*.48,12);[tulip(x+(i-(n-1)/2)*s*.4,y+(i-(n-1)/2)*s*.3,z+s*.38,s*.85,fl if i%2 else 'red') for i in range(n)]
def base(m='maple2',s=.82,h=.07):box0(0,0,0,2*s,2*s,h,{'maple2':'red','maple':'red','moss':'green','beech':'maple2'}.get(m,m),.012);tube0([(x,y,h) for x,y in rrect(2*s,2*s,.05,3)],.018,'rim',True);[screw(a*(s-.09),b*(s-.09),h,.034,30*a+15*b) for a in(-1,1) for b in(-1,1)];return h
def crate(x,y,z,w,d,h,m='yellow',inside='walnut'):
    with at(x,y,z):
        P=rrect(w,d,min(w,d)*.28,6);ext0(P,h,m,(0,0,0),'t',[[(a*.93,b*.91) for a,b in P]],bev=.008);ext0([(a*.94,b*.92) for a,b in P],h*.55,inside,(0,0,.01),'t',bev=0);[tube0([(a,b,q) for a,b in P],.014,'rim',True) for q in(.012,h)]
def pegs(s=.80,z=0,r=.042,P=None):[screw(x,y,z,.050,x*70+y*40) for x,y in P or((-s,-s),(s,-s),(s,s),(-s,s))]
def plate(x,y,z1,w,d,t,m,sc_=.87,ang=0):
    """양철 테를 두른 칠판 한 장"""
    box0(x,y,z1-t,w,d,t,'rim',.018);box0(x,y,z1-.02,w-.07,d-.07,.026,m,.010);[screw(x+a*(w/2-.10),y+b*(d/2-.10),z1+.004,.046 if w>1.2 else .036,a*50+b*20+x*90) for a in(-1,1) for b in(-1,1)]
def slab(z1=0,t=.34,m='maple',s=.985,r=.05,bev=.035):plate(0,0,z1,2*s,2*s,.15,{'maple':'teal','maple2':'red'}.get(m,m));box0(0,0,z1-t,2*s-.10,2*s-.10,t-.12,'red',.012);[rivet(face(f,s-.05,u,z1-t+.10),f,.024,'silver') for f in 'lr' for u in(-.80,-.27,.27,.80)]
def awning(w,d,z,h=.16,ms=('green','cream'),y=0,n=7):
    with at(0,y,z,0,math.degrees(math.atan2(h,d))):wave_(w,d,ms[0],9,.024)
def PIECES():
    def top(f):PIECE[f.__name__]=f
    def under_(m='red'):box0(0,0,-.34,1.87,1.87,.22,m,.012);[rivet(face(f,.935,u,-.24),f,.024,'silver') for f in 'lr' for u in(-.80,-.27,.27,.80)]
    def quad(ms):
        under_();[plate(a*.494,b*.494,0,.985,.985,.15,ms[i]) for i,(a,b) in enumerate(((-1,-1),(1,-1),(1,1),(-1,1)))]
    @top
    def top0():slab()
    @top
    def top1():quad(('teal','teal','red','teal'))
    @top
    def top2():slab();planter(.44,.44,.005,.62,1)
    @top
    def top3():
        # 커다란 병뚜껑 광장
        slab(0,.34,'maple2');disc(.07,0,.74,'yellow');[tube0([(x*r,y*r,.055) for x,y in circ(1,48)],.022,'rim',True) for r in(.58,.36)];capf0=rod0((0,0,.05),(0,0,.085),.18,'cream',rd=.01,n=30)
        for i in range(8):a=i*math.pi/4;rivet((.46*math.cos(a),.46*math.sin(a),.052),'t',.040,'silver')
    @top
    def top4():quad(('red','teal','red','teal'))
    @top
    def top5():
        under_('green2');box0(0,0,-.14,1.97,1.97,.09,'rim',.014)
        with at(0,0,-.022):wave_(1.94,1.95,'tin',11,.026,.02)
        [screw(x,y,-.002,.040,x*80) for x in(-.79,0,.79) for y in(-.86,.86)]
    @top
    def top6():
        slab()
        for e in(-.22,.22):box0(0,e,.045,1.97,.04,.06,'rim',.008)
        for i in range(7):box0(-.84+i*.28,0,.0,.10,.64,.045,'beech',.008);[rivet((-.84+i*.28,e,.045),'t',.018) for e in(-.28,.28)]
    @top
    def top7():
        slab(0,.34,'maple2');random.seed(7)
        for i in range(5):
            for k in range(5):
                if (i+k)%2==0 or abs(i-2)+abs(k-2)<2:disc(.045,0,.135,('red','cream','yellow','green','blue')[(i*2+k)%5],(-.56+i*.28,-.56+k*.28))
    ANY=('tin','red','teal','cream','tin','red','green2')
    @top
    def body0():box0(0,0,-.84,1.62,1.62,.52,'red',.014);tube0([(x,y,-.82) for x,y in rrect(1.62,1.62,.03,2)],.018,'rim',True);[rivet(face(f,.81,u,-.58),f,.028,'silver') for f in 'lr' for u in(-.68,.68)];can(0,0,-.84,-1.57,.44,'tin')
    @top
    def body1():
        box0(0,0,-.62,1.74,1.74,.30,'green2',.014);[can(x,y,-.62,-1.10,.33,m) for x,y,m in((-.40,-.42,'tin'),(.42,-.40,'red'),(.40,.42,'cream'))];disc(-1.08,-1.20,.66,'rim');can(0,0,-1.18,-1.57,.44,'teal')
    @top
    def body2():
        # 층층이 작아지는 과자 상자
        for z1,z0,r,m in((-.33,-.68,.82,'yellow'),(-.66,-1.02,.66,'red')):can(0,0,z1,z0,r,m)
        can(0,0,-1.0,-1.57,.45,'cream',label=1)
    @top
    def body3():
        # 불 켜진 통조림 방
        P=rrect(1.74,1.74,.34,8);ext0(P,1.06,'blue',(0,0,-1.40),'t',bev=.012);[tube0([(x,y,z) for x,y in P],.030,'rim',True) for z in(-.35,-1.39,-.52,-1.22)]
        for f in 'lr':[win(u,-1.10,.34,.44,.865,f) for u in(-.36,.36)]
        can(0,0,-1.38,-1.57,.44,'tin',ribs=2)
    def stack(z,L,o=0):
        for i,(h,m,kw) in enumerate(L):can(.016*math.sin(i*2+o),.016*math.cos(i*3+o),z+.004,z-h-.004,.425,m,**kw);z-=h
    @top
    def leg():stack(0,[(.67,'tin',{}),(.67,'cream',dict(label=1)),(.66,'red',{})])
    @top
    def leg1():stack(0,[(.67,'teal',{}),(.67,'tin',dict(dent=1)),(.66,'tin',{})],1)
    @top
    def leg2():stack(0,[(.67,'red',{}),(.67,'tin',{}),(.66,'teal',dict(dent=.6))],2)
    @top
    def under0():stack(-1.55,[(.15,'tin',dict(ribs=1)),(.67,'red',{}),(.67,'tin',dict(dent=1)),(.66,'cream',dict(label=1))],3)
    @top
    def under1():can(0,0,-1.55,-2.16,.425,'cream',label=1);lathe0([(.43,-2.14),(.42,-2.20),(.12,-2.62),(.10,-2.66),(.06,-3.02),(.045,-3.02)][::-1],'tin',(0,0,0),44);bead(-2.60,-2.68,.14,'rim')
    @top
    def under2():
        can(0,0,-1.55,-2.10,.425,'teal');can(0,0,-2.10,-2.58,.34,'tin',dent=.7);bead(-2.56,-2.64,.30,'rim');rod0((0,0,-2.6),(0,0,-2.86),.03,'rim');tube0([(.12*math.cos(t/16*1.6*math.pi+1.3),0,-2.98+.12*math.sin(t/16*1.6*math.pi+1.3)) for t in range(17)],.032,'silver');rod0((0,0,-3.10),(0,0,-3.34),.02,'rim');capf((0,0,-3.42),.15,'red')
    def stair_(dx,dy,k):
        N=8;L=1.6;W=1.42;s=.2465
        with at(0,0,0,{(1,0):0,(0,1):90,(-1,0):180,(0,-1):270}[(dx,dy)]):
            Z=[(-.985,0)]
            for i in range(N):Z+=[(-.985+i*s,(i+1)*L/N),(-.985+(i+1)*s,(i+1)*L/N)]
            t=.035;sheet_=Z+[(.985,L-t)]+[q for i in range(N-1,-1,-1) for q in((-.985+i*s+t,(i+1)*L/N-t),(-.985+i*s+t,i*L/N-t))]
            ext0(sheet_[:-1]+[(-.985+t,-.03)],W,'tin',(0,W/2,0),'l',bev=.006)
            for i in range(N):
                x=-.985+i*s;z=(i+1)*L/N;rod0((x+.005,-W/2+.01,z-.012),(x+.005,W/2-.01,z-.012),.020,'silver',rd=.005);[box0(x+.09+q*.055,0,z,.022,W-.12,.009,'tin' if k!=2 else 'red',.003) for q in range(3)]
            for e,o in((-W/2-.005,0),(W/2+.030,0)):
                ext0([(-.985,-.33)]+[(a,b+.012) for a,b in Z]+[(.985,L-.34),(.90,L-.34),(-.86,-.33)],.026,'maple2' if k!=2 else 'red',(0,e,0),'l',bev=.005)
                for i in range(0,N):rivet((-.90+i*s,e-.026,(i+.35)*L/N-.06),'l',.018)
            if k==1:
                for e in(-W/2+.02,W/2-.02):
                    for i in(0,3,6):x=-.862+i*s;z=(i+1)*L/N;rod0((x,e,z-.02),(x,e,z+.50),.024,'rim');capf((x,e,z+.53),.055,'red')
                    tube0([(-.862+i*s*.5,e,(i*.5+1)*L/N+.44-.05*abs(math.sin(i/6*math.pi))) for i in range(13)],.014,'silver')
    def bridge_(ax,k):
        with at(0,0,0,0 if ax=='x' else 90):
            if k in(0,3):
                with at(0,0,-.04):wave_(1.96,1.30,'tin' if k==0 else 'yellow',12,.022,.018)
                [box0(0,e,-.20,1.96,.07,.16,'red' if k==0 else 'green2',.010) for e in(-.62,.62)];[rivet((u,-.655,-.12),'l',.024,'silver') for u in(-.8,-.4,0,.4,.8)]
                if k==0:
                    for e in(-.50,.50):tube0([(-.90*math.cos(t/20*math.pi),e,-.98+.74*math.sin(t/20*math.pi)) for t in range(21)],.045,'rim');[rod0((.9*math.cos(a)*1.0,e,-.98+.74*math.sin(a)),(.9*math.cos(a),e,-.16),.018,'silver') for a in(R(35),R(62),R(90),R(118),R(145))]
            else:
                # 자와 숟가락 자루를 깐 다리
                for i in range(8):box0(-.862+i*.2465,0,-.09,.225,1.26,.055,('red','tin','teal','tin')[i%4] if k==2 else 'tin',.010);[rivet((-.862+i*.2465,e,-.035),'t',.020) for e in(-.54,.54)]
                for e in(-.60,.60):box0(0,e,-.18,1.96,.05,.10,'rim',.008);[rod0((u,e,-.1),(u,e,.46),.022,'rim') for u in(-.88,-.29,.29,.88)];[tube0([(-.88+i*.088,e,z-.05*abs(math.sin(i/20*3*math.pi))) for i in range(21)],.014,'silver') for z in(.44,.26)];[capf((u,e-.02,.48),.055,('red','yellow')[q%2]) for q,u in enumerate((-.88,-.29,.29,.88))]
    for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
        for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
    for a_ in 'xz':
        for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
    def tower_(t,k):
        r=.70;m=('teal','cream','red')[k]
        if t=='cy':can(0,0,1.40,0,r,m,ribs=16);q=.715
        elif t=='sq':box0(0,0,0,1.40,1.40,1.38,m,.014);[tube0([(x,y,z) for x,y in rrect(1.40,1.40,.04,3)],.028,'rim',True) for z in(.03,.20,1.20,1.37)];[box0(x,y,0,.10,.10,1.38,'tin',.010) for x,y in((-.68,-.68),(.68,-.68),(.68,.68))];[rivet(face(f,.73,u,z),f,.024,'silver') for f in 'lr' for u in(-.68,.68) for z in(.1,.5,.9,1.28)];q=.70
        else:
            with at(0,0,0,22.5):ext0(circ(r*1.06,8),1.38,m,(0,0,0),'t',bev=.014);[tube0([(x,y,z) for x,y in circ(r*1.06,8)],.026,'rim',True) for z in(.03,1.36)]
            q=r*1.06*math.cos(math.pi/8)
        if k==0:door(0,.05,.38,.74,q);win(0,.46,.32,.46,q,'r')
        else:[(win(0,.46,.30,.44,q,f),tab(-.26,.50,q,f),tab(.26,.50,q,f)) for f in 'lr'] if t=='sq' else [win(0,.46,.30,.44,q,f) for f in 'lr']
    for t_ in('sq','cy','oc'):
        for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
    def coland(R_,z,m='red',n=7):
        """구멍 숭숭한 소쿠리"""
        H=R_*.72;lathe0([(R_*math.cos(t/18*math.pi/2)+.001,z+H*math.sin(t/18*math.pi/2)) for t in range(19)],m,(0,0,0),56);bead(z+.035,z-.035,R_*1.06,m);
        for i in range(1,n):
            t=i/n*math.pi/2*.96;r=R_*math.cos(t);c=max(3,int(2*math.pi*r/.16))
            Ms=[]
            for k in range(c):a=(k+(i%2)*.5)/c*2*math.pi;p=V((r*math.cos(a),r*math.sin(a),z+H*math.sin(t)));nn=V((math.cos(a)*math.cos(t)*.72,math.sin(a)*math.cos(t)*.72,math.sin(t)));Ms.append(frm(p,nn,None,(.030,.030,.008)))
            many(Ms,'walnut',sph(12,6))
        for s in(-1,1):tube0([(s*(R_*1.04+.13*math.sin(t/12*math.pi)),.16*math.cos(t/12*math.pi),z+.02) for t in range(13)],.030,m)
    def pipe(x,y,z,h):[lathe0([(.075,0),(.09,.012),(.075,.024),(.075,h/4)],'tin',(x+.02*i*(i>1),y,z+i*h/4),20) for i in range(4)];lathe0([(.075,0),(.14,.10),(.145,.12),(.10,.10)],'silver',(x+.06,y,z+h),22)
    def chouse(s=1,body='enam',cap='red'):
        with at(0,0,0,0,0,0,s):
            can(0,0,.74,.05,.62,body,label=2);can(0,0,.90,.72,.63,cap,ribs=2)
            for a in(-98,8):
                with at(0,0,0,a+90):win(0,.34,.26,.30,.625);tab(-.25,.33,.625,'l',.9);tab(.25,.33,.625,'l',.9)
            coland(.64,.90,cap);pipe(.30,.30,1.18,.34);cup(-.12,-.72,.05,.13,.12,'tin',12);clover(-.12,-.72,.14,.12,8)
    @top
    def i_house():base('red',.78,.05);chouse(.98)
    @top
    def i_mhouse():chouse(.98,'teal','yellow')
    @top
    def i_o_shelter():base('green',.80,.05);chouse(1.02,'enam','green2')
    def grater(h,w0,w1,z=0):
        """강판: 네 면에 구멍과 혀"""
        v=[(a*w,b*w,zz) for w,zz in((w0,z),(w1,z+h)) for a,b in((-1,-1),(1,-1),(1,1),(-1,1))];raw(v,[(i,(i+1)%4,4+(i+1)%4,4+i) for i in range(4)]+[(4,5,6,7)],'silver',20,.012)
        [tube0([v[i],v[i+4]],.020,'rim') for i in range(4)];[tube0(v[i*4:i*4+4],.022,'rim',True) for i in(0,1)]
        for f in 'lr':
            for r in range(8):
                t=(r+.9)/9;w=w0+(w1-w0)*t;c=4
                for k in range(c):
                    u=(-1+(2*k+1)/c)*w*.82;p=V(face(f,w,u,z+h*t));nn=(nrm[f]+V((0,0,(w0-w1)/h))).normalized();m='lit' if (r+k)%3 else 'walnut'
                    many([frm(p+nn*.004,nn,(0,0,1),(.040,.036,.008))],m,sph(12,6));many([frm(p+nn*.014+V((0,0,-.020)),nn,(0,0,1),(.018,.042,.020))],'silver',sph(12,6))
    def lantern(z,r):
        disc(z+.05,z,r,'rim');rod0((0,0,z+.04),(0,0,z+.26),r*.50,'bulb',rd=.03);[rod0((r*.82*math.cos(a),r*.82*math.sin(a),z+.04),(r*.82*math.cos(a),r*.82*math.sin(a),z+.36),.016,'rim') for a in(i*math.pi/3 for i in range(6))];lathe0([(r*1.45,z+.34),(r*1.5,z+.36),(r*1.4,z+.38),(.07,z+.74),(.06,z+.80),(.08,z+.81),(.08,z+.84),(.001,z+.84)],'tin',(0,0,0),44);tube0([(r*.6+.10*math.sin(t/12*math.pi),0,z+.52+.10*math.cos(t/12*math.pi)) for t in range(13)],.018,'silver')
    @top
    def i_belfry():base('red',.74,.05);grater(.98,.44,.27,.05);lantern(1.03,.25);cup(.52,-.56,.05,.14,.14,'tin',12);clover(.52,-.56,.16,.13,8)
    @top
    def rf_light():disc(.10,-.02,.80,'red');lantern(.08,.52)
    @top
    def rf_dome():bead(.06,-.02,.82,'rim');coland(.78,.03,'red',8)
    @top
    def rf_scope():
        disc(.10,-.02,.84,'green');coland(.60,.08,'blue',6);a=V((.10,.08,.42));d=V((-.35,-.72,.62)).normalized()
        for i,(r,l) in enumerate(((.19,.40),(.155,.36),(.125,.28))):
            q=a+d*sum((.40,.36,.28)[:i]);rod(q,q+d*l,r,('red','tin','yellow')[i])
    @top
    def rf_clock():
        # 자명종: 둥근 통과 종 둘
        disc(.10,0,.78,'red');[rod0((x,y,.08),(x*.7,y*.7,.30),.04,'silver') for x in(-.4,.4) for y in(-.4,.4)]
        with at(0,0,.78,45):
            rod0((0,.24,0),(0,-.24,0),.54,'teal',rd=.03,n=56);rod0((0,-.22,0),(0,-.27,0),.56,'silver',rd=.02,n=56);rod0((0,-.25,0),(0,-.285,0),.47,'enam',rd=.005,n=56)
            for i in range(12):t=i*math.pi/6;box0(.39*math.cos(t),-.29,.39*math.sin(t)-.03,.030,.012,.06,'walnut',0,(0,-math.degrees(t)+90,0))
            for t,l,w in((2.5,.22,.022),(.9,.32,.016)):rod0((0,-.30,0),(l*math.cos(t),-.30,l*math.sin(t)),w,'walnut')
            rod0((0,-.28,0),(0,-.32,0),.04,'red')
            for s in(-1,1):
                with at(s*.34,0,.50,0,0,s*32):lathe0([(.25,0),(.255,.02),(.20,.13),(.10,.19),(.001,.20)],'silver',(0,0,0),30);rod0((0,0,.19),(0,0,.25),.03,'rim')
            tube0([(.14*math.cos(t/12*math.pi),0,.66+.16*math.sin(t/12*math.pi)) for t in range(13)],.022,'rim')
    @top
    def i_smith():
        # 정어리 통 공방: 뚜껑이 말려 올라갔다
        base('red',.80,.04);P=rrect(1.40,1.06,.32,8)
        with at(0,0,.05):
            ext0(P,.50,'blue',(0,0,0),'t',[[(a*.95,b*.93) for a,b in P]],bev=.010);ext0([(a*.95,b*.93) for a,b in P],.05,'beech',(0,0,.01),'t',bev=0);[tube0([(a,b,z) for a,b in P],.024,'rim',True) for z in(.02,.50)]
            # 물고기
            F=[(-.34+.68*i/16,.085*math.sin(math.pi*(i/16))**.7) for i in range(17)]+[(.34-.68*i/16,-.085*math.sin(math.pi*(i/16))**.7) for i in range(1,16)];ext0(F,.02,'silver',(0,-.528,.25),'l',bev=.006);ext0([(.30,0),(.46,.09),(.42,0),(.46,-.09)],.02,'silver',(0,-.528,.25),'l',bev=.004);ball0(-.24,-.552,.27,.016,'walnut')
            for i in range(26):pass
            S=[];
            for i in range(40):a=i/39*3.2*math.pi;r=.15-.085*i/39;S.append((r*math.cos(a-math.pi/2)+.0,r*math.sin(a-math.pi/2)))
            grid(lambda u,v:V(((v-.5)*1.16,.44+S[min(39,int(u*39))][0],.72+S[min(39,int(u*39))][1])),39,2,'silver',so=.016,ang=40);grid(lambda u,v:V(((v-.5)*1.16,.50-.06*u,.50+.07*u)),3,1,'silver',so=.016)
            win(-.05,.12,.24,.26,-.42);can(-.40,-.05,.26,.06,.10,'tin',ribs=3);[rod0((-.40+a*.05,-.05+b*.04,.20),(-.40+a*.09,-.05+b*.05,.42),.018,('red','yellow','red')[q]) for q,(a,b) in enumerate(((-1,0),(0,1),(1,-1)))];box0(.24,-.10,.06,.12,.14,.14,'maple2',.01);box0(.24,-.10,.20,.34,.18,.08,'silver',.02)
    @top
    def pt0():tree(0,0,0,1.35)
    @top
    def pt1():tree(0,0,0,1.35,'green','red')
    @top
    def d_wood():box0(0,0,0,1.66,1.62,.04,'red',.01);[screw(a*.72,b*.70,.04,.04,a*40) for a in(-1,1) for b in(-1,1)];tree(-.38,.40,.04,1.45);tree(.40,.32,.04,1.1,'green','red');tree(.0,-.38,.04,1.15,'moss')
    @top
    def i_fount():
        # 국자에서 찻잔으로
        lathe0([(.30,.0),(.50,.02),(.70,.09),(.72,.11),(.68,.11),(.48,.06),(.001,.05)],'enam',(0,0,0),52);tube0([(x*.71,y*.71,.11) for x,y in circ(1,40)],.022,'red',True)
        lathe0([(.24,.06),(.34,.10),(.40,.24),(.42,.46),(.43,.48),(.40,.48),(.37,.24),(.01,.2)],'enam',(0,-.02,0),48);tube0([(x*.415,y*.415-.02,.48) for x,y in circ(1,44)],.024,'red',True);rod0((0,-.02,.34),(0,-.02,.41),.385,'water',rd=.004,n=40);tube0([(.40+.17*math.sin(t/14*math.pi),-.02,.40-.24*t/14) for t in range(15)],.036,'enam')
        L=spl([(-.66,.30,.05),(-.70,.34,.50),(-.62,.30,.92),(-.40,.20,1.18),(-.14,.08,1.24)],7)
        for a,b in zip(L,L[1:]):rod0(a,b,.045,'silver',rd=.0)
        with at(-.02,.02,1.20,25,0,58):lathe0([(.001,-.17),(.10,-.15),(.17,-.07),(.20,.03),(.205,.04),(.18,.03),(.15,-.05),(.001,-.13)],'red',(0,0,0),36)
        tube0(spl([(.06,-.02,1.14),(.13,-.04,1.02),(.12,-.04,.42)],6),.045,'water')
    @top
    def i_well():
        can(0,0,.46,0,.52,'teal',ribs=7);rod0((0,0,.30),(0,0,.40),.48,'water',rd=.004,n=40)
        for e in(-.52,.52):rod0((e,0,.10),(e,0,1.18),.040,'rim');capf((e,-.05,.34),.07,'red')
        rod0((-.64,0,1.02),(.66,0,1.02),.045,'silver');tube0([(.66,0,1.02),(.72,-.0,.92),(.72,-.14,.90)],.022,'rim');rod0((0,0,1.02),(0,0,.74),.012,'string')
        can(0,0,.74,.50,.13,'red',ribs=3);tube0([(.13*math.cos(t/10*math.pi),0,.74+.10*math.sin(t/10*math.pi)) for t in range(11)],.010,'silver');gable(1.0,1.05,.42,'red',.14,.07,1.14)
    @top
    def i_vane():disc(.07,0,.58,'rim');[disc(.10+i*.03,.06+i*.03,.48-i*.14,('yellow','red','tin')[i]) for i in range(3)];rod0((0,0,.10),(0,0,1.34),.036,'rim');rod0((0,.03,1.30),(0,-.10,1.30),.045,'silver');cup(-.52,-.46,0,.14,.14,'tin',12);clover(-.52,-.46,.11,.12,7)
    def spoons():
        for i in range(6):
            with at(0,0,0,0,0,-i*60):
                box0(0,0,.05,.045,.025,.28,'silver',.008);M=V((0,0,.47));o=lathe0([(.001,-.055),(.06,-.045),(.105,-.015),(.12,.010),(.110,.010),(.05,-.025),(.001,-.032)],('silver','red')[i%2],(0,0,0),28);o.location=M;o.rotation_euler=(math.pi/2,0,0);o.scale=(1,1.55,1)
        rod0((0,.04,0),(0,-.08,0),.075,'brass');rivet((0,-.08,0),'l',.05,'silver')
    spin('vane',10,120,'z',spoons)
    @top
    def i_lamp():
        with at(-.68,.68):disc(.06,0,.13,'red');rod0((0,0,.04),(0,0,1.0),.026,'rim');can(0,0,1.24,1.0,.12,'tin',ribs=3);rod0((0,0,1.06),(0,0,1.18),.125,'bulb');lathe0([(.18,1.23),(.18,1.25),(.03,1.40),(.001,1.40)],'red',(0,0,0),28)
    @top
    def i_snack():
        base('red',.76,.05);can(0,.04,.92,.05,.56,'yellow',ribs=10);bead(.99,.89,.60,'rim',(0,.04));door(-.1,.07,.32,.52,.50)
        with at(0,.04,0,62):win(0,.34,.30,.32,.57)
        # 병뚜껑 차양과 지붕 위 숟가락
        disc(1.10,.96,.62,'red',(0,.04))
        with at(.05,.0,1.10,45,0,18):rod0((0,0,0),(0,0,.34),.022,'silver');o=ball0(0,0,.48,.13,'silver',(.35,1,1.35))
        [can(.42+i*.0,-.58+i*.0,.22,.05,.10,'green',ribs=2) for i in(0,)];can(.62,-.50,.19,.05,.09,'red',ribs=2)
    @top
    def i_bench():
        with at(-.20,.78):[can(e,0,.22,0,.13,('red','teal')[e>0],ribs=3) for e in(-.34,.34)];box0(0,0,.22,1.0,.30,.035,'tin',.010);box0(0,.15,.25,1.0,.03,.30,'yellow',.010);tube0([(-.5,.15,.55),(.5,.15,.55)],.018,'rim')
