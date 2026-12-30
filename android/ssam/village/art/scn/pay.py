exec(open('/tmp/w/scn/scn.py').read())
lcraft(dict(coral='#d9503f',red='#c43f34',pink='#e2a5a0',cream='#f8ebc0',mus='#efc452',teal='#2f9d95',navy='#7a4460',mint='#b9e6cc',pen1='#efc452',pen2='#d9503f',pen3='#2f9d95',leaf='#a9c650',leaf2='#f0954a',white='#fff6da',cloud='#fdfbe6',h1='#8fd4ae',h2='#b4e2ae',h3='#d3edb4',trim='#fbf0cc',A='#f0c873',E='#c43f34',pur='#7a4460',green='#8fb04a'),2.3)
mat('sea','#2cc0b8',bump=.8,rough=.18,edge=0,var=.12,scale=7,sheen=0);w=-1.6;box(-70,-70,w-.4,140,140,.4,'sea',bev=0)
plat_(-1.7,-.6,0,4.0,4.0,h=3)
wallhouse(.3,1.4,0,2.5,2.5,2.9,'A','pink',None,1,0,'teal',0,('E','white'),True,True,.42);wallhouse(.3,1.45,2.95,2.3,2.3,2.4,'cream','A',None,1,-1,None,1,None,True,True,.42);crown(-1.0,.15,5.4,2.6,2.6,'A',.4);wallhouse(.3,1.45,5.4,1.5,1.5,1.5,'cream','pink','E',1.5,0,None,0);flagp(.3,1.45,8.35,1.3,'mus')
# 금고 문: 큰 동전
poly(circ(.78,56),.14,'brass',(.3,.17,4.25),'l',[circ(.62,56)]);poly(circ(.62,56),.08,'gold',(.3,.2,4.25));dia((.3,.06,4.25),.26)
gear(1.95,-.55,1.2,.72,'wood',14,6,.1,.16);gear(2.75,-.4,2.1,.42,'rust',10,5,.1,.14) if 'gear' in globals() else None
# 물 위 일곱 걸음. 하루에 하나씩 불이 켜진다
Q=[(3.6,-4.6),(2.0,-5.3),(.2,-5.4),(-1.5,-4.8),(-2.9,-3.6),(-3.5,-1.9),(-2.8,-.2)]
for i,(x,y) in enumerate(Q):
    h=.30+i*.2;z=w+h
    for a in range(4):b=a*1.5708+.78;stick((x+.5*math.cos(b),y+.5*math.sin(b),w-1.5),(x+.5*math.cos(b),y+.5*math.sin(b),z-.1),.06)
    cyl((x,y,z-.16),(x,y,z),.82,'wood',40,bev=.03);cyl((x,y,z),(x,y,z+.03),.62,('line','grid')[i%2],36,bev=0);stick((x,y+.3,z),(x,y+.3,z+.85),.04);cyl((x-.0,y+.3,z+1.1),(x,y+.22,z+1.1),.34,'brass',36,bev=.02);cyl((x,y+.23,z+1.1),(x,y+.17,z+1.1),.25,'gold',30,bev=.01)
    if i<4:ball((x+.35,y-.35,z+.14),.09,'blb',2);glow((x+.35,y-.4,z+.3),2.2)
    n=Q[i+1] if i<6 else(-1.6,.4);z2=(w+.30+(i+1)*.2) if i<6 else 0;ruler((x+(n[0]-x)*.3,y+(n[1]-y)*.3,z-.02),(x+(n[0]-x)*.72,y+(n[1]-y)*.72,z2-.05),.5)
def boat(x,y,s,c,rz):
    group(x,y,w,rz,0,0,s);poly([(-1,.45),(1,.45),(.68,0),(-.68,0)],.5,c,(0,.25,0),'l',bev=.04);cyl((0,0,.4),(0,0,2.1),.035,'dwood',8);poly([(.06,.62),(.95,.7),(.06,2.0)],.03,'white',(0,0,0));poly([(-.06,.62),(-.66,.7),(-.06,1.75)],.03,c,(0,0,0));end()
boat(4.6,-1.6,.8,'coral',20);tree(1.95,3.0,0,1.2,'leaf');tree(-1.35,-.2,0,1.0,'leaf2');bulbs((-.8,.2,5.2),(-3.4,-1.6,1.4),.4,9,.075);bulbs((1.5,.2,5.2),(3.6,-4.3,.9),.8,12,.075)
group(0,0,0,45);backtown(None,('coral','red'),('cream','A'),9,14,y0=19);front(('leaf','teal','leaf2'),.8,-15,-7.6);end()
shoot('pay',[((.0,.0,1.45),22,20.2,36,1.7,-45,.6)],('#9fb84a','#e6f09a','#a8ecd0'),.12,45,'#d9efd8',.46)
