# 게임에 넣을 캐릭터: 앞(70도)과 뒤(160도) 두 방향, 걸음 여덟 장과 서 있는 한 장. 왼쪽으로 갈 때는 뒤집는다
# python3 sprite.py 나올폴더 [이름들]   STEP=i/n 으로 나눠 굽는다
from shoot import *
import numpy as np,OpenEXR
PPU=140;out=sys.argv[1];os.makedirs(out,exist_ok=True);a,n=map(int,os.environ.get('STEP','0/1').split('/'));J=[(k,d,i) for k in(sys.argv[2].split(',') if len(sys.argv)>2 else K) for d in(0,1) for i in range(9)]
for k,d,i in J[a::n]:
    fn=f'{out}/{k}_{d}_{i}.npz'
    if os.path.exists(fn):continue
    make(k,(70,160)[d],(i%8)/8*2*math.pi,0 if i==8 else 1);light();W,H=2.2,2.2;c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);c.type='ORTHO';c.ortho_scale=W;o.location=UP*.62+DR*40;o.rotation_euler=DR.to_track_quat('Z','Y').to_euler();c.clip_end=120;sc.camera=o
    q=sc.render;q.engine='CYCLES';y=sc.cycles;y.device='CPU';y.samples=28;y.use_adaptive_sampling=True;y.adaptive_threshold=.03;y.use_denoising=True;y.max_bounces=4;y.sample_clamp_indirect=4;q.resolution_x=q.resolution_y=round(W*PPU);q.film_transparent=True;sc.view_settings.view_transform='Standard';sc.view_layers[0].use_pass_z=True;s=q.image_settings
    if hasattr(s,'media_type'):s.media_type='MULTI_LAYER_IMAGE'
    s.file_format='OPEN_EXR_MULTILAYER';s.color_depth='32';t=f'{out}/x{a}.exr';q.filepath=t;bpy.ops.render.render(write_still=True)
    ch={k_:v.pixels for p in OpenEXR.File(t).parts for k_,v in p.channels.items()};g=lambda n_:next(v for k_,v in ch.items() if n_ in k_);np.savez_compressed(fn,c=g('Combined').astype(np.float16),z=(40-g('Depth')).astype(np.float32));print('DONE',k,d,i,flush=True)
