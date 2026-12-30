import sys;sys.path.insert(0,'/tmp/w/bl')
exec(open('/tmp/w/scn/scn.py').read())
pct,spp=int(os.environ.get('PCT','100')),int(os.environ.get('SPP','32'))
lcraft(dict(coral='#df7159',red='#cf5440',pink='#efa3a6',pink2='#f7c3bd',cream='#f6e8cc',sand='#d9c7a2',sand2='#b9a37e',mus='#e6b058',teal='#1f9a8e',teal2='#4bb7a9',navy='#2f6a70',mint='#bfe0cf',pen1='#e6ac48',pen2='#e58a88',pen3='#1f8f88',leaf='#8fb06a',white='#fff4e2',cloud='#fffaf0',h1='#2ba796',h2='#58bdac',h3='#86cfbf',trim='#fff6e6',pur='#b9685f',green='#7fa86a'))
# ---- 돌아가는 무대: 톱니 바퀴 위에 각도기 ----
R=2.75
cyl((0,0,-.62),(0,0,-.2),R,'wood',72,bev=.03)
for i in range(44):a=i/44*2*math.pi;box((R+.06)*math.cos(a)-.13,(R+.06)*math.sin(a)-.11,-.6,.26,.22,.38,'wood',rot=(0,0,a),bev=.025)
cyl((0,0,-.2),(0,0,-.08),R-.05,'dwood',72,bev=.02);cyl((0,0,-.08),(0,0,0),R-.16,'cream',96,bev=.02);cyl((0,0,-.02),(0,0,.012),R-.95,'line',72,bev=0)
for i in range(120):
    a=i/120*2*math.pi;l=.34 if i%10==0 else .22 if i%5==0 else .13;r=R-.2-l/2;box(r*math.cos(a)-l/2,r*math.sin(a)-.012,.002,l,.024,.012,'red' if i%10==0 else 'navy',rot=(0,0,a),bev=0)
poly(circ(R-.88,72),.02,'mus',(0,0,.0),'t',[circ(R-.95,72)])
# 캐릭터가 서는 받침 (책 한 권)
cyl((0,-1.0,.0),(0,-1.0,.1),.98,'coral',56,bev=.02);cyl((0,-1.0,.1),(0,-1.0,.15),.9,'pink2',56,bev=.01)
# ---- 연필 기둥과 겹종이 둥근 지붕 ----
for i,(d,c) in enumerate(((62,'pen1'),(108,'pen2'),(152,'pen3'),(208,'pen1'),(252,'pen2'),(298,'pen3'))):
    a=math.radians(d-90);x,y=2.32*math.cos(a),2.32*math.sin(a);pencil((x,y,5.0),(x,y,-.02) if 0 else (x,y,5.02),c,.12) if 0 else None
    cyl((x,y,0),(x,y,.16),.2,'brass',24,.17);cyl((x,y,.1),(x,y,4.86),.125,c,6,bev=.014,smooth=False);cyl((x,y,4.7),(x,y,4.86),.15,'brass',20);cyl((x,y,.3),(x,y,.52),.135,'brass',20);dia((x,y-.13,.95),.075) if y<0 else None
cyl((0,0,4.84),(0,0,5.06),2.72,'wood',72,bev=.03);cyl((0,0,5.04),(0,0,5.14),2.86,'cream',72,bev=.02)
def domer(k,r0,h,z0,ms,rows=5,n=22):
    for q in range(rows):
        t0=q/rows*1.38;Rr=r0*math.cos(t0);nn=max(7,int(n*math.cos(t0)**.8));l=.5*r0
        for i in range(nn):
            a=(i+.5*(q%2))/nn*2*math.pi;w=2*math.pi*Rr/nn*1.18;c,s=math.cos(a),math.sin(a)
            def f(u,v,t0=t0,a=a,w=w):
                t=t0+.36-u*.52;e=(v-.5)*2;ww=w/2*(1 if u<.5 else math.sqrt(max(0,1-((u-.5)/.5)**2))+.03);t=min(t,1.5);rr=r0*math.cos(t)+.05*u+.02;b=a+e*ww/max(.25,rr)*(1 if t<1.2 else .8);return Ve((rr*math.cos(b),rr*math.sin(b),z0+h*math.sin(t)+.04*u))
            sheet(f,10,6,ms[(i+q)%len(ms)],.03)
domer(0,2.8,1.75,5.12,('pink','pink2','coral'))
cyl((0,0,6.72),(0,0,7.2),.42,'cream',32,.38,bev=.02);[around(0,0,.4,6.8,z,lambda:poly(arch(.16,.3),.03,'lit_p',(0,-.01,0))) for z in(-40,0,40)];petals(0,0,7.15,.66,.06,.62,['coral','pink'],3,9);ball((0,0,7.86),.1,'brass',3)
# 처마 전구와 물결 천
for i in range(26):
    a=i/26*2*math.pi;p=Ve((2.68*math.cos(a),2.68*math.sin(a),4.84));cyl(p,p-Ve((0,0,.1)),.03,'wire',8);cyl(p-Ve((0,0,.18)),p-Ve((0,0,.08)),.075,'brass',12,.04);ball(p-Ve((0,0,.25)),.075,'blb',2,sq=(1,1,1.2))
for i in range(12):
    a0,a1=i/12*2*math.pi,(i+1)/12*2*math.pi
    def f(u,v,a0=a0,a1=a1):a=a0+(a1-a0)*u;return Ve((2.5*math.cos(a),2.5*math.sin(a),4.84-v*(.16+.34*math.sin(u*math.pi))))
    sheet(f,14,3,'cream' if i%2 else 'pink',.025)
# ---- 손잡이로 돌리는 작은 톱니 ----
gx,gy=2.75,-1.75
cyl((gx,gy,-.62),(gx,gy,-.3),.55,'mus',36,bev=.02);[box(gx+.6*math.cos(i/12*6.2832)-.08,gy+.6*math.sin(i/12*6.2832)-.07,-.6,.16,.14,.28,'mus',rot=(0,0,i/12*6.2832),bev=.02) for i in range(12)]
cyl((gx,gy,-.8),(gx,gy,.25),.08,'brass',20);cyl((gx,gy,.22),(gx-.55,gy-.12,.22),.05,'brass',14);cyl((gx-.55,gy-.12,.2),(gx-.55,gy-.12,.6),.085,'red',18,.07,bev=.02)
# ---- 받치는 책 더미와 나무 다리 ----
z=-.66
for w,d,h,c,rz in((5.6,4.6,.5,'coral',-9),(5.2,4.4,.42,'cream',5),(5.7,4.7,.55,'teal',-3)):z-=h;book(-w/2,-d/2+.1,z,w,d,h,c,rz)
for x in(-2.3,2.3):
    for y in(-1.8,1.8):stick((x,y,-9),(x,y,z),.12)
stick((-2.3,-1.8,-5),(2.3,-1.8,z-.2),.07,'wood');stick((2.3,-1.85,-5),(-2.3,-1.85,z-.2),.07,'wood')
# ---- 캐릭터 ----

# ---- 뒤: 흐려지는 종이 마을 ----
hill(-6.2,17,-7.0,7.6,'h1',(1,.7,1.0),.1);hill(6.4,20,-7.2,8.4,'h1',(1,.7,1.05),.1);hill(0,33,-7,12,'h2',(1.6,.5,.85),.08)
for x,y,zz,h,rf,k,wl in((-4.6,13.5,-.6,1.8,'pink','gable','cream'),(-5.9,15.5,.8,2.0,'coral','hip','sand'),(-3.3,16,-.7,2.4,'coral','gable','cream'),(4.4,14.5,-.8,2.0,'coral','gable','cream'),(5.8,16.5,.9,2.2,'pink','dome','sand'),(3.2,18,-.4,2.8,'pink','hip','cream'),(-1.2,26,1.8,2.8,'coral','dome','cream'),(1.6,27,1.8,2.4,'pink','gable','sand'),(-6.8,21,3.0,2.2,'pink','gable','cream'),(7.2,22,3.0,2.2,'coral','gable','cream')):hut(x,y,zz,1.5,1.5,h,wl,rf,random.uniform(-46,-32),k,1.15)
aqueduct(-3.2,22,-1.5,4,2.4,3.8,'sand')
for x,y,zz,s in((-3.9,11.5,-1.2,1.2),(3.9,12.5,-1.4,1.3),(-5.6,12.4,-.6,1.2),(5.6,13,-.4,1.1)):bush(x,y,zz,s,'leaf')
wh=(3.5,9.5,2.3)
for q in(0,.6):
    poly(circ(1.3,56),.13,'wood',(wh[0],wh[1]+q,wh[2]),'l',[circ(1.05,56)])
    for i in range(8):a=i/8*2*math.pi+.1;stick((wh[0],wh[1]+q,wh[2]),(wh[0]+1.15*math.cos(a),wh[1]+q,wh[2]+1.15*math.sin(a)),.07,'wood')
box(wh[0]-.2,wh[1]-.1,-7,.4,.9,9.3,'dwood')
pole(-3.35,4.2,-4,10.6);lamps((-6,5,8.0),(-3.35,4.2,6.3),.3,1,1.1);lamps((-3.35,4.2,6.3),(5.2,5.2,7.2),.9,6,1.1)
puff(-3.4,12,8.6,.9);puff(4.6,15,9.8,1.1)
# ---- 앞: 크게 흐려지는 잎 ----
for x,az,el,L,m in((-2.75,80,76,2.6,'leaf'),(-3.1,50,58,2.0,'teal2'),(2.8,100,75,2.6,'teal2'),(3.2,135,57,2.0,'leaf')):leaf((x,-6.5,-4.6),az,el,L,.95,m,.65)
fuzz(near=1.5,far=4,keep=18000)
world('#bfe8de',.42);sun((-.95,-.75,.72),4.9,'#ffdca8',2.5);point((0,-.4,4.2),46);area((5,-9,5),(0,0,2),120,'#fff0d8',4)
cam2((0,0,2.0),12,15.2,27,1.0,-90,-.9)
out2('stage',('#08a090','#3bb8a6','#a9dccb'),pct,spp,.14,0)
