# 손으로 오려 붙인 종이 마을: 같은 모형, 색 조합만 다르게
import sys,os,math,random
sys.path.insert(0,'/tmp/w/bl')
from kit4 import *
import kit3,numpy as np
PAL={ # sky위 sky아래 해 산3 땅4(밝→어두움) 벽2 지붕2 잎3 줄기 포인트2 돌3 앞가림 햇빛 그늘빛
'1':dict(n='하늘 + 회분홍',s1='#3f8fb5',s2='#bfe3e6',sun='#f7dfe0',m=['#a9c4cf','#7fa0b8','#5a7598'],g=['#b9d8c4','#8fbdac','#649a92','#3f6f72'],w=['#e3bfc0','#c98f98'],r=['#b5316f','#8c2458'],t=['#2f7a78','#4f9a8c','#8cc0a8'],tr='#6b4a5e',a=['#e8b04a','#f0e2d6'],k=['#c9bcc4','#a596a6','#7f7088'],f='#1d3a4a',l='#ffdcc6',d='#8fb4d8'),
'2':dict(n='연두 + 올리브',s1='#8fbf9a',s2='#e4efc8',sun='#fbf2c0',m=['#b4cfa6','#8cb08c','#5f8a72'],g=['#c9cf7a','#a6b04a','#7a8a34','#4f6430'],w=['#e6dcb0','#b9a878'],r=['#8c8f1e','#66691a'],t=['#3f6a3a','#6d9440','#a4b84a'],tr='#5a4636',a=['#5fc0ae','#d9843a'],k=['#bfb79a','#978d74','#6d6554'],f='#1f3320',l='#fff0b8',d='#9cc4b0'),
'3':dict(n='청록 + 산호',s1='#0f6f74',s2='#7cc4b4',sun='#ffe3c4',m=['#5aa89f','#328a86','#1c686a'],g=['#e6cfae','#c9a888','#9c7a6c','#5f5258'],w=['#f0dfc6','#dba99a'],r=['#d9604f','#a8413a'],t=['#14585a','#2b8078','#64ab95'],tr='#6a3f3c',a=['#f0b04a','#f3efe0'],k=['#d3c8b8','#a99a92','#7c6c70'],f='#07302f',l='#ffd8b0',d='#5fb0b0'),
'4':dict(n='노랑 + 산호',s1='#d98a10',s2='#f9cf52',sun='#fff0b0',m=['#ee9a4c','#dc6c3c','#a83c34'],g=['#f2a23a','#e0742c','#b8452c','#7a2a30'],w=['#f6cfa0','#e8906a'],r=['#b82c34','#861e34'],t=['#9c2434','#d2492e','#f0862e'],tr='#5a2430',a=['#2f8a8a','#fbeed0'],k=['#e0ac84','#b87a62','#844a4c'],f='#4a1424',l='#ffe08a',d='#d88a78'),
'5':dict(n='크림 노랑 + 남색',s1='#c9b45a',s2='#f3eab0',sun='#fffbe0',m=['#a4b0a4','#6f8894','#3f5a78'],g=['#d9c987','#a89c6c','#6c7464','#3a4a5c'],w=['#7d97a4','#4c6884'],r=['#a13a72','#74265a'],t=['#22405e','#3f647c','#7f9a94'],tr='#3a2c48',a=['#e8a23a','#f6eed0'],k=['#b9bba4','#8a9190','#5c6878'],f='#16233c',l='#fff2b0',d='#8a9cc0'),
'6':dict(n='연보라 + 살구',s1='#5c567e',s2='#e0aea0',sun='#ffd9a8',m=['#a992a8','#7f7096','#574e78'],g=['#d9a487','#b07a74','#7c5668','#4c3c58'],w=['#f0bf9a','#cf8c7c'],r=['#b03a5a','#7e2648'],t=['#46587a','#6c7a94','#a59cae'],tr='#4a3044',a=['#f0c05a','#f6e6d6'],k=['#cbb0a8','#9c8490','#6c5c74'],f='#231c38',l='#ffc890',d='#8a86c0'),
'7':dict(n='꿀색 + 보라',s1='#7aa8dc',s2='#e6cdf0',sun='#fff3cc',m=['#c4b4e0','#9a8acb','#6c5ea6'],g=['#f0cf8a','#dba45e','#b06e58','#6c4468'],w=['#f7dca4','#e89a8c'],r=['#6a3fa0','#4a2a7c'],t=['#54408c','#8264b4','#c08cc4'],tr='#5a3458',a=['#e2558c','#fbf0dc'],k=['#e0c4b4','#b494a0','#7e6484'],f='#2a1c4c',l='#ffe2b0',d='#a69ce0'),
'8':dict(n='레몬에서 물색 + 빨강',s1='#c8d43c',s2='#a4eccb',sun='#fffbd0',m=['#7fd6c8','#3fb8bc','#1f8a9c'],g=['#f3d66a','#e0a84a','#a87850','#4f5c64'],w=['#f8e4a0','#e6a894'],r=['#d43c34','#a02a34'],t=['#12747c','#2ea49c','#8ccf8c'],tr='#7a3a3c',a=['#e87aa0','#fdf6dc'],k=['#dccfae','#ac9c94','#74707c'],f='#0c3f4c',l='#fff0a8',d='#7ccfd8')}
K=sys.argv[1];Q=PAL[K];random.seed(11)
def mix_(a,b,t):h=lambda c,i:int(c[i:i+2],16);return '#'+''.join('%02x'%round(h(a,i)*(1-t)+h(b,i)*t) for i in(1,3,5))
def card(n,c,core='#efe0c8',grain=.10,emit=0,edge=.75,corr=0):
    # 색지: 면은 깨끗하고 잔결만, 자른 단면에 속지가 보인다
    m=bpy.data.materials.new(n);m.use_nodes=True;MT[n]=m;t=m.node_tree;N=t.nodes;L=t.links;b=next(x for x in N if x.type=='BSDF_PRINCIPLED')
    if emit:b.inputs['Emission Color'].default_value=lin(c);b.inputs['Emission Strength'].default_value=emit;b.inputs['Base Color'].default_value=lin(c);return m
    def nd(k,**v):
        x=N.new('ShaderNode'+k)
        for a,q in v.items():setattr(x,a,q)
        return x
    def rng(x,a,b_,c_,d):r=nd('MapRange');[setattr(r.inputs[i+1],'default_value',v) for i,v in enumerate((a,b_,c_,d))];L.new(x,r.inputs[0]);return r.outputs[0]
    def mul(a,c_):x=nd('Math',operation='MULTIPLY');L.new(a,x.inputs[0]);L.new(c_,x.inputs[1]);return x.outputs[0]
    tc=nd('TexCoord');oi=nd('ObjectInfo');g1=nd('TexNoise');g1.inputs['Scale'].default_value=46;g1.inputs['Detail'].default_value=4;L.new(tc.outputs['Object'],g1.inputs['Vector']);g2=nd('TexNoise');g2.inputs['Scale'].default_value=3.2;g2.inputs['Detail'].default_value=6;L.new(tc.outputs['Object'],g2.inputs['Vector'])
    h=nd('HueSaturation');h.inputs['Color'].default_value=lin(c);L.new(mul(mul(rng(g1.outputs[0],.3,.7,1-grain,1+grain),rng(g2.outputs[0],.3,.7,.93,1.06)),rng(oi.outputs['Random'],0,1,.86,1.12)),h.inputs['Value']);L.new(rng(oi.outputs['Random'],0,1,.492,.508),h.inputs['Hue'])
    ge=nd('NewGeometry');bv=nd('Bevel',samples=4);bv.inputs[0].default_value=.028;dt=nd('VectorMath',operation='DOT_PRODUCT');L.new(bv.outputs[0],dt.inputs[0]);L.new(ge.outputs['True Normal'],dt.inputs[1]);wd=nd('TexNoise');wd.inputs['Scale'].default_value=9;L.new(tc.outputs['Object'],wd.inputs['Vector']);ed=mul(rng(dt.outputs['Value'],.99,.86,0,edge),rng(wd.outputs[0],.32,.6,.25,1))
    x=nd('Mix',data_type='RGBA');L.new(ed,x.inputs[0]);L.new(h.outputs[0],x.inputs[6]);cc=[v*.35+w*.65 for v,w in zip(lin(c),lin(core))];x.inputs[7].default_value=(*cc[:3],1);L.new(x.outputs[2],b.inputs['Base Color'])
    bp=nd('Bump');bp.inputs['Strength'].default_value=.35;bp.inputs['Distance'].default_value=.012;L.new(g1.outputs[0],bp.inputs['Height']);nn=bp
    if corr:
        w=nd('TexWave',bands_direction='XYZ'[corr-1]);w.inputs['Scale'].default_value=3.4;L.new(tc.outputs['Object'],w.inputs['Vector']);q=nd('Bump');q.inputs['Strength'].default_value=1;q.inputs['Distance'].default_value=.05;L.new(w.outputs[1],q.inputs['Height']);L.new(bp.outputs[0],q.inputs['Normal']);nn=q
    L.new(nn.outputs[0],b.inputs['Normal']);b.inputs['Roughness'].default_value=.92;b.inputs['Specular IOR Level'].default_value=.15;return m
for k,v in dict(s1=Q['s1'],s2=Q['s2'],tr=Q['tr'],trl=mix_(Q['tr'],'#ffffff',.18),f=Q['f'],f2=mix_(Q['f'],Q['t'][0],.4),f3=mix_(Q['f'],Q['t'][0],.75),wh='#f3ead8',nb='#efe9d8',lid=mix_(Q['w'][1],'#c79f70',.35),sunp=Q['sun'],cl=mix_('#fff8ee',Q['s2'],.22),cl2=mix_('#fff8ee',Q['s1'],.45)).items():card(k,v)
for g,l in dict(m=Q['m'],g=Q['g'],w=Q['w'],r=Q['r'],t=Q['t'],a=Q['a'],k=Q['k']).items():
    for i,c in enumerate(l):card(f'{g}{i}',c)
card('w2',mix_(Q['w'][0],Q['w'][1],.5));card('kr',mix_('#b98a5a',Q['w'][1],.3),corr=1);card('krz',mix_('#b98a5a',Q['g'][2],.35),corr=3)
card('lit','#ff9d2e',emit=1.7);card('sung',Q['sun'],emit=1.25)
def simple(n,c,rough=.4,metal=0,tr=0,al=1):
    m=bpy.data.materials.new(n);m.use_nodes=True;MT[n]=m;b=next(x for x in m.node_tree.nodes if x.type=='BSDF_PRINCIPLED');b.inputs['Base Color'].default_value=lin(c);b.inputs['Roughness'].default_value=rough;b.inputs['Metallic'].default_value=metal;b.inputs['Alpha'].default_value=al
simple('steel','#cfd3d8',.22,1);simple('brass','#d6a544',.3,.95);simple('btn0',Q['r'][0],.35);simple('btn1',Q['a'][0],.35);simple('btn2',Q['a'][1],.35);simple('tape','#f2e3b4',.55,0,0,.86);simple('tapec',Q['a'][0],.6,0,0,.92);simple('pin',Q['r'][0],.2);simple('pencil','#4a4650',.9);simple('hole','#1c1620',.9);simple('str',mix_('#efe2c6',Q['a'][1],.3),.95);simple('water',mix_(Q['s1'],'#ffffff',.12),.25);card('wood2','#d9b27a')
# ---- 오리기
def snip(P,step=.32,jt=.018):
    # 가위질: 곧은 선도 조금씩 꺾인다
    R=[]
    for i,(a,b) in enumerate(zip(P,P[1:]+P[:1])):
        L=math.hypot(b[0]-a[0],b[1]-a[1]);n=max(1,int(L/step))
        for k in range(n):t=k/n;s=min(jt,L*.12);R.append((a[0]+(b[0]-a[0])*t+j(s),a[1]+(b[1]-a[1])*t+j(s)))
    return R
def cut(P,m,o=(0,0,0),face='l',t=.045,step=.32,jt=.018,holes=(),bev=.006,tilt=0,q=None):
    x=poly(snip(P,step,jt),t,m,o,face,[snip(h,step,jt*.6) for h in holes],bev=bev)
    if tilt:x.rotation_euler.rotate_axis('Z',tilt)
    return x
R4=lambda w,h:[(-w/2,0),(w/2,0),(w/2,h),(-w/2,h)]
def torn(w,h,n=9,a=.03):return [(-w/2,0),(w/2,0)]+[(w/2+(a if i%2 else -a)*random.uniform(.4,1),h*i/n) for i in range(1,n)]+[(w/2,h),(-w/2,h)]+[(-w/2+(a if i%2 else -a)*random.uniform(.4,1),h*(1-i/n)) for i in range(1,n)]
def tape(x,y,z,w,h,face='l',rot=0,m='tape'):
    o=poly(torn(w,h,7,.02),.008,m,(x,y,z),face,bev=0);o.rotation_euler.rotate_axis('Z',rot);return o
def button(p,r,m='btn0',face='l',rz=0):
    # 구멍 네 개 단추
    ax=dict(l=(0,-1,0),r=(1,0,0),t=(0,0,1))[face];a=Ve(ax);c=Ve(p);u=Ve((0,0,1)) if face!='t' else Ve((0,1,0));v=a.cross(u);cyl(c,c+a*r*.22,r,m,36,bev=r*.06);
    o=bpy.data.meshes.new('t');T=[];F=[];n=32;kk=8
    for i in range(n):
        for k in range(kk):A=i/n*6.2832;B=k/kk*6.2832;q=r*.83+r*.15*math.cos(B);T.append(c+a*(r*.22+r*.13*math.sin(B))+u*q*math.cos(A)+v*q*math.sin(A))
    for i in range(n):
        for k in range(kk):F.append((i*kk+k,((i+1)%n)*kk+k,((i+1)%n)*kk+(k+1)%kk,i*kk+(k+1)%kk))
    o.from_pydata(T,[],F);o.uv_layers.new(name='UVMap');w=bpy.data.objects.new('t',o);finish(w,m,0,True)
    for i in range(4):A=math.pi/4+i*math.pi/2+rz;h=c+a*r*.225+(u*math.cos(A)+v*math.sin(A))*r*.3;cyl(h,h+a*.004,r*.11,'hole',12)
    for s in(0,1):A=math.pi/4+s*math.pi/2+rz;d=(u*math.cos(A)+v*math.sin(A))*r*.3;line([c+a*r*.25-d,c+a*r*.30,c+a*r*.25+d],r*.05,'str')
def clip(p,s=.5,face='l',rot=0,m='steel'):
    # 종이 클립
    P=[];
    def arc_(cx,cz,r,a0,a1,n=10):return [(cx+r*math.cos(math.radians(a0+(a1-a0)*i/n)),cz+r*math.sin(math.radians(a0+(a1-a0)*i/n))) for i in range(n+1)]
    P=[(.15,.30)]+[(.15,.75)]+arc_(0,.85,.15,0,180)+[(-.15,.2)]+arc_(.03,.17,.18,180,360)+[(.21,.95)]+arc_(.0,.98,.21,0,180)+[(-.21,.35)]
    c,q=math.cos(rot),math.sin(rot);V=[]
    for x,z in P:x,z=(x*c-(z-.5)*q)*s*2,(x*q+(z-.5)*c)*s*2;V.append((p[0]+x,p[1],p[2]+z) if face=='l' else(p[0],p[1]+x,p[2]+z))
    line(V,.017*s*2,m)
def pin(p,face='l',m='pin',s=1):
    a=dict(l=Ve((0,-1,0)),t=Ve((0,0,1)))[face];p=Ve(p);cyl(p,p+a*.05*s,.085*s,m,20,.07*s,bev=.01);cyl(p+a*.05*s,p+a*.13*s,.045*s,m,16);cyl(p+a*.13*s,p+a*.17*s,.075*s,m,20,.08*s,bev=.01)
def peg(x,y,z,s=.5,rot=0):
    # 나무집게
    group(x,y,z,0,0,math.degrees(rot),s);cut([(-.12,0),(-.02,0),(-.03,1),(-.15,1)],'wood2',(0,0,0),t=.14,jt=.004);cut([(.02,0),(.12,0),(.15,1),(.03,1)],'wood2',(0,0,0),t=.14,jt=.004);cyl((-.13,-.07,.55),(.13,-.07,.55),.03,'steel',10);end()
# ---- 부품
def hillstack(cx,cy,z0,z1,rx,ry,ms,seed,h=.40,grow=.07,face_=True):
    # 등고선 모형처럼 두꺼운 판지를 겹겹이
    R=random.Random(seed);n=int((z1-z0)/h);A=[R.uniform(.88,1.12) for _ in range(9)]
    for i in range(n):
        z=z0+i*h;k=1+grow*(n-1-i)*.45*(.6+.4*R.random());P=[]
        for q in range(26):
            a=q/26*6.2832;w=a/6.2832*9;u=A[int(w)%9]*(1-w%1)+A[(int(w)+1)%9]*(w%1);u*=1+R.uniform(-.03,.03);P.append((cx+rx*k*u*math.cos(a),cy+ry*k*u*math.sin(a)))
        top=i==n-1;poly(P,h*.93,ms[min(len(ms)-1,int((n-1-i)/max(1,n)*len(ms)*1.0))] if not top else ms[0],(0,0,z),'t',bev=.012)
def grass(x,y,z,s,m,n=6,sp=1.0):
    for i in range(n):
        a=(i-(n-1)/2)*.30*sp+j(.06);L=s*random.uniform(.7,1.05);w=.16*s;P=[(-w*.5,0),(w*.5,0),(w*.62,L*.45),(0,L),(-w*.62,L*.45)];c,q=math.cos(-a),math.sin(-a);cut([(u*c-v*q,u*q+v*c) for u,v in P],m if isinstance(m,str) else m[i%len(m)],(x+a*.18*s,y-.02*i+j(.02),z),t=.03,step=.5,jt=.01)
def leafblob(r,n=13,sharp=True):
    # 뾰족한 잎 덩어리
    P=[]
    for i in range(n):
        a=i/n*6.2832;q=r*random.uniform(.88,1.12);P.append((q*math.cos(a),q*math.sin(a)));b=a+3.1416/n;P.append((q*.80*math.cos(b),q*.80*math.sin(b)))
    return P
def treeA(x,y,z,h,ms=('t0','t1','t2'),s=1,seed=1):
    # 잎을 겹쳐 붙인 나무
    w=.17*h/3;cut([(-w*1.6,0),(w*1.6,0),(w*.8,h*.3),(w*.65,h*.75),(-w*.65,h*.75),(-w*.8,h*.3)],'tr',(x,y,z),t=.10,jt=.03);cut([(-w*.7,.02),(w*.2,0),(w*.0,h*.72),(-w*.4,h*.72)],'trl',(x,y-.10,z),t=.04,jt=.03)
    for d in(-1,1):cut([(0,h*.42),(d*w*1.0,h*.42),(d*h*.24,h*.72),(d*h*.19,h*.74)][::d],'tr',(x,y-.03,z),t=.07,jt=.02)
    L=[(0,.86,.36,0),(-.27,.76,.25,1),(.28,.78,.26,1),(-.08,1.03,.25,1),(.14,.90,.22,2),(-.20,.90,.17,2),(.02,.72,.18,2)]
    for i,(a,b,r,c) in enumerate(L):cut(leafblob(r*h*s*.62,15),ms[c],(x+a*h*s,y-.12-i*.075,z+b*h),t=.035,step=.6,jt=.012)
def treeB(x,y,z,h,ms,s=1):
    # 둥글게 오려 겹친 나무
    w=.055*h;cut([(-w*1.4,0),(w*1.4,0),(w*.7,h*.62),(-w*.7,h*.62)],'tr',(x,y,z),t=.10,jt=.02);cut([(0,h*.3),(w,h*.3),(h*.16,h*.55),(h*.12,h*.57)],'tr',(x,y-.02,z),t=.06)
    for i,(r,a,b,c) in enumerate(((.40,0,0,0),(.31,-.04,.02,1),(.22,.03,-.02,2),(.12,-.03,.02,1))):
        P=[(r*h*s*(1+.10*math.sin(q*5/24*6.2832+i))*math.cos(q/24*6.2832),r*h*s*1.12*(1+.10*math.sin(q*5/24*6.2832+i))*math.sin(q/24*6.2832)) for q in range(24)];cut(P,ms[c],(x+a*h,y-.10-i*.11,z+h*(.86+b)),t=.035,step=.6,jt=.006)
def shard(x,y,z,s,ms=('k0','k1','k2'),moss=True):
    # 조각을 붙여 만든 바위
    P=[(-1,0),(-.95,.35),(-.6,.72),(-.1,.95),(.45,.85),(.85,.45),(1,0)];cut([(a*s,b*s) for a,b in P],ms[1],(x,y,z),t=.35*s,jt=.03)
    F=[[(-.95,.02),(-.5,.02),(-.42,.5),(-.8,.45)],[(-.46,.02),(.1,.02),(.0,.55),(-.38,.52)],[(.14,.02),(.6,.02),(.55,.5),(.05,.52)],[(.63,.02),(.95,.02),(.8,.42),(.58,.46)],[(-.75,.5),(-.36,.56),(-.12,.9),(-.55,.68)],[(-.32,.57),(.2,.56),(.38,.82),(-.08,.92)],[(.26,.55),(.76,.48),(.45,.80)]]
    for i,f in enumerate(F):cut([(a*s,b*s) for a,b in f],ms[(i*2)%3],(x+j(.01),y-.35*s*.5-.03-(i%3)*.02,z),t=.03,step=.4,jt=.02)
    if moss:cut([(-.62*s,.62*s),(-.2*s,.60*s),(0,.70*s),(.3*s,.62*s),(.4*s,.84*s),(-.1*s,.99*s),(-.5*s,.80*s)],'t1',(x,y-.35*s*.5-.10,z),t=.03,jt=.05,step=.12)
def bricks(w,h,n,face,o,ms,sz=(.36,.17),holes=lambda u,v:False,dens=1,y=0):
    rows=int(h/sz[1])
    for r in range(rows):
        x=-w/2+(sz[0]*.5 if r%2 else 0)
        while x<w/2-.05:
            b=min(sz[0]*random.uniform(.8,1.15),w/2-x)
            u,v=x+b/2,(r+.5)*h/rows
            if b>.08 and not holes(u,v) and random.random()<dens:
                q=(o[0]+u,o[1]-.02-random.random()*.02,o[2]+r*h/rows) if face=='l' else(o[0]+.02+random.random()*.02,o[1]+u,o[2]+r*h/rows);cut(R4(b-.03,h/rows-.025),random.choice(ms),q,face,t=.03,step=.5,jt=.010,bev=.004)
            x+=b
def windowc(u,z,w,h,o,face='l',fr='a1',arch_=True,cross=True):
    A=arch(w,h,8) if arch_ else R4(w,h);f=lambda d,dz=0:(o[0]+u,o[1]-d,o[2]+z+dz) if face=='l' else(o[0]+d,o[1]+u,o[2]+z+dz)
    poly(A,.01,'lit',f(.012),face,bev=0);B=arch(w+.18,h+.10,8) if arch_ else [(a*1.0,b) for a,b in R4(w+.18,h+.10)];cut(B,fr,f(.03,-.03),face,t=.05,step=.4,jt=.012,holes=[[(a,b+.03) for a,b in A]])
    if cross:cut(R4(.035,h),fr,f(.045),face,t=.02,jt=.005);cut(R4(w,.035),fr,f(.047,h*.48),face,t=.02,jt=.005)
    cut(R4(w+.3,.08),'kr',f(.05,-.09),face,t=.12,jt=.01);point(f(.45,h*.5),3.2,'#ffac4c',.08)
def roofstrips(w,d,h,ov,ms,rows=6,z=0):
    # 가위집을 낸 색지 띠를 아래부터 겹쳐 붙인 지붕
    W=w/2+ov;L=math.hypot(W,h);an=math.atan2(h,W);D=d+2*ov
    for s in(-1,1):
        box(s*W/2-L/2,-D/2,z+h/2-.02,L,D,.035,'kr',rot=(0,s*an,0),bev=.006)
        for r in range(rows):
            t=(r+.45)/rows;x=s*W*(1-t);zz=z+h*t;n=max(4,int(D/.30));P=[]
            for i in range(n):
                y0=-D/2+i*D/n;P+=[(y0+.02,-.02+j(.02)),(y0+D/n*.5,-.05+j(.02)),(y0+D/n-.02,-.02+j(.02)),(y0+D/n,.10)]
            P=[(-D/2,L/rows*1.5)]+P+[(D/2,L/rows*1.5)]
            me=[(a,b-.10) for a,b in P];o=poly([(b*-s if 0 else b,a) for a,b in me][::-1],.022,ms[(r)%len(ms)],(0,0,0),'t',bev=.003);o.location=(x+s*.02,0,zz+.05);o.rotation_euler=(0,(math.pi+an-.08) if s>0 else -(an-.08),0)
    cut(R4(D+.06,.16),ms[-1],(0,0,z+h+.0),'r',t=.10,jt=.012)
def house(x,y,z,w,d,h,rz=-24,wl=('w0','w1'),rf=('r0','r1'),k=0,s=1,fl=2,rh=None):
    group(x,y,z,rz,0,0,s);rh=rh or w*.62
    box(-w/2,-d/2,0,w,d,h,[wl[0],wl[1],'kr'],mi=[0,1,1,1,2,1],bev=.008)
    # 앞판, 옆판을 따로 오려 붙인다. 이음매에 테이프
    G=[(-w/2-.03,0),(w/2+.03,0),(w/2+.03,h),(0,h+rh-.05),(-w/2-.03,h)];cut(G,wl[0],(0,-d/2,0),t=.05,step=.5,jt=.014);cut(R4(d,h),wl[1],(w/2,0,0),'r',t=.05,step=.5,jt=.014)
    H=h/fl;occ=[]
    for f in range(fl):
        for q in((-w*.24,w*.24) if w>1.5 else (0,)):
            if f==0 and q<=0:continue
            windowc(q,f*H+H*.30,.36,.62,(0,-d/2-.05,0));occ.append((q,f*H+H*.30,.36,.62))
    for f in range(fl):
        for q in((-d*.24,d*.24) if d>1.5 else(0,)):windowc(q,f*H+H*.30,.34,.58,(w/2+.05,0,0),'r');
    u=-w*.24 if w>1.5 else 0
    if w>1.5 or 1:
        cut(arch(.62,1.02,8),'a1',(u,-d/2-.05,0),t=.05,jt=.012,holes=[arch(.46,.92,8)]);cut(arch(.48,.94,8),'r1',(u,-d/2-.03,0),t=.03,jt=.008);button((u+.13,-d/2-.07,.44),.055,'btn1')
    bad=lambda a,b:(abs(a-u)<.40 and b<1.12) or any(abs(a-p)<v*.5+.16 and c-.14<b<c+e+.16 for p,c,v,e in occ)
    bricks(w*.98,h*.99,0,'l',(0,-d/2-.05,0),(wl[1],'w2',wl[0]),holes=bad,dens=.42)
    tape(-w/2+.02,-d/2-.075,h*.62,.16,.44,rot=.18);tape(w/2-.02,-d/2-.08,h*.18,.16,.40,rot=-.12,m='tapec')
    clip((w*.02,-d/2-.09,h+rh*.28),.20,rot=.35) if k!=1 else button((0,-d/2-.06,h+rh*.36),.17,'btn1')
    roofstrips(w,d,rh,.20,rf,6,h)
    if k==0:
        box(w*.2,d*.05,h+rh*.35,.34,.34,rh*.72,'w1',bev=.008);cut(R4(.46,.10),'r1',(w*.2+.17,d*.05+.17-.2,h+rh*1.07),t=.46,jt=.01)
    # 차양
    for i in range(6):cut([(-.075,0),(.075,0),(.085,-.24),(0,-.31),(-.085,-.24)],('a1','r0')[i%2],(u-.38+i*.152,-d/2-.10,1.34),t=.025,jt=.004).rotation_euler.rotate_axis('X',-.6)
    end()
def well(x,y,z,s=1,rz=-20):
    group(x,y,z,rz,0,0,s);n=14
    for r in range(4):
        for i in range(n):
            a=(i+.5*(r%2))/n*6.2832;group(.62*math.cos(a),.62*math.sin(a),r*.19,math.degrees(a)+90,j(3),j(4));box(-.15,-.07,0,.29,.13,.17,'k%d'%random.randrange(3),bev=.012);end()
    cyl((0,0,.1),(0,0,.52),.55,'water',30);
    for e in(-1,1):cut([(-.06,0),(.06,0),(.05,1.75),(-.05,1.75)],'tr',(e*.66,-.02,.1),t=.12,jt=.015);button((e*.66,-.10,1.5),.09,'btn1')
    cyl((-.8,-.02,1.42),(.8,-.02,1.42),.05,'wood2',12);line([(.05,-.02,1.42),(.05,-.02,.86)],.018,'str');cyl((.05,-.02,.60),(.05,-.02,.86),.13,'kr',18,.17);line([(-.10,-.02,.86),(.05,-.02,1.02),(.20,-.02,.86)],.014,'steel')
    roofstrips(1.45,1.0,.62,.12,('r0','r1'),4,1.8);clip((.92,-.1,1.2),.16,rot=.5);end()
def stairs(x,y,z,w,n,rise,run,rz=0,m=('a1','w1'),sd='w2'):
    # 띠 종이를 앞뒤로 접은 계단. 옆판은 연필 선이 남아 있다
    group(x,y,z,rz)
    for i in range(n):
        yy=i*run;zz=i*rise;cut(R4(w,rise+.01),m[1],(0,yy,zz),t=.03,step=.7,jt=.008);poly(snip([(-w/2-.02,yy-.05),(w/2+.02,yy-.05),(w/2+.02,yy+run),(-w/2-.02,yy+run)],.7,.008),.035,m[0],(0,0,zz+rise-.01),'t',bev=.004)
    for e in(-1,1):
        P=[(0,0)]
        for i in range(n):P+=[(i*run,(i+1)*rise),((i+1)*run,(i+1)*rise)]
        P+=[(n*run,-.0)];o=poly(P,.05,sd,(e*w/2-.025,0,0),'r',bev=.005)
        for i in range(0,n,2):cyl((e*(w/2-.04),i*run+run/2,(i+1)*rise),(e*(w/2-.04),i*run+run/2,(i+1)*rise+.62),.028,'wood2',8)
        line([(e*(w/2-.04),i*run+run/2,(i+1)*rise+.58-.05*math.sin((i%2)*3.14)) for i in range(0,n-(n+1)%2,1)],.018,'str')
    end()
def bridge(x0,x1,y,z,w,h=2.6):
    # 돌 조각을 하나씩 붙인 아치
    L=x1-x0;c=(x0+x1)/2;r=L*.36;P=[(-L/2,-h),(-r,-h)]+[(-r*math.cos(a),-h+(h-.38)*math.sin(a)) for a in[i/14*math.pi for i in range(1,14)]]+[(r,-h),(L/2,-h),(L/2,0),(-L/2,0)]
    poly(P,w,'k2',(c,y+w/2,z),'l',bev=.01);yy=y-w/2
    for i in range(15):
        a=(i+.5)/15*math.pi;q=1.0;px,pz=-r*1.10*math.cos(a),-h+(h-.38)*1.07*math.sin(a);o=cut([(-.13,-.14),(.13,-.14),(.16,.15),(-.16,.15)],'k0' if i%2 else 'k1',(c+px,yy-.03,z+pz),t=.07,jt=.02);o.rotation_euler.rotate_axis('Z',math.atan2(math.sin(a)*1.0,-math.cos(a))-math.pi/2)
    for rr in range(int(h/.24)):
        zz=-h+rr*.24;u=-L/2
        while u<L/2-.1:
            b=random.uniform(.26,.46);m=u+b/2;ins=(m/(r*1.28))**2+((zz+.12+h)/((h-.38)*1.18))**2<1
            if not ins and m<L/2:cut(R4(b-.03,.215),'k%d'%random.randrange(3),(c+m,yy-.01-random.random()*.02,z+zz),t=.035,step=.4,jt=.014)
            u+=b
    poly(snip([(x0-.15,yy-.12),(x1+.15,yy-.12),(x1+.15,y+w/2+.12),(x0-.15,y+w/2+.12)],.4,.02),.09,'g0',(0,0,z),'t',bev=.01)
    for i in range(int(L/.42)+1):
        u=x0+.05+i*.42;cyl((u,yy-.02,z+.05),(u,yy-.02,z+.62),.03,'wood2',8)
    line([(x0+.05+i*.42/6,yy-.02,z+.58-.07*math.sin((i%6)/6*3.14)) for i in range(int(L/.42)*6+1)],.02,'str')
    for i in range(3):clip((x0+L*(.22+.28*i),yy-.09,z-.05),.15,rot=j(.3))
    cut([(-.5,0),(-.3,-.22),(-.1,-.10),(.1,-.42),(.3,-.14),(.55,0),(.2,.10),(-.2,.10)],'t1',(c-L*.33,yy-.09,z-.05),jt=.03,step=.12);cut([(-.4,0),(-.2,-.5),(0,-.2),(.2,-.30),(.4,0),(0,.1)],'t0',(c+L*.36,yy-.09,z-.05),jt=.03,step=.12)
def rail(P,w=.62):
    # 이쑤시개 침목과 철사 레일
    P=[Ve(p) for p in P];Q=[]
    for i in range(len(P)-1):
        for k in range(8):
            t=k/8;a,b,c,d=P[max(0,i-1)],P[i],P[i+1],P[min(len(P)-1,i+2)];Q.append(.5*((2*b)+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    Q.append(P[-1]);S=[[],[]]
    for i,p in enumerate(Q):
        d=(Q[min(len(Q)-1,i+1)]-Q[max(0,i-1)]).normalized();n=Ve((-d.y,d.x,0));S[0].append(p+n*w/2+Ve((0,0,.10)));S[1].append(p-n*w/2+Ve((0,0,.10)))
        if i%2==0:a=p+n*w*.78;b=p-n*w*.78;cyl(a+Ve((0,0,.045)),b+Ve((0,0,.045)),.055,'wood2',6,bev=.004,smooth=False)
    for s in S:line(s,.03,'steel')
    return Q
def cart(x,y,z,rz,s=1):
    group(x,y,z,rz,0,0,s);box(-.62,-.38,.30,1.24,.76,.62,['kr','w1','kr'],mi=[0,1,0,1,2,1],bev=.012);cut(R4(1.3,.16),'r0',(0,-.40,.80),t=.04);tape(-.2,-.43,.42,.6,.14,rot=.05,m='tapec')
    for e in(-.38,.38):button((e,-.42,.27),.235,('btn0','btn1')[e>0],rz=.3)
    for i in range(7):a=random.uniform(-.45,.45);ball((a,j(.2),.95+j(.05)),.17,('a0','t1','r0')[i%3],1,.5)
    cyl((.62,0,.36),(.92,0,.36),.03,'steel',10);end()
def cloud(x,y,z,s,m='cl',hang=True):
    for k,(q,mm,dy) in enumerate(((1.12,'cl2',.12),(1,m,0))):
        P=[]
        for cx,cy,r,a0,a1 in((.75,.28,.30,-90,60),(.25,.5,.42,10,120),(-.35,.42,.36,40,170),(-.8,.25,.25,80,270)):P+=[(q*s*(cx+r*math.cos(math.radians(t))),q*s*(cy+r*math.sin(math.radians(t)))) for t in range(a0,a1+1,18)]
        poly(P,.05,mm,(x,y+dy,z-(q-1)*.3),'l',bev=.006)
    if hang:line([(x,y-.03,z+.7*s),(x,y,z+14)],.012,'str');tape(x,y-.06,z+.55*s,.10*s+.08,.30*s+.05,rot=.1)
def ridge(y,z,A,f,ph,m,x0=-9.5,x1=9.5,snow=None,sharp=False,t=.08):
    n=60;P=[]
    for i in range(n+1):
        x=x0+(x1-x0)*i/n;h=A*(.55+.45*math.sin(x*f+ph)+.28*math.sin(x*f*2.3+ph*1.7))
        P.append((x,z+h+(j(.10) if sharp else 0)))
    poly([(x0,z-9)]+[(x1,z-9)]+P[::-1],t,m,(0,y,0),'l',bev=.006);return P
# ---- 장면
def scene():
    # 하늘: 색지를 층층이
    for i in range(6):
        t=i/5;card(f'sk{i}',mix_(Q['s2'],Q['s1'],t**.9),edge=.35)
    cut([(-11,-6),(11,-6),(11,24),(-11,24)],'sk5',(0,17,0),t=.05,step=2)
    for i in range(5):
        z=16.5-i*1.9;P=[(-11,-6),(11,-6)]+[(11-22*k/22,z+.35*math.sin(k*.9+i*1.7)+.2*math.sin(k*1.9+i)) for k in range(23)];poly(P,.05,f'sk{4-i}',(0,16.6-i*.34,0),'l',bev=.006)
    poly(circ(1.75,48),.06,'sung',(1.5,14.6,12.3),'l',bev=.006)
    for i in range(18):a=i/18*6.2832;q=2.35;o=cut([(-.17,0),(.17,0),(0,.62)],'sunp',(1.5+q*math.cos(a)*.92,14.7,12.3+q*math.sin(a)*.92),t=.04,jt=.01);o.rotation_euler.rotate_axis('Z',a-math.pi/2)
    ridge(13.8,8.4,1.9,.55,1.0,'m0');ridge(13.0,7.2,1.9,.62,3.4,'m1');ridge(12.0,5.6,1.9,.5,5.2,'m2')
    for x,z in((-6.2,9.0),(-4.9,8.6),(5.6,8.4),(6.8,8.9),(4.6,8.0)):treeA(x,11.2,z-1.6,2.3,('m2','t0','t0'))
    cloud(-4.3,13.4,14.6,1.5);cloud(4.9,12.8,16.4,1.25);cloud(-1.6,12.4,17.9,.95);cloud(6.4,13.3,12.6,1.0)
    # 땅: 판지를 겹친 등고선
    G=['g0','g1','g2','g3']
    hillstack(.7,7.2,-1,7.0,3.5,2.5,['g0','g1','g2','g3','krz'],3);hillstack(-3.7,3.0,-2,3.9,2.5,2.1,['g0','g1','g2','g3'],5);hillstack(3.6,2.6,-2,3.9,2.6,2.1,['g1','g1','g2','g3'],8)
    hillstack(0,-1.2,-3.2,0,6.6,3.7,['g1','g2','g3','krz'],12,h=.3)
    # 집 셋
    house(.45,7.3,7.0,2.6,2.1,3.5,-24,k=0,fl=2);house(-4.05,3.3,3.9,1.75,1.5,1.55,-20,('w1','w0'),('r1','r0'),1,1,1)
    # 풍차 날개를 큰 집에
    well(3.9,2.1,3.9,1.02)
    bridge(-1.75,1.55,2.3,3.9,1.15,3.9)
    stairs(2.5,-2.75,0,1.15,13,.30,.26,0,('a1','r0'),'w1')
    stairs(-.75,2.95,3.9,1.0,10,.31,.26,-10,('a1','w1'),'r1')
    Qr=rail([(-7.5,-2.2,0),(-4.6,-2.7,0),(-2.0,-2.2,0),(-.6,-.6,0),(-.12,1.6,0),(-.1,4.2,0)]);cart(-3.35,-2.62,.10,5,1.0)
    treeB(-5.3,-.2,0,3.0,('t0','t1','t2'));treeA(-3.2,.35,0,2.5);treeB(5.2,.2,0,3.3,('t1','t2','t0'),.95);treeA(4.35,-1.9,0,1.9)
    treeA(3.0,7.4,7.0,2.9);treeB(-2.05,7.0,7.0,2.3,('t1','t0','t2'));treeB(5.35,3.3,3.9,2.4,('t0','t1','t2'));treeA(-5.6,3.6,3.9,2.2);treeA(-2.55,2.7,3.9,1.5,s=.9)
    shard(.95,-2.9,0,.72);shard(4.9,-3.1,0,.55);shard(-5.6,-2.0,0,.6)
    for x,y,z,s in((-1.5,-3.6,0,.8),(2.6,-3.8,0,.75),(-4.9,-4.1,0,.8),(5.6,-2.3,0,.8),(1.7,1.0,3.9,.5),(2.9,1.2,3.9,.45),(-5.3,1.9,3.9,.55),(-2.8,1.5,3.9,.5),(2.3,5.6,7,.5),(-.8,5.4,7,.5)):grass(x,y,z,s,('t1','t0','t2'),6)
    # 단추 꽃
    for i,(x,y,z) in enumerate(((-.9,-3.2,0),(3.4,-2.9,0),(3.0,-3.35,0),(-2.4,-3.9,0),(1.9,-2.2,0),(-5.2,1.4,3.9),(-4.7,1.2,3.9),(5.0,1.1,3.9),(1.9,5.3,7.0))):line([(x,y,z),(x+.02,y,z+.42)],.02,'t0') if 0 else cyl((x,y,z),(x,y,z+.42),.02,'t0',6);button((x,y-.02,z+.5),.13,'btn%d'%(i%3))
    # 깃발 줄: 집에서 우물까지, 집게로 집었다
    a,b=Ve((1.75,6.2,11.2)),Ve((5.2,1.7,6.9));F=lambda t:a.lerp(b,t)-Ve((0,0,1.1*4*t*(1-t)));line([F(i/40) for i in range(41)],.016,'str')
    for i in range(9):
        p=F((i+.6)/9.4);cut([(-.17,0),(.17,0),(0,-.40)],('r0','a0','a1','t1')[i%4],(p.x,p.y,p.z),t=.02,jt=.01)
        if i%4==1:peg(p.x,p.y-.05,p.z-.14,.26)
    cyl((5.2,1.7,3.9),(5.2,1.7,7.0),.045,'wood2',8)
    # 표지판: 공책 종이를 압정으로
    cyl((-1.55,-1.9,0),(-1.55,-1.9,1.35),.05,'wood2',8);cut([(-.52,0),(.40,0),(.62,.22),(.40,.44),(-.52,.44)],'nb',(-1.55,-1.96,.9),t=.03,jt=.012);pin((-1.55,-1.99,1.12),s=.75)
    for i in range(3):line([(-1.95,-2.0,1.01+i*.1),(-1.35 if i else -1.5,-2.0,1.01+i*.1)],.008,'pencil')
    # 앞가림: 어두운 색지 풀과 나뭇잎
    for x,z,s,m in((-4.6,-2.6,3.4,'f'),(-3.0,-3.0,2.5,'f2'),(4.6,-2.7,3.5,'f'),(3.1,-3.1,2.6,'f2'),(-1.4,-3.4,2.0,'f3'),(1.2,-3.5,2.1,'f3'),(0,-3.6,1.7,'f')):grass(x,-7.4+abs(x)*.05,z,s,(m,'f2'),8,1.25)
    for x,z,r,m in((-3.9,14.6,1.6,'f'),(-2.7,15.5,1.15,'f2'),(-4.3,12.9,1.1,'f3'),(4.0,14.8,1.6,'f'),(2.8,15.7,1.1,'f2'),(4.4,13.1,1.0,'f3'),(-1.6,16.1,.85,'f')):cut(leafblob(r,17),m,(x,-5.6-r*.2,z),t=.05,step=.6,jt=.02)
    world(mix_(Q['d'],Q['s1'],.35),.34);sun((-.95,-.55,.80),4.6,Q['l'],1.6);area((3,12.5,13),(0,2,4),900,Q['s2'],5);point((1.5,13.6,12.3),420,Q['sun'],1.2)
def shoot():
    c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);e=math.radians(13);D=34;t=Ve((0,1.2,6.4));d=Ve((0,-math.cos(e),math.sin(e)));o.location=t+d*D;o.rotation_euler=d.to_track_quat('Z','Y').to_euler();c.sensor_fit='VERTICAL';c.sensor_height=60;H=20.5;c.lens=60*D/H;c.clip_end=400;c.dof.use_dof=True;c.dof.aperture_fstop=c.lens/1000/.30;c.dof.focus_distance=D-.3;sc.camera=o
    render(f'/tmp/w/diy/out/{K}.png',int(os.environ.get('PCT','40')),int(os.environ.get('SPP','20')),float(os.environ.get('EX','.1')),'AgX - Punchy')
scene();shoot()
