exec(open('/tmp/w/scn/scn.py').read())
lcraft(dict(coral='#dd7f6c',red='#c4604f',pink='#e6b8a4',cream='#f1e1c4',mus='#dca94c',teal='#2f8781',navy='#2d5f6a',mint='#9fcfc0',pen1='#dca94c',pen2='#dd7f6c',pen3='#2f8781',leaf='#7fae7a',leaf2='#e0a07a',white='#fbf0da',cloud='#f4efe2',h1='#4fa79c',h2='#7cc0b2',h3='#a6d6ca',trim='#f6ead0',A='#ecd3bc',E='#d4715e',pur='#8a5a70',green='#6fa07a'))
T=float(os.environ.get('TURN','0'))
def main(turn):
    group(0,0,0,turn);R=2.0
    for k in range(6):
        z=-7+k*2.35;cyl((0,0,z),(0,0,z+2.35),R-.02*k,('A','cream')[k%2],72,R-.02*k-.02,bev=.02);cyl((0,0,z+2.27),(0,0,z+2.42),R+.07,'wood',72,bev=.02)
    cyl((0,0,7.1),(0,0,7.3),R+.35,'wood',72,bev=.03)
    for i in range(18):a=i/18*2*math.pi;box((R+.2)*math.cos(a)-.17,(R+.2)*math.sin(a)-.11,7.3,.34,.22,.36,'cream',rot=(0,0,a+math.pi/2),bev=.03)
    cyl((0,0,7.3),(0,0,8.7),1.2,'cream',56,1.15,bev=.02);petals(0,0,8.6,1.65,.06,1.9,['E','coral','E'],5,18);ball((0,0,10.6),.13,'brass',3);flagp(0,0,10.6,1.1,'mus')
    for a in range(0,360,45):around(0,0,1.18,7.55,a,lambda:win2('l',0,0,0,.34,.75,1))
    N=150;T0=-1.2;turns=2.7
    for i in range(N):
        t=i/N;a=T0+t*turns*2*math.pi;z=-5.6+t*13;c,s=math.cos(a),math.sin(a);r=R+.5
        box(r*c-.55,r*s-.19,z-.07,1.1,.38,.07,'wood',rot=(j(.01),j(.01),a),bev=.012);box(r*c-.5,r*s-.16,z-.5,1.0,.33,.42,'E' if i%2 else 'coral',rot=(0,0,a),bev=.008)
        if i%4==0:stick(((R+1)*c,(R+1)*s,z-.05),((R+1)*c,(R+1)*s,z+.62),.03,'dwood')
    line([((R+1)*math.cos(T0+t/200*turns*2*math.pi),(R+1)*math.sin(T0+t/200*turns*2*math.pi),-5.6+t/200*13+.62) for t in range(201)],.035,'brass')
    # 계단에 닿는 문마다 색이 다르다
    q=0
    for i in range(8,N,17):
        t=i/N;a=T0+t*turns*2*math.pi;z=-5.6+t*13;rz=math.degrees(a)+90
        around(0,0,R-.02,z,rz,(lambda q=q:(door('l',0,0,-.02,.72,1.35,('teal','red','mus','navy')[q%4]),lampx(.55,-.02,1.35,1.7),box(-.5,-.1,1.62,1.0,.06,.26,'white',rot=(0,j(.05),0),bev=.01))));q+=1
    for i in range(14):
        a=i*2.4;z=-4.6+i*.85;around(0,0,R-.02,z,math.degrees(a),lambda i=i:win2('l',0,0,0,.34,.68,i%3))
    for a in(20,140,260):around(0,0,R+.04,-6,a,lambda:pipe_([(0,0,0),(0,0,8),(0,0,13)],.045,'rust'))
    end()
main(T)
def small(x,y,h,r,k):
    cyl((x,y,-9),(x,y,h),r,'cream',44,r*.95,bev=.02);cyl((x,y,h-.05),(x,y,h+.12),r+.16,'wood',44);cyl((x,y,h),(x,y,h+1.2),r*.62,'pink',36);petals(x,y,h+1.15,r*1.0,.05,1.1,['E','coral'],3,11)
    for a in(-30,20):around(x,y,r*.62,h+.3,a,lambda:win2('l',0,0,0,.26,.5,0));around(x,y,r*.97,h-1.6,a+8,lambda:win2('l',0,0,0,.3,.6,1))
small(-5.0,-1.2,1.0,.95,0);small(3.6,4.4,3.2,.95,1)
o=ruler((-4.2,-1.0,1.15),(-2.4,-.4,1.3),.7);bulbs((-4.6,-.8,3.0),(-1.2,-1.4,5.8),.6,8,.075);bulbs((1.4,1.2,6.2),(3.4,4.0,5.0),.5,7,.075)
group(0,0,0,45);backtown(None,('coral','red'),('cream','pink'),9,8);front(('mint','teal','leaf2'));end()
i=int(os.environ.get('IDX','0'));S3=('#2f857c','#8cc9bb','#d6e6cf')
os.environ.pop('ONLY',None);shoot('course_'+str(i)+'_',[((.35,.35,1.3+i*.6),20,18.6,36,1.7,-45,-2.2)],S3)
