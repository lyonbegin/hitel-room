exec(open('/tmp/w/scn/scn.py').read())
lcraft(dict(coral='#7f5fb8',red='#6a4aa4',pink='#d98aa8',cream='#f6e3b4',mus='#eab458',teal='#5fa6b8',navy='#5a4a9a',mint='#c8d8ec',pen1='#eab458',pen2='#d98aa8',pen3='#7f5fb8',leaf='#c79ad8',leaf2='#e8a0b8',white='#fff3da',cloud='#fbf4f4',h1='#a9b6de',h2='#bccaea',h3='#d3dcf2',trim='#fbeccc',A='#efb67e',E='#6a4aa4',pur='#5a4a9a',green='#a58ac8'),2.3)
# 정면을 보는 큰 아치 무대 (az -90)
cyl((0,0,-.5),(0,0,0),4.2,'dwood',72,bev=.03);planks(-3.0,-3.0,-.02,6.0,6.0,.05,22,'wood');cyl((0,-.6,0.03),(0,-.6,.25),2.1,'cream',72,bev=.02);cyl((0,-.6,.25),(0,-.6,.42),1.75,'E',72,bev=.02);cyl((0,-.6,.42),(0,-.6,.47),1.62,'line',72,bev=.01)
for i in range(30):a=i/30*2*math.pi;ball((2.05*math.cos(a),-.6+2.05*math.sin(a),.3),.055,'blb',2)
o=[(-3.3,0),(-2.1,0),(-2.1,3.4)]+[(-2.1*math.cos(a),3.4+2.1*math.sin(a)) for a in[q/24*math.pi for q in range(1,24)]]+[(2.1,3.4),(2.1,0),(3.3,0),(3.3,6.3),(-3.3,6.3)]
poly(o,.7,'A',(0,1.9,0),'l',bev=.03);box(-3.5,1.0,6.25,7.0,1.1,.18,'wood',bev=.03);box(-3.6,2.2,0,7.2,.2,6.3,'navy',bev=0)
for i in range(17):a=(i+.5)/17*math.pi;ball((-2.28*math.cos(a),1.12,3.4+2.28*math.sin(a)),.075,'blb',2)
for s in(-1,1):
    for k in range(5):
        x=s*(2.05-.2*k)
        def f(u,v,x=x,s=s):return Ve((x+.09*math.cos(v*6.283)*(1+.3*u)-s*.28*math.sin(u*2.4),1.85+.09*math.sin(v*6.283),5.3-u*5.2))
        sheet(f,20,10,'E' if k%2 else 'coral',.02)
    group(s*3.15,.9,0,-38 if s<0 else -52);wallhouse(0,0,0,1.5,1.5,2.6,'A','pink',None,1,0,'teal',0,('E','white'));wallhouse(0,0,2.65,1.35,1.35,2.2,'cream','A',None,1,0,None,1);end()
    for z,r,h in((4.9,1.25,.75),(5.85,.95,.9)):
        petals(s*3.15,.9,z,r,r*.42,h,['E','coral','E'],3,15);cyl((s*3.15,.9,z+h-.02),(s*3.15,.9,z+h+.28),r*.42,'cream',32)
    petals(s*3.15,.9,6.95,.62,.05,.8,['E','coral'],3,11);ball((s*3.15,.9,7.85),.1,'brass',2)
wallhouse(0,1.6,6.45,2.2,1.4,1.5,'cream','A',None,1,0,None,0,None,True,True,.4);group(0,1.6,8.0);shingles(2.2,1.4,1.0,['E','E','coral'],.25);end();dia((0,.82,8.35),.2);flagp(0,1.6,9.0,1.0,'mus')
for i in range(9):x=-1.6+i*.4;L=.5+.5*math.sin((i+.5)/9*math.pi);line([(x,1.4,5.5),(x,1.4,5.5-L*.9)],.012,'wire');ball((x,1.4,5.4-L*.9),.11,('blb','leaf2','mus')[i%3],2)
steps((0,-3.9,-1.1),(0,-2.75,0),2.6,6);z=-.55
for w,d,h,c,rz in((8.4,6.6,.6,'E',-5),(7.9,6.2,.5,'cream',4),(8.5,6.6,.6,'A',-3)):z-=h;book(-w/2,-d/2+.2,z,w,d,h,c,rz)
for x in(-3.4,3.4):stick((x,-2.4,-10),(x,-2.4,z),.13)
tree(-2.9,-1.7,0,1.3,'leaf');tree(2.95,-1.6,0,1.3,'leaf2','pen3')
backtown(None,('coral','red'),('cream','A'),9,6,y0=15);balloon(-5.4,17,9.0,1.5,['E','cream','A','cream']);balloon(5.8,20,11.4,1.4,['pink','cream'])
front(('leaf','leaf2','navy'),.8,-7,-5);point((0,-.8,4.8),60);area((0,-8,6),(0,0,2),160,'#fff0dc',4)
shoot('intro',[((0,0,2.75),9,16.4,27,1.0,-90,-.6)],('#6e9ccc','#cddaf4','#f0cfe6'),.14,0,'#d3dcf4',.5)
