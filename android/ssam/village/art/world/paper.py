# 색종이 마을: 찢은 종이를 겹겹이 쌓고, 오리고, 접고, 돌돌 만다. 덩어리는 쓰지 않는다
PAL=dict(maple='#f9e6d3',maple2='#eed3ba',beech='#cfa580',walnut='#93705c',cream='#fcf1de',white='#fffaf0',green='#5faa8e',green2='#3f8a75',moss='#a9d6ba',yellow='#f4cd7c',yellow2='#e6b65c',orange='#f09e72',red='#e07460',blue='#93badf',dark='#55607a',page='#fff8ea')
LIGHT=dict(sun=3.1,col='#fff0dc',sky='#e4f0ec',amb=.64,ang=14)
def pmat(n,c,dkc=None):
    q=Nd(n);f=q.noise(75,3);b=q.noise(18,4,(1,1,1),.5);a=q.noise(2.4,3);r=q.hsv(c,q.math('MULTIPLY',q.rng(a,.3,.7,.96,1.03),q.math('MULTIPLY',q.rng(b,.3,.7,.965,1.03),q.rng(f,.3,.7,.965,1.03))));r=q.mix(q.math('MULTIPLY',q.edge(.016,3),.55),r,'#fffaf0');r=q.mix(q.rng(q.ao(.11),.3,.95,.55,0),r,dkc or dk(c,.50));q.set(Base_Color=r,Roughness=.90,Specular_IOR_Level=.12,Normal=q.bump(f,.22,.005,q.bump(b,.25,.012)))
def dk(c,k):return '#%02x%02x%02x'%tuple(min(255,int(int(c[i:i+2],16)*(k+e))) for i,e in((1,-.04),(3,0),(5,.06)))
def lt(c,k=.5):return '#%02x%02x%02x'%tuple(int(int(c[i:i+2],16)*(1-k)+w*k) for i,w in((1,255),(3,250),(5,238)))
def wood(n,c,*a):pmat(n,c)
def mats():
    for n,c in(('rip','#fff8ea'),('mint','#bfe2d2'),('sea','#8ccbb8'),('teal','#5fae9c'),('deep','#3a8578'),('lilac','#b9bce0'),('sky','#a8cfe6'),('pinkp','#eeb9ae'),('pink2','#e6a396')):pmat(n,c)
    plain('water','#a9dbe6',.5);pmat('string','#f3e2c4');pmat('brass','#f0c66e')
STR=('mint','sea','lilac','teal','sky')
def tear(P,d=.05,a=.014,cyc=True,sd=None):
    """가장자리를 손으로 찢은 듯 흔든다"""
    s=random.uniform(0,90) if sd is None else sd;Q=[];n=len(P)
    for i in range(n if cyc else n-1):
        p,q=V((*P[i],0)),V((*P[(i+1)%n],0));k=max(1,int((q-p).length/d))
        for t in range(k):w=p.lerp(q,t/k);Q.append(w)
    if not cyc:Q.append(V((*P[-1],0)))
    return [(w.x+a*(NZ.noise(V((w.x*9+s,w.y*9,0)))+.6*NZ.noise(V((w.x*23,w.y*23+s,1)))),w.y+a*(NZ.noise(V((w.x*9,w.y*9+s,5)))+.6*NZ.noise(V((w.x*23+s,w.y*23,7))))) for w in Q]
def sheet(P,z,t,m,a=.014,o=(0,0),rip=True,f='t',pos=None):
    """찢은 종이 한 장. 가장자리로 흰 속종이가 보인다"""
    Q=tear(P,.055,a);p=pos or(o[0],o[1],z)
    if rip:
        cx=sum(x for x,y in Q)/len(Q);cy=sum(y for x,y in Q)/len(Q);k=max(max(abs(x-cx),abs(y-cy)) for x,y in Q);S=[(cx+(x-cx)*(1+.014/k)+.004*NZ.noise(V((x*40,y*40,0))),cy+(y-cy)*(1+.014/k)+.004*NZ.noise(V((x*40,y*40,9)))) for x,y in Q];ext0(S,t*.45,'rip',p,f,bev=0)
    return ext0(Q,t,m,p,f,bev=min(.004,t*.2))
def wall_(f,pl,w,z1,z0,m,wv=.03,d=0,t=.016,u=0):
    """옆면에 붙인 종이. 아래쪽을 물결치게 찢는다"""
    if abs(w-2*pl)<.09:w=2*pl;e=d+t;w+=e;u+=e/2 if f=='l' else -e/2
    s=random.uniform(0,90);n=max(8,int(w/.05));B=[(-w/2+w*i/n,z0-z1+wv*(NZ.noise(V((i*.05*3+s,0,0)))*1.6+.35*NZ.noise(V((i*.05*14,s,0))))) for i in range(n+1)];P=[(w/2,0),(-w/2,0)]+B;ext0([(a,b-(.012 if 2<=i else 0)) for i,(a,b) in enumerate(P)],t*.6,'rip',face(f,pl,u,z1,d),f,bev=0);ext0(P,t,m,face(f,pl,u,z1,d),f,bev=0)
def turned():
    g=G[0]
    while g:
        if max(map(abs,g.rotation_euler))>.01:return True
        g=g.parent
    return False
def box(x,y,z,w,d,h,m='maple',bev=.03,rot=None,ax=None):
    k=min(w,d,h)
    if rot or k<.05 or m in('lit','water','bulb'):return box0(x,y,z,w,d,h,m,min(.006,k*.2),rot,ax)
    n=max(1,round(h/.060));t=h/n;c=PAL.get(m);o=None
    for i in range(n):
        if min(w,d)>.16:o=sheet(rrect(w-.012*(i%2),d-.012*(i%2),.02,1),z+i*t,t*.97,m,min(.012,k*.06),(x,y),i%3==2 or i==n-1)
        else:o=box0(x,y,z+i*t,w-.008*(i%2),d-.008*(i%2),t*.95,m,.004)
    return o
def rod(a,b,r,m='maple',r2=None,rd=None,n=None):
    """돌돌 만 종이. 끝에 말린 금이 보인다"""
    o=rod0(a,b,r,m,r2,r*.06,n)
    if r>.055 and m not in('lit','bulb','water'):
        a,b=V(a),V(b);q=r if r2 is None else r2;F=frm(b+(b-a).normalized()*.003,b-a);tube0([F@V((q*.92*(1-t/40)*math.cos(t*.5),q*.92*(1-t/40)*math.sin(t*.5),0)) for t in range(38)],max(.005,r*.035),'rip')
        L=(b-a).length
        if L>.5 and r>.05:F=frm(a,b-a);tube0([F@V(((r+(q-r)*t/30)*1.01*math.cos(t/30*L*2.6/max(.15,r*3)),(r+(q-r)*t/30)*1.01*math.sin(t/30*L*2.6/max(.15,r*3)),L*t/30)) for t in range(31)],.006,'rip')
    return o
def pleat(P,m,p=(0,0,0),n=20,am=.06,ax=None,cap=True):
    """부채처럼 주름을 접어 두른 종이"""
    N=n*2;v=[];
    for r,z in P:v+=[((r*(1-(am if i%2 else 0)))*math.cos(i/N*2*math.pi),(r*(1-(am if i%2 else 0)))*math.sin(i/N*2*math.pi),z) for i in range(N)]
    f=[(k*N+i,k*N+(i+1)%N,(k+1)*N+(i+1)%N,(k+1)*N+i) for k in range(len(P)-1) for i in range(N)]
    if cap:f+=[tuple(range(N))[::-1],tuple(range((len(P)-1)*N,len(P)*N))]
    o=raw(v,f,m,12);o.location=p
    if ax is not None:o.rotation_euler=V(ax).to_track_quat('Z','Y').to_euler()
    return o
def lathe(P,m='maple',p=(0,0,0),n=40,ax=None):
    R_=max(r for r,z in P)
    return lathe0(P,m,p,n,ax) if R_<.10 or n<9 or m in('lit','bulb','water') else pleat(P,m,p,max(10,min(30,int(R_*44))),.055,ax)
def ball(x,y,z,r,m='maple',s=(1,1,1),seg=28):
    """벌집 접기 공"""
    if r<.065 or m in('lit','bulb','water'):return ball0(x,y,z,r,m,s,14)
    k=12;o=pleat([(max(.004,r*math.sin(i/k*math.pi)),-r*math.cos(i/k*math.pi)) for i in range(k+1)],m,(x,y,z),max(10,min(22,int(r*50))),.10);o.scale=s;return o
def disc(z1,z0,r,m,p=(0,0)):
    h=z1-z0;n=max(1,round(h/.05));o=None
    for i in range(n):o=sheet(circ(r*(1-.02*(i%2)),max(16,int(r*50))),z0+i*h/n,h/n*.96,m if (i%2==0 or n<3) else m,min(.012,r*.05),p,r>.12 and(i==n-1 or i%2==1))
    return o
def bead(z1,z0,r,m,p=(0,0),fat=.5):return disc(z1,z0,r,m,p)
def vase(z1,z0,rs,m,p=(0,0),n=12):
    k=len(rs)-1;P=[]
    for i in range(n+1):
        t=i/n*k;a=min(k-1,int(t));u=t-a;g=lambda q:rs[max(0,min(k,q))];p0,p1,p2,p3=g(a-1),g(a),g(a+1),g(a+2);P.append((max(.004,.5*(2*p1+(p2-p0)*u+(2*p0-5*p1+4*p2-p3)*u*u+(3*p1-p0-3*p2+p3)*u**3)),z1-(z1-z0)*i/n))
    return pleat(P[::-1],m,(*p,0),16,.07)
def ext(P,t,m='maple',o=(0,0,0),f='l',holes=(),bev=.02,ax=0):
    """여러 장 겹쳐 오린 종이"""
    n=max(1,round(t/.055));r=None;w=max(a for a,b in P)-min(a for a,b in P);O=V(o);N=nrm[f]
    for i in range(n):r=ext0(P,t/n*.95,m,O+N*(i*t/n),f,holes,.003)
    if w>.35 and not holes and t<.3:c=(sum(a for a,b in P)/len(P),sum(b for a,b in P)/len(P));ext0([(c[0]+(a-c[0])*1.03,c[1]+(b-c[1])*1.03) for a,b in P],min(.012,t*.4),'rip',O,f,bev=0)
    return r
def tube(P,r,m='maple',cyc=False):return tube0(P,r,m,cyc)
def win(u,z,w=.30,h=.42,pl=0,f='l',fr='cream',top=True,sill=True,lit='lit'):
    pl=abs(pl);g=arch if top else rect;ext0(g(w,h),.012,'lit',face(f,pl,u,z,.002),f,bev=0)
    for k,(e,m,d) in enumerate(((.085,'yellow' if fr!='cream' else 'maple2',.0),(.05,'cream',.014))):ext0([(a,b-e*.7) for a,b in g(w+2*e,h+1.6*e)],.018,m,face(f,pl,u,z,d),f,[[(a,b) for a,b in g(w,h)]],bev=.002)
    ext0(rect(.022,h-.005),.016,'cream',face(f,pl,u,z,.010),f,bev=0);ext0(rect(w,.022,h*.46),.016,'cream',face(f,pl,u,z,.010),f,bev=0)
def door(u,z,w=.36,h=.66,pl=0,f='l',m='green',fr='cream'):
    pl=abs(pl);[ext0(arch(w+2*e,h+e),.016,mm,face(f,pl,u,z,d),f,bev=.002) for e,mm,d in((.10,'maple2',0),(.055,'cream',.014),(0,m,.028))];ext0(arch(w*.62,h*.84),.012,dk_(m),face(f,pl,u,z+.03,.042),f,bev=0);ball0(*face(f,pl,u+w*.30,z+h*.42,.06),.026,'yellow')
def dk_(m):return {'green':'green2','red':'pink2','green2':'deep'}.get(m,m)
def scal(o,U,D,N,w,L,ms,sz=.20,t=.014):
    """반달 기와 종이를 아래에서 위로 겹친다. o: 처마 가운데, D: 아래 방향"""
    o,U,D,N=V(o),V(U).normalized(),V(D).normalized(),V(N).normalized();rows=max(2,round(L/(sz*.62)));st=L/rows;c=max(2,round(w/sz));a=w/c
    for r in range(rows):
        m=ms[r%len(ms)];v=[];f=[]
        for i in range(c+r%2):
            x=-w/2+(i+.5-(r%2)*.5)*a;K=9;P=[(a*.5,st*.9),(-a*.5,st*.9)]+[(-a*.49*math.cos(q/K*math.pi),-a*.42*math.sin(q/K*math.pi)) for q in range(K+1)]
            P=[(min(w/2,max(-w/2,x+p)),y) for p,y in P]
            if max(p for p,_ in P)-min(p for p,_ in P)<.02:continue
            b=len(v);lift=lambda y:.030-.030*max(0,y)/(st*.9)+random.uniform(0,.004);W=[o+U*p-D*(r*st+y)+N*(lift(y)+.0) for p,y in P];k=len(P);v+=W+[q-N*t for q in W];f+=[tuple(range(b,b+k)),tuple(range(b+2*k-1,b+k-1,-1))]+[(b+q,b+k+q,b+k+(q+1)%k,b+(q+1)%k) for q in range(k)]
        raw(v,f,m,20)
def gable(w,d,h,m='green',ov=.13,t=.075,z=0,ridge='x',n=5,ball_=True):
    with at(0,0,z,0 if ridge=='y' else 90):
        W,D_=(w,d) if ridge=='y' else(d,w);a=W/2+ov;b=D_/2+ov;zz=lambda x:h*(1-x/(W/2));L=math.hypot(a,h-zz(a));ms={'green':('pinkp','pink2'),'green2':('teal','green'),'red':('red','orange'),'yellow':('yellow','yellow2'),'orange':('orange','yellow'),'moss':('mint','sea')}.get(m,(m,m))
        ext0([(-W/2,0),(W/2,0),(0,h)],D_*.97,'cream',(0,D_*.485,0),'l',bev=.002)
        for s in(-1,1):
            N=V((s*h,0,W/2)).normalized();D=V((s*W/2,0,-h)).normalized();o=V((s*a,0,zz(a)));c=o-D*L/2
            q=[o+V((0,-b,0)),o+V((0,b,0)),V((0,b,h)),V((0,-b,h))];raw(q if s>0 else q[::-1],[(0,1,2,3)],'rip',so=.02);scal(o+N*.008,(0,1,0),D,N,2*b,L,ms,.19)
        for s in(-1,1):N=V((s*h,0,W/2)).normalized();D=V((s*W/2,0,-h)).normalized();q=[V((0,-b-.02,h+.035)),V((0,b+.02,h+.035)),V((0,b+.02,h+.035))+D*.12,V((0,-b-.02,h+.035))+D*.12];raw(q if s<0 else q[::-1],[(0,1,2,3)],ms[0],so=.016)
def cone(R_,h,m='green',z=0,n=4,tip='yellow',ph=45,rows=1,p=(0,0)):
    with at(*p,0):
        if rows==1:sheet(circ(R_*1.02,36),z-.01,.03,'maple2',.014);pleat([(R_*.98,z+.02),(R_*.97,z+.05),(.03,z+h)],{'green':'pinkp','green2':'teal'}.get(m,m),(0,0,0),max(12,int(R_*26)),.085)
        else:
            k=rows+1
            for i in range(k):t=i/k;r=R_*(1-t*.74);z0=z+h*t*.84;hh=h*.44*(1-t*.3);pleat([(r,z0),(r*.97,z0+.02),(.012,z0+hh)],(m,{'green':'sea','moss':'mint','yellow':'yellow2'}.get(m,m))[i%2],(0,0,0),9,.24);
        if tip:ball0(0,0,z+h*(1 if rows==1 else .98)+.03,max(.045,R_*.07),tip)
def pine(x,y,z,h=1.2,m='green',m2='green2',n=8,rows=3,trunk='beech'):
    with at(x,y,z,random.uniform(0,40)):rod0((0,0,0),(0,0,h*.3),h*.045,'beech');cone(h*.32,h*.84,m,h*.14,n,None,0,3)
def blade(x,y,z,h,az,lean,m,w=.34,curl=.12):
    """가운데를 접은 잎"""
    with at(x,y,z,az,0,lean):grid(lambda u,v:V((curl*h*v*v+abs(2*u-1)*h*w*.30*math.sin(math.pi*v**.8)**.9,(2*u-1)*h*w*.5*math.sin(math.pi*min(1,v**.8))**.85+.0,h*v)),4,9,m,so=.012,ang=18)
def leafb(x,y,z,h,az=0,m='green',lean=22,w=.42):blade(x,y,z,h,az,lean,m,w)
def quill(x,y,z,r,m='cream',N=(1,-1,1.1)):
    """돌돌 말아 만든 꽃"""
    F=frm((x,y,z),N);grid(lambda u,v:F@V((r*(1-.82*u)*math.cos(u*3.1*2*math.pi),r*(1-.82*u)*math.sin(u*3.1*2*math.pi),(v-.5)*r*1.1)),54,1,m,so=r*.10,ang=50);o=ball0(0,0,0,r*.20,'yellow',(1,1,1),10);o.location=F@V((0,0,r*.3))
def tree(x,y,z,h=1.2,m='green',fruit=None,trunk='beech'):
    with at(x,y,z):
        rod((0,0,0),(0,0,h*.55),h*.045,'beech');c=V((0,0,h*.72));r=h*.28;ball0(*c,r*.86,m,(1,1,.95));random.seed(int(h*100));n=70;cols=(m,{'green':'sea','moss':'mint','yellow':'yellow2'}.get(m,m),{'green':'green2'}.get(m,m));A={}
        for i in range(n):
            t=math.acos(1-1.75*(i+.5)/n);a=i*2.39996;d=V((math.sin(t)*math.cos(a),math.sin(t)*math.sin(a),math.cos(t)));dn=(V((0,0,-1))+d*.9);dn=(dn-d*dn.dot(d)*.55).normalized();A.setdefault(cols[i%3],[]).append(frm(c+d*r*.90,d,dn,(r*.34,r*.20,r*.05)))
        [many(v,k,sph(8,5)) for k,v in A.items()]
        if fruit:[quill(c.x+a*h,c.y+b*h,c.z+e*h,h*.055,fruit) for a,b,e in((.13,-.24,.04),(.26,-.06,-.03),(-.10,-.22,-.10),(.10,-.16,.18),(.22,-.20,-.10))]
def tulip(x,y,z,h=.42,m='yellow',lean=0):
    with at(x,y,z,0,lean):rod0((0,0,0),(0,0,h*.78),.012,'green2');quill(0,0,h*.84,h*.18,m if m!='green' else 'cream')
def bush(x,y,z,s=.5,fl=3,n=11):
    """잎과 말린 꽃 무더기"""
    for i in range(n):a=i*137;r=.10*s*(i%3);blade(x+r*math.cos(R(a)),y+r*math.sin(R(a)),z,s*(.95-.05*(i%4)),a,18+14*(i%3),('green','green2','teal','sea')[i%4],.36)
    [quill(x+a*s,y+b*s,z+c*s,s*.13,'cream') for a,b,c in((.10,-.34,.42),(.36,-.10,.50),(-.16,-.20,.62),(.16,-.06,.72))[:fl]]
def planter(x,y,z,s=.5,n=2,m='green2',fl='yellow'):box(x,y,z,s,s,s*.36,'maple2' if m=='green2' else m);bush(x,y,z+s*.34,s*.92,n+1,9)
def base(m='maple2',s=.82,h=.07):m={'green':'mint','moss':'mint','blue':'sky','yellow':'maple'}.get(m,m);sheet(rrect(2*s-.03,2*s-.03,.08,3),0,h*.5,'sea' if m!='mint' else 'lilac',.018);sheet(rrect(2*s-.09,2*s-.09,.08,3),h*.5,h*.5,m,.016);return h
def button(x,y,z,r,m='green',p='cream',N=None):
    """단추: 도톰한 테, 네 구멍 대신 실 십자"""
    with at(x,y,z):sheet(circ(r*1.28,40),0,.035,'moss' if m=='green' else 'maple2',.008);lathe0([(r,.03),(r*1.02,.05),(r*1.0,.095),(r*.86,.10),(r*.80,.075),(.002,.075)],m,(0,0,0),48);[box0(0,0,.072,a,b,.03,p,.006,(0,0,8)) for a,b in((r*.70,r*.20),(r*.20,r*.70))]
def crate(x,y,z,w,d,h,m='yellow',inside='walnut'):
    with at(x,y,z):
        for a,b,p,q in((0,-d/2,w+.03,.035),(0,d/2,w+.03,.035),(-w/2,0,.035,d),(w/2,0,.035,d)):box0(a,b,0,p,q,h,m,.003);box0(a,b,h-.012,p+.012,q+.014,.014,'rip',.002)
        box0(0,0,.01,w,d,h*.55,inside,0)
def house(w,d,h,wall='maple',z=0):
    wall={'cream':'mint','maple':'mint'}.get(wall,wall);box0(0,0,z,w,d,h,wall,.004)
    for f,pl,L in(('l',d/2,w),('r',w/2,d)):wall_(f,pl,L,z+h*.34,z+.01,{'mint':'sea','green':'green2','red':'pink2','orange':'pinkp'}.get(wall,'maple2'),.03,.0);ext0([(a,b) for a,b in rect(L,.05)],.02,'cream',face(f,pl,0,z+h-.05),f,bev=.002)
def pegs(s=.80,z=0,r=.042,P=None):pass
def chimney(x,y,z,h,r=.09):box(x,y,z,r*2,r*2,h,'maple2');sheet(rrect(r*2.8,r*2.8,.02,1),z+h,.03,'cream',.008,(x,y));box0(x,y,z+h+.03,r*1.1,r*1.1,.004,'dark',0)
def slabp(z1=0,t=.34,side=('mint','sea','lilac'),W=1.965):
    core=W-.11;box0(0,0,z1-t,core,core,t-.03,side[-1],0);sheet(rrect(W-.02,W-.02,.03,2),z1-.055,.055,'maple',.014)
    for f in 'lr':
        zb=z1-.045
        for i,(m,e) in enumerate(zip(side[::-1],(t-.01,t*.68,t*.38))):wall_(f,core/2,core,zb,z1-e,m,.030,.016*i)
def slab(z1=0,t=.34,m='maple',s=.985,r=.05,bev=.035):slabp(z1,t)
def narch(f,pl,u,z0,w,h,n=4,ms=('mint','sea','teal','green2'),fw=.075):
    """안으로 들어갈수록 짙어지는 겹아치"""
    ext0(arch(w-2*fw*(n-.0)*.9+.06,h-fw*n*.9+.02,14),.006,'deep',face(f,pl,u,z0,.0),f,bev=0)
    for i in range(n):
        e=fw*(n-1-i);d=.014*(i+1);O=arch(w-2*(n-1-i-.0)*fw*0,h,18);ow,oh=w-2*i*0,h;a,b=w-2*(n-i)*fw,h-(n-i)*fw
        ext0(arch(w,h,18),.018,ms[n-1-i],face(f,pl,u,z0,.016*i),f,[[(x,y if y>0 else .0005) for x,y in arch(a,b,18)]],bev=0) if 0 else ext0([(-w/2,0)]+arch(w,h,18)[2:][::-1]+[(w/2,0),(a/2,0)]+arch(a,b,18)[2:]+[(-a/2,0)],.018,ms[n-1-i],face(f,pl,u,z0,.016*i),f,bev=.001)
def awning(w,d,z,h=.16,ms=('green','cream'),y=0,n=7):
    a=math.atan2(h,d);N=V((0,-h,d)).normalized();D=V((0,-d,-h)).normalized();box0(0,y,z,w,d,.02,'rip',0,(math.degrees(a),0,0));scal(V((0,y-d/2,z-h/2+.02)),(1,0,0),D,N,w,math.hypot(d,h),({'green':'teal','yellow':'yellow'}.get(ms[0],ms[0]),ms[1]),.20)
def star5(p,r,m,N=(1,-1,.15)):
    """가운데가 솟게 접은 별"""
    F=frm(p,N,(0,0,1));v=[F@V((0,0,r*.28)),F@V((0,0,-r*.28))]+[F@V(((r if i%2==0 else r*.45)*math.cos(i*math.pi/5),(r if i%2==0 else r*.45)*math.sin(i*math.pi/5),0)) for i in range(10)];raw(v,[(0,2+i,2+(i+1)%10) for i in range(10)]+[(1,2+(i+1)%10,2+i) for i in range(10)],m,5)
def lant(x,y,z,s=1):
    with at(x,y,z,0,0,0,s):box0(0,0,0,.20,.20,.03,'yellow2',.004);box0(0,0,.03,.145,.145,.19,'lit',0);[box0(a*.078,b*.078,.02,.026,.026,.21,'yellow2',.003) for a in(-1,1) for b in(-1,1)];[box0(0,-.082,.03,.012,.008,.19,'yellow2',0),box0(.082,0,.03,.008,.012,.19,'yellow2',0)];pleat([(.15,.22),(.03,.33)],'yellow',(0,0,0),4,.0);tube0([(.03*a,0,.36+.03*b) for a,b in circ(1,10)],.008,'yellow2',True)
def PIECES():
    def top(f):PIECE[f.__name__]=f
    hexa=lambda x,y,r=.17,m='cream':(sheet(circ(r,7,.2),.0,.03,m,.004,(x,y)))
    tuft=lambda x,y,s=.30:[blade(x+.03*math.cos(R(a)),y+.03*math.sin(R(a)),0,s*(1-.1*(a%3)),a,16+16*(a%2),('green','teal','green2')[a%3],.34) for a in(10,75,140,201,262,325,40)]
    @top
    def top0():slabp();[box0(a[0],a[1],-.002,a[2],a[3],.004,'maple2',0) for a in((0,0,.012,1.90),)]
    @top
    def top1():slabp();hexa(-.38,-.36);hexa(.32,.02,.19);hexa(-.20,.48,.16)
    @top
    def top2():slabp();bush(.42,.42,0,.50,4,12)
    @top
    def top3():slabp(0,.34,('mint','sea','lilac'));button(0,0,0,.44)
    @top
    def top4():slabp();[sheet(rrect(.34,.34,.01,1),.0,.014,('teal','sea')[i%2],.006,(-.54+i*.36,-.54+k*.36)) for i in range(4) for k in range(4) if (i+k)%2]
    @top
    def top5():
        box0(0,0,-.34,1.86,1.86,.25,'lilac',0);[wall_(f,.93,1.90,-.09,-z,m,.03,.016*i) for f in 'lr' for i,(m,z) in enumerate((('lilac',.33),('sea',.24),('mint',.16)))]
        for i in range(8):sheet(rrect(1.95,.232,.01,1),-.09+.012*(i%2),.075,('maple','maple2')[i%2],.010,(0,-.863+i*.2465))
    @top
    def top6():slabp();P=[(-.99,-.20)]+[(-.99+i*.099,-.20+.05*math.sin(i*.8)) for i in range(1,21)]+[(.99-i*.099,.22+.05*math.sin(i*.9)) for i in range(0,21)];ext0(P,.02,'mint',(0,0,0),'t',bev=.002);[hexa(-.72+i*.36,.01+.06*(-1)**i,.13) for i in range(5)]
    @top
    def top7():
        slabp();ext0(rrect(1.10,.92,.02,1),.016,'rip',(0,0,0),'t',bev=0);ext0(rrect(1.06,.88,.02,1),.022,'cream',(0,0,0),'t',bev=0);[box0(0,-.30+i*.12,.022,.86,.020,.006,'sky',0) for i in range(6)];box0(.62,.10,.0,.07,.72,.06,'green',.006,(0,0,-16));lathe0([(.11,0),(.13,.02),(.13,.06),(.11,.07),(.06,.07),(.06,.02)],'green2',(-.70,.58,0),30)
    def neck(z1,z0,w1,w0,ms=('sea','teal','mint')):
        n=max(3,round((z1-z0)/.075))
        for i in range(n):t=i/(n-1);w=w0+(w1-w0)*t**2.0;sheet(rrect(w,w,.05,2),z0+(z1-z0)*i/n,(z1-z0)/n*.97,ms[i%len(ms)],.016,rip=i%2==0)
    def block(w,z1,z0,ms=('mint','sea','lilac')):
        box0(0,0,z0,w-.04,w-.04,z1-z0,ms[0],0)
        for f in 'lr':
            for i,(m,q) in enumerate(((ms[2],1),(ms[1],.62),(ms[0],.30))):wall_(f,w/2-.02,w-.01,z1,z1-(z1-z0-.02)*q,m,.035,.014*i)
    @top
    def body0():
        block(1.84,-.33,-1.10,('mint','mint','sea'));[narch(f,.92,u,-1.08,.78,.66,4) for f in 'lr' for u in(-.44,.44)];neck(-1.08,-1.57,1.50,.74)
    @top
    def body1():
        # 단추를 단 벽, 아래에 매단 별
        block(1.84,-.33,-.90);[(lambda p:(rod0(p,p+nrm[f]*.035,.105,'cream',rd=.012,n=26),rod0(p+nrm[f]*.03,p+nrm[f]*.045,.060,'maple2',rd=.004,n=22),[ball0(*(p+nrm[f]*.045+(V((a*.022,0,b*.022)) if f=='l' else V((0,a*.022,b*.022)))),.010,'walnut') for a in(-1,1) for b in(-1,1)]))(V(face(f,.95,u,-.60-.06*abs(u)))) for f in 'lr' for u in(-.52,0,.52)];neck(-.88,-1.57,1.50,.74,('lilac','sky','sea'))
        [(tube0([face(f,.80,u,-.88),face(f,.80,u,-.90-l)],.008,'string'),star5(face(f,.80,u,-1.02-l),.14,m)) for f,u,l,m in(('l',-.55,.10,'yellow'),('l',-.10,.30,'cream'),('r',.15,.14,'pinkp'),('r',.60,.26,'yellow'))]
    @top
    def body2():
        # 등고선처럼 줄어드는 겹종이
        L=('maple','mint','sea','teal','sea','lilac','sky','lilac','mint','sea','teal','sea','mint','sea');n=14
        for i in range(n):t=i/(n-1);w=1.78-(1.78-.74)*t**.72;P=rrect(w,w,.10+.12*(1-t),4);sheet([(x*(1+.03*math.sin(i*1.7+y*3)),y*(1+.03*math.cos(i*1.3+x*3))) for x,y in P],-.33-(i+1)*.0886,.085,L[i],.022,rip=True)
    @top
    def body3():
        block(1.78,-.33,-1.44,('mint','sea','lilac'));[win(u,-1.20,.34,.56,.93,f) for f in 'lr' for u in(-.40,.40)];sheet(rrect(1.92,1.92,.04,2),-1.46,.05,'cream',.016);neck(-1.45,-1.57,1.0,.74)
    def col_(z,h,k=0):
        w=.74;box0(0,0,z-h,w-.04,w-.04,h,'mint',0);ms=(('mint','sea','teal'),('sky','lilac','sea'),('sea','mint','lilac'))[k]
        for f in 'lr':
            n=max(2,round(h/.5))
            for i in range(n):wall_(f,w/2-.02,w-.01,z-i*h/n,z-(i+1)*h/n+.0,ms[i%3],.045,.020-.006*(i%2))
            if k!=2:narch(f,w/2+.012,0,z-h*.96,.50,h*.86,3,('sea','teal','green2'),.055)
            else:[ (lambda p:(rod0(p,p+nrm[f]*.03,.085,'cream',rd=.01,n=24),rod0(p+nrm[f]*.026,p+nrm[f]*.038,.05,'maple2',rd=.003,n=20)))(V(face(f,w/2+.02,0,z-h*q))) for q in(.2,.5,.8)]
        [box0(x,y,z-h,.030,.030,h,'rip',.006) for x,y in((-w/2+.01,-w/2+.0),(w/2,-w/2),(w/2,w/2-.01))]
    @top
    def leg():col_(0,2.0,0)
    @top
    def leg1():col_(0,2.0,1)
    @top
    def leg2():col_(0,2.0,2)
    @top
    def under0():sheet(rrect(.90,.90,.04,2),-1.60,.05,'cream',.016);col_(-1.60,2.10,0)
    @top
    def under1():
        L=('sea','mint','lilac','sky','teal','sea','mint','lilac','teal','sea','mint');n=17
        for i in range(n):t=i/(n-1);r=.42*(1-t)**.8+.02;sheet([(x*(1+.06*math.sin(i*1.9+a*9)),y*(1+.06*math.cos(i*1.4+a*9))) for a,(x,y) in enumerate(circ(r,18))],-1.56-(i+1)*.085,.080,L[i%11],.018,(.05*math.sin(i*.5),0),rip=i%2==0 and r>.1)
    @top
    def under2():neck(-1.55,-1.80,.50,.74,('lilac','sky'));sheet(rrect(.86,.86,.05,2),-1.84,.05,'cream',.016);[(tube0([(x,y,-1.84),(x,y,-1.84-l)],.010,'string'),star5((x,y,-1.84-l-.16*s),.17*s,m)) for x,y,l,m,s in((0,-.05,1.0,'yellow',1.2),(-.28,-.28,.42,'cream',1),(.28,-.24,.62,'pinkp',1),(.24,.26,.30,'yellow',.9))]
    def stair_(dx,dy,k):
        N=8;L=1.6;s=.2465;W=1.34
        with at(0,0,0,{(1,0):0,(0,1):90,(-1,0):180,(0,-1):270}[(dx,dy)]):
            Z=[(-.985,0)]
            for i in range(N):Z+=[(-.985+i*s,(i+1)*.2),(-.985+(i+1)*s,(i+1)*.2)]
            t=.030;S_=Z+[(.985,L-t)]+[q for i in range(N-1,-1,-1) for q in((-.985+i*s+t,(i+1)*.2-t),(-.985+i*s+t,i*.2-t))];ext0(S_[:-1]+[(-.985+t,-.02)],W,'maple',(0,W/2,0),'l',bev=.002)
            ext0([(-.975,-.33)]+[(a+.03,b-.035) for a,b in Z[1:]]+[(.975,1.16),(.84,1.12),(-.72,-.33)],W-.03,'sea',(0,W/2-.015,0),'l',bev=0)
            if k==2:[sheet(rrect(.20,W-.30,.01,1),(i+1)*.2,.010,('sea','teal')[i%2],.005,(-.862+i*s+.01,0)) for i in range(N)]
            for e,g in((-W/2-.0,-1),(W/2+.045,1)):
                for q,(m,dz) in enumerate((('lilac',-.33),('sea',-.20),('mint',-.08))):
                    up=[(-.985+i*.0985,max(-.02,(i*.0985)/1.97*1.6+.02)) for i in range(21)];lo=[(x,z+dz+.025*NZ.noise(V((x*6+q*7,e,0)))) for x,z in up];ext0([(x,z-.02) for x,z in up]+lo[::-1],.014,m,(0,e-.014*q,0),'l',bev=0)
                T=[(-.985+i*.0985,(i*.0985)/1.97*1.6+.10+(.14 if k==1 else .03)+.02*NZ.noise(V((i*.7,e*9,0)))) for i in range(21)];ext0(T+[(x,z-.16-(.12 if k==1 else 0)) for x,z in T[::-1]],.045,'cream',(0,e,0),'l',bev=.004)
            if k==1:lant(-.80,-W/2,.42,.9);lant(.86,-W/2,1.76,.9)
    def bridge_(ax,k):
        with at(0,0,0,0 if ax=='x' else 90):
            sheet(rrect(1.96,1.34,.02,1),-.055,.055,'maple',.008);[box0(-.74+i*.2465,0,-.002,.010,1.20,.005,'maple2',0) for i in range(7)]
            if k in(0,3):
                for q,(r,m) in enumerate(((.0,'mint'),(.09,'sea'),(.18,'teal'))):
                    a=.80-r;o=[(-.985,-.05),(-.985,-1.02),(-a,-1.02)]+[(-a*math.cos(i/20*math.pi),-1.02+(.78-r)*math.sin(i/20*math.pi)) for i in range(1,20)]+[(a,-1.02),(.985,-1.02),(.985,-.05)]
                    for e in((-.60+q*.05,)):ext0(o,.05,m,(0,e,0),'l',bev=.002)
                    if q==2:ext0(o,.9,m,(0,.55,0),'l',bev=.002)
            else:
                for f,dz,m in(('l',-.30,'lilac'),('l',-.20,'sea'),('l',-.12,'mint')):wall_('l',.62,1.94,-.05,dz,m,.03,.014*('lilac','sea','mint').index(m))
                box0(0,0,-.24,1.94,1.20,.19,'sea',0)
            for e in(-.645,.66):
                if k==2:[box0(u,e,-.02,.10,.03,.36,'cream',.003) for u in(-.88+i*.22 for i in range(9))];box0(0,e-.02,.20,1.94,.02,.06,'maple2',.003)
                else:T=[(-.975+i*.0975,.16+.04*math.sin(i*.9+(e>0))) for i in range(21)];ext0([(-.975,-.05),(.975,-.05)]+T[::-1],.045,'cream',(0,e+.02,0),'l',bev=.004)
            if k==1:
                for e in(-.66,.66):tube0([(-.9+i*.09,e,.62-.10*abs(math.sin(i/20*3*math.pi))) for i in range(21)],.008,'string');[rod0((u,e,.0),(u,e,.64),.020,'beech') for u in(-.9,-.3,.3,.9)];[ext0([(-.07,0),(.07,0),(0,-.15)],.010,('red','yellow','teal','blue')[i%4],(-.75+i*.15,e,.57-.06*abs(math.sin((i+1)/12*3*math.pi))),'l',bev=0) for i in range(11)]
    for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
        for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
    for a_ in 'xz':
        for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
    def tower_(t,k):
        ms=(('mint','sea','lilac'),('maple','pinkp','pink2'),('sky','lilac','teal'))[k]
        if t=='sq':
            block(1.38,1.36,0,ms);q=.72;sheet(rrect(1.50,1.50,.03,1),1.345,.05,'cream',.014)
            if k==0:door(0,.04,.38,.74,q);win(0,.42,.32,.48,q,'r')
            elif k==1:[win(u,.40,.24,.46,q,f) for f in 'lr' for u in(-.29,.29)]
            else:[narch(f,q-.02,0,.02,.80,1.02,4) for f in 'lr']
        else:
            n=14
            for i in range(n):r=.70+(.03 if i in(0,n-1) else 0)-.02*math.sin(i*1.3);sheet(circ(r,40) if t=='cy' else circ(r*1.05,8,R(22.5)),i*1.36/n,1.36/n*.97,(ms[0],ms[1],ms[0],ms[2])[i%4] if t=='oc' else ms[(i//5)%3],.010,rip=i%2==0)
            sheet(circ(.76,40) if t=='cy' else circ(.82,8,R(22.5)),1.35,.05,'cream',.014);q=.735 if t=='cy' else .745
            for f in 'lr':door(0,.05,.36,.72,q) if k==0 and f=='l' else win(0,.42,.30,.48,q,f)
    for t_ in('sq','cy','oc'):
        for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
    def phouse(w,d,h,rh,m='green',z=.07,ridge='x',wall='mint',s=1):
        with at(0,0,z,0,0,0,s):house(w,d,h,wall);gable(w,d,rh,m,.13,.07,h-.01,ridge)
    @top
    def i_house():base();phouse(1.12,.92,.76,.44);[win(u,.24,.24,.40,.47) for u in(-.30,.30)];door(0,.08,.22,.50,.47) if 0 else None;win(0,.24,.30,.42,.57,'r');lant(.66,-.54,.36,.95);rod0((.66,-.54,.06),(.66,-.54,.38),.018,'beech');tuft(-.66,-.60,.26);tuft(.30,-.68,.20)
    @top
    def i_o_shelter():base('green',.80);phouse(1.10,.96,.82,.52,'green2');door(-.24,.07,.32,.60,.49);win(.28,.28,.24,.36,.49);win(0,.28,.30,.42,.56,'r');bush(.60,-.62,.06,.26,2,7)
    @top
    def i_mhouse():
        base();pleat([(.50,.06),(.52,.30),(.48,.70)],'cream',(0,0,0),22,.05);door(0,.08,.28,.46,.50)
        with at(0,0,0,70):win(0,.28,.18,.26,.48)
        sheet(circ(.66,40),.66,.03,'maple2',.014);pleat([(.82,.68),(.83,.74),(.74,.96),(.50,1.16),(.22,1.26),(.01,1.28)],'red',(0,0,0),24,.07);[sheet(circ(r,18),0,.02,'cream',.006,pos=None) and None for r in()];[(lambda o:(setattr(o,'location',p),setattr(o,'rotation_euler',V(n).to_track_quat('Z','Y').to_euler())))(lathe0([(r,0),(r,.02),(.001,.02)],'cream',(0,0,0),22)) for p,n,r in(((-.02,-.76,.93),(0,-1,.9),.13),((.46,-.48,1.0),(.7,-.7,1.3),.10),((.70,-.02,.94),(1,0,.9),.11),((-.5,-.46,1.0),(-.7,-.7,1.3),.09),((.05,-.28,1.23),(0,-.3,1),.10))]
    @top
    def i_stage():
        # 펼치면 일어서는 그림책 극장
        for s in(-1,1):[sheet(rrect(.80,1.40,.02,1),.02+i*.022,.020,'cream' if i else 'red',.004,(s*(.41-.006*i),0)) for i in range(5)]
        for y,m,h,ph in((.50,'sky',1.24,0),(.30,'mint',.86,1),(.10,'sea',.62,2.2),(-.10,'teal',.40,3.3)):ext0([(-.70,0),(.70,0)]+[(.70-i*.07,h-.16*abs(math.sin(i*.45+ph))) for i in range(21)],.022,m,(0,y,.12),'l',bev=.002)
        ext0([(-.76,0),(-.56,0),(-.56,.86)]+[(-.56+i*.056,.86+.16*math.sin(i/20*math.pi)) for i in range(1,20)]+[(.56,.86),(.56,0),(.76,0),(.76,1.16)]+[(.76-i*.076,1.16+.14*math.sin(i/20*math.pi)) for i in range(1,20)]+[(-.76,1.16)],.03,'red',(0,-.28,.12),'l',bev=.002);ext0(circ(.13,28),.02,'yellow',(.20,.46,1.05),'l',bev=.002);star5((-.24,.20,1.16),.10,'yellow');pine(-.34,-.02,.12,.5);pine(.36,.18,.12,.62,'moss');ext0([(-.12,0),(.12,0),(.16,.10),(0,.10),(0,.26),(-.10,.12),(-.16,.10)],.016,'yellow',(.05,-.14,.14),'l',bev=0)
    @top
    def i_books():PIECE['i_stage']()
    @top
    def i_statue():
        # 종이학
        sheet(rrect(1.0,1.0,.04,2),0,.09,'maple2',.012);sheet(rrect(.72,.72,.04,2),.09,.20,'sea',.012);sheet(rrect(.82,.82,.04,2),.29,.05,'cream',.012)
        with at(0,0,.52,45,0,0,1.25):
            b=[(0,0,-.10),(-.24,0,.10),(.24,0,.10),(0,-.10,.14),(0,.10,.14)];raw([(-.10,0,-.14),(.10,0,-.14),(0,-.14,.10),(0,.14,.10),(-.30,0,.08),(.30,0,.08)],[(0,1,2),(1,0,3),(0,2,4),(3,0,4),(1,5,2),(1,3,5),(2,5,3,4)],'white',5)
            for s in(-1,1):raw([(-.18,s*.06,.08),(.18,s*.06,.08),(.03,s*.66,.46),(0,s*.10,.16)],[(0,1,2) if s<0 else(1,0,2),(0,2,3) if s<0 else(2,0,3)],('white','cream')[s>0],5,so=.014)
            raw([(.20,-.05,.06),(.20,.05,.06),(.16,0,.14),(.52,0,.52)],[(0,1,3),(1,2,3),(2,0,3)],'white',5);raw([(.47,-.03,.48),(.47,.03,.48),(.52,0,.55),(.68,0,.38)],[(0,1,3),(1,2,3),(2,0,3)],'red',5);raw([(-.20,-.05,.06),(-.20,.05,.06),(-.16,0,.14),(-.56,0,.50)],[(1,0,3),(2,1,3),(0,2,3)],'cream',5)
    def wavew(r,z,n=3):
        """돌돌 말린 물결 종이"""
        for i in range(n):a=-80+i*48;x,y=r*.45*math.cos(R(a)),r*.45*math.sin(R(a));grid(lambda u,v:V((x+(.12-.10*u)*math.cos(u*2.2*2*math.pi+1),y+(v-.5)*.10,z+.10+(.12-.10*u)*math.sin(u*2.2*2*math.pi+1))),30,1,('blue','water','sky')[i%3],so=.010,ang=50)
    @top
    def i_well():
        for i in range(6):sheet([(.56*x,.56*y) for x,y in circ(1,30)],i*.075,.072,('maple2','mint','sea','mint','lilac','cream')[i],.014,rip=i%2==1)
        rod0((0,0,.44),(0,0,.456),.42,'water',rd=.002,n=36);tube0([(.44*x,.44*y,.46) for x,y in circ(1,36)],.03,'cream',True);wavew(.5,.43,2);[rod0((e,.0,.40),(e,.0,1.16),.040,'beech') for e in(-.48,.48)];rod((-.56,0,1.02),(.56,0,1.02),.05,'maple2');tube0([(0,0,1.0),(0,0,.80)],.008,'string');pleat([(.08,.60),(.11,.80)],'red',(0,0,0),10,.08);gable(.98,1.0,.40,'green',.13,.07,1.14)
    @top
    def i_fount():
        for i,(r,m) in enumerate(((.74,'maple2'),(.72,'mint'),(.70,'cream'))):sheet(circ(r,40),i*.075,.072,m,.014)
        rod0((0,0,.21),(0,0,.225),.58,'water',rd=.002,n=44);pleat([(.12,.2),(.09,.5),(.16,.72)],'cream',(0,0,0),10,.08);sheet(circ(.34,30),.70,.05,'sea',.010);rod0((0,0,.74),(0,0,.755),.27,'water',rd=.002,n=36)
        for i in range(8):
            a=i*math.pi/4;c,s=math.cos(a),math.sin(a);grid(lambda u,v:V((c*(.04+.44*u)-s*(v-.5)*.07,s*(.04+.44*u)+c*(v-.5)*.07,.76+.34*math.sin(u*math.pi*.9)*1.0-.48*u*u)),12,1,('blue','sky')[i%2],so=.010)
    @top
    def i_lamp():
        with at(-.68,.68):sheet(circ(.14,18),0,.04,'maple2',.006);rod0((0,0,.03),(0,0,1.02),.024,'beech')
        lant(-.68,.68,1.0,1.15)
    @top
    def i_gazebo():sheet(circ(.80,36),0,.06,'sea',.016);sheet(circ(.74,36),.06,.05,'maple',.014);[rod((.60*math.cos(a),.60*math.sin(a),.10),(.60*math.cos(a),.60*math.sin(a),1.0),.045,'cream') for a in(i*math.pi/3+.26 for i in range(6))];button(0,0,.11,.22);cone(.94,.62,'green',.98)
    @top
    def i_grove():base('moss',.76,.08);[button(x,y,.08,.11,m) for x,y,m in((-.45,.35,'green'),(.35,.48,'red'),(-.10,-.12,'yellow'),(.45,-.30,'green'),(-.50,-.45,'blue'))]
    @top
    def i_belfry():
        base('green',.64,.08);block_=house(.76,.76,.66,'mint',.08);door(0,.08,.28,.50,.39);win(0,.30,.22,.34,.39,'r');sheet(rrect(.92,.92,.03,1),.74,.06,'cream',.012);[box0(a*.32,b*.32,.80,.085,.085,.52,'maple2',.004) for a in(-1,1) for b in(-1,1)];pleat([(.20,.88),(.21,.91),(.14,1.06),(.09,1.20),(.01,1.22)],'yellow',(0,0,0),14,.07);ball0(0,0,.87,.045,'walnut');gable(.80,.80,.42,'green',.13,.07,1.31)
    def pin():
        # 바람개비
        for i in range(4):
            with at(0,0,0,0,0,-i*90):raw([(0,-.02,0),(0,-.02,.62),(.34,-.02,.62),(.16,-.13,.16)],[(0,1,2),(0,2,3)][:1]+[(1,2,3)],('red','yellow','teal','blue')[i],5,so=.012);raw([(0,-.02,0),(.34,-.02,.62),(.02,-.12,.10)],[(0,1,2)],'rip',5,so=.010)
        rod0((0,.03,0),(0,-.15,0),.045,'cream')
    spin('vane',10,90,'z',pin)
    def lampb():
        k=14;pleat([(max(.14,.64*math.sin(math.pi*(.06+i/k*.88))**.8),-.66*math.cos(math.pi*(.02+i/k*.96))) for i in range(k+1)],'red',(0,0,0),18,.10);[sheet(circ(.20,24),z,.06,'yellow',.006) for z in(-.72,.62)]
        [star5((.66*math.cos(a),.66*math.sin(a),0),.13,'yellow',(math.cos(a),math.sin(a),0)) for a in(i*2*math.pi/5 for i in range(5))]
    spin('balloon',10,72,'y',lampb)
