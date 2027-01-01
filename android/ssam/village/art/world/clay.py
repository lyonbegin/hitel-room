# 점토 마을: 통통하게 주무른 덩이를 쌓는다. 모서리가 크고 둥글며 손자국이 남는다
PAL=dict(maple='#f5cfae',maple2='#eeb3a4',beech='#a8684c',walnut='#8a5240',cream='#fbe3c0',white='#fff0dc',green='#8ba666',green2='#6d8c52',moss='#a9bb78',yellow='#f6cd6e',yellow2='#e9b04c',orange='#ef9566',red='#e07868',blue='#a99ad0',dark='#6a4450',page='#fff0d8')
LIGHT=dict(sun=3.3,col='#ffe9d8',sky='#f6dfe0',amb=.62,ang=20)
def claymat(n,c,side=None):
    q=Nd(n);a=q.noise(3,3);f=q.wave(20,3.0,'Z',k='RINGS',sq=(1,1,1.5),det=1,dsc=.8);l=q.noise(7,2);col_=c
    if side:col_=q.mix(q.rng(q.nz(),.35,.75,0,1),side,c)
    col_=q.hsv(col_,q.math('MULTIPLY',q.rng(a,.3,.7,.93,1.05),q.rng(q.rnd,0,1,.96,1.03)),q.rng(a,.3,.7,1.08,.96));col_=q.mix(q.rng(q.ao(.16),.3,.95,.42,0),col_,'#8a4460');q.set(Base_Color=col_,Roughness=.72,Specular_IOR_Level=.22,Subsurface_Weight=.10,Subsurface_Scale=.05,Normal=q.bump(f,.10,.012,q.bump(l,.35,.03)))
def wood(n,c,*a):claymat(n,c)
def mats():
    claymat('slab','#f9d6b2','#e9a6a0');claymat('rose','#e99a94');claymat('pink','#efb0a6');claymat('lilac','#b5a0d0');claymat('butter','#f7d9a4');plain('water','#b9b6ee',.12);claymat('string','#e9c9a0');claymat('brass','#f0c060')
    plain('glasst','#ffe9f2',.06);b=MT['glasst'].node_tree.nodes['Principled BSDF'];b.inputs['Alpha'].default_value=.22
LUMP=('rose','butter','lilac','pink')
def box(x,y,z,w,d,h,m='maple',bev=.03,rot=None,ax=None):
    k=min(w,d,h)
    if k<.035:return box0(x,y,z,w,d,h,m,k*.45,rot,ax)
    return pillow(x,y,z,w,d,h,m,min(.11,k*.46),min(.02,k*.10),min(.018,k*.10),2.6,res=.20,rot=rot)
def lathe(P,m='maple',p=(0,0,0),n=40,ax=None):
    o=lathe0(P,m,p,n,ax);me=o.data;s=random.uniform(0,50)
    for v in me.vertices:
        r=math.hypot(v.co.x,v.co.y)
        if r>.03:k=1+min(.05,.014/r+.01)*nz3(v.co,3.2/max(.4,r*2),s);v.co.x*=k;v.co.y*=k
    me.set_sharp_from_angle(angle=R(75));return o
def rod(a,b,r,m='maple',r2=None,rd=None,n=None):return rod0(a,b,r*1.08,m,None if r2 is None else r2*1.08,max(rd or 0,r*.75),n)
def ext(P,t,m='maple',o=(0,0,0),f='l',holes=(),bev=.02,ax=0):return ext0(P,t,m,o,f,holes,max(bev*1.6,min(.034,t*.40)) if bev else 0,ax)
def tube(P,r,m='maple',cyc=False):return tube0(P,r*1.15,m,cyc)
def peb(x,y,z1,z0,r,m,e=2.5,sq=(1,1)):
    """눌린 점토 공"""
    h=(z1-z0)/2;n=14;o=lathe([(max(.002,r*(1-abs(1-2*i/n)**e)**(1/2.1)),z0+h*2*(i/n)) for i in range(n+1)],m,(x,y,0),36);o.scale=(*sq,1);return o
def disc(z1,z0,r,m,p=(0,0)):return peb(*p,z1+.02,z0-.02,r*1.03,m,3)
def bead(z1,z0,r,m,p=(0,0),fat=.5):return peb(*p,z1+.02,z0-.02,r*1.03,m,2.2)
def rope(P,r,m,cyc=False):
    """작은 덩이를 이어 붙인 테"""
    L=[0];P=[V(p) for p in P]
    if cyc:P=P+[P[0]]
    for a,b in zip(P,P[1:]):L.append(L[-1]+(b-a).length)
    n=max(2,round(L[-1]/(r*1.7)));k=0
    for i in range(n+(0 if cyc else 1)):
        d=L[-1]*i/n
        while k<len(P)-2 and d>L[k+1]:k+=1
        p=P[k].lerp(P[k+1],(d-L[k])/max(1e-6,L[k+1]-L[k]));t=(P[k+1]-P[k]).normalized();o=ball0(0,0,0,r,m,(1,1,1.08),12);o.location=p;o.rotation_euler=t.to_track_quat('Z','Y').to_euler()
def win(u,z,w=.30,h=.42,pl=0,f='l',fr='cream',top=True,sill=True,lit='lit'):
    pl=abs(pl);A=arch(w,h) if top else rect(w,h);ext0(A,.03,lit,face(f,pl,u,z,.012),f,bev=0);q=(arch(w+.05,h+.03,10) if top else rect(w+.05,h+.03));Q=[face(f,pl,u+a,z+b,.03) for a,b in q];tube0(Q,.034,fr,True);tube0([face(f,pl,u,z,.035),face(f,pl,u,z+h,.035)],.017,fr);tube0([face(f,pl,u-w/2,z+h*.5,.035),face(f,pl,u+w/2,z+h*.5,.035)],.017,fr)
def door(u,z,w=.36,h=.66,pl=0,f='l',m='red',fr='cream'):
    pl=abs(pl);m='red' if m=='green' else m;ext0(arch(w,h),.05,m,face(f,pl,u,z,0),f,bev=.02);[tube0([face(f,pl,u+a*w,z+.05,.052),face(f,pl,u+a*w,z+h*.86,.052)],.007,'walnut') for a in(-.17,.17)];Q=arch(w+.07,h+.05,12);tube0([face(f,pl,u+a,z+b,.03) for a,b in Q[1:]+Q[:1]],.042,fr);q=V(face(f,pl,u+w*.28,z+h*.45,.07));ball0(*q,.034,'yellow')
def gable(w,d,h,m='green',ov=.13,t=.075,z=0,ridge='x',n=5,ball_=True):
    """빵처럼 부푼 지붕. 처마에 덩이 테를 두른다"""
    W,D=w+2*ov,d+2*ov;h*=1.12;rx=ridge=='x'
    def fn(p):
        k=max(0,(p.z+h/2)/h);s=(1-k**1.5)**.62 if k<1 else 0;a=.42 if (W>D*1.05 or not rx) else .10;c=.42 if (D>W*1.05 and not rx) else .10;return V((p.x*(a+(1-a)*s),p.y*(c+(1-c)*s),p.z))
    pillow(0,0,z-.02,W,D,h,m,.10,.03,.014,2.4,fn,.16);rope([(x,y,z+.02) for x,y in rrect(W-.05,D-.05,.14,4)],.055,'pink' if m in('red','orange') else 'cream',True);ball(0,0,z+h+.02,.075,'yellow')
def cone(R_,h,m='green',z=0,n=4,tip='yellow',ph=45,rows=1,p=(0,0)):
    k=max(rows,2);
    for i in range(k):
        t=i/k;r=R_*(1-t*.84);z0=z+h*t*.94;hh=h*(.62 if i<k-1 else .40);lathe([(r*.80,z0-.01),(r*.96,z0),(r,z0+hh*.10),(r*.92,z0+hh*.28),(r*.62,z0+hh*.72),(r*.30,z0+hh),(.002,z0+hh*1.06)],m,(*p,0),30)
    if tip:ball(*p,z+h*1.0,.065,tip)
def pine(x,y,z,h=1.2,m='green',m2='green2',n=8,rows=3,trunk='beech'):
    with at(x,y,z):rod((0,0,0),(0,0,h*.3),h*.065,trunk);[ball(j(h*.02),j(h*.02),h*(.34+i*.22),h*(.27-i*.065),(m,m2)[i%2],(1,1,.82)) for i in range(4)]
def tree(x,y,z,h=1.2,m='green',fruit=None,trunk='beech'):
    with at(x,y,z):
        rod((0,0,0),(0,0,h*.55),h*.085,trunk,h*.06);[ball(a*h,b*h,c*h,r*h,m) for a,b,c,r in((0,0,.72,.25),(.19,-.10,.60,.18),(-.19,-.06,.62,.19),(.04,.19,.66,.20),(.02,-.20,.64,.17),(.0,.0,.88,.18))]
        if fruit:[ball(a*h,b*h,c*h,h*.062,fruit) for a,b,c in((.10,-.33,.72),(.34,-.10,.66),(-.16,-.26,.66),(.20,-.14,.84),(-.02,-.24,.52))]
def leafb(x,y,z,h,az=0,m='green',lean=22,w=.42):
    with at(x,y,z,az,0,lean):ball(0,0,h*.5,h*.5,m,(.36,w*1.05,1))
def tulip(x,y,z,h=.42,m='yellow',lean=0):
    with at(x,y,z,0,lean):
        rod0((0,0,0),(0,0,h*.72),.026,'green2');[ball(h*.17*math.cos(R(a)),h*.17*math.sin(R(a)),h*.80,h*.13,m) for a in range(0,360,72)];ball(.02,-.02,h*.88,h*.10,'yellow' if m!='yellow' else 'cream')
def tuft(x,y,z=0,s=.3):[leafb(x+.05*math.cos(R(a)),y+.05*math.sin(R(a)),z,s*(1 if a else 1.15),a,('green','green2')[a%2],30 if a else 0,.5) for a in(0,45,135,225,315)]
def planter(x,y,z,s=.5,n=2,m='green2',fl='yellow'):
    with at(x,y,z):
        lathe([(s*.40,0),(s*.56,s*.14),(s*.58,s*.34),(s*.50,s*.42),(s*.44,s*.34)],'blue' if m=='green2' else m,(0,0,0),36);disc(s*.36,s*.18,s*.46,'walnut');[tulip((i-(n-1)/2)*s*.42,(i-(n-1)/2)*s*.2,s*.3,s*1.0,fl,j(6)) for i in range(n)];[leafb(.16*s*math.cos(R(q)),.16*s*math.sin(R(q)),s*.3,s*.62,q,lean=34) for q in(20,110,205,300)]
def base(m='maple2',s=.82,h=.07):pillow(0,0,-.01,2*s,2*s,h+.03,m,.05,.0,.02,1.6,lambda p:V((p.x*(1-.10*abs(p.y/s)**3),p.y*(1-.10*abs(p.x/s)**3),p.z)),.16);return h
def knob(p,r,m='yellow',f='l'):p=V(p);ball(*(p+nrm[f]*r*.8),r*1.15,m)
def pegs(s=.80,z=0,r=.042,P=None):pass
def slab(z1=0,t=.34,m='maple',s=.985,r=.05,bev=.035):pillow(0,0,z1-t,2*s+.005,2*s+.005,t,'slab',.095,.012,.016,1.7,res=.16)
def tower_(t,k):
    m=('maple','cream','lilac')[k]
    if t=='sq':pillow(0,0,0,1.44,1.44,1.36,m,.20,.03,.03,1.6,res=.16);q=.735
    else:lathe([(.60,0),(.70,.05),(.74,.30),(.75,.70),(.73,1.10),(.66,1.33),(.50,1.36)],m,(0,0,0),48 if t=='cy' else 9);q=.745 if t=='cy' else .70
    P=rrect(1.50,1.50,.22,5) if t=='sq' else circ(.72,40);rope([(x,y,.06) for x,y in P],.10,('lilac','rose','butter')[k],True);rope([(x,y,1.34) for x,y in P],.085,('butter','yellow','rose')[k],True)
    for a,(f,g_) in enumerate((('l',0),('r',0))):
        if k==0 and a==0:door(0,.08,.38,.74,q)
        elif k==1 and t=='sq':[win(u,.42,.25,.46,q,f) for u in(-.30,.30)]
        else:win(0,.44,.32,.46,q,f)
def PIECES():
    def top(f):PIECE[f.__name__]=f
    @top
    def top0():slab()
    @top
    def top1():[pillow(a*.494,b*.494,-.34,.985,.985,.34,'slab',.085,.014,.014,2,res=.18) for a in(-1,1) for b in(-1,1)]
    @top
    def top2():slab();tuft(.50,.50,0,.36);tulip(.36,.66,0,.40,'red');tulip(.70,.36,0,.34,'yellow')
    @top
    def top3():
        slab(-.03,.31)
        for i in range(4):
            with at(0,0,0,45+i*90):o=ball(.40,0,-.02,.33,('red','cream')[i%2],(1,.82,.20))
        for i in range(4):
            with at(0,0,0,i*90):ball(.56,0,-.025,.20,('butter','pink')[i%2],(1,.8,.26))
        ball(0,0,0,.19,'yellow',(1,1,.36))
    @top
    def top4():
        slab(-.05,.29)
        for i in range(3):
            for k in range(3):pillow(-.63+i*.63,-.63+k*.63,-.10,.59,.59,.11,('butter','rose','cream','lilac')[(i+k*2)%4],.05,.01,.01,2,res=.2)
    @top
    def top5():
        slab(-.10,.24);[rod((-.96,-.80+i*.32,-.10),(.96,-.80+i*.32,-.10),.145,('maple','butter')[i%2],rd=.1) for i in range(6)]
    @top
    def top6():slab();[peb(x,y,.045,-.02,r,LUMP[i%4],2.4) for i,(x,y,r) in enumerate(((-.78,-.1,.20),(-.40,.12,.23),(0,-.06,.25),(.42,.10,.22),(.80,-.08,.19),(-.2,.5,.12),(.3,-.48,.13)))]
    @top
    def top7():
        slab();P=[];
        for i in range(90):t=i/89;a=t*3.1*2*math.pi;r=.06+.60*t;P.append((r*math.cos(a),r*math.sin(a),.02))
        tube0(P,.095,'lilac');ball(.0,0,.06,.10,'yellow',(1,1,.6))
    def cluster(L):
        for i,(x,y,z1,z0,r) in enumerate(L):peb(x,y,z1+.03,z0-.05,r*1.13,LUMP[(i*3+i//4)%4],2.5)
    @top
    def body0():cluster([(-.48,-.48,-.28,-.78,.46),(.48,-.48,-.30,-.80,.47),(.48,.48,-.28,-.78,.46),(-.48,.48,-.3,-.76,.44),(0,-.62,-.32,-.72,.36),(.62,0,-.30,-.74,.37),(-.20,-.36,-.66,-1.10,.40),(.36,-.20,-.68,-1.12,.42),(.0,.30,-.66,-1.08,.44),(.03,-.02,-1.0,-1.36,.47),(0,0,-1.28,-1.60,.41)])
    @top
    def body1():cluster([(-.55,-.60,-.30,-.68,.36),(0,-.64,-.30,-.72,.38),(.56,-.58,-.30,-.70,.38),(.64,0,-.30,-.70,.37),(.58,.56,-.30,-.68,.37),(-.28,-.44,-.58,-1.0,.40),(.30,-.38,-.60,-1.02,.40),(.46,.24,-.58,-1.0,.38),(-.3,.2,-.5,-1.0,.44),(-.06,-.14,-.92,-1.32,.44),(.18,.10,-.92,-1.30,.42),(0,0,-1.24,-1.60,.41)])
    @top
    def body2():cluster([(-.36,-.40,-.30,-.86,.56),(.44,-.36,-.30,-.84,.54),(.30,.42,-.30,-.84,.52),(-.4,.4,-.3,-.8,.5),(0,-.06,-.74,-1.22,.58),(.06,0,-1.12,-1.60,.44)])
    @top
    def body3():
        # 불 켜진 점토 굴
        pillow(0,0,-1.42,1.72,1.72,1.12,'butter',.20,.03,.03,1.6,res=.14)
        for f in 'lr':
            for u in(-.40,.40):win(u,-1.14,.32,.50,.865,f,'rose')
        rope([(x,y,-1.38) for x,y in rrect(1.72,1.72,.2,5)],.12,'lilac',True);peb(0,0,-1.36,-1.62,.44,'rose')
    def stack(z,hs,rs,o=0,x=0,y=0):
        for i,(h,r) in enumerate(zip(hs,rs)):peb(x+.035*math.sin(i*2.4+o),y+.035*math.cos(i*1.9+o),z+.03,z-h-.03,r,LUMP[(i+o)%4],2.4);z-=h
    @top
    def leg():stack(0,(.40,.38,.44,.36,.42),(.43,.47,.41,.45,.42),0)
    @top
    def leg1():stack(0,(.34,.46,.40,.44,.36),(.42,.44,.48,.42,.44),1)
    @top
    def leg2():stack(0,(.42,.36,.40,.38,.44),(.44,.41,.46,.43,.42),2)
    @top
    def under0():stack(-1.55,(.15,.40,.38,.44,.36,.42),(.42,.43,.47,.41,.45,.42),3)
    @top
    def under1():stack(-1.55,(.38,.36,.34,.30,.24),(.45,.42,.35,.26,.15),1)
    @top
    def under2():stack(-1.55,(.40,.44,.40,.36,.30,.24),(.44,.50,.44,.35,.25,.15),2)
    def stair_(dx,dy,k):
        az={(1,0):0,(0,1):90,(-1,0):180,(0,-1):270}[(dx,dy)];N=8;s=.2465
        with at(0,0,0,az):
            a=math.degrees(math.atan2(1.6,1.97));L=2.28
            with at(0,0,.56,0,0,-a):pillow(-.02,0,-.17,L,1.34,.34,'pink',.10,.01,.02,2,res=.2)
            for i in range(N):
                x=-.862+i*s;z=(i+1)*.2;pillow(x+.02,0,z-.19,s+.07,1.16,.19,'butter' if k==2 and i%2 else 'maple',.075,.012,.012,2.4,res=.2)
                for e in(-.65,.65):pillow(x,e,z-.27,s+.06,.20,.34+(.05 if k==1 else 0),('rose','pink')[i%2] if k!=1 else LUMP[i%4],.095,.01,.014,2.4,res=.2)
    def bridge_(ax,k):
        with at(0,0,0,0 if ax=='x' else 90):
            n=6;sg=(0,.08,0,.05)[k]
            for i in range(n):u=-.82+i*.328;z=-sg*math.cos(u*1.5);pillow(u,0,z-.20,.335,1.24,.20,('maple','butter')[i%2] if k!=3 else LUMP[i%4],.075,.01,.012,2.2,res=.2)
            for e in(-.66,.66):
                if k==0:
                    for i in range(11):a=i/10*math.pi;ball(-.80*math.cos(a),e*.94,-.98+.74*math.sin(a),.17,('rose','pink')[i%2],(1,.8,1))
                for i in range(8):u=-.86+i*.2457;z=-sg*math.cos(u*1.5);pillow(u,e,z-.22,.27,.20,.30+(.10 if k==2 else 0),('rose','pink','lilac')[i%(3 if k==1 else 2)],.095,.01,.014,2.4,res=.2)
    for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
        for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
    for a_ in 'xz':
        for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
    # ---- 대표 시설
    def cottage(s=1,cap='red',dr='red',z=0):
        with at(0,0,z,0,0,0,s):
            lathe([(.50,0),(.58,.06),(.60,.28),(.56,.50),(.50,.62)],'cream',(0,0,0),44);door(-.05,.02,.28,.46,.575)
            with at(0,0,0,38):win(0,.22,.18,.22,.58)
            with at(0,0,0,92):win(0,.22,.18,.22,.58)
            lathe([(.50,.50),(.74,.50),(.82,.56),(.83,.66),(.74,.90),(.54,1.10),(.28,1.22),(.002,1.25)],cap,(0,0,0),52)
            for a,t,r in((-92,.38,.15),(-48,.80,.12),(-135,.70,.11),(-12,.36,.13),(35,.60,.11),(-70,1.18,.11)):x=.80*math.cos(t)*math.cos(R(a));y=.80*math.cos(t)*math.sin(R(a));o=ball(0,0,0,r,'white',(1,1,.28));o.location=(x,y,.64+.60*math.sin(t));o.rotation_euler=V((x,y,.9*math.sin(t)+.12)).to_track_quat('Z','Y').to_euler()
            rod((.30,.26,.95),(.32,.27,1.42),.085,'cream');peb(.32,.27,1.56,1.38,.15,'red',2)
    @top
    def i_house():base('maple2',.76,.06);cottage(.98,z=.05);tuft(-.60,-.50,.05,.26);tuft(.60,-.46,.05,.22)
    @top
    def i_mhouse():cottage(.96,'blue');tuft(.56,-.56,0,.24)
    @top
    def i_o_shelter():base('moss',.80,.06);cottage(1.02,'orange',z=.05);tuft(-.62,-.50,.05,.28);tuft(.62,-.4,.05,.24)
    @top
    def i_snack():
        base('maple2',.74,.05);lathe([(.42,.04),(.44,.10),(.34,.40),(.30,.52)],'butter',(0,.10,0),40);peb(0,.10,.62,.48,.42,'red',3)
        random.seed(3)
        for i in range(26):
            a=i*2.4;z=.66+.56*i/26;r=.36*math.sqrt(max(.05,1-((z-.95)/.42)**2))*(.95 if i%4 else .4);ball(r*math.cos(a),.10+r*math.sin(a),z,.098,('lilac','yellow','rose','cream','red')[i%5])
        o=ball0(0,.10,.97,.47,'glasst',(1,1,.92));o.visible_shadow=False;peb(0,.10,1.50,1.34,.33,'red',2.4);ball(0,.10,1.54,.09,'orange')
        P=spl([(.02,-.22,.40),(.16,-.36,.30),(-.02,-.52,.22),(-.22,-.60,.14),(-.40,-.46,.11)],7);tube0(P,.15,'lilac');tube0([p+V((0,0,.07)) for p in P],.10,'white');[ball(*(P[i]+V((0,0,.20))),.085,c) for i,c in((3,'yellow'),(14,'red'),(24,'cream'))]
    @top
    def i_bake():
        # 반죽 밀대
        base('butter',.78,.05)
        for x in(-.44,.44):pillow(x,.10,.04,.20,.66,.78,'blue',.09,.02,.02,2.4,lambda p:V((p.x,p.y*(1-.25*(p.z/.39+1)/2),p.z)),.16);ball(x,.10,.84,.10,'lilac')
        rod((-.50,.10,.58),(.50,.10,.58),.19,'butter',rd=.05);rod((-.42,.16,.28),(.42,.16,.28),.12,'cream');rod((.54,.10,.58),(.66,.10,.58),.06,'blue');rod((-.50,.10,.58),(-.66,.10,.58),.07,'blue');rod((-.64,.08,.58),(-.64,-.24,.66),.05,'red');ball(-.64,-.28,.67,.09,'red')
        grid(lambda u,v:V(((u-.5)*.62,-.08-.62*v,.50-.42*min(1,v*1.7)**1.3+.02*math.sin(u*5+v*4)+.045)),12,16,'cream',so=.06)
        lathe([(.10,0),(.20,.04),(.26,.16),(.25,.20),(.20,.17)],'lilac',(.52,-.50,.04),30);ball(.52,-.50,.22,.17,'cream',(1,1,.8));[peb(-.52,-.50,.09+i*.05,.04+i*.05,.14-.01*i,'butter') for i in range(3)]
    def spring(s=1):
        for q,(n,r,z) in enumerate(((9,.56,.0),(8,.50,.20))):
            for i in range(n):a=(i+q*.5)/n*2*math.pi;ball(r*math.cos(a),r*math.sin(a),z+.13,.20,('rose','lilac','pink','butter')[(i*3+q)%4],(1,1,.72))
        rod0((0,0,.20),(0,0,.31),.42,'water',rd=.01,n=40);[tube0([(r*math.cos(t/24*2*math.pi),r*math.sin(t/24*2*math.pi),.315) for t in range(24)],.014,'white',True) for r in(.14,.26)]
        P=[(.0,.52,.20),(.0,.56,.60),(-.02,.48,.96),(-.04,.26,1.14),(-.06,.02,1.08),(-.06,-.10,.92),(-.05,-.04,.78),(-.04,.08,.76),(-.03,.12,.86),(-.03,.06,.92)];Q=spl(P,7)
        [ball(*q,.125-.065*i/len(Q),'butter') for i,q in enumerate(Q)];rod0((.0,-.14,.92),(.0,-.16,.32),.05,'water')
    @top
    def i_well():spring();tuft(-.62,.30,0,.34);ball(.60,-.50,.08,.13,'butter',(1,1,.7))
    @top
    def i_fount():lathe([(.72,0),(.76,.08),(.72,.22),(.62,.26),(.58,.18)],'rose',n=48);rod0((0,0,.10),(0,0,.19),.60,'water',rd=.004,n=44);[peb(0,0,.34+i*.16,.14+i*.16,.24-.05*i,LUMP[i]) for i in range(3)];lathe([(.10,.60),(.30,.66),(.38,.77),(.34,.80),(.28,.74)],'lilac',n=40);rod0((0,0,.70),(0,0,.755),.31,'water',rd=.003,n=36)
    @top
    def d_wood():pillow(0,0,-.01,1.7,1.6,.10,'green',.05,0,.05,1.5);tree(-.42,.44,.08,1.45,'green','red');tree(.44,.36,.08,1.25,'moss','red');tree(.06,-.34,.08,1.10,'green','red');ball(-.46,-.44,.16,.09,'red');tuft(.62,-.50,.06,.26)
    def belf(z=0):
        lathe([(.54,0),(.58,.10),(.52,.46),(.48,.56)],'cream',(0,0,z),40);door(-.02,z+.02,.24,.36,.535)
        with at(0,0,0,48):win(0,z+.22,.13,.18,.52,sill=False)
        with at(0,0,0,92):win(0,z+.22,.13,.18,.52,sill=False)
        peb(0,0,z+.78,z+.52,.66,'lilac',3);pillow(0,0,z+.74,.72,.72,.28,'yellow',.09,.02,.01);[rod0(V(face(f,.33,0,z+.88)),V(face(f,.37,0,z+.88)),.07,'walnut') for f in 'lr']
        pillow(0,0,z+1.0,.96,.96,.52,'red',.08,.02,.012,2.4,lambda p:V((p.x*(1-.92*((p.z+.26)/.52)),p.y*(1-.92*((p.z+.26)/.52)),p.z)),.14);ball(0,0,z+1.54,.12,'white')
    @top
    def i_belfry():base('maple2',.72,.05);belf(.04);tuft(-.56,-.48,.04,.26)
    @top
    def rf_light():disc(.12,-.02,.84,'lilac');rod((0,0,.08),(0,0,.56),.34,'bulb',n=32);[ball(.52*math.cos(R(a)),.52*math.sin(R(a)),.32,.10,'cream',(1,1,2.6)) for a in range(20,380,60)];peb(0,0,.74,.52,.74,'yellow',3);cone(.58,.56,'red',.68,8,'white')
    @top
    def rf_clock():
        pillow(0,0,0,1.24,1.18,1.0,'cream',.16,.03,.02)
        for f in 'lr':
            q=V(face(f,.60,0,.50));a=nrm[f];rod0(q,q+a*.07,.38,'lilac',rd=.03,n=40);rod0(q+a*.05,q+a*.10,.29,'white',rd=.02,n=40);U=V((1,0,0)) if f=='l' else V((0,1,0))
            for i in range(8):t=i*math.pi/4;ball(*(q+a*.10+U*.22*math.cos(t)+V((0,0,.22*math.sin(t)))),.028,'red')
            for t,l in((2.4,.13),(.9,.18)):rod0(q+a*.12,q+a*.12+U*l*math.cos(t)+V((0,0,l*math.sin(t))),.022,'walnut')
        gable(1.16,1.10,.62,'red',.14,.08,.98)
    @top
    def rf_bell():
        for x in(-.48,.48):
            for y in(-.48,.48):[ball(x,y,.12+i*.19,.13,LUMP[(i+int(x+y)*2)%4],(1,1,.8)) for i in range(5)]
        lathe([(.30,.24),(.34,.28),(.27,.36),(.20,.54),(.14,.68),(.002,.74)],'yellow',n=36);ball(0,0,.22,.08,'red');rod((0,0,.70),(0,0,.96),.04,'walnut');gable(1.14,1.14,.56,'red',.14,.08,.96)
