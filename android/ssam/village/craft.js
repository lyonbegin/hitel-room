// Geometry for the eight villages. All dimensions are in the engine's world units.
const dyes=[
 // deck, lining, accent, ornament, shadow, foliage, secondary, light
 'ffe5b7 f4af83 e87665 f9c05e 75516a 65b2a1 82c9c5 fff5da',
 'ffc4ab cc7491 bc456e fdd38a 62365e 83a876 9972bb ffe9cd',
 'ffda95 c7874e ab5234 86af83 654032 528262 479692 fff2bf',
 'edfaff 9acbec 5ea3dd a4f1f1 475789 77aabb b494e1 fffff7',
 'f8e2c8 c0b2ac 254b8b ffb64e 172c56 4b849b 4e6db1 fff6de',
 'acd2bb b96645 b3392f e3a054 4a4144 61967c 38848a efe4c6',
 'ffceb4 e89b91 f2685e ffd153 754164 7cca91 67b8bb fff2d4',
 'b67a46 664436 26374b e7a046 202337 47877e 427578 ffce75'
].map(s=>s.split(' ').map(x=>'#'+x))
export function workshop({T,box,cyl,sph,cone,put,off,wall,P,hs}){
 let k,a,b,c,d,e,f,g,h
 const PI=Math.PI
 function use(id){
  k=id%8;[a,b,c,d,e,f,g,h]=dyes[k]
  Object.assign(P,{or:b,co:c,pk:b,te:g,gr:f,bl:g,ye:d,cr:a,wh:h,nv:e,wa:k===3?'#87e9ff':'#79d4db',wi:e})
 }
 function trim(x,y,z,r,t,color,side=false){
  put(new T.TorusGeometry(r,t,4,12),color,x,y,z,side?null:[PI/2,0,0])
 }
 function rivet(x,y,z,r,col){put(new T.IcosahedronGeometry(r,0),col,x,y,z)}
 function bead(x,y,z,r,col){put(new T.SphereGeometry(r,8,5),col,x,y,z)}
 function beam(x,y,z,X,Y,Z,r,col){
  const v=new T.Vector3(X-x,Y-y,Z-z),len=v.length()
  const geo=new T.CylinderGeometry(r,r,len,6)
  geo.applyQuaternion(new T.Quaternion().setFromUnitVectors(new T.Vector3(0,1,0),v.normalize()))
  put(geo,col,(x+X)/2,(y+Y)/2,(z+Z)/2)
 }
 function cog(x,y,z,r,col){
  trim(x,y,z,r*.74,r*.14,col,true)
  for(let i=0;i<8;i++){let t=i*PI/4;put(new T.BoxGeometry(.26*r,.37*r,.22*r),col,x+Math.sin(t)*r*.92,y+Math.cos(t)*r*.92,z,[0,0,-t])}
  for(let i=0;i<3;i++)put(new T.BoxGeometry(.15*r,1.45*r,.12*r),col,x,y,z,[0,0,i*PI/3])
  bead(x,y,z+.04,r*.23,d)
 }
 function windowAt(x,y,z,w,H,side=false){
  const pane=(p,Y,q,W,H,D,col)=>box(x+(side?q:p),y+Y,z+(side?p:q),side?D:W,H,side?W:D,col)
  pane(0,0,0,w,H,.055,e);pane(0,.035,.032,w*.8,H-.07,.04,'#ffce64')
  pane(0,.03,.055,.045,H-.05,.025,b);pane(0,H*.58,.055,w,.045,.025,b)
 }
 // A load-bearing base follows the actual floor height. No screen-space backdrop.
 function deck(x,y,z,q){
  const col=q>.67?b:a
  if(k===0){
   for(let i=0;i<5;i++)box(x,y-.12-i*.125,z,1.99,.12,1.99,[a,c,h,g,b][i])
   for(let i=0;i<3;i++){const r=1.24-.31*i;put(new T.OctahedronGeometry(r),[c,b,g][i],x,y-1.3-i*1.38,z,null,[.75,1.25,.75])}
   beam(x,y-3.6,z,x,y-5.8,z,.023,d);rivet(x,y-5.88,z,.16,d)
  }else if(k===1){
   box(x,y-.53,z,1.99,.52,1.99,col)
   for(let i=0;i<7;i++){let t=(i-3)*.285;bead(x+t,y-.32,z+.96,.16,i%2?d:h);bead(x+.96,y-.32,z+t,.16,i%2?h:d)}
   for(const side of [false,true])wall(x,y-5.8,z,1.99,5.31,.5,side?g:b,[[0,1.32,4.91]],side)
   for(let i=0;i<3;i++)trim(x,y-.64-i*.14,z,.82,.08,i===1?d:c)
   for(let j of [-1,1])for(let i=0;i<4;i++){
    const r=.15+i*.16,H=y-.66-.71*(r/.84)**2
    bead(x+j*r,H,z+.31,.145,i%2?h:c);bead(x+.31,H,z+j*r,.145,i%2?h:c)
   }
   for(let t of [-.84,.84]){cyl(x+t,y-8,z,.19,.11,7.1,b,8);cyl(x,y-8,z+t,.19,.11,7.1,g,8)}
  }else if(k===2){
   for(let j=0;j<4;j++)box(x+(j-1.5)*.5,y-.24,z,.492,.238,1.996,j%2?a:'#f7c583')
   box(x,y-.52,z,1.82,.29,1.82,b)
   for(const t of [-.74,.74])for(const u of [-.74,.74])cyl(x+t,y-.009,z+u,.055,.055,.018,b,8)
   cyl(x,y-8,z,.28,.2,7.5,a,12)
   for(const Y of [-.55,-3.32,-6.24]){cyl(x,y+Y-.35,z,.58,.3,.35,b,12);cyl(x,y+Y-.49,z,.34,.34,.14,f,12);cyl(x,y+Y-.66,z,.4,.34,.17,d,12)}
  }else if(k===3){
   box(x,y-.48,z,2,.48,2,a)
   box(x,y-.94,z,1.93,.49,1.93,b)
   for(let j=0;j<4;j++){let t=j*.5-.75;sph(x+t,y-.21,z+.88,.28,h,[1.22,.76,.83]);sph(x+.88,y-.24,z+t,.26,h,[.87,.78,1.12])}
   for(const side of [false,true])wall(x,y-3.88,z,1.99,3.13,.42,b,[[0,1.55,2.62]],side)
   for(let i=0;i<8;i++){let t=i*2.4,r=.14+.16*hs(i+x,z),len=.54+2.8*hs(x+9,i+z);cyl(x+.81*Math.sin(t),y-.7-len,z+.81*Math.cos(t),r,.012,len,i%2?d:b,5)}
  }else if(k===4){
   box(x,y-.3,z,1.99,.3,1.99,a);box(x,y-.39,z,1.99,.09,1.99,c)
   for(let s of [false,true])wall(x,y-8,z,2,7.62,.48,b,[[0,1.26,7.22]],s)
   for(let j=0;j<5;j++)for(const m of [-.81,.81]){
    let H=y-1.8-j*1.23
    box(x+m,H,z+.241,.12,.28,.036,'#ffce64');box(x+.241,H,z+m,.036,.28,.12,'#ffce64')
   }
   for(let i=-2;i<=2;i++)rivet(x+i*.36,y-.15,z+1,.062,c)
  }else if(k===5){
   box(x,y-.23,z,1.98,.23,1.98,[g,b,c,a][Math.floor(q*3.999)])
   box(x,y-.33,z,1.99,.1,1.99,h)
   for(let i=0;i<5;i++){
    const H=y-.34-(i+1)*1.47,col=[b,c,a,g][(i+Math.floor(q*4))%4]
    cyl(x,H,z,.72,.72,1.47,col,16)
    for(let t of [.04,.18,1.39])cyl(x,H+t,z,.75,.75,.053,t<.1?e:h,16)
    box(x,H+.43,z+.723,.56,.55,.03,h);rivet(x,H+.7,z+.75,.17,c)
   }
  }else if(k===6){
   box(x,y-.49,z,1.99,.48,1.99,a)
   for(let j=0;j<3;j++){const r=1.16-.23*j;sph(x,y-.67-j*1.13,z,r,[b,g,c][j],[.88,1,.88])}
   for(let i=0;i<6;i++){let t=i*1.047;bead(x+.94*Math.cos(t),y-.46,z+.94*Math.sin(t),.21,i%2?d:g)}
   bead(x,y-3.87,z,.38,d)
  }else{
   box(x,y-.28,z,1.99,.28,1.99,e)
   for(let i=0;i<4;i++)box(x,y-.025,z+(i-1.5)*.49,1.91,.03,.462,i%2?a:b)
   for(let s of [-1,1]){
    box(x+s*.96,y-.43,z,.08,.44,2,d);box(x,y-.43,z+s*.96,2,.44,.08,b)
    for(let i=-2;i<=2;i++)rivet(x+i*.4,y-.24,z+s,.07,d)
    cyl(x+s*.65,y-9,z,.17,.17,8.6,a,10)
    for(let i=0;i<4;i++)cyl(x+s*.65,y-1-i*2,z,.21,.21,.14,d,10)
    for(let j=0;j<3;j++)beam(x+s*.65,y-.5-j*2,z-.15,x-s*.65,y-2.5-j*2,z-.15,.06,e)
   }
   cyl(x,y-9,z,.3,.3,8.66,b,12);if(q>.42)cog(x,y-1.2,z+.5,.55,d)
  }
 }
 function steps(p){
  const {x:X,z:Z,a:A,b:B,dx,dz}=p.c,x=X*2,z=Z*2,N=8
  for(let i=0;i<N;i++){
   let t=(i+.5)*2/N-1,y=(Math.min(A,B)+(B>A?i+1:N-i)/N)*1.6
   const color=k===3?h:k===7?b:k===5?(i%2?h:a):a
   box(x+dx*t,y-.34,z+dz*t,dx?.25:1.55,.34,dz?.25:1.55,color)
   box(x+dx*t,y-.068,z+dz*t,dx?.245:1.61,.065,dz?.245:1.61,k===3?b:k===7?d:i%2?a:h)
   if(k===1||k===6)for(const j of [-1,1])bead(x+dx*t+dz*.77*j,y,z+dz*t+dx*.77*j,.124,i%2?c:d)
  }
  for(let j of [-1,1]){
   let X=x+j*.74*dz,Z=z+j*.74*dx
   beam(X-dx,1.6*A-.21,Z-dz,X+dx,1.6*B-.21,Z+dz,.092,k===7?d:b)
   if(k===7||k===5||p.u===1){
    for(let t of [-.88,.88])cyl(X+t*dx,(A+B+(B-A)*t)*.8-.15,Z+t*dz,.04,.04,.74,e,6)
    beam(X-.88*dx,(A+B-(B-A)*.88)*.8+.58,Z-.88*dz,X+.88*dx,(A+B+(B-A)*.88)*.8+.58,Z+.88*dz,.049,d)
   }
  }
 }
 function crown(x,y,z,r){
  if(k===0){for(let i=0;i<3;i++)cone(x,y+i*.24,z,r*(1-i*.24),.51,i%2?g:c,4)}
  if(k===1){for(let i=0;i<5;i++)cyl(x,y+i*.15,z,r*(1-.185*i),r*(1.08-.185*i),.18,i%2?b:c,12);bead(x,y+.88,z,.22,d)}
  if(k===2){cone(x,y,z,r*1.23,.83,f,4);cyl(x+.28,y,z,.11,.13,.84,c,8)}
  if(k===3){cone(x,y,z,r,.88,b,6);cone(x,y+.22,z,r*.86,.73,h,6);rivet(x,y+.97,z,.16,d)}
  if(k===4){cyl(x,y,z,r*.56,r,.5,c,12);cyl(x,y+.5,z,r*.22,r*.56,.46,g,12);trim(x,y+.04,z,r,.043,d);bead(x,y+1,z,.105,d)}
  if(k===5){sph(x,y,z,r,c,[1,.68,1]);cyl(x,y+.54,z,.16,.16,.19,e,10);trim(x,y,z,r,.054,h)}
  if(k===6){sph(x,y,z,r,b,[1,.85,1]);bead(x,y+r*.9,z,r*.27,c)}
  if(k===7){cyl(x,y,z,r*.68,r,.22,a,12);cone(x,y+.22,z,r*.68,.55,g,8);cyl(x,y+.58,z,.09,.16,.6,d,8);bead(x,y+1.2,z,.115,d)}
 }
 function lodge(x,y,z,w,ht){
  box(x,y,z,w,ht,w,k===7?e:k===5?g:a)
  for(let side of [true,false])for(let j of [-1,1])windowAt(x+(side?w*.5:j*w*.22),y+ht*.26,z+(side?j*w*.22:w*.5),w*.235,ht*.48,side)
  box(x,y+ht-.12,z,w+.09,.12,w+.09,k===7?d:c)
 }
 function motif(x,y,z,r){
  if(k===0)put(new T.OctahedronGeometry(r),c,x,y,z,null,[1,.86,.33])
  if(k===1){bead(x,y,z,r,b);for(let i of [-1,1])bead(x+i*r*.34,y,z+r*.85,r*.16,h)}
  if(k===2){cyl(x,y-r*.55,z,r*.64,r*.81,r*1.1,b,8);cone(x,y+r*.55,z,r,.72*r,f,6)}
  if(k===3)put(new T.OctahedronGeometry(r),d,x,y,z,null,[.74,1.6,.66])
  if(k===4){for(let i=0;i<5;i++)rivet(x+Math.sin(i*1.257)*r*.65,y+Math.cos(i*1.257)*r*.65,z,r*.39,c);bead(x,y,z+.04,r*.28,d)}
  if(k===5){trim(x,y,z,r,.032,h,true);beam(x-r*.62,y-r*.62,z,x+r*.62,y+r*.62,z,.028,e)}
  if(k===6){for(let i=0;i<4;i++)bead(x+Math.sin(i*1.57)*r*.6,y+Math.cos(i*1.57)*r*.6,z,.52*r,i%2?d:c)}
  if(k===7)cog(x,y,z,r,d)
 }
 // Architectural details, workshops and small objects keep the original footprint.
 function detail(p,x,y,z){
  const key=p.k
  if(key.startsWith('p_')){
   const soft=['p_bed','p_double_bed','p_sofa','p_nursery_mat','p_cradle'].includes(key)
   if(soft){
    for(let i=-2;i<=2;i++)box(x+i*.32,y+.009,z,.307,.036,1.39,i%2?b:g)
   }else{
    box(x,y+.008,z-.73,1.56,.055,.17,c)
    for(let s of [-1,1])motif(x+s*.67,y+.12,z-.73,.098)
   }
   return
  }
  if(['lamp','pots','flag','bench'].includes(key)){motif(x-.71,y+.16,z-.35,.1);return}
  if(['grove','pit','quarry','field','o_plot','lake','berry','sun','pump','mush','sand','bed'].includes(key)){
   for(let s of [-1,1])box(x,y+.01,z+s*.81,1.7,.088,.07,k===3?h:b)
   motif(x-.65,y+.16,z+.81,.12);return
  }
  const tall=['house','bake','books','bank','glass','gazebo','kiln','smith','stage','mhouse','thouse','belfry','o_shelter','o_room','o_latrine','o_market_stall','stall','snack','partf','stepf','glassw','saw','o_kiln','o_forge'].includes(key)
  if(tall){
   for(let s of [-1,1]){
    cyl(x+s*.72,y,z+.71,.038,.06,.73,e,7)
    bead(x+s*.72,y+.76,z+.71,.098,'#ffce64')
   }
   if(['house','o_room','o_shelter','o_latrine'].includes(key))crown(x,y+(key==='o_room'?1.62:1.11),z,.86)
   if(['bake','books','snack'].includes(key)){
    for(let i=-3;i<=3;i++)put(new T.BoxGeometry(.205,.08,.47),i%2?c:h,x+i*.205,y+.85,z+.63,[.39,0,0])
    if(key==='bake'){bead(x-.18,y+1.33,z,.18,d);bead(x+.09,y+1.32,z,.14,d)}
    if(key==='books')motif(x,y+1.28,z,.22)
   }
   if(['smith','partf','glassw','stepf'].includes(key)){
    for(let j of [-1,1]){cyl(x+j*.38,y+.5,z-.36,.12,.15,.84,g,8);trim(x+j*.38,y+1.34,z-.36,.132,.046,d)}
   }
   if(key==='glass')for(let i=-2;i<=2;i++)beam(x+i*.28,y+.97,z-.58,x+i*.28,y+.97,z+.58,.031,g)
   if(key==='bank'){box(x,y+1.24,z,1.56,.11,1.46,c);motif(x,y+1.48,z+.4,.21)}
   if(k===3)for(let j=-2;j<=2;j++)bead(x+j*.305,y+.91,z+.61,.171,h)
   if(k===1)for(let j=-2;j<=2;j++)bead(x+j*.31,y+.12,z+.79,.106,j%2?g:d)
   if(k===7||k===5){cyl(x-.63,y,z-.56,.11,.14,1.79,b,10);trim(x-.63,y+1.75,z-.56,.136,.035,d)}
  }
  box(x,y+.006,z+.84,1.78,.107,.114,k===7?b:g)
  motif(x+.58,y+.21,z+.85,.145)
 }
 return {use,deck,steps,crown,lodge,detail,motif,beam,trim,bead,cog}
}
