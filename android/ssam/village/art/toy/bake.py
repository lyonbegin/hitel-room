# 조각을 게임과 같은 각도로 찍는다: python3 bake.py 나올폴더 [이름,이름...]   (PPU 한 칸 단위당 점 수, SPP 빛 표본)
import os,sys,json,numpy as np,OpenEXR,traceback
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import kit
PPU=int(os.environ.get('PPU','84'));SPP=int(os.environ.get('SPP','48'))
PIECE={}
def piece(f):PIECE[f.__name__]=f;return f
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'pieces.py')).read())
RT=V((1,1,0)).normalized();DR=V((1,-1,1)).normalized();UP=DR.cross(RT).normalized()
def light(scene=1):
    # 왼쪽 앞 위에서 오는 크고 부드러운 볕, 따뜻한 하늘빛
    l=bpy.data.lights.new('s','SUN');l.energy=3.75;l.angle=R(14);l.color=lin('#fff0df')[:3];o=bpy.data.objects.new('s',l);o.rotation_euler=V((-.62,-.86,1.25)).to_track_quat('Z','Y').to_euler();col.objects.link(o)
    w=bpy.data.worlds.get('w') or bpy.data.worlds.new('w');sc.world=w;w.use_nodes=True;b=next(n for n in w.node_tree.nodes if n.type=='BACKGROUND');b.inputs[0].default_value=lin('#f3e7d8');b.inputs[1].default_value=.50
def bounds():
    dg=bpy.context.evaluated_depsgraph_get();lo=[1e9]*2;hi=[-1e9]*2
    for o in col.objects:
        if o.type not in('MESH','CURVE'):continue
        ev=o.evaluated_get(dg);me=ev.to_mesh();n=len(me.vertices)
        if n:
            a=np.empty(n*3,np.float32);me.vertices.foreach_get('co',a);a=a.reshape(-1,3);W=np.array(ev.matrix_world);a=a@W[:3,:3].T+W[:3,3]
            for i,u in enumerate((RT,UP)):q=a@np.array(u);lo[i]=min(lo[i],float(q.min()));hi[i]=max(hi[i],float(q.max()))
        ev.to_mesh_clear()
    return lo,hi
def setup_render(w,h,spp,alpha=True):
    q=sc.render;q.engine='CYCLES';y=sc.cycles;y.device='CPU';y.samples=spp;y.use_adaptive_sampling=True;y.adaptive_threshold=.02;y.use_denoising=True;y.denoiser='OPENIMAGEDENOISE';y.max_bounces=5;y.diffuse_bounces=3;y.sample_clamp_indirect=4
    q.resolution_x,q.resolution_y,q.resolution_percentage=w,h,100;q.film_transparent=alpha;vl=sc.view_layers[0];vl.use_pass_z=True
    if not vl.aovs:a=vl.aovs.add();a.name='mask';a.type='COLOR'
    i=q.image_settings
    if hasattr(i,'media_type'):i.media_type='MULTI_LAYER_IMAGE'
    i.file_format='OPEN_EXR_MULTILAYER';i.color_depth='32';i.exr_codec='ZIP'
def shoot(name,out):
    lo,hi=bounds();pad=3/PPU;w=math.ceil((hi[0]-lo[0]+2*pad)*PPU);h=math.ceil((hi[1]-lo[1]+2*pad)*PPU);cx,cy=(hi[0]+lo[0])/2,(hi[1]+lo[1])/2
    c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);c.type='ORTHO';c.sensor_fit='HORIZONTAL' if w>=h else 'VERTICAL';c.ortho_scale=max(w,h)/PPU;o.location=RT*cx+UP*cy+DR*40;o.rotation_euler=DR.to_track_quat('Z','Y').to_euler();c.clip_end=120;sc.camera=o
    light();setup_render(w,h,SPP);sc.render.filepath=f'{out}/x.exr';bpy.ops.render.render(write_still=True)
    ch={k:v.pixels for p in OpenEXR.File(f'{out}/x.exr').parts for k,v in p.channels.items()};get=lambda n:next(v for k,v in ch.items() if n in k)
    np.savez_compressed(f'{out}/{name}.npz',c=get('Combined').astype(np.float16),z=(40-get('Depth')).astype(np.float32),m=get('mask')[...,:2].astype(np.float16),o=np.array([cx,cy,w/PPU,h/PPU],np.float32));return w,h
if __name__=='__main__':
    out=sys.argv[1];os.makedirs(out,exist_ok=True);ks=sys.argv[2].split(',') if len(sys.argv)>2 else list(PIECE)
    for k in ks:
        reset();random.seed(zlib.crc32(k.encode()))
        try:PIECE[k]();print('DONE',k,*shoot(k,out),flush=True)
        except Exception:print('FAIL',k,traceback.format_exc()[-700:],flush=True)
