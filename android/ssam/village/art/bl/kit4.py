from kit3 import *
import kit3
from PIL import Image as PI
import os
EDGE='#fff4e0'
def mat(n,color,kind='paper',fib=1,bump=.55,rough=.92,edge=.6,scale=2.6,emit=0,var=.2,tr=0,metal=0,sheen=.3):
    if n in MT:return MT[n]
    m=bpy.data.materials.new(n);m.use_nodes=True;t=m.node_tree;N=t.nodes;L=t.links;b=next(x for x in N if x.type=='BSDF_PRINCIPLED');b.inputs['Roughness'].default_value=rough;b.inputs['Metallic'].default_value=metal;b.inputs['Specular IOR Level'].default_value=.18;MT[n]=m
    if emit:b.inputs['Emission Color'].default_value=lin(color);b.inputs['Emission Strength'].default_value=emit;b.inputs['Base Color'].default_value=(0,0,0,1);return m
    if metal or tr:
        b.inputs['Base Color'].default_value=lin(color);b.inputs['Transmission Weight'].default_value=tr
        if tr:b.inputs['IOR'].default_value=1.25;b.inputs['Emission Color'].default_value=lin(color);b.inputs['Emission Strength'].default_value=.18
        return m
    tc=N.new('ShaderNodeTexCoord');mp=N.new('ShaderNodeMapping');wood=kind=='wood'
    if wood:uv=N.new('ShaderNodeUVMap');L.new(uv.outputs[0],mp.inputs[0]);mp.inputs['Scale'].default_value=(1/1.1,1/3.2,1)
    else:
        oj=N.new('ShaderNodeObjectInfo');vm=N.new('ShaderNodeVectorMath');vm.operation='SCALE';L.new(oj.outputs['Random'],vm.inputs[0]);vm.inputs[3].default_value=9.;L.new(tc.outputs['Object'],mp.inputs[0]);L.new(vm.outputs[0],mp.inputs['Location']);mp.inputs['Scale'].default_value=(1/scale,)*3 # OBJ_UV
    i=N.new('ShaderNodeTexImage');i.image=bpy.data.images.load(f"/tmp/w/bl/t/{'grain' if wood else 'fiber'}.png",check_existing=True);i.image.colorspace_settings.name='Non-Color';L.new(mp.outputs[0],i.inputs[0])
    if not wood:i.projection='BOX';i.projection_blend=.25
    # 색: 결을 따라 밝고 어두운 곳, 큰 얼룩
    r=N.new('ShaderNodeMapRange');r.inputs[1].default_value=.15;r.inputs[2].default_value=.85;r.inputs[3].default_value=1-var*fib*1.5;r.inputs[4].default_value=1+var*fib*1.15;L.new(i.outputs[0],r.inputs[0])
    g2=N.new('ShaderNodeNewGeometry');no=N.new('ShaderNodeTexNoise');no.inputs['Scale'].default_value=.9;no.inputs['Detail'].default_value=5;L.new(g2.outputs['Position'],no.inputs['Vector']);r2=N.new('ShaderNodeMapRange');r2.inputs[1].default_value=.3;r2.inputs[2].default_value=.7;r2.inputs[3].default_value=.84;r2.inputs[4].default_value=1.12;L.new(no.outputs[0],r2.inputs[0])
    mu=N.new('ShaderNodeMath');mu.operation='MULTIPLY';L.new(r.outputs[0],mu.inputs[0]);L.new(r2.outputs[0],mu.inputs[1])
    oi=N.new('ShaderNodeObjectInfo');r3=N.new('ShaderNodeMapRange');r3.inputs[3].default_value=.86 if wood else .93;r3.inputs[4].default_value=1.12 if wood else 1.06;L.new(oi.outputs['Random'],r3.inputs[0]);mu2=N.new('ShaderNodeMath');mu2.operation='MULTIPLY';L.new(mu.outputs[0],mu2.inputs[0]);L.new(r3.outputs[0],mu2.inputs[1])
    h=N.new('ShaderNodeHueSaturation');h.inputs['Color'].default_value=lin(color);L.new(mu2.outputs[0],h.inputs['Value'])
    # 오린 가장자리: 속종이가 하얗게 보인다
    bv=N.new('ShaderNodeBevel');bv.samples=4;bv.inputs[0].default_value=.035;ge=N.new('ShaderNodeNewGeometry');dt=N.new('ShaderNodeVectorMath');dt.operation='DOT_PRODUCT';L.new(bv.outputs[0],dt.inputs[0]);L.new(ge.outputs['True Normal'],dt.inputs[1]);r4=N.new('ShaderNodeMapRange');r4.inputs[1].default_value=.995;r4.inputs[2].default_value=.86;r4.inputs[3].default_value=0;r4.inputs[4].default_value=edge;L.new(dt.outputs['Value'],r4.inputs[0])
    mx=N.new('ShaderNodeMix');mx.data_type='RGBA';L.new(r4.outputs[0],mx.inputs[0]);L.new(h.outputs[0],mx.inputs[6]);c=[v*.45+w*.55 for v,w in zip(lin(color),lin(EDGE if not wood else '#e9c795'))];mx.inputs[7].default_value=(*c[:3],1);L.new(mx.outputs[2],b.inputs['Base Color'])
    bp=N.new('ShaderNodeBump');bp.inputs['Strength'].default_value=bump;bp.inputs['Distance'].default_value=.035;L.new(i.outputs[0],bp.inputs['Height']);L.new(bp.outputs[0],b.inputs['Normal']);b.inputs['Sheen Weight'].default_value=sheen;b.inputs['Sheen Roughness'].default_value=.5
    return m
mat3=kit3.mat
kit3.mat=mat
def base(c,win=1.5,blb=8,warm='#ffa62e'):
    for k,v in c.items():mat(k,v)
    for k,v in dict(wood='#c98f55',dwood='#87522f',pale='#e3b479').items():mat(k,v,'wood',var=.26,edge=.35,bump=.6,rough=.8,sheen=0)
    mat('brass','#d9a441',metal=.9,rough=.3);mat('wire','#5a4030',fib=.3);mat('lit_p',warm,emit=win);mat('blb',warm,emit=blb);mat('fz','#ffe9c8',fib=0,bump=0,edge=0)
    for i in range(3):MT['lit%d'%i]=MT['lit_p']
def sheet(f,nu,nv,m,t=.035,smooth=True):
    v=[f(i/nu,k/nv) for i in range(nu+1) for k in range(nv+1)];fa=[(i*(nv+1)+k,(i+1)*(nv+1)+k,(i+1)*(nv+1)+k+1,i*(nv+1)+k+1) for i in range(nu) for k in range(nv)];me=bpy.data.meshes.new('sh');me.from_pydata(v,[],fa);me.uv_layers.new(name='UVMap');me.validate();o=bpy.data.objects.new('sh',me);finish(o,m,0,smooth);s=o.modifiers.new('s','SOLIDIFY');s.thickness=t;s.offset=0;o['ed']=1;return o
def leaf(p,az,el,L,W,m,bend=.6,tw=0,fold=.25,tip=.8,t=.035):
    # p 에서 az 방향, el 각도로 뻗어 휘는 잎. 가운데가 살짝 접힌다
    P=[Ve(p)];n=14;e=math.radians(el);a=math.radians(az)
    for i in range(n):ee=e-bend*(i/n)*1.6;P.append(P[-1]+Ve((math.cos(ee)*math.cos(a),math.cos(ee)*math.sin(a),math.sin(ee)))*L/n)
    S=Ve((-math.sin(a+tw),math.cos(a+tw),0))
    def f(u,v):
        i=min(n,int(round(u*n)));q=(math.sin(math.pi*min(1,u)**tip))**.75*W/2+.004;s=(v-.5)*2;d=P[min(n,i+1)]-P[max(0,i-1)];nn=S.cross(d).normalized();return P[i]+S*s*q+nn*(-abs(s)**1.3*q*fold)
    return sheet(f,n,8,m,t)
def rivet(p,r=.05,n=(0,-1,0)):ball(p,r,'brass',2)
def dia(p,s,face='l',m='brass'):
    k=[(0,-s*1.25),(s,0),(0,s*1.25),(-s,0)];poly(k,.07,m,p,face,[[(a*.55,b*.55) for a,b in k]],bev=.014)
def figure(n,x,y,z,h,az=0,emi=.3):
    im=bpy.data.images.load(f'/tmp/w/bl/t/{n}.png',check_existing=True);w=h*im.size[0]/im.size[1];me=bpy.data.meshes.new('f');me.from_pydata([(-w/2,0,0),(w/2,0,0),(w/2,0,h),(-w/2,0,h)],[],[(0,1,2,3)]);u=me.uv_layers.new(name='UVMap')
    for l,q in zip(range(4),((0,0),(1,0),(1,1),(0,1))):u.data[l].uv=q
    m=bpy.data.materials.new('fig');m.use_nodes=True;N=m.node_tree.nodes;L=m.node_tree.links;b=next(k for k in N if k.type=='BSDF_PRINCIPLED');i=N.new('ShaderNodeTexImage');i.image=im;L.new(i.outputs[0],b.inputs['Base Color']);L.new(i.outputs[1],b.inputs['Alpha']);L.new(i.outputs[0],b.inputs['Emission Color']);b.inputs['Emission Strength'].default_value=emi;b.inputs['Roughness'].default_value=1;b.inputs['Specular IOR Level'].default_value=0
    o=bpy.data.objects.new('f',me);o.location=(x,y,z);o.rotation_euler=(0,0,math.radians(az));me.materials.append(m);col.objects.link(o);return o
def ru_pio(x1=-1.45,x2=1.35,h=2.75,emi=.42,z=0):
    figure('ru',x1,-.25,z-.02,h,0,emi);H=h*1.12;figure('pio',x2,-.15,z+.06,H,0,emi);w=H*963/1406;X=x2-w*.5+w*.245;cyl((X,-.15,z-.0),(X,-.15,z+.07),.17,'brass',28,.12);cyl((X,-.15,z+.05),(X,-.15,z+.14),.022,'brass',10)
def deck(z=0,w=11,d=2.3,arch_=True,m='pale',m2='wood',curve=.012,mark=True):
    n=int(w/.34);Z=lambda x:z-curve*x*x
    for i in range(n):
        x=-w/2+i*.34;box(x,-d/2+j(.02),Z(x+.17)-.09,.325,d,.09,m,rot=(j(.006),math.atan(2*curve*(x+.17)),0),bev=.012)
    for i in range(22):
        x=-w/2+i*w/22;box(x,-d/2-.1,Z(x+w/44)-.36,w/22+.01,.13,.3,m2,rot=(0,math.atan(2*curve*(x+w/44)),0),bev=.02)
    P=[-4.6,-1.75,1.75,4.6]
    for x in P:
        box(x-.17,-d/2-.17,Z(x)-7,.34,.26,6.9,m2,bev=.03);box(x-.24,-d/2-.21,Z(x)-.62,.48,.32,.56,m2,bev=.03);rivet((x,-d/2-.22,Z(x)-.22),.055);box(x-.15,d/2-.2,Z(x)-7,.3,.26,6.8,m2,bev=.03)
    for x in(-3.2,0,3.2):rivet((x,-d/2-.11,Z(x)-.2),.045)
    if arch_:
        for a,b in zip(P,P[1:]):
            W=b-a-.34;h=W*.42;c=(a+b)/2;o=[(-W/2,0),(W/2,0),(W/2,-h-.7)]+[((W/2-.0)*math.cos(t),-h-.7+h*1.0*math.sin(t)+.35*math.sin(t)) for t in[k/20*math.pi for k in range(1,20)]]+[(-W/2,-h-.7)];poly(o,.16,m2,(c,-d/2+.02,Z(c)-.36),'l',bev=.02)
def pole(x,y,z,h,m='dwood'):
    cyl((x,y,z),(x,y,z+h),.1,m,8,.085,bev=.01,smooth=False);box(x-.42,y-.05,z+h-.3,.84,.1,.1,m);cyl((x,y,z+h),(x,y,z+h+.12),.05,'brass',10)
def lamps(a,b,sag,n,s=1,cap='brass'):
    a,b=Ve(a),Ve(b);P=[a.lerp(b,i/40)-Ve((0,0,sag*4*(i/40)*(1-i/40))) for i in range(41)];line(P,.018*s,'wire')
    for i in range(n):
        t=(i+.5)/n;p=a.lerp(b,t)-Ve((0,0,sag*4*t*(1-t)));cyl(p,p-Ve((0,0,.14*s)),.03*s,'wire',8);cyl(p-Ve((0,0,.26*s)),p-Ve((0,0,.13*s)),.13*s,cap,16,.05*s);ball(p-Ve((0,0,.36*s)),.125*s,'blb',2,sq=(1,1,1.25))
def bunt(a,b,sag,n,cs,s=.3):
    a,b=Ve(a),Ve(b);f=lambda t:a.lerp(b,t)-Ve((0,0,sag*4*t*(1-t)));line([f(i/40) for i in range(41)],.014,'wire')
    for i in range(n):p=f((i+.5)/n);poly([(-s/2,0),(s/2,0),(0,-s*1.15)],.02,cs[i%len(cs)],(p.x,p.y,p.z),'l',bev=.004)
def hut(x,y,z,w,d,h,wall,roof,rz=-38,kind='gable',rh=None,win=2,s=1):
    group(x,y,z,rz,0,0,s);box(-w/2,-d/2,-2,w,d,h+2,wall,bev=.03);rh=rh or w*.42
    for f,W in(('l',w),('r',d)):
        n=max(1,int(W/.62));fl=max(1,int(h/.95))
        for i in range(n):
            for k in range(fl):
                if random.random()<.8:u=-W/2+(i+.5)*W/n;window(f,u,.25+k*.95,(-d/2 if f=='l' else w/2),.24,.42,0,wall)
    if kind=='gable':
        W=w/2+.2;L=math.hypot(W,rh);an=math.atan2(rh,W)
        for q in(-1,1):box(q*W/2-L/2,-d/2-.18,h+rh/2,L,d+.36,.07,roof,rot=(0,q*an,0))
        poly([(-w/2,0),(w/2,0),(0,rh-.1)],.05,wall,(0,-d/2+.02,h),'l')
    elif kind=='hip':cone4(0,0,h,w/2+.22,rh,roof)
    elif kind=='flat':box(-w/2-.1,-d/2-.1,h,w+.2,d+.2,.12,roof);
    elif kind=='dome':ball((0,0,h),w*.5,roof,3,sq=(1,1,1.05));cyl((0,0,h-.05),(0,0,h+.07),w*.56,wall,40)
    end()
def cone4(x,y,z,r,h,m,n=4,ph=math.pi/4,k=1.41421):cyl((x,y,z),(x,y,z+h),r*k,m,n,.02,bev=.02,smooth=False)if ph==0 else _c4(x,y,z,r,h,m,k)
def _c4(x,y,z,r,h,m,k):
    group(x,y,z,45);cyl((0,0,0),(0,0,h),r*k,m,4,.02,bev=.02,smooth=False);end()
def hill(x,y,z,r,m,sq=(1,.8,.7),cr=.16,sub=3):return ball((x,y,z),r,m,sub,cr,sq)
def bush(x,y,z,s,m,n=5):
    for i in range(n):a=i/n*6.28;ball((x+.55*s*math.cos(a),y+.4*s*math.sin(a),z+.25*s+j(.1*s)),.48*s,m,2,.2)
    ball((x,y,z+.55*s),.55*s,m,2,.2)
def aqueduct(x0,y,z,n,w,h,m,d=.7):
    for i in range(n):
        W=w;t=.18*w;r=(W-t)/2;o=[(0,-6),(t/2,-6),(t/2,h-r-.25)]+[(W/2-r*math.cos(a),h-r-.25+r*math.sin(a)) for a in[k/16*math.pi for k in range(1,16)]]+[(W-t/2,h-r-.25),(W-t/2,-6),(W,-6),(W,h),(0,h)];poly(o,d,m,(x0+i*w,y,z),'l',bev=.02)
    box(x0-.05,y-d/2-.35,z+h,n*w+.1,d+.1,.14,m)
def petals(x,y,z,r0,r1,h,m,rows=4,n=16,L=1.0,scal=True):
    # 꽃잎 기와를 겹친 둥근 지붕
    ms=m if isinstance(m,(list,tuple)) else[m];cyl((x,y,z),(x,y,z+h),r0*.97,ms[0],40,r1*.9,bev=0)
    for k in range(rows):
        t=k/rows;R=r0+(r1-r0)*t;Z=z+h*t;sl=math.atan2(h,r0-r1);nn=max(6,int(n*(R/r0)**.8));l=math.hypot(h,r0-r1)/rows*1.5
        for i in range(nn):
            a=(i+.5*(k%2))/nn*2*math.pi;W=2*math.pi*R/nn*1.16;c,s=math.cos(a),math.sin(a);T=Ve((-s,c,0));D=Ve((c*math.cos(sl),s*math.cos(sl),-math.sin(sl)));O=Ve((c*math.sin(sl),s*math.sin(sl),math.cos(sl)));B=Ve((x+(R)*c,y+(R)*s,Z))-D*(l*.72)
            def f(u,v,B=B,T=T,D=D,O=O,W=W,l=l):
                q=(v-.5)*2;w=W/2*(1 if u<.55 else math.sqrt(max(0,1-((u-.55)/.45)**2))+.02);return B+D*(u*l)+T*(q*w)+O*(.05+.07*u-.05*q*q)
            sheet(f,9,6,ms[(i+k)%len(ms)],.03)
def around(cx,cy,R,z,rz,fn):
    a=math.radians(rz);group(cx+R*math.sin(a),cy-R*math.cos(a),z,rz);fn();end()
FZL=1
def fuzz(near=2.5,far=9,dens=26,keep=16000,dep=lambda c:c.y,low=-1.5):
    # 오린 자리에 남은 잔털
    dg=bpy.context.evaluated_depsgraph_get();S=[]
    for o in list(col.objects):
        if o.type!='MESH' or not o.data.materials or o.data.materials[0].name.split('.')[0] in('brass','lit_p','blb','wire','fig','glass','wood','dwood','pale'):continue
        M=o.matrix_world;c=M@Ve((0,0,0))
        if not(-4<dep(c)<far) or c.z<low:continue
        ev=o.evaluated_get(dg);me=ev.to_mesh();
        ef={}
        for p in me.polygons:
            for k in p.edge_keys:ef.setdefault(k,[]).append(p.normal)
        for (a,b),ns in ef.items():
            if len(ns)==2 and ns[0].dot(ns[1])<.93:
                A,B=M@me.vertices[a].co,M@me.vertices[b].co;L=(B-A).length;n=((M.to_3x3()@(ns[0]+ns[1]))).normalized();k=L*dens*(1 if dep(c)<near else .5)
                for _ in range(int(k)+(random.random()<k%1)):S.append((A.lerp(B,random.random()),n))
        ev.to_mesh_clear()
    random.shuffle(S);S=S[:keep];cu=bpy.data.curves.new('fz','CURVE');cu.dimensions='3D';cu.bevel_depth=.0028;cu.bevel_resolution=0
    for p,n in S:
        l=FZL*random.uniform(.025,.075)*(1 if random.random()<.93 else 1.6);q=Ve((j(1),j(1),j(1)));s=cu.splines.new('POLY');s.points.add(3);d=(n+q*.8).normalized();c=Ve((j(1),j(1),j(1)))*.5
        for i in range(4):d=(d+c*.45).normalized() if i else d;p=p+d*l/3 if i else p;s.points[i].co=(*p,1)
    o=bpy.data.objects.new('fz',cu);cu.materials.append(MT['fz']);col.objects.link(o);print('fuzz',len(S))
def cam(z=2.05,el=9,H=13.8,D=26,A=.74,x=0):
    sens=A*20 ;c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);e=math.radians(el);d=Ve((0,-math.cos(e),math.sin(e)));o.location=Ve((x,0,z))+d*D;o.rotation_euler=d.to_track_quat('Z','Y').to_euler();c.sensor_fit='VERTICAL';c.sensor_height=60;c.lens=60*D/H;c.clip_end=400;c.dof.use_dof=True;c.dof.aperture_fstop=c.lens/1000/A;c.dof.focus_distance=D+.35;sc.camera=o;print('fstop',c.dof.aperture_fstop)
def out(n,pct,spp,expo=0):render(f'/tmp/w/bl/v_{n}.png',pct,spp,expo,'AgX - Punchy')

def crystal(x,y,z,h,r,m,tx=0,ty=0,n=6):
    group(x,y,z,random.uniform(0,60),tx,ty);cyl((0,0,0),(0,0,h*.72),r*.8,m,n,r,bev=.02,smooth=False);cyl((0,0,h*.72),(0,0,h),r,m,n,.02,bev=.015,smooth=False);end()
def balloon(x,y,z,R,cs,bas=True):
    n=12
    for i in range(n):
        def f(u,v,i=i):
            p=u*math.pi*.9+.02;q=(i+v)/n*2*math.pi;b=1+.05*math.sin(v*math.pi);rr=R*math.sin(p)*b*(1 if p<math.pi*.5 else (1-.12*(p-math.pi/2)));return Ve((x+rr*math.cos(q),y+rr*math.sin(q),z+R*1.12*math.cos(p)*(1 if p<math.pi/2 else 1.28)))
        sheet(f,14,5,cs[i%len(cs)],.03)
    zb=z-R*2.05
    if bas:
        for a in(.8,2.4,3.9,5.5):line([(x+.42*R*math.cos(a),y+.42*R*math.sin(a),z-R*1.22),(x+.22*R*math.cos(a),y+.22*R*math.sin(a),zb+.1)],.014,'wire')
        cyl((x,y,zb-.3*R),(x,y,zb+.08),.2*R,'wood',20,.27*R,bev=.015);cyl((x,y,zb+.04),(x,y,zb+.11),.3*R,'dwood',20)
def shroom(x,y,z,h,R,cap,stem,dots=None,win_=True,lean=0,door_=False):
    group(x,y,z,0,0,lean);S=R*.42
    def st(u,v):a=v*2*math.pi;q=S*(1.12-.5*u+.42*u*u);return Ve((q*math.cos(a),q*math.sin(a),-1.5+(h+1.5)*u))
    sheet(st,12,36,stem,.03)
    def cp(u,v):
        a=v*2*math.pi;t=u*1.62;return Ve((R*math.sin(t)*math.cos(a)*(1+.03*math.sin(a*7)),R*math.sin(t)*math.sin(a)*(1+.03*math.sin(a*7)),h+R*.74*math.cos(t)-.02))
    sheet(cp,14,48,cap,.05);cyl((0,0,h-.06),(0,0,h),R*.95,'gill',48,bev=0)
    for i in range(44):a=i/44*2*math.pi;box(R*.35*math.cos(a)-0,R*.35*math.sin(a)-.01,h-.16,R*.58,.02,.13,'gill',rot=(0,0,a),bev=0) if 0 else line([(S*.9*math.cos(a),S*.9*math.sin(a),h-.1),(R*.93*math.cos(a),R*.93*math.sin(a),h-.08)],.016,'gill2')
    if dots:
        for i in range(11):
            t=random.uniform(.25,1.3);a=random.uniform(3.3,6.1);p=Ve((R*math.sin(t)*math.cos(a),R*math.sin(t)*math.sin(a),h+R*.74*math.cos(t)));ball(p,random.uniform(.07,.17)*R,dots,2,.1,(1,1,.55))
    if win_:
        for rz,zz in((-28,h*.62),(25,h*.42)):around(0,0,S*1.02,zz,rz,lambda:(poly(arch(.36,.62),.09,'cream',(0,.0,0),'l',[arch(.25,.5)]),poly(arch(.25,.5),.05,'lit_p',(0,-.02,.05)),box(-.015,-.06,.05,.03,.04,.48,'dwood')))
    if door_:around(0,0,S*1.12,0.02,38,lambda:door('l',0,0,0,.52,.95,'wood'))
    end()
def gear(x,y,z,R,m,n=16,sp=6,ph=0,t=.18,hub='brass'):
    poly(circ(R,64),t,m,(x,y,z),'l',[circ(R*.74,64)]);poly(circ(R*.26,32),t*1.3,m,(x,y-.02,z),'l')
    for i in range(n):a=ph+i/n*2*math.pi;b=R*.2;box(x+(R+b*.35)*math.cos(a)-b*.6,y-t,z+(R+b*.35)*math.sin(a)-b*.42,b*1.2,t,b*.84,m,rot=(0,-a,0),bev=.02)
    for i in range(sp):a=ph+i/sp*2*math.pi;stick((x+R*.2*math.cos(a),y-t/2,z+R*.2*math.sin(a)),(x+R*.78*math.cos(a),y-t/2,z+R*.78*math.sin(a)),R*.075,m)
    cyl((x,y-t*1.5,z),(x,y+.3,z),R*.11,hub,24)
def puff(x,y,z,s,m='cloud',n=6):
    for i in range(n):t=i/(n-1)-.5;ball((x+t*2.4*s,y+j(.25*s),z+.35*s*math.cos(t*3)+j(.1*s)),s*(.62-.5*abs(t)),m,3,.07,(1,.8,.82))
def star(x,y,z,s,m='brass',hang=None,face='l'):
    poly([((s if i%2==0 else s*.42)*math.sin(i*math.pi/4),(s if i%2==0 else s*.42)*math.cos(i*math.pi/4)) for i in range(8)],.05,m,(x,y,z),face)
    if hang:line([(x,y-.02,z+s),(x,y-.02,z+hang)],.01,'wire')
def tower(x,y,z,r,h,wall,roof,rh=1.3,wins=((-30,.6),(25,.45),(-5,.8)),n=40,ov=.3,pet=True):
    cyl((x,y,z),(x,y,z+h),r,wall,n,r*.92,bev=.03)
    for rz,t in wins:around(x,y,r*(1-.08*t),z+h*t,rz,lambda:(poly(arch(.4,.72),.09,'trim',(0,.0,0),'l',[arch(.27,.58)]),poly(arch(.27,.58),.05,'lit_p',(0,-.02,.05)),box(-.015,-.07,.05,.03,.04,.55,'dwood')))
    cyl((x,y,z+h-.06),(x,y,z+h+.08),r*1.12,'trim',n,bev=.02)
    if pet:petals(x,y,z+h+.05,r+ov,.05,rh,roof,4,12)
    else:cyl((x,y,z+h+.08),(x,y,z+h+rh),r+ov,roof if isinstance(roof,str) else roof[0],n,.03,bev=.02)
    ball((x,y,z+h+rh+.05),.09,'brass',2)
def fronds(ms,s=1,z=-3.4,y=-4.2,sp=True):
    for x,az,el,L,k in((-3.15,80,76,2.7,0),(-3.45,52,58,2.2,1),(-2.75,125,60,1.9,2),(3.15,100,75,2.8,1),(3.5,135,57,2.2,0),(2.8,62,62,1.8,2)):leaf((x,y+j(.2),z),az,el,L*s,.95*s,ms[k%len(ms)],.65)
def berries(m,xs=((-2.4,2.6),(-2.85,3.4),(2.55,2.9),(2.95,3.6)),z=-3.4,r=.12):
    for x,h in xs:line([(x+.1*math.sin(i/3),-4.0,z+h*i/8) for i in range(9)],.022,'dwood');ball((x+.1*math.sin(8/3),-4.0,z+h),r,m,2)
import numpy as np
_l=np.load('/tmp/w/bl/lut.npz');_n=17
def inv(rgb,expo):
    # 화면에 이 색으로 나오게 하는 빛의 세기를 거꾸로 찾는다
    O=_l['out'].reshape(_n,_n,_n,3);g=np.linspace(0,1,_n);t=np.array(rgb)
    def F(p):
        p=np.clip(p,0,.9999)*(_n-1);i=p.astype(int);f=p-i;r=0
        for a in(0,1):
            for b in(0,1):
                for c in(0,1):r=r+O[i[0]+a,i[1]+b,i[2]+c]*((f[0] if a else 1-f[0])*(f[1] if b else 1-f[1])*(f[2] if c else 1-f[2]))
        return r
    from scipy.optimize import minimize
    k=np.argmin(((_l['out']-t)**2).sum(1));p0=(_l['lin'][k]/6)**(1/2.2);s=minimize(lambda p:((F(p)-t)**2).sum()+1e-6*(p**2).sum(),p0,method='Nelder-Mead',options=dict(maxiter=400));p=np.clip(s.x,0,1);return p**2.2*6/2**expo
def sky(c0,c1,c2,expo):
    H=lambda s:np.array([int(s[i:i+2],16)/255 for i in(1,3,5)]);im=bpy.data.images.new('sky',4,64,float_buffer=True);im.colorspace_settings.name='Non-Color';px=[]
    for y in range(64):
        t=1-y/63;c=H(c0)*(1-t/.3)+H(c1)*t/.3 if t<.3 else H(c1)*(1-min(1,(t-.3)/.3))+H(c2)*min(1,(t-.3)/.3);px+=[*inv(c,expo),1]*4
    im.pixels=px;m=bpy.data.materials.new('sky');m.use_nodes=True;N=m.node_tree.nodes;L=m.node_tree.links;[N.remove(x) for x in list(N)];tc=N.new('ShaderNodeTexCoord');t=N.new('ShaderNodeTexImage');t.image=im;t.extension='EXTEND';e=N.new('ShaderNodeEmission');o=N.new('ShaderNodeOutputMaterial');L.new(tc.outputs['Window'],t.inputs[0]);L.new(t.outputs[0],e.inputs[0]);L.new(e.outputs[0],o.inputs[0])
    b=box(-120,70,-60,240,.1,160,'fz',bev=0);b.data.materials.clear();b.data.materials.append(m)
    for a in('visible_diffuse','visible_glossy','visible_transmission','visible_shadow','visible_volume_scatter'):setattr(b,a,a=='visible_transmission')
def mimg(n,img,sc_,color='#ffffff',edge=.5,**k):
    m=mat(n,color,edge=edge,**k);N=m.node_tree.nodes;L=m.node_tree.links;h=next(x for x in N if x.type=='HUE_SAT');uv=N.new('ShaderNodeUVMap');mp=N.new('ShaderNodeMapping');sc2=sc_ if isinstance(sc_,tuple) else(sc_,sc_);mp.inputs['Scale'].default_value=(1/sc2[0],1/sc2[1],1);L.new(uv.outputs[0],mp.inputs[0]);i=N.new('ShaderNodeTexImage');i.image=bpy.data.images.load(f'/tmp/w/bl/t/{img}.png',check_existing=True);L.new(mp.outputs[0],i.inputs[0]);L.new(i.outputs[0],h.inputs['Color']);return m
def craft(c,win=1.35,blb=8,warm='#ffa62e'):
    # 공부 재료로 만든 모형 재질 한 벌
    base(c,win,blb,warm)
    for i in range(3):
        del MT['lit%d'%i];mat3('lit%d'%i,img='win%d'%i,emit=win*1.15);mimg('pg%d'%i,'page%d'%(i+1),1.6,var=.1);mimg('wp%d'%i,'page%d'%(i+1),(2.5,3.5),var=.16,bump=.7)
    mimg('grid','grid',2.2,var=.12);mimg('line','line',2.0,var=.12);mimg('ruler','ruler',(6,.62),fib=.4,bump=.15);mat('kraft','#c79f70');mat('kraft_c','#b98f5e',bump=.8);mat('lead','#33323a',fib=.3);mat('eraser','#e98f8c',fib=.5,bump=.2);mat('gold','#e2b45c',fib=.3);mat('glass','#5d7480',fib=.2);mat('pages','#f3e7cf',fib=.7)
def cam2(tgt,el,H,D,A,az=-45,foc=0):
    c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);e,a=math.radians(el),math.radians(az);d=Ve((math.cos(e)*math.cos(a),math.cos(e)*math.sin(a),math.sin(e)));o.location=Ve(tgt)+d*D;o.rotation_euler=d.to_track_quat('Z','Y').to_euler();c.sensor_fit='VERTICAL';c.sensor_height=60;c.lens=60*D/H;c.clip_end=500;c.dof.use_dof=True;c.dof.aperture_fstop=c.lens/1000/A;c.dof.focus_distance=D+foc;sc.camera=o
def out2(n,c,pct,spp,expo=0,rz=0):
    expo+=.38;group(0,0,0,rz);sky(*c,expo);end();render(os.environ.get('OUTP',f'/tmp/w/bl/v_{n}.png'),pct,spp,expo,'AgX - Punchy')
def out(n,pct,spp,expo=0):
    sys.path.insert(0,'/tmp/w/bl');from vt import T;expo+=.38;sky(*T[n][:3],expo);render(f'/tmp/w/bl/v_{n}.png',pct,spp,expo,'AgX - Punchy')
