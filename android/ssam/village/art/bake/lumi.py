# 재질: 물감 칠한 골판지, 헌 나무, 함석, 천. 틈에는 때가 끼고 모서리는 벗겨진다
def wear(m,dirt=.75,chip=.75,brush=.3,rough=(.62,.95),raw='#c8a06c',metal=0,spec=.3):
    t=m.node_tree;N=t.nodes;L=t.links;b=next(x for x in N if x.type=='BSDF_PRINCIPLED');s=b.inputs['Base Color']
    if not s.is_linked:return
    src=s.links[0].from_socket;tc=N.new('ShaderNodeTexCoord');oi=N.new('ShaderNodeObjectInfo');sh=N.new('ShaderNodeVectorMath');sh.operation='ADD';sc=N.new('ShaderNodeVectorMath');sc.operation='SCALE';sc.inputs[3].default_value=13;L.new(oi.outputs['Random'],sc.inputs[0]);L.new(tc.outputs['Object'],sh.inputs[0]);L.new(sc.outputs[0],sh.inputs[1]);P_=sh.outputs[0]
    def noise(scale,det=6,r=.6,st=None):
        n=N.new('ShaderNodeTexNoise');n.inputs['Scale'].default_value=scale;n.inputs['Detail'].default_value=det;n.inputs['Roughness'].default_value=r
        if st:mp=N.new('ShaderNodeMapping');mp.inputs['Scale'].default_value=st;L.new(P_,mp.inputs[0]);L.new(mp.outputs[0],n.inputs['Vector'])
        else:L.new(P_,n.inputs['Vector'])
        return n.outputs[0]
    def rng(x,a,b_,c,d):r=N.new('ShaderNodeMapRange');[setattr(r.inputs[i+1],'default_value',v) for i,v in enumerate((a,b_,c,d))];L.new(x,r.inputs[0]);return r.outputs[0]
    def mix(f,a,c,mode='MIX'):
        x=N.new('ShaderNodeMix');x.data_type='RGBA';x.blend_type=mode;L.new(f,x.inputs[0]) if hasattr(f,'links') else setattr(x.inputs[0],'default_value',f);L.new(a,x.inputs[6]);x.inputs[7].default_value=c;return x.outputs[2]
    def math_(o,a,c):x=N.new('ShaderNodeMath');x.operation=o;L.new(a,x.inputs[0]);L.new(c,x.inputs[1]) if hasattr(c,'links') else setattr(x.inputs[1],'default_value',c);return x.outputs[0]
    # 붓 자국: 위아래로 길게
    br=noise(9,5,.55,(1,1,.16));c=mix(rng(br,.38,.62,0,brush),src,(.30,.26,.30,1),'MULTIPLY');c=mix(rng(br,.62,.40,0,brush*.55),c,(1,.95,.82,1),'SOFT_LIGHT')
    # 물 자국과 얼룩
    c=mix(rng(noise(2.4,7,.66),.52,.72,0,.42),c,(.46,.36,.28,1),'MULTIPLY')
    # 벗겨진 모서리: 속의 골판지가 보인다
    bv=N.new('ShaderNodeBevel');bv.samples=6;bv.inputs[0].default_value=.05;ge=N.new('ShaderNodeNewGeometry');dt=N.new('ShaderNodeVectorMath');dt.operation='DOT_PRODUCT';L.new(bv.outputs[0],dt.inputs[0]);L.new(ge.outputs['True Normal'],dt.inputs[1])
    ed=rng(dt.outputs['Value'],.99,.80,0,1);ch=rng(math_('ADD',ed,rng(noise(17,6,.7),.3,.7,-.62,.42)),.42,.56,0,chip);ch2=rng(noise(5.2,8,.72),.665,.69,0,chip*.9);c=mix(math_('MAXIMUM',ch,ch2),c,lin(raw))
    # 틈에 낀 때
    ao=N.new('ShaderNodeAmbientOcclusion');ao.samples=8;ao.inputs['Distance'].default_value=.24;c=mix(rng(ao.outputs['AO'],.92,.25,0,dirt),c,(.20,.125,.085,1),'MULTIPLY')
    L.new(c,s);L.new(rng(noise(6,5,.6),.3,.7,*rough),b.inputs['Roughness']);b.inputs['Specular IOR Level'].default_value=spec;b.inputs['Metallic'].default_value=metal;b.inputs['Sheen Weight'].default_value=.0 if metal else .12
def flute(m,k=26,axis=0,h=.6):
    # 골판지·함석의 골
    t=m.node_tree;N=t.nodes;L=t.links;b=next(x for x in N if x.type=='BSDF_PRINCIPLED');tc=N.new('ShaderNodeTexCoord');w=N.new('ShaderNodeTexWave');w.bands_direction='XYZ'[axis];w.inputs['Scale'].default_value=k;L.new(tc.outputs['Object'],w.inputs['Vector']);p=N.new('ShaderNodeBump');p.inputs['Strength'].default_value=h;p.inputs['Distance'].default_value=.05;L.new(w.outputs[1],p.inputs['Height']);n=b.inputs['Normal']
    if n.is_linked:L.new(n.links[0].from_socket,p.inputs['Normal'])
    L.new(p.outputs[0],n)
LAMPS=[]
def glow(p,e=1.3,c='#ffb057',r=.05):LAMPS.append(p);point(p,e,c,r)
def lampx(x,y,z,s=1):
    # 벽등: 황동 팔과 전구, 실제 빛
    cyl((x,y,z),(x,y-.13*s,z+.03*s),.012*s,'brass',8);cyl((x,y-.13*s,z-.03*s),(x,y-.13*s,z+.05*s),.05*s,'tin',14,.018*s);ball((x,y-.13*s,z-.055*s),.035*s,'blb',2);glow((x,y-.2*s,z-.09*s),1.1*s)
def pipe_(P_,r=.022,m='brass'):
    for a,b in zip(P_,P_[1:]):cyl(a,b,r,m,12)
    for p in P_[1:-1]:ball(p,r*1.35,m,2)
def ladder(x,y,z0,z1,w=.16,lean=.1):
    for q in(-w/2,w/2):stick((x+q,y-lean,z0),(x+q,y,z1),.016,'wood')
    n=int((z1-z0)/.13)
    for i in range(1,n):t=i/n;stick((x-w/2,y-lean*(1-t),z0+(z1-z0)*t),(x+w/2,y-lean*(1-t),z0+(z1-z0)*t),.011,'wood')
def tinroof(w,d,m,slope=.0,th=.03,rot=0,at=(0,0,0)):box(at[0]-w/2,at[1]-d/2,at[2],w,d,th,m,rot=(rot,0,0) if rot else None,bev=.006)
def shingles(w,d,h,ms,ov=.12):
    # 박공지붕을 조각 널로 겹쳐 덮는다
    W=w/2+ov;L_=math.hypot(W,h);an=math.atan2(h,W);rows=max(4,int(L_/.15));n=max(4,int((d+2*ov)/.16))
    for s in(-1,1):
        box(s*W/2-L_/2,-d/2-ov,h/2-.035,L_,d+2*ov,.03,'dwood',rot=(0,s*an,0),bev=.005)
        for r in range(rows):
            t=(r+.5)/rows;x=s*W*(1-t);z=h*t
            for i in range(n):
                sw=(d+2*ov)/n;o=.5*sw*(r%2);y=-d/2-ov+i*sw+o
                if y+sw>d/2+ov+.02:continue
                box(x-.11,y+.004,z+.004,.22*L_/rows/.15*.78,sw-.012,.02,random.choice(ms),rot=(j(.05),s*(an-.10)+j(.03),j(.05)),bev=.004)
    cyl((0,-d/2-ov-.02,h+.03),(0,d/2+ov+.02,h+.03),.035,'dwood',8);poly([(-w/2,0),(w/2,0),(0,h-.05)],.05,'kraft_c',(0,-d/2+.03,-.02))
