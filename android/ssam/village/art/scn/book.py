exec(open('/tmp/w/scn/scn.py').read())
lcraft(dict(coral='#9c4070',red='#8a3560',pink='#c98aa0',cream='#f1e7bd',mus='#d9b24a',teal='#5b8792',navy='#3f5f86',mint='#b9c79c',plum='#5c3a6a',pen1='#d9b24a',pen2='#9c4070',pen3='#3f5f86',leaf='#a3b06a',leaf2='#c9b45a',white='#fbf3d4',cloud='#faf6dc',h1='#c9cc8e',h2='#dcdca4',h3='#ebe8ba',trim='#f6eccb',A='#6f8fa4',E='#9c4070',pur='#5c3a6a',green='#8a9a5a'),2.4)
def tower_book(x,y,z,w,d,h,c,rz=0,roof=None,win=1,lab='cream'):
    # 책이 곧 건물: 등(앞)에 이름판, 옆에 창, 위로 종이
    group(x+w/2,y+d/2,z,rz);x,y=-w/2,-d/2;t=.09
    box(x,y,0,w,t*1.6,h,c,bev=.05);box(x,y,0,t,d,h,c,bev=.015);box(x+w-t,y,0,t,d,h,c,bev=.015);box(x+t,y+t,.1,w-2*t,d-t-.08,h-.22,'pages',bev=0)
    for q in(.08,.16,.86,.92):box(x-.012,y-.02,h*q,w+.024,.05,.055,'gold',bev=.008)
    box(x+w*.14,y-.03,h*.56,w*.72,.04,h*.22,lab,bev=.012)
    if win:
        for i in range(int((h*.5)/.95)):
            z_=.5+i*.95
            if w>1.1:win2('l',x+w*.28,z_,y,.26,.54,i%3);win2('l',x+w*.72,z_,y,.26,.54,(i+1)%3)
            else:win2('l',0,z_,y,.26,.54,i%3)
        for i in range(int((h-.8)/1.05)):
            for u in(-d*.22,d*.24):win2('r',u,.5+i*1.05,w/2,.26,.54,(i+2)%3)
    pipe_([(w/2+.05,y+.2,.05),(w/2+.05,y+.2,h*.8),(w/2+.05,y+.5,h*.86),(w/2+.05,y+.5,h-.05)],.035,'brass');lampr2(w/2,y+d*.55,h*.92,1.5)
    if roof:box(x+.1,y+.2,h-.02,w-.2,d-.4,.1,'wood',bev=.02);cyl((0,.2,h+.05),(0,.2,h+.5),.12,'tin',18);cyl((-.2,-.1,h+.05),(-.2,-.1,h+.35),.16,'rust',18);ladder(x+w-.24,y-.1,h*.8,h+.05,.2,.05)
    end()
plat_(-3.6,-3.4,0,7.4,5.4,h=9)
tower_book(-3.3,-1.2,0,1.35,2.2,5.6,'A',2,1);tower_book(-1.85,-1.5,0,1.0,2.2,6.9,'navy',-2,1);tower_book(-.75,-1.9,0,1.75,2.7,8.6,'E',1,1,1,'white');tower_book(1.15,-1.2,0,1.05,2.1,5.2,'plum',3,1);tower_book(2.3,-1.4,0,1.2,2.2,6.6,'teal',-2,1)
door('l',.12,0.02,-1.93,.7,1.35,'mus');lampx(.66,-1.93,1.4,1.7)
# 눕힌 책 마당과 계단
z=0.02
for w,d,h,c,rz in((2.3,1.4,.3,'navy',4),(2.1,1.3,.26,'cream',-6),(1.9,1.2,.3,'E',5)):book(-3.4+(2.3-w)/2,-3.2+(1.4-d)/2,z,w,d,h,c,rz);z+=h
wallhouse(-2.3,-2.55,z,1.0,.9,.95,'wp1','cream','E',.65,4,'teal',0,None,False)
for i in range(4):book(1.4+j(.04),-3.35+i*.42,.02+(3-i)*0+i*.26,1.6,.9,.26,('cream','A','E','mus')[i],j(4))
tree(3.35,-3.0,0,1.1,'leaf');tree(.6,-3.1,0,.85,'leaf2','pen3');flagp(.1,-.5,8.6,1.4,'mus')
for i in range(5):book(-1.0-.03*i+j(.03),-4.3-.5*i,-.34-.33*i,1.5,.9,.31,('navy','cream','E','A','mus')[i],j(4));stick((-.9,-3.9-.5*i,-9),(-.9,-3.9-.5*i,-.4-.33*i),.06);stick((.35,-3.9-.5*i,-9),(.35,-3.9-.5*i,-.4-.33*i),.06)
bulbs((-2.6,-1.3,5.9),(.0,-1.9,7.6),.4,8,.075);bulbs((.8,-1.6,7.4),(3.4,-1.4,6.2),.6,8,.075);bulbs((-3.5,-3.3,2.6),(3.7,-3.3,2.2),.6,13,.07);stick((-3.5,-3.3,0),(-3.5,-3.3,2.7),.045);stick((3.7,-3.3,0),(3.7,-3.3,2.3),.045)
group(0,0,0,45);backtown(None,('coral','red'),('A','cream'),9,3);front(('leaf','navy','leaf2'));end()
S3=('#a18a44','#ece39c','#f3edbe')
shoot('book',[((.5,.5,2.0),20,20.4,36,1.7,-45,-.4),((-2.2,-1.0,1.9),20,17.6,36,1.8,-45,.3),((3.0,1.0,1.9),20,17.6,36,1.8,-45,.3)],S3)
