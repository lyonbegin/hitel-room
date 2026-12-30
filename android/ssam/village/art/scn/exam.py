exec(open('/tmp/w/scn/scn.py').read())
lcraft(dict(coral='#c4566a',red='#a8405a',pink='#c99a98',cream='#f0d9ba',mus='#dba650',teal='#5f8a86',navy='#544a78',mint='#a9bcae',pen1='#dba650',pen2='#c4566a',pen3='#5f8a86',leaf='#8f9a78',leaf2='#c98a6a',white='#f8ead2',cloud='#e6dfe0',h1='#8f93a6',h2='#a7a8b6',h3='#bcbcc6',trim='#f3e0c4',A='#eeb08e',E='#a8405a',pur='#544a78',green='#7f8f6a'),2.5)
plat_(-3.9,-2.6,0,8.0,4.6,h=9)
def arcade(x,y,z,n,w,h,d,m):
    for i in range(n):
        W=w;t=.2;r=(W-2*t)/2;o=[(-W/2,0),(-W/2+t,0),(-W/2+t,h-r-.35)]+[(-r*math.cos(a),h-r-.35+r*math.sin(a)) for a in[q/14*math.pi for q in range(1,14)]]+[(W/2-t,h-r-.35),(W/2-t,0),(W/2,0),(W/2,h),(-W/2,h)];poly(o,.3,m,(x+(i+.5)*w,y+.3,z),'l',bev=.02);box(x+i*w,y+.9,z,w,.1,h,'cream',bev=0)
        poly(arch(W-2*t,h-.35),.03,'lit_p',(x+(i+.5)*w,y+.88,z)) if (i+int(z))%3==0 else None
        # 줄에 건 시험지
        px=x+(i+.5)*w;p=box(px-.33,y-.03,z+.55,.66,.02,.92,('wp0','wp1','wp2')[i%3],rot=(j(.06),j(.05),0),bev=0,uvo=(0,0));box(px-.05,y-.06,z+1.42,.1,.05,.12,'wood',bev=.01);lampx(px+W/2-.02,y,z+h-.42,1.5)
    box(x,y+.2,z,n*w,d,.02,'wood',bev=0);box(x-.08,y-.08,z+h,n*w+.16,d+.2,.12,'wood',bev=.02);box(x+n*w-.3,y,z,.3,d,h,m,bev=.02)
    for i in range(2):win2('r',y+d*(.35+.35*i),z+.6,x+n*w,.34,.8,i)
    line([(x,y-.02,z+1.5),(x+n*w,y-.02,z+1.5)],.012,'wire')
arcade(-.6,-1.5,0,4,1.15,2.35,2.2,'A');arcade(.55,-1.3,2.47,3,1.15,2.1,1.9,'A');arcade(1.7,-1.1,4.7,2,1.15,1.95,1.6,'A')
for x,y,z in((3.6,-.2,2.5),(3.6,0,4.75)):cyl((x-.2,y,z),(x-.2,y,z+.5),.16,'tin',20)
# 시계탑
wallhouse(-2.15,-.55,0,2.0,2.0,3.2,'A','cream',None,1,0,'teal',0,('E','white'),True,True,.4);wallhouse(-2.15,-.5,3.25,1.85,1.85,2.0,'cream','A',None,1,1,None,1);box(-3.15,-1.5,5.3,2.0,2.0,2.2,['A','pink'],mi=[0,1,1,1,1,1],bev=.03);box(-3.25,-1.6,7.45,2.2,2.2,.16,'wood',bev=.03)
for f in 'lr':
    o=(-2.15,-1.52,6.4) if f=='l' else(-1.13,-.5,6.4);poly(circ(.84,56),.12,'brass',o,f,[circ(.72,56)]);poly(circ(.73,56),.05,'white',o,f)
    for i in range(12):
        a=i/12*6.2832;c,s=.6*math.cos(a),.6*math.sin(a);ball((o[0]+c,o[1]-.07,o[2]+s) if f=='l' else(o[0]+.07,o[1]+c,o[2]+s),.035,'ink',1)
    for a,l,w in((1.1,.36,.04),(2.6,.54,.03)):
        c,s=math.cos(a),math.sin(a);p=(o[0],o[1]-.09,o[2]) if f=='l' else(o[0]+.09,o[1],o[2]);q=(p[0]+l*c,p[1],p[2]+l*s) if f=='l' else(p[0],p[1]+l*c,p[2]+l*s);cyl(p,q,w,'ink',6)
for a in(-.85,.85):
    for b in(-.85,.85):pencil((-2.15+a,-.5+b,7.6),(-2.15+a,-.5+b,8.7),'pen1',.09,False)
group(-2.15,-.5,8.7);shingles(1.9,1.9,1.35,['E','E','coral'],.25);end();ball((-2.15,-.5,8.35),.3,'brass',3,0,(1,1,1.15));flagp(-2.15,-.5,10.05,1.0,'mus');ladder(-3.0,-1.62,3.3,5.2,.3,.14)
steps((-2.1,-3.4,-.9),(-2.1,-2.6,0),1.6,5);tree(3.5,-2.1,0,1.3,'leaf');tree(-3.6,-2.2,0,1.1,'leaf2');tree(1.5,-2.2,0,.9,'coral','pen3')
for x in(-.9,3.9):stick((x,-2.4,0),(x,-2.4,2.2),.045);lampr2(x,-2.4,2.2,1.7)
bulbs((-1.2,-1.5,5.2),(1.6,-1.2,4.9),.5,9,.075);bulbs((-.9,-2.4,2.2),(3.9,-2.4,2.2),.55,12,.07)
group(0,0,0,45);backtown(None,('coral','red'),('cream','pink'),9,11);front(('leaf','navy','leaf2'));end()
shoot('exam',[((.45,.45,2.2),20,20.6,36,1.7,-45,-.4)],('#6a6488','#a5a2b8','#e8c0a6'),.12,45,'#c4c4e2',.42,'#ffc890',5.6)
