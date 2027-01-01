# 증기기관 마을: 못 박은 검은 쇠판, 놋쇠 테, 구리관. 지붕은 구리 반원통, 기둥은 엇갈린 쇠살과 관이다
PAL=dict(maple='#7d7672',maple2='#655f5e',beech='#9a6e42',walnut='#3a2a24',cream='#dcc79a',white='#efe2c2',green='#4d8078',green2='#35605c',moss='#6f9a86',yellow='#d8a24a',yellow2='#b98538',orange='#b86a48',red='#a8372e',blue='#5b7f94',dark='#2c2a2e',page='#efe0bc')
IRON=('maple','maple2','dark');BRASS=('yellow','yellow2')
LIGHT=dict(sun=3.5,col='#ffe6c4',amb=.90,ang=12,grad=('#6a4c3c','#b9a79c','#f6f2ee'))
def met(n,c,c2,wear,pat,ru=.38,mt=.6):
    q=Nd(n);a=q.noise(4,5,dist=.5);b=q.noise(26,4);r=q.mix(q.rng(a,.35,.68,0,1),c,c2);r=q.mix(q.rng(b,.58,.72,0,.5),r,pat);r=q.mix(q.math('MULTIPLY',q.edge(.018),.8),r,wear);r=q.hsv(r,q.rng(q.rnd,0,1,.94,1.05));r=q.mix(q.rng(q.ao(.10),.3,.95,.75,0),r,pat);q.set(Base_Color=r,Metallic=mt,Roughness=q.rng(a,.3,.7,ru,ru+.2),Normal=q.bump(b,.14,.010,q.bump(a,.14,.03)))
dk=lambda c,k:'#'+''.join('%02x'%min(255,int(int(c[i:i+2],16)*k)) for i in(1,3,5))
def wood(n,c,*a):
    if n in IRON:met(n,c,dk(c,.78),'#c9b79a',dk(c,.42),.42,.45)
    elif n in BRASS:met(n,c,dk(c,.74),'#fff0b8','#4a3014',.28,.62)
    elif n=='orange':met(n,c,'#98502f','#f0b48e','#3c1f16',.30,.62)
    elif n=='beech':
        q=Nd(n);s=q.noise(4,4,(12,12,1.4));r=q.mix(q.rng(s,.35,.65,0,.8),c,'#5a3a20');r=q.mix(q.math('MULTIPLY',q.edge(.015),.4),r,'#d6a870');r=q.mix(q.rng(q.ao(.1),.3,.95,.5,0),r,'#1e120a');q.set(Base_Color=r,Roughness=.65,Normal=q.bump(s,.25,.015))
    else:met(n,c,dk(c,.78),'#d8c49a',dk(c,.38),.44,.18)
def mats():
    met('iron','#77706e','#5d5757','#cbb48e','#2a2524',.40,.45);met('iron2','#5a5558','#454145','#b9a27e','#1e1b1e',.42,.45);met('copper','#bd6c4a','#96492f','#f6bd96','#3c1f16',.28,.62);met('brass','#dba84e','#a87a34','#fff0b8','#4a3014',.26,.62);met('steel','#a9a4a2','#8a8484','#f2ece2','#3a3436',.30,.6);plain('lit','#ffb64a',.5,emit=1.25);plain('bulb','#ffcb70',.5,emit=1.6);plain('water','#6fa4ac',.08);met('string','#8a8078','#6a625c','#e0d0b0','#2a2422',.4,.5);plain('steamw','#c4bfbd',.95);plain('ember','#ff7a2a',.5,emit=1.5);glowmask('ember')
    q=Nd('brick');a=q.noise(5,4);r=q.mix(q.rng(a,.3,.7,0,1),'#a85440','#7c3a2e');r=q.hsv(r,q.rng(q.rnd,0,1,.86,1.10));r=q.mix(q.rng(q.noise(30,3),.58,.68,0,.5),r,'#3c201c');r=q.mix(q.rng(q.ao(.05),.3,.95,.6,0),r,'#1c1010');q.set(Base_Color=r,Roughness=.85,Normal=q.bump(a,.3,.02))
def rivs(L,f,r=.018,m='brass'):
    a=nrm[f] if isinstance(f,str) else V(f);many([frm(V(p),a,None,(r,r,r*.7)) for p in L],m,sph(8,5))
def line(a,b,n):a,b=V(a),V(b);return[a.lerp(b,(i+.5)/n) for i in range(n)]
def box(x,y,z,w,d,h,m='maple',bev=.03,rot=None,ax=None):
    k=min(w,d,h);o=box0(x,y,z,w,d,h,m,min(.012,k*.25),rot,ax)
    if k>.10 and not rot and m not in('lit','water','walnut'):
        e=.012 if k<.25 else .017;tr='brass' if m not in BRASS else 'iron2'
        for zz in((z+h,z) if h>.16 else(z+h,)):tube0([(x+a,y+b,zz+(.004 if zz>z else e*.5)) for a,b in rrect(w,d,.02,1)],e,tr,True)
        if h>.16:
            tube0([(x+w/2,y-d/2,z),(x+w/2,y-d/2,z+h)],e,tr);n=max(2,int(w/.20));nd=max(2,int(d/.20));r=.013 if k<.25 else .018
            for zz in((z+.05,z+h-.05) if h>.25 else(z+h/2,)):rivs(line((x-w/2,y-d/2,zz),(x+w/2,y-d/2,zz),n),'l',r,tr);rivs(line((x+w/2,y-d/2,zz),(x+w/2,y+d/2,zz),nd),'r',r,tr)
    return o
def flange(p,ax,r,m='brass',t=.05,bolts=True):
    p,ax=V(p),V(ax).normalized();lathe0([(r*.9,-t/2),(r,-t/2+.008),(r,t/2-.008),(r*.9,t/2)],m,p,30,ax)
    if bolts and r>.11:F=frm(p+ax*t/2,ax);many([F@Matrix.Translation((r*.84*math.cos(a),r*.84*math.sin(a),0))@Matrix.Diagonal((r*.10,r*.10,r*.09,1)) for a in(i/8*2*math.pi for i in range(8))],'steel',sph(6,4))
def rod(a,b,r,m='maple',r2=None,rd=None,n=None):
    a,b=V(a),V(b);L=(b-a).length;o=rod0(a,b,r,m,r2,min(r*.2,.014),n)
    if r>.085 and L>.16 and m not in('lit','bulb','water'):
        d=(b-a)/L;q=r if r2 is None else r2;tr='brass' if m not in BRASS else 'iron2';flange(a+d*.03,d,r*1.14,tr,.045);flange(b-d*.03,d,q*1.14,tr,.045)
        if L>.9:flange((a+b)/2,d,(r+q)/2*1.10,tr,.05)
    return o
def ball(x,y,z,r,m='maple',s=(1,1,1),seg=28):
    o=ball0(x,y,z,r,m,s,seg)
    if r>.10 and s==(1,1,1) and m not in('lit','bulb','water'):
        t='brass' if m not in BRASS else 'iron2';tube0([(x+r*1.01*a,y+r*1.01*b,z) for a,b in circ(1,30)],r*.05,t,True);tube0([(x+r*1.01*a*.7071,y+r*1.01*a*.7071,z+r*1.01*b) for a,b in circ(1,30)],r*.045,t,True);rivs([(x+r*.99*math.cos(a)*.95,y+r*.99*math.sin(a)*.95,z+r*.3) for a in(i/12*2*math.pi for i in range(12))],(1,-1,.6),r*.05,t)
    return o
def disc(z1,z0,r,m,p=(0,0)):
    h=z1-z0;k=min(.012,h*.3);o=lathe0([(r-k,z0),(r,z0+k),(r,z1-k),(r-k,z1)],m,(*p,0),52);t='brass' if m not in BRASS else 'iron2'
    if r>.16:
        tube0([(p[0]+r*a,p[1]+r*b,z1-.002) for a,b in circ(1,48)],.014,t,True);n=max(8,int(r*22));many([Matrix.Translation((p[0]+r*.88*math.cos(a),p[1]+r*.88*math.sin(a),z1))@Matrix.Diagonal((.020,.020,.012,1)) for a in(i/n*2*math.pi for i in range(n))],t,sph(7,5))
        if h>.07:many([frm((p[0]+r*math.cos(a),p[1]+r*math.sin(a),(z0+z1)/2),(math.cos(a),math.sin(a),0),None,(.018,.018,.012)) for a in(i/n*2*math.pi for i in range(n))],t,sph(7,5))
    return o
def bead(z1,z0,r,m,p=(0,0),fat=.5):return lathe0([(r*.90,z0),(r,z0+(z1-z0)*.2),(r,z1-(z1-z0)*.2),(r*.90,z1)],'brass' if m in('maple','maple2','cream') else m,(*p,0),44)
def lathe(P,m='maple',p=(0,0,0),n=40,ax=None):return lathe0(P,m,p,n,ax)
def ext(P,t,m='maple',o=(0,0,0),f='l',holes=(),bev=.02,ax=0):
    n=ext0(P,t,m,o,f,holes,min(bev,.008),ax);w=max(a for a,b in P)-min(a for a,b in P)
    if w>.34 and m not in('lit','water') and t>.02:
        O=V(o)
        for Q in(P,*holes):tube0([O+(V((a,-t,b)) if f=='l' else V((t,a,b)) if f=='r' else V((a,b,t))) for a,b in Q],min(.016,w*.03),'brass' if m not in BRASS else 'iron2',True)
    return n
def win(u,z,w=.30,h=.42,pl=0,f='l',fr='cream',top=True,sill=True,lit='lit'):
    pl=abs(pl);A=arch(w,h) if top else rect(w,h);ext0(A,.02,'lit',face(f,pl,u,z,-.004),f,bev=0);Q=arch(w+.04,h+.02,12) if top else rect(w+.04,h+.02);tube0([face(f,pl,u+a,z+b,.018) for a,b in Q],.022,'brass',True);zt=h-w/2 if top else h
    for k in((-.25,0,.25) if w>.26 else(0,)):tube0([face(f,pl,u+k*w,z,.018),face(f,pl,u+k*w,z+zt+(math.sqrt(max(0,.25-k*k))*w if top else 0),.018)],.009,'iron2')
    for q in(.33,.66,1):tube0([face(f,pl,u-w/2,z+zt*q,.018),face(f,pl,u+w/2,z+zt*q,.018)],.009,'iron2')
    if sill:p=face(f,pl,u,z-.05,.03);(box0(p[0],p[1],p[2],w+.14,.08,.045,'iron2',.008) if f=='l' else box0(p[0],p[1],p[2],.08,w+.14,.045,'iron2',.008))
def door(u,z,w=.36,h=.66,pl=0,f='l',m='green',fr='cream'):
    pl=abs(pl);ext0(arch(w,h),.03,'iron2',face(f,pl,u,z),f,bev=.006);Q=arch(w+.05,h+.03,12);tube0([face(f,pl,u+a,z+b,.022) for a,b in Q[1:]+Q[:1]],.028,'brass');rivs([face(f,pl,u+s*w*.38,z+h*q,.032) for s in(-1,1) for q in(.10,.28,.46,.64)],f,.015);ext0(arch(w*.5,h*.28),.035,'lit',face(f,pl,u,z+h*.56),f,bev=0);p=V(face(f,pl,u+w*.24,z+h*.42,.05));F=frm(p,nrm[f]);tube0([F@V((.045*a,.045*b,0)) for a,b in circ(1,14)],.010,'red',True)
def finial(x,y,z,s=1,m='brass'):lathe0([(.045*s,0),(.05*s,.02*s),(.02*s,.05*s),(.045*s,.09*s),(.045*s,.12*s),(.018*s,.16*s),(.010*s,.26*s),(.001,.30*s)],m,(x,y,z),14)
def vault(w,d,h,m='orange',ov=.06,z=0,ridge='x',t=.05,ribs=None,crest=True,endm='brick'):
    """구리를 씌운 반원통 지붕"""
    with at(0,0,z,0 if ridge=='y' else 90):
        W,D=(w,d) if ridge=='y' else(d,w);a=W/2+ov;b=D/2+ov;pt=lambda q,o=0:(-(a+o)*math.cos(q),(h+o)*math.sin(q)**.92);n=26
        P=[pt(i/n*math.pi) for i in range(n+1)]+[pt(i/n*math.pi,-t) for i in range(n,-1,-1)];ext0(P,2*b,m,(0,b,0),'l',bev=.006)
        I=[pt(i/n*math.pi,-t*.5) for i in range(n+1)];ext0(I,2*b-.14,endm,(0,b-.07,0),'l',bev=0)
        for i in range((ribs or max(3,round(2*b/.30)))+1):y=-b+2*b*i/(ribs or max(3,round(2*b/.30)));tube0([(x,y,zz) for x,zz in(pt(k/n*math.pi,.008) for k in range(n+1))],.020,'brass');rivs([(x,y+.05*(1 if y<0 else -1),zz) for x,zz in(pt(q,.004) for q in(.5,1.1,1.7,2.3,2.8))],(-.2,-.2,1),.014)
        if crest:tube0([(0,-b,h+.07),(0,b,h+.07)],.012,'brass');[tube0([(0,y+.04*c,h+.035+.035*s) for c,s in circ(1,10)],.008,'brass',True) for y in(-b+.08+i*.10 for i in range(int(2*b/.10)))];[finial(0,s*b*.98,h,.85) for s in(-1,1)]
def gable(w,d,h,m='green',ov=.13,t=.075,z=0,ridge='x',n=5,ball_=True):vault(w,d,h*1.02,{'green':'orange','green2':'maple2','moss':'green'}.get(m,m),ov*.6,z,ridge,t*.7,endm='cream' if w<.8 else 'brick')
def cone(R_,h,m='green',z=0,n=4,tip='yellow',ph=45,rows=1,p=(0,0)):
    """놋쇠 살을 댄 둥근 지붕"""
    with at(*p,0):
        if rows==1:
            P=[(R_*.94,z-.01),(R_*1.0,z+.01),(R_*1.0,z+.05),(R_*.92,z+.07)]+[(R_*.92*math.cos(t/10*math.pi/2)**.9+.05*t/10,z+.07+(h*.74-.07)*math.sin(t/10*math.pi/2)) for t in range(1,11)];lathe0(P,{'green':'orange','green2':'maple2'}.get(m,m),(0,0,0),48);tube0([(R_*a,R_*b,z+.045) for a,b in circ(1,44)],.018,'brass',True)
            for i in range(10):a=i/10*2*math.pi;tube0([(r*1.015*math.cos(a),r*1.015*math.sin(a),zz+.006) for r,zz in P[3:]],.014,'brass')
            disc(z+h*.80,z+h*.70,R_*.16,'yellow');finial(0,0,z+h*.79,max(.6,min(1.2,R_*1.3)))
        else:
            # 톱니바퀴를 쌓은 나무
            rod0((0,0,z-.02),(0,0,z+h*.98),R_*.11,'brass');k=rows+2
            for i in range(k):t=i/k;r=R_*(1-t*.76);zz=z+h*t*.88;gear0(0,0,zz,r,.06,('orange','green','yellow')[i%3] if m!='moss' else ('yellow','orange')[i%2],max(8,int(r*36)),i*9)
            finial(0,0,z+h*.94,.9)
def gear0(x,y,z,r,t,m,n=12,ph=0):
    """눕힌 톱니바퀴"""
    P=[]
    for i in range(n):
        for a,q in((-.32,.86),(-.20,1),(.20,1),(.32,.86)):w=(i+a)/n*2*math.pi+R(ph);P.append((x+r*q*math.cos(w),y+r*q*math.sin(w)))
    H=[[(x+r*.50*math.cos(a+da)+c*r*.15,y+r*.50*math.sin(a+da)+s*r*.15) for c,s in circ(1,12)] for a in(k/5*2*math.pi for k in range(5)) for da in(R(ph),)] if r>.16 else [];ext0(P,t,m,(0,0,z),'t',H,bev=.008)
def pine(x,y,z,h=1.2,m='green',m2='green2',n=8,rows=3,trunk='beech'):
    with at(x,y,z):disc(h*.07,0,h*.13,'maple2');rod0((0,0,0),(0,0,h*.3),h*.045,'copper');cone(h*.30,h*.80,m,h*.16,n,None,0,3)
def elbow(P,r,m='copper',fl=True):
    Q=spl(P,8);tube0(Q,r,m)
    if fl:flange(Q[0],Q[1]-Q[0],r*1.22,'brass',.045);flange(Q[-1],Q[-1]-Q[-2],r*1.22,'brass',.045)
def tree(x,y,z,h=1.2,m='green',fruit=None,trunk='beech'):
    """구리관 나무에 전구가 열린다"""
    with at(x,y,z):
        disc(h*.07,0,h*.16,'maple2');rod0((0,0,0),(0,0,h*.72),h*.050,'copper');flange((0,0,h*.30),(0,0,1),h*.075,'brass',.04)
        for i,(a,zz,l,u) in enumerate(((-45,.34,.30,.26),(70,.40,.30,.30),(-150,.44,.30,.28),(10,.56,.24,.26),(160,.60,.22,.24),(-90,.64,.22,.26))):
            c,s=math.cos(R(a)),math.sin(R(a));elbow([(0,0,h*zz),(c*l*h*.7,s*l*h*.7,h*(zz+.02)),(c*l*h,s*l*h,h*(zz+.10)),(c*l*h,s*l*h,h*(zz+u*.7))],h*.026,'copper',False);p=(c*l*h,s*l*h,h*(zz+u*.7));bead(p[2]+.03,p[2]-.02,h*.042,'yellow',p[:2])
            if fruit or i%2==0:ball0(p[0],p[1],p[2]+h*.075,h*.072,'bulb')
            else:gearv(p[0],p[1],p[2]+h*.09,h*.10,{'green':'green','moss':'yellow'}.get(m,m))
        ball0(0,0,h*.80,h*.09,'bulb')
def gearv(x,y,z,r,m,n=10):
    M=frm((x,y,z),(1,-1,.4));P=[]
    for i in range(n):
        for a,q in((-.32,.82),(-.20,1),(.20,1),(.32,.82)):w=(i+a)/n*2*math.pi;P.append((r*q*math.cos(w),r*q*math.sin(w)))
    k=len(P);raw([M@V((a,b,-.018)) for a,b in P]+[M@V((a,b,.018)) for a,b in P],[tuple(range(k))[::-1],tuple(range(k,2*k))]+[(i,(i+1)%k,k+(i+1)%k,k+i) for i in range(k)],m,30);many([M@Matrix.Diagonal((r*.34,r*.34,.04,1))],'steel',sph(14,8))
def leafb(x,y,z,h,az=0,m='green',lean=22,w=.42):
    with at(x,y,z,az,0,lean):
        M=V((0,0,0));grid(lambda u,v:V((.10*h*math.sin(v*math.pi)-abs(2*u-1)*h*w*.12,(2*u-1)*h*w*.5*math.sin(math.pi*min(1,v**.8))**.85,h*v)),4,8,{'moss':'yellow'}.get(m,m),so=.014,ang=30);tube0([(.10*h*math.sin(t/8*math.pi)+.008,0,h*t/8) for t in range(9)],.008,'brass')
def tulip(x,y,z,h=.42,m='yellow',lean=0):
    """손잡이 바퀴 꽃"""
    with at(x,y,z,0,lean):rod0((0,0,0),(0,0,h*.78),.014,'copper');M=frm((0,0,h*.84),(1,-1,.9));tube0([M@V((h*.17*a,h*.17*b,0)) for a,b in circ(1,18)],.018,m,True);[tube0([M@V((0,0,0)),M@V((h*.16*a,h*.16*b,0))],.009,m) for a,b in circ(1,5)];ball0(*(M@V((0,0,0))),.028,'brass')
def planter(x,y,z,s=.5,n=2,m='green2',fl='yellow'):
    with at(x,y,z):box(0,0,0,s,s,s*.40,'maple2');box0(0,0,.02,s*.86,s*.86,s*.40,'walnut',.01);[tulip((i-(n-1)/2)*s*.42,(i-(n-1)/2)*s*.2,s*.38,s*.95,'red' if fl=='yellow' and i%2 else fl,j(6)) for i in range(n)];[leafb(.16*s*math.cos(R(q)),.16*s*math.sin(R(q)),s*.38,s*.6,q,lean=34) for q in(20,110,205,300)]
def plates(x,y,z,w,d,m='iron',n=None):
    """미끄럼 막이 돌기가 난 쇠판"""
    box0(x,y,z-.05,w,d,.05,m,.008);s=.125;a=int((w-.16)/s);b=int((d-.16)/s);many([Matrix.Translation((x+(i-(a-1)/2)*s,y+(k-(b-1)/2)*s,z))@Matrix.Rotation(R(45 if (i+k)%2 else -45),4,'Z')@Matrix.Diagonal((.036,.014,.008,1)) for i in range(a) for k in range(b)],'steel' if m=='iron' else m,sph(6,4));r=.016;many([Matrix.Translation((x+p[0],y+p[1],z))@Matrix.Diagonal((r,r,r*.7,1)) for e in(-1,1) for t in range(int(w/.16)) for p in((-w/2+.08+t*(w-.16)/max(1,int(w/.16)-1),e*(d/2-.035)),(e*(w/2-.035),-d/2+.08+t*(d-.16)/max(1,int(w/.16)-1)))],'brass',sph(6,4))
def base(m='maple2',s=.82,h=.07):box0(0,0,0,2*s,2*s,h-.008,'iron2',.01);plates(0,0,h,2*s-.03,2*s-.03,'iron');tube0([(a,b,h-.012) for a,b in rrect(2*s,2*s,.03,1)],.016,'brass',True);return h
def crate(x,y,z,w,d,h,m='yellow',inside='walnut'):
    with at(x,y,z):
        m='beech' if m in('yellow','maple','maple2','red') else m
        for a,b,p,q in((0,-d/2,w,.04),(0,d/2,w,.04),(-w/2,0,.04,d),(w/2,0,.04,d)):
            k=max(1,round(h/.12));[box0(a,b,i*h/k,p,q,h/k-.008,m,.006) for i in range(k)]
        [box0(a*w/2,b*d/2,0,.055,.055,h+.01,'brass',.008) for a in(-1,1) for b in(-1,1)];box0(0,0,.01,w,d,h*.55,inside,.005)
def pegs(s=.80,z=0,r=.042,P=None):pass
def brickf(f,pl,w,z0,z1,skip=None,bw=.17,bh=.075):
    """벽돌을 한 장씩 붙인 벽면"""
    n=int((z1-z0)/bh);Ms=[];B=(np.array([(a,b,c) for c in(-1,1) for a,b in((-1,-1),(1,-1),(1,1),(-1,1))]),np.array([(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7),(4,5,6,7),(3,2,1,0)]))
    for i in range(n):
        u=-w/2-(i%2)*bw/2
        while u<w/2-.02:
            a,b=max(-w/2,u),min(w/2,u+bw);u+=bw
            if b-a<.03 or(skip and skip((a+b)/2,z0+(i+.5)*bh)):continue
            p=V(face(f,pl,(a+b)/2,z0+(i+.5)*bh,.004+random.uniform(0,.006)));S_=((b-a)/2-.006,.016,bh/2-.006) if f=='l' else(.016,(b-a)/2-.006,bh/2-.006);Ms.append(Matrix.Translation(p)@Matrix.Diagonal((*S_,1)))
    many(Ms,'brick',B,20)
def house(w,d,h,wall='maple',z=0):
    """벽돌 벽, 쇠 모서리 기둥"""
    box0(0,0,z,w-.03,d-.03,h-.008,'walnut',0);brickf('l',d/2-.015,w-.06,z+.02,z+h);brickf('r',w/2-.015,d-.06,z+.02,z+h);[box0(a*(w/2-.03),b*(d/2-.03),z,.10,.10,h+.01,'iron2',.010) for a,b in((-1,-1),(1,-1),(1,1))]
    for zz in(z,z+h-.06):box0(0,0,zz,w+.04,d+.04,.06,'iron',.008);rivs(line((-w/2,-d/2-.02,zz+.03),(w/2,-d/2-.02,zz+.03),max(3,int(w/.13))),'l',.013);rivs(line((w/2+.02,-d/2,zz+.03),(w/2+.02,d/2,zz+.03),max(3,int(d/.13))),'r',.013)
def puff(x,y,z,s=1,n=5):[ball0(x+.05*s*math.sin(i*1.9)+.02*i,y+.03*i,z+i*.10*s,(.055+.022*i)*s,'steamw',(1,1,.86),14) for i in range(n)]
def chimney(x,y,z,h,r=.09):rod0((x,y,z),(x,y,z+h),r,'orange',r*.92);[flange((x,y,z+h*q),(0,0,1),r*1.2,'brass',.04,False) for q in(.18,.62)];lathe0([(r,0),(r*1.45,.03),(r*1.45,.07),(r*1.1,.07)],'brass',(x,y,z+h-.02),26);rod0((x,y,z+h),(x,y,z+h+.046),r*.95,'walnut',rd=.002)
def awning(w,d,z,h=.16,ms=('green','cream'),y=0,n=7):
    a=math.atan2(h,d);box0(0,y,z,w,d,.03,{'yellow':'orange'}.get(ms[0],ms[0]),.006,(math.degrees(a),0,0));[tube0([(x,y-d/2,z-h/2+.035),(x,y+d/2,z+h/2+.035)],.013,'brass') for x in(-w/2+w*i/6 for i in range(7))];tube0([(-w/2,y-d/2,z-h/2+.02),(w/2,y-d/2,z-h/2+.02)],.022,'brass')
def lamp_(x,y,z,s=1):
    with at(x,y,z,0,0,0,s):lathe0([(.03,0),(.07,.03),(.07,.05)],'brass',(0,0,0),18);rod0((0,0,.05),(0,0,.19),.062,'bulb',.085,rd=.01);[rod0((.072*math.cos(a),.072*math.sin(a),.04),(.10*math.cos(a),.10*math.sin(a),.20),.010,'brass') for a in(i*math.pi/3 for i in range(6))];lathe0([(.13,.19),(.13,.21),(.06,.28),(.03,.30),(.03,.33),(.001,.36)],'iron2',(0,0,0),18)
def rail(A,B,h=.44,n=2,pst=True):
    """놋쇠 손잡이와 둥근 쇠무늬 난간"""
    A,B=V(A),V(B);up=V((0,0,1))
    for i in range(n+1):p=A.lerp(B,i/n);(box0(p.x,p.y,p.z-.03,.075,.075,h+.07,'iron2',.010),ball0(p.x,p.y,p.z+h+.075,.046,'brass',seg=14)) if pst else None
    tube0([A+up*h,B+up*h],.026,'brass');[tube0([A+up*z,B+up*z],.014,'iron2') for z in(.07,h-.09)]
    L=(B-A).length;k=max(2,round(L/.21));T=(B-A)/L;c=(h-.02)/2;r=(h-.16)/2
    for i in range(k):p=A.lerp(B,(i+.5)/k)+up*c;tube0([p+T*(r*.72*a)+up*(r*b) for a,b in circ(1,14)],.011,'iron2',True);tube0([p+T*(r*.36*a)+up*(r*.40*b) for a,b in circ(1,10)],.009,'brass',True)
def gauge(p,r,f):
    p=V(p);a=nrm[f] if isinstance(f,str) else V(f).normalized();F=frm(p,a,(0,0,1));o=lathe0([(r,-.05),(r*1.06,-.03),(r*1.06,.02),(r*.92,.03),(r*.90,.012)],'brass',(0,0,0),30);o.matrix_local=F;o=lathe0([(r*.91,.014),(.002,.018)],'white',(0,0,0),28);o.matrix_local=F;many([F@Matrix.Rotation(t,4,'Z')@Matrix.Translation((r*.70,0,.021))@Matrix.Diagonal((r*.12,r*.045,.004,1)) for t in(i*.62 for i in range(10))],'walnut',sph(6,4));tube0([F@V((-.1*r,-.1*r,.026)),F@V((r*.45,r*.45,.026))],r*.05,'red')
def valve(p,r,f,m='red'):
    p=V(p);a=nrm[f] if isinstance(f,str) else V(f).normalized();F=frm(p,a);tube0([F@V((r*c,r*s,0)) for c,s in circ(1,22)],r*.16,m,True);[tube0([F@V((0,0,0)),F@V((r*c,r*s,0))],r*.10,m) for c,s in circ(1,5)];ball0(*p,r*.24,'brass');rod0(p-a*.10,p,r*.13,'brass')
def PIECES():
    def top(f):PIECE[f.__name__]=f
    def rim_(z=-.06,t=.28,m='iron2'):
        box0(0,0,z-t,1.95,1.95,t,m,.010);[tube0([(a,b,q) for a,b in rrect(1.955,1.955,.02,1)],.014,'brass',True) for q in(z-.012,z-t+.014)];[rivs(line(*((-.96,-.975,z-t/2+s),(.96,-.975,z-t/2+s)),9),'l',.020) or rivs(line((.975,-.96,z-t/2+s),(.975,.96,z-t/2+s),9),'r',.020) for s in(0,)];[(box0(u,-.975,z-t,.05,.03,t,'iron',.006),box0(.975,u,z-t,.03,.05,t,'iron',.006)) for u in(-.5,0,.5)]
    def slab_(k=1):
        rim_()
        if k==1:plates(0,0,0,1.965,1.965)
        else:[plates(a*.494,b*.494,0,.975,.975) for a in(-1,1) for b in(-1,1)]
        for a in((0,),):box0(0,0,-.055,1.97,1.97,.012,'brass',.004)
    globals()['slab']=lambda *a,**k:slab_(1)
    @top
    def top0():slab_()
    @top
    def top1():slab_(4)
    @top
    def top2():slab_();lampost(.62,.62)
    def lampost(x,y,h=.62):disc(.05,0,.10,'maple2',(x,y));rod0((x,y,0),(x,y,h),.030,'iron2');[bead(z+.03,z,.05,'yellow',(x,y)) for z in(.08,h*.6)];lamp_(x,y,h)
    @top
    def top3():
        # 놋쇠 나침반 무늬
        slab_();[tube0([(r*a,r*b,.012) for a,b in circ(1,48)],t,'brass',True) for r,t in((.56,.026),(.44,.016),(.16,.020))]
        for i in range(8):a=i*math.pi/4;c,s=math.cos(a),math.sin(a);tube0([(.16*c,.16*s,.012),(.56*c,.56*s,.012)],.015,'brass');L=.84 if i%2==0 else .70;raw([(.58*c-.05*s,.58*s+.05*c,.014),(.58*c+.05*s,.58*s-.05*c,.014),(L*c,L*s,.014)],[(0,2,1)] if 0 else[(0,1,2)],'brass',so=.02);ball0(L*c,L*s,.014,.030,'brass',(1,1,.5),10)
        ball0(0,0,.01,.09,'copper',(1,1,.5))
    @top
    def top4():
        rim_();box0(0,0,-.055,1.97,1.97,.012,'brass',.004)
        for i in range(2):
            for k in range(2):
                x,y=(i-.5)*.988,(k-.5)*.988
                if (i+k)%2:plates(x,y,0,.975,.975)
                else:box0(x,y,-.05,.975,.975,.03,'lit',.0);[box0(x-.44+q*.11,y,-.03,.035,.96,.03,'iron',.004) for q in range(9)];[box0(x,y-.44+q*.293,-.035,.96,.03,.03,'iron',.004) for q in range(4)];tube0([(x+a,y+b,0) for a,b in rrect(.96,.96,.02,1)],.018,'brass',True)
    @top
    def top5():
        rim_();box0(0,0,-.07,1.9,1.9,.02,'walnut',0);[box0(-.90+i*.1385,0,-.055,.06,1.95,.055,'iron',.008) for i in range(14)];[box0(0,y,-.03,1.95,.055,.033,'brass',.006) for y in(-.93,-.31,.31,.93)]
    @top
    def top6():
        slab_();[box0(0,e,.0,1.97,.045,.06,'steel',.008) for e in(-.22,.22)];[box0(-.84+i*.28,0,-.0,.12,.66,.035,'beech',.008) for i in range(7)];[rivs([(-.84+i*.28,e,.036) for i in range(7)],'t',.018) for e in(-.29,.29)]
    @top
    def top7():
        # 유리 밑에서 톱니가 도는 바닥
        slab_();rod0((0,0,-.01),(0,0,.012),.60,'walnut',rd=.002,n=52);gear0(-.16,-.10,.010,.34,.03,'yellow',14);gear0(.27,.18,.010,.24,.03,'orange',10,9);gear0(.20,-.30,.010,.18,.03,'maple',9);tube0([(.60*a,.60*b,.02) for a,b in circ(1,52)],.036,'brass',True);rivs([(.60*a,.60*b,.05) for a,b in circ(1,16)],'t',.020,'steel')
    def column(z1,z0,w=.50,cap=True,m='iron2'):
        box0(0,0,z0,w,w,z1-z0-.008,m,.010);H=z1-z0
        for f in 'lr':
            p=face(f,w/2,0,z0+.10,.006);ext0(rrect(w*.60,H-.28,.04,3),.014,'iron',face(f,w/2,0,(z0+z1)/2,0),f,bev=.004);tube0([face(f,w/2,a,(z0+z1)/2+b,.016) for a,b in rrect(w*.60,H-.28,.04,3)],.011,'brass',True);rivs([face(f,w/2,s*w*.41,z0+.1+(H-.2)*i/max(1,int(H/.22)),.0) for s in(-1,1) for i in range(int(H/.22)+1)],f,.016)
        if cap:[(box0(0,0,zz-.05,w+e,w+e,.07,'brass' if e<.18 else 'iron',.010)) for zz,e in((z1-.02,.22),(z1-.10,.14),(z0+.06,.16))]
    def spand(a,r0=.25,r1=.90,z0=-1.10,z1=-.56,t=.10):
        """가새: 아치 쇠살"""
        with at(0,0,0,a):
            o=[(r0,z0)]+[(r0+(r1-r0)*(1-math.cos(q/10*math.pi/2)),z0+(z1-z0)*math.sin(q/10*math.pi/2)) for q in range(11)]+[(r1,z1+.06),(r0,z1+.06)];c=(r0+(r1-r0)*.26,z1-(z1-z0)*.20);ext0(o,t,'iron2',(0,t/2,0),'l',[[(c[0]+.085*x,c[1]+.085*y) for x,y in circ(1,16)]],bev=.006);tube0([(x,-t/2-.005,z) for x,z in o[1:12]],.016,'brass');tube0([(c[0]+.085*x,-t/2-.005,c[1]+.085*y) for x,y in circ(1,18)],.012,'brass',True)
    @top
    def body0():
        box(0,0,-.58,1.84,1.84,.24,'maple2');column(-.56,-1.57,.46);[spand(a) for a in(-90,0,90,180)];[gauge(face(f,.92,0,-.46),.085,f) for f in 'lr']
    @top
    def body1():
        box(0,0,-.52,1.84,1.84,.18,'maple');column(-.50,-1.57,.40);[spand(a,.20,.90,-1.0,-.50,.08) for a in(-90,0,90,180)]
        for s in(-1,1):elbow([(s*.62,-.55,-.50),(s*.62,-.55,-.86),(s*.44,-.42,-1.10),(s*.20,-.24,-1.14)],.10)
        elbow([(.60,.45,-.50),(.60,.45,-.90),(.42,.25,-1.20),(.20,.08,-1.24)],.10)
    @top
    def body2():
        # 거꾸로 선 사다리꼴 쇠살
        box(0,0,-.50,1.80,1.80,.16,'maple2');T=[(a*.84,b*.84,-.50) for a,b in((-1,-1),(1,-1),(1,1),(-1,1))];B=[(a*.27,b*.27,-1.48) for a,b in((-1,-1),(1,-1),(1,1),(-1,1))]
        for i in range(4):rod0(T[i],B[i],.055,'iron2');k=(i+1)%4;[rod0(p,q,.030,'iron') for p,q in((T[i],B[k]),(T[k],B[i]))];M=V(T[i]).lerp(V(B[i]),.5);M2=V(T[k]).lerp(V(B[k]),.5);rod0(M,M2,.032,'brass')
        rod((0,0,-.5),(0,0,-1.5),.16,'copper');box(0,0,-1.58,.74,.74,.14,'maple')
    @top
    def body3():
        # 불 켜진 기관실
        with at(0,0,-1.42):house(1.74,1.74,1.08);[win(u,.24,.40,.66,.885,f) for f in 'lr' for u in(-.42,.42)]
        box(0,0,-1.57,.80,.80,.17,'maple2')
    def lattice(z,h,pipe='copper'):
        w=.31;S=[(-w,-w),(w,-w),(w,w),(-w,w)]
        for x,y in S:box0(x,y,z-h,.115,.115,h,'iron2',.010);rivs([(x,y-.058,z-.1-i*.2) for i in range(int(h/.2))],'l',.014);rivs([(x+.058,y,z-.1-i*.2) for i in range(int(h/.2))],'r',.014)
        k=max(1,round(h/.68));q=h/k
        for i in range(4):
            a,b=V((*S[i],0)),V((*S[(i+1)%4],0))
            for t in range(k):z1=z-t*q;z0=z1-q;[rod0(a+V((0,0,p)),b+V((0,0,r)),.024,'iron') for p,r in((z1,z0),(z0,z1))];c=(a+b)/2+V((0,0,(z1+z0)/2));o=V((c.x,c.y,0)).normalized();rod0(c-o*.02,c+o*.045,.050,'brass',rd=.01)
        for t in range(k+1):box0(0,0,z-t*q-(.05 if t<k else 0),.76,.76,.05,'iron',.008);tube0([(a,b,z-t*q-(.025 if t<k else -.025)) for a,b in rrect(.765,.765,.02,1)],.010,'brass',True)
        if pipe:rod0((0,0,z-h),(0,0,z),.15,pipe);[flange((0,0,z-h*t),(0,0,1),.19,'brass',.06) for t in(.17,.5,.83)]
    @top
    def leg():lattice(0,2.0)
    @top
    def leg1():column(0,-2.0,.56);rod((.0,-.42,-2.0),(.0,-.42,0),.075,'copper');rod((.42,.0,-2.0),(.42,.0,0),.075,'copper')
    @top
    def leg2():rod0((0,0,-2.0),(0,0,0),.27,'copper',n=44);[flange((0,0,z),(0,0,1),.37,'brass',.09) for z in(-.05,-.70,-1.35,-1.95)];valve((0,-.42,-1.02),.13,'l');elbow([(.25,0,-.95),(.42,0,-.95),(.46,0,-1.12),(.46,0,-1.9)],.050)
    @top
    def under0():box(0,0,-1.64,.84,.84,.09,'maple');lattice(-1.63,2.07)
    @top
    def under1():
        # 매달린 등
        box(0,0,-1.66,.78,.78,.11,'maple2');lathe0([(.14,-2.10),(.34,-1.66)],'iron2',(0,0,0),8);[tube0([(0,.0,-2.10-i*.10+.05*b) if i%2 else(.035*a,.0,-2.10-i*.10+.05*b) for a,b in circ(1,10)],.014,'brass',True) for i in range(4)];lamp_(0,0,-3.06,2.0)
    @top
    def under2():
        box(0,0,-1.66,.78,.78,.11,'maple2');rod0((0,0,-2.3),(0,0,-1.66),.25,'copper',n=40);[flange((0,0,z),(0,0,1),.33,'brass',.07) for z in(-1.74,-2.28)];elbow([(0,0,-2.30),(0,0,-2.62),(.14,-.14,-2.86),(.40,-.40,-2.90)],.22);valve((.05,-.36,-2.02),.15,'l');[ball0(.50+i*.06,-.50-i*.06,-2.95-i*.13,.11+.03*i,'steamw',(1,1,.9),14) for i in range(3)]
    def stair_(dx,dy,k):
        N=8;L=1.6;s=.2465;W=1.34
        with at(0,0,0,{(1,0):0,(0,1):90,(-1,0):180,(0,-1):270}[(dx,dy)]):
            for i in range(N):x=-.862+i*s;z=(i+1)*.2;box0(x,0,z-.05,s+.02,W,.05,'iron',.008);box0(x-s/2+.012,0,z-.20,.025,W,.16,'iron2',.004);tube0([(x-s/2+.004,-W/2,z-.012),(x-s/2+.004,W/2,z-.012)],.017,'brass');many([Matrix.Translation((x+(q-.5)*.11,-W/2+.14+r*.118,z))@Matrix.Rotation(R(45 if (q+r)%2 else -45),4,'Z')@Matrix.Diagonal((.030,.012,.007,1)) for q in(0,1) for r in range(10)],'steel',sph(6,4))
            for e in(-W/2-.02,W/2+.07):
                P=[(-.985,-.34),(-.985,.08),(.90,1.66),(.985,1.66),(.985,1.26),(.90,1.20),(-.70,-.34)];ext0(P,.06,'iron2',(0,e,0),'l',bev=.006);y=e-.062;tube0([(x,y,z) for x,z in P],.014,'brass',True);rivs([(-.90+i*.225,y,-.02+i*.1886*1.0) for i in range(9)],'l',.018)
            for e in(-W/2-.045,W/2+.045):rail((-.90,e,.16),(.90,e,1.62),.42,2 if k!=1 else 3)
            if k==1:lamp_(-.90,-W/2-.045,.62,1.0);lamp_(.90,-W/2-.045,2.08,1.0)
    def bridge_(ax,k):
        with at(0,0,0,0 if ax=='x' else 90):
            for i in range(4):plates(-.741+i*.494,0,0,.485,1.30)
            for e in(-.66,.66):box0(0,e,-.28,1.97,.07,.28,'iron2',.008);[tube0([(-.985,e-.036,z),(.985,e-.036,z)],.013,'brass') for z in(-.27,-.01)];rivs(line((-.98,e-.036,-.14),(.98,e-.036,-.14),10),'l',.018)
            if k in(0,3):
                for e in(-.62,.62):
                    o=[(-.985,-.26),(-.985,-1.0),(-.84,-1.0)]+[(-.84*math.cos(i/18*math.pi),-1.0+.60*math.sin(i/18*math.pi)) for i in range(1,18)]+[(.84,-1.0),(.985,-1.0),(.985,-.26)];ext0(o,.08,'iron2',(0,e,0),'l',bev=.006);tube0([(-.84*math.cos(i/18*math.pi),e-.085,-1.0+.60*math.sin(i/18*math.pi)) for i in range(19)],.018,'brass')
                if k==3:rod((-.98,0,-.42),(.98,0,-.42),.13,'copper')
            for e in(-.64,.64):rail((-.90,e,.02),(.90,e,.02),.42,2 if k!=2 else 3)
            if k in(1,):lamp_(0,-.64,.48)
    for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
        for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
    for a_ in 'xz':
        for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
    def tower_(t,k):
        r=.68
        if t=='sq':
            house(1.38,1.38,1.36);q=.69
            if k==0:door(0,.08,.40,.78,q);win(0,.34,.46,.74,q,'r')
            elif k==1:[win(u,.30,.38,.80,q,f) for f in 'lr' for u in(-.32,.32)]
            else:[(win(0,.40,.50,.66,q,f),gauge(face(f,q,.46,.50),.09,f)) for f in 'lr']
        elif t=='cy':
            # 물탱크
            rod0((0,0,0),(0,0,1.38),r,('maple','orange','green')[k],rd=.03,n=56);[(flange((0,0,z),(0,0,1),r+.05,'brass',.06,False),rivs([(r*1.01*math.cos(a),r*1.01*math.sin(a),z+.09) for a in(i/26*2*math.pi for i in range(26))],(1,-1,0),.018)) for z in(.05,.70,1.33)]
            (door(0,.09,.36,.56,r),win(0,.22,.28,.36,r,'r')) if k==0 else [(win(0,.20,.30,.42,r,f),gauge(face(f,r,0,1.02,.02),.11,f)) for f in 'lr'];elbow([(.50,-.50,.0),(.56,-.56,.3),(.56,-.56,1.0),(.46,-.46,1.2)],.055,'copper' if k!=1 else 'yellow')
        else:
            # 유리 여덟 모
            with at(0,0,0,22.5):ext0(circ(r*1.02,8),1.32,'lit' if k==1 else 'maple2',(0,0,0),'t',bev=.004);[box0(r*1.03*math.cos(a),r*1.03*math.sin(a),0,.09,.09,1.38,'iron2',.01) for a in(i*math.pi/4 for i in range(8))];[ext0(circ(r*1.12,8),.09,'iron',(0,0,z),'t',bev=.01) for z in(0,1.29)]
            q=r*1.02*math.cos(math.pi/8)
            for i,a in enumerate((0,45,90)):
                with at(0,0,0,a):(door(0,.09,.34,.72,q) if k==0 and i==0 else win(0,.18,.34,.92,q))
    for t_ in('sq','cy','oc'):
        for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
    def ehouse(w,d,h,rh,m='orange',z=.07,ch=2,ridge='x',s=1):
        with at(0,0,z,0,0,0,s):
            house(w,d,h);vault(w,d,rh,m,.06,h,ridge)
            for i in range(ch):x=-w*.26+i*w*.30;[box0 and rod0((x,d*.18,h+rh*.55),(x,d*.18,h+rh*.55+.56),.095,'brick'),[flange((x,d*.18,h+rh*.55+zz),(0,0,1),.125,'brass',.04,False) for zz in(.18,.36)],lathe0([(.10,0),(.14,.03),(.14,.07),(.10,.07)],'brass',(x,d*.18,h+rh*.55+.54),24),rod0((x,d*.18,h+rh*.55+.56),(x,d*.18,h+rh*.55+.606),.095,'walnut',rd=.002)]
    @top
    def i_house():
        base();ehouse(1.16,.92,.66,.40);win(-.34,.17,.24,.44,.46);win(0,.17,.24,.44,.46);win(.34,.17,.24,.44,.46);door(0,.07,.30,.52,.58,'r');p=(-.28,.17,1.52);puff(*p,.9,4);lamp_(.66,-.60,.40,.8);rod0((.66,-.60,.06),(.66,-.60,.42),.022,'iron2')
    @top
    def i_o_shelter():base('maple2',.80);ehouse(1.16,.96,.72,.44,'green',ch=1);door(-.26,.07,.32,.58,.48);win(.24,.20,.34,.46,.48);win(0,.20,.40,.50,.58,'r')
    @top
    def i_mhouse():kiosk(.94)
    def kiosk(s=1):
        with at(0,0,0,0,0,0,s):
            base('maple2',.78);disc(.16,.06,.66,'maple')
            with at(0,0,0,22.5):ext0(circ(.56,8),.66,'lit',(0,0,.16),'t',bev=0);[box0(.575*math.cos(a),.575*math.sin(a),.16,.075,.075,.68,'iron2',.008) for a in(i*math.pi/4 for i in range(8))];ext0(circ(.66,8),.08,'iron',(0,0,.80),'t',bev=.01)
            q=.56*math.cos(math.pi/8)
            for a in(0,45,90):
                with at(0,0,0,a):win(0,.20,.32,.54,q,sill=False)
            cone(.66,.56,'maple2',.88);[lamp_(x,y,.30,.7) or rod0((x,y,.06),(x,y,.32),.020,'iron2') for x,y in((-.02,-.72),)]
    @top
    def i_glass():kiosk(1.02)
    def boiler_(s=1,z=.07):
        with at(0,0,z,0,0,0,s):
            box0(0,.06,0,1.44,.74,.09,'iron2',.01);a,b=V((-.62,.06,.46)),V((.62,.06,.46));rod0(a,b,.38,'maple',rd=.03,n=52)
            for x in(-.60,-.20,.20,.60):flange((x,.06,.46),(1,0,0),.405,'brass',.05,False);rivs([(x+.07,.06+.385*math.cos(t),.46+.385*math.sin(t)) for t in(R(-100+i*20) -math.pi/2+math.pi/2 for i in range(11))],(0,-.5,.8),.016)
            # 오른쪽 면의 불문
            q=.625;ext0(arch(.40,.46),.05,'iron2',face('r',q,.06,.12),'r',bev=.006);ext0(arch(.30,.36),.03,'lit',face('r',q,.06,.16,.045),'r',bev=0);Q=arch(.32,.38,12);tube0([face('r',q,.06+u,.15+v,.075) for u,v in Q],.022,'brass',True);[tube0([face('r',q,.06+u,.16,.08),face('r',q,.06+u,.46,.08)],.010,'iron2') for u in(-.07,0,.07)];tube0([face('r',q,-.09,.30,.08),face('r',q,.21,.30,.08)],.010,'iron2')
            elbow([(.34,.06,.84),(.34,.06,1.06),(.18,.04,1.16),(-.02,.02,1.16)],.065);rod0((-.22,.0,.82),(-.22,.0,1.02),.05,'copper');[gauge((x,-.06,1.14),.13,(.35,-1,.35)) for x in(-.08,.20)] if 0 else [gauge((x,-.10,1.05),.13,(.3,-1,.45)) for x in(-.30,.02)]
            [valve((x,-.38,z_),.10,'l') for x,z_ in((-.36,.38),(.16,.30))];elbow([(-.62,.06,.62),(-.78,.06,.62),(-.80,.06,.40),(-.80,.06,.05)],.075);rod((.44,.20,.78),(.44,.20,1.22),.075,'brass') if 0 else rod0((.48,.22,.72),(.48,.22,1.18),.065,'maple2');flange((.48,.22,1.16),(0,0,1),.095,'brass',.05,False);puff(.48,.22,1.28,.9,4)
    @top
    def i_plant():
        # 발전소: 보일러와 물길
        base();boiler_(.94);box0(0,-.66,.05,1.30,.24,.05,'water',.01);[box0(0,y,.05,1.34,.035,.10,'iron2',.006) for y in(-.79,-.53)];[rod0((x,-.66,.07),(x,-.66,.60),.030,'brass') for x in(-.2,.2)]
    @top
    def i_smith():base();boiler_(.96);rod0((.56,-.58,.06),(.56,-.58,.24),.10,'beech');box0(.56,-.58,.23,.30,.15,.08,'steel',.012);box0(.56,-.58,.17,.16,.10,.07,'maple2',.01)
    @top
    def i_o_forge():base('maple2',.80);boiler_(1.0)
    @top
    def i_glassw():
        # 구리 증류기
        base();lathe0([(.40,.07),(.44,.11),(.44,.40),(.40,.47),(.26,.56),(.24,.60)],'copper',(-.20,.06,0),52);[tube0([(-.20+.445*a,.06+.445*b,z) for a,b in circ(1,48)],.018,'brass',True) for z in(.12,.39)];rivs([(-.20+.44*math.cos(a),.06+.44*math.sin(a),.20) for a in(i/24*2*math.pi for i in range(24))],(1,-1,0),.016)
        lathe0([(.24,.60),(.26,.64),(.27,.72),(.22,.84),(.10,.98),(.075,1.10),(.075,1.24)],'copper',(-.20,.06,0),48);flange((-.20,.06,.60),(0,0,1),.30,'brass',.05);elbow([(-.20,.06,1.22),(-.20,.06,1.40),(-.02,.06,1.46),(.22,.06,1.38),(.34,.06,1.20)],.050);p=face('l',.38,-.20,.28);gauge(p,.085,'l');ext0(arch(.18,.16),.02,'lit',(-.20,-.40,.08),'l',bev=0)
        H=[];[H.append((.42+.145*math.cos(t/10*math.pi),.06+.145*math.sin(t/10*math.pi),1.16-.0062*t)) for t in range(96)];tube0(H,.030,'copper');[rod0((.42+x,.06+y,.07),(.42+x,.06+y,1.26),.020,'brass') for x,y in((-.20,0),(.20,0))];disc(.14,.07,.14,'maple2',(.42,.06));lathe0([(.075,.14),(.095,.20),(.095,.34),(.04,.42),(.04,.48)],'water',(.42,.06,0),22);rod0((.42,.06,.14),(.42,.06,.28),.080,'bulb')
        elbow([(.66,.40,.07),(.66,.40,.8),(.60,.30,1.05),(.42,.20,1.10)],.036);valve((-.56,-.44,.34),.09,'l');rod0((-.56,-.40,.07),(-.56,-.40,.36),.030,'brass')
    @top
    def i_quarry():
        # 기중기. 오른쪽 앞은 돌이 쌓일 자리
        base();x,y=-.52,.50;box0(x,y,.07,.40,.40,.10,'maple2',.01)
        for e in(-.12,.12):box0(x+e,y-.02,.17,.06,.08,1.16,'yellow2',.010);rivs([(x+e,y-.06,.3+i*.17) for i in range(6)],'l',.014)
        [rod0((x-.12,y-.03,.25+i*.26),(x+.12,y-.03,.47+i*.26),.016,'iron2') for i in range(4)];A=V((x-.10,y-.04,1.30));B=V((.30,-.0,1.26));
        for o in(-.05,.05):tube0([A+V((o,o,0)),B+V((o*.5,o*.5,0))],.030,'maple2')
        n=6;[rod0(A.lerp(B,i/n)+V((0,0,.03)),A.lerp(B,(i+1)/n)+V((0,0,.10 if i%2==0 else .03)),.014,'brass') for i in range(n)];tube0([(x,y-.02,.90),(x+.28,y-.17,1.24)],.026,'brass');valve((x-.02,y-.24,.44),.16,'l');rod0((x-.16,y-.10,.44),(x+.16,y-.10,.44),.10,'orange');valve((A.x+.02,A.y-.10,A.z+.02),.10,'l');rod0(B+V((0,.05,0)),B+V((0,-.05,0)),.065,'brass');[tube0([B+V((.022*a if i%2 else 0,0 if i%2 else .022*a,-.08-i*.055+.034*b)) for a,b in circ(1,8)],.008,'steel',True) for i in range(7)];tube0([B+V((.05*math.cos(t/9*5-1.4),0,-.54+.05*math.sin(t/9*5-1.4))) for t in range(10)],.014,'brass')
    def flyw(r=.80,sp=8):
        for q,t,m in((r,.060,'yellow'),(r*.90,.030,'yellow2')):tube0([(q*a,0,q*b) for a,b in circ(1,72)],t,m,True)
        for i in range(sp):a=i/sp*2*math.pi;rod0((.10*math.cos(a),0,.10*math.sin(a)),(r*.96*math.cos(a),0,r*.96*math.sin(a)),.040,'yellow',.030)
        rod0((0,.14,0),(0,-.16,0),.14,'brass');rod0((0,-.16,0),(0,-.20,0),.06,'steel')
    spin('wheel',12,45,'z',flyw)
    @top
    def i_wheel():
        # 큰 바퀴를 받치는 증기기관
        box(0,0,0,1.50,.86,.12,'maple2')
        for y in(-.28,.28):ext0([(-.34,0),(.34,0),(.10,1.18),(-.10,1.18)],.08,'maple',(0,y+.04,.12),'l',[[(-.16,.14),(.16,.14),(.04,.84),(-.04,.84)]],bev=.008);tube0([(x,y-.045,z+.12) for x,z in((-.34,0),(-.10,1.18),(.10,1.18),(.34,0))],.014,'brass');box0(0,y,1.20,.24,.14,.16,'brass',.02)
        rod0((0,-.40,1.28),(0,.36,1.28),.050,'steel');rod((-.70,-.28,.34),(-.36,-.28,.34),.13,'copper') if 0 else None;rod((.36,-.30,.32),(.72,-.30,.32),.12,'orange')
    @top
    def i_o_waterwheel():
        base('maple2',.80);rod((-.66,.10,.34),(-.10,.10,.34),.20,'maple');rod((-.66,.10,.68),(-.20,.10,.68),.11,'orange');rod0((-.10,.10,.34),(.30,.02,.58),.035,'steel');box(.40,.20,.07,.30,.24,.42,'maple2')
        with at(.40,-.06,.62):flyw(.54,8)
        gauge((-.38,-.14,.60),.10,(.2,-1,.4));valve((-.60,-.18,.34),.10,'l')
    @top
    def i_partf():
        base();ehouse(1.10,.86,.62,.34,'maple2',ch=2);gear((-.26,-.42,.42),.20);gear((.16,-.42,.34),.24,.07,'orange','l',12,'red');win(0,.16,.40,.42,.55,'r');[gear0(.62,-.62,.07+i*.06,.13-i*.02,.05,('yellow','orange','steel')[i],9,i*12) for i in range(3)]
    @top
    def i_well():
        disc(.10,0,.62,'maple2');rod0((0,0,.08),(0,0,.44),.46,'maple',rd=.02,n=44);[tube0([(.475*a,.475*b,z) for a,b in circ(1,44)],.032,'brass',True) for z in(.14,.44)];rivs([(.465*math.cos(a),.465*math.sin(a),.28) for a in(i/20*2*math.pi for i in range(20))],(1,-1,0),.018);rod0((0,0,.36),(0,0,.438),.41,'water',rd=.003,n=40)
        rod((.34,.34,.08),(.34,.34,1.20),.095,'copper');elbow([(.34,.34,1.16),(.30,.30,1.44),(.10,.10,1.50),(-.02,-.02,1.34)],.070);rod0((-.02,-.02,1.32),(-.02,-.02,.44),.036,'water');valve((.34,.20,.86),.12,'l');lamp_(-.50,-.34,.10,.9)
    @top
    def i_fount():disc(.10,0,.74,'maple2');lathe0([(.66,.08),(.70,.24),(.64,.26),(.60,.16)],'maple',(0,0,0),56);tube0([(.67*a,.67*b,.25) for a,b in circ(1,52)],.030,'brass',True);rod0((0,0,.10),(0,0,.20),.60,'water',rd=.003,n=48);rod((0,0,.12),(0,0,.66),.095,'copper');lathe0([(.10,.60),(.28,.66),(.37,.76),(.34,.79),(.28,.75)],'yellow',(0,0,0),44);rod0((0,0,.70),(0,0,.755),.30,'water',rd=.003,n=36);[elbow([(c*.10,s*.10,.40),(c*.30,s*.30,.42),(c*.34,s*.34,.24)],.030,'copper',False) for c,s in((.7,-.7),(-.7,-.7),(.7,.7))]
    @top
    def i_belfry():
        base('maple2',.64);house(.78,.78,.62,z=.07);door(0,.09,.30,.48,.39);win(0,.22,.28,.36,.39,'r');box(0,0,.69,.92,.92,.08,'maple');[(box0(a*.34,b*.34,.77,.09,.09,.56,'iron2',.008)) for a in(-1,1) for b in(-1,1)];lathe0([(.21,.84),(.215,.87),(.15,.98),(.12,1.12),(.05,1.18),(.002,1.19)],'brass',(0,0,0),34);ball0(0,0,.83,.05,'steel');box(0,0,1.31,.86,.86,.06,'maple2');cone(.54,.50,'orange',1.37)
    @top
    def rf_cone4():vault(1.42,1.42,.72,'orange',.08,0,'x');rod0((.36,.36,.40),(.36,.36,1.08),.10,'brick');flange((.36,.36,1.06),(0,0,1),.135,'brass',.05,False)
    @top
    def rf_dome():cone(.84,.94,'orange',0)
    @top
    def rf_light():disc(.10,-.02,.82,'maple2');rod0((0,0,.08),(0,0,.54),.36,'bulb',n=36);[box0(.54*math.cos(a),.54*math.sin(a),.08,.07,.07,.50,'iron2',.008) for a in(i*math.pi/4+.2 for i in range(8))];cone(.74,.60,'maple2',.56)
    @top
    def rf_clock():
        house(1.16,1.12,.96)
        for f,pl in(('l',.57),('r',.59)):
            q=V(face(f,pl,0,.50));a=nrm[f];U=V((1,0,0)) if f=='l' else V((0,1,0));rod0(q-a*.02,q+a*.06,.38,'brass',rd=.015,n=52);rod0(q+a*.03,q+a*.075,.32,'lit',rd=.004,n=48)
            for i in range(12):t=i*math.pi/6;p=q+U*.26*math.cos(t)+V((0,0,.26*math.sin(t)));rod0(p+a*.06,p+a*.085,.016 if i%3 else .028,'walnut')
            for t,l,w in((2.5,.16,.024),(.9,.24,.018)):rod0(q+a*.09,q+a*.09+U*l*math.cos(t)+V((0,0,l*math.sin(t))),w,'walnut')
            rod0(q+a*.07,q+a*.11,.035,'brass')
        vault(1.16,1.12,.52,'orange',.08,.96,'x')
    @top
    def rf_bell():
        for x in(-.5,.5):
            for y in(-.5,.5):box0(x,y,0,.10,.10,.98,'iron2',.01);flange((x,y,.10),(0,0,1),.10,'brass',.05,False)
        lathe0([(.32,.24),(.33,.28),(.23,.44),(.19,.62),(.08,.72),(.002,.73)],'brass',(0,0,0),40);ball0(0,0,.22,.07,'steel');rod0((-.5,0,.90),(.5,0,.90),.05,'steel');rod0((0,0,.72),(0,0,.9),.025,'steel');vault(1.18,1.18,.46,'orange',.08,.98,'x')
    def arch_(ax):
        with at(0,0,0,0 if ax=='x' else 90):
            for s in(-1,1):box(s*.80,0,0,.36,.50,1.24,'maple2');[box0(s*.80,0,z,.42,.56,.06,'brass',.01) for z in(.06,1.18)];lamp_(s*.80,-.34,.72,1.0);rod0((s*.80,-.25,.74),(s*.80,-.34,.74),.014,'brass')
            o=[(-.98,1.22),(-.62,1.22)]+[(-.62*math.cos(i/18*math.pi),1.24+.56*math.sin(i/18*math.pi)) for i in range(19)]+[(.62,1.22),(.98,1.22),(.98,2.00),(-.98,2.00)];ext0(o,.34,'maple',(0,.17,0),'l',bev=.01);tube0([(-.62*math.cos(i/18*math.pi),-.18,1.24+.56*math.sin(i/18*math.pi)) for i in range(19)],.030,'brass');gear((-.66,-.17,1.72),.16,.05,'orange');gear((.66,-.17,1.72),.16,.05);rivs([(.72*math.cos(R(a)),-.175,1.24+.66*math.sin(R(a))) for a in range(20,170,16)],'l',.020);box(0,0,1.99,2.0,.48,.10,'maple2');[finial(x,0,2.08,1) for x in(-.9,.9)]
    @top
    def arch_x():arch_('x')
    @top
    def arch_z():arch_('y')
    @top
    def i_lamp():lampost(-.68,.68,1.02)
    def envk():
        lathe0([(.02,-.72)]+[(.64*math.sin(math.pi*(1-t/18*.94))**.85,-.70*math.cos(t/18*math.pi)) for t in range(1,18)]+[(.02,.71)],'orange',(0,0,0),48);[tube0([(.65*math.sin(t/20*math.pi)**.85*math.cos(a),.65*math.sin(t/20*math.pi)**.85*math.sin(a),-.70*math.cos(t/20*math.pi)) for t in range(1,20)],.016,'brass') for a in(i*math.pi/5 for i in range(10))];[tube0([(r*a,r*b,z) for a,b in circ(1,40)],.020,'brass',True) for z,r in((0,.655),(-.42,.51),(.42,.51))];finial(0,0,.68,.8);lathe0([(.20,-.76),(.24,-.66)],'maple2',(0,0,0),28)
    spin('balloon',10,36,'y',envk)
