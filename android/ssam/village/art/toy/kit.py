# 나무 장난감 마을의 공방: 재질, 기본 모양, 돌려 깎은 기둥. 다른 재질의 마을도 이 파일의 함수 이름을 그대로 쓰고 속만 바꾼다
# 좌표: x 오른쪽 아래, -y 왼쪽 아래, z 위. 한 칸은 2×2, 윗면이 z=0. 카메라는 (1,-1,1)에서 내려다본다
import bpy,math,random,zlib,bmesh
from mathutils import Vector as V,Matrix,Euler
sc=bpy.context.scene;col=sc.collection;MT={};G=[None];R=math.radians
j=lambda a:random.uniform(-a,a)
def lin(h):h=h.lstrip('#');return tuple((lambda c:c/12.92 if c<=.04045 else((c+.055)/1.055)**2.4)(int(h[i:i+2],16)/255) for i in(0,2,4))+(1,)
# ---- 재질. 이름은 쓰임새이고, 색은 여기서만 바꾼다
PAL=dict(maple='#ebc39f',maple2='#e0b089',beech='#c78e66',walnut='#87583c',cream='#f7e3ca',white='#fbf1e2',
 green='#6f8f6b',green2='#527359',moss='#98a97b',yellow='#f0b255',yellow2='#de9a42',orange='#e27f42',red='#c65c46',blue='#7fa3a8',dark='#4a4034',page='#fbf3e6')
def wood(n,c,grain=.16,rough=.52,scale=1.0):
    m=bpy.data.materials.new(n);m.use_nodes=True;MT[n]=m;t=m.node_tree;N=t.nodes;L=t.links;b=next(x for x in N if x.type=='BSDF_PRINCIPLED')
    def nd(k,**v):
        x=N.new('ShaderNode'+k);[setattr(x,a,q) for a,q in v.items()];return x
    def rng(x,a,b_,c_,d):r=nd('MapRange');[setattr(r.inputs[i+1],'default_value',v) for i,v in enumerate((a,b_,c_,d))];L.new(x,r.inputs[0]);return r.outputs[0]
    def mul(a,c_):x=nd('Math',operation='MULTIPLY');L.new(a,x.inputs[0]);L.new(c_,x.inputs[1]);return x.outputs[0]
    uv=nd('UVMap');oi=nd('ObjectInfo');cb=nd('CombineXYZ');L.new(oi.outputs['Random'],cb.inputs[2]);L.new(oi.outputs['Random'],cb.inputs[0]);sh=nd('VectorMath',operation='SCALE');sh.inputs[3].default_value=17.3;L.new(cb.outputs[0],sh.inputs[0]);ad=nd('VectorMath',operation='ADD');L.new(uv.outputs[0],ad.inputs[0]);L.new(sh.outputs[0],ad.inputs[1])
    # 결: u 방향으로 길게 흐르는 나이테와 가는 줄
    def noise(sx,sy,det,dist=0):
        mp=nd('Mapping');mp.inputs['Scale'].default_value=(sx*scale,sy*scale,1);L.new(ad.outputs[0],mp.inputs[0]);q=nd('TexNoise');q.inputs['Scale'].default_value=1;q.inputs['Detail'].default_value=det;q.inputs['Distortion'].default_value=dist;L.new(mp.outputs[0],q.inputs['Vector']);return q.outputs[0]
    big=noise(.55,4.2,2,.9);fine=noise(2.2,46,3);v=mul(mul(rng(big,.3,.7,1-grain,1+grain*.55),rng(fine,.3,.7,1-grain*.55,1+grain*.35)),rng(oi.outputs['Random'],0,1,.93,1.05))
    h=nd('HueSaturation');h.inputs['Color'].default_value=lin(c);L.new(v,h.inputs['Value']);L.new(rng(oi.outputs['Random'],0,1,.492,.508),h.inputs['Hue']);L.new(rng(big,.3,.7,1.12,.94),h.inputs['Saturation']);L.new(h.outputs[0],b.inputs['Base Color'])
    bp=nd('Bump');bp.inputs['Strength'].default_value=.10;bp.inputs['Distance'].default_value=.01;L.new(fine,bp.inputs['Height']);L.new(bp.outputs[0],b.inputs['Normal'])
    b.inputs['Roughness'].default_value=rough;b.inputs['Specular IOR Level'].default_value=.32;return m
def plain(n,c,rough=.4,metal=0,emit=0):
    m=bpy.data.materials.new(n);m.use_nodes=True;MT[n]=m;b=next(x for x in m.node_tree.nodes if x.type=='BSDF_PRINCIPLED');b.inputs['Base Color'].default_value=lin(c);b.inputs['Roughness'].default_value=rough;b.inputs['Metallic'].default_value=metal
    if emit:b.inputs['Emission Color'].default_value=lin(c);b.inputs['Emission Strength'].default_value=emit
    return m
def reset():
    for o in list(bpy.data.objects):bpy.data.objects.remove(o)
    for b in(bpy.data.meshes,bpy.data.curves,bpy.data.materials,bpy.data.cameras,bpy.data.lights):
        for x in list(b):b.remove(x)
    MT.clear();G[0]=None
    for k,c in PAL.items():wood(k,c,.17 if k in('maple','maple2','beech','walnut') else .09)
    plain('brass','#d9a94e',.32,.85);plain('hole','#8a6340',.9);plain('lit','#ffcf72',.5,emit=1.15);plain('bulb','#ffe3a0',.5,emit=1.5);plain('string','#c9b48c',.9);plain('water','#a9d0c8',.12)
    for k in('lit','bulb'):
        N=MT[k].node_tree.nodes;o=N.new('ShaderNodeOutputAOV');o.aov_name='mask';o.inputs[0].default_value=(1,1,0,1)
# ---- 붙이기
def put(me,m,bev=0,seg=3,ang=35,uv=True):
    o=bpy.data.objects.new('o',me);col.objects.link(o)
    for x in(m if isinstance(m,(list,tuple)) else[m]):me.materials.append(MT[x])
    for p in me.polygons:p.use_smooth=True
    if bev:b=o.modifiers.new('b','BEVEL');b.width=bev;b.segments=seg;b.limit_method='ANGLE';b.angle_limit=R(28);b.harden_normals=False;w=o.modifiers.new('w','WEIGHTED_NORMAL');w.keep_sharp=True;w.weight=100
    else:me.set_sharp_from_angle(angle=R(ang))
    if G[0]:o.parent=G[0]
    return o
class at:
    """with at(x,y,z,rz=0,rx=0,ry=0,s=1): 그 자리에 모아 짓는다"""
    def __init__(s,x=0,y=0,z=0,rz=0,rx=0,ry=0,k=1):s.a=(x,y,z,rz,rx,ry,k)
    def __enter__(s):
        x,y,z,rz,rx,ry,k=s.a;e=bpy.data.objects.new('g',None);e.location=(x,y,z);e.rotation_euler=(R(rx),R(ry),R(rz));e.scale=(k,)*3 if not isinstance(k,tuple) else k;col.objects.link(e);e.parent=G[0];G[0]=e;return e
    def __exit__(s,*a):G[0]=G[0].parent
def uvbox(me,ax):
    # 결이 ax(가장 긴) 방향으로 흐르게 펼친다
    u=me.uv_layers.new(name='UVMap')
    for p in me.polygons:
        n=p.normal;f=max(range(3),key=lambda i:abs(n[i]));o=[i for i in range(3) if i!=f]
        if o[0]!=ax and o[1]==ax:o=o[::-1]
        for l in p.loop_indices:c=me.vertices[me.loops[l].vertex_index].co;u.data[l].uv=(c[o[0]],c[o[1]]+f*3.1)
def box(x,y,z,w,d,h,m='maple',bev=.03,rot=None,ax=None):
    """가운데 (x,y), 바닥 z, 크기 w×d×h. rot은 도(x,y,z)이고 가운데를 돈다"""
    v=[(a*w/2,b*d/2,c*h/2) for c in(-1,1) for a,b in((-1,-1),(1,-1),(1,1),(-1,1))];me=bpy.data.meshes.new('b');me.from_pydata(v,[],[(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7),(4,5,6,7),(3,2,1,0)]);me.update();uvbox(me,ax if ax is not None else max(range(3),key=lambda i:(w,d,h)[i]))
    o=put(me,m,min(bev,min(w,d,h)*.42));o.location=(x,y,z+h/2)
    if rot:o.rotation_euler=tuple(R(q) for q in rot)
    return o
def ext(P,t,m='maple',o=(0,0,0),f='l',holes=(),bev=.02,ax=0):
    """2D 모양을 두께 t로 오려 낸 판. f: l 왼쪽 면(-y를 봄), r 오른쪽 면(+x를 봄), t 바닥에 눕힘"""
    cu=bpy.data.curves.new('c','CURVE');cu.dimensions='2D';cu.fill_mode='BOTH';cu.extrude=t/2
    for Q in[P,*holes]:
        s=cu.splines.new('POLY');s.points.add(len(Q)-1);s.use_cyclic_u=True
        for i,q in enumerate(Q):s.points[i].co=(q[0],q[1],0,1)
    k=bpy.data.objects.new('c',cu);col.objects.link(k);me=bpy.data.meshes.new_from_object(k.evaluated_get(bpy.context.evaluated_depsgraph_get()));bpy.data.objects.remove(k)
    b=bmesh.new();b.from_mesh(me);bmesh.ops.remove_doubles(b,verts=b.verts,dist=1e-5);bmesh.ops.triangulate(b,faces=[f for f in b.faces if len(f.verts)>4]);bmesh.ops.recalc_face_normals(b,faces=b.faces);b.to_mesh(me);b.free();me.materials.clear()
    for u in list(me.uv_layers):me.uv_layers.remove(u)
    me.update();uvbox(me,ax);n=put(me,m,bev,2);n.rotation_euler={'l':(math.pi/2,0,0),'r':(math.pi/2,0,math.pi/2),'t':(0,0,0)}[f];off={'l':(0,-t/2,0),'r':(t/2,0,0),'t':(0,0,t/2)}[f];n.location=V(o)+V(off);return n
def lathe(P,m='maple',p=(0,0,0),n=40,ax=None):
    """[(반지름,높이),...]을 돌려 깎는다. ax를 주면 그 방향으로 눕힌다"""
    v=[];f=[]
    for r,z in P:v+=[(r*math.cos(i/n*2*math.pi),r*math.sin(i/n*2*math.pi),z) for i in range(n)]
    for k in range(len(P)-1):f+=[(k*n+i,k*n+(i+1)%n,(k+1)*n+(i+1)%n,(k+1)*n+i) for i in range(n)]
    f+=[tuple(range(n))[::-1],tuple(range((len(P)-1)*n,len(P)*n))];me=bpy.data.meshes.new('y');me.from_pydata(v,[],f);me.update();u=me.uv_layers.new(name='UVMap')
    for q in me.polygons:
        for l in q.loop_indices:c=me.vertices[me.loops[l].vertex_index].co;u.data[l].uv=(c.z,math.atan2(c.y,c.x)*max(.12,math.hypot(c.x,c.y))) if len(q.vertices)==4 else(c.x,c.y)
    o=put(me,m,0,ang=32);o.location=p
    if ax is not None:o.rotation_euler=V(ax).to_track_quat('Z','Y').to_euler()
    return o
def rod(a,b,r,m='maple',r2=None,rd=None,n=None):
    """a에서 b까지 가는 둥근 나무. 끝을 rd만큼 둥글린다"""
    a,b=V(a),V(b);L=(b-a).length;r2=r if r2 is None else r2;k=min(rd if rd is not None else r*.28,L*.45,r*.95,r2*.95);P=[(r-k*(1-math.sin(t*math.pi/6)),k*(1-math.cos(t*math.pi/6))) for t in range(4)]+[(r2-k*(1-math.cos(t*math.pi/6)),L-k+k*math.sin(t*math.pi/6)) for t in range(4)];return lathe(P,m,a,n or(28 if r>.08 else 14),b-a)
def ball(x,y,z,r,m='maple',s=(1,1,1),seg=28):
    P=[(max(.0005,r*math.sin(i/seg*math.pi)),-r*math.cos(i/seg*math.pi)) for i in range(seg+1)];o=lathe(P,m,(x,y,z),32 if r>.07 else 18);o.scale=s;return o
def tube(P,r,m='maple',cyc=False):
    cu=bpy.data.curves.new('w','CURVE');cu.dimensions='3D';cu.bevel_depth=r;cu.bevel_resolution=4;cu.use_fill_caps=True;s=cu.splines.new('POLY');s.points.add(len(P)-1);s.use_cyclic_u=cyc
    for i,p in enumerate(P):s.points[i].co=(*p,1)
    cu.materials.append(MT[m]);o=bpy.data.objects.new('w',cu);col.objects.link(o);o.parent=G[0];return o
circ=lambda r,n=48,p=0:[(r*math.cos(i/n*2*math.pi+p),r*math.sin(i/n*2*math.pi+p)) for i in range(n)]
def frame(w,h,b,t):
    """아래가 트인 아치 테"""
    return arch(w+2*b,h+t)[1:]+[(-w/2-b,0),(-w/2,0)]+arch(w,h)[2:][::-1]+[(w/2,0)]
rect=lambda w,h,z=0:[(-w/2,z),(w/2,z),(w/2,z+h),(-w/2,z+h)]
arch=lambda w,h,n=14:[(-w/2,0),(w/2,0)]+[(w/2*math.cos(i/n*math.pi),h-w/2+w/2*math.sin(i/n*math.pi)) for i in range(n+1)]
def rrect(w,h,r=.08,n=5):
    P=[]
    for cx,cy,a in((w/2-r,h/2-r,0),(-w/2+r,h/2-r,90),(-w/2+r,-h/2+r,180),(w/2-r,-h/2+r,270)):P+=[(cx+r*math.cos(R(a+90*i/n)),cy+r*math.sin(R(a+90*i/n))) for i in range(n+1)]
    return P
# ---- 돌려 깎은 기둥의 마디. 위에서 아래로 쌓는다
def disc(z1,z0,r,m,p=(0,0)):h=z1-z0;k=min(.035,h*.4);return lathe([(r-k,z0),(r-k*.3,z0+k*.3),(r,z0+k),(r,z1-k),(r-k*.3,z1-k*.3),(r-k,z1)],m,(*p,0),48)
def bead(z1,z0,r,m,p=(0,0),fat=.5):
    h=z1-z0;return lathe([(r-h*fat+h*fat*math.sin(i/12*math.pi)**.8,z0+h*(1-math.cos(i/12*math.pi))/2) for i in range(13)],m,(*p,0),48)
def vase(z1,z0,rs,m,p=(0,0),n=26):
    """rs를 위에서 아래로 부드럽게 잇는다"""
    k=len(rs)-1;P=[]
    for i in range(n+1):
        t=i/n*k;a=min(k-1,int(t));u=t-a;g=lambda q:rs[max(0,min(k,q))];p0,p1,p2,p3=g(a-1),g(a),g(a+1),g(a+2);r=.5*(2*p1+(p2-p0)*u+(2*p0-5*p1+4*p2-p3)*u*u+(3*p1-p0-3*p2+p3)*u**3);P.append((max(.004,r),z1-(z1-z0)*i/n))
    return lathe(P[::-1],m,(*p,0),48)
# ---- 자주 쓰는 장난감 부품
def pegs(s=.80,z=0,r=.042,P=None):
    for x,y in P or((-s,-s),(s,-s),(s,s),(-s,s)):lathe([(r*1.25,z-.004),(r*1.25,z+.003),(r,z+.005),(r*.9,z+.0052)],'beech',(x,y,0),18);lathe([(r*.72,z),(r*.72,z+.0062)],'hole',(x,y,0),16)
def knob(p,r,m='yellow',f='l'):
    a=dict(l=V((0,-1,0)),r=V((1,0,0)),t=V((0,0,1)))[f];p=V(p);rod(p,p+a*r*.7,r*.45,m);q=p+a*r*1.15;ball(*q,r,m)
def wheel(p,r,m='maple',f='l',t=.09,hub='yellow'):
    a=dict(l=V((0,-1,0)),r=V((1,0,0)))[f];p=V(p);rod(p,p+a*t,r,m,rd=.02,n=40);rod(p+a*t*.9,p+a*(t+.012),r*.72,'maple2',rd=.006,n=36);rod(p+a*t,p+a*(t+.05),r*.26,hub,rd=.015)
def win(u,z,w=.30,h=.42,pl=0,f='l',fr='cream',top=True,sill=True,lit='lit'):
    o=lambda d,zz=z:(u,pl-d,zz) if f=='l' else(pl+d,u,zz);A=arch(w,h) if top else rect(w,h);k=1+.13/w
    ext(A,.02,lit,o(-.008),f,bev=0)
    if top:ext(frame(w,h,.06,.06),.05,fr,o(0),f,bev=.010)
    else:ext(rect(w+.12,h+.12,-.06),.05,fr,o(0),f,[A],bev=.010)
    ext(rect(.026,h-.01),.028,fr,o(0),f,bev=.004);ext(rect(w,.026,h*.5),.028,fr,o(0),f,bev=.004)
    if sill:ext(rect(w+.18,.05,-.055),.085,fr,o(0),f,bev=.012)
def door(u,z,w=.36,h=.66,pl=0,f='l',m='green',fr='cream'):
    o=lambda d,zz=z:(u,pl-d,zz) if f=='l' else(pl+d,u,zz);A=arch(w,h);ext(frame(w,h,.065,.065),.055,fr,o(0),f,bev=.010);ext(A,.03,m,o(0),f,bev=.006,ax=1);q=o(.03,z+h*.45);q=(q[0]+w*.28,q[1],q[2]) if f=='l' else(q[0],q[1]+w*.28,q[2]);knob(q,.024,'yellow',f)
def gable(w,d,h,m='green',ov=.13,t=.075,z=0,ridge='x',n=5,ball_=True):
    """두툼한 널 두 장을 맞댄 지붕. 마루는 x 또는 y 방향"""
    with at(0,0,z,0 if ridge=='y' else 90):
        W,D_=(w,d) if ridge=='y' else(d,w);q=W/2;L=math.hypot(q,h);an=math.degrees(math.atan2(h,q));L2=L*(q+ov)/q+t*.25;D2=D_+2*ov
        for s in(-1,1):
            with at(0,0,h,0,0,-s*-an if 0 else s*an):
                for i in range(n):y=-D2/2+(i+.5)*D2/n;box(s*L2/2,y,0,L2,D2/n-.006,t,m,.014,ax=0)
        rod((0,-D2/2-.01,h+t*.9),(0,D2/2+.01,h+t*.9),t*.55,m)
        ext([(-q,0),(q,0),(0,h)],D_*.98,'cream',(0,D_*.49,0),'l',bev=.006)
        if ball_:ball(0,-D2/2-.03,h+t*.9,t*.85,'yellow');ball(0,D2/2+.03,h+t*.9,t*.85,'yellow')
def cone(R_,h,m='green',z=0,n=4,tip='yellow',ph=45,rows=1,p=(0,0)):
    """모난 뿔 지붕을 rows층으로"""
    for i in range(rows):
        t=i/rows;r0=R_*(1-t*.80);hh=h*(1-t*.8)*(.75 if rows>1 else 1);z0=z+h*t*.88;P=[(r0*.94,z0),(r0,z0+.05),(r0*.30 if i<rows-1 else .03,z0+(hh*.72 if i<rows-1 else hh))]
        with at(*p,0,ph):
            v=[(r*math.cos(k/n*2*math.pi),r*math.sin(k/n*2*math.pi),q) for r,q in P for k in range(n)];f=[(a*n+k,a*n+(k+1)%n,(a+1)*n+(k+1)%n,(a+1)*n+k) for a in(0,1) for k in range(n)]+[tuple(range(n))[::-1],tuple(range(2*n,3*n))];me=bpy.data.meshes.new('k');me.from_pydata(v,[],f);me.update();u=me.uv_layers.new(name='UVMap')
            for q in me.polygons:
                for l in q.loop_indices:c=me.vertices[me.loops[l].vertex_index].co;u.data[l].uv=(c.z*1.3,math.atan2(c.y,c.x)*.6)
            put(me,m,.022,2)
    if tip:ball(*p,z+(h if rows==1 else h*(rows-1)/rows*.88+h*(1-(rows-1)/rows*.8)*.75)+.03,.06,tip)
def pine(x,y,z,h=1.2,m='green',m2='green2',n=8,rows=3,trunk='beech'):
    with at(x,y,z,random.uniform(0,45)):rod((0,0,0),(0,0,h*.3),h*.055,trunk);cone(h*.32,h*.92,m,h*.18,n,None,0,rows)
def tree(x,y,z,h=1.2,m='green',fruit=None,trunk='beech'):
    with at(x,y,z):
        rod((0,0,0),(0,0,h*.55),h*.055,trunk,h*.042);ball(0,0,h*.70,h*.30,m,(1,1,.96));ball(h*.17,-h*.12,h*.56,h*.17,m);ball(-h*.17,-h*.08,h*.60,h*.18,m)
        if fruit:
            for a,b,c in((.10,-.29,.76),(.27,-.10,.70),(-.12,-.27,.62),(.20,-.25,.52),(-.02,-.24,.90),(.25,-.02,.86)):ball(a*h,b*h,c*h,h*.042,fruit)
def tulip(x,y,z,h=.42,m='yellow',lean=0):
    with at(x,y,z,random.uniform(0,360),lean):
        rod((0,0,0),(0,0,h*.7),.018,'green2')
        for i in range(3):
            with at(0,0,h*.62,i*120):ball(.030,0,h*.17,h*.17,m,(.62,.85,1.15))
def leafb(x,y,z,h,az=0,m='green',lean=22,w=.42):
    with at(x,y,z,az,0,lean):P=[(w*h/2*math.sin(math.pi*min(1,t/12)**.8)*(1 if s>0 else -1),h*t/12) for s,q in((1,range(13)),(-1,range(12,-1,-1))) for t in q];ext(P[:-1],.035,m,(.0,0,0),'r',bev=.012,ax=1)
def planter(x,y,z,s=.5,n=2,m='green2',fl='yellow'):
    with at(x,y,z):
        h=s*.42
        for a,b,w,d in((0,-s/2,s+.05,.05),(0,s/2,s+.05,.05),(-s/2,0,.05,s),(s/2,0,.05,s)):box(a,b,0,w,d,h,m,.015)
        box(0,0,.02,s,s,h*.72,'walnut',.01)
        for i in range(n):a=(i-(n-1)/2)*s*.42;tulip(a,a*.5,h*.6,s*1.05,fl,j(6))
        for i,q in enumerate((20,110,205,300)):leafb(.13*s*math.cos(R(q)),.13*s*math.sin(R(q)),h*.6,s*.62,q)
def base(m='maple2',s=.82,h=.07):ext(rrect(2*s,2*s,.07),h,m,(0,0,0),'t',bev=.018);return h
def house(w,d,h,wall='maple',z=0):box(0,0,z,w,d,h,wall,.02,ax=2)
def crate(x,y,z,w,d,h,m='yellow',inside='walnut'):
    with at(x,y,z):
        for a,b,p,q in((0,-d/2,w,.05),(0,d/2,w,.05),(-w/2,0,.05,d+.05),(w/2,0,.05,d+.05)):box(a,b,0,p,q,h,m,.014)
        box(0,0,.01,w,d,h*.55,inside,.005)
def carrot(x,y,z,l=.36,az=0,tilt=80):
    with at(x,y,z,az,0,tilt):
        lathe([(.012,0),(.03,.03),(.052,l*.6),(.06,l*.9),(.045,l)],'orange',(0,0,0),18)
        for a in(-22,0,22):
            with at(0,0,l,0,a*.6,a):ball(0,0,.07,.032,'green2',(.6,.6,2.2))
def gear(p,r,t=.07,m='yellow',f='l',n=10,hub='green2'):
    P=[]
    for i in range(n):
        for a,q in((-.30,.84),(-.18,1),(.18,1),(.30,.84)):w=(i+a)/n*2*math.pi;P.append((r*q*math.cos(w),r*q*math.sin(w)))
    ext(P,t,m,p,f,[circ(r*.30,20)],bev=.010);q=V(p);a=V((0,-1,0)) if f=='l' else V((1,0,0));rod(q-a*.01,q+a*(t+.04),r*.27,hub)
def marbles(x,y,z,n=5,r=.07,sp=.16,ms=('cream','yellow','maple2')):
    for i in range(n):ball(x+j(sp),y+j(sp),z+r+(r*1.2 if i>3 else 0),r,ms[i%len(ms)])
def bookrow(x,y,z,w,h,f='l',ms=('yellow','green','cream','maple2','green2','yellow2')):
    u=-w/2
    while u<w/2-.04:
        t=random.uniform(.045,.075);q=h*random.uniform(.78,1)
        if u+t>w/2:break
        (box(x+u+t/2,y,z,t-.006,.16,q,random.choice(ms),.008) if f=='l' else box(x,y+u+t/2,z,.16,t-.006,q,random.choice(ms),.008));u+=t
