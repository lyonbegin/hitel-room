# python3 shoot.py 폴더 이름,이름 [방향도 걸음 점수]  한 캐릭터를 게임 각도로 찍는다
import time,traceback
from cast import *
import craft
RT=V((1,1,0)).normalized();DR=V((1,-1,1)).normalized();UP=DR.cross(RT).normalized()
def light():
    for e,a,c,d in((2.9,12,'#fff0df',(-.62,-.86,1.25)),(.9,30,'#ffd9b0',(1,-.35,.7)),(.8,30,'#dfe8ff',(.3,1,.8))):l=bpy.data.lights.new('s','SUN');l.energy=e;l.angle=R(a);l.color=lin(c)[:3];o=bpy.data.objects.new('s',l);o.rotation_euler=V(d).to_track_quat('Z','Y').to_euler();col.objects.link(o)
    w=bpy.data.worlds.get('w') or bpy.data.worlds.new('w');sc.world=w;w.use_nodes=True;t=w.node_tree;t.nodes.clear();o=t.nodes.new('ShaderNodeOutputWorld');b=t.nodes.new('ShaderNodeBackground');c=t.nodes.new('ShaderNodeTexCoord');s=t.nodes.new('ShaderNodeSeparateXYZ');r=t.nodes.new('ShaderNodeValToRGB');n=t.nodes.new('ShaderNodeMapRange');n.inputs[1].default_value=-1
    t.links.new(c.outputs['Generated'],s.inputs[0]);t.links.new(s.outputs[2],n.inputs[0]);t.links.new(n.outputs[0],r.inputs[0]);e=r.color_ramp.elements;e[0].color=lin('#8a6a4c');e[1].color=lin('#fff6e6');e[0].position=.30;e[1].position=.85;x=e.new(.52);x.color=lin('#d9c3a4');t.links.new(r.outputs[0],b.inputs[0]);b.inputs[1].default_value=.62;t.links.new(b.outputs[0],o.inputs[0])
def clear():
    for o in list(bpy.data.objects):bpy.data.objects.remove(o)
    for b in(bpy.data.meshes,bpy.data.curves,bpy.data.materials,bpy.data.cameras,bpy.data.lights):
        for x in list(b):b.remove(x)
    G[0]=None
def cam(cx,cy,wd,w,h,spp,png):
    c=bpy.data.cameras.new('c');o=bpy.data.objects.new('c',c);col.objects.link(o);c.type='ORTHO';c.sensor_fit='HORIZONTAL';c.ortho_scale=wd;o.location=RT*cx+UP*cy+DR*40;o.rotation_euler=DR.to_track_quat('Z','Y').to_euler();c.clip_end=120;sc.camera=o
    q=sc.render;q.engine='CYCLES';y=sc.cycles;y.device='CPU';y.samples=spp;y.use_adaptive_sampling=True;y.adaptive_threshold=.03;y.use_denoising=True;y.max_bounces=5;y.sample_clamp_indirect=4;q.resolution_x,q.resolution_y=w,h;q.film_transparent=True;sc.view_settings.view_transform='Standard';i=q.image_settings
    if hasattr(i,'media_type'):i.media_type='IMAGE'
    i.file_format='PNG';i.color_mode='RGBA';q.filepath=png;bpy.ops.render.render(write_still=True)
def make(k,rz,ph,am=1):
    clear();mats();craft.cmats();random.seed(7);AM[0]=am;H,_,f=K[k]
    with at(0,0,0,rz,0,0,H/2):f(ph)
if __name__=='__main__':
    out=sys.argv[1];os.makedirs(out,exist_ok=True);rz=float(sys.argv[3]) if len(sys.argv)>3 else 45;ph=float(sys.argv[4]) if len(sys.argv)>4 else 1.1;px=int(sys.argv[5]) if len(sys.argv)>5 else 560
    for k in(list(K) if sys.argv[2]=='all' else sys.argv[2].split(',')):
        try:
            t=time.time();make(k,rz,ph);t1=time.time();light();cam(0,.58,1.75,px,px,40,f'{out}/{k}.png');print('DONE',k,round(t1-t,1),round(time.time()-t1,1),flush=True)
        except Exception:print('FAIL',k,traceback.format_exc()[-600:],flush=True)
