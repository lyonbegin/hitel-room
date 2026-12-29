// 그림 없이 엔진만 돌려 보는 점검: node run.cjs 날수 씨앗. 고르기는 Gemma 대신 가짜가 한다. 날마다 저장본에서 새로 열어 이어 간다
const fs=require('fs'),vm=require('vm'),D=+process.argv[2]||6,seed=+process.argv[3]||5;let q=seed*7+3;const rnd=()=>(q=q*48271%2147483647)/2147483647;
const src=fs.readFileSync(__dirname+'/screen.js','utf8').replace(/^import .*$/gm,''),eng=fs.readFileSync(__dirname+'/engine.js','utf8');
const mk=()=>{const f=function(){};const p=new Proxy(f,{get:(t,k)=>k===Symbol.toPrimitive?()=>0:k===Symbol.iterator?function*(){}:k==='length'?p:k==='then'?undefined:p,set:()=>true,apply:()=>p,construct:()=>p,has:()=>true});return p};const X=mk();
let hearts=0,saved='',ids=new Set();
const open=()=>{const M=Object.create(Math);for(const k of Object.getOwnPropertyNames(Math))M[k]=Math[k];M.random=rnd;const g={console:{...console,error:(...a)=>{console.log('ERR',...a.map(x=>x?.stack||x));process.exitCode=1}},Math:M,Date,JSON,Object,Array,Map,Set,Number,String,Promise,Proxy,Symbol,parseInt,parseFloat,isNaN,Float32Array,Uint8Array,performance,document:X,matchMedia:()=>({matches:true}),localStorage:X,requestAnimationFrame:()=>0,setTimeout:()=>0,setInterval:()=>0,clearTimeout(){},addEventListener(){},innerWidth:400,innerHeight:800,devicePixelRatio:1,location:{hash:''},navigator:{},T:X,mergeGeometries:()=>X,getComputedStyle:()=>X,URLSearchParams:X,GB:{on:0,n:0,ms:0},
 APP:{load:()=>saved,save:t=>{saved=t},lost:t=>{console.log('LOST',t);process.exitCode=1},ready(){},halt(){},hearts(){},open(){},spend:()=>true,heart:(v,n,id)=>{id=v+id;if(ids.has(id)){console.log('같은 하트가 두 번',id);process.exitCode=1}ids.add(id);hearts+=n},share(){},meet(){},cur(){},pick(){}}};
 g.window=g;g.globalThis=g;g.self=g;vm.createContext(g);vm.runInContext(eng,g,{filename:'engine.js'});vm.runInContext(src,g,{filename:'screen.js'});return g};
let g=open(),N=0,land=0;const world={hearts:3,villages:[{id:'a',name:'가'},{id:'b',name:'나'}],mons:[],lands:[]};
const kinds=[11,0,1,35,12,24,48,13,72,2,3,4];
for(let d=1;d<=D;d++){const n=Math.min(kinds.length,2+d);while(world.mons.length<n){const i=world.mons.length;world.mons.push({id:'m'+i,trait:i%4,kind:kinds[i],village:i%4==3?'b':'a',key:'k'+i})}world.lands.push({id:'l'+d,village:d%3?'a':'b'});world.hearts=hearts;
 g.G9.sync(JSON.stringify(world));g.G9.sync(JSON.stringify(world));const s=g.sim,t0=Date.now();
 while(s.day<=d){while(s.Q.length){const x=s.Q.shift();N++;let i=0;if(x.v)x.v.forEach((v,k)=>{if(v>x.v[i])i=k});if(rnd()<.15)i=Math.floor(rnd()*x.o.length);x.ok({i,p:x.o.map((_,k)=>k==i?1:0)})}s.tick(1);if(Math.floor(s.clock)%60==0)g.G9.books()}
 {const b0=g.G9.purse(),h0=hearts,got=g.G9.collect();if(got!=b0||hearts-h0!=got||g.G9.purse()){console.log('틀림: 세금 걷기',b0,got);process.exitCode=1}}
 const a=JSON.stringify([s.day,s.clock,s.E.map(a=>[a.i,a.n,a.w,a.d,a.inventory]),s.fac,s.lots,s.banks,s.cash]);g.G9.save();const size=saved.length;g=open();const z=g.sim,b=JSON.stringify([z.day,z.clock,z.E.map(a=>[a.i,a.n,a.w,a.d,a.inventory]),z.fac,z.lots,z.banks,z.cash]);
 console.log(`${d}일 몬 ${z.E.length} 시설 ${z.fac.length} 땅칸 ${g.G9.S().b.join('/')} 걷은 세금 ${hearts} 물음 ${N} 돈 차 ${z.check().toFixed(3)} 저장 ${Math.round(size/1024)}KB 이어짐 ${a==b?'같음':'다름'} 어긋남 ${JSON.stringify(z.fail)} ${z.bug||''} ${Date.now()-t0}ms`);if(a!=b||Math.abs(z.check())>.01)process.exitCode=1}
// 마을 하나를 떼어 함께하는 세계로 옮기고, 두 세계를 따로 돌린 뒤 되돌린다. 돈은 어느 세계에서도 새지 않아야 한다
const play=(g,days)=>{const s=g.sim,e=s.day+days;while(s.day<e){while(s.Q.length){const x=s.Q.shift(),i=Math.floor(rnd()*x.o.length);x.ok({i,p:x.o.map((_,k)=>k==i?1:0)})}s.tick(1);if(Math.floor(s.clock)%60==0)g.G9.books()}};
const must=(ok,what)=>{if(!ok){console.log('틀림:',what);process.exitCode=1}},solo={...world,villages:[world.villages[1]],mons:world.mons.filter(m=>m.village=='b')},team={hearts,villages:[{id:'s-1',name:'가'}],mons:world.mons.filter(m=>m.village=='a').map(m=>({...m,village:'s-1'})),lands:[]};
const rich=g=>g.sim.E.map(a=>[a.ch,Math.round(a.w*100)]).sort((a,b)=>a[0]-b[0]).filter(([k])=>team.mons.some(m=>m.kind==k)).join(' '),w0=rich(g),forked=g.G9.fork('a','s-1');
g.G9.sync(solo);must(g.sim.E.length==solo.mons.length,'떠난 몬이 남음');must(Math.abs(g.sim.check())<.01,'혼자 하는 세계의 돈');saved='';play(g,2);g.G9.save();const alone=saved;
saved=forked;const t=open();t.G9.sync(team);must(t.sim.E.length==team.mons.length,'함께하는 몬 수');must(rich(t)==w0,'몬이 가진 돈이 이어짐');must(!/"나"/.test(forked),'다른 마을 이름이 지워짐');
team.mons.push({id:'friend',kind:99,village:'s-1',key:''});t.G9.sync(team);play(t,2);must(t.sim.E.length==team.mons.length,'친구의 몬');must(Math.abs(t.sim.check())<.01,'함께하는 세계의 돈');t.G9.save();const both=saved;
const v=open();v.G9.watch(1);v.G9.sync(team);const h0=hearts;play(v,1);v.G9.collect();must(hearts==h0,'보는 폰은 세금을 걷지 않음');must(saved==both,'보는 폰은 저장하지 않음');v.G9.swap(both);must(JSON.stringify(v.sim.E.map(a=>a.w))==JSON.stringify(t.sim.E.map(a=>a.w)),'받은 저장본과 같음');
saved=alone;const z=open();z.G9.sync(world);must(z.sim.E.length==world.mons.length,'돌아온 몬');must(Math.abs(z.sim.check())<.01,'돌아온 뒤의 돈');play(z,1);must(Math.abs(z.sim.check())<.01,'하루 뒤의 돈');
console.log(process.exitCode?'함께하는 세계: 틀린 것이 있음':'함께하는 세계: 떼기, 이어받기, 보기, 돌아오기 모두 맞음');
