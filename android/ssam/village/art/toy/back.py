# 마을 뒤에 깔리는 배경: python3 back.py 나올그림.png   겹겹이 세운 언덕 널, 뿔 나무, 나무 구름
import sys;out=sys.argv[1];sys.argv=['x','/tmp'];import os
H=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,H)
from kit import *
reset();random.seed(5)
for k,c in dict(sky='#f1d2a2',h0='#c3c58e',h1='#a9b582',h2='#8fa678',h3='#7b986e',h4='#6a8a65',h5='#5b7b5b',h6='#86a06f',h7='#a3b47c',cl='#ecc9a0').items():wood(k,c,.0 if k=='sky' else .05,.8,.35)
box(0,9,-20,40,.2,60,'sky',0)
def hill(y,z,am,ph,m,wl=6.0,n=60):P=[(-8,-22)]+[( -8+16*i/n, z+am*math.sin((-8+16*i/n)/wl*2*math.pi+ph)+am*.35*math.sin((-8+16*i/n)/wl*4.6+ph*2)) for i in range(n+1)]+[(8,-22)];ext(P[::-1] if 0 else P,.34,m,(0,y,0),'l',bev=.05);return lambda x:z+am*math.sin(x/wl*2*math.pi+ph)+am*.35*math.sin(x/wl*4.6+ph*2)
def tr(x,y,z,h,m='h5',m2='h4'):
    with at(x,y,z):cone(h*.34,h*.95,m,h*.10,8,None,random.uniform(0,40),4);rod((0,0,-.1),(0,0,h*.2),h*.05,'beech')
for x,z,s in((-.9,6.0,.95),(1.6,5.6,.62),(-2.9,6.9,.5)):
    P=[(-1.05,0),(1.05,0)]+[(1.05-.30+.30*math.cos(R(a)),.30+.30*math.sin(R(a))) for a in range(-80,91,17)]+[(.10+.62*math.cos(R(a)),.42+.62*math.sin(R(a))) for a in range(20,165,16)]+[(-.72+.33*math.cos(R(a)),.32+.33*math.sin(R(a))) for a in range(80,262,18)]
    with at(x,7.6,z,0,0,0,s):o=ext(P,.22,'cl',(0,0,0),'l',bev=.06);o.visible_shadow=False
L=[(6.6,4.6,.7,.4,'h2',5.2),(5.8,3.5,.6,2.3,'h1',4.6),(5.0,2.2,.7,4.0,'h3',5.6),(4.2,.7,.6,1.1,'h4',5.0),(3.4,-1.0,.7,3.1,'h3',5.8),(2.6,-2.9,.6,5.0,'h5',5.0),(1.8,-4.6,.7,.7,'h4',5.6),(1.0,-6.3,.55,2.6,'h6',4.8),(.2,-7.7,.5,4.6,'h7',5.2)]
T={0:[(2.7,1.2),(3.3,.9)],1:[(.7,1.2),(1.3,1.0)],2:[(-3.2,1.6),(3.0,1.5)],3:[(2.6,2.2),(-1.2,1.0)],4:[(-3.0,1.5),(.5,.9),(3.4,1.6)],5:[(-1.9,1.4)],6:[(-3.2,2.0),(1.1,1.2)],7:[(3.0,2.4),(-.6,1.1),(-2.2,1.5)],8:[(2.3,2.6),(-3.1,2.4),(-2.2,1.6)]}
for i,(y,z,am,ph,m,wl) in enumerate(L):
    f=hill(y,z,am,ph,m,wl)
    for x,h in T[i]:tr(x,y+.05,f(x)-.10,h*.68,('h4','h5')[i%2] if i<7 else 'h5')
l=bpy.data.lights.new('s','SUN');l.energy=3.2;l.angle=R(16);l.color=lin('#fff0dc')[:3];o=bpy.data.objects.new('s',l);o.rotation_euler=V((-.7,-1.0,.95)).to_track_quat('Z','Y').to_euler();col.objects.link(o)
w=bpy.data.worlds.new('w');sc.world=w;w.use_nodes=True;b=next(n for n in w.node_tree.nodes if n.type=='BACKGROUND');b.inputs[0].default_value=lin('#f3e7d0');b.inputs[1].default_value=.62
c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);c.type='ORTHO';c.sensor_fit='VERTICAL';c.ortho_scale=16;d=V((0,-1,.10)).normalized();o.location=V((0,0,0))+d*30;o.rotation_euler=d.to_track_quat('Z','Y').to_euler();sc.camera=o
q=sc.render;q.engine='CYCLES';y=sc.cycles;y.samples=int(os.environ.get('SPP','64'));y.use_denoising=True;y.max_bounces=5;q.resolution_x,q.resolution_y=720,1541;sc.view_settings.view_transform='Standard';q.image_settings.file_format='PNG';q.filepath=out;bpy.ops.render.render(write_still=True)
