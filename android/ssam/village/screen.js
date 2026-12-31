import {workshop} from './craft.js';
// 쌤 안의 마을. 처음 만든 판의 그림과 땅, 새 돈 규칙(engine.js)을 앱에서 쓰게 이은 것. 무엇을 할지는 폰 안의 Gemma가 고른다
import {brain as GB,app as APP} from './brain.js';
import * as T from 'three';
import {mergeGeometries} from 'three/addons/utils/BufferGeometryUtils.js';
const $=i=>document.getElementById(i),calm=matchMedia('(prefers-reduced-motion:reduce)');
T.ColorManagement.enabled=false; // colours are mixed as painted, not as light
const P={or:'#cf7a45',co:'#c4543f',pk:'#d99a88',te:'#2f7d7c',gr:'#5f8a4c',bl:'#2f4a62',ye:'#d59a35',cr:'#ecd6b0',wh:'#f1e4cb',nv:'#2f3448',wa:'#5fb0ae',wi:'#6e4226'};
const crewFrames={};
const SKY=[
 ['7ccabd','fff0be','df8b72','704654'],['e99399','ffdbad','975881','673565'],
 ['80b8a5','ffde98','477565','684737'],['528adb','fad9ea','6cbfde','485aa8'],
 ['0d1b55','46569b','19285a','364473'],['76a7a1','f7d294','805948','634743'],
 ['74d0d3','ffe2ba','e68f9a','98577c'],['293a52','ce955e','3b3141','514264']
].map(row=>Object.fromEntries(row.map((v,i)=>['abcs'[i],'#'+v])));
const KIND=[['꽃 정원','수학',3,8],['물의 뜰','영어',4,7],['별 보는 집','과학',2,6],['작은 극장','국어',5,6],['등대','사회',1,6],['나무의 방','역사',2,5],['바람개비 탑','한문',1,4],['종탑','음악',3,5]];
const U={sa:{value:new T.Color()},sb:{value:new T.Color()},sc:{value:new T.Color()},sh:{value:new T.Color()},res:{value:new T.Vector2()},sx:{value:0},ti:{value:0},nt:{value:0},fg:{value:0},rain:{value:0},snow:{value:0},tt:{value:new T.Color()},rg:{value:1/259}};
const SKYFN=`uniform vec3 sa,sb,sc,sh,tt;uniform vec2 res;
vec3 sky(vec2 f){
 vec2 q=f/res;float glow=length((q-vec2(.28,.76))*vec2(res.x/res.y,1.));
 return mix(mix(sc,sb,smoothstep(-.1,.61,q.y)),sa,smoothstep(.54,1.,q.y))+vec3(.13,.09,.035)*exp(-8.*glow);
}
float gn(vec2 f){return (fract(52.9829*fract(dot(f,vec2(.06711,.00584))))-.5)/160.;}`;
const art=(u,mip,wrap)=>{if(!u||typeof Image==="undefined")return null;const t=new T.Texture(),i=new Image();t.flipY=false;t.generateMipmaps=!!mip;t.minFilter=mip?T.LinearMipmapLinearFilter:T.LinearFilter;t.wrapS=t.wrapT=wrap?T.RepeatWrapping:T.ClampToEdgeWrapping;t.colorSpace=T.NoColorSpace;i.onload=()=>{t.image=i;t.needsUpdate=true;arts++;dirty_=1};i.src=u;return t};let arts=0,dirty_=1;
const rn=new T.WebGLRenderer({canvas:$('c'),antialias:true,powerPreference:'high-performance'});
rn.outputColorSpace=T.LinearSRGBColorSpace;
let craft;
const pal_=k=>{craft??=workshop({T,box,cyl,sph,cone,put,off,wall,P,hs});craft.use(k)};
const sc=new T.Scene(),cam=new T.OrthographicCamera(-1,1,1,-1,1,260);
const sun=new T.DirectionalLight('#fff',Math.PI);sc.add(sun,sun.target);sun.shadow.mapSize.set(2048,2048);Object.assign(sun.shadow.camera,{left:-22,right:22,top:19,bottom:-19,near:1,far:150});sun.shadow.bias=-.0008;sun.shadow.normalBias=.04;sun.shadow.radius=3;
// Procedural sky. Buildings and terrain have their own depth.
let skyM;{const m=skyM=new T.Mesh(new T.PlaneGeometry(2,2),new T.ShaderMaterial({uniforms:U,depthTest:false,depthWrite:false,vertexShader:'void main(){gl_Position=vec4(position.xy,1.,1.);}',fragmentShader:SKYFN+`uniform float nt,ti;
float h1(float n){return fract(sin(n*91.7)*4375.5);}
void main(){vec2 f=gl_FragCoord.xy,p=f/res.y;vec3 k=sky(f);for(int i=0;i<2;i++){float z=float(i);vec2 g=p*(17.+z*13.),d=floor(g),e=fract(g)-.5;float r=h1(d.x*1.7+d.y*13.1+z*5.);k+=nt*step(.86,r)*step(.5,p.y)*(.5+.5*sin(ti*(.6+r)+r*40.))*vec3(1.,.88,.6)*.7*smoothstep(.09,.02,length(e-vec2(r-.9,fract(r*31.)-.5)*.6));}gl_FragColor=vec4(k+gn(f),1.);}`}));m.frustumCulled=false;m.renderOrder=-9;sc.add(m)}
// 한 재질로 모두 그린다: 구운 조각은 그림에서, 움직이는 작은 것은 물감 칠한 골판지처럼 그 자리에서 칠한다
const RISEV=`{float q=clamp(pr*1.9-dl*.9,0.,1.);q=1.-pow(1.-q,3.);transformed.y-=(1.-q)*(9.+dl*7.);}`;
const zero={value:0},one_={value:1},VS=`attribute vec3 col,ce;attribute vec4 tx;attribute float dl;uniform float pr,fl;uniform vec2 ur;varying vec3 vC,vE,vW,vN;varying vec4 vT;varying float vS;
void main(){vec3 transformed=position;${RISEV}vC=col;vE=ce;vT=tx;if(fl>.5&&tx.x>=0.)vT.x=ur.x+ur.y-tx.x;vW=(modelMatrix*vec4(transformed,1.)).xyz;vN=mat3(modelMatrix)*normal;vS=length(modelMatrix[1].xyz);gl_Position=projectionMatrix*viewMatrix*vec4(vW,1.);}`,
FS=SKYFN+`uniform sampler2D crewMap;uniform float pose,region,scenery,base,bz,mu,nt,rg;
varying vec3 vC,vE,vW,vN;varying vec4 vT;varying float vS;
float hash2(vec2 p){vec3 p3=fract(vec3(p.xyx)*.1031);p3+=dot(p3,p3.yzx+33.33);return fract((p3.x+p3.y)*p3.z);}
void main(){
 vec3 k;float al=1.,dz=0.,em=0.;
 if(vT.z>900.5&&vT.x>=0.){
  vec4 pic=texture2D(crewMap,vT.xy+vec2(0.,pose/3.));if(pic.a<.27)discard;
  al=pic.a;k=pic.rgb;dz=2.25;em=.94;
 }else{
  vec3 n=normalize(vN),a=abs(n);
  vec2 q=a.y>a.x&&a.y>a.z?vW.xz:a.x>a.z?vW.zy:vW.xy;
  float L=dot(n,normalize(vec3(-.54,.94,.71)));
  float grain=hash2(floor(q*44.))-.5,bevel=min(-1.-vT.x-abs(vT.y),vT.z-abs(vT.w));
  float sheen=pow(max(0.,dot(n,normalize(vec3(.12,1.,.8)))),10.);
  k=vC*mix(vec3(.64,.61,.74),vec3(1.11,1.05,.97),smoothstep(-.43,.81,L));
  if(region==0.){
   k*=1.+.085*grain+.032*sin(q.x*7.+q.y*5.);
   k+=.13*(1.-smoothstep(0.,.032,bevel));
  }else if(region==1.){
   vec2 st=q*vec2(4.5,6.);float knit=sin(6.283*(st.y+.52*abs(fract(st.x)-.5)*2.));
   k*=.99+.095*knit+.052*grain;k+=.05*sheen;
  }else if(region==2.){
   float t=44.*q.x+sin(q.y*3.)+.6*sin(q.y*4.+q.x*9.);
   k*=1.+.05*sin(t)+.027*sin(t*2.3)+.07*grain;k+=.12*sheen;
  }else if(region==3.){
   k+=vec3(.08,.15,.22)*(.56+.44*cos(5.*q.y+q.x))+sheen*.28+.1*(1.-smoothstep(.0,.071,bevel));
  }else if(region==4.){
   k+=.32*sheen;k+=.075*(1.-smoothstep(.0,.032,bevel));
  }else if(region==5.){
   k*=.97+.17*grain+.04*sin(q.y*36.);k+=.27*sheen;
   k=mix(k,vec3(.65,.28,.12),.26*step(.87,hash2(floor(q*9.))));
  }else if(region==6.){k+=.08*sheen+.025*sin(q.x*9.+sin(q.y*7.))+.042*grain;}
  else{k*=1.+.11*grain+.036*sin(q.y*52.);k+=vec3(.39,.27,.16)*sheen+.08*(1.-smoothstep(.0,.025,bevel));}
  if(vC.r>.98&&vC.g>.71&&vC.g<.84&&vC.b<.48){
   em=1.;k=mix(k,vec3(1.,.79,.32),.77);k+=vec3(.11,.08,.025)*nt;
  }
 }
 vec3 sk=sky(gl_FragCoord.xy);
 k*=mix(vec3(1.),vec3(.64,.68,.86),nt*(1.-em));
 if(scenery<.5)k=mix(sk,k,smoothstep(-8.,-3.7,(vW.y-base)/bz));
 k=mix(k,sk,mu);
 gl_FragColor=vec4(k+gn(gl_FragCoord.xy),al);gl_FragDepth=gl_FragCoord.z-dz*rg;}`,
crewMap={value:art(window.MON_TEXTURE,1)},
paint=(pr,base,mu=zero)=>{const m=new T.ShaderMaterial({uniforms:{...U,crewMap,region:{value:base.k||0},scenery:{value:base.scenery||0},pose:{value:0},pr,base,mu,bz:base.sz||one_,fl:{value:0},ur:{value:new T.Vector2()}},vertexShader:VS,fragmentShader:FS,side:T.DoubleSide});m.alphaToCoverage=true;return m};
const depth=()=>null;
// ---- geometry kit; every piece is baked into one mesh per space
let bin=[],off=new T.Matrix4(),dly=0;const O=new T.Object3D(),K=new T.Color();
let surfacePalette=false;
const put=(g,c,x,y,z,r,s)=>{const bx=g.type=='BoxGeometry'&&g.parameters;g=g.index?g.toNonIndexed():g;const uv=g.attributes.uv;O.position.set(x,y,z);O.rotation.set(...(r||[0,0,0]));O.scale.set(...(s||[1,1,1]));O.updateMatrix();const n=g.attributes.position.count,a=new Float32Array(n*3),d=new Float32Array(n).fill(dly),t=new Float32Array(n*4);
 for(let i=0;i<n;i++){let w=60,h=60,u=0,v=0;if(bx){const f=Math.floor(i/6);w=f<2?bx.depth:bx.width;h=f==2||f==3?bx.depth:bx.height;u=(uv.getX(i)-.5)*w;v=(uv.getY(i)-.5)*h}t[i*4]=-1-w/2;t[i*4+1]=u;t[i*4+2]=h/2;t[i*4+3]=v}
 g.applyMatrix4(O.matrix);g.applyMatrix4(off);g.deleteAttribute('uv');K.set(c);
 if(surfacePalette&&!Object.values(P).includes(c)){
  const l=K.r*.3+K.g*.55+K.b*.15;
  const dye=l<.28?P.nv:l<.44?P.co:l<.64?P.or:l<.79?P.cr:P.wh;
  K.lerp(new T.Color(dye),.62);
 }
 for(let i=0;i<n;i++){a[i*3]=K.r;a[i*3+1]=K.g;a[i*3+2]=K.b}g.setAttribute('col',new T.BufferAttribute(a,3));g.setAttribute('ce',new T.BufferAttribute(new Float32Array(n*3),3));g.setAttribute('tx',new T.BufferAttribute(t,4));g.setAttribute('dl',new T.BufferAttribute(d,1));bin.push(g)};
// 카메라를 향하는 몬 스프라이트
const RV=[.70711,0,-.70711],UV_=[-.40825,.8165,-.40825],ov=new T.Vector3();let fig_=null;
const spr=(k,x,y,z,ca='#ffffff',ce=ca,q=1)=>{const m=crewFrames[k];if(!m)return 0;let [u0,v0,u1,v1,cx,cy,w,h,lo,hi]=m;
 ov.set(x,y,z).applyMatrix4(off);const p=[],n=[],t=[],a=[],e=[],A=new T.Color(ca),E=new T.Color(ce);
 for(const[i,j]of[[0,0],[1,0],[1,1],[0,0],[1,1],[0,1]]){const X=(cx+(i-.5)*w)*q,Y=(cy+(j-.5)*h)*q;p.push(ov.x+RV[0]*X+UV_[0]*Y,ov.y+UV_[1]*Y,ov.z+RV[2]*X+UV_[2]*Y);n.push(.57735,.57735,.57735);t.push(i?u1:u0,j?v0:v1,lo>=900?lo:lo*q,hi>=900?hi:hi*q);a.push(A.r,A.g,A.b);e.push(E.r,E.g,E.b)}
 const g=new T.BufferGeometry(),F=(k,d,s)=>g.setAttribute(k,new T.Float32BufferAttribute(d,s));F('position',p,3);F('normal',n,3);F('col',a,3);F('ce',e,3);F('tx',t,4);F('dl',Array(6).fill(dly),1);bin.push(g);return 1};
// 8 sets of four characters in three pose banks
const FIG=32,figure=s=>{
 const i=s%FIG,u=i%8/8,v=Math.floor(i/8)/12,k='crew'+i;
 crewFrames[k]=[u,v,u+1/8,v+1/12,0,1.18,2.36,2.36,901,901];
 spr(k,0,.02,0);fig_=[u,u+1/8]
},DV=new T.Vector3(1,1,1).normalize(),qf=new T.Quaternion();
// 종이 인형처럼 늘 이쪽을 보고, 가는 쪽으로 뒤집히고, 걸을 때 기우뚱한다
const puppet=(m,par,r,tilt,o)=>{const h=Math.sin(r)-Math.cos(r);if(Math.abs(h)>.3)o.fl=h>0?0:1;m.material.uniforms.fl.value=o.fl||0;qf.setFromAxisAngle(DV,tilt);m.quaternion.copy(par.quaternion).invert().multiply(qf)};
const box=(x,y,z,w,h,d,c)=>put(new T.BoxGeometry(w,h,d),c,x,y+h/2,z);
const cyl=(x,y,z,a,b,h,c,n=36)=>put(new T.CylinderGeometry(a,b,h,Math.min(n,12)),c,x,y+h/2,z);
const sph=(x,y,z,r,c,s)=>put(new T.SphereGeometry(r,10,6),c,x,y,z,null,s);
const dome=(x,y,z,r,c,s)=>put(new T.SphereGeometry(r,12,6,0,6.2832,0,Math.PI/2),c,x,y,z,null,s);
const cone=(x,y,z,r,h,c,n=36)=>put(new T.ConeGeometry(r,h,Math.min(n,12)),c,x,y+h/2,z,n==4?[0,Math.PI/4,0]:null);
const ring=(x,y,z,r,t,c,rot)=>put(new T.TorusGeometry(r,t,5,14),c,x,y,z,rot);
const arc=(g,w,h,hx=0,hy=0)=>{const r=w/2;g.moveTo(hx-r,hy);g.lineTo(hx+r,hy);g.lineTo(hx+r,hy+h-r);g.absarc(hx,hy+h-r,r,0,Math.PI,false);g.lineTo(hx-r,hy);return g};
const wall=(x,y,z,w,h,d,c,holes,turn)=>{const q=new T.Shape();q.moveTo(-w/2,0);q.lineTo(w/2,0);q.lineTo(w/2,h);q.lineTo(-w/2,h);q.lineTo(-w/2,0);for(const[a,b,e,f=0]of holes)q.holes.push(arc(new T.Path(),b,e,a,f+.002));const g=new T.ExtrudeGeometry(q,{depth:d,bevelEnabled:false,curveSegments:6});g.translate(0,0,-d/2);put(g,c,x,y,z,turn?[0,Math.PI/2,0]:null)};
const door=(x,y,z,w,h,c,turn)=>put(new T.ExtrudeGeometry(arc(new T.Shape(),w,h),{depth:.02,bevelEnabled:false,curveSegments:16}),c,x,y,z,turn?[0,Math.PI/2,0]:null);
const slit=(x,y,z,c,turn,n=3)=>{for(let i=0;i<n;i++)door(turn?x:x+(i-(n-1)/2)*.34,y,turn?z+(i-(n-1)/2)*.34:z,.17,.5,c,turn)};
const teeth=(x,y,z,w,c)=>{for(let i=0;i<5;i++)for(const e of[-1,1]){const t=(i/4-.5)*(w-.2);box(x+t,y,z+e*(w/2-.1),.2,.22,.2,c);if(i%4)box(x+e*(w/2-.1),y,z+t,.2,.22,.2,c)}};
const tower=(x,z,w,h,c,trim)=>{box(x,0,z,w,h,w,c);box(x,h,z,w+.2,.16,w+.2,trim);box(x,h*.52,z,w+.08,.09,w+.08,trim)};
const plat=(c,trim,f,rnd)=>{dly=0;box(0,-.26,0,5,.26,5,trim);box(0,-.4,0,4.7,.14,4.7,c);box(0,-1.5,0,4.5,1.1,4.5,c);
 for(let i=-2;i<=2;i++){door(i*.86,-1.42,2.25,.5,.8,f);door(2.25,-1.42,i*.86,.5,.8,f,1)}box(0,-1.62,0,4.75,.12,4.75,trim);
 for(const[a,b,l,w]of[[-1.65,1.65,9,.9],[1.65,1.65,9,1.05],[1.65,-1.65,9,.9],[.1,.1,9,1.2]]){box(a,-1.62-l,b,w,l,w,c);for(const q of[.35,.55])box(a,-1.62-q,b,w+.18-q*.2,.12,w+.18-q*.2,trim)}
 for(let i=0;i<3;i++){const a=-1+rnd()*2,l=.7+rnd()*1.6;box(a,-1.62-l,2.0,.3,l,.3,c);box(2.0,-1.62-l*.8,a,.3,l*.8,.3,c)}
 const g=.03;for(const e of[-1,1]){box(e*2.28,0,0,.05,g,4.6,c);box(0,0,e*2.28,4.6,g,.05,c)}};
const daisy=(x,z,h,c)=>{cyl(x,0,z,.02,.025,h,P.gr,6);for(let i=0;i<7;i++){const t=i*.898;put(new T.SphereGeometry(.075,8,6),c,x+Math.cos(t)*.12,h,z+Math.sin(t)*.12,null,[1,.5,1])}put(new T.SphereGeometry(.07,8,6),P.ye,x,h+.03,z)};
const bed=(x,z,c,f,r)=>{box(x,0,z,1.35,.3,1.35,c);box(x,.3,z,1.15,.03,1.15,P.gr);for(let i=0;i<6;i++)daisy(x-.4+(i%3)*.4+r()*.12,z-.28+(i>2?.5:0)+r()*.12,.62+r()*.65,f)};
const pine=(x,z,s,c)=>{cyl(x,0,z,.05*s,.07*s,.4*s,P.wi,10);sph(x,.95*s,z,.36*s,c,[1,1.75,1])};
// ---- people of this world. Slim, faceless, told apart by outline and by what they carry. They face +z.
const mL=(pts,c,x=0,y=0,z=0,s=null,r=null,n=40)=>put(new T.LatheGeometry(pts.map(p=>new T.Vector2(...p)),n),c,x,y,z,r,s);
const mC=(a,b,r,c,r2=r)=>{const A=new T.Vector3(...a),B=new T.Vector3(...b),d=B.clone().sub(A),g=new T.CylinderGeometry(r2,r,d.length(),12);g.applyQuaternion(new T.Quaternion().setFromUnitVectors(new T.Vector3(0,1,0),d.normalize()));put(g,c,(A.x+B.x)/2,(A.y+B.y)/2,(A.z+B.z)/2)};
const mB=(x,y,z,w,h,d,c,r=null)=>put(new T.BoxGeometry(w,h,d),c,x,y,z,r);
const IV='#fff3df',TA='#dca079',BR='#8d533c',DP='#43283f',PB='#cfe3e6',INK='#2b2350';
const mLeg=(c=INK,h=.4,dx=.065)=>{for(const e of[-1,1]){mC([e*dx,.03,0],[e*dx,h,0],.024,c);sph(e*dx,.025,.035,.04,c,[.8,.55,1.6])}};
const mH=(y,skin,hair,k=1)=>{sph(0,y,.012,.112*k,skin,[.88,1.12,.9]);if(hair)sph(0,y+.018*k,-.03,.122*k,hair,[.95,1.1,.92])};
const mA=(c,y=.86,to=[.2,.56,.06],to2=null,hand=IV)=>{for(const e of[1,-1]){const q=e>0?to:(to2||[-to[0],to[1],to[2]]);mC([e*.075,y,0],q,.026,c,.02);sph(...q,.03,hand)}};
const FR=[
['토리봉','꽃밭의 첫 줄을 심는 사람','walk',()=>{mLeg();for(let i=0;i<7;i++){const t=i*.8976;put(new T.SphereGeometry(.13,18,12),i%2?'#f26d5b':'#e2503f',Math.sin(t)*.13,.52,Math.cos(t)*.13,[Math.cos(t)*.32,0,-Math.sin(t)*.32],[.85,1.75,.6])}mL([[0,.6],[.1,.62],[.075,.86],[.05,.93],[0,.94]],IV);mA('#f26d5b',.87,[.2,.62,.1]);mH(1.04,TA,DP);mL([[0,0],[.15,0],[.13,.1],[.05,.24],[.012,.3],[.012,.42],[0,.42]],'#2f8f73',0,1.1,-.02);}],
['퐁이','물길이 갈 곳을 듣는 사람','walk',()=>{mL([[0,.02],[.3,.02],[.24,.2],[.13,.56],[.075,.88],[0,.95]],'#1d8f99');mL([[.301,.02],[.246,.19],[.24,.2],[0,.2]],'#8fe0d6');mL([[0,.86],[.15,.88],[.17,1.02],[.12,1.18],[.05,1.34],[0,1.5]],'#27a7ac');sph(0,1.03,.105,.095,PB,[.85,1.15,.55]);mA('#1d8f99',.8,[.2,.58,.14],[-.2,.58,.14],PB);sph(0,.6,.2,.085,'#c9fff6');}],
['별콩','하늘의 자리를 재는 사람','float',()=>{mL([[0,.04],[.2,.05],[.17,.3],[.1,.7],[.07,.92],[0,.96]],'#3a3f9e');for(const[x,y]of[[-.08,.3],[.06,.45],[-.02,.62],[.1,.24]])sph(x,y,.17-y*.12,.014,'#ffe08a');mA('#3a3f9e',.88,[.22,.98,.1],[-.16,.6,.08]);mH(1.06,IV,'#24245e');put(new T.TorusGeometry(.2,.018,10,40),'#f7c83c',0,1.27,-.03);sph(0,1.27,-.03,.05,'#ffe9a0');mC([.22,.98,.1],[.22,1.42,.1],.01,'#f7c83c');sph(.22,1.45,.1,.035,'#f7c83c');}],
['막둥이','사람들을 불러 모으는 사람','walk',()=>{mLeg('#57204f');mL([[0,.36],[.3,.36],[.12,.66],[.07,.9],[0,.95]],'#e2486a',0,0,0,null,null,8);for(let i=0;i<8;i+=2){const t=i*.785;mC([Math.sin(t+.39)*.27,.37,Math.cos(t+.39)*.27],[Math.sin(t+.39)*.11,.68,Math.cos(t+.39)*.11],.022,'#ffd08a')}ring(0,.92,0,.1,.035,'#ffd08a',[1.57,0,0]);mA('#e2486a',.87,[.3,1.02,.06],[-.3,1.0,.06]);mH(1.06,TA,'#57204f');mC([0,1.15,-.05],[.16,1.52,-.16],.03,'#ffd08a',.006);mC([0,1.15,-.05],[-.12,1.44,-.2],.03,'#f58a3c',.006);}],
['갯돌','값을 정하고 셈하는 사람','walk',()=>{mLeg();mL([[0,.3],[.23,.3],[.2,.6],[.1,.88],[0,.95]],'#2f6fb0');mB(0,.6,.16,.3,.05,.16,'#ffcf86');for(const[x,c]of[[-.09,'#f26d5b'],[0,'#ffe08a'],[.09,'#3aa884']])sph(x,.66,.17,.045,c);mA('#2f6fb0',.87,[.15,.62,.16]);mH(1.05,BR,INK);for(let i=0;i<4;i++)mL([[0,0],[.17-i*.04,0],[.15-i*.04,.07],[0,.08]],i%2?'#fff3df':'#f58a6c',i*.012,1.12+i*.07,-.02-i*.008);}],
['뿌리사슴','숲의 나이를 세는 사람','walk',()=>{for(const[y,r,c]of[[.04,.3,'#1f6b57'],[.3,.24,'#2f8a68'],[.55,.17,'#55a97a']])mL([[0,0],[r,0],[r*.45,.36],[0,.4]],c,0,y,0,null,null,9);mH(1.03,TA,'#5b3440');for(let i=0;i<5;i++){const t=(i-2)*.42;put(new T.SphereGeometry(.055,12,10),i%2?'#7cc48a':'#2f8a68',Math.sin(t)*.13,1.2+Math.cos(t)*.05,-.02,[0,0,-t],[.6,1.9,.35])}mA('#1f6b57',.82,[.21,.6,.08]);mC([.21,.02,.08],[.21,1.3,.08],.014,'#6b3f36');}],
['솜구름','바람의 길을 읽는 사람','float',()=>{mL([[0,.1],[.17,.14],[.12,.55],[.065,.88],[0,.94]],IV);mH(1.04,PB,'#6f7fc0');ring(0,.9,0,.085,.04,'#f7a24a',[1.57,0,0]);for(let i=0;i<6;i++)put(new T.SphereGeometry(.07,14,10),i%2?'#f7a24a':'#f58a3c',-.05-i*.03,.9+Math.sin(i*1.1)*.05,-.12-i*.1,[0,.2,0],[.45,.75,1.15]);mL([[0,0],[.2,0],[.12,.05],[.02,.12],[0,.13]],'#6f7fc0',0,1.12,-.01);mA(IV,.86,[.24,.8,.04],[-.24,.8,.04],PB);}],
['딸랑이','쉴 자리를 펴 주는 사람','walk',()=>{mL([[0,.02],[.27,.02],[.28,.12],[.2,.5],[.1,.84],[0,.92]],'#8a78c4');mL([[0,.84],[.19,.82],[.2,.95],[.16,1.14],[.08,1.28],[0,1.33]],'#a493dc');sph(0,1.02,.13,.095,IV,[.9,1.1,.5]);mC([0,1.3,-.03],[-.02,1.42,-.2],.05,'#a493dc',.02);sph(-.02,1.36,-.26,.045,'#ffe08a');mA('#8a78c4',.8,[.13,.52,.2]);mB(0,.5,.22,.26,.12,.12,'#fff3df');}],
['이끼북','흙을 되살리는 사람','walk',()=>{mL([[0,.04],[.26,.04],[.24,.4],[.13,.82],[0,.9]],'#4a6f4e',0,0,0,null,null,7);dome(0,.42,-.16,.23,'#79b06a',[1,1.35,.7]);for(const[x,y,z]of[[-.08,.75,-.2],[.09,.7,-.24]]){mC([x,y-.05,z],[x,y+.12,z],.012,'#2f5a45');sph(x,y+.15,z,.045,'#a9d98a',[1.4,.6,.8])}mH(1.0,BR,'#2f3b34');mL([[0,0],[.21,0],[.19,.03],[.08,.09],[0,.1]],'#c9a45e',0,1.06,-.01);mA('#4a6f4e',.8,[.2,.52,.1]);}],
['몽글이','새 씨앗을 만드는 사람','walk',()=>{mLeg('#1d6b74');mL([[0,.3],[.12,.3],[.22,.44],[.22,.58],[.1,.82],[0,.9]],'#69c9bd');mA('#69c9bd',.82,[.14,.68,.16]);sph(0,.7,.2,.07,'#ffd6a0',[.8,1.2,.8]);mH(1.02,IV,null);dome(0,1.04,0,.17,'#c9f3ec',[1,1.15,1]);ring(0,1.05,0,.17,.012,'#1d6b74',[1.57,0,0]);mC([0,1.22,0],[0,1.34,0],.01,'#1d6b74');sph(0,1.36,0,.03,'#f26d5b');}],
['붕붕콩','벌과 이야기하는 사람','walk',()=>{mLeg('#4a2c1f');for(let i=0;i<5;i++)mL([[0,0],[.21-i*.028,0],[.2-i*.03,.1],[0,.1]],i%2?'#4a2c3a':'#f5b52e',0,.34+i*.105,0);mH(1.02,IV,'#4a2c3a');mL([[0,0],[.27,0],[.26,.015],[.1,.05],[.09,.12],[0,.13]],'#ffe9b0',0,1.1,0);for(const e of[-1,1])put(new T.SphereGeometry(.12,16,12),'#fffaf0',e*.17,.72,-.14,[.3,e*.5,e*.5],[.55,1.5,.12]);mA('#f5b52e',.82,[.2,.58,.1]);}],
['두더기','땅과 계단을 놓는 사람','walk',()=>{mLeg('#5a2f2c',.34,.08);put(new T.CylinderGeometry(.13,.33,.5,4),'#d8873c',0,.6,0,[0,.785,0]);put(new T.CylinderGeometry(.262,.292,.07,4),'#8f3f3a',0,.47,0,[0,.785,0]);mA('#b86a34',.82,[.27,.52,.06],null,BR);mH(.98,BR,'#3a2233');mL([[0,0],[.24,0],[.22,.035],[.11,.07],[.09,.13],[0,.14]],'#f7c83c',0,1.05,0);mC([.27,.06,.06],[.27,.82,.06],.016,'#5a2f2c');mC([.27,.82,-.1],[.27,.86,.22],.022,'#c9d3d8',.012);}],
['흙뭉이','흙의 무게를 아는 사람','walk',()=>{mLeg('#5a2f2c',.3,.08);mL([[0,.26],[.24,.26],[.27,.42],[.2,.66],[.1,.84],[0,.88]],'#b3684a');mL([[0,0],[.29,0],[.22,.1],[0,.1]],'#e0a066',0,.5,0,null,null,5);mA('#b3684a',.8,[.19,.86,-.04],[-.19,.86,-.04],TA);mH(.97,TA,'#4a2630');mL([[0,0],[.1,0],[.19,.09],[.2,.2],[.17,.2],[0,.18]],'#8a4a38',0,1.08,0);sph(0,1.28,0,.15,'#6b3a2e',[1,.45,1]);}],
['가마동','불의 온도를 지키는 사람','walk',()=>{mL([[0,.03],[.26,.03],[.23,.34],[.14,.7],[.09,.86],[0,.92]],'#a83246');mL([[0,.03],[.17,.03],[.12,.44],[0,.46]],'#f58a3c',0,.01,.105,[1,1,.75]);mA('#a83246',.82,[.2,.6,.12]);mH(1.02,DP,null);for(const[x,z,h,c]of[[0,-.03,.42,'#f26d3c'],[-.07,-.05,.28,'#f7a24a'],[.075,-.04,.3,'#ffcf5a']])mL([[0,0],[.075,.03],[.08,.09],[.03,h*.7],[0,h]],c,x,1.06,z);}],
['대장쿵','쇠의 모양을 바꾸는 사람','walk',()=>{mLeg('#2b2350',.34,.09);mL([[0,.3],[.2,.3],[.19,.5],[.24,.78],[.12,.9],[0,.93]],'#4d5a86');mB(0,.52,.17,.24,.42,.04,'#c9573f');mA('#4d5a86',.84,[.31,.62,.1],[-.29,.54,.06],BR);mH(1.03,BR,null,1.05);mL([[0,0],[.135,0],[.125,.09],[.07,.15],[0,.16]],'#c9573f',0,1.06,-.01);mC([.31,.4,.1],[.31,.98,.1],.018,'#6b3f36');mB(.31,1.0,.1,.13,.12,.26,'#c9d3d8');}],
['갉작이','나무의 결을 읽는 사람','walk',()=>{mLeg('#4a2c1f');mL([[0,.32],[.2,.32],[.13,.62],[.08,.88],[0,.93]],'#c98a4a');for(let i=0;i<3;i++)mL([[.205-i*.032,0],[.192-i*.032,.03],[0,.03]],'#7a4526',0,.36+i*.13,0);mA('#c98a4a',.86,[.18,.7,.1],[-.18,.56,.1],IV);mH(1.03,IV,'#7a4526');mB(0,1.17,-.02,.21,.06,.25,'#2f8a68',[0,0,0]);for(let i=0;i<3;i++)mB(.02,.78+i*.045,.02,.86,.035,.09,i%2?'#e6b87a':'#c98a4a',[0,1.25,.06]);}],
['찌릿콩','불빛의 길을 잇는 사람','walk',()=>{mLeg('#1c2a5e');put(new T.OctahedronGeometry(.3),'#23a6b8',0,.62,0,[0,.5,0],[.7,1.12,.7]);put(new T.OctahedronGeometry(.1),'#ffe066',0,.64,.17,[0,0,0],[.6,1.3,.5]);mA('#23a6b8',.8,[.24,.86,.05],[-.22,.52,.05],PB);mH(1.04,PB,'#1c2a5e');mC([0,1.14,-.03],[0,1.5,-.03],.012,'#1c2a5e');for(const[y,r]of[[1.28,.07],[1.36,.05],[1.44,.03]])ring(0,y,-.03,r,.011,'#ffe066',[1.57,0,0]);sph(.24,.9,.05,.045,'#ffe066');}],
['딸깍이','기계를 깨우는 사람','walk',()=>{for(const e of[-1,1])mC([e*.08,.02,0],[e*.08,.36,0],.035,'#33406e');mB(0,.58,0,.32,.44,.22,'#e8ecec');mB(0,.6,.115,.2,.22,.02,'#33406e');for(const[x,y,c]of[[-.05,.65,'#ffe066'],[.05,.65,'#f26d5b'],[-.05,.55,'#23a6b8'],[.05,.55,'#fff3df']])sph(x,y,.13,.022,c);mA('#33406e',.76,[.26,.5,.08],null,'#ffe066');mC([0,.8,0],[0,.92,0],.04,'#33406e');put(new T.CylinderGeometry(.15,.15,.16,28),'#23a6b8',0,1.03,0,[1.57,0,0]);put(new T.CylinderGeometry(.09,.09,.02,28),'#fff3df',0,1.03,.085,[1.57,0,0]);mC([0,1.18,0],[.08,1.34,0],.01,'#33406e');}],
['다리몽','건너편을 이어 주는 사람','walk',()=>{mLeg('#5b2a5e',.5,.11);put(new T.TorusGeometry(.2,.075,12,30,Math.PI),'#d3699a',0,.44,0,null,[1,1.5,1]);mL([[0,.66],[.14,.68],[.08,.9],[0,.94]],'#d3699a');mA('#d3699a',.86,[.34,.86,.02],[-.34,.86,.02]);mC([-.5,.8,.02],[.5,.8,.02],.018,'#ffcf86');for(const e of[-1,1])mC([e*.5,.8,.02],[e*.5,.62,.02],.01,'#ffcf86');mH(1.05,IV,'#5b2a5e');put(new T.TorusGeometry(.13,.03,10,30,Math.PI),'#ffcf86',0,1.1,-.02);}],
['뚝딱콩','집의 첫 기둥을 세우는 사람','walk',()=>{mLeg();mB(0,.56,0,.3,.44,.24,'#f0a3a8');mB(0,.56,.125,.2,.32,.02,'#fff3df');put(new T.CylinderGeometry(.08,.2,.14,4),'#f0a3a8',0,.84,0,[0,.785,0]);mA('#f0a3a8',.8,[.23,.56,.1],[-.23,.72,.12],TA);mH(1.02,TA,null);put(new T.ConeGeometry(.25,.28,4),'#8f3f6a',0,1.26,-.01,[0,.785,0]);mB(.09,1.31,-.05,.05,.16,.05,'#fff3df');mB(-.23,.76,.12,.03,.3,.03,'#ffcf86');}],
['책갈피','오래된 이야기를 지키는 사람','walk',()=>{mL([[0,.03],[.21,.03],[.18,.4],[.09,.84],[0,.93]],'#2a2f7a');for(const e of[-1,1]){put(new T.BoxGeometry(.27,.62,.02),e>0?'#f3e4c4':'#fff3df',e*.13,.55,.14,[0,e*-.42,0]);for(let i=0;i<4;i++)put(new T.BoxGeometry(.15,.012,.01),'#8f8fc4',e*.14,.7-i*.09,.165,[0,e*-.42,0])}mH(1.04,BR,'#1c1c4e');mB(0,1.18,-.01,.3,.025,.3,'#2a2f7a',[0,.785,0]);mC([0,1.2,0],[.15,1.12,.12],.007,'#ffe08a');sph(.15,1.08,.12,.025,'#ffe08a');}],
['수레몽','먼 길을 나르는 사람','walk',()=>{mLeg('#4a3560');mL([[0,.34],[.17,.34],[.13,.6],[.075,.88],[0,.93]],'#f0f2ea');ring(0,.9,0,.085,.035,'#e2486a',[1.57,0,0]);mA('#f0f2ea',.86,[.13,.76,.1],null,BR);mB(0,.76,-.21,.36,.4,.2,'#6f7fc0');mB(0,1.02,-.21,.28,.14,.18,'#f7a24a');mB(.03,1.14,-.21,.18,.1,.15,'#3aa884');mH(1.04,BR,'#4a3560');mL([[0,0],[.13,0],[.12,.06],[0,.08]],'#e2486a',0,1.1,0);mB(0,1.11,.12,.18,.015,.1,'#e2486a');}],
['흥정게','사람과 사람 사이를 잇는 상인','walk',()=>{mL([[0,.03],[.3,.03],[.22,.36],[.11,.82],[0,.9]],'#1f5f8f');for(let i=0;i<5;i++){const t=(i-2)*.45;put(new T.SphereGeometry(.16,16,10),i%2?'#ffd9c2':'#f58a6c',Math.sin(t)*.13,.92,-.09-Math.cos(t)*.02,[0,0,-t],[.42,1.35,.16])}mA('#1f5f8f',.8,[.27,.74,.12],[-.27,.74,.12],TA);mC([-.3,.8,.12],[.3,.8,.12],.01,'#f7c83c');for(const e of[-1,1]){mC([e*.28,.8,.12],[e*.28,.62,.12],.005,'#f7c83c');mL([[0,0],[.075,.03],[.07,.03],[0,.012]],'#f7c83c',e*.28,.58,.12)}mH(1.02,TA,'#17335e');mL([[0,0],[.13,0],[.15,.1],[.05,.13],[0,.2]],'#f58a6c',0,1.09,-.01);}],
['둥둥이','축제의 박자를 여는 사람','walk',()=>{mLeg('#6b1f4a');mL([[0,.36],[.24,.36],[.12,.64],[.07,.88],[0,.93]],'#f58a3c');put(new T.CylinderGeometry(.17,.17,.2,28),'#8f2f5e',0,.58,.2,[1.35,0,0]);put(new T.CylinderGeometry(.155,.155,.21,28),'#fff3df',0,.58,.2,[1.35,0,0]);mA('#f58a3c',.85,[.2,.78,.26],[-.2,.78,.26]);for(const e of[-1,1])mC([e*.2,.78,.26],[e*.08,.76,.38],.01,'#ffe08a');mH(1.03,IV,'#6b1f4a');for(let i=0;i<5;i++){const t=(i-2)*.5;mC([Math.sin(t)*.06,1.14,-.03],[Math.sin(t)*.24,1.14+Math.cos(t)*.28,-.06],.022,['#f58a3c','#ffe08a','#e2486a','#ffe08a','#f58a3c'][i],.008)}}]];
// ---- things to build. Origin is the middle of a plot.
let bare=0,above=0;const soil=c=>{if(above)return;box(0,.04,0,1.36,.22,1.36,c);box(0,.26,0,1.18,.03,1.18,'#7a4638')},grid=(n,f)=>{for(let i=0;i<n*n;i++)f((i%n-(n-1)/2)*(1.05/n),(Math.floor(i/n)-(n-1)/2)*(1.05/n),i)};
const sprout=(x,z)=>{if(bare)return;for(const e of[-1,1])sph(x+e*.05,.36,z,.06,'#7cc46a',[1.3,.5,.7])};
const IT={
berry:{g:0,n:'딸기밭',c:2,d:'미션을 할 때마다 자라요',b:s=>{soil(P.pk);grid(3,(x,z,i)=>{if(s<1)return sprout(x,z);sph(x,.38,z,.1+s*.028,P.gr,[1,.8,1]);if(s>2)for(let k=0;k<3;k++)sph(x+Math.cos(k*2.1+i)*.12,.38+(k%2)*.08,z+.05+Math.sin(k*2.1+i)*.1,.06,'#ee3f4d',[1,1.2,1])})}},
sun:{g:0,n:'해바라기밭',c:2,d:'키가 쑥쑥 자라요',b:s=>{soil(P.te);grid(2,(x,z,i)=>{if(s<1)return sprout(x,z);const h=.25+s*.28+(i%2)*.12;cyl(x,.28,z,.028,.035,h,P.gr,8);for(const e of[-1,1])sph(x+e*.11,.28+h*.5,z,.1,'#58b45e',[1.3,.35,.7]);if(s<3)sph(x,.3+h,z,.09,'#a9d56a');else{for(let k=0;k<9;k++){const t=k*.698;sph(x+Math.cos(t)*.16,.32+h+Math.sin(t)*.16,z+.02,.08,P.ye,[1,1,.5])}sph(x,.32+h,z+.05,.12,'#7a4526',[1,1,.6])}})}},
pump:{g:0,n:'호박밭',c:3,d:'커다란 호박이 열려요',b:s=>{soil(P.or);grid(2,(x,z,i)=>{if(s<1)return sprout(x,z);sph(x-.12,.34,z-.1,.13,P.gr,[1.2,.5,1]);const r=[0,.09,.15,.22][s]*(i%3?1:.8);for(let k=0;k<5;k++){const t=k*1.257;sph(x+Math.cos(t)*r*.45,.28+r*.8,z+Math.sin(t)*r*.45,r*.75,s>2?P.or:'#a9c45a',[1,1.05,1])}cyl(x,.28+r*1.5,z,.025,.035,.1,P.gr,8)})}},
mush:{g:0,n:'버섯밭',c:3,d:'그늘에서 통통하게 자라요',b:s=>{soil(P.bl);grid(3,(x,z,i)=>{if(s<1)return bare||sph(x,.3,z,.05,P.cr);const h=(.08+s*.07)*(1+(i%3)*.28),r=.05+s*.045;cyl(x,.28,z,.04,.055,h,P.cr,12);dome(x,.28+h,z,r,[P.co,P.pk,P.te][i%3],[1,.85,1]);if(s>2)sph(x+.05,.28+h+r*.7,z+.06,.028,P.wh)})}},
water:{g:1,n:'물뿌리개 탑',c:4,d:'이 공간 농작물이 두 배로 빨리 자라요',y:1.42,b:()=>{for(const a of[-1,1])for(const b of[-1,1])cyl(a*.32,0,b*.32,.045,.055,.75,P.wi,10);cyl(0,.7,0,.46,.46,.55,P.te,30);cyl(0,.8,0,.475,.475,.07,P.ye,30);cone(0,1.25,0,.5,.18,P.co,30)},s:()=>{put(new T.CylinderGeometry(.03,.03,1.15,8),P.nv,0,.06,0,[0,0,1.57]);for(const e of[-1,1]){sph(e*.58,.02,0,.08,P.ye);sph(e*.62,-.16,0,.055,'#bff3ff');sph(e*.66,-.34,0,.04,'#bff3ff')}},v:2.2},
robot:{g:1,n:'수확 로봇',c:5,d:'다 자란 농작물을 알아서 거둬요',y:0,b:()=>{cyl(0,.02,0,.6,.6,.05,P.cr,36)},s:()=>{box(.3,.16,0,.34,.36,.42,P.or);for(const z of[-.24,.24])put(new T.CylinderGeometry(.12,.12,.09,18),P.nv,.3,.14,z,[1.57,0,0]);box(.3,.54,0,.28,.22,.32,P.wh);sph(.3,.66,.17,.045,P.nv);sph(.2,.66,.17,.0451,P.nv);cyl(.3,.76,0,.015,.015,.18,P.nv,6);sph(.3,.97,0,.05,P.co);put(new T.CylinderGeometry(.03,.03,.4,8),P.nv,.02,.4,.12,[0,0,1.2]);box(-.3,.1,0,.34,.24,.34,P.ye);for(let i=0;i<4;i++)sph(-.38+(i%2)*.15,.36,-.07+(i>1?.14:0),.09,'#ee3f4d')},v:-.7},
snack:{g:1,n:'간식 공장',c:5,d:'미션마다 간식을 하나 만들어요',y:.62,z:.46,x:.18,ax:'z',b:()=>{box(0,.02,0,1.1,.95,.86,P.pk);box(0,.97,0,1.2,.1,.96,P.cr);cyl(-.32,1.05,-.15,.12,.15,.5,P.co,20);sph(-.32,1.68,-.15,.13,P.wh);sph(-.2,1.86,-.15,.1,P.wh);cyl(.28,1.05,-.05,.28,.12,.28,P.te,24);door(-.3,.1,.44,.34,.55,P.wi);box(.2,.02,.6,.7,.14,.3,P.nv);for(let i=0;i<3;i++)sph(0+i*.2,.23,.6,.075,P.or)},s:()=>{put(new T.CylinderGeometry(.17,.17,.07,20),P.ye,0,0,0,[1.57,0,0]);for(let i=0;i<8;i++){const t=i*.785;put(new T.BoxGeometry(.08,.08,.07),P.ye,Math.cos(t)*.2,Math.sin(t)*.2,0,[0,0,t])}},v:1.6},
house:{g:2,n:'작은 집',c:5,d:'이 공간에 친구가 하나 더 찾아와요',b:()=>{box(0,0,0,1.1,.12,1.1,P.te);box(0,.12,0,.92,.75,.88,P.cr);put(new T.ConeGeometry(.86,.68,4),P.co,0,1.21,0,[0,.785,0]);box(.28,1.05,-.15,.15,.5,.15,P.wi);door(-.12,.12,.45,.3,.52,P.bl);door(.47,.35,0,.26,.34,P.ye,1);sph(.32,.2,.5,.12,P.gr);sph(-.4,.2,.5,.1,P.gr)}},
fount:{g:2,n:'분수',c:3,d:'친구들이 물가에 모여 놀아요',y:.92,b:()=>{cyl(0,.02,0,.66,.7,.2,P.wh,40);cyl(0,.19,0,.58,.58,.05,P.wa,40);cyl(0,.2,0,.09,.13,.5,P.cr,20);cyl(0,.66,0,.34,.14,.12,P.pk,30);cyl(0,.76,0,.3,.3,.03,P.wa,30)},s:()=>{for(let i=0;i<8;i++){const t=i*.785;for(let j=0;j<4;j++)sph(Math.cos(t)*(.06+j*.1),.12-j*j*.045+j*.05,Math.sin(t)*(.06+j*.1),.055-j*.007,'#dffaff')}},v:1.1},
wheel:{g:2,n:'관람차',c:8,d:'마을 어디서나 보이는 큰 놀이기구예요',y:1.28,ax:'z',b:()=>{box(0,0,0,1.3,.12,.8,P.ye);for(const z of[-.24,.24])for(const e of[-1,1])put(new T.CylinderGeometry(.035,.045,1.3,8),P.bl,e*.25,.7,z,[0,0,e*.38]);put(new T.CylinderGeometry(.05,.05,.6,10),P.nv,0,1.28,0,[1.57,0,0])},s:()=>{for(const z of[-.13,.13])ring(0,0,z,.88,.032,P.co);for(let i=0;i<8;i++){const t=i*.785;put(new T.CylinderGeometry(.014,.014,.88,6),P.wh,Math.cos(t)*.44,Math.sin(t)*.44,0,[0,0,t+1.57]);sph(Math.cos(t)*.9,Math.sin(t)*.9,0,.15,[P.ye,P.te,P.pk,P.or][i%4])}},v:.45}};
// more buildings, all from the same kit. t: how tall it stands, so nothing gets hidden behind it
const leaf=(x,y,z,r,c)=>sph(x,y,z,r,c,[1,.9,1]),post=(x,z,h,c,r=.045,y=0)=>cyl(x,y,z,r,r,h,c,10),ball4=f=>{for(const a of[-1,1])for(const b of[-1,1])f(a,b)};
Object.assign(IT,{
gazebo:{n:'정자',t:1.3,b:()=>{cyl(0,0,0,.78,.82,.14,P.cr,8);for(let i=0;i<8;i++)if(i!=1)post(Math.cos(i*.785+.39)*.62,Math.sin(i*.785+.39)*.62,.95,P.wh,.045,.14);cone(0,1.08,0,.86,.55,P.co,8);sph(0,1.66,0,.07,P.ye)}},
books:{n:'책방',t:1.2,b:()=>{box(0,0,0,1.2,.95,1,P.bl);box(0,.95,0,1.32,.1,1.12,P.cr);for(let i=0;i<5;i++)box(-.42+i*.2,1.05,0,.15,.34+(i%3)*.1,.5,[P.co,P.ye,P.te,P.pk,P.or][i]);door(-.28,.02,.51,.34,.62,P.wi);for(let i=0;i<4;i++)box(.1+i*.11,.32,.51,.08,.26,.04,[P.ye,P.pk,P.wh,P.or][i]);door(.61,.2,0,.4,.5,P.ye,1)}},
glass:{n:'온실',t:1,b:()=>{box(0,0,0,1.4,.2,1.2,P.te);box(0,.2,0,1.24,.05,1.04,P.gr);for(let i=0;i<6;i++)leaf(-.42+(i%3)*.42,.42,i>2?.25:-.25,.15,[P.gr,P.pk,P.ye][i%3]);for(const e of[-.6,0,.6])put(new T.TorusGeometry(.56,.03,6,24,Math.PI),P.wh,e,.24,0,[0,Math.PI/2,0],[1,1.15,1]);for(const a of[0,.785,1.57,2.356,3.1416])put(new T.CylinderGeometry(.022,.022,1.22,6),P.wh,0,.24+Math.sin(a)*.64,Math.cos(a)*.56,[0,0,1.57])}},
well:{n:'우물',t:.9,b:()=>{cyl(0,0,0,.44,.48,.4,P.cr,20);cyl(0,.38,0,.34,.34,.04,P.wa,20);for(const e of[-1,1])post(e*.38,0,1,P.wi,.045);put(new T.ConeGeometry(.66,.42,4),P.co,0,1.18,0,[0,.785,0]);put(new T.CylinderGeometry(.035,.035,.76,8),P.wi,0,.82,0,[0,0,1.57]);cyl(0,.5,0,.09,.07,.14,P.ye,12)}},
stall:{n:'과일 가게',t:1,b:()=>{box(0,0,.1,1.25,.45,.6,P.or);ball4((a,b)=>post(a*.6,b*.42,1.1,P.wh,.035));for(let i=0;i<6;i++)put(new T.BoxGeometry(.225,.05,1.1),i%2?P.wh:P.co,-.56+i*.225,1.16,.02,[.22,0,0]);for(let i=0;i<8;i++)sph(-.48+(i%4)*.32,.5,i>3?.24:0,.1,[P.co,P.ye,P.gr,P.pk][(i+(i>3))%4])}},
bake:{n:'빵집',t:1.2,b:()=>{box(0,0,0,1.15,.8,1,P.ye);dome(0,.8,0,.58,P.or,[1,.75,.88]);cyl(.32,1.02,-.2,.09,.11,.52,P.wi,14);door(-.2,.02,.51,.36,.55,P.wi);door(.28,.25,.51,.26,.32,P.cr);sph(0,1.34,.28,.16,'#d98b45',[1.5,.7,.8]);door(.58,.2,.1,.4,.45,P.cr,1)}},
stage:{n:'작은 극장',t:1.3,b:()=>{box(0,0,0,1.5,.26,1.3,P.wi);box(0,.26,-.5,1.4,1.15,.12,P.bl);for(const e of[-1,1])for(let i=0;i<3;i++)cyl(e*(.66-i*.12),.26,-.38+i*.02,.07,.09,1.1,P.co,10);box(0,1.32,-.42,1.56,.16,.3,P.ye);for(let i=0;i<5;i++)dome(-.56+i*.28,1.24,-.26,.13,P.co,[1,-1,.5]);sph(0,.9,-.42,.18,P.ye,[1,1,.2])}},
hive:{n:'벌집',t:.8,b:()=>{cyl(0,0,0,.09,.12,.4,P.wi,10);for(let i=0;i<5;i++)cyl(0,.38+i*.15,0,[.24,.36,.36,.27,.14][i],[.18,.33,.38,.35,.25][i],.15,i%2?P.or:P.ye,22);sph(0,.62,.34,.08,P.wi);daisy(-.5,.4,.45,P.pk);daisy(.52,.3,.38,P.wh);daisy(.4,-.5,.5,P.co)}},
slide:{n:'미끄럼틀',t:1.1,b:()=>{ball4((a,b)=>post(-.35+a*.22,b*.25,.95,P.te,.04));box(-.35,.93,0,.6,.07,.62,P.ye);put(new T.BoxGeometry(1.15,.06,.44),P.co,.42,.5,0,[0,0,-.88]);for(const e of[-1,1])put(new T.BoxGeometry(1.15,.14,.05),P.ye,.42,.54,e*.23,[0,0,-.88]);cone(-.35,1.3,0,.5,.38,P.bl,4);ball4((a,b)=>post(-.35+a*.26,b*.26,.34,P.wh,.03,1));for(let i=0;i<4;i++)box(-.7,.16+i*.2,0,.05,.04,.4,P.wi)}},
tent:{n:'천막',t:.9,b:()=>{for(let i=0;i<10;i++){const t=i*.628;put(new T.CylinderGeometry(.04,.27,1.05,4),i%2?P.wh:P.pk,Math.cos(t)*.36,.5,Math.sin(t)*.36,[Math.sin(t)*-.42,-t,Math.cos(t)*.42])}cone(0,.85,0,.3,.45,P.co,20);post(0,0,.3,P.nv,.02,1.25);box(.12,1.42,0,.22,.13,.02,P.ye);door(0,.02,.66,.34,.5,P.wi)}},
fire:{n:'모닥불',t:.3,b:()=>{for(let i=0;i<9;i++)sph(Math.cos(i*.698)*.36,.07,Math.sin(i*.698)*.36,.1,P.cr);for(let i=0;i<4;i++)put(new T.CylinderGeometry(.055,.055,.6,8),P.wi,0,.12,0,[1.4,i*.785,0]);cone(0,.14,0,.19,.55,P.or,8);cone(.05,.14,.08,.12,.4,P.ye,8);for(const[x,z]of[[-.62,.3],[.6,.35],[.1,-.68]])cyl(x,0,z,.13,.14,.2,'#a2664a',12)}},
statue:{n:'기념상',t:1.2,b:()=>{box(0,0,0,.9,.18,.9,P.cr);box(0,.18,0,.62,.42,.62,P.wh);box(0,.6,0,.72,.08,.72,P.cr);sph(0,.92,0,.26,P.ye);sph(0,1.26,.03,.2,P.ye);for(const e of[-1,1]){cone(e*.12,1.38,.02,.07,.2,P.ye,8);sph(e*.24,1.02,.06,.08,P.ye)}}},
grove:{n:'작은 숲',t:1,b:()=>{box(0,0,0,1.5,.06,1.5,'#6fb36a');for(const[x,z,q,c]of[[-.42,-.4,1,P.gr],[.35,-.45,.8,P.te],[-.1,.1,.9,P.or],[.45,.3,.6,P.gr],[-.5,.45,.55,P.pk]])pine(x,z,q,c);cyl(.1,.06,.55,.05,.05,.1,P.cr,10);dome(.1,.15,.55,.1,P.co)}},
bed:{n:'꽃밭',t:.5,b:()=>{bed(0,0,P.te,[P.pk,P.wh,P.co,P.ye][Math.floor(Math.random()*4)],Math.random)}},
balloon:{n:'열기구',t:2.3,y:1.75,b:()=>{box(0,0,0,1.1,.1,1.1,P.wi);box(0,.32,0,.42,.32,.42,P.or);ball4((a,b)=>post(a*.19,b*.19,.6,P.wi,.014,.6));for(const e of[-1,1])put(new T.CylinderGeometry(.012,.012,.6,5),P.nv,e*.36,.22,0,[0,0,e*.9])},s:()=>{for(let i=0;i<10;i++)put(new T.SphereGeometry(.62,5,16,i*.6283,.6284),i%2?P.ye:P.co,0,0,0,null,[1,1.12,1]);cyl(0,-.78,0,.24,.18,.16,P.bl,14)},v:.35},
merry:{n:'회전목마',t:1.4,y:.16,b:()=>{cyl(0,0,0,.8,.84,.14,P.ye,30);cone(0,1.12,0,.88,.42,P.co,12);cyl(0,1.05,0,.84,.84,.09,P.wh,30);sph(0,1.58,0,.07,P.ye)},s:()=>{cyl(0,0,0,.1,.1,.92,P.pk,14);for(let i=0;i<5;i++){const t=i*1.257,x=Math.cos(t)*.55,z=Math.sin(t)*.55;post(x,z,.9,P.ye,.016);sph(x,.36+(i%2)*.16,z,.13,[P.wh,P.te,P.pk,P.bl,P.or][i],[.75,.8,1.3]);sph(x-Math.sin(t)*.13,.5+(i%2)*.16,z+Math.cos(t)*.13,.075,[P.wh,P.te,P.pk,P.bl,P.or][i])}},v:.7},
dial:{n:'해시계',t:.5,b:()=>{cyl(0,0,0,.66,.7,.12,P.cr,30);cyl(0,.12,0,.54,.54,.04,P.bl,30);for(let i=0;i<12;i++)sph(Math.cos(i*.5236)*.44,.18,Math.sin(i*.5236)*.44,i%3?.03:.055,P.ye);put(new T.ConeGeometry(.09,.6,4),P.ye,0,.4,0,[.35,.4,.35])}},
swing:{n:'그네',t:1,b:()=>{for(const e of[-1,1])for(const f of[-1,1])put(new T.CylinderGeometry(.035,.045,1.2,8),P.te,e*.6,.56,f*.2,[-f*.35,0,0]);put(new T.CylinderGeometry(.04,.04,1.3,8),P.ye,0,1.12,0,[0,0,1.57]);for(const e of[-.27,.27]){for(const f of[-.12,.12])post(e+f,.0,.74,P.nv,.012,.38);box(e,.34,0,.3,.05,.18,P.co)}}},
mhouse:{n:'버섯집',t:1.1,b:()=>{cyl(0,0,0,.38,.48,.72,P.cr,26);dome(0,.62,0,.78,P.co,[1,.8,1]);for(const[a,h,r]of[[.5,.36,.13],[1.7,.44,.1],[2.4,.3,.12],[4,.4,.11],[5.4,.38,.12]])sph(Math.cos(a)*.6*(1-h*.4),.66+h,Math.sin(a)*.6*(1-h*.4),r,P.wh,[1,.7,1]);door(0,.02,.46,.3,.46,P.wi);sph(.52,.1,.4,.12,P.gr)}},
thouse:{n:'나무집',t:1.8,b:()=>{cyl(0,0,0,.14,.24,1.05,P.wi,12);box(0,.95,0,1,.08,.9,P.or);box(0,1.03,0,.66,.5,.6,P.ye);put(new T.ConeGeometry(.62,.42,4),P.te,0,1.74,0,[0,.785,0]);door(-.05,1.05,.31,.2,.34,P.wi);for(const[x,y,z,r]of[[-.55,1.1,-.35,.3],[.5,1.0,-.42,.32],[-.1,1.55,-.5,.32]])leaf(x,y,z,r,P.gr);for(let i=0;i<5;i++)box(.34,.12+i*.17,.36,.24,.035,.04,P.cr)}},
vane:{n:'큰 바람개비',t:1.4,y:1.3,z:.12,ax:'z',b:()=>{cyl(0,0,0,.4,.46,.12,P.te,20);post(0,0,1.32,P.wh,.05);daisy(-.4,.35,.35,P.ye);daisy(.42,.3,.3,P.pk)},s:()=>{for(let i=0;i<6;i++){const t=i*1.0472;put(new T.ConeGeometry(.15,.56,3),[P.co,P.ye,P.te][i%3],Math.cos(t)*.3,Math.sin(t)*.3,0,[0,0,t+1.57],[1,1,.3])}sph(0,0,.05,.09,P.wh)},v:1.5},
lamp:{n:'등불',f:1,t:.6,b:()=>{cyl(-.68,0,-.68,.09,.12,.08,P.nv,12);cyl(-.68,0,-.68,.03,.035,1.05,P.nv,8);sph(-.68,1.14,-.68,.15,'#ffe9a0');cone(-.68,1.24,-.68,.15,.13,P.nv,10)}},
bench:{n:'긴 의자',f:1,t:.2,b:()=>{box(-.2,.2,-.76,1,.06,.28,P.or);box(-.2,.34,-.9,1,.2,.05,P.or);for(const e of[-.6,.2])box(e,0,-.76,.07,.2,.26,P.nv)}},
pots:{n:'화분',f:1,t:.3,b:()=>{for(const[x,z,c]of[[-.72,-.72,P.pk],[-.38,-.78,P.ye],[-.78,-.36,P.co]]){cyl(x,0,z,.12,.08,.18,P.wi,12);leaf(x,.26,z,.13,P.gr);sph(x,.38,z,.07,c)}}},
flag:{n:'깃발',f:1,t:.7,b:()=>{post(-.78,-.78,1.5,P.wh,.025);for(const[y,c]of[[1.3,P.co],[1.02,P.ye]])box(-.56,y,-.78,.4,.2,.025,c)}}});
Object.assign(IT,{
pit:{n:'흙 구덩이',t:.5,b:()=>{box(0,0,0,1.5,.08,1.5,'#c99268');cyl(-.15,.03,.1,.52,.52,.07,'#8a5638',28);cyl(-.15,.05,.1,.36,.36,.07,'#6b4029',28);cone(.42,.06,-.42,.36,.5,'#b98058',18);cone(.1,.06,-.55,.22,.28,'#a56e48',16);cyl(.45,.05,.35,.03,.03,.62,P.wi,8);box(.45,.02,.35,.2,.18,.04,P.nv);cyl(-.52,.08,-.42,.14,.11,.18,P.or,14)}},
kiln:{n:'벽돌 가마',t:1.1,b:()=>{box(0,0,0,1.4,.1,1.3,P.cr);dome(-.12,.1,-.05,.56,'#d8664a',[1,1.25,1]);for(const y of[.28,.5])ring(-.12,y,-.05,.57-(y-.28)*.35,.02,P.cr,[1.57,0,0]);cyl(-.12,.72,-.05,.11,.16,.5,P.wi,14);sph(-.05,1.38,-.05,.12,P.wh);door(-.12,.1,.5,.36,.42,P.wi);sph(-.12,.2,.52,.1,P.or,[1.2,.8,.3]);for(let i=0;i<6;i++)box(.5,.1+Math.floor(i/2)*.11,.1+(i%2)*.24,.22,.1,.2,i%3?'#d8664a':'#c4553c')}},
saw:{n:'제재소',t:.9,b:()=>{box(0,0,0,1.5,.08,1.3,P.gr);ball4((a,b)=>post(a*.55,b*.38-.1,.85,P.wi,.045));put(new T.BoxGeometry(1.4,.07,.72),P.te,0,.98,.2,[.42,0,0]);put(new T.BoxGeometry(1.4,.07,.72),P.te,0,.98,-.42,[-.42,0,0]);box(0,.08,-.05,1,.26,.4,'#c98a52');put(new T.CylinderGeometry(.26,.26,.03,26),P.wh,.1,.4,-.05,[1.57,0,0]);for(let i=0;i<4;i++)box(-.2,.08+i*.07,.56,.9,.06,.18,i%2?'#e0a868':'#c98a52');for(const[x,y]of[[.52,.17],[.52,.36]])put(new T.CylinderGeometry(.1,.1,.5,14),P.wi,x,y,.42,[1.57,0,0])}},
smith:{n:'부품 대장간',t:1,b:()=>{box(0,0,0,1.4,.1,1.3,'#8c93ad');box(-.28,.1,-.2,.74,.72,.7,'#6f7ca0');put(new T.ConeGeometry(.62,.36,4),P.nv,-.28,1,-.2,[0,.785,0]);cyl(-.45,.95,-.3,.09,.1,.42,P.wi,12);door(-.28,.1,.16,.32,.46,P.or);box(.36,.1,.3,.2,.22,.24,P.wi);box(.36,.32,.3,.44,.13,.26,P.nv);cone(.62,.33,.3,.1,.12,P.nv,8);for(let i=0;i<3;i++)box(.4,.1+i*.09,-.4,.42,.08,.18,[P.ye,P.wh,P.ye][i])}},
compost:{n:'퇴비장',t:.4,b:()=>{box(0,0,0,1.4,.06,1.3,'#7dbb6c');for(const e of[-1,1]){box(e*.55,.06,-.05,.07,.42,.9,P.wi);box(0,.06,-.05+e*.45,1.1,e>0?.24:.42,.07,P.wi)}sph(0,.12,-.05,.42,'#7a4a34',[1.15,.75,.92]);for(const[x,y,z]of[[-.15,.42,.05],[.2,.38,-.12],[.05,.43,.15]])sph(x,y,z,.08,'#7cc46a',[1.5,.4,.8]);cyl(.52,.06,.55,.12,.09,.2,P.or,12)}},
volt:{n:'변전소',t:1.3,b:()=>{box(0,0,0,1.4,.1,1.2,P.cr);box(-.25,.1,0,.66,.6,.62,'#3fb7c9');box(-.25,.7,0,.74,.07,.7,P.nv);for(const z of[-.18,.18]){cyl(-.25,.77,z,.09,.11,.26,P.wh,14);sph(-.25,1.08,z,.08,P.ye)}post(.42,0,1.4,P.nv,.035,.1);box(.42,1.3,0,.08,.06,.7,P.nv);for(const z of[-.28,.28])sph(.42,1.42,z,.06,P.ye);box(-.25,.24,.32,.24,.28,.02,P.ye);box(-.25,.3,.335,.05,.16,.02,P.nv)}},
cart:{n:'수레 정거장',t:.9,b:()=>{box(0,0,0,1.5,.08,1.3,'#d9b98a');for(const z of[.2,.5])box(0,.08,z,1.5,.04,.05,P.nv);for(let i=0;i<6;i++)box(-.62+i*.25,.075,.35,.1,.03,.46,P.wi);box(.12,.26,.35,.62,.28,.4,P.co);for(const x of[-.1,.34])for(const z of[.16,.54])put(new T.CylinderGeometry(.1,.1,.05,16),P.nv,x,.2,z,[1.57,0,0]);for(let i=0;i<4;i++)sph(-.06+i*.12,.56,.32+(i%2)*.1,.09,[P.or,P.ye,P.gr,P.pk][i]);for(const e of[-1,1])post(e*.55,-.42,.86,P.te,.04);box(0,.88,-.38,1.4,.07,.6,P.ye);box(0,.08,-.42,.8,.18,.2,P.or)}},
yard:{n:'시장 마당',t:.9,b:()=>{box(0,0,0,1.5,.07,1.4,P.cr);for(const[x,z,c]of[[-.38,-.3,P.co],[.4,-.34,P.bl],[-.36,.4,P.ye]]){for(const a of[-1,1])for(const b of[-1,1])post(x+a*.24,z+b*.2,.6,P.wh,.022,.07);put(new T.ConeGeometry(.42,.26,4),c,x,.79,z,[0,.785,0]);box(x,.07,z,.46,.22,.36,P.wi);for(let i=0;i<3;i++)sph(x-.14+i*.14,.34,z+.04,.07,[P.or,P.gr,P.pk][i])}cyl(.42,.07,.4,.14,.17,.16,P.nv,18);put(new T.CylinderGeometry(.15,.15,.05,22),P.ye,.42,.4,.4,[1.57,0,0])}},
belfry:{n:'종탑',t:1.8,b:()=>{box(0,0,0,1.1,.12,1.1,P.ye);box(0,.12,0,.78,.8,.78,P.cr);door(0,.12,.4,.32,.5,P.wi);door(.4,.3,0,.24,.38,P.wi,1);ball4((a,b)=>box(a*.31,.92,b*.31,.13,.6,.13,P.cr));put(new T.LatheGeometry([[0,0],[.22,0],[.22,.03],[.15,.22],[.09,.36],[0,.38]].map(p=>new T.Vector2(...p)),20),P.or,0,1.05,0);sph(0,1.04,0,.05,P.nv);box(0,1.5,0,.9,.08,.9,P.ye);put(new T.ConeGeometry(.66,.5,4),P.co,0,1.83,0,[0,.785,0]);sph(0,2.1,0,.06,P.ye)}}});
IT.vane.n='풍차';IT.water.n='물탱크';
Object.assign(IT,{
quarry:{n:'돌산',t:.8,b:()=>{box(0,0,0,1.5,.08,1.5,'#b9aa94');for(const[x,z,w,h,d,c]of[[-.35,-.35,.7,.95,.7,'#cfc3ae'],[.3,-.42,.62,.6,.6,'#e2d8c4'],[-.45,.3,.5,.42,.6,'#e2d8c4'],[.1,.05,.4,.3,.4,'#b8aa92']])put(new T.CylinderGeometry(w*.34,w*.62,h,5),c,x,.06+h/2,z,[0,x*3+z,0],[1,1,d/w]);for(const[x,z]of[[.5,.45],[.25,.55],[.55,.15]])box(x,.08,z,.2,.16,.2,'#efe6d4')}},
stepf:{n:'계단 공장',t:1.1,b:()=>{box(0,0,0,1.5,.1,1.3,P.cr);box(-.3,.1,-.2,.8,.7,.8,P.co);for(let i=0;i<3;i++)put(new T.BoxGeometry(.26,.3,.86),P.ye,-.56+i*.27,.92,-.2,[0,0,.5]);door(-.3,.1,.21,.34,.5,P.wi);for(let i=0;i<4;i++)box(.42,.1,.42-i*.2,.4,.12+i*.12,.2,i%2?P.wh:'#ffd9b0');cyl(.2,.8,-.45,.07,.09,.5,P.wi,12)}},
sand:{n:'모래밭',t:.4,b:()=>{box(0,0,0,1.5,.1,1.5,'#f3d9a2');cone(-.25,.08,-.2,.5,.42,'#ffe7b8',28);cone(.35,.08,.25,.32,.26,'#f7dca6',24);box(.35,.08,-.45,.4,.1,.3,'#c98a52')}},
mine:{n:'철광',t:1,b:()=>{box(0,0,0,1.5,.08,1.4,'#7d86a6');put(new T.CylinderGeometry(.35,.74,.95,6),'#626b90',-.1,.52,-.15);wall(-.1,.08,.42,.62,.62,.2,'#8a5a44',[[0,.36,.5]]);door(-.1,.09,.43,.36,.5,'#232348');for(const z of[-.08,.08])box(.35,.08,.45+z,.8,.03,.03,P.nv);box(.5,.12,.45,.3,.18,.26,P.or);sph(.5,.34,.45,.11,'#c4683f')}},
glassw:{n:'유리 공방',t:1.1,b:()=>{box(0,0,0,1.4,.1,1.3,P.cr);cyl(-.2,.1,-.1,.4,.46,.5,'#35a5b0',24);cone(-.2,.6,-.1,.42,.5,P.wh,24);sph(-.2,.3,.34,.12,P.or,[1,1,.4]);for(const[x,z,h,c]of[[.45,.35,.36,'#9fe8e0'],[.52,-.05,.5,'#ffc4a0'],[.3,.5,.24,'#c9b8f0']]){cyl(x,.1,z,.05,.09,h*.6,c,14);sph(x,.1+h*.75,z,.08,c)}}},
partf:{n:'부품 공장',t:1.1,b:()=>{box(0,0,0,1.5,.1,1.3,'#c9d0e2');box(-.2,.1,-.15,.9,.62,.8,P.bl);box(-.2,.72,-.15,1,.08,.9,P.ye);for(const[x,r]of[[-.42,.17],[-.02,.22]]){put(new T.CylinderGeometry(r,r,.07,20),P.ye,x,.4,.29,[1.57,0,0]);for(let i=0;i<8;i++)put(new T.BoxGeometry(.07,.07,.07),P.ye,x+Math.cos(i*.785)*(r+.02),.4+Math.sin(i*.785)*(r+.02),.29,[0,0,i*.785]);put(new T.CylinderGeometry(.05,.05,.09,12),P.nv,x,.4,.29,[1.57,0,0])}cyl(-.5,.8,-.35,.08,.1,.4,P.wi,12);box(.5,.1,.3,.3,.14,.4,P.wh)}},
bank:{n:'은행',t:1.3,b:()=>{box(0,0,0,1.5,.12,1.3,P.wh);box(0,.12,0,1.36,.1,1.16,P.ye);box(0,.22,-.12,1.1,.72,.8,P.cr);for(const x of[-.48,-.16,.16,.48])cyl(x,.22,.42,.06,.07,.72,P.wh,14);box(0,.94,.02,1.34,.1,1.1,P.ye);put(new T.CylinderGeometry(.76,.76,1.02,3),P.co,0,1.2,.02,[1.57,0,0],[1,1,.42]);door(0,.22,.29,.3,.52,P.wi);put(new T.CylinderGeometry(.13,.13,.05,24),P.ye,0,1.2,.56,[1.57,0,0])}},
plant:{n:'발전소',t:1.5,y:.66,z:.62,ax:'z',b:()=>{box(0,0,0,1.5,.1,1.4,P.cr);box(-.05,.1,-.2,1,.85,.8,P.te);box(-.05,.95,-.2,1.12,.09,.92,P.ye);cyl(-.3,1.04,-.35,.15,.2,.62,P.wh,20);cyl(.2,1.04,-.35,.12,.16,.44,P.wh,20);box(0,.02,.62,1.2,.06,.3,P.wa);for(const x of[-.2,.2])post(x,.45,.7,P.nv,.03)},s:()=>{ring(0,0,0,.42,.03,P.wi);for(let i=0;i<8;i++)put(new T.BoxGeometry(.2,.05,.2),P.or,Math.cos(i*.785)*.42,Math.sin(i*.785)*.42,0,[0,0,i*.785])},v:.9},
lake:{n:'저수지',t:.3,b:()=>{box(0,0,0,1.9,.16,1.9,P.wh);box(0,.1,0,1.66,.1,1.66,P.wa);for(const[x,z]of[[-.4,-.35],[.35,.4],[.1,-.5]])cyl(x,.2,z,.14,.14,.02,P.gr,18);sph(-.4,.27,-.35,.07,P.pk);cyl(.55,.16,-.55,.12,.14,.5,P.bl,16);dome(.55,.66,-.55,.17,P.ye)}}});
IT.smith.n='대장간';IT.stall.n='가게';IT.yard.n='시장';IT.stage.n='극장';IT.compost.n='비료 공장';IT.grove.n='숲';IT.house.n='집';
const THINGS=['quarry','pit','grove','well','compost','kiln','saw','stepf','sand','mine','smith','glassw','partf','bake','snack','glass','stall','house','stage','vane','volt','cart'],FLAT=Object.keys(IT).filter(k=>IT[k].f),CROP=['berry','sun','pump','mush'];
Object.assign(IT.robot,{t:.9});
// ---- the monument grammar. A region is a list of pieces in the order its animal builds them.
const legs=(w,d,h,c=P.wi,x=0,z=0)=>ball4((a,b)=>post(x+a*w/2,z+b*d/2,h,c,.04)),fl=(c='#e8d3b0')=>box(0,0,0,1.5,.08,1.4,c),gear=(x,y,z,r,c)=>{put(new T.CylinderGeometry(r,r,.07,20),c,x,y,z,[1.57,0,0]);for(let i=0;i<8;i++)put(new T.BoxGeometry(.09,.09,.07),c,x+Math.cos(i*.785)*r*1.1,y+Math.sin(i*.785)*r*1.1,z,[0,0,i*.785])},wheelV=(x,y,z,r,c)=>{ring(x,y,z,r,.045,c);for(let i=0;i<4;i++)put(new T.CylinderGeometry(.02,.02,r*2,6),c,x,y,z,[0,0,i*.785])},pan=(x,y,z,w,h,c)=>{box(x,y,z,w,h,.06,P.wi);box(x,y+.05,z+.03,w-.1,h-.1,.03,c)};
// ORIGIN에만 있던 시설. 모두 우리 도형 조각으로 새로 그린 것
const OM={
shelter(){fl('#cfe0b8');legs(1.1,.9,.75);for(const e of[-1,1])put(new T.BoxGeometry(1.4,.08,.78),e>0?'#7cb889':'#5b9c74',0,.95,e*.3,[e*.6,0,0]);box(0,.08,-.1,.9,.12,.6,'#e9c98a')},
bed(){box(0,0,0,1.5,.1,.9,'#d9b46a');for(let i=0;i<5;i++)box(-.6+i*.3,.1,0,.06,.03,.86,'#b98f48');sph(-.5,.2,0,.18,P.cr,[.8,.5,1.3])},
storage(){for(const y of[.1,.5,.9])box(0,y,0,1.3,.06,.6,P.wi);legs(1.2,.5,1.2,'#a86a4a');for(let i=0;i<6;i++)box(-.42+(i%3)*.42,.16+(i>2?.4:0),0,.3,.26,.36,[P.or,P.te,P.ye][i%3])},
workbench(){box(0,.55,0,1.4,.12,.75,'#c98a52');legs(1.2,.6,.55);box(-.3,.67,0,.5,.05,.12,'#cfd6da');box(.35,.67,.1,.2,.18,.2,P.nv)},
table(){cyl(0,.5,0,.7,.7,.09,'#d79a5e',28);cyl(0,0,0,.1,.22,.5,P.wi);for(let i=0;i<3;i++)cyl(Math.cos(i*2.1)*.4,.59,Math.sin(i*2.1)*.4,.12,.08,.07,P.cr,14)},
hearth(){for(let i=0;i<10;i++)sph(Math.cos(i*.628)*.55,.12,Math.sin(i*.628)*.55,.17,i%2?'#cfc3ae':'#b8aa92');cone(0,.1,0,.3,.75,P.or,8);cone(.05,.1,.05,.18,.5,P.ye,8)},
kiln(){fl();dome(0,.08,0,.6,'#b98058',[1,1.2,1]);cyl(0,.7,0,.12,.17,.45,'#8a5638',14);door(0,.08,.56,.36,.4,P.nv)},
forge(){fl('#8c93ad');box(0,.08,-.1,1,.6,.8,'#6b7396');cyl(0,.65,-.1,.3,.42,.55,'#4d5472',18);sph(0,.42,.32,.2,P.or,[1,.7,.4]);box(.55,.08,.4,.3,.3,.2,P.nv)},
chair(){box(0,.35,0,.7,.08,.7,P.or);legs(.58,.58,.35);box(0,.43,-.31,.7,.6,.08,P.or)},
double_bed(){box(0,.12,0,1.3,.2,1.5,P.wi);box(0,.32,.12,1.22,.14,1.2,P.te);box(0,.12,-.72,1.36,.7,.1,P.wi);for(const e of[-1,1])sph(e*.32,.42,-.5,.2,P.wh,[1.2,.5,.8])},
cradle(){for(const e of[-.4,.4])put(new T.TorusGeometry(.4,.04,8,20,Math.PI),P.wi,0,.42,e,[3.14,0,0]);box(0,.22,0,.6,.3,.95,P.pk);sph(0,.5,-.25,.16,P.wh)},
sofa(){box(0,.12,.05,1.5,.3,.7,P.co);box(0,.12,-.3,1.5,.72,.2,'#c9503c');for(const e of[-1,1]){box(e*.68,.12,.05,.18,.48,.7,'#c9503c');sph(e*.3,.5,-.1,.17,P.ye,[1,1,.5])}},
shelf(){box(0,0,-.1,1.3,1.35,.4,P.wi);for(let r=0;r<3;r++)for(let i=0;i<6;i++)box(-.5+i*.2,.12+r*.42,.02,.14,.24+((i+r)%3)*.04,.3,[P.co,P.ye,P.te,P.pk,P.bl,P.or][(i+r)%6])},
washbasin(){cyl(0,0,0,.2,.32,.6,P.cr,20);cyl(0,.6,0,.5,.32,.2,P.wh,26);cyl(0,.78,0,.42,.42,.03,P.wa,26);post(0,-.42,.4,P.bl,.04,.7)},
latrine(){fl('#cfe0b8');box(0,.08,0,.8,1.1,.8,'#b0855c');put(new T.BoxGeometry(1,.08,1),P.gr,0,1.25,0,[.2,0,0]);door(0,.08,.41,.42,.8,P.wi);ring(0,.72,.44,.07,.02,P.ye)},
shower(){box(0,0,0,1.1,.12,1.1,P.wh);box(0,.12,-.48,1,1.4,.08,P.wa);post(.4,-.4,1.5,P.bl,.04,.12);cyl(.1,1.45,-.2,.2,.08,.08,P.bl,18);for(let i=0;i<5;i++)cyl(.02+(i%3)*.08,.4+i*.18,-.2+(i%2)*.08,.012,.012,.16,'#dffaff',6)},
stove(){fl();box(0,.08,-.05,1.1,.7,.8,'#4d5a86');for(const e of[-.27,.27])cyl(e,.78,-.05,.17,.17,.04,P.nv,18);door(0,.14,.36,.44,.36,P.or);cyl(-.27,.82,-.05,.18,.15,.22,P.co,18);cyl(.45,.78,-.35,.08,.08,.7,'#8c93ad',12)},
refrigerator(){box(0,0,0,.85,1.5,.75,P.wh);box(0,.9,.38,.8,.03,.02,P.nv);for(const y of[.55,1.05])box(-.3,y,.4,.05,.3,.05,P.bl);sph(.2,1.2,.39,.08,'#cfeaf6',[1,1,.3])},
dining_table(){box(0,.5,0,1.5,.09,.85,'#d79a5e');legs(1.3,.65,.5);for(const e of[-1,1])for(const x of[-.4,.4]){cyl(x,.59,e*.22,.12,.09,.05,P.wh,14);box(x,0,e*.66,.26,.32,.2,P.te)}},
loom(){fl();for(const e of[-.6,.6]){post(e,-.3,1.25,P.wi,.05);post(e,.35,.8,P.wi,.05)}box(0,1.2,-.3,1.4,.08,.08,P.wi);box(0,.72,.35,1.4,.08,.08,P.wi);put(new T.BoxGeometry(1.05,.03,.85),P.pk,0,1,.02,[.68,0,0]);for(let i=0;i<4;i++)put(new T.BoxGeometry(1.05,.035,.07),[P.ye,P.te][i%2],0,1.2-i*.14,-.24+i*.18,[.68,0,0])},
potter_wheel(){fl();cyl(0,.08,0,.16,.2,.4,P.wi);cyl(0,.48,0,.5,.5,.08,'#b98058',28);cyl(0,.56,0,.13,.2,.2,'#d8864a',20);cyl(0,.76,0,.2,.13,.14,'#d8864a',20);cyl(.55,.08,-.35,.13,.1,.3,P.te,14)},
mill(){fl();cyl(-.15,.08,-.1,.48,.56,1,P.cr,20);cone(-.15,1.08,-.1,.62,.5,P.co,20);wheelV(-.15,.72,.52,.5,P.wi);cyl(.52,.08,.3,.2,.2,.18,'#cfc3ae',18);sph(.52,.32,.3,.14,'#e9c98a')},
pump(){fl();cyl(0,.08,0,.17,.2,.85,P.bl,18);dome(0,.93,0,.19,P.bl);bar([0,.85,0],[.5,1.15,0],.06,.06,P.co);bar([0,.6,0],[-.35,.52,0],.08,.08,P.bl);cyl(-.42,.08,0,.22,.17,.25,P.wi,16);cyl(-.42,.32,0,.18,.18,.02,P.wa,16)},
cistern(){fl();cyl(0,.08,0,.62,.62,.75,'#d8864a',26);ring(0,.8,0,.62,.05,P.cr,[1.57,0,0]);cyl(0,.78,0,.56,.56,.04,P.wa,26);cyl(.55,.2,.35,.06,.06,.1,P.nv,10)},
waterwheel(){fl('#9fdce0');box(-.45,.08,-.2,.5,.8,.8,P.te);cone(-.45,.88,-.2,.52,.4,P.co,4);ring(.3,.62,.1,.5,.06,P.wi);for(let i=0;i<8;i++)put(new T.BoxGeometry(.2,.05,.3),P.or,.3+Math.cos(i*.785)*.5,.62+Math.sin(i*.785)*.5,.1,[0,0,i*.785])},
solar_panel(){fl();post(0,.1,.55,P.nv,.05);put(new T.BoxGeometry(1.4,.06,1),P.nv,0,.75,0,[.5,0,0]);for(let i=0;i<6;i++)put(new T.BoxGeometry(.42,.065,.42),'#4467d0',-.45+(i%3)*.45,.765+(i>2?-.12:.12),i>2?.23:-.21,[.5,0,0])},
battery_bank(){fl('#c9d0e2');for(let i=0;i<4;i++){const x=-.3+(i%2)*.6,z=i>1?.3:-.3;box(x,.08,z,.46,.62,.42,i%3?P.te:P.bl);for(const e of[-.1,.1])cyl(x+e,.7,z,.05,.05,.09,P.ye,10)}},
lamp(){cyl(0,0,0,.2,.25,.08,P.nv);post(0,0,1.25,P.nv,.035);sph(0,1.35,0,.22,'#ffe9a0');cone(0,1.45,0,.24,.18,P.nv,14)},
desk(){box(0,.5,0,1.3,.08,.7,'#c98a52');legs(1.15,.55,.5);box(-.2,.58,0,.42,.04,.3,P.wh);cyl(.4,.58,-.15,.06,.05,.14,P.nv,12);bar([.4,.7,-.15],[.5,.98,-.15],.02,.02,P.wh)},
school_board(){for(const e of[-.6,.6])post(e,0,1.2,P.wi,.045);pan(0,.45,0,1.35,.8,'#2f6b57');for(let i=0;i<3;i++)box(-.2,.98-i*.17,.07,.6-i*.12,.03,.02,P.wh)},
laboratory(){box(0,.5,0,1.4,.1,.75,P.wh);legs(1.2,.6,.5,P.bl);for(const[x,c,h]of[[-.45,P.te,.3],[-.15,P.pk,.22],[.4,P.ye,.34]]){cone(x,.6,0,.14,h,c,16);cyl(x,.6+h*.8,0,.04,.04,.12,P.wh,10)}},
computer_desk(){box(0,.5,.05,1.4,.08,.75,P.bl);legs(1.25,.6,.5,P.nv);box(0,.58,-.1,.7,.5,.08,P.nv);box(0,.63,-.05,.6,.4,.03,'#8fe3da');box(0,.58,.22,.5,.04,.16,P.wh)},
server_rack(){fl('#c9d0e2');for(const x of[-.38,.38]){box(x,.08,-.1,.6,1.35,.6,P.nv);for(let i=0;i<6;i++){box(x,.2+i*.2,.21,.5,.1,.03,'#4d5a86');sph(x+.18,.25+i*.2,.24,.025,i%2?'#7ff0b0':P.ye)}}},
easel(){for(const e of[-.35,.35])bar([e,0,.15],[e*.4,1.3,-.1],.05,.05,P.wi);bar([0,0,-.5],[0,1.2,-.1],.05,.05,P.wi);put(new T.BoxGeometry(.85,.65,.04),P.wh,0,.82,.08,[-.18,0,0]);sph(-.1,.85,.12,.14,P.co,[1,1,.2]);sph(.18,.72,.13,.1,P.te,[1,1,.2])},
drum(){cyl(0,.15,0,.4,.32,.55,P.co,24);cyl(0,.7,0,.42,.42,.06,P.cr,24);for(let i=0;i<8;i++){const t=i*.785;bar([Math.cos(t)*.4,.68,Math.sin(t)*.4],[Math.cos(t+.39)*.34,.18,Math.sin(t+.39)*.34],.02,.02,P.ye)}},
board_game(){box(0,.35,0,.9,.08,.9,'#c98a52');legs(.7,.7,.35);for(let i=0;i<16;i++)if((i+(i>>2))%2)box(-.3+(i%4)*.2,.43,-.3+(i>>2)*.2,.2,.02,.2,P.wi);for(const[x,z,c]of[[-.3,.1,P.co],[.1,-.1,P.wh],[.3,.3,P.co]])cyl(x,.45,z,.07,.07,.06,c,14)},
toy_box(){box(0,0,0,.9,.5,.65,P.ye);sph(-.2,.6,0,.18,P.co);box(.2,.45,.05,.24,.24,.24,P.bl);cone(0,.5,-.18,.12,.3,P.gr,12)},
bench(){box(0,.33,0,1.4,.08,.5,P.gr);for(const e of[-.5,.5])box(e,0,0,.12,.33,.45,P.cr);box(0,.5,-.24,1.4,.3,.07,P.gr)},
market_stall(){fl();box(0,.08,.15,1.25,.42,.6,P.te);legs(1.2,.95,1.1,P.wh);for(let i=0;i<6;i++)put(new T.BoxGeometry(.24,.05,1.15),i%2?P.wh:P.te,-.6+i*.24,1.2,0,[.25,0,0]);for(let i=0;i<5;i++)sph(-.45+i*.22,.58,.15,.1,[P.or,P.ye,P.pk][i%3])},
compost_bin(){fl('#7dbb6c');for(let i=0;i<4;i++)for(const e of[-1,1]){box(0,.1+i*.16,e*.45,1,.1,.05,P.wi);box(e*.48,.1+i*.16,0,.05,.1,.9,P.wi)}sph(0,.5,0,.42,'#7a4a34',[1,.5,1])},
memorial(){fl('#b9c9a8');put(new T.CylinderGeometry(.22,.38,1.1,5),'#cfc3ae',0,.63,0,[0,.4,.06]);daisy(-.45,.4,.45,P.pk);daisy(.5,.35,.4,P.wh)},
nursery_mat(){for(let i=0;i<9;i++)box(-.45+(i%3)*.45,.02,-.45+Math.floor(i/3)*.45,.44,.06,.44,[P.pk,P.ye,P.te,P.cr][i%4]);sph(.2,.22,.1,.16,P.co)},
room(){box(0,0,0,1.8,.12,1.8,P.wi);box(-.84,.12,0,.1,1.15,1.7,P.cr);box(0,.12,-.84,1.7,1.15,.1,P.cr);box(0,.12,.84,.5,1.15,.1,P.cr);put(new T.ConeGeometry(1.35,.7,4),P.co,0,1.62,0,[0,.785,0]);box(-.3,.12,-.3,.7,.25,.9,P.te)},
plot(){box(0,0,0,1.6,.1,1.6,'#a0694a');for(let i=0;i<4;i++)box(-.6+i*.4,.1,0,.2,.08,1.5,'#7a4638')},
_(){}};

{const OT={shelter:1,storage:.9,kiln:1,forge:1.1,shelf:1,latrine:1.1,shower:1.1,refrigerator:1.1,loom:.9,mill:1.3,pump:.9,waterwheel:1,solar_panel:.8,lamp:1.2,school_board:.9,server_rack:1.2,easel:1,market_stall:1.1,memorial:1,room:1.6,hearth:.6,cistern:.7,stove:.8,battery_bank:.6},ON={"shelter": "지붕 있는 집", "bed": "짚자리", "storage": "보관대", "workbench": "작업대", "table": "함께 쓰는 탁자", "hearth": "돌 화덕", "kiln": "가마", "forge": "용광로", "chair": "나무 의자", "double_bed": "2인 침대", "cradle": "요람", "sofa": "천 소파", "shelf": "책장", "washbasin": "세면대", "latrine": "뒷간", "shower": "샤워기", "stove": "조리 화덕", "refrigerator": "냉장고", "dining_table": "식탁", "loom": "베틀", "potter_wheel": "물레", "mill": "방앗간", "pump": "물 펌프", "cistern": "물 저장통", "waterwheel": "물레방아 발전기", "solar_panel": "태양광판", "battery_bank": "축전지 묶음", "lamp": "전등", "desk": "책상", "school_board": "칠판", "laboratory": "실험대", "computer_desk": "계산 책상", "server_rack": "모델 학습 장비", "easel": "그림 이젤", "drum": "손북", "board_game": "나무 놀이판", "toy_box": "장난감 바구니", "bench": "정원 의자", "market_stall": "장터 가판", "compost_bin": "퇴비통", "memorial": "기억의 돌", "nursery_mat": "가족 놀이 매트", "room": "방 한 칸 (8×8)", "plot": "맨 밭"},OL=new Set(["shelter", "hearth", "kiln", "forge", "latrine", "stove", "loom", "potter_wheel", "mill", "pump", "cistern", "waterwheel", "solar_panel", "battery_bank", "server_rack", "market_stall", "compost_bin", "memorial", "room", "plot"]);
for(const k in OM)if(k!='_'){if(OL.has(k))IT['o_'+k]={n:ON[k],t:OT[k]||.4,b:()=>OM[k]()};else IT['p_'+k]={n:ON[k],f:1,t:.3,b:()=>{off.multiply(new T.Matrix4().compose(new T.Vector3(-.52,0,-.52),new T.Quaternion(),new T.Vector3(.55,.55,.55)));OM[k]()}}}}
const CELL=2,LV=1.6,R=3,LINK=8; // cell width, storey height, reach of a region in cells, cells between two regions
const REG=[
{n:'꽃담 언덕',s:0,c:['#e8c4b4','#c98f55','#c0507c'],roof:'dome',tw:'sq',w:{floor:3,stair:4,bridge:1,tower:2.4,field:3,arch:1,tree:2,house:1},crop:['berry','sun']},
{n:'물길 정원',s:1,c:['#ead6b8','#c98f55','#d6705f'],roof:'dome',tw:'sq',w:{floor:3,stair:3,bridge:2,tower:1.6,pool:3,arch:3,fount:1,tree:1},crop:['sun']},
{n:'별빛 층계',s:2,c:['#6f9fbe','#c98f55','#80589e'],roof:'scope',tw:'cy',w:{floor:2,stair:6,bridge:1.5,tower:3,arch:1,tree:1,water:1},crop:['mush']},
{n:'깃발 성곽',s:3,c:['#6a88a0','#c98f55','#9c4070'],roof:'cone4',tw:'sq',w:{floor:3,stair:3,bridge:2,tower:3.6,arch:3,field:1},crop:['pump']},
{n:'파도 부두',s:4,c:['#e6b87c','#c98f55','#7456ac'],roof:'light',tw:'cy',w:{floor:3,stair:3,bridge:4,tower:2,pool:1.6,house:1.6,snack:1},crop:['berry']},
{n:'숲 테라스',s:5,c:['#cfc68e','#c98f55','#8a9130'],roof:'cone4',tw:'sq',w:{floor:4,stair:4,bridge:1,tower:1.2,tree:5,field:3,house:1},crop:['mush','pump']},
{n:'바람 고개',s:6,c:['#e88a64','#c98f55','#b83a34'],roof:'mill',tw:'oc',w:{floor:3,stair:4,bridge:2,tower:2.8,field:2,arch:1,water:1},crop:['pump','sun']},
{n:'종소리 탑',s:7,c:['#e4a683','#c98f55','#a8485e'],roof:'bell',tw:'sq',w:{floor:2,stair:4,bridge:2,tower:3.6,arch:2,fount:1,wheel:.8},crop:['berry']}];
const rng=s=>{s=(s*7919+12345)%2147483647;for(let i=0;i<5;i++)s=(s*48271)%2147483647;return()=>{s=(s*48271)%2147483647;return s/2147483647}};
const spot=n=>{const o=n%2,h=n>>1;return{x:(h+0)*LINK*CELL,y:o*2*LV,z:-(h+o)*LINK*CELL,k:n%8}}; // up-right, then down-right
const SAY={floor:'새 바닥을 깔고 있어요',stair:'계단을 놓고 있어요',bridge:'다리를 잇고 있어요',tower:'탑을 쌓아 올리고 있어요',roof:'지붕을 얹고 있어요',arch:'아치를 세우고 있어요',tree:'나무를 심고 있어요',field:'씨앗을 뿌리고 있어요',pool:'물길을 내고 있어요',house:'잠잘 집을 짓고 있어요',fount:'분수를 만들고 있어요',water:'물탱크를 세우고 있어요',snack:'간식 공장을 짓고 있어요',wheel:'관람차를 세우고 있어요'};
const CEN={n:'중앙 마을',s:0,c:['#ecd0a8','#c98f55','#c4543f'],roof:'dome',tw:'cy',w:{},crop:['sun']},regN=n=>n?{...REG[n%8],n:S?.vn?.[n]||REG[n%8].n}:CEN;
const center=()=>{const L=[],at={},cell=(x,z,t='f')=>at[x+','+z]={x,z,h:0,t,...(t=='f'?{nb:[]}:{})},fl=(x,z,u,t='f')=>{const c=cell(x,z,t);L.push({k:'floor',c,from:c,v:.5,u});if(t=='f')for(const[i,j]of[[1,0],[-1,0],[0,1],[0,-1]]){const q=at[(x+i)+','+(z+j)];if(q?.t=='f'){q.nb.push(c);c.nb.push(q)}}return c};
 for(const[x,z,u]of[[0,0,3],[-1,0,1],[1,0,1],[-2,0,0],[2,0,0],[-3,0,4],[3,0,4],[0,1,1],[0,2,3],[-1,2,0],[1,2,0],[-2,2,4],[2,2,4],[0,3,2],[-2,1,0],[2,1,0]])fl(x,z,u);
 for(const[k,x,z,fx_,fz]of[['yard',-1,-1,-1,0],['stall',1,-1,1,0],['bank',-2,-1,-2,0],['plant',-3,-1,-3,0],['grove',2,-1,2,0],['quarry',3,-1,3,0],['lake',-1,1,-1,2],['pit',1,1,1,2]]){const c=fl(x,z,0,'x');L.push({k,c,from:at[fx_+','+fz],v:.5})}
 for(const[x,z,m]of[[-2,-2,2],[2,-2,1]]){const c=fl(x,z,0,'x');for(let j=0;j<m;j++)L.push({k:'tower',c,from:c,j,v:.5,u:10});L.push({k:'roof',c,from:c,j:m,v:.5,u:10})}
 for(const[k,x,z]of[['lamp',-3,0],['lamp',3,0],['pots',-2,2],['pots',2,2],['flag',0,3]])L.push({k,c:at[x+','+z],from:at[x+','+z],v:.5});return{L,road:[],g:CEN,n:0}};
const seeds=[],plans=[],ky=(x,z)=>x+','+z;
const seed=n=>{if(seeds[n])return seeds[n];if(!n)return seeds[0]=center();const g=REG[n%8],r=rng(311*(n+2)),occ=new Map(),L=[],road=[];
 const o=n%2,out=o?[1,0]:[0,-1],inn=o?[0,1]:[-1,0];for(let i=1;i<=3;i++){occ.set(ky(out[0]*i,out[1]*i),{x:out[0]*i,z:out[1]*i,h:o?(i<3?0:-1):(i<3?0:1),t:'r'});if(n)occ.set(ky(inn[0]*i,inn[1]*i),{x:inn[0]*i,z:inn[1]*i,h:0+(i>2?(o?-1:1):0),t:'r'})}
 const hid=new Set(),at=(x,z)=>occ.get(ky(x,z)),ok=(x,z)=>Math.abs(x)<=R&&Math.abs(z)<=R&&!occ.has(ky(x,z))&&!hid.has(ky(x,z));
 const clear=(x,z,h,tall=0)=>{for(let d=1;d<4;d++){const b=at(x-d,z-d),f=at(x+d,z+d);if(b&&h+tall>b.h+d-1)return 0;if(f&&f.h+(f.tall||0)>h+d-1)return 0}return 1};
 const put_=(x,z,h,t,e={})=>{const c={x,z,h,t,...e};occ.set(ky(x,z),c);return c},push=(k,c,from,e={})=>L.push({k,c,from,...e});
 const c0=put_(0,0,0,'f',{nb:[]});push('floor',c0,c0);const fl=[c0],joinc=(a,b)=>{a.nb.push(b);b.nb.push(a)};
 const D4=[[-1,0],[0,-1],[1,0],[0,1]],ks=Object.keys(g.w),tot=ks.reduce((a,k)=>a+g.w[k],0);let bad=0,tw=0;
 while(L.length<64&&bad<1500){bad++;let q=r()*tot,k=ks[0];for(const e of ks){if((q-=g.w[e])<0){k=e;break}}
  if(L.length<4&&k!='stair'&&k!='floor')continue;const b=fl[Math.floor(Math.pow(r(),.7)*fl.length)],i=Math.floor(r()*4),[dx,dz]=D4[i],up=i<2;
  const x=b.x+dx,z=b.z+dz;
  if(k=='tree'){if(b.deco||b==c0)continue;b.deco=1;push('tree',b,b,{v:r()});bad=0;continue}
  if(k=='arch'){if(b.deco||b==c0||b.nb.length<2||at(b.x-1,b.z-1)||hid.has(ky(b.x,b.z)))continue;b.deco=1;push('arch',b,b,{v:b.nb[0].x!=b.x});hid.add(ky(b.x-1,b.z-1));bad=0;continue}
  if(!ok(x,z))continue;
  if(k=='floor'){if(!clear(x,z,b.h))continue;const c=put_(x,z,b.h,'f',{nb:[]});joinc(b,c);fl.push(c);push('floor',c,b);bad=0;continue}
  if(k=='stair'||k=='bridge'){const x2=x+dx,z2=z+dz,h=k=='stair'?b.h+(up?1:-1):b.h;if(!ok(x2,z2)||h>3||h<-2||!clear(x2,z2,h)||!clear(x,z,Math.max(b.h,h)-(k=='stair'?1:0)))continue;const s=put_(x,z,(b.h+h)/2,k[0]=='s'?'s':'b',{nb:[],a:b.h,b:h,dx,dz}),c=put_(x2,z2,h,'f',{nb:[]});joinc(b,s);joinc(s,c);fl.push(c);push(k,s,b);push('floor',c,s);bad=0;continue}
  const tall=k=='tower'||k=='water'||k=='wheel';if(tall&&([[-1,-1],[-2,-2],[-1,0],[0,-1]].some(a=>at(x+a[0],z+a[1])&&at(x+a[0],z+a[1])!=b)))continue;if(!tall&&!clear(x,z,b.h))continue;if(k=='tower'&&tw>=6||(k=='house'||k=='fount'||k=='water'||k=='snack'||k=='wheel')&&L.some(a=>a.k==k))continue;
  const c=put_(x,z,b.h,'x',{tall:tall?2:0});if(tall)for(const a of[[-1,-1],[-2,-2]])hid.add(ky(x+a[0],z+a[1]));
  if(k=='tower'){tw++;const m=1+Math.floor(r()*3.2);push('floor',c,b);for(let j=0;j<m;j++)push('tower',c,b,{j});push('roof',c,b,{j:m})}
  else{push('floor',c,b);push(k,c,b,{v:r(),side:ok(x+1,z)?1:0});if(k=='pool'&&ok(x+1,z))hid.add(ky(x+1,z))}bad=0}
 // the road from the region before, laid the moment this one opens
 if(n){const p=(n-1)%2,d=p?[1,0]:[0,-1],s=p?-1:1,a=spot(n-1),b=spot(n);let h=0;for(let i=1;i<LINK;i++){const x=d[0]*i,z=d[1]*i;if(i==2||i==6){road.push({k:'stair',c:{x,z,a:h,b:h+s,dx:d[0],dz:d[1]}});h+=s}else road.push({k:i==4?'bridge':'floor',c:{x,z,h,a:h,b:h,dx:d[0],dz:d[1],thin:1}})}}
 return seeds[n]={L,road,g,n}};
// ---- open growth. S.k[n]: how many pieces of the seed are kept, S.x[n]: every piece built after that, with its place.
const DEEP=64,HIGH=38,D4_=[[-1,0],[0,-1],[1,0],[0,1]],TALL={house:.9,snack:.9,fount:.5,water:1.7,wheel:1.7,...Object.fromEntries(Object.keys(IT).filter(k=>IT[k].t).map(k=>[k,IT[k].t]))};
const low_=k=>FA[k]?Math.max(0,(TALL[k]||0)-1):TALL[k]||0;
const deco=(c,k,j)=>{if(k=='tree'||k=='arch'||IT[k]?.f)c.deco=1;deco_(c,k,j)},deco_=(c,k,j)=>{const t=k=='arch'?1.6:k=='tree'?.5:k=='roof'?.8+.875*j:low_(k);c.tall=Math.max(c.tall||0,t)};
const plan=n=>{if(plans[n])return plans[n];const q=seed(n),o=n%2,k=S.k[n],L=q.L.slice(0,k),occ=new Map(),hid=new Set(),P_=plans[n]={L,road:q.road,g:q.g,n,occ,hid};
 for(const[d,s]of n?[[o?[1,0]:[0,-1],o?-1:1],[o?[0,1]:[-1,0],o?-1:1]]:[[[0,-1],1]])for(let i=1;i<=3;i++)occ.set(ky(d[0]*i,d[1]*i),{x:d[0]*i,z:d[1]*i,h:i>2?s:0,t:'r'});
 for(const[x,z]of o?[]:[[-3,-5],[-3,-6],[-2,-5],[-5,-3],[-6,-3],[-5,-2]])occ.set(ky(x,z),{x,z,h:2,t:'n'}); // the neighbours' near corners
 const has=new Set(L.map(p=>p.c));for(const c of has){occ.set(ky(c.x,c.z),c);c.deco=0;c.tall=0;if(c.nb)c.nb=c.nb.filter(e=>has.has(e))}
 if(n){const d=o?[0,1]:[-1,0],c0=L[0].c,c=P_.gate={x:d[0],z:d[1],h:0,t:'f',nb:[c0],deco:1};occ.set(ky(c.x,c.z),c);c0.nb.push(c)} // the road's last flagstone is ground to build from, too
 for(const c of has)c.on=1;L[0].c.o=S.o?.[n];if(P_.gate)P_.gate.on=1;
 for(const p of L){deco(p.c,p.k,p.j);if(p.k=='pool'&&p.side)hid.add(ky(p.c.x+1,p.c.z))}
 for(const r of S.x[n]||(S.x[n]=[])){claim(P_,r);lay(P_,r)}for(const j of S.p[n]||(S.p[n]=[]))for(const r of j.r)claim(P_,r);for(const c of occ.values())if(c.t!='r')c.n??=n;if(n)road_(n,P_);return P_};
// one saved piece: [kind, x, z, h, from x, from z, storey or -1, variation, top a, top b, dx, dz, side, solid, look or -1, who built it]
// claim: the ground is taken as soon as somebody decides on it. lay: the piece now stands and can be walked on.
const claim=(P_,[k,x,z,h,fx,fz,j,v,a,b,dx,dz,side,solid])=>{const{occ,hid}=P_;let c=occ.get(ky(x,z));if(!c){c={x,z,h,e:1,n:P_.n};if(k=='stair'||k=='bridge')Object.assign(c,{t:k[0],a,b,dx,dz,nb:[]});else if(solid)c.t='x';else{c.t='f';c.nb=[]}occ.set(ky(x,z),c)}else if(FA[k]&&c.t=='f')c.pend=1;deco(c,k,j);if(k=='pool'&&side)hid.add(ky(x+1,z));return c};
const piece=(P_,[k,x,z,h,fx,fz,j,v,a,b,dx,dz,side,solid,u,by])=>{const c=P_.occ.get(ky(x,z)),p={k,c,from:P_.occ.get(ky(fx,fz))||c,v};if(j>=0)p.j=j;if(side)p.side=1;if(u>=0)p.u=u;if(by>=0)p.by=by;return p};
const lay=(P_,r,p=piece(P_,r))=>{const c=p.c;if(FA[r[0]]&&c.t=='f'){c.t='x';c.o=r[15];for(const q of c.nb)q.nb=q.nb.filter(e=>e!=c)}if(c.o==null&&r[15]>=0)c.o=r[15];if(!c.on){c.on=1;if(c.nb){const js=(p,q)=>{if(p&&p.nb&&p!=q&&!p.nb.includes(q)){p.nb.push(q);q.nb.push(p)}};js(p.from,c);if(c.t=='f')for(const[i,m]of D4_){const q=P_.occ.get(ky(c.x+i,c.z+m));if(q&&q.on&&q.t=='f'&&q.h==c.h)js(q,c)}}}P_.L.push(p);return p};
const sight=({occ,hid})=>{const at=(x,z)=>occ.get(ky(x,z)),inside=(x,z)=>Math.abs(x)<=R&&Math.abs(z)<=R||x<=R&&z<=R&&Math.abs(x-z)<=3&&x+z<0&&x+z>=-DEEP;
 const seen=(x,z,h,tall,me)=>{const bad=(X,Z,d,back)=>{const q=at(X,Z);if(!q||q==me)return 0;return back?h+tall>q.h+d:q.h+(q.tall||0)>h+d};
  for(let d=1;d<17;d++)if(bad(x-d,z-d,d-1,1)||bad(x+d,z+d,d-1,0)||bad(x-d,z-d+1,d,1)||bad(x-d+1,z-d,d,1)||bad(x+d,z+d-1,d,0)||bad(x+d-1,z+d,d,0))return 0;return 1};
 return{seen,free:(x,z)=>inside(x,z)&&!at(x,z)&&!hid.has(ky(x,z))}};
// would there still be a way up after building e? Looks a few storeys ahead, so a village never walls itself in.
const wayUp=(P_,e)=>{const{occ,hid}=P_,{free,seen}=sight(P_),tmp=[];let tries=1500;const set=(x,z,h,t,tall=0)=>{const c={x,z,h,t,tall};occ.set(ky(x,z),c);return c};
 if(e)for(const[k,x,z,h,,,j,,,,,,side,solid]of e.r){const key=ky(x,z);if(k=='pool'&&side){const w=ky(x+1,z);if(!hid.has(w)){hid.add(w);tmp.push(()=>hid.delete(w))}}if(occ.has(key)){const c=occ.get(key),o=c.tall||0;tmp.push(()=>c.tall=o);deco_(c,k,j)}else{const c=set(x,z,h,solid?'x':k=='stair'?'s':k=='bridge'?'b':'f');tmp.push(()=>occ.delete(key));deco_(c,k,j)}}
 const go=(b,k)=>{if(!k)return 1;if(b.x+b.z<=6-DEEP||b.h>=HIGH-1)return 1;if(--tries<0)return 0;for(const[dx,dz]of[[-1,0],[0,-1]]){const x=b.x+dx,z=b.z+dz,x2=x+dx,z2=z+dz,h=b.h+1;
   if(!free(x,z))continue;if(free(x2,z2)&&seen(x2,z2,h,0,b)&&seen(x,z,h-1,0,b)){set(x,z,h-.5,'s');const c=set(x2,z2,h,'f'),q=go(c,k-1);occ.delete(ky(x,z));occ.delete(ky(x2,z2));if(q)return 1}
   if(seen(x,z,b.h,0,b)){const c=set(x,z,b.h,'f'),q=go(c,k);occ.delete(ky(x,z));if(q)return 1}}return 0};
 const tops=[...occ.values()].filter(c=>c.t=='f'&&!c.pend).sort((a,b)=>b.h-a.h||a.x+a.z-b.x-b.z);let ok=0;for(const c of tops)if(go(c,6)){ok=1;break}
 tmp.reverse().forEach(f=>f());return ok};
// every place where something can be joined on right now. Each entry is one small project: {k, at, r:[saved pieces]}
const options=n=>{const P_=plan(n),{occ,hid,L,g}=P_,at=(x,z)=>occ.get(ky(x,z)),out=[];
 const{free,seen}=sight(P_);
 const cells=[...occ.values()].filter(c=>c.t=='f'&&c.on&&!c.pend),lvl_={},pos={},soon=(S.p[n]||[]).flatMap(j=>j.r);for(const c of occ.values())if(c.t=='f')lvl_[c.h]=(lvl_[c.h]||0)+1;
 for(const p of L)(pos[p.k]||=[]).push(p.c);for(const r of soon)(pos[r[0]]||=[]).push({x:r[1],z:r[2]});
 const near=(x,z,k,d=4)=>pos[k]?.some(c=>Math.abs(c.x-x)+Math.abs(c.z-z)<d),fresh=new Set(L.slice(-9).map(p=>p.k).concat(soon.map(r=>r[0]))),R0=m=>Math.floor(Math.random()*m),pc=(k,x,z,h,f,e={})=>[k,x,z,h,f.x,f.z,e.j??-1,+Math.random().toFixed(3),e.a??0,e.b??0,e.dx??0,e.dz??0,e.side??0,e.solid??0,e.u??-1,-1];
 const add=(k,at,s,f)=>out.push({k,at,s,f}),paveU=()=>[0,0,0,1,2,3,4][R0(7)];
 for(const b of cells){const root=b==L[0].c,nb=b.nb.filter(c=>c.on);
  if(!b.deco&&!root){for(const k of['tree',...FLAT])if(!near(b.x,b.z,k)&&!near(b.x,b.z,'tree',2))add(k,b,1,()=>[pc(k,b.x,b.z,b.h,b)]);const st=nb.length==2&&(nb[0].x==nb[1].x||nb[0].z==nb[1].z);if(st&&!near(b.x,b.z,'arch')&&seen(b.x,b.z,b.h,1.6,b))add('arch',b,1,()=>{const r=pc('arch',b.x,b.z,b.h,b);r[7]=nb[0].x!=b.x?1:0;return[r]})}
  for(let i=0;i<4;i++){const[dx,dz]=D4_[i],x=b.x+dx,z=b.z+dz,up=i<2;if(!free(x,z))continue;
   if(seen(x,z,b.h,0,b)){const q=D4_.filter(([m,o])=>at(x+m,z+o)?.h==b.h&&at(x+m,z+o).t=='f').length;add(lvl_[b.h]<18?'floor':'wide',b,q,()=>[pc('floor',x,z,b.h,b,{u:paveU()})]);
    if(!near(x,z,'field',3))add('field',b,1,()=>[pc('floor',x,z,b.h,b,{solid:1}),pc('field',x,z,b.h,b,{u:R0(4)})]);if(!near(x,z,'pool')){const side=free(x+1,z)?1:0;add('pool',b,1,()=>[pc('floor',x,z,b.h,b,{solid:1}),pc('pool',x,z,b.h,b,{side})])}
    let hi=0;for(const t of[.5,1,1.4,2.3])if(seen(x,z,b.h,t,b))hi=t;else break;for(const k of THINGS)if(low_(k)<=hi&&!fresh.has(k))add(k,b,1,()=>[pc('floor',x,z,b.h,b,{solid:1}),pc(k,x,z,b.h,b)])}
   const x2=x+dx,z2=z+dz;if(free(x2,z2))for(const k of['stair','bridge']){const h=k=='stair'?b.h+(up?1:-1):b.h;if(h<-2||h>HIGH)continue;const mid={x,z};
    if(!seen(x2,z2,h,0,b)||!seen(x,z,Math.max(b.h,h)-(k=='stair'?1:0),0,b))continue;if(k=='bridge'&&near(x,z,'bridge'))continue;
    add(k=='bridge'?k:up?'climb':'down',b,b.h,()=>[pc(k,x,z,(b.h+h)/2,b,{a:b.h,b:h,dx,dz,u:R0(k=='stair'?3:4)}),pc('floor',x2,z2,h,mid,{u:paveU()})])}
   if(!near(x,z,'roof')){let m=1+Math.floor(Math.random()*4.4);while(m&&!seen(x,z,b.h,.8+.875*m,b))m--;if(m)add('tower',b,m,s=>{const u=(s==2&&R0(2)?2:s==7&&R0(2)?5:s==6&&R0(2)?4:s==4&&R0(2)?3:R0(9))+10*R0(3),r=[pc('floor',x,z,b.h,b,{solid:1})];for(let j=0;j<m;j++)r.push(pc('tower',x,z,b.h,b,{j,u}));r.push(pc('roof',x,z,b.h,b,{j:m,u}));return r})}}}
 if(out.some(e=>e.k=='climb'))return out.filter(e=>e.k!='wide');for(const e of out)if(e.k=='wide')e.k='floor';return out};
// ---- what each creature is born with. Every kind adds up to 30: nobody is better, only different.
const CATS=['꽃','물','숲','땅','불','번개','손재주','별','바람','바다','쉼','축제'],TAL=['체력','솜씨','머리','말솜씨','빠르기','돌봄'],
 CT=[[5,5,4,4,5,7],[5,4,5,4,7,5],[7,5,4,2,4,8],[9,8,3,2,3,5],[7,9,4,3,4,3],[4,7,7,2,8,2],[5,10,5,3,4,3],[2,5,10,5,4,4],[4,3,4,5,10,4],[4,4,7,9,4,2],[4,4,4,6,2,10],[4,4,3,10,5,4]],
 CAT=[0,1,7,11,9,2,8,10,2,1,0,3,3,4,4,2,5,5,6,6,7,8,9,11],
 BORN=['field','well','tower','stage','stall','grove','vane','house','compost','glass','field','climb','pit','kiln','smith','saw','volt','partf','bridge','house','glassw','stall','stall','stage'],
 PER=['성격이 급해요','꼼꼼해요','욕심이 많아요','다정해요','느긋해요'],PE=[0,3,1,0,2,3,4,4,3,1,0,1,1,0,2,1,0,1,3,0,1,0,2,3],PAL=[10,8,20,23,21,9,22,19,1,5,0,18,13,12,15,14,17,16,11,7,2,4,6,3],
 LOVE=BORN.map(k=>[k]);
const KINDS=FR.length,SETS=40;for(let q=1;q<SETS;q++)for(let i=0;i<KINDS;i++){const f=FR[i].slice();f[0]+=' '+(q+1);FR.push(f);for(const a of[CAT,BORN,PE,LOVE])a.push(a[i]);PAL.push(PAL[i]+q*KINDS)}
const crewNames='꾸러미 별쭉이 돌돌기사 학접이 실몽이 폴짝우편 버섯콩 톱니악어 고리몽 하마장부 새싹토 도토잉 눈뭉이 졸부엉 쓸쓸이 엉디예티 물방코 잔배달 별기린 하품등 보글셰프 깡통배달 폴짝공 나사미 반죽양 칠퐁이 풀달이 네손콩 증기통 가위게 매듭눈 만능발'.split(' ');
const materials='종이 털실 나무 눈·얼음 도자기조명 정크아트 클레이 스팀펑크'.split(' ');
FR.forEach((f,i)=>{f[3]=()=>figure(i);f[0]=crewNames[i%FIG]+(i>=FIG?' '+(1+Math.floor(i/FIG)):'')});
LEDGER.FR.length<FR.length&&FR.slice(LEDGER.FR.length).forEach(f=>LEDGER.FR.push([f[0],f[1]]));
// all ninety-six by name; the ones without a picture yet stay question marks in the book
const DEX=materials.map((_,i)=>crewNames.slice(i*4,i*4+4));
const DAYL=96e4;
let forceT=null;
// ---- every good there is, what it is worth, and where it can come from
const G={stone:['돌',3],soil:['흙',2],wood:['나무',4],leaf:['나뭇잎',1],seed:['씨앗',2],sand:['모래',3],ore:['철광석',3],fert:['비료',3],crop:['작물',4],brick:['벽돌',5],plank:['널빤지',5],step:['계단 조각',9],iron:['철',7],glass:['유리',8],part:['부품',9],bread:['빵',6],snack:['간식',7]},SHOP=['stone','soil','wood','seed'],RAW=['stone','soil','wood','leaf','sand','ore'],EATS=['crop','bread','snack'];
// need: what must be carried here before it can be built. in: what goes in each time. act: what the work looks like, in seconds.
const FA={
quarry:{t:[0,1],need:{},out:{stone:3},act:[['pick',7],['stack',2]],cool:3},pit:{t:[0,1],need:{},out:{soil:3},act:[['shovel',6],['stack',2]],cool:3},grove:{t:[5,0],need:{},out:{wood:3,leaf:2},act:[['chop',6],['leaf',3],['stack',2]],cool:18},
well:{t:[4,5],need:{stone:4},sv:'water'},compost:{t:[5,0],need:{stone:2,wood:3},in:{leaf:2,soil:1},out:{fert:3},act:[['mix',7],['stack',2]]},
field:{t:[5,0],need:{soil:3},line:'water',in:{seed:1,fert:1},out:{crop:6},grow:60},glass:{t:[5,2],need:{glass:4,iron:2},line:'water',in:{seed:1,fert:1},out:{crop:10},grow:55},
kiln:{t:[1,0],need:{stone:4,soil:3},in:{soil:2,wood:1},out:{brick:3},act:[['mix',3],['fire',6],['stack',2]]},saw:{t:[1,0],need:{stone:2,wood:4},in:{wood:2},out:{plank:3},act:[['saw',7],['stack',2]]},stepf:{t:[1,0],need:{brick:4,plank:3},in:{stone:2,brick:1},out:{step:2},act:[['hammer',7],['stack',2]]},
sand:{t:[0,1],need:{plank:2},out:{sand:3},act:[['shovel',6],['stack',2]],cool:3},mine:{t:[0,1],need:{plank:3,stone:2},out:{ore:3},act:[['pick',8],['stack',2]],cool:3},smith:{t:[1,0],need:{brick:5,stone:2},in:{ore:2,wood:1},out:{iron:3},act:[['fire',4],['hammer',5],['stack',2]]},glassw:{t:[1,2],need:{brick:4,stone:2},in:{sand:2,wood:1},out:{glass:2},act:[['fire',7],['stack',2]]},partf:{t:[2,1],need:{brick:4,iron:2},in:{iron:1,plank:1},out:{part:2},act:[['hammer',7],['stack',2]]},
bake:{t:[1,5],need:{brick:4,plank:2},line:'water',in:{crop:2,wood:1},out:{bread:4},act:[['mix',3],['fire',5],['stack',2]]},snack:{t:[1,2],need:{brick:5,part:2},line:'wire',in:{crop:2},out:{snack:3},act:[['mix',5],['stack',2]]},
stall:{t:[3,2],need:{plank:4,brick:2},sv:'shop'},house:{t:[1,5],need:{brick:5,plank:3},sv:'sleep'},stage:{t:[3,4],need:{plank:6,brick:3,glass:1},sv:'fun'},vane:{t:[4,2],need:{plank:4,part:2},sv:'power'},volt:{t:[2,4],need:{brick:4,iron:2,part:2},line:'wire',sv:'power'},cart:{t:[4,3],need:{plank:3,part:2},line:'rail',sv:'carry'}};
for(const k in IT)if(k.startsWith('o_'))FA[k]={t:[1,2],need:{},...(['o_waterwheel','o_solar_panel','o_battery_bank'].includes(k)?{sv:'power'}:{})};for(const g in LEDGER.I)G[g]||=[LEDGER.I[g],LEDGER.fair[g]];
const LAND={floor:{t:[0,1]},climb:{t:[0,1]},down:{t:[0,1]},bridge:{t:[1,0]},tower:{t:[1,0]},tree:{t:[5,0]},bench:{t:[1,5]},flag:{t:[3,1]}},STR={floor:{stone:2,soil:1},stair:{step:2},bridge:{plank:4},tower:{brick:3},roof:{plank:1},duct:{stone:1},wire:{wood:1,iron:1},rail:{plank:1,iron:1},tree:{wood:1},bench:{plank:1},flag:{plank:1}},REC={floor:['floor'],climb:['stair','floor'],down:['stair','floor'],bridge:['bridge','floor'],tower:['floor','tower','tower','roof']},
 BACT={floor:[['shovel',3]],stair:[['post',2]],bridge:[['post',2]],duct:[['dig',2.5]],wire:[['post',2]],rail:[['lay',1.6]],tree:[['dig',2]]},MAKER={};for(const k in FA)for(const g in FA[k].out||{})MAKER[g]||=k;MAKER.water='well';MAKER.power='volt';const LK={duct:'water',wire:'wire',rail:'rail'},KL={water:'duct',wire:'wire',rail:'rail'};
const needOf=k=>FA[k]?.need||STR[k]||{},recOf=k=>REC[k]||(FA[k]?['floor',k]:[k]),NAME=k=>({climb:'올라가는 계단',down:'내려가는 계단',floor:'새 땅',bridge:'다리',tower:'탑',roof:'탑 지붕',stair:'계단',duct:'물길',wire:'전선',rail:'수레 길',plug:'공장 전선',tree:'나무',field:'밭'})[k]||IT[k]?.n||k,josa=(w,a='을',b='를')=>(w.charCodeAt(w.length-1)-44032)%28?a:b,facName=f=>NAME(f.k);
// ---- clock, purses. Money only moves when goods or work change hands; the outside world pays in at the market and nowhere else.
let clock=0,fx=()=>{},onBuilt=()=>{};const T_=()=>clock||S?.T||Date.now();
const vil=n=>S.v[n]||(S.v[n]={bank:0,a:{},pr:{}}),acc=(n,s)=>{const v=vil(n);return v.a[s]||(v.a[s]={w:0,g:{},cb:0,d:0,iu:0,tx:0})};
const mv=(a,b,x)=>{x=Math.round(x);if(x<=0)return;const Z=S.z;const ch=(p,k)=>{if(p=='out'){if(k<0)Z.in+=x;else Z.out+=x}else if(p=='till')Z.till+=k*x;else if(p[0]=='b'){vil(p[1]).bank+=k*x;sim.banks[p[1]]=(sim.banks[p[1]]||0)+k*x;if(k<0)sim.outn+=x}else acc(p[1],p[2]).w+=k*x};ch(a,-1);ch(b,1);fx(a,b,x)};
const tax=(n,s,x)=>{if(x<=0)return;const a=acc(n,s);a.tx+=x*.2;const k=Math.min(Math.floor(a.tx),a.w);if(k>0){a.tx-=k;mv(['m',n,s],['b',n],k)}},led=(n,i)=>(S.f[n]||={})[i]||=({in:{},out:{},st:0,re:0}),got=(n,i,x)=>{const e=S.e[n]||={};e[i]=(e[i]||0)+x;const q=led(n,i);q.gn=(q.gn||0)+x};
const add_=(o,g,q)=>{o[g]=(o[g]||0)+q;if(!(o[g]>0))delete o[g]},sum=o=>Object.values(o||{}).reduce((a,b)=>a+b,0);
const drift=(o,g)=>o[g]??1,pz=g=>Math.max(1,Math.round(G[g][1]*drift(S.z.pr,g))),pv=(n,g)=>Math.max(1,Math.round(G[g][1]*drift(vil(n).pr,g))-(RAW.includes(g)&&G[g][1]>1?1:0)),nud=(o,g,k)=>{o[g]=Math.max(.5,Math.min(2,drift(o,g)*k))};
// ---- one walkable world: every village and the road between them
const RN=new Map(),ck=c=>c.n+','+c.x+','+c.z,cellOf=k=>{const[n,x,z]=k.split(',').map(Number);plan(n);return RN.get(k)||plan(n).occ.get(ky(x,z))},hy=c=>(c.t=='s'?(c.a+c.b)/2:c.h),wpos=c=>{const p=spot(c.n);return[p.x+c.x*CELL,p.y+hy(c)*LV,p.z+c.z*CELL]};
const road_=(n,P_)=>{const q=plan(n-1),c0=q.L[0].c,L=P_.road;let last=c0;for(let i=0;i<6;i++){const c={...L[i].c,n:n-1,t:L[i].k=='stair'?'s':'f',nb:[],on:1,road:1};RN.set(ck(c),c);last.nb.push(c);c.nb.push(last);last=c}last.nb.push(P_.gate);P_.gate.nb.push(last)};
const path_=(a,b)=>{if(a==b)return[a];const q=[a],f=new Map([[a,null]]);for(let i=0;i<q.length;i++){const c=q[i];if(c==b)break;for(const e of c.nb||[])if(e.on&&!f.has(e)){f.set(e,c);q.push(e)}}if(!f.has(b))return null;const o=[];for(let c=b;c;c=f.get(c))o.unshift(c);return o};
const facs=n=>{const P_=plan(n);if(P_.fn!=P_.L.length){P_.fn=P_.L.length;P_.fac=[];P_.L.forEach((p,i)=>{const f=FA[p.k];if(f&&p.by>=0)P_.fac.push({n,i,p,k:p.k,f,own:p.by})})}return P_.fac},fs=f=>(S.f[f.n]||={})[f.i]||=({in:{},out:{},st:0,re:0}),fac_=(n,i)=>facs(n).find(f=>f.i==i);
const tal=(c,i)=>CT[CAT[c.s]][i]+(c.d?.[i]||0),fit=(c,k)=>{const t=(FA[k]||LAND[k]||LAND.bridge).t;return(tal(c,t[0])*.6+tal(c,t[1])*.4)/6},pal=c=>S.c[PAL[c.s]].n==c.n,lit=f=>!!LN('wire')[ck(f.p.c)],quick=(c,k)=>(.55+.45*fit(c,k))*(1+Math.min(.4,(c.m.x?.[k]||0)*.01))*(pal(c)?1.08:1),cap=c=>tal(c,0)>=8?6:tal(c,0)>=5?4:3,here=n=>S.c.filter(c=>c.n==n);
// the middle of the world belongs to the player
const ZC={shop:'stall',market:'yard',bank:'bank',lake:'lake',plant:'plant',quarry:'quarry',pit:'pit',grove:'grove'},zp=k=>plan(0).L.find(p=>p.k==ZC[k]),zcell=k=>zp(k).from;
const ztick=()=>{const Z=S.z,t=T_(),dt=Math.min(600,Math.max(0,t-Z.t)/6e4);if(dt<.05)return;Z.t=t;Z.pot=Math.min(140,Z.pot+dt*(14+5*S.c.filter(c=>c.n>0).length));for(const g of SHOP){const r=Z.fr;r[g]=(r[g]||0)+dt*(g=='wood'?3:4);const k=Math.floor(r[g]);if(k){r[g]-=k;Z.stock[g]=Math.min(24,Math.max(Z.stock[g]||0,0)+k)}}for(const o of[Z.pr,...S.v.map(v=>v.pr)])for(const g in o)o[g]+=(1-o[g])*Math.min(1,dt*.15);
 let h=0;while(t-Z.it>=36e5&&h++<48){Z.it+=36e5;for(const c of S.c)if(c.n>0){const a=acc(c.n,c.s);if(!a.d)continue;a.iu+=Math.round(a.d*.05);const x=Math.min(a.w,a.iu);if(x>0){a.iu-=x;mv(['m',c.n,c.s],['b',c.n],x)}}}
 const d=new Date(t+324e5).getUTCDate();if(Z.day!=d){Z.day=d;S.e=[]}};
// where a good can be had right now: my own pile, a neighbour's, or the middle
const src_=(n,s,g)=>{const out=[],a=acc(n,s);if(a.g[g])out.push({t:'y',s,q:a.g[g],p:0,c:yard(n,s)});for(const f of facs(n)){const q=fs(f).out[g];if(q)out.push({t:'f',i:f.i,q,p:f.own==s?0:pv(n,g),c:f.p.from,own:f.own})}for(const o of here(n))if(o.s!=s&&acc(n,o.s).g[g])out.push({t:'y',s:o.s,q:acc(n,o.s).g[g],p:pv(n,g),c:yard(n,o.s),own:o.s});
 const z=S.z.stock[g];if(z)out.push({t:'z',q:z,p:SHOP.includes(g)?pz(g):Math.ceil(pz(g)*1.2),c:zcell(SHOP.includes(g)?'shop':'market')});return out.sort((a,b)=>a.p+(a.t=='z'?2:0)-b.p-(b.t=='z'?2:0))};
const yard=(n,s)=>{const P_=plan(n);return P_.L.map(p=>p.c).find(c=>c.o==s&&c.t=='f')||P_.L[0].c};
const can=(n,g,d=0)=>SHOP.includes(g)||d<9&&facs(n).some(f=>f.f.out?.[g]&&Object.keys(f.f.in||{}).every(q=>can(n,q,d+1)));
// ---- water and wires: laid square by square from where they start
const LN=t=>S.l[t]||={},roots=(n,t)=>{const o=[];if(t=='water'){for(let m=Math.max(1,n-1);m<=n;m++)for(const f of facs(m))if(['well','o_pump','o_cistern'].includes(f.k))o.push([f.p.from,ck(f.p.c),[m,f.i]]);}else if(t=='rail')o.push([zcell('market'),ck(zp('market').c),'z']);else{for(const f of facs(n))if(f.f.sv=='power')o.push([f.p.from,ck(f.p.c),[n,f.i]]);}return o};
const lineTo=(n,t,at)=>{const Ls=LN(t),R_=new Map(roots(n,t).map(r=>[r[0],r])),q=[at],f=new Map([[at,null]]),lim=120;let hit=null;for(let i=0;i<q.length;i++){const c=q[i];if(Ls[ck(c)]||R_.has(c)){hit=c;break}let d=0;for(let e=c;e;e=f.get(e))d++;if(d>=lim)continue;for(const e of c.nb||[])if(e.on&&!e.pend&&!f.has(e)){f.set(e,c);q.push(e)}}if(!hit)return null;
 const out=[];let up,src;if(Ls[ck(hit)]){up=ck(hit);src=Ls[up].src;hit=f.get(hit)}else{const r=R_.get(hit);up=r[1];src=r[2]}for(let c=hit;c;c=f.get(c)){out.push({k:KL[t],key:ck(c),up,src});up=ck(c)}return{out,src}};
const payLine=(n,s,f)=>{const e=LN(f.f.line)[ck(f.p.c)],src=e?.src;if(!src)return;if(src=='z')mv(['m',n,s],'till',Math.min(2,acc(n,s).w));else{const w=fac_(...src);if(w&&w.own!=s){const x=Math.min(2,acc(n,s).w);mv(['m',n,s],['m',src[0],w.own],x);got(src[0],w.i,x);tax(src[0],w.own,x)}}};
// ---- small steps. Everything anybody does is a row of these, and each one takes its time.
const gt=c=>({o:'go',to:ck(c)}),D=(k,s,f)=>({o:'do',k,s,f});
const take=(L,g,q,n)=>({o:'buy',l:{t:L.t,s:L.s,i:L.i,n},g,q,k:L.p?'pay':'stack',f:L.t=='f'?ck(plan(n).L[L.i].c):L.t=='z'?ck(zp(SHOP.includes(g)?'shop':'market').c):null});
const wagon=n=>facs(n).find(f=>f.k=='cart');
const trip=(c,miss,dest,put)=>{const n=c.n,a=acc(n,c.s),W_=wagon(n);let room=cap(c)-sum(c.ld),w=a.w,where=null;const Q=[];for(const g of Object.keys(miss)){let m=miss[g];for(const L of src_(n,c.s,g)){if(where&&L.c!=where)continue;const q=Math.min(m,room,L.q,L.p?Math.floor(w/L.p):99);if(q<1)continue;if(!where){where=L.c;Q.push(gt(L.c));if(L.t=='z'&&W_)room+=12-cap(c);if(L.t=='z')Q.push(D('queue',1.2,ck(zp(SHOP.includes(g)?'shop':'market').c)))}Q.push(take(L,g,q,n));room-=q;w-=q*L.p;m-=q;if(m<1||room<1)break}}
 if(!where)return 0;c.q=[...Q,gt(dest),D('unload',1.4),put];return 1};
const lack=(need,...have)=>{const m={};for(const g in need){const q=need[g]-have.reduce((t,h)=>t+(h?.[g]||0),0);if(q>0)m[g]=q}return m},price_=(n,s,m)=>{let t=0;for(const g in m){let q=m[g];for(const L of src_(n,s,g)){const k=Math.min(q,L.q);t+=k*L.p;q-=k;if(!q)break}if(q)t+=q*(SHOP.includes(g)?pz(g):Math.ceil(G[g][1]*1.2))}return t};
const siteOf=(n,q)=>q.r?plan(n).occ.get(ky(q.r[4],q.r[5])):cellOf(q.at||q.key);
const proj=(c,J)=>{const n=c.n,q=J.q[0],need=needOf(q.k);q.have||={};const s=siteOf(n,q);if(!s?.on)return 0;const miss=lack(need,q.have),N=NAME(J.k);c.m.why=J.why;
 if(!sum(miss)){const f=q.r?n+','+q.r[1]+','+q.r[2]:q.key,v=quick(c,J.k in LAND?J.k:'floor');c.m.do=`${NAME(q.k)}${josa(NAME(q.k))} 놓는 중`;if(FA[q.k])c.m.do=`${NAME(q.k)}${josa(NAME(q.k))} 짓는 중`;c.q=[gt(s),...(BACT[q.k]||[['post',3],['lay',3]]).map(([k,t])=>D(k,t/v,f)),{o:'build',j:J.id,k:q.k=='floor'||q.k=='duct'?'lay':q.k=='wire'?'hang':'hammer',s:(FA[q.k]?5:4)/v,f}];return 1}
 if(Object.keys(miss).some(g=>c.ld[g])){c.m.do=`${N} 지을 재료를 나르는 중`;c.q=[gt(s),D('unload',1.4),{o:'drop',j:J.id}];return 1}
 const more={...miss};if(!q.r)for(const w of J.q.slice(1,6)){if(w.k!=q.k)break;const N_=lack(needOf(w.k),w.have);for(const g in N_)more[g]=(more[g]||0)+N_[g]}if(trip(c,more,s,{o:'drop',j:J.id})){const g=Object.keys(miss)[0];J.poor=0;c.m.do=`${N}에 쓸 ${G[g][0]}${josa(G[g][0])} 구하러 가는 중`;return 1}
 J.no=Object.keys(miss).find(g=>!src_(n,c.s,g).length)||null;if(!J.no)J.poor||=T_();return 0};
// ---- working a place: bring what goes in, do the work, stack what comes out
const okWork=(f)=>{const s=fs(f),F=f.f;if(F.sv||s.bz!=null&&S.c[s.bz].lk==f.n+':'+f.i)return 0;if(F.grow)return s.st==0?sum(s.out)<9:s.st==1&&T_()>=s.re;if(T_()<s.re)return 0;for(const g in F.out)if((s.out[g]||0)>=(g=='leaf'?99:RAW.includes(g)?9:g=='iron'?12:8))return 0;return 1};
const labour=(c,f,wage)=>{const n=c.n,s=fs(f),F=f.f,at=f.p.from,k=ck(f.p.c),v=quick(c,f.k)*(F.in&&!F.grow&&lit(f)?1.6:1),own=f.own==c.s,N=facName(f),who=own?'':FR[f.own][0]+'의 ',W=own?[]:[{o:'wage',to:f.own}],end=q=>{s.bz=c.s;c.lk=f.n+':'+f.i;c.q=[gt(at),...q,...W];return 1};
 if(F.grow&&s.st==1){c.m.do=`${who}${N}에서 작물을 거두는 중`;return end([D('reap',5/v,k),{o:'reap',i:f.i}])}
 const miss=lack(F.in||{},s.in);if(sum(miss)){if(!own)return 0;if(Object.keys(miss).some(g=>c.ld[g])){c.q=[gt(at),D('unload',1.4,k),{o:'put',i:f.i}];s.bz=c.s;c.lk=f.n+':'+f.i;return 1}if(!trip(c,miss,at,{o:'put',i:f.i}))return 0;const g=Object.keys(miss)[0];c.m.do=`${N}에 넣을 ${G[g][0]}${josa(G[g][0])} 구하러 가는 중`;s.bz=c.s;c.lk=f.n+':'+f.i;return 1}
 if(F.grow){c.m.do=`${who}${N}에 씨앗과 비료를 넣는 중`;return end([D('sow',4/v,k),D('sprinkle',4/v,k),{o:'plant',i:f.i}])}
 c.m.do=`${who}${N}에서 ${G[Object.keys(F.out)[0]][0]}${josa(G[Object.keys(F.out)[0]][0])} ${RAW.includes(Object.keys(F.out)[0])?'캐는':'만드는'} 중`;if(f.k=='grove')c.m.do=`${who}숲에서 나무를 하는 중`;return end([...F.act.map(([k_,t])=>D(k_,t/v,k)),{o:'make',i:f.i}])};
const vend=(c,min)=>{const n=c.n,P=[];for(const f of facs(n))if(f.own==c.s)for(const g in fs(f).out){const keep=f.k=='stall'?0:EATS.includes(g)?0:RAW.includes(g)?(g=='leaf'?99:5):g=='step'?2:4,q=fs(f).out[g]-Math.max(keep,EATS.includes(g)||f.k=='stall'?0:Math.min(9,(vil(n).dm||{})[g]||0));if(q>0)P.push({t:'f',i:f.i,g,q,c:f.p.from,p:0,v:q*G[g][1]})}const y=acc(n,c.s).g;for(const g in y)P.push({t:'y',s:c.s,g,q:y[g],c:yard(n,c.s),p:0,v:y[g]*G[g][1]});
 P.sort((a,b)=>b.v-a.v);const A=P[0];if(!A)return 0;const sh=facs(n).find(f=>f.k=='stall'&&f.own!=c.s&&acc(n,f.own).w>=30&&sum(fs(f).out)<20);let room=!sh&&wagon(n)?12:cap(c),Q=[gt(A.c)],k=0;for(const x of P)if(x.c==A.c&&room>0){const q=Math.min(room,x.q);Q.push(take(x,x.g,q,n));room-=q;k+=q}if(k<min)return 0;c.m.do=`${G[A.g][0]}${josa(G[A.g][0])} ${sh?'가게':'중앙 시장'}에 팔러 가는 중`;c.q=[...Q,gt(sh?sh.p.from:zcell('market')),D('unload',1.6,sh?ck(sh.p.c):ck(zp('market').c)),{o:'sell',i:sh?sh.i:-1,k:'pay'}];return 1};
// ---- what has to come first. Wanting one thing that cannot be made yet makes somebody want the thing before it.
const chase=(n,k,B,why)=>{const F=FA[k],L=recOf(k).flatMap(q=>Object.keys(needOf(q))).concat(Object.keys(F?.in||{}));for(const g of L)if(!can(n,g)){const m=MAKER[g];if(facs(n).some(f=>f.k==m)){if((B.$||=new Set()).has(m))continue;B.$.add(m);chase(n,m,B,k)}else if(!B[m]){B[m]={g,k};chase(n,m,B,k)}}if(F?.line=='water'&&!facs(n).some(f=>f.k=='well')&&!B.well){B.well={g:'water',k};chase(n,'well',B,k)}if((k=='snack')&&!facs(n).some(f=>f.f.sv=='power')&&!B.volt){B.volt={g:'power',k};chase(n,'volt',B,k)}};
// an empty square of ground can carry a building, as long as nobody gets cut off
const bare_=(n,c0)=>{const P_=plan(n),root=P_.L[0].c,L=P_.L.map(p=>p.c).filter((q,i,A)=>q.t=='f'&&q.on&&A.indexOf(q)==i);const all=L.length,fr=new Set(facs(n).map(f=>f.p.from));return L.filter(b=>{if(fr.has(b)||b.pend||b==root||b.deco||b==P_.gate||!b.nb.some(q=>q.t=='f'))return 0;if(P_.gate?.nb.includes(b)&&P_.gate.nb.filter(q=>!q.road).length<2)return 0;if(LN('water')[ck(b)]||LN('wire')[ck(b)]||LN('rail')[ck(b)]||b.nb.some(q=>q.t=='s'||q.t=='b'))return 0;if(S.p[n].some(j=>j.q.some(q=>q.key==ck(b))||j.r.some(r=>r[4]==b.x&&r[5]==b.z||r[1]==b.x&&r[2]==b.z)))return 0;const pd=L.filter(q=>q.pend),seen=new Set([root,b,...pd]),q=[root];let k=1;for(let i=0;i<q.length;i++)for(const e of q[i].nb)if(e.on&&!e.road&&!seen.has(e)){seen.add(e);q.push(e);if(e.t=='f'&&e!=P_.gate)k++}return k>=all-1-pd.length})};
const think=c=>{const n=c.n,P_=plan(n),a=acc(n,c.s),m=c.m,F=facs(n),cnt={},by={};for(const f of F)cnt[f.k]=(cnt[f.k]||0)+1;for(const j of S.p[n])cnt[j.k]=(cnt[j.k]||0)+1;const has=k=>cnt[k]>0,size=P_.L.length,mons=here(n).length;
 const B={},goals=['field'];if(size>8)goals.push('climb');if(has('stepf')){if(mons>2)goals.push('house');goals.push('bake','bridge');if(has('bake'))goals.push('stall','tower');if(has('smith')||size>45)goals.push('cart','volt');if(size>60)goals.push('stage','snack','glass')}for(const k of goals){if(FA[k]&&!has(k))B[k]||={k,goal:1};chase(n,k,B)}delete B.$;
 const dm=vil(n).dm={};for(const j of S.p[n])for(const q of j.q.slice(0,8)){const N=lack(needOf(q.k),q.have);for(const g in N)dm[g]=(dm[g]||0)+N[g]}if(goals.includes('volt')&&!(has('volt')&&has('cart'))){dm.iron=9;dm.part=(dm.part||0)+4}for(const k of Object.keys(B).concat(goals))if(!has(k)||k=='climb')for(const q of recOf(k)){const N=needOf(q);for(const g in N)dm[g]=(dm[g]||0)+N[g]}for(const k in B)for(const g in FA[k]?.in||{})dm[g]=Math.max(dm[g]||0,3);
 for(const e of options(n))if(FA[e.k]||LAND[e.k])(by[e.k]||=[]).push(e);const{seen}=sight(P_),spare=bare_(n),keep_=new Set(spare.length>2?spare.filter(b=>b.h==0).sort((a,b)=>Math.abs(a.x)+Math.abs(a.z)-Math.abs(b.x)-Math.abs(b.z)).slice(0,2-(has('volt')?1:0)-(has('cart')?1:0)):[]);for(const b of spare)for(const k of['field',...THINGS]){if(!FA[k]||keep_.has(b)&&k!='volt'&&k!='cart')continue;if(!seen(b.x,b.z,b.h,low_(k),b))continue;const at=b.nb.find(q=>q.t=='f'&&q.on&&!q.road&&!q.pend);if(!at)continue;(by[k]||=[]).push({k,at,s:2,on:b,f:()=>[[k,b.x,b.z,b.h,at.x,at.z,-1,+Math.random().toFixed(3),0,0,0,0,0,0,k=='field'?Math.floor(Math.random()*4):-1,-1]]})}
 const room=spare.length+new Set((by.pit||by.quarry||by.field||by.kiln||[]).filter(e=>!e.on).map(e=>e.at)).size,rich=a.w;
 const early=!has('stepf'),lim=k=>FA[k]?(k=='field'&&has('field')?1+mons/3:early&&RAW.includes(Object.keys(FA[k].out||{x:1})[0])?1+Math.floor(mons/4):early?1:k=='field'?2+size/28:FA[k].grow?1+size/60:1+Math.floor(size/70)):99,jobs=[];
 for(const k in by){if((cnt[k]||0)>=lim(k)||k=='floor'&&(cnt.floor||0)>=1+mons/5)continue;if(early&&FA[k]&&!B[k]&&!['quarry','pit','field'].includes(k))continue;if(recOf(k).some(q=>Object.keys(needOf(q)).some(g=>!can(n,g))))continue;if(FA[k]?.line=='water'&&!F.some(f=>f.k=='well'))continue;if(FA[k]?.line=='wire'&&k=='snack'&&!F.some(f=>f.f.sv=='power'))continue;if(k=='vane'&&!F.some(f=>f.k=='volt')||(k=='volt'||k=='cart')&&has(k))continue;if(k=='tower'&&rich<70||['tree','bench','flag'].includes(k)&&(rich<60||early))continue;
  const o=FA[k],s=cnt[k]||0,gain=k=='floor'?(room<3?9:room<6?3:.4):k=='climb'?4+(room<4?4:0):k=='down'?.2:k=='bridge'?1.5+(room<4?3:0):k=='tower'?1:!o?.5:o.grow?11/(1+s*.35):o.sv?({well:2.5,house:1.3*mons,stall:4,stage:mons,vane:3,volt:7*(1+F.filter(f=>f.f.in&&!f.f.grow).length),cart:9*mons}[k]||1)/(1+s*2):RAW.includes(Object.keys(o.out)[0])?5/(1+s*2):7/(1+s*1.6);
  const cost=recOf(k).reduce((t,q)=>t+price_(n,c.s,needOf(q)),0)+(o?.line=='water'?6:k=='volt'?(8*n+3)*11:k=='cart'?(8*n+3)*12:0);jobs.push({k,cost,gain,b:B[k]})}
 let go_first=1;const tried=[];for(let go_=0;go_<4;go_++){const j=site_(jobs.filter(j=>!tried.includes(j.k)));if(j)return j;if(j===null)return null;tried.push(m.miss)}return null;
 function site_(jobs){if(go_first&&F.some(f=>f.k=='volt'))for(const f of F)if(f.own==c.s&&f.f.in&&!f.f.grow&&!lit(f)&&!jobs.some(j=>j.k=='plug')){jobs.push({k:'plug',cost:33,gain:5,f});break}go_first=0;const r=brain(c,jobs,{room});if(!r?.pick)return null;const J0=r.pick;m.why=r.why;if(J0.cost>a.w){m.goal={k:J0.k,cost:J0.cost};return null}m.goal=null;
 if(J0.k=='plug'){const ln=lineTo(n,'wire',J0.f.p.from);if(!ln){m.miss='plug';return 0}const j={id:S.id++,by:c.s,k:'plug',why:m.why,r:[],q:[...ln.out,{k:'wire',key:ck(J0.f.p.c),at:ck(J0.f.p.from),up:ck(J0.f.p.from),src:ln.src}]};S.p[n].push(j);return j}
 const open=wayUp(P_);let e,ln;const hi=Math.max(...P_.L.map(p=>p.c.h));let L=by[J0.k];const{free}=sight(P_),open4=(x,z)=>D4_.filter(([i,j])=>free(x+i,z+j)).length;for(const q of L){q.r||=q.f(c.s);const z=q.r[0],w=open4(z[1],z[2]);q.w=q.on?(q.on.o==c.s?2:0)-(q.on.nb.length-1)*.5:J0.k=='floor'?w*1.1:FA[J0.k]?-w*.9:0}const far=J0.k=='cart'||J0.k=='volt';if(far){for(const q of L){q.ln=lineTo(n,FA[J0.k].line,q.at);q.w=q.ln?-q.ln.out.length*3:-999}L=L.filter(q=>q.ln&&q.ln.out.length<8*n+34)}for(let i=0;i<14&&L.length;i++){const q=L.reduce((b,e)=>{const s=Math.random()*(J0.k=='climb'?3:1.5)+e.s+e.w+(e.at.o==c.s?.6:0)+(e.at.h>=hi?.5:0);return!b||s>b[1]?[e,s]:b},null)[0];L=L.filter(x=>x!=q);q.r||=q.f(c.s);if(FA[J0.k]?.line){ln=lineTo(n,FA[J0.k].line,q.at);if(!ln)continue}if(q.on)q.on.t='x';const up=!open||wayUp(P_,q);if(q.on)q.on.t='f';if(up){e=q;break}}
 if(!e){m.bad||={};m.bad[J0.k]=T_();m.miss=J0.k;return 0}
 if(e.on&&e.on.o!=null&&e.on.o!=c.s){const x=Math.min(4,a.w);mv(['m',n,c.s],['m',n,e.on.o],x);tax(n,e.on.o,x)}const j={id:S.id++,by:c.s,k:e.k,why:m.why,r:e.r,q:[]};for(const r of j.r){r[15]=c.s;claim(P_,r);j.q.push({k:r[0],r})}if(ln){j.q.splice(e.on?0:1,0,...ln.out);j.q.at(-1).ln={up:ck(e.at),src:ln.src}}S.p[n].push(j);return j}};
// ---- the mind: one question, one answer and a reason. Gemma 4 takes this seat at the very end.
const question=(c,jobs)=>{const a=acc(c.n,c.s);return`너는 ${FR[c.s][0]}. ${TAL.map((x,i)=>x+' '+tal(c,i)).join(', ')}. ${PER[PE[c.s]]}. 가진 돈 ${a.w}, 빚 ${a.d}.\n할 수 있는 일\n${jobs.map((j,i)=>`${i+1}. ${NAME(j.k)} 짓기: 재료값 ${j.cost}, 1분에 약 ${j.gain.toFixed(1)} 벎${j.b?.g?`, 마을에 ${j.b.g=='water'?'물':j.b.g=='power'?'전기':G[j.b.g][0]}이 없음`:''}`).join('\n')}\n번호 하나와 까닭 한 문장으로 답해.`};
const rule=(c,jobs)=>{const m=c.m,a=acc(c.n,c.s);for(const j of jobs)j.u=j.gain/(j.cost+18)*Math.pow(fit(c,j.k),1.3)*(BORN[c.s]==j.k?1.8:1)*(j.b?4:1)*(m.last==j.k?.7:1)*(m.bad?.[j.k]>T_()-9e4?.05:1)*(.7+Math.random()*.6);jobs.sort((x,y)=>y.u-x.u);const X=jobs[0];if(!X)return null;const Y=jobs.find(j=>j.cost<=a.w&&j.u>X.u*.5);const p=Y||X;return{pick:p,why:reason(c,p)}};let brain=rule;
const reason=(c,j)=>{const N=NAME(j.k),b=j.b;if(b?.g&&!['volt','cart'].includes(j.k)){const w=b.g=='water'?'물':b.g=='power'?'전기':G[b.g][0],K=NAME(b.k);return`${K}${josa(K)} ${b.k=='climb'||b.k=='bridge'?'놓으려면':'만들려면'} ${w}${josa(w,'이','가')} 있어야 해. 그런데 아직 나오는 곳이 없어.`}if(j.k=='floor')return'지을 자리가 모자라. 땅부터 넓혀야겠어.';if(j.k=='climb')return'위로 올라갈 때가 됐어. 계단을 놓자.';if(j.k=='field')return'작물을 길러야 마을이 바깥 돈을 벌 수 있어.';if(j.k=='plug')return'우리 공장에도 전기를 이으면 훨씬 빨리 만들 수 있어.';if(j.k=='volt')return'중앙 발전소에서 우리 동네까지 전기를 끌어오자.';if(j.k=='cart')return'매번 걸어서 나르기 힘들어. 시장까지 수레 길을 놓자.';if(j.k=='house')return'다들 쉴 곳이 필요해 보여.';if(BORN[c.s]==j.k)return`${N}${josa(N,'이라면','라면')} 내가 제일 잘해.`;if(FA[j.k]?.out)return`${N}${josa(N,'은','는')} 한 번 만들면 계속 벌 수 있어.`;return'번 돈으로 우리 마을을 멋지게 하고 싶어.'};
// ---- choosing the next row of steps
const free_=c=>{const l=c.lk;c.lk=null;if(l){const[n,i]=l.split(':').map(Number);const f=(S.f[n]||{})[i];if(f?.bz==c.s)f.bz=null}};
const next=c=>{const n=c.n,m=c.m,a=acc(n,c.s),t=T_();c.q=[];free_(c);const roam=()=>{const L=plan(n).L.map(p=>p.c).filter(q=>q.t=='f'&&q.on);return L[Math.floor(Math.random()*L.length)]};
 if(n==0)return staff(c);if((c.en??=100)<18){m.do='쉬는 중';const h=facs(n).find(f=>f.k=='house'&&(f.own==c.s||a.w>=2)),e=EATS.find(g=>src_(n,c.s,g).some(L=>L.p<=a.w&&L.t!='z'));if(e&&!sum(c.ld)){const L=src_(n,c.s,e).find(L=>L.p<=a.w&&L.t!='z');c.q=[gt(L.c),take(L,e,1,n),{o:'eat'}]}c.q.push(gt(h?h.p.from:yard(n,c.s)),D('sleep',h?8:14,h?ck(h.p.c):null),{o:'rest',i:h?h.i:-1});return}
 const J=S.p[n].find(j=>j.by==c.s);
 if(sum(c.ld)){if(J&&proj(c,J))return;const f=facs(n).find(f=>f.own==c.s&&Object.keys(lack(f.f.in||{},fs(f).in)).some(g=>c.ld[g]));if(f&&okWork(f)&&labour(c,f))return;m.do='남은 물건을 내려놓는 중';c.q=[gt(yard(n,c.s)),D('unload',1.4),{o:'yard'}];return}
 if(a.d&&a.w>=150){m.do='은행에 빌린 돈을 갚으러 가는 중';c.q=[gt(zcell('bank')),D('queue',1,ck(zp('bank').c)),{o:'repay',k:'pay',f:ck(zp('bank').c)}];return}
 if(!J&&a.w>=110){const K=S.p[n].find(j=>j.by!=c.s&&j.poor&&t-j.poor>12e4&&acc(n,j.by).w<20);if(K){mv(['m',n,c.s],['m',n,K.by],20);K.by=c.s;K.poor=0;for(const r of K.r)r[15]=c.s;K.why=`${FR[c.s][0]}${josa(FR[c.s][0],'이','가')} 돈을 내고 공사를 이어받았어.`;if(proj(c,K))return}}
 if(!J&&!hold9&&t-(m.tt||0)>4e4&&a.w>20){m.tt=t;const j=think(c);if(j&&proj(c,j))return}
 const mine=facs(n).filter(f=>f.own==c.s&&okWork(f)).sort((x,y)=>(y.f.grow?9:0)-(x.f.grow?9:0)||sum(fs(x).out)-sum(fs(y).out)),alt=m.alt=!m.alt;
 if(alt&&J&&proj(c,J))return;for(const f of mine)if(labour(c,f))return;if(!alt&&J&&proj(c,J))return;
 if(vend(c,a.w<15?1:wagon(n)&&a.w>60?6:3))return;
 if(!J&&!hold9&&!(m.th>t)){m.th=t+9e3;const j=think(c);if(j&&proj(c,j))return}
 const o=facs(n).filter(f=>f.own!=c.s&&okWork(f)&&acc(n,f.own).w>=4)[0];if(o&&a.w<70&&labour(c,o,3))return;
 const want=m.goal?m.goal.cost-a.w:J&&J.q[0]?price_(n,c.s,lack(needOf(J.q[0].k),J.q[0].have))-a.w:0,dry=!(want>0)&&mine.length&&a.w<9?mine[0].k:0;
 if((want>0||dry)&&!m.ask&&a.d<300&&!(m.askt>t-(a.d?24e4:9e4))){m.do='사용자에게 부탁하는 중';c.q=[D('look',1.6),{o:'ask',k:'ask',s:26,g:dry||m.goal?.k||J?.k,w:dry?1:0}];return}
 if(a.w<25){m.do='맨손으로 돌을 줍는 중';c.q=[gt(roam()),D('gather',11),{o:'find'}];return}
 m.do=J?.no?`${G[J.no][0]} 파는 몬을 기다리는 중`:'마을을 둘러보는 중';c.q=[gt(roam()),D('look',3+Math.random()*3)]};
// somebody placed in the middle works for the player: the shop fills faster, and the till pays the wage
const staff=c=>{const m=c.m,L=['quarry','pit','grove'].map(k=>[k,S.z.stock[k=='quarry'?'stone':k=='pit'?'soil':'wood']||0]).sort((a,b)=>a[1]-b[1]),k=L[0][0],p=zp(k);if(S.z.till<3||L[0][1]>=24){m.do=S.z.till<3?'가게에 돈이 생기길 기다리는 중':'중앙 마을을 돌보는 중';const F_=plan(0).L.map(p=>p.c).filter(q=>q.t=='f');c.q=[gt(F_[Math.floor(Math.random()*F_.length)]),D('look',5)];return}
 m.do=`중앙 ${NAME(k)}에서 일하는 중`;const v=quick(c,k);c.q=[gt(p.from),...FA[k].act.map(([a,t])=>D(a,t/v,ck(p.c))),{o:'dig',g:Object.keys(FA[k].out)[0]},gt(zcell('shop')),D('unload',1.4,ck(zp('shop').c)),{o:'stock',k:'pay'}]};
// ---- what happens when a step is over. Anything that is not really there cannot be taken, and nothing is built without its materials.
const DONE={
go(c,s){const by={};let k=0;c.at=s.to;if(c.n<1)return 1;if(s.fee){const w=wagon(c.n);if(w&&w.own!=c.s){const x=Math.min(2,acc(c.n,c.s).w);if(x){mv(['m',c.n,c.s],['m',c.n,w.own],x);got(c.n,w.i,x);tax(c.n,w.own,x)}}}for(const q_ of s.p||[]){const q=cellOf(q_);if(!q||q.o==null||q.o==c.s||q.n!=c.n||k>=2)continue;const x=q.t=='s'||q.t=='b'?1:by[q.o]?0:1;if(x){by[q.o]=(by[q.o]||0)+x;k+=x}}for(const o in by){const x=Math.min(by[o],acc(c.n,c.s).w);if(x>0){mv(['m',c.n,c.s],['m',c.n,+o],x);tax(c.n,+o,x)}}return 1},
do(c,s){if(!['look','queue','sleep','unload'].includes(s.k))c.en=(c.en??100)-s.s*.28;return 1},
buy(c,s){const n=c.n,l=s.l,a=acc(n,c.s);let q=Math.min(s.q,(wagon(n)?12:cap(c))-sum(c.ld)),p=0,to=null,box_,o=null;if(l.t=='z'){box_=S.z.stock;p=SHOP.includes(s.g)?pz(s.g):Math.ceil(pz(s.g)*1.2);to='till'}else if(l.t=='y'){box_=acc(n,l.s).g;o=l.s}else{const f=fac_(n,l.i);box_=fs(f).out;o=f.own}if(o!=null&&o!=c.s){p=pv(n,s.g);to=['m',n,o]}q=Math.min(q,box_[s.g]||0,p?Math.floor(a.w/p):99);if(q<1)return 0;add_(box_,s.g,-q);add_(c.ld,s.g,q);if(p){mv(['m',n,c.s],to,p*q);c.lb=(c.lb||0)+p*q;if(l.t=='z')nud(S.z.pr,s.g,1+.02*q);else{nud(vil(n).pr,s.g,1+.02*q);if(l.i!=null)got(n,l.i,p*q);tax(n,o,p*q)}}return 1},
drop(c,s){const J=S.p[c.n].find(j=>j.id==s.j);if(!J)return 0;const q=J.q[0];q.have||={};const m=lack(needOf(q.k),q.have);for(const g in m){const k=Math.min(m[g],c.ld[g]||0);if(k){add_(c.ld,g,-k);add_(q.have,g,k)}}J.sp=(J.sp||0)+(c.lb||0);c.lb=0;return 1},
put(c,s){const f=fs(fac_(c.n,s.i)),m=lack(fac_(c.n,s.i).f.in,f.in);for(const g in m){const k=Math.min(m[g],c.ld[g]||0);if(k){add_(c.ld,g,-k);add_(f.in,g,k)}}f.cb=(f.cb||0)+(c.lb||0);f.rn=(f.rn||0)+(c.lb||0);c.lb=0;return 1},
build(c,s){const n=c.n,P_=plan(n),J=S.p[n].find(j=>j.id==s.j),q=J?.q[0];if(!q||sum(lack(needOf(q.k),q.have)))return 0;J.q.shift();const N=needOf(q.k);for(const g in N){add_(q.have,g,-N[g]);S.used[g]=(S.used[g]||0)+N[g]}let p=null;if(q.r){J.r.splice(J.r.findIndex(r=>r==q.r),1);S.x[n].push(q.r);p=lay(P_,q.r);S.b[n]=P_.L.length;if(q.ln)LN(FA[q.k].line)[ck(p.c)]={...q.ln,o:c.s}}else{LN(LK[q.k])[q.key]={up:q.up,src:q.src,o:c.s};S.ll=(S.ll||0)+1}S.log.push([q.k,n]);if(S.log.length>400)S.log.shift();if(p&&FA[q.k]){const e=led(n,P_.L.length-1);e.sp=J.sp||0;e.why=J.why}note(c,'지음',`${NAME(q.k)}${!J.q.length&&J.sp?`, ${NAME(J.k)}에 모두 ${J.sp} 씀`:''}`);onBuilt(n,p,J.id);c.m.n=(c.m.n||0)+1;if(!J.q.length){S.p[n].splice(S.p[n].indexOf(J),1);c.m.last=J.k;c.joy=1}return 1},
make(c,s){const f=fac_(c.n,s.i),q=fs(f),F=f.f;for(const g in F.in||{}){if((q.in[g]||0)<F.in[g])return 0}for(const g in F.in||{})add_(q.in,g,-F.in[g]);if(F.line)payLine(c.n,f.own,f);else if(lit(f)){const x=Math.min(1,acc(c.n,f.own).w);mv(['m',c.n,f.own],'till',x)}for(const g in F.out)add_(q.out,g,g=='leaf'?Math.min(F.out[g],Math.max(0,12-(q.out[g]||0))):F.out[g]);q.re=T_()+(F.cool||0)*1000;const x=c.m.x||={};x[f.k]=(x[f.k]||0)+1;return 1},
plant(c,s){const f=fac_(c.n,s.i),q=fs(f);if(sum(lack(f.f.in,q.in)))return 0;for(const g in f.f.in)add_(q.in,g,-f.f.in[g]);payLine(c.n,f.own,f);q.st=1;q.t0=T_();q.re=T_()+f.f.grow*1000;return 1},
reap(c,s){const f=fac_(c.n,s.i),q=fs(f);if(q.st!=1||T_()<q.re)return 0;q.st=0;add_(q.out,'crop',f.f.out.crop+(tal(c,5)>=7?1:0));add_(acc(c.n,f.own).g,'seed',1);const x=c.m.x||={};x[f.k]=(x[f.k]||0)+1;return 1},
wage(c,s){const x=Math.min(4,acc(c.n,s.to).w);if(x>0){mv(['m',c.n,s.to],['m',c.n,c.s],x)}return 1},
sell(c,s){const n=c.n,Z=S.z;let r=0;if(s.i>=0){const f=fac_(n,s.i),q=fs(f),o=acc(n,f.own);for(const g of Object.keys(c.ld)){const p=Math.max(1,Math.floor(pz(g)*(RAW.includes(g)||g=='seed'?.5:.85))),k=Math.min(c.ld[g],Math.floor(o.w/p),24-sum(q.out));if(k<1)continue;add_(c.ld,g,-k);add_(q.out,g,k);q.cb=(q.cb||0)+p*k;r+=p*k;mv(['m',n,f.own],['m',n,c.s],p*k);for(const w of facs(n))if(w.own==c.s&&w.f.out?.[g]){got(n,w.i,p*k);break}}if(r){let cost=0;for(const w of facs(n))if(w.own==c.s){cost+=fs(w).cb||0;fs(w).cb=0}tax(n,c.s,r-cost)}return 1}for(const g of Object.keys(c.ld)){const raw=RAW.includes(g)||g=='seed',p=Math.max(1,Math.floor(pz(g)*(raw?.6:1))),q=Math.min(c.ld[g],Math.floor(Z.pot/p));if(q<1)continue;add_(c.ld,g,-q);Z.pot-=p*q;r+=p*q;nud(Z.pr,g,Math.pow(.985,q));if(!SHOP.includes(g))Z.stock[g]=Math.min(14,(Z.stock[g]||0)+q);for(const f of facs(n))if(f.own==c.s&&(f.f.out?.[g]||f.k=='stall')){got(n,f.i,p*q);break}}if(!r)return 1;mv('out',['m',n,c.s],r);const fee=Math.floor(r*.06);if(fee)mv(['m',n,c.s],'till',fee);const f=facs(n).filter(f=>f.own==c.s);let cost=0;for(const q of f){cost+=fs(q).cb||0;fs(q).cb=0}tax(n,c.s,r-cost);return 1},
yard(c){const a=acc(c.n,c.s);for(const g of Object.keys(c.ld)){add_(a.g,g,c.ld[g]);delete c.ld[g]}c.lb=0;return 1},
find(c){add_(acc(c.n,c.s).g,'stone',1);return 1},
dig(c,s){add_(c.ld,s.g,3);return 1},
stock(c){for(const g of Object.keys(c.ld)){S.z.stock[g]=Math.min(30,(S.z.stock[g]||0)+c.ld[g]);delete c.ld[g]}const x=Math.min(3,S.z.till);if(x)mv('till',['m',0,c.s],x);return 1},
eat(c){for(const g of EATS)if(c.ld[g]){add_(c.ld,g,-1);c.en=Math.min(100,(c.en||0)+35);break}return 1},
rest(c,s){c.en=s.i>=0?100:Math.max(c.en||0,72);if(s.i>=0){const f=fac_(c.n,s.i);if(f.own!=c.s){const x=Math.min(2,acc(c.n,c.s).w);mv(['m',c.n,c.s],['m',c.n,f.own],x);got(c.n,f.i,x);tax(c.n,f.own,x)}}return 1},
ask(c){c.m.askt=T_();return 1},
repay(c){const a=acc(c.n,c.s),x=Math.min(a.d,Math.floor((a.w-70)/10)*10);if(x>0){a.d-=x;mv(['m',c.n,c.s],'till',x)}return 1}};
const SEC={buy:1.1,drop:.3,put:.3,build:5,make:.3,plant:.3,reap:.3,wage:.8,sell:1.6,yard:.3,find:.3,dig:.2,stock:.9,eat:2,rest:.2,ask:26,repay:1.4};
const begin=c=>{if(c.n>0&&c.m.do&&c.m.do!=c.jd&&c.q[0]?.k!='think'){c.jd=c.m.do;note(c,'행동',c.m.do)}const s=c.st=c.q.shift();s.t0=T_();let sec=s.s??SEC[s.o]??1;if(s.o=='go'){const a=cellOf(c.at),b=cellOf(s.to),p=a&&b&&path_(a,b);if(!p){s.x=1;sec=.5}else{s.p=p.map(ck);const R_=LN('rail'),v=(2.1+.11*tal(c,4))*(sum(c.ld)?.82:1),W_=c.n>0&&wagon(c.n),far=W_&&p.some(q=>q.road);let d=0;s.w=[0];s.rl=[];for(let i=1;i<p.length;i++){const A=wpos(p[i-1]),Q=wpos(p[i]),on=far&&R_[ck(p[i-1])]&&R_[ck(p[i])];d+=Math.hypot(Q[0]-A[0],Q[2]-A[2])/(on?v*2.4:v);s.w.push(d);s.rl.push(on?1:0)}if(far)s.cart=1;sec=d+.05;s.fee=s.rl.some(x=>x)?1:0}}if(s.o=='ask')c.m.ask={k:s.g,w:s.w,t:T_()};c.te=s.t0+Math.max(60,sec*1000)};
const turn_=c=>{const s=c.st;let ok=1;if(s){c.st=null;ok=s.x?0:DONE[s.o](c,s)}if(!ok){c.q=[];if(window.T_f)T_f.push([c.s,s.o,s.to||'',s.g||'',c.at,c.m.do])}ztick();if(!c.q?.length)decide(c);begin(c)};
// the whole world moves on one clock, seen or unseen; after a break it is wound forward step by step
const advance=(to,ms)=>{const end=performance.now()+ms;for(;;){let b=null;for(const c of S.c){if(c.n<0)continue;c.te??=S.T;if(c.te<=to&&(!b||c.te<b.te))b=c}if(!b){S.T=clock=Math.max(S.T,to);return 1}S.T=clock=Math.max(S.T,b.te);turn_(b);if(performance.now()>end)return 0}};
const lend=c=>{if(watch)return 0;const a=sim.by[c.s];if(!a)return 0;const b=sim.banks[c.n]||0;if(sim.cash>=140)sim.cash-=100;else if(b>=600)sim.banks[c.n]-=100;else{if(S.h<100||!APP.spend(100,'몬에게 빌려주기'))return 0;S.h-=100;sim.minted+=100}a.w+=100;a.d+=100;a.stuck='';c.m.ask=null;c.joy=1;books();return 1};
const settle=()=>{for(const k of['k','x','p','e','v','o','f'])S[k]||=[];S.l||={};S.j||=[];S.b.forEach((b,n)=>{S.k[n]=n?1:seed(0).L.length;S.x[n]||=[];S.p[n]||=[];S.b[n]=S.k[n]+S.x[n].length;vil(n);for(const j of S.p[n])j.r=j.q.filter(q=>q.r).map(q=>q.r)});for(const c of S.c){c.m||={};c.ld||={};c.q||=[];if(c.st?.o=='go'&&!c.st.w)c.st=null;if(c.n>=0&&(!c.at||!cellOf(c.at)))c.at=ck(plan(c.n).L[0].c),c.st=null}};
const roll=()=>{const d=[0,0,0,0,0,0],i=Math.floor(Math.random()*6);d[i]=1;d[(i+1+Math.floor(Math.random()*5))%6]=-1;return d};
const arrive=(c,n,cell)=>{free_(c);for(const g in c.ld||{})if(c.n>0)add_(acc(c.n,c.s).g,g,c.ld[g]);c.ld={};c.n=n;c.st=null;c.q=[];c.act=null;if(n<0){sim.place(c.s,-1);return}acc(n,c.s);if(n&&S.o[n]==null){S.o[n]=c.s;plan(n).L[0].c.o=c.s}const P_=plan(n),r0=P_.L[0].c;c.at=ck(cell||(n&&S.c.some(o=>o!=c&&o.n==n&&o.at==ck(r0))?P_.gate:r0));c.te=S.T+900;c.m.ask=c.m.goal=null;c.m.th=0;c.m.askt=0;c.m.do='';c.m.why='';c.act=null;c.te=1e18;sim.place(c.s,n,c.at)};
// ---- the mind. When a creature has to settle what to do next, it is shown everything it could do right now, with what
// each thing costs and brings in, and it answers with a number and a reason. Gemma 4 answers on the phone itself.
// Without Gemma, next() decides by rule, as before.
const AI={on:0,cur:null,q:[],ans:new Map(),n:0,bad:0,late:0,ms:0,say:null,id:Date.now()%1e8|0,app:window.App||null,st:{}};
const aiLive=()=>AI.on&&!lag&&Math.abs(Date.now()-S.T)<4000;
const note=(c,k,t)=>{S.j||=[];S.j.push([S.T,c.s,k,t,c.n>=0?acc(c.n,c.s).w:0,c.n]);if(S.j.length>700)S.j.splice(0,60)};
const goods_=o=>Object.keys(o).filter(g=>o[g]>0).map(g=>`${G[g][0]} ${o[g]}개`).join(', '),fetch_=(g,q)=>Math.max(1,Math.floor(pz(g)*(RAW.includes(g)||g=='seed'?.6:1)))*q;
const USE={well:'밭에 물을 대 주고 물값을 받음',stall:'이웃 물건을 사서 되팖',house:'쉬는 몬에게 방값을 받음',stage:'마을이 즐거워짐',vane:'전기를 나눠 주고 돈을 받음',volt:'공장이 1.6배 빨라짐',cart:'중앙까지 두 배 넘게 빨리 나름',floor:'지을 자리가 생김',climb:'위쪽에 새 자리가 생김',down:'아래쪽에 새 자리가 생김',bridge:'건너편에 새 자리가 생김',plug:'내 공장이 1.6배 빨라짐',tower:'마을이 멋져짐',tree:'마을이 예뻐짐',bench:'마을이 예뻐짐',flag:'마을이 예뻐짐'};
const worth=k=>{const F=FA[k];if(!F?.out)return USE[k]||'';let v=0;for(const g in F.out)v+=fetch_(g,F.out[g]);for(const g in F.in||{})v-=G[g][1]*F.in[g];return`${goods_(F.out)}씩 나옴, 한 번에 약 ${Math.max(1,v)} 남음`};
// every job there is to build, without choosing one
const peek=c=>{let L=[];const b=brain,m=c.m,k=[m.goal,m.why,m.miss];brain=(c,jobs)=>{L=jobs.slice();rule(c,L);return null};try{think(c)}finally{brain=b;[m.goal,m.why,m.miss]=k}return L};
const menu=c=>{const n=c.n,m=c.m,a=acc(n,c.s),L=[],keep=[m.do,m.why],J=S.p[n].find(j=>j.by==c.s),F=facs(n),add=(id,s,t)=>L.push({id,s,t:s+(t?` (${t})`:'')});
 const dry=f=>{const ok=f(),q=c.q;free_(c);c.q=[];return ok?q:null};
 if(J&&dry(()=>proj(c,J))){const q=J.q[0],w=lack(needOf(q.k),q.have);add('J',`짓던 ${NAME(J.k)} 마저 짓기`,sum(w)?`더 필요한 것 ${goods_(w)}, 재료값 ${price_(n,c.s,w)}`:'재료가 다 모였음')}
 const seen={};for(const f of F){if(f.own!=c.s||seen[f.k]||!okWork(f)||!dry(()=>labour(c,f)))continue;seen[f.k]=1;const s=fs(f),w=lack(f.f.in||{},s.in),g=Object.keys(f.f.out||{})[0],N=facName(f);let v=0;for(const g in f.f.out)v+=fetch_(g,f.f.out[g]);
  add('f:'+f.i,f.f.grow?s.st==1?`내 ${N}에서 다 자란 작물 거두기`:`내 ${N}에 씨앗과 비료 넣기`:`내 ${N}에서 ${G[g][0]} ${RAW.includes(g)?'구하기':'만들기'}`,`${sum(w)?`재료값 ${price_(n,c.s,w)}, `:''}팔면 약 ${v}${s.out[g]?`, 이미 ${s.out[g]}개 쌓여 있음`:''}`)}
 const q=dry(()=>vend(c,1));if(q){const o={};for(const s of q)if(s.o=='buy')o[s.g]=(o[s.g]||0)+s.q;let v=0;for(const g in o)v+=fetch_(g,o[g]);add('sell',`남는 ${goods_(o)} 팔기`,`약 ${v} 받음`)}
 if(!J){const loan=a.d<300&&!m.ask&&!(m.askt>T_()-9e4);let k=0,land=0;const P=peek(c);for(const j of P.slice(0,4).concat(P.slice(4).filter(j=>j.k=='floor'||j.k=='climb'))){if(k>3&&land)break;const G_=j.k=='floor'||j.k=='climb'||j.k=='bridge';if(m.bad?.[j.k]>T_()-9e4||FA[j.k]&&S.c.some(o=>o!=c&&o.n==n&&AI.ans.get(o.s)?.id=='n:'+j.k)||j.cost>a.w&&(!loan||j.cost>a.w+100))continue;k++;if(G_)land=1;const b=j.b,w=b?.g&&(b.g=='water'?'물':b.g=='power'?'전기':G[b.g][0]);
  add('n:'+j.k,`${NAME(j.k)} 새로 ${LAND[j.k]?'놓기':'짓기'}`,`드는 돈 ${j.cost}${j.cost>a.w?`, 모자란 ${j.cost-a.w}은 사용자에게 빌려야 함`:''}, ${w?`마을에 ${w}${josa(w,'이','가')} 없어 ${NAME(b.k)}${josa(NAME(b.k))} 못 만들고 있음, `:''}${worth(j.k)}`)}}
 let h=0;for(const f of F){if(h>1)break;if(f.own==c.s||!okWork(f)||acc(n,f.own).w<4||!dry(()=>labour(c,f,3)))continue;h++;add('h:'+f.i,`${FR[f.own][0]}의 ${facName(f)}에서 일해 주기`,'품삯 4 받음')}
 if(a.w<25)add('pick','맨손으로 돌 줍기',`오래 걸리고 약 ${fetch_('stone',1)} 받음`);if((c.en??100)<55)add('rest','쉬면서 기운 차리기',`지금 기운 ${Math.round(c.en)}`);if(L.length<2)add('walk','마을을 둘러보기','버는 돈 없음');[m.do,m.why]=keep;return L};
// carry out one of them; false when the world has changed and it cannot be done any more
const roam_=n=>{const L=plan(n).L.map(p=>p.c).filter(q=>q.t=='f'&&q.on);return L[Math.floor(Math.random()*L.length)]};
const run_=(c,id,why)=>{const n=c.n,m=c.m,a=acc(n,c.s),[k,x]=id.split(':'),f=x&&F_(n,+x);c.q=[];free_(c);
 if(k=='J'){const J=S.p[n].find(j=>j.by==c.s);return J&&proj(c,J)}if(k=='f')return f&&f.own==c.s&&okWork(f)&&labour(c,f);if(k=='h')return f&&f.own!=c.s&&okWork(f)&&acc(n,f.own).w>=4&&labour(c,f,3);if(k=='sell')return vend(c,1);
 if(k=='pick'){m.do='맨손으로 돌을 줍는 중';c.q=[gt(roam_(n)),D('gather',11),{o:'find'}];return 1}if(k=='walk'){m.do='마을을 둘러보는 중';c.q=[gt(roam_(n)),D('look',4)];return 1}
 if(k=='rest'){const e=c.en;c.en=9;next(c);c.en=e;return 1}
 if(k=='n'){if(S.p[n].some(j=>j.by==c.s))return 0;const b=brain;let tried=0,j=null;brain=(c,jobs)=>{const p=tried++?tried<4&&jobs.find(j=>['floor','climb','bridge'].includes(j.k)&&j.cost<=a.w):jobs.find(j=>j.k==x);return p?{pick:p,why:tried>1?`${NAME(x)}${josa(NAME(x))} 지을 자리가 없어서 ${NAME(p.k)}부터 놓을래.`:why}:null};try{j=think(c)}finally{brain=b}
  if(j){m.pl.id='J';m.pl.why=j.why;return proj(c,j)}if(m.goal&&!m.ask&&a.d<300){m.do='사용자에게 부탁하는 중';c.q=[D('look',1.6),{o:'ask',k:'ask',s:26,g:m.goal.k,w:0}];return 1}}return 0};
const F_=(n,i)=>fac_(n,i);
const HOLD={J:4,n:4,f:2,h:1};
const book_=(c,s)=>{const a=sim.by[c.s];if(!a)return[];const L=sim.fac.filter(f=>f.own==a.i&&!f.k.startsWith('l:'));L.sort((p,q)=>(q.rev||0)-(p.rev||0));return L.slice(0,s).map(f=>SIM.BY[f.k].n+(f.dead?' (고장)':'')+(f.rev>=1?`, 번 돈 ${Math.round(f.rev)}`:'')).concat(L.length>s?[`모두 ${L.length}곳`]:[])};
const SYS='너는 작은 마을에 사는 몬이다. 네 돈으로 스스로 벌어 마을을 키운다. "할 수 있는 일"에서 하나를 고른다.\n고르는 법: 마을에 없는 것을 만드는 곳을 먼저 짓는다. 짓던 것은 끝낸다. 물건이 많이 쌓였으면 판다. 들인 돈보다 많이 버는 일이 좋다. 방금 한 일만 되풀이하지 않는다.\n답은 한 줄: 고른 일 | 이유\n고른 일은 목록에 있는 말을 그대로 옮긴다. 번호는 쓰지 않는다.\n이유는 혼잣말로 30자쯤. 무엇이 모자라거나 남아서 그러는지 구체적으로 말한다. "필요한 재료를 확보" 같은 뻔한 말은 쓰지 않는다.\n보기\n등대 새로 짓기 | 밤마다 배가 길을 잃던데, 불을 밝히면 뱃삯을 받을 수 있겠어.\n남는 조개 팔기 | 바구니가 꽉 찼네. 더 줍기 전에 팔아 치우자.\n보기의 말은 베끼지 않는다.';
// Which one did it mean? Small models copy the shape of an answer more surely than a number, so the words decide and a number only helps out.
const bare9=t=>t.replace(/[^가-힣a-zA-Z]/g,''),pairs=t=>{const o=new Set();for(let i=0;i<t.length-1;i++)o.add(t.slice(i,i+2));return o};
const near9=(a,b)=>{const p=pairs(bare9(a)),q=pairs(bare9(b));if(!p.size||!q.size)return 0;let k=0;for(const x of p)if(q.has(x))k++;return k/p.size*.65+k/q.size*.35};
const heard=(text,L)=>{const T=String(text||'').replace(/[*`"“”]/g,'').split('\n').map(x=>x.trim()).filter(Boolean).slice(0,2).join(' '),P=T.split('|').map(x=>x.trim().replace(/^(고른 일|이유|답)\s*[:：]\s*/,'')).filter(Boolean),num=x=>/^\d+\s*번?\.?$/.test(x),W=P.filter(x=>!num(x)).map(x=>x.replace(/^\d+\s*[.)]\s*/,''));let o=null,why='';
 if(W.length){const R=L.map(o=>[near9(W[0],o.s),o]).sort((a,b)=>b[0]-a[0]);if(R[0][0]>=.55&&(!R[1]||R[0][0]-R[1][0]>.03)){o=R[0][1];why=W.slice(1).join(' ')}else why=W.at(-1)}
 if(!o){const N=P.filter(num).map(x=>parseInt(x));const k=N.length>1?N.at(-1):N[0]??parseInt(/^(\d+)/.exec(T)?.[1]);o=L[k-1]||null}
 return{o,why:why.slice(0,70)}};
const story=(c,L)=>{const a=acc(c.n,c.s),B=book_(c,4),T=TAL.map((x,i)=>[x,tal(c,i)]).sort((p,q)=>q[1]-p[1]);const no=['brick','plank','step','fert','crop','iron'].filter(g=>!can(c.n,g)).map(g=>G[g][0]);
 return`이름 ${FR[c.s][0]}. ${PER[PE[c.s]]}. 잘하는 것 ${T[0][0]}, ${T[1][0]}. 못하는 것 ${T[5][0]}.\n가진 돈 ${a.w}, 갚을 빚 ${a.d}, 기운 ${Math.round(c.en??100)}/100.\n쌓아 둔 것: ${goods_(owned(c))||'없음'}\n내가 지은 곳: ${B.join(' / ')||'없음'}\n마을: 몬 ${here(c.n).length}명, 땅 ${plan(c.n).L.filter(p=>p.c.t=='f').length}칸${no.length?`, 아직 못 만드는 것 ${no.join(', ')}`:''}\n방금까지 한 일: ${(c.m.mem||[]).join(' / ')||'없음'}\n\n할 수 있는 일\n${L.map(o=>`- ${o.t}`).join('\n')}`};
const send_=()=>{if(AI.cur&&Date.now()-AI.cur.at<15e4)return;AI.cur=null;AI.q=AI.q.filter(r=>S.c[r.s].n==r.n);if(!AI.q.length)return;const i=Math.max(0,AI.q.findIndex(r=>r.n==cur)),r=AI.q.splice(i,1)[0];r.at=Date.now();AI.cur=r;AI.app.ask(r.id,SYS,r.text)};
const wants=c=>AI.cur?.s==c.s||AI.q.some(r=>r.s==c.s);
const ask_=(c,L)=>{const id=++AI.id;for(let i=L.length;i-->1;){const j=Math.floor(Math.random()*(i+1));[L[i],L[j]]=[L[j],L[i]]}AI.q.push({id,s:c.s,n:c.n,L,text:story(c,L)});send_()};
// what comes back from the phone
window.gemma=(id,text,err,ms)=>{const r=AI.cur;if(!r||r.id!=id)return;AI.cur=null;const c=S.c[r.s],{o,why}=heard(text,r.L);
 if(err||!o){AI.bad++;note(c,'오류',err?`Gemma ${err}`:`알아듣지 못한 답: ${String(text).slice(0,60)}`);if(!err)AI.ans.set(r.s,{id:''})}
 else{AI.n++;AI.ms=AI.ms?AI.ms*.8+ms*.2:ms;AI.ans.set(r.s,{id:o.id,s:o.s,why,n:r.n,ms,L:r.L})}
 if(c.st?.k=='think')c.te=Math.min(c.te,S.T+50);send_()};
const over_=c=>{const p=c.m.pl;c.m.pl=null;if(!p)return;const d=acc(c.n,c.s).w-p.w;(c.m.mem||=[]).push(`${p.s} → 돈 ${d<0?d:'+'+d}`);while(c.m.mem.length>3)c.m.mem.shift();note(c,'결과',`${p.s}: 돈 ${d<0?d:'+'+d}`)};
let hold9=0;
const ahead=c=>{if(wants(c)||AI.ans.has(c.s))return;const m=c.m,q=c.q,lk=c.lk,k=[m.do,m.why,m.goal],f=lk&&S.f[lk.split(':')[0]]?.[lk.split(':')[1]];const L=menu(c);c.q=q;c.lk=lk;[m.do,m.why,m.goal]=k;if(f)f.bz=c.s;if(L.length>1)ask_(c,L)};
const decide=c=>{const m=c.m;if(c.n<1||!aiLive()){m.pl=null;return next(c)}const a=acc(c.n,c.s);
 // tiredness, full hands and a debt that can be paid are not a matter of opinion
 if((c.en??100)<18||sum(c.ld)||a.d&&a.w>=150)return next(c);
 if(m.pl){if(m.pl.n-->0&&run_(c,m.pl.id,m.pl.why)){m.why=m.pl.why||m.why;if(m.pl.n<=0)ahead(c);return}over_(c)}
 const A=AI.ans.get(c.s);if(A){AI.ans.delete(c.s);m.tw=0;if(A.id&&A.n==c.n){m.pl={id:A.id,s:A.s,why:A.why,n:HOLD[A.id[0]]&&A.id!='sell'?HOLD[A.id[0]]:0,w:a.w};if(run_(c,A.id,A.why)){m.why=m.pl.why||m.why;note(c,'생각',`${A.s}. 이유: ${A.why||'말하지 않음'} [${(A.ms/1000).toFixed(1)}초, ${A.L.length}가지 중]`);AI.say={s:c.s,n:c.n,t:m.pl.why||A.s,at:lastT};if(m.pl.n<=0)ahead(c);return}m.pl=null;AI.late++;if(A.id[0]=='n')(m.bad||={})[A.id.slice(2)]=T_();note(c,'바뀜',`${A.s}: 생각하는 사이에 이미 끝났거나 할 수 없게 됨`)}else if(!A.id)return next(c)}
 if(!wants(c)){const L=menu(c);if(L.length<2&&L[0]?.id=='walk')return next(c);ask_(c,L)}
 m.tw=(m.tw||0)+1;if(m.tw<=9){m.do='무엇을 할지 생각하는 중';c.q=[D('think',1.4)];return}m.tw=0;hold9=1;try{next(c)}finally{hold9=0}};
// everything that happened, as plain lines that can be sent to somebody
const diary=()=>{const p2=x=>String(x).padStart(2,'0'),D_=t=>{const d=new Date(t);return`${p2(d.getMonth()+1)}-${p2(d.getDate())} ${p2(d.getHours())}:${p2(d.getMinutes())}:${p2(d.getSeconds())}`},w={};
 const V=S.b.map((b,n)=>n?`${regN(n).n}: 몬 ${here(n).length}, 조각 ${b}, 받은 돈 ${vil(n).bank}`:'').filter(Boolean),C=S.c.filter(c=>c.n>0).map(c=>`${FR[c.s][0]}: 돈 ${acc(c.n,c.s).w}, 빚 ${acc(c.n,c.s).d}, ${book_(c,9).join(' / ')||'지은 곳 없음'}`);
 return`이어지는 공간 기록 ${D_(Date.now())}\nGemma ${AI.on?'켜짐':'꺼짐'} · 고른 일 ${AI.n} · 못 알아들음 ${AI.bad} · 늦음 ${AI.late} · 평균 ${(AI.ms/1000).toFixed(1)}초 · ${AI.st.gpu?'그래픽칩':'CPU'} · 메모리 ${AI.st.ram||'?'}GB\n하트 ${S.h}\n${V.join('\n')}\n\n${C.join('\n')}\n\n시간 | 몬 | 종류 | 내용 | 가진 돈\n${(S.j||[]).map(([t,s,k,x,v])=>{const d=w[s]==null?'':v-w[s]?` (${v>w[s]?'+':''}${v-w[s]})`:'';w[s]=v;return`${D_(t)} | ${FR[s][0]} | ${k} | ${x} | ${v}${d}`}).join('\n')}`};
// geometry of one piece, in region coordinates
const hs=(x,z)=>{const t=Math.sin(x*127.1+z*311.7)*43758.5;return t-Math.floor(t)};
const face=(x,y,z,c,f,h=.95)=>{door(x-.42,y,z+1,.5,h,f);door(x+.42,y,z+1,.5,h,f);door(x+1,y,z-.42,.5,h,f,1);door(x+1,y,z+.42,.5,h,f,1)};
const slab=(c,g,n)=>{const x=c.x*CELL,z=c.z*CELL,y=c.h*LV,q=hs(c.x+n*7,c.z),[a,t,e]=g.c,body=q>.78?e:a,dark=body==e?a:P.wi;dly=.1;box(x,y-.18,z,2.02,.18,2.02,t);dly=.2;box(x,y-1.42,z,2,1.24,2,body);if(!c.thin||q>.4)face(x,y-1.36,z,body,g.c[2]==body?P.wi:g.c[2]);box(x,y-1.54,z,2.06,.12,2.06,t);
 dly=.45;if(q<.42){{const l=c.e&&c.h>0?9+y:9;box(x,y-1.5-l,z,1.05,l,1.05,a)};box(x,y-1.9,z,1.35,.36,1.35,a);box(x,y-2.02,z,1.2,.12,1.2,t)}else if(q<.72){box(x,y-2,z,1.5,.46,1.5,a);box(x,y-2.46,z,1,.46,1,body);box(x,y-3.3,z,.5,.84,.5,a)}else for(const[i,j,l]of[[.6,.6,2.4],[-.6,.6,1.5],[.6,-.6,3.2]])box(x+i,y-1.54-l,z+j,.36,l,.36,a);
 dly=.3;box(x,y,z+.93,1.86,.025,.05,a);box(x+.93,y,z,.05,.025,1.86,a)};
const flight=(c,g)=>{const x=c.x*CELL,z=c.z*CELL,N=8,ru=CELL/N,up=c.b>c.a,col=hs(c.x,c.z+9)>.5?g.c[1]:g.c[2]==P.te?P.or:g.c[2];for(let i=0;i<N;i++){dly=.1+i*.09;const t=(i+.5)*ru-1,q=up?(i+1)/N:1-i/N,lo=Math.min(c.a,c.b)*LV,tp=lo+q*LV,bt=lo+(up?i/N:1-(i+1)/N)*LV-.62;box(x+c.dx*t,bt,z+c.dz*t,c.dx?ru:1.3,tp-bt,c.dz?ru:1.3,col)}};
const spanb=(c,g)=>{const x=c.x*CELL,z=c.z*CELL,y=c.h*LV,t=!!c.dz;dly=.15;wall(x,y-1.5,z,2,1.5,1.4,g.c[0],[[0,1.5,1.25]],t);dly=.4;for(const e of[-.66,.66])box(x+(t?e:0),y,z+(t?0:e),t?.1:2,.22,t?2:.1,g.c[1])};
const lvl=(c,g,j)=>{const x=c.x*CELL,z=c.z*CELL,w=1.5-j*.1,y=c.h*LV+j*1.4,[a,t,e]=g.c,col=j%2?a==P.wh?P.co:e:a==P.wh?P.wh:e==P.bl&&a==P.te?P.te:a,wn=P.wi;dly=.1;if(g.tw=='sq'){box(x,y,z,w,1.3,w,col);dly=.3;j?(slit2(x,y+.45,z,w,wn)):(door(x,y,z+w/2,.5,.95,wn),door(x+w/2,y+.35,z,.32,.6,wn,1));box(x,y+1.3,z,w+.16,.1,w+.16,t)}else{const n=g.tw=='oc'?8:36;cyl(x,y,z,w/2-.04,w/2,1.3,col,n);dly=.3;if(!j)box(x,y,z+w/2-.12,.6,1,.3,t),door(x,y,z+w/2+.03,.42,.82,wn);cyl(x,y+1.3,z,w/2+.08,w/2+.08,.1,t,n)}};
const slit2=(x,y,z,w,c)=>{for(const e of[-.28,.28]){door(x+e,y,z+w/2,.2,.52,c);door(x+w/2,y,z+e,.2,.52,c,1)}};
const top_=(c,g,j)=>{const x=c.x*CELL,z=c.z*CELL,y=c.h*LV+j*1.4,[a,t,e]=g.c,w=1.5-j*.1,k=g.roof;dly=.1;
 if(k=='dome'){dome(x,y,z,w*.46,hs(c.x,c.z)>.5?P.te:P.bl);cyl(x,y+w*.44,z,.025,.025,.5,P.ye,8);sph(x,y+w*.44+.55,z,.08,P.ye)}
 if(k=='cone4'){cone(x,y,z,w*.74,1.25,a==P.gr?P.or:P.co,4);cyl(x,y+1.2,z,.02,.02,.5,P.nv,8);box(x+.17,y+1.45,z,.32,.2,.03,P.ye)}
 if(k=='scope'){dome(x,y,z,w*.5,P.bl);const q=new T.CylinderGeometry(.13,.18,1.3,20);q.applyQuaternion(new T.Quaternion().setFromUnitVectors(new T.Vector3(0,1,0),new T.Vector3(-.62,.6,.62).normalize()));put(q,P.ye,x-.3,y+.75,z+.3)}
 if(k=='light'){cyl(x,y,z,.3,.3,.5,P.ye,20);cyl(x,y,z,.52,.52,.08,P.nv,30);cone(x,y+.5,z,.46,.5,P.co)}
 if(k=='wood'){box(x,y,z,w,.12,w,P.gr);for(const[i,m,q]of[[-.3,-.25,.8],[.3,.1,.6],[-.15,.35,.5]]){const b=bin.length;pine(x+i,z+m,q,[P.gr,P.te,P.or][Math.round(q*3)%3]);for(let i=b;i<bin.length;i++)bin[i].translate(0,y+.1,0)}}
 if(k=='clock'){box(x,y,z,w*.8,.95,w*.8,P.cr);for(const r of[0,1]){const q=new T.CylinderGeometry(.33,.33,.04,28);put(q,P.wh,x+(r?w*.4:0),y+.5,z+(r?0:w*.4),r?[0,0,1.57]:[1.57,0,0]);const d=(a,b,l,o)=>box(x+(r?w*.4+.03:a),y+.5+b,z+(r?a:w*.4+.03),r?.02:o,l,r?o:.02,P.nv);d(0,0,.24,.045);d(.08,-.02,.045,.18)}box(x,y+.95,z,w*.92,.08,w*.92,P.ye);cone(x,y+1.03,z,w*.62,.6,P.bl,4)}
 if(k=='crown'){box(x,y,z,w+.1,.14,w+.1,t);for(const i of[-1,0,1])for(const m of[-1,0,1])if(i||m)box(x+i*w*.44,y+.14,z+m*w*.44,.26,.3,.26,a);cyl(x,y+.14,z,.025,.025,.9,P.nv,8);box(x+.2,y+.76,z,.38,.24,.03,P.co)}
 if(k=='mill'){cone(x,y,z,w*.52,.85,P.te,8)}
 if(k=='bell'){for(const i of[-1,1])for(const m of[-1,1])box(x+i*.5,y,z+m*.5,.16,1,.16,P.cr);cone(x,y+1,z,.95,.8,P.ye,4);put(new T.LatheGeometry([[0,0],[.28,0],[.28,.04],[.19,.28],[.12,.48],[0,.5]].map(p=>new T.Vector2(...p)),22),P.or,x,y+.3,z);sph(x,y+.28,z,.06,P.nv)}};
const ROOF=['dome','cone4','scope','light','mill','bell','wood','clock','crown'],TW=['sq','cy','oc'],own=(p,g)=>p.u==null?g:{...g,roof:ROOF[p.u%10],tw:TW[Math.floor(p.u/10)]};
const tile=(p,g)=>{const c=p.c,x=c.x*CELL,z=c.z*CELL,y=c.h*LV,u=p.u,[a,t,e]=g.c;dly=.4;if(u==1)for(let i=0;i<9;i++)i%2||box(x-.6+(i%3)*.6,y,z-.6+Math.floor(i/3)*.6,.56,.02,.56,a);
 if(u==2){box(x,y,z,1.8,.05,1.8,'#7dbb6c');for(let i=0;i<5;i++){const m=hs(c.x+i,c.z)*1.5-.75,o=hs(c.x,c.z+i)*1.5-.75;sph(x+m,y+.09,z+o,.05,[P.wh,P.ye,P.pk][i%3])}}
 if(u==3){cyl(x,y,z,.74,.74,.018,a,36);cyl(x,y,z,.56,.56,.026,t,36);cyl(x,y,z,.3,.3,.034,e,36)}
 if(u==4)for(const q of[-1,1]){box(x+q*.8,y,z,.12,.02,1.72,e);box(x,y,z+q*.8,1.72,.02,.12,e)}};
const rail=(p,g)=>{const c=p.c,x=c.x*CELL,z=c.z*CELL,A=c.a*LV,B=c.b*LV,up=c.b>c.a;for(let i=0;i<8;i++){dly=.2+i*.09;const t=(i+.5)*.25-1,y=Math.min(A,B)+(up?(i+1)/8:1-i/8)*LV;if(p.u==1)for(const e of[-.72,.72])box(x+c.dx*t+(c.dx?0:e),y-.5,z+c.dz*t+(c.dz?0:e),c.dx?.25:.12,.74,c.dz?.25:.12,g.c[0]);else box(x+c.dx*t,y,z+c.dz*t,c.dx?.25:.55,.02,c.dz?.25:.55,g.c[0]==P.co?P.bl:P.co)}};
const span2=(p,g)=>{const c=p.c,x=c.x*CELL,z=c.z*CELL,y=c.h*LV,t=!!c.dz,bx=(a,b,h,w,k,d,q)=>box(x+(t?b:a),y+h,z+(t?a:b),t?d:w,k,t?w:d,q);dly=.15;
 if(p.u==1){for(let i=0;i<8;i++){dly=.1+i*.06;bx(-.875+i*.25,0,-.12-Math.sin((i+.5)/8*3.14)*.14,.21,.09,1.2,i%2?'#c98a52':'#b87642')}for(const e of[-.62,.62]){for(const q of[-.95,0,.95])bx(q,e,-.25,.08,.8,.08,P.wi);bx(0,e,.36,2,.05,.05,P.cr)}}
 else{wall(x,y-1.5,z,2,1.5,1.4,g.c[0],[[0,1.5,1.25]],t);if(p.u==2){bx(0,0,0,2,.03,.9,P.wa);for(const e of[-.6,.6])bx(0,e,0,2,.24,.2,P.wh)}else for(const e of[-.66,.66]){for(let i=0;i<5;i++)bx(-.8+i*.4,e,0,.12,.4,.12,P.wh);bx(0,e,.4,2,.08,.2,g.c[1])}}};
const cropOf=(p,g)=>p.u!=null?CROP[p.u]:g.crop[Math.floor(p.v*g.crop.length)];
const IK={robot:1};for(const k in IT)if(IT[k].s)IK[k]=1;
const cast0=(p,g,n)=>{const c=p.c,x=c.x*CELL,z=c.z*CELL,y=(c.h||0)*LV;switch(p.k){case'floor':slab(c,g,n);return p.u&&tile(p,g);case'stair':flight(c,g);return p.u&&rail(p,g);case'bridge':return p.u?span2(p,g):spanb(c,g);case'tower':return lvl(c,own(p,g),p.j);case'roof':return top_(c,own(p,g),p.j);
 case'arch':dly=.1;wall(x,y,z,2,2.3,.42,g.c[2],[[0,1.15,1.85]],p.v);dly=.4;box(x,y+2.3,z,p.v?.6:2.1,.14,p.v?2.1:.6,g.c[1]);for(const e of[-.8,.8])cone(x+(p.v?0:e),y+2.44,z+(p.v?e:0),.16,.4,P.ye,4);return;
 case'tree':dly=.1;pine(x-.62,z-.62,1,[P.gr,P.te,P.or,P.pk][Math.floor(p.v*4)]);bin.at(-1).translate(0,y,0);bin.at(-2).translate(0,y,0);if(p.v>.4){pine(x-.2,z-.72,.62,P.gr);bin.at(-1).translate(0,y,0);bin.at(-2).translate(0,y,0)}return;
 case'pool':dly=.1;for(const[a,b,w,d]of[[0,-.9,2,.18],[0,.9,2,.18],[-.9,0,.18,2]])box(x+a,y,z+b,w,.22,d,P.wh);box(x+.05,y+.02,z,1.85,.08,1.66,P.wa);for(const[a,b]of[[-.4,-.35],[.2,.4]])cyl(x+a,y+.1,z+b,.16,.16,.03,P.gr,18);sph(x-.4,y+.2,z-.35,.08,P.co);if(p.side){dly=.5;box(x+1.02,y-6,z,.06,6.1,1.5,'#eafffb')}else box(x+.9,y,z,.18,.22,2,P.wh);return}
 off.makeTranslation(x,y,z);if(p.k=='field'){bare=1;IT[cropOf(p,g)].b(0);bare=0}else if(DYN9[p.k])DYN9[p.k].a();else IT[p.k].b(3);off.identity()};
const cast=(p,g,n)=>{
 const {c,k}=p,x=c.x*CELL,z=c.z*CELL,y=(c.h||0)*LV;
 dly=.15;
 if(k==='floor')return craft.deck(x,y,z,hs(c.x+n*7,c.z));
 if(k==='stair')return craft.steps(p);
 if(k==='tower')return craft.lodge(x,y+p.j*1.4,z,1.4,1.4);
 if(k==='roof')return craft.crown(x,y+p.j*1.4,z,.91);
 surfacePalette=true;
 try{cast0(p,{...g,c:[P.cr,P.or,P.co]},n)}finally{surfacePalette=false}
 if(IT[k]||k==='field')craft.detail(p,x,y,z);
 else if(k==='bridge')craft.motif(x+.67,y+.25,z+.67,.14);
};
const spins=(p,g)=>{const c=p.c,x=c.x*CELL,z=c.z*CELL,y=(c.h||0)*LV;if(IK[p.k]&&IT[p.k].s){const d=IT[p.k];return{f:d.s,p:[x+(d.x||0),y+(d.y||0),z+(d.z||0)],ax:d.ax||'y',v:d.v}}if(p.k=='roof'&&own(p,g).roof=='mill')return{f:()=>{for(let i=0;i<4;i++){off.makeRotationZ(i*Math.PI/2);box(0,.1,0,.08,1.15,.05,P.nv);box(.14,.35,0,.28,.85,.03,P.cr)}off.identity();sph(0,0,.05,.11,P.ye)},p:[x,y+p.j*1.4-.15,z+.82],ax:'z',v:.7}};
// thin box or ramp for the line map
const wires=(p,o)=>{const c=p.c,x=c.x*CELL,z=c.z*CELL,b=(y0,y1,w)=>{const a=w/2,v=[[-a,-a],[a,-a],[a,a],[-a,a]];for(let i=0;i<4;i++){const[m,n]=v[i],[q,r]=v[(i+1)%4];o.push(x+m,y0,z+n,x+q,y0,z+r,x+m,y1,z+n,x+q,y1,z+r,x+m,y0,z+n,x+m,y1,z+n)}};
 if(p.k=='stair'){const f=(t,s,y)=>[x+c.dx*t+(c.dx?0:s),y,z+c.dz*t+(c.dz?0:s)],A=c.a*LV,B=c.b*LV;for(const d of[0,-.6]){const k=[f(-1,-.65,A+d),f(1,-.65,B+d),f(1,.65,B+d),f(-1,.65,A+d)];for(let i=0;i<4;i++)o.push(...k[i],...k[(i+1)%4])}for(let i=1;i<8;i++){const t=i/4-1,y=A+(B-A)*i/8;o.push(...f(t,-.65,y),...f(t,.65,y))}return}
 const y=(c.h||0)*LV;if(p.k=='floor')b(y-1.5,y,2);else if(p.k=='bridge')b(y-.4,y,2);else if(p.k=='tower')b(y+p.j*1.4,y+(p.j+1)*1.4,1.5-p.j*.1);else if(p.k=='roof'){const t=y+p.j*1.4,a=.7;for(const[m,n]of[[-a,-a],[a,-a],[a,a],[-a,a]])o.push(x+m,t,z+n,x,t+1.1,z)}else if(p.k=='arch')b(y,y+2.4,1.6);else if(p.k!='tree')b(y,y+(p.k=='field'||p.k=='pool'?.3:1.4),1.4)};
// ---- save. Creatures come from studying outside; hearts are the player's own.
const KEY='space-game-4',NEW=10,fresh=()=>({h:0,b:[1],T:Date.now(),wd:'',hi:0,id:1,log:[],used:{},z:{till:0,in:0,out:0,pot:60,t:Date.now(),it:Date.now(),pr:{},fr:{},stock:{stone:14,soil:12,wood:10,seed:8}},c:FR.map((_,s)=>({s,n:-2,m:{},d:roll()}))});
let S=fresh(),back=0,earned=0,hidden=0;
let saveT=0;let savedAt=0;let watch=0;const save=()=>{hud();if(watch||typeof sim=='undefined'||!sim)return;savedAt=performance.now();try{APP.save(snap())}catch(e){console.error('저장 못 함',e)}};
const HT='<svg width="18" height="18" viewBox="0 0 24 24"><path fill="#ff6f6a" d="M12 21L2.500 10.500 7 4l5 4 5-4 4.500 6.500z"/></svg>',CO='<svg width="13" height="16" viewBox="0 0 20 24"><path fill="#ffd45e" d="M10 1l9 11-9 11-9-11z"/></svg>';
const taxes_=()=>{let t=0;if(typeof sim!='undefined'&&sim)for(let n=1;n<S.b.length;n++)if(!S.off?.[n])t+=Math.floor(sim.banks[n]||0);return t};
const hud=()=>{$('hh').textContent=taxes_();const n=Math.min(cur,S.b.length-1);if(n<0)return;$('cn').textContent=here(n).length;$('bk').textContent=n?vil(n).bank:S.z.till};let cur=-1;
settle();
// ==== 새 돈 규칙을 처음 판의 땅과 마을에 잇는 곳
const SIM=globalThis.makeSim(),KD=k=>k=='plot'?'o_plot':k=='room'?'o_room':k[0]=='o'?(SIM.BY[k].land?'o_':'p_')+k.slice(2):k.slice(2),MS=1000/1.5,WORLD=APP.load();let T0=S.T,quiet=0,JN=1;
const TK={hand:5,dig:0,make:1,food:1,shop:3,util:2,stay:5,wash:5,fun:3,way:4,learn:2,labour:0};
const TRN=['밭일','장사','채집','공사'],good_=c=>S.tr?.[c.s]??-1;
const W0={good:ch=>S.tr?.[ch]??-1,S:()=>S,ck,cellOf,wpos,plan,RN,sight,bare_,wayUp,claim,options,zcell,low_:k=>low_(k),lineTo,kind:KD,cxz:k=>k.split(',').slice(1).map(Number),
 talent:(s,c)=>.8+.05*(CT[CAT[s]][TK[c]??1]-1)+.02,
 add(n,r,J){const P_=plan(n);claim(P_,r);const p=lay(P_,r);S.x[n].push(r);S.b[n]++;if(!quiet){let id=null;if(J&&r[0]==J.mk){id=J.id;const j=S.p[n].find(j=>j.id==id);if(j)j.q=[]}onBuilt(n,p,id)}if(J&&r[0]==J.mk)S.p[n]=S.p[n].filter(j=>j.id!=J.id)},
 show(a,s){const m=s.r[s.main||0]||s.r[0],J={id:JN++,mk:m[0]};S.p[a.n].push({id:J.id,by:a.ch,k:m[0],why:'',r:s.r.filter(r=>['floor','stair','bridge'].includes(r[0])),q:[{k:m[0],r:m,have:{}}]});return J},
 unshow(n,J){if(!J)return;S.p[n]=S.p[n].filter(j=>j.id!=J.id);const l=live.get(n),w=l?.wips?.get(J.id+':1');if(w){wipe(w.m);l.g.remove(w.m);l.wips.delete(J.id+':1')}},
 wire(t,key,up,src){LN(t)[key]={up,src};for(const l of live.values())l.lsig=''},
 crop(f){const q=(S.f[f.n]||={})[f.pi]||=({in:{},out:{},st:0,re:0});if(f.crop){q.st=1;q.t0=T0+f.crop.at*MS;q.re=T0+f.crop.re*MS}else q.st=0},
 raze(n,pi){const P_=plan(n),p=P_.L[pi],r=S.x[n][pi-S.k[n]];if(!p||!r||r[0]!=p.k)throw Error('헐 시설을 못 찾음');p.k=r[0]='floor';delete p.j;r[6]=-1;p.c.tall=0;P_.fn=-1;delete S.f[n]?.[pi];const l=live.get(n);if(l){if(lag)l.old=1;else{drop(n);grow(n);live.get(n).lsig=''}}},
 fx(a,b,x){if(!quiet&&rate<=20)fx(a=='till'?'till':['m',a.n,a.ch],['m',b.n,b.ch],Math.round(x))}};
let rate=10,sim=new SIM.Sim({W:W0,seed:1+Math.floor(Math.random()*900)});
// ---- 저장과 이어 하기. 서로 가리키는 것까지 그대로 적는다. 함수와 다시 계산되는 길 표는 적지 않는다
const DROP=new Set(['W','rnd','tell','say','start','dm','pos','Q','acts','pre','th','pre_','memo','offer']);
const pack=root=>{const ids=new Map(),out=[];const put=o=>{if(o===undefined)return{u:1};if(o===null||typeof o!='object')return typeof o=='number'&&!Number.isFinite(o)?{f:String(o)}:o;if(ids.has(o))return{r:ids.get(o)};const k=out.length;ids.set(o,k);out.push(0);
 if(o instanceof Map)out[k]=['m',...[...o].map(([a,b])=>[put(a),put(b)])];else if(o instanceof Set)out[k]=['s',...[...o].map(put)];else if(Array.isArray(o))out[k]=['a',...o.map(put)];else{const q={};for(const n of Object.keys(o)){if(DROP.has(n)&&(o===root.sim||o.inventory&&o.observerName||n=='W'&&o.seed!=null))continue;if(typeof o[n]=='function')continue;q[n]=put(o[n])}out[k]=['o',q]}return{r:k}};put(root);return out};
const unpack=L=>{const o=L.map(x=>x[0]=='m'?new Map:x[0]=='s'?new Set:x[0]=='a'?[]:{}),get=v=>v&&typeof v=='object'?'r'in v?o[v.r]:'f'in v?Number(v.f):undefined:v;L.forEach((x,i)=>{const t=o[i];if(x[0]=='m')for(const[a,b]of x.slice(1))t.set(get(a),get(b));else if(x[0]=='s')for(const a of x.slice(1))t.add(get(a));else if(x[0]=='a')for(const a of x.slice(1))t.push(get(a));else for(const n in x[1])t[n]=get(x[1][n])});return o[0]};
const WV=1,snap=()=>{const keep=sim.log;sim.log=keep.slice(-300);S.rt=+rate.toFixed(2);try{return JSON.stringify({v:WV,L:pack({S,sim,T0,JN,cur:Math.max(0,cur)})})}finally{sim.log=keep}};
const revive=t=>{const d=JSON.parse(t);if(d.v!=WV)throw Error('다른 판의 저장본');const o=unpack(d.L),q=o.sim;for(const k of Object.keys(q))if(!DROP.has(k)&&k!='o'&&k!='w')sim[k]=q[k];sim.o={...sim.o,...q.o,W:W0};sim.w=q.w;Object.defineProperty(sim.w,'S',{enumerable:false,value:sim,writable:true});for(const a of sim.w.entities){a.pre=null;a.th=null}sim.Q=[];sim.pre_=null;
 S=o.S;T0=o.T0;JN=o.JN;while(S.c.length<FR.length)S.c.push({s:S.c.length,n:-2,m:{},d:[]});plans.length=0;RN.clear();settle();clock=S.T;for(let n=0;n<S.b.length;n++)plan(n);sim.bump();return o.cur};
let start_=1;if(WORLD)try{start_=revive(WORLD)||1}catch(e){console.error('저장본을 읽지 못함',e);APP.lost(String(e?.message||e));S=fresh();plans.length=0;RN.clear();settle();T0=S.T;sim=new SIM.Sim({W:W0,seed:7})}

// ---- meshes
const one={value:1},none={value:0};
const mesh=(fn,pr=one,base=none,gh=none)=>{pal_(base.k||0);bin=[];off.identity();dly=0;fn();const m=new T.Mesh(mergeGeometries(bin),paint(pr,base,gh));bin.forEach(q=>q.dispose());bin=[];m.frustumCulled=false;if(fig_){m.material.uniforms.ur.value.set(...fig_);m.userData.fig=1;fig_=null}return m};
const fold=l=>{const g=mergeGeometries(l.new_.map(m=>m.geometry)),m=new T.Mesh(g,paint(one,l.base,l.gh));m.frustumCulled=false;l.g.add(m);for(const q of l.new_){wipe(q);l.g.remove(q)}l.new_=[]};
const wipe=g=>g.traverse(o=>{if(o.geometry){o.geometry.dispose();o.material.dispose();o.customDepthMaterial?.dispose()}});
const right=new T.Vector3(1,0,-1).normalize(),upv=new T.Vector3(-1,2,-1).normalize(),STEP=LINK*CELL/Math.SQRT2,flat=n=>{const p=spot(n);return(2*p.y-p.x-p.z)/Math.sqrt(6)};
// ---- live regions
const live=new Map();
const addSpin=(l,p)=>{const s=spins(p,l.g_);if(!s)return;const gh={value:l.gh.value},m=mesh(s.f,one,l.base,gh);m.position.set(...s.p);m.userData={...s,gh,by:p.by};m.scale.setScalar(p.fresh?.01:1);l.g.add(m);l.spin.push(m)};
const T6=[[-.42,-.4,1,P.gr],[.35,-.45,.8,P.te],[-.1,.1,.9,P.or],[.45,.3,.6,P.gr],[-.5,.45,.55,P.pk],[.05,-.6,.6,P.te]],B9=[[.6,-.1],[.62,.12],[.2,.62],[0,.6],[-.2,.62],[-.66,0],[-.66,.2],[.62,.6],[.42,.62]],
Q6=[[-.35,-.35,.7,.95,.7,'#cfc3ae'],[.3,-.42,.62,.6,.6,'#e2d8c4'],[-.45,.3,.5,.42,.6,'#e2d8c4'],[.1,.05,.4,.3,.4,'#b8aa92'],[.5,.45,.24,.24,.24,'#efe6d4'],[.1,.55,.24,.2,.24,'#efe6d4']],C6=[[.42,-.42,.34,.5,'#b98058'],[.1,-.55,.22,.28,'#a56e48'],[-.4,-.45,.26,.34,'#b98058'],[.55,.02,.2,.26,'#a56e48'],[-.58,.5,.2,.24,'#b98058'],[.2,.6,.18,.22,'#a56e48']];
const DYN9={grove:{a:()=>{box(0,0,0,1.5,.06,1.5,'#6fb36a');for(const[x,z,q]of T6)cyl(x,.06,z,.05*q,.07*q,.09,P.wi,10)},b:v=>{if(v>=100){const w=Math.floor(v/100)-1,f=v%100;for(const[x,z,q,c]of T6.slice(0,w))pine(x,z,q,c);for(const[x,z]of B9.slice(0,f)){sph(x,.12,z,.1,P.gr);sph(x+.04,.2,z+.05,.04,P.co)}}else for(const[x,z,q,c]of T6)pine(x,z,q*[.3,.45,.6,.75,.88,1][v],c)}},
quarry:{a:()=>box(0,0,0,1.5,.08,1.5,'#b9aa94'),b:v=>{for(const[x,z,w,h,d,c]of Q6.slice(0,v))put(new T.CylinderGeometry(w*.34,w*.62,h,5),c,x,.06+h/2,z,[0,x*3+z,0],[1,1,d/w])}},
pit:{a:()=>{box(0,0,0,1.5,.08,1.5,'#c99268');cyl(-.1,.03,.1,.52,.52,.07,'#8a5638',28);cyl(-.1,.05,.1,.36,.36,.07,'#6b4029',28)},b:v=>{for(const[x,z,r,h,c]of C6.slice(0,v))cone(x,.06,z,r,h,c,18)}}};
const st9=(n,q)=>{const k=q.p.k;if(!n)return k=='grove'?100*(1+Math.ceil(sim.left('wood')/3))+Math.ceil(sim.left('food')/3):Math.ceil(sim.left(k=='quarry'?'stone':'clay')/3);if(!q.f||q.f.pi!=q.i)q.f=sim.fac.find(f=>f.n==n&&f.pi==q.i);const f=q.f,c=f?.crop;if(!f)return-1;if(k=='quarry'||k=='pit')return Math.ceil((f.stock??12)/2);if(!c)return-1;if(k=='grove')return c.fert;return c.fert>=5&&c.re<=sim.w.simTime?3:c.fert<2?0:c.fert<4?1:2};
const lots9=l=>{l.lt||=new Map();for(const x of sim.lots){if(x.n!=l.n)continue;const has=l.lt.get(x.id);if(x.f==null&&!has){const m=mesh(()=>{for(const a of[-.68,.68])for(const b of[-.68,.68])cyl(a,0,b,.035,.045,.42,P.wi,8);for(const a of[-.68,.68]){box(a,.28,0,.03,.03,1.36,P.cr);box(0,.28,a,1.36,.03,.03,P.cr)}},one,l.base,l.gh);m.position.set(x.x*CELL,x.h*LV,x.z*CELL);l.g.add(m);l.lt.set(x.id,m)}else if(x.f!=null&&has){wipe(has);l.g.remove(has);l.lt.delete(x.id)}}};
const addCrop=(l,p,i)=>{if(p.k!='field'&&p.k!='o_plot'&&!DYN9[p.k])return;const c=p.c,q={i,p,id:DYN9[p.k]?p.k:cropOf(p,l.g_),st:-1,g:new T.Group(),pop:0,gh:{value:l.gh.value}};q.g.position.set(c.x*CELL,c.h*LV,c.z*CELL);l.g.add(q.g);l.crop.push(q)};
// ---- small things that can be carried, stacked and seen
const U1={stone:(x,y,z)=>put(new T.IcosahedronGeometry(.1),'#e4dccb',x,y+.08,z,[x*9,z*7,0]),soil:(x,y,z)=>put(new T.SphereGeometry(.1,10,8),'#a0694a',x,y+.06,z,null,[1.1,.75,1.1]),wood:(x,y,z)=>put(new T.CylinderGeometry(.055,.055,.34,10),'#a2664a',x,y+.06,z,[1.57,0,0]),leaf:(x,y,z)=>put(new T.SphereGeometry(.09,10,8),'#5cb27a',x,y+.03,z,null,[1.3,.35,.8]),seed:(x,y,z)=>{put(new T.SphereGeometry(.085,10,8),'#f0dcae',x,y+.08,z,null,[1,1.15,.9])},sand:(x,y,z)=>put(new T.ConeGeometry(.12,.15,12),'#ffe3ad',x,y+.075,z),ore:(x,y,z)=>put(new T.IcosahedronGeometry(.1),'#8c5f74',x,y+.08,z,[z*9,x*7,0]),fert:(x,y,z)=>{put(new T.CylinderGeometry(.085,.1,.16,10),'#7c9a5a',x,y+.08,z);sph(x,y+.18,z,.04,'#e9d9a0')},crop:(x,y,z)=>{sph(x,y+.09,z,.09,'#f0604d');sph(x,y+.18,z,.035,'#3f9d6a')},brick:(x,y,z)=>box(x,y,z,.2,.11,.13,'#d8664a'),plank:(x,y,z)=>box(x,y,z,.13,.05,.44,'#e3b070'),step:(x,y,z)=>{for(let i=0;i<3;i++)box(x,y,z-.07+i*.07,.2,.06+i*.05,.07,'#ffe9c4')},iron:(x,y,z)=>box(x,y,z,.1,.08,.3,'#aebccd'),glass:(x,y,z)=>box(x,y,z,.03,.22,.2,'#a9efe6'),part:(x,y,z)=>{put(new T.CylinderGeometry(.09,.09,.05,8),'#f7c83c',x,y+.09,z,[1.57,0,0]);put(new T.CylinderGeometry(.035,.035,.06,8),P.nv,x,y+.09,z,[1.57,0,0])},bread:(x,y,z)=>sph(x,y+.07,z,.09,'#d98b45',[1.4,.75,.8]),snack:(x,y,z)=>sph(x,y+.08,z,.075,'#f39ab0')};
for(const[k,q]of[['clay','soil'],['grain','crop'],['silica','sand'],['compost','fert'],['food','crop'],['meal','bread'],['meat','bread'],['steel','iron'],['copper_wire','iron'],['copper','ore'],['beans','seed'],['silicon','glass']])U1[k]=U1[q];{const C=['#c98a52','#8fb6c9','#e0a868','#b98ac0','#7cc48a','#f39ab0'];Object.keys(LEDGER.I).forEach((g,i)=>U1[g]||=(x,y,z)=>i%2?box(x,y,z,.17,.15,.17,C[i%6]):cyl(x,y,z,.09,.09,.16,C[i%6],12))}
const heap=(o,x,y,z,w=.23)=>{let i=0;for(const g in o)for(let k=0;k<Math.min(8,o[g]);k++,i++){if(i>17)return;U1[g]?.(x+(i%3-1)*w,y+Math.floor(i/6)*.16,z+(Math.floor(i/3)%2-.5)*w)}};
const TOOL_={pick:()=>{cyl(0,-.16,0,.018,.02,.62,'#6b3f36',8);put(new T.TorusGeometry(.2,.024,6,16,1.7),'#d5dde2',0,.3,0,[0,1.57,.72])},shovel:()=>{cyl(0,-.16,0,.016,.016,.6,'#6b3f36',8);box(0,.4,0,.13,.17,.025,'#d5dde2')},axe:()=>{cyl(0,-.16,0,.017,.019,.56,'#6b3f36',8);box(0,.28,.07,.03,.14,.14,'#d5dde2')},hammer:()=>{cyl(0,-.12,0,.017,.019,.44,'#6b3f36',8);box(0,.28,0,.1,.1,.2,'#8c93ad')},stick:()=>{cyl(0,-.2,0,.016,.016,.76,'#c98a52',8)},saw:()=>{box(0,-.02,.12,.02,.12,.5,'#d5dde2');box(0,-.02,-.14,.05,.14,.08,'#6b3f36')},sack:()=>{sph(0,.02,.06,.11,'#f0dcae',[1,1.2,1]);cyl(0,.12,.06,.05,.03,.06,'#c9a468',10)}};
const ANI={pick:['pick',5,1,'#e9e0cf',1],shovel:['shovel',3.6,.7,'#a0694a',1],dig:['shovel',3.6,.7,'#c9b79a',1],chop:['axe',5,1,'#e0a868',1],saw:['saw',7,.18,'#ffe3b0'],hammer:['hammer',6.4,.9,'#ffe08a',1],lay:['hammer',5,.7,'#e9e0cf',1],post:['hammer',4.5,.8,'#ffe9c4',1],hang:['stick',2.4,.25],mix:['stick',3.4,.35,'#8fae6a'],fire:['stick',2.4,.25,'#ffa24a'],sow:['sack',3,.5,'#f0dcae'],sprinkle:['sack',4,.6,'#7c9a5a'],reap:['axe',4.6,.7,'#7cc46a',1]};
const bits=[];const puff=(p,c,k=3)=>{if(bits.length>70||calm.matches)return;for(let i=0;i<k;i++){const m=new T.Mesh(puffG,new T.MeshBasicMaterial({color:c}));m.position.set(...p);m.scale.setScalar(.6+Math.random()*.7);m.userData={v:[(Math.random()-.5)*1.4,1.1+Math.random()*1.2,(Math.random()-.5)*1.4],t:0};sc.add(m);bits.push(m)}},puffG=new T.BoxGeometry(.07,.07,.07);
// ---- people in the world
const AC=new Map(),actor=c=>{let a=AC.get(c.s);if(!a){const gh={value:0},base={value:0,k:spot(cellOf(c.at)?.n||0).k};a={ch:c,s:c.s,gh,base,fl:c.s%2,m:mesh(FR[c.s][3],one,base,gh),g:new T.Group(),r:.78,ox:((c.s*7)%5-2)*.13,ld:'',tool:'',hit:0,joy:0};a.g.add(a.m);sc.add(a.g);AC.set(c.s,a)}return a},gone_=a=>{wipe(a.g);sc.remove(a.g);AC.delete(a.s)};
const yOf=(a,b,t)=>{const A=wpos(a)[1],B=b?wpos(b)[1]:A;if(!b)return A;if(b.t=='s')return t<.5?A:A+(B-A)*(t-.5)*2;if(a.t=='s')return t>.5?B:A+(B-A)*t*2;return A+(B-A)*t};
const people=(s,dt)=>{const now=S.T;for(const a of[...AC.values()])if(a.ch.n<0||a.s!=a.ch.s)gone_(a);
 for(const c of S.c){if(c.n<0)continue;const st=c.st,at=cellOf(c.at);if(!at)continue;let A=at,B=null,f=0,go_=0;if(st?.o=='go'&&st.p?.length>1){const L=st.p,W_=st.w,e=Math.max(0,Math.min(1,(now-st.t0)/(c.te-st.t0)))*W_.at(-1);let i=0;while(i<L.length-2&&W_[i+1]<=e)i++;A=cellOf(L[i]);B=cellOf(L[i+1]);f=Math.max(0,Math.min(1,(e-W_[i])/((W_[i+1]-W_[i])||1)));go_=st.rl[i]?2:1;if(!A||!B)continue}
  const near=live.has(A.n);if(!near){if(AC.has(c.s))gone_(AC.get(c.s));continue}const a=actor(c),l=live.get(A.n),pa=wpos(A),pb=B?wpos(B):pa,lane=A.t!='f'||B&&B.t!='f'?.3:1;let x=pa[0]+(pb[0]-pa[0])*f,z=pa[2]+(pb[2]-pa[2])*f,y=yOf(A,B,f),to=.78,rx=0,rz=0,sy=1,dy=0;const k=st?.k,an=ANI[k],F_=st?.f&&cellOf(st.f),ph=c.s*1.7;a.go=go_;
  if(go_){to=Math.atan2(pb[0]-pa[0],pb[2]-pa[2]);dy=Math.abs(Math.sin(s*7+ph))*.12;rz=Math.sin(s*7+ph)*.07;if(sum(c.ld)>2)rx=.1;const L_=go_==2?0:a.ox*lane;x+=Math.cos(to)*L_;z-=Math.sin(to)*L_;if(go_==2){dy=.22+Math.abs(Math.sin(s*13+ph))*.018;rz=0;rx=0}}
  else{if(F_&&F_!=A){const q=wpos(F_),e=Math.hypot(q[0]-x,q[2]-z)||1;to=Math.atan2(q[0]-x,q[2]-z);const m=.42;x+=(q[0]-x)/e*m+Math.cos(to)*a.ox;z+=(q[2]-z)/e*m-Math.sin(to)*a.ox}else{x+=a.ox*1.6;z+=((c.s*3)%5-2)*.14}
   if(an){const w=Math.sin(s*an[1]+ph);rx=.1+.13*Math.max(0,w)*(an[2]>.5?1:.4)}else if(k=='sleep'){sy=.94+Math.sin(s*1.5+ph)*.01;rx=.2}else if(k=='gather'||k=='leaf'||k=='stack'||k=='unload'){rx=.22+.2*Math.sin(s*3+ph)}else if(k=='pay'){rx=.14*Math.abs(Math.sin(s*3))}else if(k=='ask'){to=.78;dy=Math.abs(Math.sin(s*4.4))*.09;rz=Math.sin(s*4.4)*.09}else if(k=='look'||k=='think'){to=.78+Math.sin(s*.9+ph)*1.1}else if(k=='queue'){rz=Math.sin(s*2+ph)*.03}}
  if(!go_){
   const mates=S.c.filter(o=>o.n>=0&&o.at===c.at&&o.st?.o!=='go');
   if(mates.length>1){const d=(mates.indexOf(c)-(mates.length-1)/2)*Math.min(1.11,2.3/(mates.length-1));x=pa[0]+d;z=pa[2]-d}
  }
  if(c.joy){a.joy=s+1.4;c.joy=0}if(a.joy>s)dy+=Math.abs(Math.sin(s*6))*.13;if(calm.matches){dy=rz=0}turn(a,to,dt*8);a.p=[x,y,z];a.g.visible=!a.held&&!lag;a.g.position.set(x,y+dy,z);a.g.rotation.order='YXZ';a.g.rotation.set(rx,a.r,rz);a.g.scale.set(.98,.98*sy,.98);a.m.material.uniforms.pose.value=calm.matches?0:go_||a.joy>s?(Math.sin(s*7+ph)>0?1:0):an?(Math.sin(s*an[1]+ph)>.05?2:0):['sleep','gather','unload','stack','leaf'].includes(k)?2:0;
 if(a.m.userData.fig)puppet(a.m,a.g,a.r,rz-rx*.55*(a.fl?-1:1),a);{const k=spot(A.n).k;if(k!=a.base.k){a.base.k=k;a.g.traverse(o=>{if(o.material?.uniforms?.region)o.material.uniforms.region.value=k})}}a.base.value+=(spot(A.n).y-a.base.value)*Math.min(1,a.seen?dt*2:1);a.seen=1;a.gh.value=!sel||wire?l.gh.value:c==sel?0:l.gh.value;
  const cart=go_==2?2:go_&&(st.cart||sum(c.ld)>6)||sum(c.ld)>6?1:0,sig=JSON.stringify(c.ld)+cart;if(sig!=a.ld){a.ld=sig;if(a.lm){wipe(a.lm);a.g.remove(a.lm);a.lm=null}if(cart){a.lm=mesh(()=>{const z=cart==2?0:.62,y=cart==2?-.2:.02;box(0,y+.14,z,.5,.05,.72,'#7a4a3a');for(const e of[-1,1]){box(e*.25,y+.17,z,.04,.2,.76,P.co);box(0,y+.17,z+e*.37,.5,.2,.04,P.co);for(const w of[-.22,.22])put(new T.CylinderGeometry(.1,.1,.05,14),P.nv,e*.27,y+.1,z+w,[0,0,1.57])}if(cart==1)for(const e of[-1,1])bar([e*.2,y+.32,z-.38],[e*.13,.62,.16],.03,.03,'#6b3f36');let i=0;for(const g in c.ld)for(let q=0;q<c.ld[g];q++,i++){if(cart==2&&i>7)break;U1[g]?.((i%3-1)*.15,y+.2+Math.floor(i/6)*.15,z+(cart==2?.24-(Math.floor(i/3)%2)*.5:(Math.floor(i/3)%2-.5)*.3))}},one,a.base,a.gh);a.g.add(a.lm)}else if(sum(c.ld)){a.lm=mesh(()=>{box(0,.44,-.2,.34,.03,.24,'#6b3f36');for(const e of[-1,1])cyl(e*.15,.44,-.1,.012,.012,.42,'#6b3f36',6);let i=0;for(const g in c.ld)for(let q=0;q<c.ld[g];q++,i++)U1[g]?.((i%2-.5)*.17,.47+Math.floor(i/2)*.15,-.21)},one,a.base,a.gh);a.g.add(a.lm)}}
  const tn=an&&!go_?an[0]:'';if(tn!=a.tool){a.tool=tn;if(a.tm){wipe(a.tm);a.g.remove(a.tm);a.tm=null}if(tn){a.tm=mesh(TOOL_[tn],one,a.base,a.gh);a.tm.position.set(.2,.62,.13);a.g.add(a.tm)}}
  if(a.tm){const w=Math.sin(s*an[1]+ph);a.tm.rotation.x=tn=='saw'?0:tn=='sack'?.5+w*an[2]:-.35+an[2]*(w+.6);if(tn=='saw')a.tm.position.z=.13+w*.12;const h=w>.9;if(h&&!a.hit&&an[3]&&!lag&&a.g.visible)puff([x+Math.sin(a.r)*.5,y+(k=='fire'?.5:.12),z+Math.cos(a.r)*.5],an[3],an[4]?3:2);a.hit=h}
  if(st?.o=='build'&&!lag){const J=S.p[c.n].find(j=>j.id==st.j),q=J?.q[0],L=live.get(c.n);if(q&&L){const id=J.id+':'+J.q.length;L.wips||=new Map();if(!L.wips.has(id)){const pr={value:0};let m;if(q.r){const p=piece(plan(c.n),q.r);p.c={...p.c};m=mesh(()=>cast(p,L.g_,c.n),pr,L.base,L.gh)}else m=mesh(()=>strand(L.n,LK[q.k],q.key,{up:q.up}),pr,L.base,L.gh);L.g.add(m);L.wips.set(id,{m,pr,q})}L.wips.get(id).pr.value=Math.min(1,(now-st.t0)/(c.te-st.t0))}}}
 for(let i=bits.length;i--;){const m=bits[i],u=m.userData;u.t+=dt;u.v[1]-=dt*5;m.position.x+=u.v[0]*dt;m.position.y+=u.v[1]*dt;m.position.z+=u.v[2]*dt;if(u.t>.7){sc.remove(m);m.material.dispose();bits.splice(i,1)}}
 if(s>pileT){pileT=s+.4;for(const l of live.values())piles(l)}};let pileT=0,lag=0;
onBuilt=(n,p,id)=>{const l=live.get(n);if(!l)return;if(lag){l.old=1;return}const J=S.p[n].find(j=>j.id==id),key=id+':'+((J?.q.length||0)+1),w=l.wips?.get(key);if(w){l.wips.delete(key);w.pr.value=1}if(p){const m=w?.m||mesh(()=>cast(p,l.g_,n),one,l.base,l.gh);if(!w)l.g.add(m);p.fresh=1;addSpin(l,p);addCrop(l,p,plan(n).L.length-1);l.new_.push(m);if(l.new_.length>11)fold(l)}else if(w){wipe(w.m);l.g.remove(w.m)}l.lsig=''};
// water runs in a stone channel, wires run from pole to pole
const bar=(a,b,w,h,c)=>{const A=new T.Vector3(...a),B=new T.Vector3(...b),d=B.clone().sub(A),L=d.length();if(L<.01)return;const g=new T.BoxGeometry(w,h,L);d.normalize();const Z=new T.Vector3(0,0,1);if(d.z<-.999)d.set(0,0,1);g.applyQuaternion(new T.Quaternion().setFromUnitVectors(Z,d));put(g,c,(A.x+B.x)/2,(A.y+B.y)/2+h/2,(A.z+B.z)/2)};
const strand=(n,t,key,e)=>{const o=spot(n),W=c=>{const p=wpos(c);return[p[0]-o.x,p[1]-o.y,p[2]-o.z]},c=cellOf(key),u=e.up&&cellOf(e.up);if(!c)return;const a=W(c);if(t=='water'){if(!u)return;const b=W(u),fy=c.t=='s'?b[1]:u.t=='s'?a[1]:a[1],m=[(a[0]+b[0])/2,fy,(a[2]+b[2])/2];for(const[p0,q0]of[[a,m],[m,b]]){const h=Math.abs(p0[1]-q0[1])>.01?.15:0,p=[p0[0],p0[1]+h,p0[2]],q=[q0[0],q0[1]+h,q0[2]];bar(p,q,.36,.07,'#fff3df');bar(p,q,.2,.085,'#5fd3d8')}box(a[0],a[1],a[2],.36,.07,.36,'#fff3df');box(a[0],a[1],a[2],.2,.086,.2,'#5fd3d8')}
 else if(t=='rail'){if(!u)return;const b=W(u),m=[(a[0]+b[0])/2,c.t=='s'?b[1]:a[1],(a[2]+b[2])/2],sx=Math.abs(a[2]-b[2])>.1;for(const[p0,q0]of[[a,m],[m,b]]){const h=Math.abs(p0[1]-q0[1])>.01?.17:0,p=[p0[0],p0[1]+h,p0[2]],q=[q0[0],q0[1]+h,q0[2]];for(const e of[-.17,.17])bar([p[0]+(sx?e:0),p[1]+.05,p[2]+(sx?0:e)],[q[0]+(sx?e:0),q[1]+.05,q[2]+(sx?0:e)],.045,.05,'#5a607e');for(const k of[.2,.7]){const x=p[0]+(q[0]-p[0])*k,y=p[1]+(q[1]-p[1])*k,z=p[2]+(q[2]-p[2])*k;box(x,y+.01,z,sx?.56:.13,.045,sx?.13:.56,'#a9714e')}}}
 else{const T1=(c,p)=>c.t=='x'?[p[0],p[1]+1.05,p[2]]:[p[0]-.8,p[1]+1.5,p[2]-.8];if(c.t!='x'){cyl(a[0]-.8,a[1]-.02,a[2]-.8,.03,.045,1.56,'#5a3a4a',8);box(a[0]-.8,a[1]+1.4,a[2]-.8,.36,.045,.045,'#5a3a4a');box(a[0]-.8,a[1]+1.4,a[2]-.8,.045,.045,.36,'#5a3a4a');sph(a[0]-.8,a[1]+1.58,a[2]-.8,.075,'#ffe9a0')}if(u){const p=T1(c,a),q=T1(u,W(u)),m=[(p[0]+q[0])/2,(p[1]+q[1])/2-.16,(p[2]+q[2])/2];bar(p,m,.022,.022,'#2b2350');bar(m,q,.022,.022,'#2b2350')}}};
const piles=l=>{const n=l.n,P_=plan(n);let k=n+'|',Ls=[];for(const t of['water','wire','rail'])for(const key in LN(t))if(+key.split(',')[0]==n){Ls.push([t,key]);k+=key}if(l.lsig!=k){l.lsig=k;if(l.lm){wipe(l.lm);l.g.remove(l.lm);l.lm=null}if(Ls.length){lamps(l,Ls.filter(q=>q[0]=='wire').map(q=>q[1]));l.lm=mesh(()=>Ls.forEach(([t,key])=>strand(n,t,key,LN(t)[key])),one,l.base,l.gh);l.g.add(l.lm)}}
 const D_=[],F=n?facs(n):[];for(const f of F){const q=fs(f),a=f.p.from,b=f.p.c,dx=b.x-a.x,dz=b.z-a.z,X=a.x*CELL,Z=a.z*CELL,Y=a.h*LV;if(sum(q.out))D_.push([q.out,X+dx*.66+dz*.6,Y,Z+dz*.66+dx*.6]);if(sum(q.in))D_.push([q.in,X+dx*.66-dz*.6,Y,Z+dz*.66-dx*.6])}
 if(n)for(const s in vil(n).a){const g=vil(n).a[s].g;if(sum(g)){const c=yard(n,+s);D_.push([g,c.x*CELL-.55,c.h*LV,c.z*CELL+.6])}}else{for(const[k_,L]of[['shop',SHOP],['market',Object.keys(S.z.stock).filter(g=>!SHOP.includes(g))]]){const p=zp(k_),o={};for(const g of L)if(S.z.stock[g]>=1)o[g]=Math.min(L.length>3?4:6,Math.ceil(S.z.stock[g]/(k_=='shop'?5:2)));if(sum(o))D_.push([o,p.from.x*CELL+.62,0,p.from.z*CELL-.62])}}
 const M=[];for(const J of S.p[n]){for(const q of J.q){if(sum(q.have)){const c=siteOf(n,q);if(c)D_.push([q.have,c.x*CELL+.55,hy(c)*LV,c.z*CELL-.5])}}for(const r of J.r)if(r[0]=='floor'||r[0]=='stair'||r[0]=='bridge')M.push([r[1],r[2],r[3]])}
 const sg=JSON.stringify([D_,M]);if(l.psig==sg)return;l.psig=sg;if(l.pm){wipe(l.pm);l.g.remove(l.pm);l.pm=null}if(!D_.length&&!M.length)return;l.pm=mesh(()=>{for(const d of D_)heap(...d);for(const[x,z,h]of M)for(const e of[-1,1]){box(x*CELL+e*.92,h*LV-.03,z*CELL,.035,.02,1.86,'#fffaf0');box(x*CELL,h*LV-.03,z*CELL+e*.92,1.86,.02,.035,'#fffaf0')}},one,l.base,l.gh);l.g.add(l.pm)};
const farmTick=(s,dt)=>{for(const l of live.values()){if(l.n)lots9(l);for(const q of l.crop){const st=st9(l.n,q);if(st!=q.st){if(q.m){wipe(q.m);q.g.remove(q.m);q.m=null}if(st>=0){if(!(DYN9[q.id]&&!st&&l.n==0)){above=1;q.m=mesh(()=>{(DYN9[q.id]||IT[q.id]).b(st);if(!bin.length)box(0,.02,0,.02,.02,.02,P.cr)},one,l.base,q.gh);above=0;q.g.add(q.m)}q.pop=0}q.st=st}if(q.pop<1){q.pop=Math.min(1,q.pop+dt*2.5);q.g.scale.set(1,calm.matches?1:1+Math.sin(q.pop*3.14)*.22,1)}}}};

// where the wire reaches, lights come on when it gets dark
const glowT=(()=>{const c=document.createElement('canvas');c.width=c.height=64;const x=c.getContext('2d'),g=x.createRadialGradient(32,32,1,32,32,32);g.addColorStop(0,'rgba(255,246,214,1)');g.addColorStop(.16,'rgba(255,226,150,.85)');g.addColorStop(.45,'rgba(255,196,110,.25)');g.addColorStop(1,'rgba(255,190,100,0)');x.fillStyle=g;x.fillRect(0,0,64,64);return new T.CanvasTexture(c)})(),glowM=new T.SpriteMaterial({map:glowT,transparent:true,depthWrite:false,blending:T.AdditiveBlending,opacity:0});
const lamps=(l,keys)=>{if(l.lg)l.g.remove(l.lg);l.lg=new T.Group();const o=spot(l.n);for(const k of keys){const c=cellOf(k);if(!c)continue;const p=wpos(c),q=new T.Sprite(glowM);if(c.t=='x'){q.position.set(p[0]-o.x+.55,p[1]-o.y+.75,p[2]-o.z+.55);q.scale.setScalar(2.6)}else{q.position.set(p[0]-o.x-.8,p[1]-o.y+1.6,p[2]-o.z-.8);q.scale.setScalar(1.15)}l.lg.add(q)}l.g.add(l.lg)};
const grow=(n,anim)=>{const P_=plan(n),p=spot(n),l={n,g:new T.Group(),g_:P_.g,base:{value:p.y,k:p.k},gh:{value:sel||look?.5:0},spin:[],rise:[],new_:[],crop:[],good:[]};l.g.position.set(p.x,p.y,p.z);sc.add(l.g);live.set(n,l);
 const L=P_.L.slice(0,S.b[n]);l.g.add(mesh(()=>L.forEach(q=>cast(q,P_.g,n)),one,l.base,l.gh));L.forEach((q,i)=>{addSpin(l,q);addCrop(l,q,i)});
 if(n){const q=spot(n-1),h=new T.Group();h.position.set(q.x-p.x,q.y-p.y,q.z-p.z);l.g.add(h);P_.road.forEach((e,i)=>{if(anim){const pr={value:0};h.add(mesh(()=>cast(e,P_.g,n),pr,l.base,l.gh));l.rise.push({pr,w:i*.28})}});if(!anim)h.add(mesh(()=>P_.road.forEach(e=>cast(e,P_.g,n)),one,l.base,l.gh))}};
const drop=n=>{const l=live.get(n);wipe(l.g);sc.remove(l.g);live.delete(n)};
// ---- walking on the monument
const reach=n=>{const q=plan(n);if(q.rn!=q.L.length){q.rn=q.L.length;q.rs=new Set(q.L.map(p=>p.c).filter(c=>c.t!='x'));if(q.gate)q.rs.add(q.gate)}return q.rs};
const turn=(a,to,k)=>{let q=to-a.r;q=Math.atan2(Math.sin(q),Math.cos(q));a.r+=q*Math.min(1,k)};
const onView=v=>v[0]>10&&v[0]<W-10&&v[1]>60&&v[1]<H-60?v:null;
// ---- coins that change hands are seen: they fly from the one who pays to the one who is paid
const scr=(x,y,z)=>onView(pj(new T.Vector3(x,y,z))),spotOf=p=>{if(p=='till'||p=='out'){const c=zp(p=='till'?'shop':'market').c;if(!live.has(0))return null;const q=wpos(c);return scr(q[0],q[1]+1,q[2])}if(p[0]=='b')return cur==p[1]?purse():null;const a=AC.get(p[2]);return a?.p&&a.g.visible?scr(a.p[0],a.p[1]+1.4,a.p[2]):null},purse=()=>{const r=$('bk').getBoundingClientRect();return[r.x+6,r.y+12]};
const heart=(a,b,ms,end,delay=0,H_=HT)=>{const d=document.createElement('div');d.className='fly';d.innerHTML=H_;d.style.opacity=0;document.body.append(d);const t=(p,k)=>`translate(${p[0]-8}px,${p[1]-8}px) scale(${k})`,m=[(a[0]+b[0])/2,Math.min(a[1],b[1])-34];d.animate([{transform:t(a,.6),opacity:1},{transform:t(m,1.2),opacity:1,offset:.45},{transform:t(b,.8),opacity:1}],{duration:ms,delay,easing:'ease-in-out'}).onfinish=()=>{d.remove();end&&end()}};
const tag=(x,p)=>{if(calm.matches||!p)return;const d=document.createElement('div');d.className='fly tag';d.innerHTML=CO+x;document.body.append(d);d.animate([{transform:`translate(${p[0]-18}px,${p[1]-20}px)`,opacity:1},{transform:`translate(${p[0]-18}px,${p[1]-56}px)`,opacity:0}],{duration:1400,easing:'ease-out'}).onfinish=()=>d.remove()};
let flying=0;fx=(a,b,x)=>{if(lag||calm.matches||wire||document.hidden||flying>5||wf>.1||cur<0)return;const p=spotOf(a),q=spotOf(b);if(p&&q&&x>1){flying++;heart(p,q,700,()=>{flying--;if(b[0]=='m')tag('+'+x,spotOf(b))},0,CO)}else if(q&&x>1&&b[0]=='m')tag('+'+x,q)};
// ---- line map laid over the world itself
let wire=0,wf=0,hov=-1;const wl=new Map(),W_=()=>new T.LineBasicMaterial({color:'#22284e',transparent:true,opacity:0,depthTest:false});
const lineUp=()=>{for(const m of wl.values()){m.geometry.dispose();m.material.dispose();sc.remove(m)}wl.clear();for(let n=0;n<=S.b.length;n++){if(away(n))continue;const o=[],p=spot(n);if(n<S.b.length){if(n){const P_=plan(n);seed(n).L.slice(1).filter(q=>!P_.occ.has(ky(q.c.x,q.c.z))).slice(0,36).forEach(q=>wires(q,o))}}else{const v=(w,a,b,x=0,z=0)=>{const e=new T.EdgesGeometry(new T.BoxGeometry(w,b-a,w)).attributes.position.array;for(let i=0;i<e.length;i+=3)o.push(e[i]+x,e[i+1]+(a+b)/2,e[i+2]+z)};v(8,-1.6,0);v(3,0,4,-2,-2)}
 const r=[];if(0){plan(n).road.forEach(q=>wires(q,r));const q=spot(n-1);for(let i=0;i<r.length;i+=3)o.push(r[i]+q.x-p.x,r[i+1]+q.y-p.y,r[i+2]+q.z-p.z)}
 const g=new T.BufferGeometry();g.setAttribute('position',new T.Float32BufferAttribute(o,3));const m=new T.LineSegments(g,W_());m.position.set(p.x,p.y,p.z);m.renderOrder=9;m.frustumCulled=false;sc.add(m);wl.set(n,m)}};
// ---- time of day. A day lasts sixteen minutes.
const NIGHT=[{a:'#23b096',b:'#12777f',c:'#0c3d58',s:'#14285a'},{a:'#6f74d2',b:'#3a3f9c',c:'#1f1f5e',s:'#1c1650'},{a:'#c2688f',b:'#6b3b86',c:'#2b2160',s:'#231a55'}];
const nightOf=t=>{const p=forceT??(t%DAYL)/DAYL,k=T.MathUtils.smoothstep;return p<.9?k(p,.52,.64):1-k(p,.92,1)},duskOf=t=>{const p=forceT??(t%DAYL)/DAYL;return Math.max(0,1-Math.abs(p-.57)/.07)+Math.max(0,1-Math.abs(p-.96)/.04)};
let inkT=0;const lum=c=>.3*c.r+.59*c.g+.11*c.b,hex=c=>'#'+c.getHexString();
const sky_=(n,dt,s)=>{const N=nightOf(0),D=duskOf(0),q=NIGHT[n%3];
 for(const[u,m,du]of[['sa','a','#ffd3a8'],['sb','b','#f0836a'],['sc','c','#8a4a84'],['sh','s','#4a2f70']]){const c=U[u].value;c.lerp(K.set(du),Math.min(1,D)*.55);c.lerp(K.set(q[m]),N*.92)}
 U.nt.value=N;U.ti.value=s%600;U.tt.value.setRGB(1,1,1).lerp(K.set('#f0b8a0'),Math.min(1,D)*.6).lerp(K.set('#4a5290'),N*.85);
 if(s>inkT){inkT=s+.25;const st=document.documentElement.style,dark='#ffffff',lite='#ffffff';st.setProperty('--sa',hex(U.sa.value));st.setProperty('--sc',hex(U.sc.value));st.setProperty('--ink',lum(U.sa.value)>.6?dark:lite);st.setProperty('--ink2',lum(U.sc.value)>.56?dark:lite);inkC=lum(U.sb.value)>.58?dark:lite;st.setProperty('--inkm',inkC)}};let inkC='#ffffff';

// three thin squares on the ground mark whoever you are looking at
const rings=new T.Group();for(const[r,o]of[[.62,.95],[.98,.6],[1.36,.3]]){const g=new T.BufferGeometry();g.setAttribute('position',new T.Float32BufferAttribute([-r,0,-r,r,0,-r,r,0,r,-r,0,r],3));const m=new T.LineLoop(g,new T.LineBasicMaterial({color:'#fffaf0',transparent:true,opacity:o,depthTest:false}));m.renderOrder=8;m.userData.r=o;rings.add(m)}rings.visible=false;sc.add(rings);
const ringAt=s=>{const a=sel&&!wire&&AC.get(sel.s);rings.visible=!!(a&&a.p&&a.g.visible);if(!rings.visible)return;rings.position.set(a.p[0],a.p[1]+.05,a.p[2]);rings.children.forEach((m,i)=>m.scale.setScalar(calm.matches?1:1+Math.sin(s*1.6-i*.7)*.04))};
// ---- view
let X=0,V=0,Y=0,VY=0,hand=-9,goal=null,W=1,H=1,zoom=1,lastT=0,mk=[];
const PX=()=>W>H?27:28,WPX=()=>{const c=Math.min(S.b.length+1,W>H?6:3.5);return Math.max(PX()*1.25,(c*STEP+7)*H/W,top_y*1.12+36)},size=()=>{W=innerWidth;H=innerHeight;rn.setPixelRatio(Math.min(devicePixelRatio,2)*pr_);rn.setSize(W,H,false);rn.getDrawingBufferSize(U.res.value)};
const up_=c=>((c.h||0)*LV*2-(c.x+c.z)*CELL)/Math.sqrt(6),peak=n=>{if(n<0||n>=S.b.length)return 0;let m=0;const L=plan(n).L;for(let i=0;i<S.b[n];i++)m=Math.max(m,up_(L[i].c)+(L[i].k=='roof'?L[i].j+1:0));return m};
// 다른 세계로 옮긴 마을은 자리만 남기고 보이지 않게 한다
const away=n=>!!S.off?.[n],near_=(n,d=1)=>{for(let k=0;k<=last();k++)for(const m of[n+k*d,n-k*d])if(m>=0&&m<=last()&&!away(m))return m;return 0};
const last=()=>S.b.length-1,mixSky=x=>{const n=Math.max(0,Math.floor(x)),f=T.MathUtils.smoothstep(x-n,.15,.85),a=SKY[spot(n).k],b=SKY[spot(n+1).k];for(const[u,k]of[['sa','a'],['sb','b'],['sc','c'],['sh','s']])U[u].value.set(a[k]).lerp(K.set(b[k]),f);return'#fff'};
// Far, middle and near scenery have separate depth and parallax. All silhouettes
// write the same depth attachment as the playable board.
const vistas=new Map()
function landscape(k,layer){
 const {cr:a,co:b,te:c,gr:d,or:e,ye:f,nv:g,wh:h}=P
 const {trim,bead,cog,beam,crown,lodge}=craft
 const color=[a,b,c,d,e,f,g,h]
 for(let i=-5;i<=5;i++){
  const rnd=t=>hs(i+63*k+11*layer,t+31)
  const x0=4*i+(rnd(0)-.5)*2+(layer===1?1.9:0)
  const y0=[-8,.4,6.6][layer]+(rnd(1)-.5)*8.7
  const r=(.72+rnd(3)*.54)*[1.14,.9,.81][layer],t=color[Math.floor(rnd(4)*6)]
  const v=right.clone().multiplyScalar(x0).addScaledVector(upv,y0).addScaledVector(DV,-rnd(9)*6)
  const {x,y,z}=v
  if(k===0){
   // Layered paper ridges, roofs, pennants and windmills.
   put(new T.OctahedronGeometry(3*r),[c,d,e][layer],x,y-4,z,null,[1.15,2.12,.98])
   box(x,y-.45,z,2*r,.43,2*r,a)
   lodge(x,y,z,1.4*r,1.48*r);crown(x,y+1.48*r,z,1.24*r)
   if(i%2){
    const yy=y+1.39*r
    for(let j=0;j<4;j++){const q=1.571*j+.38
     put(new T.BoxGeometry(.49*r,1.31*r,.088),j%2?b:h,x+Math.sin(q)*.78*r,yy+Math.cos(q)*.78*r,z+r,[0,0,-q])
    }
    bead(x,yy,z+r,.21*r,f)
   }else{cyl(x,y+1.9*r,z,.033,.044,1.46,g,5);box(x+.36,y+1.9*r+.99,z,.73,.46,.05,b)}
  }else if(k===1){
   // Knitting needles, yarn balls and bobbins.
   if((i+layer+6)%3===0){
    wall(x,y-29,z,3*r,29,1.7*r,e,[[0,2*r,28]],false)
    lodge(x,y,z,2.42*r,1.94);crown(x,y+1.94,z,1.86*r)
    for(let j=-3;j<=3;j++)bead(x+j*.39*r,y,z+1.31*r,.23*r,j%2?f:h)
    continue
   }
   if((i+layer+6)%3===1){
    for(let j=0;j<3;j++)sph(x,y-3.6-j*4,z,2.76*r,j%2?e:c,[1,1.65,1])
    for(let j=-1;j<=1;j++)sph(x+j*.94,y,z,1.18*r,j===0?b:e)
    continue
   }
   cyl(x,y-26,z,r,r,26,t,12)
   for(let j=0;j<7;j++)cyl(x,y-j*.38,z,1.12*r,1.12*r,.18,j%2?e:g,12)
   cyl(x,y,z,1.45*r,1.45*r,.19,a)
   sph(x,y+r,z,r,b)
   for(let j=-2;j<=2;j++)put(new T.TorusGeometry(r,.084,4,14),j%2?e:a,x,y+r,z,[j*.34,.72,j*.4])
   for(let j of [-1,1]){beam(x,y+r,z,x+j*r,y+2.8*r,z,.055,f);bead(x+j*r,y+2.8*r,z,.135,h)}
  }else if(k===2){
   // A toy forest with tiny timber houses.
   cyl(x,y-28,z,.37*r,.41*r,28,e,8)
   if((i+layer)%3===0){box(x,y-.31,z,2.6,.32,2.6,e);lodge(x,y,z,1.98,1.8);crown(x,y+1.8,z,1.32)}
   else for(let j=0;j<4;j++)cone(x,y+(j-2)*1.36*r,z,(2.3-.37*j)*r,3.4*r,j%2?d:c,7)
  }else if(k===3){
   // Alternating glacier spires and snow caps.
   if((i+layer)%3===0){
    wall(x,y-29,z,3.6*r,29,1.8*r,e,[[0,2.98*r,28.2]])
    lodge(x,y,z,2*r,1.46);crown(x,y+1.46,z,1.6*r)
    for(let j=-2;j<=2;j++)cyl(x+j*.62*r,y-1.6,z+r,.24,.01,1.59,h,5)
    continue
   }
   for(let j=-1;j<=1;j++){
    const H=(4+rnd(j+6)*7)*r
    put(new T.OctahedronGeometry(1),j===0?c:e,x+j*1.7,y-H*.53,z-j*.6,null,[2*r,H,2*r])
    cone(x+j*1.7,y+.17*H,z-j*.6,1.04*r,H*.34,h,4)
   }
  }else if(k===4){
   if((i+layer)%3===0){
    cyl(x,y-24,z,1.16*r,1.22*r,24,a,12)
    cyl(x,y,z,.11,.11,.6,g,5)
    sph(x,y+1.24,z,.56,'#ffce64',[.76,1.67,.76])
    for(let j=0;j<5;j++)sph(x+.62*Math.sin(j*1.26),y-.3,z+.79*Math.cos(j*1.26),.44,a,[1,1+j*.58,1])
    continue
   }
   cyl(x,y-26,z,1.15*r,1.35*r,26,g,10)
   for(let j=0;j<7;j++){cyl(x,y-j*1.9,z,1.25*r,1.25*r,.14,b,10)
    for(let l of [-1,1])box(x+l*.38*r,y-1.23-j*1.9,z+1.09*r,.23,.65,.14,'#ffce64')}
   lodge(x,y,z,r*1.74,2.2);crown(x,y+2.2,z,1.67*r)
   sph(x,y+4,z,.25,f,[1,2.6,1])
  }else if(k===5){
   for(let j=0;j<5;j++){
    let Y=y-j*3.22
    cyl(x,Y-3.22,z,1.32*r,1.32*r,3.22,[b,c,d,e][(j+i+8)%4],12)
    for(let H of [-.1,-.38,-2.89])cyl(x,Y+H,z,r*1.39,r*1.39,.12,h,12)
    box(x,Y-2.25,z+1.28*r,1.44,1.29,.07,a)
   }
   if(i%2){
    cyl(x,y,z,1.24*r,.82*r,1.5,t,12);trim(x,y+1.5,z,1.24*r,.093,h)
    trim(x+1.24*r,y+.7,z,.59,.167,t,true)
    beam(x,y+.3,z,x-.62,y+3.21,z,.086,h);sph(x-.62,y+3.21,z,.46,h,[.79,1.42,.39]);continue
   }
   sph(x,y,z,1.68*r,b,[1,.53,1]);cyl(x,y+.73*r,z,.29,.29,.29,g,9)
   trim(x+1.33*r,y-.92,z,.88,.126,h,true)
  }else if(k===6){
   for(let j=0;j<5;j++)sph(x,y-j*3*r,z,2*r,[b,d,t,c,e][j],[1,1.6,1])
   if((i+layer)%2){
    sph(x,y+2.5*r,z,1.34*r,a);crown(x,y+2.78*r,z,1.63*r)
    box(x,y+1.64*r,z+1.27*r,.58*r,1.19*r,.22,e)
    bead(x+.22,y+2.04*r,z+1.45*r,.12,f)
    continue
   }
   for(let j=0;j<5;j++)bead(x+1.19*r*Math.sin(j*1.257),y+2.92*r+1.19*r*Math.cos(j*1.257),z,.85*r,j%2?a:f)
   bead(x,y+2.92*r,z+.36*r,.98*r,c)
  }else{
   box(x,y-28,z,2.25*r,28,2.25*r,g)
   for(let j=0;j<5;j++){
    box(x,y-j*2.49,z,2.55*r,.19,2.55*r,e)
    for(let l of [-1,0,1])box(x+l*.61*r,y-j*2.49-1.78,z+1.12*r,.25,1.14,.12,'#ffce64')
   }
   if(i%2===0){
    cyl(x,y,z,1.32*r,1.34*r,2.41,e,10);crown(x,y+2.41,z,1.33*r)
    put(new T.CylinderGeometry(.88,.88,.18,16),a,x,y+1.22,z+1.37*r,[1.57,0,0])
    trim(x,y+1.22,z+1.51*r,.9,.09,f,true);beam(x,y+1.22,z+1.54*r,x+.57,y+1.36,z+1.54*r,.062,g)
    beam(x,y+1.22,z+1.54*r,x-.1,y+1.94,z+1.54*r,.052,g);continue
   }
   for(let j of [-1,1]){const H=2+rnd(j+6)*3;cyl(x+.71*j,y-16,z,.28,.48,16+H,e,9)
    for(let l=0;l<4;l++)cyl(x+.71*j,y+H-l*.51,z,.37,.37,.13,f,10)}
   cog(x,y-1.8,z+1.6*r,1.54*r,f)
   beam(x,y-2,z,x+4,y-2,z-4,.21,e)
  }
 }
}
function backdrop(x,center,Y){
 const n=Math.max(0,Math.floor(x)),f=T.MathUtils.smoothstep(x-n,.12,.88)
 const keep=new Set()
 for(const j of [n,n+1]){
  const w=j===n?1-f:f
  if(w<=0)continue
  for(let layer=2;layer>=0;layer--){
   const id=j*3+layer,k=spot(j).k
   keep.add(id)
   let m=vistas.get(id)
   if(!m){
    m=mesh(()=>landscape(k,layer),one,{value:0,k,scenery:1},{value:0})
    vistas.set(id,m);sc.add(m)
   }
   const par=[.74,.5,.25][layer]
   m.position.copy(center).addScaledVector(DV,-[27,45,67][layer]).addScaledVector(right,(j-x)*STEP*par).addScaledVector(upv,-Y*par)
   m.material.uniforms.mu.value=1-w*[.55,.50,.36][layer]
  }
 }
 for(const [id,m] of vistas)if(!keep.has(id)){wipe(m);sc.remove(m);vistas.delete(id)}
}

// ---- words are laid straight on the world: no boxes, nothing hidden
let sel=null,look=0,bag=0,hiM=null,hiK='';
const esc=t=>String(t).replace(/</g,'&lt;'),goods=a=>Object.keys(a.g).map(g=>`${GD[g][0]} ${a.g[g]}`).join(', ')||'없음';
const say=()=>{hud();const n=cur;if(n<0)return;$('pl').textContent=n?'받은 돈':'시장';$('info').style.visibility=$('cnt').style.visibility=$('dy').style.visibility=wire||n>last()||sel?'hidden':'';if(wire){$('nm').textContent='지도';$('ps').textContent='가고 싶은 곳을 찍으세요';return}if(n>last()){$('nm').textContent='아직 빈 하늘';$('ps').textContent='';return}const v=vil(n);$('nm').textContent=regN(n).n;$('nm').className=regN(n).n.length>9?'long9':'';$('ps').textContent=back>0||earned>0?`안 계신 동안 ${back>0?back+'곳을 더 짓고 ':''}${earned>0?'돈 '+earned+'을 받았어요':'잘 지냈어요'}`:lag?'그동안 있었던 일을 이어 가고 있어요':n&&!here(n).length?'아래의 몬을 눌러 이곳에 놓아 보세요':''};
// what a creature needs right now
const needs=c=>{const a=sim.by[c.s];if(!a?.pj)return'없음';return (SIM.BY[a.pj.k]?.n||SIM.T[a.pj.k.slice(6)]?.n+' 배우기')+(a.stuck?` (${a.stuck} 모자람)`:'')},list=o=>Object.keys(o).filter(g=>o[g]).map(g=>`${G[g][0]} ${o[g]}`).join(', ')||'없음',owned=c=>{const o={},a=sim.by[c.s];for(const g of SIM.GOODS)if(a.inventory[g]>=1)o[g]=Math.floor(a.inventory[g]);return o},plea=c=>{const k=c.m.ask.k,F=FA[k],g=F?.out&&Object.keys(F.out)[0],N=NAME(k);if(c.m.ask.w)return`${N}에 넣을 재료 살 돈이 떨어졌어요. 100만 빌려주세요. ${G[g||'crop'][0]}${josa(G[g||'crop'][0])} 팔아서 갚을게요.`;return`${N}${josa(N)} ${LAND[k]?'놓고':'만들고'} 싶은데 재료 살 돈이 없어요. 100만 빌려주세요. ${g?G[g][0]+josa(G[g][0])+' 팔아서':'일해서'} 갚을게요.`};
const best=c=>{const r=TAL.map((t,i)=>[t,tal(c,i)]).sort((a,b)=>b[1]-a[1]);return r.slice(0,2).map(r=>r.join(' ')).join(', ')};
const view=c=>{sel=c;if(c){look=0;bag=0;hand=lastT-9;tray()}tell();lab();for(const i of['info','hb','name'])$(i).style.visibility=c?'hidden':'';$('vb').className='veil'+(c||look?' up':'');if(!c)say();$('lk').lastChild.textContent=c||look?'돌아가기':'살림'};
const tell=()=>{hud();const m=$('mon'),c=sel;m.className=c?'on':'';if(c){const a=acc(c.n,c.s),k=Object.entries(c.m.x||{}).sort((p,q)=>q[1]-p[1])[0];$('mq').textContent=c.m.ask?`“${plea(c)}”`:c.m.why?`“${c.m.why}”`:'';$('mn').textContent=FR[c.s][0];$('mk').textContent=`${good_(c)>=0?TRN[good_(c)]+josa(TRN[good_(c)])+' 잘해요':CATS[CAT[c.s]]+' 계열'}, ${PER[PE[c.s]]}`;$('mw').innerHTML=CO+a.w;$('mw2').textContent='가진 돈';
  $('mr').innerHTML=[['하는 일',c.m.do||'둘러보는 중'],['내 시설',c.n?book_(c,3).join('<br>')||'아직 없음':'없음'],['가진 물건',c.n?list(owned(c)).split(', ').slice(0,6).join(', '):'없음'],['지을 것',c.n?needs(c):'없음'],['빌린 돈',a.d?`${a.d}, 하루 이자 ${(a.d*.0133).toFixed(1)}`:'없음']].map(([p,q])=>`<div><span>${p}</span><b>${esc(q).replace(/&lt;br>/g,'<br>')}</b></div>`).join('');
  const f=S.z.till>=100?1:vil(c.n).bank>=600?2:0;$('ln').style.display=c.m.ask?'':'none';$('ln').innerHTML=f?`${CO}${f>1?'은행':'가게'} 돈으로 100 빌려주기`:`내 세금으로 ${CO}100 빌려주기`}
 $('meet').style.display=c&&S.mk?.[c.s]?'':'none';if(look)folk()};
const folk=()=>{const n=cur;$('folk').innerHTML='';for(const c of here(n)){const b=document.createElement('button');b.innerHTML=`<img src="${pics[c.s]}" alt=""><b>${FR[c.s][0]}</b><span>${CO}${acc(n,c.s).w}</span>`;b.onclick=()=>view(c);$('folk').append(b)}const w=$('wh');w.style.display=n?'':'none';w.innerHTML=`모인 세금 ${CO}${Math.floor(vil(n).bank)}`;w.onclick=need};
const setLook=v=>{look=v;sel=null;if(v){bag=0;tray()}$('look').className=v?'on':'';view(null);$('lk').lastChild.textContent=v?'돌아가기':'살림';if(v)folk()};
// the chosen creature's own things stay clear while the rest of the village pales
const glow=()=>{const l=sel&&live.get(sel.n),L=l&&plan(l.n).L,k=l?sel.s+':'+l.n+':'+L.length:'';if(k==hiK&&(!k||hiM?.parent))return;hiK=k;if(hiM){wipe(hiM);hiM.parent?.remove(hiM);hiM=null}if(!l)return;const own=L.filter(p=>p.by==sel.s);if(!own.length)return;hiM=mesh(()=>own.forEach(p=>cast(p,l.g_,l.n)),one,l.base,none);hiM.renderOrder=3;l.g.add(hiM)};
// small words that sit on buildings and over heads
let saveN=3,lag0=[0,0],labs=[];const lab=()=>{for(const q of labs)q.b.remove();labs=[];if(wire)return;const add=(h,at,fn,cl)=>{const b=document.createElement('button');b.className=cl||'';b.innerHTML=h;b.onclick=fn;$('lb').append(b);if(cl=='ask')b.setAttribute('aria-label','돈이 필요한 몬 보기');labs.push({b,at})};
 if((sel||look)&&cur<=last()){const e=S.e[cur]||{};facs(cur).filter(f=>e[f.i]>0&&(!sel||f.own==sel.s)).sort((a,b)=>e[b.i]-e[a.i]).slice(0,sel?5:7).forEach(f=>add(`<b>${CO}+${e[f.i]}</b>${sel?'':FR[f.own][0]+' '}${facName(f)}`,()=>{const q=wpos(f.p.c);return[q[0],q[1]+(TALL[f.p.k]||.4)+.5,q[2]]},()=>view(S.c[f.own])))}
 else if(!sel)for(const q of S.c)if(q.n>0&&q.m.ask)add(CO,()=>{const a=AC.get(q.s);return a?.p&&a.g.visible?[a.p[0],a.p[1]+2.1,a.p[2]]:null},()=>view(q),'ask');
 if(!look)for(const q of S.c)if(q.n>0&&q.n==cur&&q.st?.k=='think')add('···',()=>{const a=AC.get(q.s);return !hats.has(q.s)&&a?.p&&a.g.visible?[a.p[0],a.p[1]+1.9,a.p[2]]:null},()=>view(q),'think');
 const A=S.c.filter(c=>c.n>0&&c.m.ask).sort((a,b)=>a.m.ask.t-b.m.ask.t)[0],al=$('al');al.style.display='none';if(A){al.textContent=`${FR[A.s][0]}${josa(FR[A.s][0],'이','가')} 부탁할 것이 있어요`;al.onclick=()=>{if(A.n!=cur)goal=A.n;view(A)}}else if(AI.say&&lastT-AI.say.at<11&&AI.say.n==cur&&!sel&&!look&&!bag&&!wire){const w=S.c[AI.say.s];al.style.display='';al.textContent=`${FR[w.s][0]} “${AI.say.t}”`;al.onclick=()=>view(w)}};
let zs=1,labT=0;const place=()=>{if(lastT>labT){labT=lastT+(sel||look?1.5:2.5);lab();if(sel||look)tell();else hud()}const used=[];for(const q of labs){const p=q.at();if(!p||wf>.1){q.b.style.visibility='hidden';continue}let[x,y]=pj(new T.Vector3(...p));const w=q.b.offsetWidth,h=q.b.offsetHeight,hit=used.some(u=>Math.abs(u[0]-x)<(u[2]+w)/2&&Math.abs(u[1]-y)<(u[3]+h)/2+2),top=100,low=H-(sel?$('mon2').offsetHeight+120:look?270:110),off=x<20||x>W-20||y<top||y>low;q.b.style.visibility=hit||off?'hidden':'';if(!hit&&!off)used.push([x,y,w,h]);x=Math.max(w/2+6,Math.min(W-w/2-6,x));q.b.style.transform=`translate(${x-w/2}px,${y-h/2}px)`}};
const marks=()=>{const o=$('ov');o.innerHTML='';mk=[];const add=(n,h,fn)=>{const b=document.createElement('button');b.innerHTML=h;b.onclick=fn;b.onpointerenter=()=>hov=n;b.onpointerleave=()=>hov=-1;o.append(b);mk.push([b,n])};if(wire)for(let n=0;n<S.b.length;n++)if(!away(n))add(n,`<b>${regN(n).n}</b>${here(n).length}명`,()=>enter(n));add(S.b.length,'<b>용돈미션 만들기</b><span>교재 고르기</span>',open_)};
const enter=n=>{goal=n;setWire(0)},setWire=v=>{if(v&&mode_)return;wire=v;hov=-1;if(v){look=0;$('look').className='';view(null);bag=0;lineUp()}$('mp').setAttribute('aria-pressed',!!v);marks();tray();say();lab()};
const open_=()=>APP.open();let fresh_=-1,top_y=0,eye_=null;
const pj=v=>{const p=v.clone().project(cam);return[(p.x+1)*W/2,(1-p.y)*H/2]},wp=(n,x,y,z)=>{const p=spot(n);return new T.Vector3(p.x+x,p.y+y,p.z+z)};
/* 한 장면에서 오류가 나도 그림이 멈추지 않는다 */let bad9=0;const turn9=t=>{try{frame(t)}catch(e){if(bad9++<5)console.error(e)}};
/* 느린 폰에서는 그림의 촘촘함을 스스로 낮춘다 */let pr_=1,ft_=[];const slow_=now=>{const L=ft_.length,g=L?now-ft_[L-1]:0;if(g>400)ft_=[];ft_.push(now);if(ft_.length<50)return;const a=(now-ft_[0])/(ft_.length-1);ft_=[];if(!(GB.on&&(!GB.n||GB.last>900))&&a>36&&pr_>.5){pr_=Math.max(.5,pr_*.8);size()}};const frame=now=>{slow_(now);const s=now/1000,dt=Math.min(.05,s-lastT||.016);lastT=s;drive(s,dt);if(all_.on)return allFrame(s,dt);wf=calm.matches?wire:wf+(wire-wf)*(1-Math.exp(-dt*5));if(Math.abs(wire-wf)<.002)wf=wire;
 zs+=((sel&&!wire?.7:1)-zs)*(calm.matches?1:1-Math.exp(-dt*2.5));const px=T.MathUtils.lerp(PX()/zoom*zs,WPX(),wf),vw=px*W/H,end_=last()+.75;
 if(goal!=null){const d=goal-X;X+=calm.matches?d:d*(1-Math.exp(-dt*4));if(Math.abs(d)<.002){X=goal;goal=null}}else if(!drag){X+=V*dt;V*=Math.exp(-dt*3);if(Math.abs(V)<.02)V=0;if(!V&&!wire&&!sel&&away(Math.round(X)))goal=near_(Math.round(X),X>=Math.round(X)?1:-1);if(X<0)X-=X*Math.min(1,dt*10);if(X>end_)X+=(end_-X)*Math.min(1,dt*10)}
 const half=vw/2/STEP,mid=S.b.length/2,mx=S.b.length*STEP+14<vw?mid:Math.min(Math.max(X,half-.65),S.b.length+.65-half),x=T.MathUtils.lerp(X,mx,wf);
 const n0=Math.max(0,Math.floor(x-half-.9)),n1=Math.min(last(),Math.ceil(x+half+.9));let made=0;for(let n=n0;n<=n1&&!made;n++)if(!live.has(n)&&!away(n)){grow(n,n==fresh_);if(n==fresh_)fresh_=-1;made=1;if(n==cur)say()}for(const n of[...live.keys()])if(n<n0-1||n>n1+1||away(n))drop(n);
 for(const l of live.values()){for(const m of l.spin){if(!calm.matches)m.rotation[m.userData.ax]=s*m.userData.v;if(m.scale.x<1)m.scale.setScalar(Math.min(1,m.scale.x+dt*2))}const g=0;const G=sel||look?Math.max(g,sel?(cellOf(sel.at)?.n==sel.n&&!(sel.st?.p?.some(k=>+k.split(',')[0]!=sel.n))?.42:0):.5):g;for(const m of l.spin)m.userData.gh.value=sel&&m.userData.by==sel.s?wf*.8:l.gh.value;for(const q of l.crop)q.gh.value=sel&&q.p.by==sel.s?wf*.8:l.gh.value;l.gh.value+=(G-l.gh.value)*Math.min(1,dt*9)}people(s,dt);for(const l of live.values())for(const r of l.rise){r.w-=dt;if(r.w<0&&r.pr.value<1)r.pr.value=Math.min(1,r.pr.value+dt/1.2)}farmTick(s,dt);carryMove(dt);glow();
 for(const[n,m]of wl){m.material.opacity=wf*(n==hov?1:.8);m.material.color.set(n<S.b.length?'#ffffff':inkC)};if(!wire&&wf<.01&&wl.size){for(const m of wl.values()){m.geometry.dispose();m.material.dispose();sc.remove(m)}wl.clear()}
 const pk=T.MathUtils.lerp(peak(Math.floor(X)),peak(Math.floor(X)+1),X-Math.floor(X)),yM=Math.max(0,pk-px*.24);if(wire)top_y=Math.max(...S.b.map((_,n)=>peak(n)));else if(wf<.01)top_y=0;
 if(!drag){Y+=VY*dt;VY*=Math.exp(-dt*3);const sa=sel&&AC.get(sel.s);if(sel&&s-hand>1.5&&!wire&&!carry){const p=sa?.p||wpos(cellOf(sel.at)),v=new T.Vector3(...p);goal=null;const k=calm.matches?1:1-Math.exp(-dt*2.2);X+=(Math.max(0,Math.min(last()+.4,v.dot(right)/STEP))-X)*k;const n=Math.max(0,Math.floor(X)),f=X-n,e=f*f*(3-2*f);Y+=(v.dot(upv)-px*.1-T.MathUtils.lerp(flat(n),flat(n+1),e)*(W>H?.62:.92)-(W>H?2:1)-Y)*k}
 else if(s-hand>5&&!wire&&!carry&&!sel){const b=here(cur).find(c=>c.st?.o=='build')||here(cur).find(c=>c.st&&c.st.o!='go'&&cellOf(c.at)?.n==cur),q0=b&&cellOf(b.at);if(q0&&q0.n==cur){const q=Math.max(0,Math.min(yM,up_({...q0,h:hy(q0)})-px*.02));Y+=(q-Y)*(calm.matches?1:1-Math.exp(-dt*.7))}}}Y=Math.max(sel?-5:0,Math.min(sel?yM+px*.2:yM,Y));
 const n=Math.max(0,Math.floor(x)),f=x-n,e=f*f*(3-2*f),u=T.MathUtils.lerp(T.MathUtils.lerp(flat(n),flat(n+1),e)*(W>H?.62:.92)+(W>H?2:1)+Y,(flat(0)+flat(1))/2+1+top_y*.5-3-px*.075,wf),c=new T.Vector3().addScaledVector(right,x*STEP).addScaledVector(upv,u);
 cam.left=-vw/2;cam.right=vw/2;cam.top=px/2;cam.bottom=-px/2;cam.position.copy(c).add(new T.Vector3(90,90,90));cam.lookAt(c);cam.updateProjectionMatrix();cam.updateMatrixWorld();
 const g=spot(Math.max(0,Math.round(x))),z=Math.max(1,px/26);Object.assign(sun.shadow.camera,{left:-22*z,right:22*z,top:22*z,bottom:-22*z});sun.shadow.camera.updateProjectionMatrix();const yb=Math.min(Y,60)/2.94*CELL,yh=yb*LV/CELL;sun.target.position.set(g.x-yb,yh,g.z-yb);sun.position.set(g.x-22-yb,61+yh,g.z+26-yb);
 U.sx.value=x*STEP/PX();mixSky(x);sky_(Math.max(0,Math.min(last(),Math.round(x))),dt,s);const m=Math.max(0,Math.round(X));if(m!=cur){cur=m;say();APP.cur(VID(m))}
 for(const[b,n]of mk){const v=wp(n,0,wire?-3.4:0,0);if(wire){v.addScaledVector(right,0).addScaledVector(upv,-3.2)}const[a,d]=pj(v);const w=b.offsetWidth,h=b.offsetHeight;b.style.transform=`translate(${a-w/2}px,${d-h/2}px)`;b.style.visibility=!wire&&wf>.1||wire&&wf<.6?'hidden':''}
 place();ringAt(s);glowM.opacity=U.nt.value*(sel?.45:.95);if(GB.on&&(!GB.n||GB.last>900)&&(fr_=(fr_+1)%4))return;{const D_=n=>{const q=spot(Math.max(0,Math.min(last()+1,n)));return q.x+q.z},a=sel&&!wire&&AC.get(sel.s)?.p,F=a?a[0]+a[2]:wire?0:AF_(f>.5?n+1:n,x*STEP,u,D_),k=T.MathUtils.clamp((1-zs)/.3,0,1);foc_=foc_==null||Math.abs(F-foc_)>14?F:foc_+(F-foc_)*Math.min(1,dt*3);
 backdrop(x,c,Y);LZ.cu=u;lens(sc,cam,vw,px,259,foc_,wire?1e4:T.MathUtils.lerp(10,5,k),wire?2e4:T.MathUtils.lerp(64,45,k),wire?0:.12)}};let fr_=0,foc_=null;let afk_='',afv_=0;/* 화면 가운데에 지어진 칸의 깊이에 초점을 맞춘다 */const AF_=(n,r,u,D_)=>{const key=n+','+Math.round(r)+','+Math.round(u)+','+(S.b[n]||0);if(key==afk_)return afv_;afk_=key;let a=0,w=1e-3;const L=n<0||n>=S.b.length?[]:plan(n).L;for(let i=0;i<(S.b[n]||0);i++){const c=L[i].c;if(!c)continue;const p=wpos({...c,n}),R=p[0]*right.x+p[1]*right.y+p[2]*right.z-r,V=p[0]*upv.x+p[1]*upv.y+p[2]*upv.z-u,k=Math.exp(-(R*R+V*V)/50);a+=k*(p[0]+p[2]);w+=k}return afv_=w>.05?a/w:D_(n)};
// ---- 사진 찍듯 그리기: 그늘을 깊이에서 읽고, 초점 밖은 흐린다
const LZ={},fsq=(f,u)=>{const m=new T.Mesh(new T.PlaneGeometry(2,2),new T.ShaderMaterial({uniforms:u,vertexShader:'varying vec2 v;void main(){v=uv;gl_Position=vec4(position.xy,0.,1.);}',fragmentShader:'varying vec2 v;'+f,depthTest:false,depthWrite:false}));m.frustumCulled=false;const s=new T.Scene();s.add(m);return s};
const lensUp=(w,h)=>{for(const k of['a','b','c','d','e'])LZ[k]?.dispose();LZ.w=w;LZ.h=h;const o={depthBuffer:false,generateMipmaps:false},hw=Math.ceil(w/2),hh=Math.ceil(h/2),dt=new T.DepthTexture(w,h,T.UnsignedIntType);LZ.a=new T.WebGLRenderTarget(w,h,{samples:4,depthTexture:dt,generateMipmaps:false});LZ.b=new T.WebGLRenderTarget(hw,hh,o);LZ.c=new T.WebGLRenderTarget(hw,hh,o);LZ.d=new T.WebGLRenderTarget(hw,hh,o);const ew=Math.ceil(w/16),eh=Math.ceil(h/16);LZ.e=new T.WebGLRenderTarget(ew,eh,o);
 const u=LZ.u||={dp:{value:null},cl:{value:null},sh_:{value:null},mx:{value:null},bl:{value:null},gw:{value:null},ep:{value:new T.Vector2()},vp:{value:new T.Vector2()},rz:{value:259},fd:{value:0},cu:{value:0},r0:{value:4},r1:{value:12},tl:{value:.8},px:{value:new T.Vector2()},ti:U.ti,nt:U.nt};u.dp.value=dt;u.cl.value=LZ.a.texture;u.sh_.value=LZ.b.texture;u.mx.value=LZ.c.texture;u.bl.value=LZ.d.texture;u.gw.value=LZ.e.texture;u.ep.value.set(1/ew,1/eh);u.px.value.set(1/hw,1/hh);if(LZ.s1)return;
 const H=`uniform sampler2D dp,cl,sh_,mx,bl,gw;uniform vec2 vp,px,ep;uniform float rz,fd,cu,r0,r1,tl,ti,nt;float dz(vec2 q){return texture2D(dp,q).r;}float nz(vec2 f){return fract(52.9829*fract(dot(f,vec2(.06711,.00584))));}
 float coc(vec2 q,float d){if(d>.9999)return 0.;float z=d*rz+1.;float focus=rz>300.?190.525:155.885-(fd+cu*1.224745)*.8660254;return smoothstep(r0,r1,abs(z-focus));}`;
 LZ.s1=fsq(H+`const vec3 L=vec3(-.809,.429,.401);void main(){float d=dz(v);if(d>.9999){gl_FragColor=vec4(1.);return;}vec3 p=vec3((v-.5)*vp,-d*rz);vec3 n=normalize(cross(dFdx(p),dFdy(p)));float j=nz(gl_FragCoord.xy),s=0.,o=0.;
  if(dot(n,L)>.02||abs(n.z)<.2)for(int i=0;i<12;i++){float t=(float(i)+j+.35)/12.;t=t*t*5.2+.10;vec3 q=p+L*t;float e=-dz(q.xy/vp+.5)*rz-q.z;if(e>.09+t*.03&&e<1.5+t*.35){s=1.-t/7.;break;}}
  for(int i=0;i<10;i++){float t=float(i)+j,a=t*2.39996,r=.10+.85*sqrt((t+.5)/10.);vec2 w=vec2(cos(a),sin(a))*r;float e=-dz((p.xy+w)/vp+.5)*rz-p.z-.06;o+=step(.02,e)*smoothstep(1.7,.2,e)*(1.-r*.45);}
  gl_FragColor=vec4(1.-s,1.-clamp(o*.115,0.,1.),0.,1.);}`,u);
 const SH=`vec3 lit(vec2 q,vec3 c){vec2 s=vec2(0.);for(int i=0;i<4;i++)s+=texture2D(sh_,q+(vec2(float(i-(i/2)*2),float(i/2))-.5)*px*1.4).rg;s*=.25;float a=mix(1.,s.r,.42*(1.-.55*nt)),o=mix(1.,s.g,.74);return c*mix(vec3(.66,.56,.80),vec3(1.),a)*mix(vec3(.56,.42,.62),vec3(1.),o);}`;
 LZ.s2=fsq(H+SH+'void main(){gl_FragColor=vec4(lit(v,texture2D(cl,v).rgb),coc(v,dz(v)));}',u);
 LZ.s3=fsq(H+`void main(){float R=.0058/px.y*.5*2.,j=nz(gl_FragCoord.xy)*6.283;vec4 c0=texture2D(mx,v);vec3 s=c0.rgb*.6;float w=.6,g=0.;for(int i=0;i<26;i++){float r=sqrt((float(i)+.5)/26.),a=float(i)*2.39996+j;vec4 c=texture2D(mx,v+vec2(cos(a),sin(a))*r*R*px);float k=smoothstep(r-.12,r+.04,c.a);float b=smoothstep(.8,1.,max(c.r,c.g));s+=c.rgb*k*(1.+b*1.5);w+=k*(1.+b*1.5);g+=k;}gl_FragColor=vec4(s/w,clamp(g/13.,0.,1.));}`,u);
 /* 불 켜진 창만 작은 그림에 모아 둔다. 여기서 번지게 해야 점이 생기지 않는다 */LZ.s5=fsq(H+`void main(){vec3 g=vec3(0.);for(int i=0;i<16;i++){vec3 q=texture2D(mx,v+(vec2(float(i-(i/4)*4),float(i/4))-1.5)*.25*ep).rgb;g+=q*smoothstep(.78,1.,(q.r+q.g)*.5)*smoothstep(.95,.5,q.b);}gl_FragColor=vec4(g/16.,1.);}`,u);
 LZ.s4=fsq(H+SH+`void main(){vec3 c=lit(v,texture2D(cl,v).rgb);vec4 b=texture2D(bl,v);float k=coc(v,dz(v));c=mix(c,b.rgb,smoothstep(.015,.93,k));
  vec3 g=vec3(0.);for(int i=0;i<14;i++){float r=sqrt((float(i)+.5)/14.),a=float(i)*2.39996;g+=texture2D(gw,v+vec2(cos(a),sin(a))*r*vec2(vp.y/vp.x,1.)*.030).rgb;}c+=g/14.*(.36+.62*nt);
  vec2 q=v-.5;c*=1.-.2*dot(q,q);c=mix(c,c*c*(3.-2.*c),.28);gl_FragColor=vec4(c+(nz(gl_FragCoord.xy+ti)-.5)*.018,1.);}`,u)},qcam_=new T.OrthographicCamera(-1,1,1,-1,0,1);
const lens=(scene,camera,vw,vh,rz,fd,r0,r1,tl)=>{const w=U.res.value.x|0,h=U.res.value.y|0;if(!w||!h)return;if(LZ.w!=w||LZ.h!=h)lensUp(w,h);const u=LZ.u;u.vp.value.set(vw,vh);u.rz.value=rz;u.fd.value=fd;u.cu.value=LZ.cu||0;u.r0.value=r0;u.r1.value=r1;u.tl.value=tl;U.rg.value=1/rz;rn.setRenderTarget(LZ.a);rn.render(scene,camera);for(const[t,s]of[[LZ.b,LZ.s1],[LZ.c,LZ.s2],[LZ.d,LZ.s3],[LZ.e,LZ.s5],[null,LZ.s4]]){rn.setRenderTarget(t);rn.render(s,qcam_)}};
// ---- hands
const burst=k=>{if(calm.matches)return;const h=$('hh').getBoundingClientRect();for(let i=0;i<k;i++){const d=document.createElement('div');d.className='fly';d.innerHTML=CO;document.body.append(d);const x=W/2+(Math.random()-.5)*Math.min(260,W*.6),y=H*(.42+Math.random()*.16);d.animate([{transform:`translate(${h.x}px,${h.y}px) scale(1)`},{transform:`translate(${(h.x+x)/2}px,${Math.min(h.y,y)+30}px) scale(1.7)`,offset:.5},{transform:`translate(${x}px,${y}px) scale(.4)`,opacity:0}],{duration:800+i*90,easing:'ease-in-out'}).onfinish=()=>d.remove()}};
// ---- full pages: a meeting, a creature's card, the book, the wheel
const shut=()=>{$('page').className='';$('page').innerHTML=''},page_=h=>{$('page').innerHTML=h;$('page').className='on';$('page').scrollTop=0},on=(i,f)=>$(i).onclick=f;
const bars=c=>`<div class="bars">${TAL.map((t,i)=>`<div><span>${t}</span><i><u style="width:${tal(c,i)*9.5}%"></u></i><b>${tal(c,i)}</b></div>`).join('')}</div>`;
const CP=[['#e0705f','#6b2450'],['#2fb3a8','#10405f'],['#4fa56a','#123f4a'],['#d9954a','#6a2c3c'],['#e06a45','#5a1d44'],['#2ba3b8','#1b2560'],['#cf6f9a','#4a2160'],['#5b62c4','#1e1c55'],['#8fa3d8','#3a3578'],['#2f7fb0','#152a5a'],['#9a86d0','#3a2a68'],['#e8824a','#701f52']],RG='<svg viewBox="0 0 400 210"><path d="M200 45l110 60-110 60L90 105z" stroke-width="1.600"/><path d="M200 22l152 83-152 83L48 105z" opacity=".6"/><path d="M200 0l194 105-194 105L6 105z" opacity=".3"/></svg>',tone=i=>{$('page').style.setProperty('--p1',CP[i][0]);$('page').style.setProperty('--p2',CP[i][1])},stands=[],stand=s=>stands[s]||=shot(()=>{box(0,-.34,0,.92,.28,.92,'#f58a3c');box(0,-.07,0,.96,.07,.96,'#ffd08a');box(0,0,0,.6,.012,.6,'#f7a24a');box(0,-.42,0,.8,.08,.8,'#8f3f4a');FR[s][3]()},600,1.2,.44,1);
const card=(c,met)=>{tone(CAT[c.s]);const k=BORN[c.s],free=c.n==-1&&cur>0&&cur<=last();page_(`<div class="card">${met?'<p>새 몬을 만났어요</p>':''}<div class="stand">${RG}<img src="${stand(c.s)}" alt=""></div><h2>${FR[c.s][0]}</h2><p>${CATS[CAT[c.s]]} 계열, ${PER[PE[c.s]]}</p><p class="say">${FR[c.s][1]}</p><p>${good_(c)>=0?`성향 <b>${TRN[good_(c)]}</b><br>${['밭일과 거두는 일을 빨리 해요','물건을 더 비싸게 팔아요','야산에서 캐고 줍는 일을 빨리 해요','짓고 고치는 일을 빨리 해요'][good_(c)]}<br>`:''}같이 있으면 좋은 짝 <b>${FR[PAL[c.s]][0]}</b></p>${free?`<button class="go" id="p1">${regN(cur).n}에 놓기</button>`:''}<button class="tx" id="p2">${met?'가방에 넣기':'닫기'}</button></div>`);if(free)on('p1',()=>{shut();send(c,cur)});on('p2',()=>{shut();if(met){bag=1;tray()}})};
const kinds_=()=>new Set(S.c.filter(c=>c.n>-2).map(c=>c.s%FIG)).size;
const book=()=>{tone(7);const met=kinds_();page_(`<div class="book"><h2>몬 도감 <small>${met} / ${FIG}</small></h2>${DEX.map((r,i)=>`<h3>${materials[i]}</h3><div>${r.map(nm=>{const s=FR.findIndex(f=>f[0]==nm),c=s<0?null:S.c.find(c=>c.n>-2&&c.s%FIG==s);return s<0?'':c?`<button data-s="${s}"><img src="${pics[s]}" alt=""><b>${nm}</b></button>`:'<span><svg class="no" viewBox="0 0 34 20"><path d="M17 1l16 9-16 9L1 10z"/></svg></span>'}).join('')}</div>`).join('')}<button class="tx" id="p2">닫기</button></div>`);$('page').querySelectorAll('[data-s]').forEach(b=>b.onclick=()=>card(S.c.find(c=>c.n>-2&&c.s%FIG==+b.dataset.s)));on('p2',shut)};
// the prototype has no lessons in it, so one button stands in for a finished mission
const need=()=>APP.hearts();
$('hb').onclick=need;$('mp').onclick=()=>setWire(wire?0:1);$('bg').onclick=()=>{if(wire)setWire(0);if(sel||look)setLook(0);bag=bag?0:1;tray()};$('lk').onclick=()=>{if(wire)setWire(0);if(cur>last())return;setLook(sel||look?0:1)};
$('ln').onclick=()=>{const c=sel;if(!c)return;if(!lend(c))return need();save();tell();lab()};
// ---- friends who wait. Drag one onto the world, or hold one in the world and carry it elsewhere.
const pics=[];const portraits=()=>{FR.forEach((f,s)=>pics[s]=window.CREW?.[s%FIG]||'')};
const tray=()=>{const o=$('tray');o.innerHTML='';o.className=bag||carry?.a?'on':'';$('vb').className='veil'+(bag||sel||look?' up':'');if(carry&&carry.a){o.innerHTML='<span>여기 놓으면 가방으로 돌아와요</span>';return}if(!bag)return;const w=S.c.filter(c=>c.n==-1&&c!=carry?.c);
 for(const c of w){const b=document.createElement('button');b.setAttribute('aria-label',`${FR[c.s][0]} 보기`);b.innerHTML=`<img src="${pics[c.s]}" alt=""><b>${FR[c.s][0]}</b>`;let d=null;b.onpointerdown=e=>{d=[e.clientX,e.clientY]};b.onpointermove=e=>{if(d&&!carry&&d[1]-e.clientY>12&&d[1]-e.clientY>Math.abs(e.clientX-d[0])){try{b.setPointerCapture(e.pointerId)}catch{}lift_(c,null,e);b.style.opacity=.25}if(carry)hold_(e)};b.onpointerup=e=>{if(carry){d=null;letDown(e)}else d=null};b.onpointercancel=()=>{d=null;putBack()};b.onclick=()=>{if(!carry&&skip<lastT)card(c)};o.append(b)}
 if(!w.length){const t=document.createElement('span');t.textContent='가방이 비었어요';o.append(t)}const b=document.createElement('button');b.innerHTML='<em>도감</em><b>'+kinds_()+' / '+FIG+'</b>';b.onclick=book;o.append(b)};
let carry=null,skip=0;
const lift_=(c,a,e)=>{carry={c,a,x:e.clientX,y:e.clientY};if(a){a.held=1;tray()}$('gh').style.display='block';$('gh').firstChild.src=pics[c.s];hold_(e)};
const under=e=>{let d=80,o=null;for(const l of live.values())for(const c of reach(l.n)){if(c.t!='f'||l.n&&c==plan(l.n).gate)continue;const[x,y]=pj(wp(l.n,c.x*CELL,c.h*LV,c.z*CELL)),q=Math.hypot(x-e.clientX,(y-e.clientY)*1.2);if(q<d){d=q;o={n:l.n,c}}}return o};
const hold_=e=>{carry.x=e.clientX;carry.y=e.clientY;carry.e=e;const g=$('gh');g.style.transform=`translate(${e.clientX-44}px,${e.clientY-100}px)`;carry.o=under(e);const low=e.clientY>H-140&&carry.a;g.lastChild.textContent=low?'가방으로':carry.o?regN(carry.o.n).n:FR[carry.c.s][0]};
const carryMove=dt=>{if(!carry)return;const m=40;if(!carry.free){if(carry.x>70&&carry.x<W-70&&carry.y<H-170&&carry.y>110)carry.free=1;return}const v=carry.x<m?-1:carry.x>W-m?1:0,u=carry.y<90?1:0;if(v){goal=null;X=Math.max(0,Math.min(last()+.3,X+v*dt*1.5))}if(u)Y+=dt*9;hand=lastT;if((v||u)&&carry.e)hold_(carry.e)};
const send=(c,n,cell)=>{if(watch)return;const was=c.n;arrive(c,n,cell);if(AC.has(c.s))gone_(AC.get(c.s));c.joy=1;back=0;if(n>=0)bag=0;if(sel==c)view(null);save();tray();say()};
const putBack=()=>{if(!carry)return;const a=carry.a;if(a)a.held=0;carry=null;$('gh').style.display='none';skip=lastT+.3;tray();say()};
const letDown=e=>{const{c,a}=carry;hold_(e);const t=carry.o||(e.clientY<H-150&&cur<=last()?{n:cur}:null),low=e.clientY>H-150&&a;putBack();if(low)send(c,-1);else if(t&&t.n)send(c,t.n,t.c)};
let grab=0,drag=null;const el=$('c'),pt=new Map(),u2=()=>T.MathUtils.lerp(PX()/zoom*zs,WPX(),wf)/H/STEP;let pin=0;
const pick=e=>{let b=-1,d=1e9;for(let n=0;n<=S.b.length;n++){if(away(n))continue;const[x,y]=pj(wp(n,0,.5,0)),q=Math.hypot(x-e.clientX,(y-e.clientY)*.8);if(q<d){d=q;b=n}}return d*u2()*STEP/1<9?b:-1};
const tap=e=>{if(wire){const n=pick(e);if(n>=0)n<S.b.length?enter(n):open_();return}const l=live.get(cur);let b=null,d=46;for(const a of AC.values())if(a.p&&a.g.visible){const[x,y]=pj(new T.Vector3(a.p[0],a.p[1]+.6,a.p[2])),q=Math.hypot(x-e.clientX,y-e.clientY);if(q<d){d=q;b=a}}if(b){b.joy=lastT+1.4;view(b.ch);return}if(l){let f=null,D=40;for(const q of facs(cur)){const[x,y]=pj(wp(cur,q.p.c.x*CELL,q.p.c.h*LV+.5,q.p.c.z*CELL)),r=Math.hypot(x-e.clientX,y-e.clientY);if(r<D){D=r;f=q}}if(f&&S.c[f.own].n==cur){view(S.c[f.own]);return}if(sel){view(null);return}}if(bag){bag=0;tray();return}const n=pick(e);if(n>=0&&n!=cur&&n<S.b.length)goal=n};
el.addEventListener('pointerdown',e=>{el.setPointerCapture(e.pointerId);pt.set(e.pointerId,e);if(pt.size==2){const[a,b]=[...pt.values()];pin=Math.hypot(a.clientX-b.clientX,a.clientY-b.clientY)/zoom}drag={x:e.clientX,y:e.clientY,t:e.timeStamp,s:0};goal=null;V=0;VY=0;hand=lastT;clearTimeout(grab);if(pt.size==1&&!wire){let b=null,d=40;for(const a of AC.values())if(a.p&&a.g.visible){const[x,y]=pj(new T.Vector3(a.p[0],a.p[1]+.5,a.p[2])),q=Math.hypot(x-e.clientX,y-e.clientY);if(q<d){d=q;b=a}}if(b)grab=setTimeout(()=>{if(drag&&drag.s<.02&&pt.size==1){lift_(b.ch,b,pt.get(e.pointerId));navigator.vibrate?.(20)}},260)}});
el.addEventListener('pointermove',e=>{if(wire&&e.pointerType=='mouse'&&!drag)hov=pick(e);if(!drag||!pt.has(e.pointerId))return;pt.set(e.pointerId,e);if(carry)return hold_(e);if(pt.size==2){const[a,b]=[...pt.values()];zoom=Math.min(2.6,Math.hypot(a.clientX-b.clientX,a.clientY-b.clientY)/pin);drag.s=1;if(zoom<.6){pt.clear();drag=null;zoom=1;setWire(1)}return}const dx=-(e.clientX-drag.x)*u2(),dt=Math.max(1,e.timeStamp-drag.t);const dy=wire?0:(e.clientY-drag.y)*PX()/zoom*zs/H;Y+=dy;VY=VY*.6+dy/dt*400;drag.y=e.clientY;drag.s+=Math.abs(dy)/STEP;hand=lastT;X+=X<0||X>last()+.75?dx*.3:dx;V=V*.6+dx/dt*400;drag.x=e.clientX;drag.t=e.timeStamp;drag.s+=Math.abs(dx)});
const end=e=>{clearTimeout(grab);if(!drag)return;pt.delete(e.pointerId);if(carry){drag=null;pt.clear();return e.type=='pointerup'?letDown(e):putBack()}if(pt.size){const q=[...pt.values()][0];drag.x=q.clientX;drag.y=q.clientY;return}if(e.timeStamp-drag.t>90)V=VY=0;const s=drag.s;drag=null;if(s<.02&&e.type=='pointerup')tap(e)};el.addEventListener('pointerup',end);el.addEventListener('pointercancel',end);
el.addEventListener('wheel',e=>{e.preventDefault();if(e.ctrlKey){zoom=Math.min(2.6,zoom*Math.exp(-e.deltaY*.01));if(zoom<.6){zoom=1;setWire(1)}return}goal=null;V=0;X=Math.max(0,Math.min(last()+.75,X+(Math.abs(e.deltaX)>Math.abs(e.deltaY)?e.deltaX:e.deltaY)*u2()))},{passive:false});
const go=d=>{let n=Math.round(goal??X)+d;while(n>0&&n<last()&&away(n))n+=d;n=Math.max(0,Math.min(last(),n));goal=away(n)?near_(n,-d):n;V=0};addEventListener('keydown',e=>{if(e.key=='ArrowRight')go(1);if(e.key=='ArrowLeft')go(-1);if(e.key=='Escape'){shut();if(sel||look){look=0;view(null)}if(wire)setWire(0)}});
addEventListener('resize',size);size();X=1;hud();marks();portraits();tray();
const start=d=>{d=null;if(d?.S){S=d.S;plans.length=0;RN.clear();settle();hud();marks();tray()}X=Math.min(start_,last());if(!hidden)rn.setAnimationLoop(turn9)};window.claude?.hot?.snapshot(()=>({x:X,S}));window.claude?.hot?.ready?window.claude.hot.ready(start):start(window.claude?.hot?.data);

const ICON={bag:()=>{box(0,0,0,1,.72,.5,'#c98a52');box(0,.44,.04,1.08,.34,.54,'#a2562f');put(new T.TorusGeometry(.26,.06,10,24,Math.PI),'#8a3f2c',0,.78,0);box(0,.34,.33,.2,.2,.05,P.ye);sph(-.3,.86,.05,.16,P.gr,[1,.7,1])},
coins:()=>{for(const[x,z,n]of[[-.3,-.1,6],[.28,-.18,4],[.08,.32,2]])for(let i=0;i<n;i++)cyl(x+(i%2)*.02,i*.13,z,.27,.27,.11,i%2?'#e8a92a':P.ye,28)},
map:()=>{box(0,0,0,1.2,.3,1.2,P.or);box(-.28,.3,-.28,.62,.34,.62,P.or);box(-.28,.64,-.28,.7,.07,.7,P.ye);for(let i=0;i<4;i++)box(-.28,.3+0,.12+i*.11,.34,.3-i*.075,.11,P.co);box(-.28,.71,-.28,.36,.44,.36,P.cr);dome(-.28,1.15,-.28,.22,P.te);box(0,.3,0,1.26,.04,1.26,P.ye);pine(.34,.2,.55,P.gr);bin.at(-1).translate(0,.32,0);bin.at(-2).translate(0,.32,0)},
heart:()=>{const q=new T.Shape();q.moveTo(0,-.5);q.bezierCurveTo(-.75,-.02,-.62,.52,-.3,.52);q.bezierCurveTo(-.12,.52,0,.38,0,.26);q.bezierCurveTo(0,.38,.12,.52,.3,.52);q.bezierCurveTo(.62,.52,.75,-.02,0,-.5);const g=new T.ExtrudeGeometry(q,{depth:.16,bevelEnabled:true,bevelSize:.07,bevelThickness:.09,bevelSegments:5,curveSegments:20});g.translate(0,0,-.08);put(g,'#ee4f63',0,.6,0,[0,.3,0])},
coin:()=>{put(new T.CylinderGeometry(.5,.5,.16,40),P.ye,0,.6,0,[1.57,0,0]);put(new T.TorusGeometry(.34,.045,8,36),'#d08a1c',0,.6,.09)}};
const shot=(f,N=200,k=1,cy=.58,day)=>{const old=['sa','sb','sc','sh'].map(q=>U[q].value.clone()),nt0=U.nt.value,fg0=U.fg.value;U.nt.value=U.fg.value=0;U.sa.value.set('#ffe9c4');U.sb.value.set('#f5b56a');U.sc.value.set('#c65a4a');U.sh.value.set('#5a2a5a');try{return shot_(f,N,k,cy)}finally{['sa','sb','sc','sh'].forEach((q,i)=>U[q].value.copy(old[i]));U.nt.value=nt0;U.fg.value=fg0}};
const shot_=(f,N,k,cy)=>{const rt=new T.WebGLRenderTarget(N,N,{samples:4}),q=new T.Scene(),l=new T.DirectionalLight('#fff',Math.PI),cm=new T.OrthographicCamera(-.85*k,.85*k,.85*k,-.85*k,.1,20);l.position.set(-2,5,3);cm.position.set(5,5+cy,5);cm.lookAt(0,cy,0);const rg0=U.rg.value;U.rg.value=1/19.9;q.add(l);const cv=document.createElement('canvas'),x=cv.getContext('2d'),px=new Uint8Array(N*N*4);cv.width=cv.height=N;const r=U.res.value.clone();U.res.value.set(N,N);rn.setClearColor(0,0);const m=mesh(f,one,{value:-3.4});q.add(m);rn.setRenderTarget(rt);rn.clear();rn.render(q,cm);rn.readRenderTargetPixels(rt,0,0,N,N,px);const im=x.createImageData(N,N);for(let y=0;y<N;y++)im.data.set(px.subarray(y*N*4,(y+1)*N*4),(N-1-y)*N*4);x.putImageData(im,0,0);wipe(m);rn.setRenderTarget(null);rt.dispose();U.res.value.copy(r);U.rg.value=rg0;return cv.toDataURL()};
// ---- Gemma on this phone: one page to fetch it, one line that shows what somebody has just made up their mind about
const mb=x=>(x/1e9).toFixed(1)+'GB';
const aiPage=()=>{tone(7);AI.page=1;aiDraw()},aiDraw=()=>{const s=AI.st,ready=s.ai=='ready';let h='',b='';
 if(s.dl){const p=s.total?s.got/s.total:0;h=`<p>${s.dl=='copy'?'파일을 옮기고 있어요':s.dl=='wait'?'인터넷 연결을 기다리고 있어요':'Gemma 4를 받고 있어요'}</p><div class="pg"><u style="width:${(p*100).toFixed(1)}%"></u></div><p>${mb(s.got||0)} / ${mb(s.total||0)}</p><p>화면을 꺼도 계속 받아요.</p>`;b=`<button class="tx" id="a3">그만두기</button>`}
 else if(!s.model){h=`<p>몬이 스스로 생각하려면 Gemma 4가 이 폰에 있어야 해요.<br>처음 한 번만 받으면 그 뒤로는 인터넷 없이 돌아가요.</p><p>크기 ${mb(s.need||2.59e9)} · 와이파이를 권해요</p>${s.ram&&s.ram<8?`<p>이 폰은 메모리가 ${s.ram}GB라 느리거나 안 될 수 있어요.</p>`:''}`;b='<button class="go" id="a1">받기</button><button class="tx" id="a2">받아 둔 파일 고르기</button>'}
 else{h=ready?`<p>몬들이 Gemma 4로 스스로 생각하고 있어요.</p><p>고른 일 ${AI.n}번${AI.ms?` · 한 번에 약 ${(AI.ms/1000).toFixed(1)}초`:''}</p>`:s.ai=='error'?'':'<p>Gemma 4를 깨우고 있어요. 처음에는 1분쯤 걸려요.</p>';b=`${s.ai=='error'?'<button class="go" id="a4">다시 깨우기</button>':''}<button class="tx" id="a5">${s.gpu?'그래픽칩 쓰는 중 · CPU로 바꾸기':'CPU 쓰는 중 · 그래픽칩으로 바꿔 보기'}</button>`}
 if(s.err)h+=`<p>${esc(ERR9[s.err]||'문제가 생겼어요.')} (${esc(s.err)})</p>`;
 page_(`<div class="card"><h2>생각</h2>${h}${b}<button class="tx" id="a0">닫기</button></div>`);const f=(i,g)=>{if($(i))on(i,g)};f('a0',()=>{AI.page=0;S.ai0=1;shut()});f('a1',()=>AI.app.download());f('a2',()=>AI.app.pick());f('a3',()=>AI.app.stop());f('a4',()=>AI.app.wake());f('a5',()=>AI.app.gpu(!s.gpu))};
const ERR9={STORAGE:'저장 공간이 모자라요. 3GB 넘게 비워 주세요.',NETWORK:'인터넷이 끊겼어요. 다시 받아 주세요.',FILE:'Gemma 4 파일이 아니에요. 이름이 .litertlm으로 끝나는 파일을 골라 주세요.',LOAD:'이 폰에서 Gemma 4를 깨우지 못했어요.',MEMORY:'메모리가 모자라요. 다른 앱을 닫고 다시 해 주세요.'};
window.gemmaState=s=>{const was=AI.st.ai;AI.st=s;AI.on=s.ai=='ready'?1:0;if(!AI.on&&was=='ready'){AI.cur=null;AI.q=[]}const p=$('page').className=='on'&&$('a0');if(AI.page&&p){const k=JSON.stringify([s.dl,s.model,s.ai,s.gpu,s.err]);if(k!=AI.pk||!s.dl)aiDraw();else{const u=$('page').querySelector('u'),t=$('page').querySelectorAll('.card p')[1];if(u)u.style.width=(s.got/s.total*100).toFixed(1)+'%';if(t)t.textContent=`${mb(s.got)} / ${mb(s.total)}`}AI.pk=k}};
const send9=()=>{const t=diary();if(AI.app)AI.app.share(t);else navigator.clipboard?.writeText(t).then(()=>{0},()=>{})};

if(AI.app){try{gemmaState(JSON.parse(AI.app.state()))}catch{}if(!AI.st.model&&!S.ai0)setTimeout(aiPage,1500)}
// the phone's back key closes what is open
window.goBack=()=>{if($('page').className=='on'){AI.page=0;shut();return true}if(sel||look){setLook(0);return true}if(bag){bag=0;tray();return true}if(wire){setWire(0);return true}return false};

// ==== 물음 나르기
const LOG9=[],rec_=r=>{r.t=sim.w.simTime;LOG9.push(r);if(LOG9.length>30000)LOG9.splice(0,5000)};
let gen_=0,auto=1,busy_=0,asking=null,halt='',feed=[];
// 서서 기다리는 몬의 물음이 먼저, 일하는 동안 미리 하는 물음은 일이 먼저 끝날 몬부터
const alive_=q=>q.a.alive!==false&&(!q.th||sim.live(q.a,q.th)),ahead_=q=>q.th&&q.a.pre===q.th,left_=q=>{const x=q.th?.act;return x?x.duration-x.elapsed:0},wait_=()=>sim.Q.filter(q=>alive_(q)&&!ahead_(q)).length+(asking&&alive_(asking)&&!ahead_(asking)?1:0);
const pump=async()=>{if(asking||halt||!GB.on)return;sim.Q=sim.Q.filter(alive_);if(!sim.Q.length)return;let q=sim.Q[0],b=1e9;for(const x of sim.Q){const s=ahead_(x)?10+left_(x):0;if(s<b){b=s;q=x}}sim.Q.splice(sim.Q.indexOf(q),1);asking=q;const g_=gen_;try{const pr=!!ahead_(q),r=await GB.pick(q);if(g_!=gen_)return;asking=null;rec_({k:'ask',a:q.a,x:q.qk,xe:q.q,s:q.state,sk:q.sk,o:q.ok_,oe:q.o,p:r.p,i:r.i,ms:Math.round(GB.last),pr});q.ok(r)}catch(e){if(g_!=gen_)return;asking=null;sim.Q.unshift(q);halt=String(e?.message||e);console.error(e);GB.on=0;APP.halt(halt)}pump()};
// ==== 시간, 움직임, 새 화면 글. 모양은 모두 처음 판의 것을 쓴다
const ANIM={quarry:'pick',pit:'shovel',grove:'chop',compost:'mix',field:'sow',glass:'sow',kiln:'fire',saw:'saw',stepf:'hammer',sand:'shovel',mine:'pick',smith:'hammer',glassw:'fire',partf:'hammer',bake:'mix',snack:'mix'};
const animOf=(act,a)=>{const s=act.option.v,f=s?.f!=null?sim.fac[s.f]:null;switch(act.kind){case'v_work':case'v_hire':return f?(ANIM[KD(f.k)]||'mix'):'gather';case'v_reap':return'reap';case'v_dig':return{stone:'pick',clay:'shovel',wood:'chop'}[s.g]||'gather';case'v_dine':return'rest';case'gather_node':return{stone:'pick',ore:'pick',copper:'pick',coal:'pick',clay:'shovel',silica:'shovel',wood:'chop'}[act.option.resource]||'gather';case'v_build':case'v_climb':case'v_fix':return'hammer';case'v_reclaim':return'shovel';case'sleep':return'sleep';case'experiment':return'hammer';case'fire':return'fire';case'v_buy':case'v_sell':case'v_trade':case'v_sell_to':case'v_loan':case'v_repay':return'pay';case'hunt':return'look';case'v_idle':return'look';default:return'rest'}};
let carryT=0,due=0;const pose=()=>{const cl=sim.w.simTime+due;S.T=clock=T0+cl*MS;for(const a of sim.E){const c=S.c[a.ch],act=sim.w.activities[a.activity];if(!act){if(c.st?.k!='think'){c.st={o:'do',k:'think',t0:S.T};c.act=null;c.at=sim.tk(a)}c.te=S.T+6e4;continue}if(c.act==act.id&&c.go==(act.elapsed<act.travel?1:0))continue;c.act=act.id;const mine=act.actor==a.id,go=mine&&act.elapsed<act.travel&&act.W?.length>1;c.go=act.elapsed<act.travel?1:0;const f=act.option.v?.f!=null?sim.fac[act.option.v.f]:null;
  if(go){const L=act.W,w=[0],rl=[0];let d=0;for(let i=1;i<L.length;i++){const p=wpos(cellOf(L[i-1])),q=wpos(cellOf(L[i]));d+=Math.hypot(p[0]-q[0],p[2]-q[2]);w.push(d);rl.push(0)}c.st={o:'go',to:L.at(-1),p:L,w,rl,t0:T0+act.start*MS};c.te=T0+(act.start+act.travel)*MS}
  else{c.at=sim.tk(a);const s=act.option.v,cell=f?.cell||(s?.r?`${s.n},${s.r[s.main||0][1]},${s.r[s.main||0][2]}`:{gather_node:{stone:'quarry',ore:'quarry',copper:'quarry',coal:'quarry',clay:'pit',silica:'lake'}[act.option.resource]||'grove',v_dig:{stone:'quarry',clay:'pit',water:'lake'}[s?.g]||'grove'}[act.kind]);const fc=cell&&!cell.includes(',')?ck(zp(cell).c):cell;c.st={o:s?.J?'build':'do',j:s?.J?.id,k:animOf(act,a),f:fc,t0:T0+(act.start+act.travel)*MS};c.te=T0+(act.start+act.duration)*MS}
  c.m.do=a.did||'';c.m.why=a.why||'';const ld={};if(rate<=20){let n=0;for(const g of SIM.GOODS.filter(g=>a.inventory[g]>=1).sort((p,q)=>a.inventory[q]-a.inventory[p]).slice(0,2)){const k=Math.min(2,Math.floor(a.inventory[g]));ld[g]=k;n+=k}}c.ld=ld}};
const collect=()=>{if(watch)return 0;let t=0;for(let n=1;n<S.b.length;n++){if(away(n))continue;const k=Math.floor(sim.banks[n]||0);if(k<1)continue;sim.banks[n]-=k;sim.outn+=k;t+=k;S.hn=(S.hn||0)+1;save();APP.heart(S.vi?.[n]||'',k,`${sim.o.id||''}${S.T}-${S.hn}`);vil(n).bank=Math.floor(sim.banks[n]);if(n==cur&&!hidden)burst(Math.min(6,Math.ceil(k/20)))}if(t){save();hud()}return t};
const books=()=>{for(const c of S.c)if(c.n>0){const a=sim.by[c.s],q=acc(c.n,c.s);q.w=Math.floor(a.w);q.d=Math.round(a.d);q.g={};const need=a.stuck=='돈'&&a.d+100>sim.o.cap&&a.w<30&&a.pj;c.m.ask=need?c.m.ask||{k:KD(a.pj.k.startsWith('skill')?'f:saw':a.pj.k),t:S.T}:null}for(let n=1;n<S.b.length;n++){vil(n).bank=Math.floor(sim.banks[n]||0);const e=S.e[n]={};for(const f of sim.fac)if(f.n==n&&f.pi!=null&&f.rev>=1)e[f.pi]=Math.round(f.rev)}S.z.till=Math.floor(sim.cash);const m=sim.m;S.z.stock={stone:m.stone,soil:m.clay,wood:m.wood,seed:m.seed,brick:m.brick,plank:m.plank,grain:m.grain,iron:m.iron,bread:m.bread}};
let bT=0,stop_=0,err_=0;const drive=(s,dt)=>{forceT=(sim.clock/1440+.8)%1*1;{const h=sim.clock/60;forceT=h>=6&&h<18?(h-6)/12*.5:h>=18&&h<22?.5+(h-18)/4*.14:h>=22?.64+(h-22)*.04:h<4?.72+h*.05:.92+(h-4)*.04}if(rate>200)forceT=.3;
 pump();const idle_=sim.E.filter(a=>!a.activity&&a.alive!==false).length,rt=watch?Math.min(S.rt||1,20):GB.on?(rate<1e4&&idle_?Math.min(rate,.4):rate):0;if(auto&&rt&&!watch){busy_+=(idle_/Math.max(1,sim.E.length)-busy_)*Math.min(1,dt*.5);rate=Math.max(.4,Math.min(20,rate*Math.exp((.2-busy_)*dt*.35)))}sim.lead=Math.max(60,Math.min(600,rate*12*(GB.n?GB.ms/GB.n/1000:1)));if(rt&&!err_){due+=Math.min(rt*1.5*dt,60);const e=performance.now()+(rate>=1e4?70:14);quiet=rate>200?1:0;const v0=sim.ver;try{while(due>=1&&performance.now()<e){sim.tick(1);due--;if(stop_&&sim.day>=stop_){setRate(1);break}}}catch(x){err_=1;console.error(x)}if(quiet&&sim.ver!=v0)dirty=1;if(due>1&&rate<1e4)due=Math.min(due,1);if(rate>=1e4)due=0;quiet=0}
 pose();talk_(s);if(s>bT){bT=s+(rate>200?1:.4);books();plead_();if(dirty){dirty=0;for(const n of[...live.keys()])if(n)drop(n)}clockSay()}};let dirty=0;
const RATES=[[0,'멈춤'],[-1,'알맞게'],[1,'천천히'],[10,'빠르게'],[80,'아주 빠르게']];
const setRate=v=>{auto=v==-1?1:0;rate=auto?Math.max(2,Math.min(6,rate||4)):v;stop_=v>=1e4?sim.day+30:0;for(const b of $('rt').children)b.setAttribute('aria-pressed',+b.dataset.r==v)};
let dev_=0;const dev=v=>{dev_=v?1:0;$('lk9').style.display=dev_?'':'none'};dev(0);
const clockSay=()=>{$('dy').textContent=`${sim.day}일째 ${Math.floor(sim.clock/60)}시${dev_&&GB.on?`, 물음 ${GB.n}개에 답함${GB.n?`, 하나에 ${(GB.ms/GB.n/1000).toFixed(1)}초`:', 첫 물음을 읽는 중'}${GB.soft?', 그래픽 카드가 아니라 CPU로 도는 중':''}`:''}`};
$('rt').innerHTML=RATES.map(r=>`<button data-r="${r[0]}">${r[1]}</button>`).join('');$('rt').onclick=e=>{const r=e.target.dataset.r;if(r!=null){setRate(+r);$('rt').className='';$('sp').setAttribute('aria-pressed',false)}};
$('sp').onclick=()=>{const o=$('rt').className!='on';if(o){if(wire)setWire(0);if(sel||look)setLook(0);bag=0;tray()}$('rt').className=o?'on':'';$('sp').setAttribute('aria-pressed',o)};for(const i of['bg','lk','mp'])$(i).addEventListener('click',()=>{$('rt').className='';$('sp').setAttribute('aria-pressed',false)});
// ---- 살림에서 여는 긴 글
const n0=x=>Math.round(x).toLocaleString('ko-KR'),n1=x=>(Math.round(x*10)/10).toLocaleString('ko-KR'),long_=(i,t,h)=>{tone(i);page_(`<div class="long"><h2>${t}</h2>${h}<button class="tx" id="p2">닫기</button></div>`);on('p2',shut)},rows=(H,L)=>`<table><tr>${H.map(h=>`<th>${h}</th>`).join('')}</tr>${L.map(r=>`<tr>${r.map(x=>`<td>${x}</td>`).join('')}</tr>`).join('')}</table>`;
const mkPage=()=>long_(9,'시장 표',`<p>많이 팔면 값이 내리고, 시간이 지나면 원래 값으로 돌아와요.</p>`+rows(['물건','지금 값','원래 값','남은 것'],SIM.SG.map(g=>{const p=sim.P[g],f=sim.fairP[g];return[SIM.I[g],n1(p)+(p>f*1.05?' 오름':p<f*.95?' 내림':''),n1(f),n0(sim.m[g])]})));
const facPage=()=>{const n=cur||1,t=sim.w.simTime,st=f=>{const w=sim.runs5(f);return f.job?(f.job.at<=t?'다 됨':`도는 중 ${Math.ceil((f.job.at-t)/60)}시간`):f.crop?`퇴비 ${f.crop.fert}/5`:w?(w=='망가짐'?w:w+' 없음'):SIM.V5[f.k].gw?'물 '+SIM.V5[f.k].gw+' 냄':SIM.V5[f.k].gp?'전기 '+SIM.V5[f.k].gp+' 냄':'비어 있음'};long_(3,'시설과 연결',`<p>${regN(n).n}에 남은 물 ${sim.spare5(n,'water')}, 남은 전기 ${sim.spare5(n,'wire')}</p>`+sim.E.filter(a=>a.n==n).map(a=>`<h3>${esc(a.observerName)}, 돈 ${n0(a.w)}</h3>${rows(['시설','상태','연결','지금','번 돈'],sim.own5(a).map(f=>[SIM.BY[f.k].n,Math.round(f.s),[f.on?.water?`수로 ${f.len.water}칸`:'',f.on?.wire?`전기선 ${f.len.wire}칸`:''].filter(x=>x).join(', ')||'없음',st(f),n0(f.rev||0)]))}`).join(''))};
const line_=L=>{const m=Math.max(1,...L.flatMap(l=>l[1])),n=Math.max(1,L[0][1].length-1);return`<svg class="gr" viewBox="0 0 320 96" role="img" aria-label="${L.map(l=>l[0]).join(', ')}"><path d="M0 92h320" opacity=".4"/>${L.map((l,k)=>`<polyline points="${l[1].map((v,i)=>`${(i/n*320).toFixed(1)},${(92-v/m*84).toFixed(1)}`).join(' ')}" stroke-width="${k?1.3:3}" ${k>1?'stroke-dasharray="5 5"':''}/>`).join('')}</svg><p class="sm">${L.map((l,k)=>`${['굵은 선','가는 선','끊어진 선'][k]} ${l[0]} ${n0(l[1].at(-1))}`).join(', ')}</p>`};
const prPage=()=>{const D=sim.days;long_(6,'문제 찾기',D.length<3?'<p>사흘이 지나면 돌아간 결과에서 문제를 찾아 보여 드려요.</p>':line_([['땅',D.map(d=>d.land)],['시설',D.map(d=>d.fac)]])+line_([['몬들의 돈',D.map(d=>d.R.reduce((a,b)=>a+b[0],0))],['은행',D.map(d=>d.bank)],['시장',D.map(d=>d.cash)]])+sim.diag().map((p,i)=>`<h3>${i+1}. ${esc(p.t)}</h3><p>${esc(p.num)}</p><p>까닭: ${esc(p.why)}</p><p>고칠 방법: ${esc(p.fix)}</p>`).join(''))};
const jrPage=()=>long_(2,'지난 일',sim.log.slice(-80).reverse().map(l=>`<p><span class="sm">${Math.floor((l[0]+360)/1440)+1}일 ${Math.floor((l[0]+360)%1440/60)}시</span> ${l[1]>=0?sim.w.entities[l[1]].observerName:''} ${esc(l[3])}</p>`).join('')||'<p>아직 없음</p>');
const pc_=x=>x>=.995?'100%':x<.005?'0%':Math.round(x*100)+'%',step_=x=>`<p class="sm">${x.s.map(esc).join('. ')}</p><p><b class="qq">${esc(x.q)}</b>${x.pre?' <span class="sm">앞일을 하는 동안 미리 고름</span>':''}</p>${x.o.length>1?`<div class="pk">${x.o.map((o,i)=>[...o,i]).sort((p,q)=>q[1]-p[1]).map(([t,p,i])=>`<div${i==x.i?' class="me"':''}><i style="width:${Math.max(1,p*100).toFixed(1)}%"></i><span>${esc(t)}</span><b>${pc_(p)}</b></div>`).join('')}</div>`:`<p>고를 것이 하나뿐: ${esc(x.o[0][0])}</p>`}`,when_=t=>`${Math.floor((t+360)/1440)+1}일 ${Math.floor((t+360)%1440/60)}시 ${Math.floor((t+360)%60)}분`;
const chain_=h=>`<h3>${when_(h.t)}</h3>${h.L.map(step_).join('<p class="dn">↓</p>')}${h.did?.length?`<p class="dn">↓</p><p><b class="qq">이어서 한 일</b></p><ol class="ds">${h.did.map(d=>`<li><span>${Math.floor((d[0]+360)%1440/60)}시 ${Math.floor((d[0]+360)%60)}분</span>${esc(d[1])}</li>`).join('')}</ol>`:''}`;
const thPage=c=>{const a=sim.by[c.s];long_(CAT[c.s],FR[c.s][0],`<p>${GB.testing?'순차 테스트에서 고른 행동입니다.':'막대는 Gemma 4가 선택지마다 준 확률이고, 가장 높은 것을 해요.'}</p>${(a.hist_||[]).map(chain_).join('')||'<p>아직 고른 것이 없어요.</p>'}`)};
const rulePage=()=>{const V=SIM.V5,m=o=>Object.entries(o).map(([g,n])=>SIM.I[g].replace(/\(.*/,'')+' '+n).join(', ');long_(1,'룰',`<h3>목표</h3><p>지금 가진 것에서 시작해 돈을 가장 많이 번다.</p><h3>하려면 있어야 하는 것</h3>${rows(['하려는 것','있어야 하는 것'],[['내 땅','빈 자리, 돌 2, 찰흙 1'],['시설 짓기','재료 (아래 표). 빈 땅이 없으면 땅부터 만듦'],['돈 빌리기','자기 돈(가진 돈에서 빚을 뺀 것)의 5배까지. 이자 하루 1.3%'],['수로 1칸','우물의 남은 물, 돌 2, 찰흙 1'],['전기선 1칸','풍차의 남은 전기, 나무 1, 철 1'],['밭 돌리기','수로, 씨앗 2, 퇴비 5번'],['공장 돌리기','전기선, 재료. 넣어 두면 혼자 돎'],['시설 쓰기','상태 20 이상. 하루 10씩 닳음'],['일하기','배부름, 목, 힘, 볼일 10 이상. 모자라면 캐기만, 두 배 걸림'],['사고팔기','씻기 10 이상'],['헐기','빈 땅이 없을 때. 재료 절반이 돌아오고, 그 땅엔 전보다 비싼 시설만']])}<h3>시설</h3>${rows(['시설','짓는 재료','이을 것','하루 남는 돈'],Object.keys(V).map(k=>[SIM.BY[k].n,m(V[k].mat)+(V[k].tool?', 돌 도구':''),[V[k].water?'물 '+V[k].water:'',V[k].wire?'전기 '+V[k].wire:'',V[k].opt?'전기 1 (이으면 혼자 돎)':''].filter(x=>x).join(', ')||'없음',V[k].net?n0(V[k].net):V[k].gw?'물 '+V[k].gw+' 냄':'전기 '+V[k].gp+' 냄']))}`)};
const LGK={all:'모두',talk:'대화',think:'속마음',me:'나에게',ev:'일어난 일',ask:'Gemma의 물음'};let lgK='all',lgM=-1,lgN=150;
const lgRow=r=>{const n=r.a?r.a.observerName:'';return r.k=='ask'?`<details class="lr ask"><summary><i>${when_(r.t)}</i><span>${esc(n)}: ${esc(r.x)}<br><b>${esc(r.o[r.i])}</b> ${pc_(r.p[r.i])}</span></summary><pre>${r.sk.map(esc).join('\n')}</pre>${r.o.map((o,i)=>[o,r.p[i],i]).sort((p,q)=>q[1]-p[1]).map(([o,p,i])=>`<p${i==r.i?' class="me"':''}>${pc_(p)} ${esc(o)}</p>`).join('')}<p>${(r.ms/1000).toFixed(1)}초 걸림${r.pr?', 일하는 동안 미리 물음':''}</p></details>`:`<div class="lr ${r.k}"><i>${when_(r.t)}</i><span>${esc(n)}${r.b?' → '+esc(r.b.observerName):r.k=='me'?' → 나':''}${n?': ':''}${esc(r.x)}</span></div>`};
const logPage=()=>{const L=LOG9.filter(r=>(lgK=='all'||r.k==lgK)&&(lgM<0||r.a?.i==lgM||r.b?.i==lgM));long_(2,'전체 기록',`<div class="lt">${Object.keys(LGK).map(k=>`<button data-k="${k}" aria-pressed="${k==lgK}">${LGK[k]}</button>`).join('')}</div><div class="lt"><button data-m="-1" aria-pressed="${lgM<0}">모든 몬</button>${sim.w.entities.map(a=>`<button data-m="${a.i}" aria-pressed="${a.i==lgM}">${esc(a.observerName)}</button>`).join('')}</div><button class="go" id="lsv">파일로 저장</button><p class="sm">${L.length.toLocaleString()}개. 새것이 위에 있어요. Gemma의 물음은 누르면 그때 상황과 확률이 모두 나와요.</p>${L.slice(-lgN).reverse().map(lgRow).join('')||'<p>아직 없음</p>'}${L.length>lgN?'<button class="tx" id="lmo">더 보기</button>':''}`);for(const b of $('page').querySelectorAll('.lt button'))b.onclick=()=>{if(b.dataset.k)lgK=b.dataset.k;else lgM=+b.dataset.m;lgN=150;logPage()};$('lsv').onclick=save_;if($('lmo'))$('lmo').onclick=()=>{const y=$('page').scrollTop;lgN+=300;logPage();$('page').scrollTop=y}};
const save_=()=>{const A=LOG9.filter(r=>r.k=='ask'),c=k=>Object.entries(k).sort((a,b)=>b[1]-a[1]).map(x=>x.join(' ')).join(', ')||'없음',ks={},pk_={};for(const f of sim.fac)if(f.own>=0)ks[SIM.BY[f.k].n]=(ks[SIM.BY[f.k].n]||0)+1;for(const r of A){const k=r.o[r.i].split(/[(:,.]/)[0].replace(/[\d.]+/g,'#').trim();pk_[k]=(pk_[k]||0)+1}
 const T_=['이어지는 공간 전체 기록',`${sim.day}일째 ${Math.floor(sim.clock/60)}시까지. 물음 ${A.length}개, 하나에 평균 ${A.length?(A.reduce((s,r)=>s+r.ms,0)/A.length/1000).toFixed(2):0}초. 그래픽 장치 ${GB.gpu||'모름'}. ${GB.thread?'따로 도는 쓰레드':'화면과 같은 쓰레드'}`,`룰: 새 시설 룰 (수로, 전기선, 유지비)`,'','[몬]',...sim.w.entities.map(a=>`${a.observerName}: 돈 ${n1(a.w)}, 빚 ${n1(a.d)}, 집 ${a.home!=null?SIM.BY[sim.fac[a.home].k].n:'없음'}, 배부름 ${Math.round(a.body.satiety)}, 시설 ${sim.own5(a).map(f=>SIM.BY[f.k].n+' 상태'+Math.round(f.s)+(sim.runs5(f)?'('+sim.runs5(f)+')':'')+(f.on?.water?' 수로':'')+(f.on?.wire?' 전기선':'')).join(', ')||'없음'}, 가진 것 ${SIM.SG.filter(g=>a.inventory[g]>=1).map(g=>SIM.I[g].replace(/\(.*/,'')+' '+Math.floor(a.inventory[g])).join(' ')||'없음'}`),'',`[시설] ${c(ks)}`,`[시장 돈] ${n1(sim.cash)}  [거래] 됨 ${sim.deal.ok}, 거절 ${sim.deal.no}, 자리 비움 ${sim.deal.gone}`,`[시간] ${c(Object.fromEntries(Object.entries(sim.st).map(([k,v])=>[k,Math.round(v)])))}`,`[어긋난 일] ${c(sim.fail)}`,`[막힘] ${c(sim.why)}`,`[Gemma가 고른 것] ${c(pk_)}`,'','[기록]',...LOG9.map(r=>{const h=`${when_(r.t)} ${r.a?r.a.observerName:''}${r.b?' → '+r.b.observerName:''}`;return r.k=='ask'?`${h} | 물음${r.pr?' (미리)':''} ${r.ms}ms: ${r.x} (${r.xe})\n${r.s.split('\n').slice(1).map(x=>'      '+x).join('\n')}\n${r.o.map((o,i)=>`   ${i==r.i?'▶':' '} ${pc_(r.p[i])} ${o}`).join('\n')}`:`${h} | ${LGK[r.k]}: ${r.x}`})].join('\n');
 APP.share(`마을 기록 ${sim.day}일.txt`,T_)};
const nowPage=()=>long_(4,'고르는 모습',`<p>물음 ${GB.n}개에 답함. 물음 하나에 평균 ${GB.n?(GB.ms/GB.n/1000).toFixed(2):'0'}초${GB.gpu?`. 그래픽 장치 ${esc(GB.gpu)}. ${GB.thread?"따로 도는 쓰레드에서 고름":"화면과 같은 쓰레드에서 고름"}`:''}</p>`+(()=>{const o=[];for(const a of sim.E)for(const h of a.hist_||[])o.push([a,h]);return o.sort((p,q)=>q[1].t-p[1].t).slice(0,12).map(([a,h])=>`<h3 class="who">${esc(a.observerName)}</h3>${chain_(h)}`).join('')||'<p>아직 고른 것이 없어요.</p>'})());
const ruPage=()=>long_(7,'알아 두기',`<p>${GB.testing?'순차 테스트 중에는 몬마다 가능한 선택지를 돌아가며 실행해요.':'몬이 하는 일은 Gemma가 골라요.'} 지금 상황 표와 할 수 있는 일 전부를 적어 주면 하나를 골라요. 우리 쪽 코드는 할 수 없는 것을 빼고 값과 시간을 적을 뿐, 점수를 매기지 않아요.</p><p>선택지가 많으면 먼저 묶음을 고르고, 그 안에서 다시 골라요.</p><p>몬이 일하는 동안 다음 할 일을 미리 골라 둬요. 답을 기다리는 몬이 있으면 시계가 느려져요.</p><p>자연에서 캐면 그 자리는 흔적만 남고, 종류마다 7~40일이 지나야 다시 자라요.</p><p>시설을 고르면 돈 빌리기, 땅 만들기, 재료 사기, 짓기, 수로와 전기선 잇기까지 이어서 해요. 자기 돈의 5배까지 빌릴 수 있어요. 마을에 땅이 다 차면 싼 시설을 헐고 더 비싼 시설을 지어요.</p><p>밭과 빵집과 온실은 우물에서 수로를, 공장은 풍차에서 전기선을 이어야 돌아가요.</p><p>Gemma가 멈추면 마을도 멈춰요.</p><p>마을은 저절로 저장되고, 다음에 이어서 해요. 앱이 열려 있는 동안 몬들이 살아요.</p><p>세금이 200 모일 때마다 하트 1개가 돼요.</p><p class="sm">ORIGIN CIVILIZATION, Jacques Gariepy, MIT License. three.js, MIT License. LiteRT-LM, Apache License 2.0. Gemma 4 모델은 Gemma 이용 조건을 따라요.</p>`);
$('lk9').innerHTML='<button id="l0">전체 기록</button><button id="l6">고르는 모습</button><button id="l7">룰</button><button id="l1">문제 찾기</button><button id="l2">시장 표</button><button id="l3">시설과 연결</button><button id="l5">알아 두기</button>';$('l1').onclick=prPage;$('l6').onclick=nowPage;$('l0').onclick=()=>{lgN=150;logPage()};$('l7').onclick=rulePage;$('l2').onclick=mkPage;$('l3').onclick=facPage;$('l5').onclick=ruPage;$('th').onclick=()=>sel&&sim.by[sel.s]&&thPage(sel);
window.sim=sim;window.G9={models:()=>{const K=Object.keys(IT).filter(k=>k.startsWith('o_')||k.startsWith('p_'));sc.children.forEach(o=>{if(o.isGroup)o.visible=false});const g=new T.Group();K.forEach((k,i)=>{const x=(i%7-3),y=Math.floor(i/7)-2.6,m=mesh(()=>{box(0,-.2,0,2,.2,2,P.cr);if(k[0]=='p'){off.makeScale(1.8,1.8,1.8);off.setPosition(.9,0,.9)}IT[k].b(3);off.identity()});const v=new T.Vector3().addScaledVector(right,x*3.6).addScaledVector(upv,-y*3.7+1);m.position.copy(v);g.add(m)});sc.add(g);cam.left=-14;cam.right=14;cam.top=14;cam.bottom=-14;cam.position.set(90,90,90);cam.lookAt(0,0,0);cam.updateProjectionMatrix();rn.setAnimationLoop(null);$('name').style.display=$('bar').style.display=$('ov').style.display=$('lb').style.display='none';rn.render(sc,cam);return K},S:()=>S,GB,q:()=>[asking,sim.Q.length,halt],go:x=>{goal=null;V=0;X=x},open:open_,send:(s,n)=>send(S.c[s],n),view:s=>view(S.c[s]),look:()=>setLook(1),skip:d=>{quiet=1;const e=sim.day+d;while(sim.day<e)sim.tick(1);quiet=0;for(const n of[...live.keys()])drop(n);books();say()},wire:()=>setWire(1),y:v=>{Y=v;hand=lastT+1e4},pages:{prPage,mkPage,facPage,nowPage,rulePage,logPage,save:save_,rec:LOG9,thPage:s=>thPage(S.c[s])},rate:setRate};
setRate(-1);

// ---- 말풍선. 속말은 구름, 몬끼리 하는 말은 흰 풍선, 나에게 하는 말은 노란 풍선
// 속마음, 몬끼리 하는 말, 나에게 하는 말은 모두 그 몬 머리 위에 2초만 떴다가 사라진다
const HB=$('ht'),hats=new Map(),hat=(s,x,t)=>{const o=hats.get(s);if(!o&&t=='me'&&[...hats.values()].some(h=>h.e.className=='me'))return;if(o){const q=o.q;if(t=='think'){const i=q.findIndex(z=>z[1]=='think');if(i>=0)q.splice(i,1)}q.push([x,t]);while(q.length>3)q.shift();return}const e=document.createElement('p');e.className=t;e.textContent=x;e.style.visibility='hidden';HB.append(e);hats.set(s,{e,t:performance.now(),q:[]})};
const hats_=()=>{const no=sel||look||wire,used=[],now=performance.now();for(const[s,h]of hats){const old=now-h.t;if(old>2300){h.e.remove();hats.delete(s);if(h.q.length){const[z,...r]=h.q;hat(s,...z);const n=hats.get(s);if(n)n.q=r}continue}const q=AC.get(s),c=S.c[s];if(no||!q?.p||!q.g.visible||c.n<1){h.e.style.visibility='hidden';continue}let[x,y]=pj(new T.Vector3(q.p[0],q.p[1]+2,q.p[2]));if(x<0||x>W||y<70||y>H-90){h.e.style.visibility='hidden';continue}const w=h.e.offsetWidth,t=h.e.offsetHeight+16;const X=Math.max(8,Math.min(W-w-8,x-w/2));y-=t;for(let i=0;i<6;i++){const u=used.find(u=>X<u[0]+u[2]+4&&X+w+4>u[0]&&y<u[1]+u[3]&&y+t>u[1]);if(!u)break;y=u[1]-t}used.push([X,y,w,t]);h.e.style.transform=`translate(${X.toFixed(1)}px,${y.toFixed(1)}px)`;h.e.style.setProperty('--x',(x-X).toFixed(1)+'px');h.e.style.opacity=old>2000?(2300-old)/300:Math.min(1,old/150);h.e.style.visibility=''}};
sim.tell=(t,a,b,x)=>{if(!x)return;x=x.replace(/ ?[(][^)]*[)]/g,'');rec_({k:t=='reply'?'talk':t,a,b,x});hat(a.ch,x,t)};
const talk_=()=>hats_();
// 나에게: 도움이 필요하거나 큰일을 해냈을 때
{const say0=sim.say.bind(sim);sim.say=function(a,t,k){const n=sim.log.length;say0(a,t,k);if(sim.log.length==n)return;rec_({k:'ev',a,x:t});if(!a)return;const m=k=='지음'&&/^(.*) 다 지음$/.exec(t);let x='';if(m){const h=a.home!=null&&sim.w.simTime/1440==a.homeDay;x=h?`${m[1]}, 제가 살 집이 생겼어요!`:`${m[1]} 다 지었어요. 보러 오세요`}else if(k=='고장')x=t.replace(/닳아서 멈춤$/,'닳아서 멈췄어요');else if(k=='배움')x=t.replace(/배움$/,'배웠어요');else if(k=='은행'&&/남은 빚 0원/.test(t))x='은행 빚을 다 갚았어요';if(x)sim.tell('me',a,null,x)}}
const asked_=new Map();const plead_=()=>{for(const a of sim.E){const c=S.c[a.ch],k=c.m.ask?'돈':a.body.satiety<12&&a.w<4?'밥':'';if(k&&asked_.get(a.ch)!=k)sim.tell('me',a,null,k=='돈'?`${SIM.BY[a.pj?.k]?.n||'하던 일'}에 쓸 돈이 없어요. 저를 눌러 빌려주실래요?`:'배가 너무 고픈데 돈이 없어요');asked_.set(a.ch,k)}for(let n=1;n<S.b.length;n++)if(S.up?.[n]&&!asked_.get('v'+n)){const a=sim.E.find(a=>a.n==n);if(a){asked_.set('v'+n,1);sim.tell('me',a,null,'이 마을은 더 지을 땅이 없어요. 새 마을을 열어 주세요')}}};
// ---- 앱과 잇는 곳. 앱이 마을(수업), 몬, 넓어진 땅을 알려 주면 아직 없는 것만 더한다. 같은 것을 여러 번 알려 줘도 한 번만 생긴다
const grow3=n=>{let k=0;for(let i=0;i<3;i++){const O=W0.options(n).filter(o=>o.k==(i?'floor':'climb')),F=O.length?O:W0.options(n).filter(o=>o.k=='floor'||o.k=='climb');for(let t=0;t<12&&F.length;t++){const o=F.splice(Math.floor(Math.random()*F.length),1)[0],r=o.f(o.s);if(!sim.safe(n,r))continue;for(const p of r)W0.add(n,p);k++;break}}sim.bump();return k};
// 이 세계에 있어야 할 마을과 몬을 모두 받는다. 빠진 마을은 감추고, 빠진 몬은 내보낸다. 내보낸 몬도 가진 돈과 배운 것은 남아 돌아오면 이어진다
let said_=null;const out_=id=>{const k=S.ak[id],c=S.c[k];if(c&&c.n!=-2){arrive(c,-1);if(AC.has(c.s))gone_(AC.get(c.s));if(sel==c)view(null);c.n=-2}delete S.am[id];delete S.ak[id];delete S.mk[k]};
const sync=t=>{const d=typeof t=='string'?JSON.parse(t):t;said_=d;S.vi||=[];S.vn||=[];S.am||={};S.ak||={};S.al||={};S.mk||={};S.off||={};S.tr||={};let ch=0;for(const m of d.mons)if(m.trait>=0&&S.tr[m.kind]!==m.trait){S.tr[m.kind]=m.trait;const a=sim.by[m.kind];if(a)a.good=m.trait}
 for(const v of d.villages){let n=S.vi.indexOf(v.id);if(n<1){S.b.push(1);settle();n=last();S.vi[n]=v.id;sim.bump();ch=1}if(S.vn[n]!=v.name){S.vn[n]=v.name;ch=1}if(S.off[n]){delete S.off[n];ch=1}}
 const here_=new Set(d.villages.map(v=>v.id)),ids=new Map(d.mons.map(m=>[m.id,m]));
 for(const m of d.mons)if(S.am[m.id])S.ak[m.id]??=m.kind;
 for(const id of Object.keys(S.ak))if(ids.get(id)?.kind!==S.ak[id]){out_(id);ch=1}
 for(let n=1;n<S.b.length;n++)if(S.vi[n]&&!here_.has(S.vi[n])&&!S.off[n]){S.off[n]=1;ch=1}
 for(const m of d.mons){const n=S.vi.indexOf(m.village),c=S.c[m.kind];if(n<1||!c)continue;if(S.am[m.id]){if(c.n>0&&S.off[c.n]){arrive(c,n);ch=1}continue}if(c.n!=-2)continue;S.am[m.id]=1;S.ak[m.id]=m.kind;if(m.key)S.mk[m.kind]=m.key;c.n=-1;arrive(c,n);c.joy=1;ch=1}
 for(const l of d.lands){if(S.al[l.id])continue;const n=S.vi.indexOf(l.village);if(n<1)continue;S.al[l.id]=1;grow3(n);ch=1}
 if(S.h!=d.hearts){S.h=d.hearts;hud()}if(ch){marks();tray();say();save()}return ch};
// 마을 하나를 친구와 함께하는 세계로 떼어 낸다. 지금 세계의 저장본을 그대로 쓰고, 다른 마을의 이름은 지운다
const fork=(id,to)=>{const n=S.vi.indexOf(id);if(n<1)return'';const vi=S.vi,vn=S.vn;S.vi=vi.map((v,i)=>i==n?to:v&&'x'+i);S.vn=vn.map((v,i)=>i==n?v:'');const mk=S.mk;S.mk={};try{return snap()}finally{S.vi=vi;S.vn=vn;S.mk=mk}};
// 두뇌를 멈출 때 답을 기다리던 물음은 줄 맨 앞에 되돌려, 다시 켜면 새로 묻는다
const drop_=()=>{if(!asking)return;gen_++;sim.Q.unshift(asking);asking=null};
// 다른 폰이 올린 저장본으로 갈아 끼운다. 보던 자리는 그대로 둔다
const swap=t=>{drop_();gen_++;busy_=0;if(sel||look){look=0;$('look').className='';view(null)}for(const a of[...AC.values()])gone_(a);for(const n of[...live.keys()])drop(n);for(const q of hats.values())q.e.remove();hats.clear();LOG9.length=0;asked_.clear();due=0;err_=0;revive(t);if(said_)sync(said_);X=Math.min(X,last());if(away(Math.round(X)))X=near_(Math.round(X));cur=-1;dirty=1;hud();marks();tray();return 1};
// ==== 내 세계: 마을을 모두 한 화면에 놓는다. 지은 곳은 색, 지을 곳은 흰 선, 가운데에서 마을로 가는 일곱 칸이 지금 미션이다
let mode_='';
const all_={on:0,rows:[],g:new T.Group(),key:'',page:0,px:0,hit:[],lb:[],blink:[],mon:[],t:0,pages:1};
const sc2=new T.Scene(),sun2=new T.DirectionalLight('#fff',Math.PI),cam2=new T.OrthographicCamera(-1,1,1,-1,1,400);sun2.position.set(-22,61,26);sun2.shadow.mapSize.set(2048,2048);Object.assign(sun2.shadow.camera,{left:-26,right:26,top:26,bottom:-26,near:1,far:170});sun2.shadow.bias=-.0008;sun2.shadow.normalBias=.04;sun2.shadow.radius=3;
{const k=new T.Mesh(skyM.geometry,skyM.material);k.frustumCulled=false;k.renderOrder=-9;sc2.add(k,sun2,sun2.target,all_.g)}
// 마지막 자리는 언제나 새 마을 자리(오른쪽 아래)다
const SIX=[[.25,.175],[.75,.19],[.15,.435],[.85,.45],[.26,.69],[.74,.70]],SLOT=(n,add)=>n<2?(add?[[.5,.655]]:[[.5,.25]]):n<3?[[.30,.215],[.72,.69]]:n<4?[[.26,.21],[.75,.235],[.72,.70]]:n<5?[[.26,.21],[.75,.235],[.25,.675],[.74,.70]]:n<6&&add?[SIX[0],SIX[1],SIX[2],SIX[3],SIX[5]]:SIX;
const OV=28,at2=(a,b)=>new T.Vector3().addScaledVector(right,a).addScaledVector(upv,b);
const seen_=(L,f)=>{let a0=1e9,a1=-1e9,b0=1e9,b1=-1e9;for(const p of L){const c=p.c,v=new T.Vector3(c.x*CELL,(c.h||0)*LV,c.z*CELL),a=v.dot(right),b=v.dot(upv);a0=Math.min(a0,a-1.42);a1=Math.max(a1,a+1.42);b0=Math.min(b0,b-1.6);b1=Math.max(b1,b+.8+(p.k=='roof'?(p.j+1)*1.15+.7:p.k=='tower'?(p.j+1)*1.15:p.k=='floor'||p.k=='stair'?0:1))}return[a0,a1,b0,b1]};
// 높이 자란 마을은 아래쪽을 크게 보여 준다. 다 넣으면 실처럼 가늘어진다
const foot_=L=>{const m=Math.min(...L.map(p=>p.c.h||0));return L.filter(p=>(p.c.h||0)<=m+4)};
const rows_=()=>all_.rows.map((r,i)=>{const n=S.vi?.indexOf(r.id)??-1,k=n>0?n:1+(r.id.split('').reduce((a,c)=>a*31+c.charCodeAt(0)|0,7)>>>0)%7;return{...r,n,k,L:n>0?foot_(plan(n).L.slice(0,S.b[n])):seed(k).L.slice(0,Math.max(4,Math.min(40,r.size||6))),live:n>0}});
const allKey=()=>[W,H,all_.rows.map(r=>r.id+r.name+r.sub+r.steps+r.wait+(S.vi?.indexOf(r.id)>0?S.b[S.vi.indexOf(r.id)]+':'+S.c.filter(c=>c.n===S.vi.indexOf(r.id)).map(c=>c.s).join(','):0)).join()].join('|');
const allBuild=()=>{all_.key=allKey();wipe(all_.g);all_.g.clear();for(const q of all_.lb)q.b.remove();all_.lb=[];all_.pk=new Set();all_.hit=[];all_.blink=[];all_.mon=[];
 const vw=OV*W/H,R=[...rows_(),{add:1,k:0,L:[],n:0,name:'용돈미션 만들기',steps:all_.rows.length?0:-1,done:1}],per=6;all_.pages=Math.max(1,Math.ceil(R.length/per));all_.page=Math.min(all_.page,all_.pages-1);
 const to=(x,y,pg)=>[(x-.5+pg)*vw,(.5-y)*OV],one2={value:1};
 const island=(L,g,n,x,y,pg,wF,hF,ghost)=>{const[a0,a1,b0,b1]=seen_(L.concat(ghost||[])),k=Math.min(wF*vw/(a1-a0),hF*OV/(b1-b0),.62),[A,B]=to(x,y,pg),G=new T.Group(),p=at2(A-(a0+a1)/2*k,B-(b0+b1)/2*k),base={value:p.y,sz:{value:k},k:n%8};all_.pk.add(n%8);G.position.copy(p);G.scale.setScalar(k);if(L.length)G.add(mesh(()=>L.forEach(q=>cast(q,g,n)),one2,base,zero));
  for(const q of L){const sp=spins(q,g);if(sp){const m=mesh(sp.f,one2,base,zero);m.position.set(...sp.p);m.userData=sp;G.add(m);all_.mon.push({m,spin:sp})}}
  if(ghost?.length){const o=[];ghost.forEach(q=>wires(q,o));const e=new T.BufferGeometry();e.setAttribute('position',new T.Float32BufferAttribute(o,3));const m=new T.LineSegments(e,new T.LineBasicMaterial({color:'#ffffff',transparent:true,opacity:.75,depthTest:false}));m.renderOrder=7;m.frustumCulled=false;G.add(m)}
  all_.g.add(G);return{G,k,A,B,w:(a1-a0)*k,h:(b1-b0)*k}};
 for(let pg=0;pg<all_.pages;pg++){const V=R.slice(pg*per,pg*per+per),add=!!V.at(-1)?.add,sl=SLOT(V.length,add),many=V.length>4,cy=V.length<2?(add?.335:.56):.45,cw=V.length<2?.62:many?.3:.4,C=island(center().L,CEN,0,.5,cy,pg,cw,.3);
  const name=(h,A,B,id,cl)=>{const b=document.createElement('button');b.className='v9 '+(cl||'');b.innerHTML=h;b.onclick=()=>{if(performance.now()-all_.moved>250)id==null?APP.open():APP.pick(id)};$('all').append(b);all_.lb.push({b,A,B})};all_.moved??=-1e9;
  V.forEach((r,i)=>{const[x,y]=sl[i],px=H/OV,ghost=r.add?center().L.filter(q=>q.k=='floor'||q.k=='tower'||q.k=='roof'):seed(r.k).L.slice(1).filter(q=>{const c=q.c;return!r.L.some(p=>p.c.x==c.x&&p.c.z==c.z)}).slice(0,10),
    I=r.add?island([],CEN,0,x,y,pg,V.length<2?.6:many?.32:.42,V.length<2?.22:.17,ghost):island(r.L,r.live?plan(r.n).g:REG[r.k%8],r.live?r.n:r.k,x,y,pg,V.length<2?.66:many?(i==2||i==3?.23:.29):.4,V.length<2?.27:many?.125:.17,ghost);
   if(r.add){all_.hit.push({id:null,A:I.A,B:I.B,w:I.w+1.4,h:I.h+3});name(`<i class="pl"></i><b style="margin-top:${Math.max(6,I.h/2*px-26).toFixed(0)}px">${r.name}</b>`,I.A,I.B+32/px,null,'add')}
   else{all_.hit.push({id:r.id,A:I.A,B:I.B,w:I.w+1.4,h:I.h+2.4});name(`<b>${esc(r.name)}</b>${r.sub?`<span>${esc(r.sub)}</span>`:''}`,I.A,I.B-I.h/2-.35,r.id,'t')}
   if(r.live)S.c.filter(c=>c.n==r.n).slice(0,4).forEach((c,j,group)=>{const fl=r.L.filter(p=>p.k=='floor'&&p.c.t=='f'),p=fl[(j*7+c.s*3)%fl.length];if(!p)return;const m=mesh(FR[c.s][3],one2,{value:I.G.position.y,sz:{value:I.k},k:r.n%8},zero);m.userData.o={fl:j%2};const fan=fl.length<group.length?(j-(group.length-1)*.5)*1.51:0;m.position.set(p.c.x*CELL+fan,p.c.h*LV,p.c.z*CELL-fan);if(fl.length<group.length){
     const step=mesh(()=>{box(0,-.24,0,1.73,.24,1.73,P.cr);box(0,-.34,0,1.66,.10,1.66,P.co)},one2,{value:I.G.position.y,sz:{value:I.k},k:r.n%8})
     step.position.copy(m.position);step.position.y-=.015;I.G.add(step)
     m.material.depthFunc=T.AlwaysDepth;m.material.depthWrite=true;m.material.transparent=true;m.renderOrder=8
    }
    m.scale.setScalar(fl.length<group.length?1.05:1.36);m.rotation.y=.78;I.G.add(m);all_.mon.push({m,y:p.c.h*LV,i:j*1.7+c.s})});
   if(r.steps>=0){const dx=I.A-C.A,dy=I.B-C.B,d=Math.hypot(dx,dy),ux=dx/d,uy=dy/d,edge=(w,h)=>Math.min(w/2/Math.max(.001,Math.abs(ux)),h/2/Math.max(.001,Math.abs(uy))),lab=dy>0?1.9:0,s0=edge(C.w*.8,C.h*.8)*.86+(dy<0?.5:.1),s1=d-edge(I.w*.8,I.h*.9)*.8-lab-.2,gap=Math.max(.46,(s1-s0)/7),st=Math.min(1,gap/1.05);
    for(let q=0;q<7;q++){const t=s0+gap*(q+.5),p=at2(C.A+ux*t,C.B+uy*t).add(new T.Vector3(14,14,14).multiplyScalar(.6)),on=q<r.steps,now=q==r.steps&&!r.done&&!r.wait;if(on){const m=mesh(()=>{box(0,-.34,0,.84,.34,.84,'#fff0d2');box(0,0,0,.62,.05,.62,'#f7c83c')},one2,{value:p.y-2},zero);m.position.copy(p);m.scale.setScalar(st);all_.g.add(m)}
     const e=new T.LineSegments(new T.EdgesGeometry(new T.BoxGeometry(.84,.34,.84)),new T.LineBasicMaterial({color:'#ffffff',transparent:true,opacity:on?.0:r.wait?.45:.95,depthTest:false}));e.position.copy(p).add(new T.Vector3(0,-.17*st,0));e.scale.setScalar(st);e.renderOrder=8;all_.g.add(e);if(now)all_.blink.push({m:e,y:e.position.y})}}})}
 all_.g.traverse(o=>{o.frustumCulled=false})};
const allFrame=(s,dt)=>{if(s>all_.t){all_.t=s+1.5;if(allKey()!=all_.key)allBuild()}const vw=OV*W/H,tx=all_.page*vw+(all_.dx||0);all_.px+=(tx-all_.px)*(calm.matches?1:1-Math.exp(-dt*9));
 const c=at2(all_.px,0);cam2.left=-vw/2;cam2.right=vw/2;cam2.top=OV/2;cam2.bottom=-OV/2;cam2.position.copy(c).add(new T.Vector3(110,110,110));cam2.lookAt(c);cam2.updateProjectionMatrix();cam2.updateMatrixWorld();sun2.target.position.copy(c);sun2.position.copy(c).add(new T.Vector3(-22,61,26));
 U.sx.value=all_.px/OV;for(const[u,k]of[['sa','a'],['sb','b'],['sc','c'],['sh','s']])U[u].value.set(SKY[0][k]);{/* 첫 화면은 밤에도 밝다 */const f0=forceT;forceT=.3;sky_(0,dt,s);forceT=f0}
 if(!calm.matches)for(const q of all_.mon)if(q.spin)q.m.rotation[q.spin.ax]=s*q.spin.v;else{q.m.position.y=q.y+Math.abs(Math.sin(s*2.2+q.i))*.12;if(q.m.userData.fig)puppet(q.m,q.m.parent,.78+Math.sin(s*.35+q.i)*.9,Math.sin(s*2.2+q.i)*.05,q.m.userData.o);else q.m.rotation.y=.78+Math.sin(s*.7+q.i)*.6}
 for(const q of all_.blink){q.m.material.opacity=.45+.55*Math.abs(Math.sin(s*2.4));if(q.y!=null)q.m.position.y=q.y+Math.abs(Math.sin(s*2.4))*.22}
 for(const q of all_.lb){const v=at2(q.A,q.B).project(cam2),x=(v.x+1)*W/2,y=(1-v.y)*H/2;q.b.style.transform=`translate(${x-q.b.offsetWidth/2}px,${y}px)`}
 if(GB.on&&(!GB.n||GB.last>900)&&(fr_=(fr_+1)%4)&&!all_.drag)return;
 if(!all_.far){
  all_.far=[0,2].map((k,i)=>{
   const m=mesh(()=>landscape(k,i*2),one,{value:0,k,scenery:1},{value:.79+i*.07})
   sc2.add(m);return m
  })
 }
 all_.far.forEach((m,i)=>m.position.copy(c).addScaledVector(DV,-42-i*19).addScaledVector(right,-all_.px*(.29-i*.14)))
 lens(sc2,cam2,vw,OV,399,0,12,61,0)};
{const where=e=>{const vw=OV*W/H;return[(e.clientX/W-.5)*vw+all_.px,(.5-e.clientY/H)*OV]},stop=e=>{e.stopImmediatePropagation()};
 document.addEventListener('pointerdown',e=>{if(!all_.on||e.target!=el)return;stop(e);all_.drag={x:e.clientX,m:0,t:e.timeStamp}},true);
 document.addEventListener('pointermove',e=>{if(!all_.on||!all_.drag)return;stop(e);const d=e.clientX-all_.drag.x;all_.drag.m=Math.max(all_.drag.m,Math.abs(d));if(all_.pages>1)all_.dx=-d/W*OV*W/H},true);
 for(const k of['pointerup','pointercancel'])document.addEventListener(k,e=>{if(!all_.on||!all_.drag)return;stop(e);const d=e.clientX-all_.drag.x,m=all_.drag.m;all_.drag=null;all_.dx=0;if(all_.pages>1&&Math.abs(d)>W*.16){all_.page=Math.max(0,Math.min(all_.pages-1,all_.page-Math.sign(d)));all_.moved=performance.now();return}if(m<12&&k=='pointerup'){const[a,b]=where(e);let q=null,z=1e9;for(const h of all_.hit){const x=Math.abs(a-h.A)/(h.w/2),y=Math.abs(b-h.B)/(h.h/2),D=Math.max(x,y);if(D<1.15&&D<z){z=D;q=h}}if(q)q.id==null?APP.open():APP.pick(q.id)}},true);
 document.addEventListener('wheel',e=>{if(all_.on)stop(e)},{capture:true,passive:true})}
// v: all(내 세계), full(마을 하나), mini(수업 중에 보이는 작은 마을)
const screen_=(v,rows,top)=>{const was=all_.on;mode_=v;all_.on=v=='all'?1:0;document.body.className=v;document.documentElement.style.setProperty('--st',(top||0)+'px');if(rows)all_.rows=typeof rows=='string'?JSON.parse(rows):rows;if(all_.on){shut();if(sel||look){look=0;$('look').className='';view(null)}if(bag){bag=0;tray()}$('rt').className='';all_.t=0;if(!was)all_.key=''}else if(was){wipe(all_.g);all_.g.clear();for(const q of all_.lb)q.b.remove();all_.lb=[];cur=-1}if(v=='mini'){zoom=1.8;shut();if(sel||look){look=0;$('look').className='';view(null)}}else zoom=1;size();dirty=1};
const VID=n=>S.vi?.[n]||'';let lastB=0;
const hide=v=>{hidden=v?1:0;if(hidden){rn.setAnimationLoop(null);save()}else{lastT=performance.now()/1000;dirty=1;rn.setAnimationLoop(turn9)}};
// 다른 화면을 보는 동안에는 그리지 않고 시간만 보낸다
const beat=()=>{const s=performance.now()/1000,dt=Math.min(1,s-lastB||.5);lastB=s;if(!hidden)return;for(const q of hats.values())q.e.remove();hats.clear();drive(s,dt);if(performance.now()-savedAt>3e4)save()};
const news=n=>{const E=sim.E.filter(a=>a.n==n),own=sim.fac.filter(f=>f.n==n&&f.own>=0&&SIM.V5[f.k]),k={};for(const f of own)k[SIM.BY[f.k].n]=(k[SIM.BY[f.k].n]||0)+1;return{day:sim.day,mons:E.length,places:Object.entries(k).map(x=>x.join(' ')).join(', '),tax:Math.floor(sim.banks[n]||0),doing:E.slice(0,3).map(a=>`${a.observerName}: ${a.did||'둘러보는 중'}`)}};
$('meet').onclick=()=>{if(sel&&S.mk?.[sel.s])APP.meet(S.mk[sel.s])};
Object.assign(window.G9,{pics,FR,collect,purse:taxes_,dev,sync,hide,beat,save:()=>save(),at:id=>{const n=S.vi?.indexOf(id)??-1;if(n>0){if(wire)setWire(0);shut();goal=null;X=n;cur=-1}},fork,swap,watch:v=>{watch=v?1:0;drop_();if(v){GB.on=0;halt=''}},cur:()=>VID(Math.max(0,Math.round(X))),news:id=>{const n=S.vi?.indexOf(id)??-1;return n>0?news(n):null},
 screen:screen_,panel:k=>{const b={mons:'bg',books:'lk',fast:'sp'}[k];if(b)$(b).click()},
 brain:(on,why,testing=false)=>{if(!on||!!GB.testing!==testing)drop_();GB.testing=testing;halt=on?'':why||'';GB.on=on?1:0;if(on)pump()},snap,revive,grow3,books,shutAll:()=>{if($('page').className){shut();return 1}if(sel||look){look=0;$('look').className='';view(null);return 1}if(wire){setWire(0);return 1}return 0}});
setInterval(()=>{if(!hidden&&performance.now()-savedAt>3e4)save()},5e3);
APP.ready();
