# 일곱 마을이 함께 쓰는 공방. 한 이름공간에 toy/kit.py → core.py → 마을.py → toy/pieces.py → 마을.py의 PIECES() 차례로 얹는다.
# 마을 파일은 상자(box) 막대(rod) 뿔(cone) 지붕(gable) 창(win) 같은 부품의 "모양"을 다시 짓는다. 그래서 303조각이 모두 새 모양이 된다
import numpy as np
from mathutils import noise as NZ
box0,rod0,lathe0,ball0,ext0,tube0,put0,wood0,plain0,gable0,cone0=box,rod,lathe,ball,ext,tube,put,wood,plain,gable,cone
class Nd:
    """재질 마디를 짧게 잇는다. 물체마다 무늬 자리가 달라지도록 난수만큼 민다"""
    def __init__(s,n):
        s.m=bpy.data.materials.new(n);s.m.use_nodes=True;MT[n]=s.m;s.t=s.m.node_tree;s.b=next(x for x in s.t.nodes if x.type=='BSDF_PRINCIPLED');tc=s('TexCoord');oi=s('ObjectInfo');cb=s('CombineXYZ');[s.ln(oi.outputs['Random'],cb.inputs[i]) for i in(0,1,2)];sh=s('VectorMath',operation='SCALE');sh.inputs[3].default_value=23.7;s.ln(cb.outputs[0],sh.inputs[0]);ad=s('VectorMath',operation='ADD');s.ln(tc.outputs['Object'],ad.inputs[0]);s.ln(sh.outputs[0],ad.inputs[1]);s.p=ad.outputs[0];s.rnd=oi.outputs['Random'];s.obj=tc.outputs['Object']
    def __call__(s,k,**v):
        x=s.t.nodes.new('ShaderNode'+k);[setattr(x,a,q) for a,q in v.items()];return x
    def ln(s,a,b):s.t.links.new(a,b)
    def set(s,**v):
        for k,q in v.items():
            i=s.b.inputs[k.replace('_',' ')]
            if hasattr(q,'links'):s.ln(q,i)
            else:i.default_value=q
    def noise(s,sc=5,det=3,sq=(1,1,1),dist=0):
        mp=s('Mapping');mp.inputs['Scale'].default_value=sq;s.ln(s.p,mp.inputs[0]);q=s('TexNoise');q.inputs['Scale'].default_value=sc;q.inputs['Detail'].default_value=det;q.inputs['Distortion'].default_value=dist;s.ln(mp.outputs[0],q.inputs['Vector']);return q.outputs[0]
    def voro(s,sc=5,f='F1',sq=(1,1,1),o=0):
        mp=s('Mapping');mp.inputs['Scale'].default_value=sq;s.ln(s.p,mp.inputs[0]);q=s('TexVoronoi',feature=f);q.inputs['Scale'].default_value=sc;s.ln(mp.outputs[0],q.inputs['Vector']);return q.outputs[o]
    def wave(s,sc,dist=0,ax='X',sq=(1,1,1),k='BANDS',det=2,dsc=1):
        mp=s('Mapping');mp.inputs['Scale'].default_value=sq;s.ln(s.p,mp.inputs[0]);q=s('TexWave',wave_type=k);setattr(q,'bands_direction' if k=='BANDS' else 'rings_direction',ax);q.inputs['Scale'].default_value=sc;q.inputs['Distortion'].default_value=dist;q.inputs['Detail'].default_value=det;q.inputs['Detail Scale'].default_value=dsc;s.ln(mp.outputs[0],q.inputs['Vector']);return q.outputs[1]
    def rng(s,x,a,b,c,d):r=s('MapRange');[setattr(r.inputs[i+1],'default_value',v) for i,v in enumerate((a,b,c,d))];s.ln(x,r.inputs[0]);return r.outputs[0]
    def mix(s,f,a,b,bl='MIX'):
        x=s('Mix',data_type='RGBA',blend_type=bl)
        if hasattr(f,'links'):s.ln(f,x.inputs[0])
        else:x.inputs[0].default_value=f
        for i,q in((6,a),(7,b)):
            if hasattr(q,'links'):s.ln(q,x.inputs[i])
            else:x.inputs[i].default_value=lin(q)
        return x.outputs[2]
    def math(s,op,a,b=0):
        x=s('Math',operation=op)
        for i,q in((0,a),(1,b)):
            if hasattr(q,'links'):s.ln(q,x.inputs[i])
            else:x.inputs[i].default_value=q
        return x.outputs[0]
    def nz(s):
        """면이 위를 보는 정도(0~1)"""
        x=s('SeparateXYZ');s.ln(s('NewGeometry').outputs['Normal'],x.inputs[0]);return x.outputs[2]
    def point(s):return s('NewGeometry').outputs['Pointiness']
    def edge(s,r=.02,sm=4):
        # 모서리 닳음: 둥글린 법선과 원래 법선의 차이
        b=s('Bevel',samples=sm);b.inputs['Radius'].default_value=r;d=s('VectorMath',operation='DOT_PRODUCT');s.ln(b.outputs[0],d.inputs[0]);s.ln(s('NewGeometry').outputs['Normal'],d.inputs[1]);return s.rng(d.outputs['Value'],.99,.86,0,1)
    def ao(s,d=.12):x=s('AmbientOcclusion',samples=6);x.inputs['Distance'].default_value=d;return x.outputs['AO']
    def hsv(s,c,v,sat=1,hue=.5):
        h=s('HueSaturation')
        for i,q in(('Color',c),('Value',v),('Saturation',sat),('Hue',hue)):
            if hasattr(q,'links'):s.ln(q,h.inputs[i])
            else:h.inputs[i].default_value=lin(q) if i=='Color' else q
        return h.outputs[0]
    def bump(s,h,k=.3,d=.02,n=None):
        x=s('Bump');x.inputs['Strength'].default_value=k;x.inputs['Distance'].default_value=d;s.ln(h,x.inputs['Height']);n and s.ln(n,x.inputs['Normal']);return x.outputs[0]
def glowmask(*ks):
    for k in ks:N=MT[k].node_tree.nodes;o=N.new('ShaderNodeOutputAOV');o.aov_name='mask';o.inputs[0].default_value=(1,1,0,1)
def mats():pass
def reset():
    for o in list(bpy.data.objects):bpy.data.objects.remove(o)
    for b in(bpy.data.meshes,bpy.data.curves,bpy.data.materials,bpy.data.cameras,bpy.data.lights):
        for x in list(b):b.remove(x)
    MT.clear();G[0]=None
    for k,c in PAL.items():wood(k,c)
    plain('hole','#5a4030',.9);plain('lit','#ffcf72',.5,emit=1.15);plain('bulb','#ffe3a0',.5,emit=1.5);mats();glowmask('lit','bulb')
    for k,c in(('brass','#d9a94e'),('string','#c9b48c'),('water','#a9d0c8')):
        if k not in MT:plain(k,c,.3)
def nz3(p,f=1,o=0):return NZ.noise(V((p[0]*f+o,p[1]*f-o*.7,p[2]*f+o*1.3)))
def raw(v,f,m,ang=180,bev=0,seg=2,so=0):
    me=bpy.data.meshes.new('r');me.from_pydata([tuple(q) for q in v],[],f);me.update();uvbox(me,0);o=put0(me,m,bev,seg,ang)
    if so:s=o.modifiers.new('s','SOLIDIFY');s.thickness=so;s.offset=-1
    return o
def pillow(x,y,z,w,d,h,m,r=.08,bulge=.0,amp=.0,fq=3,fn=None,res=.14,rot=None,ang=180):
    """통통한 상자. fn(p)로 더 주무른다. (x,y)는 가운데, z는 바닥"""
    H=(w/2,d/2,h/2);r=min(r,*(q*.98 for q in H));L=[]
    for q in H:
        k=max(1,int((2*(q-r))/res));c=q-r;L.append([-q,-c-r*.414,*[-c+2*c*i/k for i in range(k+1)],c+r*.414,q])
    n=[len(q) for q in L];ix={};v=[];sd=random.uniform(0,90)
    def P(i,k,l):
        t=(i,k,l)
        if t in ix:return ix[t]
        p=V((L[0][i],L[1][k],L[2][l]));q=V([max(-(a-r),min(a-r,b)) for a,b in zip(H,p)]);d_=p-q;nn=d_.normalized() if d_.length>1e-9 else V((0,0,1));o=q+nn*r
        if bulge:u=[1-(o[a]/H[a])**2 for a in range(3)];o=o+V((nn.x*u[1]*u[2],nn.y*u[0]*u[2],nn.z*u[0]*u[1]))*bulge
        if amp:o=o+nn*amp*nz3(o,fq,sd)
        if fn:o=V(fn(o))
        ix[t]=len(v);v.append(o);return ix[t]
    f=[]
    for a in range(3):
        b,c=[q for q in range(3) if q!=a]
        for s in(0,n[a]-1):
            for i in range(n[b]-1):
                for k in range(n[c]-1):
                    q=[]
                    for di,dk in((0,0),(1,0),(1,1),(0,1)):t=[0,0,0];t[a]=s;t[b]=i+di;t[c]=k+dk;q.append(P(*t))
                    f.append(tuple(q) if (s>0)==(a!=1) else tuple(q[::-1]))
    o=raw(v,f,m,ang);o.location=(x,y,z+h/2)
    if rot:o.rotation_euler=tuple(R(q) for q in rot)
    return o
def sph(n=10,k=7):
    v=[(math.sin(a)*math.cos(b),math.sin(a)*math.sin(b),math.cos(a)) for a in(i/k*math.pi for i in range(k+1)) for b in(q/n*2*math.pi for q in range(n))];return np.array(v),np.array([(i*n+q,(i+1)*n+q,(i+1)*n+(q+1)%n,i*n+(q+1)%n) for i in range(k) for q in range(n)])
def many(Ms,m,base=None,ang=180):
    """같은 알갱이를 여러 자리에"""
    if not len(Ms):return
    bv,bf=base or sph();A=np.array([np.array(M) for M in Ms]);v=(np.einsum('kij,nj->kni',A[:,:3,:3],bv)+A[:,None,:3,3]).reshape(-1,3);f=(bf[None]+np.arange(len(A))[:,None,None]*len(bv)).reshape(-1,bf.shape[1]);me=bpy.data.meshes.new('n');me.from_pydata(v.tolist(),[],f.tolist());me.update();return put0(me,m,0,ang=ang)
def frm(p,z,x=None,s=(1,1,1),tw=0):
    z=V(z).normalized();x=V(x) if x is not None else V((0,0,1)) if abs(z.z)<.9 else V((1,0,0));x=x-z*x.dot(z);x=x.normalized() if x.length>1e-6 else z.orthogonal().normalized();y=z.cross(x);M=Matrix((x,y,z)).transposed().to_4x4();M.translation=V(p);return M@Matrix.Rotation(tw,4,'Z')@Matrix.Diagonal((*s,1))
def grid(fn,nu,nv,m,cu=False,so=0,ang=180):
    v=[fn(i/nu,k/nv) for k in range(nv+1) for i in range(nu if cu else nu+1)];w=nu if cu else nu+1;return raw(v,[(k*w+i,k*w+(i+1)%w,(k+1)*w+(i+1)%w,(k+1)*w+i) for k in range(nv) for i in range(nu)],m,ang,so=so)
def spl(P,n=8):
    """점들을 부드럽게 잇는다"""
    P=[V(p) for p in P];Q=[]
    for i in range(len(P)-1):
        a,b,c,d=P[max(0,i-1)],P[i],P[i+1],P[min(len(P)-1,i+2)]
        for k in range(n):t=k/n;Q.append(.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    return Q+[P[-1]]
def face(f,pl,u,z,d=0):return (u,-pl-d,z) if f=='l' else(pl+d,u,z)
nrm=dict(l=V((0,-1,0)),r=V((1,0,0)),t=V((0,0,1)))
LIGHT=dict(sun=3.75,col='#fff0df',sky='#f3e7d8',amb=.50,ang=14)
def light(scene=1):
    L=LIGHT;l=bpy.data.lights.new('s','SUN');l.energy=L['sun'];l.angle=R(L['ang']);l.color=lin(L['col'])[:3];o=bpy.data.objects.new('s',l);o.rotation_euler=V((-.62,-.86,1.25)).to_track_quat('Z','Y').to_euler();col.objects.link(o)
    w=bpy.data.worlds.get('w') or bpy.data.worlds.new('w');sc.world=w;w.use_nodes=True;t=w.node_tree;t.nodes.clear();o=t.nodes.new('ShaderNodeOutputWorld');b=t.nodes.new('ShaderNodeBackground');t.links.new(b.outputs[0],o.inputs[0]);b.inputs[1].default_value=L['amb'];g=L.get('grad')
    if not g:b.inputs[0].default_value=lin(L['sky'])
    else:
        # 쇠붙이에 비칠 하늘과 땅
        c=t.nodes.new('ShaderNodeTexCoord');s=t.nodes.new('ShaderNodeSeparateXYZ');n=t.nodes.new('ShaderNodeMapRange');n.inputs[1].default_value=-1;r=t.nodes.new('ShaderNodeValToRGB');t.links.new(c.outputs['Generated'],s.inputs[0]);t.links.new(s.outputs[2],n.inputs[0]);t.links.new(n.outputs[0],r.inputs[0]);t.links.new(r.outputs[0],b.inputs[0]);e=r.color_ramp.elements;e[0].color=lin(g[0]);e[0].position=.3;e[1].color=lin(g[2]);e[1].position=.85;x=e.new(.52);x.color=lin(g[1])
