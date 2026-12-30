# 마을마다 다른 흐린 배경. 게임 뒤에 깔린다
import sys;sys.path.insert(0,'/tmp/w/bl')
from kit4 import *
k=int(sys.argv[1])
SKY=[('#5aa3c9','#c3e6ec','#5f949a'),('#3f9a92','#8ccfc2','#1f7d78'),('#2c3068','#4a4f96','#2a4f6e'),('#a8924a','#f1eaa6','#8a7d42'),('#7fb2da','#d3dcf6','#9a7fb8'),('#6fa487','#c2e0c0','#5a8466'),('#d99a12','#f7cb3c','#c2801a'),('#726c94','#a7a3b8','#5f8583')][k]
A,E=[('#f0d3cc','#d4568c'),('#f3e2cf','#e8867f'),('#8fc4dc','#9a6fb8'),('#7f9fb4','#b04c80'),('#f6cf98','#8a68c4'),('#d9d6a4','#a3a62c'),('#f5946e','#cf3f38'),('#f4bd9c','#c2546a')][k]
mixh=lambda a,b,t:'#'+''.join('%02x'%round(int(a[i:i+2],16)*(1-t)+int(b[i:i+2],16)*t) for i in(1,3,5))
night=k==2;craft(dict(A=A,E=E,cream='#f7e8cc',white='#fff6e6',mus='#e8b456',h1=mixh(SKY[2],SKY[1],.35),h2=mixh(SKY[2],SKY[1],.6),h3=mixh(SKY[2],SKY[1],.8),leaf=mixh('#8fae5c',SKY[1],.25),cloud=mixh('#fffaf0',SKY[1],.25),coral=E,teal='#4c9693',red=E,trim='#fff4e0'),win=2.6 if night else 1.5,blb=7)
random.seed(k*7+3)
for x,y,z,r,m in((-9,20,-9,9,'h1'),(8,24,-9.5,10,'h1'),(0,34,-9,14,'h2'),(-14,38,-8,14,'h3'),(15,40,-8,15,'h3')):hill(x,y,z,r,m,(1.1,.7,1.0),.1)
for i in range(15):
    x=random.uniform(-9,9);y=random.uniform(17,30);g=-3.4+abs(x)*.42+(y-17)*.12;hut(x,y,g,1.6,1.6,random.uniform(1.6,3.2),random.choice(('A','cream','A')),'E',random.uniform(-46,-32),random.choice(('gable','gable','hip','dome')),1.2)
aqueduct(-3,31,-1,5,2.8,4.6,'A')
for i in range(9):x=random.uniform(-9,9);bush(x,random.uniform(15,19),-3.6+abs(x)*.42,random.uniform(.9,1.5),'leaf')
for x,y,z,s in((-6,24,9.6,1.6),(5.5,28,12,1.9),(9,22,7.4,1.2),(-1,34,15,2.0)):
    if not night:puff(x,y,z,s)
if night:
    mat('moonl','#ffdf9a',emit=1.5);R=2.3;group(4.6,26,11.5,0,0,-18);poly([(R*math.cos(math.radians(a)),R*math.sin(math.radians(a))) for a in range(50,311,6)]+[(R*.44+R*.83*math.cos(math.radians(a)),R*.83*math.sin(math.radians(a))) for a in range(292,67,-6)],.3,'moonl',(0,0,0),'l',bev=.05);end()
    for i in range(26):star(random.uniform(-9,9),random.uniform(20,30),random.uniform(4,17),random.uniform(.12,.3),'moonl')
if k in(3,7):
    for x,z in((-5.5,5.2),(6.4,6.4)):flag(x,22,z,1.6,'E') if 'flag' in globals() else None
if k==4:balloon(5,24,9.5,1.6,['E','cream','A','cream']);balloon(-6,30,12,1.4,['A','cream'])
lamps((-11,19,8.6),(11,19,9.4),1.6,12,1.5)
world(mixh(SKY[1],'#ffffff',.2) if not night else '#6a74c8',.55);sun((-.9,-.6,.8),4.6 if not night else 1.6,'#ffdcae' if not night else '#b0b8ff',3)
cam(z=3.2,el=8,H=21,D=26,A=.62);sc.camera.data.dof.focus_distance=17
r=sc.render;import bpy
def rend(name):
    e=.38+(.2 if night else 0);sky(*SKY,e);r.engine='CYCLES'
    render(f'/tmp/w/bake/back{k}.png',60,28,e,'AgX - Punchy')
_r=render
def render(out,pct,spp,expo,look):
    sc.render.resolution_x,sc.render.resolution_y=828,1772
    _r(out,pct,spp,expo,look)
import kit3
src=kit3.render.__code__
rend(k)
