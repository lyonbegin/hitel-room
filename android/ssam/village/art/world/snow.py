# 눈과 얼음 마을: 푸른 얼음 덩이 위에 눈이 도톰하게 덮여 가장자리로 흘러내린다. 모든 물건 위에도 눈이 쌓인다
PAL=dict(maple='#e9ecf8',maple2='#bfe0ee',beech='#8a5f42',walnut='#5e3f2e',cream='#f3f3fb',white='#fbfbff',green='#4f8a74',green2='#35705f',moss='#7fb09c',yellow='#f2c05e',yellow2='#d99c44',orange='#e88a4e',red='#c4453f',blue='#6fc3dc',dark='#4a4658',page='#f6f4fb')
WOODY=('beech','walnut','yellow2','dark');SNOWY=('maple','cream','white','page')
LIGHT=dict(sun=2.65,col='#ffeede',sky='#dfe6ff',amb=.66,ang=18)
def snowmat(n,c='#f6f6ff',sh='#b9c4ee'):
    q=Nd(n);a=q.noise(2.2,4);f=q.noise(55,3);w=q.wave(1.5,4,'X',(1,1.6,1),det=3);r=q.mix(q.rng(a,.3,.7,0,.35),c,sh);r=q.mix(q.rng(q.ao(.22),.25,.98,.75,0),r,sh);r=q.mix(q.rng(f,.66,.72,0,.8),r,'#ffffff')
    q.set(Base_Color=r,Roughness=.70,Specular_IOR_Level=.35,Subsurface_Weight=.18,Subsurface_Scale=.08,Normal=q.bump(f,.16,.008,q.bump(w,.22,.030,q.bump(a,.3,.05))))
def icemat(n,c='#6cc9e2',c2='#2f9dc6',c3='#d6f3fa'):
    q=Nd(n);q.p=q('NewGeometry').outputs['Position'];a=q.noise(1.7,4,(1,1,1.8),.8);w=q.wave(1.2,6,'Z',det=3,dsc=.9);f=q.noise(13,4);cr=q.rng(q.noise(2.6,6,dist=1.8),.494,.506,0,1);cr=q.math('MULTIPLY',cr,q.math('SUBTRACT',1.0,cr));r=q.mix(q.rng(a,.3,.7,0,1),c2,c);r=q.mix(q.rng(w,.62,.98,0,.70),r,c3);r=q.mix(q.math('MULTIPLY',cr,.9),r,'#f4fdff');r=q.mix(q.math('MULTIPLY',q.edge(.03),.7),r,'#f4fdff');r=q.mix(q.rng(q.ao(.25),.2,.95,.55,0),r,'#1f7fae')
    q.set(Base_Color=r,Roughness=.20,Specular_IOR_Level=.5,Coat_Weight=.35,Coat_Roughness=.10,Subsurface_Weight=.25,Subsurface_Scale=.15,Emission_Color=r,Emission_Strength=.10,Normal=q.bump(f,.12,.012,q.bump(w,.25,.03)))
def timber(n,c):
    q=Nd(n);s=q.noise(4,4,(9,9,1.4));r=q.mix(q.rng(s,.35,.65,0,.8),c,'#3a2418' if n!='yellow2' else '#8a5a2c');r=q.mix(q.rng(q.noise(30,3),.58,.68,0,.5),r,'#e8ecfa');r=q.mix(q.rng(q.ao(.1),.3,.95,.5,0),r,'#1e1420');q.set(Base_Color=r,Roughness=.8,Normal=q.bump(s,.3,.02))
def wood(n,c,*a):
    if n in WOODY:timber(n,c)
    elif n in SNOWY:snowmat(n,c,'#b4bfe8')
    elif n in('maple2','blue'):icemat(n,*(('#a9dcee','#7cc0de','#eefaff') if n=='maple2' else()))
    else:
        q=Nd(n);a=q.noise(5,4);f=q.noise(36,3);r=q.mix(q.rng(a,.3,.75,0,.35),c,'#2c2440');r=q.mix(q.rng(f,.62,.70,0,.6),r,'#eef2ff');r=q.mix(q.rng(q.ao(.1),.3,.95,.45,0),r,'#241a30');q.set(Base_Color=r,Roughness=.62,Normal=q.bump(a,.2,.02))
def mats():
    snowmat('snow');icemat('ice');icemat('ice2','#8fdbe6','#4fb9cf','#e6fafd');icemat('deep','#3fb4c8','#1f86ad','#9fe3ee');plain('water','#3fd0cf',.05,emit=.15);timber('straw','#c99a5c');plain('fire','#ff8a34',.5,emit=1.6);plain('ember','#ffd066',.5,emit=2.2);plain('crust','#d49a5a',.6);timber('string','#d2b07c');wood('brass','#e0b050');q=Nd('brick');a=q.noise(6,4);r=q.mix(q.rng(a,.3,.7,0,1),'#9a93a8','#6f6880');r=q.mix(q.rng(q.noise(28,3),.60,.68,0,.7),r,'#f2f3ff');q.set(Base_Color=r,Roughness=.85,Normal=q.bump(a,.4,.03));glowmask('fire','ember')
def cap(P,z,h=.10,drip=.10,m='snow',fq=3.2,dome=.03,seed=None,over=.02,z0=None):
    """윤곽 P를 덮는 눈. 가장자리가 둥글게 넘어가 들쭉날쭉 흘러내린다"""
    n=max(24,int(sum((V((*a,0))-V((*b,0))).length for a,b in zip(P,P[1:]+P[:1]))/.055));s=random.uniform(0,90) if seed is None else seed
    L=[0];Q=[V((*p,0)) for p in P];Q.append(Q[0])
    for a,b in zip(Q,Q[1:]):L.append(L[-1]+(b-a).length)
    c=sum(Q[:-1],V((0,0,0)))/len(P);E=[];k=0
    for i in range(n):
        d=L[-1]*i/n
        while k<len(Q)-2 and d>L[k+1]:k+=1
        E.append(Q[k].lerp(Q[k+1],(d-L[k])/max(1e-6,L[k+1]-L[k])))
    sz=min((e-c).length for e in E);rr=min(h*.9,sz*.5);rings=[(t,0) for t in(.02,.25,.5,.72,.88)]+[(1,a) for a in(0,30,60,90)]+[(2,.5),(2,1),(3,0)];v=[]
    for t,a in rings:
        for i,e in enumerate(E):
            o=(e-c).normalized();dr=drip*(.15+1.15*max(0,.5+.9*NZ.noise(V((e.x*fq+s,e.y*fq,s*.7)))))+.25*drip*max(0,NZ.noise(V((e.x*9+s,e.y*9,0))))
            if a==0 and t<=1 and t!=1:p=c+(e-c)*(t*(1-rr/sz*.9));zz=z+h+dome*(1-t*t)+.02*NZ.noise(V((p.x*2.2+s,p.y*2.2,1)))*min(1,sz*2)
            elif t==1:g=R(a);p=e+o*(over-rr+rr*math.sin(g));zz=z+h-rr+rr*math.cos(g)
            elif t==2:p=e+o*(over+.012*math.sin(a*3));zz=z+h-rr-(h-rr+dr)*a
            else:p=e-o*.05;zz=z-dr*.9
            v.append(V((p.x,p.y,zz)))
    K=len(rings);f=[(q*n+i,(q+1)*n+i,(q+1)*n+(i+1)%n,q*n+(i+1)%n) for q in range(K-1) for i in range(n)]+[tuple(range(n))];return raw(v,f,m,180)
def icicle(x,y,z,l,r=.03,m='ice2'):lathe0([(.002,z-l),(r*.30,z-l*.72),(r*.62,z-l*.36),(r,z),(r*.8,z+.03)],m,(x,y,0),10)
def icicles(a,b,n,l=.2,r=.028):
    a,b=V(a),V(b)
    for i in range(n):p=a.lerp(b,(i+.5)/n+j(.3/n));icicle(*p,l*random.uniform(.35,1.1),r*random.uniform(.6,1.1))
def iceb(x,y,z,w,d,h,m='ice',amp=.03,r=.05,fn=None,fq=1.7,strata=.02,res=.10):
    """층층이 파인 얼음 덩이"""
    s=random.uniform(0,50)
    def g(p):
        q=V(fn(p)) if fn else p;t=NZ.noise(V((q.x*1.1+s,q.y*1.1,q.z*.6)));k=strata*math.sin((q.z+t*.45)*9+s);l=max(.05,math.hypot(q.x,q.y));return V((q.x+q.x/l*k,q.y+q.y/l*k,q.z))
    return pillow(x,y,z,w,d,h,m,r,0,amp,fq,g,res,ang=50)
def tilted():
    g=G[0]
    while g:
        if abs(g.rotation_euler.x)>.02 or abs(g.rotation_euler.y)>.02:return True
        g=g.parent
    return False
def box(x,y,z,w,d,h,m='maple',bev=.03,rot=None,ax=None):
    k=min(w,d,h)
    if k<.05:o=box0(x,y,z,w,d,h,m,k*.4,rot,ax)
    else:o=pillow(x,y,z,w,d,h,m,min(.045,k*.35),0,min(.014,k*.08),2.6,res=.20,rot=rot)
    if not rot and min(w,d)>.13 and m not in('walnut','lit','page','dark','water','bulb') and not tilted() and not(w>1.7 and d>1.7):cap(rrect(w-.01,d-.01,min(w,d)*.12,2) if (x,y)==(0,0) else [(x+a,y+b) for a,b in rrect(w-.01,d-.01,min(w,d)*.12,2)],z+h-.012,min(.05,.02+min(w,d)*.06),min(.06,h*.35),over=.012,dome=.012)
    return o
def rod(a,b,r,m='maple',r2=None,rd=None,n=None):
    a,b=V(a),V(b);o=rod0(a,b,r*1.05,m,None if r2 is None else r2*1.05,rd,n);d=(b-a).normalized()
    q=r if r2 is None else r2
    if d.z>.85 and .12<q and m in('beech','maple','green','red','yellow','cream','blue','green2'):cap([(b.x+x,b.y+y) for x,y in circ(q*1.03,22)],b.z-.012,min(.05,q*.22),min(.05,q*.2),over=.006,dome=.012)
    elif d.z>.85 and .03<r<=.12 and m in('beech','maple','green','red','yellow','cream'):ball0(b.x,b.y,b.z,r*1.35,'snow',(1,1,.75),12)
    elif abs(d.z)<.5 and r>.028 and m not in('string','lit'):
        L=(b-a).length;n_=max(3,int(L/.08));s=random.uniform(0,50);[ball0(*(a.lerp(b,(i+.5)/n_)+V((0,0,r*.95))),r*(.80+.35*NZ.noise(V((i*.9+s,0,0)))),'snow',(1,1,.55),10) for i in range(n_)]
    return o
def lathe(P,m='maple',p=(0,0,0),n=40,ax=None):return lathe0(P,m,p,n,ax)
def ext(P,t,m='maple',o=(0,0,0),f='l',holes=(),bev=.02,ax=0):return ext0(P,t,m,o,f,holes,max(bev,min(.02,t*.3)) if bev else 0,ax)
def disc(z1,z0,r,m,p=(0,0)):
    o=lathe0([(r*.94,z0),(r,z0+(z1-z0)*.2),(r,z1-(z1-z0)*.3),(r*.95,z1)],m,(*p,0),44)
    if r>.10 and z1<1.9:cap([(p[0]+x,p[1]+y) for x,y in circ(r,28)],z1-.012,min(.05,.02+r*.06),min(.07,(z1-z0)*.6+.02),over=.014,dome=.02)
    return o
def win(u,z,w=.30,h=.42,pl=0,f='l',fr='cream',top=True,sill=True,lit='lit'):
    pl=abs(pl);A=arch(w,h) if top else rect(w,h);ext0(A,.02,'lit',face(f,pl,u,z,-.004),f,bev=0);Q=arch(w+.03,h+.02,10) if top else rect(w+.03,h+.02);tube0([face(f,pl,u+a,z+b,.016) for a,b in Q],.026,'beech',True);tube0([face(f,pl,u,z,.02),face(f,pl,u,z+h,.02)],.013,'beech');tube0([face(f,pl,u-w/2,z+h*.5,.02),face(f,pl,u+w/2,z+h*.5,.02)],.013,'beech')
    n=5;[ball0(*face(f,pl,u+(i/(n-1)-.5)*(w+.08),z-.01,.05),.042,'snow',(1,1,.7),10) for i in range(n)];[ball0(*face(f,pl,u+a*1.12,z+b+.03,.02),.036,'snow',(1,1,.7),10) for a,b in(Q[4:10] if top else[(-w/2,h),(-w/4,h),(0,h),(w/4,h),(w/2,h)])]
def door(u,z,w=.36,h=.66,pl=0,f='l',m='green',fr='cream'):
    pl=abs(pl);ext0(arch(w,h),.03,'red' if m=='green' else m,face(f,pl,u,z),f,bev=.008);[tube0([face(f,pl,u+a*w,z+.02,.034),face(f,pl,u+a*w,z+h*.84,.034)],.007,'walnut') for a in(-.2,.0,.2)];Q=arch(w+.07,h+.04,12);tube0([face(f,pl,u+a,z+b,.02) for a,b in Q[1:]+Q[:1]],.034,'beech');[ball0(*face(f,pl,u+a*1.1,z+b+.035,.03),.045,'snow',(1,1,.7),10) for a,b in Q[3:12]];ball0(*face(f,pl,u+w*.28,z+h*.45,.05),.024,'yellow')
def gable(w,d,h,m='green',ov=.13,t=.075,z=0,ridge='x',n=5,ball_=True):
    """눈이 두껍게 덮인 지붕. 처마에 눈이 늘어지고 고드름이 달린다"""
    with at(0,0,z,0 if ridge=='y' else 90):
        W,D_=(w,d) if ridge=='y' else(d,w);a=W/2+ov;b=D_/2+ov;L=math.hypot(W/2,h);an=math.degrees(math.atan2(h,W/2));L2=L*a/(W/2);s0=random.uniform(0,50)
        for s in(-1,1):
            with at(0,0,h,0,0,s*an):box0(s*L2/2,0,-.02,L2,2*b,.05,m if m not in SNOWY else 'beech',.012)
        zz=lambda x:h*(1-abs(x)/(W/2))
        def f(u,v):
            # 아래에서 위로 넘어 다시 아래로 도는 눈 이불
            x=(2*u-1);y=(2*v-1);dr=.07*(.4+1.1*max(0,.5+NZ.noise(V((y*b*3.4+s0,x*9,0)))));X=x*(a+.03);e=max(0,abs(x)-.90)/.10;ey=max(0,abs(y)-.90)/.10;th=.10*(1-e**2.4)*(1-.9*ey**2.4)+.016*NZ.noise(V((X*3+s0,y*b*3,2)));return V((X,y*(b+.03),zz(X)+.045+th*1.1+.05*math.exp(-(X/.12)**2)-.06*abs(math.exp(-(X/.05)**2))-dr*e**2-.07*ey**2*(.5+.5*abs(NZ.noise(V((X*4,s0,y)))))))
        grid(f,44,40,'snow',so=.045);ext0([(-W/2,0),(W/2,0),(0,h)],D_*.97,'cream',(0,D_*.485,0),'l',bev=.006)
        for s in(-1,1):icicles((s*(a+.01),-b,zz(a)+.01),(s*(a+.01),b,zz(a)+.01),max(4,int(b*6)),.16,.020)
def skirt_(r0,r1,z0,z1,m,lob=9,drip=.05,s=0):
    """눈 얹힌 가지 한 단"""
    def f(u,v,o=0):a=u*2*math.pi;l=abs(math.sin(a*lob/2+s))**.6;r=r1+(r0-r1)*(1-v)**1.1;return V(((r+o)*math.cos(a)*(1-.10*(1-l)*(1-v)),(r+o)*math.sin(a)*(1-.10*(1-l)*(1-v)),z0+(z1-z0)*v-drip*l*(1-v)**4))
    grid(f,lob*8,7,m,True,.02)
def cone(R_,h,m='green',z=0,n=4,tip='yellow',ph=45,rows=1,p=(0,0)):
    with at(*p,0):
        if rows==1:
            lathe0([(R_*.96,z-.01),(R_,z+.02),(.03,z+h)],m,(0,0,0),36);s=random.uniform(0,9)
            def f(u,v):a=u*2*math.pi;q=1-v;r=R_*1.03*q;l=.5+NZ.noise(V((math.cos(a)*2.4+s,math.sin(a)*2.4,0)));return V((r*math.cos(a),r*math.sin(a),z+h*v+.055*min(1,v*9)*(1 if v<1 else .6)+.03-max(0,q-.88)/.12*(.03+.10*l)))
            grid(f,64,16,'snow',True,.035)
            for i in range(9):a=i*.698+s;icicle(R_*.99*math.cos(a),R_*.99*math.sin(a),z+.01,random.uniform(.05,.16),.020)
            if tip:ball0(0,0,z+h+.09,.075,'snow')
        else:
            for i in range(rows+1):t=i/(rows+1);r=R_*(1-t*.80);z0=z+h*t*.90;hh=h*.42*(1-t*.3);skirt_(r,r*.25,z0,z0+hh,'green2',9,.03,i);skirt_(r*.96,r*.16,z0+.035,z0+hh+.03,'snow',9,-.015,i)
            ball0(0,0,z+h*.97,R_*.16,'snow',(1,1,1.3))
def pine(x,y,z,h=1.2,m='green',m2='green2',n=8,rows=3,trunk='beech'):
    with at(x,y,z,random.uniform(0,45)):rod0((0,0,0),(0,0,h*.3),h*.055,'beech');cone(h*.33,h*.84,'green',h*.14,n,None,0,3)
def tree(x,y,z,h=1.2,m='green',fruit=None,trunk='beech'):
    # 마른 가지에 눈 뭉치
    with at(x,y,z):
        rod0((0,0,0),(0,0,h*.5),h*.050,'beech',h*.035)
        for a,l,t in((20,.34,.34),(150,.34,.40),(265,.30,.45),(-45,.36,.42),(90,.26,.5)):
            p=V((0,0,h*t));q=p+V((math.cos(R(a))*l*h,math.sin(R(a))*l*h,h*.26));rod0(p,q,h*.026,'beech',h*.014);ball0(*(q+V((0,0,.02))),h*.155,'snow',(1,1,.72));
            if fruit:[ball0(*(q+V((math.cos(R(a+k*70-45))*h*.10,math.sin(R(a+k*70-45))*h*.10,-h*.08))),h*.034,'red') for k in(-1,0,1)]
        ball0(0,0,h*.80,h*.20,'snow',(1,1,.8))
def leafb(x,y,z,h,az=0,m='green',lean=22,w=.42):
    with at(x,y,z,az,0,lean):
        rod0((0,0,0),(0,0,h*.95),.010,'beech');[rod0((0,0,h*(.2+i*.16)),(0,s*h*.26*(1-i*.15),h*(.38+i*.16)),.014,'green2') for i in range(4) for s in(-1,1)]
        ball0(0,0,h*.95,h*.10,'snow')
def tulip(x,y,z,h=.42,m='yellow',lean=0):
    """얼음 꽃: 뾰족한 결정 여섯"""
    with at(x,y,z,random.uniform(0,60),lean):rod0((0,0,0),(0,0,h*.62),.016,'green2');[lathe0([(.002,0),(h*.055,h*.10),(h*.05,h*.20),(.002,h*.34)],('ice2' if m!='red' else 'red'),(0,0,h*.58),6,(math.cos(R(a)),math.sin(R(a)),.9)) for a in range(0,360,60)];ball0(0,0,h*.66,h*.07,'yellow')
def planter(x,y,z,s=.5,n=2,m='green2',fl='yellow'):
    with at(x,y,z):crate(0,0,0,s,s,s*.40,'beech' if m in('green2','green') else m,'walnut');cap(rrect(s*.90,s*.90,.06,2),s*.22,.07,.0,dome=.05);[tulip((i-(n-1)/2)*s*.42,(i-(n-1)/2)*s*.2,s*.34,s*.95,fl,j(6)) for i in range(n)];[leafb(.16*s*math.cos(R(q)),.16*s*math.sin(R(q)),s*.34,s*.6,q) for q in(20,200)]
def base(m='maple2',s=.82,h=.07):cap(rrect(2*s-.06,2*s-.06,.24,5),0,h+.01,.0,dome=.02,over=.02);return h
def crate(x,y,z,w,d,h,m='yellow',inside='walnut'):
    m='beech' if m in('yellow','maple','maple2') else m
    with at(x,y,z):
        k=max(2,int(h/.09))
        for i in range(k):
            for a,b,p,q in((0,-d/2,w+.05,.04),(0,d/2,w+.05,.04),(-w/2,0,.04,d),(w/2,0,.04,d)):box0(a,b,i*h/k,p,q,h/k-.010,m,.010)
        box0(0,0,.01,w,d,h*.55,inside,.005);[ball0(-w/2+w*(i+.5)/6,-d/2,h+.005,.034,'snow',(1.2,1,.6),10) for i in range(6)];[ball0(w/2,-d/2+d*(i+.5)/6,h+.005,.034,'snow',(1,1.2,.6),10) for i in range(6)]
def pegs(s=.80,z=0,r=.042,P=None):pass
def slab(z1=0,t=.34,m='maple',s=.985,r=.05,bev=.035):iceb(0,0,z1-t,2*s-.04,2*s-.04,t-.06,'ice',.02,.03,None,2,.012,.14);cap(rrect(2*s-.03,2*s-.03,.05,3),z1-.10,.10,.13,over=.014,dome=.0,fq=2.6)
def bricks(r,z0,z1,rows,n,m='cream',dome=0,skip=None,t=.10):
    """눈 벽돌을 한 단씩 쌓는다. dome이면 반구"""
    for i in range(rows):
        if dome:a0,a1=[q/rows*math.pi/2*.94 for q in(i,i+1)];am=(a0+a1)/2;rr=r*math.cos(am);zz=z0+r*dome*math.sin(am);hh=r*(a1-a0)*1.0;tilt=math.degrees(am)
        else:hh=(z1-z0)/rows;rr=r;zz=z0+hh*(i+.5);tilt=0
        c=max(4,round(n*rr/r))
        for k in range(c):
            a=(k+(i%2)*.5)*360/c
            if skip and skip(a%360,zz):continue
            with at(rr*math.cos(R(a)),rr*math.sin(R(a)),zz,a,0,-tilt):pillow(0,0,-hh/2,t,2*math.pi*rr/c*.97,hh*.96,m,.028,.006,.008,3,res=.3)
def arch_ring(u,z,w,h,pl,f,d=.16,n=9,m='cream'):
    """벽돌 아치문"""
    for i in range(n):
        a=(i+.5)/n*math.pi;r=w/2+.06;p=V(face(f,pl,u+r*math.cos(a),z+h-w/2+r*math.sin(a),d/2-.02))
        with at(*p,0 if f=='l' else 90,0,-math.degrees(a)+0):pillow(0,0,-.07,.14,d,math.pi*r/n*1.02,m,.025,0,.006,3,res=.3)
    for s in(-1,1):
        for q in range(max(1,int((h-w/2)/.13))):p=V(face(f,pl,u+s*(w/2+.06),z+q*.13,d/2-.02));(pillow(p.x,p.y,p.z,.14,d,.125,m,.025,0,.006,3,res=.3) if f=='l' else pillow(p.x,p.y,p.z,d,.14,.125,m,.025,0,.006,3,res=.3))
def tower_(t,k):
    r=.66;m=('cream','maple2','cream')[k]
    if t=='sq':
        pillow(0,0,0,1.30,1.30,1.36,'ice' if k==1 else 'cream',.05,0,.02,2,res=.2);rows=6
        for i in range(rows):
            z=i*.225;o=(i%2)*.17
            for f in 'lr':
                u=-.68+(-o)
                while u<.66:
                    a,b=max(-.68,u),min(.68,u+.34);u+=.34
                    if b-a<.05:continue
                    p=face(f,.66,(a+b)/2,z,0);(pillow(p[0],p[1],z,b-a-.012,.10,.213,m,.028,.005,.008,3,res=.3) if f=='l' else pillow(p[0],p[1],z,.10,b-a-.012,.213,m,.028,.005,.008,3,res=.3))
        q=.71;cap(rrect(1.40,1.40,.08,3),1.30,.09,.12)
    else:lathe0([(r-.03,0),(r-.03,1.34)],'ice2',(0,0,0),40);bricks(r,0,1.34,6,13 if t=='cy' else 8,m,t=.11);q=.705;cap(circ(r+.06,40),1.30,.09,.12)
    for f in 'lr':
        if k==0 and f=='l':door(0,.03,.36,.70,q)
        elif t=='sq' and k==1:[win(u,.44,.24,.44,q,f) for u in(-.29,.29)]
        else:win(0,.44,.30,.46,q,f)
def awning(w,d,z,h=.16,ms=('green','cream'),y=0,n=7):
    a=math.degrees(math.atan2(h,d));box0(0,y,z,w,d,.045,ms[0],.012,(a,0,0))
    with at(0,y,z+.03,0,a):cap(rrect(w,d,.05,3),.0,.07,.08)
def PIECES():
    def top(f):PIECE[f.__name__]=f
    def flake(s=1,z=.0,m='white'):
        with at(0,0,z,12,0,0,(s,s,1)):
            for i in range(6):
                with at(0,0,0,i*60):
                    rod0((0,0,.0),(.62,0,.0),.050,m,.042,rd=.04)
                    for x,l in((.26,.17),(.42,.15),(.54,.09)):[rod0((x,0,0),(x+l*.62,e*l,0),.036,m,rd=.03) for e in(-1,1)]
    @top
    def top0():slab()
    @top
    def top1():
        iceb(0,0,-.34,1.93,1.93,.28,'ice',.02,.03,None,2,.012,.14);[cap([(x+a*.494,y+b*.494) for x,y in rrect(.955,.955,.05,3)],-.10,.10,.12,over=.012,dome=.008) for a in(-1,1) for b in(-1,1)]
    @top
    def top2():slab();pine(.46,.46,-.02,.74)
    @top
    def top3():slab();flake(1,.012)
    @top
    def top4():
        iceb(0,0,-.34,1.95,1.95,.30,'ice2',.015,.03,None,2,.01,.14)
        for i in range(3):
            for k in range(3):(cap([(x-.655+i*.655,y-.655+k*.655) for x,y in rrect(.63,.63,.05,3)],-.07,.07,.05 if max(i,2-k)>1 else .0,over=.008,dome=.006) if (i+k)%2==0 else pillow(-.655+i*.655,-.655+k*.655,-.09,.64,.64,.075,('ice','maple2')[i%2],.02,0,.008,3,res=.25))
    @top
    def top5():
        # 눈 덮인 통나무 바닥
        [rod0((-.98,-.82+i*.328,-.17),(.98,-.82+i*.328,-.17),.160,'beech',rd=.02,n=22) for i in range(6)];[cap([(x,y-.82+i*.328) for x,y in rrect(1.92,.24,.10,3)],-.05,.05,.03,over=.01,dome=.01) for i in range(6)]
    @top
    def top6():
        slab()
        for e in(-.20,.20):tube0([(-.985+i*.0985,e+.02*math.sin(i*.6),.012) for i in range(21)],.022,'maple2');tube0([(-.985+i*.0985,e+.05+.02*math.sin(i*.6),.010) for i in range(21)],.026,'snow')
        [ball0(x,y,.006,.06,'maple2',(1.5,.8,.25),12) for x,y in((-.6,.52),(-.35,.62),(-.1,.5),(.16,.6))]
    @top
    def top7():
        # 얼어붙은 웅덩이
        slab();P=[(x*(1+.16*math.sin(i*.9)),y*(1+.14*math.cos(i*1.3))) for i,(x,y) in enumerate(circ(.56,28))];ext0(P,.03,'ice2',(0,0,-.005),'t',bev=.008);tube0([(x*1.06,y*1.06,.012) for x,y in P],.055,'snow',True);flake(.52,.026,'white')
    def arches(z0=-1.57,w1=.93,m='ice',p=3.0,am=.05):
        H=-.30-z0
        def fn(q):t=min(1,max(0,(q.z+H/2)/H));w=.37+(w1-.37)*t**p;a=math.atan2(q.y,q.x);k=1+.10*math.sin(a*4+2)*t*(1-t)*3;return V((q.x*w/w1*k,q.y*w/w1*k,q.z))
        iceb(0,0,z0,2*w1,2*w1,H,m,am,.10,fn,1.5,.030,.11)
    @top
    def body0():arches();icicles((-.72,-.74,-.50),(.72,-.74,-.50),8,.42,.036);icicles((.74,-.72,-.50),(.74,.72,-.50),8,.42,.036)
    @top
    def body1():
        # 얼음 아치 넷이 모여 기둥이 된다
        iceb(0,0,-.58,1.86,1.86,.28,'ice',.03,.06)
        for a in(-90,0,90,180):
            with at(0,0,0,a):iceb(0,0,0,.34,.1,.1) if 0 else ext0([(.10,-1.56),(.34,-1.56)]+[(.34+.50*(1-math.cos(t/10*math.pi/2)),-1.16+.62*math.sin(t/10*math.pi/2)) for t in range(11)]+[(.10,-.48)],.34,'ice2',(0,.17,0),'l',bev=.06)
        iceb(0,0,-1.58,.72,.72,1.1,'deep',.03,.12);icicles((-.8,-.9,-.54),(.8,-.9,-.54),7,.34,.03);icicles((.9,-.8,-.54),(.9,.8,-.54),7,.34,.03)
    @top
    def body2():arches(p=1.3,w1=.84,m='ice2');cap(rrect(1.70,1.70,.10,3),-.44,.10,.22,over=.02,dome=0)
    @top
    def body3():
        # 얼음 속 불 켜진 방
        iceb(0,0,-1.44,1.72,1.72,1.14,'ice',.03,.10,None,1.6,.02,.12);[win(u,-1.14,.32,.52,.87,f) for f in 'lr' for u in(-.40,.40)];cap(rrect(1.72,1.72,.10,3),-.42,.09,.20,over=.02,dome=0);iceb(0,0,-1.58,.76,.76,.2,'deep',.01,.05)
    def col_(z,h,sd=0,m='ice'):
        def fn(q):t=min(1,max(0,(q.z+h/2)/h));k=1-.22*math.sin(t*math.pi)**1.5;l=math.hypot(q.x,q.y);a=math.atan2(q.y,q.x)+.5*math.sin(t*3+sd);c=min(1,.40/max(.05,l)*1.0) if l>.40 else 1;return V((q.x*c*k*(1+.06*math.sin(a*5)*math.sin(t*math.pi)),q.y*c*k*(1+.06*math.sin(a*5)*math.sin(t*math.pi)),q.z))
        iceb(0,0,z-h-.01,.80,.80,h+.02,m,.035,.16,fn,1.8,.022,.09)
    @top
    def leg():col_(0,2.0);[icicle(.30*math.cos(R(a)),.30*math.sin(R(a)),-.14,l,.035) for a,l in((-80,.5),(-30,.7),(10,.42))]
    @top
    def leg1():col_(0,2.0,2,'ice2');cap(circ(.39,26),-.10,.06,.16,over=.02)
    @top
    def leg2():col_(0,2.0,4);[icicle(.33*math.cos(R(a)),.33*math.sin(R(a)),-.9,l,.03) for a,l in((-95,.34),(-50,.5),(-10,.3))]
    @top
    def under0():col_(-1.55,2.15,1)
    @top
    def under1():
        for x,y,r,l in((0,0,.38,1.5),(-.20,-.14,.20,.95),(.18,-.16,.18,1.12),(.14,.16,.20,.8),(-.12,.2,.16,.7)):lathe([(.003,-1.55-l),(r*.20,-1.55-l*.78),(r*.50,-1.55-l*.45),(r*.85,-1.55-l*.14),(r,-1.55)],'ice' if r>.3 else 'ice2',(x,y,0),14)
    @top
    def under2():
        # 수정 송이
        lathe0([(.30,-1.78),(.40,-1.55)],'ice',(0,0,0),12)
        for a,tl,r,l in((0,0,.20,1.35),(0,24,.13,.95),(72,26,.14,1.0),(144,22,.12,.85),(216,26,.14,1.05),(288,24,.13,.9)):
            with at(0,0,-1.66,a,0,tl):lathe0([(.002,-l),(r,-l*.80),(r*.86,0)],('ice2','ice','maple2')[int(a/72)%3],(0,0,0),6)
    def stair_(dx,dy,k):
        N=8;L=1.6;s=.2465
        with at(0,0,0,{(1,0):0,(0,1):90,(-1,0):180,(0,-1):270}[(dx,dy)]):
            P=[(-.985,-.34)]
            for i in range(N):P+=[(-.985+i*s,(i+1)*.2-.07),(-.985+(i+1)*s,(i+1)*.2-.07)]
            P+=[(.985,1.20),(.84,1.14),(-.74,-.34)];ext0(P,1.40,'ice',(0,.70,0),'l',bev=.02)
            for i in range(N):cap([(x-.862+i*s+.008,y) for x,y in rrect(s+.03,1.44,.03,2)],(i+1)*.2-.075,.075,.075,over=.010,dome=.004,fq=3.4)
            if k==1:
                for e in(-.66,.66):[(rod0((-.862+i*s,e,(i+1)*.2-.02),(-.862+i*s,e,(i+1)*.2+.46),.035,'beech'),ball0(-.862+i*s,e,(i+1)*.2+.50,.06,'snow')) for i in(0,3,6)];tube0([(-.862+i*s*.5,e,(i*.5+1)*.2+.38-.05*abs(math.sin(i/6*math.pi))) for i in range(13)],.022,'string')
            if k==2:
                for e in(-.70,.70):icicles((-.9,e,-.20),(.9,e,1.28),9,.26,.03)
    def bridge_(ax,k):
        with at(0,0,0,0 if ax=='x' else 90):
            if k in(0,3):
                o=[(-.985,-.10),(-.985,-1.0),(-.78,-1.0)]+[(-.78*math.cos(i/18*math.pi),-1.0+.66*math.sin(i/18*math.pi)) for i in range(1,18)]+[(.78,-1.0),(.985,-1.0),(.985,-.10)];ext0(o,1.36,'ice' if k==0 else 'ice2',(0,.68,0),'l',bev=.018);icicles((-.6,-.60,-.48),(.6,-.60,-.48),7,.36,.030);cap(rrect(1.95,1.40,.05,3),-.10,.10,.14,over=.012,dome=.0)
                for e in(-.66,.66):cap([(x,y+e) for x,y in rrect(1.95,.14,.05,2)],-.04,.16,.05,over=.008)
            else:
                f=lambda u:-.10*math.cos(u*1.5)
                for i in range(9):u=-.875+i*.21875;box0(u,0,f(u)-.10,.19,1.20,.07,'beech',.014);cap([(x+u,y) for x,y in rrect(.18,1.10,.04,2)],f(u)-.035,.035,.03,over=.006,dome=.004)
                for e in(-.58,.58):
                    [(rod0((u,e,f(u)-.1),(u,e,f(u)+.48),.032,'beech'),ball0(u,e,f(u)+.51,.055,'snow')) for u in(-.88,-.29,.29,.88)]
                    for z in((.42,.22) if k==1 else(.38,)):
                        P=[(-.88+i*.088,e,f(-.88+i*.088)+z-.05*abs(math.sin(i/20*3*math.pi))) for i in range(21)];tube0(P,.020,'string')
                    if k==2:box0(0,e,f(0)+.28,1.78,.04,.07,'beech',.01);[ball0(-.8+i*.16,e,f(0)+.36,.045,'snow',(1.4,1,.6),10) for i in range(11)]
    for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
        for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
    for a_ in 'xz':
        for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
    for t_ in('sq','cy','oc'):
        for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
    def mound(P,z,h,m='snow',k=1.6,am=.05):
        """눈 더미"""
        s=random.uniform(0,50);n=len(P)
        def f(u,v):
            i=u*n;a=P[int(i)%n];b=P[(int(i)+1)%n];q=i-int(i);x=a[0]+(b[0]-a[0])*q;y=a[1]+(b[1]-a[1])*q;r=1-v;o=1+.06*NZ.noise(V((x*3+s,y*3,v*2)));return V((x*r**.72*o,y*r**.72*o,z+h*(1-r**k)+am*NZ.noise(V((x*r*3+s,y*r*3,1)))*v))
        return grid(f,56,18,m,True)
    def igloo(s=1,flag=True):
        with at(0,0,0,0,0,0,s):
            lathe0([(.60*math.cos(t/14*math.pi/2)+.002,.60*.95*math.sin(t/14*math.pi/2)) for t in range(15)],'maple2',(0,.06,0),44)
            with at(0,.06,0):bricks(.62,.0,0,6,15,'cream',.95,lambda a,z:(abs((a+90+180)%360-180)<24 and z<.42) or(abs((a+180)%360-180)<17 and .16<z<.42))
            A=arch(.34,.50,12);ext0(A,.03,'lit',(0,-.54,.0),'l',bev=0);arch_ring(0,0,.34,.50,.56,'l',.26);cap([(x,y-.66) for x,y in rrect(.56,.24,.06,3)],.60,.05,.06)
            with at(0,.06,0,90):win(0,.20,.22,.24,.575)
            if flag:rod0((.0,.10,.60),(.0,.10,1.12),.022,'beech');grid(lambda u,v:V((.02+.34*u,.10+.04*math.sin(u*6),1.08-.17*v*(1-.2*u)+.02*math.sin(u*5))),12,3,'red',so=.014)
    @top
    def i_house():base();igloo(1.05)
    @top
    def i_o_shelter():base();igloo(1.10,False);pine(.60,.56,.04,.7)
    @top
    def i_mhouse():base();house(1.0,.86,.66,'beech',.05);[rod0((-.52,-.43,.10+i*.13),(.52,-.43,.10+i*.13),.068,'beech') for i in range(5)];[rod0((.50,-.45,.10+i*.13),(.50,.45,.10+i*.13),.068,'beech') for i in range(5)];door(-.22,.06,.30,.50,.49);win(.24,.28,.22,.26,.49);win(0,.26,.26,.30,.56,'r');gable(1.0,.86,.52,'beech',.16,.07,.70,'x');chim(.28,.22,1.0,.42)
    def chim(x,y,z,h,r=.10):
        for i in range(max(2,int(h/.12))):
            for a in range(6):b=R(a*60+i*30);pillow(x+r*math.cos(b),y+r*math.sin(b),z+i*.12,.10,.10,.115,'brick',.02,0,.006,3,res=.4)
        cap([(x+a,y+b) for a,b in circ(r*1.35,16)],z+h-.02,.05,.06,over=.0);rod0((x,y,z+h+.02),(x,y,z+h+.055),r*.6,'dark',rd=.003)
    globals()['chimney']=lambda x,y,z,h,r=.09:chim(x,y,z,h,r)
    def hearth(s=1):
        with at(0,0,0,0,0,0,s):
            mound([(x*.78,y*.66+.10) for x,y in circ(1,24)],0,.86,am=.08);A=arch(.50,.52,14)
            pillow(0,-.30,.02,.94,.42,.50,'snow',.16,.04,.03,2);ext0(A,.06,'dark',(-.02,-.49,.04),'l',bev=0)
            for i in range(9):a=(i+.5)/9*math.pi;p=(-.02+.31*math.cos(a),-.55,.30+.31*math.sin(a));o=pillow(0,0,-.06,.13,.14,.12,'brick',.02,0,.006,3,res=.4);o.location=p;o.rotation_euler=(0,-a,0)
            [pillow(-.02+s_*.31,-.55,.03+q*.125,.13,.14,.12,'brick',.02,0,.006,3,res=.4) for s_ in(-1,1) for q in(0,1)]
            [ball0(-.02+x,-.56,.10+z,r,m,(1,.5,1.5)) for x,z,r,m in((-.10,.04,.09,'fire'),(.09,.03,.10,'fire'),(0,.10,.11,'fire'),(-.03,.05,.065,'ember'),(.07,.05,.05,'ember'))];[rod0((-.18,-.60,.06+q*.04),(.15,-.60,.07+q*.02),.03,'walnut') for q in(0,1)]
            box0(.02,-.80,.10,.62,.16,.035,'beech',.01);[rod0((x,-.80,0),(x,-.80,.12),.022,'beech') for x in(-.22,.26)];[(ball0(x,-.80,.16,.075,'crust',(1.3,.85,.7)),[box0(x+q*.045,-.84,.195,.014,.05,.01,'cream',0,(0,0,25)) for q in(-1,0,1)]) for x in(-.12,.14)];lathe0([(.07,0),(.10,.14),(.085,.14)],'straw',(.48,-.62,.04),18);[rod0((.48+q*.04,-.62,.12),(.48+q*.08,-.62,.30),.03,'crust') for q in(-1,0,1)];chim(.16,.22,.74,.30,.085)
            [ball0(.17+.05*math.sin(i),.22,1.16+i*.11,.05+.018*i,'white',(1,1,.8),12) for i in range(3)]
    @top
    def i_bake():hearth(1.0)
    @top
    def i_o_hearth():hearth(.98)
    def ring_snow(r,z,t,m='snow'):
        s=random.uniform(0,30);n=40;tube0([((r+.03*NZ.noise(V((math.cos(a)*2+s,math.sin(a)*2,0))))*math.cos(a),(r+.03*NZ.noise(V((math.cos(a)*2,math.sin(a)*2+s,0))))*math.sin(a),z) for a in(i/n*2*math.pi for i in range(n))],t,m,True)
    @top
    def i_well():
        mound([(x*.74,y*.72) for x,y in circ(1,24)],0,.20,k=3,am=.02);rod0((0,0,.17),(0,0,.225),.42,'water',rd=.005,n=40);lathe0([(.40,.20),(.44,.24),(.50,.235)],'deep',(0,0,0),40) if 0 else ring_snow(.46,.22,.10);[tube0([(r*math.cos(t/24*2*math.pi)+.03,r*math.sin(t/24*2*math.pi),.228) for t in range(24)],.010,'white',True) for r in(.13,.24)]
        for e in(-.54,.54):rod0((e,.22,.10),(e,.22,1.06),.060,'beech');ball0(e,.22,1.10,.10,'snow',(1,1,.7))
        rod((-.68,.22,.92),(.68,.22,.92),.045,'beech');tube0([(.68,.22,.92),(.78,.22,.80),(.78,.06,.80)],.028,'beech');[tube0([(x+.0,.22+.065*math.cos(a),.92+.065*math.sin(a)) for a in(q/10*2*math.pi for q in range(10))],.018,'string',True) for x in(-.12,-.08,-.04,0,.04)];tube0([(0,.16,.92),(0,.10,.52)],.014,'string');lathe0([(.07,.36),(.10,.50),(.085,.50),(.07,.42)],'beech',(0,.10,0),20);tube0([(.10*math.cos(t/8*math.pi),.10,.50+.09*math.sin(t/8*math.pi)) for t in range(9)],.008,'string')
    def tree3():pine(-.06,.06,0,1.9);pine(-.60,-.22,0,1.05);pine(.52,.20,0,1.0)
    @top
    def d_wood():mound([(x*.84,y*.80) for x,y in circ(1,24)],0,.08,k=4,am=.01);pine(-.10,.20,.04,1.95);pine(-.56,-.28,.04,1.10);pine(.50,-.10,.04,1.25);pine(.05,-.58,.04,.72)
    @top
    def d_rail():
        for e in(-.24,.24):tube0([(-.985+i*.0985,e,.012) for i in range(21)],.018,'maple2');tube0([(-.985+i*.0985,e+.05,.010) for i in range(21)],.024,'snow')
    @top
    def d_cart():
        # 선물을 실은 썰매
        PIECE['d_rail']()
        for e in(-.26,.26):P=spl([(.66,e,.05),(0,e,.04),(-.50,e,.05),(-.74,e,.12),(-.84,e,.28),(-.76,e,.38),(-.68,e,.32)],6);tube0(P,.034,'beech');[rod0((x,e,.05),(x,e*.9,.24),.030,'beech') for x in(-.34,.06,.46)]
        for i in range(5):box0(.06,-.22+i*.11,.23,1.10,.10,.035,'red',.010)
        for s in(-1,1):[box0(.10,s*.27,.27+q*.11,1.06,.035,.10,'red',.010) for q in(0,1)];[box0(x,s*.29,.24,.045,.03,.26,'beech',.008) for x in(-.38,.10,.58)];[ball0(-.40+i*.12,s*.27,.50,.040,'snow',(1.5,1,.6),10) for i in range(9)]
        box0(.62,0,.27,.035,.54,.24,'red',.010);[ball0(.62,-.24+i*.12,.52,.040,'snow',(1,1.5,.6),10) for i in range(5)]
        for x,y,z,s in((-.14,.02,.27,.27),(.20,-.02,.27,.30),(.46,.06,.27,.22),(.04,.02,.54,.24),(.34,.0,.56,.22)):box0(x,y,z,s,s,s*.86,'straw',.012);tube0([(x-s/2-.005,y,z),(x-s/2-.005,y,z+s*.865),(x+s/2+.005,y,z+s*.865),(x+s/2+.005,y,z)],.012,'cream');tube0([(x,y-s/2-.005,z),(x,y-s/2-.005,z+s*.865),(x,y+s/2+.005,z+s*.865)],.012,'cream')
        tube0(spl([(-.82,-.26,.26),(-1.0,-.10,.10),(-1.0,.10,.10),(-.82,.26,.26)],6),.016,'string')
    def castle(s=1,z=0,low=True):
        with at(0,0,z,0,0,0,s):
            lathe0([(.66,0),(.64,.30),(.60,.34)],'cream',(0,0,0),48)
            for i in range(14):a=i/14*2*math.pi;pillow(.60*math.cos(a),.60*math.sin(a),.28,.15,.15,.15,'cream',.03,0,.006,3,res=.4)
            lathe0([(.44,.28),(.36,.96)],'cream',(0,0,0),44);S=[]
            for i in range(60):t=i/59;a=-1.9+t*2.3*2*math.pi;r=.52-.16*t;S.append((r*math.cos(a),r*math.sin(a),.34+.52*t))
            [ball0(*p,.105-.04*i/60,'snow',(1,1,.8),12) for i,p in enumerate(S)]
            rod0((0,0,.90),(0,0,1.06),.30,'cream',rd=.04);M=frm((.22,-.22,.72),(1,-1,.25));raw([M@V((r*math.cos(a),r*math.sin(a),zz)) for zz in(0,.05) for r,a in((.10 if i%2==0 else .045,math.pi/2+i*math.pi/5) for i in range(10))],[tuple(range(10))[::-1],tuple(range(10,20))]+[(i,(i+1)%10,10+(i+1)%10,10+i) for i in range(10)],'bulb',20)
    def lant(z,r=.16):
        rod0((0,0,z),(0,0,z+.05),r*1.2,'yellow2');rod0((0,0,z+.05),(0,0,z+.28),r*.72,'bulb');[rod0((r*math.cos(a),r*math.sin(a),z+.04),(r*math.cos(a),r*math.sin(a),z+.30),.016,'yellow2') for a in(i*math.pi/3 for i in range(6))];lathe0([(r*1.4,z+.29),(r*.3,z+.44),(.01,z+.46)],'yellow2',(0,0,0),24);cap(circ(r*1.25,18),z+.30,.06,.02,dome=.08,over=.0)
    @top
    def i_belfry():base('maple2',.74);castle(1,.04);lant(1.08)
    @top
    def rf_crown():castle(1.12,0)
    @top
    def rf_light():cap(circ(.80,36),-.02,.10,.08);[pillow(.62*math.cos(a),.62*math.sin(a),.05,.17,.17,.20,'cream',.03,0,.006,3,res=.4) for a in(i/10*2*math.pi for i in range(10))];lant(.06,.40);
    @top
    def rf_dome():cap(circ(.80,36),-.03,.08,.08);bricks(.74,.02,0,6,16,'cream',.86);ball0(0,0,.70,.14,'snow')
    @top
    def i_statue():
        # 눈사람
        cap(circ(.62,28),0,.08,0);ball(0,0,.36,.40,'white',(1,1,.92));ball(0,0,.90,.29,'white');ball(0,0,1.32,.21,'white');[ball0(*(V((0,0,1.34))+V((x,-.17,z))),.026,'dark') for x,z in((-.10,.05),(.06,.05))];[ball0(.17,y,1.39,.026,'dark') for y in(.08,)];rod0((.11,-.13,1.32),(.26,-.30,1.30),.032,'orange',.006);tube0([(.235*math.cos(t/20*2*math.pi),.235*math.sin(t/20*2*math.pi),1.13) for t in range(20)],.055,'red',True);grid(lambda u,v:V((.06+.12*u,-.27-.02*v,1.12-.34*v)),3,4,'red',so=.03);[ball0(.20,-.20,z,.026,'dark') for z in(.84,.96)];rod0((-.26,-.02,.95),(-.60,-.10,1.20),.022,'beech');rod0((.24,.10,.95),(.52,.30,1.18),.022,'beech');lathe0([(.24,1.47),(.24,1.50),(.15,1.50),(.14,1.72),(.01,1.73)],'dark',(0,0,0),28);tube0([(.152*math.cos(t/20*2*math.pi),.152*math.sin(t/20*2*math.pi),1.53) for t in range(20)],.022,'red',True)
    @top
    def i_fount():
        cap(circ(.70,36),0,.10,0);ring_snow(.60,.14,.11);rod0((0,0,.10),(0,0,.18),.56,'water',rd=.004,n=44);lathe([(.12,.10),(.09,.5),(.14,.66)],'ice',(0,0,0),16);lathe0([(.10,.58),(.30,.66),(.36,.78),(.30,.76)],'ice2',(0,0,0),36);ring_snow(.33,.78,.05)
        for i in range(10):a=i*.628;icicle(.34*math.cos(a),.34*math.sin(a),.74,.16+.10*(i%3),.030)
        for a,tl,l in((0,0,.44),(0,26,.30),(120,26,.32),(240,26,.28)):
            with at(0,0,.72,a,0,tl):lathe0([(.05,0),(.06,l*.75),(.002,l)],'ice',(0,0,0),6)
    @top
    def i_lamp():
        with at(-.68,.68):cap(circ(.18,16),0,.07,0);rod0((0,0,.02),(0,0,.96),.034,'beech');lant(.94,.11)
    @top
    def i_snack():base();house(.98,.84,.70,'red',.05);win(-.02,.32,.50,.34,.42,'l',top=False);box0(-.02,-.52,.26,.66,.22,.04,'beech',.01);[lathe0([(.05,0),(.06,.10),(.05,.10)],m,(x,-.52,.30),16) for x,m in((-.20,'red'),(0,'yellow'),(.20,'green'))];win(0,.30,.26,.30,.49,'r');gable(.98,.84,.46,'green',.18,.07,.72,'x');chim(-.28,.20,1.0,.40)
