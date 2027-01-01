# 페이퍼 크라프트: 덩어리를 쓰지 않는다. 모든 겉면은 휘거나 접은 종이 한 장이고, 잘린 단면이 밝게 보인다
from mat import *
from mat import _sph
PI=math.pi
def pap(n,c1,c2,gr=.05):
    """v=0(겹쳐 들어가는 안쪽)은 짙고 v=1(드러난 끝)은 옅은 물감종이"""
    q=Nd(n);s=q('SeparateXYZ');q.ln(q.o['UV'],s.inputs[0]);big=q.noise(2.2,3,c='UV');w=q.noise(6,5,c='UV',dist=.6);f=q.noise(150,2)
    c=q.mix(q.rng(q.math('ADD',s.outputs[1],q.rng(big,.3,.7,-.16,.16)),.0,1,0,1),c1,c2);h=q('HueSaturation');q.ln(c,h.inputs['Color']);q.ln(q.math('MULTIPLY',q.rng(w,.3,.7,1-gr,1+gr),q.rng(f,.3,.7,.975,1.025)),h.inputs['Value']);c=q.mix(q.rng(q.ao(.16),.25,.95,.55,0),h.outputs[0],c1);c=q.mix(q.rng(q.ao(.05),.2,.9,.35,0),c,'#3a1c18')
    q.set(Base_Color=c,Roughness=.72,Specular_IOR_Level=.25,Normal=q.bump(f,.05,.004));return n
def cmats():
    plain('ink','#241714',.35);plain('bls','#ec9a80',.8);plain('cut','#fff3dc',.8);plain('gcut','#ffe9a8',.45)
    for n,a,b in(('red1','#b5281f','#e2573f'),('red2','#c93a2b','#ee7a5c'),('red3','#8e1f1c','#c23a2c'),('crm','#e2c49a','#fbf0da'),('crm2','#cfa877','#f0dcb8'),('skin','#f0cfa8','#fbe9cf'),('brn','#4e2a1c','#7c4a30'),('brn2','#5e3422','#93593a'),
        ('tea1','#1f7f80','#6fc9ba'),('tea2','#3fa79f','#a9e2d4'),('tea3','#8ccfc4','#dff3ea'),('wht','#e0d2b4','#fdf8ea'),('wht2','#cdbd9c','#f1e8d2'),
        ('nav1','#1d2c6b','#3f5bb0'),('nav2','#2b429a','#6b8ad6'),('nav3','#5272c4','#a4baec'),('nav4','#94abe0','#dfe7fa'),('lil','#b9bfe0','#f1f1fb'),
        ('grn1','#3d5a26','#6f8f3a'),('grn2','#5f8230','#9ab84a'),('grn3','#89a832','#ccd860'),('grn4','#b0c040','#eaec98'),
        ('or1','#c2501a','#ee8434'),('or2','#d9681f','#f8a850'),('or3','#a83c14','#d9641f'),('or4','#e8862c','#ffcb78')):pap(n,a,b)
    metal('gold','#eebb4c','#c98f2c',.3,'#6a4214',.55,'#fff0b8')
def nm(me,uv):
    l=me.uv_layers.new(name='UVMap')
    for p in me.polygons:
        for i in p.loop_indices:l.data[i].uv=uv[me.loops[i].vertex_index]
def ps(fn,nu,nv,m,so=.014,ang=55,rim='cut',off=0):
    """종이 한 장. fn(u,v) → 점"""
    v=[];uv=[]
    for k in range(nv+1):
        for i in range(nu+1):v.append(tuple(fn(i/nu,k/nv)));uv.append((i/nu,k/nv))
    w=nu+1;me=bpy.data.meshes.new('p');me.from_pydata(v,[],[(k*w+i,k*w+i+1,(k+1)*w+i+1,(k+1)*w+i) for k in range(nv) for i in range(nu)]);me.update();nm(me,uv);o=put(me,[m,rim],0,ang=ang);s=o.modifiers.new('s','SOLIDIFY');s.thickness=so;s.offset=off;s.use_even_offset=False;s.material_offset_rim=1;return o
def sp(P,t):
    k=len(P)-1;t=min(max(t,0),1)*k;i=min(k-1,int(t));f=t-i;g=lambda q:P[min(k,max(0,q))];a,b,c,d=g(i-1),g(i),g(i+1),g(i+2);return[.5*(2*y+(z-x)*f+(2*x-5*y+4*z-w)*f*f+(3*y-x-3*z+w)*f**3) for x,y,z,w in zip(a,b,c,d)]
def fr(P,t,up):
    e=.004;a=V(sp(P,t-e)[:3]);b=V(sp(P,t+e)[:3]);T=(b-a).normalized();q=sp(P,t);U=V(up(t) if callable(up) else up);N=(U-T*U.dot(T)).normalized();return V(q[:3]),T,N,T.cross(N),q[3:]
def blade(P,up,m1,m2=None,cr=.35,n=28,nv=6,lay=None,so=.013,pw=1.5,sides=(1,-1)):
    """등줄기를 접은 잎. P=[(x,y,z,너비)...]. lay=(시작,끝,몫,색)은 위에 덧붙인 결 한 장"""
    m2=m2 or m1
    for s,m in((1,m1),(-1,m2)):
        if s not in sides:continue
        def f(u,v,lo=0,hi=1,o=0):p,T,N,S,(w,)=fr(P,u,up);x=lo+(hi-lo)*v;return p+S*s*w*x-N*(cr*w*x**pw)+N*o
        ps(f,n,nv,m,so)
        for a,b,c,mm in(lay or()):
            def g(u,v):t=a+(b-a)*u;k=c*math.sin(PI*min(1,u*1.0))**.7;p,T,N,S,(w,)=fr(P,t,up);x=(1-k)+k*1.0*v;x=x if s>0 else x;return p+S*s*w*x*1.004-N*(cr*w*x**pw)+N*.014
            ps(g,n,3,mm,.010)
def pod(P,up,m1,m2=None,n=26,nv=8,so=.012,cap=False):
    """두 장을 맞대어 위아래로 접힌 등을 만든 몸. P=[(x,y,z,반너비,반높이)...]"""
    for s,m in((1,m1),(-1,m2 or m1)):
        def f(u,v):p,T,N,S,(w,h)=fr(P,u,up);a=1-2*v;return p+S*s*w*(1-abs(a)**2.2)+N*h*a
        ps(f,n,nv,m,so)
def ribbon(P,wd,m,n=40,so=.016,cup=0,m2=None):
    """등줄기 P=[(x,y,z)...]를 따라 너비 방향 wd(t)로 넓힌 띠"""
    def f(u,v):q=V(sp(P,u));W=V(wd(u));a=2*v-1;return q+W*a
    return ps(f,n,4,m,so)
def dia(p,n,r,so=.020):
    F=frm(p,n,(0,0,1));P=[(r,0),(0,r*.68),(-r,0),(0,-r*.68)];v=[];h=.58
    for z in(0,so):v+=[tuple(F@V((x,y,z))) for x,y in P]+[tuple(F@V((x*h,y*h,z))) for x,y in P]
    f=[]
    for i in range(4):k=(i+1)%4;f+=[(8+i,8+k,12+k,12+i),(i,k,8+k,8+i),(4+k,4+i,12+i,12+k),(k,i,4+i,4+k)]
    return mesh(v,f,'gold',True)
def egg(p,a,b,c,m='skin'):o=many([Matrix.Translation(p)@Matrix.Diagonal((a,b,c,1))],m,_sph(36,24));return o
def slit(p,n,w,h):many([frm(p,n,(0,0,1),(h,w,.012))],'ink',_sph(14,8))
AM_=AM
# ======== 다섯
def ru(ph):
    """빨간 망토 길손"""
    LG=[leg(s*.10,.0,.62,.26,.26,ph+(0 if s>0 else PI),34,44) for s in(-1,1)];dz=-min(q[2].z for q in LG)+.03;A=AM[0];b=.015*math.sin(ph*2)*A;sw=.12*math.sin(ph)*A
    with at(0,0,dz+.03*abs(math.sin(ph))*A,0,5):
        for h,k,f,t in LG:
            pod([(*(h+V((0,0,.05))),.050,.055),(*k,.036,.045),(*f,.022,.028)],(0,-1,0),'brn','brn2',14,5);egg(f,.026,.030,.028,'brn2');d=V((0,-math.cos(t*.8),math.sin(t*.8)-.10));pod([(*(f+V((0,.03,.02))),.028,.032),(*(f+d*.08),.040,.030),(*(f+d*.21+V((0,0,-.012))),.004,.006)],(0,0,1),'brn2','brn',10,5)
        # 망토: 왼쪽 두 폭 위에 오른쪽 큰 폭을 여미고, 자락이 뒤로 흐른다
        def cape(a0,a1,r1,z1,m,o,hem=.0,sw_=0,lift=0,top=1.17,pw=1.25):
            def f(u,v):
                w=R(a0+(a1-a0)*u+sw_*v*v);r=.085+(r1-.085)*v**pw+o*(1+.9*v)+lift*v*v*u**3+.022*v*v*(1-2*abs(2*(u*2.5%1)-1));z=top-(top-z1-hem*math.sin(u*PI)-.05*math.sin(u*2*PI+ph)*0)*v;return(r*math.sin(w),-r*math.cos(w)*.92+.10*v*v,z)
            ps(f,30,16,m,.014)
        cape(95,275,.40,.50,'red3',.0,-.10,10+30*sw);cape(-150,-20,.40,.58,'red2',.012,-.06,-8,.03);cape(20,165,.40,.55,'red1',.026,-.08,14,.05);cape(-75,62,.38,.64,'red2',.052,-.10,-16-40*sw,.07)
        cape(150,215,.52,.46,'red1',.03,-.10,8,.0)
        # 목도리: 두른 띠와 접힌 자락
        for i,(m,z,r) in enumerate((('red1',1.13,.155),('red2',1.185,.140))):ps(lambda u,v:((r+.030*math.sin(v*PI))*math.sin(u*2*PI),-(r+.030*math.sin(v*PI))*math.cos(u*2*PI)+.0,z+.075*v-.03*math.cos(u*2*PI)),36,5,m,.012)
        dia((.115,-.262,.97),(.35,-1,.35),.070)
        egg((0,-.035,1.385+b),.190,.180,.190)
        for s in(-1,1):slit((s*.064,-.206,1.405+b),(s*.36,-1,.16),.016,.038);many([frm((s*.112,-.178,1.335+b),(s*.7,-1,-.1),None,(.026,.018,.005))],'bls',_sph(12,8))
        tube([(.022*math.cos(a),-.213,1.340+b+.013*math.sin(a)) for a in(PI+i/8*PI for i in range(9))],.0045,'ink')
        ps(lambda u,v:(lambda w,t:(.198*math.sin(t)*math.sin(w),-.02-.186*math.sin(t)*math.cos(w),1.39+b+.200*math.cos(t)))(R(62+236*u),R(5+100*v)),26,10,'brn2',.012)
        # 모자: 등줄기를 접은 큰 잎 두 장. 한쪽 끝이 높이 휘어 오른다
        z=1.52+b;SPN=[(-.66,.02,z-.10,.004),(-.47,.03,z+.05,.16),(-.22,.05,z+.18,.265),(.04,.07,z+.25,.275),(.28,.09,z+.32,.20),(.45,.11,z+.47,.115),(.53,.12,z+.67,.055),(.47,.09,z+.85,.004)]
        up=lambda t:(-.55*max(0,t-.35)/.65*2.2,.26,1)
        low=[(x,y+.01,zz-.045,w*1.13+.012) for x,y,zz,w in SPN];blade(low,up,'red1','red3',.62,40,8,None,.013,1.35);blade(SPN,up,'crm','crm2',.55,40,8,None,.014,1.35)
        dia((-.02,-.150,z+.205),(-.12,-.75,1),.075)
        # 금실 끝에 매단 마름모
        T=[(.13,.05,1.16),(.33,.20,1.10),(.52,.24,1.05+sw*.3),(.60,.22,.90),(.61+sw*.3,.20,.80)];tube([V(sp(T,i/30)) for i in range(31)],.013,'gold');dia((.61+sw*.35,.20,.71),(.6,-1,.3),.085)
def leafpair(p,d,L,w,up,m,cr=.3,bend=0,lay=None,side=0,n=22):
    d=V(d).normalized();U=V(up);U=(U-d*U.dot(d)).normalized();S=d.cross(U);P=[(*(V(p)+d*L*t+U*bend*L*math.sin(PI*t*.9)+S*side*L*t*t),w*math.sin(PI*t**.8)**.85+.003) for t in(0,.14,.3,.5,.7,.86,1)];blade(P,lambda t:U,m[0],m[1] if len(m)>1 else m[0],cr,n,5,lay)
sx_=lambda h:1 if h.x>0 else -1
def pio(ph):
    """물빛 사슴"""
    A=AM[0];b=.02*math.sin(ph*2)*A;LG=[leg(sx*.085,y,.74,.33,.33,ph+(0 if sx*sy>0 else PI)+(0 if sy<0 else .5),30,46)+(sy,) for sy,y in((-1,-.24),(1,.30)) for sx in(-1,1)];dz=-min(q[2].z for q in LG)+.03
    with at(0,0,dz+.05*abs(math.sin(ph))*A,0,-3+3*math.sin(ph)*A):
        for i,(h,k,f,t,sy) in enumerate(LG):
            pod([(*(h+V((-sx_(h)*.045,.02*sy,.27))),.004,.02),(*(h+V((0,.02*sy,.14))),.066,.12),(*(h+V((0,0,-.05))),.056,.085),(*k,.026,.036),(*(k.lerp(f,.6)),.020,.026),(*f,.022,.026)],(0,-1,0),'wht','wht2',20,6);pod([(*(f+V((0,.012,.03))),.026,.028),(*(f+V((0,-.035,-.03))),.020,.014)],(0,-1,.2),'tea1','tea1',6,4);egg(f+V((0,-.012,0)),.024,.026,.030,'tea1')
        # 몸통: 앞가슴이 부풀고 허리가 잘록한 두 장
        pod([(0,-.44,.98,.05,.09),(0,-.34,.93,.125,.20),(0,-.12,.90,.145,.195),(0,.12,.93,.125,.155),(0,.32,.92,.140,.185),(0,.46,.93,.06,.10)],(0,0,1),'wht','wht2',34,10)
        pod([(0,-.30,.92,.10,.17),(0,-.42,1.10,.085,.125),(0,-.50,1.27+b,.065,.095),(0,-.56,1.40+b,.055,.08)],(0,1,.4),'wht','wht2',22,8);egg((0,.44,.94),.105,.075,.12,'wht');egg((0,-.47,1.46+b),.075,.06,.075,'wht')
        # 갈기: 목에서 등으로 흘러내리는 결 여섯 장
        for i in range(6):
            t=i/5
            for s in(-1,1):p=V((s*.035,-.50+.30*t,1.42-.42*t+b*(1-t)));leafpair(p,(s*.34,.62+.2*t,-.50+.18*t),.30+.05*math.sin(t*PI),.075,(s*.9,-.1,.55),(('tea1','tea2','tea2','tea1','tea2','tea3')[i],),.25,.10)
        # 머리: 뾰족한 주둥이
        with at(0,-.58,1.46+b,0,6):
            pod([(0,.12,-.01,.05,.06),(0,.02,.03,.095,.100),(0,-.12,.0,.080,.075),(0,-.27,-.045,.036,.040),(0,-.35,-.055,.012,.018)],(0,0,1),'wht','wht2',24,8);egg((0,-.352,-.045),.022,.020,.017,'ink')
            for s in(-1,1):
                many([frm((s*.074,-.105,.048),(s*.9,-.55,.75),(0,-1,.3),(.036,.021,.010))],'ink',_sph(14,8));ball(s*.080,-.128,.062,.006,'glint')
                # 잎 귀: 안쪽에 흰 심을 덧댄 큰 잎
                wv=.10*math.sin(ph+.5)*A;leafpair((s*.05,.05,.07),(s*.60,.62,.62+wv),.68,.165,(s*.35,-.75,.6),('tea1','tea2') if s>0 else('tea2','tea1'),.34,.10,[(.12,.80,.55,'tea3')]);leafpair((s*.045,.03,.075),(s*.64,.44,.62+wv),.40,.060,(s*.35,-.8,.6),('wht',),.3,.08)
        dia((-.150,.27,.98),(-1,-.12,.35),.075);dia((.150,.27,.98),(1,-.12,.35),.075)
        # 꼬리: 물결처럼 말려 오르고 물방울이 떨어진다
        w=.08*math.sin(ph)*A;TL=[(0,.44,.98,.03),(.02+w,.62,.90,.085),(.04+w,.80,.93,.120),(.03,.94,1.10,.105),(0,.95,1.30,.065),(-.03,.88,1.44,.004)];blade(TL,lambda t:(.9,-.2,.5),'tea1','tea2',.35,34,6,[(.2,.95,.5,'tea3')])
def seria(ph):
    """밤하늘 치마의 이야기꾼"""
    A=AM[0];b=.02*math.sin(ph*2)*A;sw=.5*math.sin(ph)*A
    with at(0,0,.015+.015*abs(math.sin(ph))*A,0,0,2*math.sin(ph)*A):
        def skirt(a0,a1,r1,m,o,z1=.0,top=1.18,r0=.085,tw=0,cup=0,hm=0):
            def f(u,v):w=R(a0+(a1-a0)*u+(tw+sw*6)*v*v);r=r0+(r1-r0)*(.42*v+.58*v**2.6)+o*(.4+1.1*v)+cup*v**3*math.sin(u*PI);return(r*math.sin(w),-r*math.cos(w)+.06*v*v,top+(z1-top+hm*math.sin(u*PI)*v**2)*v)
            ps(f,30,20,m,.014)
        # 안치마 여섯 폭, 위에 휘감는 다섯 폭
        for i in range(6):skirt(i*60-34,i*60+34,.44,('nav1','lil','nav2','nav4','nav1','nav3')[i],.0+.010*(i%2),0,cup=.03)
        skirt(-120,-18,.44,'nav3',.030,.16,tw=26,cup=.05,hm=-.05);skirt(18,118,.44,'nav2',.030,.14,tw=-24,cup=.05,hm=-.05);skirt(-70,8,.42,'nav2',.050,.34,tw=34,cup=.05,hm=-.06);skirt(-2,66,.44,'nav4',.088,.30,tw=-14,cup=.03,hm=-.06);skirt(140,225,.46,'nav2',.036,.10,tw=14,cup=.05);skirt(-22,24,.40,'nav1',.030,.02,tw=0)
        for a in(-56,58,-150,150):w=R(a);p=V((.415*math.sin(w),-.415*math.cos(w)+.03,.30));egg(p,.016,.016,.016,'gold')
        # 가슴과 어깨
        pod([(0,.0,1.08,.082,.075),(0,-.005,1.20,.105,.080),(0,0,1.31,.115,.075),(0,0,1.38,.05,.045)],(0,-1,0),'nav1','nav1',14,8);pod([(0,0,1.33,.040,.040),(0,-.005,1.46,.036,.036)],(0,-1,0),'skin','skin',6,6);dia((0,-.098,1.27),(0,-1,.25),.055)
        for s in(-1,1):
            a=.10*math.sin(ph+(0 if s>0 else PI))*A;S=V((s*.10,0,1.32));E=V((s*.27,-.09-a,1.10));H_=V((s*.40,-.24-a,1.13+.02*s));pod([(*S,.040,.045),(*E,.036,.040),(*H_,.022,.024)],(0,0,1),'nav4','lil',16,5);egg(H_+V((s*.02,-.03,0)),.026,.036,.018)
            # 넓은 소매: 팔에서 늘어지는 휘어진 폭
            def slv(u,v):p=S.lerp(E,min(1,u*1.8)) if u<.55 else E.lerp(H_,(u-.55)/.45);return p+V((s*.05*v*u,.12*v*v*u+.02*v,-(.10+.46*u**1.3)*v+.05*v*u*math.sin(v*PI)))
            ps(slv,20,12,'lil',.012);ps(lambda u,v:slv(.25+.75*u,v*.80)+V((s*.018,-.016,0)),18,10,'nav4',.012)
        egg((0,-.03,1.575+b),.142,.136,.152)
        for s in(-1,1):slit((s*.053,-.160,1.585+b),(s*.4,-1,.14),.013,.026);many([frm((s*.088,-.136,1.535+b),(s*.7,-1,-.1),None,(.020,.014,.004))],'bls',_sph(12,8))
        tube([(.017*math.cos(a),-.165,1.530+b+.010*math.sin(a)) for a in(PI+i/8*PI for i in range(9))],.0038,'ink')
        # 머리칼: 가르마에서 뒤로 크게 말리는 물결 여덟 결
        z=1.60+b;wv=.05*math.sin(ph)*A
        ps(lambda u,v:(lambda th,a:(.166*math.sin(th)*math.sin(a),-.010-.156*math.sin(th)*math.cos(a),z-.02+.170*math.cos(th)))(R(1+105*v),R(62+236*u)),30,10,'nav1',.014)
        Hs=[([(.01,-.02,z+.165,.02),(-.09,-.115,z+.115,.060),(-.165,-.105,z-.01,.070),(-.205,-.03,z-.16,.055),(-.27,.02,z-.26,.004)],(-.5,-1,.6),'nav2','nav3'),([(.0,-.02,z+.165,.02),(.10,-.110,z+.105,.055),(.165,-.095,z-.02,.060),(.195,-.02,z-.16,.045),(.25,.03,z-.24,.004)],(.5,-1,.6),'nav3','nav2'),
            ([(0,.02,z+.10,.05),(-.17,.10,z+.20,.13),(-.36,.24,z+.16,.16),(-.52,.36,z-.04,.13),(-.52,.42,z-.26,.08),(-.40,.38,z-.34,.004)],(-.5,-.75,.7),'nav3','nav2'),([(0,.04,z+.06,.05),(-.15,.18,z+.03,.13),(-.30,.32,z-.14,.15),(-.36,.40,z-.38,.10),(-.24,.36,z-.54,.004)],(-.7,-.4,.5),'nav1','nav2'),
            ([(.02,.02,z+.10,.05),(.17,.12,z+.12,.11),(.28,.24,z-.02,.12),(.32,.32,z-.22,.09),(.24,.30,z-.38,.004)],(.6,-.7,.6),'nav2','nav1'),([(0,.02,z+.12,.05),(-.10,.08,z+.32,.12),(-.30,.18,z+.46,.13),(-.52,.28,z+.40,.10),(-.60,.32,z+.22,.055),(-.50,.30,z+.14,.026),(-.44,.28,z+.20,.004)],(-.4,-1,.5),'nav2','nav3'),
            ([(.02,.10,z+.06,.05),(.02,.26,z+.02,.14),(.0,.38,z-.18,.15),(-.02,.42,z-.42,.09),(.02,.36,z-.58,.004)],(.05,.9,.6),'nav3','nav1')]
        for P,u,m,m2 in Hs:blade([(x+wv*(abs(x)*2),y,zz,w) for x,y,zz,w in P],u,m,m2,.30,34,6,[(.12,.94,.42,'nav4' if m=='nav3' else 'nav3')] if P[1][3]>.08 else None)
        for s in(-1,1):dia((s*.150,-.090,1.46+b),(s*.8,-1,.1),.045,.014)
def momo(ph):
    """새싹 상자"""
    A=AM[0];b=.02*math.sin(ph*2)*A;LG=[leg(s*.15,0,.20,.07,.08,ph+(0 if s>0 else PI),34,36) for s in(-1,1)];dz=-min(q[2].z for q in LG)+.03
    with at(0,0,dz+.04*abs(math.sin(ph))*A,0,0,4*math.sin(ph)*A):
        for h,k,f,t in LG:pod([(*(h+V((0,0,.08))),.075,.080),(*(f+V((0,-.01,0))),.055,.060)],(0,-1,0),'grn1','grn1',8,6)
        # 둥근 모서리 상자를 네 폭으로 두른다. n승 원으로 모서리를 굴린다
        W,D,z0,z1=.40,.37,.17,.92+b
        def wall(a,v,o=0):
            e=.42;c,s=math.cos(a),math.sin(a);sq=lambda x:math.copysign(abs(x)**e,x);t=2*v-1;k=(1-abs(t)**5)**.30 if abs(t)<1 else 0;k=.80+.20*k;return V(((W+o)*sq(s)*k,-(D+o)*sq(c)*k,z0+(z1-z0)*v))
        def pan(a0,a1,v0,v1,m,o,ct=None,n=30):ps(lambda u,v:wall(R(a0+(a1-a0)*u),(v0+(v1-v0)*v) if ct is None else v0+(ct(u)-v0)*v,o),n,14,m,.014)
        pan(38,322,0,1,'grn1',0,None,60);pan(-46,46,0,1,'skin',.0)
        # 앞쪽 얼굴 둘레를 덮는 휘어진 종이
        pan(-150,-26,0,1,'grn2',.016,lambda u:1.0 if u<.86 else 1-.55*((u-.86)/.14)**2);pan(28,150,0,1,'grn1',.016,lambda u:1.0 if u>.14 else 1-.55*((.14-u)/.14)**2)
        pan(-95,0,0,1,'grn2',.032,lambda u:.34*math.sin(PI*min(1,u*.96+.04))**.8+.02);pan(-12,92,0,1,'grn1',.040,lambda u:.38*math.sin(PI*u)**.7+.02);pan(95,190,0,1,'grn3',.032,lambda u:.50*math.sin(PI*u)**.7+.02);pan(-190,-95,0,1,'grn3',.036,lambda u:.46*math.sin(PI*u)**.7+.02)
        for s in(-1,1):slit(V((s*.085,wall(0,.60).y-.004,wall(0,.60).z)),(0,-1,.1),.020,.050);many([frm(V((s*.175,wall(0,.5).y-.003,wall(0,.44).z)),(0,-1,0),None,(.032,.022,.004))],'bls',_sph(12,8))
        tube([V((.028*math.cos(a),wall(0,.5).y-.006,wall(0,.47).z+.018*math.sin(a))) for a in(PI+i/8*PI for i in range(9))],.006,'ink')
        dia(wall(R(-76),.60,.040),(-1,-.25,.1),.080);dia(wall(R(76),.60,.040),(1,-.25,.1),.080)
        # 뚜껑: 가운데에서 흘러내리는 잎 아홉 장
        ps(lambda u,v:((W*.80*v)*math.sin(u*2*PI),-(D*.80*v)*math.cos(u*2*PI),z1+.035*(1-v*v)),40,6,'grn3',.014)
        for i in range(9):
            a=i*40+12;w=R(a);q=wall(w,.97,.030);c=V((0,0,z1+.07));e=wall(w,(.74 if 60<a%360<300 else .88)-.06*(i%2),.055);P=[(*c,.02),(*(c.lerp(q,.55)+V((0,0,.035))),.135),(*(q+V((0,0,.018))),.150),(*(q.lerp(e,.55)+(q-c).normalized()*.018),.105),(*e,.004)];blade(P,lambda t,d=V((math.sin(w),-math.cos(w),0)):V((0,0,1))*(1-t)+d*t*1.3+V((0,0,.05)),('grn3','grn4','grn2')[i%3],None,.10,22,5)
        # 큰 잎 둘: 등줄기를 접고 짙은 결을 덧댄다
        wv=.05*math.sin(ph)*A;z=z1+.05
        blade([(0,.01,z,.020),(-.05,.03,z+.14,.030),(-.17+wv,.05,z+.36,.150),(-.17+wv,.06,z+.62,.235),(-.02+wv,.06,z+.88,.190),(.20+wv,.05,z+1.06,.090),(.36+wv,.04,z+1.13,.004)],(-.45,-1,.25),'grn4','grn3',.30,40,8,[(.18,.80,.75,'grn2')])
        blade([(.02,-.01,z,.018),(.07,-.02,z+.13,.026),(.18-wv,-.05,z+.28,.110),(.36-wv,-.08,z+.40,.165),(.56-wv,-.10,z+.44,.110),(.74-wv,-.12,z+.40,.004)],(-.10,-.8,.9),'grn3','grn4',.32,34,8,[(.15,.75,.7,'grn2')])
def pop(ph):
    """주황 말썽쟁이"""
    A=AM[0];b=.03*math.sin(ph*2)*A;LG=[leg(s*.13,0,.50,.21,.23,ph+(0 if s>0 else PI),42,62) for s in(-1,1)];dz=-min(q[2].z for q in LG)+.03
    with at(0,0,dz+.06*abs(math.sin(ph))*A,0,0,6*math.sin(ph)*A):
        for h,k,f,t in LG:
            pod([(*(h+V((0,0,.10))),.055,.060),(*k,.036,.042),(*f,.022,.026)],(0,-1,0),'brn','brn2',14,5);egg(f,.026,.030,.028,'brn2');d=V((0,-math.cos(t*.8),math.sin(t*.8)-.05));pod([(*(f+V((0,.03,.02))),.024,.030),(*(f+d*.08),.034,.026),(*(f+d*.19),.004,.006)],(0,0,1),'brn2','brn',10,5)
        C=V((0,0,.90+b));Rr=.40
        def S_(a,t,o=0):a=R(a);t=R(t);r=Rr+o;return C+V((r*math.sin(t)*math.sin(a),-r*math.sin(t)*math.cos(a),r*math.cos(t)))
        # 얼굴 한 장, 그 위로 여며 감는 다섯 폭
        ps(lambda u,v:S_(-62+124*u,.5+90*v,0),28,16,'skin',.014)
        def wrap(a0,a1,top,bot,m,o):
            """top(u),bot(u): 위아래 재단선(도)"""
            ps(lambda u,v:S_(a0+(a1-a0)*u,top(u)+(bot(u)-top(u))*v,o),36,18,m,.014)
        wrap(48,312,lambda u:.5,lambda u:176,'or2',.0);wrap(-180,-38,lambda u:.5+30*u**6,lambda u:176,'or1',.014);wrap(38,180,lambda u:.5+30*(1-u)**6,lambda u:176,'or2',.018)
        wrap(-100,64,lambda u:58+44*u-16*math.sin(u*PI),lambda u:176,'or2',.030);wrap(-64,104,lambda u:112-56*u-10*math.sin(u*PI),lambda u:176,'or1',.044);wrap(-40,90,lambda u:140-20*u,lambda u:176,'or3',.058);wrap(120,250,lambda u:70+40*u,lambda u:176,'or1',.030)
        for s in(-1,1):q=S_(15*s,58,.010);slit(q,q-C,.016,.042)
        q=S_(16,95,.066);dia(q,q-C,.095)
        for s in(-1,1):
            h,k,f=arm(s,.40,-.05,.93+b,.19,.19,ph+(PI if s>0 else 0),36,64,20);f=k+V((s*.10,-.06,.15 if s>0 else .05));pod([(*h,.034,.038),(*k,.030,.032),(*f,.020,.022)],(0,-1,0),'brn','brn2',14,5);pod([(*f,.020,.018),(*(f+V((s*.06,-.03,.012))),.028,.016),(*(f+V((s*.14,-.05,.03))),.003,.004)],(0,0,1),'brn2','brn',8,5)
        # 돌돌 말린 뿔과 번개 뿔
        P=[(-.17,.02,C.z+.30),(-.25,.02,C.z+.55)];c0=V((-.40,.02,C.z+.52))
        for i in range(27):t=i/26;a=.10+t*3.6*PI;r=.205*(1-t*.80);P.append((c0.x+r*math.cos(a)*.95,.02,c0.z+r*math.sin(a)*1.05+.06*(1-t)))
        ribbon([P[0],P[0],(-.185,.02,C.z+.42)]+P[2:],lambda t:(0,.085*(1-.45*t),0),'or1',90,.020)
        Z=[(.16,C.z+.30),(.20,C.z+.52),(.33,C.z+.50),(.29,C.z+.68),(.45,C.z+.64),(.42,C.z+.82),(.55,C.z+.98)]
        def zig(u,v):k=u*(len(Z)-1);i=min(len(Z)-2,int(k));t=k-i;x,z=(Z[i][q]+(Z[i+1][q]-Z[i][q])*t for q in(0,1));return(x,.02+(2*v-1)*.080*(1-.75*u),z)
        o=ps(zig,36,3,'or4',.022,20)
