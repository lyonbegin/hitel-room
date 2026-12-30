# 게임 블록을 손으로 오려 붙인 종이로: 한 칸 2×2, 윗면 z=0
import os,sys
K_=os.environ.get('PALK','4');os.environ['OUTD']=f'/tmp/w/diy/o{K_}'
_a=sys.argv;sys.argv=['x',K_]
_b=open('/tmp/w/bake/bake.py').read().split("if __name__=='__main__':")[0]
_i=_b.index("                n=max(2,int(max(w,d)/.15));");_j=_b.index("            else:box(-w/2,-d/2,-h/2,w,d,h,c,bev=.015)",_i)
_b=_b[:_i]+"                poly(snip([(-w/2,-d/2),(w/2,-d/2),(w/2,d/2),(-w/2,d/2)],.34,.022),h,{'dwood':'g2','wood':'g1','cream':'g1','white':'g1'}.get(c,c),(0,0,-h/2),'t',bev=.008)\n"+_b[_j:]
exec(_b)
_sun,_world=sun,world
_d=open('/tmp/w/diy/diy.py').read();_i0=_d.index('PAL={');_i1=_d.index('def mix_(');_i2=_d.index("for k,v in dict(s1=Q['s1']");_i3=_d.index('# ---- 오리기');_i4=_d.index('# ---- 장면')
exec(_d[_i0:_i1]);exec(_d[_i1:_i2]);MSRC=_d[_i2:_i3];exec(_d[_i3:_i4]);sys.argv=_a
SUB=dict(coral='r0',red='r1',pink='w1',cream='w0',white='wh',mus='a0',teal='t0',navy='m2',mint='g0',plum='r1',leaf='t1',leaf2='t2',green='t0',brown='tr',stone='k0',stone2='k1',sand='g0',soil='tr',ink='m2',steel='k1',ltblue='s2',tin='k1',rust='r1',wood='kr',dwood='tr',pale='wh',kraft='kr',kraft_c='kr',trim='wh',A='w0',E='r0',sea='s2',pages='nb',pen1='a0',pen2='r0',pen3='t1',wp0='nb',wp1='nb',wp2='nb',grid='nb',line='nb',cloud='wh',eraser='r0',lead='m2',pg0='nb',pg1='nb',pg2='wh',lit_p='lit',lit0='lit',lit1='lit',lit2='lit',ruler='a0',gold='brass',wire='str',blb='bulb',glowg='bulb',glass='s2',fz='wh')
def setup_dp():
    for o in list(bpy.data.objects):bpy.data.objects.remove(o)
    for b in(bpy.data.meshes,bpy.data.curves,bpy.data.materials,bpy.data.cameras,bpy.data.lights):
        for x in list(b):b.remove(x)
    MT.clear();G[0]=None;LAMPS.clear();exec(MSRC,{**globals(),'MT':MT});card('bulb','#ffc56a',emit=2.2)
    for a,b in SUB.items():MT[a]=MT[b]
    for k in('lit','bulb'):aov(MT[k],(1,1))
def sun(*a,**k):_sun((-.62,-1.0,.92),5.2,Q['l'],1.4)
def world(*a,**k):_world(mix_(Q['d'],Q['s1'],.3),.42)
PIECE.clear()
def sheetc(s,z,h,m,jt=.035,step=.42,n=1):return poly(snip([(-s,-s),(s,-s),(s,s),(-s,s)],step,jt),h,m,(0,0,z),'t',bev=.010)
def facing(x,y,z,fn,rz=45,s=1):group(x,y,z,rz,0,0,s);fn();end()
def patch(x,y,r,m,z=.0,n=9,t=.02):
    P=[(x+r*random.uniform(.75,1.1)*math.cos(i/n*6.2832),y+r*random.uniform(.75,1.1)*math.sin(i/n*6.2832)) for i in range(n)];return poly(P,t,m,(0,0,z),'t',bev=.004)
def base(a='g0',b='g1'):
    # 윗장: 색지 두 장을 겹쳐 붙임
    sheetc(1.0,-.20,.10,b,.03);sheetc(.985,-.095,.095,a,.030)
def tufts(L,s=.34):
    for x,y in L:facing(x,y,0,lambda:grass(0,0,0,s*random.uniform(.85,1.2),('t1','t0','t2'),5))
def flower(x,y,m,s=1):cyl((x,y,0),(x,y,.24*s),.016,'t0',6);facing(x,y,0,lambda:button((0,-.03,.30*s),.085*s,m))
@piece
def top0():base();patch(-.35,.3,.34,'g1');patch(.45,-.4,.26,'g1');tufts([(.62,.55)])
@piece
def top1():
    # 돌길 조각
    base()
    for i in range(4):
        for k in range(4):
            if random.random()<.86:x,y=-.72+i*.48+j(.04)+(.12 if k%2 else -.06),-.72+k*.48+j(.04);poly(snip([(x-.20,y-.19),(x+.19,y-.20),(x+.20,y+.18),(x-.18,y+.20)],.3,.035),.03,f'k{random.randrange(3)}',(0,0,0),'t',bev=.006)
@piece
def top2():
    base('g0','g1');patch(-.2,.1,.62,'t2',n=13);patch(.3,-.35,.42,'t1',.02,11);tufts([(-.6,.5),(.1,.55),(-.45,-.35),(.62,.1),(.2,-.6)],.42)
    for x,y,m in((-.15,-.1,'btn0'),(.45,.5,'btn1'),(-.68,-.05,'btn2'),(.7,-.5,'btn1')):flower(x,y,m,1.15)
@piece
def top3():
    # 큰 단추 광장
    base();cyl((0,0,0),(0,0,.03),.84,'g2',30);cyl((0,0,.03),(0,0,.05),.74,'wh',30);button((0,0,.05),.52,'btn0','t',.3)
@piece
def top4():
    # 조각 색지 마당
    base();X=[-.86,-.30,.28,.86];V=[[(x+(j(.10) if 0<i<3 else 0),y+(j(.10) if 0<k<3 else 0)) for k,y in enumerate(X)] for i,x in enumerate(X)];C=('r0','a0','wh','t1','w1','m1','a1','g2')
    for i in range(3):
        for k in range(3):
            q=[V[i][k],V[i+1][k],V[i+1][k+1],V[i][k+1]]
            for T in((q[0],q[1],q[2]),(q[0],q[2],q[3])):c=(sum(p[0] for p in T)/3,sum(p[1] for p in T)/3);poly([(c[0]+(p[0]-c[0])*.95,c[1]+(p[1]-c[1])*.95) for p in T],.022,random.choice(C),(0,0,0),'t',bev=.003)
@piece
def top5():
    base('g1','g2');patch(.1,.2,.5,'g0',n=11);o=poly(torn(.62,.15,5,.02),.008,'tapec',(-.5,-.62,.0),'t',bev=0);o.rotation_euler=(0,0,.35);tufts([(-.62,.6)])
@piece
def top6():
    # 만들다 둔 자리: 연필, 클립, 테이프 롤
    base('g0','g1');cyl((-.72,-.35,.06),(.18,.42,.06),.055,'a0',6,bev=.004,smooth=False);cyl((.18,.42,.06),(.29,.514,.06),.055,'wood2',14,.012);cyl((.27,.497,.06),(.30,.522,.06),.016,'pencil',8,.003)
    g=[(.5+.24*math.cos(i/28*6.2832),-.45+.24*math.sin(i/28*6.2832)) for i in range(28)];poly(g,.17,'tapec',(0,0,0),'t',[[(.5+.15*math.cos(i/24*6.2832),-.45+.15*math.sin(i/24*6.2832)) for i in range(24)]],bev=.006)
    P=[(-.55+x*.4,-.1+y*.4) for x,y in((0,0),(0,.9),(.15,1.05),(.3,.9),(.3,-.05),(.2,-.15),(.1,-.05),(.1,.7))];line([(a,b+.35,.03) for a,b in P],.018,'steel')
@piece
def top7():
    # 공책 종이를 테이프로
    base('g0','g1');o=poly(snip([(-.62,-.55),(.62,-.6),(.6,.6),(-.6,.58)],.3,.03),.018,'nb',(0,0,0),'t',bev=.003)
    for i in range(8):line([(-.55,-.42+i*.13,.022),(.55,-.44+i*.13,.022)],.006,'m1')
    for x,y,r in((-.6,.55,.8),(.6,-.56,.8)):o=poly(torn(.34,.12,5,.015),.008,'tape',(x,y,.018),'t',bev=0);o.rotation_euler=(0,0,r)
def landstack(ms,z0=-1.56,z1=-.2,h=.225,tape_=False):
    # 땅: 두꺼운 판지를 켜켜이 쌓아 붙였다. 켜마다 색이 다르다
    n=round((z1-z0)/h)
    for i in range(n):sheetc(1.0-random.uniform(0,.075)-(.05 if i==0 else 0),z0+i*h,h*.94,ms[(n-1-i)%len(ms)] if ms[0]!='grad' else ('g1','g1','g2','g2','g3','g3')[min(5,int((n-1-i)*6/n))],.05,.36)
@piece
def body0():landstack(['grad'])
@piece
def body1():
    landstack(['grad']);tape(-.45,-1.03,-1.15,.17,.62,'l',.5);tape(1.03,.35,-1.05,.17,.6,'r',-.4,'tapec');button((.5,-1.02,-.72),.13,'btn1');clip((1.03,-.45,-.95),.17,'r',.4)
@piece
def body2():
    # 흙 속에 돌이 박힌 땅
    landstack(['grad'])
    for f in 'lr':
        for u,z,s in((-.55,-1.25,.24),(-.1,-.78,.20),(.42,-1.18,.27),(.66,-.62,.17),(-.7,-.62,.15)):
            P=[(s*random.uniform(.8,1.1)*math.cos(i/7*6.2832),s*.8*random.uniform(.8,1.1)*math.sin(i/7*6.2832)) for i in range(7)];cut(P,f'k{random.randrange(3)}',(u,-1.0,z) if f=='l' else(1.0,u,z),f,t=.05,step=.5,jt=.01);cut([(a*.55+.02,b*.5+.03) for a,b in P],f'k0',(u,-1.05,z) if f=='l' else(1.05,u,z),f,t=.03,step=.5,jt=.01)
@piece
def body3():
    # 벽돌 조각을 붙인 반지하 방, 창에 불
    box(-.95,-.95,-1.5,1.9,1.9,1.3,['w1','w1','kr'],mi=[0,1,1,1,2,1],bev=.01);sheetc(.99,-1.58,.10,'g3',.04)
    for f in 'lr':
        o=(0,-.95,-1.48) if f=='l' else(.95,0,-1.48);H=lambda a,b:abs(abs(a)-.43)<.32 and .28<b<1.02;bricks(1.86,1.26,0,f,o,('w1','w2','w0'),(.34,.18),H,.8)
        for u in(-.43,.43):windowc(u,.36,.34,.54,o,f,'wh')
@piece
def leg():
    # 돌돌 만 종이 기둥과 성냥개비
    for x,y in((-.6,-.6),(.6,-.6),(.6,.6),(-.6,.6)):
        cyl((x,y,-2),(x,y,0),.10,'g2',14);
        for q in range(4):cyl((x,y,-1.9+q*.5),(x,y,-1.78+q*.5),.106,'wh' if q%2 else 'r0',14)
    for z in(-1.9,):
        for a,b in(((-.6,-.68),(.6,-.68)),((.68,-.6),(.68,.6))):
            cyl((*a,z+.05),(*b,z+1.7),.035,'wood2',6,smooth=False);cyl((*b,z+.05),(*a,z+1.7),.035,'wood2',6,smooth=False)
    for p in((0,-.72,-1.02),):button(p,.12,'btn1')
    button((.72,0,-1.02),.12,'btn0','r')
@piece
def under0():
    sheetc(.80,-1.72,.14,'g3',.06);group(0,0,-1.7);PIECE['leg']();end()
def taper(n=4,s0=.92,ds=.17,z=-1.58,h=.2):
    for i in range(n):sheetc(s0-i*ds+j(.03),z-(i+1)*h,h*.94,('g2','g3','g2','g3')[i%4],.07,.30)
@piece
def under1():
    taper(5)
    for x,y,l,m in((-.35,-.62,.75,'btn0'),(.55,-.4,1.05,'btn1')):line([(x,y,-1.7),(x,y,-1.7-l)],.013,'str');facing(x,y,0,lambda:button((0,0,-1.7-l-.12),.14,m))
@piece
def under2():
    taper(4)
    for x,y,l,m in((.62,-.62,1.25,'a0'),(-.6,-.6,.8,'r0'),(.6,.55,1.6,'wh'),(-.05,-.64,.5,'t2')):
        line([(x,y,-1.7),(x,y,-1.7-l)],.013,'str');facing(x,y,0,lambda:cut([(.19*(1 if i%2==0 else .45)*math.sin(i/10*6.2832),.19*(1 if i%2==0 else .45)*math.cos(i/10*6.2832)) for i in range(10)],m,(0,0,-1.85-l),t=.03,jt=.006))
def stair_(dx,dy,k):
    N=8;L=1.6;W=1.36
    def pt(t,z,e):return (dx*t,e,z) if dx else (e,dy*t,z)
    prof=[]
    for i in range(N):t=-1+i*.25;prof+=[(t,i*L/N),(t,(i+1)*L/N)]
    prof.append((1,L))
    for i in range(len(prof)-1):
        a,b=prof[i],prof[i+1];tr=a[1]==b[1];q=.035 if tr else 0;e=W/2+(j(.025) if tr else 0);m=('g0','g0','g1')[random.randrange(3)] if tr else 'g2'
        me=bpy.data.meshes.new('st');me.from_pydata([pt(a[0]-q,a[1],-e+j(.012)),pt(b[0],b[1],-e+j(.012)),pt(b[0],b[1],e+j(.012)),pt(a[0]-q,a[1],e+j(.012))],[],[(0,1,2,3)]);me.uv_layers.new(name='UVMap');o=bpy.data.objects.new('st',me);finish(o,m,0);z=o.modifiers.new('s','SOLIDIFY');z.thickness=.05;bv=o.modifiers.new('b','BEVEL');bv.width=.007;bv.segments=1
    side=[(p[0],p[1]-.035) for p in prof]+[(1,L-.80),(-.75,-.45),(-1,-.45)]
    for e in(-W/2+.06,W/2-.06):
        d=dx or dy;P=[(d*a,b) for a,b in side];P=P if d>0 else P[::-1];poly(P,.05,'g3',(0,e+.025,0) if dx else(e-.025,0,0),'l' if dx else 'r',bev=.008)
    if k==2:
        for i in range(N):t=-.875+i*.25;p=pt(t,(i+1)*L/N+.028,0);poly(snip([(-.10,-.36),(.10,-.36),(.10,.36),(-.10,.36)] if dx else[(-.36,-.10),(.36,-.10),(.36,.10),(-.36,.10)],.3,.012),.016,('r0','wh')[i%2],p,'t',bev=.003)
    if k==1:
        for e in(-.60,.60):
            Q_=[]
            for i in(0,2,4,6,7):p=pt(-.875+i*.25,(i+1)*L/N,e);cyl(p,(p[0],p[1],p[2]+.50),.032,'wood2',6,smooth=False);ball((p[0],p[1],p[2]+.52),.05,'r0',2);Q_.append((p[0],p[1],p[2]+.44))
            line(Q_,.018,'str')
for n_,(a_,b_) in dict(px=(1,0),nx=(-1,0),pz=(0,-1),nz=(0,1)).items():
    for k_ in range(3):PIECE[f'st_{n_}{k_}']=(lambda a=a_,b=b_,k=k_:stair_(a,b,k))
def bridge_(ax,k):
    X=ax=='x';f='l' if X else 'r';P=lambda u,v,z:(u,v,z) if X else(-v,u,z)
    if k==1:
        # 막대 과자 꼬챙이 같은 납작 막대 다리
        for i in range(11):u=-.95+i*.19;z=-.10*math.cos(u*1.45);p=P(u,0,z-.05);box(p[0]-(.078 if X else .56),p[1]-(.56 if X else .078),p[2],(.156 if X else 1.12),(1.12 if X else .156),.05,('wood2','g0','wood2')[i%3],rot=(0,0,j(.05)),bev=.008)
        for e in(-.52,.52):
            line([P(-1+i*.1,e,.5-.16*math.cos((-1+i*.1)*1.45)) for i in range(21)],.022,'str')
            for i in range(6):u=-.85+i*.34;line([P(u,e,-.09*math.cos(u*1.45)),P(u,e,.5-.16*math.cos(u*1.45))],.014,'str')
        return
    o=[(-1,-.1),(-1,-1.5),(-.7,-1.5)]+[(-.7*math.cos(a),-1.5+1.10*math.sin(a)) for a in[i/14*math.pi for i in range(1,14)]]+[(.7,-1.5),(1,-1.5),(1,-.1)]
    poly(o if X else[(-a,b) for a,b in o][::-1],1.2,'k2',(0,.6,0) if X else(-.6,0,0),f,bev=.012);y=-.6 if X else .6;at=lambda u,z,d=.0:(u,y-d,z) if X else(y+d,u,z)
    for i in range(11):
        a=(i+.5)/11*math.pi;q=cut([(-.10,-.11),(.10,-.11),(.13,.12),(-.13,.12)],f'k{i%2}',at(-.79*math.cos(a),-1.5+1.20*math.sin(a),.04),f,t=.06,jt=.015);q.rotation_euler.rotate_axis('Z',math.pi/2-a if 1 else 0)
    for r in range(7):
        z=-1.5+r*.2;u=-1
        while u<.95:
            b=random.uniform(.2,.34);m=u+b/2
            if (m/.94)**2+((z+.1+1.5)/1.32)**2>1 and m<1:cut(R4(min(b,1-u)-.025,.18),f'k{random.randrange(3)}',at(min(m,(u+1)/2 if u+b>1 else m),z,.02),f,t=.035,step=.4,jt=.012)
            u+=b
    w,h=(1,.68) if X else(.68,1);poly(snip([(-w,-h),(w,-h),(w,h),(-w,h)],.4,.03),.10,'g0',(0,0,-.10),'t',bev=.01)
    if k==0:
        for e in(-.62,.62):
            for i in range(7):p=P(-.86+i*.287,e,0);box(p[0]-.11,p[1]-.09,0,.22,.18,.16,f'k{i%3}',rot=(0,0,j(.08)),bev=.012)
    if k==2:
        for i in range(6):P_=[(u/16*2-1,-.40+i*.16+.035*math.sin(u*.9+i)) for u in range(17)];q=P_+[(a,b+.17) for a,b in P_[::-1]];poly(q if X else[(-b,a) for a,b in q],.02,('s2','m0','m1')[i%3],(0,0,.005+i*.004),'t',bev=.003)
        for e in(-.58,.58):p=P(-1,e,0);box(-1 if X else -e-.08,e-.08 if X else -1,0,2 if X else .16,.16 if X else 2,.16,'k0',bev=.012)
    if k==3:
        for e in(-.6,.6):
            for i in range(5):p=P(-.8+i*.4,e,0);cyl(p,(p[0],p[1],.44),.035,'wood2',6,smooth=False);ball((p[0],p[1],.46),.05,'a0',2)
            line([P(-.8+i*.05,e,.38-.07*abs(math.sin(i*.05/.4*math.pi))) for i in range(33)],.018,'str')
for a_ in 'xz':
    for k_ in range(4):PIECE[f'br_{a_}{k_}']=(lambda a=a_,k=k_:bridge_('x' if a=='x' else 'y',k))
def pdoor(f,u,z,pl,w,h):
    o=(lambda d:(u,pl-d,z)) if f=='l' else(lambda d:(pl+d,u,z));cut(arch(w+.18,h+.10,8),'wh',o(0),f,t=.05,jt=.012,holes=[arch(w,h,8)]);cut(arch(w+.02,h,8),'r1',o(-.01),f,t=.03,jt=.006);p=o(.03);button((p[0]+(w*.27 if f=='l' else 0),p[1]+(0 if f=='l' else w*.27),z+h*.42),.05,'btn1',f)
def tower_(t,k):
    r=.7
    if t=='sq':
        box(-r,-r,0,2*r,2*r,1.36,['w0','w1','kr'],mi=[0,1,1,1,2,1],bev=.01)
        for f in 'lr':
            o=(0,-r,0) if f=='l' else(r,0,0);U=(0,) if (k==0) else (-.3,.3) if k==1 else (0,);hw=.23 if k!=1 else .16
            H=lambda a,b:any(abs(a-u)<hw+.17 for u in U) and ((.24<b<1.08) if not(k==0 and f=='l') else b<1.0);bricks(1.38,1.34,0,f,o,('w1','w2') if f=='l' else ('w2','r1'),(.32,.17),H,.55)
            if k==0 and f=='l':pdoor('l',0,0,-r,.44,.82)
            else:
                for u in U:windowc(u,.38,.42 if k!=1 else .28,.58,o,f,('wh','a1','wh')[k])
        for x in(-1,):tape(-r+.02,-r-.05,.45,.14,.42,'l',.15)
    else:
        n=8 if t=='oc' else 14;cyl((0,0,0),(0,0,1.36),r,'w0' if k!=1 else 'w1',n,r*.97,bev=.01,smooth=False);rr=r*math.cos(math.pi/n)
        for i in range(n):
            a=(i+.5)*360/n-0
        AA=[(i+.5)*360/n for i in range(n)]
        for i,a in enumerate(AA):
            # 띠 종이를 세로로 돌려 붙임
            b=(a+90)%360
            around(0,0,rr+.005,0,b,lambda i=i:cut(R4(2*math.pi*r/n*.92,1.30+j(.03)),('w0','w2','w1')[(i+k)%3],(0,0,.02),t=.025,jt=.014))
        W=[(b_+90)%360 for b_ in AA];W=[w for w in W if w<100 or w>350]
        for i,a in enumerate(W[:3]):
            if k==0 and i==0:around(0,0,rr+.03,0,a,lambda:pdoor('l',0,0,0,.40,.80))
            elif i%2==0 or t=='oc':around(0,0,rr+.03,0,a,lambda:windowc(0,.42,.26,.50,(0,0,0),'l','wh'))
    sq=1.02*r+.10
    if t=='sq':poly(snip([(-sq,-sq),(sq,-sq),(sq,sq),(-sq,sq)],.3,.025),.06,'r1',(0,0,1.33),'t',bev=.008)
    else:cyl((0,0,1.33),(0,0,1.40),r+.09,'r1',n,smooth=False)
for t_ in('sq','cy','oc'):
    for k_ in range(3):PIECE[f'tw_{t_}{k_}']=(lambda t=t_,k=k_:tower_(t,k))
def conestrip(R,H,ms,n=12,rows=5,z=0):
    # 가위집 낸 띠를 겹겹이 두른 뾰족 지붕
    cyl((0,0,z),(0,0,z+H),R*.96,'kr',n,.02,smooth=False);sl=math.atan2(H,R);L=math.hypot(R,H)/rows*1.45
    for q in range(rows):
        t=q/rows;Rr=R*(1-t);nn=max(5,int(n*1.5*(1-t)+2))
        for i in range(nn):
            a=(i+.5*(q%2))/nn*6.2832;w=6.2832*Rr/nn*1.08;c,s=math.cos(a),math.sin(a);T=Ve((-s,c,0));D_=Ve((c*math.cos(sl),s*math.cos(sl),-math.sin(sl)));O=Ve((c*math.sin(sl),s*math.sin(sl),math.cos(sl)));B=Ve((Rr*c,Rr*s,z+H*t))-D_*(L*.80)
            V=[B-T*w*.38,B+T*w*.38,B+D_*L+T*w*.5+O*.05+D_*j(.02),B+D_*(L*1.05)+O*.07,B+D_*L-T*w*.5+O*.05+D_*j(.02)];me=bpy.data.meshes.new('cs');me.from_pydata([v+O*.02 for v in V],[],[(0,4,3,2,1)]);me.uv_layers.new(name='UVMap');o=bpy.data.objects.new('cs',me);finish(o,ms[(q+(i%3==0))%len(ms)],0);k=o.modifiers.new('s','SOLIDIFY');k.thickness=.022
def pole(x,y,z,h,m='r0'):cyl((x,y,z),(x,y,z+h),.022,'wood2',8);facing(x,y,z+h-.30,lambda:cut([(0,0),(.46,.10),(.32,.15),(.46,.24),(0,.30)],m,(.02,0,0),t=.02,jt=.008))
@piece
def rf_dome():conestrip(.86,.72,('r0','r1'),14,4);button((0,0,.70),.16,'btn1','t')
@piece
def rf_cone4():
    group(0,0,0,0);roofstrips(1.5,1.5,1.0,.12,('r0','r1'),5,0);end();pole(0,-.2,1.0,.62,'a0')
@piece
def rf_scope():conestrip(.84,.62,('r1','r0'),14,4);a=Ve((.05,-.05,.42));d=Ve((-.5,-.62,.62)).normalized();cyl(a,a+d*.5,.19,'m2',18,.17);cyl(a+d*.46,a+d*.95,.145,'wh',18,.13);[cyl(a+d*q,a+d*(q+.05),.2-.05*q,'a0',18) for q in(.02,.46,.92)]
@piece
def rf_light():cyl((0,0,0),(0,0,.1),.66,'k0',12,smooth=False);cyl((0,0,.1),(0,0,.55),.32,'bulb',16);[cyl((.40*math.cos(i*1.047),.40*math.sin(i*1.047),.08),(.40*math.cos(i*1.047),.40*math.sin(i*1.047),.58),.03,'wood2',6) for i in range(6)];conestrip(.66,.6,('r0','r1'),10,3,.55)
def tA(x,y,z,h,ms=('t0','t1','t2'),s=1):facing(x,y,z,lambda:treeA(0,0,0,h,ms,s))
def tB(x,y,z,h,ms,s=1):facing(x,y,z,lambda:treeB(0,0,0,h,ms,s))
@piece
def rf_wood():sheetc(.78,0,.12,'g0',.05);tA(-.3,.3,.12,1.55);tB(.35,-.1,.12,1.15,('t1','t2','t0'));tufts([(.5,.5),(-.5,-.4)],.3) if 0 else None
@piece
def rf_clock():
    box(-.55,-.55,0,1.1,1.1,.95,['w0','w1','kr'],mi=[0,1,1,1,2,1],bev=.01)
    for f in 'lr':
        o=(0,-.56,.5) if f=='l' else(.56,0,.5);cut(circ(.40,18),'r1',o,f,t=.04,step=2,jt=.01);o2=(0,-.60,.5) if f=='l' else(.60,0,.5);cut(circ(.32,18),'nb',o2,f,t=.03,step=2,jt=.01)
        for a,l in((1.1,.19),(2.7,.25)):c,s=math.cos(a),math.sin(a);p=(0,-.65,.5) if f=='l' else(.65,0,.5);line([p,(p[0]+l*c,p[1],p[2]+l*s) if f=='l' else(p[0],p[1]+l*c,p[2]+l*s)],.022,'pencil')
    roofstrips(1.12,1.12,.72,.14,('r0','r1'),4,.95)
@piece
def rf_crown():
    sheetc(.80,0,.12,'k1',.03)
    for i in range(5):
        u=-.64+i*.32
        for p,f in(((u,-.76,.10),'l'),((.76,u,.10),'r'),((u,.76,.10),'l'),((-.76,u,.10),'r')):
            if i%2==0:cut(R4(.26,.30+j(.03)),f'k{i%3}',p,f,t=.12,jt=.02)
    pole(0,0,.1,1.05,'r0')
@piece
def rf_mill():conestrip(.86,.95,('r0','r1'),12,5)
@piece
def rf_bell():
    for x in(-.5,.5):
        for y in(-.5,.5):cyl((x,y,0),(x,y,1.0),.055,'wood2',6,smooth=False)
    cyl((0,0,.30),(0,0,.72),.30,'brass',18,.12);ball((0,0,.28),.07,'brass',2);line([(0,0,.7),(0,0,1.1)],.02,'str');roofstrips(1.2,1.2,.75,.14,('r0','r1'),4,.98)
def arch_(ax):
    f='l' if ax=='x' else 'r';y=-.2 if f=='l' else .2;at=lambda u,z,d=0:(u,y-d,z) if f=='l' else(y+d,u,z);s=[(-1,0),(-.6,0)]+[(-.6*math.cos(a),1.28+.6*math.sin(a)) for a in[i/14*math.pi for i in range(15)]]+[(.6,0),(1,0),(1,2.2),(-1,2.2)]
    poly(s,.4,'k2',(0,.2,0) if f=='l' else(-.2,0,0),f,bev=.012)
    for i in range(9):a=(i+.5)/9*math.pi;q=cut([(-.11,-.12),(.11,-.12),(.15,.13),(-.15,.13)],f'k{i%2}',at(-.72*math.cos(a),1.28+.72*math.sin(a),.04),f,t=.06,jt=.015);q.rotation_euler.rotate_axis('Z',math.pi/2-a)
    for r in range(11):
        for e in(-1,1):
            if r*.2<1.3:cut(R4(.36,.18),f'k{random.randrange(3)}',at(e*.80,r*.2,.02),f,t=.035,jt=.014)
    cut([(-.5,0),(-.3,-.32),(-.1,-.12),(.1,-.45),(.3,-.12),(.55,0),(.2,.12),(-.2,.12)],'t1',at(-.4,2.2,.10),f,jt=.03,step=.12);button(at(.55,2.02,.03),.13,'btn1',f)
@piece
def arch_x():arch_('x')
@piece
def arch_z():arch_('y')
@piece
def tree1():tA(-.55,.55,0,1.9)
@piece
def tree2():tA(-.62,.62,0,1.9);tB(-.05,.72,0,1.3,('t1','t2','t0'))
def pool_(side):
    base('g1','g2');box(-.80,-.80,.0,1.62+(.2 if side else 0),1.62,.05,'m1',bev=0)
    for i in range(9):P_=[(u/16*(1.72+(.14 if side else 0))-.86,-.86+i*.19+.04*math.sin(u*.9+i)) for u in range(17)];poly(P_+[(a,min(.86,b+.21)) for a,b in P_[::-1]],.018,('s2','m0','m1')[i%3],(0,0,.05+i*.003),'t',bev=.003)
    cs_=[]
    for i in range(7):
        for x,y in((-.9+i*.3,-.9),(-.9+i*.3,.9),(-.9,-.9+i*.3),(.9,-.9+i*.3)):
            if side and x>.85:continue
            if abs(x)>.89 and abs(y)>.89:
                if (x,y) in cs_ or any(abs(x-p)<.1 and abs(y-q)<.1 for p,q in cs_):continue
                cs_.append((x,y))
            box(x-.13,y-.10,0,.26,.20,.18,f'k{random.randrange(3)}',rot=(0,0,j(.2)),bev=.02)
    patch(-.35,.3,.18,'t1',.09,9);patch(.3,-.35,.15,'t2',.09,9);button((-.33,.3,.11),.07,'btn0','t')
    if side:
        for i in range(8):y=-.72+i*.19;L=5.4+j(.8);P_=[(y-.10,.08),(y+.10,.08)]+[(y+.10+.03*math.sin(k*1.7+i),.08-L*k/10) for k in range(1,11)]+[(y-.10+.03*math.sin(k*1.7+i),.08-L*k/10) for k in range(10,0,-1)];poly(P_,.02,('s2','wh','m0')[i%3],(1.03+(i%2)*.03,0,0),'r',bev=.003)
@piece
def pool0():pool_(0)
@piece
def pool1():pool_(1)
@piece
def pt0():facing(0,0,0,lambda:treeA(0,0,0,1.35))
@piece
def pt1():facing(0,0,0,lambda:treeB(0,0,0,1.35,('r0','a0','w1')))
@piece
def pt2():facing(0,0,0,lambda:treeB(0,0,0,1.35,('t1','t2','t0')))
@piece
def lot():
    P=[(-.68,-.68),(.68,-.68),(.68,.68),(-.68,.68)]
    for i,(x,y) in enumerate(P):cyl((x,y,0),(x,y,.40),.03,'wood2',6,smooth=False);a,b=P[i],P[(i+1)%4];line([(a[0]+(b[0]-a[0])*u/10,a[1]+(b[1]-a[1])*u/10,.34-.12*math.sin(u/10*math.pi)) for u in range(11)],.016,'str')
# ---- 땅 위의 것
RM=lambda ms:{'E':('r0','r1'),'coral':('r0','r1'),'A':('w1','w2'),'leaf':('t1','t0'),'green':('t0','t1'),'navy':('m2','m1'),'teal':('t1','t0'),'mus':('a0','r0'),'cream':('w0','w2'),'white':('a1','w0'),'plum':('r1','m2'),'pink':('w1','r0')}.get(ms[0] if isinstance(ms,(list,tuple)) else ms,('r0','r1'))
def shingles(w,d,h,ms,ov=.12):roofstrips(w,d,h,.13,RM(ms),4,0)
def bookroof(x,y,z,w,d,h,c,ov=.24,pg=5):group(x+w/2,y+d/2,z);roofstrips(w,d,h,.13,RM(c),4,0);end()
def domer(r,h,ms,rows=4,n=14,z0=0):conestrip(r*1.10,h*1.08,RM(ms),max(8,int(n*.7)),4,z0)
def petals(x,y,z,r0,r1,h,m,rows=4,n=16,L=1.0,scal=True):group(x,y,z);conestrip(r0*1.02,h,RM(m),max(8,int(n*.7)),rows,0);end()
def pencil(a,b,c,r=.11,tip=True):cyl(a,b,min(r,.05),'wood2',7,bev=.004,smooth=False)
def pipe_(P_,r=.022,m='brass'):line(P_,max(.018,r*.8),'steel')
def lampx(x,y,z,s=1):cyl((x,y,z),(x,y-.12*s,z+.02*s),.010*s,'steel',6);ball((x,y-.13*s,z-.04*s),.05*s,'bulb',2)
def glow(p,e=1.3,c='#ffb057',r=.05):point(p,e*.9,'#ffac4c',r)
def stick(a,b,w=.07,m='dwood'):cyl(a,b,w,'wood2' if m in('wood','dwood') else m,6,bev=.004,smooth=False)
_ball=ball
def ball(p,r,m,sub=3,crum=0,sq=(1,1,1)):
    # 구겨 뭉친 종이
    if crum>=.2 or(m in('green','leaf','leaf2','t0','t1','t2') and r>.09):return _ball(p,r*1.03,m,1,.22,sq)
    return _ball(p,r,m,sub,min(crum,.06),sq)
def door(face,u,z,pl,w,h,c,k=1):pdoor(face,u,z,pl,w,h)
def litw(x,y0,w,h,key):windowc(0,0,w*.92,h*.94,(x,0,y0+.02),'l',('wh','a1')[zlib.crc32((key+str(round(x+y0,2))).encode())%2])
def wallbox(w,d,h,f,c,key):
    q=zlib.crc32((key+str(round(w,2))).encode());f={'white':'w0','cream':'w0','wp0':'w0','wp1':'w2','wp2':'w0','E':'r0','A':'w0'}.get(f,f);c={'white':'w1','cream':'w1','A':'w1','E':'r1'}.get(c,c)
    box(-w/2,-d/2,-h/2,w,d,h,[f,c,'kr'],mi=[0,1,1,1,2,1],bev=.008);cut(R4(w+.05,h),f,(0,-d/2,-h/2),t=.035,jt=.014);cut(R4(d,h),c,(w/2,0,-h/2),'r',t=.035,jt=.014)
    if h>.5 and q%3!=1:bricks(d*.96,h*.97,0,'r',(w/2+.035,0,-h/2),('w2',f),(.26,.15),dens=.22)
    if h>.45:tape(-w/2+.03,-d/2-.06,-h*.12,.11,.34,'l',.15,('tape','tapec')[q%2]);button((w*.36,-d/2-.05,h/2-.13),.06,('btn0','btn1','btn2')[q%3])
    if w>.7:poly(snip([(-w/2-.05,-d/2-.05),(w/2+.05,-d/2-.05),(w/2+.05,d/2+.05),(-w/2-.05,d/2+.05)],.3,.02),.05,'k0' if q%2 else 'r1',(0,0,h/2-.02),'t',bev=.006)
def plotbase(m='g1',s=.80):poly(snip([(-s,-s),(s,-s),(s,s),(-s,s)],.34,.03),.06,m,(0,0,0),'t',bev=.008)
def leanroof(w,d,z,h,ms=('r0','r1')):group(0,0,z);roofstrips(w,d,h,.12,ms,4,0);end()
@piece
def i_o_hearth():
    for i in range(9):a=i/9*6.2832;facing(.46*math.cos(a),.46*math.sin(a),0,lambda:shard(0,0,0,.16,moss=False))
    for i in range(5):a=i/5*6.2832;cyl((.30*math.cos(a),.30*math.sin(a),.03),(-.03*math.cos(a),-.03*math.sin(a),.34),.045,'wood2',6,smooth=False)
    facing(0,0,.06,lambda:[cut([(-.20*s,0),(.20*s,0),(.24*s,.22*s),(.10*s,.30*s),(.05*s,.62*s),(-.08*s,.36*s),(-.22*s,.26*s)],m,(0,-.04*i,0),t=.02,jt=.012) for i,(s,m) in enumerate(((1.15,'r0'),(.85,'a0'),(.5,'bulb')))]);glow((.3,-.3,.4),3)
@piece
def i_o_kiln():
    plotbase('g2');conestrip(.62,.95,('k1','k0','k2'),11,5,.06);cyl((0,0,.95),(0,0,1.2),.13,'r1',8,.11,smooth=False);pdoor('l',0,.05,-.50,.34,.42);facing(.05,0,1.2,lambda:cloud(0,0,.05,.17,'wh',False))
@piece
def i_o_forge():
    plotbase('g2');group(0,.05,.36);wallbox(1.0,.9,.72,'w1','r1','forge');end();cyl((.15,.15,.7),(.15,.15,1.35),.17,'k1',8,.14,smooth=False);windowc(0,.14,.42,.38,(0,-.42,.0),'l','k1');facing(.15,.15,1.4,lambda:cloud(0,0,.05,.2,'wh',False));box(.55,-.55,.06,.28,.2,.22,'m2',bev=.02)
@piece
def i_o_latrine():
    plotbase();group(0,.05,.56);wallbox(.74,.70,1.05,'w0','w1','lat');end();pdoor('l',0,.06,-.33,.38,.72);group(0,.05,1.06);roofstrips(.80,.76,.34,.12,('t1','t0'),3,0);end()
@piece
def i_o_stove():
    plotbase('g1');bricks(1.0,.55,0,'l',(0,-.36,.06),('k0','k1','k2'),(.25,.14));box(-.5,-.35,.06,1.0,.75,.56,['k1','k2','k0'],mi=[0,1,1,1,2,1],bev=.01);bricks(.75,.55,0,'r',(.5,.02,.06),('k1','k2'),(.25,.14));windowc(-.1,.12,.32,.26,(0,-.36,.06),'l','k0');cyl((-.18,0,.62),(-.18,0,.86),.21,'r0',16);line([(-.4,0,.8),(-.44,0,.92),(.06,0,.92),(.04,0,.8)],.018,'steel');cyl((.32,.12,.62),(.32,.12,1.3),.085,'k2',8,smooth=False)
@piece
def i_o_loom():
    plotbase()
    for x in(-.5,.5):cyl((x,-.3,.06),(x,-.3,.95),.04,'wood2',6,smooth=False);cyl((x,.35,.06),(x,.35,1.25),.04,'wood2',6,smooth=False);cyl((x,-.3,.9),(x,.35,1.2),.035,'wood2',6,smooth=False)
    cyl((-.6,-.3,.92),(.6,-.3,.92),.05,'wood2',8);cyl((-.6,.35,1.22),(.6,.35,1.22),.05,'wood2',8)
    for i in range(15):x=-.42+i*.06;line([(x,-.3,.96),(x,.35,1.26)],.012,'str')
    for i,m in enumerate(('r0','a0','t1','wh','r0')):sheet(lambda u,v,i=i:Ve((-.42+u*.84,-.3+(i+v)*.075,.98+(i+v)*.034)),6,2,m,.014)
    facing(.45,-.62,.06,lambda:_ball((0,0,.12),.12,'btn0',2))
@piece
def i_o_potter_wheel():
    plotbase('g1');cyl((0,0,.06),(0,0,.34),.16,'k2',10,smooth=False);cyl((0,0,.34),(0,0,.40),.46,'wood2',20,smooth=False);Q_=[(.02,.40),(.18,.41),(.24,.55),(.20,.70),(.11,.80),(.15,.88)]
    sheet(lambda u,v:(lambda r,z,a:Ve((r*math.cos(a),r*math.sin(a),z)))(*(lambda i,k:(Q_[i][0]*(1-k)+Q_[i+1][0]*k,Q_[i][1]*(1-k)+Q_[i+1][1]*k))(min(4,int(u*5)),u*5-min(4,int(u*5))),v*6.2832),15,14,'w1',.02,False);cyl((.56,-.45,.06),(.56,-.45,.32),.13,'r0',12,.16)
@piece
def i_o_mill():
    plotbase('g1');cyl((0,.05,.06),(0,.05,1.05),.50,'w0',10,.40,bev=.008,smooth=False)
    for i in range(10):
        a=(i+.5)*36;around(0,.05,.455,0,a,lambda i=i:cut(R4(.24,.96),('w0','w1','w2')[i%3],(0,0,.07),t=.02,jt=.012,tilt=0))
    group(0,.05,1.05);conestrip(.56,.55,('r0','r1'),10,4);end();pdoor('l',.0,.06,-.47,.30,.52)
    group(-.02,-.60,1.02)
    for k in range(4):
        a=math.radians(28+k*90);c,s=math.cos(a),math.sin(a);R_=lambda u,v:(u*c-v*s,u*s+v*c);cut([R_(-.02,0),R_(.02,0),R_(.02,.86),R_(-.02,.86)],'wood2',(0,0,0),t=.03,jt=.004);cut([R_(.03,.22),R_(.24,.20),R_(.22,.84),R_(.03,.84)],('wh','a1')[k%2],(0,.015,0),t=.018,jt=.012)
    button((0,-.03,0),.11,'btn1');end()
@piece
def i_o_pump():
    plotbase('g1');cyl((.1,.1,.06),(.1,.1,.85),.13,'r0',10,.11,smooth=False);_ball((.1,.1,.90),.14,'r1',2);cyl((.1,.1,.62),(.1,-.28,.56),.045,'steel',10);line([(.1,.1,.98),(.1,.45,1.18),(.1,.62,1.02)],.03,'steel');cyl((.1,-.34,.06),(.1,-.34,.30),.20,'kr',14,.24);cyl((.1,-.34,.27),(.1,-.34,.29),.21,'s2',14);button((.1,-.03,.45),.07,'btn1')
@piece
def i_o_cistern():
    plotbase('g2')
    for x in(-.35,.35):
        for y in(-.35,.35):cyl((x,y,.06),(x,y,.55),.045,'wood2',6,smooth=False)
    cyl((0,0,.52),(0,0,1.12),.50,'kr',14,bev=.008,smooth=False);[cyl((0,0,z),(0,0,z+.05),.52,m,14,smooth=False) for z,m in((.62,'r0'),(.96,'a0'))];group(0,0,1.12);conestrip(.56,.36,('m1','m2'),11,3);end();cyl((.36,-.36,.60),(.36,-.36,.3),.03,'steel',8)
@piece
def i_o_waterwheel():
    plotbase('m1');group(-.22,.22,.50);wallbox(.72,.72,.88,'w0','w1','ww');end();group(-.22,.22,.92);roofstrips(.78,.78,.46,.12,('r0','r1'),4,0);end();windowc(-.22,.32,.24,.36,(0,-.17,.06),'l','wh')
    group(.36,-.20,.52,90)
    for q in(-.10,.10):cut(circ(.46,20),'tr',(0,q,0),t=.03,step=2,jt=.01,holes=[circ(.35,20)])
    for k in range(8):a=k/8*6.2832;cyl((0,-.10,0),(.42*math.cos(a),-.10,.42*math.sin(a)),.02,'wood2',6);b=bpy.data.objects.new('g',None);box(.44*math.cos(a)-.02,-.14,.44*math.sin(a)-.09,.04,.28,.18,'wood2',rot=(0,-a,0),bev=.004)
    button((0,-.14,0),.11,'btn1');end()
    for i in range(3):P_=[(u/10*1.5-.75,-.76+i*.13+.03*math.sin(u*1.1+i)) for u in range(11)];poly(P_+[(a,b+.12) for a,b in P_[::-1]],.012,('s2','wh','m0')[i],(0,0,.06+i*.004),'t',bev=.002)
@piece
def i_o_solar_panel():
    plotbase('g1');cyl((0,.18,.06),(0,.18,.72),.05,'wood2',6,smooth=False);group(0,0,.62,0,38);box(-.66,-.46,0,1.32,.92,.05,'m2',bev=.008)
    for i in range(4):
        for k in range(3):box(-.61+i*.31,-.42+k*.29,.05,.28,.26,.014,('m1','s1')[(i+k)%2],rot=(0,0,j(.02)),bev=.003)
    end();tape(.0,-.40,.24,.12,.3,'l',.1,'tapec')
@piece
def i_o_battery_bank():
    plotbase('g2')
    for i,(x,y,m) in enumerate(((-.36,.32,'r0'),(.32,.36,'t1'),(-.32,-.32,'a0'),(.36,-.30,'m1'))):cyl((x,y,.06),(x,y,.78),.25,m,14,bev=.006);cyl((x,y,.60),(x,y,.80),.255,'wh',14);cyl((x,y,.80),(x,y,.90),.09,'steel',10)
    line([(-.36,.32,.92),(-.02,.36,1.06),(.32,.36,.92)],.018,'str');line([(-.32,-.32,.92),(.02,-.3,1.05),(.36,-.3,.92)],.018,'btn0')
@piece
def i_o_server_rack():
    plotbase('m2')
    for x,h,m in((-.36,1.32,'m1'),(.34,1.12,'m2')):
        box(x-.30,-.26,.06,.60,.62,h,[m,'m2','kr'],mi=[0,1,1,1,2,1],bev=.01)
        for r in range(int(h/.2)):cut(R4(.50,.13),'nb',(x,-.27,.12+r*.2),t=.018,jt=.006);[cyl((x-.17+q*.11,-.29,.185+r*.2),(x-.17+q*.11,-.305,.185+r*.2),.022,('bulb','btn0','btn1')[(q+r)%3],10) for q in range(3)]
    line([(-.36,.1,1.40),(0,.1,1.62),(.34,.1,1.20)],.018,'btn0')
@piece
def i_o_market_stall():
    plotbase('g1');box(-.55,-.42,.06,1.1,.5,.42,['w1','w2','kr'],mi=[0,1,1,1,2,1],bev=.008);bricks(1.08,.40,0,'l',(0,-.42,.07),('w2','w0'),(.24,.13),dens=.5)
    for x in(-.55,.55):cyl((x,-.48,.06),(x,-.48,1.05),.035,'wood2',6,smooth=False);cyl((x,.42,.06),(x,.42,1.32),.035,'wood2',6,smooth=False)
    for i in range(8):x=-.62+i*.155;box(x,-.60,1.17,.15,1.18,.022,('r0','wh')[i%2],rot=(.245,0,0),bev=.003);cut([(-.075,0),(.075,0),(.06,-.12),(0,-.17),(-.06,-.12)],('r0','wh')[i%2],(x+.075,-.58,1.045),t=.02,jt=.004)
    for i in range(9):_ball((-.42+(i%5)*.21,-.30+(i//5)*.22,.56),.085,('r0','a0','t1')[i%3],1,.12)
@piece
def i_o_compost_bin():
    plotbase('g2')
    for r in range(4):
        for e in(-1,1):z=.08+r*.17;box(-.5,e*.44-.03,z,1.0,.06,.13,'wood2',rot=(0,j(.02),0),bev=.006);box(e*.47-.03,-.44,z+.02,.06,.88,.13,'wood2',rot=(j(.02),0,0),bev=.006)
    for i in range(12):_ball((j(.32),j(.32),.55+j(.08)),.15,('t0','t1','tr','a0')[i%4],1,.3)
@piece
def i_o_memorial():
    plotbase('k1');sheet_=poly(snip([(-.42,-.42),(.42,-.42),(.42,.42),(-.42,.42)],.3,.02),.14,'k0',(0,0,.06),'t',bev=.01);facing(0,0,.2,lambda:(cut([(-.28,0),(.28,0),(.24,.80),(.10,1.02),(-.12,.98),(-.26,.78)],'k0',(0,.04,0),t=.16,jt=.03),button((0,-.09,.62),.12,'btn1')))
    for x,y,m in((-.55,-.5,'btn0'),(.55,-.55,'btn2'),(.6,.3,'btn1')):flower(x,y,m,1.0)
def bedbox(rows):
    poly(snip([(-.62,-.62),(.62,-.62),(.62,.62),(-.62,.62)],.4,.01),.24,'tr',(0,0,.0),'t',bev=.01)
    for i in range(rows):y=-.44+i*.88/(rows-1);P_=[(-.58+u*.145,y-.10+j_(.015)) for u in range(9)];poly(P_+[(a,y+.10+j_(.015)) for a,_q in P_[::-1]],.045,'g3',(0,0,.235),'t',bev=.012)
    for r in range(2):
        for e in(-1,1):z=.0+r*.145;cut(R4(1.40,.135),('wood2','w1')[(r+(e>0))%2],(0,e*.66+(.03 if e>0 else -.0),z),'l',t=.05,jt=.012);cut(R4(1.36,.135),('w1','wood2')[(r+(e>0))%2],(e*.66,0,z),'r',t=.05,jt=.012)
    button((-.55,-.73,.14),.055,'btn1');tape(.42,-.72,.05,.10,.26,rot=.15)
j_=lambda a:random.uniform(-a,a)
@piece
def i_field():bedbox(3)
@piece
def i_o_plot():
    plotbase('g2',.86);bedbox(4)
@piece
def i_o_shelter():house(.0,.1,0,1.35,1.15,1.05,0,k=0,fl=1,s=.98);tufts([(.7,-.62)],.3)
@piece
def i_o_room():house(0,.1,0,1.3,1.2,1.9,0,('w1','w0'),('r1','r0'),0,.95,2)
@piece
def i_well():well(0,0,0,.82,0)
@piece
def d_rail():
    # 철길 한 칸
    for i in range(9):cyl((-.95+i*.2375,-.42,.03),(-.95+i*.2375,.42,.03),.05,'wood2',6,smooth=False)
    for e in(-.24,.24):line([(-1,e,.09),(1,e,.09)],.028,'steel')
@piece
def d_cart():PIECE['d_rail']();cart(0,0,.08,0,.95)
@piece
def d_wood():tA(-.45,.45,0,2.1);tB(.35,.25,0,1.6,('t1','t2','t0'));tA(.1,-.45,0,1.25);facing(.6,-.5,0,lambda:shard(0,0,0,.22,moss=False))
if __name__=='__main__':
    ks=sys.argv[1].split(',') if len(sys.argv)>1 and sys.argv[1]!='all' else None
    for key_ in ks or list(PIECE)+['i_'+q for q in D['out'] if 'i_'+q not in PIECE]:
        k=key_
        if ks is None and os.path.exists(f'{OUT}/{k}.npz'):continue
        setup_dp();random.seed(zlib.crc32(key_.encode()));k=key_
        try:
            if k in PIECE:PIECE[k]()
            else:
                for o_ in D['out'][k[2:]]:op(o_,k)
            print('DONE',k,*shoot(k,0),flush=True)
        except Exception as e:
            import traceback;print('FAIL',k,e,traceback.format_exc()[-700:],flush=True)
