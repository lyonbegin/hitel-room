exec(open('/tmp/w/scn/scn.py').read())
lcraft(dict(coral='#8f9a34',red='#7c8630',pink='#d9cf98',cream='#efe3bd',mus='#d9b04a',teal='#3f8f82',navy='#4a5f4a',mint='#a9cfb0',pen1='#d9a63c',pen2='#8f9a34',pen3='#3f8f82',leaf='#a3b83e',leaf2='#c2cc58',white='#f7edd2',cloud='#f4f2dc',h1='#8fbd9a',h2='#abd0ae',h3='#c4dfc4',trim='#f3e7c4',A='#ddd3a0',E='#8f9a34',pur='#8a7a4a',green='#6f8f3a'))
Z=[0,1.5,3,4.5];X=[(-4.4,-4.2),(-1.2,-4.2),(-1.2,-1.0),(2.0,-1.0)]
for (x,y),z in zip(X,Z):plat_(x,y,z,2.5,2.5,h=9+z)
steps((-1.92,-2.5,0),(-1.18,-2.5,1.5),1.0,6);steps((0.0,-1.72,1.5),(0.0,-.98,3),1.0,6);steps((1.28,.4,3),(2.02,.4,4.5),1.0,6)
# 초등
wallhouse(-3.25,-2.95,0,1.45,1.4,1.15,'cream','A','E',.8,0,'teal',0,None,False);tree(-4.05,-3.8,0,.9,'leaf');box(-2.5,-3.95,.02,.3,.3,.22,'wood',rot=(0,0,.3),bev=.02)
# 중등
wallhouse(-.05,-2.85,1.5,1.6,1.5,1.35,'A','pink','' or None,.9,0,'mus',1,('E','white'));wallhouse(-.05,-2.8,2.9,1.4,1.3,1.05,'wp1','A','E',.9,3,None,2);tree(-.95,-3.85,1.5,.8,'leaf2','pen3')
# 고등: 높은 탑
wallhouse(.05,.25,3,1.75,1.7,2.1,'wp0','A',None,1,-1,'teal',0,('E','white'));wallhouse(.05,.3,5.15,1.55,1.5,1.7,'A','pink',None,1,2,None,1);crown(-.85,-.6,6.9,1.8,1.8,'cream',.3)
cyl((.05,.3,6.9),(.05,.3,8.1),.62,'cream',40,.58,bev=.02)
for a in(-40,5,50):around(.05,.3,.6,7.15,a,lambda:win2('l',0,0,0,.26,.55,1))
petals(.05,.3,8.05,.95,.05,1.25,['E','E','leaf2'],4,14);ball((.05,.3,9.4),.12,'brass',3);flagp(.05,.3,9.4,1.1,'mus');ladder(-.78,-.72,3.05,5.1,.3,.16)
# 그 밖: 별 보는 집
wallhouse(3.25,.25,4.5,1.5,1.5,1.1,'cream','A',None,1,0,'mus',0);cyl((3.25,.25,5.65),(3.25,.25,5.85),.8,'wood',40);
random.seed(3)
for q in range(4):
    t0=q/4*1.38;Rr=.74*math.cos(t0);nn=max(6,int(13*math.cos(t0)**.8))
    for i in range(nn):
        a=(i+.5*(q%2))/nn*2*math.pi;w=2*math.pi*Rr/nn*1.2
        def f(u,v,t0=t0,a=a,w=w):t=min(1.5,t0+.44-u*.6);e=(v-.5)*2;ww=w/2*(1 if u<.5 else math.sqrt(max(0,1-((u-.5)/.5)**2))+.03);rr=.74*math.cos(t)+.04*u+.012;b=a+e*ww/max(.2,rr)*(1 if t<1.2 else .8);return Ve((3.25+rr*math.cos(b),.25+rr*math.sin(b),5.85+.7*math.sin(t)))
        sheet(f,8,5,'teal' if (i+q)%3 else 'cream',.02)
a=Ve((3.15,.1,6.3));d=Ve((-.6,-.6,.62)).normalized();cyl(a,a+d*.7,.17,'navy',28,.15,bev=.01);cyl(a+d*.65,a+d*1.3,.13,'brass',28,.12,bev=.01);tree(4.1,1.1,4.5,.9,'leaf')
bulbs((.6,-.4,6.7),(3.0,-.4,6.0),.5,8,.07);bulbs((-3.0,-3.6,2.0),(-.5,-3.6,4.0),.35,7,.065);bulbs((-.6,-3.5,4.1),(-.2,-.6,6.2),.3,6,.065)
for (x,y,z) in((-4.3,-4.1,0),(1.2,-4.1,1.5)):stick((x,y,z),(x,y,z+1.6),.045);lampr2(x,y,z+1.6,1.6)
group(0,0,0,45);backtown(None,('coral','red'),('cream','pink'),9,5);front(('leaf','teal','leaf2'));end()
S3=('#5f957a','#b9dcbc','#dfe9c6')
C=lambda x,y,z,H=18.4:((x+.35,y+.35,z-1.75+.35),21,H,36,1.7,-45,-.9)
shoot('level',[C(-3.2,-3,2.2,16.5),C(0,-2.8,3.8,17.5),C(.0,.3,5.4,19.5),C(3.2,.3,6.0,17.5)],S3)
