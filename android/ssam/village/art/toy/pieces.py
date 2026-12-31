# 나무 장난감 마을의 조각 모두. 이름은 게임(screen.js)이 부르는 이름이라 바꾸지 않는다
# ======== 바닥: 두툼한 원목 판. 네 귀에 나무못 구멍
S_=.985
def slab(z1=0,t=.34,m='maple',s=S_,r=.05,bev=.035):ext(rrect(2*s,2*s,r,4),t,m,(0,0,z1-t),'t',bev=bev,ax=random.randrange(2))
def seam(x=1):
    # 판 하나를 넷으로 나눈 이음줄
    for a in((0,0,1.95,.012) if x else(0,0,.012,1.95),):box(a[0],a[1],-.0035,a[2],a[3],.006,'beech',.001)
@piece
def top0():slab();pegs()
@piece
def top1():
    for a in(-1,1):
        for b in(-1,1):ext(rrect(.982,.982,.04,4),.34,'maple',(a*.4935,b*.4935,-.34),'t',bev=.026,ax=0 if a*b>0 else 1)
    pegs(.86,r=.036)
@piece
def top2():slab();pegs();planter(.42,.42,0,.62,2)
@piece
def top3():
    slab();pegs(.86);lathe([(.62,0),(.62,.02),(.60,.035),(.52,.035),(.50,.02),(.001,.02)],'green',n=56);lathe([(.40,.02),(.39,.05),(.001,.055)],'yellow',n=48);lathe([(.12,.05),(.10,.09),(.001,.10)],'cream',n=32)
    for i in range(8):
        with at(0,0,0,i*45):ext([(.06,.44),(.0,.60),(-.06,.44)],.016,'cream',(0,0,.030),'t',bev=.004)
@piece
def top4():
    slab(-.05,.29);n=4
    for i in range(n):
        for k in range(n):box(-.735+i*.49,-.735+k*.49,-.055,.478,.478,.055,('maple','green','cream','yellow')[(i*k+i+2*k)%4] if (i+k)%2 else 'maple',.014)
@piece
def top5():
    for i in range(4):box(-.7395+i*.493,0,-.34,.482,1.972,.34,('maple','maple2')[i%2],.026,ax=1)
    pegs(.80,P=[(x,y) for x in(-.74,-.247,.247,.74) for y in(-.84,.84)],r=.034)
@piece
def top6():
    slab();pegs()
    # 장난감 기찻길
    for e in(-.2,.2):box(0,e,.05,1.97,.05,.045,'beech',.012)
    for i in range(7):box(-.84+i*.28,0,0,.12,.62,.05,'yellow' if i%3==1 else 'maple2',.014)
@piece
def top7():
    slab();pegs()
    ext(rrect(1.1,1.1,.12),.045,'green',(0,0,0),'t',bev=.014);ext(rrect(.94,.94,.10),.05,'moss',(0,0,0),'t',bev=.012)
    for i in range(3):
        for k in range(3):box(-.28+i*.28,-.28+k*.28,.045,.235,.235,.03,('cream','yellow','maple')[(i+k*2)%3],.012)
# ======== 바닥 아래: 받침 판과 돌려 깎은 기둥머리. z -0.34에서 -1.56까지, 아래 반지름 .36으로 맞춘다
@piece
def body0():disc(-.33,-.46,.74,'yellow');bead(-.45,-.62,.60,'maple');vase(-.60,-1.18,[.50,.44,.33,.30,.37],'maple');bead(-1.16,-1.28,.45,'green');vase(-1.27,-1.57,[.37,.33,.36],'maple')
@piece
def body1():
    # 손잡이 단추가 달린 겹판
    slab(-.345,.50,'maple',.90);
    for f,p in(('l',lambda u:(u,-.90,-.60)),('r',lambda u:(.90,u,-.60))):
        for u in(-.36,.36):a=V((0,-1,0)) if f=='l' else V((1,0,0));q=V(p(u));rod(q-a*.02,q+a*.06,.135,'green',rd=.02,n=40);rod(q+a*.05,q+a*.085,.03,'brass')
    disc(-.84,-1.0,.62,'maple2');bead(-1.0,-1.14,.46,'yellow');vase(-1.13,-1.57,[.40,.31,.30,.36],'maple')
@piece
def body2():disc(-.33,-.56,.78,'yellow');bead(-.55,-.68,.62,'yellow2');disc(-.67,-.86,.50,'green');vase(-.85,-1.40,[.40,.36,.42,.46,.40],'maple');bead(-1.39,-1.50,.45,'yellow');disc(-1.49,-1.57,.36,'maple')
@piece
def body3():
    # 불 켜진 아랫방
    slab(-1.40,.16,'maple2',.94);box(0,0,-1.41,1.70,1.70,1.09,'cream',.02)
    for f in 'lr':
        for u in(-.42,.42):win(u,-1.12,.34,.56,-.85 if f=='l' else .85,f,'maple')
    for x,y in((-.85,-.85),(.85,-.85),(.85,.85)):rod((x,y,-1.42),(x,y,-.33),.075,'green',rd=.01)
@piece
def leg():vase(0,-.62,[.36,.29,.25,.27,.33],'maple');bead(-.60,-.74,.43,'yellow');disc(-.73,-.86,.33,'green');vase(-.85,-1.62,[.27,.24,.29,.38,.33],'maple');bead(-1.60,-1.76,.45,'green2');vase(-1.75,-2.0,[.34,.31,.36],'maple')
@piece
def leg1():bead(0,-.14,.47,'yellow');vase(-.13,-1.30,[.33,.24,.215,.22,.26,.32],'maple');bead(-1.28,-1.40,.40,'maple2');disc(-1.39,-1.62,.33,'yellow');bead(-1.61,-1.74,.44,'maple');vase(-1.73,-2.0,[.33,.32,.36],'maple')
@piece
def leg2():vase(0,-.36,[.36,.38,.30],'green');bead(-.35,-.46,.36,'yellow');vase(-.45,-1.74,[.26,.235,.235,.25,.30],'maple2');bead(-1.72,-1.86,.42,'maple');disc(-1.85,-2.0,.36,'green')
# 기둥이 땅까지 내려가는 것: 첫 마디까지
@piece
def under0():
    bead(-1.55,-1.70,.46,'green');disc(-1.69,-1.74,.36,'maple')
    with at(0,0,-1.7):vase(0,-.62,[.36,.29,.25,.27,.33],'maple');bead(-.60,-.74,.43,'yellow');disc(-.73,-.86,.33,'green');vase(-.85,-1.62,[.27,.24,.29,.38,.33],'maple');bead(-1.60,-1.76,.45,'green2');vase(-1.75,-2.0,[.34,.31,.36],'maple')
# 허공에 매달린 팽이 모양 끝
@piece
def under1():disc(-1.55,-1.72,.40,'green');vase(-1.71,-2.22,[.30,.25,.27,.36],'maple');bead(-2.20,-2.36,.50,'yellow');vase(-2.35,-2.62,[.40,.26,.15],'yellow');vase(-2.61,-2.98,[.12,.13,.10,.02],'maple')
@piece
def under2():bead(-1.55,-1.70,.45,'yellow');vase(-1.69,-2.75,[.30,.24,.24,.32,.46],'maple');disc(-2.73,-2.88,.56,'maple2');vase(-2.87,-3.14,[.50,.30,.16],'maple');vase(-3.13,-3.52,[.13,.15,.11,.02],'yellow')
# ======== 계단: 통나무를 톱니로 깎은 여덟 단. 오름 1.6
def stair_(dx,dy,k):
    N=8;L=1.6;W=1.44;az={(1,0):0,(0,1):90,(-1,0):180,(0,-1):270}[(dx,dy)]
    with at(0,0,0,az):
        P=[(-.985,-.34)]
        for i in range(N):P+=[(-.985+i*.2465,(i+1)*L/N-(.0)),(-.985+(i+1)*.2465,(i+1)*L/N)]
        P+=[(.987,L-.42),(.80,L-.42),(-.74,-.34)]
        n=3
        for q in range(n):ext(P,W/n-.004,'maple',(0,-W/2+W/n*(q+1),0),'l',bev=.016)
        if k==1:
            for e in(-W/2+.07,W/2-.07):
                pts=[]
                for i in(0,2,4,6):x=-.862+i*.2465;z=(i+1)*L/N;rod((x,e,z-.01),(x,e,z+.50),.034,'green' if i%4 else 'yellow');ball(x,e,z+.52,.052,'yellow');pts.append((x,e,z+.42))
                rod(V(pts[0])-V((.08,0,.065)),V(pts[-1])+V((.12,0,.097)),.026,'maple2')
        if k==2:
            for i in range(N):box(-.862+i*.2465,0,(i+1)*L/N,.215,.62,.018,('green','moss')[i%2],.006,ax=1)
for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
    for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
# ======== 다리
def bridge_(ax,k):
    with at(0,0,0,0 if ax=='x' else 90):
        if k==0:
            # 나무 아치 다리
            o=[(-.985,-.10),(-.985,-.98),(-.78,-.98)]+[(-.78*math.cos(i/18*math.pi),-.98+.66*math.sin(i/18*math.pi)) for i in range(1,18)]+[(.78,-.98),(.985,-.98),(.985,-.10)]
            for e in(-.5,.06,.62):ext(o,.12,'maple2',(0,e,0),'l',bev=.016)
            for i in range(8):box(-.863+i*.2465,0,-.12,.238,1.36,.12,('maple','maple2')[i%2],.018,ax=1)
        else:
            sag=(0,.10,0,.05)[k];f=lambda u:-sag*math.cos(u*1.5)
            for i in range(9):u=-.875+i*.21875;box(u,0,f(u)-.10,.205,1.24,.10,('maple','yellow','maple','green')[i%4] if k==3 else ('maple','maple2')[i%2],.02,ax=1)
            for e in(-.44,.44):tube([(-.98+i*.098,e,f(-.98+i*.098)-.13) for i in range(21)],.04,'beech')
        if k in(1,2,3):
            for e in(-.58,.58):
                for u in(-.86,-.29,.29,.86):rod((u,e,f(u)-.08),(u,e,f(u)+.48),.036,'green' if k!=2 else 'maple2');ball(u,e,f(u)+.51,.055,'yellow')
                if k==2:[box(0,e,z,1.76,.045,.075,'maple',.014) for z in(.14,.33)]
                else:tube([(-.86+i*.086,e,f(-.86+i*.086)+.40-.05*abs(math.sin(i/20*3*math.pi))) for i in range(21)],.018,'string')
for a_ in 'xz':
    for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
# ======== 탑: 원목 상자 집, 둥근 통, 여덟 모 통. 한 층 높이 1.4
def tower_(t,k):
    r=.68
    if t=='sq':
        box(0,0,0,2*r,2*r,1.33,('maple','cream','maple2')[k],.03,ax=2)
        for x,y in((-r,-r),(r,-r),(r,r)):rod((x,y,.0),(x,y,1.33),.06,'green' if k!=2 else 'yellow',rd=.01)
        if k==0:door(-.0,.02,.40,.80,-r);win(0,.42,.34,.56,r,'r')
        elif k==1:
            for u in(-.29,.29):win(u,.40,.26,.58,-r);win(u,.40,.26,.58,r,'r')
        else:
            win(0,.44,.36,.52,-r,top=False);win(0,.44,.36,.52,r,'r',top=False)
            for u in(-.36,.36):box(u,-r-.02,.40,.16,.03,.60,'green',.008);box(r+.02,u,.40,.03,.16,.60,'green',.008)
        ext(rrect(1.62,1.62,.05),.075,'yellow' if k==1 else 'maple2',(0,0,1.325),'t',bev=.02)
    else:
        n=8 if t=='oc' else 48;m=('maple','cream','maple2')[k]
        if t=='oc':
            with at(0,0,0,22.5):ext(circ(r*1.04,8),1.33,m,(0,0,0),'t',bev=.02)
        else:rod((0,0,0),(0,0,1.33),r,m,rd=.02,n=56);[bead(z+.07,z,r+.035,c) for z,c in((.02,'yellow'),(1.20,'green'))]
        q=r*1.04*math.cos(math.pi/8) if t=='oc' else r
        for i,a in enumerate((0,90)):
            with at(0,0,0,a):
                (door(0,.02 if t=='oc' else .09,.36,.76,-q) if k==0 and i==0 else win(0,.42,.30,.54,-q))
        if t=='oc' and k!=1:
            with at(0,0,0,45):win(0,.46,.20,.44,-q)
        lathe([(r+.07,1.325),(r+.11,1.345),(r+.11,1.38),(r+.07,1.40)],'yellow2' if k==1 else 'maple2',n=56) if t!='oc' else None
        if t=='oc':
            with at(0,0,0,22.5):ext(circ(r*1.18,8),.075,'yellow' if k==1 else 'maple2',(0,0,1.325),'t',bev=.02)
for t_ in('sq','cy','oc'):
    for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
def flagp(x,y,z,h,m='yellow'):rod((x,y,z),(x,y,z+h),.022,'beech');ball(x,y,z+h+.02,.04,'yellow');ext([(0,0),(.36,.0),(.27,.10),(.36,.20),(0,.20)],.025,m,(x+.02,y,z+h-.24),'l',bev=.006)
@piece
def rf_cone4():gable(1.42,1.42,.86,'green',.15,.085);chimney(.42,.36,.42,.62)
def chimney(x,y,z,h,r=.09):rod((x,y,z),(x,y,z+h),r,'maple',n=28);rod((x,y,z+h-.02),(x,y,z+h+.07),r*1.28,'maple2',rd=.02)
@piece
def rf_dome():lathe([(.80*math.cos(t/16*math.pi/2)+.02,.72*math.sin(t/16*math.pi/2)+.03) for t in range(17)],'green',n=64);disc(.06,-.02,.90,'yellow');bead(.42,.36,.70,'yellow') if 0 else None;rod((0,0,.72),(0,0,.86),.10,'maple2');ball(0,0,.93,.10,'yellow')
@piece
def rf_scope():
    lathe([(.80*math.cos(t/16*math.pi/2)+.02,.60*math.sin(t/16*math.pi/2)+.03) for t in range(17)],'moss',n=64);disc(.06,-.02,.90,'maple2');a=V((.12,.10,.40));d=V((-.35,-.72,.62)).normalized()
    rod(a,a+d*.55,.20,'maple');rod(a+d*.50,a+d*.95,.155,'yellow');rod(a+d*.90,a+d*1.0,.185,'green');rod(a+d*.1,a+d*.18,.225,'green2')
@piece
def rf_light():
    disc(.10,-.02,.78,'maple2');rod((0,0,.08),(0,0,.52),.30,'bulb',rd=.05,n=32)
    for i in range(6):a=i*math.pi/3+.3;rod((.46*math.cos(a),.46*math.sin(a),.08),(.46*math.cos(a),.46*math.sin(a),.58),.035,'maple')
    lathe([(.74,.56),(.76,.60),(.60,.68),(.30,.96),(.08,1.08),(.001,1.10)],'green',n=56);ball(0,0,1.14,.08,'yellow')
@piece
def rf_wood():ext(rrect(1.62,1.62,.08),.08,'moss',(0,0,0),'t',bev=.02);pine(-.30,.28,.08,1.7);pine(.40,.10,.08,1.15,'moss','green');pine(-.05,-.42,.08,.85,'green2');planter(.48,-.46,.08,.34,1)
@piece
def rf_clock():
    # 뻐꾸기 시계
    box(0,0,0,1.16,1.10,.98,'green',.03,ax=2)
    for x,y in((-.56,-.53),(.56,-.53),(.56,.53)):box(x,y,0,.10,.10,1.0,'maple',.014)
    for f,p in(('l',lambda d,z:(0,-.55-d,z)),('r',lambda d,z:(.58+d,0,z))):
        ext(circ(.36,48),.05,'yellow',p(0,.46),f,bev=.014);ext(circ(.31,48),.06,'cream',p(0,.46),f,bev=.008);a=V((0,-1,0)) if f=='l' else V((1,0,0));U=V((1,0,0)) if f=='l' else V((0,1,0));c=V(p(.065,.46))
        for i in range(12):t=i*math.pi/6;q=c+U*.255*math.cos(t)+V((0,0,.255*math.sin(t)));rod(q-a*.01,q+a*.008,.018 if i%3 else .028,'beech')
        for t,l,w in((2.6,.16,.026),(.6,.22,.020)):rod(c+a*.015,c+a*.015+U*l*math.cos(t)+V((0,0,l*math.sin(t))),w,'green2')
        rod(c,c+a*.05,.035,'yellow')
    gable(1.16,1.10,.72,'green2',.17,.085,.97,n=5)
    # 뻐꾸기가 내다보는 문
    x=.575;ext(arch(.30,.36),.03,'dark',(x,0,1.02),'r',bev=.004);ext(frame(.30,.36,.05,.05),.05,'yellow',(x,0,1.02),'r',bev=.008)
    with at(x+.13,0,1.07,90):bird(0,0,0,.11)
    for s in(-1,1):box(x+.09,s*.22,1.03,.03,.13,.27,'yellow',.008,(0,0,-s*50))
def bird(x,y,z,s,m='yellow'):
    with at(x,y,z,0,0,0,s):ball(0,0,.45,.62,m,(1.0,1.25,.95));ball(0,-.42,1.15,.42,m);rod((0,-.78,1.12),(0,-1.08,1.06),.12,'orange',.03);[ball(e*.30,-.66,1.28,.07,'dark') for e in(-1,1)];[ball(e*.55,.1,.5,.4,'yellow2',(.4,1.2,.7)) for e in(-1,1)]
@piece
def rf_crown():
    ext(rrect(1.62,1.62,.05),.10,'maple2',(0,0,0),'t',bev=.02)
    for i in range(4):
        u=-.66+i*.44
        for q,(x,y) in enumerate(((u,-.66),(.66,u),(-u,.66),(-.66,-u))):
            if i<3:box(x,y,.09,.25,.25,.30,('yellow','maple')[i%2],.03)
    flagp(0,0,.10,1.05,'green')
@piece
def rf_mill():cone(1.0,1.0,'green',0,8,'yellow',22.5,1);disc(.05,-.02,.86,'maple2');rod((0,-.45,.18),(0,-.86,.18),.055,'beech')
@piece
def rf_bell():
    for x in(-.5,.5):
        for y in(-.5,.5):rod((x,y,0),(x,y,.98),.065,'maple');bead(.09,0,.10,'yellow',(x,y))
    lathe([(.30,.24),(.32,.27),(.28,.33),(.20,.50),(.17,.64),(.08,.72),(.001,.73)],'yellow',n=40);ball(0,0,.22,.065,'beech');rod((-.5,0,.90),(.5,0,.90),.045,'maple2');rod((0,0,.7),(0,0,.9),.02,'string');gable(1.18,1.18,.66,'green',.15,.08,.98)
def arch_(ax):
    with at(0,0,0,0 if ax=='x' else 90):
        o=[(-.98,0),(-.60,0)]+[(-.60*math.cos(i/18*math.pi),1.25+.60*math.sin(i/18*math.pi)) for i in range(19)]+[(.60,0),(.98,0),(.98,1.92),(.86,2.04),(-.86,2.04),(-.98,1.92)]
        ext(o,.44,'maple',(0,.22,0),'l',bev=.03,ax=1);y=-.225
        # 색 나무 조각을 부채꼴로 붙인 테
        for i in range(9):
            a0,a1=[(i+q)/9*math.pi for q in(.03,.97)];ext([(.62*math.cos(a0),.62*math.sin(a0)),(.84*math.cos(a0),.84*math.sin(a0)),(.84*math.cos((a0+a1)/2)*1.01,.84*math.sin((a0+a1)/2)*1.01),(.84*math.cos(a1),.84*math.sin(a1)),(.62*math.cos(a1),.62*math.sin(a1)),(.62*math.cos((a0+a1)/2),.62*math.sin((a0+a1)/2))],.05,('green','yellow','cream')[i%3],(0,y,1.25),'l',bev=.008)
        for e in(-.79,.79):rod((e,y-.0,.0),(e,y-.0,.14),.13,'yellow');rod((e,y-.0,.14),(e,y,1.12),.075,'maple2');rod((e,y,1.10),(e,y,1.2),.11,'green')
        box(0,0,2.03,2.0,.56,.10,'green',.025);ball(0,0,2.20,.10,'yellow')
@piece
def arch_x():arch_('x')
@piece
def arch_z():arch_('y')
# ======== 나무, 연못
@piece
def tree1():pine(-.52,.52,0,2.0)
@piece
def tree2():pine(-.60,.60,0,1.9);tree(.02,.70,0,1.25,'moss','yellow')
@piece
def pt0():pine(0,0,0,1.35)
@piece
def pt1():tree(0,0,0,1.35,'moss','red')
@piece
def pt2():tree(0,0,0,1.35,'yellow')
def pool_(side):
    slab();e_=.985 if side else .80;box((e_-.80)/2-.0,0,-.02,.80+e_,1.60,.06,'water',.004)
    for y in(-.89,.89):box(0,y,0,1.96,.17,.15,'maple2',.03)
    box(-.89,0,0,.17,1.62,.15,'maple2',.03)
    if not side:box(.89,0,0,.17,1.62,.15,'maple2',.03)
    for i,(x,y,l) in enumerate(((-.45,.40,.5),(.20,-.1,.62),(-.30,-.45,.42),(.42,.50,.34))):tube([(x+l*(t/14-.5),y+.022*math.sin(t*1.1),.042) for t in range(15)],.012,'cream')
    # 나무 돛단배
    with at(.05,.18,.04,25):lathe([(.001,0),(.10,.01),(.16,.06),(.18,.11)],'yellow',(0,0,0),24).scale=(1.5,.8,1);rod((0,0,.08),(0,0,.52),.014,'beech');ext([(.02,0),(.24,0),(.02,.34)],.018,'cream',(0,.0,.15),'l',bev=.004)
    for x,y,r in((-.55,-.05,.12),(.50,-.50,.10)):rod((x,y,.035),(x,y,.055),r,'green',rd=.006);ball(x+.02,y,.075,.035,'yellow')
    if side:
        # 떨어지는 물: 둥근 막대를 나란히 늘어뜨린다
        random.seed(4)
        for i in range(10):y=-.72+i*.16;L=4.7+j(.55);rod((.985,y,.02),(.985,y,-L),.078,('water','blue','water','cream')[i%4],rd=.07)
        rod((.95,-.8,.0),(.95,.8,.0),.075,'water')
@piece
def pool0():pool_(0)
@piece
def pool1():pool_(1)
@piece
def lot():
    P=[(-.68,-.68),(.68,-.68),(.68,.68),(-.68,.68)]
    for i,(x,y) in enumerate(P):
        rod((x,y,0),(x,y,.40),.035,'yellow');ball(x,y,.42,.05,'green');a,b=P[i],P[(i+1)%4];tube([(a[0]+(b[0]-a[0])*u/12,a[1]+(b[1]-a[1])*u/12,.34-.10*math.sin(u/12*math.pi)) for u in range(13)],.012,'string')
# ======== 시설
def awning(w,d,z,h=.16,ms=('green','cream'),y=0,n=7):
    for i in range(n):box(-w/2+(i+.5)*w/n,y,z,w/n-.004,d,.045,ms[i%2],.012,(math.degrees(math.atan2(h,d)),0,0),ax=1);x=-w/2+(i+.5)*w/n;ext([(-w/n/2+.003,0),(w/n/2-.003,0),(w/n/2-.003,-.07)]+[(w/n/2*math.cos(t/8*math.pi)*.98,-.07-w/n/2*math.sin(t/8*math.pi)) for t in range(1,8)]+[(-w/n/2+.003,-.07)],.03,ms[i%2],(x,y-d/2,z-h/2+.03),'l',bev=.006)
def fruitbox(x,y,z,w,d,ms,n=3):
    crate(x,y,z,w,d,.13,'maple2')
    for i in range(n):
        for k in(0,1):ball(x-w/2+(i+.5)*w/n,y-d/4+k*d/2,z+.13,.062,ms[(i+k)%len(ms)])
@piece
def i_gazebo():
    disc(.12,0,.80,'maple2')
    for i in range(6):a=i*math.pi/3+.26;x,y=.62*math.cos(a),.62*math.sin(a);rod((x,y,.10),(x,y,1.0),.045,'cream');bead(.19,.11,.075,'yellow',(x,y))
    rod((0,0,.12),(0,0,.36),.05,'beech');rod((0,0,.35),(0,0,.40),.24,'maple');cone(.98,.62,'green',.98,8,'yellow',22.5)
@piece
def i_books():
    # 아치 책장과 펼친 책
    base('maple2',.76);w=1.16;h=1.42;A=arch(w,h,20);I=arch(w-.22,h-.14,20);ext(A,.48,'green',(0,.42,.07),'l',[[(x,z+.09) for x,z in I]],bev=.022,ax=1);ext([(x,z+.05) for x,z in arch(w-.12,h-.06,20)],.04,'green2',(0,.42,.07),'l',bev=.004)
    for z in(.16,.52,.88):box(0,.18,z-.0,.94,.42,.04,'maple',.008);bookrow(0,.12,z+.04,.86 if z<.8 else .66,.27)
    for e in(-.62,.62):ball(e,.0,1.0,.075,'yellow')
    with at(.12,-.46,.07,10):
        for e in(-.2,.2):box(e,0,0,.04,.24,.12,'beech',.008)
        box(0,0,.12,.60,.40,.035,'yellow',.01,(18,0,0))
        for s in(-1,1):box(s*.135,-.01,.165,.265,.33,.03,'page',.01,(18,s*9,0));[box(s*.135,-.10+q*.055,.200+q*.018,.17,.010,.004,'beech',.001,(18,s*9,0)) for q in range(4)]
    with at(-.54,-.44,.07):disc(.05,0,.12,'maple');rod((0,0,.04),(0,0,.30),.035,'maple');lathe([(.15,.28),(.16,.31),(.12,.40),(.05,.45),(.001,.46)],'yellow',n=30)
@piece
def i_glass():
    base('green2',.76,.10);box(0,0,.08,1.24,1.08,.07,'walnut',.01)
    for i in range(6):(tulip if i%2 else leafb)(-.42+(i%3)*.42,.24 if i>2 else -.24,.14,.36)
    for x in(-.62,-.21,.21,.62):tube([(x,.56*math.cos(t/20*math.pi),.10+.66*math.sin(t/20*math.pi)) for t in range(21)],.030,'cream')
    for a in(0,36,72,108,144,180):y,z=.56*math.cos(R(a)),.10+.66*math.sin(R(a));rod((-.66,y,z),(.66,y,z),.024,'maple')
    ball(-.70,0,.76,.05,'yellow');ball(.70,0,.76,.05,'yellow')
@piece
def i_well():
    for q in range(3):
        for i in range(12):
            with at(0,0,q*.17,i*30+(15 if q%2 else 0)):box(0,-.52,0,.27,.15,.162,('maple','maple2','cream')[(i*5+q)%3],.025)
    rod((0,0,.30),(0,0,.36),.47,'water',rd=.005);lathe([(.44,.50),(.44,.56),(.62,.56),(.62,.50)],'yellow',n=48) if 0 else None
    for e in(-.52,.52):rod((e,0,.45),(e,0,1.22),.055,'beech')
    rod((-.62,0,1.0),(.66,0,1.0),.06,'maple');rod((.66,0,1.0),(.66,-.16,.90),.025,'yellow');ball(.66,-.18,.88,.045,'red');rod((0,0,.98),(0,0,.66),.014,'string');lathe([(.09,.46),(.12,.64),(.10,.64),(.08,.5)],'yellow',n=24);gable(1.0,1.05,.42,'green',.14,.07,1.16)
def stallbody(cs,ms):
    box(0,-.10,.07,1.12,.56,.42,'maple',.02);box(0,-.12,.47,1.22,.66,.05,'maple2',.014)
    for i in range(5):box(-.45+i*.225,-.385,.12,.20,.02,.32,('cream','yellow')[i%2],.006)
    for x in(-.55,.55):rod((x,-.42,.07),(x,-.42,1.05),.035,'beech');rod((x,.40,.07),(x,.40,1.28),.035,'beech')
    for x in(-.36,0,.36):fruitbox(x,-.12,.52,.32,.44,ms,2)
    awning(1.36,1.14,1.14,.25,cs,-.02)
@piece
def i_stall():base('maple2',.74);stallbody(('yellow','cream'),('red','orange','moss'))
@piece
def i_o_market_stall():base('moss',.80);stallbody(('green','cream'),('yellow','red','orange'))
def loaf(x,y,z,s=.1,az=0):
    with at(x,y,z,az):ball(0,0,s*.55,s,'beech',(1.5,1,.72));[box(q*s*.7,0,s*1.13,s*.16,s*.9,s*.12,'cream',.004,(0,q*14,25)) for q in(-1,0,1)]
@piece
def i_bake():
    base('maple2',.76);house(1.16,.98,.74,'cream',.07);door(-.28,.07,.32,.58,-.49);A=arch(.44,.36,12);ext(A,.03,'lit',(.26,-.485,.30),'l',bev=0);ext(arch(.56,.42,12),.06,'yellow',(.26,-.49,.28),'l',[[(x,z+.02) for x,z in A]],bev=.012);[loaf(.14+q*.22,-.60,.30,.075) for q in(0,1)];box(.26,-.60,.24,.62,.20,.05,'maple',.012);win(.0,.28,.32,.40,.58,'r')
    gable(1.16,.98,.44,'green',.13,.075,.80);chimney(.34,.20,.98,.46,.10)
@piece
def i_stage():
    # 인형 극장
    box(0,0,0,1.50,1.30,.10,'maple2',.03);box(0,.05,.10,1.36,1.10,.16,'maple',.025);box(0,.46,.24,1.36,.10,1.16,'green',.02,ax=2);ext(circ(.24,36),.03,'yellow',(-.05,.40,1.02),'l',bev=.008)
    for e in(-1,1):
        for i in range(4):rod((e*(.64-i*.095),.30-i*.01,.26),(e*(.64-i*.095),.30-i*.01,1.22),.058,('red','orange')[i%2])
    ext([(-.76,0),(.76,0),(.76,.20)]+[(.76*math.cos(t/16*math.pi),.20+.26*math.sin(t/16*math.pi)) for t in range(1,16)]+[(-.76,.20)],.14,'yellow',(0,.34,1.18),'l',bev=.02);[ball(-.56+i*.28,.18,1.26,.05,'cream') for i in range(5)];bird(.05,.02,.26,.15);pine(-.32,.18,.26,.46)
@piece
def i_hive():
    rod((0,0,0),(0,0,.36),.08,'beech');[disc(.38+i*.15+.15,.38+i*.15,(.26,.36,.38,.31,.19)[i],('yellow','yellow2')[i%2]) for i in range(5)];ball(0,0,1.15,.07,'maple');ext(circ(.09,20),.03,'dark',(0,-.36,.62),'l',bev=.004)
    for x,y,h in((-.50,-.42,.42),(.52,-.34,.34),(.42,.48,.46)):tulip(x,y,0,h);leafb(x+.05,y,0,h*.5,40)
    for x,y,z in((-.36,-.46,.92),(.44,-.30,1.02)):ball(x,y,z,.05,'yellow',(1.4,1,1));ball(x+.02,y,z+.05,.035,'cream',(.8,1.6,.5))
@piece
def i_slide():
    # 구슬길
    base('maple',.78,.10);box(-.42,.40,.10,.26,.26,1.18,'green',.03,ax=2);disc(1.40,1.28,.17,'maple',(-.42,.40));rod((-.42,.40,1.40),(-.42,.40,1.52),.06,'maple');disc(1.60,1.50,.12,'maple2',(-.42,.40));box(-.50,-.12,.10,.20,.34,.60,'maple',.06,ax=2)
    a=V((-.60,-.12,.52));rod(a,a+V((-.07,0,0)),.10,'green');rod(a+V((-.05,0,0)),a+V((-.12,-.28,-.02)),.03,'yellow');ball(-.72,-.42,.50,.06,'yellow')
    T=[]
    for i in range(46):t=i/45;w=t*3.7*math.pi+2.2;r=.36+.08*math.sin(t*5);T.append(V((.16+r*math.cos(w)*1.05,.12+r*math.sin(w)*.85,1.16-.86*t)))
    for e in(-1,1):
        tube([(p.x+e*.085*(p.x-.16)/.4,p.y+e*.085*(p.y-.12)/.4,p.z+.055) for p in T],.028,'maple')
    tube([(p.x,p.y,p.z) for p in T],.075,'maple2')
    for i in(8,30):ball(*(T[i]+V((0,0,.10))),.065,('cream','yellow')[i%8>0])
    for i in(10,22,36):p=T[i];rod((p.x,p.y,.1),(p.x,p.y,p.z),.028,'beech')
    crate(.30,-.52,.10,.66,.36,.17,'maple','maple2');marbles(.30,-.52,.20,5,.065,.14)
@piece
def i_tent():
    cone(.86,1.12,'cream',0,8,None,22.5);[rod((0,0,1.02),(.10*q,.06*(q%2),1.28),.022,'beech') for q in(-1,0,1)]
    with at(0,0,0,0):ext([(-.24,0),(.24,0),(0,.70)],.05,'green',(0,-.70,.0),'l',bev=.01).rotation_euler=(R(90+38 if 0 else 52+0),0,0)
    for i,m in enumerate(('green','yellow')):bead(.16+i*.34,.10+i*.34,(.83,.57)[i],m)
def logs(x,y,z,n=5,r=.05,l=.42):
    for i in range(n):a=i/n*2*math.pi+.3;rod((x+l*.62*math.cos(a),y+l*.62*math.sin(a),z+r),(x-.02*math.cos(a),y-.02*math.sin(a),z+l*.92),r,'beech')
def flame(x,y,z,s=.3):
    for a,k,m in((0,1,'red'),(120,.86,'orange'),(240,.92,'orange'),(60,.62,'yellow'),(200,.55,'yellow')):
        with at(x,y,z,a):lathe([(.02,0),(s*.17*k,s*.16),(s*.20*k,s*.34),(s*.13*k,s*.70),(.004,s*1.25*k)],m,(s*.13,0,0),20)
@piece
def i_fire():
    for i in range(9):a=i/9*2*math.pi;ball(.40*math.cos(a),.40*math.sin(a),.07,.10,('cream','maple2','maple')[i%3],(1,1,.8))
    logs(0,0,.02);flame(0,0,.14,.50)
    for a in(200,320,70):x,y=.66*math.cos(R(a)),.66*math.sin(R(a));rod((x,y,0),(x,y,.20),.12,'beech',rd=.02);rod((x,y,.20),(x,y,.215),.095,'cream',rd=.005)
@piece
def i_o_hearth():
    for i in range(10):a=i/10*2*math.pi;ball(.46*math.cos(a),.46*math.sin(a),.08,.125,('maple','green','cream','maple2')[i%4],(1,1,.8))
    logs(0,0,.02,5,.05,.46);flame(0,0,.16,.54)
@piece
def i_statue():
    box(0,0,0,.90,.90,.16,'maple2',.03);box(0,0,.16,.62,.62,.40,'cream',.03);box(0,0,.56,.72,.72,.08,'yellow',.02);ball(0,0,.88,.26,'maple');ball(0,-.04,1.24,.20,'maple')
    for e in(-1,1):lathe([(.07,0),(.05,.10),(.005,.20)],'green',(e*.11,-.02,1.38),16);ball(e*.23,-.06,.98,.08,'maple2');ball(e*.07,-.23,1.27,.022,'dark')
    ball(0,-.25,1.20,.03,'red')
@piece
def i_grove():
    base('moss',.76,.08)
    for x,y in((-.45,.35),(.35,.48),(-.10,-.12),(.45,-.30),(-.50,-.45)):rod((x,y,.07),(x,y,.12),.075,'beech',rd=.012);rod((x,y,.12),(x,y,.125),.055,'cream',rd=.002)
@piece
def i_bed():
    planter(0,0,0,1.24,1,'green2');
    for x,y,h in((-.32,.30,.62),(.30,.34,.70),(-.34,-.32,.56),(.34,-.28,.64),(0,.0,.72)):tulip(x,y,.40,h,('yellow','red','cream')[int(abs(x*10+y*7))%3],j(5));leafb(x+.08,y-.06,.40,h*.62,random.uniform(0,360))
@piece
def i_balloon():
    base('maple2',.60,.10);crate(0,0,.36,.40,.40,.30,'yellow','beech');[rod((a*.19,b*.19,.60),(a*.15,b*.15,1.08),.016,'string') for a in(-1,1) for b in(-1,1)];[tube([(e*.55,0,.10),(e*.2,0,.42)],.014,'string') for e in(-1,1)];[rod((e*.55,0,.08),(e*.55,0,.18),.035,'green') for e in(-1,1)]
@piece
def i_merry():
    disc(.15,0,.84,'yellow');disc(1.14,1.05,.86,'cream')
    for i in range(12):
        a=(i+.5)*30;ball(.86*math.cos(R(a)),.86*math.sin(R(a)),1.09,.045,'yellow')
    n=12;H=.46
    for i in range(n):
        with at(0,0,1.13,i*30):
            me=bpy.data.meshes.new('w');t=R(15);r=.88;me.from_pydata([(r*math.cos(-t),r*math.sin(-t),0),(r*math.cos(t),r*math.sin(t),0),(0,0,H),(r*math.cos(-t),r*math.sin(-t),.04),(r*math.cos(t),r*math.sin(t),.04),(0,0,H+.04)],[],[(3,4,5),(0,1,4,3),(1,0,2)]);me.update();uvbox(me,0);put(me,('green','cream')[i%2],.006,2)
    rod((0,0,1.55),(0,0,1.68),.05,'maple');ball(0,0,1.72,.08,'yellow')
@piece
def i_dial():
    disc(.12,0,.70,'maple2');disc(.17,.11,.58,'cream')
    for i in range(12):a=i*30;rod((.46*math.cos(R(a)),.46*math.sin(R(a)),.165),(.46*math.cos(R(a)),.46*math.sin(R(a)),.185),.05 if i%3==0 else .03,'yellow' if i%3==0 else 'green')
    ext([(-.30,0),(.18,0),(.18,.46)],.05,'green2',(0,.02,.17),'l',bev=.01)
@piece
def i_swing():
    for e in(-.6,.6):
        for f in(-1,1):rod((e,f*.42,0),(e,f*.02,1.12),.045,'green')
    rod((-.70,0,1.14),(.70,0,1.14),.05,'yellow')
    for e in(-.27,.27):
        for f in(-.12,.12):rod((e+f,0,.36),(e+f,0,1.12),.010,'string')
        box(e,0,.33,.32,.19,.05,('red','maple')[e>0],.014)
@piece
def i_mhouse():
    # 버섯 집
    vase(.72,0,[.36,.36,.42,.50],'cream');door(0,.02,.32,.52,-.44);
    with at(0,0,0,62):win(0,.24,.20,.26,-.42)
    lathe([(.42,.62),(.80,.64),(.88,.70),(.84,.84),(.66,1.06),(.38,1.22),(.001,1.28)],'red',n=56)
    for a,t,r in((-90,.30,.12),(-50,.72,.09),(-125,.75,.10),(-10,.35,.12),(30,.75,.08),(-70,1.05,.07)):q=(.86*math.cos(t),.70+.56*math.sin(t));x,y=q[0]*math.cos(R(a)),q[0]*math.sin(R(a));ball(x,y,q[1]-.02,r,'cream',(1,1,.55))
    chimney(.30,.30,1.0,.34,.07)
@piece
def i_thouse():
    vase(1.0,0,[.16,.15,.18,.28],'beech');box(0,0,.95,1.04,.94,.08,'yellow',.02);house(.66,.60,.50,'cream',1.03);door(-.06,1.03,.22,.36,-.30);win(0,1.16,.20,.24,.33,'r');gable(.66,.60,.36,'green',.12,.06,1.52,n=4)
    for x,y,z,r in((-.58,.36,1.08,.24),(.52,.42,1.0,.26),(-.1,.52,1.46,.26)):ball(x,y,z,r,'green')
    for e in(-.10,.10):rod((.34+e,-.62,0),(.34+e,-.46,.98),.022,'maple')
    for i in range(6):z=.10+i*.16;rod((.22,-.60+z*.16,z),(.46,-.60+z*.16,z),.018,'yellow')
@piece
def i_vane():
    disc(.13,0,.46,'green');rod((0,0,.12),(0,0,1.36),.055,'cream');bead(.24,.12,.10,'yellow');rod((0,.02,1.30),(0,-.10,1.30),.05,'beech');tulip(-.38,-.24,.10,.40);tulip(.36,-.26,.10,.34,'red')
@piece
def i_pit():
    base('beech',.76,.08)
    for r,h in((.54,.10),(.44,.07)):lathe([(r,.07),(r,h+.02),(r-.07,h+.02),(r-.09,.075)],'walnut',(-.12,-.10,0),40)
    rod((-.12,-.10,.07),(-.12,-.10,.085),.36,'dark',rd=.003)
    rod((.46,-.38,.08),(.50,-.34,.70),.028,'maple');box(.455,-.39,.06,.20,.04,.20,'green2',.012);crate(-.52,.46,.08,.30,.26,.18,'yellow')
@piece
def i_kiln():
    base('maple2',.76,.08);lathe([(.60,.07),(.60,.34),(.52,.56),(.34,.78),(.20,.86),(.18,1.10),(.22,1.14),(.22,1.20),(.12,1.20)],'red',n=48);[bead(z+.06,z,r,'cream') for z,r in((.10,.635),(.36,.60))];A=arch(.34,.40,10);ext(A,.10,'lit',(0,-.56,.07),'l',bev=0);ext(arch(.48,.48,10),.12,'maple',(0,-.55,.07),'l',[A],bev=.012);[box(.56,-.30+i*.18,.08+0*i,.16,.15,.09,'orange',.012) for i in range(3)];box(.56,-.21,.17,.16,.15,.09,'orange',.012)
@piece
def i_o_kiln():
    base('green',.80);lathe([(.64,.07),(.62,.36),(.48,.68),(.26,.92),(.14,1.0),(.14,1.20),(.18,1.22),(.18,1.28),(.10,1.28)],'maple',n=48);[bead(z+.05,z,r,'yellow') for z,r in((.10,.665),(.52,.59))];A=arch(.32,.38,10);ext(A,.10,'lit',(0,-.58,.07),'l',bev=0);ext(arch(.46,.46,10),.12,'green2',(0,-.57,.07),'l',[A],bev=.012)
@piece
def i_saw():
    base('maple2',.78,.07)
    for x in(-.62,.62):
        for y in(-.46,.46):rod((x,y,.06),(x,y,.98),.045,'green')
    gable(1.32,1.02,.40,'yellow',.12,.07,.96,'x')
    box(-.05,-.10,.07,1.0,.44,.30,'maple',.02);rod((-.52,-.10,.44),(.46,-.10,.44),.085,'beech');P=[]
    for i in range(18):
        for a,q in((0,1),(.5,.84)):w=(i+a)/18*2*math.pi;P.append((.20*q*math.cos(w),.20*q*math.sin(w)))
    ext(P,.02,'cream',(.18,-.10,.46),'r',bev=.003)
    for i in range(3):rod((-.40,.34,.13+0),(.40,.34,.13),.001,'beech') if 0 else rod((-.45,.28+.15*(i%2),.14+.13*(i//2)),(.45,.28+.15*(i%2),.14+.13*(i//2)),.068,'beech')
@piece
def i_smith():
    base('maple2',.76,.07);house(.86,.84,.72,'maple',.07);door(-.14,.07,.34,.56,-.42);win(.0,.28,.28,.34,.43,'r');gable(.86,.84,.44,'green2',.13,.075,.78);chimney(-.22,.22,1.0,.48,.10)
    with at(.60,-.42,.07):rod((0,0,0),(0,0,.20),.12,'beech');box(0,0,.20,.17,.34,.08,'dark',.02);box(0,-.02,.28,.12,.24,.05,'dark',.014)
    rod((.58,-.44,.36),(.40,-.62,.40),.018,'maple');box(.60,-.42,.33,.12,.07,.08,'yellow',.014,(0,0,45))
@piece
def i_o_forge():
    base('green',.80);box(0,.05,.07,1.02,.90,.60,'maple2',.03);box(0,.05,.66,1.14,1.02,.08,'yellow',.02);A=arch(.42,.36,12);ext(A,.10,'lit',(0,-.34,.16),'l',bev=0);ext(arch(.56,.44,12),.10,'green2',(0,-.39,.14),'l',[[(x,z+.02) for x,z in A]],bev=.014);cone(.46,.40,'green',.74,4,None,45);chimney(0,.05,1.02,.44,.12);win(.05,.24,.26,.30,.51,'r');[rod((-.60,-.52+i*.13,.12),(-.34,-.52+i*.13,.12),.05,'beech') for i in range(3)]
@piece
def i_compost():
    base('moss',.76,.06)
    for q in range(3):
        for e in(-1,1):box(0,e*.46,.07+q*.17,1.06,.07,.13,'maple2',.016);box(e*.50,0,.07+q*.17,.07,.86,.13,'maple',.016)
    box(0,0,.07,.92,.84,.36,'walnut',.03);[ball(j(.32),j(.28),.46,.10,('green','moss','beech','orange')[i%4],(1,1,.7)) for i in range(9)]
@piece
def i_o_compost_bin():
    base('green',.80)
    for q in range(4):
        for e in(-1,1):box(0,e*.44,.08+q*.165,1.02,.06,.13,('maple','yellow')[q%2],.016);box(e*.48,0,.08+q*.165,.06,.84,.13,('maple2','yellow2')[q%2],.016)
    box(0,0,.08,.90,.80,.52,'walnut',.03);[ball(j(.30),j(.28),.64,.105,('green','moss','beech','red')[i%4],(1,1,.7)) for i in range(9)]
@piece
def i_volt():
    base('maple2',.76,.09);box(-.25,0,.09,.70,.66,.58,'blue',.03,ax=2);box(-.25,0,.67,.80,.76,.08,'cream',.02)
    for y in(-.18,.18):
        with at(-.25,y,.75):[disc(.07+i*.075,.012+i*.075,.10-(i%2)*.025,('cream','yellow')[i%2]) for i in range(4)];ball(0,0,.36,.07,'yellow')
    ext([(-.03,-.12),(.09,.05),(.02,.05),(.05,.20),(-.08,.0),(-.01,.0)],.03,'yellow',(-.25,-.33,.36),'l',bev=.005);win(0,.26,.24,.28,.10,'r');rod((.44,0,.08),(.44,0,1.42),.05,'green');box(.44,0,1.28,.08,.80,.07,'maple',.016);[lathe([(.05,0),(.06,.03),(.03,.10)],'cream',(.44,y,1.35),18) for y in(-.32,.32)];tube([(.44-.69*t/12,.32*0-.32+.14*t/12,1.42-.31*t/12-.12*math.sin(t/12*math.pi)) for t in range(13)],.012,'string')
@piece
def i_cart():
    base('moss',.78,.07)
    for y in(-.16,-.54):box(0,y,.10,1.54,.05,.05,'beech',.010)
    for i in range(6):box(-.64+i*.256,-.35,.065,.12,.52,.045,'maple2',.010)
    with at(.12,-.35,.15):box(0,0,.10,.66,.36,.06,'green2',.014);crate(0,0,.15,.64,.36,.22,'yellow');[wheel((x,-.18,.10),.10,'red') for x in(-.2,.2)];[wheel((x,.27,.10),.10,'red') for x in(-.2,.2)];[ball(-.2+i*.13,.04*(-1)**i,.36,.075,('orange','red','moss','cream')[i]) for i in range(4)]
    for x in(-.6,.6):rod((x,.46,.07),(x,.46,1.0),.045,'cream')
    awning(1.44,.66,1.04,.12,('green','cream'),.36);box(0,.40,.07,.86,.20,.20,'maple',.02)
@piece
def i_yard():
    base('maple2',.78,.07)
    for x,y,c in((-.36,.34,'red'),(.40,.36,'green'),(-.36,-.40,'yellow')):
        box(x,y,.07,.50,.40,.22,'maple',.02);[rod((x+a*.24,y+b*.20,.07),(x+a*.24,y+b*.20,.68),.022,'beech') for a in(-1,1) for b in(-1,1)];cone(.46,.30,c,.66,4,'cream',45,p=(x,y));[ball(x-.14+i*.14,y-.06,.34,.065,('orange','moss','red')[i]) for i in range(3)]
    rod((.42,-.42,.07),(.42,-.42,.24),.17,'beech');wheel((.42,-.38,.42),.16,'cream','l',.04)
@piece
def i_belfry():
    base('green',.62,.08);house(.72,.72,.66,'cream',.08);door(0,.08,.32,.52,-.36);win(0,.28,.24,.32,.36,'r');box(0,0,.74,.86,.86,.08,'yellow',.02)
    for a in(-1,1):
        for b in(-1,1):rod((a*.30,b*.30,.82),(a*.30,b*.30,1.30),.045,'maple')
    lathe([(.17,.90),(.18,.92),(.12,1.08),(.09,1.16),(.001,1.20)],'yellow2',n=30);ball(0,0,.89,.04,'beech');gable(.76,.76,.40,'red',.12,.065,1.29,n=4)
@piece
def i_quarry():base('maple2',.76,.08);[box(x,y,.075,.02,1.3,.006,'beech',.001) for x,y in((-.35,0),(.1,0),(.5,0))]
@piece
def i_stepf():
    base('maple2',.76,.09);house(.82,.80,.64,'red',.09);door(-.22,.09,.32,.52,-.40)
    for i in range(3):ext([(0,0),(.30,0),(.30,.20)],.84,('green','moss')[i%2],(-.45+i*.30,.42,.73),'l',bev=.014)
    for i in range(4):box(.60,-.46+i*.22,.09,.34,.22,.13+i*.13,('maple','cream')[i%2],.022)
    chimney(.28,.26,.8,.50,.08)
@piece
def i_sand():
    crate(0,0,0,1.50,1.50,.17,'yellow','cream');box(0,0,.02,1.42,1.42,.11,'cream',.01);lathe([(.46,.12),(.30,.30),(.12,.48),(.001,.54)],'maple',(-.22,.20,0),40);lathe([(.28,.12),(.16,.26),(.001,.36)],'maple2',(.34,-.24,0),32)
    lathe([(.07,0),(.11,.20),(.09,.20),(.06,.04)],'green',(-.40,-.44,.12),24);tube([(-.40+.10*math.cos(t/10*math.pi),-.44,.32+.11*math.sin(t/10*math.pi)) for t in range(11)],.012,'red');rod((.42,.44,.12),(.52,.38,.50),.026,'maple2');ext(rrect(.15,.18,.05),.03,'red',(.40,.45,.18),'l',bev=.006)
@piece
def i_mine():
    base('green',.76,.08)
    for x,y,r,h in((-.12,.18,.60,.96),(.36,.30,.36,.60),(-.50,.10,.34,.52)):
        with at(x,y,.07,random.uniform(0,60)):ext(circ(r,7),h*.55,'maple2',(0,0,0),'t',bev=.05);ext(circ(r*.74,7),h*.45,'maple',(0,0,h*.55),'t',bev=.05)
    A=arch(.40,.50,10);ext(A,.05,'dark',(-.10,-.42,.07),'l',bev=0);[box(-.10+e*.25,-.47,.07,.09,.12,.56,'beech',.014) for e in(-1,1)];box(-.10,-.47,.62,.66,.14,.10,'yellow',.016)
    for y in(-.50,-.66):box(.30,y,.075,.92,.035,.035,'beech',.006)
    with at(.50,-.58,.10):crate(0,0,.06,.32,.24,.17,'red');[wheel((x,-.12,.06),.06,'yellow',t=.04) for x in(-.09,.09)];[ball(x,0,.22,.07,'yellow') for x in(-.07,.07)]
@piece
def i_glassw():
    base('maple2',.72,.09);lathe([(.52,.08),(.50,.34),(.42,.52),(.30,.60)],'blue',(-.16,.10,0),44);lathe([(.56,.56),(.57,.60),(.34,.80),(.13,.98),(.12,1.14),(.001,1.15)],'cream',(-.16,.10,0),44);ext(arch(.30,.30,10),.06,'lit',(-.16,-.40,.12),'l',bev=0);ext(arch(.42,.36,10),.08,'yellow',(-.16,-.39,.10),'l',[[(x,z+.02) for x,z in arch(.30,.30,10)]],bev=.01)
    for x,y,h,m in((.46,-.34,.32,'blue'),(.54,.08,.42,'orange'),(.24,-.54,.24,'green')):lathe([(.075,0),(.10,h*.35),(.045,h*.70),(.045,h*.92),(.065,h)],m,(x,y,.09),24)
@piece
def i_partf():
    base('maple2',.76,.09);house(.94,.82,.58,'green',.09);box(-.0,0,.67,1.04,.92,.08,'yellow',.02);gear((-.24,-.41,.40),.20);gear((.17,-.41,.36),.25,.07,'cream','l',12,'red');win(0,.26,.30,.28,.47,'r',top=False);chimney(-.28,.22,.75,.44,.09);box(.60,-.40,.09,.26,.34,.13,'maple',.02);gear((.55,-.42,.23),.10,.04,'yellow','t' if 0 else 'l',8)
@piece
def i_bank():
    base('maple2',.76,.07);box(0,0,.07,1.24,1.10,.10,'cream',.02);box(0,.06,.17,1.0,.80,.66,'maple',.02,ax=2);door(0,.17,.32,.52,-.34)
    for x in(-.50,-.25,.25,.50):rod((x,-.46,.17),(x,-.46,.84),.055,'cream');bead(.23,.17,.08,'yellow',(x,-.46))
    for y in(-.14,.18,.46):rod((.56,y,.17),(.56,y,.84),.05,'cream')
    box(0,0,.83,1.26,1.12,.09,'yellow',.02);ext([(-.60,0),(.60,0),(0,.36)],1.0,'green',(0,.50,.92),'l',bev=.02);ext(circ(.10,28),.04,'yellow',(0,-.50,1.05),'l',bev=.008)
@piece
def i_plant():
    base('maple2',.76,.09);house(1.04,.84,.80,'green2',.09);box(0,0,.89,1.16,.96,.08,'yellow',.02)
    for x,h,r in((-.26,.62,.17),(.24,.46,.14)):vase(.95+h,.95,[r*.86,r*.74,r*.86,r*1.12],'cream',(x,.20));bead(.95+h+.05,.95+h-.03,r*.98,'red',(x,.20))
    win(-.32,.34,.24,.34,-.42);win(.32,.34,.24,.34,-.42);win(0,.34,.30,.38,.52,'r');box(0,-.62,.06,1.24,.28,.05,'water',.01);[rod((x,-.66,.07),(x,-.66,.66),.035,'beech') for x in(-.2,.2)]
@piece
def i_lake():
    for y in(-.86,.86):box(0,y,0,1.90,.18,.20,'maple',.03)
    for x in(-.86,.86):box(x,0,0,.18,1.56,.20,'maple',.03)
    box(0,0,.02,1.60,1.60,.13,'water',.004);[tube([(x+l*(t/12-.5),y+.02*math.sin(t*1.1),.156) for t in range(13)],.012,'cream') for x,y,l in((-.3,-.35,.5),(.2,.05,.6),(-.25,.5,.4))]
    for x,y in((-.42,.30),(.32,-.42),(.1,.5)):rod((x,y,.15),(x,y,.172),.14,'green',rd=.006);
    ball(-.42,.30,.21,.055,'yellow');vase(.68,.15,[.10,.10,.12,.15],'cream',(.52,.52));bead(.46,.38,.135,'red',(.52,.52));rod((.52,.52,.68),(.52,.52,.80),.08,'bulb');cone(.17,.18,'green',.80,8,'yellow',0,p=(.52,.52))
@piece
def i_fount():
    lathe([(.70,0),(.72,.04),(.72,.18),(.68,.22),(.60,.22),(.58,.18)],'maple',n=56);rod((0,0,.10),(0,0,.185),.59,'water',rd=.004,n=48);vase(.62,.16,[.11,.08,.09,.15],'cream');lathe([(.08,.60),(.26,.66),(.35,.76),(.33,.79),(.28,.75)],'yellow',n=44);rod((0,0,.70),(0,0,.755),.29,'water',rd=.003,n=40);bead(.34,.28,.13,'green')
@piece
def i_water():
    for a in(-1,1):
        for b in(-1,1):rod((a*.38,b*.38,0),(a*.30,b*.30,.76),.05,'beech')
    [rod((-.36,s*.36,.30),(.36,s*.36,.30),.025,'maple') for s in(-1,1)];rod((0,0,.70),(0,0,1.22),.46,'maple',rd=.02,n=44);[bead(z+.07,z,.49,m) for z,m in((.80,'yellow'),(1.06,'green'))];cone(.56,.26,'green',1.21,12,None,0);rod((0,0,1.38),(0,0,1.44),.05,'yellow')
@piece
def i_robot():disc(.06,0,.62,'maple2');lathe([(.44,.058),(.44,.066),(.40,.066),(.40,.058)],'yellow',n=48)
@piece
def i_snack():
    base('maple2',.70,.05);house(1.02,.84,.86,'orange',.05);box(0,0,.90,1.14,.96,.08,'cream',.02);door(-.28,.05,.32,.54,-.42);win(0,.34,.32,.38,.51,'r');chimney(-.32,.18,.97,.48,.12);[ball(x,.18,z,r,'cream') for x,z,r in((-.32,1.62,.11),(-.22,1.78,.085))];lathe([(.12,.97),(.28,1.18),(.30,1.22),(.25,1.22),(.10,1.02)],'green',(.28,.05,0),36);box(.20,-.62,.05,.60,.24,.11,'green2',.02);[ball(.02+i*.18,-.62,.22,.07,('yellow','red','cream')[i]) for i in range(3)]
@piece
def i_wheel():
    box(0,0,0,1.30,.80,.11,'moss',.03)
    for y in(-.26,.26):
        for e in(-1,1):rod((e*.48,y,.10),(e*.02,y,1.30),.045,'maple')
    rod((0,-.34,1.28),(0,.34,1.28),.055,'yellow')
@piece
def i_house():
    # 문을 열어 둔 인형 집: 안이 보인다
    base('maple2',.74,.06);w,d,h=1.04,.86,.96
    with at(0,0,.06):
        box(0,d/2-.045,.01,w-.10,.06,h-.02,'cream',.012,ax=2);box(-w/2+.03,0,0,.06,d,h,'maple',.012,ax=2);box(w/2-.03,0,0,.06,d,h,'maple',.012,ax=2);box(0,-.005,.004,w-.10,d-.03,.05,'maple2',.01);box(0,.02,.50,w-.08,d-.10,.045,'maple',.008);win(0,.30,.30,.38,w/2,'r')
        # 아래층: 탁자, 의자, 서랍장 / 위층: 침대, 등
        rod((-.16,-.06,.05),(-.16,-.06,.20),.03,'beech');rod((-.16,-.06,.20),(-.16,-.06,.235),.15,'maple');[box(-.36+q*.40,-.12,.05,.11,.11,.12,'yellow',.01) for q in(0,1)];box(.32,.18,.05,.26,.24,.30,'green',.014);[knob((.32,.06,.13+q*.12),.014) for q in(0,1)]
        box(-.14,.06,.545,.52,.34,.09,'yellow',.02);box(-.33,.06,.63,.13,.28,.05,'cream',.02);rod((.32,.10,.545),(.32,.10,.72),.02,'beech');lathe([(.10,.70),(.06,.84)],'cream',(.32,.10,0),20)
    gable(w,d,.48,'green',.12,.075,1.02,'y');chimney(.24,.16,1.18,.42,.075)
@piece
def i_mush():
    planter(0,0,0,1.20,0,'maple2')
    for x,y,h,r in((-.30,.26,.40,.20),(.28,.32,.46,.22),(-.02,-.02,.34,.19),(-.36,-.30,.30,.17),(.34,-.22,.32,.18),(.02,-.40,.22,.14)):
        with at(x,y,.38):rod((0,0,0),(0,0,h),r*.34,'cream');lathe([(r*.4,h-.04),(r,h-.02),(r*.96,h+r*.35),(r*.5,h+r*.80),(.001,h+r*.90)],'red',n=30);[ball(r*.72*math.cos(R(a)),r*.72*math.sin(R(a)),h+r*.56,r*.17,'cream',(1,1,.6)) for a in(-90,-20,-150)];ball(0,0,h+r*.88,r*.16,'cream',(1,1,.6))
@piece
def i_berry():
    crate(0,0,0,1.24,1.24,.26,'yellow');[box(-.42+i*.42,0,.10,.30,1.06,.16,'walnut',.04) for i in range(3)]
    for i in range(3):
        for k in range(4):x,y=-.42+i*.42,-.42+k*.28;[leafb(x,y,.24,.20,a) for a in(0,120,240)];lathe([(.004,0),(.06,.06),(.085,.13),(.06,.17),(.001,.18)],'red',(x+.05,y-.05,.25),20);ball(x+.05,y-.05,.43,.03,'green2')
@piece
def i_pump():
    crate(0,0,0,1.24,1.24,.24,'maple2');box(0,0,.10,1.12,1.12,.12,'walnut',.03)
    for x,y,r in((-.30,.28,.24),(.30,.30,.27),(-.28,-.30,.22),(.30,-.28,.25)):
        with at(x,y,.22):[ball(r*.42*math.cos(R(a*45)),r*.42*math.sin(R(a*45)),r*.70,r*.70,'orange',(.75,.75,1)) for a in range(8)];rod((0,0,r*1.25),(.03,0,r*1.70),.03,'green2')
@piece
def i_sun():
    crate(0,0,0,1.24,1.24,.24,'green2');box(0,0,.10,1.12,1.12,.12,'walnut',.03)
    for x,y,h in((-.32,.30,1.02),(.30,.34,1.14),(-.28,-.30,.80),(.32,-.28,.92)):
        rod((x,y,.2),(x,y,h),.028,'green2');[leafb(x,y,.30+q*.2,.30,q*140+20,lean=45) for q in(0,1)]
        with at(x,y,h,-45+90,0,0):
            for i in range(12):a=i*30;ball(.19*math.cos(R(a)),-.02+0,.19*math.sin(R(a)),.075,'yellow',(1,.45,1)) if 0 else None
        c=V((x,y,h));n=V((1,-1,.55)).normalized();u=V((1,1,0)).normalized();v=n.cross(u)
        for i in range(12):a=R(i*30);q=c+u*.19*math.cos(a)+v*.19*math.sin(a);ball(*q,.072,'yellow')
        rod(c-n*.04,c+n*.07,.145,'walnut',rd=.03)
def drawer(rows=3,crop=0):
    # 당근이 자라는 서랍
    crate(0,0,0,1.40,1.40,.28,'yellow');knob((0,-.73,.14),.055,'maple');knob((.73,0,.14),.055,'maple','r')
    for i in range(rows):y=-.46+i*.92/(rows-1);box(0,y,.12,1.24,.26 if rows>3 else .34,.13,'walnut',.05)
@piece
def i_field():drawer(3)
@piece
def i_o_plot():base('green',.84,.05);drawer(4)
@piece
def i_o_shelter():
    base('green',.80);house(1.20,1.02,.86,'maple',.07);door(-.26,.07,.36,.64,-.51);win(.30,.32,.30,.40,-.51);win(0,.32,.34,.44,.60,'r');gable(1.20,1.02,.60,'green2',.16,.085,.92);chimney(.34,.22,1.18,.50,.10);planter(.62,-.62,.07,.26,1)
@piece
def i_o_room():
    base('yellow',.80);house(1.12,1.0,1.44,'cream',.07);[box(0,0,z,1.18,1.06,.07,'maple2',.016) for z in(.74,1.46)];door(-.24,.07,.34,.56,-.50);win(.28,.24,.28,.36,-.50);[win(u,.92,.26,.38,-.50) for u in(-.28,.28)];win(0,.24,.32,.38,.56,'r');win(0,.92,.32,.38,.56,'r');gable(1.12,1.0,.62,'green',.16,.085,1.52);chimney(.32,.22,1.80,.46,.09);awning(.52,.24,.76,.10,('red','cream'),-.62,4) if 0 else None
@piece
def i_o_latrine():base('moss',.80);house(.70,.66,1.0,'maple2',.07);door(0,.07,.40,.74,-.33);ext(circ(.055,16),.03,'yellow',(0,-.36,.62),'l',bev=.004);win(0,.62,.22,.24,.35,'r');gable(.70,.66,.32,'green',.13,.07,1.06,n=4)
@piece
def i_o_stove():
    base('maple2',.80);box(0,.02,.07,1.04,.78,.56,'green',.03);box(0,.02,.62,1.14,.88,.07,'cream',.02);A=arch(.38,.32,10);ext(A,.06,'lit',(-.2,-.365,.16),'l',bev=0);ext(arch(.50,.40,10),.08,'yellow',(-.2,-.36,.13),'l',[[(x,z+.03) for x,z in A]],bev=.012);[knob((.22+i*.16,-.37,.48),.03,'red') for i in range(2)]
    rod((-.24,-.04,.69),(-.24,-.04,.92),.20,'red',rd=.03);rod((-.24,-.04,.92),(-.24,-.04,.95),.21,'maple');ball(-.24,-.04,.98,.04,'yellow');rod((.26,.0,.69),(.26,.0,.74),.17,'yellow');chimney(.36,.30,.68,.62,.08)
@piece
def i_o_loom():
    base('maple2',.80)
    for x in(-.54,.54):rod((x,-.32,.07),(x,-.32,.96),.05,'maple');rod((x,.36,.07),(x,.36,1.30),.05,'maple');rod((x,-.32,.92),(x,.36,1.24),.04,'maple2');ball(x,.36,1.33,.06,'yellow')
    rod((-.64,-.32,.94),(.64,-.32,.94),.055,'green');rod((-.64,.36,1.26),(.64,.36,1.26),.055,'green')
    for i in range(17):x=-.44+i*.055;rod((x,-.32,1.0),(x,.36,1.32),.011,'cream')
    for i,m in enumerate(('red','yellow','green','cream','red')):
        with at(0,-.27+i*.085,1.025+i*.04,0,25.2):box(0,0,0,.94,.088,.022,m,.008,ax=0)
    lathe([(.14,0),(.17,.10),(.13,.20)],'beech',(.44,-.62,.07),24);[ball(.40+q*.09,-.62+q*.03,.30,.085,('red','yellow')[q]) for q in(0,1)]
@piece
def i_o_potter_wheel():base('green',.80);rod((0,0,.07),(0,0,.34),.15,'beech');rod((0,0,.33),(0,0,.41),.48,'maple',rd=.02,n=48);vase(.94,.41,[.15,.11,.18,.25,.22,.14],'orange');bead(.97,.92,.165,'cream');vase(.36,.07,[.12,.10,.15,.10],'red',(.52,-.52))
@piece
def i_o_mill():
    base('maple2',.80);lathe([(.50,.07),(.38,1.08)],'cream',(0,.05,0),48);[bead(z+.07,z,r,'yellow') for z,r in((.10,.52),(.98,.42))];
    with at(0,.05,0):cone(.54,.56,'green',1.05,10,'yellow',18);door(0,.07,.30,.54,-.47)
    with at(0,.05,0,90):win(0,.44,.20,.28,-.445)
    with at(0,-.54,1.06):sails(.86,28)
def sails(L,a0,m='maple'):
    for k in range(4):
        a=R(a0+k*90);c,s=math.cos(a),math.sin(a);q=lambda u,v:(u*c-v*s,u*s+v*c);ext([q(-.025,0),q(.025,0),q(.025,L),q(-.025,L)],.04,'beech',(0,0,0),'l',bev=.006);ext([q(.03,L*.24),q(.24,L*.24),q(.24,L*.98),q(.03,L*.98)],.025,'cream',(0,.005,0),'l',bev=.006)
        for t in(.38,.56,.74,.90):ext([q(.03,L*t),q(.25,L*t),q(.25,L*t+.026),q(.03,L*t+.026)],.035,m,(0,-.003,0),'l',bev=.004)
    rod((0,.04,0),(0,-.09,0),.09,'yellow')
@piece
def i_o_pump():
    base('green',.80);disc(.14,.07,.24,'maple2',(.1,.1));rod((.1,.1,.12),(.1,.1,.84),.125,'red');bead(.90,.80,.17,'yellow',(.1,.1));ball(.1,.1,.96,.12,'red');rod((.1,.05,.60),(.1,-.28,.56),.05,'yellow');rod((.1,-.27,.58),(.1,-.27,.46),.045,'yellow');rod((.1,.12,.98),(.1,.66,1.16),.032,'beech');ball(.1,.68,1.17,.055,'maple');lathe([(.15,0),(.20,.24),(.17,.24),(.14,.05)],'maple',(.08,-.40,.07),30);bead(.22,.17,.205,'green2',(.08,-.40))
    rod((.08,-.40,.2),(.08,-.40,.26),.165,'water',rd=.003)
@piece
def i_o_cistern():
    base('moss',.80);[rod((x,y,.07),(x*.92,y*.92,.60),.055,'beech') for x in(-.38,.38) for y in(-.38,.38)]
    with at(0,0,.56):
        for i in range(16):
            with at(0,0,0,i*22.5):box(0,-.47,0,.188,.07,.60,('maple','maple2')[i%2],.018,ax=2)
        rod((0,0,.01),(0,0,.58),.45,'maple2');[bead(z+.06,z,.525,m) for z,m in((.10,'yellow'),(.44,'green'))]
    cone(.62,.38,'green',1.15,12,'yellow',0);rod((0,-.50,.66),(0,-.62,.64),.03,'yellow')
@piece
def i_o_waterwheel():
    base('blue',.80,.06);
    with at(-.24,.20,0):house(.76,.76,.84,'cream',.06);door(-.06,.06,.28,.50,-.38);gable(.76,.76,.44,'green',.13,.07,.88,n=4)
    with at(.40,-.12,.52,90):spokew(.50,8,'maple','yellow')
    [tube([(-.72+t*.12,-.70+i*.13+.02*math.sin(t*1.1),.075) for t in range(13)],.013,'cream') for i in range(2)]
def spokew(r,n,m='maple',m2='yellow',ph=0,w=.20):
    for y in(-w/2,w/2):ext(circ(r*.90,44),.035,m,(0,y+.017,0),'l',[circ(r*.76,44)],bev=.008)
    for i in range(n):
        a=R(ph+i*360/n);c,s=math.cos(a),math.sin(a);rod((0,-w/2,0),(r*.84*c,-w/2,r*.84*s),.022,'beech')
        with at(r*.90*c,0,r*.90*s,0,0,-math.degrees(a)):box(0,0,-.018,r*.26,w+.05,.036,m2,.008)
    rod((0,w/2+.05,0),(0,-w/2-.06,0),r*.16,'red')
@piece
def i_o_solar_panel():
    base('maple2',.80);rod((0,.16,.07),(0,.16,.70),.06,'beech');box(0,.16,.07,.44,.44,.07,'green',.02)
    with at(0,.02,.66,0,36):
        box(0,0,0,1.36,.96,.07,'maple',.02)
        for i in range(4):
            for k in range(3):box(-.48+i*.32,-.30+k*.30,.065,.295,.275,.02,('blue','green')[(i+k)%2],.008)
@piece
def i_o_battery_bank():
    base('green',.80)
    for x,y,m in((-.36,.32,'red'),(.34,.36,'blue'),(-.32,-.32,'yellow'),(.36,-.30,'green2')):rod((x,y,.07),(x,y,.80),.25,m,rd=.03,n=40);bead(.66,.58,.265,'cream',(x,y));bead(.24,.18,.265,'cream',(x,y));rod((x,y,.80),(x,y,.90),.09,'yellow')
    tube([(-.36+.70*t/12,.32+.04*t/12,.90+.16*math.sin(t/12*math.pi)) for t in range(13)],.020,'string');tube([(-.32+.68*t/12,-.32+.02*t/12,.90+.16*math.sin(t/12*math.pi)) for t in range(13)],.020,'string')
@piece
def i_o_server_rack():
    base('blue',.80)
    for x,h,m in((-.36,1.36,'green'),(.34,1.12,'maple2')):
        box(x,.04,.07,.62,.62,h,m,.025,ax=2)
        for r in range(int(h/.2)):box(x,-.275,.13+r*.2,.52,.03,.15,'cream',.01);[rod((x-.17+q*.12,-.285,.205+r*.2),(x-.17+q*.12,-.305,.205+r*.2),.028,('bulb','red','green2')[(q+r)%3]) for q in range(3)]
        rod((x,.04,h+.05),(x,.04,h+.16),.05,'yellow')
@piece
def i_o_memorial():
    base('green',.80);disc(.17,.07,.50,'cream');box(0,0,.16,.50,.30,.14,'maple2',.02);ext(arch(.46,.84,16),.20,'maple',(0,.10,.29),'l',bev=.03,ax=1);
    P=[(0,-.12),(.13,.03),(.10,.12),(.05,.13),(0,.08),(-.05,.13),(-.10,.12),(-.13,.03)];ext(P,.03,'red',(0,-.10,.78),'l',bev=.008)
    for x,y,m in((-.55,-.50,'yellow'),(.55,-.52,'red'),(.60,.30,'yellow')):tulip(x,y,.07,.36,m);leafb(x+.05,y,.07,.20,30)
# ---- 길가와 집안 물건. 게임이 칸 구석에 놓는 자리에 맞춰 높이를 그대로 둔다
@piece
def i_lamp():
    with at(-.68,.68):disc(.06,0,.12,'maple2');rod((0,0,.04),(0,0,1.02),.034,'green');bead(.15,.06,.065,'yellow');ball(0,0,1.12,.13,'bulb');lathe([(.15,1.18),(.16,1.21),(.05,1.33),(.001,1.35)],'green2',n=26);ball(0,0,1.36,.032,'yellow')
@piece
def i_bench():
    with at(-.20,.78):
        for e in(-.36,.36):box(e,0,0,.08,.28,.21,'green',.016)
        [box(0,-.09+q*.095,.20,1.0,.085,.05,'maple',.014) for q in range(3)];[box(0,.15,.32+q*.12,1.0,.045,.09,'yellow',.014) for q in range(2)];[rod((e,.17,.0),(e,.17,.52),.026,'green') for e in(-.36,.36)]
@piece
def i_flag():
    with at(-.78,.78):disc(.06,0,.10,'maple2');rod((0,0,.04),(0,0,1.50),.026,'beech');ball(0,0,1.53,.05,'yellow');ext([(0,0),(.42,0),(.31,.11),(.42,.22),(0,.22)],.03,'green',(.025,0,1.22),'l',bev=.007);ext([(0,0),(.34,0),(.25,.08),(.34,.16),(0,.16)],.03,'yellow',(.025,0,1.0),'l',bev=.007)
@piece
def i_pots():
    for x,y,m,f in((-.72,.72,'yellow','red'),(-.38,.78,'green2','yellow'),(-.78,.36,'red','cream')):lathe([(.08,0),(.125,.15),(.14,.16),(.14,.20),(.11,.20)],m,(x,y,0),26);rod((x,y,.15),(x,y,.185),.105,'walnut',rd=.003);tulip(x,y,.17,.30,f);leafb(x,y,.17,.19,40);leafb(x,y,.17,.17,200)
# 집안 물건: 1.8배로 짓고 줄여 칸 구석에 둔다
def small(f):
    def g():
        with at(-.52,.52,0,0,0,0,.55):f()
    PIECE['i_p_'+f.__name__]=g;return f
def legs4(w,d,h,m='beech',r=.05):[rod((a*w/2,b*d/2,0),(a*w/2,b*d/2,h),r,m) for a in(-1,1) for b in(-1,1)]
@small
def bed():box(0,0,.12,1.5,.9,.14,'maple',.03);legs4(1.34,.74,.14,'green',.07);box(.12,0,.25,1.20,.84,.12,'yellow',.05);box(-.54,0,.27,.30,.62,.13,'cream',.05);box(-.74,0,.0,.09,.94,.52,'green',.03)
@small
def double_bed():box(0,0,.12,1.6,1.4,.16,'maple',.03);legs4(1.44,1.2,.14,'green',.08);box(.14,0,.27,1.26,1.34,.14,'red',.05);[box(-.56,y,.29,.32,.52,.15,'cream',.05) for y in(-.34,.34)];ext([(-.72,0),(.72,0),(.72,.62)]+[(.72*math.cos(t/14*math.pi),.62+.22*math.sin(t/14*math.pi)) for t in range(1,14)]+[(-.72,.62)],.10,'green',(-.86,0,0),'r',bev=.03)
@small
def storage():[box(x,y,0,.08,.08,1.3,'green',.015) for x in(-.6,.6) for y in(-.26,.26)];[box(0,0,z,1.30,.62,.07,'maple',.02) for z in(.14,.62,1.10)];[crate(x,0,z,.46,.46,.26,m,'cream') for x,z,m in((-.30,.21,'yellow'),(.30,.21,'red'),(-.30,.69,'blue'),(.30,.69,'yellow'))];ball(.2,0,1.30,.14,'green')
@small
def workbench():box(0,0,.52,1.5,.74,.11,'maple',.03);legs4(1.3,.54,.54,'beech',.06);box(0,0,.16,1.24,.50,.06,'maple2',.016);box(-.52,-.18,.63,.24,.22,.16,'green',.03);rod((.05,.05,.68),(.42,-.08,.68),.035,'beech');box(.46,-.10,.62,.12,.24,.13,'red',.02);crate(.0,.0,.22,.40,.36,.20,'yellow')
@small
def table():rod((0,0,.50),(0,0,.60),.70,'maple',rd=.03,n=48);vase(.50,.04,[.10,.09,.13,.16],'yellow');disc(.07,0,.34,'maple2');[rod((x,y,.60),(x,y,.72),.075,m) for x,y,m in((-.2,-.1,'green'),(.24,.12,'red'))]
@small
def dining_table():box(0,0,.52,1.5,.82,.09,'maple',.03);legs4(1.26,.58,.54,'green',.06);[(rod((x,y,.61),(x,y,.635),.13,'cream',rd=.008),ball(x,y,.67,.055,m)) for x,y,m in((-.42,-.18,'orange'),(.42,-.18,'red'),(-.42,.2,'moss'),(.42,.2,'yellow'))];[box(x,y,0,.30,.28,.30,'yellow',.03) for x,y in((-.42,-.74),(.42,-.74),(1.02,.0))]
@small
def chair():box(0,0,.40,.72,.70,.09,'yellow',.03);legs4(.54,.52,.42,'maple');[rod((x,.30,.44),(x,.30,1.08),.045,'maple') for x in(-.27,0,.27)];box(0,.30,.98,.74,.10,.20,'green',.04)
@small
def cradle():[ext([(-.42,.0),(-.30,-.0)]+[(.42*math.cos(math.pi+t/12*math.pi),.16+.16*math.sin(math.pi+t/12*math.pi)) for t in range(1,12)]+[(.42,0),(.34,.10),(-.34,.10)],.07,'maple2',(x,0,.05),'r',bev=.012) if 0 else rod((x,-.42,.07),(x,.42,.07),.05,'maple2') for x in(-.42,.42)];crate(0,0,.16,1.10,.66,.36,'maple','cream');box(.10,0,.36,.80,.56,.12,'yellow',.04);ext(arch(.70,.70,14),.08,'green',(-.58,0,.14),'r',bev=.02);ball(-.32,0,.54,.13,'cream')
@small
def sofa():box(0,0,.10,1.5,.72,.30,'green',.07);box(0,.32,.10,1.5,.22,.78,'green',.08);[box(x,-.02,.10,.20,.76,.54,'green2',.07) for x in(-.72,.72)];[box(x,-.08,.38,.58,.56,.14,'yellow',.05) for x in(-.30,.30)];legs4(1.3,.5,.12,'beech',.06);ball(-.34,.10,.62,.14,'red',(1,.6,1))
@small
def shelf():box(0,.16,0,1.06,.08,1.62,'maple2',.02);[box(x,0,0,.09,.42,1.66,'maple',.025) for x in(-.52,.52)];[(box(0,0,z,1.0,.40,.07,'maple',.015),bookrow(0,-.02,z+.07,.88,.34)) for z in(.06,.56,1.06)];box(0,0,1.60,1.20,.48,.09,'green',.03)
@small
def washbasin():vase(.62,0,[.13,.11,.15,.24],'maple');lathe([(.12,.56),(.38,.70),(.44,.80),(.42,.84),(.34,.80)],'cream',n=40);rod((0,0,.70),(0,0,.785),.36,'water',rd=.004,n=36);tube([(0,.36,.78),(0,.36,1.02),(0,.28,1.08),(0,.16,1.05)],.035,'yellow')
@small
def shower():box(0,0,0,1.0,.94,.10,'maple2',.03);box(0,.42,.10,1.0,.09,1.72,'cream',.02,ax=2);[box(-.375+i*.25,.36,.14,.225,.03,1.6,('blue','cream')[i%2],.008) for i in range(4)];tube([(0,.32,1.0),(0,.30,1.58),(0,.14,1.68),(0,-.02,1.62)],.035,'yellow');lathe([(.06,1.60),(.18,1.50),(.17,1.47),(.001,1.47)],'yellow',(0,-.04,0),26)
@small
def refrigerator():box(0,0,.06,.86,.78,1.66,'cream',.07,ax=2);box(0,-.40,.12,.76,.05,.94,'yellow',.03,ax=2);box(0,-.40,1.12,.76,.05,.52,'yellow',.03);[rod((-.27,-.46,z),(-.27,-.46,z+l),.028,'green') for z,l in((.60,.36),(1.20,.26))];legs4(.6,.5,.08,'beech',.06)
@small
def lamp():disc(.10,0,.27,'maple2');vase(1.26,.08,[.045,.04,.05,.08],'green');lathe([(.32,1.20),(.33,1.23),(.18,1.62),(.15,1.63),(.001,1.62)],'cream',n=36);bead(1.26,1.18,.335,'yellow');ball(0,0,1.68,.06,'yellow')
@small
def desk():box(0,0,.50,1.4,.76,.09,'maple',.03);[rod((-.58,y,0),(-.58,y,.5),.055,'beech') for y in(-.28,.28)];box(.42,0,0,.44,.64,.50,'green',.03);[(box(.42,-.33,.05+q*.23,.36,.03,.19,'yellow',.012),knob((.42,-.345,.145+q*.23),.026,'cream')) for q in range(2)];box(-.22,-.05,.59,.46,.34,.02,'page',.006);rod((.05,-.16,.62),(.20,.10,.62),.02,'red');rod((.50,.16,.59),(.50,.16,.86),.025,'beech');cone(.17,.16,'yellow',.84,12,None,0,p=(.50,.16))
@small
def school_board():[rod((x,0,0),(x,0,1.36),.05,'beech') for x in(-.62,.62)];box(0,0,.44,1.44,.08,.86,'maple',.03);box(0,-.04,.51,1.28,.05,.72,'green2',.01);[box(-.18+0*i,-.075,1.04-i*.17,.62-i*.14,.012,.035,'cream',.004) for i in range(3)];ext(circ(.12,24),.012,'yellow',(.40,-.07,.76),'l',bev=.003);box(0,-.09,.42,1.2,.12,.045,'yellow',.012)
@small
def laboratory():box(0,0,.52,1.5,.80,.10,'cream',.03);legs4(1.3,.6,.54,'blue',.06);[(lathe([(r,.62),(r,.65),(.05,.62+h),(.05,.70+h),(.07,.72+h)],m,(x,y,0),26)) for x,y,r,h,m in((-.48,0,.17,.26,'green'),(-.08,.12,.13,.20,'red'))];[rod((.28+i*.16,.0,.62),(.28+i*.16,.0,.92),.045,m) for i,m in enumerate(('yellow','blue','orange'))];box(.44,0,.70,.56,.14,.05,'maple',.012)
@small
def computer_desk():box(0,0,.50,1.5,.80,.09,'maple',.03);legs4(1.3,.6,.52,'green',.06);box(0,.10,.72,.82,.10,.56,'yellow',.05);box(0,.045,.78,.68,.03,.42,'blue',.02);rod((0,.12,.59),(0,.12,.74),.05,'beech');disc(.62,.585,.18,'maple2',(0,.12));box(0,-.22,.59,.62,.22,.05,'cream',.02);[box(-.22+i*.11,-.22,.64,.085,.12,.018,('green','red','maple')[i%3],.006) for i in range(5)]
@small
def easel():
    rod((-.42,-.18,0),(-.08,.10,1.46),.045,'beech');rod((.42,-.18,0),(.08,.10,1.46),.045,'beech');rod((0,.56,0),(0,.12,1.36),.045,'beech');box(0,-.10,.52,.86,.14,.06,'yellow',.015)
    with at(0,-.03,.58,0,-14):box(0,0,0,.88,.06,.74,'maple',.02);box(0,-.035,.05,.76,.03,.64,'page',.006);[ext(p,.015,m,(0,-.05,.05),'l',bev=.003) for p,m in(([(-.34,.04),(.34,.04),(.34,.20),(.10,.32),(-.10,.18),(-.34,.28)],'green'),([(.16+x,.48+z) for x,z in circ(.08,20)],'yellow'))]
@small
def drum():vase(.72,.08,[.42,.44,.44,.42],'red');bead(.80,.68,.45,'yellow');bead(.16,.04,.45,'yellow');rod((0,0,.76),(0,0,.81),.42,'cream',rd=.02,n=40);[rod((.445*math.cos(R(a)),.445*math.sin(R(a)),.70),(.445*math.cos(R(a+22)),.445*math.sin(R(a+22)),.14),.016,'cream') for a in range(0,360,45)];[(rod((x,-.2,.86),(x+.30,.24,.88),.024,'beech'),ball(x,-.2,.86,.05,'green')) for x in(-.18,.06)]
@small
def board_game():box(0,0,.36,1.0,1.0,.10,'maple',.03);legs4(.8,.8,.38,'green',.055);[box(-.33+i*.22,-.33+k*.22,.455,.205,.205,.014,'walnut' if (i+k)%2 else 'cream',.004) for i in range(4) for k in range(4)];[lathe([(.075,.47),(.075,.50),(.03,.56),(.045,.62),(.001,.66)],m,(x,y,0),18) for x,y,m in((-.33,.11,'red'),(.11,-.11,'yellow'),(.33,.33,'red'),(-.11,-.33,'yellow'))]
@small
def toy_box():crate(0,0,.03,1.0,.74,.52,'yellow','maple2');ball(-.24,0,.62,.20,'red');box(.20,.08,.46,.27,.27,.27,'blue',.03,(0,0,25));cone(.17,.34,'green',.44,12,'cream',0,p=(.02,-.22));ext(circ(.13,28),.025,'green',(0,-.395,.28),'l',bev=.008)
@small
def bench():box(0,-.02,.34,1.5,.52,.08,'green',.03);[box(e,0,0,.13,.46,.34,'maple',.03) for e in(-.52,.52)];box(0,.24,.52,1.5,.08,.32,'green',.03);[rod((e,.24,.34),(e,.24,.56),.04,'maple') for e in(-.52,.52)];ext([(x,z+.60) for x,z in[(0,-.05),(.09,.04),(.045,.09),(0,.05),(-.045,.09),(-.09,.04)]],.03,'yellow',(0,.19,.03),'l',bev=.006)
@small
def nursery_mat():[box(-.5+i*.5,-.5+k*.5,0,.485,.485,.08,('red','yellow','green','cream')[(i+k*3)%4],.025) for i in range(3) for k in range(3)];ball(.24,-.14,.26,.18,'yellow');box(-.36,.24,.08,.25,.25,.25,'blue',.03,(0,0,20));[disc(.08+q*.09+.085,.08+q*.09,.20-q*.045,m,(-.3,-.42)) for q,m in enumerate(('green','yellow','red'))]
@piece
def d_rail():
    for y in(-.22,.22):box(0,y,.055,1.96,.055,.055,'beech',.012)
    for i in range(7):box(-.84+i*.28,0,0,.12,.68,.055,'yellow' if i%3==1 else 'maple2',.014)
@piece
def d_cart():
    # 장난감 기차
    PIECE['d_rail']()
    with at(.02,0,.11):
        box(.05,0,.16,1.24,.42,.11,'green2',.03);rod((-.60,0,.46),(.12,0,.46),.20,'yellow',rd=.03);rod((-.66,0,.46),(-.58,0,.46),.13,'maple');rod((-.40,0,.62),(-.40,0,.86),.06,'maple');ball(-.40,0,.90,.095,'yellow');bead(.72,.64,.07,'maple2',(-.10,0));ball(-.10,0,.73,.06,'yellow')
        for x in(.20,.60):[box(x,y,.27,.07,.07,.56,'green',.014) for y in(-.17,.17)]
        box(.40,0,.27,.44,.40,.26,'green',.02);box(.40,0,.82,.58,.52,.07,'green2',.025)
        for x,r in((-.40,.15),(-.04,.15),(.42,.19)):wheel((x,-.21,r),r,'maple','l',.07);wheel((x,.28,r),r,'maple','l',.07)
@piece
def d_wood():pine(-.42,.48,0,2.1);pine(.36,.42,0,1.55,'moss','green');tree(-.32,-.34,0,1.05,'yellow');pine(.52,-.36,0,.92,'green2');rod((.02,-.62,0),(.02,-.62,.13),.11,'beech',rd=.012);rod((.02,-.62,.13),(.02,-.62,.136),.085,'cream',rd=.002)
# ======== 도는 것: 한 바퀴(또는 같은 모양이 되풀이되는 만큼)를 여러 장으로 찍는다. (장 수, 되풀이 각도, 축)
SPIN={}
def spin(k,n,deg,ax,f):
    SPIN[k]=[n,deg]
    for i in range(n):
        def g(i=i):
            a=deg*i/n
            with at(0,0,0,a if ax=='y' else 0,0,-a if ax=='z' else 0):f()
        PIECE[f's_{k}_{i}']=g
def blades():
    for i in range(6):
        with at(0,0,0,0,0,-i*60):ext([(0,.06),(.19,.16),(.22,.40),(.10,.62),(0,.58)],.035,('green','yellow','red')[i%3],(0,0,0),'l',bev=.010)
    rod((0,.04,0),(0,-.10,0),.085,'cream');rod((0,-.09,0),(0,-.13,0),.045,'yellow')
def ferris():
    for y in(-.15,.15):ext(circ(.90,56),.05,'maple',(0,y+.025,0),'l',[circ(.80,56)],bev=.010)
    for i in range(8):
        a=R(i*45);c,s=math.cos(a),math.sin(a);[rod((0,y,0),(.82*c,y,.82*s),.022,'cream') for y in(-.15,.15)];ball(.86*c,0,.86*s,.15,('yellow','green')[i%2]);rod((.86*c,-.17,.86*s),(.86*c,.17,.86*s),.028,'beech')
    rod((0,.2,0),(0,-.22,0),.10,'red')
def envelope():
    n=10
    for i in range(n):
        a0,a1=i*36-18,i*36+18;v=[];f=[];K=16
        for q in range(K+1):
            t=q/K*math.pi*.93+.01;r=.64*math.sin(t)*(1 if t<math.pi/2 else 1-.10*(t-math.pi/2));z=.70*math.cos(t)*(1 if t<math.pi/2 else 1.10)
            for w in range(5):a=R(a0+(a1-a0)*w/4);b=1+.035*math.sin(w/4*math.pi);v.append((r*b*math.cos(a),r*b*math.sin(a),z))
        f=[(q*5+w,(q+1)*5+w,(q+1)*5+w+1,q*5+w+1) for q in range(K) for w in range(4)];me=bpy.data.meshes.new('e');me.from_pydata(v,[],f);me.update();u=me.uv_layers.new(name='UVMap')
        for p in me.polygons:
            for l in p.loop_indices:c=me.vertices[me.loops[l].vertex_index].co;u.data[l].uv=(c.z*1.2,math.atan2(c.y,c.x)*.6)
        put(me,('yellow','green')[i%2])
    disc(.76,.68,.10,'maple');bead(-.66,-.76,.20,'maple2')
def horses():
    rod((0,0,0),(0,0,.90),.12,'cream');[bead(z+.07,z,.145,'yellow') for z in(.12,.72)]
    for i in range(5):
        a=i*72;b=.10+(i%2)*.12
        with at(.55*math.cos(R(a)),.55*math.sin(R(a)),0,a+90):rod((0,0,0),(0,0,.90),.017,'yellow');m=('maple','green','red','cream','blue')[i];ball(0,0,.24+b,.115,m,(1.5,.8,.85));rod((.12,0,.28+b),(.20,0,.44+b),.052,m);ball(.25,0,.46+b,.062,m,(1.4,.8,.9));[rod((x,y,.20+b),(x*1.15,y,.04+b),.024,'beech') for x in(-.10,.10) for y in(-.05,.05)];box(0,0,.33+b,.13,.15,.035,'yellow',.012)
def jets():
    for i in range(8):
        a=R(i*45);tube([(math.cos(a)*q*.055,math.sin(a)*q*.055,-.13+.30*math.sin(min(1,q/6.4)*math.pi*.86)-.0) for q in range(8)],.026,('water','cream')[i%2]);
    ball(0,0,.10,.06,'cream')
def sprinkler():
    rod((-.58,0,.06),(.58,0,.06),.035,'yellow');bead(.12,.0,.08,'green')
    for e in(-1,1):ball(e*.58,0,.04,.075,'red');[ball(e*(.63+q*.045),0,-.12-q*.14,.052-q*.010,'water') for q in range(3)]
def gearspin():gear((0,.03,0),.24,.09,'yellow','l',8,'red')
def paddle():spokew(.52,8,'maple','yellow',0,.22)
def harvester():
    with at(.34,0,0,90):
        box(0,0,.12,.46,.38,.28,'green',.05);box(-.02,0,.40,.30,.30,.24,'cream',.05);[ball(x,-.16,.52,.04,'dark') for x in(-.09,.06)];rod((-.02,0,.62),(-.02,0,.78),.018,'beech');ball(-.02,0,.80,.05,'red');[wheel((x,y,.12),.12,'maple','l',.06) for x in(-.15,.15) for y in(-.18,.24)]
    with at(-.28,0,0,90):crate(0,0,.10,.36,.34,.18,'yellow');[ball(-.08+(q%2)*.16,-.07+(q//2)*.14,.29,.075,'red') for q in range(4)];[wheel((0,y,.09),.09,'maple','l',.05) for y in(-.18,.23)]
spin('vane',10,180,'z',blades);spin('wheel',12,90,'z',ferris);spin('balloon',10,72,'y',envelope);spin('merry',20,360,'y',horses);spin('fount',5,45,'y',jets);spin('water',10,180,'y',sprinkler);spin('snack',5,45,'z',gearspin);spin('plant',6,45,'z',paddle);spin('robot',20,360,'y',harvester);spin('mill',10,90,'z',lambda:sails(.82,0))
# ======== 자라는 것: 밭 작물 네 단계(0 싹 ~ 3 다 자람), 돌산과 흙더미 1~6
def grid_(n):return [((i%n-(n-1)/2)*(1.05/n),-(i//n-(n-1)/2)*(1.05/n),i) for i in range(n*n)]
def sprout_(x,y):[leafb(x,y,.24,.13,a,'moss',35) for a in(20,200)]
def crop_(k,s):
    for x,y,i in grid_(3 if k in('berry','mush') else 2):
        if s==0:
            sprout_(x,y) if k!='mush' else ball(x,y,.27,.045,'cream');continue
        if k=='berry':
            # 당근밭: 잎이 커지고 다 자라면 주황 머리가 솟는다
            z=.24;[leafb(x,y,z+(.10 if s>2 else 0),.12+s*.065,a+i*30,('green','moss')[a%2],18) for a in(0,91,180,271)]
            if s>1:lathe([(.05,0),(.07,.04),(.055,.05+s*.035),(.02,.07+s*.035)],'orange',(x,y,.22),20)
        elif k=='sun':
            h=.25+s*.28+(i%2)*.12;rod((x,y,.24),(x,y,.24+h),.028,'green2');[leafb(x,y,.24+h*q,.24,a+i*40,'green',50) for q,a in((.35,10),(.55,190))]
            c=V((x,y,.26+h));n=V((1,-1,.5)).normalized();u=V((1,1,0)).normalized();v=n.cross(u)
            if s<3:ball(*c,.075+.02*s,'moss')
            else:[ball(*(c+u*.155*math.cos(R(a*36))+v*.155*math.sin(R(a*36))),.062,'yellow') for a in range(10)];rod(c-n*.03,c+n*.06,.12,'walnut',rd=.025)
        elif k=='pump':
            r=(.0,.10,.16,.23)[s]*(1 if i%3 else .85)
            with at(x,y,.23):[ball(r*.42*math.cos(R(a*45)),r*.42*math.sin(R(a*45)),r*.70,r*.70,'orange' if s>2 else 'moss',(.75,.75,1)) for a in range(8)];rod((0,0,r*1.25),(.03,0,r*1.75),.026,'green2');leafb(-.12,-.10,0,.20,60,'green',40)
        else:
            h=(.08+s*.07)*(1+(i%3)*.28);r=.06+s*.045;rod((x,y,.23),(x,y,.24+h),r*.40+.01,'cream');lathe([(r*.4,.22+h),(r,.235+h),(r*.95,.235+h+r*.35),(r*.5,.235+h+r*.78),(.001,.235+h+r*.88)],('red','yellow','green')[i%3],(x,y,0),26)
            if s>2:[ball(x+r*.72*math.cos(R(a)),y+r*.72*math.sin(R(a)),.235+h+r*.55,r*.17,'cream',(1,1,.6)) for a in(-90,-20)]
for k_ in('berry','sun','pump','mush'):
    for s_ in range(4):PIECE[f'k_{k_}_{s_}']=(lambda k=k_,s=s_:crop_(k,s))
def rocks_(n):
    for i,(x,z,w,h) in enumerate(((-.35,-.35,.7,.95),(.3,-.42,.62,.6),(-.45,.3,.5,.42),(.1,.05,.4,.3),(.5,.45,.26,.24),(.1,.55,.26,.2))[:n]):
        with at(x,-z,.07,i*37):
            q=5+i%3;ext(circ(w*.60,q),h*.55,('maple2','maple','cream')[i%3],(0,0,0),'t',bev=.045)
            if h>.35:ext(circ(w*.42,q,.4),h*.47,('maple','cream','maple2')[i%3],(0,0,h*.55),'t',bev=.045)
def soil_(n):
    for x,z,r,h in((.42,-.42,.34,.5),(.1,-.55,.22,.28),(-.4,-.45,.26,.34),(.55,.02,.2,.26),(-.58,.5,.2,.24),(.2,.6,.18,.22))[:n]:lathe([(r,0),(r*.96,.03),(r*.62,h*.45),(r*.26,h*.86),(.001,h)],('walnut','beech')[int(r*100)%2],(x,-z,.07),36)
for n_ in range(1,7):PIECE[f'k_quarry_{n_}']=(lambda n=n_:rocks_(n));PIECE[f'k_pit_{n_}']=(lambda n=n_:soil_(n))
