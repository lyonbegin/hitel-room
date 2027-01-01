# 캐릭터 공방: 재질과 부품. 얼굴이 보는 쪽은 -y, 위는 z. 모든 크기는 캐릭터 키(사람 1.34)에서 시작한다
import sys,os;sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'../toy'))
from kit import *
import kit,numpy as np
class Nd:
    def __init__(s,n):
        s.m=bpy.data.materials.new(n);s.m.use_nodes=True;MT[n]=s.m;s.t=s.m.node_tree;s.b=next(x for x in s.t.nodes if x.type=='BSDF_PRINCIPLED');s.o=s('TexCoord').outputs
    def __call__(s,k,**v):
        x=s.t.nodes.new('ShaderNode'+k);[setattr(x,a,q) for a,q in v.items()];return x
    def ln(s,a,b):s.t.links.new(a,b)
    def set(s,**v):
        for k,q in v.items():
            i=s.b.inputs[k.replace('_',' ')]
            if hasattr(q,'links'):s.ln(q,i)
            else:i.default_value=q
    def noise(s,sc=5,det=3,sq=(1,1,1),dist=0,c='Object'):
        mp=s('Mapping');mp.inputs['Scale'].default_value=sq;s.ln(s.o[c],mp.inputs[0]);q=s('TexNoise');q.inputs['Scale'].default_value=sc;q.inputs['Detail'].default_value=det;q.inputs['Distortion'].default_value=dist;s.ln(mp.outputs[0],q.inputs['Vector']);return q.outputs[0]
    def wave(s,sc,dist=0,ax='X',sq=(1,1,1),k='BANDS',det=2,dsc=1):
        mp=s('Mapping');mp.inputs['Scale'].default_value=sq;s.ln(s.o['Object'],mp.inputs[0]);q=s('TexWave',wave_type=k);setattr(q,'bands_direction' if k=='BANDS' else 'rings_direction',ax);q.inputs['Scale'].default_value=sc;q.inputs['Distortion'].default_value=dist;q.inputs['Detail'].default_value=det;q.inputs['Detail Scale'].default_value=dsc;s.ln(mp.outputs[0],q.inputs['Vector']);return q.outputs[1]
    def rng(s,x,a,b,c,d):r=s('MapRange');[setattr(r.inputs[i+1],'default_value',v) for i,v in enumerate((a,b,c,d))];s.ln(x,r.inputs[0]);return r.outputs[0]
    def mix(s,f,a,b):
        x=s('Mix',data_type='RGBA');s.ln(f,x.inputs[0])
        for i,q in((6,a),(7,b)):
            if hasattr(q,'links'):s.ln(q,x.inputs[i])
            else:x.inputs[i].default_value=lin(q)
        return x.outputs[2]
    def math(s,op,a,b):
        x=s('Math',operation=op)
        for i,q in((0,a),(1,b)):
            if hasattr(q,'links'):s.ln(q,x.inputs[i])
            else:x.inputs[i].default_value=q
        return x.outputs[0]
    def point(s):return s('NewGeometry').outputs['Pointiness']
    def ao(s,d=.12):x=s('AmbientOcclusion',samples=6);x.inputs['Distance'].default_value=d;return x.outputs['AO']
    def bump(s,h,k=.3,d=.02,n=None):
        x=s('Bump');x.inputs['Strength'].default_value=k;x.inputs['Distance'].default_value=d;s.ln(h,x.inputs['Height']);n and s.ln(n,x.inputs['Normal']);return x.outputs[0]
def paper(n,c1,c2=None,edge=1):
    # 물감 먹인 두꺼운 종이: 섬유, 번짐, 위아래로 옅어지는 색
    q=Nd(n);z=q('SeparateXYZ');q.ln(q.o['Generated'],z.inputs[0]);big=q.noise(3.2,4);f=q.noise(60,3,(1,1,1));fb=q.noise(26,4,(1,4,.6))
    g=q.math('ADD',z.outputs[2],q.rng(big,.3,.7,-.28,.28));c=q.mix(q.rng(g,.05,.95,0,1),c2 or c1,c1);h=q('HueSaturation');q.ln(c,h.inputs['Color']);q.ln(q.math('MULTIPLY',q.rng(fb,.3,.7,.92,1.06),q.rng(f,.3,.7,.94,1.05)),h.inputs['Value']);c=h.outputs[0]
    c=q.mix(q.rng(q.point(),.56,.72,0,.30),c,'#fff3dc');c=q.mix(q.rng(q.ao(.10),.35,.95,.42,0),c,'#4a2018')
    q.set(Base_Color=c,Roughness=.80,Specular_IOR_Level=.22,Normal=q.bump(f,.10,.006,q.bump(fb,.07,.010)))
def enamel(n,c,dark='#4a1a14',chip='#5b4a40'):
    q=Nd(n);a=q.noise(7,5,dist=.4);b=q.noise(24,4);w=q.math('ADD',q.rng(a,.60,.66,0,1),q.math('MULTIPLY',q.rng(b,.62,.68,0,1),.8));e=q.math('MULTIPLY',q.rng(q.point(),.53,.60,0,1),q.rng(b,.40,.55,0,1));w=q.math('MINIMUM',q.math('ADD',w,e),1)
    r=q.mix(q.rng(a,.55,.60,0,.6),c,dark);r=q.mix(q.rng(q.noise(3,3),.3,.7,0,.35),r,dark);ch=q.mix(q.rng(q.noise(40,3),.35,.65,0,1),chip,'#9a5a34');r=q.mix(w,r,ch);r=q.mix(q.rng(q.ao(.12),.35,.95,.6,0),r,'#24100c')
    q.set(Base_Color=r,Roughness=q.rng(w,0,1,.24,.75),Coat_Weight=.5,Normal=q.bump(w,.5,-.012,q.bump(b,.12,.01)))
def metal(n,c,c2,ru=.34,pat='#2b1c10',m=.9,wear='#ffe2a0'):
    q=Nd(n);a=q.noise(5,5,dist=.6);b=q.noise(30,4);r=q.mix(q.rng(a,.35,.68,0,1),c,c2);r=q.mix(q.rng(b,.58,.72,0,.55),r,pat);r=q.mix(q.rng(q.point(),.52,.60,0,.7),r,wear);r=q.mix(q.rng(q.ao(.09),.35,.95,.85,0),r,pat)
    q.set(Base_Color=r,Metallic=m,Roughness=q.rng(a,.3,.7,ru,ru+.26),Normal=q.bump(b,.22,.012))
def card(n,c='#bd8f5e',c2='#a87848'):
    # 골판지 겉면: 섬유 티끌과 속골이 비치는 줄
    q=Nd(n);f=q.noise(70,3);a=q.noise(4,4);w=q.wave(3.2,0,'X');r=q.mix(q.rng(a,.3,.7,0,1),c,c2);r=q.mix(q.rng(f,.60,.72,0,.45),r,'#7a5230');r=q.mix(q.rng(q.point(),.52,.58,0,.55),r,'#e2bd8c');r=q.mix(q.rng(q.ao(.12),.35,.95,.55,0),r,'#4a2c14')
    q.set(Base_Color=r,Roughness=.9,Specular_IOR_Level=.12,Normal=q.bump(w,.10,.02,q.bump(f,.35,.008)))
def clay(n,c,c2,c3):
    # 두 색을 덜 섞은 찰흙, 손가락 자국
    q=Nd(n);m=q.wave(1.3,5.5,'DIAGONAL',det=3,dsc=1.3);r=q.mix(q.rng(m,.42,.60,0,1),c,c2);r=q.mix(q.rng(m,.93,.98,0,.8),r,c3);r=q.mix(q.rng(q.ao(.1),.35,.95,.4,0),r,'#22343c')
    pr=q.wave(16,2.2,'Z',k='RINGS',sq=(1,1,1.4),det=1,dsc=.7);lump=q.noise(4.5,3);dent=q.noise(16,2);q.set(Base_Color=r,Roughness=.58,Specular_IOR_Level=.35,Subsurface_Weight=.12,Subsurface_Scale=.05,Normal=q.bump(pr,.12,.012,q.bump(dent,.35,.03,q.bump(lump,.55,.08))))
def yarn(n,c,c2):
    q=Nd(n);f=q.noise(90,3,(1,1,1));a=q.noise(5,2);r=q.mix(q.rng(a,.3,.7,0,1),c,c2);r=q.mix(q.rng(q.ao(.05),.3,.95,.75,0),r,c2);r=q.mix(q.rng(q.ao(.03),.2,.8,.5,0),r,'#5a3a22')
    q.set(Base_Color=r,Roughness=.95,Specular_IOR_Level=.08,Sheen_Weight=.35,Normal=q.bump(f,.6,.012))
def carve(n,c,c2,ax='Z',sq=(1,1,1),ru=.42):
    # 깎은 나무: 덩어리를 가로지르는 나이테와 물관, 칼자국
    q=Nd(n);w=q.wave(1.9,3.2,ax,sq,det=3,dsc=.8);s={'X':(1,14,14),'Y':(14,1,14),'Z':(14,14,1)}['Y'];f=q.noise(5,3,s);r=q.mix(q.rng(w,.1,.95,0,1),c,c2);r=q.mix(q.rng(f,.56,.68,0,.6),r,'#3a1c10');r=q.mix(q.rng(q.point(),.52,.60,0,.5),r,'#d89a6a');r=q.mix(q.rng(q.ao(.12),.35,.95,.6,0),r,'#1e0c06')
    q.set(Base_Color=r,Roughness=ru,Specular_IOR_Level=.4,Coat_Weight=.15,Normal=q.bump(f,.22,.012,q.bump(q.noise(11,1),.25,.03)))
def glaze(n,c,c2,sp='#6b4a30',ru=.42):
    # 티끌 박힌 도자기 유약
    q=Nd(n);f=q.noise(42,2);a=q.noise(4,4);r=q.mix(q.rng(a,.3,.7,0,1),c,c2);r=q.mix(q.rng(f,.66,.70,0,.75),r,sp);r=q.mix(q.rng(q.point(),.52,.60,0,.6),r,'#e9d3ae' if n!='cer' else '#fffaf0');r=q.mix(q.rng(q.ao(.10),.35,.95,.55,0),r,'#4a2a14')
    q.set(Base_Color=r,Roughness=ru,Coat_Weight=.25,Subsurface_Weight=.08,Subsurface_Scale=.06,Normal=q.bump(q.noise(9,3),.25,.03))
def cloth(n,c,c2,stripe=None):
    q=Nd(n);a=q.math('MULTIPLY',q.wave(26,.3,'X'),q.wave(26,.3,'Z'));r=q.mix(q.rng(a,0,.6,0,1),c2,c);r=q.mix(q.rng(q.noise(4,4),.55,.75,0,.35),r,'#a98a62')
    q.set(Base_Color=r,Roughness=.95,Specular_IOR_Level=.1,Normal=q.bump(a,.5,.01))
def mats():
    MT.clear();[wood(k,c,.17) for k,c in PAL.items()]
    plain('ink','#17120f',.25);plain('eye','#fffaf0',.18);plain('glint','#ffffff',.2,emit=1.2);plain('lens','#1a2430',.05);MT['lens'].node_tree.nodes['Principled BSDF'].inputs['Coat Weight'].default_value=1
    plain('mouth','#5c1f1c',.6);plain('tongue','#d9705f',.5);plain('batter','#f3d58c',.35);plain('paint','#e2503f',.16);plain('blush','#eba08c',.7);plain('nose','#4a2a20',.2);plain('ivory','#efdcb8',.45);plain('eraser','#e2857f',.7)
    plain('glow','#ffb545',.5,emit=3.2);plain('glow2','#ffd98a',.5,emit=4.5)
    for k in('glow','glow2'):N=MT[k].node_tree.nodes;o=N.new('ShaderNodeOutputAOV');o.aov_name='mask';o.inputs[0].default_value=(1,1,0,1)
    enamel('enred','#c02a20');enamel('encream','#efe2c4','#c9b48c','#3d5f8a')
    metal('steel','#6f6862','#40342e',.42,'#1c1310',.8,'#cfc6ba');metal('steel2','#a8a49c','#6e665e',.34,'#2c2420',.85,'#f2efe8');metal('br','#d9a441','#a8742c',.26);metal('br2','#b8803a','#7c4a24',.36);metal('cop','#b5653a','#7a3c24',.36);metal('valve','#b8362a','#8a2a20',.45,'#3a1a12',.15,'#e08a72')
    card('card');card('card2','#a97a4a','#94673a');card('cardw','#c99c6a','#b58652');plain('tape','#d9b67c',.3);plain('flute','#e0bb8a',.9);plain('gap','#4a2e18',.95);cloth('rope','#d8bd8c','#a88a58')
    clay('clay','#5aa9b8','#4a95a8','#f0c65a');clay('clay2','#f0c65a','#e8b04a','#fff0c8');clay('clay3','#f08a72','#e87862','#ffd0b8')
    yarn('ycream','#f4e2bd','#d9bd8c');yarn('yred','#cc3a2a','#96241c');yarn('ywhite','#fbf0d8','#e2cba0');carve('log','#b98a58','#8f6236',ax='Z',sq=(.3,3,3),ru=.8)
    carve('hip','#8a4a2c','#6e3620',ax='Y');carve('hip2','#7c4026','#5e2e1a',ax='Z');metal('pin','#c99a48','#8a6428',.3)
    glaze('cer','#f2e3c6','#e6d0a8');glaze('quill','#6f452a','#54331f','#2f1c10',.5)
    cloth('linen','#efe2c8','#d6c29c');plain('stripe','#c2574a',.9)
    for k,a,b in(('p_red','#e2543c','#c93c2c'),('p_coral','#f0836a','#dd5e48'),('p_cream','#f8ead0','#efd8b4'),('p_face','#fbeacf','#f6d9b8'),('p_teal','#5fc0b4','#2f8f8c'),('p_mint','#bfe6d8','#8fd0c2'),('p_white','#fbf5e6','#eee0c6'),('p_navy','#3d57a6','#2a3a7c'),('p_blue','#7d9ade','#5674c4'),('p_sky','#ccd8f2','#a4b6e4'),('p_leaf','#a8c43c','#7d9e30'),('p_green','#6f9240','#4f7030'),('p_lime','#d8dc6a','#b4c848'),('p_or','#f08a34','#dc6a20'),('p_or2','#f7ae4c','#ee8e34'),('p_brown','#7a4630','#5a3022'),('p_gold','#f2c14a','#dba032')):paper(k,a,b)
# ---- 모양
def mesh(v,f,m,flat=False,ang=40,so=0,uv=None):
    me=bpy.data.meshes.new('m');me.from_pydata(v,[],f);me.update();o=put(me,m,0,ang=1 if flat else ang)
    if so:s=o.modifiers.new('s','SOLIDIFY');s.thickness=so;s.offset=0
    return o
def sheet(fn,nu,nv,m,so=.016,cu=False,flat=False,ang=40):
    """fn(u,v)로 휘거나 접은 종이 한 장"""
    v=[tuple(fn(i/nu,k/nv)) for k in range(nv+1) for i in range(nu if cu else nu+1)];w=nu if cu else nu+1;return mesh(v,[(k*w+i,k*w+(i+1)%w,(k+1)*w+(i+1)%w,(k+1)*w+i) for k in range(nv) for i in range(nu)],m,flat,ang,so)
def _sph(n=10,k=7):
    v=[(math.sin(a)*math.cos(b),math.sin(a)*math.sin(b),math.cos(a)) for a in(i/k*math.pi for i in range(k+1)) for b in(q/n*2*math.pi for q in range(n))];return np.array(v),np.array([(i*n+q,(i+1)*n+q,(i+1)*n+(q+1)%n,i*n+(q+1)%n) for i in range(k) for q in range(n)])
def many(Ms,m,base=None,smooth=True):
    """같은 알갱이를 여러 자리에. Ms: 4×4 행렬들"""
    bv,bf=base or _sph();A=np.array([np.array(M) for M in Ms]);v=(np.einsum('kij,nj->kni',A[:,:3,:3],bv)+A[:,None,:3,3]).reshape(-1,3);f=(bf[None]+np.arange(len(A))[:,None,None]*len(bv)).reshape(-1,bf.shape[1]);me=bpy.data.meshes.new('n');me.from_pydata(v.tolist(),[],f.tolist());me.update();return put(me,m,0,ang=180 if smooth else 25)
def frm(p,z,x=None,s=(1,1,1),tw=0):
    z=V(z).normalized();x=V(x) if x is not None else V((0,0,1)) if abs(z.z)<.9 else V((1,0,0));x=(x-z*x.dot(z)).normalized();y=z.cross(x);M=Matrix((x,y,z)).transposed().to_4x4();M.translation=V(p);return M@Matrix.Rotation(tw,4,'Z')@Matrix.Diagonal((*s,1))
def blob(L,m,vox=.022,it=6):
    """[(점,반지름),...] 줄들을 한 덩어리로 주무른다"""
    Ms=[]
    for ch in L:
        for (p,r),(q,s) in zip(ch,ch[1:] or ch):
            p,q=V(p),V(q);n=max(1,int((q-p).length/(min(r,s)*.22)))
            for i in range(n+1):t=i/n;w=r+(s-r)*t;Ms.append(Matrix.Translation(p.lerp(q,t))@Matrix.Diagonal((w,w,w,1)))
    o=many(Ms,m,_sph(18,12));a=o.modifiers.new('r','REMESH');a.mode='VOXEL';a.voxel_size=vox;a.use_smooth_shade=True;b=o.modifiers.new('s','SMOOTH');b.factor=.5;b.iterations=it;return o
def curve(P,r,m,n=8,cyc=False):
    """점들을 부드럽게 잇는 끈"""
    P=[V(p) for p in P];Q=[]
    for i in range(len(P)-1):
        a,b,c,d=P[max(0,i-1)],P[i],P[i+1],P[min(len(P)-1,i+2)]
        for k in range(n):t=k/n;Q.append(.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    return tube(Q+[P[-1]],r,m,cyc)
def knit(P,m,p=(0,0,0),ax=(0,0,1),st=.075,dots=None,sx=None):
    """[(반지름,길이)...]의 겉을 V자 코로 한 줄씩 뜬다"""
    q=[V((r,0,z)) for r,z in P];L=[0]
    for a,b in zip(q,q[1:]):L.append(L[-1]+(b-a).length)
    n=max(2,round(L[-1]/st));Ms=[];F=V(ax).to_track_quat('Z','Y').to_matrix().to_4x4();F.translation=V(p);T=F@Matrix.Diagonal((*(sx or(1,1,1)),1))
    for i in range(n):
        d=(i+.5)*L[-1]/n;k=next(k for k in range(len(q)-1) if d<=L[k+1]+1e-9);t=(d-L[k])/max(1e-6,L[k+1]-L[k]);c=q[k].lerp(q[k+1],t);tg=(q[k+1]-q[k]).normalized();r=max(c.x,.004);cn=max(4,round(2*math.pi*r/(st*1.05)))
        for a in range(cn):
            w=(a+(i%2)*.5)/cn*2*math.pi;R_=Matrix.Rotation(w,4,'Z')
            for s in(-1,1):
                w2=w+s*.23*2*math.pi/cn;R2=Matrix.Rotation(w2,4,'Z');Ms.append(T@R2@frm(c,(tg.x,s*.42,tg.z),(-tg.z,0,tg.x),(st*.26,st*.30,st*.62)))
    many(Ms,m,_sph(7,5));o=lathe([(max(.001,r-st*.12),z) for r,z in P],m,p,24,ax)
    if sx:o.scale=sx
def cap(R_,h,n=9):return [(R_*math.sin(i/n*math.pi/2) if i else .004,h*math.cos(i/n*math.pi/2)) for i in range(n+1)]
def sleeve(a,b,r1,r2):L=(V(b)-V(a)).length;return [(r1*math.sin(t*math.pi/6)+.004,-r1*.6*math.cos(t*math.pi/6)) for t in range(4)]+[(r2*math.cos(t*math.pi/6)+.004,L+r2*.6*math.sin(t*math.pi/6)) for t in range(4)]
def fold(P,F,m,so=.012,s=1):return mesh([(x*s,y*s,z*s) for x,y,z in P],F,m,True,so=so)
# ---- 걸음. ph는 라디안. 발이 앞으로 나갈 때 무릎을 굽힌다
AM=[1]
def leg(x,y,z,l1,l2,ph,A=30,B=52):
    a=R(A)*math.sin(ph)*AM[0];b=R(B)*max(0,math.cos(ph))*AM[0]+R(6);h=V((x,y,z));k=h+V((0,-math.sin(a),-math.cos(a)))*l1;f=k+V((0,-math.sin(a-b),-math.cos(a-b)))*l2;return h,k,f,a-b
def arm(s,x,y,z,l1,l2,ph,A=26,out=12,b=32):
    a=R(A)*math.sin(ph)*AM[0];o=R(out)*s;h=V((x*s,y,z));k=h+V((math.sin(o)*l1,-math.sin(a)*l1,-math.cos(a)*l1));f=k+V((math.sin(o)*l2*.4,-math.sin(a+R(b))*l2,-math.cos(a+R(b))*l2));return h,k,f
def eye(p,r,look=(0,-1,.25),wh='eye',pu=.5,q=None):
    p=V(p);d=V(look).normalized();ball(*p,r,wh);c=p+d*r*.72;many([frm(c,d,None,(r*pu,r*pu,r*.40))],'ink',_sph(16,10));ball(*(p+d*r*1.02+V((-.18*r,0,.24*r))),r*.13,'glint')
def bead(p,r,d=(0,-1,.15)):p=V(p);ball(*p,r,'ink');ball(*(p+V(d).normalized()*r*.78+V((-.32*r,0,.36*r))),r*.24,'glint')
def ring(p,ax,R_,r,m,n=28):
    F=frm(p,ax);return tube([F@V((R_*math.cos(i/n*2*math.pi),R_*math.sin(i/n*2*math.pi),0)) for i in range(n)],r,m,True)
def onlathe(P,z,a):
    """돌려 깎은 몸의 높이 z, 각 a(도, 0=앞, +는 +x 쪽)에서의 자리와 바깥 방향"""
    for (r0,z0),(r1,z1) in zip(P,P[1:]):
        if z0<=z<=z1 and z1>z0:r=r0+(r1-r0)*(z-z0)/(z1-z0);n=V((z1-z0,r0-r1)).normalized() if False else((z1-z0)/math.hypot(z1-z0,r1-r0),(r0-r1)/math.hypot(z1-z0,r1-r0));w=R(a);return V((r*math.sin(w),-r*math.cos(w),z)),V((n[0]*math.sin(w),-n[0]*math.cos(w),n[1]))
    raise ValueError(z)
def patch(P,z0,z1,a0,a1,m,off=.012,so=.014,nu=16,nv=8,wob=0):
    """몸을 감싸는 천이나 종이 한 폭"""
    def f(u,v):p,n=onlathe(P,z0+(z1-z0)*v,a0+(a1-a0)*u);return p+n*(off+wob*math.sin(u*17+v*3))
    return sheet(f,nu,nv,m,so)
