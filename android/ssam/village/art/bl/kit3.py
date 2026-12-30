import bpy,math,random,sys
from mathutils import Vector as Ve,Matrix,Euler
random.seed(7);sc=bpy.context.scene
for o in list(bpy.data.objects):bpy.data.objects.remove(o)
col=sc.collection;G=[None];MT={}
def lin(h):
    h=h.lstrip('#');h=h if len(h)==6 else ''.join(c*2 for c in h);return tuple((lambda c:c/12.92 if c<=.04045 else((c+.055)/1.055)**2.4)(int(h[i:i+2],16)/255) for i in(0,2,4))+(1,)
def mat(n,color=None,img=None,sc_=1,bump=.25,rough=.85,emit=0,corr=0,tint=None,var=.16,tr=0,metal=0):
    if n in MT:return MT[n]
    m=bpy.data.materials.new(n);m.use_nodes=True;t=m.node_tree;N=t.nodes;L=t.links;b=next(x for x in N if x.type=='BSDF_PRINCIPLED');b.inputs['Roughness'].default_value=rough;b.inputs['Metallic'].default_value=metal;b.inputs['Specular IOR Level'].default_value=.25
    uv=N.new('ShaderNodeUVMap');mp=N.new('ShaderNodeMapping');L.new(uv.outputs[0],mp.inputs[0]);mp.inputs['Scale'].default_value=(1/sc_,)*3 if not isinstance(sc_,tuple) else (1/sc_[0],1/sc_[1],1)
    if img:
        i=N.new('ShaderNodeTexImage');i.image=bpy.data.images.load(f'/tmp/w/bl/t/{img}.png',check_existing=True);L.new(mp.outputs[0],i.inputs[0]);c=i.outputs[0]
        if tint:
            x=N.new('ShaderNodeMix');x.data_type='RGBA';x.blend_type='MULTIPLY';x.inputs[0].default_value=1;L.new(c,x.inputs[6]);x.inputs[7].default_value=lin(tint);c=x.outputs[2]
    else:
        x=N.new('ShaderNodeRGB');x.outputs[0].default_value=lin(color);c=x.outputs[0]
    if emit:
        L.new(c,b.inputs['Emission Color']);b.inputs['Emission Strength'].default_value=emit;b.inputs['Base Color'].default_value=(0,0,0,1);MT[n]=m;return m
    # 붓 자국과 종이 얼룩
    g=N.new('ShaderNodeNewGeometry');ns=N.new('ShaderNodeTexNoise');ns.inputs['Scale'].default_value=2.2;ns.inputs['Detail'].default_value=8;ns.inputs['Roughness'].default_value=.68;L.new(g.outputs['Position'],ns.inputs['Vector'])
    h=N.new('ShaderNodeHueSaturation');r=N.new('ShaderNodeMapRange');r.inputs[1].default_value=.28;r.inputs[2].default_value=.72;r.inputs[3].default_value=1-var;r.inputs[4].default_value=1+var*.6;L.new(ns.outputs[0],r.inputs[0]);L.new(r.outputs[0],h.inputs['Value']);L.new(c,h.inputs['Color'])
    L.new(h.outputs[0],b.inputs['Base Color'])
    f=N.new('ShaderNodeTexNoise');f.inputs['Scale'].default_value=34;f.inputs['Detail'].default_value=5;L.new(g.outputs['Position'],f.inputs['Vector']);bp=N.new('ShaderNodeBump');bp.inputs['Strength'].default_value=bump;bp.inputs['Distance'].default_value=.02;L.new(f.outputs[0],bp.inputs['Height'])
    if corr:
        w=N.new('ShaderNodeTexWave');w.bands_direction='X' if corr>0 else 'Y';w.inputs['Scale'].default_value=abs(corr);L.new(uv.outputs[0],w.inputs['Vector']);b2=N.new('ShaderNodeBump');b2.inputs['Strength'].default_value=.8;b2.inputs['Distance'].default_value=.05;L.new(w.outputs[1],b2.inputs['Height']);L.new(bp.outputs[0],b2.inputs['Normal']);L.new(b2.outputs[0],b.inputs['Normal'])
    else:L.new(bp.outputs[0],b.inputs['Normal'])
    if tr:b.inputs['Transmission Weight'].default_value=tr
    MT[n]=m;return m
def finish(o,m,bev=.018,smooth=False):
    ms=m if isinstance(m,(list,tuple)) else [m]
    for x in ms:o.data.materials.append(MT[x] if isinstance(x,str) else x)
    col.objects.link(o)
    if bev:b=o.modifiers.new('b','BEVEL');b.width=bev;b.segments=2;b.limit_method='ANGLE'
    if smooth:
        for p in o.data.polygons:p.use_smooth=True
    if G[0]:o.parent=G[0]
    return o
def group(x,y,z,rz=0,tx=0,ty=0,s=1):
    e=bpy.data.objects.new('g',None);e.location=(x,y,z);e.rotation_euler=(math.radians(tx),math.radians(ty),math.radians(rz));e.scale=(s,s,s);col.objects.link(e);e.parent=G[0];G[0]=e;return e
def end():G[0]=G[0].parent
FA=[(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7),(4,5,6,7),(3,2,1,0)] # 앞(-y) 오른(+x) 뒤 왼 위 아래
def box(x,y,z,w,d,h,m,mi=None,bev=.018,rot=None,uvo=None):
    v=[(0,0,0),(w,0,0),(w,d,0),(0,d,0),(0,0,h),(w,0,h),(w,d,h),(0,d,h)];me=bpy.data.meshes.new('b');c=(w/2,d/2,0 if rot is None else h/2)
    me.from_pydata([(a-c[0],b-c[1],e-c[2]) for a,b,e in v],[],FA);u=me.uv_layers.new(name='UVMap');sz=[(w,h),(d,h),(w,h),(d,h),(w,d),(w,d)];off=uvo or(random.random()*9,random.random()*9)
    for i,p in enumerate(me.polygons):
        for li,q in zip(p.loop_indices,[(0,0),(1,0),(1,1),(0,1)]):u.data[li].uv=(q[0]*sz[i][0]+off[0],q[1]*sz[i][1]+off[1])
        if mi:p.material_index=mi[i]
    o=bpy.data.objects.new('b',me);o.location=(x+c[0],y+c[1],z+c[2])
    if rot is not None:o.rotation_euler=rot
    return finish(o,m,bev)
def poly(pts,t,m,org=(0,0,0),face='l',holes=(),bev=.012):
    # 2D 모양을 오려 두께를 준 판. face l: x-z 평면(앞), r: y-z 평면(오른쪽), t: 바닥
    cu=bpy.data.curves.new('c','CURVE');cu.dimensions='2D';cu.fill_mode='BOTH';cu.extrude=t/2
    for P in[pts,*holes]:
        s=cu.splines.new('POLY');s.points.add(len(P)-1);s.use_cyclic_u=True
        for i,p in enumerate(P):s.points[i].co=(p[0],p[1],0,1)
    o=bpy.data.objects.new('c',cu);dg=None;col.objects.link(o);me=bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get()));col.objects.unlink(o);bpy.data.objects.remove(o)
    u=me.uv_layers.new(name='UVMap') if not me.uv_layers else me.uv_layers[0]
    for l in me.loops:u.data[l.index].uv=me.vertices[l.vertex_index].co.xy
    n=bpy.data.objects.new('p',me);n.rotation_euler={'l':(math.pi/2,0,0),'r':(math.pi/2,0,math.pi/2),'t':(0,0,0)}[face];off={'l':(0,-t/2,0),'r':(t/2,0,0),'t':(0,0,t/2)}[face];n.location=Ve(org)+Ve(off);return finish(n,m,bev)
arch=lambda w,h,n=14:[(-w/2,0),(w/2,0)]+[(w/2*math.cos(a),h-w/2+w/2*math.sin(a)) for a in[i/n*math.pi for i in range(n+1)]]
circ=lambda r,n=64,p=0:[(r*math.cos(i/n*2*math.pi+p),r*math.sin(i/n*2*math.pi+p)) for i in range(n)]
rect=lambda w,h:[(-w/2,0),(w/2,0),(w/2,h),(-w/2,h)]
def cyl(a,b,r,m,n=24,r2=None,bev=.0,smooth=None):
    a,b=Ve(a),Ve(b);L=(b-a).length;r2=r if r2 is None else r2;v=[];f=[]
    for k,(q,z) in enumerate(((r,0),(r2,L))):v+=[(q*math.cos(i/n*2*math.pi),q*math.sin(i/n*2*math.pi),z) for i in range(n)]
    f=[(i,(i+1)%n,n+(i+1)%n,n+i) for i in range(n)]+[tuple(range(n))[::-1],tuple(range(n,2*n))];me=bpy.data.meshes.new('y');me.from_pydata(v,[],f);u=me.uv_layers.new(name='UVMap')
    for p in me.polygons:
        for li in p.loop_indices:co=me.vertices[me.loops[li].vertex_index].co;u.data[li].uv=(math.atan2(co.y,co.x)/6.283*3,co.z) if len(p.vertices)==4 else (co.x,co.y)
    o=bpy.data.objects.new('y',me);o.location=a;o.rotation_euler=(b-a).to_track_quat('Z','Y').to_euler();finish(o,m,bev)
    if smooth if smooth is not None else n>12:
        for p in me.polygons:p.use_smooth=len(p.vertices)==4
    return o
def ball(p,r,m,sub=3,crum=0,sq=(1,1,1)):
    import bmesh
    b=bmesh.new();bmesh.ops.create_icosphere(b,subdivisions=sub,radius=r)
    for v in b.verts:v.co*=1+crum*(random.random()-.5);v.co=Ve((v.co.x*sq[0],v.co.y*sq[1],v.co.z*sq[2]))
    me=bpy.data.meshes.new('s');b.to_mesh(me);b.free();me.uv_layers.new(name='UVMap');o=bpy.data.objects.new('s',me);o.location=p;return finish(o,m,0,smooth=not crum)
def line(P,r,m,n=1):
    cu=bpy.data.curves.new('w','CURVE');cu.dimensions='3D';cu.bevel_depth=r;s=cu.splines.new('POLY');s.points.add(len(P)-1)
    for i,p in enumerate(P):s.points[i].co=(*p,1)
    o=bpy.data.objects.new('w',cu);cu.materials.append(MT[m]);col.objects.link(o);o.parent=G[0];return o
def text(s,size,p,face,m,t=.05,font='/home/claude/ssam/android/ssam/app/src/main/res/font/gothic_medium.ttf'):
    cu=bpy.data.curves.new('t','FONT');cu.body=s;cu.size=size;cu.font=bpy.data.fonts.load(font,check_existing=True);cu.extrude=t/2;cu.bevel_depth=.006;cu.align_x='CENTER';cu.align_y='CENTER';o=bpy.data.objects.new('t',cu);o.location=p;o.rotation_euler={'l':(math.pi/2,0,0),'r':(math.pi/2,0,math.pi/2)}[face];cu.materials.append(MT[m]);col.objects.link(o);o.parent=G[0];return o
j=lambda a:random.uniform(-a,a)
# ---- 우리 재료로 만든 부품 ----
def pencil(a,b,c,r=.11,tip=True):
    a,b=Ve(a),Ve(b);d=(b-a).normalized();L=(b-a).length;t=r*3.6
    if tip:cyl(a,b-d*t,r,c,6,bev=.012,smooth=False);cyl(b-d*t,b-d*t*.28,r*.98,'wood',18,r*.3);cyl(b-d*t*.28,b,r*.3,'lead',12,.004)
    else:cyl(a,b-d*r*3.2,r,c,6,bev=.012,smooth=False);cyl(b-d*r*3.2,b-d*r*1.6,r*1.04,'brass',18);cyl(b-d*r*1.6,b,r*.96,'eraser',18,bev=.02)
def book(x,y,z,w,d,h,c,rz=0):
    group(x+w/2,y+d/2,z,rz);x,y=-w/2,-d/2;t=min(.05,h*.18);box(x,y,0,w,d,t,c);box(x,y,h-t,w,d,t,c);box(x,y,0,t,d,h,c,bev=.02);box(x+t,y+.04,t,w-t-.05,d-.08,h-2*t,'pages',bev=0);end()
def stand(x,y,z,w,d,h,c,rz=0,ty=0):
    group(x+w/2,y+d/2,z,rz,0,ty);x,y=-w/2,-d/2;t=min(.035,w*.2);box(x,y,0,t,d,h,c,bev=.008);box(x+w-t,y,0,t,d,h,c,bev=.008);box(x,y,0,w,t,h,c,bev=.012);box(x+t,y+t,.03,w-2*t,d-t-.03,h-.07,'pages',bev=0)
    if h>.45:box(x-.004,y-.006,h*.7,w+.008,.02,h*.07,'gold',bev=0)
    end()
def window(face,u,z,pl,w,h,k=0,fr='cream',on=True,aw=None,kind='win'):
    P=lambda a,b,c,e,out,t,m,bev=.01:box(u+a,pl-out-t,z+b,c,t,e,m,bev=bev) if face=='l' else box(pl+out,u+a,z+b,t,c,e,m,bev=bev)
    g=P(-w/2,0,w,h,.004,.012,('lit%d'%k) if on else 'glass',0);u_=g.data.uv_layers[0]
    for li,q in zip(g.data.polygons[0 if face=='l' else 1].loop_indices,[(0,0),(1,0),(1,1),(0,1)]):u_.data[li].uv=q
    b=.06
    for a in((-w/2-b,-b,w+2*b,b),(-w/2-b,h,w+2*b,b),(-w/2-b,0,b,h),(w/2,0,b,h)):P(*a,0,.085,fr)
    if w>.42:P(-.017,0,.034,h,.012,.03,fr,.004)
    P(-w/2,h*.52,w,.034,.012,.03,fr,.004);P(-w/2-.12,-b-.05,w+.24,.06,0,.17,fr)
    if aw:awning(face,u,z+h+.1,pl,w+.36,aw)
def awning(face,u,z,pl,w,cs,dp=.42,dr=.26):
    n=max(4,round(w/.17));a=w/n
    for i in range(n):
        c=cs[i%2];L=math.hypot(dp,dr);an=math.atan2(dr,dp);cx=u-w/2+(i+.5)*a
        if face=='l':box(cx-a/2,pl-dp/2-L/2,z-dr/2-.012,a,L,.025,c,rot=(an,0,0),bev=.004);poly(circ(a*.5,16),.025,c,(cx,pl-dp,z-dr))
        else:box(pl+dp/2-L/2,cx-a/2,z-dr/2-.012,L,a,.025,c,rot=(0,an,0),bev=.004);poly(circ(a*.5,16),.025,c,(pl+dp-.02,cx,z-dr),'r')
def door(face,u,z,pl,w,h,c,k=1):
    out=lambda q:(u,pl-q,z) if face=='l' else(pl+q,u,z)
    poly(arch(w+.22,h+.12),.06,'cream',out(0),face,[arch(w,h)]);poly(arch(w,h),.012,c,out(0),face);poly(arch(w*.52,h*.42),.02,'lit_p',(u,pl-.02,z+h*.45) if face=='l' else(pl+.02,u,z+h*.45),face);ball((u+w*.3,pl-.06,z+h*.36) if face=='l' else(pl+.06,u+w*.3,z+h*.36),.035,'brass',2)
def bookroof(x,y,z,w,d,h,c,ov=.24,pg=5):
    # 엎어 놓은 책: 표지 두 장과 벌어진 종이. 마루는 y 방향
    W=w/2+ov;L=math.hypot(W,h);an=math.atan2(h,W);D=d+2*ov
    for s in(-1,1):
        box(s*W/2+x+w/2-L/2,y-ov,z+h/2,L,D,.07,c,rot=(0,s*an,0))
        for i in range(pg):
            a2=an-.045*(i+1)-j(.012);l=L*.965;box(x+w/2+s*math.cos(a2)*l/2-l/2,y-ov+.05,z+h-.055*(i+1)-math.sin(a2)*l/2,l,D-.1,.02,'pg%d'%(i%3),rot=(0,s*a2,0),bev=0)
    cyl((x+w/2,y-ov,z+h+.03),(x+w/2,y+d+ov,z+h+.03),.075,c)
    poly([(-w/2,-.02),(w/2,-.02),(0,h-.36)],.05,'kraft',(x+w/2,y+.06,z));
def bulbs(a,b,sag,n,r=.075,cs=('blb',)):
    a,b=Ve(a),Ve(b);P=[a.lerp(b,i/40)-Ve((0,0,sag*4*(i/40)*(1-i/40))) for i in range(41)];line(P,.012,'wire')
    for i in range(n):
        t=(i+.5)/n;p=a.lerp(b,t)-Ve((0,0,sag*4*t*(1-t)));cyl(p,p-Ve((0,0,.09)),.032,'wire',10);ball(p-Ve((0,0,.09+r*.8)),r,cs[i%len(cs)],2)
def tree(x,y,z,h,c,pc='pen2'):
    pencil((x,y,z),(x,y,z+h*.62),pc,.045*h+.02,False)
    for a,b,e,r in((0,0,.8,.27),(-.17,-.06,.62,.2),(.17,.05,.66,.2),(.03,-.16,.58,.17)):ball((x+a*h,y+b*h,z+e*h),r*h,c,2,.3)
def stick(a,b,w=.07,m='dwood'):cyl(a,b,w,m,4,bev=.008,smooth=False)
def ruler(a,b,w=.62):
    a,b=Ve(a),Ve(b);d=b-a;L=d.length;o=box(0,0,0,L,w,.05,'ruler',rot=(0,0,0),bev=.008,uvo=(0,0));o.location=(a+b)/2;o.rotation_euler=(0,-math.asin(d.z/L),math.atan2(d.y,d.x));return o
def wheel(x,y,z,R,ph=.2,n=8,dp=1.0,cs=('red','teal','mus','navy','pink','cream','green','pur')):
    # 책 물레: 바퀴에 매달린 선반마다 책이 똑바로 놓인다
    for q in(0,dp):
        poly(circ(R,72),.09,'kraft_c',(x,y+q,z),'l',[circ(R-.2,72)]);poly(circ(R*.36,40),.09,'mus',(x,y+q-.01,z),'l',[circ(R*.36-.13,40)])
        for i in range(n):
            a=ph+i/n*2*math.pi;stick((x+.16*math.cos(a),y+q-.045,z+.16*math.sin(a)),(x+(R-.08)*math.cos(a),y+q-.045,z+(R-.08)*math.sin(a)),.05,'wood')
        poly(circ(.3,30),.14,'coral',(x,y+q-.04,z),'l')
    for i in range(48):
        a=i/48*2*math.pi;box(x+(R+.05)*math.cos(a)-.05,y,z+(R+.05)*math.sin(a)-.05,.1,.09,.1,'kraft',rot=(0,-a,0),bev=.006)
    cyl((x,y-.4,z),(x,y+dp+.3,z),.1,'brass');ball((x,y-.42,z),.13,'brass')
    for i in range(n):
        a=ph+i/n*2*math.pi;r=R-.12;cx,cz=x+r*math.cos(a),z+r*math.sin(a)-.32;w=.92
        for q in(.02,dp-.06):line([(cx-w/2+.05,y+q,cz),(x+r*math.cos(a),y+q,z+r*math.sin(a)),(cx+w/2-.05,y+q,cz)],.014,'brass')
        cyl((x+r*math.cos(a),y-.05,z+r*math.sin(a)),(x+r*math.cos(a),y+dp+.05,z+r*math.sin(a)),.03,'brass',12)
        box(cx-w/2,y-.03,cz-.05,w,dp+.06,.05,'wood');u=cx-w/2+.08;k=i
        while u<cx+w/2-.16:
            bw=random.uniform(.11,.19);stand(u,y+.12,cz,bw,.62,random.uniform(.5,.72),cs[k%len(cs)]);u+=bw+.012;k+=3
def crumple_cloud(x,y,z,s,m='cloud'):
    P=[(-1,0)]+[(1,0)];pts=[]
    for cx,cy,r,a0,a1 in((.75,.28,.3,-90,60),(.25,.5,.42,10,120),(-.35,.42,.36,40,170),(-.8,.25,.25,80,270)):pts+=[(s*(cx+r*math.cos(math.radians(t))),s*(cy+r*math.sin(math.radians(t)))) for t in range(a0,a1+1,14)]
    poly(pts,.08,m,(x,y,z),'l')
def camera(tgt,el,H,dist=46,lens=110,fst=.12,az=-45,foc=None):
    c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);e,a=math.radians(el),math.radians(az);d=Ve((math.cos(e)*math.cos(a),math.cos(e)*math.sin(a),math.sin(e)));o.location=Ve(tgt)+d*dist;o.rotation_euler=d.to_track_quat('Z','Y').to_euler();c.sensor_fit='VERTICAL';c.sensor_height=24;c.lens=24*dist/H;c.clip_end=400;c.dof.use_dof=True;c.dof.aperture_fstop=fst;c.dof.focus_distance=foc or dist;c.dof.aperture_blades=0;sc.camera=o
def sun(d,e,col_='#fff1dc',ang=5):
    l=bpy.data.lights.new('s','SUN');l.energy=e;l.color=lin(col_)[:3];l.angle=math.radians(ang);o=bpy.data.objects.new('s',l);o.rotation_euler=Ve(d).to_track_quat('Z','Y').to_euler();col.objects.link(o)
def point(p,e,c='#ffb765',r=.12):
    l=bpy.data.lights.new('p','POINT');l.energy=e;l.color=lin(c)[:3];l.shadow_soft_size=r;o=bpy.data.objects.new('p',l);o.location=p;col.objects.link(o)
def area(p,t,e,c,s=6):
    l=bpy.data.lights.new('a','AREA');l.energy=e;l.color=lin(c)[:3];l.size=s;o=bpy.data.objects.new('a',l);o.location=p;o.rotation_euler=(Ve(p)-Ve(t)).to_track_quat('Z','Y').to_euler();col.objects.link(o)
def world(c,s):
    w=sc.world or bpy.data.worlds.new('w');sc.world=w;w.use_nodes=True;b=next(n for n in w.node_tree.nodes if n.type=='BACKGROUND');b.inputs[0].default_value=lin(c);b.inputs[1].default_value=s
def render(out,pct,spp,expo=0,look='AgX - Medium High Contrast'):
    r=sc.render;r.engine='CYCLES';sc.cycles.device='CPU';sc.cycles.samples=spp;sc.cycles.use_adaptive_sampling=True;sc.cycles.adaptive_threshold=.03;sc.cycles.use_denoising=True;sc.cycles.denoiser='OPENIMAGEDENOISE';sc.cycles.max_bounces=5;sc.cycles.diffuse_bounces=3;sc.cycles.sample_clamp_indirect=4;sc.cycles.caustics_reflective=False
    r.resolution_x,r.resolution_y=828,1772;r.resolution_percentage=pct;r.film_transparent=True;r.image_settings.file_format='PNG';r.image_settings.color_mode='RGBA';r.image_settings.color_depth='16';sc.view_settings.view_transform='AgX';sc.view_settings.look=look;sc.view_settings.exposure=expo;r.filepath=out;bpy.ops.render.render(write_still=True)
def mats(c,win=4,blb=30):
    for k,v in c.items():mat(k,v)
    mat('kraft','#c79f70',bump=.35);mat('kraft_c','#c2976a',corr=9,bump=.3);mat('wood',img='wood',sc_=(.5,2.2),rough=.7,var=.08);mat('dwood',img='dwood',sc_=(.5,2.2),rough=.75,var=.1);mat('lead','#33323a',rough=.5);mat('brass','#c89a4a',rough=.35,metal=.8,var=.05);mat('eraser','#e98f8c');mat('gold','#e2b45c',rough=.5,metal=.3);mat('wire','#3a3034',rough=.6);mat('glass','#5d7480',rough=.2)
    mat('pages','#f3e7cf',corr=-26,bump=.1,var=.06)
    for i in range(3):mat(f'pg{i}',img=f'page{i+1}',sc_=1.6,var=.06);mat(f'wp{i}',img=f'page{i+1}',sc_=(2.5,3.5),var=.1,bump=.3);mat(f'lit{i}',img=f'win{i}',emit=win)
    mat('lit_p','#ffc46b',emit=win*1.1);mat('blb','#ffcf87',emit=blb);mat('grid',img='grid',sc_=2.2,var=.08);mat('line',img='line',sc_=2.0,var=.08);mat('ruler',img='ruler',sc_=(6,.62),rough=.5,var=.08,bump=.1)
