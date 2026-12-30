# 게임 조각을 종이 모형으로 다시 짓고, 게임과 같은 각도에서 색·깊이·색칠 자리를 찍는다
import sys,json,os,math,random,zlib
sys.path.insert(0,'/tmp/w/bl')
from kit4 import *
import kit4,numpy as np,OpenEXR
PPU=int(os.environ.get('PPU','72'));OUT=os.environ.get('OUTD','/tmp/w/bake/o');os.makedirs(OUT,exist_ok=True)
D=json.load(open('/tmp/w/bake/list.json'))
exec(open('/tmp/w/bake/lumi.py').read())
C=Matrix(((1,0,0,0),(0,0,-1,0),(0,1,0,0),(0,0,0,1)))
def aov(m,v):
    N=m.node_tree.nodes;o=N.new('ShaderNodeOutputAOV');o.aov_name='mask';o.inputs[0].default_value=(*v,0,1)
def setup():
    random.seed(7);MT.clear()
    for o in list(bpy.data.objects):bpy.data.objects.remove(o)
    for b in(bpy.data.meshes,bpy.data.curves,bpy.data.materials,bpy.data.cameras,bpy.data.lights):
        for x in list(b):b.remove(x)
    G[0]=None
    LAMPS.clear()
    craft(dict(A='#efe6da',E='#ece2d6',coral='#cf5f45',red='#a93f30',pink='#d99a88',cream='#ecd6b0',white='#f1e4cb',mus='#d59a35',teal='#2f7d7c',navy='#2f4a62',mint='#9dbfa9',plum='#6a3a4c',leaf='#7c9a45',leaf2='#a5b254',green='#47754e',brown='#855638',stone='#b8aa92',stone2='#94866f',sand='#d9b67c',soil='#74492f',ink='#2f3448',cloud='#f4ead6',trim='#f0dfbf',gill='#d9b48a',gill2='#a97e5f',pen1='#d99a32',pen2='#c4553f',pen3='#2f7d7c',steel='#8d97a3',ltblue='#a9cdd4',tin='#8f9a98',rust='#a5623c'),win=2.6,blb=9)
    for k,m in list(MT.items()):
        if k in('brass','lit0','lit1','lit2','lit_p','blb','fz','glass','wire'):continue
        if k in('tin','rust','steel'):wear(m,.8,.55,.35,(.28,.6),'#9a5a35',.55,.5);flute(m,22,1 if k!='steel' else 0,.7)
        elif k in('wood','dwood','pale'):wear(m,.85,.35,.22,(.6,.9),'#e0b985')
        elif k in('pages','pg0','pg1','pg2','line','grid'):wear(m,.7,.15,.12,(.8,.95),'#d8c09a')
        else:wear(m)
    flute(MT['kraft_c'],30,0,.8)
    MT['lit_p'].node_tree.nodes['Principled BSDF'].inputs['Emission Strength'].default_value=1.5;MT['lit_p'].node_tree.nodes['Principled BSDF'].inputs['Emission Color'].default_value=lin('#ff9f38')
    mat('sea','#5fbdbb',bump=.7,rough=.2,edge=0,var=.12,scale=4,sheen=0);mat('glowg','#8affb4',emit=1.6)
    aov(MT['A'],(1,0));aov(MT['E'],(0,1))
    for k in('lit0','lit1','lit2','lit_p','blb','glowg'):aov(MT[k],(1,1))
P=dict(zip('or co pk te gr bl ye cr wh nv wa wi'.split(),'#f0862f #ee644a #f39ab0 #35b5a8 #2f9a68 #4467d0 #f7c83c #fff0d2 #fffdf6 #262b58 #8fe3da #8a2f52'.split()))
FIX={P['or']:'A',P['co']:'E',P['pk']:'pink',P['te']:'teal',P['gr']:'green',P['bl']:'navy',P['ye']:'mus',P['cr']:'cream',P['wh']:'white',P['nv']:'ink',P['wa']:'sea',P['wi']:'dwood','#58b45e':'leaf','#7cc46a':'leaf','#7dbb6c':'leaf','#a2664a':'wood','#7ff0b0':'glowg','#dffaff':'ltblue','#ffe9a0':'blb','#9fe8e0':'sea','#3fb7c9':'sea','#35a5b0':'sea','#9fdce0':'sea','#ffe7b8':'sand','#f7dca6':'sand','#f3d9a2':'sand'}
NEAR=dict(coral='#df7159',red='#c94a3c',pink='#efb3a6',cream='#f3e2c2',mus='#e8b456',teal='#4c9693',navy='#41607a',mint='#bcd6c4',plum='#7d4a5c',leaf='#8fae5c',green='#5f8f62',wood='#c98f55',dwood='#87522f',stone='#cfc3ae',stone2='#b3a48e',sand='#e8cc9c',soil='#8a5a42',ink='#3f4560',steel='#a9b4c4',ltblue='#bfe0e8',brown='#9a6a48')
def cm(c):
    if c in FIX:return FIX[c]
    h=lambda s:[int(s[i:i+2],16) for i in(1,3,5)];a=h(c);return min(NEAR,key=lambda k:sum((x-y)**2*w for x,y,w in zip(a,h(NEAR[k]),(3,5.5,2))))
def frame_(M):
    e=bpy.data.objects.new('g',None);col.objects.link(e);e.matrix_world=M;G[0]=e
def torus(R,r,arc_,m):
    n=max(8,int(40*arc_/6.283));k=10
    def f(u,v):a=u*arc_;b=v*2*math.pi;q=R+r*math.cos(b);return Ve((q*math.cos(a),-r*math.sin(b),q*math.sin(a)))
    sheet(f,n,k,m,.004)
def domer(r,h,ms,rows=4,n=14,z0=0):
    for q in range(rows):
        t0=q/rows*1.38;Rr=r*math.cos(t0);nn=max(6,int(n*math.cos(t0)**.8))
        for i in range(nn):
            a=(i+.5*(q%2))/nn*2*math.pi;w=2*math.pi*Rr/nn*1.2
            def f(u,v,t0=t0,a=a,w=w):
                t=min(1.5,t0+.44-u*.6);e=(v-.5)*2;ww=w/2*(1 if u<.5 else math.sqrt(max(0,1-((u-.5)/.5)**2))+.03);rr=r*math.cos(t)+.05*u*r+.012;b=a+e*ww/max(.25*r,rr)*(1 if t<1.2 else .8);return Ve((rr*math.cos(b),rr*math.sin(b),z0+h*math.sin(t)+.03*u))
            sheet(f,8,5,ms[(i+q)%len(ms)],.022)
    ball((0,0,z0+h*.96),r*.16,ms[0],2)
def litw(x,y0,w,h,key):
    g=poly(arch(w,h),.03,'lit%d'%(zlib.crc32((key+str(round(x+y0,2))).encode())%3),(x,0,y0));U=g.data.uv_layers[0]
    for l in g.data.loops:v=g.data.vertices[l.vertex_index].co;U.data[l.index].uv=(v.x/w+.5,v.y/h)
def wallbox(w,d,h,f,c,key):
    q=zlib.crc32((key+str(round(w,2))).encode());box(-w/2,-d/2,-h/2,w,d,h,[f,c,'kraft_c'],mi=[0,1,1,1,2,1],bev=.012)
    for x,y in((-w/2,-d/2),(w/2,-d/2),(w/2,d/2)):box(x-.025,y-.025,-h/2+.002,.05,.05,h-.004,'dwood',rot=(0,0,j(.03)),bev=.008)
    box(-w/2-.02,-d/2-.02,-h/2,w+.04,d+.04,.05,'dwood',bev=.008);box(-w/2-.03,-d/2-.03,h/2-.035,w+.06,d+.06,.04,'wood',bev=.008)
    if h>.5:
        n=int(w/.14)
        if q%3==0:                       # 널빤지 벽
            for i in range(n):box(-w/2+i*w/n+.004,-d/2-.016,-h/2+.05,w/n-.008,.018,h-.09,f,rot=(0,j(.012),0),bev=.004)
        elif q%3==1:                     # 덧댄 함석
            box(w/2,-d/2+.06,-h/2+.05,.02,d*.45,h*.42,'rust',bev=.004)
        u=w/2-.09;pipe_([(u,-d/2-.05,-h/2+.03),(u,-d/2-.05,h/2+.06),(u,-d/2+.12,h/2+.06)],.02,'brass' if q%2 else 'rust')
        for i in range(4):box(-w/2+.1+j(.05)+i*.13,-d/2-.02,-h/2+.1+j(.04),.09,.02,.06,'wood',rot=(0,j(.5),0),bev=.004) if q%4==2 else None
    if w>.8:box(-w*.1,d*.05,h/2,.2,.16,.12,'wood',bev=.01);cyl((w*.28,d*.2,h/2),(w*.28,d*.2,h/2+.2),.05,'tin',14);cyl((w*.28,d*.2,h/2+.2),(w*.28,d*.2,h/2+.25),.075,'rust',14,.02)
def op(o,key):
    t,p,c=o['t'],o['p'],cm(o['c']);e=o['m'];M=Matrix([[e[i+4*k] for k in range(4)] for i in range(4)]);S=M.to_scale();B=C@M@C.inverted()
    frame_(B);pal=lambda c:[c,{'E':'E','A':'A','coral':'red','mus':'pen1','teal':'teal','navy':'navy'}.get(c,c)]
    if t=='BoxGeometry':
        w,h,d=p['width'],p['height'],p['depth'];lo=sorted((w,h,d))
        if c=='sea':box(-w/2,-d/2,-h/2,w,d,h,'sea',bev=.01)
        elif w>.55 and d>.5 and h>.42:
            f={'white':'wp%d'%(zlib.crc32(key.encode())%3),'cream':'cream'}.get(c,c);wallbox(w,d,h,f,c if c!='white' else 'cream',key)
        elif h<=.2 and w>.45 and d>.4:
            if c in('mus','cream','white','dwood','wood','brown','teal','navy','ink','plum','sand'):
                n=max(2,int(max(w,d)/.15));m='wood' if c in('cream','white','mus','sand') else 'dwood'
                for i in range(n):
                    if w>=d:box(-w/2+i*w/n,-d/2,-h/2,w/n-.008,d,h,m,rot=(j(.008),0,0),bev=.01)
                    else:box(-w/2,-d/2+i*d/n,-h/2,w,d/n-.008,h,m,rot=(0,j(.008),0),bev=.01)
            else:box(-w/2,-d/2,-h/2,w,d,h,c,bev=.015)
        elif lo[1]<.13 and lo[2]>.3:
            m={'white':'pale','cream':'pale','ink':'dwood','navy':'pen3','teal':'pen3','mus':'pen1','A':'A','E':'E'}.get(c,c);box(-w/2,-d/2,-h/2,w,d,h,m,bev=min(.012,lo[0]*.25))
        else:box(-w/2,-d/2,-h/2,w,d,h,c,bev=min(.016,lo[0]*.25))
    elif t=='CylinderGeometry':
        a,b,h,n=p['radiusTop'],p['radiusBottom'],p['height'],p['radialSegments'];r=max(a,b)
        if r<=.075 and h>=.42 and c not in('sea','ltblue','steel'):
            if c in('dwood','ink','brown','wood'):cyl((0,0,-h/2),(0,0,h/2),b,'dwood' if c!='wood' else 'wood',7,a,bev=.006,smooth=False)
            else:pencil((0,0,-h/2),(0,0,h/2),{'white':'pen2','cream':'pen1','mus':'pen1','teal':'pen3','navy':'pen3'}.get(c,c),max(r*.95,.035),False)
        elif n<=5:cyl((0,0,-h/2),(0,0,h/2),b,c,n,max(a,.004),bev=.012,smooth=False) if n!=4 else frame_(B@Matrix.Rotation(math.pi/4,4,'Z')) or cyl((0,0,-h/2),(0,0,h/2),b,c,4,max(a,.004),bev=.012,smooth=False)
        else:
            cyl((0,0,-h/2),(0,0,h/2),b,c,max(18,n),max(a,.004),bev=min(.015,h*.2))
            if r>.24 and h>.38 and c!='sea':
                for q in(-.36,.36):cyl((0,0,h*q-.025),(0,0,h*q+.025),(b+(a-b)*(q+.5))*1.02,'brass' if c in('steel','ink') else 'wood',32)
    elif t=='ConeGeometry':
        r,h,n=p['radius'],p['height'],p['radialSegments']
        if n==4 and r>=.42:
            s=r*1.41421*.86;frame_(B@Matrix.Rotation(math.pi/4,4,'Z')@Matrix.Translation((0,0,-h/2)));cc=c if c in('A','E') else c;(shingles(s,s,h*.92,[cc,cc,'navy' if cc=='navy' else cc]) if zlib.crc32(key.encode())%5>1 else bookroof(-s/2,-s/2,0,s,s,h*.92,cc,s*.12,5))
        elif n==4:frame_(B@Matrix.Rotation(math.pi/4,4,'Z'));cyl((0,0,-h/2),(0,0,h/2),r,c,4,.004,bev=.01,smooth=False)
        elif r>=.28 and c not in('stone','sand','soil','brown','stone2'):petals(0,0,-h/2,r*1.02,.03,h,pal(c),3 if r<.5 else 4,max(8,int(r*18)))
        else:cyl((0,0,-h/2),(0,0,h/2),r,c,max(7,min(n,20)),.004,bev=.01,smooth=n>12)
    elif t=='SphereGeometry':
        r=p['radius'];half=p.get('thetaLength',3.2)<2
        if half and r>=.3:domer(r*1.02,r,pal(c),3 if r<.45 else 4,max(8,int(r*24)))
        elif half:
            q=ball((0,0,0),r,c,3,.05)
            for v in q.data.vertices:v.co.z=max(0,v.co.z)
        elif c in('green','leaf','leaf2') and r>.1:ball((0,0,0),r*1.02,random.choice((c,'leaf','green')),2,.3)
        else:ball((0,0,0),r,c,3 if r>.08 else 2,.08 if r>.1 and c not in('blb','glowg','sea') else 0)
    elif t=='TorusGeometry':torus(p['radius'],p['tube'],p.get('arc',6.2832),c)
    elif t=='LatheGeometry':
        Q=p['points']
        def f(u,v):
            i=min(len(Q)-2,int(u*(len(Q)-1)));k=u*(len(Q)-1)-i;r=Q[i][0]*(1-k)+Q[i+1][0]*k;z=Q[i][1]*(1-k)+Q[i+1][1]*k;a=v*2*math.pi;return Ve((r*math.cos(a),r*math.sin(a),z))
        sheet(f,(len(Q)-1)*3,30,c,.02)
    elif t=='ExtrudeGeometry':
        xs=[q[0] for q in p['pts']];ys=[q[1] for q in p['pts']];w,h=max(xs)-min(xs),max(ys)-min(ys);x=(max(xs)+min(xs))/2;y0=min(ys)
        if p['depth']<.05:
            if e[13]+y0<.2 and h>.4:door('l',x,y0,0,w,h,'teal' if c!='E' else 'E');lampx(x+w*.5+.1,0,y0+h*.92,.9);glow((x,-.28,y0+h*.5),1.2);box(x-w/2-.06,-.16,y0-.02,w+.12,.16,.05,'wood',bev=.008)
            else:poly(arch(w+.1,h+.06),.07,'trim',(x,0,y0-.02),'l',[arch(w,h)]);litw(x,y0,w,h,key);box(x-.012,-.05,y0,.024,.03,h*.95,'dwood',bev=0);box(x-w/2,-.05,y0+h*.45,w,.03,.024,'dwood',bev=0);glow((x,-.26,y0+h*.45),1.0);box(x-w/2-.07,-.11,y0-.05,w+.14,.11,.035,'wood',bev=.006)
        else:poly(p['pts'],p['depth'],c,(0,p['depth']/2 if 0 else 0,0),'l',p['holes'],bev=.02)
    else:ball((0,0,0),p.get('radius',.1),c,1,.1)
    G[0]=None
SC=sc
kit4.FZL=.5
def shoot(name,fz=1.6):
    dg=bpy.context.evaluated_depsgraph_get()
    if fz:fuzz(near=99,far=99,dens=fz,keep=1800,dep=lambda c:0,low=-99)
    r=Ve((1,1,0)).normalized();d=Ve((1,-1,1)).normalized();u=d.cross(r).normalized();lo=[1e9]*3;hi=[-1e9]*3;dg=bpy.context.evaluated_depsgraph_get()
    for o in col.objects:
        if o.type not in('MESH','CURVE','FONT'):continue
        ev=o.evaluated_get(dg)
        try:me=ev.to_mesh()
        except Exception:continue
        n=len(me.vertices)
        if not n:continue
        a=np.empty(n*3,np.float32);me.vertices.foreach_get('co',a);a=a.reshape(-1,3);W=np.array(ev.matrix_world);a=a@W[:3,:3].T+W[:3,3];ev.to_mesh_clear()
        for i,v in enumerate((r,u,d)):
            q=a@np.array(v);lo[i]=min(lo[i],float(q.min()));hi[i]=max(hi[i],float(q.max()))
    pad=3/PPU;w=math.ceil((hi[0]-lo[0]+2*pad)*PPU);h=math.ceil((hi[1]-lo[1]+2*pad)*PPU);cx,cy=(hi[0]+lo[0])/2,(hi[1]+lo[1])/2
    c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);c.type='ORTHO';c.sensor_fit='HORIZONTAL' if w>=h else 'VERTICAL';c.ortho_scale=max(w,h)/PPU;o.location=r*cx+u*cy+d*40;o.rotation_euler=d.to_track_quat('Z','Y').to_euler();c.clip_end=120;SC.camera=o
    sun((-.78,-.95,.88),4.6,'#ffd79a',2.2);world('#aebfe0',.40)
    q=SC.render;q.engine='CYCLES';y=SC.cycles;y.device='CPU';y.samples=int(os.environ.get('SPP','40'));y.use_adaptive_sampling=True;y.adaptive_threshold=.03;y.use_denoising=True;y.denoiser='OPENIMAGEDENOISE';y.max_bounces=5;y.diffuse_bounces=3;y.sample_clamp_indirect=3
    q.resolution_x,q.resolution_y,q.resolution_percentage=w,h,100;q.film_transparent=True;vl=SC.view_layers[0];vl.use_pass_z=True
    if not vl.aovs:a=vl.aovs.add();a.name='mask';a.type='COLOR'
    i=q.image_settings
    if hasattr(i,'media_type'):i.media_type='MULTI_LAYER_IMAGE'
    i.file_format='OPEN_EXR_MULTILAYER';i.color_depth='32';i.exr_codec='ZIP';q.filepath=f'{OUT}/x.exr';bpy.ops.render.render(write_still=True)
    ch={k:v.pixels for p in OpenEXR.File(f'{OUT}/x.exr').parts for k,v in p.channels.items()};get=lambda n:next(v for k,v in ch.items() if n in k)
    rgba=get('Combined');z=get('Depth');m=get('mask')
    np.savez_compressed(f'{OUT}/{name}.npz',c=rgba.astype(np.float16),z=(40-z).astype(np.float32),m=m[...,:2].astype(np.float16),o=np.array([cx,cy,w/PPU,h/PPU],np.float32))
    return w,h
PIECE={}
def piece(f):PIECE[f.__name__]=f;return f
exec(open('/tmp/w/bake/pieces.py').read())
if __name__=='__main__':
    ks=sys.argv[1].split(',') if len(sys.argv)>1 else None
    allk=list(PIECE)+['i_'+k for k in D['out']]
    for k in (ks or allk):
        if ks is None and os.path.exists(f'{OUT}/{k}.npz'):continue
        setup();random.seed(zlib.crc32(k.encode()))
        try:
            if k in PIECE:PIECE[k]()
            else:
                for o in D['out'][k[2:]]:op(o,k)
                if k in DRESS:DRESS[k]()
            print('DONE',k,*shoot(k),flush=True)
        except Exception as e:
            import traceback;print('FAIL',k,e,traceback.format_exc()[-600:],flush=True)
