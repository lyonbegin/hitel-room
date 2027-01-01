# 마을 뒤 배경: python3 back.py 마을 나올그림.png. 마을보다 흐리고, 대비가 약하고, 작게
import os,sys;TH,OUT_=sys.argv[1],sys.argv[2];H_=os.path.dirname(os.path.abspath(__file__));g=globals();rd=lambda p:compile(open(os.path.join(H_,p)).read(),p,'exec')
exec(rd('../toy/kit.py'),g);exec(rd('core.py'),g);PIECE={};SPIN={}
def piece(f):PIECE[f.__name__]=f;return f
exec(rd(TH+'.py'),g);reset();random.seed(5)
def sky(*cs):
    """위에서 아래로 물드는 하늘. cs=[(높이 0~1,색)]"""
    m=bpy.data.materials.new('sky');m.use_nodes=True;MT['sky']=m;t=m.node_tree;t.nodes.clear();o=t.nodes.new('ShaderNodeOutputMaterial');e=t.nodes.new('ShaderNodeEmission');c=t.nodes.new('ShaderNodeTexCoord');s=t.nodes.new('ShaderNodeSeparateXYZ');r=t.nodes.new('ShaderNodeValToRGB');t.links.new(c.outputs['Generated'],s.inputs[0]);t.links.new(s.outputs[2],r.inputs[0]);t.links.new(r.outputs[0],e.inputs[0]);t.links.new(e.outputs[0],o.inputs[0]);E=r.color_ramp.elements;r.color_ramp.interpolation='EASE'
    for i,(p,k) in enumerate(sorted(cs)):q=E[i] if i<2 else E.new(p);q.position=p;q.color=lin(k)
    o=box0(0,14,-8.6,12,.1,17.2,'sky',0);o.visible_shadow=False
def flat(n,c,k=0,ru=.9):plain0(n,c,ru,emit=k)
def ridge(y,z,am,ph,m,wl=6,sharp=0,t=.3,f=None):
    h=f or(lambda x:z+am*math.sin(x/wl*6.283+ph)+am*.35*math.sin(x/wl*4.6*2+ph*2)+(am*sharp*abs(((x*.9+ph)%1.7)/1.7-.5)*2 if sharp else 0));n=90;P=[(-6,-12)]+[(-6+12*i/n,h(-6+12*i/n)) for i in range(n+1)]+[(6,-12)];ext0(P,t,m,(0,y,0),'l',bev=.03);return h
def cloudb(x,y,z,s,m):
    for i,(a,b,r) in enumerate(((-.9,0,.42),(-.45,.18,.55),(.05,.30,.66),(.55,.14,.52),(.95,0,.38),(0,-.10,.6),(-.5,-.14,.45),(.5,-.14,.45))):o=ball0(x+a*s,y+.2*(i%3)*s,z+b*s,r*s,m,(1,1,.82),28);o.visible_shadow=False
def puffs(z0,z1,n,ms,s0=.5,s1=1.2,y0=3,y1=10):
    for i in range(n):t=i/n;cloudb(random.uniform(-3.8,3.8),y0+(y1-y0)*(1-t),z0+(z1-z0)*(1-t)+random.uniform(-.4,.4),random.uniform(s0,s1)*(.7+.5*t),ms[i%len(ms)])
SUN=dict(e=2.6,c='#fff0dc',amb=.6,sky='#f3e7d8')
def b_clay():
    sky((0,'#8a78b8'),(.35,'#c08cc0'),(.62,'#f0a8a8'),(.82,'#f4b49c'),(1,'#b888c0'));[claymat(n,c) for n,c in(('c1','#f2b0b4'),('c2','#e0a0c4'),('c3','#a88cc8'),('c4','#8f7cbc'),('c5','#f6c2b0'))]
    for y,z,m in((11,1.2,'c3'),(9.5,-.6,'c4'),(8,-2.4,'c3')):ridge(y,z,.8,y,m,5)
    puffs(-7.5,-3.2,13,('c1','c2','c5','c3'),.7,1.3);puffs(4.2,7.2,5,('c5','c1'),.35,.7,8,10)
def b_tin():
    sky((0,'#8a5e40'),(.5,'#a87850'),(1,'#7c5038'));
    for i in range(14):box0(-5.2+i*.8,12,-9,.77,.2,19,('plk','plk2')[i%2],.02)
    for z in(5.2,1.6,-2.2):
        box0(0,10.6,z-.25,12,1.6,.22,'plk3',.03)
        for i in range(9):
            x=-4.1+i*.98+j(.15);h=random.uniform(.8,1.5);k=(i*3+int(z*2))%5
            if k<3:can(x,10.5,z+h-.03,z-.03,.34,('tin','red','teal','cream')[(i+int(z))%4],ribs=8)
            elif k==3:box0(x,10.5,z-.03,.66,.5,h*.8,('red','teal','yellow')[i%3],.02);win(x,z+.2,.26,.3,-10.25,'l') if 0 else ext0(rect(.24,.28),.02,'lit',(x,10.24,z+.2),'l',bev=0)
            else:can(x,10.5,z+.6,z-.03,.26,'tin',ribs=5);[rod0((x+a*.08,10.5,z+.5),(x+a*.2,10.5,z+1.3+.2*abs(a)),.035,('beech','yellow','red')[a%3]) for a in(-1,0,1)]
    ridge(5,-5.6,.2,1,'plk2',7)
def b_ceram():
    sky((0,'#3a4f86'),(.4,'#2c4178'),(.75,'#22356a'),(1,'#1b2a58'));[flat(n,c) for n,c in(('t1','#34487c'),('t2','#2c3f72'),('t3','#405690'),('cl','#4a5e98'),('cl2','#566aa4'))];flat('wl','#f0a850',.55);random.seed(3)
    for k,(y,m,zz,n) in enumerate(((12,'t3',2.2,8),(10.5,'t2',-.6,7),(9,'t1',-3.4,6))):
        for i in range(n):
            x=-4.2+i*8.6/n+j(.3);w=random.uniform(.36,.62);h=random.uniform(.6,2.6);box0(x,y,-11,w*2,.5,11+zz+h,m,.08);ext0([(-w*1.25,0),(w*1.25,0),(w*.3,w*1.1),(0,w*1.5),(-w*.3,w*1.1)],.5,m,(x,y,zz+h-.03),'l',bev=.04)
            for q in range(7):ext0(rect(.13,.19),.02,'wl',(x+random.choice((-.5,0,.5))*w,y-.27,zz+h-.4-q*random.uniform(.5,.9)-.2*q),'l',bev=0)
    puffs(-7.5,5.5,13,('cl','cl2'),.5,1.0,6.5,8.5)
def b_snow():
    sky((0,'#aebcf0'),(.45,'#c2b8f0'),(.66,'#f4c6c8'),(.78,'#e6c2dc'),(1,'#8f9ae0'));[snowmat(n,c,d) for n,c,d in(('s1','#e2dcf8','#b4b2e4'),('s2','#cdcef4','#a2a8de'),('s3','#dfe6fb','#a9b9ea'))]
    o=ball0(-2.3,13.4,3.1,.42,'bulb');o.scale=(1,.2,1)
    flat('au','#9fe8cf',.22);flat('au2','#b6c8f8',.16)
    for q,(z,m,x0) in enumerate(((6.1,'au',-.2),(6.9,'au2',.6),(5.5,'au',1.4))):o=grid(lambda u,v:V((-4+8*u+x0,13+.1*q,z+.30*math.sin(u*9+q)+.9*v*(.5+.5*math.sin(u*5+q)))),40,2,m);o.visible_shadow=False
    for i,(y,z,a,m) in enumerate(((12,2.6,1.3,'s2'),(10.6,1.1,1.5,'s1'),(9.2,-1.2,1.3,'s3'),(7.8,-3.6,1.1,'s1'))):ph=i*1.7;ridge(y,z,0,0,m,f=lambda x,z=z,a=a,ph=ph:z+a*(1.1*abs(((x*.42+ph)%1)-.5)*2+.45*abs(((x*1.1+ph*2)%1)-.5)*2+.10*NZ.noise(V((x*4,ph,0))))-a*.8)
    puffs(-7.6,-3.0,13,('s1','s3','s2'),.7,1.2,4,7)
def b_yarn():
    sky((0,'#9a78c8'),(.5,'#a884cc'),(.8,'#d09cc8'),(1,'#f0b8b0'));[yarnmat(n,c) for n,c in(('y1','#a888cc'),('y2','#9476be'),('y3','#c49cd0'),('y4','#dcb0cc'))]
    for i,(y,z,m) in enumerate(((11,1.4,'y3'),(9.5,-.8,'y1'),(8,-3.0,'y2'),(6.5,-5.2,'y1'))):
        h=ridge(y,z,.7,y*1.3,m,5.2)
        for q in range(4):sweep([(-5+10*t/60,y-.17-.01*q,h(-5+10*t/60)-.06-q*.17) for t in range(61)],.085,('y3','y4','y1','y2')[(i+q)%4],6)
    for x,y,z,r,m in((-2.4,10.5,5.0,.62,'y4'),(1.9,10.2,6.0,.42,'y3'),(2.7,9.0,1.6,.5,'y4'),(-3.0,7,-3.2,.55,'y3'),(1.4,6,-4.8,.6,'y4')):ball(x,y,z,r,m);sweep([(x+r*.6+t*.16,y,z-r*.5-.5*math.sin(t*.5)-t*.05) for t in range(14)],.035,m,6)
def b_steam():
    sky((0,'#4a5464'),(.4,'#465062'),(.7,'#566072'),(1,'#333c4c'));[flat(n,c) for n,c in(('t1','#3c4656'),('t2','#333c4b'),('t3','#4c5768'),('sm','#6a7484'),('sm2','#5c6676'))];flat('wl','#f0a04a',.6);random.seed(8)
    for k,(y,m,zz,n) in enumerate(((12,'t3',1.8,7),(10.5,'t1',-.8,6),(9,'t2',-3.8,5))):
        for i in range(n):
            x=-4.1+i*8.6/n+j(.25);w=random.uniform(.45,.75);h=random.uniform(.3,1.6);box0(x,y,-11,w*2,.5,11+zz+h,m,.03)
            if i%2:ext0([(-w,0)]+[(w*math.cos(math.pi-q/10*math.pi),w*.6*math.sin(q/10*math.pi)) for q in range(11)],.5,m,(x,y,zz+h-.02),'l',bev=.02)
            [rod0((x+a*w*.5,y,zz+h-.2),(x+a*w*.5,y,zz+h+random.uniform(.9,2.0)),.10,m,.085) for a in((-1,1) if i%3==0 else(.4,))]
            for q in range(4):[ext0(arch(.17,.28),.02,'wl',(x+a*w*.5,y-.27,zz+h-.55-q*.75),'l',bev=0) for a in(-1,0,1) if random.random()<.55]
        for q in range(9):a=-4.4+q*1.1;tube0([(a+.5*math.cos(t/10*math.pi),y-.4,zz-1.6+.5*math.sin(t/10*math.pi)) for t in range(11)],.045,m)
        box0(0,y-.4,zz-1.1,12,.1,.14,m,.01)
    puffs(-7.5,4.8,12,('sm','sm2'),.4,.9,6,8.5)
    with at(1.6,11,6.0,0,0,-6):o=lathe0([(.02,-1)]+[(.34*math.sin(t/14*math.pi)**.7,-math.cos(t/14*math.pi)) for t in range(1,14)]+[(.02,1)],'t3',(0,0,0),24,(1,0,0));box0(0,0,-.50,.6,.2,.16,'wl',.02)
def b_paper():
    sky((0,'#8fd0d4'),(.5,'#84ccc8'),(.8,'#a8dccc'),(1,'#f6d2b4'));[pmat(n,c) for n,c in(('p1','#a9ddd2'),('p2','#8fcfc4'),('p3','#7cc2ba'),('p4','#a4cfe4'),('p5','#c4e6da'),('p6','#f2dcc6'))]
    for i,(y,z,a,m) in enumerate(((12,4.4,.5,'p5'),(11.3,2.9,.6,'p1'),(10.6,1.5,.5,'p4'),(9.9,.2,.6,'p2'),(9.2,-1.2,.6,'p1'),(8.5,-2.6,.6,'p3'),(7.8,-4.0,.6,'p4'),(7.1,-5.4,.6,'p2'),(6.4,-6.8,.5,'p5'))):
        s=i*3.1;h=lambda x,z=z,a=a,s=s:z+a*math.sin(x*1.1+s)+a*.4*math.sin(x*2.3+s*2)+.05*NZ.noise(V((x*9,s,0)))
        ridge(y+.02,0,0,0,'rip',t=.06,f=lambda x:h(x)+.05+.03*NZ.noise(V((x*14,s,3))));ridge(y-.05,0,0,0,m,t=.16,f=h)
    for x,z,s in((-2.2,6.4,.8),(1.7,5.7,.6)):sheet([(x+a*s,z+b*s) for a,b in((-1,0),(1,0),(1.1,.25),(.75,.45),(.5,.72),(0,.78),(-.35,.55),(-.8,.5),(-1.1,.22))],0,.10,'p6',.03,f='l',pos=(0,11.6,0))
if TH=='tin':[bare(n,c,d) for n,c,d in(('plk','#8a5e42','#744c34'),('plk2','#7c5239','#68432e'),('plk3','#9a6c4a','#805438'))];[MT[n].node_tree.nodes['Principled BSDF'].inputs['Metallic'].__setattr__('default_value',0) for n in('plk','plk2','plk3')]
g['b_'+TH]()
l=bpy.data.lights.new('s','SUN');l.energy={'ceram':1.6,'steam':1.5,'tin':2.0}.get(TH,2.6);l.angle=R(16);l.color=lin('#fff0dc')[:3];o=bpy.data.objects.new('s',l);o.rotation_euler=V((-.7,-1.0,.95)).to_track_quat('Z','Y').to_euler();col.objects.link(o)
w=bpy.data.worlds.new('w');sc.world=w;w.use_nodes=True;b=next(n for n in w.node_tree.nodes if n.type=='BACKGROUND');b.inputs[0].default_value=lin({'ceram':'#c8d4ff','steam':'#d0dcf0','snow':'#e0e4ff','clay':'#ffdce6','yarn':'#ecd8ff'}.get(TH,'#f3ead8'));b.inputs[1].default_value=.62
c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);c.type='ORTHO';c.sensor_fit='VERTICAL';c.ortho_scale=16;d=V((0,-1,.06)).normalized();o.location=V((0,0,0))+d*30;o.rotation_euler=d.to_track_quat('Z','Y').to_euler();sc.camera=o
q=sc.render;q.engine='CYCLES';y=sc.cycles;y.samples=int(os.environ.get('SPP','16'));y.use_denoising=True;y.max_bounces=4;q.resolution_x,q.resolution_y=440,942;sc.view_settings.view_transform='Standard'
i=q.image_settings
if hasattr(i,'media_type'):i.media_type='IMAGE'
i.file_format='PNG';q.filepath=OUT_;bpy.ops.render.render(write_still=True)
