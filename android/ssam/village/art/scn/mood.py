import sys;sys.path.insert(0,'/tmp/w/bl')
exec(open('/tmp/w/scn/scn.py').read())
pct,spp=int(os.environ.get('PCT','100')),int(os.environ.get('SPP','32'))
lcraft(dict(coral='#e8694c',coral2='#f08a66',red='#cc4237',pink='#f4ab93',cream='#fbead0',plum='#8f3a55',mus='#f0b33c',teal='#3f8f8c',navy='#7a3550',mint='#f6cfae',pen1='#e8694c',pen2='#fbead0',pen3='#8f3a55',leaf='#d98a2e',white='#fff6e6',cloud='#fff3d6',trim='#fff6e6',pur='#a04a5a',green='#c9892f',h1='#f0a93a',h2='#f5c154'))
def under(w,d,h,ms=('coral','coral2','pink')):
    # 섬 아래: 구긴 종이를 겹겹이
    n=4
    for i in range(n):
        s=1-.22*i;o=ball((j(.05)*w*(i>0),j(.05)*d*(i>0),-.4-h*.24*i),w*.64*s,ms[i%len(ms)],2,.3,(1,d/w,h/w*.62/s))
        for v in o.data.vertices:
            if v.co.z>0:v.co.z=0
def cords(w,d,z,top=30,ap=5.0):
    P=Ve((0,0,z+ap))
    for a in(-1,1):
        for b in(-1,1):line([(a*w/2*.94,b*d/2*.94,z),tuple(P)],.016,'wire');ball((a*w/2*.94,b*d/2*.94,z+.03),.06,'brass',2)
    ball(P,.1,'brass',2);line([tuple(P),(0,0,top)],.02,'wire')
def stairs(a,b,w,n,m='pale',m2='cream'):
    a,b=Ve(a),Ve(b);d=b-a;ax=abs(d.x)>abs(d.y)
    for i in range(n):
        p=a+d*(i/n);q=a+d*((i+1)/n);z=a.z+d.z*(i+1)/n;x0,x1=sorted((p.x,q.x));y0,y1=sorted((p.y,q.y))
        if ax:y0,y1=a.y-w/2,a.y+w/2
        else:x0,x1=a.x-w/2,a.x+w/2
        zl=z-d.z/n-.42;box(x0+(0 if ax else .05),y0+(.05 if ax else 0),zl,x1-x0-(0 if ax else .1),y1-y0-(.1 if ax else 0),z-.06-zl,m2,bev=.008);box(x0-(.02 if ax else 0),y0-(0 if ax else .02),z-.06,x1-x0+(.04 if ax else 0),y1-y0+(0 if ax else .04),.06,m,bev=.012)
# ---- 가운데 조각: 풀어도 제자리로 돌아오는 계단 ----
group(0,0,0,-1.5)
W=4.7
box(-W/2,-W/2,-.42,W,W,.4,'kraft_c',bev=.03);box(-W/2+.06,-W/2+.06,-.03,W-.12,W-.12,.04,'grid')
for x,y,w,d,m,r in((-1.0,-1.1,1.9,1.5,'line',7),(.0,-.4,1.7,1.7,'wp0',-9),(-.5,.2,1.5,1.3,'wp1',14)):box(x-w/2+.1,y-d/2+.2,.015,w,d,.014,m,rot=(0,0,math.radians(r)),bev=0)
under(W,W,3.6)
def tw(x,y,w,h,mm,ins=()):
    box(x-w/2,y-w/2,0,w,w,h,mm,mi=[0,1,1,1,1,1]);box(x-w/2-.07,y-w/2-.07,h,w+.14,w+.14,.1,'wood')
c=1.7;w=1.22
tw(-c,c,w,3.55,['wp0','coral']);tw(c,c,w,2.4,['cream','coral2']);tw(-c,-c,w,1.3,['wp2','coral']);
stairs((c-w/2,c,2.5),(-c+w/2,c,3.65),.92,8);stairs((-c,-c+w/2,1.4),(-c,c-w/2,3.65),.92,12);stairs((c,-c+.1,.02),(c,c-w/2,2.5),.92,13);stairs((c-.75,-c,.02),(-c+w/2,-c,1.4),.92,9)
box(c-.62,-c-.62,0,1.24,1.24,.1,'wood')
window('l',-c,2.0,c-w/2,.46,.72,0,fr='red') ;window('r',c,1.55,-c+w/2,.5,.72,1);window('r',c,.5,-c+w/2,.5,.6,2)
window('l',c,1.2,c-w/2,.46,.66,1,fr='cream');window('r',c,1.25,c+w/2,.52,.7,2,aw=('red','white'));window('l',-c,.42,-c-w/2,.5,.58,2,fr='red',aw=('plum','white'));door('r',c,.1,c+w/2,.46,.8,'plum')
# 꼭대기 책 지붕 정자
for a in(-.48,.48):
    for b in(-.48,.48):pencil((-c+a,c+b,3.65),(-c+a,c+b,4.9),'pen3' if a*b>0 else 'pen1',.055,False)
bookroof(-c-.6,c-.6,4.88,1.2,1.2,.95,'red',.24,5);ball((-c,c,4.35),.17,'blb',3);line([(-c,c,4.5),(-c,c,5.3)],.014,'wire')
# 오른쪽 탑 위 작은 깃발과 책
book(c-.45,c-.38,2.5,.85,.66,.15,'plum',12);book(c-.4,c-.34,2.65,.72,.56,.13,'cream',-8)
stick((c+.4,c+.42,2.5),(c+.4,c+.42,3.9),.03,'dwood');poly([(0,0),(.72,-.2),(0,-.42)],.02,'red',(c+.42,c+.42,3.85))
# 가운데: 틀려서 구긴 종이 더미, 지우개, 빨간 색연필
for x,y,r,m in((-.45,.2,.42,'wp0'),(.28,.5,.36,'line'),(.1,-.15,.33,'wp1'),(-.75,-.45,.3,'line'),(.62,-.05,.27,'wp2'),(-.1,.35,.0001,'wp0')):ball((x,y,r*.82),r,m,2,.42)
ball((-.05,.25,.86),.34,'wp2',2,.42);box(.05,-1.0,.04,.62,.34,.24,['eraser','plum'],rot=(0,0,.5),bev=.04);pencil((-.95,-.95,.1),(.35,-.72,.1),'red',.075)
cords(W,W,.0,40,8.6) if 0 else None
for a,b in((-1,-1),(1,1)):
    z0={(-1,-1):1.4,(1,-1):.1,(1,1):2.5,(-1,1):3.65}[(a,b)];line([(a*(c+.52),b*(c+.52),z0),(a*.5,b*.5,17)],.017,'wire');ball((a*(c+.52),b*(c+.52),z0+.04),.075,'brass',2)
bulbs((-c+.3,c-.7,5.0),(c+.4,c+.3,3.8),.5,8,.07);bulbs((-c,-c-.4,2.6) if 0 else (-c-.5,-c-.5,2.3),(c+.45,-c-.5,1.15),.32,10,.065)
stick((-c-.5,-c-.5,1.4),(-c-.5,-c-.5,2.35),.03,'dwood');stick((c+.45,-c-.5,.1),(c+.45,-c-.5,1.2),.03,'dwood')
end()
# ---- 둘레의 네 조각: 초점 밖 ----
group(0,0,0,45)
def isl(x,y,z,w,rz,fn,h=1.7):
    group(x,y,z,rz-45);box(-w/2,-w/2,-.28,w,w,.27,'kraft_c',bev=.03);box(-w/2+.04,-w/2+.04,-.02,w-.08,w-.08,.03,'line');under(w,w,h);cords(w,w,0,40,4.2);fn();end()
def gae():  # 개념: 빈 문
    poly(arch(1.35,2.1),.42,'cream',(0,-.1,0),'l',[arch(.85,1.7)]);poly(arch(.85,1.7),.05,'lit_p',(0,.2,0));book(-.75,-.75,0,.8,.55,.17,'plum',12);book(-.7,-.72,.17,.7,.5,.14,'cream',-6)
def sim():  # 심화: 가파른 산
    cyl((0,0,0),(0,0,2.9),1.0,'cream',7,.05,bev=.03,smooth=False);cyl((0,0,1.75),(0,0,2.94),.44,'white',7,.04,bev=.02,smooth=False);stick((0,0,2.8),(0,0,3.6),.03,'dwood');poly([(0,0),(.6,-.18),(0,-.36)],.02,'red',(.02,0,3.58))
def nae():  # 내신: 비상벨 시계
    group(0,0,1.0,45);cyl((0,.35,0),(0,-.3,0),.95,'red',48,bev=.05);cyl((0,-.3,0),(0,-.36,0),.78,'white',48);box(-.03,-.42,0,.06,.04,.55,'plum',rot=(0,0,0),bev=0);box(0,-.42,-.03,.42,.04,.06,'plum',bev=0)
    for q in(-1,1):ball((q*.62,0,1.0),.36,'brass',3,0,(1,1,.75));stick((q*.5,0,-.75),(q*.75,0,-1.0),.07,'brass')
    end()
def gi():  # 기출: 시험지 상자
    for i in range(9):box(-.75+j(.06),-.55+j(.06),.02+i*.13,1.4,1.1,.12,('wp0','line','wp1','wp2')[i%4],rot=(0,0,j(.12)),bev=0)
    box(-.8,-.12,.02,1.55,.16,1.24,'red',bev=.02)
isl(-3.35,7.5,6.7,2.0,-6,gae);isl(3.75,9.5,7.4,2.0,5,sim);isl(-4.15,5.5,-.9,2.1,4,nae);isl(4.1,5.0,-1.4,2.0,-6,gi)
# 더 먼 조각과 구름, 별
for x,y,z,s,rf in((-6.0,24,8.2,1.0,'coral'),(6.4,25,2.6,1.1,'coral2'),(-7.5,28,1.8,1.2,'red')):
    hut(x,y,z,1.6*s,1.6*s,1.9*s,'cream',rf,-38,'gable',.9*s,1);box(x-1.2*s,y-1.2*s,z-2.2,2.4*s,2.4*s,2.25,'h1',bev=.1) if 0 else None;ball((x,y,z-1.1*s),1.6*s,'coral2',2,.25,(1,1,.75));line([(x,y,z+2*s),(x,y,50)],.03,'wire')
for x,y,z,s in((-3.9,14,10.6,1.1),(4.9,17,11.4,1.2),(1.4,15,-1.6,1.4),(-5.6,18,3.8,1.2),(6.2,16,5.0,1.0)):puff(x,y,z,s);line([(x,y,z+.4),(x,y,50)],.014,'white')
for x,y,z,s in((-1.9,3,8.2,.2),(2.0,4,8.9,.24),(-4.0,2,3.7,.2),(3.9,2,3.9,.22),(1.1,-6,-2.4,.2)):star(x,y,z,s,'brass',30)

# 앞: 크게 흐려지는 종잇조각
for x,az,el,L,m in((-3.9,75,70,3.0,'coral'),(-4.4,45,55,2.3,'plum'),(4.0,105,72,3.0,'coral2'),(4.5,140,55,2.3,'red')):leaf((x,-13,-7.0),az,el,L,1.0,m,.6)
end()
fuzz(dep=lambda c:(-c.x+c.y)*.7071,near=2,far=4.5,dens=20,keep=20000,low=-1.2)
world('#ffe9b8',.42);sun((-.8,-1,.85),5.2,'#ffdca6',2.5);point((-.1,.1,1.9),14)
only=os.environ.get('ONLY');K=[((0,0,1.35),21,19.6,36,1.7,-45,-.9)]
P5=[(-3.35,7.5,6.7),(3.75,9.5,7.4),(-4.15,5.5,-.9),(4.1,5.0,-1.4)]
for x,y,z in P5:X,Y=.7071*(x-y),.7071*(x+y);K.append(((X,Y,z-.9),21,13.2,36,2.2,-45,-.6))
e_=.12;group(0,0,0,45);sky('#c08410','#f0b92e','#f6d470',e_+.38);end()
for i,(t,el,H,D,A,az,fo) in enumerate(K):
    if only and str(i) not in only.split(','):continue
    cam2(t,el,H,D,A,az,fo);render(f'/tmp/w/scn/mood{i}.png',pct,spp,e_+.38,'AgX - Punchy');print('SHOT mood',i,flush=True)
