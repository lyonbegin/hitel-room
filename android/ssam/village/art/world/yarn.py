# 뜨개실 마을: 무늬 그림이 아니라 실을 실제로 꼬고 감고 한 코씩 뜬다. 판은 코바늘 코, 기둥은 꽈배기, 지붕은 조개무늬
PAL=dict(maple='#f4cfa6',maple2='#cf9ab8',beech='#c8936a',walnut='#6f4668',cream='#fbe6c8',white='#fff3de',green='#9d76b8',green2='#805a9f',moss='#c9a2d0',yellow='#f0bd62',yellow2='#dea04a',orange='#ee9a72',red='#d9727e',blue='#a99bdc',dark='#4f3458',page='#fff1dc')
LIGHT=dict(sun=3.0,col='#ffe8d0',sky='#f0dcf2',amb=.66,ang=20)
def yarnmat(n,c,dk=None):
    q=Nd(n);f=q.noise(70,3);w=q.wave(22,1.2,'DIAGONAL',det=1);a=q.noise(3,2);d=dk or '#'+''.join('%02x'%int(int(c[i:i+2],16)*k) for i,k in((1,.66),(3,.54),(5,.66)));r=q.hsv(c,q.math('MULTIPLY',q.rng(a,.3,.7,.95,1.04),q.math('MULTIPLY',q.rng(w,0,1,.93,1.04),q.rng(f,.3,.7,.93,1.06))));r=q.mix(q.rng(q.ao(.07),.25,.95,.80,0),r,d)
    q.set(Base_Color=r,Roughness=.95,Specular_IOR_Level=.06,Sheen_Weight=.28,Sheen_Roughness=.5,Normal=q.bump(w,.30,.010,q.bump(f,.45,.008)))
def wood(n,c,*a):yarnmat(n,c)
def mats():yarnmat('plum','#8a63a2','#4a3068');yarnmat('plum2','#a07ab6','#5a3c78');yarnmat('edge','#b78ac6');yarnmat('rose','#cf8ba0');yarnmat('leafy','#f0c48c');plain('water','#a98be0',.10);yarnmat('string','#f8ead2');yarnmat('brass','#f0bd62');plain('deep','#4a3060',.95)
def sweep(P,r,m,k=6,cyc=False):
    """점들을 따라 가는 실 한 가닥. r은 숫자나 함수(t)"""
    P=[V(p) for p in P];n=len(P);v=[];T0=None
    for i in range(n):
        a=P[(i-1)%n] if cyc or i else P[0];b=P[(i+1)%n] if cyc or i<n-1 else P[-1];T=(b-a).normalized()
        if T0 is None:N=T.orthogonal().normalized()
        else:N=(T0.rotation_difference(T)@N).normalized()
        T0=T;B=T.cross(N);rr=r(i/max(1,n-1)) if callable(r) else r;v+=[P[i]+(N*math.cos(q/k*2*math.pi)+B*math.sin(q/k*2*math.pi))*rr for q in range(k)]
    f=[(i*k+q,i*k+(q+1)%k,((i+1)%n)*k+(q+1)%k,((i+1)%n)*k+q) for i in range(n if cyc else n-1) for q in range(k)]
    if not cyc:f+=[tuple(range(k))[::-1],tuple(range((n-1)*k,n*k))]
    return raw(v,f,m,180)
def resample(P,d,cyc=False):
    P=[V(p) for p in P];P=P+[P[0]] if cyc else P;L=[0]
    for a,b in zip(P,P[1:]):L.append(L[-1]+(b-a).length)
    n=max(3,int(L[-1]/d));Q=[];k=0
    for i in range(n if cyc else n+1):
        t=L[-1]*i/n
        while k<len(P)-2 and t>L[k+1]:k+=1
        Q.append(P[k].lerp(P[k+1],(t-L[k])/max(1e-7,L[k+1]-L[k])))
    return Q,L[-1]
def rope(P,r,m,m2=None,cyc=False,s=3,pitch=5.2):
    """세 가닥을 꼰 실"""
    Q,L=resample(P,r*.55,cyc);n=len(Q);tw=max(1,round(L/(r*pitch)))*2*math.pi/(n if cyc else n-1);S=[[] for _ in range(s)];T0=None
    for i in range(n):
        a=Q[(i-1)%n] if cyc or i else Q[0];b=Q[(i+1)%n] if cyc or i<n-1 else Q[-1];T=(b-a).normalized()
        if T0 is None:N=T.orthogonal().normalized()
        else:N=(T0.rotation_difference(T)@N).normalized()
        T0=T;B=T.cross(N)
        for q in range(s):w=i*tw+q*2*math.pi/s;S[q].append(Q[i]+(N*math.cos(w)+B*math.sin(w))*r*.50)
    for q in range(s):sweep(S[q],r*.56,(m2 if m2 and q==0 else m),6,cyc)
def stitches(o,U,W,N,w,h,m,s=.125,bump=1):
    """평평한 면을 V자 코로 덮는다. o는 가운데"""
    o,U,W,N=V(o),V(U),V(W),V(N);nu=max(1,round(w/s));nv=max(1,round(h/s));a=w/nu;b=h/nv;Ms=[]
    for i in range(nu):
        for k in range(nv):
            c=o+U*((i+.5)*a-w/2)+W*((k+.5)*b-h/2)
            for e in(-1,1):Ms.append(frm(c+U*e*a*.22-N*a*.10,W*1.0+U*e*.55+N*.18,N,(a*.26*bump,a*.25,b*.60)))
    return many(Ms,m,sph(7,5))
def turned():
    g=G[0]
    while g:
        if abs(g.rotation_euler.z)>.01 or abs(g.rotation_euler.x)>.01 or abs(g.rotation_euler.y)>.01:return True
        g=g.parent
    return False
SM=('lit','bulb','water','deep','page')
def box(x,y,z,w,d,h,m='maple',bev=.03,rot=None,ax=None):
    k=min(w,d,h)
    if m in SM:return box0(x,y,z,w,d,h,m,bev,rot,ax)
    if k<.055 or max(w,d,h)<.17:return pillow(x,y,z,w,d,h,m,min(.03,k*.45),res=.25,rot=rot)
    with at(x,y,z+h/2,*((rot[2],rot[0],rot[1]) if rot else(0,0,0))):
        r=min(.030,k*.22);box0(0,0,-h/2,w-.03,d-.03,h-.02,m,min(.03,k*.3));s=max(.085,min(.125,sorted((w,d,h))[1]*.24));e=.012;X,Y,Z=V((1,0,0)),V((0,1,0)),V((0,0,1))
        if h>.10 or 1:
            stitches((0,0,h/2-.01),X,Y,Z,w-r*2,d-r*2,m,s)
            if h>.09:
                for a in((-1,1) if turned() else(-1,)):stitches((0,a*(d/2-.015),0),X*(-a),Z,Y*a,w-r*2,h-r*2,m,s)
                for a in((-1,1) if turned() else(1,)):stitches((a*(w/2-.015),0,0),Y*a,Z,X*a,d-r*2,h-r*2,m,s)
        if k>.10:rope([(a,b,h/2-r*.5) for a,b in rrect(w-.02,d-.02,r*1.5,2)],r*.85,m,cyc=True)
def coil(z0,z1,r0,r1,m,t=.034,wob=0,p=(0,0)):
    """원통에 실을 감는다"""
    n=max(2,int(abs(z1-z0)/(t*1.75)));N=n*30;s=random.uniform(0,6);sweep([((r0+(r1-r0)*(i/N)+wob*math.sin(i*.7+s)*t)*math.cos(i/30*2*math.pi)+p[0],(r0+(r1-r0)*(i/N)+wob*math.sin(i*.7+s)*t)*math.sin(i/30*2*math.pi)+p[1],z0+(z1-z0)*i/N+wob*t*.8*math.sin(i*.21+s)) for i in range(N+1)],t,m,6)
def rod(a,b,r,m='maple',r2=None,rd=None,n=None):
    a,b=V(a),V(b);L=(b-a).length
    if m in SM or r<.016:return rod0(a,b,r,m,r2,rd,n)
    if r<=.10 or L<.10 and r<.14:
        if L<r*2.2:return rod0(a,b,r,m,r2,r*.6)
        if L>r*3:rope([a,b],r*1.02,m)
        else:rod0(a,b,r,m,r2,r*.6)
        return
    with at(0,0,0) as e:
        q=r if r2 is None else r2;lathe0([(r*.9,.0),(q*.9,L)],m,(0,0,0),28);t=min(.040,max(.022,r*.11));coil(t,L-t,r-t*.2,q-t*.2,m,t,.25)
        if r>.12:
            for zz,rr in((L,q),):
                k=int(rr/(t*1.8));[sweep([(c*math.cos(w),c*math.sin(w),zz-t*.3) for w in(i/24*2*math.pi for i in range(24))],t,m,6,True) for c in((i+.6)*t*1.8 for i in range(k))]
    e.location=a;e.rotation_euler=(b-a).to_track_quat('Z','Y').to_euler();return e
def ball(x,y,z,r,m='maple',s=(1,1,1),seg=28):
    """실뭉치"""
    if r<.075 or m in SM:return ball0(x,y,z,r,m,s,14)
    with at(x,y,z,0,0,0,tuple(s)) as e:
        ball0(0,0,0,r*.95,m);t=r*.085
        for q in range(7):
            ax=V((random.gauss(0,1),random.gauss(0,1),random.gauss(0,1))).normalized();u=ax.orthogonal().normalized();w=ax.cross(u)
            for c in range(-2,3):h=c*t*2.0;rr=math.sqrt(max(0,r*r-h*h))*(1+.010*q);sweep([ax*h+(u*math.cos(a)+w*math.sin(a))*rr for a in(i/30*2*math.pi for i in range(30))],t,m,5,True)
    return e
def knit(P,m,p=(0,0,0),s=.10,ax=None):
    """돌려 깎은 모양을 한 단씩 뜬다"""
    q=[V((max(.002,r),0,z)) for r,z in P];L=[0]
    for a,b in zip(q,q[1:]):L.append(L[-1]+(b-a).length)
    n=max(2,round(L[-1]/s));Ms=[];k=0
    for i in range(n):
        d=(i+.5)*L[-1]/n
        while k<len(q)-2 and d>L[k+1]:k+=1
        c=q[k].lerp(q[k+1],(d-L[k])/max(1e-6,L[k+1]-L[k]));tg=(q[k+1]-q[k]).normalized();cn=max(4,round(2*math.pi*c.x/s))
        for a in range(cn):
            w=(a+(i%2)*.5)/cn*2*math.pi
            for e in(-1,1):Ms.append(Matrix.Rotation(w+e*.23*2*math.pi/cn,4,'Z')@frm(c,(tg.x,e*.42,tg.z),(-tg.z,0,tg.x),(s*.26,s*.30,s*.62)))
    with at(*p) as e:
        many(Ms,m,sph(7,5));lathe0([(max(.001,r-s*.10),z) for r,z in P],m,(0,0,0),28)
    if ax is not None:e.rotation_euler=V(ax).to_track_quat('Z','Y').to_euler()
    return e
def lathe(P,m='maple',p=(0,0,0),n=40,ax=None):
    R_=max(r for r,z in P)
    if R_<.11 or m in SM or n<9:return lathe0(P,m,p,n,ax)
    return knit(P,m,p,max(.06,min(.105,R_*.26)),ax)
def disc(z1,z0,r,m,p=(0,0)):
    """실을 돌돌 말아 붙인 받침"""
    if r<.12:return lathe0([(r*.9,z0),(r,(z0+z1)/2),(r*.9,z1)],m,(*p,0),24)
    t=min(.055,max(.022,(z1-z0)*.5));lathe0([(r-t,z0),(r-t,z1-t*.6)],m,(*p,0),44);k=max(1,round((z1-z0)/(t*2)))
    for i in range(k):rope([(p[0]+(r-t*.6)*x,p[1]+(r-t*.6)*y,z0+(i+.5)*(z1-z0)/k) for x,y in circ(1,40)],t,m,cyc=True)
    c=r-t*2
    while c>t:sweep([(p[0]+c*x,p[1]+c*y,z1-t*.62) for x,y in circ(1,max(10,int(c*44)))],t*.85,m,6,True);c-=t*1.6
def bead(z1,z0,r,m,p=(0,0),fat=.5):h=z1-z0;t=h*.5;lathe0([(r-t,z0),(r-t,z1)],m,(*p,0),30);return rope([(p[0]+(r-t*.8)*x,p[1]+(r-t*.8)*y,(z0+z1)/2) for x,y in circ(1,36)],t*1.02,m,cyc=True) if r>.10 else ball0(*p,(z0+z1)/2,r,m,(1,1,min(1,h/r/2)),14)
def vase(z1,z0,rs,m,p=(0,0),n=26):
    k=len(rs)-1;P=[]
    for i in range(n+1):
        t=i/n*k;a=min(k-1,int(t));u=t-a;g=lambda q:rs[max(0,min(k,q))];p0,p1,p2,p3=g(a-1),g(a),g(a+1),g(a+2);P.append((max(.004,.5*(2*p1+(p2-p0)*u+(2*p0-5*p1+4*p2-p3)*u*u+(3*p1-p0-3*p2+p3)*u**3)),z1-(z1-z0)*i/n))
    return lathe(P[::-1],m,(*p,0),40)
def ext(P,t,m='maple',o=(0,0,0),f='l',holes=(),bev=.02,ax=0):
    n=ext0(P,t,m,o,f,holes,bev,ax);w=max(a for a,b in P)-min(a for a,b in P)
    if w>.26 and m not in SM and t>.02:
        for Q in(P,*holes):
            O=V(o);r=min(.022,w*.05);X=[O+(V((a,-t,b)) if f=='l' else V((t,a,b)) if f=='r' else V((a,b,t))) for a,b in Q];rope(X,r,m,cyc=True)
    return n
def tube(P,r,m='maple',cyc=False):return rope(P,r*1.1,m,cyc=cyc) if r>.016 and m not in SM else tube0(P,r,m,cyc)
def win(u,z,w=.30,h=.42,pl=0,f='l',fr='cream',top=True,sill=True,lit='lit'):
    pl=abs(pl);A=arch(w,h) if top else rect(w,h);ext0(A,.03,'lit',face(f,pl,u,z,.0),f,bev=0);Q=arch(w+.05,h+.03,10) if top else rect(w+.05,h+.03);rope([face(f,pl,u+a,z+b,.035) for a,b in Q],.034,'cream',cyc=True);rope([face(f,pl,u,z,.04),face(f,pl,u,z+h,.04)],.016,'cream');rope([face(f,pl,u-w/2,z+h*.5,.04),face(f,pl,u+w/2,z+h*.5,.04)],.016,'cream')
def door(u,z,w=.36,h=.66,pl=0,f='l',m='rose',fr='cream'):
    pl=abs(pl);m='rose' if m=='green' else m;ext0(arch(w,h),.03,m,face(f,pl,u,z),f,bev=0);stitches(face(f,pl,u,z+h*.42,.03),(1,0,0) if f=='l' else(0,1,0),(0,0,1),nrm[f],w*.94,h*.80,m,.075);Q=arch(w+.07,h+.05,12);rope([face(f,pl,u+a,z+b,.04) for a,b in Q[1:]+Q[:1]],.046,'cream');ball0(*face(f,pl,u+w*.28,z+h*.45,.06),.032,'yellow')
def shells(fn,rows,cols,m,ms=None,cu=False,sz=1):
    """조개무늬로 겹친 지붕. fn(u,v) → (자리, 바깥, 아래쪽 방향, 한 조개 너비). v=0이 처마"""
    for r in range(rows):
        A={}
        c=cols(r) if callable(cols) else cols
        for i in range(c+(0 if cu else r%2)):
            u=(i+(.5 if r%2==0 or cu else 0)+(r%2*.5 if cu else 0))/c
            if not cu:u=min(.985,max(.015,u))
            p,n_,d,w=fn(u%1 if cu else u,r/rows);p,n_,d=V(p),V(n_).normalized(),V(d).normalized();s=n_.cross(d);mm=(ms or(m,))[r%len(ms or(m,))]
            for k in range(-2,3):a=k*.42;q=(d*math.cos(a)+s*math.sin(a));A.setdefault(mm,[]).append(frm(p+q*w*.36+n_*(.030+.012*(2-abs(k))),q+n_*.10,n_,(w*.10*sz,w*.13*sz,w*.40)))
        [many(v,mm,sph(8,6)) for mm,v in A.items()]
def gable(w,d,h,m='green',ov=.13,t=.075,z=0,ridge='x',n=5,ball_=True):
    with at(0,0,z,0 if ridge=='y' else 90):
        W,D_=(w,d) if ridge=='y' else(d,w);a=W/2+ov;b=D_/2+ov;H=h;zz=lambda x:H*(1-abs(x)/(W/2));L=math.hypot(a,H*a/(W/2));rows=max(3,round(L/.19));c=max(3,round(2*b/.24));m2={'green':'maple2','green2':'plum2','red':'orange','yellow':'cream','orange':'yellow','moss':'maple2'}.get(m,m)
        for s in(-1,1):
            nv=V((s*H,0,W/2)).normalized();dn=V((s*W/2,0,-H)).normalized();raw([(0,-b,H),(0,b,H),(s*a,b,zz(a)),(s*a,-b,zz(a))],[(0,1,2,3) if s<0 else(3,2,1,0)],m,so=.05)
            shells(lambda u,v,s=s:(V((s*a*max(.05,.93-v*.93),(2*u-1)*b*.96,zz(a*max(.05,.93-v*.93)))),nv,dn,2*b/c),rows,c,m,(m,m2));shells(lambda u,v,s=s:(V((s*a*.10,(2*u-1)*b*.96,zz(a*.10))),nv,dn,2*b/c),1,c,(m,m2)[rows%2])
        rope([(0,-b-.02,H+.045),(0,b+.02,H+.045)],.055,'cream');ext0([(-W/2,0),(W/2,0),(0,H)],D_*.97,'cream',(0,D_*.485,0),'l',bev=.006)
        if ball_:pom(0,-b-.02,H+.06,.085,'yellow')
def pom(x,y,z,r,m,n=None):
    """방울: 짧은 실을 사방으로 꽂는다"""
    n=n or max(60,int(900*r*3));Ms=[];ball0(x,y,z,r*.72,m)
    for i in range(n):t=math.acos(1-2*(i+.5)/n);a=i*2.39996;d=V((math.sin(t)*math.cos(a),math.sin(t)*math.sin(a),math.cos(t)))+V((j(.18),j(.18),j(.18)));d.normalize();Ms.append(frm(V((x,y,z))+d*r*.74,d,None,(r*.050+.003,r*.050+.003,r*random.uniform(.26,.34))))
    many(Ms,m,sph(5,4))
def cone(R_,h,m='green',z=0,n=4,tip='yellow',ph=45,rows=1,p=(0,0)):
    with at(*p,0):
        L=math.hypot(R_,h);k=max(3,round(L/.17));m2={'green':'maple2','green2':'plum2','red':'orange','yellow':'cream','moss':'leafy','cream':'maple2'}.get(m,m);lathe0([(R_*.96,z-.01),(R_*.96,z+.01),(.02,z+h)],m,(0,0,0),32);nr=V((h,0,R_)).normalized()
        def f(u,v):a=u*2*math.pi;r=R_*(.95-v*.95);R2=Matrix.Rotation(a,3,'Z');return(R2@V((r,0,z+h*(.05+v*.95)-.01)),R2@V((h,0,R_)),R2@V((R_,0,-h)),max(.10,min(.26,2*math.pi*r/max(5,round(2*math.pi*r/.22)))))
        shells(f,k,lambda r:max(5,round(2*math.pi*R_*(.95-r/k*.95)/.22)),m,(m,m2) if rows==1 else(m,),True)
        pom(0,0,z+h+.03,max(.07,R_*.14),tip or 'cream')
def pine(x,y,z,h=1.2,m='green',m2='green2',n=8,rows=3,trunk='beech'):
    with at(x,y,z):rope([(0,0,0),(0,0,h*.32)],h*.055,'beech');cone(h*.30,h*.70,{'green':'plum2','green2':'plum','moss':'rose'}.get(m,m),h*.18,n,'cream',0,3)
def tree(x,y,z,h=1.2,m='green',fruit=None,trunk='beech'):
    """실 주머니가 열린 나무"""
    with at(x,y,z):
        S=[V((p.x*.7071,p.x*.7071,p.z)) for p in spl([(-.10*h,0,0),(-.16*h,0,.30*h),(-.18*h,0,.58*h),(0,.0,.86*h),(.24*h,0,.94*h),(.42*h,0,.80*h)],7)];rope(S,h*.050,'beech');B=spl([S[14],(-.25*h,-.25*h,.72*h),(-.32*h,-.32*h,.64*h)],5);rope(B,h*.030,'beech');m3={'green':'rose','moss':'plum2','yellow':'yellow'}.get(m,m)
        for p,l,s,mm in((S[-1],.06,.15,m3),(S[27],.16,.17,'maple'),(B[-1],.08,.15,'plum2' if m3!='plum2' else 'rose')):q=V(p);e=q-V((0,0,h*(l+s*1.1)));rope([q,q-V((0,0,h*l))],h*.014,'string');lathe([(.01,h*s*1.30),(h*s*.20,h*s*1.05),(h*s*.60,h*s*.45),(h*s*.68,0),(h*s*.50,-h*s*.45),(.01,-h*s*.66)][::-1],mm,tuple(e),22);ball0(*(e+V((h*s*.36,-h*s*.36,-h*s*.05))),h*s*.34,'lit' if fruit is None else fruit,(1,1,1.1),16)
        for i,(t,a) in enumerate(((10,20),(16,200),(20,70),(24,-60),(31,120),(36,10))):leafb(*S[min(len(S)-1,t)],h*.15,a,'leafy',50)
def leafb(x,y,z,h,az=0,m='green',lean=22,w=.42):
    m='leafy' if m in('green','green2') else m
    with at(x,y,z,az,0,lean):ball0(0,0,h*.52,h*.48,m,(.24,w*1.1,1),14);sweep([(.13*h*math.sin(t/8*math.pi)+.006,0,h*(.06+.9*t/8)) for t in range(9)],h*.035,'cream',5)
def tulip(x,y,z,h=.42,m='yellow',lean=0):
    with at(x,y,z,random.uniform(0,60),lean):
        rope([(0,0,0),(0,0,h*.72)],.018,'leafy')
        with at(0,0,h*.80,0,0,20):many([frm((math.cos(a)*h*.15,math.sin(a)*h*.15,0),(0,0,1),(math.cos(a),math.sin(a),0),(h*.17,h*.12,h*.07)) for a in(i*2*math.pi/5 for i in range(5))],m,sph(10,7));ball0(0,0,h*.05,h*.085,'cream' if m!='cream' else 'yellow')
def planter(x,y,z,s=.5,n=2,m='green2',fl='yellow'):
    with at(x,y,z):knit([(s*.38,0),(s*.52,s*.10),(s*.54,s*.38)],'plum2' if m=='green2' else m,(0,0,0),.075);rope([(a*s*.54,b*s*.54,s*.40) for a,b in circ(1,28)],.034,'cream',cyc=True);lathe0([(s*.5,s*.3),(.01,s*.34)],'walnut',(0,0,0),20);[tulip((i-(n-1)/2)*s*.44,(i-(n-1)/2)*s*.2,s*.3,s*1.0,fl,j(6)) for i in range(n)];[leafb(.16*s*math.cos(R(q)),.16*s*math.sin(R(q)),s*.3,s*.6,q,'green',34) for q in(20,110,205,300)]
def base(m='maple2',s=.82,h=.07):
    m={'green':'moss','blue':'moss','beech':'maple2'}.get(m,m);P=rrect(2*s-.06,2*s-.06,.12,4);ext0(P,h-.02,m,(0,0,0),'t',bev=.01);stitches((0,0,h-.015),(1,0,0),(0,1,0),(0,0,1),2*s-.14,2*s-.14,m,.115);rope([(a,b,h*.5) for a,b in P],.040,'cream' if m!='cream' else 'rose',cyc=True);return h
def crate(x,y,z,w,d,h,m='yellow',inside='walnut'):
    with at(x,y,z):
        P=rrect(w,d,min(w,d)*.2,4);k=max(2,round(h/.065));ext0([(a*.94,b*.94) for a,b in P],h*.55,inside,(0,0,.01),'t',bev=0);t=h/k*.52
        for i in range(k):rope([(a,b,(i+.5)*h/k) for a,b in P],t*1.02,m if i<k-1 else 'cream',cyc=True)
def pegs(s=.80,z=0,r=.042,P=None):pass
def house(w,d,h,wall='maple',z=0):box(0,0,z,w,d,h,wall)
def slab(z1=0,t=.34,m='maple',s=.985,r=.05,bev=.035,sm='plum2'):
    W=2*s;box0(0,0,z1-t,W-.05,W-.05,t-.03,sm,.02);stitches((0,0,z1-.032),(1,0,0),(0,1,0),(0,0,1),W-.11,W-.11,m,.130,1.05);rope([(a,b,z1-.036) for a,b in rrect(W-.055,W-.055,.05,3)],.040,'edge',cyc=True);H=t-.10
    for o,U,N in(((0,-W/2+.022,z1-.08-H/2),(1,0,0),(0,-1,0)),((W/2-.022,0,z1-.08-H/2),(0,1,0),(1,0,0))):stitches(o,U,(0,0,1),N,W-.08,H,sm,.115)
    return
def awning(w,d,z,h=.16,ms=('green','cream'),y=0,n=7):
    a=math.atan2(h,d);nv=V((0,-h,d)).normalized();dn=V((0,-d,-h)).normalized();box0(0,y,z,w,d,.03,ms[0],.01,(math.degrees(a),0,0));c=max(4,round(w/.22));shells(lambda u,v:(V(((u-.5)*w*.96,y-d/2+d*(.04+v*.96),z-h/2+h*(.04+v*.96)+.02)),nv,dn,w/c),max(3,round(d/.19)),c,ms[0],(ms[1],ms[0]))
def braid(a,b,N,w,m,r=.045):
    """세 가닥 꽈배기"""
    a,b,N=V(a),V(b),V(N).normalized();T=(b-a).normalized();S=T.cross(N);L=(b-a).length;n=int(L/.030);k=max(1,round(L/(w*3.6)))*2*math.pi/L
    for q in range(3):sweep([a+T*(i/n*L)+S*w*math.sin(i/n*L*k+q*2*math.pi/3)+N*r*.75*math.cos(2*(i/n*L*k+q*2*math.pi/3)) for i in range(n+1)],r,m,7)
def star(p,r,m,N=(1,-1,.2)):
    M=frm(p,N,(0,0,1));many([M@Matrix.Rotation(i*2*math.pi/5,4,'Z')@Matrix.Translation((r*.45,0,0))@Matrix.Diagonal((r*.58,r*.26,r*.22,1)) for i in range(5)],m,sph(10,7))
def niche(u,z,w,h,pl,f,m='plum2'):
    """실로 테를 두른 벽감"""
    ext0(arch(w,h),.012,'deep',face(f,pl,u,z,.0),f,bev=0);Q=arch(w+.04,h+.02,12);[rope([face(f,pl,u+a*k,z+b*k2,.02) for a,b in Q[1:]+Q[:1]],.040,mm) for k,k2,mm in((1,1,'edge'),(1.22,1.09,m))]
def PIECES():
    def top(f):PIECE[f.__name__]=f
    def patch(ms,n,s=1.86,z=-.02):
        a=s/n
        for i in range(n):
            for k in range(n):m=ms(i,k);x,y=(i-(n-1)/2)*a,(k-(n-1)/2)*a;stitches((x,y,z),(1,0,0),(0,1,0),(0,0,1),a*.97,a*.97,m,a/max(2,round(a/.125)),1.1)
    @top
    def top0():slab()
    @top
    def top1():slab(0,.34,'maple');[rope([(x,y,.005) for x,y in P],.034,'edge') for P in([(-.93,0),(.93,0)],[(0,-.93),(0,.93)])]
    @top
    def top2():slab();planter(.44,.44,-.02,.58,2)
    @top
    def top3():
        # 둥근 도일리
        slab();L=(('rose',.13),('cream',.25),('yellow',.37),('plum2',.49),('cream',.61),('rose',.73))
        for m,r in L:n=max(6,round(2*math.pi*r/.13));many([frm((r*math.cos(a),r*math.sin(a),.012),(math.cos(a),math.sin(a),.15),(0,0,1),(.040,.055,.075)) for a in(i/n*2*math.pi for i in range(n))],m,sph(8,6))
        ball0(0,0,.02,.08,'yellow',(1,1,.5))
    @top
    def top4():slab(-.03,.31);patch(lambda i,k:('cream','plum2','rose','yellow','maple')[(i*2+k*3)%5],4,1.84,-.012)
    @top
    def top5():
        box0(0,0,-.34,1.92,1.92,.24,'plum2',.02);[stitches(o,U,(0,0,1),N,1.88,.20,'plum2',.115) for o,U,N in(((0,-.965,-.22),(1,0,0),(0,-1,0)),((.965,0,-.22),(0,1,0),(1,0,0)))]
        for i in range(11):rope([(-.965,-.88+i*.176,-.085),(.965,-.88+i*.176,-.085)],.086,('maple','maple2')[i%2],s=3)
    @top
    def top6():slab();[braid((-.95,y,.0),(.95,y,.0),(0,0,1),.09,m,.045) for y,m in((0,'rose'),(-.28,'cream'),(.28,'cream'))]
    @top
    def top7():
        slab();P=rrect(1.16,1.0,.10,4);ext0(P,.03,'rose',(0,0,-.015),'t',bev=.005);stitches((0,0,.02),(1,0,0),(0,1,0),(0,0,1),1.06,.90,'rose',.11);stitches((0,0,.035),(1,0,0),(0,1,0),(0,0,1),.62,.46,'cream',.11);rope([(a,b,.025) for a,b in P],.040,'yellow',cyc=True);[sweep([(s*.60,y,.02),(s*.74,y+.01,.005)],.016,'cream',5) for s in(-1,1) for y in(-.4+.08*i for i in range(11))]
    def block(w,z1,z0,m='plum',s=.13,t2=True):
        box0(0,0,z0,w-.04,w-.04,z1-z0,m,.03);H=z1-z0;[stitches(o,U,(0,0,1),N,w-.06,H-.03,m,s) for o,U,N in(((0,-w/2+.016,(z0+z1)/2),(1,0,0),(0,-1,0)),((w/2-.016,0,(z0+z1)/2),(0,1,0),(1,0,0)))];[rope([(x,y,z0+.03),(x,y,z1-.02)],.040,'edge' if m=='plum' else 'plum2') for x,y in((-w/2+.02,-w/2+.02),(w/2-.02,-w/2+.02),(w/2-.02,w/2-.02))]
        if t2:[rope([(a,b,z) for a,b in rrect(w-.03,w-.03,.05,2)],.040,'edge',cyc=True) for z in(z0+.03,)]
    def neck(z1,z0,r1,r0,m='plum'):knit([(r0,z0),(r0+.02,z0+(z1-z0)*.3),(r0+(r1-r0)*.45,z0+(z1-z0)*.7),(r1,z1)],m,s=.12)
    @top
    def body0():block(1.84,-.33,-1.06);[niche(u,-.98,.44,.48,.92,f) for f in 'lr' for u in(-.42,.42)];neck(-1.02,-1.58,.80,.37)
    @top
    def body1():
        block(1.72,-.33,-.80,'plum2');[(rod0(V(face(f,.86,u,-.56)),V(face(f,.93,u,-.56)),.095,'cream',rd=.02,n=24),rope([face(f,.86+.06,u+.10*a,-.56+.10*b) for a,b in circ(1,20)],.022,'rose',cyc=True)) for f in 'lr' for u in(-.46,0,.46)];neck(-.78,-1.58,.78,.37,'plum')
        for f,u,l,m in(('l',-.60,.52,'orange'),('l',-.10,.66,'cream'),('r',.15,.5,'maple2'),('r',.62,.62,'yellow')):p=V(face(f,.84,u,-.80));rope([p,p-V((0,0,l-.1))],.016,'string');star(p-V((0,0,l)),.13,m)
    @top
    def body2():
        for z1,z0,r,m in((-.33,-.60,.86,'plum'),(-.58,-.86,.70,'plum2'),(-.84,-1.12,.56,'rose')):lathe0([(r-.06,z0),(r-.06,z1)],m,(0,0,0),44);coil(z0+.04,z1-.03,r-.05,r-.05,m,.046,.1)
        neck(-1.08,-1.58,.50,.37)
    @top
    def body3():
        block(1.76,-.33,-1.42,'plum2');[win(u,-1.20,.34,.56,.88,f) for f in 'lr' for u in(-.42,.42)];[rope([(a,b,-.42) for a,b in rrect(1.76,1.76,.05,2)],.05,'cream',cyc=True)];knit([(.38,-1.58),(.44,-1.40)],'plum',s=.1)
    def col_(z,h,a='edge',b='plum',t=0):
        w=.75;box0(0,0,z-h,w-.05,w-.05,h,b,.03)
        for c,U,N in(((0,-w/2+.02,0),(1,0,0),(0,-1,0)),((w/2-.02,0,0),(0,1,0),(1,0,0))):
            c,U,N=V(c),V(U),V(N);braid(c+V((0,0,z-h))+N*.02,c+V((0,0,z))+N*.02,N,.150,a,.058);[stitches(c+U*s*.285+V((0,0,z-h/2)),U,(0,0,1),N,.11,h,b,.10) for s in(-1,1)]
        [rope([(x,y,z-h),(x,y,z)],.040,'plum2') for x,y in((-w/2+.02,-w/2+.02),(w/2-.02,-w/2+.02),(w/2-.02,w/2-.02))]
    @top
    def leg():col_(0,2.0)
    @top
    def leg1():col_(0,2.0,'rose','plum');rope([(a,b,-.05) for a,b in rrect(.80,.80,.08,2)],.05,'cream',cyc=True)
    @top
    def leg2():col_(0,2.0,'plum2','plum');[rope([(a,b,-1.0+q*.08) for a,b in rrect(.80,.80,.08,2)],.042,'maple2',cyc=True) for q in(0,1)]
    @top
    def under0():rope([(a,b,-1.60) for a,b in rrect(.84,.84,.08,2)],.055,'cream',cyc=True);col_(-1.55,2.15)
    @top
    def under1():
        # 술
        ball(0,0,-1.72,.36,'plum2',(1,1,.7));[rope([(a*.27,b*.27,-1.98+q*.07) for a,b in circ(1,26)],.045,'yellow',cyc=True) for q in(0,1)];random.seed(2)
        for i in range(46):a=i*2.4;r=.27*math.sqrt(i/46);l=random.uniform(.85,1.05);sweep([(r*math.cos(a)*(1+.5*t),r*math.sin(a)*(1+.5*t),-1.98-l*t) for t in(0,.2,.5,.8,1)],.030,('plum2','edge','rose')[i%3],5)
    @top
    def under2():
        # 커다란 실패에 매단 별
        disc(-1.55,-1.68,.44,'cream');rod0((0,0,-1.68),(0,0,-2.32),.24,'rose');coil(-2.28,-1.72,.28,.28,'rose',.045,.4);disc(-2.30,-2.42,.40,'cream');[(rope([(x,y,-2.42),(x,y,-2.42-l)],.018,'string'),star((x,y,-2.52-l),.16,m)) for x,y,l,m in((0,-.1,.72,'yellow'),(-.24,-.1,.34,'orange'),(.20,.06,.42,'maple2'))]
    def stair_(dx,dy,k):
        N=8;L=1.6;s=.2465;W=1.36
        with at(0,0,0,{(1,0):0,(0,1):90,(-1,0):180,(0,-1):270}[(dx,dy)]):
            P=[(-.985,-.33)]
            for i in range(N):P+=[(-.985+i*s,(i+1)*.2-.05),(-.985+(i+1)*s,(i+1)*.2-.05)]
            P+=[(.985,1.20),(.84,1.14),(-.74,-.33)];ext0(P,W,'plum',(0,W/2,0),'l',bev=.01);A=V((-.985,0,-.10));B=V((.985,0,1.50));T=(B-A).normalized()
            for e,n_ in((-W/2,-1),(W/2,1)):
                for q in range(4):c=(A+B)/2+V((0,e-n_*.01,-.02-.10*q+.03));stitches(c,T,V((-T.z,0,T.x)),(0,n_,0),2.30-.1*q,.10,'plum' if q%2 else 'plum2',.115)
            for i in range(N):
                x=-.985+i*s;z=(i+1)*.2;ms=('maple','maple2') if k==2 else('maple','maple')
                for q in range(3):rope([(x+.045+q*.082,-W/2+.01,z-.045),(x+.045+q*.082,W/2-.01,z-.045)],.046,ms[i%2])
                rope([(x+.018,-W/2+.01,z-.125),(x+.018,W/2-.01,z-.125)],.042,'cream' if k!=2 else ms[i%2])
            if k==1:
                for e in(-W/2+.06,W/2-.06):[(rope([(-.862+i*s,e,(i+1)*.2-.05),(-.862+i*s,e,(i+1)*.2+.46)],.032,'beech'),pom(-.862+i*s,e,(i+1)*.2+.50,.075,'yellow',90)) for i in(0,3,6)];rope([(-.862+i*s*.5,e,(i*.5+1)*.2+.38-.05*abs(math.sin(i/6*math.pi))) for i in range(13)],.024,'rose')
    def bridge_(ax,k):
        with at(0,0,0,0 if ax=='x' else 90):
            sag=(0,.10,0,.05)[k];f=lambda u:-sag*math.cos(u*1.5)
            for i in range(21):u=-.94+i*.094;rope([(u,-.62,f(u)-.048),(u,.62,f(u)-.048)],.048,('maple','maple','maple2')[i%3] if k!=3 else('cream','rose','yellow','plum2')[i%4])
            for e in(-.64,.64):rope([(-.98+i*.098,e,f(-.98+i*.098)-.02) for i in range(21)],.055,'edge')
            if k==0:
                for e in(-.5,.5):
                    for r in(.0,.10,.20):rope([(-(.72+r)*math.cos(t/20*math.pi),e,-1.0+(.62+r)*math.sin(t/20*math.pi)) for t in range(21)],.055,('edge','plum2','plum')[int(r*10)])
                box0(0,0,-.16,1.94,1.16,.06,'plum',.01)
            else:
                for e in(-.60,.60):
                    for u in(-.88,-.29,.29,.88):rope([(u,e,f(u)-.08),(u,e,f(u)+.48)],.032,'beech');ball0(u,e,f(u)+.51,.055,('yellow','rose')[k%2])
                    for z in((.42,.24) if k==2 else(.42,)):rope([(-.88+i*.088,e,f(-.88+i*.088)+z-.05*abs(math.sin(i/20*3*math.pi))) for i in range(21)],.022,'cream')
                    if k==1:[star((u,e-.02,f(u)+.20),.085,('orange','yellow','maple2')[q]) for q,u in enumerate((-.58,0,.58))]
    for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
        for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
    for a_ in 'xz':
        for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
    def tower_(t,k):
        m=('maple','plum2','rose')[k]
        if t=='sq':block(1.40,1.38,0,m,.125);stitches((0,0,1.37),(1,0,0),(0,1,0),(0,0,1),1.30,1.30,m,.13);q=.70;[rope([(a,b,z) for a,b in rrect(1.42,1.42,.06,2)],.05,'cream',cyc=True) for z in(.05,1.36)]
        elif t=='cy':
            lathe0([(.64,0),(.64,1.37)],m,(0,0,0),44);coil(.05,1.33,.67,.67,m,.046,.15);q=.70;[rope([(a*.69,b*.69,z) for a,b in circ(1,44)],.07,'cream',cyc=True) for z in(.06,1.34)];disc(1.40,1.34,.66,m)
        else:
            knit([(.66,0),(.72,.3),(.72,1.0),(.66,1.36)],m,s=.12);q=.775;[rope([(a*.69,b*.69,z) for a,b in circ(1,44)],.06,'yellow',cyc=True) for z in(.06,1.35)];disc(1.40,1.34,.64,m)
        for f in 'lr':door(0,.06,.38,.74,q) if k==0 and f=='l' else win(0,.44,.32,.46,q,f)
    for t_ in('sq','cy','oc'):
        for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
    def needle(a,b,m='maple'):a,b=V(a),V(b);rope([a,b],.032,m);ball(*b,.085,'rose')
    def rwin(az,el,r,R_,c):
        d=V((math.cos(R(az))*math.cos(R(el)),math.sin(R(az))*math.cos(R(el)),math.sin(R(el))));M=frm(V(c)+d*(R_+.045),d,(0,0,1));many([M@Matrix.Diagonal((r,r,.05,1))],'lit',sph(20,10));rope([M@V((r*1.05*a,r*1.05*b,.04)) for a,b in circ(1,26)],.034,'yellow',cyc=True);[rope([M@V((-r*a,-r*b,.055)),M@V((r*a,r*b,.055))],.014,'cream') for a,b in((1,0),(0,1))]
    def ballhouse(s=1,m='rose',nd=True):
        with at(0,0,0,0,0,0,s):
            c=(0,.06,.62);ball(*c,.62,m);random.seed(5)
            A=arch(.30,.46,12);ext0(A,.36,'lit',(0,-.28,.04),'l',bev=0);Q=arch(.38,.51,14);[rope([(a*k,-.60-y,.04+b*(1 if k==1 else 1.05)) for a,b in Q[1:]+Q[:1]],.060,'cream') for k,y in((1,.06),(1.24,-.02))];ext0([(.02,0),(.14,0),(.14,.38),(.02,.44)],.04,'beech',(.02,-.60,.05),'l',bev=.008);disc(.075,.03,.20,'plum2',(0,-.78)) if 0 else None
            rwin(-15,18,.13,.61,c);rwin(-118,32,.12,.61,c)
            if nd:needle((.02,.10,1.10),(-.16,.20,1.66));needle((.12,.06,1.10),(.24,.20,1.64))
    @top
    def i_house():base();ballhouse(1.0)
    @top
    def i_mhouse():
        # 털모자 집
        base('moss');lathe0([(.54,.05),(.54,.60)],'cream',(0,0,0),40);knit([(.56,.05),(.58,.30),(.56,.62)],'cream',s=.11);door(-.05,.05,.28,.46,.58)
        with at(0,0,0,70):win(0,.24,.20,.24,.57)
        hat(.62,.56,'plum2','rose')
    def hat(R_,z,m,m2,pm='cream'):
        [rope([(a*(R_+.03),b*(R_+.03),z+.06+q*.095) for a,b in circ(1,44)],.062,m2,cyc=True) for q in(0,1)];knit([((R_)*math.cos(t/12*math.pi/2)**.85+.004,z+.20+R_*.86*math.sin(t/12*math.pi/2)) for t in range(13)],m,s=.11);pom(0,0,z+.26+R_*.90,R_*.27,pm)
    @top
    def i_o_shelter():base('green',.80);ballhouse(1.03,'plum2',False);hat_=0;pom(0,.06,1.30,.16,'yellow')
    @top
    def rf_dome():hat(.76,0,'rose','cream','yellow')
    @top
    def rf_wood():disc(.08,0,.80,'moss');pine(-.28,.26,.08,1.5);pine(.40,.12,.08,1.1,'moss');pine(-.02,-.42,.08,.8,'green2');tulip(.5,-.46,.08,.34,'yellow')
    @top
    def i_wheel():
        # 물레의 몸통
        box(.06,0,0,1.44,.46,.08,'beech')
        for y in(-.24,.24):
            for e in(-1,1):rope([(e*.46-.02,y,.06),(e*.04,y*.9,1.28)],.050,'beech')
        rope([(0,-.32,1.28),(0,.32,1.28)],.050,'cream');rope([(.30,-.30,.40),(.80,-.30,.56)],.040,'beech');[rope([(x,-.30,.06),(x,-.30,h)],.036,'beech') for x,h in((.42,.48),(.74,.56))];rod0((.52,-.30,.70),(.86,-.30,.78),.07,'cream');e=at(.52,-.30,.70);g=e.__enter__();coil(.02,.32,.10,.10,'string',.026,.4);e.__exit__();g.rotation_euler=(V((.34,0,.08))).to_track_quat('Z','Y').to_euler();box(-.10,-.52,.02,.42,.20,.05,'beech');rope([(.02,-.50,.10),(.16,-.36,.56)],.018,'string')
    def wheelspin():
        for r,m,t in((.80,'rose',.062),(.71,'maple2',.048),(.885,'plum2',.040)):rope([(r*a,0,r*b) for a,b in circ(1,64)],t,m,cyc=True)
        for i in range(12):a=i/12*2*math.pi;rope([(.16*math.cos(a),0,.16*math.sin(a)),(.70*math.cos(a),0,.70*math.sin(a))],.026,'cream')
        with at(0,0,0,0,90):disc(.10,-.10,.19,'rose');ball0(0,0,.12,.08,'yellow')
    spin('wheel',12,30,'z',wheelspin)
    @top
    def i_o_loom():
        base('maple2',.80);P=spl([(-.56,.16,.05),(-.58,.16,.80),(-.40,.16,1.26),(0,.16,1.44),(.40,.16,1.26),(.58,.16,.80),(.56,.16,.05)],8);rope(P,.066,'beech');[box(s*.57,.10,.05,.14,.62,.09,'beech') for s in(-1,1)]
        for z in(.46,1.04):rope([(-.66,.10,z),(.66,.10,z)],.046,'maple');[ball0(s*.68,.10,z,.065,'yellow') for s in(-1,1)]
        for i in range(13):x=-.42+i*.07;sweep([(x,.10,.50),(x,.10,1.06)],.013,'string' if i<9 else 'moss',5)
        for r,m in enumerate(('cream','orange','plum2')):shells(lambda u,v,r=r:(V(((u-.5)*.86,.04-.02*r,.52-.14*r)),(0,-1,.1),(0,0,-1),.22),1,4,m,(m,),sz=1.15)
        ball(.42,-.52,.20,.15,'rose');ball(.14,-.60,.15,.10,'yellow')
    @top
    def i_well():
        disc(.12,0,.66,'maple');rod0((0,0,.08),(0,0,.56),.50,'green',n=40);random.seed(1)
        for q in range(3):
            for d in(-1,1):
                for c in range(4):ph=q*2.1+c*.10;sweep([(.52*math.cos(t/30*2*math.pi),.52*math.sin(t/30*2*math.pi),.34+d*.15*math.sin(t/30*2*math.pi+ph)) for t in range(30)],.030,('plum2','green')[c%2],5,True)
        disc(.66,.55,.64,'maple') if 0 else [rope([(a*r,b*r,.60) for a,b in circ(1,44)],t,'maple',cyc=True) for r,t in((.57,.085),)];rod0((0,0,.50),(0,0,.60),.50,'water',rd=.004,n=40);[sweep([(r*a,r*b,.604) for a,b in circ(1,30)],.010,'cream',5,True) for r in(.14,.27,.40)]
        C=spl([(.42,.40,.10),(.46,.44,.70),(.42,.40,1.20),(.26,.24,1.50),(.08,.06,1.56),(.0,-.06,1.44),(.07,-.04,1.38)],7);rope(C,.060,'rose','cream');rope([(.0,-.04,1.42),(0,-.04,1.16)],.018,'string');[rope([(0,-.04,1.16),(s*.11,-.04,1.0)],.014,'string') for s in(-1,1)];knit([(.08,.80),(.12,.98)],'maple',(0,-.04,0),.055);rope([(a*.125,b*.125-.04,1.0) for a,b in circ(1,20)],.024,'cream',cyc=True);rod0((0,-.10,.80),(0,-.12,.60),.028,'water')
    def pouch(x,y,z,s,m):
        with at(x,y,z):lathe([(.01,-s*.70),(s*.48,-s*.52),(s*.66,-s*.08),(s*.56,s*.38),(s*.22,s*.92),(.03,s*1.25)],m,(0,0,0),24);M=frm((s*.40,-s*.40,-s*.02),(1,-1,.12),(0,0,1));many([M@Matrix.Diagonal((s*.34,s*.26,.05,1))],'deep',sph(18,8));rope([M@V((s*.36*a,s*.28*b,.045)) for a,b in circ(1,22)],s*.095,m,cyc=True);many([M@Matrix.Translation((-.10*s+c*.20*s,e*.11*s,.06))@Matrix.Rotation(e*.7,4,'Z')@Matrix.Diagonal((s*.14,s*.065,.03,1)) for c in(0,1) for e in(-1,1)],'yellow',sph(8,6))
    @top
    def d_wood():
        disc(.10,0,.30,'rose',(-.42,-.42));S=[V((p.x*.7071,p.x*.7071,p.z)) for p in spl([(-.60,0,.06),(-.70,0,.60),(-.56,0,1.14),(-.10,0,1.50),(.36,0,1.46),(.66,0,1.20)],9)];rope(S,.078,'maple');B=spl([S[16],(-.46,-.44,1.5),(-.30,-.28,1.80)],5);rope(B,.040,'maple')
        for p,l,s,m in((S[-1],.10,.22,'cream'),(S[30],.26,.34,'rose'),(S[21],.58,.27,'maple')):q=V(p);rope([q,q-V((0,0,l))],.018,'string');pouch(q.x,q.y,q.z-l-s*1.2,s,m)
        for t,a in((8,200),(12,20),(18,180),(22,60),(26,230),(38,40),(42,200)):leafb(*S[t],.22,a,'leafy',55)
        [leafb(*B[t],.20,a,'leafy',40) for t,a in((4,30),(7,210),(10,80))]
    @top
    def i_belfry():
        # 실패를 쌓은 탑
        base('moss',.66)
        for i,(r,h,m) in enumerate(((.46,.40,'rose'),(.38,.36,'plum2'))):z=.06+i*.52;disc(z+.08,z,r+.10,'cream');rod0((0,0,z+.08),(0,0,z+h+.04),r*.86,m,n=32);coil(z+.11,z+h+.02,r*.90,r*.90,m,.036,.4);disc(z+h+.10,z+h+.02,r+.09,'cream')
        door(0,.14,.24,.32,.44);win(0,.68,.18,.22,.37,'r');[rope([(a*.26,b*.26,1.06),(a*.26,b*.26,1.34)],.036,'beech') for a in(-1,1) for b in(-1,1)];lathe0([(.16,1.08),(.17,1.10),(.11,1.22),(.07,1.30),(.002,1.32)],'yellow',(0,0,0),26);cone(.50,.44,'rose',1.34)
    @top
    def i_fount():disc(.14,0,.72,'maple');[rope([(a*.64,b*.64,.20) for a,b in circ(1,48)],.075,'rose',cyc=True)];rod0((0,0,.10),(0,0,.19),.58,'water',rd=.004,n=44);rod0((0,0,.1),(0,0,.66),.13,'plum2');coil(.20,.64,.15,.15,'plum2',.036,.3);disc(.74,.64,.36,'cream');rope([(a*.34,b*.34,.77) for a,b in circ(1,34)],.045,'rose',cyc=True);rod0((0,0,.70),(0,0,.765),.30,'water',rd=.004,n=36)
    @top
    def i_lamp():
        with at(-.68,.68):disc(.06,0,.14,'rose');C=spl([(0,0,.04),(0,0,.8),(.0,0,1.20),(.05,.05,1.34),(.14,.14,1.30),(.17,.17,1.20)],6);rope(C,.034,'maple');ball0(.17,.17,1.06,.12,'bulb');knit([(.16,1.08),(.12,1.18),(.03,1.24)],'plum2',(.17,.17,0),.06)
    def envk():
        knit([(.02,-.72)]+[(.66*math.sin(math.pi*(1-t/16*.94))**.9,-.70*math.cos(t/16*math.pi)) for t in range(1,16)]+[(.02,.71)],'rose',s=.125);[rope([(.66*math.sin(t/20*math.pi)*math.cos(a)*1.02,.66*math.sin(t/20*math.pi)*math.sin(a)*1.02,-.70*math.cos(t/20*math.pi)) for t in range(1,20)],.032,'cream') for a in(i*math.pi/3 for i in range(6))];pom(0,0,.74,.12,'yellow');rope([(a*.22,b*.22,-.68) for a,b in circ(1,24)],.05,'yellow',cyc=True)
    spin('balloon',10,60,'y',envk)
    def rocks(n):
        # 돌 대신 굵은 실뭉치
        for i,(x,z,w,h) in enumerate(((-.35,-.35,.7,.95),(.3,-.42,.62,.6),(-.45,.3,.5,.42),(.1,.05,.4,.3),(.5,.45,.26,.24),(.1,.55,.26,.2))[:n]):
            r=w*.52;ball(x,-z,.07+r*.9,r,('maple2','cream','plum2')[i%3],(1,1,.9));h>.9 and ball(x+.04,-z-.02,.07+r*2.2,r*.62,'maple')
    for n_ in range(1,7):PIECE[f'k_quarry_{n_}']=(lambda n=n_:rocks(n))
