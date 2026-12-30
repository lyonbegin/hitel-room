# 손으로 새로 만든 기본 조각. 칸은 2×2, 바닥 윗면이 z=0
DRESS={}
def crown(x,y,z,w,d,m,s=.34):
    n=3
    for i in range(n+1):
        for q in(0,1):box(x+i*(w-s*.8)/n,y+q*(d-s*.5),z,s*.8,s*.5,s*.9,m,bev=.02)
    for i in range(1,n):
        for q in(0,1):box(x+q*(w-s*.5),y+i*(d-s*.8)/n,z,s*.5,s*.8,s*.9,m,bev=.02)
def planks(x,y,z,w,d,h=.07,n=8,m='pale',ax='x'):
    for i in range(n):
        if ax=='x':box(x+i*w/n,y,z,w/n-.012,d,h,m,rot=(j(.006),j(.01),0),bev=.012)
        else:box(x,y+i*d/n,z,w,d/n-.012,h,m,rot=(j(.01),j(.006),0),bev=.012)
def rim(z,h=.12,m='wood',s=1.0):
    box(-s,-s,z,2*s,.1,h,m,bev=.02);box(s-.1,-s+.1,z,.1,2*s-.1,h,m,bev=.02);box(-s,s-.1,z,2*s-.1,.1,h,m,bev=.02);box(-s,-s+.1,z,.1,2*s-.2,h,m,bev=.02)
def nails(z,s=1.0):
    for q in(-.8,0,.8):ball((q,-s-.005,z),.028,'brass',2);ball((s+.005,q,z),.028,'brass',2)
def win2(face,u,z,pl,w=.34,h=.6,k=0,aw=None):
    f=(lambda q:(u,pl-q,z)) if face=='l' else(lambda q:(pl+q,u,z))
    poly(arch(w+.14,h+.08),.05,'trim',f(0),face,[arch(w,h)]);g=poly(arch(w,h),.012,'lit%d'%k,f(0),face);U=g.data.uv_layers[0]
    for l in g.data.loops:v=g.data.vertices[l.vertex_index].co;U.data[l.index].uv=(v.x/w+.5,v.y/h)
    if face=='l':box(u-.012,pl-.05,z,.024,.03,h*.97,'dwood',bev=0);box(u-w/2,pl-.05,z+h*.45,w,.03,.024,'dwood',bev=0);box(u-w/2-.1,pl-.13,z-.05,w+.2,.13,.05,'wood',bev=.01)
    else:box(pl+.02,u-.012,z,.03,.024,h*.97,'dwood',bev=0);box(pl+.02,u-w/2,z+h*.45,.03,w,.024,'dwood',bev=0);box(pl,u-w/2-.1,z-.05,.13,w+.2,.05,'wood',bev=.01)
    glow((u,pl-.3,z+h*.45) if face=='l' else(pl+.3,u,z+h*.45),1.1)
    if aw:awning(face,u,z+h+.12,pl,w+.24,aw,.26,.16) # LUMI
def flower(x,y,z,s,m):
    line([(x,y,z),(x+.02,y,z+.2*s)],.012,'green')
    for i in range(6):leaf((x+.02,y,z+.2*s),i*60,35,.13*s,.09*s,m,.8,t=.01)
    ball((x+.02,y,z+.22*s),.032*s,'mus',2)
# ---- 바닥 윗면 다섯
def deck0():
    rim(-.2,.17);nails(-.115)
@piece
def top0():
    deck0();planks(-.93,-.93,-.075,1.86,1.86,.07,9);box(-.55,-.5,-.004,.95,1.2,.012,'line',rot=(0,0,.12),bev=0)
@piece
def top1():
    deck0();planks(-.93,-.93,-.08,1.86,1.86,.07,9,'wood')
    for i in range(9):
        if i%2==0:box(-.9+(i%3)*.61,-.9+(i//3)*.61,-.01,.57,.57,.03,('grid','wp0','line')[i//2%3],bev=.01)
@piece
def top2():
    deck0();box(-.92,-.92,-.09,1.84,1.84,.1,'leaf',bev=.04)
    for x,y,m in((-.6,-.55,'white'),(.45,-.65,'pink'),(-.2,.3,'mus'),(.65,.35,'white'),(-.7,.62,'coral'),(.1,-.2,'mus')):flower(x,y,0,1.0,m)
    for x,y in((.3,.68),(-.45,0),(.75,-.2)):ball((x,y,.02),.09,'green',2,.3,(1,1,.6))
@piece
def top3():
    deck0();planks(-.93,-.93,-.075,1.86,1.86,.07,9);cyl((0,0,-.01),(0,0,.02),.8,'cream',56);cyl((0,0,.0),(0,0,.03),.5,'A',48);cyl((0,0,.0),(0,0,.04),.28,'E',40)
    for i in range(48):a=i/48*2*math.pi;l=.14 if i%4==0 else .07;r=.78-l/2;box(r*math.cos(a)-l/2,r*math.sin(a)-.007,.018,l,.014,.008,'red' if i%4==0 else 'ink',rot=(0,0,a),bev=0)
@piece
def top4():
    deck0();planks(-.93,-.93,-.075,1.86,1.86,.07,9)
    for q in(-1,1):
        pencil((-.82*q,q*.78,.04),(.82*q,q*.78,.04),'E',.05);pencil((q*.78,.82*q,.04),(q*.78,-.82*q,.04),'A',.05)
# ---- 몸통 둘
def body(k):
    box(-.93,-.93,-1.44,1.86,1.86,1.26,['A','A','kraft_c'],mi=[0,1,1,1,2,1],bev=.03);rim(-1.56,.13,'wood',1.02);nails(-1.5,1.02)
    for x,y in((-.93,-.93),(.93,-.93),(.93,.93)):box(x-.055,y-.055,-1.43,.11,.11,1.24,'pale',bev=.015)
    if k==0:
        win2('l',-.43,-1.12,-.93,.36,.66,0);win2('l',.43,-1.12,-.93,.36,.66,1);win2('r',-.43,-1.12,.93,.36,.66,2);win2('r',.43,-1.12,.93,.36,.66,0)
    else:
        win2('l',.0,-1.08,-.93,.46,.62,1,('E','white'));win2('r',.0,-1.08,.93,.46,.62,2,('E','white'))
        for u,z,m in((-.6,-1.2,'wp0'),(.62,-.75,'wp1')):box(u-.17,-.955,z,.34,.02,.42,m,rot=(0,j(.08),0),bev=0)
        for u,z,m in((-.62,-.8,'wp2'),(.6,-1.2,'line')):box(.94,u-.17,z,.02,.34,.42,m,rot=(j(.08),0,0),bev=0)
def lampr(x,y,z,s=1):
    cyl((x,y,z),(x+.13*s,y,z+.03*s),.012*s,'brass',8);cyl((x+.13*s,y,z-.03*s),(x+.13*s,y,z+.05*s),.05*s,'tin',14,.018*s);ball((x+.13*s,y,z-.055*s),.035*s,'blb',2);glow((x+.2*s,y,z-.09*s),1.1*s)
@piece
def body0():
    body(0);lampx(0,-.93,-.42,1.3);lampr(.93,0,-.42,1.3);pipe_([(-.76,-.97,-1.4),(-.76,-.97,-.5),(-.76,-.97,-.26)],.03,'rust');pipe_([(.97,.76,-1.4),(.97,.76,-.7),(.97,.6,-.55),(.97,.6,-.26)],.03,'brass')
    for u,z in((-.02,-1.28),(.06,-1.12)):box(u-.12,-.955,z,.24,.022,.09,'wood',rot=(0,j(.12),0),bev=.006)
    box(.935,-.14,-1.36,.02,.3,.4,'rust',bev=.006)
@piece
def body1():
    body(1);lampx(-.36,-.93,-.4,1.2);pipe_([(.78,-.97,-1.4),(.78,-.97,-.26)],.03,'brass');pipe_([(.97,.78,-1.4),(.97,.78,-.26)],.03,'rust')
    line([(-.86,-1.0,-.5)]+[(-.86+i*.09,-1.0,-.5-.05*math.sin(i/6*3.14)) for i in range(1,6)]+[(-.32,-1.0,-.5)],.008,'wire')
    for i,m in enumerate(('E','cream','teal')):box(-.8+i*.16,-1.01,-.72+.03*i,.12,.012,.17,m,rot=(j(.1),j(.1),0),bev=.003)
# ---- 아래쪽: 나무 비계, 책 더미, 매달린 연필
def scaf(z0,z1):
    for x in(-.6,.6):
        for y in(-.6,.6):stick((x,y,z0),(x,y,z1),.06)
    for z in(z0+.02,):
        for a,b in(((-.6,-.6),(.6,-.6)),((.6,-.6),(.6,.6)),((.6,.6),(-.6,.6)),((-.6,.6),(-.6,-.6))):stick((*a,z+.05),(*b,z+.05),.04,'wood')
    stick((-.6,-.62,z0+.08),(.6,-.62,z1-.02),.035,'wood');stick((.6,-.64,z0+.08),(-.6,-.64,z1-.02),.035,'wood');stick((.62,-.6,z0+.08),(.62,.6,z1-.02),.035,'wood');stick((.64,.6,z0+.08),(.64,-.6,z1-.02),.035,'wood')
@piece
def leg():scaf(-2,0)
@piece
def under0():box(-.72,-.72,-1.66,1.44,1.44,.1,'dwood',bev=.02);scaf(-3.6,-1.62)
@piece
def under1():
    z=-1.56
    for w,h,c,r in((1.5,.26,'coral',4),(1.34,.2,'cream',-7),(1.16,.26,'teal',5),(.94,.2,'mus',-9),(.74,.24,'red',8),(.5,.18,'cream',-6)):z-=h;book(-w/2,-w/2,z,w,w*.94,h,c,r)
    line([(0,0,z),(0,0,z-.5)],.012,'wire');dia((0,-.02,z-.62),.09)
@piece
def under2():
    for x,y,l,c in((.6,-.6,2.4,'pen1'),(-.6,-.6,1.5,'pen2'),(.6,.6,3.1,'pen3'),(-.1,-.62,.9,'pen3'),(.62,0,1.2,'pen2')):pencil((x,y,-1.5),(x,y,-1.56-l),c,.12)
# ---- 계단: 한 칸이 책 한 권. d: 올라가는 쪽
def stair_(dx,dy,k):
    N=8;L=1.6
    for i in range(N):
        t=(i+.5)*.25-1;z=(i+1)/N*L;h=.2;c=('E','cream','E','mint')[i%4];w,d=(.27,1.3) if dx else(1.3,.27)
        x,y=dx*t,dy*t
        lo=z-L/N-.6;box(x-w/2+.01,y-d/2+.05,lo,w-.02+(.02 if dx else -.08),d-.02 if dy else d-.1,z-.05-lo,'A',bev=.006);box(x-w/2-.02,y-d/2-.02,z-.055,w+.03,d+.03,.055,'pale',bev=.012)
        o=(-.01-.02) if (dx>0 or dy>0) else .01
        if k==1:
            for e in(-.6,.6):
                p=(x,e) if dx else(e,y)
                if i%2==0:pencil((*p,z),(*p,z+.52),('pen1','pen2','pen3')[i%3],.035,False)
        if k==2:box(x-(.14 if dx else .3),y-(.3 if dx else .14),z-.0,.28 if dx else .6,.6 if dx else .28,.014,'A',bev=0)
    if k==1:
        for e in(-.6,.6):line([((dx*t,e) if dx else(e,dy*t))+((t+1)/2*L+.62,) for t in(-.98,.98)],.02,'brass')
for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
    for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
# ---- 다리: 아치, 자, 물길, 난간
def bridge_(ax,k):
    face='l' if ax=='x' else 'r';bx=lambda u,v,z,a,b,h,m,**q:box(u,v,z,a,b,h,m,**q) if ax=='x' else box(v,u,z,b,a,h,m,**q)
    if k==1:
        w=1.0;o=bx(-1.02,-w/2,-.08,2.04,w,.06,'ruler',bev=.008,uvo=(0,0))
        for e in(-.55,.55):
            for q in(-.92,0,.92):p=(q,e) if ax=='x' else(e,q);pencil((*p,-.3),(*p,.62),('pen2','pen1','pen3')[int(q+1)],.05,False)
            line([((q,e) if ax=='x' else(e,q))+(.5-.12*math.cos(q*math.pi/.92*1.0)*0-.1*(1-abs(abs(q)*2/.92-1)),) for q in[i/20*1.84-.92 for i in range(21)]],.018,'brass')
        return
    W=1.9;o=[(-1,-.1),(-1,-1.5),(-.66,-1.5)]+[(-.66*math.cos(a),-1.5+1.15*math.sin(a)) for a in[i/16*math.pi for i in range(1,16)]]+[(.66,-1.5),(1,-1.5),(1,-.1)]
    if ax=='x':poly(o,1.3,'A',(0,.65,0),'l',bev=.03);[box(.94*0-1+i*.31+.02,-.69,-.2+.0,.27,.05,.1,'pale',bev=.01) for i in range(6)]
    else:poly([(-a,b) for a,b in o],1.3,'A',(-.65,0,0),'r',bev=.03);[box(.64,-1+i*.31+.02,-.2,.05,.27,.1,'pale',bev=.01) for i in range(6)]
    planks(-1.0 if ax=='x' else -.72,-.72 if ax=='x' else -1.0,-.1,2.0 if ax=='x' else 1.44,1.44 if ax=='x' else 2.0,.09,8,'pale','x' if ax=='x' else 'y')
    if k==0:
        for e in(-.66,.6):bx(-1,e,0,2,.09,.2,'wood',bev=.02)
    if k==2:
        bx(-1,-.42,0,2,.84,.04,'sea',bev=0)
        for e in(-.6,.42):bx(-1,e,0,2,.18,.22,'cream',bev=.02)
    if k==3:
        for e in(-.62,.62):
            for i in range(5):p=(-.8+i*.4,e) if ax=='x' else(e,-.8+i*.4);pencil((*p,0),(*p,.42),('pen1','pen2','pen3')[i%3],.045,False)
            bx(-1,e-.07,.4,2,.14,.05,'wood',bev=.015)
for a_ in 'xz':
    for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
# ---- 탑 한 층. sq 네모 cy 둥근 oc 여덟모. 0 문, 1·2 창
def tower_(t,k):
    if t=='sq':
        w=.7;f='wp%d'%k if k else 'A';box(-w,-w,0,2*w,2*w,1.3,[f if k==1 else 'A','A','kraft_c'],mi=[0,1,1,1,2,1],bev=.025)
        for x,y in((-w,-w),(w,-w),(w,w)):box(x-.05,y-.05,0.004,.1,.1,1.28,'pale',bev=.014)
        if k==0:door('l',-.0,0,-w,.46,.88,'teal');win2('r',0,.42,w,.4,.56,0,('E','white'))
        elif k==1:win2('l',-.3,.4,-w,.27,.56,1);win2('l',.3,.4,-w,.27,.56,2);win2('r',-.3,.4,w,.27,.56,0);win2('r',.3,.4,w,.27,.56,1)
        else:
            window('l',0,.42,-w,.7,.58,0,fr='red');window('r',0,.42,w,.7,.58,1,fr='cream',aw=('E','white'))
        box(-w-.09,-w-.09,1.29,2*w+.18,2*w+.18,.1,'kraft_c',bev=.012);box(-w-.1,-w-.1,1.27,2*w+.2,.06,.14,'dwood',bev=.01);box(w+.04,-w-.03,1.27,.06,2*w+.13,.141,'dwood',bev=.01)
        pipe_([(w-.13,-w-.05,.04),(w-.13,-w-.05,1.24)],.026,'rust' if k else 'brass');lampx(-w+.16 if k!=1 else 0,-w,1.12,1.1);lampr(w,-w+.2 if k else .0,1.14,1.1)
        if k==2:ladder(-w+.0+.14,-w-.12,.02,1.2,.17,.1)
        return
    n=8 if t=='oc' else 48;r=.7;cyl((0,0,0),(0,0,1.3),r,'A',n,r*.97,bev=.02,smooth=t!='oc');cyl((0,0,1.28),(0,0,1.4),r+.09,'wood',n,bev=.02,smooth=t!='oc');cyl((0,0,0),(0,0,.09),r+.04,'wood',n,bev=.015,smooth=t!='oc')
    rr=r*(math.cos(math.pi/8) if t=='oc' else .985)
    around(0,0,rr+.03,0,-24 if k else 32,lambda:(pipe_([(0,0,.06),(0,0,1.27)],.026,'rust'),lampx(.12,.02,1.1,1.0)))
    if k==0:around(0,0,rr,0,0,lambda:door('l',0,0,0,.42,.86,'teal'));around(0,0,rr,.42,67.5 if t=='oc' else 62,lambda:win2('l',0,0,0,.28,.5,1));around(0,0,rr,.42,90 if t=='oc' else 100,lambda:None)
    else:
        for i,a in enumerate((0,45,90) if t=='oc' else (8,45,82)):around(0,0,rr,.42,a,(lambda i=i:win2('l',0,0,0,.27,.54,(i+k)%3)))
        if k==2:cyl((0,0,.2),(0,0,.28),r+.05,'E',n,smooth=t!='oc')
for t_ in('sq','cy','oc'):
    for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
# ---- 지붕 아홉
def flag(x,y,z,l,m):
    def f(u,v):return Ve((x+u*l*.8,y-u*l*.4,z+.6-v*.3-.06*math.sin(u*6)-u*.05))
    sheet(f,14,2,m,.015)
def flagp(x,y,z,h=.6,m='E'):stick((x,y,z),(x,y,z+h),.022,'dwood');flag(x,y,z+h-.62,.55,m)
@piece
def rf_dome():domer(.74,.68,['E','E','cream'],4,13);ball((0,0,.72),.09,'brass',2);stick((0,0,.75),(0,0,1.15),.018,'brass');star(0,0,1.22,.11)
@piece
def rf_cone4():bookroof(-.68,-.68,0,1.36,1.36,1.0,'E',.16,5);flagp(0,.0,1.0,.75,'A')
@piece
def rf_scope():
    domer(.74,.62,['E','E','cream'],4,13);a=Ve((-.1,-.1,.35));d=Ve((-.62,-.62,.6)).normalized();cyl(a,a+d*.55,.2,'navy',28,.18,bev=.01);cyl(a+d*.5,a+d*1.05,.155,'cream',28,.14,bev=.01)
    for q in(.04,.5,1.02):cyl(a+d*q,a+d*(q+.06),.215-.05*q,'brass',28)
@piece
def rf_light():
    cyl((0,0,0),(0,0,.1),.66,'wood',40,bev=.02);cyl((0,0,.1),(0,0,.58),.3,'blb',24)
    for i in range(8):a=i/8*2*math.pi+.2;cyl((.36*math.cos(a),.36*math.sin(a),.08),(.36*math.cos(a),.36*math.sin(a),.6),.02,'brass',8)
    petals(0,0,.56,.58,.04,.62,['E','E'],3,11);ball((0,0,1.22),.07,'brass',2)
@piece
def rf_wood():
    box(-.74,-.74,0,1.48,1.48,.14,'leaf',bev=.04)
    for x,y,h,c in((-.3,.3,1.3,'green'),(.34,-.05,1.0,'leaf'),(-.12,-.4,.82,'leaf2')):tree(x,y,.12,h,c,'pen1')
    for x,y in((.5,.5),(-.55,-.2),(.45,-.5)):flower(x,y,.13,1,'pink')
@piece
def rf_clock():
    box(-.55,-.55,0,1.1,1.1,.95,'cream',bev=.03)
    for f in 'lr':
        o=(0,-.56,.5) if f=='l' else(.56,0,.5);poly(circ(.38,40),.06,'brass',o,f,[circ(.31,40)]);poly(circ(.32,40),.03,'white',o,f)
        for a,l in((1.1,.2),(2.7,.27)):
            c,s=math.cos(a),math.sin(a);p=(o[0],o[1]-.05,o[2]) if f=='l' else(o[0]+.05,o[1],o[2]);q=(p[0]+l*c,p[1],p[2]+l*s) if f=='l' else(p[0],p[1]+l*c,p[2]+l*s);cyl(p,q,.02,'ink',6)
    box(-.62,-.62,.93,1.24,1.24,.08,'wood',bev=.02);bookroof(-.55,-.55,1.0,1.1,1.1,.62,'E',.12,4)
@piece
def rf_crown():
    box(-.8,-.8,0,1.6,1.6,.13,'wood',bev=.02);crown(-.78,-.78,.12,1.56,1.56,'A',.34);flagp(0,0,.1,1.0,'E')
    for x,y,c in((-.68,-.68,'pen1'),(.68,-.68,'pen2'),(.68,.68,'pen3'),(-.68,.68,'pen1')):pencil((x,y,.3),(x,y,.86),c,.06)
@piece
def rf_mill():petals(0,0,0,.82,.04,.92,['E','E','cream'],4,13);ball((0,0,.96),.08,'brass',2)
@piece
def rf_bell():
    for x in(-.5,.5):
        for y in(-.5,.5):pencil((x,y,0),(x,y,1.02),'pen1',.075,False)
    petals(0,0,.98,.95,.05,.75,['E','E','cream'],4,14);ball((0,0,1.78),.08,'brass',2)
    P_=[(.02,.62),(.12,.6),(.2,.4),(.24,.18),(.33,.02),(.3,0)]
    def f(u,v):i=min(4,int(u*5));k=u*5-i;r=P_[i][0]*(1-k)+P_[i+1][0]*k;z=P_[i][1]*(1-k)+P_[i+1][1]*k;a=v*6.2832;return Ve((r*math.cos(a),r*math.sin(a),.28+z))
    sheet(f,15,28,'brass',.02);ball((0,0,.27),.07,'brass',2);cyl((0,0,.88),(0,0,1.0),.03,'dwood',8)
# ---- 문, 나무, 연못
def arch_(ax):
    f='l' if ax=='x' else 'r';s=[(-1,0),(-.6,0)]+[(-.6*math.cos(a),1.28+.6*math.sin(a)) for a in[i/16*math.pi for i in range(17)]]+[(.6,0),(1,0),(1,2.2),(-1,2.2)]
    poly(s,.4,'E',(0,.2,0) if f=='l' else(-.2,0,0),f,bev=.03);B=lambda u,v,z,a,b,h,m:box(u,v,z,a,b,h,m,bev=.02) if f=='l' else box(v,u,z,b,a,h,m,bev=.02)
    B(-1.08,-.28,2.18,2.16,.56,.1,'wood')
    for k,(w,c,r) in enumerate(((1.5,'teal',0),(1.3,'cream',0),(1.05,'mus',0))):
        q=(-w/2,-.2,2.28+k*.14);book(q[0],q[1],q[2],w,.4,.13,c,j(3)) if f=='l' else book(q[1],q[0],q[2],.4,w,.13,c,j(3))
    for i in range(9):
        a=(i+.5)/9*math.pi;p=(-.68*math.cos(a),1.28+.68*math.sin(a));ball((p[0],-.24,p[1]) if f=='l' else(.24,p[0],p[1]),.045,'blb',2)
@piece
def arch_x():arch_('x')
@piece
def arch_z():arch_('y')
@piece
def tree1():
    x,y=-.62,.62;pencil((x,y,0),(x,y,.7),'pen1',.06,False)
    for a,b,z,r in((0,0,1.05,.4),(-.2,-.1,.8,.27),(.22,.0,.84,.27),(.05,-.2,.72,.22),(0,.05,1.42,.24)):ball((x+a,y+b,z),r,'A',2,.3)
@piece
def tree2():
    PIECE['tree1']();x,y=-.12,.72;pencil((x,y,0),(x,y,.45),'pen2',.045,False)
    for a,b,z,r in((0,0,.68,.27),(-.13,-.08,.52,.18),(.14,0,.54,.18)):ball((x+a,y+b,z),r,'leaf',2,.3)
def pool_(side):
    for x,y,w,d in((-1,-1,2,.18),(-1,.82,2,.18),(-1,-.82,.18,1.64)):box(x,y,0,w,d,.24,'stone',bev=.04)
    box(-.85,-.85,.02,1.85 if side else 1.7,1.7,.1,'sea',bev=.0)
    if not side:box(.82,-.82,0,.18,1.64,.24,'stone',bev=.04)
    for x,y in((-.4,.35),(.25,-.4)):cyl((x,y,.12),(x,y,.14),.17,'leaf',24)
    for i in range(6):leaf((-.4,.35,.14),i*60,50,.15,.1,'pink',.5,t=.01)
    boatp=[(-.26,.1),(.26,.1),(.17,0),(-.17,0)];poly(boatp,.12,'white',(.1,.1,.12),'l',bev=.01);poly([(-.02,.08),(.2,.08),(-.02,.36)],.015,'white',(.1,.16,.12),'l',bev=0)
    if side:
        for i in range(9):
            y=-.72+i*.17;L=5.6+j(.6)
            def f(u,v,y=y,L=L):return Ve((1.02+.1*math.sin(min(1,u*9)*1.57)+.02*math.sin(u*22+y*9),y+v*.16,.12-max(0,u-.05)*L-.0))
            sheet(f,40,2,'sea' if i%3 else 'white',.012)
@piece
def pool0():pool_(0)
@piece
def pool1():pool_(1)
# 바닥이 되풀이돼 보이지 않게 더 만든 윗면
@piece
def top5():deck0();planks(-.93,-.93,-.075,1.86,1.86,.07,9);box(.35,.3,-.012,.42,.5,.018,'dwood',rot=(0,0,.02),bev=.004)
@piece
def top6():
    deck0();planks(-.93,-.93,-.075,1.86,1.86,.07,9,'wood','y');box(-.82,.42,0,.34,.3,.26,'wood',rot=(0,0,.15),bev=.015);box(-.8,.46,.26,.28,.24,.03,'rust',rot=(0,0,.15),bev=.006);book(-.42,.55,0,.3,.24,.07,'teal',20);book(-.4,.56,.07,.27,.22,.06,'coral',-8);cyl((.72,.72,0),(.72,.72,.3),.12,'tin',18);cyl((.72,.72,.28),(.72,.72,.31),.135,'rust',18)
@piece
def top7():
    deck0();planks(-.93,-.93,-.075,1.86,1.86,.07,9)
    # 헝겊을 이어 붙인 깔개
    for i in range(4):
        for k in range(4):
            x,y=-.6+i*.3,-.6+k*.3;c=('teal','mus','cream','coral','navy','pink')[(i*3+k*5)%6];d=('cream','E','mus','navy')[(i+k*3)%4];P3=[(x,y),(x+.3,y),(x+.3,y+.3),(x,y+.3)];h=(i+k)%2
            poly([P3[0],P3[1],P3[2+h]],.012,c,(0,0,.0),'t',bev=0);poly([P3[2],P3[3],P3[0+(1-h)*0 if not h else 1]],.012,d,(0,0,.0),'t',bev=0)
